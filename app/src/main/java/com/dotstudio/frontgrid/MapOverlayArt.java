package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/** A central field with native-pixel geometry. Nothing is drawn on either side of the panel. */
final class MapOverlayArt {
    private static final int FIELD=0xff0c171e, FLOOR=0xff283f49, ALT=0xff2a424c,
        EDGE=0xff65818b, COVER=0xff82989a, INK=0xfff0f9f8, MUTED=0xffb3c9cc,
        NEUTRAL_OBJECTIVE=0xffffd68c, DEVICE_ACTIVE=0xffffb16d, DEVICE_SAFE=0xffb5ead7;
    private static final Typeface HEAD=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private static final Typeface BODY=Typeface.create("sans-serif",Typeface.NORMAL);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path floor=new Path(),texture=new Path(),edges=new Path(),cover=new Path(),cuts=new Path(),marker=new Path();
    private MapData geometry;
    private float geometryX,geometryY,geometryTile;
    private final Fit fit=new Fit();

    static final class Fit {
        float left,top,tile,right,bottom;
        void set(float w,float h,int columns,int rows){set(w,h,columns,rows,1f);}
        void set(float w,float h,int columns,int rows,float ui){
            float inset=Math.min(8f*ui,w*.025f);
            float title=Math.min(43f*ui,h*.12f),legend=Math.min(50f*ui,h*.14f);
            tile=Math.min((w-2*inset)/columns,(h-title-legend)/rows);
            left=(w-columns*tile)*.5f;
            top=title+(h-title-legend-rows*tile)*.5f;
            right=left+columns*tile;
            bottom=top+rows*tile;
        }
        float x(float x){return left+x*tile;}
        float y(float z){return top+z*tile;}
    }

    private void cell(Path into,int x,int z,int end){
        float left=fit.x(x),right=fit.x(end),top=fit.y(z),bottom=fit.y(z+1);
        into.moveTo(left,top);into.lineTo(right,top);into.lineTo(right,bottom);
        into.lineTo(left,bottom);into.close();
    }
    private void edge(Path into,float x,float y,float a,float b){
        into.moveTo(fit.x(x),fit.y(y));into.lineTo(fit.x(a),fit.y(b));
    }
    private static boolean wall(MapData m,int x,int z){return x<0||z<0||x>=m.width||z>=m.height||m.tile(x,z)=='#';}
    private void terrain(MapData m){
        floor.rewind();texture.rewind();edges.rewind();cover.rewind();cuts.rewind();
        for(int z=0;z<m.height;z++){
            for(int x=0;x<m.width;){
                if(wall(m,x,z)){x++;continue;}
                int end=x+1;while(end<m.width&&!wall(m,end,z))end++;
                cell(floor,x,z,end);x=end;
            }
            for(int x=0;x<m.width;x++){
                if(wall(m,x,z))continue;
                if((x+z)%2==0)cell(texture,x,z,x+1);
                if(wall(m,x-1,z))edge(edges,x,z,x,z+1);
                if(wall(m,x+1,z))edge(edges,x+1,z,x+1,z+1);
                if(wall(m,x,z-1))edge(edges,x,z,x+1,z);
                if(wall(m,x,z+1))edge(edges,x,z+1,x+1,z+1);
                if(m.tile(x,z)=='o'){
                    cell(cover,x,z,x+1);
                    edge(cuts,x+.14f,z+.75f,x+.78f,z+.17f);
                }
            }
        }
        geometry=m;geometryX=fit.left;geometryY=fit.top;geometryTile=fit.tile;
    }

