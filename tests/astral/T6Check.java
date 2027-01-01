package test;

import arc.Core;
import arc.files.Fi;
import arc.graphics.g2d.Draw;
import arc.struct.Seq;
import arc.util.Log;
import arc.util.Time;
import mindustry.content.Blocks;
import mindustry.content.UnitTypes;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.world.Tile;
import static mindustry.Vars.*;

final class T6Check{
    private static final int[] hp={340000,120000,210000}, ranges={44,48,80};
    private static final int[] armor={45,28,40};
    private static final float[][] damage={{3200,3200,300,300},{6400,680,680,240,240},{5600,5600,400,400,480,480}};
    private static final Unit[] units=new Unit[3];
    private static final Unit[] targets=new Unit[3];
    private static final java.util.Set<String> wells=new java.util.HashSet<>();

    private static void check(boolean ok,String msg){
        if(!ok)throw new AssertionError("T6 "+msg);
    }

    private static void setup(){
        logic.reset();
        state.rules.waves=false;
        state.rules.unitCap=100;
        state.rules.infiniteResources=true;
        world.loadGenerator(180,180,tiles->{
            tiles.fill();
            for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());
            tiles.get(12,12).setBlock(Blocks.coreShard,Team.sharded);
        });
        state.map=new mindustry.maps.Map(arc.struct.StringMap.of("name","T6 test"));
        int[] ids=new int[3];
        Time.delta=1;
        for(int i=0;i<3;i++){
            var t=content.unit("starlight-astral-"+(i+16));
            check(t!=null && t.localizedName.startsWith("T6 · ") && !t.isBanned() && !t.isHidden() && t.unlockedNow(),"registration "+t);
            t.checkStats();
            check(t.health==hp[i] && t.armor==armor[i] && t.range==ranges[i]*8 && t.weapons.size==damage[i].length,"stats "+t);
            check(t.region.found() && t.cellRegion.found() && t.fullIcon.found() && t.fullIcon!=t.region,"graphics "+t);
            if(i==0)check(t.legRegion.found() && t.baseRegion.found(),"legs");
            if(i==2)for(var belt:t.treadRegions)for(var part:belt)check(part.found(),"treads");
            var u=t.spawn(Team.sharded,320+i*376,400);
            check(u.health==hp[i] && u.controller()!=null && u.controller().unit()==u,"spawn "+t);
            float initial=u.x;
            u.vel.set(t.speed,0);
            u.update();
            check(u.x>initial,"motion "+t);
            u.vel.setZero();
            u.health-=123;
            ids[i]=u.id;
            Log.info("T6 registered @, health @, range @, mounts @",t.localizedName,t.health,t.range,u.mounts.length);
        }
        var file=new Fi("t6.msav");
        SaveIO.save(file);
        logic.reset();
        SaveIO.load(file);
        for(int i=0;i<3;i++){
            var u=units[i]=Groups.unit.getByID(ids[i]);
            check(u!=null && u.type==content.unit("starlight-astral-"+(16+i)) && u.health==hp[i]-123 && u.mounts.length==damage[i].length,"save "+i);
            check(i==0?u instanceof MechUnit:i==1?u.isFlying():u instanceof TankUnit,"chassis "+u.type);
            stage(i,320+i*376,400,180);
        }
        Log.info("PASS T6 SPAWN AND SAVE");
    }

    private static void stage(int i,float x,float y,float dist){
        var u=units[i];
        u.set(x,y);
        u.updateLastPosition();
        u.vel.setZero();
        u.rotation=90;
        if(u instanceof Mechc m)m.baseRotation(90);
        u.setupWeapons(u.type);
        var target=targets[i]=UnitTypes.reign.spawn(Team.crux,x,y+dist);
        target.updateLastPosition();
        target.health=target.maxHealth=1000000;
        target.armor=0;
        state.teams.updateTeamStats();
        Groups.unit.updatePhysics();
    }

    private static void tick(){
        Time.delta=1;
        Time.update();
        for(int i=0;i<3;i++){
            var u=units[i];
            u.aim(targets[i].x,targets[i].y);
            u.controlWeapons(true,true);
            for(var m:u.mounts)m.weapon.update(u,m);
        }
        Groups.bullet.updatePhysics();
        Groups.unit.updatePhysics();
        Groups.bullet.update();
        Groups.bullet.collide();
    }

    private static void verify(){
        for(int i=0;i<3;i++){
            Unit u=units[i];
            for(int j=0;j<u.mounts.length;j++){
                var mount=u.mounts[j];
                var w=mount.weapon;
                check(w.region.found() && w.heatRegion.found(),"weapon region "+w.name);
                check(w.bullet.damage==damage[i][j] && w.bullet.status==content.statusEffect("starlight-mark"),"round "+w.name);
                if(!u.type.flying)check(w.chargeSound==Sounds.none,"ground charge sound "+w.name);
                else if(j==0)check(w.chargeSound==Sounds.chargeLancer,"air charge sound "+w.name);
                check(w.shootSound!=Sounds.none,"missing shot sound "+w.name);
                check(mount.totalShots>0,"no fire "+w.name);
            }
            check(targets[i].health<1000000-damage[i][0],"damage "+u.type);
            Log.info("PASS T6 DAMAGE @ in 160 ticks @",u.type,1000000-targets[i].health);
        }
        check(wells.size()==8,"independent launch cells "+wells);
        Log.info("PASS T6 COMBAT 15 mounts, 8 wells");
    }

    static void run(){
        setup();
        var old=Time.getRuns();
        double clock=Time.getInternalTime();
        Time.setRuns(new Seq<>());
        try{
            for(int tick=0;tick<160;tick++){
                tick();
                for(var b:Groups.bullet){
                    Unit tank=units[2];
                    if(b.owner==tank && (b.type==tank.mounts[2].weapon.bullet || b.type==tank.mounts[3].weapon.bullet)){
                        float x=b.originX-tank.x,y=b.originY-tank.y;
                        check((Math.abs(x)==18.5f || Math.abs(x)==23.5f) && (y==27.5f || y==31.5f),"rack muzzle "+x+","+y);
                        wells.add(x+","+y);
                    }
                }
            }
            verify();
        }finally{
            Time.setRuns(old);
            Time.setInternalTime(clock);
        }
        for(var b:Groups.bullet.copy())b.remove();
        for(int i=0;i<3;i++){
            targets[i].remove();
            stage(i,520+100*i,400,220);
        }
    }

    static void draw(int frame){
        if(frame>=3){tick();tick();}
        Draw.proj(470,338,300,168.75f);
        for(var u:units)u.type.draw(u);
        for(var b:Groups.bullet)b.draw();
    }
}
