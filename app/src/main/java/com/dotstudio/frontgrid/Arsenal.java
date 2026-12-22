package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Fictional, game-balanced gear and original procedural viewmodels. No borrowed assets. */
public final class Arsenal {
    private Arsenal() {}

    public static final int COLLECTION=0, SIDEARM=1, SMG=2, SHOTGUN=3, RIFLE=4, PRECISION=5, SUPPORT=6;
    public static final int LEGACY_COUNT=8;
    public static final String[] GROUP_LABELS={"Оригиналы","Пистолеты","ПП","Дробовики","Автоматы","Снайперские","Пулемёты"};
    static final String[] GROUP_KINDS={"Оригинал","Пистолет","Пистолет-пулемёт","Дробовик","Автомат","Снайперская","Пулемёт"};

    public static final class Skin {
        public final String name;
        public final int base, accent, pattern;
        Skin(String name, int base, int accent, int pattern) {
            this.name = name;
            this.base = base;
            this.accent = accent;
            this.pattern = pattern;
        }
    }

    public static final class Weapon {
        public final String id, name, kind, description, modeLabel;
        public final int price, mode, group;
        public final boolean supportsQuietModule, alternateEffect;
        final int profile;
        public final int mag, reserve, pellets, damage;
        public final float interval, reload, kickPitch, kickYaw, spread;
        public final boolean automatic;
        public final Skin[] skins;
        private Weapon(String id, String name, String kind, String description, String modeLabel, int price, int mode,
                       int mag, int reserve, int pellets, int damage,
                       float interval, float reload, float kickPitch, float kickYaw, float spread, boolean automatic,
                       Skin first, Skin second) {
            this(id,name,kind,description,modeLabel,price,mode,mag,reserve,pellets,damage,
                 interval,reload,kickPitch,kickYaw,spread,automatic,COLLECTION,-1,false,false,first,second);
        }
        Weapon(String id,String name,String kind,String description,String modeLabel,int price,int mode,
               int mag,int reserve,int pellets,int damage,float interval,float reload,float kickPitch,
               float kickYaw,float spread,boolean automatic,int group,int profile,boolean quiet,boolean alternate,
               Skin first,Skin second) {
            this.id=id;this.group=group;this.profile=profile;this.supportsQuietModule=quiet;this.alternateEffect=alternate;
            this.name = name; this.kind = kind; this.description = description;
            this.modeLabel=modeLabel; this.price=price; this.mode=mode;
            this.mag = mag; this.reserve = reserve; this.pellets = pellets; this.damage = damage;
            this.interval = interval; this.reload = reload; this.kickPitch = kickPitch;
            this.kickYaw = kickYaw; this.spread = spread; this.automatic = automatic;
            this.skins = new Skin[]{first, second};
        }
    }

    // Timings, capacities and camera angles are arbitrary gameplay values.
    public static final Weapon[] ALL = ExpeditionCatalog.appendTo(new Weapon[] {
        new Weapon("quartz7","Кварц-7", "Пистолет", "Одиночный импульс. Лёгкий и предсказуемый.",
            "ОДИНОЧНЫЙ", 0, WeaponRhythm.CLASSIC, 10, 50, 1, 38, .32f, 1.15f, 1.20f, .32f, .55f, false,
            new Skin("Ледорез", 0xff3f7185, 0xffadf1f0, 0),
            new Skin("Гранатовый ток", 0xff6d3048, 0xffffacbc, 1)),
        new Weapon("vortex-m","Вихрь-М", "Пистолет-пулемёт", "Высокий темп. Удобен короткими сериями.",
            "БЫСТРЫЙ АВТО", 850, WeaponRhythm.CLASSIC, 32, 128, 1, 19, .092f, 1.55f, .73f, .62f, 1.10f, true,
            new Skin("Спектр", 0xff48417a, 0xff8eecfd, 2),
            new Skin("Зелёный шум", 0xff335b44, 0xffc7ea87, 3)),
        new Weapon("contour4","Контур-4", "Карабин", "Сильный импульс. Длинные серии уводят прицел.",
            "РОВНЫЙ АВТО", 1250, WeaponRhythm.CLASSIC, 26, 104, 1, 29, .146f, 1.82f, 1.60f, .78f, .68f, true,
            new Skin("Медный шторм", 0xff874d33, 0xffffc67f, 4),
            new Skin("Синяя орбита", 0xff2e507e, 0xff8fbdff, 5)),
        new Weapon("thunder2","Гром-2", "Дробовик", "Широкий залп для игры вблизи. Тяжёлый толчок.",
            "ЗАЛП", 1000, WeaponRhythm.CLASSIC, 6, 30, 7, 16, .69f, 2.23f, 3.40f, 1.11f, 5.2f, false,
            new Skin("Искры", 0xff69433c, 0xffffe66b, 6),
            new Skin("Полярная ночь", 0xff4a4b67, 0xffe6c6ff, 7)),
        // Append only: slots 0–3 and their saved skins are from the original release.
        new Weapon("binom","Бином", "Парный импульс", "Касание даёт два импульса подряд. Между парами нужна пауза.",
            "ДВОЙНОЙ ТАКТ", 650, WeaponRhythm.PAIR, 12, 60, 1, 27,
            .47f, 1.48f, 1.04f, .88f, .78f, false,
            new Skin("Два берега", 0xff315961, 0xffa3ffdb, 8),
            new Skin("Семафор", 0xff854046, 0xffffe782, 9)),
        new Weapon("loom","Ткач", "Разгон", "Держи огонь: темп растёт. Отпустишь, и придётся разгоняться заново.",
            "РАЗГОН", 1450, WeaponRhythm.LOOM, 42, 126, 1, 18,
            .242f, 2.64f, .67f, 1.06f, 1.23f, true,
            new Skin("Муар", 0xff574273, 0xffe6affe, 10),
            new Skin("Узелки", 0xff355645, 0xffd7f298, 11)),
        new Weapon("prism","Витраж", "Складной веер", "Вблизи бьёт веером. Прицел собирает его в один точный луч с меньшим общим уроном.",
            "ВЕЕР / ЛУЧ", 1150, WeaponRhythm.PRISM, 8, 40, 5, 14,
            .44f, 1.75f, 1.86f, .45f, 4.65f, false,
            new Skin("Роза ветров", 0xff465a8e, 0xffe7d5ff, 12),
            new Skin("Соты", 0xff7b4830, 0xffffcd82, 13)),
        new Weapon("chime","Камертон", "Резонатор", "После паузы бьёт втрое сильнее. Частые касания дают слабый отзвук.",
            "РЕЗОНАНС", 1550, WeaponRhythm.CHIME, 7, 35, 1, 24,
            .29f, 1.98f, 2.52f, .26f, .33f, false,
            new Skin("Капелла", 0xff354568, 0xffffd6a0, 14),
            new Skin("Солнечный круг", 0xff72543c, 0xffb5fbf0, 15))
    });

