package com.dotstudio.frontgrid;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;

/** Authoritative, foreground phone-hosted room. No DNS, discovery, external server or bots.
 * The Android adapter binds a verified Wi-Fi listener and supplies its pre-TLS admission policy.
 * All game/roster mutations are serialized. Blocking socket I/O never runs under that lock. */
public final class LanHub implements java.io.Closeable {
    public interface Admission { boolean allow(Socket incoming); }
    public static final int MAX_PLAYERS=4;
    private static final int MAX_PENDING=6, COMMAND_BACKLOG=64, COMMANDS_PER_STEP=12;
    private static final long STEP_NS=1000000000L/30, FAIL_WINDOW=30000000000L;
    private final ServerSocket listener;
    private final Admission network;
    private final int map, mode, capture;
    private final byte[] password;
    private final LanPeer host;
    private final LinkedHashMap<Integer,Human> seats=new LinkedHashMap<Integer,Human>();
    private final Set<Conn> connections=new LinkedHashSet<Conn>();
    private final LinkedHashMap<InetAddress,Attempts> origins=new LinkedHashMap<InetAddress,Attempts>(32,.75f,true);
    private final LanWire.Rate accepts=new LanWire.Rate(14,22);
    private int serial=1, generation, frame;
    private LanArena arena;
    private boolean finished;
    private volatile boolean closed;

    /** Loopback harness constructor; real Wi-Fi callers must explicitly supply on-link admission. */
    public LanHub(ServerSocket boundListener,String roomPassword,int map,int mode,int capture,String hostName) throws IOException {
        this(boundListener,roomPassword,map,mode,capture,hostName,
                s->s.getLocalAddress().isLoopbackAddress() && s.getInetAddress().isLoopbackAddress());
    }
    /** The caller retains responsibility for closing the supplied listener if construction fails. */
    public LanHub(ServerSocket boundListener,String roomPassword,int map,int mode,int capture,String hostName,Admission network) throws IOException {
        if(boundListener==null || !boundListener.isBound() || boundListener.isClosed() ||
                boundListener.getInetAddress()==null || boundListener.getInetAddress().isAnyLocalAddress() || network==null)
            throw new IOException("Слушатель должен быть привязан к конкретному адресу локальной сети.");
        if(!(boundListener instanceof SSLServerSocket) && !boundListener.getInetAddress().isLoopbackAddress())
            throw new IOException("Для игры по Wi-Fi нужен защищённый слушатель TLS.");
        if(map<0 || map>=5 || mode<0 || mode>=3 || capture<8 || capture>45) throw new IOException("Некорректные настройки комнаты.");
        String name=LanWire.name(hostName), pass=LanWire.password(roomPassword);
        if(roomPassword!=null && pass.isEmpty()) throw new IOException("Включённый пароль не может быть пустым.");
        listener=boundListener; this.network=network; this.map=map; this.mode=mode; this.capture=capture;
        password=roomPassword==null?null:pass.getBytes(StandardCharsets.UTF_8);
        host=LanPeer.forHost(this); seats.put(1,new Human(1,name,null)); publishRoom(null);
        LanWire.launch("host-tick",()->tickLoop()); LanWire.launch("host-accept",()->acceptLoop());
    }
    public LanPeer hostPeer() { return host; }
    public int port() { return listener.getLocalPort(); }
    public boolean open() { return !closed; }

    private static final class Human {
        final int id; final String name; final Conn conn;
        final ArrayDeque<LanCommand> commands=new ArrayDeque<LanCommand>();
        final LanWire.Rate chat=new LanWire.Rate(2,6), controls=new LanWire.Rate(10,18);
        long chatSeq,lastRateNotice;
        int team=-1,lastInput=-1;
        boolean ready,connected=true;
        Human(int id,String name,Conn conn) { this.id=id; this.name=name; this.conn=conn; }
    }
    private static final class Conn {
        final Socket raw; final long born=System.nanoTime();
        final LanWire.Rate frames=new LanWire.Rate(150,180);
        volatile long heard=born;
        volatile LanWire.Channel wire;
        Human human;
        boolean closing,overflow;
        Conn(Socket s) { raw=s; }
    }
    private static final class Attempts {
        final LanWire.Rate connects=new LanWire.Rate(7,12);
        int failures; long first;
        void age(long now) { if(now-first>=FAIL_WINDOW || now-first<0) { failures=0; first=now; } }
        boolean blocked(long now) { age(now); return failures>=6; }
    }
    private Attempts origin(InetAddress addr) {
        Attempts a=origins.get(addr);
        if(a==null) {
            if(origins.size()>=48) { Iterator<InetAddress> it=origins.keySet().iterator(); it.next(); it.remove(); }
            a=new Attempts(); origins.put(addr,a);
        }
        return a;
    }
    private static byte[] encode(int kind,LanWire.Body body) {
        try { return LanWire.packet(kind,body); }
        catch(IOException e) { throw new IllegalStateException("Internal LAN state cannot be encoded",e); }
    }

