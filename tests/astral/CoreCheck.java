package test;

import arc.*;
import arc.graphics.g2d.Draw;
import arc.util.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.CoreBlock;
import static mindustry.Vars.*;

public class CoreCheck{
    static final mindustry.type.UnitType[] refs={UnitTypes.alpha,UnitTypes.beta,UnitTypes.gamma,UnitTypes.gamma};
    static final CoreBlock[] cores=new CoreBlock[4];
    static void check(boolean ok,String msg){
        if(!ok)throw new AssertionError(msg);
    }
    static void checkEmber(mindustry.gen.Unit u){
        float delta=Time.delta;
        try{
            Time.delta=1;
            int shots=0;
            float side=0;
            check(u.shield==300 && u.type.range==240,"Ember shield and range");
            for(int tick=0;tick<120;tick++){
                for(var mount:u.mounts){
                    mount.aimX=u.x;mount.aimY=u.y+180;mount.shoot=true;
                    mount.weapon.update(u,mount);
                }
                for(var b:mindustry.gen.Groups.bullet.copy().select(b->b.owner==u)){
                    float dx=b.originX-u.x;
                    Log.info("CORE Ember tick @ x @ y @",tick,dx,b.originY-u.y);
                    check(Math.abs(dx)==6 && dx!=side && b.originY-u.y==13,"alternating Ember tips");
                    check(b.type.damage==150 && Math.abs(b.type.speed*b.type.lifetime-240)<.001f &&
                        b.type.homingPower==.065f && b.type.buildingDamageMultiplier==.1f,"Ember projectile");
                    check(tick==shots*6,"Ember shot interval "+tick);
                    shots++;
                    side=dx;
                    b.remove();
                }
            }
            check(shots==20,"Ember two-second volley "+shots);
        }finally{Time.delta=delta;}
    }
    static void checkVolley(mindustry.gen.Unit u){
        var beam=u.mounts[0].weapon.bullet;
        check(beam instanceof mindustry.entities.bullet.LaserBulletType laser && laser.length==320 && laser.damage==600,"laser");
        check(arc.Core.atlas.find("starlight-pilot-flare-launcher").found(),"missing launcher");
        check(u.maxHealth==1500 && u.shield==600,"shield and health "+u.shield);
        Log.info("CORE star range @ max @",u.type.range,u.type.maxRange);
        var old=Time.getRuns();
        double clock=Time.getInternalTime();
        float delta=Time.delta;
        Time.setRuns(new arc.struct.Seq<>());
        try{
            Time.delta=1;
            var foe=UnitTypes.reign.spawn(Team.crux,u.x,u.y+100);
            foe.armor=20;
            state.teams.updateTeamStats();
            mindustry.gen.Groups.unit.updatePhysics();
            int beams=0,rockets=0;
            float lastX=0;
            for(int tick=0;tick<130;tick++){
                Time.update();
                for(var mount:u.mounts){
                    mount.aimX=u.x;mount.aimY=u.y+100;mount.shoot=true;
                    mount.weapon.update(u,mount);
                }
                var all=mindustry.gen.Groups.bullet.copy().select(b->b.owner==u);
                for(var b:all)if(b.type==beam){
                    float x=b.originX-u.x;
                    Log.info("CORE laser tick @ wing @",tick,x);
                    check(Math.abs(x)==7.5f && x!=lastX && b.originY-u.y==27,"wing emitter");
                    check(tick==beams*30,"laser delay "+tick);
                    lastX=x;
                    beams++;
                }
                for(var mount:u.mounts){
                    boolean active=mount.weapon.x==lastX && tick%30<16;
                    check((mount.recoil>0 && mount.weapon.recoil>0)==active,"wing recoil "+tick+" mount "+mount.weapon.x+" amount "+mount.recoil);
                }
                for(var b:all)if(b.type!=beam){
                    Log.info("CORE missile tick @ x @ y @",tick,b.originX-u.x,b.originY-u.y);
                    check((b.originX-u.x)*lastX>0 && b.type.damage==300 && b.type.buildingDamageMultiplier==.1f && b.type.homingPower>.3f &&
                        b.type.lifetime*b.type.speed==240,"missile spec");
                    check(tick==rockets/3*30+rockets%3*4,"rack delay");
                    rockets++;
                }
                for(var b:all)b.remove();
                if(tick==0){
                    check(foe.getDuration(beam.status)>298,"laser status "+foe.getDuration(beam.status));
                    foe.update();
                    check(foe.armorOverride==15,"armor "+foe.armorOverride);
                }
            }
            check(beams==5 && rockets==15,"volley "+beams+" "+rockets);
            foe.remove();
        }finally{Time.setRuns(old);Time.setInternalTime(clock);Time.delta=delta;}
    }
    static void start(){
        try{
            check(!mods.getMod("starlight").hasContentErrors(),"core parse");
            var planet=content.planet("starlight-mortarian");
            var branch=planet.techTree;
            int index=0;
            for(String id:new String[]{"pyrite","tungsten","nova","flare"}){
                var core=cores[index]=(CoreBlock)content.block("starlight-core-"+id);
                Log.info("CORE @ @ @ @ @ @",core,core.size,core.region.width,core.teamRegion.found(),core.thruster1.found(),core.thruster2.found());
                check(core.size==new int[]{5,6,7,9}[index] && core.region.width==32*core.size && core.fullIcon.found(),"core size");
                check(core.thruster1.found() && core.thruster2.found() && core.teamRegion.found(),"landing sprites");
                var local=core.techNodes.find(n->n.planet==planet);
                check(core.techNodes.size==2 && local.parent==branch && core.shownPlanets.contains(planet),"research "+id);
                var pilot=core.unitType;
                var base=refs[index];
                float expected=new float[]{22.5f,33f,41.25f,50f}[index]*tilesize/60f;
                Log.info("PILOT @ speed @ base @ exhaust @",pilot,pilot.speed,base.speed,base.engineOffset);
                check(Math.abs(pilot.speed-expected)<0.0001f,"pilot speed "+id);
                check(pilot==content.unit("starlight-pilot-"+id) && pilot.region.found() && pilot.cellRegion.found()
                    && pilot.fullIcon.found() && pilot.flying && !pilot.isEnemy,"pilot "+pilot);
                check(pilot.region.width==new int[]{48,64,96,128}[index] &&
                    pilot.region.height==new int[]{64,128,160,224}[index],"pilot size "+id);
                check(pilot.weapons.size==(index>=2?2:1) && pilot.weapons.first().region.found() &&
                    pilot.weapons.first().heatRegion.found() && pilot.weapons.first().name.equals(pilot.name+"-gun"),"weapon "+id);
                check(pilot.health==new float[]{150,300,900,1500}[index] && pilot.armor==index*5 &&
                    pilot.mineTier==base.mineTier && pilot.mineSpeed==new float[]{6.5f,9,14,20}[index] &&
                    pilot.mineRange==new float[]{8.75f,10,15,20}[index]*tilesize &&
                    pilot.buildRange==new float[]{27.5f,32,35,40}[index]*tilesize &&
                    pilot.buildSpeed==new float[]{.75f,1f,1.75f,2.4f}[index] &&
                    pilot.itemCapacity==new int[]{50,70,100,150}[index],"pilot stats "+id);
                var main=pilot.weapons.first();
                check(main.bullet.damage==new float[]{9,18,150,600}[index] &&
                    main.bullet.range==new float[]{15,22,30,40}[index]*tilesize &&
                    main.reload==new float[]{9,24,12,60}[index],"pilot weapon "+id);
                if(index==1)check(pilot.range==22*tilesize && main.shoot.shots==3 &&
                    main.bullet.homingPower>0 && main.bullet.homingPower<.065f,"weak homing");
                Log.info("PILOT stats @ hp @ armor @ cargo @ mine @ range @ build @ range @",id,pilot.health,pilot.armor,
                    pilot.itemCapacity,pilot.mineSpeed,pilot.mineRange/tilesize,pilot.buildSpeed,pilot.buildRange/tilesize);
                check(pilot.buildBeamOffset==new float[]{7.5f,12.5f,19f,14f}[index],"beam offset");
                check(pilot.outlineRegion.found() && pilot.weapons.first().outlineRegion.found(),"smooth outlines "+id);
                branch=local;
                check(universe.getLoadout(core).findCore()==core,"missing loadout "+id);
                index++;
            }
            logic.reset();
            universe.clearLoadoutInfo();
            world.loadSector(planet.getStartSector(),new WorldParams());
            var team=state.rules.defaultTeam;
            check(team.core().block==cores[0],"landing "+team.core().block);
            var cargo=content.item("starlight-solid-water");
            team.core().items.set(cargo,317);
            for(int i=0;i<4;i++){
                var next=cores[i];
                var tile=team.core().tile;
                if(i<2){
                    state.rules.infiniteResources=true;
                    check(!cores[i+2].canPlaceOn(tile,team,0),"skipped core tier");
                    state.rules.infiniteResources=false;
                }
                if(i>0){
                    next.unlock();
                    for(var stack:next.requirements)team.core().items.set(stack.item,stack.amount+5);
                    check(Build.validPlace(next,team,tile.x,tile.y,0),"placement "+next);
                    Build.beginPlace(null,next,team,tile.x,tile.y,0,null);
                    for(var stack:next.requirements)check(team.core().items.get(stack.item)==5,"payment "+stack.item);
                }
                check(team.core().block==next && team.core().items.get(cargo)==317,"upgrade "+next);
                int capacity=new int[]{8000,20000,47000,67670}[i];
                check(team.core().storageCapacity==capacity,"capacity "+next+" "+team.core().storageCapacity);
                team.core().items.set(cargo,capacity);
                int cells=0;
                for(Tile t:world.tiles)if(t.build==team.core())cells++;
                check(cells==next.size*next.size,"footprint "+cells);
                var file=new arc.files.Fi("core.msav");
                mindustry.io.SaveIO.save(file);
                logic.reset();
                mindustry.io.SaveIO.load(file);
                check(team.core().block==next && team.core().items.get(cargo)==capacity && team.core().storageCapacity==capacity,"load "+next);
                Log.info("CORE capacity @ @",next,team.core().items.get(cargo));
                team.core().items.set(cargo,317);
                var testPlayer=mindustry.gen.Player.create();
                testPlayer.team(team);
                testPlayer.add();
                CoreBlock.playerSpawn(team.core().tile,testPlayer);
                var craft=testPlayer.unit();
                check(craft.type==next.unitType && craft.spawnedByCore && craft.isPlayer() && craft.canMine(content.item("starlight-pyrite"))
                    && craft.canMine(Items.graphite) && !craft.canMine(cargo),"spawn/mining "+craft.type);
                var originalPlayer=player;
                var camera=Core.camera.position.cpy();
                try{
                    player=testPlayer;
                    for(int tiles:new int[]{0,12,26,40,80,12}){
                        Core.camera.position.set(craft.x+tiles*8,craft.y);
                        craft.update();
                        float factor=tiles<=12?1:tiles==26?1.5f:2;
                        check(Math.abs(craft.speedMultiplier-factor)<.001f,"camera boost "+tiles+" "+craft.speedMultiplier);
                    }
                    float sx=craft.x,sy=craft.y;
                    craft.rotation=90;
                    craft.vel.setZero();
                    for(int tick=0;tick<16;tick++){
                        Core.camera.position.set(craft.x,craft.y+400);
                        craft.update();
                        craft.movePref(new arc.math.geom.Vec2(0,craft.speed()));
                    }
                    Log.info("CORE flight @ @ / @",craft.type,craft.vel.len(),craft.type.speed);
                    check(craft.vel.len()>craft.type.speed,"actual flight "+craft.type);
                    craft.set(sx,sy);
                    craft.vel.setZero();
                    player=originalPlayer;
                    Core.camera.position.set(craft.x+800,craft.y);
                    craft.update();
                    check(craft.speedMultiplier==1f,"foreign camera");
                }finally{
                    player=originalPlayer;
                    Core.camera.position.set(camera);
                }
                craft.rotation=90;
                if(i==2)checkEmber(craft);
                else if(i==3)checkVolley(craft);
                else{
                for(var mount:craft.mounts){
                    mount.aimX=craft.x;
                    mount.aimY=craft.y+100;
                    mount.shoot=true;
                    mount.reload=0;
                    mount.weapon.update(craft,mount);
                }
                var shots=mindustry.gen.Groups.bullet.copy().select(b->b.owner==craft && b.type==craft.mounts[0].weapon.bullet);
                check(shots.any(),"fire "+craft.type+" "+shots.size);
                for(var mount:craft.mounts){
                    var gun=mount.weapon;
                    check(gun.bullet.buildingDamageMultiplier==.1f,"core building damage "+gun.name);
                    var shot=shots.find(b->Math.abs(b.originX-craft.x-gun.x)<.01f);
                    check(shot!=null && Math.abs(shot.originY-craft.y-gun.y-gun.shootY)<.01f,"muzzle "+craft.type);
                    Log.info("CORE shot @ @ @",craft.type,shot.originX-craft.x,shot.originY-craft.y);
                }
                }
                testPlayer.clearUnit();
                testPlayer.remove();
                craft.remove();
                Log.info("CORE saved @ @",next,cells);
            }
            for(var core:cores){
                logic.reset();
                universe.updateLoadout(core,universe.getLoadout(core));
                world.loadSector(planet.sectors.get(32),new WorldParams());
                check(team.core().block==core,"landing from loadout "+core);
                check(state.rules.waveTeam.cores().isEmpty(),"unexpected generated enemy base");
            }
            var aircraft=new arc.struct.Seq<mindustry.type.UnitType>();
            for(var c:cores)aircraft.addUnique(c.unitType);
            for(var t:refs)aircraft.addUnique(t);
            var original=new arc.struct.ObjectFloatMap<mindustry.entities.bullet.BulletType>();
            for(var t:aircraft)for(var w:t.weapons)original.put(w.bullet,w.bullet.buildingDamageMultiplier);
            for(var target:new mindustry.type.Planet[]{Planets.serpulo,planet,Planets.serpulo,Planets.erekir}){
                logic.reset();
                state.rules.planet=target;
                world.loadGenerator(40,40,tiles->tiles.fill());
                for(var t:aircraft)for(var w:t.weapons){
                    check(w.bullet.damage>0 && w.bullet.buildingDamageMultiplier==(target==Planets.serpulo?0f:original.get(w.bullet,-1f)),
                        "planet multiplier "+t+" "+target+" "+w.bullet.buildingDamageMultiplier);
                    for(var other:content.units())if(!aircraft.contains(other))
                        check(!other.weapons.contains(g->g.bullet==w.bullet),"shared projectile "+other);
                }
            }
            Log.info("PASS CORE Serpulo building damage");
            logic.reset();
            world.loadGenerator(64,40,tiles->{
                tiles.fill();
                for(Tile t:tiles)t.setFloor(content.block("starlight-astral-slate").asFloor());
                for(int i=0;i<4;i++)tiles.get(15+new int[]{3,10,18,27}[i],15).setBlock(cores[i],Team.sharded);
                Block[] references={Blocks.coreShard,Blocks.coreFoundation,Blocks.coreNucleus,
                    Blocks.coreBastion,Blocks.coreCitadel,Blocks.coreAcropolis};
                for(int i=0;i<references.length;i++)
                    tiles.get(new int[]{15,19,25,30,36,43}[i],25).setBlock(references[i],Team.sharded);
            });
            Events.run(EventType.Trigger.uiDrawEnd,CoreCheck::draw);
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }

    static void draw(){
        try{
            Draw.flush();
            var proj=new arc.math.Mat().set(Draw.proj());
            Draw.proj(12*8,10*8,36*8,20.25f*8);
            for(int x=12;x<=48;x++)for(int y=10;y<=31;y++){
                var tile=world.tile(x,y);
                tile.floor().drawBase(tile);
            }
            for(var b:Team.sharded.cores())b.draw();
            Draw.flush();Draw.proj(proj);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/cores.png"));
            Draw.proj(0,0,144,81);
            Draw.color(arc.graphics.Color.valueOf("484354"));
            arc.graphics.g2d.Fill.rect(72,40.5f,144,81);
            Draw.reset();

            for(int i=0;i<8;i++){
                var type=i<4?refs[i]:cores[i-4].unitType;
                var unit=type.create(Team.sharded);
                unit.rotation=90;
                unit.elevation=1;
                unit.set(new int[]{15,44,79,120}[i%4],i<4?72:33);
                type.drawEngines(unit);
                type.drawOutline(unit);
                type.drawWeaponOutlines(unit);
                type.drawBody(unit);
                type.drawCell(unit);
                type.drawWeapons(unit);
                Draw.reset();
            }
            Draw.flush();Draw.proj(proj);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/core-craft.png"));
            Draw.proj(0,0,176,99);
            Draw.color(arc.graphics.Color.valueOf("393747"));
            arc.graphics.g2d.Fill.rect(88,49.5f,176,99);
            Draw.reset();
            for(int i=0;i<4;i++){
                var type=cores[i].unitType;
                var u=type.create(i%2==0?Team.crux:Team.sharded);
                u.rotation=63;
                u.elevation=1;
                u.set(new int[]{18,48,88,143}[i],57);
                u.vel.trns(u.rotation,type.speed*2f);
                type.drawOutline(u);
                type.drawWeaponOutlines(u);
                type.drawEngines(u);
                type.drawBody(u);
                type.drawCell(u);
                type.drawWeapons(u);
                Draw.reset();
            }
            Draw.flush();Draw.proj(proj);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/core-boost.png"));
            Draw.proj(0,0,128,72);
            Draw.color(arc.graphics.Color.valueOf("252738"));
            arc.graphics.g2d.Fill.rect(64,36,128,72);
            Draw.reset();
            var ember=cores[2].unitType;
            for(int i=0;i<3;i++){
                var u=ember.create(i==2?Team.crux:Team.sharded);
                u.rotation=i==2?63:90;
                u.elevation=1;
                u.set(21+43*i,45);
                if(i>0)u.vel.trns(u.rotation,ember.speed*2f);
                ember.drawEngines(u);ember.drawOutline(u);ember.drawWeaponOutlines(u);
                ember.drawBody(u);ember.drawCell(u);ember.drawWeapons(u);
                Draw.reset();
            }
            Draw.flush();Draw.proj(proj);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/ember.png"));
            Draw.proj(0,0,144,81);
            Draw.color(arc.graphics.Color.valueOf("202433"));
            arc.graphics.g2d.Fill.rect(72,40.5f,144,81);
            Draw.reset();
            var star=cores[3].unitType;
            for(int n=0;n<2;n++){
                var u=star.spawn(Team.sharded,n==0?35:100,32);
                u.set(n==0?35:100,32);u.rotation=90;u.elevation=1;
                if(n==1)for(var mount:u.mounts){
                    mount.aimX=u.x;mount.aimY=u.y+110;mount.shoot=true;
                    mount.weapon.update(u,mount);
                }
                star.drawEngines(u);star.drawOutline(u);star.drawWeaponOutlines(u);
                star.drawBody(u);star.drawCell(u);star.drawWeapons(u);
                for(var b:mindustry.gen.Groups.bullet.copy())if(b.owner==u){Log.info("BEAM @ @ @",b.x,b.y,b.fdata);b.time=3;b.draw();}
                Draw.reset();
            }
            Draw.flush();Draw.proj(proj);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/starwing.png"));
            Draw.proj(0,0,144,81);
            Draw.color(arc.graphics.Color.valueOf("242536"));
            arc.graphics.g2d.Fill.rect(72,40.5f,144,81);
            Draw.reset();
            for(int i=0;i<4;i++){
                var type=cores[i].unitType;
                var u=type.spawn(Team.sharded,(2+i*4)*8,32);
                u.rotation=90;u.elevation=1;
                u.plans.addLast(new mindustry.entities.units.BuildPlan(2+i*4,9,0,Blocks.copperWall));
                u.buildAlpha=1;
                type.drawEngines(u);type.drawOutline(u);type.drawWeaponOutlines(u);
                type.drawBody(u);type.drawCell(u);type.drawWeapons(u);
                u.drawBuilding();
                Draw.reset();
            }
            Draw.flush();Draw.proj(proj);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/pilot-build.png"));
            Log.info("PASS CORE upgrades, loadouts and saves");
        }finally{Core.app.exit();}
    }
}