    public static int indexOf(String id) {
        if(id!=null)for(int i=0;i<ALL.length;i++) if(ALL[i].id.equals(id))return i;
        return -1;
    }

    private static final int SHADOW = 0xff131821;
    private static final int EDGE = 0xff26303b;
    private static final int GLOVE = 0xff252b35;
    private static final int SLEEVE = 0xff313d4d;
    private static final int VOID = 0xff091016;
    private static final ThreadLocal<Path> PATH = new ThreadLocal<Path>() {
        @Override protected Path initialValue() { return new Path(); }
    };

    private static int clamp(int x, int length) { return x < 0 ? 0 : Math.min(x, length - 1); }
    private static float unit(float x) { return Math.max(0, Math.min(1, x)); }

    private static int blend(int first, int second, float ratio) {
        int ar = (first >>> 16) & 255, ag = (first >>> 8) & 255, ab = first & 255;
        int br = (second >>> 16) & 255, bg = (second >>> 8) & 255, bb = second & 255;
        return 0xff000000 | ((ar + (int)((br-ar)*ratio)) << 16)
                | ((ag + (int)((bg-ag)*ratio)) << 8) | (ab + (int)((bb-ab)*ratio));
    }

    private static void color(Paint p, int color) { p.setStyle(Paint.Style.FILL); p.setColor(color); }

