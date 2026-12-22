package com.dotstudio.frontgrid;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Player-facing view. Local host and remote guests use the same commands and the same authority.
 * join() is blocking and must run off the UI thread. Other public controls only enqueue work. */
public final class LanPeer implements java.io.Closeable {
    private static final int CHAT_HISTORY=80;
    private final int id;
    private final LanHub local;
    private final LanWire.Channel wire;
    private volatile LanRoomState room;
    private volatile LanArena.Snap snap;
    /** Live snapshots may reset as soon as the host opens the lobby. The last completed
     * board is separate; only this player decides when they have finished reading it. */
    public static final class Result {
        public final int generation;
        public final LanArena.Snap snap;
        Result(int id,LanArena.Snap snap){this.generation=id;this.snap=snap;}
    }
    private volatile Result completed;
    private int acknowledged;
    private volatile List<LanChatLine> lines=Collections.emptyList();
    private volatile boolean opened=true;
    private volatile String problem="";
    private volatile long noticeNumber;
    private long chatNumber;

    private LanPeer(int id,LanHub local,LanWire.Channel wire) { this.id=id; this.local=local; this.wire=wire; }
    static LanPeer forHost(LanHub hub) { return new LanPeer(1,hub,null); }

    /** connectedAndVerified is supplied by the Android LAN/TLS layer. It is consumed even on a failed join. */
    public static LanPeer join(final Socket connectedAndVerified,String nick,String password) throws IOException {
        if(connectedAndVerified==null) throw new IOException("Нет соединения с комнатой.");
        final AtomicBoolean joining=new AtomicBoolean(true);
        final Thread watchdog=LanWire.launch("join-deadline",()->{
            try {
                Thread.sleep(LanWire.AUTH_MS);
                if(joining.compareAndSet(true,false)) LanWire.close(connectedAndVerified);
            } catch(InterruptedException done) { /* joined or rejected */ }
        });
        boolean handedOff=false;
        try {
            if(!connectedAndVerified.isConnected() || connectedAndVerified.isClosed()) throw new IOException("Нет соединения с комнатой.");
            if(!(connectedAndVerified instanceof javax.net.ssl.SSLSocket) && !connectedAndVerified.getInetAddress().isLoopbackAddress())
                throw new IOException("Для игры по Wi-Fi необходимо проверенное соединение TLS.");
            final String name=LanWire.name(nick), pass=LanWire.password(password);
            LanWire.Channel channel=new LanWire.Channel(connectedAndVerified);
            LanWire.writeFrame(channel.out,LanWire.packet(LanWire.HELLO,out->{
                out.writeInt(LanWire.MAGIC); out.writeShort(LanWire.VERSION);
                LanWire.string(out,name,LanWire.NICK_BYTES); LanWire.string(out,pass,LanWire.PASS_BYTES);
            }));
            DataInputStream first=LanWire.frame(channel.socket,channel.in,LanWire.MAX_FRAME,LanWire.AUTH_MS);
            int kind=first.readUnsignedByte();
            if(kind==LanWire.REJECT) {
                int code=first.readUnsignedByte(); LanWire.end(first); throw new IOException(LanWire.reason(code));
            }
            if(kind!=LanWire.WELCOME || first.readInt()!=LanWire.MAGIC || first.readUnsignedShort()!=LanWire.VERSION)
                throw new IOException(LanWire.reason(LanWire.INCOMPATIBLE));
            int id=first.readUnsignedShort();
            LanRoomState state=LanRoomState.read(first); LanWire.end(first);
            if(id<=1 || state.member(id)==null || !state.member(id).connected || state.playing || state.finished) throw LanWire.invalid();
            if(!joining.compareAndSet(true,false)) throw new SocketTimeoutException("Ведущий не ответил вовремя.");
            LanPeer p=new LanPeer(id,null,channel); p.receiveRoom(state); handedOff=true;
            LanWire.launch("guest-output-"+id,()->p.writeLoop());
            LanWire.launch("guest-input-"+id,()->p.readLoop());
            return p;
        } catch(EOFException e) {
            throw new IOException("Ведущий закрыл соединение. Проверьте адрес, версию игры или попробуйте позже.",e);
        } catch(SocketTimeoutException e) {
            throw new IOException("Ведущий не ответил вовремя. Проверьте Wi-Fi и попробуйте снова.",e);
        } finally {
            joining.set(false); watchdog.interrupt();
            if(!handedOff) LanWire.close(connectedAndVerified);
        }
    }

