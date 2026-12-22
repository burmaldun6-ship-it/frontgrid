package com.dotstudio.frontgrid;

public final class ArmorTest {
    private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,29,.17f,.44f,2f,.65f,0,false);
    private static final int LOW=RoundArmor.LOW,TORSO=RoundArmor.TORSO,HEAD=RoundArmor.HEAD;
    private static final int VEST=RoundArmor.VEST,FULL=RoundArmor.VEST_HELMET;
    private static void must(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static Simulation scenario(long seed,int level){return new Simulation(MapData.ALL[0],KIT,seed,1,level);}
    private static void prepToActive(Simulation s){
        int n=200;
        while(s.phase==Simulation.COUNTDOWN&&n-->0)step(s,false);
        must(s.phase==Simulation.ACTIVE,"countdown must genuinely transition");
    }
    private static void step(Simulation s,boolean fire){s.step(.05f,0,0,0,0,fire,fire,false,false);}
    private static void shopAndLifetime(){
        Simulation s=scenario(4,1);
        int start=s.credits;
        must("Броня".equals(RoundArmor.name(VEST))&&"Броня + шлем".equals(RoundArmor.name(FULL)),"localized distinct items");
        must(s.armorTier()==RoundArmor.NONE&&s.armorTorso()==0&&s.armorHelmet()==0,"no implicit protection");
        must(s.armorPrice(VEST)==650&&s.armorPrice(FULL)==1000,"two explicit base prices");
        for(int choice:new int[]{Integer.MIN_VALUE,-1,0,3,Integer.MAX_VALUE}){
            must(s.purchaseArmor(choice)==Simulation.INVALID_ITEM&&s.credits==start,"invalid items cannot charge or refund");
        }
        must(s.purchaseArmor(VEST)==Simulation.BOUGHT&&s.credits==start-650&&s.armorTorso()==60&&s.armorHelmet()==0,
            "buy jacket without giving head protection");
        must(s.purchaseArmor(VEST)==Simulation.STOCK_FULL&&s.credits==start-650,"repeat does not charge or refill");
        must(s.armorPrice(FULL)==350,"only the difference to upgrade");
        must(s.purchaseArmor(FULL)==Simulation.BOUGHT&&s.credits==start-1000&&s.armorTier()==FULL&&s.armorHelmet()==32,
            "upgrade settles exactly at full bundle price");
        for(int i=0;i<38;i++)for(int choice:new int[]{VEST,FULL}){
            must(s.purchaseArmor(choice)==Simulation.STOCK_FULL&&s.credits==start-1000&&s.armorTier()==FULL,
                "buy-downgrade loop cannot refund or regenerate");
        }
        must(s.purchaseGun(KIT,1230)==Simulation.BOUGHT&&s.purchaseOrb(ArenaSystems.MIST,180)==Simulation.BOUGHT&&
            s.credits==start-2410&&s.armorTier()==FULL,"gun and utility share same credits; neither removes gear");
        prepToActive(s);
        s.bulletHurt(s.actors[0],17,HEAD);
        int after=s.armorHelmet(),credits=s.credits;
        must(after==23&&s.purchaseArmor(FULL)==Simulation.NO_PREP&&s.credits==credits&&s.armorHelmet()==after,
            "combat has no restock");
        s.hurt(s.actors[1],1000);step(s,false);
        must(s.phase==Simulation.RESULT&&s.credits==Math.min(Simulation.CREDIT_CAP,credits+Simulation.WIN_AWARD),
            "ordinary round award only, no gear refund");
        must(s.purchaseArmor(VEST)==Simulation.NO_PREP,"not in round summary");
        s.beginRound();
        must(s.phase==Simulation.COUNTDOWN&&s.armorTier()==RoundArmor.NONE&&s.armorTorso()==0&&s.armorHelmet()==0,
            "fresh actor loses previous round's gear");
        Simulation poor=scenario(5,1);
        poor.purchaseGun(KIT,4350);
        must(poor.purchaseArmor(FULL)==Simulation.NOT_ENOUGH&&poor.credits==650&&poor.armorTier()==RoundArmor.NONE,
            "unaffordable bundle is atomic");
        must(poor.purchaseArmor(VEST)==Simulation.BOUGHT&&poor.credits==0,"exact budget can buy");
        must(poor.purchaseArmor(FULL)==Simulation.NOT_ENOUGH&&poor.credits==0&&poor.armorTier()==VEST&&poor.armorHelmet()==0,
            "unaffordable upgrade is atomic");
        Simulation full=scenario(6,1);
        must(full.purchaseArmor(FULL)==Simulation.BOUGHT&&full.armorTorso()==60&&full.armorHelmet()==32&&
            full.credits==start-1000,"direct purchase equals upgrade");
    }
    private static void damageBudget(){
        RoundArmor a=new RoundArmor();a.equip(FULL);
        must(a.mitigate(25,LOW)==25&&a.torso()==60&&a.helmet()==32,"lower zone ignores armor");
        must(a.mitigate(20,TORSO)==12&&a.torso()==52&&a.helmet()==32,"independent torso mitigation");
        must(a.mitigate(20,HEAD)==9&&a.torso()==52&&a.helmet()==21,"independent head mitigation");
        must(a.mitigate(68,HEAD)==47&&a.helmet()==0&&a.mitigate(20,HEAD)==20&&a.torso()==52,"limited helmet budget; torso doesn't cover head");
        must(a.mitigate(200,TORSO)==148&&a.torso()==0&&a.mitigate(20,TORSO)==20,"limited torso budget");
        a.equip(FULL);must(a.torso()==0&&a.helmet()==0,"repeat would not refill even if caller misuses API");
        RoundArmor b=new RoundArmor();b.equip(VEST);
        must(b.mitigate(50,TORSO)==29&&b.mitigate(50,HEAD)==50,"vest alone never covers head");
        b.equip(FULL);
        must(b.torso()==39&&b.helmet()==32&&b.mitigate(1,HEAD)==1&&b.helmet()==32,"upgrade preserves vest wear and no free hit");
        Simulation util=scenario(7,1);util.purchaseArmor(FULL);prepToActive(util);
        util.hurt(util.actors[0],34);
        must(util.actors[0].hp==66&&util.armorTorso()==60&&util.armorHelmet()==32,"non-zoned damage path unchanged");
    }
    private static void arrangeLane(Simulation s,boolean enemyAble){
        Simulation.Actor me=s.actors[0], foe=s.actors[1];
        me.x=foe.x=4.5f; me.z=17.5f;foe.z=19.5f;
        me.yaw=0;foe.yaw=180;foe.wait=enemyAble?0:999;foe.canThrow=false;
    }
    private static int playerRay(int zone,int tier){
        Simulation s=scenario(12,0);
        prepToActive(s);arrangeLane(s,false);
        Simulation.Actor target=s.actors[1];
        target.armor.equip(tier); // Fixture only; actual shot still goes through the normal player input.
        float y=zone==HEAD?1.49f:zone==TORSO?1.10f:.70f;
        s.actors[0].pitch=(float)Math.toDegrees(Math.atan2(y-Simulation.EYE,2f));
        step(s,true);
        must(s.shotHit&&s.ammo==KIT.mag-1&&target.hp<100,"real input ray hits in zone "+zone);
        int damage=100-target.hp;
        if(tier!=RoundArmor.NONE){
            must(target.armor.torso()==(zone==TORSO?60-(29-damage):60),"only torso spends its pool on matching ray");
            must(target.armor.helmet()==(tier==VEST?0:zone==HEAD?32-(29-damage):32),"only head spends its pool on matching ray");
        }
        return damage;
    }
    private static void playerHits(){
        for(int zone:new int[]{LOW,TORSO,HEAD})must(playerRay(zone,RoundArmor.NONE)==29,"base damage remains equal across zones");
        must(playerRay(TORSO,VEST)==17&&playerRay(TORSO,FULL)==17,"ordinary vest mitigation on a real torso ray");
        must(playerRay(HEAD,VEST)==29&&playerRay(HEAD,FULL)==13,"only helmet changes the real head ray result");
        must(playerRay(LOW,VEST)==29&&playerRay(LOW,FULL)==29,"both leave actual lower ray unchanged");
    }
    private static int npcFirst(int seed,int tier){
        Simulation s=scenario(seed,2);
        if(tier!=RoundArmor.NONE)must(s.purchaseArmor(tier)==Simulation.BOUGHT,"NPC test uses real shop");
        prepToActive(s);arrangeLane(s,true);
        int shots=s.director.reactionShots;
        for(int i=0;i<80&&s.director.reactionShots==shots;i++)step(s,false);
        must(s.director.reactionShots==shots+1,"active bot generated one genuine shot");
        return 100-s.actors[0].hp;
    }
    private static void npcHits(){
        int misses=0, torso=0, helmet=0, low=0;
        for(int seed=1;seed<=120;seed++){
            int base=npcFirst(seed,RoundArmor.NONE), vest=npcFirst(seed,VEST), full=npcFirst(seed,FULL);
            if(base==0){must(vest==0&&full==0,"same roll still misses both armored counterparts");misses++;continue;}
            if(vest<base){must(vest==full,"head panel does nothing to a torso shot");torso++;}
            else if(full<base)helmet++;
            else{must(full==base,"no added damage ever");low++;}
        }
        must(misses>0&&torso>20&&helmet>5&&low>5,"genuine NPC corridor scene hits all zones distinctly");
        System.out.printf("NPC first shot: %d torso reduced by both, %d head reduced by helmet only, %d lower unaffected, %d unchanged misses.%n",torso,helmet,low,misses);
    }
    public static void main(String[] args){
        shopAndLifetime();damageBudget();playerHits();npcHits();
        System.out.println("PASS ArmorTest: round-only purchases/upgrade/wear/no refunds; protected NPC and genuine player hit zones.");
    }
}