    private static void poly(Canvas c, Paint p, int color, float... xy) {
        Path path = PATH.get(); path.rewind(); path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i+1]);
        path.close(); color(p, color); c.drawPath(path, p);
    }

    private static void line(Canvas c, Paint p, int color, float width, float x, float y, float x2, float y2) {
        color(p, color); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x, y, x2, y2, p);
    }

    private static void circle(Canvas c, Paint p, int color, float x, float y, float radius) {
        color(p, color); c.drawCircle(x,y,radius,p);
    }

    private static void surface(Canvas c, Paint p, Skin skin, boolean detail, float x, float y, float size) {
        if(skin.pattern>=16){ExpeditionArt.surface(c,p,skin,detail,x,y,size);return;}
        final int accent = skin.accent, dim = blend(skin.base, accent, .56f);
        c.save(); c.translate(x,y); c.scale(size,size);
        switch(skin.pattern) {
            case 0:
                poly(c,p,accent,-20,10,-10,-15,2,-14,-7,10);
                poly(c,p,dim,-5,10,5,-14,18,-13,8,10);
                if(detail) line(c,p,accent,1.3f,16,6,26,-13);
                break;
            case 1:
                poly(c,p,accent,-22,4,-12,-6,-2,4,-12,14);
                poly(c,p,dim,-4,-1,6,-11,16,-1,6,9);
                if(detail) poly(c,p,accent,13,-4,20,-11,27,-4,20,3);
                break;
            case 2:
                line(c,p,accent,2.5f,-20,6,-10,-10);
                line(c,p,accent,2.5f,-10,-10,5,5);
                line(c,p,accent,2.5f,5,5,22,-9);
                if(detail) { circle(c,p,accent,-20,6,2.8f); circle(c,p,accent,22,-9,2.8f); }
                break;
            case 3:
                poly(c,p,dim,-25,0,-12,-11,-4,-6,6,-12,15,-8,25,-10,21,0,9,6,0,2,-10,9,-20,7);
                if(detail) { poly(c,p,accent,-20,5,-11,-1,-5,1,-13,8); poly(c,p,accent,4,-2,13,-8,18,-5,10,2); }
                break;
            case 4:
                poly(c,p,accent,-22,12,1,-15,9,-15,-13,12);
                poly(c,p,dim,-10,12,12,-15,20,-15,0,12);
                if(detail) line(c,p,accent,1.3f,5,10,24,-15);
                break;
            case 5:
                color(p,accent); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.7f);
                c.drawOval(-22,-7,23,9,p);
                c.save();c.rotate(-24);
                c.drawOval(-16,-9,17,9,p);c.restore();
                circle(c,p,accent,15,-7,3.8f);
                if(detail) circle(c,p,dim,-11,5,2);
                break;
            case 6:
                poly(c,p,accent,-23,10,-12,-10,-5,-10,-11,0,0,-2,-10,13,-14,12,-9,5);
                poly(c,p,dim,4,9,11,-10,23,-12,16,0,22,-1,11,11);
                if(detail) circle(c,p,accent,22,6,2.6f);
                break;
            case 7:
                poly(c,p,accent,-24,8,-12,-7,0,8,-6,8,-12,-1,-18,8);
                poly(c,p,dim,-3,8,11,-13,26,8,19,8,11,-6,3,8);
                if(detail) circle(c,p,accent,19,-9,2.4f);
                break;
            case 8: // two stepped shorelines, separated by open water
                poly(c,p,accent,-25,-10,-15,-10,-15,-7,-4,-7,-4,-4,4,-4,4,-1,-11,-1,-11,-4,-21,-4,-21,-6,-25,-6);
                poly(c,p,dim,-8,10,1,10,1,6,9,6,9,3,18,3,18,0,26,0,26,6,19,6,19,9,10,9,10,12,-8,12);
                if(detail){line(c,p,dim,1.4f,-23,3,-16,3);line(c,p,accent,1.4f,11,-7,19,-7);}
                break;
            case 9: // signal discs and a little offset arm
                circle(c,p,dim,-14,0,8);circle(c,p,skin.base,-14,0,4);
                circle(c,p,accent,6,-5,6);line(c,p,dim,2.6f,11,-4,24,3);
                line(c,p,accent,2.5f,18,7,24,3);if(detail)circle(c,p,accent,-14,0,1.8f);
                break;
            case 10: // three non-parallel woven waves
                for(int band=-1;band<=1;band++){
                    float y0=band*6+(float)Math.sin(-1.9f+band*.65f)*3.7f;
                    for(int i=1;i<=8;i++){
                        float y1=band*6+(float)Math.sin(-1.9f+i*.65f+band*.65f)*3.7f;
                        line(c,p,band==0?accent:dim,band==0?2.7f:1.55f,-24+(i-1)*6,y0,-24+i*6,y1);y0=y1;
                    }
                }
                if(detail)circle(c,p,accent,-19,-9,1.6f);
                break;
            case 11: // three interlocked woven crosses
                for(int i=0;i<3;i++){
                    int cx=-16+i*16,cy=(i==1?-4:4);
                    poly(c,p,i==1?accent:dim,cx-7,cy-2,cx-2,cy-2,cx-2,cy-8,cx+2,cy-8,cx+2,cy-2,
                         cx+7,cy-2,cx+7,cy+2,cx+2,cy+2,cx+2,cy+8,cx-2,cy+8,cx-2,cy+2,cx-7,cy+2);
                    if(detail)line(c,p,skin.base,1.2f,cx-3,cy+1,cx+3,cy+1);
                }
                break;
            case 12: // asymmetric compass rose: split each point into two paper faces
                poly(c,p,accent,-2,0,0,-13,4,-2,22,-4,6,2,1,14,-3,3,-23,6);
                poly(c,p,dim,-2,0,0,-13,1,0,22,-4,2,2,1,14,-1,2,-23,6);
                if(detail)circle(c,p,skin.base,0,1,2);
                break;
            case 13: // staggered honeycomb, still legible with detail disabled
                for(int i=0;i<3;i++){
                    int xx=-15+i*14,yy=(i==1?-5:3);
                    poly(c,p,i==1?accent:dim,xx-8,yy,xx-4,yy-7,xx+4,yy-7,xx+8,yy,xx+4,yy+7,xx-4,yy+7);
                    poly(c,p,skin.base,xx-5,yy,xx-2,yy-4,xx+2,yy-4,xx+5,yy,xx+2,yy+4,xx-2,yy+4);
                }
                if(detail)circle(c,p,accent,-15,3,2);
                break;
            case 14: // little cupola and three hanging stars
                line(c,p,dim,2,-23,3,-9,-8);line(c,p,dim,2,-9,-8,7,-10);line(c,p,dim,2,7,-10,23,-2);
                for(int i=0;i<3;i++){
                    int xx=-14+i*14,stem=i==1?-8:-4,depth=i==1?11:6;
                    line(c,p,dim,1.1f,xx,stem,xx,depth);
                    poly(c,p,accent,xx,depth-4,xx+3,depth,xx,depth+4,xx-3,depth);
                }
                if(detail)circle(c,p,accent,22,-2,1.7f);
                break;
            case 15: // partial sundial; separated rays and an off-center gnomon
                line(c,p,dim,2.6f,-23,9,20,9);
                for(int i=0;i<7;i++){
                    double a=Math.PI*(.09+i*.137);
                    float dx=(float)Math.cos(a),dy=-(float)Math.sin(a);
                    line(c,p,(i&1)==0?accent:dim,2.1f,-2+dx*12,8+dy*12,-2+dx*20,8+dy*20);
                }
                poly(c,p,accent,-4,8,-2,1,10,-7,2,8);
                if(detail)circle(c,p,skin.base,-1,6,1.4f);
                break;
        }
        c.restore();
    }

    private static void arms(Canvas c, Paint p, int weapon, boolean detail) {
        poly(c,p,SHADOW,-161,14,-123,-38,-77,-48,-51,-25,-72,14);
        poly(c,p,SLEEVE,-152,14,-117,-30,-90,-38,-68,-18,-81,14);
        poly(c,p,EDGE,-71,14,-82,-36,-101,-59,-95,-91,-67,-104,-43,-83,-31,-54,-10,-33,-2,14);
        poly(c,p,GLOVE,-15,14,-57,8,-65,-29,-82,-56,-81,-77,-68,-84,-45,-70,-41,-50,-15,-35,7,14);
        if(weapon != 0) {
            poly(c,p,SHADOW,91,14,109,-26,100,-77,73,-110,45,-112,26,-97,31,-81,57,-56,53,14);
            poly(c,p,SLEEVE,63,14,68,-49,92,-60,100,-31,81,14);
            poly(c,p,GLOVE,96,-59,80,-91,58,-103,40,-101,38,-87,66,-61,78,-50);
        }
        if(detail) {
            line(c,p,0xff3c4654,2.5f,-80,-63,-64,-80);
            line(c,p,0xff3c4654,2.5f,-70,-53,-54,-68);
            line(c,p,0xff3c4654,2.5f,-64,-43,-49,-56);
            if(weapon != 0) line(c,p,0xff485161,2.4f,56,-91,80,-73);
            line(c,p,0xff556273,2.2f,-132,6,-102,-24);
        }
    }

    private static void slide(Canvas c, Paint p, Skin skin, boolean detail) {
        int body = skin.base, top = blend(skin.base,skin.accent,.35f);
        poly(c,p,VOID,-45,-35,-42,-95,-56,-111,-45,-139,-26,-161,-18,-201,16,-201,
                24,-193,31,-157,48,-135,45,-99,27,-83,9,-27,-20,-22);
        poly(c,p,body,-47,-113,-40,-137,-23,-160,-16,-199,15,-199,21,-191,
                29,-156,43,-133,41,-109,10,-96,-17,-97);
        poly(c,p,top,-23,-160,-16,-199,12,-195,19,-159,27,-132,-3,-111,-18,-128);
        poly(c,p,blend(body,VOID,.43f),27,-132,43,-133,41,-109,10,-96,-3,-111);
        poly(c,p,EDGE,-17,-97,10,-96,37,-106,29,-91,18,-66,2,-68,9,-83,-17,-81);
        poly(c,p,GLOVE,-39,-89,-18,-98,-10,-86,-19,-37,-41,-35);
        poly(c,p,SHADOW,-12,-79,14,-84,1,-28,-26,-27);
        surface(c,p,skin,detail,8,-139,.94f);
        poly(c,p,VOID,-11,-196,-9,-207,10,-207,13,-196);
        line(c,p,skin.accent,2,-8,-205,9,-205);
        if(detail) {
            line(c,p,blend(top,0xffffffff,.28f),1.6f,-38,-132,-18,-151);
            for(int i=0;i<4;i++) line(c,p,0xff1e2b37,1.8f,-33+i*4,-125+i,-41+i*5,-113+i);
            circle(c,p,skin.accent,37,-123,2);
        }
    }

    private static void compact(Canvas c, Paint p, Skin skin, boolean detail) {
        int body=skin.base, top=blend(body,skin.accent,.32f);
        poly(c,p,VOID,-78,-53,-72,-77,-91,-103,-82,-145,-49,-169,-25,-176,-19,-221,
                20,-221,26,-174,47,-161,77,-141,88,-105,66,-80,47,-79,54,-38,30,-25,17,-37,
                9,-83,-25,-83,-37,-36,-60,-34);
        poly(c,p,body,-83,-110,-76,-141,-43,-165,-21,-171,22,-171,43,-155,
                72,-137,81,-108,61,-85,41,-86,32,-97,-54,-89);
        poly(c,p,top,-43,-165,-21,-171,22,-171,43,-155,51,-130,28,-116,-35,-115,-53,-135);
        poly(c,p,blend(body,SHADOW,.56f),51,-130,71,-136,81,-108,61,-85,41,-86,32,-97,28,-116);
        poly(c,p,EDGE,-28,-100,9,-99,12,-83,21,-56,18,-34,-10,-38,-17,-67,-31,-75);
        poly(c,p,top,-25,-96,1,-96,9,-83,-18,-81);
        poly(c,p,EDGE,-18,-218,-11,-225,13,-225,18,-218,20,-173,-20,-173);
        poly(c,p,top,-11,-215,12,-215,16,-178,-14,-178);
        poly(c,p,VOID,-48,-151,-33,-175,-14,-177,-5,-150,-14,-143,-20,-157,-30,-157,-36,-144);
        poly(c,p,VOID,-64,-96,-51,-99,-37,-85,-47,-47,-66,-44,-61,-78,-77,-93);
        surface(c,p,skin,detail,10,-138,1.22f);
        line(c,p,skin.accent,2.6f,-16,-223,14,-223);
        if(detail) {
            for(int i=0;i<4;i++) line(c,p,0xff1b2532,2.8f,52+i*4,-118+i*3,40+i*6,-107+i*4);
            line(c,p,blend(top,0xffffffff,.25f),2,-49,-149,-24,-165);
            circle(c,p,skin.accent,-65,-125,2.5f);circle(c,p,skin.accent,68,-103,2.1f);
        }
    }

    private static void carbine(Canvas c, Paint p, Skin skin, boolean detail) {
        int body=skin.base, top=blend(body,skin.accent,.35f);
        poly(c,p,VOID,-102,-35,-111,-53,-57,-88,-51,-119,-33,-150,-22,-185,
            -13,-253,15,-253,18,-185,37,-162,54,-134,71,-114,59,-89,38,-83,
            35,-50,21,-33,1,-30,-10,-48,-17,-84,-41,-82,-56,-53);
        poly(c,p,EDGE,-104,-49,-58,-77,-36,-72,-59,-52,-90,-39);
        poly(c,p,body,-50,-118,-34,-151,-19,-188,18,-185,35,-157,49,-137,65,-113,54,-91,35,-84,-14,-83,-40,-91);
        poly(c,p,top,-34,-151,-19,-188,17,-184,33,-160,28,-142,36,-116,15,-101,-27,-105,-40,-124);
        poly(c,p,blend(body,SHADOW,.47f),35,-116,56,-123,65,-113,54,-91,35,-84,15,-101);
        poly(c,p,EDGE,-11,-94,22,-91,38,-79,28,-46,19,-36,-1,-31,-6,-44,7,-63,3,-82);
        poly(c,p,blend(body,EDGE,.46f),3,-87,21,-87,32,-79,25,-53,18,-46,9,-51,14,-67,10,-82);
        poly(c,p,SHADOW,-12,-253,13,-253,16,-187,5,-171,-16,-178);
        poly(c,p,blend(top,EDGE,.6f),-9,-248,7,-248,8,-184,-9,-181);
        poly(c,p,VOID,-19,-249,-18,-258,18,-258,19,-249);
        poly(c,p,VOID,-24,-176,-20,-190,20,-190,24,-177);
        poly(c,p,EDGE,-26,-157,-18,-173,10,-175,19,-167,17,-155,-14,-151);
        poly(c,p,skin.accent,-11,-169,9,-171,11,-166,-12,-163);
        surface(c,p,skin,detail,9,-126,1.18f);
        if(detail) {
            line(c,p,blend(top,0xffffffff,.30f),1.7f,-32,-130,-21,-150);
            for(int i=0;i<4;i++) line(c,p,0xff232c35,2.4f,40+i*2,-123+i*4,55+i*2,-125+i*4);
            line(c,p,skin.accent,2.2f,-5,-253,9,-253);
            circle(c,p,0xff101920,-36,-111,3.3f);
        }
    }

    private static void heavy(Canvas c, Paint p, Skin skin, boolean detail) {
        int body=skin.base, top=blend(body,skin.accent,.30f);
        poly(c,p,VOID,-109,-26,-109,-47,-80,-70,-55,-92,-55,-116,-46,-140,-38,-173,
             -27,-241,22,-241,35,-175,43,-142,66,-123,77,-102,74,-77,48,-72,
             29,-82,15,-62,-17,-56,-35,-77,-57,-66,-78,-38);
        poly(c,p,EDGE,-104,-44,-69,-63,-57,-63,-72,-47,-101,-32);
        poly(c,p,body,-54,-114,-41,-142,-34,-173,32,-173,46,-141,62,-124,71,-103,
              69,-82,47,-78,25,-89,11,-77,-26,-79,-42,-91);
        poly(c,p,top,-41,-142,-34,-173,31,-173,46,-141,42,-126,24,-113,-27,-115);
        poly(c,p,blend(body,SHADOW,.45f),42,-126,62,-124,71,-103,69,-82,47,-78,
              25,-89,11,-77,-26,-79,-22,-94,23,-105);
        poly(c,p,SHADOW,-31,-167,-27,-241,22,-241,29,-165,13,-150,-18,-150);
        poly(c,p,blend(top,EDGE,.39f),-20,-235,16,-235,21,-172,10,-156,-16,-156);
        poly(c,p,VOID,-31,-235,-29,-247,25,-247,28,-235);
        poly(c,p,blend(body,EDGE,.37f),-39,-170,-34,-187,31,-187,40,-167,35,-152,
            27,-145,-28,-148,-38,-157);
        line(c,p,skin.accent,3,-25,-176,26,-176);
        surface(c,p,skin,detail,9,-119,1.23f);
        if(detail){
            for(int i=0;i<4;i++) line(c,p,VOID,2.4f,-35+i*2,-167+i*4,35-i*2,-165+i*4);
            line(c,p,top,2,-25,-243,21,-243);
            circle(c,p,skin.accent,61,-101,2.7f);circle(c,p,skin.accent,-44,-110,2.7f);
        }
    }

    // New silhouettes are fictional graphic instruments rather than variations of one chassis.
    // Back-to-front layers leave real negative space: split ribbons, a spool, panes and a bell.
    private static void binom(Canvas c,Paint p,Skin s,boolean detail){
        int body=s.base,hi=blend(body,s.accent,.39f),side=blend(body,VOID,.43f);
        // Unequal banners curve away from the seam. The central notch remains transparent.
        poly(c,p,VOID,-64,-110,-65,-150,-53,-176,-48,-221,-42,-239,-23,-244,-16,-233,-15,-177,
                -25,-146,-12,-145,-4,-169,4,-202,15,-225,31,-226,39,-218,30,-164,48,-140,56,-116,
                47,-87,27,-77,14,-49,-4,-35,-26,-47,-34,-76,-55,-89);
        poly(c,p,body,-60,-111,-59,-148,-46,-177,-41,-220,-37,-233,-25,-238,-21,-230,-21,-178,
                -30,-149,-35,-133,-25,-126,32,-135,47,-121,49,-110,40,-92,25,-83,-30,-81,-49,-93);
        poly(c,p,hi,-47,-176,-41,-220,-35,-230,-26,-232,-29,-196,-37,-162,-45,-149,-53,-149);
        poly(c,p,body,-17,-138,-7,-166,2,-200,17,-220,28,-221,33,-215,24,-163,42,-137,24,-129);
        poly(c,p,hi,4,-199,18,-216,27,-217,20,-196,15,-165,24,-144,14,-137,4,-161);
        poly(c,p,side,-51,-102,-29,-111,30,-120,46,-111,39,-92,25,-83,-30,-81);
        poly(c,p,hi,-45,-125,-29,-141,32,-148,43,-136,30,-121,-30,-109,-47,-113);
        poly(c,p,EDGE,-26,-81,23,-81,10,-54,-2,-44,-19,-53);
        line(c,p,s.accent,3.8f,-37,-229,-26,-233);line(c,p,s.accent,3f,17,-213,27,-215);
        surface(c,p,s,detail,-1,-127,1.20f);
        if(detail){line(c,p,hi,2,-49,-102,-28,-90);circle(c,p,s.accent,35,-102,2.4f);
            line(c,p,side,2,-33,-189,-29,-214);line(c,p,side,1.8f,16,-180,21,-199);}
    }

    private static void rim(Canvas c,Paint p,int colour,float cx,float cy,float rx,float ry,float width){
        color(p,colour);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
        c.drawOval(cx-rx,cy-ry,cx+rx,cy+ry,p);p.setStyle(Paint.Style.FILL);
    }
    private static void loom(Canvas c,Paint p,Skin s,boolean detail){
        int body=s.base,hi=blend(body,s.accent,.34f),side=blend(body,VOID,.42f);
        // A helical spool, open all the way through at the top. One shuttle stands off to the left.
        poly(c,p,VOID,-96,-138,-83,-180,-69,-194,-55,-192,-52,-182,-65,-151,-56,-143,
                -40,-147,-16,-141,14,-127,55,-142,69,-132,66,-102,46,-76,27,-70,
                14,-42,-7,-35,-29,-50,-40,-76,-68,-89,-83,-107);
        poly(c,p,side,-87,-140,-78,-175,-68,-187,-59,-185,-64,-169,-72,-147,-63,-135,-69,-126);
        poly(c,p,body,-76,-124,-65,-143,-46,-154,-10,-148,15,-130,52,-141,62,-130,
                59,-105,41,-83,9,-75,-28,-81,-62,-92,-77,-109);
        poly(c,p,EDGE,-26,-79,20,-76,8,-49,-6,-43,-21,-55);
        rim(c,p,VOID,11,-179,50,53,22);
        rim(c,p,side,11,-179,50,53,14);
        rim(c,p,hi,10,-182,47,50,8);
        rim(c,p,VOID,11,-179,37,39,4.2f);
        for(int i=0;i<6;i++){
            double a=2*Math.PI*i/6.0+.12;
            float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
            line(c,p,i%3==0?s.accent:body,4.2f,11+dx*43,-179+dy*46,11+dx*52,-179+dy*55);
        }
        // Offset shuttle and woven tab at the lower edge of the opening.
        poly(c,p,VOID,-57,-127,-45,-144,-19,-151,20,-141,53,-124,49,-98,-16,-88,-53,-103);
        poly(c,p,hi,-49,-126,-38,-138,-17,-143,18,-135,45,-122,40,-110,-10,-99,-44,-108);
        poly(c,p,side,-46,-105,-13,-98,40,-109,46,-118,44,-100,-13,-92);
        surface(c,p,s,detail,-2,-120,1.26f);
        if(detail){line(c,p,s.accent,1.7f,-86,-143,-74,-168);
            circle(c,p,s.accent,49,-100,2.5f);line(c,p,side,2.4f,-63,-115,-56,-102);}
    }
    private static void prism(Canvas c,Paint p,Skin s,boolean detail){
        int body=s.base,hi=blend(body,s.accent,.37f),side=blend(body,VOID,.48f),gem=blend(hi,s.accent,.32f);
        // Three folded leaves and two V notches. No central tube: a visibly horizontal fan.
        poly(c,p,VOID,-28,-82,-70,-107,-103,-161,-106,-181,-91,-197,-80,-196,-50,-165,
                -43,-152,-42,-186,-29,-212,-1,-237,17,-223,34,-191,31,-153,48,-169,
                77,-195,94,-192,104,-173,93,-152,63,-112,33,-88,15,-56,-2,-40,-22,-55);
        poly(c,p,body,-71,-113,-98,-162,-99,-178,-89,-190,-80,-187,-55,-161,-28,-117,-19,-98);
        poly(c,p,hi,-96,-177,-86,-185,-63,-162,-36,-120,-50,-129);
        poly(c,p,side,-87,-166,-66,-149,-38,-116,-58,-124);
        poly(c,p,body,-37,-185,-26,-208,-1,-230,12,-220,27,-189,26,-153,12,-121,-13,-117,-32,-154);
        poly(c,p,gem,-25,-205,-1,-224,-5,-176,-23,-150,-31,-177);
        poly(c,p,hi,0,-218,11,-210,23,-188,21,-156,3,-129,-5,-174);
        poly(c,p,body,22,-115,52,-165,78,-188,90,-185,97,-173,86,-152,58,-117,37,-100);
        poly(c,p,gem,33,-124,58,-158,78,-181,88,-182,76,-162,54,-140);
        poly(c,p,side,37,-112,60,-129,86,-159,79,-140,55,-116);
        poly(c,p,VOID,-63,-116,-36,-133,6,-139,46,-128,57,-113,36,-90,12,-76,-23,-79,-47,-94);
        poly(c,p,hi,-53,-115,-32,-127,5,-132,41,-123,48,-113,31,-99,-23,-92,-41,-101);
        poly(c,p,side,-41,-98,-23,-91,31,-99,47,-111,33,-94,11,-82,-22,-85);
        poly(c,p,EDGE,-20,-80,15,-78,9,-61,-2,-47,-16,-59);
        surface(c,p,s,detail,-1,-112,1.31f);
        if(detail){line(c,p,s.accent,1.7f,-81,-177,-56,-150);
            line(c,p,s.accent,1.6f,55,-147,78,-171);circle(c,p,s.accent,1,-166,2.4f);}
    }
    private static void chime(Canvas c,Paint p,Skin s,boolean detail){
        int body=s.base,hi=blend(body,s.accent,.34f),side=blend(body,VOID,.40f);
        // An open, asymmetric bell with a narrow suspended tongue. Sky is visible on both sides.
        poly(c,p,VOID,-58,-132,-65,-149,-58,-164,-42,-191,-19,-222,-6,-250,5,-259,15,-254,18,-244,
                7,-225,-9,-211,-27,-182,-40,-151,-18,-140,-14,-124,-32,-120);
        poly(c,p,body,-55,-139,-58,-151,-37,-186,-14,-217,-2,-245,5,-252,10,-248,8,-239,-1,-225,
                -15,-209,-32,-181,-47,-150,-43,-144,-24,-137,-25,-130);
        poly(c,p,hi,-50,-152,-33,-184,-11,-213,-3,-233,0,-229,-7,-212,-26,-186,-38,-159,-44,-147);
        poly(c,p,VOID,3,-251,13,-252,19,-245,23,-228,40,-207,63,-176,70,-159,64,-146,35,-128,
                28,-115,9,-122,17,-140,34,-151,47,-161,33,-187,18,-207,6,-224);
        poly(c,p,side,11,-245,16,-241,20,-226,36,-205,57,-175,64,-158,59,-150,32,-134,24,-122,16,-124,
                23,-138,40,-149,54,-160,48,-176,26,-205,13,-226);
        poly(c,p,hi,41,-194,54,-174,60,-159,56,-155,51,-170,37,-192);
        // A narrow hanging tongue is connected only at its apex.
        line(c,p,VOID,7.6f,7,-239,2,-180);
        line(c,p,hi,3.4f,7,-239,2,-180);
        poly(c,p,VOID,1,-194,11,-176,7,-160,1,-152,-6,-162,-9,-177);
        poly(c,p,s.accent,1,-188,7,-175,3,-162,0,-159,-4,-169,-4,-177);
        poly(c,p,VOID,-51,-134,-33,-146,-2,-151,30,-143,44,-129,45,-105,35,-83,19,-74,
                13,-46,-6,-35,-24,-49,-29,-78,-46,-89,-56,-110);
        poly(c,p,body,-46,-131,-29,-140,-1,-145,27,-137,39,-125,39,-108,29,-91,13,-84,
                -22,-85,-40,-94,-49,-112);
        poly(c,p,hi,-41,-127,-26,-137,-2,-140,24,-134,35,-125,32,-114,7,-103,-22,-103,-42,-114);
        poly(c,p,side,-39,-108,-20,-100,9,-100,36,-111,31,-96,12,-87,-21,-88,-35,-95);
        poly(c,p,EDGE,-22,-83,16,-82,8,-53,-7,-43,-19,-52);
        surface(c,p,s,detail,-3,-120,1.19f);
        if(detail){line(c,p,hi,1.7f,-49,-150,-31,-181);circle(c,p,s.accent,30,-99,2.3f);
            line(c,p,s.accent,2f,-33,-100,-20,-95);}
    }

    // Perch points and authored viewport motions. Mechanical recoil is handled by the simulator;
    // these are stage gestures: quick backstep, wobble, flick, sweep, bow and ring.
    private static final int[] FX_X={0,0,0,0,-29,11,0,6}, FX_Y={-210,-228,-260,-250,-242,-240,-240,-260};
    private static final float[] BACK={9,12,17,28,12,8,16,24};
    private static final float[] SWAY={-2,7,-4,5,-11,11,-7,0};
    private static final float[] TILT={-1.6f,2.4f,-3.7f,4.6f,-6.8f,7.4f,-3.1f,1.3f};
    private static final float[] RIPPLE={0,1.2f,0,.7f,4f,-2.3f,1.9f,-1.7f};
    private static void glint(Canvas c,Paint p,int colour,float x,float y,float a,float b){
        poly(c,p,colour,x,y-b,x+a*.20f,y-b*.20f,x+a,y,x+a*.20f,y+b*.18f,x,y+b,
                x-a*.20f,y+b*.18f,x-a,y,x-a*.20f,y-b*.20f);
    }
    private static void flare(Canvas c,Paint p,int w,Skin skin,boolean detail) {
        if(w>=LEGACY_COUNT){ExpeditionArt.flash(c,p,ALL[w].profile,skin,detail,ALL[w].alternateEffect);return;}
        c.save();c.translate(FX_X[w],FX_Y[w]);
        int light=blend(skin.accent,0xffffffff,.48f),ink=skin.accent;
        if(detail)circle(c,p,(ink&0xffffff)|0x2d000000,0,0,w==3?35:23);
        switch(w){
            case 0:
                glint(c,p,ink,0,-3,15,28);glint(c,p,light,1,-2,7,15);break;
            case 1:
                for(int i=-1;i<=1;i++)poly(c,p,i==0?light:ink,i*7,-2,i*10-3,-13,i*15,-26+i*4,i*10+3,-13);
                circle(c,p,light,0,-1,4);break;
            case 2:
                poly(c,p,ink,0,-36,8,-14,22,-9,12,-2,0,12,-11,-1,-18,-8,-7,-13);
                poly(c,p,light,0,-23,6,-7,0,3,-5,-7);break;
            case 3:
                for(int i=-2;i<=2;i++){c.save();c.rotate(i*27);glint(c,p,(i&1)==0?ink:light,0,-19,6,17);c.restore();}
                circle(c,p,light,0,0,7);break;
            case 4:
                glint(c,p,light,0,-4,14,24);glint(c,p,ink,52,15,10,19);
                if(detail){circle(c,p,ink,-10,-20,2.6f);circle(c,p,light,58,2,2.2f);}
                break;
            case 5:
                rim(c,p,ink,0,-1,19,10,3);rim(c,p,light,0,-11,13,6,2.6f);
                poly(c,p,light,-2,-18,4,-35,7,-35,5,-19,11,-23,8,-16,-4,-12);
                break;
            case 6:
                poly(c,p,ink,-5,-3,-35,-16,-42,-37,-20,-22);
                poly(c,p,light,-4,-8,-7,-29,1,-42,6,-27,4,-9);
                poly(c,p,ink,6,-3,21,-24,42,-30,29,-10);
                break;
            case 7:
                line(c,p,ink,2.7f,-20,-11,0,-26);line(c,p,ink,2.7f,0,-26,20,-11);
                line(c,p,light,2.3f,-13,-4,0,-15);line(c,p,light,2.3f,0,-15,13,-4);
                glint(c,p,light,0,-1,6,8);break;
        }
        c.restore();
    }

    public static float tipX(int slot) {
        int w=clamp(slot,ALL.length);
        return w<LEGACY_COUNT?FX_X[w]:ExpeditionArt.tipX(ALL[w].profile);
    }
    public static float tipY(int slot) {
        int w=clamp(slot,ALL.length);
        return w<LEGACY_COUNT?FX_Y[w]:ExpeditionArt.tipY(ALL[w].profile);
    }
    /** The armory must frame the whole cosmetic capsule as well as the base model. */
    static float previewScale(float width,float height,boolean quiet) {
        return Math.min(width/355f,height/(quiet?355f:285f));
    }

    /**
     * Draw from a bottom anchor using a nominal 270 px canvas-unit height.
     * kick is a normalized arcade camera effect; reloadPhase is zero if idle.
     */
    public static void draw(Canvas c, Paint p, int weapon, int skin, float x, float y, float scale,
                            float kick, float reloadPhase, boolean detail, boolean flash) {
        draw(c,p,weapon,skin,x,y,scale,kick,reloadPhase,detail,flash,false,0,0);
    }

    /** Optional screen-space, purely fictional quiet-mode indicator and transition. */
    public static void draw(Canvas c, Paint p, int weapon, int skin, float x, float y, float scale,
                            float kick, float reloadPhase, boolean detail, boolean flash,
                            boolean quiet,int quietTransition,float quietProgress) {
        int w=clamp(weapon,ALL.length), s=clamp(skin,ALL[w].skins.length);
        Weapon model=ALL[w];Skin selected=model.skins[s];
        boolean legacy=w<LEGACY_COUNT;int profile=model.profile;
        quiet=model.supportsQuietModule&&quiet;
        if(!model.supportsQuietModule)quietTransition=0;
        float pose=QuietModuleArt.pose(quietTransition,quietProgress);
        float recoil=unit(kick), move=(float)Math.sin(unit(reloadPhase)*Math.PI);
        float ring=(float)Math.sin(recoil*Math.PI);
        final boolean wasAA=p.isAntiAlias();
        final int wasColor=p.getColor();
        final float wasWidth=p.getStrokeWidth();
        final Paint.Style wasStyle=p.getStyle();
        final Paint.Cap wasCap=p.getStrokeCap();
        c.save();
        p.setAntiAlias(true);
        c.translate(x,y);
        c.scale(scale,scale);
        float side=legacy?SWAY[w]:ExpeditionArt.sway(profile), tilt=legacy?TILT[w]:ExpeditionArt.tilt(profile);
        float ripple=legacy?RIPPLE[w]:(profile%7-3)*.95f;
        float back=legacy?BACK[w]:8+model.kickPitch*5.4f;
        c.translate(recoil*side+ring*ripple-15*pose,recoil*back+117*move+9*pose);
        c.rotate(recoil*tilt+ring*ripple+move*26f-11*pose);
        arms(c,p,(model.group==SIDEARM&&profile<38)?0:w,detail);
        if(flash&&!quiet&&quietTransition==0) flare(c,p,w,selected,detail);
        switch(w) {
            case 0:slide(c,p,selected,detail);break;
            case 1:compact(c,p,selected,detail);break;
            case 2:carbine(c,p,selected,detail);break;
            case 3:heavy(c,p,selected,detail);break;
            case 4:binom(c,p,selected,detail);break;
            case 5:loom(c,p,selected,detail);break;
            case 6:prism(c,p,selected,detail);break;
            case 7:chime(c,p,selected,detail);break;
            default:ExpeditionArt.draw(c,p,profile,selected,detail);break;
        }
        if(quiet||quietTransition!=0)QuietModuleArt.draw(c,p,tipX(w),tipY(w),quiet,quietTransition,quietProgress,detail);
        if(flash&&quiet&&quietTransition==0)QuietModuleArt.flash(c,p,tipX(w),tipY(w),detail);
        c.restore();
        p.setAntiAlias(wasAA);p.setColor(wasColor);p.setStrokeWidth(wasWidth);p.setStyle(wasStyle);p.setStrokeCap(wasCap);
    }
    /** Match-only renderer. The armory keeps the independently framed preview above. */
    public static void drawHeld(Canvas c, Paint p, int weapon, int skin, float x, float y, float scale,
            float kick, float reloadPhase, boolean detail, boolean flash,
            boolean quiet,int quietTransition,float quietProgress,float aimBlend) {
        drawHeld(c,p,weapon,skin,x,y,scale,kick,reloadPhase,detail,flash,quiet,
            quietTransition,quietProgress,aimBlend,false);
    }
    public static void drawHeld(Canvas c, Paint p, int weapon, int skin, float x, float y, float scale,
            float kick, float reloadPhase, boolean detail, boolean flash,
            boolean quiet,int quietTransition,float quietProgress,float aimBlend,boolean left){
        int w=clamp(weapon,ALL.length), s=clamp(skin,ALL[w].skins.length);
        HeldWeaponArt.draw(c,p,w,s,x,y,scale,kick,reloadPhase,detail,flash,
            quiet,quietTransition,quietProgress,aimBlend,left);
    }

    /** Level side profile for the armory card; independent of the held perspective and poses. */
    public static void drawHeldPreview(Canvas c,Paint p,int weapon,int skin,float left,float top,
            float width,float height,boolean detail,boolean quiet) {
        int w=clamp(weapon,ALL.length), s=clamp(skin,ALL[w].skins.length);
        SideProfileArt.draw(c,p,w,s,left,top,width,height,detail,quiet,false);
    }

    static void paintHeldFinish(Canvas c,Paint p,Skin skin,boolean detail,float x,float y,float scale){
        surface(c,p,skin,detail,x,y,scale);
    }

    static void paintHeldPulse(Canvas c,Paint p,int w,Skin skin,boolean detail){
        c.save();c.translate(-tipX(w),-tipY(w));flare(c,p,w,skin,detail);c.restore();
    }

}
