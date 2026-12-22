package com.dotstudio.frontgrid;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Iterator;

/** Length-framed, versioned game protocol inside a socket already selected by the LAN adapter.
 * This class does not resolve addresses, connect anywhere, implement TLS or choose a network. */
final class LanWire {
    static final int MAGIC=0x46524738, VERSION=1;
    static final int HELLO=1, WELCOME=2, REJECT=3, ROOM=4, SNAP=5, LINE=6, NOTICE=7, PING=8;
    static final int TEAM=16, READY=17, START=18, SAY=19, INPUT=20, LOBBY=21;
    static final int WRONG_PASSWORD=1, FULL=2, IN_MATCH=3, INCOMPATIBLE=4, BAD_REQUEST=5,
            NOT_HOST=6, NEED_READY=7, NEED_TEAM=8, BUSY=9, MESSAGES_FAST=10, CLOSED=11,
            NOT_FINISHED=12, IDS_EXHAUSTED=13, BAD_NAME=14, BAD_TEXT=15, BAD_PASS_LENGTH=16;
    static final int MAX_FRAME=32768, HELLO_MAX=320, COMMAND_MAX=768, NICK_BYTES=96, CHAT_BYTES=640, PASS_BYTES=128;
    static final int AUTH_MS=6500, IDLE_MS=11000, WRITE_MS=8500, HEARTBEAT_MS=1800, QUEUE_LIMIT=64;
    static final byte[] BEAT={(byte)PING};
    private LanWire() {}
    static String reason(int code) {
        switch(code) {
            case WRONG_PASSWORD: return "Неверный пароль комнаты.";
            case FULL: return "Комната заполнена (4 из 4).";
            case IN_MATCH: return "Матч уже начался. Дождитесь возвращения в лобби.";
            case INCOMPATIBLE: return "Версии сетевой игры не совпадают. Установите одинаковый APK.";
            case NOT_HOST: return "Только ведущий управляет матчем.";
            case NEED_READY: return "Для старта выберите обе команды и дождитесь готовности всех игроков.";
            case NEED_TEAM: return "Сначала выберите красную или синюю команду.";
            case BUSY: return "Слишком много запросов. Попробуйте чуть позже.";
            case MESSAGES_FAST: return "Сообщения отправляются слишком часто.";
            case CLOSED: return "Ведущий закрыл комнату или связь по Wi-Fi потеряна.";
            case NOT_FINISHED: return "Вернуться в лобби можно после завершения матча.";
            case IDS_EXHAUSTED: return "Создайте новую комнату: исчерпан лимит подключений за эту сессию.";
            case BAD_NAME: return "Ник: от 1 до 24 символов в одну строку.";
            case BAD_TEXT: return "Сообщение: от 1 до 160 символов в одну строку.";
            case BAD_PASS_LENGTH: return "Пароль слишком длинный или содержит недопустимые символы.";
            default: return "Некорректное сетевое сообщение.";
        }
    }
    static IOException invalid() { return new IOException(reason(BAD_REQUEST)); }
    static boolean bool(DataInput in) throws IOException {
        int b=in.readUnsignedByte(); if(b>1) throw invalid(); return b==1;
    }
    static void string(DataOutput out, String value, int maxBytes) throws IOException {
        if(value==null || value.length()>maxBytes) throw invalid();
        byte[] bytes=value.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>maxBytes) throw invalid();
        out.writeShort(bytes.length); out.write(bytes);
    }
    static String string(DataInput in, int maxBytes) throws IOException {
        int n=in.readUnsignedShort(); if(n>maxBytes) throw invalid();
        byte[] bytes=new byte[n]; in.readFully(bytes);
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch(CharacterCodingException e) { throw invalid(); }
    }
    static String name(String value) throws IOException { return display(value,24,BAD_NAME); }
    static String text(String value) throws IOException { return display(value,160,BAD_TEXT); }
    private static String display(String value, int limit, int error) throws IOException {
        if(value==null || value.length()>limit*2) throw new IOException(reason(error));
        String s=value.trim(); boolean visible=false; int count=0;
        for(int i=0;i<value.length();) {
            int cp=value.codePointAt(i); i+=Character.charCount(cp);
            int kind=Character.getType(cp);
            if(Character.isISOControl(cp) || kind==Character.SURROGATE || kind==Character.LINE_SEPARATOR ||
                    kind==Character.PARAGRAPH_SEPARATOR || kind==Character.FORMAT)
                throw new IOException(reason(error));
        }
        for(int i=0;i<s.length();) {
            int cp=s.codePointAt(i); i+=Character.charCount(cp); count++;
            if(!Character.isWhitespace(cp) && !Character.isSpaceChar(cp) && Character.getType(cp)!=Character.FORMAT) visible=true;
        }
        if(!visible || count>limit) throw new IOException(reason(error));
        return s;
    }
    static String password(String value) throws IOException {
        if(value==null) return "";
        if(value.length()>PASS_BYTES || value.getBytes(StandardCharsets.UTF_8).length>PASS_BYTES) throw new IOException(reason(BAD_PASS_LENGTH));
        for(int i=0;i<value.length();) {
            int cp=value.codePointAt(i); i+=Character.charCount(cp);
            if(Character.getType(cp)==Character.SURROGATE || Character.isISOControl(cp)) throw new IOException(reason(BAD_PASS_LENGTH));
        }
        return value;
    }
    interface Body { void write(DataOutputStream out) throws IOException; }
    static byte[] packet(int kind, Body body) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream(96); DataOutputStream d=new DataOutputStream(bytes);
        d.writeByte(kind); if(body!=null) body.write(d); d.flush();
        if(bytes.size()>MAX_FRAME) throw invalid();
        return bytes.toByteArray();
    }
    static byte[] code(int kind,int code) { return new byte[]{(byte)kind,(byte)code}; }
    static void end(DataInputStream d) throws IOException { if(d.available()!=0) throw invalid(); }
    static void writeFrame(DataOutputStream out, byte[] payload) throws IOException {
        if(payload.length<1 || payload.length>MAX_FRAME) throw invalid();
        out.writeInt(payload.length); out.write(payload); out.flush();
    }
    static DataInputStream frame(Socket socket, InputStream in, int limit, int timeoutMs) throws IOException {
        long deadline=System.nanoTime()+timeoutMs*1000000L;
        byte[] header=new byte[4]; exact(socket,in,header,deadline);
        int n=((header[0]&255)<<24)|((header[1]&255)<<16)|((header[2]&255)<<8)|(header[3]&255);
        if(n<1 || n>limit) throw invalid();
        byte[] payload=new byte[n]; exact(socket,in,payload,deadline);
        return new DataInputStream(new ByteArrayInputStream(payload));
    }
    private static void exact(Socket socket, InputStream in, byte[] data, long deadline) throws IOException {
        int pos=0;
        while(pos<data.length) {
            long left=deadline-System.nanoTime(); if(left<=0) throw new SocketTimeoutException("LAN timeout");
            int ms=(int)Math.max(1,(left+999999L)/1000000L);
            if(socket.getSoTimeout()!=ms) socket.setSoTimeout(ms);
            int n=in.read(data,pos,data.length-pos); if(n<0) throw new EOFException();
            pos+=n;
        }
        if(System.nanoTime()>deadline) throw new SocketTimeoutException("LAN timeout");
    }
    static Thread launch(String name,Runnable r) {
        Thread t=new Thread(r,"Frontgrid-LAN-"+name); t.setDaemon(true); t.start(); return t;
    }
    static void close(Closeable c) {
        if(c!=null) try { c.close(); } catch(IOException | RuntimeException ignored) {}
    }
    static void closeLater(final Socket s) {
        // SSL close may perform I/O. Never call it while holding the room lock, or from the Android UI.
        if(s!=null) launch("release",new Runnable(){ public void run(){ close(s); }});
    }
    /** At most one unsent replaceable snapshot. Reliable phase, final score, chat and input stay in order. */
    static final class Channel {
        final Socket socket; final InputStream in; final DataOutputStream out;
        final ArrayDeque<Item> queue=new ArrayDeque<Item>();
        private boolean stopped;
        volatile long writingSince;
        Channel(Socket s) throws IOException {
            socket=s; s.setTcpNoDelay(true); s.setSoTimeout(AUTH_MS);
            in=new BufferedInputStream(s.getInputStream(),4096);
            OutputStream stream=s.getOutputStream(); out=new DataOutputStream(new BufferedOutputStream(stream,4096));
        }
        private static final class Item {
            final byte[] bytes; final boolean replaceable;
            Item(byte[] b,boolean r) { bytes=b; replaceable=r; }
        }
        synchronized boolean offer(byte[] bytes, boolean replaceable) {
            if(stopped) return false;
            if(replaceable) {
                for(Iterator<Item> it=queue.iterator();it.hasNext();) {
                    if(it.next().replaceable) { it.remove(); break; }
                }
            }
            if(queue.size()>=QUEUE_LIMIT) return replaceable;
            queue.addLast(new Item(bytes,replaceable)); notifyAll(); return true;
        }
        synchronized void stop() { stopped=true; queue.clear(); notifyAll(); }
        private synchronized byte[] next() throws InterruptedException {
            long deadline=System.nanoTime()+HEARTBEAT_MS*1000000L;
            while(!stopped && queue.isEmpty()) {
                long rest=deadline-System.nanoTime(); if(rest<=0) return BEAT;
                wait(Math.max(1,(rest+999999L)/1000000L));
            }
            return stopped?null:queue.removeFirst().bytes;
        }
        void writeLoop() throws IOException,InterruptedException {
            for(;;) {
                byte[] p=next(); if(p==null) return;
                writingSince=System.nanoTime();
                try { writeFrame(out,p); } finally { writingSince=0; }
            }
        }
        boolean stalled(long now) {
            long begin=writingSince; return begin!=0 && now-begin>WRITE_MS*1000000L;
        }
    }
    static final class Rate {
        final double capacity,perSecond; double tokens; long last=System.nanoTime();
        Rate(double perSecond,double capacity) { this.capacity=capacity; this.perSecond=perSecond; tokens=capacity; }
        boolean take(long now) {
            tokens=Math.min(capacity,tokens+Math.max(0,now-last)*perSecond/1.0e9); last=now;
            if(tokens<1) return false; tokens-=1; return true;
        }
    }
}

