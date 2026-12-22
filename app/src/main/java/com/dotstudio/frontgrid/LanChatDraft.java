package com.dotstudio.frontgrid;

import java.io.IOException;
import java.util.List;

/** Per-room, transient UI draft. A squad belongs to the displayed destination at the time
 * it is explicitly selected. Room publications and delayed workers may never retarget it. */
final class LanChatDraft {
    static final class Out {
        final int audience; final String text;
        Out(int audience,String text){this.audience=audience;this.text=text;}
    }
    int audience=-1; String text="",hint="";
    private Out pending; private long newest,notice,started;
    boolean waiting(){return pending!=null;}
    void select(int audience){
        if(pending==null&&audience>=-1&&audience<=1){this.audience=audience;hint="";}
    }
    static int myTeam(LanPeer p){
        LanRoomState r=p.room();LanRoomState.Member m=r==null?null:r.member(p.selfId());return m==null?-1:m.team;
    }
    Out begin(LanPeer p,long now){
        if(pending!=null)return null;
        if(!p.open()){hint="Соединение закрыто. Текст сохранён.";return null;}
        if(audience>=0&&myTeam(p)!=audience){hint=stale();return null;}
        final String body;try{body=LanWire.text(text);}catch(IOException ex){hint=ex.getMessage();return null;}
        List<LanChatLine> lines=p.chat();newest=lines.isEmpty()?0:lines.get(lines.size()-1).seq;
        notice=p.noticeSeq();started=now;hint="Ждём подтверждения хоста…";pending=new Out(audience,body);return pending;
    }
    void poll(LanPeer p,long now){
        if(pending==null)return;
        // Never erase drafts on local enqueue. A matching, self-authored echo is emitted by
        // the authority only after it accepts the exact destination. Editing meanwhile is safe.
        for(LanChatLine l:p.chat())if(l.seq>newest&&l.from==p.selfId()&&l.teamOnly==(pending.audience>=0)
                &&(!l.teamOnly||l.team==pending.audience)&&l.text.equals(pending.text)){
            if(text.trim().equals(pending.text))text="";
            pending=null;hint="";return;
        }
        if(pending.audience>=0&&myTeam(p)!=pending.audience){pending=null;hint=stale();return;}
        if(!p.open()||p.noticeSeq()!=notice||now-started>=12000){
            pending=null;hint="Нет подтверждения доставки. Черновик сохранён.";return;
        }
    }
    static String stale(){return "Команда изменилась. Черновик сохранён. Выберите получателя заново.";}
}
