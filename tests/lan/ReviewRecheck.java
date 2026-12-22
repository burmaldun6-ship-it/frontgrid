package com.dotstudio.frontgrid;

import java.net.ServerSocket;
import javax.net.ssl.SSLException;

/** RC1's reviewer used an action queued at display time and executed after the old
 * team's change was confirmed. Retest that exact journey through the production draft. */
public final class ReviewRecheck {
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
    static boolean has(LanPeer p,String s){return NetworkRoomTest.has(p,s);}
    public static void main(String[] args)throws Exception{
        try(ServerSocket s=NetworkRoomTest.listener();LanHub room=new LanHub(s,null,0,1,18,"Хост");
            LanPeer a=NetworkRoomTest.join(room,"Гость",null);LanPeer b=NetworkRoomTest.join(room,"Гость",null);
            LanPeer c=NetworkRoomTest.join(room,"Гость",null)){
            LanPeer h=room.hostPeer();h.team(0);a.team(0);b.team(1);c.team(1);
            NetworkRoomTest.await(()->LanChatDraft.myTeam(a)==0&&LanChatDraft.myTeam(b)==1&&a.room().member(c.selfId()).team==1,"teams");
            LanChatDraft d=new LanChatDraft();d.select(0);d.text="только красным";
            LanChatDraft.Out out=d.begin(a,1000);ok(out!=null&&out.audience==0&&d.waiting()&&!d.text.isEmpty(),"UI captures displayed team; enqueue alone doesn't erase");
            a.team(1);NetworkRoomTest.await(()->LanChatDraft.myTeam(a)==1,"switch published");
            ok(!a.sayTo(out.audience,out.text),"delayed command denied, destination is still red");
            a.sayTo(-1,"барьер");
            for(LanPeer p:new LanPeer[]{h,a,b,c}){NetworkRoomTest.await(()->has(p,"барьер"),"barrier");ok(!has(p,d.text),"no recipient got rejected message");}
            d.poll(a,2000);ok(!d.waiting()&&d.audience==0&&d.text.equals("только красным")&&d.begin(a,2001)==null,"draft survives refusal until manual recipient choice");
            d.select(1);LanChatDraft.Out okSend=d.begin(a,2500);ok(okSend!=null&&a.sayTo(okSend.audience,okSend.text),"conscious new audience");
            NetworkRoomTest.await(()->has(a,okSend.text)&&has(c,okSend.text),"confirmed by own echo and a teammate");d.poll(a,3000);
            ok(!d.waiting()&&d.text.isEmpty()&&!has(h,okSend.text),"draft cleared only after own confirmed delivery and red never sees");
            d.text="второе";LanChatDraft.Out two=d.begin(a,3500);d.text="редактирую уже другое";
            a.sayTo(two.audience,two.text);NetworkRoomTest.await(()->has(a,two.text),"second echo");d.poll(a,4000);
            ok(d.text.equals("редактирую уже другое"),"typing a new draft while pending preserved");
            System.out.println("PASS reviewer R2 journey: on-screen red bound before delay; change to blue rejects including at UI level, no delivery to either team, draft retained, only explicit recipient change permits send; own host echo clears only submitted text.");
        }
        String pre=LanScreens.explain(new SSLException("fixture"),false,false),
               joined=LanScreens.explain(new SSLException("fixture"),false,true),
               host=LanScreens.explain(new SSLException("fixture"),true,false);
        ok(pre.contains("Пароль не отправлен")&&!joined.contains("не отправлен")&&joined.contains("во время входа")&&!host.contains("Пароль не отправлен"),"accurate TLS status at all stages");
        System.out.println("PASS reviewer R6: certificate-stage TLS failure says password not sent; after JOIN may have begun, no such claim; host error has no credential claim.");
    }
}
