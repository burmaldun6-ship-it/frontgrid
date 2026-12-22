package com.dotstudio.frontgrid;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable lobby/phase publication. IDs identify connections, never nicknames or a team index. */
public final class LanRoomState {
    public final int map, mode, capture, hostId, round;
    public final boolean playing, finished;
    public final List<Member> members;
    public static final class Member {
        public final int id, team;
        public final String name;
        public final boolean ready, connected;
        Member(int id, String name, int team, boolean ready, boolean connected) {
            this.id=id; this.name=name; this.team=team; this.ready=ready; this.connected=connected;
        }
    }
    LanRoomState(int map, int mode, int capture, int hostId, int round,
                 boolean playing, boolean finished, List<Member> members) {
        this.map=map; this.mode=mode; this.capture=capture; this.hostId=hostId; this.round=round;
        this.playing=playing; this.finished=finished;
        this.members=Collections.unmodifiableList(new ArrayList<Member>(members));
    }
    /** Permanent within this room. Two default nicknames must remain distinguishable on every surface. */
    public static String playerLabel(int id,String name) { return "№"+id+" · "+name; }
    public Member member(int id) {
        for(Member m : members) if(m.id==id) return m;
        return null;
    }
    /** In this release every seated person plays; there are no auto-fill bots or waiting spectators. */
    public boolean canStart() {
        if(playing || finished || members.size()<2) return false;
        int teams=0;
        for(Member m : members) {
            if(!m.connected || !m.ready || (m.team!=0 && m.team!=1)) return false;
            teams|=1<<m.team;
        }
        return teams==3;
    }
    void write(DataOutput out) throws IOException {
        out.writeByte(map); out.writeByte(mode); out.writeByte(capture); out.writeShort(hostId);
        out.writeInt(round); out.writeByte(playing ? 1 : finished ? 2 : 0); out.writeByte(members.size());
        for(Member m:members) {
            out.writeShort(m.id); LanWire.string(out,m.name,LanWire.NICK_BYTES);
            out.writeByte(m.team); out.writeBoolean(m.ready); out.writeBoolean(m.connected);
        }
    }
    static LanRoomState read(DataInput in) throws IOException {
        int map=in.readUnsignedByte(), mode=in.readUnsignedByte(), capture=in.readUnsignedByte();
        int hostId=in.readUnsignedShort(), round=in.readInt(), phase=in.readUnsignedByte(), count=in.readUnsignedByte();
        if(map>=5 || mode>=3 || capture<8 || capture>45 || hostId!=1 || round<0 || phase>2 ||
                (phase!=0 && round==0) || count<1 || count>LanHub.MAX_PLAYERS) throw LanWire.invalid();
        List<Member> members=new ArrayList<Member>(count); boolean seenHost=false;
        for(int i=0;i<count;i++) {
            int id=in.readUnsignedShort(); String name=LanWire.name(LanWire.string(in,LanWire.NICK_BYTES));
            int team=in.readByte(); boolean ready=LanWire.bool(in), connected=LanWire.bool(in);
            if(id==0 || team < -1 || team>1 || (ready && team<0) || (phase==0 && !connected)) throw LanWire.invalid();
            for(Member m:members) if(m.id==id) throw LanWire.invalid();
            members.add(new Member(id,name,team,ready,connected));
            if(id==hostId && connected) seenHost=true;
        }
        if(!seenHost) throw LanWire.invalid();
        return new LanRoomState(map,mode,capture,hostId,round,phase==1,phase==2,members);
    }
}