    public int selfId() { return id; }
    public LanRoomState room() { return room; }
    public LanArena.Snap snap() { return snap; }
    public Result lastResult(){return completed;}
    public synchronized Result pendingResult(){return completed!=null&&completed.generation>acknowledged?completed:null;}
    public synchronized void acknowledgeResult(int generation){
        if(completed!=null&&completed.generation==generation)acknowledged=generation;
    }
    public List<LanChatLine> chat() { return lines; }
    /** Empty when normal. A nonempty error with open()==true is a recoverable, room-local notice. */
    public String error() { return problem; }
    public long noticeSeq() { return noticeNumber; }
    public synchronized void clearError() { if(opened) problem=""; }
    public boolean open() { return opened; }
    public void team(int team) {
        if(team < -1 || team>1) { notice(LanWire.reason(LanWire.NEED_TEAM)); return; }
        post(new LanCommand(LanWire.TEAM,team,false,null,null));
    }
    public void ready(boolean yes) { post(new LanCommand(LanWire.READY,0,yes,null,null)); }
    public void start() { post(new LanCommand(LanWire.START,0,false,null,null)); }
    public void returnLobby() { post(new LanCommand(LanWire.LOBBY,0,false,null,null)); }
    /** The caller captures audience where the user presses Send, never from a later room snapshot.
     * -1 is explicitly public. A stale squad must not become public or target a new squad. */
    public boolean sayTo(int audience,String value) {
        final String text;
        try{text=LanWire.text(value);}catch(IOException e){notice(e.getMessage());return false;}
        if(!opened)return false;
        LanRoomState r=room;LanRoomState.Member m=r==null?null:r.member(id);
        if(audience < -1 || audience>1 || (audience>=0 && (m==null||m.team!=audience))){
            notice("Команда изменилась. Выберите получателя заново.");return false;
        }
        post(new LanCommand(LanWire.SAY,audience,audience>=0,text,null));
        return true; // Enqueued, not a server receipt. The compose field clears only after our own echo.
    }
    public void input(LanArena.Input input) {
        LanRoomState r=room;
        if(input!=null && r!=null && r.playing) post(new LanCommand(LanWire.INPUT,r.round,false,null,input));
    }
    private void post(LanCommand c) {
        if(!opened) return;
        if(local!=null) { local.localCommand(c); return; }
        try {
            if(!wire.offer(c.encode(),false)) end("Связь с ведущим не успевает передавать команды. Войдите в комнату заново.");
        } catch(IOException e) { notice(LanWire.reason(LanWire.BAD_REQUEST)); }
    }
    @Override public void close() {
        if(local!=null) local.close(); else end("Вы вышли из комнаты.");
    }
    synchronized void notice(String message) { if(opened) { problem=message; noticeNumber++; } }
    synchronized void end(String message) {
        if(!opened) return;
        problem=message; noticeNumber++; lines=Collections.emptyList(); opened=false;
        if(wire!=null) { wire.stop(); LanWire.closeLater(wire.socket); }
    }
    synchronized void receiveRoom(LanRoomState next) {
        if(!opened) return;
        LanRoomState prev=room; LanRoomState.Member old=prev==null?null:prev.member(id), now=next.member(id);
        if(now==null) return;
        if(old!=null && old.team!=now.team) {
            List<LanChatLine> keep=new ArrayList<LanChatLine>();
            for(LanChatLine l:lines) if(!l.teamOnly) keep.add(l);
            lines=Collections.unmodifiableList(keep);
        }
        if(prev==null || prev.round!=next.round || (!next.playing && !next.finished)) snap=null;
        room=next;
    }
    synchronized void receiveSnap(int round,LanArena.Snap next) {
        LanRoomState r=room;
        if(opened && r!=null && r.round==round && (r.playing || r.finished)){
            snap=next;
            if(next.finished)completed=new Result(round,next);
        }
    }
    synchronized void receiveLine(LanChatLine line) {
        if(!opened || line.seq<=chatNumber) return;
        LanRoomState r=room; LanRoomState.Member self=r==null?null:r.member(id);
        if(self==null || (line.teamOnly && (self.team<0 || self.team!=line.team))) return;
        List<LanChatLine> copy=new ArrayList<LanChatLine>(Math.min(CHAT_HISTORY,lines.size()+1));
        for(int i=Math.max(0,lines.size()+1-CHAT_HISTORY);i<lines.size();i++) copy.add(lines.get(i));
        copy.add(line); chatNumber=line.seq; lines=Collections.unmodifiableList(copy);
    }
    private void writeLoop() {
        try { wire.writeLoop(); }
        catch(InterruptedException e) { Thread.currentThread().interrupt(); }
        catch(IOException | RuntimeException e) { /* socket loss */ }
        finally { end(LanWire.reason(LanWire.CLOSED)); }
    }
    private void readLoop() {
        String why=LanWire.reason(LanWire.CLOSED);
        try {
            while(opened) {
                DataInputStream d=LanWire.frame(wire.socket,wire.in,LanWire.MAX_FRAME,LanWire.IDLE_MS);
                if(wire.stalled(System.nanoTime())) throw new SocketTimeoutException();
                switch(d.readUnsignedByte()) {
                    case LanWire.ROOM:
                        LanRoomState r=LanRoomState.read(d); LanWire.end(d);
                        if(r.member(id)==null || !r.member(id).connected) throw LanWire.invalid();
                        receiveRoom(r); break;
                    case LanWire.SNAP:
                        int round=d.readInt(); LanArena.Snap value=LanArena.Snap.read(d); LanWire.end(d); receiveSnap(round,value); break;
                    case LanWire.LINE:
                        LanChatLine line=LanChatLine.read(d); LanWire.end(d); receiveLine(line); break;
                    case LanWire.NOTICE:
                        int code=d.readUnsignedByte(); LanWire.end(d); notice(LanWire.reason(code)); break;
                    case LanWire.PING:
                        LanWire.end(d); break;
                    default: throw LanWire.invalid();
                }
            }
        } catch(SocketTimeoutException e) { why="Нет ответа ведущего. Проверьте соединение по Wi-Fi."; }
        catch(IOException | RuntimeException e) { /* EOF, invalid packet, network loss */ }
        finally { end(why); }
    }
}
