package com.dotstudio.frontgrid;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.opengl.GLSurfaceView;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** No Simulation instance here. Host and guests both convert snapshots to the ordinary GL
 * pipeline; a guest sends bounded control intents only and never locally awards HP or score. */
final class LanMatch implements WorldRenderer.FrameSource {
    final MainActivity activity; final Settings settings; final LanPeer peer;
    final LanMatchHud hud;
    private final FrameLayout root;
    private final GLSurfaceView gl;
    private final TextView chatButton;
    private final Choreographer choreo=Choreographer.getInstance();
    private final Sfx sfx;
    private final GameAudio.Mix mix=new GameAudio.Mix();
    private volatile Game.Frame frame;
    LanArena.Snap snap,previous;
    LanArena.Actor me;
    int watchId=-1;
    private final int matchGeneration;
    private int sequence=0,desiredSlot,pending,seenChat=-1,chatCountAtRead=-1;
    private long nextInput,receivedAt,previousAt,drawAt,chatAt;
    float lookYaw,lookPitch;
    private boolean running,paused,disposed,ending;
    // Match-owned windows. They must never survive the match or act on a later round.
    private AlertDialog loadoutDialog,exitDialog;
    private int loadoutRound=-1;
    private int renderWidth,renderHeight;private float renderScale=-1;
    LanMatch(MainActivity activity,Settings settings,LanPeer peer){
        this.activity=activity;this.settings=settings;this.peer=peer;
        LanRoomState initialRoom=peer.room();matchGeneration=initialRoom==null?-1:initialRoom.round;
        desiredSlot=Math.max(0,Math.min(Arsenal.ALL.length-1,settings.weaponIndex));
        sfx=new Sfx(activity);sfx.enabled(settings.sound);
        root=new FrameLayout(activity);root.setBackgroundColor(Color.rgb(13,23,29));
        gl=new GLSurfaceView(activity);gl.setEGLContextClientVersion(2);
        gl.setEGLConfigChooser(8,8,8,0,16,0);gl.setPreserveEGLContextOnPause(true);
        gl.setRenderer(new WorldRenderer(settings,this));gl.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        root.addView(gl,new FrameLayout.LayoutParams(-1,-1));
        hud=new LanMatchHud(activity,this);root.addView(hud,new FrameLayout.LayoutParams(-1,-1));
        chatButton=new TextView(activity);chatButton.setText("ЧАТ");chatButton.setTypeface(Typeface.DEFAULT_BOLD);
        chatButton.setTextColor(0xff9fdbc9);chatButton.setTextSize(13);chatButton.setGravity(Gravity.CENTER);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xcf101c22);bg.setStroke(dp(1),0xff55756f);bg.setCornerRadius(dp(7));
        chatButton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447fa599),bg,null));
        chatButton.setContentDescription("Чат матча");chatButton.setFocusable(false);
        chatButton.setOnClickListener(v->openChat());
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(54),dp(44),Gravity.TOP|Gravity.START);
        root.addView(chatButton,cp);
        // Keep accessible chat out of the central score and thumb pad even on a short phone.
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{
            if(r-l!=orr-ol||b-t!=ob-ot){
                FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)chatButton.getLayoutParams();
                int left=Math.min((r-l)/4,Math.max(dp(82),(int)((r-l)*.18f)));
                if(p.leftMargin!=left||p.topMargin!=dp(5)){p.leftMargin=left;p.topMargin=dp(5);chatButton.setLayoutParams(p);}
                scaleSurface();
            }
        });
    }
    private int dp(float v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    View view(){return root;}
    @Override public Game.Frame frame(){return frame;}
    boolean host(){return peer.selfId()==1;}
    void openChat(){stopInput();chatCountAtRead=seenChat;chatButton.setText("ЧАТ");activity.lanChat(peer);}
    void switchWatch(int direction){
        if(snap==null||me==null||me.alive)return;
        int n=0,from=-1;int[] ids=new int[snap.actors.length];
        for(LanArena.Actor a:snap.actors)if(a.connected&&a.alive&&a.team==me.team){
            if(watchId==a.id)from=n;ids[n++]=a.id;
        }
        if(n>0)watchId=ids[Math.floorMod((from<0?0:from)+direction,n)];
    }
    private boolean ownsLiveMatch(){
        if(disposed||ending||!running||!peer.open()||!activity.isCurrentLanMatch(this))return false;
        LanRoomState r=peer.room();
        return r!=null&&r.playing&&!r.finished&&r.round==matchGeneration;
    }
    private boolean canChoose(LanArena.Snap latest,int expectedRound){
        if(!ownsLiveMatch()||latest==null||latest.finished||latest.phase!=0||latest.round!=expectedRound)return false;
        LanArena.Actor mine=latest.actor(peer.selfId());
        return mine!=null&&mine.alive&&mine.connected;
    }
    private void dismissLoadout(){
        AlertDialog d=loadoutDialog;loadoutDialog=null;loadoutRound=-1;
        if(d!=null)d.dismiss();
    }
    private void dismissMatchDialogs(){
        dismissLoadout();
        AlertDialog d=exitDialog;exitDialog=null;if(d!=null)d.dismiss();
    }
    void selectLoadout(){
        LanArena.Snap latest=peer.snap();
        if(latest==null||loadoutDialog!=null||exitDialog!=null||!canChoose(latest,latest.round))return;
        final int forRound=latest.round;
        stopInput();String[] choices=new String[Arsenal.ALL.length];
        for(int i=0;i<choices.length;i++)choices[i]=Arsenal.ALL[i].name;
        AlertDialog d=new AlertDialog.Builder(activity).setTitle("Оружие на раунд").setSingleChoiceItems(choices,latest.actor(peer.selfId()).slot,(which,i)->{
            // The room may have advanced on the network thread since the last drawn frame.
            if(which==loadoutDialog&&i>=0&&i<choices.length&&canChoose(peer.snap(),forRound)){
                desiredSlot=i;nextInput=0;
                android.widget.Toast.makeText(activity,"Выбрано: "+choices[i],android.widget.Toast.LENGTH_SHORT).show();
            }
            which.dismiss();
        }).setNegativeButton("Назад",null).create();
        loadoutDialog=d;loadoutRound=forRound;
        d.setOnDismissListener(which->{if(loadoutDialog==which){loadoutDialog=null;loadoutRound=-1;}});
        d.show();
    }
    void confirmExit(){
        if(!ownsLiveMatch()||exitDialog!=null)return;
        dismissLoadout();stopInput();
        boolean h=host();
        AlertDialog d=new AlertDialog.Builder(activity).setTitle(h?"Закрыть комнату?":"Покинуть комнату?")
            .setMessage(h?"Соединение прервётся у всех игроков.":"Ваше место в текущем матче не сохранится.")
            .setNegativeButton("Остаться",null).setPositiveButton(h?"Закрыть":"Выйти",(which,w)->{
                LanArena.Snap latest=peer.snap();
                if(which==exitDialog&&ownsLiveMatch()&&(latest==null||!latest.finished))activity.returnFromLan();
            }).create();
        exitDialog=d;d.setOnDismissListener(which->{if(exitDialog==which)exitDialog=null;});d.show();
    }
    void hand(){settings.leftWeaponHand=!settings.leftWeaponHand;settings.save();}
    void action(int bits){pending|=bits;}
    void look(float dx,float dy){
        float gain=settings.sensitivity*.145f*(hud.aim?.64f:1);
        lookYaw=LanPose.wrap(lookYaw+dx*gain);lookPitch=Simulation.clamp(lookPitch+dy*gain,-72,72);
    }
    private void send(boolean neutral){
        if(!peer.open()||me==null||snap==null)return;
        boolean playing=!neutral&&me.alive&&snap.phase==1;
        int bits=playing?(pending|(hud.fire()?LanArena.FIRE:0)|(hud.aim?LanArena.AIM:0)|(hud.use()?LanArena.USE:0)):0;
        pending=0;int slot=!neutral&&snap.phase==0?desiredSlot:-1;
        peer.input(new LanArena.Input(++sequence,playing?hud.strafe():0,playing?hud.forward():0,
                lookYaw,lookPitch,bits,slot,slot<0?0:settings.getSkin(slot)));
    }
    void stopInput(){pending=0;if(hud!=null)hud.clear();if(!disposed)send(true);}
    private void scaleSurface(){
        int w=gl.getWidth(),h=gl.getHeight();if(w<2||h<2)return;
        float scale=Simulation.clamp(settings.renderScale,.5f,1f);
        if(w==renderWidth&&h==renderHeight&&scale==renderScale)return;
        renderWidth=w;renderHeight=h;renderScale=scale;
        if(scale>.995f)gl.getHolder().setSizeFromLayout();
        else gl.getHolder().setFixedSize(Math.max(320,(int)(w*scale)),Math.max(180,(int)(h*scale)));
    }
    void resume(){
        if(disposed||running||ending)return;
        if(paused){gl.onResume();paused=false;}running=true;nextInput=drawAt=0;hud.requestFocus();
        choreo.postFrameCallback(loop);
    }
    void pause(){
        if(disposed)return;running=false;dismissMatchDialogs();choreo.removeFrameCallback(loop);stopInput();sfx.silence();
        if(!paused){gl.onPause();paused=true;}
    }
    void dispose(){if(disposed)return;pause();disposed=true;sfx.release();}
    private boolean returnedToLobby(){
        LanRoomState r=peer.room();
        // Final scoreboard and completed room state are two transport frames. Do not exit on
        // the first one alone; give the result snapshot a chance to arrive.
        return r!=null&&(r.round!=matchGeneration||(!r.playing&&!r.finished));
    }
    private void end(){
        running=false;if(ending)return;ending=true;dismissMatchDialogs();
        root.post(()->{if(!disposed)activity.lanEnded(this,peer);});
    }
    private final Choreographer.FrameCallback loop=new Choreographer.FrameCallback(){
        @Override public void doFrame(long now){
            if(!running||disposed)return;
            LanArena.Snap latest=peer.snap();
            if(!peer.open()||latest!=null&&latest.finished||returnedToLobby()){end();return;}
            if(loadoutDialog!=null&&!canChoose(latest,loadoutRound))dismissLoadout();
            if(latest!=null&&latest!=snap){
                previous=snap;previousAt=receivedAt;receivedAt=now;snap=latest;me=snap.actor(peer.selfId());
                if(me==null){end();return;}
                if(previous==null||previous.round!=snap.round){
                    stopInput();lookYaw=me.yaw;lookPitch=me.pitch;watchId=-1;nextInput=0;
                    previous=null;if(settings.sound)sfx.start();
                }else{audio(previous);LanArena.Actor old=previous.actor(me.id);if(old!=null&&old.alive&&!me.alive)stopInput();}
            }
            if(snap!=null&&me!=null){
                if(now>=nextInput){send(!hud.hasWindowFocus());nextInput=now+50_000_000L;}
                int fps=Math.max(24,Math.min(60,settings.cap));
                if(now>=drawAt){
                    float t=(float)((double)(now-receivedAt)/Math.max(30_000_000L,Math.min(120_000_000L,receivedAt-previousAt)));
                    LanPose pose=new LanPose(previous,snap,me,t,lookYaw,lookPitch,watchId);
                    if(pose.watch!=null)watchId=pose.watch.id;
                    frame=new Game.Frame(snap,me,pose);
                    scaleSurface();gl.requestRender();hud.invalidate();drawAt=now+1_000_000_000L/fps-600_000L;
                }
            }
            if(now>=chatAt){
                java.util.List<LanChatLine> lines=peer.chat();
                int last=lines.isEmpty()?0:(int)Math.min(Integer.MAX_VALUE,lines.get(lines.size()-1).seq);
                if(last!=seenChat){
                    if(seenChat<0)chatCountAtRead=last;
                    seenChat=last;chatButton.setText(last>chatCountAtRead?"ЧАТ •":"ЧАТ");
                }
                chatAt=now+350_000_000L;
            }
            choreo.postFrameCallback(this);
        }
    };
    private void audio(LanArena.Snap prev){
        if(!settings.sound||me==null)return;
        LanArena.Actor old=prev.actor(me.id);if(old==null)return;
        if(me.shotSeq!=old.shotSeq&&me.alive)sfx.shot(me.slot);
        if(me.hitSeq!=old.hitSeq)sfx.hit();if(me.reloadSeq!=old.reloadSeq)sfx.reload();
        if(me.stepSeq!=old.stepSeq&&me.alive)sfx.step(me.crouch);
        if(!me.alive)return;
        MapData map=ArenaSelection.at(snap.mapIndex);
        for(LanArena.Actor a:snap.actors){
            if(a.id==me.id||!a.connected)continue;LanArena.Actor b=prev.actor(a.id);if(b==null)continue;
            boolean shot=b.shotSeq!=a.shotSeq,step=b.stepSeq!=a.stepSeq;
            if(!shot&&!step)continue;
            float dx=a.x-me.x,dz=a.z-me.z,dist=(float)Math.hypot(dx,dz),sy=Simulation.sin(lookYaw),cy=Simulation.cos(lookYaw);
            if(dist>=27)continue;
            boolean blocked=!LanPose.clear(map,me.x,me.y+1.35f,me.z,a.x,a.y+(shot?1.28f:.28f),a.z);
            if(shot&&GameAudio.mix(dx,dz,dist,sy,cy,false,a.team==me.team,blocked,mix))sfx.worldShot(a.slot,mix.tone,mix.left,mix.right,mix.priority);
            if(step&&GameAudio.mix(dx,dz,dist,sy,cy,true,a.team==me.team,blocked,mix))sfx.worldStep(a.stepSeq,mix.tone,mix.left,mix.right,mix.priority);
        }
    }
}