    private void acceptLoop() {
        try {
            while(!closed) {
                Socket socket;
                try { socket=listener.accept(); } catch(SocketTimeoutException timeout) { continue; }
                boolean selected=false;
                try {
                    // Throttle/resource gates precede Android interface lookup and TLS handshake.
                    long now=System.nanoTime(); boolean candidate;
                    synchronized(this) {
                        int pending=0; for(Conn c:connections) if(c.human==null || c.closing) pending++;
                        Attempts a=origin(socket.getInetAddress());
                        candidate=!closed && pending<MAX_PENDING && connections.size()<MAX_PENDING+MAX_PLAYERS-1 &&
                                accepts.take(now) && !a.blocked(now) && a.connects.take(now);
                    }
                    if(!candidate || !network.allow(socket)) continue;
                    Conn c=new Conn(socket);
                    synchronized(this) { if(closed) continue; connections.add(c); selected=true; }
                    LanWire.launch("host-connection",()->serve(c));
                } catch(RuntimeException ignored) { /* admission failure denies only this peer */ }
                finally { if(!selected) LanWire.close(socket); }
            }
        } catch(IOException | RuntimeException e) {
            if(!closed) shutdown("Не удалось продолжить приём соединений Wi-Fi.");
        }
    }

    private void serve(final Conn c) {
        try {
            c.raw.setSoTimeout(LanWire.AUTH_MS); c.raw.setTcpNoDelay(true);
            if(c.raw instanceof SSLSocket) ((SSLSocket)c.raw).startHandshake();
            final LanWire.Channel ch=new LanWire.Channel(c.raw);
            synchronized(this) { if(closed || c.closing) return; c.wire=ch; }
            DataInputStream d=LanWire.frame(c.raw,ch.in,LanWire.HELLO_MAX,LanWire.AUTH_MS);
            if(d.readUnsignedByte()!=LanWire.HELLO || d.readInt()!=LanWire.MAGIC || d.readUnsignedShort()!=LanWire.VERSION) {
                LanWire.writeFrame(ch.out,LanWire.code(LanWire.REJECT,LanWire.INCOMPATIBLE)); return;
            }
            String name=LanWire.name(LanWire.string(d,LanWire.NICK_BYTES));
            String pass=LanWire.password(LanWire.string(d,LanWire.PASS_BYTES)); LanWire.end(d);
            int refusal;
            synchronized(this) { refusal=admit(c,name,pass); }
            if(refusal!=0) { LanWire.writeFrame(ch.out,LanWire.code(LanWire.REJECT,refusal)); return; }
            LanWire.launch("host-output-"+c.human.id,()->{
                try { ch.writeLoop(); }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); }
                catch(IOException | RuntimeException e) { /* disconnected */ }
                finally { drop(c); }
            });
            for(;;) {
                DataInputStream command=LanWire.frame(c.raw,ch.in,LanWire.COMMAND_MAX,LanWire.IDLE_MS);
                long now=System.nanoTime(); if(!c.frames.take(now)) throw LanWire.invalid();
                int type=command.readUnsignedByte();
                if(type==LanWire.PING) { LanWire.end(command); c.heard=now; continue; }
                LanCommand request=LanCommand.read(type,command);
                synchronized(this) {
                    if(closed || c.closing || c.overflow || !c.human.connected) return;
                    c.heard=now; enqueue(c.human,request,now);
                }
            }
        } catch(IOException | RuntimeException e) { /* malformed, rejected or lost: never admit/restart a seat */ }
        finally { drop(c); }
    }
    /** Called with room lock. Nothing is disclosed apart from refusal prior to successful auth. */
    private int admit(Conn c,String name,String pass) {
        if(closed || c.closing) return LanWire.CLOSED;
        long now=System.nanoTime();
        if(now-c.born>=LanWire.AUTH_MS*1000000L) return LanWire.BUSY;
        Attempts a=origin(c.raw.getInetAddress());
        if(a.blocked(now)) return LanWire.BUSY;
        if(password!=null && !MessageDigest.isEqual(password,pass.getBytes(StandardCharsets.UTF_8))) {
            if(a.failures==0) a.first=now;
            a.failures++; return LanWire.WRONG_PASSWORD;
        }
        if(arena!=null) return LanWire.IN_MATCH;
        if(seats.size()>=MAX_PLAYERS) return LanWire.FULL;
        if(serial>=65535) return LanWire.IDS_EXHAUSTED;
        Human h=new Human(++serial,name,c); c.human=h; c.heard=now; seats.put(h.id,h);
        publishRoom(c); return 0;
    }
    synchronized void localCommand(LanCommand c) {
        if(!closed) enqueue(seats.get(1),c,System.nanoTime());
    }
    private void enqueue(Human h,LanCommand c,long now) {
        if(c.kind==LanWire.SAY && !h.chat.take(now)) { rateNotice(h,LanWire.MESSAGES_FAST,now); return; }
        if(c.kind!=LanWire.INPUT && c.kind!=LanWire.SAY && !h.controls.take(now)) { rateNotice(h,LanWire.BUSY,now); return; }
        if(h.commands.size()>=COMMAND_BACKLOG) {
            if(h.conn!=null) h.conn.overflow=true; else rateNotice(h,LanWire.BUSY,now);
            return;
        }
        h.commands.addLast(c);
    }
    private void rateNotice(Human h,int code,long now) {
        if(h.lastRateNotice==0 || now-h.lastRateNotice>1000000000L) {
            h.lastRateNotice=now; notice(h,code);
        }
    }
    private void notice(Human h,int code) {
        if(h.conn==null) host.notice(LanWire.reason(code));
        else offer(h,LanWire.code(LanWire.NOTICE,code),false);
    }
    private void offer(Human h,byte[] packet,boolean replaceable) {
        if(h.connected && !h.conn.closing && !h.conn.wire.offer(packet,replaceable)) h.conn.overflow=true;
    }
    private LanRoomState state() {
        List<LanRoomState.Member> all=new ArrayList<LanRoomState.Member>(seats.size());
        for(Human h:seats.values()) all.add(new LanRoomState.Member(h.id,h.name,h.team,h.ready,h.connected));
        return new LanRoomState(map,mode,capture,1,generation,arena!=null&&!finished,finished,all);
    }
    /** Room and chat changes use reliable FIFO publication, including every team switch. */
    private void publishRoom(final Conn joining) {
        LanRoomState r=state(); host.receiveRoom(r);
        byte[] room=encode(LanWire.ROOM,out->r.write(out));
        for(Human h:seats.values()) {
            if(h.conn==null || !h.connected) continue;
            if(h.conn==joining) {
                byte[] welcome=encode(LanWire.WELCOME,out->{
                    out.writeInt(LanWire.MAGIC); out.writeShort(LanWire.VERSION); out.writeShort(h.id); r.write(out);
                });
                offer(h,welcome,false);
            } else offer(h,room,false);
        }
    }
    private void say(Human sender,LanCommand c) {
        if(c.flag && (sender.team<0 || sender.team!=c.arg)) { notice(sender,LanWire.NEED_TEAM); return; }
        for(Human dest:seats.values()) {
            if(!dest.connected || (c.flag && dest.team!=sender.team)) continue;
            LanChatLine line=new LanChatLine(++dest.chatSeq,sender.id,sender.name,sender.team,c.flag,c.text);
            if(dest.conn==null) host.receiveLine(line);
            else offer(dest,encode(LanWire.LINE,out->line.write(out)),false);
        }
    }
    private void handle(Human h,LanCommand c) {
        switch(c.kind) {
            case LanWire.SAY: say(h,c); break;
            case LanWire.TEAM:
                if(arena!=null) { notice(h,LanWire.IN_MATCH); break; }
                if(h.team!=c.arg) { h.team=c.arg; h.ready=false; publishRoom(null); }
                break;
            case LanWire.READY:
                if(arena!=null) { notice(h,LanWire.IN_MATCH); break; }
                if(h.team<0 && c.flag) { notice(h,LanWire.NEED_TEAM); break; }
                if(h.ready!=c.flag) { h.ready=c.flag; publishRoom(null); }
                break;
            case LanWire.START:
                if(h.id!=1) { notice(h,LanWire.NOT_HOST); break; }
                if(arena!=null) { notice(h,LanWire.IN_MATCH); break; }
                if(!state().canStart()) { notice(h,LanWire.NEED_READY); break; }
                if(generation==Integer.MAX_VALUE) { notice(h,LanWire.IDS_EXHAUSTED); break; }
                List<LanArena.Seat> roster=new ArrayList<LanArena.Seat>(seats.size());
                for(Human p:seats.values()) { roster.add(new LanArena.Seat(p.id,p.name,p.team)); p.lastInput=-1; }
                arena=new LanArena(map,mode,capture,roster); generation++; frame=0; finished=false;
                publishRoom(null); publishSnapshot(); break;
            case LanWire.INPUT:
                if(arena!=null && !finished && c.arg==generation && c.input.seq>=0 && c.input.seq>h.lastInput) {
                    h.lastInput=c.input.seq; arena.input(h.id,c.input);
                }
                break;
            case LanWire.LOBBY:
                if(h.id!=1) { notice(h,LanWire.NOT_HOST); break; }
                if(arena==null || !finished) { notice(h,LanWire.NOT_FINISHED); break; }
                arena=null; finished=false;
                for(Iterator<Human> it=seats.values().iterator();it.hasNext();) {
                    Human m=it.next(); if(!m.connected) it.remove(); else { m.ready=false; m.lastInput=-1; }
                }
                publishRoom(null); break;
            default: throw new IllegalStateException("Unexpected LAN intent");
        }
    }
    /** If this enters the result phase, this final (nonreplaceable) score precedes ROOM.finished in every FIFO. */
    private boolean publishSnapshot() {
        LanArena.Snap snap=arena.snapshot(); boolean changed=!finished && snap.finished;
        if(snap.finished) finished=true;
        host.receiveSnap(generation,snap);
        final int gen=generation;
        byte[] bytes=encode(LanWire.SNAP,out->{ out.writeInt(gen); snap.write(out); });
        for(Human h:seats.values()) if(h.conn!=null && h.connected) offer(h,bytes,!snap.finished);
        return changed;
    }
    private void tickLoop() {
        try {
            long next=System.nanoTime();
            while(!closed) {
                long now=System.nanoTime(),left=next-now;
                if(left>0) { Thread.sleep(left/1000000L,(int)(left%1000000L)); continue; }
                synchronized(this) {
                    if(closed) return;
                    for(Conn c:new ArrayList<Conn>(connections)) {
                        if(c.closing) continue;
                        if(c.overflow || (c.human==null && now-c.born>=LanWire.AUTH_MS*1000000L) ||
                                (c.human!=null && (now-c.heard>LanWire.IDLE_MS*1000000L || c.wire.stalled(now)))) disconnect(c);
                    }
                    Human[] people=seats.values().toArray(new Human[seats.size()]);
                    for(int i=0;i<COMMANDS_PER_STEP;i++) {
                        boolean more=false;
                        for(Human h:people) if(h.connected && !h.commands.isEmpty()) {
                            more=true; handle(h,h.commands.removeFirst());
                        }
                        if(!more) break;
                    }
                    if(arena!=null && !finished) {
                        arena.step(1f/30f); frame++;
                        if((frame&1)==0 && publishSnapshot()) publishRoom(null);
                    }
                }
                next+=STEP_NS;
                // Do not turn a sleeping Android process into a burst of unbounded catch-up ticks.
                if(System.nanoTime()-next>STEP_NS*3) next=System.nanoTime()+STEP_NS;
            }
        } catch(InterruptedException e) { Thread.currentThread().interrupt(); if(!closed) shutdown("Игровой цикл ведущего остановлен."); }
        catch(RuntimeException e) { if(!closed) shutdown("Ведущий не смог продолжить сетевой матч."); }
    }
    private synchronized void drop(Conn c) { disconnect(c); }
    private void disconnect(final Conn c) {
        if(c.closing) return; c.closing=true;
        if(c.wire!=null) c.wire.stop();
        // Keep the reservation until socket.close completes, bounding release work as well as running handshakes.
        LanWire.launch("host-release",()->{
            try { LanWire.close(c.raw); }
            finally { synchronized(LanHub.this) { connections.remove(c); } }
        });
        Human h=c.human;
        if(h==null || !h.connected || closed) return;
        h.connected=false; h.ready=false; h.commands.clear();
        if(arena==null) seats.remove(h.id);
        else { arena.disconnected(h.id); publishSnapshot(); }
        publishRoom(null);
    }
    private void shutdown(String why) {
        synchronized(this) {
            if(closed) return; closed=true; host.end(why);
            for(Conn c:new ArrayList<Conn>(connections)) disconnect(c);
            if(password!=null) Arrays.fill(password,(byte)0);
            origins.clear(); seats.clear(); arena=null;
        }
        LanWire.close(listener); // unblocks accept; no joins or remote traffic on the calling thread
    }
    @Override public void close() { shutdown("Вы закрыли комнату."); }
}
