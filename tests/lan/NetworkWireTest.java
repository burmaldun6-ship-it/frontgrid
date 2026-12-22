package com.dotstudio.frontgrid;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Codec negatives are in-memory fixtures. The isolated-room traffic below exercises only this test's listeners. */
public final class NetworkWireTest {
    private static void must(boolean yes,String label){ NetworkRoomTest.check(yes,label); }
    private static void fails(NetworkRoomTest.Io job) throws Exception { NetworkRoomTest.rejected(job,""); }
    private static DataInputStream input(byte[] b) { return new DataInputStream(new ByteArrayInputStream(b)); }
    static void bounds() throws Exception {
        try(Socket options=new Socket()) {
            fails(()->LanWire.frame(options,new ByteArrayInputStream(new byte[]{-1,-1,-1,-1}),LanWire.MAX_FRAME,1000));
            fails(()->LanWire.frame(options,new ByteArrayInputStream(new byte[]{0,1,0,0}),LanWire.MAX_FRAME,1000));
            fails(()->LanWire.frame(options,new ByteArrayInputStream(new byte[]{0,0,0,0}),LanWire.MAX_FRAME,1000));
            fails(()->LanWire.frame(options,new ByteArrayInputStream(new byte[]{0,0,0,4,5,0}),LanWire.MAX_FRAME,1000));
        }
        fails(()->LanWire.string(input(new byte[]{0,2,(byte)0xC3,0x28}),96)); // malformed UTF-8
        fails(()->LanWire.string(input(new byte[]{0,99}),96)); // oversized string, no allocation/read
        fails(()->LanWire.name("1234567890123456789012345")); fails(()->LanWire.name("a\u202eb"));
        fails(()->LanWire.text("abc\ndef")); fails(()->LanWire.text("   "));
        StringBuilder text=new StringBuilder(); for(int i=0;i<160;i++) text.appendCodePoint(0x1f642);
        must(LanWire.text(text.toString()).equals(text.toString()),"160 full UTF-8 characters");
        text.append("x"); fails(()->LanWire.text(text.toString()));
        fails(()->LanCommand.read(LanWire.TEAM,input(new byte[]{3})));
        fails(()->LanCommand.read(LanWire.READY,input(new byte[]{2})));
        fails(()->LanCommand.read(LanWire.START,input(new byte[]{1}))); // no trailing fields
        fails(()->LanCommand.read(LanWire.SNAP,input(new byte[]{0}))); // upstream never accepts a snapshot
        fails(()->LanCommand.read(LanWire.SAY,input(new byte[]{1,3,0,1,65})));
        fails(()->LanCommand.read(LanWire.INPUT,input(new byte[5]))); // truncated command
        try(ServerSocket s=NetworkRoomTest.listener();Socket sending=NetworkRoomTest.socket(s.getLocalPort());Socket receiving=s.accept()) {
            LanWire.Channel ch=new LanWire.Channel(sending);
            for(int i=0;i<200;i++) must(ch.offer(new byte[]{5,(byte)i},true),"fresh snapshot");
            must(ch.queue.size()==1,"only the last unsent snapshot occupies the outbox");
            for(int i=0;i<LanWire.QUEUE_LIMIT-1;i++) must(ch.offer(new byte[]{6,(byte)i},false),"reliable queue");
            must(!ch.offer(new byte[]{6,99},false),"overflow reported, never unbounded");
            must(ch.queue.size()==LanWire.QUEUE_LIMIT,"queue bound");
            ch.stop(); must(!ch.offer(LanWire.BEAT,false)&&ch.queue.isEmpty(),"closed queue");
        }
    }

    /** Reads the wire directly, deliberately not using LanPeer's private-message display filter. */
    static final class Observer implements AutoCloseable {
        final Socket raw; final LanWire.Channel ch; final int id;
        Observer(int port) throws Exception {
            raw=NetworkRoomTest.socket(port); ch=new LanWire.Channel(raw);
            LanWire.writeFrame(ch.out,LanWire.packet(LanWire.HELLO,out->{
                out.writeInt(LanWire.MAGIC);out.writeShort(LanWire.VERSION);LanWire.string(out,"Читатель",96);LanWire.string(out,"",128);
            }));
            DataInputStream d=LanWire.frame(raw,ch.in,LanWire.MAX_FRAME,3000);
            must(d.readUnsignedByte()==LanWire.WELCOME&&d.readInt()==LanWire.MAGIC&&d.readUnsignedShort()==LanWire.VERSION,"observer admitted");
            id=d.readUnsignedShort();LanRoomState r=LanRoomState.read(d);LanWire.end(d);
            must(r.member(id).team==-1,"unselected observer");
        }
        void send(LanCommand c) throws IOException { LanWire.writeFrame(ch.out,c.encode()); }
        List<LanChatLine> readThrough(String marker) throws Exception {
            List<LanChatLine> seen=new ArrayList<LanChatLine>();
            long end=System.nanoTime()+3500000000L;
            while(System.nanoTime()<end) {
                DataInputStream d=LanWire.frame(raw,ch.in,LanWire.MAX_FRAME,3000); int k=d.readUnsignedByte();
                if(k==LanWire.LINE) {
                    LanChatLine l=LanChatLine.read(d); LanWire.end(d); seen.add(l);
                    if(l.text.equals(marker))return seen;
                }
            }
            throw new AssertionError("Raw-wire marker not delivered");
        }
        public void close() throws IOException { raw.close(); }
    }

