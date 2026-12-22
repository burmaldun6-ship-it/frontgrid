package com.dotstudio.frontgrid;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Low-poly, fully procedural scene. The simulation owns world coordinates and immutable frames;
 * this renderer never mutates simulation data. No texture, asset or network dependencies.
 */
public final class WorldRenderer implements GLSurfaceView.Renderer {
    private static final float WALL_HEIGHT = 2.80f, COVER_HEIGHT = .90f;
    private static final int FLOATS = 6, STRIDE = FLOATS * 4;
    private static final int CHUNK = 9;
    private static final float[] DETAILED_RANGE = {4, 7, 13, 21, 33};
    private static final float[] ACTOR_RANGE = {0, 0, 8, 15, 26};
    // Tiny, far carried props do not need studio bevels. Limit only the prop,
    // never actor bodies, visibility, contacts, shadows or the spectator overlay.
    private static final float[] PROP_RANGE={0,0,5.5f,8,11};
    private static final int[] PROP_BUDGET={0,0,2,3,4};
    private static final float[] FOG_CLOUD = {.35f,.48f,.54f};
    private static final float[] MIST_ORB = {.58f,.78f,.98f};
    private static final float[] RELAY_IDLE = {.46f,.81f,.99f};
    private static final float[] RELAY_INK = {.13f,.24f,.29f};
    private static final float[] BLACK_BODY = {.14f,.22f,.26f};
    private static final float[] CLOUD_LIGHT = {.58f,.71f,.76f};
    private static final float[] CLOUD_SHADOW = {.26f,.40f,.48f};
    private static final float[] TEAM_RED = teamRgb(TeamBrand.RED), TEAM_BLUE = teamRgb(TeamBrand.BLUE);
    private static final float[] AMBER = {1f, .62f, .28f};
    private static final float[] DEFAULT_SKY = {.14f, .26f, .30f};
    private static final float[] DARK = {.066f, .086f, .101f};
    private static final float[] METAL = {.17f, .22f, .25f};
    private static final float[] WHITE = {.88f, .97f, .94f};
    private static final float[] HIT = {1f, .38f, .29f};
    private static final float[] TRACER = {1f, .87f, .57f};
    private static final float TO_RAD = (float) Math.PI / 180f;

    private static final String SCENE_VS =
        "uniform mat4 uMatrix;\n"+
        "uniform vec3 uEye;\n"+
        "attribute vec3 aPos;\n"+
        "attribute vec3 aCol;\n"+
        "varying mediump vec3 vCol;\n"+
        "varying mediump float vRange;\n"+
        "void main(){ gl_Position=uMatrix*vec4(aPos,1.0); vCol=aCol; vRange=distance(aPos,uEye); }\n";
    private static final String SCENE_FS =
        "precision mediump float;\n"+
        "uniform vec3 uFog;\n"+
        "uniform float uFar;\n"+
        "uniform float uBrightness;\n"+
        "uniform float uAlpha;\n"+
        "varying mediump vec3 vCol;\n"+
        "varying mediump float vRange;\n"+
        "void main(){ float f=smoothstep(uFar*0.49,uFar*0.96,vRange);"+
        "vec3 color=mix(vCol,uFog,f*0.94)*uBrightness;"+
        "gl_FragColor=vec4(clamp(color,0.0,1.0),uAlpha*(1.0-f*0.26)); }\n";
    private static final String SKY_VS =
        "attribute vec2 aPos;\n"+
        "varying mediump vec2 vUV;\n"+
        "void main(){ gl_Position=vec4(aPos,0.0,1.0); vUV=aPos; }\n";
    private static final String SKY_FS =
        "precision mediump float;\n"+
        "uniform vec3 uSky;\n"+
        "uniform vec3 uHorizon;\n"+
        "uniform float uPitch;\n"+
        "uniform float uBrightness;\n"+
        "uniform float uDay;\n"+
        "uniform float uDetail;\n"+
        "varying mediump vec2 vUV;\n"+
        "void main(){ float h=clamp(0.47+0.46*vUV.y+uPitch*0.48,0.02,1.0);"+
        "float w=pow(h,0.72); vec3 c=mix(uHorizon,uSky,w);"+
        "float p=pow(max(0.0,1.0-length(vec2((vUV.x+0.54)*1.44,vUV.y-0.39))),7.0);"+
        "c+=vec3(0.18,0.13,0.055)*p*uDay;"+
        "if(uDetail>0.5){ float d=fract(sin(dot(mod(gl_FragCoord.xy,64.0),vec2(12.9898,78.233)))*4375.1); c+=vec3((d-0.5)*0.005); }"+
        "gl_FragColor=vec4(clamp(c*uBrightness,0.0,1.0),1.0); }\n";

    interface FrameSource { Game.Frame frame(); }
    private final FrameSource source;
    private final Settings settings;
    private final float[] view = new float[16], perspective = new float[16], viewProjection = new float[16];
    private final int[] landscapeVbo = new int[2];
    private Chunk[] chunks = new Chunk[0];
    private int landscapeCount, landscapeDetailCount;
    private final Mesh relay = new Mesh(2048 * FLOATS);
    private final Mesh clouds = new Mesh(4096 * FLOATS);
    private final SmokeOcclusion smoke = new SmokeOcclusion();
    private static final class Chunk {
        final int x0,z0,x1,z1;
        final int[] ids=new int[3], vertices=new int[3];
        boolean shown;
        float rangeSquared;
        Chunk(int x0,int z0,int x1,int z1){this.x0=x0;this.z0=z0;this.x1=x1;this.z1=z1;}
        void test(float x,float z,float far,float facingX,float facingZ,float cone){
            float dx=x-bounded(x,x0,x1),dz=z-bounded(z,z0,z1);
            rangeSquared=dx*dx+dz*dz;
            if(rangeSquared>far*far){shown=false;return;}
            dx=(x0+x1)*.5f-x;dz=(z0+z1)*.5f-z;
            float radius=(float)Math.hypot((x1-x0)*.5f,(z1-z0)*.5f);
            float len=(float)Math.hypot(dx,dz);
            shown=len<=radius||dx*facingX+dz*facingZ>=len*cone-radius*1.42f;
        }
    }
    /** Actual OpenGL work submitted for latest completed frame; counts include actors and effects. */
    public static final class Stats {
        public final int pixelWidth,pixelHeight,triangles,drawCalls,visibleChunks,totalChunks,detailedActors,qualityTier;
        public final int detailedProps,liteProps,propVertices;
        Stats(int w,int h,int triangles,int calls,int visible,int all,int actors,int tier){
            this(w,h,triangles,calls,visible,all,actors,tier,0,0,0);
        }
        Stats(int w,int h,int triangles,int calls,int visible,int all,int actors,int tier,int hi,int lite,int verts){
            pixelWidth=w;pixelHeight=h;this.triangles=triangles;drawCalls=calls;visibleChunks=visible;totalChunks=all;
            detailedActors=actors;qualityTier=tier;detailedProps=hi;liteProps=lite;propVertices=verts;
        }
    }
    private volatile Stats latestStats=new Stats(1,1,0,0,0,0,0,0);
    private int frameTriangles,frameCalls;
    private float[] actorRange2=new float[12];
    private boolean[] hiProp=new boolean[12];
    private final int[] bestActor=new int[4];
    private final float[] bestScore=new float[4];
    public Stats stats(){return latestStats;}
    private final Mesh actors = new Mesh(8 * 14 * 36 * FLOATS);
    private final Mesh softShadows = new Mesh(8 * 26 * FLOATS);
    private final Mesh hardShadows = new Mesh(8 * 26 * FLOATS);
    private final Mesh impulses = new Mesh(2048 * FLOATS);
    private final FloatBuffer skyTriangle = allocate(6);
    private final Model actorBuilder = new Model();
    private ArenaLandscape cachedLandscape;
    private MapData cachedMap;
    private int program, aPosition, aColor, uMatrix, uEye, uFog, uFar, uBrightness, uAlpha;
    private int skyProgram, skyPosition, skyTint, skyHorizon, skyPitch, skyBrightness, skyDay, skyDetail;
    private int surfaceW = 1, surfaceH = 1;

