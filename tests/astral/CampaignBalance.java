package test;
import arc.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.Turret;
import mindustry.world.blocks.defense.turrets.Turret.TurretBuild;
import static mindustry.Vars.*;

// One spawn lane. Replay actual campaign rosters with identical lanes, no return fire.
public class CampaignBalance{
    record Wave(int index,Seq<SpawnGroup> groups){}
    record Battery(String name,Item ammo,int count){}
    static Seq<Wave> sample(Sector sector,boolean mod,int rolls){
        logic.reset();
        world.loadSector(sector,new WorldParams());
        var rules=state.rules;
        var base=rules.spawns.select(g->g.type.isVanilla());
        int end=rules.winWave;
        Log.info("BALANCE sector @ @ threat @ end @",sector.planet,sector.id,sector.threat,end);
        if(end<1 || end>100 || rules.attackMode)throw new AssertionError("not a survival sector");
        var waves=new Seq<Wave>();
        for(int roll=0;roll<rolls;roll++){
            rules.tags.clear();
            rules.tags.put("starlight-waves-seed",Long.toString(87123985L+roll*7919L));
            rules.spawns=base.copy();
            for(int i=0;i<end;i++){
                state.wave=i+1;
                if(mod)Events.fire(new EventType.WaveEvent());
                var wave=new Wave(i,new Seq<>());
                for(var g:rules.spawns){
                    if(g.team!=null && g.team!=Team.crux)continue;
                    for(int j=0;j<g.getSpawned(i);j++)wave.groups.add(g);
                }
                if(wave.groups.any())waves.add(wave);
            }
        }
        return waves;
    }
    static void run(String id,Seq<Wave> waves,Battery battery){
        var block=(Turret)content.block(battery.name);
        int total=0,extra=0,escaped=0,clean=0,ticks=0,shots=0;
        float residual=0;
        for(var wave:waves){
            Mathf.rand.setSeed(301L+wave.index);
            Time.setRuns(new Seq<>());
            var guns=new Seq<TurretBuild>();
            for(int i=0;i<battery.count;i++){
                var tile=world.tile(28,40+(2*i+1-battery.count)*block.size);
                tile.setBlock(block,Team.sharded);
                var gun=(TurretBuild)tile.build;
                gun.rotation=0;
                gun.reloadCounter=block.reload;
                guns.add(gun);
            }
            float x=guns.first().x,y=guns.first().y+(battery.count-1)*block.size*8;
            var units=new Seq<Unit>();
            int n=0;
            for(var group:wave.groups){
                Unit u=group.createUnit(Team.crux,wave.index);
                u.set(x+400+16*(n/4),y+((n*3)%4-1.5f)*12);
                u.rotation=180;
                u.add();
                u.controller(new mindustry.entities.units.AIController(){
                    @Override public void updateUnit(){}
                });
                units.add(u);
                if(!u.type.isVanilla())extra++;
                n++;total++;
            }
            int leaks=escaped,t=0;
            while(units.any() && t++<2400){
                Time.update();
                for(var u:units){
                    // Allow engine status effects, shields and healing, but keep a fixed path.
                    float nextX=u.x-u.type.speed*u.speedMultiplier, lane=u.y;
                    u.vel.set(-u.type.speed*u.speedMultiplier,0);
                    u.update();
                    u.set(nextX,lane);
                }
                state.teams.updateTeamStats();
                Groups.unit.updatePhysics();Groups.bullet.updatePhysics();
                for(var gun:guns){
                    if(gun.power!=null)gun.power.status=1;
                    if(battery.ammo!=null && gun.acceptItem(gun,battery.ammo))gun.handleItem(gun,battery.ammo);
                    if(battery.ammo==null && block.hasLiquids)gun.liquids.set(content.liquid("starlight-lumina"),block.liquidCapacity);
                    gun.update();
                }
                Groups.bullet.update();Groups.bullet.collide();
                for(int j=units.size-1;j>=0;j--){
                    Unit u=units.get(j);
                    if(u.dead || !u.isAdded() || u.x<=x+block.size*4+u.hitSize*0.5f){
                        if(u.isAdded() && !u.dead){escaped++;residual+=u.health+u.shield;}
                        u.remove();units.remove(j);
                    }
                }
            }
            if(units.any())throw new AssertionError("timeout "+units.first().type+" wave "+wave.index+" speed "+units.first().speedMultiplier);
            if(escaped==leaks){clean++;ticks+=t;}
            for(var b:Groups.bullet.copy())b.remove();
            for(var u:Groups.unit.copy())u.remove();
            for(var gun:guns){shots+=gun.totalShots;gun.tile.setAir();}
            Groups.updatePooling();
        }
        Log.info("BALANCE @ @ n=@ extra=@ leaks=@ residual=@ cleared=@/@ time=@ shots=@",id,block.name,total,extra,escaped,(int)residual,clean,waves.size,ticks/(60f*clean),shots);
        if(total==0 || shots==0)throw new AssertionError("empty test");
    }
    static void start(){
        try{
            var mort=content.planet("starlight-mortarian");
            var s=sample(Planets.serpulo.getStartSector(),false,1);
            var mid=sample(SectorPresets.stainedMountains.sector,false,1);
            var m=sample(mort.getStartSector(),true,8);
            var late=sample(mort.sectors.get(91),true,8);
            logic.reset();
            world.loadGenerator(180,80,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());});
            Time.setDeltaProvider(()->1f);Time.delta=1;
            for(var waves:java.util.List.of(s,m,mid,late)){
                boolean hard=waves==late || waves==mid;
                String id=waves==mid?"mountains":waves==late?"mort91":waves==s?"zero":"mort";
                if(!hard){
                    run(id,waves,new Battery("duo",Items.copper,4));
                    run(id,waves,new Battery("starlight-grit",content.item("starlight-pyrite"),4));
                }
                run(id,waves,new Battery("salvo",Items.graphite,2));
                run(id,waves,new Battery("starlight-glint",content.item("starlight-stardust"),2));
                run(id,waves,new Battery("starlight-arclet",null,2));
                if(hard){
                    run(id,waves,new Battery("spectre",Items.thorium,2));
                    run(id,waves,new Battery("starlight-fluxstorm",null,2));
                }
            }
            Log.info("PASS BALANCE");
        }catch(Throwable t){t.printStackTrace();}
        Core.app.exit();
    }
}