    /** Only live actors from the player's own team; does not receive GL actor, effect or tracking lists. */
    static boolean visibleAlly(Simulation.Actor a,int playerTeam){return a.alive()&&a.team==playerTeam;}
    static int allyTint(int team){
        int color=TeamBrand.color(team),r=(color>>16)&255,g=(color>>8)&255,b=color&255;
        return 0xff000000|((r*3+69)/4<<16)|((g*3+111)/4<<8)|(b*3+122)/4;
    }
    static boolean hasObjective(Simulation s){return s.mode!=MatchMode.DEATHMATCH;}
    static int objectiveTint(Simulation s){
        if(s.mode==MatchMode.DEVICE){
            if(s.device.state==ArcadeDevice.ACTIVE)return DEVICE_ACTIVE;
            if(s.device.state==ArcadeDevice.DISABLED)return DEVICE_SAFE;
            if(s.device.state==ArcadeDevice.COMPLETE)return INK;
            return NEUTRAL_OBJECTIVE;
        }
        if(s.arena.contested)return INK;
        return s.arena.holder<0?NEUTRAL_OBJECTIVE:TeamBrand.color(s.arena.holder);
    }
    private static String objectiveLabel(Simulation s){
        if(s.mode==MatchMode.DEATHMATCH)return "";
        if(s.mode==MatchMode.DEVICE){
            if(s.device.state==ArcadeDevice.ACTIVE)return "Устройство запущено";
            if(s.device.state==ArcadeDevice.DISABLED)return "Устройство отключено";
            if(s.device.state==ArcadeDevice.COMPLETE)return "Цель выполнена";
            return "Узел устройства";
        }
        return "Флаг";
    }
    void objective(Canvas c,Simulation s,float originX,float originY,float tile,float radius){
        if(!hasObjective(s))return;
        objectiveGlyph(c,originX+s.arena.relayX*tile,originY+s.arena.relayZ*tile,
                       radius,s.mode==MatchMode.DEVICE,objectiveTint(s));
    }
    private void objectiveGlyph(Canvas c,float x,float y,float r,boolean device,int color){
        marker.rewind();
        if(device){
            marker.moveTo(x-r*.46f,y-r);marker.lineTo(x+r*.46f,y-r);
            marker.lineTo(x+r,y-r*.46f);marker.lineTo(x+r,y+r*.46f);
            marker.lineTo(x+r*.46f,y+r);marker.lineTo(x-r*.46f,y+r);
            marker.lineTo(x-r,y+r*.46f);marker.lineTo(x-r,y-r*.46f);
        }else{
            marker.moveTo(x,y-r);marker.lineTo(x+r,y);marker.lineTo(x,y+r);marker.lineTo(x-r,y);
        }
        marker.close();fill(c,marker,FIELD);
        stroke(c,marker,color,Math.max(1.35f,r*.18f));
        p.setColor(color);
        c.drawCircle(x,y,Math.max(.7f,r*.19f),p);
    }

