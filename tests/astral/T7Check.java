package test;

import arc.files.Fi;
import arc.graphics.g2d.Draw;
import arc.math.Angles;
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

final class T7Check{
    static Unit ship, target, rear;
    static final Seq<Time.DelayRun> previewRuns=new Seq<>();

    static void check(boolean ok,String what){
        if(!ok)throw new AssertionError("T7 "+what);
    }

    static Unit dummy(float x,float size){
        var u=UnitTypes.reign.spawn(Team.crux,x,600);
        u.updateLastPosition();
        u.health=u.maxHealth=1000000;
        u.hitSize=size;
        u.armor=0;
        return u;
    }

    static void tick(boolean beamsOnly){
        Time.delta=1;
        Time.update();
        ship.aim(target.x,target.y);
        ship.controlWeapons(true,true);
        for(var m:ship.mounts)if(!beamsOnly || m.weapon.continuous)m.weapon.update(ship,m);
        Groups.bullet.updatePhysics();
        Groups.unit.updatePhysics();
        Groups.bullet.update();
        Groups.bullet.collide();
    }

    static void run(){
        var old=Time.getRuns();
        double clock=Time.getInternalTime();
        Time.setRuns(new Seq<>());
        try{
            logic.reset();
            state.rules.waves=false;
            state.rules.unitCap=100;
            state.rules.infiniteResources=true;
            world.loadGenerator(180,160,ts->{
                ts.fill();
                for(Tile t:ts)t.setFloor(Blocks.stone.asFloor());
                ts.get(12,12).setBlock(Blocks.coreShard,Team.sharded);
            });
            state.map=new mindustry.maps.Map(arc.struct.StringMap.of("name","T7 test"));
            var type=content.unit("starlight-astral-19");
            check(type!=null && type.localizedName.startsWith("T7") && type.unlockedNow() && !type.isHidden(),"registration");
            type.checkStats();
            check(type.fullIcon.found() && type.cellRegion.found() && type.region.found(),"art");
            check(type.range==512 && type.weapons.size==9 && type.engines.size==3,"layout");
            for(var w:type.weapons)check(w.region.found(),"sprite "+w.name);
            check(Math.abs(type.estimateDps()-53200)<1,"single target estimate "+type.estimateDps());
            ship=type.spawn(Team.sharded,480,600);
            ship.vel.set(type.speed,0);
            ship.update();
            check(ship.x>480 && ship.health==300000 && ship.armor==55 && ship.isFlying(),"flight");
            int id=ship.id;
            var file=new Fi("t7.msav");
            SaveIO.save(file);
            logic.reset();
            SaveIO.load(file);
            ship=Groups.unit.getByID(id);
            check(ship!=null && ship.type==type && ship.mounts.length==9,"restore");
            ship.set(480,600);
            ship.updateLastPosition();
            ship.vel.setZero();
            ship.rotation=0;
            target=dummy(680,12);
            rear=dummy(736,32);
            var ally=UnitTypes.reign.spawn(Team.sharded,364,600);
            ally.health=1000;
            state.teams.updateTeamStats();
            Groups.unit.updatePhysics();
            for(int i=2;i<6;i++){
                var w=ship.mounts[i].weapon;
                check(w.reload==8 && w.bullet.range==480 && w.bullet.damage==1200 && w.bullet.pierce &&
                    w.bullet.pierceBuilding && w.bullet.pierceCap==4,"lance "+i);
            }
            var fork=ship.mounts[6].weapon;
            check(fork.reload==120 && fork.bullet.range==432 && fork.shoot.shots==1,"fork");
            var orb=fork.bullet.create(ship,ship.team,632,600,0);
            Time.delta=1;
            for(int i=0;i<29;i++)orb.update();
            check(orb.fdata==5 && target.health==998500,"arcs before pulse "+orb.fdata+" "+target.health);
            orb.update();
            check(orb.fdata==6 && target.health==995800,"first pulse "+target.health);
            Time.delta=13;
            for(int i=0;i<19;i++)orb.update();
            check(!orb.isAdded() && orb.fdata==54 && Math.abs(orb.x-1064)<.01,"tile count "+orb.fdata);
            check(ship.health==300000 && ally.health==1000,"friendly fire");
            Log.info("T7 orb @ arcs, first pulse + arc 2700",orb.fdata);
            target.health=rear.health=1000000;
            for(int i=0;i<280;i++){
                if(i>=90 && i<=170)target.y=600+Math.min(i-90,170-i)*.7f;
                tick(true);
                if(i==32 || i==67 || i==258 || (i>=90 && i<=170))for(int j=0;j<2;j++){
                    var beam=ship.mounts[j].bullet;
                    check(beam!=null && beam.isAdded() && beam.lifetime==240,"beam "+j);
                    check(Math.abs(beam.x-557)<.1f && Math.abs(Math.abs(beam.y-600)-12.5f)<.1f,"muzzle");
                    check(Angles.angleDist(beam.rotation(),beam.angleTo(target))<.1f,"convergence");
                    check(beam.data==target && Math.abs(beam.fdata-beam.dst(target))<.1f,"one focus "+j);
                    check(Math.abs(beam.aimX-target.x)<.1f && Math.abs(beam.aimY-target.y)<.1f,"endpoint "+j);
                }
            }
            Log.info("T7 beam damage @ rear @",1000000-target.health,1000000-rear.health);
            check(target.health<=910000 && rear.health==1000000,"single-target lasers");
            // A single wall on the centerline must catch both beams even
            // when the two separated muzzles could otherwise straddle it.
            var tile=world.tile(77,75);
            tile.setBlock(Blocks.copperWall,Team.crux);
            tile.build.health=tile.build.maxHealth=1000000;
            float hp=target.health;
            ship.setupWeapons(type);
            for(int i=0;i<60;i++)tick(true);
            check(tile.build.health<1000000 && hp==target.health && rear.health==1000000,"wall blocks both beams");
            for(int i=0;i<2;i++)check(ship.mounts[i].bullet.data==tile.build,"wall focus "+i);
            Log.info("T7 moving focus and wall intercept, damage @",1000000-tile.build.health);
            for(var b:Groups.bullet.copy())b.remove();
            tile.setBlock(Blocks.air);
            ship.setupWeapons(type);
            int orbs=0;
            var enemyShot=UnitTypes.dagger.weapons.first().bullet.create(target,Team.crux,400,680,180);
            enemyShot.vel.setZero();
            enemyShot.lifetime=100;
            for(int i=0;i<260;i++){
                tick(false);
                for(var ability:ship.abilities)ability.update(ship);
                for(var b:Groups.bullet)if(b.owner==ship && b.type==fork.bullet && b.time==1){
                    check(Math.abs(b.originX-456.5f)<.1f && Math.abs(b.originY-600)<.1f,"fork muzzle");
                    orbs++;
                }
                if(i==20)check(!enemyShot.isAdded(),"point defense");
            }
            Log.info("T7 orbs @ repair @",orbs,ally.health);
            check(orbs==3 && ally.health>=5500,"orbs and repair");
            for(int j=2;j<6;j++){
                int shots=ship.mounts[j].totalShots;
                check(shots>=31 && shots<=33,"lance "+j+" shots "+shots);
            }
            for(int j=0;j<7;j++)check(ship.mounts[j].totalShots>0,"mount "+j);
            Log.info("PASS T7 COMBAT");
            for(var b:Groups.bullet.copy())b.remove();
            ally.remove();
            ship.setupWeapons(type);
            target.hitSize=target.type.hitSize;
            rear.set(710,600);
            target.set(637,600);
            target.updateLastPosition();
            rear.updateLastPosition();
            target.hitTime=rear.hitTime=0;
        }finally{
            Time.setRuns(old);
            Time.setInternalTime(clock);
        }
    }

