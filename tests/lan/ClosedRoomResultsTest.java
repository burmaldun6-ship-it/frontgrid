package com.dotstudio.frontgrid;

import java.net.ServerSocket;

/** The real UI loss decision on terminal peer snapshots. Includes a closed room, a
 * client-side drop, and losing a later match while an older successful result exists. */
public final class ClosedRoomResultsTest {
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);}
    static void start(LanPeer h,LanPeer g,LanPeer enemy)throws Exception{
        h.team(0);g.team(0);enemy.team(1);
        NetworkRoomTest.await(()->g.room().members.size()==3&&g.room().member(enemy.selfId()).team==1&&g.room().member(g.selfId()).team==0,"teams");
        h.ready(true);g.ready(true);enemy.ready(true);NetworkRoomTest.await(()->h.room().canStart(),"ready");
        h.start();NetworkRoomTest.await(()->g.room().playing&&g.snap()!=null,"actual match start");
    }
    static void scenario(int kind)throws Exception{
        try(ServerSocket s=NetworkRoomTest.listener();LanHub hub=new LanHub(s,null,0,1,18,"Хост");
            LanPeer g=NetworkRoomTest.join(hub,"Гость",null);LanPeer foe=NetworkRoomTest.join(hub,"Гость",null)){
            LanPeer h=hub.hostPeer();start(h,g,foe);int gen=g.room().round;
            if(kind==3){hub.close();NetworkRoomTest.await(()->!g.open(),"wire loss");ok(LanScreens.resultAtDisconnect(g)==null,"no completed result in any generation");return;}
            foe.close();NetworkRoomTest.await(()->g.lastResult()!=null&&h.room().finished,"final frame received");
            LanPeer.Result first=g.lastResult();
            if(kind==2){
                h.returnLobby();NetworkRoomTest.await(()->!g.room().playing&&!g.room().finished,"lobby reset");
                try(LanPeer next=NetworkRoomTest.join(hub,"Новый",null)){
                    start(h,g,next);ok(g.lastResult()==first&&g.room().round!=gen,"new match running with archive still present");
                    hub.close();NetworkRoomTest.await(()->!g.open(),"loss before new match final");
                    ok(LanScreens.resultAtDisconnect(g)==null,"previous board never called result of unfinished rematch");
                }
            }else{
                if(kind==0)hub.close();else g.close();
                NetworkRoomTest.await(()->!g.open(),"closed peer");
                LanPeer.Result board=LanScreens.resultAtDisconnect(g);
                ok(board!=null&&board.generation==gen&&board.snap.finished&&board.snap.winner==0&&board.snap.actors.length==3,"guest's locally readable exact final after close");
                LanArena.Actor own=board.snap.actor(g.selfId()),other=board.snap.actor(foe.selfId());
                ok(own!=null&&own.team==0&&own.kills==0&&own.damage==0&&other!=null&&other.deaths==0&&!other.connected,"individual final rows retained");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        for(int i=0;i<4;i++)scenario(i);
        System.out.println("PASS: actual game result then host closure and local disconnect both retain a readable generation-matched board; no result for a cut-off first game or an interrupted rematch with archived prior score.");
    }
}
