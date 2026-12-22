package com.dotstudio.frontgrid;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Public LAN API journey over real local TCP streams. Run with NetworkTests.sh. */
public final class NetworkRoomTest {
    static final InetAddress LOOP=InetAddress.getLoopbackAddress();
    static void check(boolean yes,String label) { if(!yes) throw new AssertionError(label); }
    static void await(BooleanSupplier test,String label) throws Exception { await(4000,test,label); }
    static void await(long millis,BooleanSupplier test,String label) throws Exception {
        long end=System.nanoTime()+millis*1000000L;
        while(!test.getAsBoolean() && System.nanoTime()<end) Thread.sleep(8);
        check(test.getAsBoolean(),label);
    }
    static ServerSocket listener() throws IOException {
        ServerSocket s=new ServerSocket(); s.bind(new InetSocketAddress(LOOP,0),8); return s;
    }
    static Socket socket(int port) throws IOException {
        Socket s=new Socket(); try { s.connect(new InetSocketAddress(LOOP,port),1200); return s; }
        catch(IOException e) { s.close(); throw e; }
    }
    static LanPeer join(LanHub hub,String nick,String pw) throws IOException { return LanPeer.join(socket(hub.port()),nick,pw); }
    interface Io { void run() throws IOException; }
    static void rejected(Io work,String expected) throws Exception {
        try { work.run(); throw new AssertionError("Expected refusal: "+expected); }
        catch(IOException e) { check(expected.isEmpty() || e.getMessage()!=null && e.getMessage().contains(expected), "refusal: "+e); }
    }
    static boolean has(LanPeer peer,String text) {
        for(LanChatLine l:peer.chat()) if(l.text.equals(text)) return true;
        return false;
    }
    static boolean livePeers() {
        for(Thread t:Thread.getAllStackTraces().keySet()) if(t.isAlive() && t.getName().startsWith("Frontgrid-LAN-")) return true;
        return false;
    }
    private static String labelInChat(LanPeer reader,String exactText) {
        for(LanChatLine line:reader.chat()) if(line.text.equals(exactText))
            return LanRoomState.playerLabel(line.from,line.name);
        return null;
    }
    private static void durableResultsAndAudiences() throws Exception {
        try(ServerSocket s=listener(); LanHub room=new LanHub(s,null,0,MatchMode.DEATHMATCH,18,"Ведущий");
            LanPeer first=join(room,"Гость",null); LanPeer second=join(room,"Гость",null);
            LanPeer departing=join(room,"Гость",null)) {
            LanPeer host=room.hostPeer(); LanPeer[] all={host,first,second,departing};
            int a=first.selfId(), b=second.selfId(), d=departing.selfId();
            for(LanPeer p:all) await(()->p.room().members.size()==4,"four seats including equal default nicknames");
            LanRoomState.Member ma=host.room().member(a),mb=host.room().member(b),md=host.room().member(d);
            check(ma.name.equals("Гость")&&ma.name.equals(mb.name)&&mb.name.equals(md.name),"duplicate nicknames are actual wire data");
            String la=LanRoomState.playerLabel(a,ma.name),lb=LanRoomState.playerLabel(b,mb.name),ld=LanRoomState.playerLabel(d,md.name);
            check(la.contains("Гость")&&lb.contains("Гость")&&ld.contains("Гость")&&!la.equals(lb)&&!la.equals(ld)&&!lb.equals(ld),
                    "lobby labels disambiguate three real guests without hiding their nicknames");
            host.team(0);first.team(0);second.team(0);departing.team(1);
            for(LanPeer p:all) await(()->p.room().member(a).team==0&&p.room().member(b).team==0&&p.room().member(d).team==1
                    &&p.room().member(host.selfId()).team==0,"explicit teams for audience regression");
            check(first.sayTo(-1,"первая публичная строка")&&second.sayTo(-1,"вторая публичная строка"),"explicit public send accepted");
            for(LanPeer p:all) {
                await(()->has(p,"первая публичная строка")&&has(p,"вторая публичная строка"),"both actual authors delivered");
                check(la.equals(labelInChat(p,"первая публичная строка"))&&lb.equals(labelInChat(p,"вторая публичная строка")),
                        "chat author labels agree with lobby on every replica");
            }

            // The composer captured red. From the moment the sender changes to blue it must NOT
            // reinterpret that old audience as blue, and must never fall back to the public channel.
            first.team(1);
            for(LanPeer p:all) await(()->p.room().member(a).team==1,"server-confirmed red to blue");
            check(!first.sayTo(0,"старый черновик красных"),"old explicitly selected audience fails immediately");
            check(first.sayTo(1,"новой синей команде"),"valid explicit blue audience accepted");
            check(first.sayTo(-1,"маркер после смены"),"ordered public barrier accepted");
            for(LanPeer p:all) {
                await(()->has(p,"маркер после смены"),"ordered audience barrier");
                check(!has(p,"старый черновик красных"),"old private draft reaches neither team nor its author");
                check(has(p,"новой синей команде")==(p==first||p==departing),"valid new audience goes only to blue");
            }
            first.team(0);
            for(LanPeer p:all) await(()->p.room().member(a).team==0,"restored red");
            for(LanPeer p:all) p.ready(true);
            await(()->host.room().canStart(),"all default-named humans ready");host.start();
            for(LanPeer p:all) await(()->p.room().playing&&p.snap()!=null,"actual match, not synthetic result fixture");
            int generation=host.room().round;

            // Both guests intentionally do not poll a result or acknowledge any screen while the
            // host finishes the match and immediately restores the lobby. Their network workers run.
            departing.close();
            await(()->host.room().finished&&host.lastResult()!=null,"host received final score");
            host.returnLobby();
            for(LanPeer p:new LanPeer[]{host,first,second})
                await(()->p.room().members.size()==3&&!p.room().playing&&!p.room().finished&&p.snap()==null,"per-peer live snapshot cleared by lobby");
            for(LanPeer p:new LanPeer[]{first,second}) {
                LanPeer.Result pending=p.pendingResult(), archive=p.lastResult();
                check(pending!=null&&archive!=null&&pending.generation==generation&&archive.generation==generation,
                        "paused guest still has matching independent result after host return");
                LanArena.Snap f=pending.snap;
                check(f!=null&&f.finished&&f.winner==0&&f.actorCount()==4&&!f.actor(d).connected,
                        "result archive contains the full departing roster and authoritative winner");
                check(la.equals(LanRoomState.playerLabel(f.actor(a).id,f.actor(a).name))
                        &&lb.equals(LanRoomState.playerLabel(f.actor(b).id,f.actor(b).name))
                        &&ld.equals(LanRoomState.playerLabel(f.actor(d).id,f.actor(d).name)),
                        "duplicate names, even departed, keep exactly the lobby/chat identity in the final score");
            }
            first.acknowledgeResult(generation);
            check(first.pendingResult()==null&&second.pendingResult()!=null&&second.pendingResult().generation==generation,
                    "one guest acknowledging does not dismiss the other guest's result");
            check(first.lastResult()!=null&&first.lastResult().generation==generation&&first.lastResult().snap.finished,
                    "first guest can revisit its archive after dismissing");
            second.acknowledgeResult(generation);
            check(second.pendingResult()==null&&second.lastResult()!=null&&second.lastResult().generation==generation&&second.lastResult().snap.finished,
                    "second guest independently dismissed without erasing its archive");

            // A new live snapshot must not overwrite the separate last-completed-result archive.
            second.team(1);await(()->host.room().member(b).team==1,"new lobby team selected");
            for(LanPeer p:new LanPeer[]{host,first,second})p.ready(true);
            await(()->host.room().canStart(),"second match can start");host.start();
            for(LanPeer p:new LanPeer[]{first,second}) {
                await(()->p.room().round>generation&&p.snap()!=null,"new active generation arrived");
                check(!p.snap().finished&&p.snap().actorCount()==3&&p.pendingResult()==null
                        &&p.lastResult().generation==generation&&p.lastResult().snap.actorCount()==4,
                        "new game, live HUD and acknowledged archive remain independent");
            }
        }
    }
    public static void main(String[] args) throws Exception {
        final String pass="только друзья 73"; int oldPort;
        try(ServerSocket s=listener(); LanHub hub=new LanHub(s,pass,3,MatchMode.DEATHMATCH,18,"Ведущий")) {
            oldPort=hub.port(); LanPeer h=hub.hostPeer();
            check(h.open() && h.selfId()==1 && h.room().member(1).team==-1 && !h.room().member(1).ready,"explicit host team");
            check(h.room().members.size()==1 && h.snap()==null,"host only, zero bots");
            h.start(); await(()->h.noticeSeq()>0,"nonfatal start feedback"); check(h.open() && !h.room().playing,"cannot solo start");
            h.clearError(); check(h.error().isEmpty(),"clear local notice");
            rejected(()->join(hub,"Попытка",null),"Неверный пароль");
            rejected(()->join(hub,"Попытка","bad"),"Неверный пароль");
            check(h.room().members.size()==1,"rejected guests never seated");
            try(LanPeer r=join(hub,"Алёна",pass); LanPeer b=join(hub,"Синий",pass); LanPeer b2=join(hub,"Лёд",pass)) {
                LanPeer[] peers={h,r,b,b2};
                rejected(()->join(hub,"Пятый",pass),"заполнена");
                for(LanPeer p:peers) await(()->p.room().members.size()==4,"complete roster");
                long before=r.noticeSeq(); r.ready(true);
                await(()->r.noticeSeq()>before,"ready requires team"); check(!r.room().member(r.selfId()).ready,"ready not silently assigned");
                r.sayTo(0,"неизвестно кому"); check(!has(h,"неизвестно кому"),"undecided private not public");
                h.team(0); r.team(0); b.team(1); b2.team(1);
                for(LanPeer p:peers) await(()->p.room().member(h.selfId()).team==0 && p.room().member(r.selfId()).team==0 &&
                        p.room().member(b.selfId()).team==1 && p.room().member(b2.selfId()).team==1,"same chosen teams");

                r.sayTo(0,"красным"); r.sayTo(-1,"публичный красный");
                b.sayTo(1,"синим"); b.sayTo(-1,"публичный синий");
                for(LanPeer p:peers) await(()->has(p,"публичный красный")&&has(p,"публичный синий"),"both public messages");
                check(has(h,"красным")&&has(r,"красным")&&!has(b,"красным")&&!has(b2,"красным"),"red isolation");
                check(!has(h,"синим")&&!has(r,"синим")&&has(b,"синим")&&has(b2,"синим"),"blue isolation");
                b2.ready(true); await(()->b2.room().member(b2.selfId()).ready,"ready on current team");
                b2.team(0);
                await(()->b2.room().member(b2.selfId()).team==0&&!b2.room().member(b2.selfId()).ready,"switch clears ready");
                check(!has(b2,"синим")&&!has(b2,"красным")&&has(b2,"публичный синий"),"old team chat purged; no new-team history replay");
                b2.team(1);
                await(()->b2.room().member(b2.selfId()).team==1,"back on blue");
                for(LanPeer p:peers) p.ready(true);
                await(()->h.room().canStart(),"all ready on both teams");
                long previous=r.noticeSeq(); r.start(); await(()->r.noticeSeq()>previous,"guest denied host start");
                check(!h.room().playing,"guest did not start game"); h.start();
                for(LanPeer p:peers) {
                    await(()->p.room().playing&&p.snap()!=null,"match snapshot");
                    check(p.snap().actorCount()==4 && p.snap().mapIndex==3 && p.snap().mode==MatchMode.DEATHMATCH,"exact setup");
                    for(LanPeer q:peers) check(p.snap().actor(q.selfId())!=null,"real human ID on every replica");
                }
                int gen=h.room().round; int originalSlot=h.snap().actor(h.selfId()).slot;
                float hostYaw=h.snap().actor(h.selfId()).yaw;
                r.input(new LanArena.Input(20,0,0,77,9,0,4,1));
                for(LanPeer p:peers) await(()->p.snap().actor(r.selfId()).yaw==77 && p.snap().actor(r.selfId()).slot==4 &&
                        p.snap().actor(r.selfId()).skin==1,"remote input/kit at all peers");
                r.input(new LanArena.Input(20,0,0,123,0,0,3)); // stale duplicate, not a second action
                r.sayTo(-1,"барьер ввода");
                await(()->has(h,"барьер ввода"),"input barrier");
                check(h.snap().actor(r.selfId()).yaw==77 && h.snap().actor(h.selfId()).yaw==hostYaw &&
                        h.snap().actor(h.selfId()).slot==originalSlot,"sender-bound input; replay ignored");
                int tick=h.snap().tick; long wall=System.nanoTime(); Thread.sleep(1100);
                int elapsedTicks=h.snap().tick-tick; double seconds=(System.nanoTime()-wall)/1e9;
                check(elapsedTicks/seconds>=20 && elapsedTicks/seconds<=36,"monotonic live simulation: "+elapsedTicks+"/"+seconds);

                b.close(); await(()->!h.room().member(b.selfId()).connected && !h.snap().actor(b.selfId()).connected,"one guest leaves");
                check(h.room().playing&&!h.snap().actor(b.selfId()).alive,"no invisible remaining player; other blue keeps playing");
                rejected(()->join(hub,"Новая заявка",pass),"Матч уже начался");
                b2.close();
                for(LanPeer p:new LanPeer[]{h,r}) {
                    await(()->p.room().finished,"final room");
                    LanArena.Snap result=p.snap(); check(result!=null&&result.finished&&result.winner==0&&!p.room().playing,"final delivered before result screen");
                    check(result.actorCount()==4&&result.redScore==0&&result.blueScore==0,"forfeit not a fabricated round win");
                    for(LanPeer q:peers) {
                        LanArena.Actor a=result.actor(q.selfId());
                        check(a.kills==0&&a.deaths==0&&a.damage==0,"no fabricated scoreboard stats");
                    }
                    check(!result.actor(b.selfId()).connected&&!result.actor(b2.selfId()).connected,"disconnected score rows retained");
                }
                long n=r.noticeSeq(); r.returnLobby(); await(()->r.noticeSeq()>n,"guest denied return lobby");
                check(h.room().finished,"no remote reset"); h.returnLobby();
                for(LanPeer p:new LanPeer[]{h,r}) await(()->p.room().members.size()==2&&!p.room().finished&&!p.room().playing&&p.snap()==null,"return/lobby reset");
                check(!h.room().member(h.selfId()).ready&&!h.room().member(r.selfId()).ready,"must ready for rematch");
                try(LanPeer replacement=join(hub,"Синий",pass)) {
                    check(replacement.selfId()>b2.selfId() && replacement.room().member(replacement.selfId()).team==-1 && replacement.chat().isEmpty(),"fresh connection, not silent reconnect");
                    replacement.team(1); await(()->h.room().member(replacement.selfId()).team==1,"replacement team");
                    for(LanPeer p:new LanPeer[]{h,r,replacement}) p.ready(true);
                    await(()->h.room().canStart(),"rematch eligible"); h.start();
                    await(()->replacement.room().round>gen&&replacement.snap()!=null,"new match generation");
                    check(replacement.snap().actorCount()==3 && replacement.snap().actor(b.selfId())==null,"no zombie in next roster");
                    h.close(); await(()->!r.open()&&!replacement.open(),"host is not migrated");
                    check(!r.error().isEmpty(),"connection loss reason");
                }
            }
        }
        rejected(()->{try(Socket ignored=socket(oldPort)){};},"");
        try(ServerSocket s=listener(); LanHub open=new LanHub(s,null,0,MatchMode.FLAG,18,"Хост");
            LanPeer guest=join(open,"Без пароля",null)) {
            check(guest.open()&&guest.room().members.size()==2,"explicit open room accepts without password");
            guest.close(); await(()->open.hostPeer().room().members.size()==1,"lobby disconnect frees slot");
        }
        durableResultsAndAudiences();
        await(()->!livePeers(),"all LAN threads released");
        System.out.println("PASS NetworkRoomTest: 3 real sockets + host, locked/open rooms, capacity, manual teams and readiness, two-way private/public chat & history purge, sender-bound input, live 30 Hz, final score, fresh rematch, stable duplicate identities, frozen results acknowledged independently after host return, explicit stale-audience rejection, port and threads released.");
    }
}