    static void draw(int frame){
        if(frame<3){
            Draw.proj(0,0,384,216);
            for(int i=0;i<2;i++){
                var u=ship.type.create(i==0?Team.sharded:Team.crux);
                u.set(96+192*i,108);
                u.rotation=i==0?90:60;
                if(i==1)for(var m:u.mounts)if(m.weapon.rotate)m.rotation=46;
                u.type.draw(u);
            }
            return;
        }
        var old=Time.getRuns();
        double clock=Time.getInternalTime();
        Time.setRuns(previewRuns);
        try{
            arc.Core.camera.position.set(550,600);
            arc.Core.camera.update();
            for(int i=0;i<2;i++){
                Groups.effect.update();
                tick(false);
            }
            target.hitTime=Math.min(.32f,Math.max(0,target.hitTime-.12f));
            rear.hitTime=Math.min(.32f,Math.max(0,rear.hitTime-.12f));
            Draw.proj(360,492,384,216);
            ship.type.draw(ship);
            target.type.draw(target);
            rear.type.draw(rear);
            for(var e:Groups.effect)if(e.effect.layer>mindustry.graphics.Layer.flyingUnit)e.draw();
            for(var b:Groups.bullet)b.draw();
        }finally{
            Time.setRuns(old);
            Time.setInternalTime(clock);
        }
    }
}