/** Only intents can travel upstream. There is deliberately no field for author ID, damage, score, or position. */
final class LanCommand {
    final int kind, arg; final boolean flag; final String text; final LanArena.Input input;
    LanCommand(int kind,int arg,boolean flag,String text,LanArena.Input input) {
        this.kind=kind; this.arg=arg; this.flag=flag; this.text=text; this.input=input;
    }
    byte[] encode() throws IOException {
        return LanWire.packet(kind,out->{
            switch(kind) {
                case LanWire.TEAM: out.writeByte(arg); break;
                case LanWire.READY: out.writeBoolean(flag); break;
                case LanWire.START: case LanWire.LOBBY: break;
                case LanWire.SAY:
                    out.writeBoolean(flag); out.writeByte(arg); LanWire.string(out,text,LanWire.CHAT_BYTES); break;
                case LanWire.INPUT: out.writeInt(arg); input.write(out); break;
                default: throw LanWire.invalid();
            }
        });
    }
    static LanCommand read(int kind,DataInputStream in) throws IOException {
        int arg=0; boolean flag=false; String text=null; LanArena.Input input=null;
        switch(kind) {
            case LanWire.TEAM:
                arg=in.readByte(); if(arg < -1 || arg>1) throw LanWire.invalid(); break;
            case LanWire.READY: flag=LanWire.bool(in); break;
            case LanWire.START: case LanWire.LOBBY: break;
            case LanWire.SAY:
                flag=LanWire.bool(in); arg=in.readByte();
                if(arg < -1 || arg>1 || (!flag && arg!=-1)) throw LanWire.invalid();
                text=LanWire.text(LanWire.string(in,LanWire.CHAT_BYTES)); break;
            case LanWire.INPUT:
                arg=in.readInt(); if(arg<0) throw LanWire.invalid(); input=LanArena.Input.read(in); break;
            default: throw LanWire.invalid();
        }
        LanWire.end(in);
        return new LanCommand(kind,arg,flag,text,input);
    }
}
