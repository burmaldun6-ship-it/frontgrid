package com.dotstudio.frontgrid;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/** Sequence is per recipient: gaps do not disclose the existence of another team's messages. */
public final class LanChatLine {
    public final long seq;
    public final int from, team;
    public final String name, text;
    public final boolean teamOnly;
    LanChatLine(long seq, int from, String name, int team, boolean teamOnly, String text) {
        this.seq=seq; this.from=from; this.name=name; this.team=team; this.teamOnly=teamOnly; this.text=text;
    }
    void write(DataOutput out) throws IOException {
        out.writeLong(seq); out.writeShort(from); out.writeByte(team); out.writeBoolean(teamOnly);
        LanWire.string(out,name,LanWire.NICK_BYTES); LanWire.string(out,text,LanWire.CHAT_BYTES);
    }
    static LanChatLine read(DataInput in) throws IOException {
        long seq=in.readLong(); int from=in.readUnsignedShort(), team=in.readByte(); boolean privateLine=LanWire.bool(in);
        String name=LanWire.name(LanWire.string(in,LanWire.NICK_BYTES));
        String text=LanWire.text(LanWire.string(in,LanWire.CHAT_BYTES));
        if(seq<=0 || from==0 || team < -1 || team>1 || (privateLine && team<0)) throw LanWire.invalid();
        return new LanChatLine(seq,from,name,team,privateLine,text);
    }
}