    static void wireIsolation() throws Exception {
        try(ServerSocket s=NetworkRoomTest.listener(); LanHub hub=new LanHub(s,null,2,1,18,"Ведущий");
            LanPeer friend=NetworkRoomTest.join(hub,"Союзник",null); Observer opponent=new Observer(hub.port())) {
            LanPeer host=hub.hostPeer(); host.team(0); friend.team(0);
            opponent.send(new LanCommand(LanWire.TEAM,1,false,null,null));
            NetworkRoomTest.await(()->host.room().member(opponent.id).team==1&&host.room().member(friend.selfId()).team==0&&host.room().member(1).team==0,"observer assigned blue");
            host.sayTo(0,"приватный текст красных"); host.sayTo(-1,"публичный маркер");
            List<LanChatLine> wire=opponent.readThrough("публичный маркер");
            must(wire.size()==1 && wire.get(0).seq==1 && !wire.get(0).teamOnly,"opponent's raw wire contains neither content nor seq gap");
            NetworkRoomTest.await(()->NetworkRoomTest.has(friend,"приватный текст красных"),"legitimate recipient got private text");
            // A stale composer from a previous team must never reroute private content to a new team.
            opponent.send(new LanCommand(LanWire.SAY,0,true,"черновик другой команды",null));
            opponent.send(new LanCommand(LanWire.SAY,-1,false,"барьер синего",null));
            wire=opponent.readThrough("барьер синего");must(wire.size()==1&&wire.get(0).seq==2,"no private echo for wrong team");
            NetworkRoomTest.await(()->NetworkRoomTest.has(host,"барьер синего")&&NetworkRoomTest.has(friend,"барьер синего"),"barrier delivered");
            must(!NetworkRoomTest.has(host,"черновик другой команды")&&!NetworkRoomTest.has(friend,"черновик другой команды"),"stale private text rejected, not global");
        }
    }
    static void handshakeAdmission() throws Exception {
        AtomicInteger seen=new AtomicInteger();
        try(ServerSocket s=NetworkRoomTest.listener(); LanHub hub=new LanHub(s,null,0,0,18,"Ведущий",incoming->seen.incrementAndGet()!=1)) {
            try(Socket refused=NetworkRoomTest.socket(hub.port())) {
                refused.setSoTimeout(2000); must(refused.getInputStream().read()==-1,"admission gate closes before protocol");
            }
            try(Socket silent=NetworkRoomTest.socket(hub.port());LanPeer good=NetworkRoomTest.join(hub,"Обычный игрок",null)) {
                must(good.open()&&hub.hostPeer().room().members.size()==2,"one pending handshake does not block other joins");
                long start=System.nanoTime();silent.setSoTimeout(LanWire.AUTH_MS+2200);
                must(silent.getInputStream().read()==-1,"absolute deadline releases a silent pending admission");
                long ms=(System.nanoTime()-start)/1000000L;
                must(ms>=LanWire.AUTH_MS-1500&&ms<=LanWire.AUTH_MS+2000,"handshake deadline measured: "+ms);
                must(good.open()&&hub.hostPeer().room().members.size()==2,"heartbeat keeps healthy authenticated guest alive");
            }
        }
        // An established guest that closes without a leave command is removed just the same.
        try(ServerSocket s=NetworkRoomTest.listener(); LanHub hub=new LanHub(s,null,0,0,18,"Ведущий")) {
            Observer raw=new Observer(hub.port()); int id=raw.id;raw.close();
            NetworkRoomTest.await(()->hub.hostPeer().room().member(id)==null,"unexpected EOF frees unattached lobby seat");
        }
        NetworkRoomTest.await(()->!NetworkRoomTest.livePeers(),"cleanup after admission tests");
    }
    public static void main(String[] args) throws Exception {
        bounds(); wireIsolation(); handshakeAdmission();
        System.out.println("PASS NetworkWireTest: strict byte/UTF-8/count/direction bounds, last-snapshot queue and reliable overflow, raw opponent stream contains no team message/sequence clue, stale team composer refused, pre-protocol admission and bounded silent handshake, clean EOF.");
    }
}