    public WorldRenderer(Game game) {
        this(game.settings,game::frame);
    }

    WorldRenderer(Settings settings,FrameSource source) {
        this.source=source;this.settings=settings;
        skyTriangle.put(new float[]{-1f,-1f, 3f,-1f, -1f,3f}).position(0);
    }

    @Override public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        program = link(SCENE_VS,SCENE_FS);
        aPosition = attr(program,"aPos"); aColor = attr(program,"aCol");
        uMatrix = uni(program,"uMatrix"); uEye = uni(program,"uEye"); uFog = uni(program,"uFog");
        uFar = uni(program,"uFar"); uBrightness = uni(program,"uBrightness"); uAlpha = uni(program,"uAlpha");
        skyProgram = link(SKY_VS,SKY_FS);
        skyPosition = attr(skyProgram,"aPos"); skyTint = uni(skyProgram,"uSky"); skyHorizon = uni(skyProgram,"uHorizon");
        skyPitch = uni(skyProgram,"uPitch"); skyBrightness = uni(skyProgram,"uBrightness"); skyDay = uni(skyProgram,"uDay"); skyDetail = uni(skyProgram,"uDetail");
        GLES20.glClearDepthf(1f);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glDisable(GLES20.GL_CULL_FACE); // camera mirrors the lateral basis for +Z forwards
        GLES20.glDisable(GLES20.GL_DITHER);
        GLES20.glGenBuffers(2,landscapeVbo,0);
        chunks = new Chunk[0];
        cachedMap = null;
        cachedLandscape = null;
    }

    @Override public void onSurfaceChanged(GL10 unused, int width, int height) {
        surfaceW = Math.max(1,width);
        surfaceH = Math.max(1,height);
        GLES20.glViewport(0,0,surfaceW,surfaceH);
    }

    @Override public void onDrawFrame(GL10 unused) {
        Game.Frame frame = source.frame();
        frameTriangles=0;frameCalls=0;
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
        if (frame == null || frame.map == null) {
            sky(DEFAULT_SKY,DEFAULT_SKY,0f,1f,0f,false);
            return;
        }

        Settings opts = settings;
        float brightness = bounded(opts.brightness,.50f,1.50f);
        final int tier=qualityTier(opts);
        final Game.EffectView[] effects=frame.effects;
        smoke.reset(frame.x,frame.y,frame.z);
        float haze=0f;
        for(Game.EffectView e:effects){
            if(e.kind!=3||e.radius<=0f) continue;
            smoke.add(e.x,e.y,e.z,e.radius,e.life,e.maxLife);
            // The camera offset must not look around a mist effect enveloping the ally.
            float dx=e.x-(frame.spectating?frame.watchedX:frame.x);
            float dz=e.z-(frame.spectating?frame.watchedZ:frame.z);
            float d=(float)Math.sqrt(dx*dx+dz*dz);
            float envelope=bounded(e.life/.55f,0,1) * bounded((e.maxLife-e.life)/.32f,0,1);
            haze=Math.max(haze,bounded((e.radius-d)/Math.max(.35f,e.radius*.32f),0,1)*envelope);
        }
        float far = bounded(opts.distance,8f,42f);
        far=far*(1f-haze)+4.8f*haze;
        // Gameplay bodies and the walls that hide them share a depth range. The
        // graphics range still controls fog and detail, never whether a valid
        // NPC contact vanishes. Keep the existing in-cloud/spectator limits.
        float combatFar=frame.spectating?far:
            (frame.lan?42f:BotDirector.maxContactRange(opts.difficulty)+1.2f)*(1f-haze)+4.8f*haze;
        float sceneFar=Math.max(far,combatFar);
        float actorFogFar=sceneFar>far?Math.max(far,combatFar*(1f+.24f*(1f-haze))):far;

        float pitch = bounded(frame.pitch,-87f,87f)*TO_RAD;
        if (cachedMap != frame.map) bake(frame.map);
        ArenaLandscape land = cachedLandscape;
        float[] fog=haze>.005f?mix(land.fog,FOG_CLOUD,.87f*haze):land.fog;
        sky(haze>.005f?mix(land.zenith,FOG_CLOUD,haze):land.zenith,
            haze>.005f?mix(land.horizon,FOG_CLOUD,haze):land.horizon,pitch,brightness,
            (land.theme == 0 ? 1f : .45f)*(1f-haze),tier>=2);

        float aspect = surfaceW/(float)surfaceH;
        float field = bounded(opts.fov,55f,105f);
        // Keep the followed figure readable on narrow-field or very wide screens.
        if(frame.spectating)field=Math.max(field,Math.min(104f,(float)Math.toDegrees(2*Math.atan(aspect*.345f))));
        float verticalFov = (float)(Math.atan(Math.tan(field * TO_RAD * .5f) * frame.zoom / aspect)*2f / TO_RAD);
        Matrix.perspectiveM(perspective,0,verticalFov,aspect,.065f,sceneFar + 1.35f);
        float yaw = frame.yaw*TO_RAD;
        float flat = (float)Math.cos(pitch);
        Matrix.setLookAtM(view,0,frame.x,frame.y,frame.z,
            frame.x + (float)Math.sin(yaw)*flat,frame.y + (float)Math.sin(pitch),
            frame.z + (float)Math.cos(yaw)*flat,0f,1f,0f);
        // Right-handed setLookAt with world +Z forwards makes +X screen-left. Flip horizontal:
        // with zero yaw the player sees +X to the right (matching positive strafe and yaw).
        view[0] = -view[0]; view[4] = -view[4]; view[8] = -view[8]; view[12] = -view[12];
        Matrix.multiplyMM(viewProjection,0,perspective,0,view,0);

        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glUseProgram(program);
        GLES20.glUniformMatrix4fv(uMatrix,1,false,viewProjection,0);
        GLES20.glUniform3f(uEye,frame.x,frame.y,frame.z);
        GLES20.glUniform3fv(uFog,1,fog,0);
        GLES20.glUniform1f(uFar,far);
        GLES20.glUniform1f(uBrightness,brightness);
        GLES20.glUniform1f(uAlpha,1f);
        GLES20.glEnableVertexAttribArray(aPosition);
        GLES20.glEnableVertexAttribArray(aColor);
        drawStatic(landscapeVbo[0],landscapeCount);
        int visible=0,detailed=0;
        float cone=(float)Math.cos(Math.min(1.50f,field*TO_RAD*.50f+Math.abs(pitch)*.52f+.12f));
        final float faceX=(float)Math.sin(yaw),faceZ=(float)Math.cos(yaw);
        for(Chunk c:chunks){
            c.test(frame.x,frame.z,sceneFar+2f,faceX,faceZ,cone);
            if(c.shown){drawStatic(c.ids[0],c.vertices[0]);visible++;}
        }
        if (opts.decor) {
            GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL);
            GLES20.glPolygonOffset(-.25f,-.5f);
            float d=Math.min(far+2f,DETAILED_RANGE[tier]);
            for(Chunk c:chunks)if(c.shown&&c.rangeSquared<d*d){
                drawStatic(c.ids[1],c.vertices[1]);
                if(tier>=3 && c.rangeSquared<(tier==4?d*d:81f))drawStatic(c.ids[2],c.vertices[2]);
            }
            if(tier>=2)drawStatic(landscapeVbo[1],landscapeDetailCount);
            GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL);
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,0);

        actors.reset(); softShadows.reset(); hardShadows.reset(); impulses.reset(); relay.reset();
        buildRelay(frame,tier);
        drawDynamic(relay);
        int highCount=selectPropDetail(frame,tier,sceneFar,faceX,faceZ,cone),drawnActors=0;
        actorBuilder.propVertices=0;
        for(int ai=0;ai<frame.actors.length;ai++){
            if(actorRange2[ai]<0)continue;
            Game.ActorView actor=frame.actors[ai];drawnActors++;
            int meshStart=actors.size;
            actorBuilder.start(actors,actor.x,0f,actor.z,actor.yaw);
            float detailDistance=ACTOR_RANGE[tier];
            if(actorRange2[ai]<detailDistance*detailDistance){buildActor(actorBuilder,actor,hiProp[ai]);detailed++;}
            else buildActorLite(actorBuilder,actor);
            if(actor.feet!=0||actor.heightScale!=1) for(int v=meshStart+1;v<actors.size;v+=FLOATS)
                actors.data[v]=actor.feet+actors.data[v]*actor.heightScale;
            if(actor.watched)jewel(actors,actor.x,actor.feet+1.83f*actor.heightScale,actor.z,.105f,.42f,teamColor(actor.team),false);
            if (opts.shadows) {
                disk(softShadows,actor.x+.10f,actor.z+.08f,.42f,.29f,.007f,tier>=4?20:12,DARK);
                if(tier>1)disk(hardShadows,actor.x+.04f,actor.z+.04f,.29f,.21f,.010f,tier>=4?16:9,DARK);
            }
        }
        if (opts.shadows) {
            beginBlend(false);
            GLES20.glUniform1f(uAlpha,.24f);
            drawDynamic(softShadows);
            GLES20.glUniform1f(uAlpha,.31f);
            drawDynamic(hardShadows);
            endBlend();
        }

        GLES20.glUniform1f(uAlpha,1f);
        GLES20.glUniform1f(uFar,actorFogFar);
        drawDynamic(actors);
        GLES20.glUniform1f(uFar,far);
        if (opts.particles && frame.shotLife > 0f) {
            buildShot(frame);
            beginBlend(true);
            GLES20.glUniform1f(uAlpha,.73f * bounded(frame.shotLife/.12f,0f,1f));
            drawDynamic(impulses);
            endBlend();
        }
        GLES20.glUniform1f(uFar,actorFogFar);
        drawNpcFlashes(frame,sceneFar);
        GLES20.glUniform1f(uFar,far);
        if(frame.utilityGuide!=null&&!frame.spectating){
            // World depth stays enabled, so the guide cannot reveal a path through solid scenery.
            impulses.reset();
            UtilityWorld.forecast(impulses,frame.utilityGuide,frame);
            beginBlend(false);
            if(haze<.06f)GLES20.glUniform1f(uFar,Math.max(far*1.35f,19f));
            GLES20.glUniform1f(uAlpha,frame.utilityGuide.alpha);
            drawDynamic(impulses);
            GLES20.glUniform1f(uFar,far);
            endBlend();
        }
        drawEffects(effects,frame,tier,opts.particles,far,sceneFar,haze);
        GLES20.glDisableVertexAttribArray(aPosition);
        GLES20.glDisableVertexAttribArray(aColor);
        latestStats=new Stats(surfaceW,surfaceH,frameTriangles,frameCalls,visible,chunks.length,detailed,tier,
            highCount,drawnActors-highCount,actorBuilder.propVertices);
    }

    // Reuse arrays; at most eleven actors in the ordinary round. The existing
    // alive/range/smoke decision is made once here, before both mesh and shadow.
    // A generous horizontal viewing cone only selects detail; it never culls a body.
    private int selectPropDetail(Game.Frame f,int tier,float sceneFar,float fx,float fz,float cone){
        int n=f.actors.length;
        if(n>actorRange2.length){actorRange2=new float[n];hiProp=new boolean[n];}
        int k=0,limit=PROP_BUDGET[tier];
        float far2=(sceneFar+1f)*(sceneFar+1f);
        float near=Math.min(ACTOR_RANGE[tier],PROP_RANGE[tier]/Math.max(.45f,f.zoom)),near2=near*near;
        for(int i=0;i<n;i++){
            Game.ActorView a=f.actors[i];hiProp[i]=false;actorRange2[i]=-1;
            if(!a.alive)continue;
            float dx=a.x-f.x,dz=a.z-f.z,d2=dx*dx+dz*dz;
            if(d2>far2||smoke.hidesActor(a.x,a.z))continue;
            actorRange2[i]=d2;
            if(limit==0||d2>=near2)continue;
            if(!a.watched&&d2>.49f&&dx*fx+dz*fz<(float)Math.sqrt(d2)*cone-.63f)continue;
            float score=a.watched?-1f:d2;
            if(k==limit&&score>=bestScore[k-1])continue;
            int pos=Math.min(k,limit-1);
            while(pos>0&&score<bestScore[pos-1]){bestScore[pos]=bestScore[pos-1];bestActor[pos]=bestActor[pos-1];pos--;}
            bestScore[pos]=score;bestActor[pos]=i;if(k<limit)k++;
        }
        for(int i=0;i<k;i++)hiProp[bestActor[i]]=true;
        return k;
    }

    private static int qualityTier(Settings opts){
        return Math.max(0,Math.min(4,opts.sceneDetail));
    }

    private void sky(float[] tint,float[] horizon,float pitch,float brightness,float day,boolean fine) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,0);
        GLES20.glUseProgram(skyProgram);
        GLES20.glUniform3fv(skyTint,1,tint,0);
        GLES20.glUniform3fv(skyHorizon,1,horizon,0);
        GLES20.glUniform1f(skyPitch,pitch);
        GLES20.glUniform1f(skyBrightness,brightness);
        GLES20.glUniform1f(skyDay,day); GLES20.glUniform1f(skyDetail,fine?1f:0f);
        GLES20.glEnableVertexAttribArray(skyPosition);
        skyTriangle.position(0);
        GLES20.glVertexAttribPointer(skyPosition,2,GLES20.GL_FLOAT,false,0,skyTriangle);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,3);
        frameCalls++;frameTriangles++;
        GLES20.glDisableVertexAttribArray(skyPosition);
        GLES20.glDepthMask(true);
    }

    private void drawStatic(int id, int count) {
        if (count < 3) return;
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,id);
        GLES20.glVertexAttribPointer(aPosition,3,GLES20.GL_FLOAT,false,STRIDE,0);
        GLES20.glVertexAttribPointer(aColor,3,GLES20.GL_FLOAT,false,STRIDE,12);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,count);
        frameCalls++;frameTriangles+=count/3;
    }

    private void drawDynamic(Mesh mesh) {
        if (mesh.size < 3 * FLOATS) return;
        FloatBuffer data = mesh.buffer();
        GLES20.glVertexAttribPointer(aPosition,3,GLES20.GL_FLOAT,false,STRIDE,data);
        data.position(3);
        GLES20.glVertexAttribPointer(aColor,3,GLES20.GL_FLOAT,false,STRIDE,data);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.size/FLOATS);
        frameCalls++;frameTriangles+=mesh.size/(FLOATS*3);
    }

    private static void beginBlend(boolean light) {
        GLES20.glDepthMask(false);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,light ? GLES20.GL_ONE : GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void endBlend() {
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glDepthMask(true);
    }

    private void bake(MapData map) {
        cachedMap = map;
        cachedLandscape = new ArenaLandscape(map);
        for(Chunk c:chunks)GLES20.glDeleteBuffers(c.ids.length,c.ids,0);
        int cols=(map.width+CHUNK-1)/CHUNK,rows=(map.height+CHUNK-1)/CHUNK;
        chunks=new Chunk[cols*rows];
        Mesh solid=new Mesh(14000),detail=new Mesh(24000),premium=new Mesh(8000);
        for(int z=0;z<rows;z++)for(int x=0;x<cols;x++){
            Chunk c=new Chunk(x*CHUNK,z*CHUNK,Math.min(map.width,(x+1)*CHUNK),Math.min(map.height,(z+1)*CHUNK));
            chunks[z*cols+x]=c;
            GLES20.glGenBuffers(c.ids.length,c.ids,0);
            solid.reset();detail.reset();premium.reset();
            cachedLandscape.build(solid,detail,premium,c.x0,c.z0,c.x1,c.z1);
            buildBases(map,solid,c);
            c.vertices[0]=upload(c.ids[0],solid);
            c.vertices[1]=upload(c.ids[1],detail);
            c.vertices[2]=upload(c.ids[2],premium);
        }
        solid.reset();detail.reset();
        cachedLandscape.buildBackdrop(solid,detail);
        landscapeCount=upload(landscapeVbo[0],solid);
        landscapeDetailCount=upload(landscapeVbo[1],detail);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,0);
    }

    private static int upload(int id,Mesh mesh) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,id);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,mesh.size*4,mesh.buffer(),GLES20.GL_STATIC_DRAW);
        return mesh.size/FLOATS;
    }

    private static float[] teamRgb(int argb){
        return new float[]{((argb>>>16)&255)/255f,((argb>>>8)&255)/255f,(argb&255)/255f};
    }
    private static float[] teamColor(int team){return team==0?TEAM_RED:team==1?TEAM_BLUE:RELAY_IDLE;}
    private static void buildBases(MapData map,Mesh mesh,Chunk c){
        // Baked floor glyphs have no extra render pass and don't alter cover or collision.
        for(int z=c.z0;z<c.z1;z++)for(int x=c.x0;x<c.x1;x++){
            char tile=map.tile(x,z);
            if(tile!='A'&&tile!='B')continue;
            float[] tint=teamColor(tile=='A'?0:1);
            disk(mesh,x+.5f,z+.5f,.425f,.425f,.011f,8,mix(map.floor,tint,.56f));
            ring(mesh,x+.5f,.016f,z+.5f,.422f,.060f,8,.393f,1f,tint);
        }
    }

    /** Local world props use right-angle boxes, but actors use the exact game-facing yaw. */
    private static void buildActor(Model m,Game.ActorView a,boolean detailedProp) {
        float[] team=teamColor(a.team), under=mix(DARK,team,.10f);
        float[] shell=mix(new float[]{.18f,.24f,.27f},team,.52f);
        float[] accent=mix(team,WHITE,bounded(a.hurt,0,1)*.52f),plate=mix(METAL,team,.19f);
        float gait=a.stride*.115f;
        for(int side=-1;side<=1;side+=2){
            float x=side*.119f,f=gait*side,up=Math.max(0,f)*.36f;
            m.facets(x,.035f+up,.043f+f,.091f,.152f,.149f+up,.084f,.123f,under);
            m.facets(x,.117f+up,f,.068f,.085f,.392f,.078f,.087f,plate);
            m.facets(x,.365f,f*.33f,.081f,.094f,.705f,.085f,.104f,under);
            m.facets(x,.322f,.087f+f*.42f,.057f,.044f,.432f,.057f,.042f,shell);
        }
        m.facets(0,.633f,0,.175f,.129f,.804f,.190f,.136f,under);
        m.facets(0,.759f,-.004f,.166f,.132f,1.145f,.232f,.162f,shell);
        m.facets(0,1.145f,-.004f,.232f,.162f,1.225f,.173f,.115f,plate);
        m.facets(0,.823f,.138f,.125f,.047f,1.079f,.147f,.055f,plate);
        m.facets(0,.877f,-.142f,.123f,.058f,1.134f,.136f,.065f,under);
        m.box(-.082f,1.042f,-.208f,.082f,1.105f,-.199f,accent);
        m.box(-.072f,1.008f,.190f,.072f,1.049f,.199f,accent);
        for(int side=-1;side<=1;side+=2){
            m.facets(side*.255f,1.042f,-.002f,.068f,.086f,1.181f,.074f,.076f,accent);
            m.facets(side*.251f,.940f,.047f,.057f,.064f,1.091f,.063f,.072f,shell);
            m.facets(side*.242f,.925f,.142f,.055f,.079f,1.037f,.052f,.090f,plate);
        }
        m.facets(0,1.191f,-.006f,.078f,.075f,1.298f,.064f,.067f,under);
        m.facets(0,1.272f,.008f,.083f,.076f,1.375f,.128f,.113f,shell);
        m.facets(0,1.375f,.008f,.129f,.113f,1.501f,.127f,.107f,plate);
        m.facets(0,1.501f,.008f,.127f,.107f,1.576f,.067f,.065f,shell);
        m.facets(0,1.377f,.097f,.101f,.044f,1.455f,.103f,.040f,under);
        m.box(-.089f,1.410f,.141f,.089f,1.435f,.147f,accent);
        buildCarried(m,a,shell,under,true,detailedProp);
    }

    private static void buildActorLite(Model m, Game.ActorView a){
        float[] team=teamColor(a.team);
        float[] accent=mix(team,WHITE,bounded(a.hurt,0,1)*.48f);
        for(int side=-1;side<=1;side+=2){
            float x=.116f*side;
            m.facets(x,.026f,side*a.stride*.07f,.077f,.083f,.72f,.082f,.094f,METAL);
        }
        m.facets(0,.70f,-.01f,.174f,.126f,1.18f,.25f,.148f,mix(BLACK_BODY,team,.48f));
        m.facets(0,1.21f,-.005f,.119f,.102f,1.55f,.099f,.085f,BLACK_BODY);
        m.box(-.103f,1.395f,.093f,.103f,1.451f,.111f,accent);
        m.box(-.086f,1.007f,-.153f,.086f,1.078f,-.146f,accent);
        buildCarried(m,a,mix(BLACK_BODY,team,.39f),DARK,false,false);
    }

    private static void buildCarried(Model m,Game.ActorView a,float[] sleeve,float[] glove,boolean detailed,boolean highProp){
        float bob=a.stride*.019f;
        boolean second=NpcHeldMesh.hasSecond(a.weapon);
        // Hands anchored against the model, with the opposite arm across longer props.
        m.box(.199f,.961f+bob,.123f,.294f,1.138f+bob,.238f,sleeve);
        m.box(.206f,1.104f+bob,.191f,.301f,1.184f+bob,.287f,glove);
        if(second){
            m.box(-.293f,.988f+bob,.095f,-.198f,1.143f+bob,.207f,sleeve);
            m.box(-.306f,1.122f+bob,.156f,-.203f,1.203f+bob,.244f,glove);
        }else if(!NpcHeldMesh.compact(a.weapon)){
            if(detailed)m.bridge(-.225f,1.003f,.153f,.196f,1.113f+bob,.418f,.052f,.050f,sleeve);
            m.box(.181f,1.114f+bob,.381f,.263f,1.205f+bob,.475f,glove);
        }
        m.propVertices+=NpcHeldMesh.append(m.mesh,a.weapon,a.weaponSkin,a.x,a.z,a.yaw,bob,detailed&&highProp);
    }

    private void buildRelay(Game.Frame f,int tier){
        if(f.mode==MatchMode.DEATHMATCH)return;
        final float x=f.map.relayX+.5f,z=f.map.relayZ+.5f;
        final int sides=cachedLandscape.theme!=2?4:8;
        final float rotate=cachedLandscape.theme==0?(float)Math.PI*.25f:(float)Math.PI*.125f;
        disk(relay,x,z,.64f,.64f,.009f,12,RELAY_INK);
        if(f.mode==MatchMode.DEVICE){
            buildDevice(f,x,z,sides,rotate,tier);
            return;
        }

        final float p=Math.max(f.relayProgressA,f.relayProgressB);
        final float[] tint=teamColor(f.flagSide);
        ring(relay,x,.019f,z,1.1f,.075f,sides,rotate,1f,tint);
        ring(relay,x,.022f,z,1.46f,.024f,sides,rotate,1f,mix(tint,RELAY_INK,.27f));
        ring(relay,x,.024f,z,1.60f,.039f,24,0f,bounded(p,0,1),tint);
        // Low diamond plinth, tall pole, contrasting top ornament, and actual fabric
        // strips. Flag height is the match-published value, never a renderer guess.
        actorBuilder.start(relay,x,0,z,0);
        actorBuilder.facets(0,.026f,0,.24f,.24f,.178f,.15f,.15f,RELAY_INK);
        actorBuilder.box(-.038f,.16f,-.038f,.038f,2.38f,.038f,METAL);
        jewel(relay,x,2.38f,z,.084f,.43f,WHITE,false);
        final float top=.77f+1.53f*bounded(f.flagHeight,0,1),width=.87f;
        final float ribbon=.45f, gust=f.arenaTime*4.4f;
        // The two broad sides share seams. Alternating weave panels keep the flag
        // readable against both warm red cliffs and cool gallery walls.
        for(int i=0;i<6;i++){
            float s0=i/6f,s1=(i+1)/6f;
            float wave0=.12f*s0*(float)Math.sin(gust-s0*3.1f),wave1=.12f*s1*(float)Math.sin(gust-s1*3.1f);
            float x0=x+.024f+.73f*width*s0-.68f*wave0,x1=x+.024f+.73f*width*s1-.68f*wave1;
            float z0=z+.024f+.68f*width*s0+.73f*wave0,z1=z+.024f+.68f*width*s1+.73f*wave1;
            float y0=top-.068f*s0,y1=top-.068f*s1;
            float[] cloth=i%2==0?tint:mix(tint,WHITE,.14f);
            relay.quad(x0,y0,z0,x1,y1,z1,x1,y1-ribbon,z1,x0,y0-ribbon,z0,cloth);
            relay.quad(x0,y0-.065f,z0-.004f,x0,y0-.115f,z0-.004f,
                x1,y1-.115f,z1-.004f,x1,y1-.065f,z1-.004f,mix(tint,WHITE,.47f));
        }
    }
    private void buildDevice(Game.Frame f,float x,float z,int sides,float rotate,int tier){
        // An immaterial, spinning game glyph and progress rings. No modeled hardware.
        float[] tint=f.deviceLit?teamColor(f.deviceAttackers):RELAY_IDLE;
        float spin=f.arenaTime*1.35f;
        float phase=(float)Math.sin(f.arenaTime*(f.deviceLit?7.2f:2.4f));
        ring(relay,x,.019f,z,1.90f,.045f,sides,rotate,1f,mix(tint,RELAY_INK,.18f));
        ring(relay,x,.023f,z,1.12f,.094f,10,spin*.30f,1f,tint);
        if(f.deviceLit)ring(relay,x,.027f,z,1.56f,.051f,30,0,bounded(f.deviceRemaining/40f,0,1),WHITE);
        if(f.deviceProgress>.001f)ring(relay,x,.031f,z,1.30f,.058f,26,0,bounded(f.deviceProgress,0,1),WHITE);
        float yy=(f.deviceLit?1.27f:.83f)+phase*.085f;
        jewel(relay,x,yy,z,f.deviceLit?.30f:.21f,spin,tint,tier>=2);
        ring(relay,x,yy,z,.59f,.024f,12,-spin,.83f,mix(tint,WHITE,.36f));
        if(tier>=1) for(int i=0;i<3;i++){
            float a=spin+i*2.0944f,r=.51f+(i%2)*.10f;
            jewel(relay,x+r*(float)Math.cos(a),yy-.18f+(i%2)*.36f,
                z+r*(float)Math.sin(a),.067f,-a,tint,false);
        }
    }

    private void drawEffects(Game.EffectView[] effects,Game.Frame frame,int tier,boolean particles,float far,float sceneFar,float haze){
        if(effects.length==0)return;
        // The lowest preset fogs scenery heavily after a short distance. Preserve contrast
        // inside that same visible range for essential game effects; the near/far clipping,
        // solid terrain depth buffer, occlusion and outside() distance test are unchanged.
        if(haze<.06f)GLES20.glUniform1f(uFar,Math.max(far*1.35f,19f));
        impulses.reset();
        for(Game.EffectView e:effects){
            if(e.kind>=2||outside(e,frame,sceneFar))continue;
            UtilityWorld.pod(impulses,e,frame);
        }
        GLES20.glUniform1f(uAlpha,1f);
        drawDynamic(impulses);
        for(Game.EffectView e:effects){
            if(e.kind!=2||outside(e,frame,sceneFar))continue;
            final float remain=bounded(e.life/Math.max(.05f,e.maxLife),0,1),grow=1f-remain;
            final float radius=Math.max(.08f,e.radius*(.23f+.77f*grow));
            final float[] shade=AMBER;
            impulses.reset();
            UtilityWorld.wave(impulses,e,frame,grow);
            ring(impulses,e.x,Math.max(.035f,e.y-.080f),e.z,radius,.10f+.080f*remain,tier>=2?28:12,grow,1,shade);
            if(particles){
                ring(impulses,e.x,Math.max(.14f,e.y)+.4f*grow,e.z,radius*.72f,.038f,tier>=3?22:14,-grow,1,shade);
                for(int n=0;n<6+tier*4;n++){
                    float a=n*2.3999632f,r=radius*(.37f+(n%7)*.087f);
                    jewel(impulses,e.x+r*(float)Math.cos(a),e.y+.15f+grow*(.27f+(n%4)*.21f),
                        e.z+r*(float)Math.sin(a),.045f+.024f*remain,a,shade,false);
                }
            }
            beginBlend(false);
            GLES20.glUniform1f(uAlpha,.91f*bounded(remain*3.25f,0,1));
            drawDynamic(impulses);
            endBlend();
        }
        for(Game.EffectView e:effects){
            if(e.kind!=3||outside(e,frame,sceneFar))continue;
            final float age=e.maxLife-e.life;
            final float envelope=bounded(e.life/.62f,0f,1f)*(.18f+.82f*bounded(age/.34f,0f,1f));
            if(envelope<.01f)continue;
            final float r=SmokeOcclusion.visualRadius(e.radius,e.life,e.maxLife);
            final float y=e.y+.66f;
            clouds.reset();
            final int segments=tier>=4?16:tier>=2?12:9;
            billow(clouds,e.x,y,e.z,r,segments,tier>=2?5:3);
            // A low lobe makes the covered floor visible as mist, not an open seam.
            if(SmokeOcclusion.hasGroundSkirt(e.y,r))
                billow(clouds,e.x,.37f,e.z,r*.84f,segments,3);
            // An uneven second lobe makes the field distinct from a single static sphere on low.
            billow(clouds,e.x+r*.40f,y+.16f,e.z+r*.18f,r*.67f,8,3);
            // Do not turn off an obscuring game object with the cosmetic particles switch.
            if(particles&&tier>=2){
                for(int i=0;i<(tier>=4?5:3);i++){
                    float a=i*2.3999632f+e.life*.04f;
                    billow(clouds,e.x+r*.43f*(float)Math.cos(a),y+.23f+(i%3)*.10f,
                        e.z+r*.43f*(float)Math.sin(a),r*(.52f+(i%3)*.06f),9,3);
                }
            }
            beginBlend(false);
            GLES20.glUniform1f(uAlpha,.69f*envelope);
            drawDynamic(clouds);
            endBlend();
        }
        GLES20.glUniform1f(uFar,far);
    }

    private static boolean outside(Game.EffectView e,Game.Frame f,float far){
        final float r=far+Math.max(.12f,e.radius),dx=e.x-f.x,dz=e.z-f.z;
        return dx*dx+dz*dz>r*r;
    }

    private static void ring(Mesh m,float x,float y,float z,float r,float width,int sides,float angle,float fraction,float[] shade){
        if(fraction<=0f)return;
        float ri=Math.max(.001f,r-width);
        final double turn=Math.PI*2;
        for(int i=0;i<sides&&i<sides*fraction;i++){
            double a=angle+i*turn/sides,b=angle+Math.min(i+1f,sides*fraction)*turn/sides;
            float ax=(float)Math.cos(a),az=(float)Math.sin(a),bx=(float)Math.cos(b),bz=(float)Math.sin(b);
            m.quad(x+ax*ri,y,z+az*ri,x+ax*r,y,z+az*r,x+bx*r,y,z+bz*r,x+bx*ri,y,z+bz*ri,shade);
        }
    }

    private static void jewel(Mesh m,float x,float y,float z,float r,float a,float[] c,boolean split){
        for(int k=0;k<4;k++){
            double p=a+k*Math.PI*.5,q=p+Math.PI*.5;
            float ax=x+r*(float)Math.cos(p),az=z+r*(float)Math.sin(p);
            float bx=x+r*(float)Math.cos(q),bz=z+r*(float)Math.sin(q);
            final float[] facet=split&&k%2==0?mix(c,WHITE,.38f):c;
            m.tri(x,y+r*1.30f,z,ax,y,az,bx,y,bz,facet);
            m.tri(bx,y,bz,ax,y,az,x,y-r*1.18f,z,k%2==0?scale(c,.64f):c);
        }
    }

    private static void billow(Mesh m,float x,float y,float z,float r,int slices,int bands){
        // Stylized translucent mist, not a physical smoke simulation.
        for(int band=0;band<bands;band++){
            double u=(band/(float)bands-.5)*Math.PI;
            double v=((band+1f)/bands-.5)*Math.PI;
            float ya=y+(float)Math.sin(u)*r*.58f,yb=y+(float)Math.sin(v)*r*.58f;
            float ra=(float)Math.cos(u)*r,rb=(float)Math.cos(v)*r;
            for(int i=0;i<slices;i++){
                double a=(i-.5*band)*Math.PI*2/slices,b=a+Math.PI*2/slices;
                double shift=-Math.PI/slices;
                float mix=(band+.4f*(i%2))/(bands+.6f);
                m.quad(x+ra*(float)Math.cos(a),Math.max(.04f,ya),z+ra*(float)Math.sin(a),
                    x+ra*(float)Math.cos(b),Math.max(.04f,ya),z+ra*(float)Math.sin(b),
                    x+rb*(float)Math.cos(b+shift),Math.max(.05f,yb),z+rb*(float)Math.sin(b+shift),
                    x+rb*(float)Math.cos(a+shift),Math.max(.05f,yb),z+rb*(float)Math.sin(a+shift),mix(CLOUD_SHADOW,CLOUD_LIGHT,mix));
            }
        }
    }

    private void drawNpcFlashes(Game.Frame frame,float far){
        if(frame.botFlashes.length==0)return;
        // The small gameplay cue survives low/particles-off presets. All flashes share
        // one batch and the arena depth buffer still hides them behind solid geometry.
        impulses.reset();
        for(Game.BotFlashView f:frame.botFlashes){
            float eyeX=f.x-frame.x,eyeZ=f.z-frame.z;
            // The new catalog tip can extend beyond the cloud. Never publish an
            // isolated flare from a figure whose whole silhouette was just suppressed.
            if(eyeX*eyeX+eyeZ*eyeZ>(far+1f)*(far+1f)||smoke.hidesActor(f.ownerX,f.ownerZ)||
                smoke.hidesActor(f.x,f.z))continue;
            final float y=1.30f;
            float clear=smoke.traceFraction(f.x,y,f.z,f.endX,f.endY,f.endZ);
            if(clear<=.01f)continue;
            float dx=(f.endX-f.x)*clear,dz=(f.endZ-f.z)*clear,len=(float)Math.hypot(dx,dz);
            if(len<.1f)continue;
            float ex=f.x+dx,ey=y+(f.endY-y)*clear,ez=f.z+dz;
            float age=1f-bounded(f.life/.17f,0f,1f);
            float ink=.023f+.017f*(1f-age),rx=dz*ink/len,rz=-dx*ink/len;
            float start=age*.52f;
            float sx=f.x+dx*start,sy=y+(ey-y)*start,sz=f.z+dz*start;
            float[] tint=teamColor(f.team);
            impulses.quad(sx-rx,sy,sz-rz,sx+rx,sy,sz+rz,ex+rx,ey,ez+rz,ex-rx,ey,ez-rz,tint);
            impulses.quad(sx,sy-ink,sz,sx,sy+ink,sz,ex,ey+ink,ez,ex,ey-ink,ez,tint);
            if(age<.64f)jewel(impulses,f.x,y,f.z,.09f+(.64f-age)*.12f,age*3.1f,tint,false);
        }
        beginBlend(true);
        GLES20.glUniform1f(uAlpha,.76f);
        drawDynamic(impulses);
        endBlend();
    }

    private void buildShot(Game.Frame frame) {
        final float ax = frame.shotX, ay = frame.shotY, az = frame.shotZ;
        float clear=smoke.traceFraction(ax,ay,az,frame.shotEndX,frame.shotEndY,frame.shotEndZ);
        if(clear<=.01f)return;
        final float bx=ax+(frame.shotEndX-ax)*clear,by=ay+(frame.shotEndY-ay)*clear,bz=az+(frame.shotEndZ-az)*clear;
        float dx = bx-ax, dy = by-ay, dz = bz-az;
        float length = (float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        if (length < .27f) return;
        float n = 1f/length;
        float now = bounded(1f-frame.shotLife/.12f,0f,1f);
        float tail = Math.max(.40f,length*(now*.70f));
        float sx=ax + dx*tail*n, sy=ay + dy*tail*n, sz=az + dz*tail*n;
        float blur = .019f+frame.shotLife*.058f;
        float horizontal = (float)Math.sqrt(dx*dx+dz*dz);
        float rx = horizontal < .001f ? blur : dz/horizontal*blur;
        float rz = horizontal < .001f ? 0f : -dx/horizontal*blur;
        impulses.quad(sx-rx,sy,sz-rz,sx+rx,sy,sz+rz,bx+rx,by,bz+rz,bx-rx,by,bz-rz,TRACER);
        impulses.quad(sx,sy-blur,sz,sx,sy+blur,sz,bx,by+blur,bz,bx,by-blur,bz,TRACER);
        if(clear<.999f || smoke.hidesActor(frame.shotEndX,frame.shotEndZ))return;
        float[] hue = frame.hit ? HIT : TRACER;
        float ex = bx-dx*n*.04f, ey=by-dy*n*.04f, ez=bz-dz*n*.04f;
        for (int i=0;i<6;i++) {
            float a = i * 2.3999632f + .3f;
            float s = (float)Math.sin(a), c = (float)Math.cos(a);
            float r = .065f+now*(.22f+.03f*(i%3));
            float px=ex+c*r, py=ey+s*r*.65f, pz=ez+s*r*.72f;
            float k = .038f*(1f-now*.7f);
            impulses.tri(px-k,py,pz,px+k,py,pz,px,py+k*1.6f,pz,hue);
            impulses.tri(px,py,pz-k,px,py,pz+k,px,py+k*1.6f,pz,hue);
        }
    }

    private static void disk(Mesh mesh,float x,float z,float rx,float rz,float y,int sides,float[] c) {
        float ax=x+rx, az=z;
        for (int i=1;i<=sides;i++) {
            float t=(float)(2d*Math.PI*i/sides);
            float bx=x+(float)Math.cos(t)*rx,bz=z+(float)Math.sin(t)*rz;
            mesh.tri(x,y,z,ax,y,az,bx,y,bz,c);
            ax=bx;az=bz;
        }
    }



    // Surface-local U goes visually left to right when seen from the neighboring tile.
    private static void face(Mesh m,int x,int z,int side,float u0,float y0,float u1,float y1,float inset,float[] c) {
        if(y1<=y0)return;
        switch(side){
            case 0:
                m.quad(x+u0,y0,z-inset,x+u1,y0,z-inset,x+u1,y1,z-inset,x+u0,y1,z-inset,c);break;
            case 1:
                m.quad(x+1+inset,y0,z+u0,x+1+inset,y0,z+u1,x+1+inset,y1,z+u1,x+1+inset,y1,z+u0,c);break;
            case 2:
                m.quad(x+1-u0,y0,z+1+inset,x+1-u1,y0,z+1+inset,x+1-u1,y1,z+1+inset,x+1-u0,y1,z+1+inset,c);break;
            default:
                m.quad(x-inset,y0,z+1-u0,x-inset,y0,z+1-u1,x-inset,y1,z+1-u1,x-inset,y1,z+1-u0,c);break;
        }
    }

    private static final class Model {
        Mesh mesh;int propVertices;
        float x,y,z,c,s;
        void start(Mesh mesh,float x,float y,float z,float yaw){
            this.mesh=mesh;this.x=x;this.y=y;this.z=z;
            c=(float)Math.cos(yaw*TO_RAD);s=(float)Math.sin(yaw*TO_RAD);
        }
        private static final float[] RING_X={-.61f,.61f,1,1,.61f,-.61f,-1,-1};
        private static final float[] RING_Z={-1,-1,-.60f,.60f,1,1,.60f,-.60f};
        private static final float[] LIGHTING={.59f,.72f,.84f,1.06f,1.24f,1.09f,.84f,.67f};
        void bridge(float x0,float y0,float z0,float x1,float y1,float z1,float width,float height,float[] color){
            float ax=x+(x0-width)*c+z0*s,az=z-(x0-width)*s+z0*c;
            float bx=x+(x0+width)*c+z0*s,bz=z-(x0+width)*s+z0*c;
            float cx=x+(x1+width)*c+z1*s,cz=z-(x1+width)*s+z1*c;
            float dx=x+(x1-width)*c+z1*s,dz=z-(x1-width)*s+z1*c;
            float lo=y+y0-height,hi=y+y0+height,lo2=y+y1-height,hi2=y+y1+height;
            mesh.quad(ax,hi,az,bx,hi,bz,cx,hi2,cz,dx,hi2,dz,color,1.06f);
            mesh.quad(ax,lo,az,ax,hi,az,dx,hi2,dz,dx,lo2,dz,color,.91f);
            mesh.quad(bx,hi,bz,bx,lo,bz,cx,lo2,cz,cx,hi2,cz,color,.75f);
            mesh.quad(ax,lo,az,bx,lo,bz,cx,lo2,cz,dx,lo2,dz,color,.69f);
        }
        // An octagonal frustum with directionally shaded facets, not an axis-aligned cube.
        void facets(float xc,float y0,float zc,float rx0,float rz0,float y1,float rx1,float rz1,float[] color){
            float bx=x+xc*c+zc*s,bz=z-xc*s+zc*c,ya=y+y0,yb=y+y1;
            for(int i=0;i<8;i++){
                int j=(i+1)&7;
                float ux=RING_X[i],uz=RING_Z[i],vx=RING_X[j],vz=RING_Z[j];
                float ax=bx+ux*rx0*c+uz*rz0*s,az=bz-ux*rx0*s+uz*rz0*c;
                float dx=bx+vx*rx0*c+vz*rz0*s,dz=bz-vx*rx0*s+vz*rz0*c;
                float ex=bx+ux*rx1*c+uz*rz1*s,ez=bz-ux*rx1*s+uz*rz1*c;
                float fx=bx+vx*rx1*c+vz*rz1*s,fz=bz-vx*rx1*s+vz*rz1*c;
                mesh.quad(ax,ya,az,dx,ya,dz,fx,yb,fz,ex,yb,ez,color,LIGHTING[i]);
                if(i>0&&i<7)mesh.tri(bx+RING_X[0]*rx1*c+RING_Z[0]*rz1*s,yb,
                    bz-RING_X[0]*rx1*s+RING_Z[0]*rz1*c,ex,yb,ez,fx,yb,fz,color);
            }
        }
        void box(float x0,float y0,float z0,float x1,float y1,float z1,float[] color){
            float ax=x+x0*c+z0*s, az=z-x0*s+z0*c;
            float bx=x+x1*c+z0*s, bz=z-x1*s+z0*c;
            float cx=x+x1*c+z1*s, cz=z-x1*s+z1*c;
            float dx=x+x0*c+z1*s, dz=z-x0*s+z1*c;
            y0+=y;y1+=y;
            mesh.quad(ax,y0,az,bx,y0,bz,bx,y1,bz,ax,y1,az,color,.68f);
            mesh.quad(bx,y0,bz,cx,y0,cz,cx,y1,cz,bx,y1,bz,color,.82f);
            mesh.quad(cx,y0,cz,dx,y0,dz,dx,y1,dz,cx,y1,cz,color,1.0f);
            mesh.quad(dx,y0,dz,ax,y0,az,ax,y1,az,dx,y1,dz,color,.92f);
            mesh.quad(ax,y1,az,bx,y1,bz,cx,y1,cz,dx,y1,dz,color,1.13f);
        }
    }

    static final class Mesh implements NpcHeldMesh.Sink {
        float[] data;
        FloatBuffer floats;
        int size;
        Mesh(int capacity){data=new float[capacity];}
        void reset(){size=0;}
        FloatBuffer buffer(){
            if(floats==null||floats.capacity()<size)floats=allocate(Math.max(data.length,size));
            floats.clear();
            floats.put(data,0,size).position(0);
            return floats;
        }
        @Override public void vert(float x,float y,float z,float r,float g,float b) {
            if(size+FLOATS>data.length)data=Arrays.copyOf(data,Math.max(size+FLOATS,data.length*2));
            data[size++]=x;data[size++]=y;data[size++]=z;data[size++]=r;data[size++]=g;data[size++]=b;
        }
        void tri(float x,float y,float z,float x1,float y1,float z1,float x2,float y2,float z2,float[] c) {
            vert(x,y,z,c[0],c[1],c[2]);vert(x1,y1,z1,c[0],c[1],c[2]);vert(x2,y2,z2,c[0],c[1],c[2]);
        }
        void flat(float x,float y,float z,float x2,float z2,float[] c) {
            quad(x,y,z,x2,y,z,x2,y,z2,x,y,z2,c);
        }
        void quad(float x,float y,float z,float x1,float y1,float z1,float x2,float y2,float z2,float x3,float y3,float z3,float[] c) {
            quad(x,y,z,x1,y1,z1,x2,y2,z2,x3,y3,z3,c,1f);
        }
        void quad(float x,float y,float z,float x1,float y1,float z1,float x2,float y2,float z2,float x3,float y3,float z3,float[] c,float k) {
            final float r=c[0]*k,g=c[1]*k,b=c[2]*k;
            vert(x,y,z,r,g,b);vert(x1,y1,z1,r,g,b);vert(x2,y2,z2,r,g,b);
            vert(x,y,z,r,g,b);vert(x2,y2,z2,r,g,b);vert(x3,y3,z3,r,g,b);
        }
    }

    private static FloatBuffer allocate(int n) {return ByteBuffer.allocateDirect(n*4).order(ByteOrder.nativeOrder()).asFloatBuffer();}
    private static int attr(int p,String n){return GLES20.glGetAttribLocation(p,n);}
    private static int uni(int p,String n){return GLES20.glGetUniformLocation(p,n);}
    private static int shader(int type,String source){
        int shader=GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader,source);GLES20.glCompileShader(shader);
        int[] ok=new int[1];
        GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0){String log=GLES20.glGetShaderInfoLog(shader);GLES20.glDeleteShader(shader);throw new IllegalStateException("Frontgrid GL shader: "+log);}
        return shader;
    }
    private static int link(String vert,String frag){
        int a=shader(GLES20.GL_VERTEX_SHADER,vert),b=shader(GLES20.GL_FRAGMENT_SHADER,frag),p=GLES20.glCreateProgram();
        GLES20.glAttachShader(p,a);GLES20.glAttachShader(p,b);GLES20.glLinkProgram(p);
        GLES20.glDeleteShader(a);GLES20.glDeleteShader(b);
        int[] ok=new int[1];
        GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);
        if(ok[0]==0){String log=GLES20.glGetProgramInfoLog(p);GLES20.glDeleteProgram(p);throw new IllegalStateException("Frontgrid GL program: "+log);}
        return p;
    }
    private static float bounded(float v,float lo,float hi){return Math.max(lo,Math.min(v,hi));}
    private static float[] mix(float[] a,float[] b,float k){return new float[]{a[0]*(1f-k)+b[0]*k,a[1]*(1f-k)+b[1]*k,a[2]*(1f-k)+b[2]*k};}
    private static float[] scale(float[] c,float k){return new float[]{c[0]*k,c[1]*k,c[2]*k};}
    private static int hash(int x,int z){int k=(x*374761393+z*668265263)^0x4ab3a36a; k=(k^(k>>>13))*1274126177;return (k^(k>>>16)) & 0x7fffffff;}
}