    private void fill(Canvas c,Path path,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(path,p);}
    private void stroke(Canvas c,Path path,int color,float width){
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
    }
    private void ring(Canvas c,float x,float y,float r,int color,float width){
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
        c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);
    }
    private void text(Canvas c,String s,float x,float y,float size,Typeface type,int color,Paint.Align align){
        p.setTypeface(type);p.setTextSize(size);p.setTextAlign(align);p.setColor(color);
        c.drawText(s,x,y,p);
    }

    private void selected(Canvas c,float x,float y,float r,float yaw,int color,boolean spectating){
        float dx=Simulation.sin(yaw),dy=Simulation.cos(yaw);
        ring(c,x,y,r*1.07f,FIELD,Math.max(2.4f,r*.31f));
        ring(c,x,y,r,INK,Math.max(1.5f,r*.15f));
        if(spectating)ring(c,x,y,r*.76f,color,Math.max(1.15f,r*.12f));
        marker.rewind();
        marker.moveTo(x+r*.77f*dx,y+r*.77f*dy);
        marker.lineTo(x-r*.51f*dx-r*.45f*dy,y-r*.51f*dy+r*.45f*dx);
        marker.lineTo(x-r*.24f*dx,y-r*.24f*dy);
        marker.lineTo(x-r*.51f*dx+r*.45f*dy,y-r*.51f*dy-r*.45f*dx);
        marker.close();fill(c,marker,color);
    }

    static int panelLeft(float width){return Math.round(width*.27f);}
    static int panelRight(float width){return Math.round(width*.73f);}
    void drawPanel(Canvas c,float screenWidth,float h,float ui,Simulation s,boolean spectating,int watchedId,float watchedYaw,boolean touchHeld){
        int left=panelLeft(screenWidth),right=panelRight(screenWidth);
        float w=right-left;
        if(w<=1||h<=1)return;
        c.save();c.translate(left,0);c.clipRect(0,0,w,h);
        MapData m=s.map;
        fit.set(w,h,m.width,m.height,ui);
        // Keep cached paths near their final raster size. Older HWUI otherwise enlarges a
        // small tile-space path mask, which blurs wall outlines while markers stay sharp.
        if(geometry!=m||geometryTile!=fit.tile||geometryX!=fit.left||geometryY!=fit.top)terrain(m);
        p.setStyle(Paint.Style.FILL);p.setColor(FIELD);c.drawRect(0,0,w,h,p);
        p.setAntiAlias(false);
        fill(c,floor,FLOOR);fill(c,texture,ALT);fill(c,cover,COVER);
        p.setAntiAlias(true);
        stroke(c,cuts,0xff415d66,Math.max(.9f,fit.tile*.10f));
        stroke(c,edges,EDGE,Math.max(1.0f,fit.tile*.10f));

        float r=Math.max(4.5f*ui,Math.min(11.5f*ui,fit.tile*.92f));
        objective(c,s,fit.left,fit.top,fit.tile,r*.82f);
        Simulation.Actor local=s.actors[0],focus=null;
        int team=local.team,ally=allyTint(team);
        for(Simulation.Actor a:s.actors){
            if(!visibleAlly(a,team))continue;
            if((spectating&&a.id==watchedId)||(!spectating&&a.id==local.id)){focus=a;continue;}
            float x=fit.x(a.x),y=fit.y(a.z);
            p.setColor(FIELD);c.drawCircle(x,y,r*.46f+1.35f,p);
            p.setColor(ally);c.drawCircle(x,y,r*.46f,p);
        }
        if(focus!=null)selected(c,fit.x(focus.x),fit.y(focus.z),r,
                            spectating?watchedYaw:s.cameraYaw(),TeamBrand.color(team),spectating);
        float title=Math.min(25f*ui,h*.055f);
        text(c,m.name,w*.5f,Math.min(31f*ui,h*.084f),title,HEAD,INK,Paint.Align.CENTER);
        legend(c,w,h,ui,s,spectating,focus!=null,touchHeld,ally);
        c.restore();
    }
    private void legend(Canvas c,float w,float h,float ui,Simulation s,boolean spectating,boolean hasFocus,boolean touchHeld,int ally){
        float size=Math.max(6f*ui,Math.min(18f*ui,Math.min(h*.034f,w*.042f)));
        float y=h-size*1.98f;
        String subject=hasFocus?(spectating?"Под наблюдением":"Вы"):"";
        String team="Союзники",objective=objectiveLabel(s);
        p.setTypeface(BODY);p.setTextSize(size);
        float gap=Math.min(17f*ui,w*.035f),dot=size*.25f,shift=size*.97f;
        float sum=shift+p.measureText(team);
        if(!subject.isEmpty())sum+=gap+shift+p.measureText(subject);
        if(!objective.isEmpty())sum+=gap+shift+p.measureText(objective);
        if(sum>w-8*ui){
            float shrink=(w-8*ui)/sum;size*=shrink;dot*=shrink;shift*=shrink;gap*=shrink;sum*=shrink;
            p.setTextSize(size);
        }
        float x=(w-sum)*.5f;
        if(!subject.isEmpty()){
            ring(c,x+dot,y-dot,dot+1,INK,1.3f);
            text(c,subject,x+shift,y,size,BODY,INK,Paint.Align.LEFT);
            x+=shift+p.measureText(subject)+gap;
        }
        p.setColor(ally);c.drawCircle(x+dot,y-dot,dot,p);
        text(c,team,x+shift,y,size,BODY,MUTED,Paint.Align.LEFT);
        if(!objective.isEmpty()){
            x+=shift+p.measureText(team)+gap;
            objectiveGlyph(c,x+dot,y-dot,dot+1,s.mode==MatchMode.DEVICE,objectiveTint(s));
            text(c,objective,x+shift,y,size,BODY,MUTED,Paint.Align.LEFT);
        }
        String close=touchHeld?"Отпустите, чтобы закрыть":"Назад, чтобы закрыть";
        text(c,close,w*.5f,h-size*.56f,size*.93f,BODY,MUTED,Paint.Align.CENTER);
    }
}
