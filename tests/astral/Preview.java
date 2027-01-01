package test;
import arc.*;
import arc.graphics.g2d.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.world.*;
import mindustry.content.*;
import mindustry.world.blocks.distribution.Conveyor;
import mindustry.world.blocks.distribution.ItemBridge;
import mindustry.world.blocks.units.UnitFactory;
import mindustry.world.blocks.units.UnitFactory.UnitFactoryBuild;
import static mindustry.Vars.*;
public class Preview extends mindustry.mod.Mod{
 int frame=-4, dustSeed;
 float mistX;
 final EffectState[] emptyArcs=new EffectState[2];
 Unit wingPilot,wingTarget;
 final arc.struct.Seq<Time.DelayRun> wingRuns=new arc.struct.Seq<>();
 UnitFactory f;
 UnitFactory factory(int tier){
   return (UnitFactory)content.block("starlight-astral-foundry"+(tier==5?"":"-t"+tier));
 }
 static final String[] guns="grit shrike crag arclet rime splitter skyveil meltwave daybreak cascade arbalest fluxstorm sundrop".split(" ");
 arc.struct.Seq<Block> orderedGuns(){
   return content.blocks().select(b -> b.category==mindustry.type.Category.turret && b.name.startsWith("starlight-"));
 }
 void checkProgression(){
   var tide=content.block("starlight-star-extractor");
   var drill=content.block("starlight-flare-drill");
   check(tide.category==mindustry.type.Category.production && tide.category==drill.category &&
       tide.id>drill.id,"Tide drill category");
   check(tide.techNodes.any(),"Tide research");
   for(var node:tide.techNodes)check(node.parent.content==content.block("starlight-star-water-pump"),"Tide prerequisite");
   Log.info("PASS TIDE @ @",tide.localizedName,tide.category);
   var list=orderedGuns();
   String[] order=("grit glint rime duststorm crag arclet shrike star-turret gel-mortar splitter skyveil lightweaver meltwave miasma purge-mist "+
      "meteor gemini fluxstorm cascade arbalest daybreak sundrop eternal-turret").split(" ");
   check(list.size==order.length,"turret count "+list);
   for(int i=0;i<order.length;i++){
     var gun=list.get(i);
     check(gun.name.equals("starlight-"+order[i]) && gun.description.contains(String.format(java.util.Locale.ROOT,"%02d/%d",i+1,order.length)),
         "turret rank "+i+" "+gun+" "+gun.description);
   }
   var items=content.items().select(item->item.name.startsWith("starlight-"));
   String[] materials="pyrite solid-water cosmic-dust stardust lumen-fiber lumen-gel nova-slag dormant-spore fungal-mass living-hypha staralloy stellar-flare-ore fission-product flare-alloy starcore stellar-remnant".split(" ");
   check(items.size==materials.length,"resource count "+items);
   for(int i=0;i<materials.length;i++)check(items.get(i).name.equals("starlight-"+materials[i]),"item order "+items);
   for(int tier=1;tier<5;tier++)check(factory(tier).id<factory(tier+1).id,"foundry order "+tier);
   Log.info("PASS PROGRESSION @",list);
 }
 record Landing(int frame,float x,float y){}
 final arc.struct.Seq<Landing> landings=new arc.struct.Seq<>();
 final arc.struct.Seq<Time.DelayRun> cascadeRuns=new arc.struct.Seq<>();
 void checkDaybreakTargets(){
   var site=world.tile(50,100);
   var wall=world.tile(90,100);
   var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-daybreak");
   site.setBlock(gun,Team.sharded);
   var m=(mindustry.world.blocks.defense.turrets.PowerTurret.PowerTurretBuild)site.build;
   check(gun.targetAir && gun.targetGround && gun.targetBlocks && gun.shootType.range==760,"Daybreak coverage");
   m.power.status=1;m.rotation=0;
   var ore=content.item("starlight-flare-alloy");
   m.items.add(ore,6);
   var air=UnitTypes.flare.spawn(Team.crux,m.x+759,m.y);
   var ground=UnitTypes.dagger.spawn(Team.crux,m.x+500,m.y);
   var beyond=UnitTypes.flare.spawn(Team.crux,m.x+761,m.y);
   var near=UnitTypes.flare.spawn(Team.crux,m.x+130,m.y);
   for(var u:new Unit[]{air,ground,beyond,near}){
     u.health=u.maxHealth=30000;u.armor=0;
   }
   beyond.armor=near.armor=10;
   wall.setBlock(Blocks.thoriumWall,Team.crux);
   wall.build.health=wall.build.maxHealth=30000;
   float clock=Time.time;
   for(int i=0;i<3;i++){
     state.teams.updateTeamStats();Groups.unit.updatePhysics();
     m.reloadCounter=gun.reload;
     for(int tick=0;tick<60 && m.totalShots==i;tick++){Time.time++;m.update();}
     check(m.totalShots==i+1 && m.items.get(ore)==4-2*i,"Daybreak fire "+i);
     check(near.health==30000 && beyond.health==30000,"Daybreak air bounds");
     if(i==0){
       check(air.health==24600 && ground.health==30000,"Daybreak air "+air.health);
       air.remove();
     }else if(i==1){
       check(ground.health==24600,"Daybreak ground");
       ground.remove();
     }else check(wall.build.health<30000,"Daybreak building");
     for(var b:Groups.bullet.copy())if(b.owner==m)b.remove();
   }
   var barrier=world.tile(78,100);
   barrier.setBlock(content.block("starlight-field-wall"),Team.crux);
   barrier.build.power.status=1;
   float hp=wall.build.health;
   gun.shootType.create(m,Team.sharded,m.x,m.y,0,-1,1,1,null,null,wall.build.x,wall.build.y).remove();
   check(!barrier.build.absorbLasers() && barrier.build.health==1080 && wall.build.health==hp,"shielded Daybreak");
   barrier.setAir();
   Time.time=clock;
   near.remove();beyond.remove();site.setAir();wall.setAir();
   Log.info("PASS DAYBREAK air, ground, buildings and range limits");
 }
 void checkArsenal(){
   float time=Time.time;
   for(int k=0;k<guns.length;k++){
     String id=guns[k];
     var gun=(mindustry.world.blocks.defense.turrets.Turret)content.block("starlight-"+id);
     gun.checkStats();
     check(gun.techNodes.size==2 && gun.region.found() && gun.fullIcon.found() &&
        Core.atlas.find(gun.name+"-heat").found() && Core.atlas.find(gun.name+"-base").found(),"gun art and tech "+id);
     var site=world.tile(90,100);
     site.setBlock(gun,Team.sharded);
     var m=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)site.build;
     m.rotation=0;
     if(id.equals("sundrop") || id.equals("daybreak")){
       var input=(mindustry.world.consumers.ConsumeItems)gun.findConsumer(c->c instanceof mindustry.world.consumers.ConsumeItems);
       boolean solar=id.equals("sundrop");
       var ammo=content.item(solar?"starlight-stellar-remnant":"starlight-flare-alloy");
       check(input.items.length==1 && input.items[0].item==ammo &&
          input.items[0].amount==(solar?1:2),"shot cost "+id);
       check(m.acceptItem(m,ammo) && (!solar || !m.acceptItem(m,content.item("starlight-flare-alloy"))),"ammo filter "+id);
     }
     boolean heatJet=id.equals("meltwave"), sky=id.equals("skyveil");
     Unit[] victims=new Unit[heatJet?17:5];
     float distance=sky?420:Math.max(70,gun.minRange+30);
     for(int j=0;j<victims.length;j++){
       float dx=heatJet?(j<14?28+8*j:j==16?134:90):distance+j*19;
       var u=victims[j]=(gun.targetGround && !(heatJet && j==15)?UnitTypes.dagger:UnitTypes.flare)
           .spawn(Team.crux,m.x+dx,m.y+(heatJet && j==14?20:0));
       u.health=u.maxHealth=30000;u.armor=0;
     }
     state.teams.updateTeamStats(); Groups.unit.updatePhysics();
     m.target=victims[0];
     if(m.power!=null)m.power.status=1;
     mindustry.world.consumers.ConsumeLiquid fuel=gun.findConsumer(c->c instanceof mindustry.world.consumers.ConsumeLiquid && !c.optional);
     if(gun.hasItems || fuel!=null){
       for(int t=0;t<=gun.reload+2;t++){Time.time++;m.update();}
       check(m.totalShots==0,"unloaded firing "+id);
     }
     if(gun instanceof mindustry.world.blocks.defense.turrets.ItemTurret it){
       var item=it.ammoTypes.keys().next();
       check(m.acceptItem(m,item),"ammo rejected "+id);
       m.handleItem(m,item);
     }else if(gun.hasItems){
       for(var c:gun.consumers)if(c instanceof mindustry.world.consumers.ConsumeItems inputs)
         for(var stack:inputs.items){
           check(m.acceptItem(m,stack.item),"feed "+id);
           m.handleStack(stack.item,stack.amount,null);
         }
     }
     if(fuel!=null){
       var fluid=content.liquid("starlight-lumina");
       check(m.acceptLiquid(m,fluid),"fluid "+id);
       m.liquids.add(fluid,fuel.amount*(float)Math.ceil(gun.reload)+.002f);
     }
     m.target=victims[0];m.reloadCounter=0;
     var savedRuns=Time.getRuns();
     double savedClock=Time.getInternalTime();
     if(id.equals("cascade"))Time.setRuns(new arc.struct.Seq<>());
     for(int t=0;t<gun.reload;t++){
       Time.time++;
       m.update();
       if(id.equals("rime") && t+1<gun.reload)check(m.totalShots==0,"early rime shot "+t);
     }
     if(id.equals("cascade")){
       try{
         check(m.totalShots==1 && m.queuedBullets==5 && m.items.total()==0,"cascade prepayment");
         m.targetPos.add(0,100);
         for(int t=1;t<=20;t++){
           Time.update();
           check(m.totalShots==1+t/4,"cascade timing "+t+" shots "+m.totalShots);
         }
         var volley=Groups.bullet.copy().select(q->q.owner==m);
         check(volley.size==6 && m.queuedBullets==0,"six rounds");
         check(Core.atlas.find("starlight-cascade-missile").found(),"missile sprite");
         for(int i=0;i<6;i++){
           var shot=volley.get(i);
           float dx=i<3?9:-1,dy=i<3?10-i*10:(i-4)*10;
           check(arc.math.Mathf.dst(shot.originX,shot.originY,m.x+dx,m.y+dy)<.02f,
              "cascade muzzle "+i+" "+(shot.originX-m.x)+" "+(shot.originY-m.y));
           check(arc.math.Mathf.dst(shot.aimX,shot.aimY,shot.x+shot.vel.x*shot.lifetime,shot.y+shot.vel.y*shot.lifetime)<.02f,"cascade impact "+i);
         }
         Log.info("PASS CASCADE six origins, 4 tick delay, one payment");
       }finally{Time.setRuns(savedRuns);Time.setInternalTime(savedClock);}
     }
     Log.info("GUN @ shots @ reload @ efficiency @ hp @",id,m.totalShots,m.reloadCounter,m.efficiency,victims[0].health);
     check(m.totalShots==gun.shoot.shots,"volley "+id+" "+m.totalShots);
     if(gun instanceof mindustry.world.blocks.defense.turrets.PowerTurret && gun.hasItems)
       check(m.items.total()==0,"volley cost "+id+" "+m.items.total());
     if(sky){
       check(m.range()==424 && m.peekAmmo().homingRange==424 && m.peekAmmo().speed*m.peekAmmo().lifetime>=424,"skyveil reach");
       Log.info("PASS SKYVEIL @ range @ target",m.range(),victims[0].dst(m));
     }
     if(heatJet){
       check(Math.abs(m.range()-400f/3)<.001f,"jet range "+m.range());
       for(int j=0;j<victims.length;j++){
         check(victims[j].health==(j<14?29935:30000),"jet target "+j+" hp "+victims[j].health);
       }
       var fuse=(mindustry.world.blocks.defense.turrets.Turret)Blocks.fuse;
       check(gun.shootSound==fuse.shootSound && gun.shootSoundVolume==fuse.shootSoundVolume,"meltwave fuse sound");
       check(gun.reload==7.5f && fuel.amount==.05f,"meltwave reload and fuel");
       // Top up only the fuel so optional coolant cannot accelerate the measured cadence.
       for(int tick=9;tick<=60;tick++){
         m.liquids.add(fuel.liquid,fuel.amount);
         Time.time++;
         m.update();
         check(m.totalShots==tick*2/15,"meltwave tick "+tick+" shots "+m.totalShots);
       }
       Log.info("PASS MELTWAVE Fuse sound, 8 shots in 60 ticks, 14 full hits, off-axis and air excluded");
     }
     if(id.equals("arclet") || id.equals("fluxstorm") || id.equals("daybreak")){
       float[] hits=switch(id){
         case "arclet" -> new float[]{36,18,9,4.5f,2.25f};
         case "fluxstorm" -> new float[]{440,220,110,55,27.5f};
         case "daybreak" -> new float[]{0,0,0,0,5400};
         default -> throw new AssertionError(id);
       };
       for(int j=0;j<5;j++)check(Math.abs(victims[j].health-(30000-hits[j]))<.02f,"impact "+id+" "+j+" "+victims[j].health);
     }
     var shots=Groups.bullet.copy().select(q->q.owner==m);
     if(id.equals("daybreak")){
       var q=shots.first();
       check(q.lifetime==26 && q.data instanceof arc.math.geom.Vec2 end && end.within(victims[4],1),"beam endpoint");
       for(int t=0;t<26;t++)q.update();
       check(victims[4].health==24600,"beam repeated damage");
       var miss=q.type.create(m,m.team,m.x+30,m.y,0,-1,1,1,null,null,m.x+500,m.y);
       check(miss.data instanceof arc.math.geom.Vec2 aim && aim.within(m.x+500,m.y,1),"missing beam on miss");
       miss.remove();
     }
     if(id.equals("sundrop")){
       var q=shots.first();
       check(arc.math.Mathf.dst(q.originX,q.originY,m.x,m.y)<3,"sundrop launch well");
       check(q.lifetime==90 && q.within(victims[0],1) && victims[0].health==30000,"solar warning");
       for(int t=0;t<89;t++)q.update();
       check(victims[0].health==30000,"premature sundrop");
       q.update();
       check(victims[0].health==19500 && victims[1].health>19500 && victims[4].health==30000,"sundrop falloff "+victims[0].health);
     }
     if(id.equals("arbalest")){
       var targets=new arc.struct.ObjectSet<Object>();
       check(m.acceptItem(m,content.item("starlight-stellar-flare-ore")) &&
           !m.acceptItem(m,Items.silicon) && !m.acceptItem(m,content.item("starlight-stardust")),"arbalest ammo");
       float[] forward={11.5f,16,16,11.5f}, side={9.5f,3.5f,-3.5f,-9.5f};
       for(int i=0;i<4;i++){
         var q=shots.get(i);
         targets.add(q.data);
         check(arc.math.Mathf.dst(q.originX,q.originY,m.x+forward[i],m.y+side[i])<.02f,
           "arbalest muzzle "+i+" "+(q.originX-m.x)+" "+(q.originY-m.y));
       }
       Log.info("PASS ARBALEST four ports");
       check(targets.size==4,"split locks "+targets.size);
     }
     if(id.equals("cascade")) for(var q:shots)
       check(arc.math.Mathf.dst(q.x+q.vel.x*q.lifetime,q.y+q.vel.y*q.lifetime,victims[0].x,victims[0].y)<40.1f,"scatter");
     if(id.equals("rime")){
       var q=shots.first();
       check(gun.reload==15 && q.damage==32 && m.totalAmmo==1,"rime damage and ammo");
       q.set(victims[0]);
       q.collision(victims[0],q.x,q.y);
       var status=q.type.status;
       check(status.name.equals("starlight-"+id+"-slow") && status.speedMultiplier==.8f,"slow type "+id);
       check(victims[0].getDuration(status)==60 && victims[1].getDuration(status)==0 &&
           victims[2].getDuration(status)==0,"slow area "+id+" "+victims[1].getDuration(status));
     }
     if(id.equals("splitter")){
       var q=shots.first();
       q.collision(victims[0],q.x,q.y);
       q.collision(victims[1],q.x,q.y);
       check(victims[0].health==29400 && victims[1].health==29580,"pierce "+victims[0].health+" "+victims[1].health);
     }
     boolean arc=id.equals("arclet") || id.equals("fluxstorm");
     if(arc || id.equals("daybreak") || id.equals("sundrop")){
       float limit=switch(id){case "arclet" -> 160; case "fluxstorm" -> 312; case "daybreak" -> 760f; default -> 688;};
       check(m.range()==limit,"wrong range "+id+" "+m.range());
       for(var c:gun.consumers)if(c instanceof mindustry.world.consumers.ConsumeItems inputs)
         for(var stack:inputs.items)m.handleStack(stack.item,stack.amount,null);
       if(fuel!=null)m.liquids.add(fuel.liquid,20);
       int payment=gun.hasItems?m.items.total():0;
       m.reloadCounter=gun.reload;
       m.rotation=0;
       m.target=null;
       for(float extra:new float[]{200,1}){
         m.control(mindustry.logic.LAccess.shoot,(m.x+limit+extra)/8,m.y/8,1,0);
         Time.time++;m.update();
         check(m.totalShots==1 && (!gun.hasItems || m.items.total()==payment),"out of range shot "+id);
       }
       var type=shots.first().type;
       if(arc){
         var remote=world.tile(165,100);
         remote.setBlock(Blocks.coreShard,Team.crux);
         var core=remote.build;
         float hp=core.health;
         state.teams.updateTeamStats();
         m.control(mindustry.logic.LAccess.shoot,core.x/8,core.y/8,1,0);
         Time.time++;m.update();
         check(m.totalShots==1 && core.health==hp,"remote core fired on "+id);
         var forced=type.create(m,m.team,m.x+gun.shootY,m.y,0,-1,1,1,null,null,core.x,core.y);
         forced.update();
         check(core.health==hp && !forced.isAdded(),"remote core damaged "+id);
         remote.setAir();
         Log.info("PASS REMOTE CORE @",id);
       }
       var invalid=type.create(m,m.team,m.x+gun.shootY,m.y,0,-1,1,1,null,null,m.x+limit+80,m.y);
       check(invalid.hit && invalid.lifetime==0 && invalid.data==null,"unbounded strike "+id);
       invalid.update();
       check(!invalid.isAdded(),"invalid strike persisted "+id);
       var edge=UnitTypes.dagger.spawn(Team.crux,m.x+limit+3,m.y);
       edge.health=edge.maxHealth=30000;edge.armor=0;
       state.teams.updateTeamStats();Groups.unit.updatePhysics();
       m.control(mindustry.logic.LAccess.shoot,(m.x+limit)/8,m.y/8,1,0);
       Time.time++;m.update();
       check(m.totalShots==2 && (!gun.hasItems || m.items.total()==0),"valid edge shot "+id+" "+m.targetPos);
       var last=Groups.bullet.find(b->b.owner==m);
       check(last!=null && !last.hit,"valid shot missing "+id);
       if(id.equals("daybreak"))check(edge.health==30000 && last.data instanceof arc.math.geom.Vec2 end && end.within(m.x+limit,m.y,1),"rail snapped outside");
       else if(arc){
         check(edge.health==30000,"arc snapped beyond boundary "+id);
         var near=UnitTypes.dagger.spawn(Team.crux,m.x+limit-6,m.y);
         near.health=near.maxHealth=30000;near.armor=0;
         var links=java.util.Arrays.copyOf(victims,id.equals("fluxstorm")?10:5);
         for(int j=victims.length;j<links.length;j++){
           var extra=links[j]=UnitTypes.dagger.spawn(Team.crux,near.x,near.y);
           extra.maxHealth=30000;
           extra.armor=0;
         }
         for(int j=0;j<links.length;j++){
           links[j].set(near.x+160,near.y-60*(j+1));
           links[j].health=30000;
         }
         edge.set(near.x+161,near.y);
         state.teams.updateTeamStats();Groups.unit.updatePhysics();
         var gap=type.create(m,m.team,m.x+gun.shootY,m.y,0,-1,1,1,null,null,near.x,near.y);
         check(near.health<30000 && edge.health==30000 && links[0].health==30000,"jump over 20 tiles "+id);
         gap.remove();
         near.health=30000;
         edge.set(near.x+160,near.y);
         state.teams.updateTeamStats();Groups.unit.updatePhysics();
         var chain=type.create(m,m.team,m.x+gun.shootY,m.y,0,-1,1,1,null,null,near.x,near.y);
         check(near.health==30000-type.damage && edge.health==30000-type.damage/2,"20 tile jump "+id);
         for(int j=0;j<links.length;j++){
           float expected=j<(id.equals("arclet")?4:9)?type.damage/(4<<j):0;
           check(links[j].health==30000-expected,"arc link "+id+" "+j+" hp "+links[j].health);
         }
         for(int j=victims.length;j<links.length;j++)links[j].remove();
         Log.info("PASS ARC LINKS @",id);
         chain.remove();near.remove();
       }else check(last.within(m.x+limit,m.y,1),"solar impact outside");
       last.remove();edge.remove();
       Log.info("PASS RANGE @ @",id,limit);
     }
     if(id.equals("cascade")){
       m.items.add(content.item("starlight-nova-slag"),6);
       m.liquids.add(fuel.liquid,20);
       m.reloadCounter=gun.reload;m.rotation=0;m.target=null;
       m.control(mindustry.logic.LAccess.shoot,(m.x+1200)/8,m.y/8,1,0);
       Time.time++;m.update();
       check(m.totalShots==6 && m.queuedBullets==0 && m.items.total()==6,"distant cascade fired");
     }
     for(var q:shots){
       if(!q.vel.isZero()){
         q.set(m.x+m.range()+50,m.y);
         q.update();
         check(!q.isAdded() && q.dst(m)<=m.range()+.01f,"projectile escaped "+id);
       }
       q.remove();
     }
     for(var u:victims)u.remove();
     site.setAir();
   }
   Time.time=time;
   Log.info("PASS ARSENAL");
 }
 void checkMeteor(){
   var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-meteor");
   var laser=(mindustry.entities.bullet.LaserBulletType)gun.shootType;
   check(laser.pierceCap==-1 && laser.pierceBuilding && gun.range==400 && laser.length+gun.shootY==400 && gun.reload==30 && gun.consPower.usage*60==300 && gun.shootY==30,"meteor specification");
   check(gun.techNodes.size==2 && !gun.techNodes.contains(n->n.parent.content!=content.block("starlight-star-turret")),"meteor research");
   for(var turret:new Block[]{gun,content.block("starlight-star-turret")})
     check(java.util.Arrays.stream(turret.requirements).anyMatch(s->s.item==content.item("starlight-nova-slag") && s.amount==10),"nova slag cost "+turret);
   check(gun.region.found() && Core.atlas.find(gun.name+"-heat").found() && Core.atlas.find(gun.name+"-base").found(),"meteor art");
   String[] mats={"starlight-pyrite","graphite","tungsten","starlight-stardust","starlight-cosmic-dust"};
   int[] cost={600,750,300,700,700};
   for(int i=0;i<5;i++){
     boolean found=false;
     for(var item:gun.requirements)if(item.item==content.item(mats[i]) && item.amount==cost[i])found=true;
     check(found,"meteor cost "+mats[i]);
   }
   var tile=world.tile(126,115);
   tile.setBlock(gun,Team.sharded);
   var mount=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)tile.build;
   mount.rotation=0;
   Unit[] targets=new Unit[12];
   for(int i=0;i<targets.length;i++){
      var u=targets[i]=(i%2==0?UnitTypes.flare:UnitTypes.dagger).spawn(Team.crux,mount.x+48+30*i,mount.y);
      u.health=u.maxHealth=10000;u.armor=0;
   }
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   float time=Time.time;
   mount.target=targets[0];
   mount.power.status=0;
   for(int tick=0;tick<60;tick++){Time.time++;mount.update();}
   check(mount.totalShots==0,"meteor fired without power");
   mount.power.status=1;
   mount.reloadCounter=0;
   for(int tick=0;tick<60;tick++){
     Time.time++;mount.update();
     check(mount.totalShots==(tick+1)/30,"meteor cadence "+tick+" "+mount.totalShots+" "+mount.reloadCounter+" "+mount.efficiency);
   }
   for(int i=0;i<targets.length;i++){
      check(targets[i].health==9400,"meteor pierce "+i+" hp "+targets[i].health);
      targets[i].remove();
   }
   var far=UnitTypes.flare.spawn(Team.crux,mount.x+52*tilesize,mount.y);
   far.health=far.maxHealth=10000;far.armor=0;
   mount.target=null;
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(int i=0;i<60;i++){Time.time++;mount.update();}
   check(far.health==10000 && mount.totalShots==2,"meteor beyond 50 tiles");
   far.set(mount.x+50*tilesize-1,mount.y);
   far.updateLastPosition();
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(int i=0;i<30 && mount.totalShots==2;i++){Time.time++;mount.update();}
   check(far.health==9700,"meteor 50 tile edge "+far.health);
   far.remove();
   for(var shot:Groups.bullet.copy())if(shot.owner==mount)shot.remove();
   tile.setAir();Time.time=time;
   Log.info("PASS METEOR power, 50 tiles, 2/s, 300 damage, unlimited pierce (12 mixed targets)");
 }
 void checkCracker(){
   var block=content.block("starlight-slag-cracker");
   var fuel=content.item("starlight-nova-slag");
   var product=content.item("starlight-fission-product");
   var fluid=content.liquid("starlight-lumina");
   check(block.size==3 && block.outputsItems() && product.fullIcon.found(),"cracker assets");
   for(String suffix:new String[]{"","-bottom","-tray","-cover"})check(Core.atlas.find(block.name+suffix).found(),"cracker art "+suffix);
   var cost=new mindustry.world.modules.ItemModule();
   for(var req:block.requirements)cost.add(req.item,req.amount);
   check(block.requirements.length==4 && cost.get(fuel)==300 && cost.get(Items.silicon)==250 && cost.get(Items.tungsten)==100 &&
       cost.get(content.item("starlight-solid-water"))==20,"cracker cost");
   check(block.techNodes.size==2 && product.techNodes.size==2,"cracker research");
   var tile=world.tile(30,30);
   tile.setBlock(block,Team.sharded);
   var b=tile.build;
   var graph=b.power.graph;
   check(b.acceptItem(b,fuel) && !b.acceptItem(b,product) && b.acceptLiquid(b,fluid) && !b.acceptLiquid(b,Liquids.water),"cracker filters");
   b.items.add(fuel,12);
   b.update();
   check(graph.getPowerNeeded()==0 && b.getPowerProduction()==0,"no fluid");
   b.liquids.add(fluid,24);
   for(int i=0;i<90;i++){graph.update();b.update();}
   check(b.items.get(fuel)==12 && b.getPowerProduction()==0 && graph.getPowerNeeded()==5,"no ignition "+graph.getPowerNeeded());
   var cell=world.tile(32,30);
   cell.setBlock(Blocks.battery,Team.sharded);
   graph=b.power.graph;
   check(cell.build.power.graph==graph,"battery connection");
   cell.build.power.status=1;
   float initial=graph.getBatteryStored();
   for(int i=0;i<60;i++){graph.update();b.update();check(b.getPowerProduction()==0,"early ignition "+i);}
   check(Math.abs(initial-graph.getBatteryStored()-300)<.1f && graph.getPowerNeeded()==0,"startup cost "+(initial-graph.getBatteryStored())+" need "+graph.getPowerNeeded());
   for(int i=1;i<=720;i++){
      graph.update();b.update();
      check(Math.abs(b.getPowerProduction()*60-1024)<.01f && graph.getPowerNeeded()==0,"continuous generation "+i);
      check(b.items.get(product)==i/360*10,"output timing "+i);
      if(i==135){
         var buf=new java.io.ByteArrayOutputStream();
         b.write(new Writes(new java.io.DataOutputStream(buf)));
         b.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),b.version());
      }
   }
   check(b.items.get(fuel)==0 && b.liquids.get(fluid)==0,"exact batch cost");
   graph.update();b.update();
   check(b.getPowerProduction()==0 && graph.getPowerNeeded()==0,"stopped");
   b.items.add(fuel,6);b.liquids.add(fluid,12);b.items.remove(product,5);
   b.update();
   check(graph.getPowerNeeded()==0 && b.getPowerProduction()==0 && b.items.get(fuel)==6,"output full");
   b.items.remove(product,1);
   b.update();
   check(graph.getPowerNeeded()==5 && b.getPowerProduction()==0,"restart");
   cell.setAir();tile.setAir();
   Log.info("PASS SLAG CRACKER");
 }
 static final String[] tungstenLine={"dust-compressor","lumen-spinner","gel-mixer","lumen-grower","alloy-mill"};
 static final String[] mycoLine={"spore-inducer","tissue-vat","hypha-loom","sap-extractor","tissue-recycler","purge-mixer",
     "culture-bed","mat-harvester","myco-reactor","hypha-wall"};
 void checkMiasma(){
   float clock=Time.time;
   var site=world.tile(40,90);
   var target=world.tile(54,90);
   var friendly=world.tile(53,92);
   var sap=content.liquid("starlight-eclipse-sap");
   var effect=content.statusEffect("starlight-erosion");
   var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-miasma");
   check(gun.shootType.despawnEffect!=Fx.none && gun.shootType.despawnEffect.lifetime==150f,"mist dispersal");
   check(gun.range==110*tilesize && gun.shootType.range==gun.range,"mist turret and cloud range");
   check(gun.fullIcon.found() && effect.fullIcon.found() && Core.atlas.has(gun.name+"-base"),"mist art");
   check(gun.drawer instanceof mindustry.world.draw.DrawTurret head && head.liquidDraw==sap,"mist window fuel");
   for(String layer:new String[]{"","-base","-top","-liquid","-heat"}){
     var r=Core.atlas.find(gun.name+layer);
     check(r.found() && r.width==128 && r.height==128,"mist layer "+layer);
   }
   for(var p:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     int[] links={0}; p.techTree.each(n->{if(n.content==gun && n.parent.content==sap)links[0]++;}); check(links[0]==1,"mist research "+p);
   }
   site.setBlock(gun,Team.sharded);
   target.setBlock(Blocks.thoriumWall,Team.crux);
   friendly.setBlock(Blocks.thoriumWall,Team.sharded);
   var m=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)site.build;
   m.rotation=0;m.reloadCounter=gun.reload;
   target.build.health=target.build.maxHealth=20000;
   float allyHP=friendly.build.health;
   m.liquids.add(sap,59);
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(int tick=0;tick<50;tick++){Time.time++;m.update();}
   check(m.totalShots==0 && m.liquids.get(sap)==59,"partial sap");
   m.liquids.add(sap,1);
   for(int tick=0;tick<60 && m.totalShots==0;tick++){Time.time++;m.update();}
   check(m.totalShots==1 && m.liquids.get(sap)==0,"mist shot "+m.totalShots+" sap "+m.liquids.get(sap));
   var cloud=Groups.bullet.find(b->b.owner==m);
   check(cloud!=null,"missing mist");
   var air=UnitTypes.flare.spawn(Team.crux,target.worldx(),m.y+10);
   var land=UnitTypes.dagger.spawn(Team.crux,target.worldx(),m.y-10);
   var ally=UnitTypes.dagger.spawn(Team.sharded,target.worldx(),m.y+6);
   var outside=UnitTypes.flare.spawn(Team.crux,target.worldx(),m.y+60);
   land.health=land.maxHealth=20000;land.armor=50;
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   float start=cloud.x;
   for(int i=0;i<160;i++){
     Time.time++;cloud.update();
     if(i==40)check(Math.abs(cloud.x-start)<.01f,"mist collection");
   }
   check(cloud.x>start+120,"mist drift "+cloud.x+" start "+start);
   cloud.remove();
   check(air.getDuration(effect)==1800 && land.getDuration(effect)==1800 &&
     ally.getDuration(effect)==0 && outside.getDuration(effect)==0,"mist contact "+air.getDuration(effect)+" "+land.getDuration(effect));
   air.remove();ally.remove();outside.remove();
   land.remove();
   for(int tick=1;tick<=1801;tick++){
     Events.fire(EventType.Trigger.afterGameUpdate);
     land.update();
     if(tick==60)check(target.build.health==19700 && land.health==19700,"mist dps "+target.build.health+" "+land.health);
   }
   check(target.build.health==11000 && friendly.build.health==allyHP && land.health==11000 && land.getDuration(effect)==0,
     "mist expiry "+target.build.health+" land "+land.health);
   // A second cloud refreshes an existing exposure, never doubling the DPS.
   for(int pass=0;pass<2;pass++){
     var repeat=gun.shootType.create(m,Team.sharded,target.worldx()-14,m.y,0f);
     repeat.time=42; Time.time+=4; repeat.update(); repeat.remove();
     for(int t=0;t<60;t++)Events.fire(EventType.Trigger.afterGameUpdate);
     check(target.build.health==11000-(pass+1)*300,"mist stack "+target.build.health);
   }
   for(int t=0;t<1740;t++)Events.fire(EventType.Trigger.afterGameUpdate);
   check(target.build.health==1700,"mist refresh "+target.build.health);
   target.setAir();
   // Fire at the maximum range using real targeting. Probe both sides of the
   // plume midway through flight, after it has reached its full diameter.
   var distant=UnitTypes.flare.spawn(Team.crux,m.x+110*tilesize,m.y);
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   m.liquids.add(sap,60);m.rotation=0;m.reloadCounter=gun.reload;
   for(int i=0;i<100 && m.totalShots==1;i++){Time.time++;m.update();}
   var farCloud=Groups.bullet.find(b->b.owner==m);
   check(farCloud!=null && m.totalShots==2,"mist did not target 110 tiles");
   var insideMist=UnitTypes.flare.spawn(Team.crux,m.x+55*tilesize,m.y+4.75f*tilesize);
   var clearMist=UnitTypes.flare.spawn(Team.crux,m.x+55*tilesize,m.y+5.75f*tilesize);
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(int i=0;i<700 && farCloud.isAdded();i++){Time.time++;farCloud.update();}
   check(!farCloud.isAdded() && distant.getDuration(effect)>0 && insideMist.getDuration(effect)>0 &&
       clearMist.getDuration(effect)==0,"mist reach/radius "+(farCloud.x-m.x)+" "+distant.getDuration(effect)+
       " "+insideMist.getDuration(effect)+" "+clearMist.getDuration(effect));
   Log.info("PASS MIASMA 110 tiles, 5 tile radius, distance @",(farCloud.x-m.x)/tilesize);
   distant.remove();insideMist.remove();clearMist.remove();
   site.setAir();friendly.setAir();
   Time.time=clock;
   Log.info("PASS MIASMA 60 sap, drift, unit and building erosion, allies, expiry");
 }
 void checkPurge() throws Exception{
   var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-purge-mist");
   var purge=content.liquid("starlight-purge-fluid");
   var pollution=content.statusEffect("starlight-pollution");
   var erosion=content.statusEffect("starlight-erosion");
   var mat=content.block("starlight-blight-mat");
   var node=content.block("starlight-blight-node");
   var nest=content.block("starlight-blight-factory-t1");
   check(gun.range==60*tilesize && gun.shootType.range==gun.range && gun.size==4,"purge reach");
   check(gun.drawer instanceof mindustry.world.draw.DrawTurret head && head.liquidDraw==purge,"purge windows");
   for(var p:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
      int[] n={0}; p.techTree.each(t->{if(t.content==gun && t.parent.content==purge)n[0]++;});
      check(n[0]==1,"purge research "+p);
   }
   float time=Time.time;
   var site=world.tile(40,90);
   site.setBlock(gun,Team.sharded);
   var m=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)site.build;
   m.rotation=0;m.reloadCounter=gun.reload;
   var normal=content.unit("starlight-astral-2").spawn(Team.crux,m.x+50,m.y);
   var far=content.unit("starlight-astral-2-blighted").spawn(Team.crux,m.x+gun.range,m.y);
   var ally=content.unit("starlight-astral-2-blighted").spawn(m.team,m.x+120,m.y);
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   m.liquids.add(purge,59);
   for(int i=0;i<60;i++){Time.time++;m.update();}
   check(m.totalShots==0 && m.liquids.get(purge)==59,"purge incomplete payment");
   m.liquids.add(purge,1);
   for(int i=0;i<80 && m.totalShots==0;i++){Time.time++;m.update();}
   var b=Groups.bullet.find(a->a.owner==m);
   check(b!=null && b.data==far && m.liquids.get(purge)==0,"purge target or fuel "+m.target);
   var inside=far.type.spawn(Team.crux,m.x+240,m.y+6.75f*8);
   var outside=far.type.spawn(Team.crux,m.x+240,m.y+7.75f*8+far.hitSize/2);
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(int i=0;i<b.lifetime-1 && b.isAdded();i++){Time.time++;b.update();}
   check(b.isAdded() && b.collided.contains(far.id) && b.collided.contains(inside.id)
       && !b.collided.contains(outside.id) && !b.collided.contains(normal.id) && !b.collided.contains(ally.id),
       "purge radius/filter "+far.id+" "+inside.id+" "+outside.id+" "+b.collided+" distance "+(b.x-m.x));
   b.update();check(!b.isAdded(),"purge expires");
   check(normal.team==Team.crux && normal.getDuration(erosion)==0 && ally.team==m.team,"purge bystanders");
   for(var u:new Unit[]{far,inside,outside,normal,ally})u.remove();
   var moving=content.unit("starlight-astral-2-blighted").spawn(Team.crux,m.x+320,m.y);
   m.target=moving;
   var weak=gun.shootType.create(m,m.team,m.x+gun.shootY,m.y,0f);
   var mist=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-miasma");
   var original=mist.shootType.create(m,m.team,m.x+gun.shootY,m.y,0f);
   weak.time=original.time=42;
   for(int t=0;t<60;t++){
     moving.y=m.y+210+t;
     Time.time++;weak.update();original.update();
   }
   check(Math.abs(weak.fdata-9f)<.02f && original.fdata>40f,"mist steering "+weak.fdata+" / "+original.fdata);
   moving.set(m.x-100,m.y);
   for(int t=0;t<30;t++){Time.time++;weak.update();}
   check(weak.data==null && Math.abs(weak.fdata-9f)<.02f,"purge behind");
   Log.info("PASS PURGE steering @ degrees in 1s, released rear target",weak.fdata);
   weak.remove();original.remove();moving.remove();
   var method=gun.shootType.getClass().getDeclaredMethod("chance",int.class);method.setAccessible(true);
   var rng=arc.math.Mathf.rand;
   long s0=rng.seed0,s1=rng.seed1;
   long good=1,bad=1;
   while(new arc.math.Rand(good).nextFloat()>=.01f)good++;
   while(new arc.math.Rand(bad).nextFloat()<=.4f)bad++;
   m.target=null;
   for(int i=1;i<=16;i++){
     int model=i==16?2:i;
     var base=content.unit("starlight-astral-"+model);
     float rate=(Float)method.invoke(null,model-1);
     check(rate==(model<=2?.4f:model<=4?.3f:model<=8?.1f:model<=12?.05f:.01f),"purge odds "+model);
     var u=(i==16?base:content.unit(base.name+"-blighted")).spawn(Team.crux,m.x+120,m.y);
     u.apply(pollution,Float.MAX_VALUE);u.apply(erosion,1800);
     u.health=u.maxHealth*.6f;
     state.teams.updateTeamStats();Groups.unit.updatePhysics();
     var failed=gun.shootType.create(m,m.team,u.x-14,u.y,0f);
     failed.time=42; Time.time+=4;rng.setSeed(bad);failed.update();
     check(u.team==Team.crux && failed.collided.contains(u.id),"miss "+i);
     for(int j=0;j<10;j++){Time.time+=4;rng.setSeed(good);failed.update();}
     check(u.team==Team.crux && failed.collided.size==1,"duplicate roll "+i);
     failed.remove();
     var next=gun.shootType.create(m,m.team,u.x-14,u.y,0f);
     next.time=42;Time.time+=4;rng.setSeed(good);next.update();next.remove();
     check(u.team==m.team && u.type==base && u.isAdded() && !u.dead && u.getDuration(pollution)==0 &&
           u.getDuration(erosion)==0 && u.mounts[0].weapon==base.weapons.first() && u.armor==base.armor &&
           Math.abs(u.healthf()-.6f)<.001f,"reclaim "+i+" "+u.team+" "+u.type+" "+u.healthf());
     u.remove();
   }
   rng.setState(s0,s1);
   Log.info("PASS PURGE 60/7, 15 models + temporary infection, one attempt, allied stats");
   // A diagonal join, a node and a multiblock nest connect the far patch.
   for(int x=52;x<=68;x++)world.tile(x,90).setBlock(mat,Team.crux);
   world.tile(69,91).setBlock(node,Team.crux);
   world.tile(71,91).setBlock(nest,Team.crux);
   for(int x=73;x<=75;x++)for(int y=90;y<=92;y++)world.tile(x,y).setBlock(mat,Team.crux);
   world.tile(76,91).setBlock(mat,m.team);
   world.tile(77,91).setBlock(mat,Team.crux);
   m.liquids.add(purge,60);m.reloadCounter=gun.reload;
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(int i=0;i<90 && m.totalShots==1;i++){Time.time++;m.update();}
   var cloud=Groups.bullet.find(a->a.owner==m);
   check(cloud!=null && m.target instanceof Building,"mat targeting "+m.target);
   for(int i=0;i<80 && cloud.isAdded();i++){Time.time++;cloud.update();}
   if(cloud.isAdded())cloud.remove();
   // The first shot only reached the near end of a continuous strip.
   var available=mat.getClass().getMethod("canSeal",Building.class);
   check(!(Boolean)available.invoke(null,world.build(52,90)) &&
       (Boolean)available.invoke(null,world.build(60,90)),"purge propagated along the strip");
   // Sample a fully formed cloud centered at (60,90). Its boundary cuts
   // between two adjacent 1x1 tiles, including along the diagonal.
   for(int y=91;y<=100;y++)world.tile(60,y).setBlock(mat,Team.crux);
   for(int x=59;x<=61;x++)for(int y:new int[]{89,91,98,99,100})
     world.tile(x,y).setBlock(mat,Team.crux);
   for(int y=91;y<=95;y++)world.tile(65,y).setBlock(mat,Team.crux);
   world.tile(66,95).setBlock(mat,Team.crux);
   world.tile(64,91).setBlock(mat,m.team);
   m.target=null;
   var sample=gun.shootType.create(m,m.team,60*tilesize-14,90*tilesize,0f);
   sample.time=42;Time.time+=4;sample.update();sample.remove();
   for(int[] pt:new int[][]{{60,90,1},{67,90,1},{68,90,0},{60,97,1},{60,98,0},{65,95,1},{66,95,0},
                            {64,91,0},{69,91,0},{71,91,0},{75,91,0},{76,91,0},{77,91,0}}){
     var part=world.build(pt[0],pt[1]);
     var seal=part.getClass().getSuperclass().getDeclaredField("sealed");seal.setAccessible(true);
     check(seal.getBoolean(part)==(pt[2]==1),"seal "+pt[0]+","+pt[1]);
     var bytes=new java.io.ByteArrayOutputStream();
     part.writeAll(new Writes(new java.io.DataOutputStream(bytes)));
     var copy=part.block.newBuilding().create(part.block,part.team);
     copy.readAll(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))),part.version());
     check(seal.getBoolean(copy)==(pt[2]==1),"saved seal "+pt[0]+","+pt[1]);
   }
   var edge=world.build(60,97);
   for(int i=0;i<3000;i++)edge.updateTile();
   check(world.tile(61,97).block()==Blocks.air && world.tile(59,97).block()==Blocks.air,"sealed growth");
   var colonyField=mat.getClass().getDeclaredField("colony");colonyField.setAccessible(true);
   var colony=colonyField.get(mat);
   var form=colony.getClass().getDeclaredMethod("form",Building.class);form.setAccessible(true);
   check(!(Boolean)form.invoke(colony,world.build(60,90)),"sealed patch formed factory");
   check((Boolean)form.invoke(colony,world.build(60,99)) && world.tile(60,99).block()==nest,"untouched patch lost factory");
   for(int x=52;x<=77;x++)for(int y=89;y<=100;y++)world.tile(x,y).setAir();
   site.setAir();Time.time=time;
   Log.info("PASS PURGE local tile contact, axial and diagonal boundaries, unaffected factory, save and restore");
 }
 void checkMyco(){
   var site=world.tile(30,30);
   var spore=content.item("starlight-dormant-spore");
   var mass=content.item("starlight-fungal-mass");
   var sap=content.liquid("starlight-eclipse-sap");
   var purge=content.liquid("starlight-purge-fluid");
   var crop=content.block("starlight-cultivated-mat");
   var wild=content.block("starlight-blight-mat");
   for(String id:mycoLine){
     var block=content.block("starlight-"+id);
     block.checkStats();
     check(block.fullIcon.found(),"myco icon "+id);
     for(var p:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
       int[] count={0};
       p.techTree.each(n->{if(n.content==block)count[0]++;});
       check(count[0]==1 && block.shownPlanets.contains(p) && block.databaseTabs.contains(p),"myco research "+id+p);
     }
     if(!(block instanceof mindustry.world.blocks.production.GenericCrafter crafter))continue;
     site.setBlock(block,Team.sharded);
     var m=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)site.build;
     for(var c:block.consumers){
       if(c instanceof mindustry.world.consumers.ConsumeItems in)
         for(var req:in.items)m.items.add(req.item,req.amount);
       if(c instanceof mindustry.world.consumers.ConsumeLiquid liq)m.liquids.add(liq.liquid,liq.amount*120);
     }
     for(int tick=0;tick<120;tick++){m.power.status=1;m.update();}
     check(m.progress<.001f,"myco progress "+id+" "+m.progress);
     if(crafter.outputItems!=null)for(var req:crafter.outputItems)check(m.items.get(req.item)==req.amount,"yield "+id);
     if(crafter.outputLiquid!=null)check(Math.abs(m.liquids.get(crafter.outputLiquid.liquid)-12)<.01f,"liquid "+id);
     if(id.equals("purge-mixer")){
       for(String layer:new String[]{"-bed","-tool","-injector","-glass"})check(Core.atlas.has(block.name+layer),"mixer "+layer);
     }
     if(id.equals("sap-extractor")){
       for(String layer:new String[]{"-glass","-pulp","-sap","-tray","-stop"})check(Core.atlas.has(block.name+layer),"press "+layer);
     }
     if(id.equals("tissue-vat")){
       var vat=m;
       check((float)Reflect.get(vat,"growth")==1f,"mature at harvest");
       for(int tick=0;tick<20;tick++)vat.update();
       check((float)Reflect.get(vat,"growth")==1f,"brief refill gap");
       for(int tick=0;tick<100;tick++)vat.update();
       check((float)Reflect.get(vat,"growth")==0f,"wither without inputs");
       for(var c:block.consumers)if(c instanceof mindustry.world.consumers.ConsumeItems in)
         for(var req:in.items)m.items.add(req.item,req.amount*2);
       for(int tick=0;tick<130;tick++){m.power.status=1;vat.update();}
       check((float)Reflect.get(vat,"growth")==1f,"steady across harvest");
       for(String layer:new String[]{"-amber","-azure","-glass"})check(Core.atlas.has(block.name+layer),"vat "+layer);
     }
     if(id.equals("culture-bed")){
       check(site.nearby(-2,-2).block()==crop && !crop.update,"crop planting");
       for(int dx=-3;dx<=3;dx++)for(int dy=-3;dy<=3;dy++){
         var t=site.nearby(dx,dy);
         if(t.block()==Blocks.air)t.setOverlay(Blocks.oreCopper);
       }
       m.items.add(spore,1);m.items.add(content.item("starlight-cosmic-dust"),4);m.liquids.add(Liquids.water,12);
       for(int i=0;i<130;i++){m.power.status=1;m.update();}
       check(m.items.total()==5 && m.liquids.get(Liquids.water)>=12 && m.progress==0,"full bed consumed resources");
       for(int dx=-3;dx<=3;dx++)for(int dy=-3;dy<=3;dy++)site.nearby(dx,dy).clearOverlay();
     }
     site.setAir();
     Log.info("PASS MYCO @",id);
   }
   site.setBlock(content.block("starlight-mat-harvester"),Team.sharded);
   var harv=site.build;
   var patch=site.nearby(-2,-2);
   var enemy=site.nearby(6,0);
   var friendly=site.nearby(3,0);
   var node=site.nearby(2,0);
   enemy.setBlock(wild,Team.crux);
   friendly.setBlock(wild,Team.sharded);
   node.setBlock(content.block("starlight-blight-node"),Team.crux);
   for(int i=0;i<150;i++){harv.power.status=1;harv.update();}
   check(patch.block()==Blocks.air && enemy.block()==Blocks.air && harv.items.get(spore)==2 && harv.items.get(mass)==4,
       "harvest "+harv.items+" "+patch.block()+" "+enemy.block());
   check(friendly.block()==wild && node.build!=null,"protected tissue");
   var savedRules=state.rules;
   try{
     state.rules=mindustry.game.Gamemode.sandbox.apply(new mindustry.game.Rules());
     for(int i=0;i<45;i++){harv.power.status=0;harv.update();}
     check(friendly.block()==wild && harv.items.get(mass)==4,"unpowered harvester");
     for(int i=0;i<62;i++){harv.power.status=1;harv.update();}
     check(friendly.block()==Blocks.air && harv.items.get(mass)==6 && harv.items.get(spore)==3,
         "sandbox friendly mat "+friendly.block()+" "+harv.items);
     check(node.build!=null,"harvested node in sandbox");
     var edge=site.nearby(20,0);
     var beyond=site.nearby(21,0);
     edge.setBlock(wild,Team.sharded);beyond.setBlock(wild,Team.sharded);
     harv.items.set(mass,32);
     for(int i=0;i<100;i++){harv.power.status=1;harv.update();}
     check(edge.block()==wild,"harvested into full storage");
     harv.items.set(mass,30);
     for(int i=0;i<170;i++){harv.power.status=1;harv.update();}
     check(edge.block()==Blocks.air && harv.items.total()==36,"20 tile harvest after unloading");
     harv.items.clear();
     for(int i=0;i<110;i++){harv.power.status=1;harv.update();}
     check(beyond.block()==wild,"harvester exceeded 20 tiles");
     beyond.setAir();
     // All three cutters must reach different plots, and a replacement must
     // survive even when it is also a harvestable mat.
     site.setAir();
     site.setBlock(content.block("starlight-mat-harvester"),Team.sharded);
     var trio=site.build;
     var a=site.nearby(-5,-2);
     var b=site.nearby(0,5);
     var c=site.nearby(6,-3);
     for(var target:new Tile[]{a,b,c})target.setBlock(crop,Team.sharded);
     for(int i=0;i<30;i++){trio.power.status=1;trio.update();}
     check((int)Reflect.get(trio,"flying")==3 && trio.items.total()==0,"three cutters outbound");
     trio.update();
     check(a.block()==Blocks.air && b.block()==Blocks.air && c.block()==Blocks.air &&
       trio.items.get(mass)==6 && trio.items.get(spore)==3,"three individual cuts");
     for(int i=0;i<30;i++){trio.power.status=0;trio.update();}
     check((int)Reflect.get(trio,"flying")==0,"coast home after power loss");
     a.setBlock(crop,Team.sharded);
     b.setBlock(crop,Team.sharded);
     for(int i=0;i<10;i++){trio.power.status=1;trio.update();}
     check((int)Reflect.get(trio,"flying")==2,"dispatch only two");
     a.setAir();a.setBlock(crop,Team.sharded);
     for(int i=0;i<51;i++){trio.power.status=1;trio.update();}
     check(a.block()==crop && b.block()==Blocks.air && trio.items.total()==12,"replacement protected");
     b.setBlock(crop,Team.sharded);
     trio.items.set(mass,29);
     trio.update();
     check((int)Reflect.get(trio,"flying")==1,"one free cargo slot");
     for(int i=0;i<60;i++){trio.power.status=1;trio.update();}
     check(a.block()==crop && b.block()==Blocks.air && trio.items.total()==36,"reserved storage");
     a.setAir();
     Log.info("PASS HARVEST three boomerangs, independent targets, recall, replacement and partial capacity");
     Log.info("PASS HARVEST sandbox, power, storage and reach");
   }finally{state.rules=savedRules;}
   site.setAir();node.setAir();friendly.setAir();
   check(content.block("starlight-spore-sprayer")==null,"retired spore sprayer");
   var wall=content.block("starlight-hypha-wall");
   site.setBlock(wall,Team.sharded);site.nearby(1,0).setBlock(wall,Team.sharded);
   var w=site.build;
   w.damage(120f);
   float damaged=w.health;
   for(int i=0;i<299;i++)w.update();
   check(w.health==damaged,"premature regeneration");
   for(int i=0;i<60;i++)w.update();
   check(Math.abs(w.health-damaged-25)<.1f,"hypha repair "+(w.health-damaged));
   site.setAir();site.nearby(1,0).setAir();
   site.setBlock(content.block("starlight-myco-reactor"),Team.sharded);
   var reactor=site.build;
   reactor.items.add(mass,12);
   check(reactor.acceptLiquid(reactor,Liquids.water) &&
         !reactor.acceptLiquid(reactor,content.liquid("starlight-lumina")),"reactor coolant");
   reactor.liquids.add(Liquids.water,24);
   reactor.power.status=0;
   reactor.update();
   check(reactor.getPowerProduction()==0 && reactor.items.get(mass)==12 &&
         reactor.liquids.get(Liquids.water)==24,"reactor cold start");
   reactor.power.status=1;
   for(int i=0;i<90;i++){
     reactor.update();
     reactor.power.graph.update();
   }
   check(Math.abs(reactor.getPowerProduction()-40)<.001f && reactor.items.get(mass)==6 &&
         Math.abs(reactor.liquids.get(Liquids.water)-15)<.001f,"reactor fuel and water");
   var grid=reactor.power.graph;
   check(Math.abs(grid.getPowerNeeded()-4)<.001f &&
         Math.abs(grid.getPowerProduced()-grid.getPowerNeeded()-36)<.001f,
         "reactor grid "+grid.getPowerProduced()+" / "+grid.getPowerNeeded());
   reactor.liquids.clear();
   reactor.update();
   check(reactor.getPowerProduction()==0,"reactor dry stop");
   site.setAir();
   Log.info("PASS MYCO harvest, regeneration, power");
 }
 void checkTungstenGuns(){
   float saved=Time.time;
   for(boolean web:new boolean[]{true,false}){
     var id=web?"starlight-lightweaver":"starlight-gel-mortar";
     var gun=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block(id);
     var item=content.item(web?"starlight-lumen-fiber":"starlight-lumen-gel");
     var slow=content.statusEffect("starlight-gel-bound");
     check(gun.size==3 && gun.fullIcon.found() && Core.atlas.has(id+"-base") && Core.atlas.has(id+"-heat") && slow.fullIcon.found(),"art "+id);
     for(var p:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
       int[] count={0};
       p.techTree.each(n->{if(n.content==gun && n.parent.content==item)count[0]++;});
       check(count[0]==1,"turret research "+p+" "+id);
     }
     var site=world.tile(40,90);
     var wall=world.tile(60,90);
     site.setBlock(gun,Team.sharded);
     wall.setBlock(Blocks.copperWall,Team.crux);
     var m=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)site.build;
     m.rotation=0;m.reloadCounter=gun.reload;
     int cost=web?2:3;
     m.handleStack(item,cost-1,null);
     state.teams.updateTeamStats();Groups.unit.updatePhysics();
     for(int t=0;t<45;t++){Time.time++;m.update();}
     check(m.totalShots==0,"underpaid "+id);
     m.handleStack(item,1,null);
     for(int t=0;t<60 && m.totalShots==0;t++){Time.time++;m.update();}
     check(m.totalShots==1 && m.totalAmmo==0,"shot cost "+id+" "+m.totalShots+" "+m.totalAmmo);
     var shot=Groups.bullet.find(b->b.owner==m);
     check(shot!=null,"no projectile "+id);
     float x=wall.worldx(),y=wall.worldy(),hp=wall.build.health;
     var u=UnitTypes.dagger.spawn(Team.crux,x+14,y+16);
     var a=UnitTypes.flare.spawn(Team.crux,x-10,y-21);
     var ally=UnitTypes.dagger.spawn(Team.sharded,x,y+10);
     var late=UnitTypes.dagger.spawn(Team.crux,x+106,y+16);
     var crossing=UnitTypes.dagger.spawn(Team.crux,x-105,y);
     for(var unit:new Unit[]{a,u,ally,late,crossing}){unit.health=unit.maxHealth=2000;unit.armor=0;}
     state.teams.updateTeamStats();Groups.unit.updatePhysics();
     for(int t=0;t<60 && shot.isAdded();t++){Time.time++;shot.update();}
     if(web){
       check(u.health==1790 && a.health==1790 && crossing.health==1790 && wall.build.health==hp-210,
         "web pulses "+u.health+" "+a.health+" "+crossing.health+" "+wall.build.health);
     }else{
       check(u.health==1890 && a.health==2000 && wall.build.health==hp-110 && u.getDuration(slow)>0 &&
         a.getDuration(slow)==0 && slow.speedMultiplier==.4f,"gel impact "+u.health+" "+a.health+" "+wall.build.health+" "+shot.x+" "+shot.y);
       late.set(x,y+19);state.teams.updateTeamStats();Groups.unit.updatePhysics();
       for(int tick=0;tick<10;tick++){Time.time++;shot.update();}
       check(late.getDuration(slow)>0 && u.health==1890,"persistent pool");
     }
     for(int t=0;t<300 && shot.isAdded();t++){Time.time++;shot.update();}
     check(!shot.isAdded() && ally.health==2000 && ally.getDuration(slow)==0 && late.health==2000 &&
           u.health==(web?1706:1890),"friendly, duration or stacking "+id+" "+u.health);
     for(var unit:new Unit[]{a,u,ally,late,crossing})unit.remove();
     wall.setAir();site.setAir();
     Log.info("PASS TUNGUN @",id);
   }
   Time.time=saved;
 }
 Unit[] tungstenTargets=new Unit[8];
 Bullet[] tungstenShots=new Bullet[2];
 void drawTungstenGuns(){
   Draw.proj(189,72,352,198);
   float dt=Time.delta;
   Time.delta=1;
   if(frame==3){
     for(int i=0;i<2;i++){
       var site=world.tile(30,30-i*15);
       var gun=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block(i==0?"starlight-lightweaver":"starlight-gel-mortar");
       site.setBlock(gun,Team.sharded);
       var m=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)site.build;
       m.rotation=0;
       for(int n=0;n<4;n++){
         var u=UnitTypes.dagger.spawn(Team.crux,m.x+new float[]{151,182,201,156}[n],m.y+new float[]{0,20,-6,-20}[n]);
         u.rotation=180;u.health=u.maxHealth=5000;u.armor=0;
         tungstenTargets[i*4+n]=u;
       }
       m.target=tungstenTargets[i*4];
       tungstenShots[i]=gun.ammoTypes.values().next().create(m,Team.sharded,m.x+gun.shootY,m.y,0,-1,1,1,null,null,m.x+151,m.y);
     }
     state.teams.updateTeamStats();Groups.unit.updatePhysics();
   }
   for(int i=0;i<2;i++){
     var m=world.tile(30,30-i*15).build;
     Draw.z(30);m.draw();
     var shot=tungstenShots[i];
     if(shot.isAdded()){
       shot.update();
       if(shot.isAdded()){Draw.z(110);shot.type.draw(shot);}
     }
   }
   for(var u:tungstenTargets){u.hitTime=0;u.draw();}
   Time.delta=dt;
 }
 void checkTungstenLine(){
   int[] amounts={4,6,4,16,10}, fluids={0,4,6,10,16}, power={100,120,90,240,420};
   String[] outputs={"graphite","starlight-lumen-fiber","starlight-lumen-gel","starlight-stardust","starlight-staralloy"};
   String[] parents={"tractor-drill","tractor-drill","tractor-drill","lumen-gel","star-smelter"};
   for(int i=0;i<tungstenLine.length;i++){
     var id="starlight-"+tungstenLine[i];
     var block=(mindustry.world.blocks.production.GenericCrafter)content.block(id);
     var output=content.item(outputs[i]);
     check(block.fullIcon.found() && output.fullIcon.found() && Core.atlas.has(id+"-tool") && Core.atlas.has(id+"-bed"),"art "+id);
     check(Math.abs(block.consPower.usage*60-power[i])<.001f && block.hasLiquids==(fluids[i]>0),"power/liquid "+id);
     var parent="starlight-"+parents[i];
     for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
       int[] count={0};
       planet.techTree.each(n->{if(n.content==block && n.parent.content.name.equals(parent))count[0]++;});
       check(count[0]==1 && block.shownPlanets.contains(planet) && block.databaseTabs.contains(planet),"line tech "+id+" "+planet);
     }
     var site=world.tile(30,30);
     site.setBlock(block,Team.sharded);
     var m=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)site.build;
     var liquid=i==3?Liquids.water:content.liquid("starlight-lumina");
     if(fluids[i]>0)m.liquids.add(liquid,2*fluids[i]);
     for(var consumer:block.consumers)if(consumer instanceof mindustry.world.consumers.ConsumeItems c)
       for(var req:c.items)m.items.add(req.item,req.amount*2);
     for(int tick=1;tick<=240;tick++){
       if(tick==55){
         float mid=m.progress;
         for(int t=0;t<40;t++){m.power.status=0;m.update();}
         check(mid>0 && mid==m.progress,"power pause "+id);
         if(i==0 || i==4)check((long)Reflect.get(m,"smokeHistory")==(255L<<40),"smoke on power loss "+id);
       }
       m.power.status=1;m.update();
       if(i==0 || i==4)check(((long)Reflect.get(m,"smokeHistory")&1L)!=0,"smoke while crafting "+id);
       if(i==3)check((boolean)Reflect.get(m,"mature")==(tick>=120),"crystal maturity "+tick);
       check(m.items.get(output)==tick/120*amounts[i],"batch "+id+" tick "+tick+" progress "+m.progress);
     }
     check(m.items.total()==amounts[i]*2 && (fluids[i]==0 || m.liquids.get(liquid)<.001f),"cost "+id);
     if(i==3){
       for(String suffix:new String[]{"-center","-left","-right","-dust","-water","-lights","-heart"})
         check(Core.atlas.has(id+suffix),"grower layer "+suffix);
       for(int n=0;n<12;n++)m.update();
       check((float)Reflect.get(m,"waterOpacity")==0f && (boolean)Reflect.get(m,"mature"),"dry culture");
       m.liquids.add(Liquids.water,10f);
       for(int n=0;n<12;n++){m.power.status=0f;m.update();}
       check((float)Reflect.get(m,"waterOpacity")==1f && (boolean)Reflect.get(m,"mature"),"unpowered refill");
       var buf=new java.io.ByteArrayOutputStream();
       m.write(new Writes(new java.io.DataOutputStream(buf)));
       Reflect.set(m,"mature",false);
       m.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),m.version());
       check((boolean)Reflect.get(m,"mature"),"restored crystal");
     }
     if(i==0 || i==4){
       for(int t=0;t<60;t++){m.power.status=1;m.update();}
       check((long)Reflect.get(m,"smokeHistory")==0L,"smoke after starvation "+id);
     }
     site.setAir();
     Log.info("PASS TUNGSTEN LINE @",id);
   }
 }
 void checkOreRoutes(){
   var mort=content.planet("starlight-mortarian");
   for(boolean flare:new boolean[]{false,true}){
     String id=flare?"flare":"slag";
     var input=flare?Items.surgeAlloy:Items.thorium;
     var output=content.item(flare?"starlight-stellar-flare-ore":"starlight-nova-slag");
     var converter=content.block("starlight-"+id+"-converter");
     var synth=content.block("starlight-"+id+"-synthesizer");
     if(flare)check(Core.atlas.find(synth.name+"-hot").found(),"press heat insert");
     check(Core.atlas.find(synth.name+"-bed").found() && Core.atlas.find(synth.name+"-tool").found(),"synthesis layers "+id);
     check(converter.techNodes.size==1 && converter.techNodes.first().planet==Planets.serpulo &&
         converter.shownPlanets.contains(Planets.serpulo) && !converter.shownPlanets.contains(mort),"converter planet "+id);
     for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,mort}){
       check(java.util.Arrays.stream(synth.requirements).anyMatch(s->s.item==output && s.amount==(flare?20:60)),"ore cost "+id);
       int[] matches={0};
       planet.techTree.each(n->{
         if(n.content!=synth)return;
         check(n.parent.content==output && n.objectives.contains(o->o instanceof Objectives.Produce prod && prod.content==output),
             "obtain product before synthesis "+id+" "+planet);
         matches[0]++;
       });
       check(matches[0]==1 && synth.shownPlanets.contains(planet) && synth.databaseTabs.contains(planet),"ore route "+planet+id);
     }
     var site=world.tile(30,30);
     site.setBlock(synth,Team.sharded);
     check(synth.size==3 && synth.region.width==96 && synth.region.height==96,"3x3 synthesis "+id);
     for(int dx=-2;dx<=2;dx++)for(int dy=-2;dy<=2;dy++){
       check((world.tile(30+dx,30+dy).build==site.build)==(Math.abs(dx)<=1 && Math.abs(dy)<=1),"synth footprint "+id);
     }
     var machine=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)site.build;
     String[] materials=flare?new String[]{"tungsten","graphite","silicon","starlight-nova-slag"}:
       new String[]{"starlight-pyrite","starlight-cosmic-dust","starlight-stardust"};
     int[] amounts=flare?new int[]{3,4,4,3}:new int[]{3,4,2};
     for(int i=0;i<materials.length;i++)machine.items.add(content.item(materials[i]),amounts[i]);
     for(int i=0;i<60;i++){machine.power.status=1;machine.update();}
     float mid=machine.progress;
     for(int i=0;i<90;i++){machine.power.status=0;machine.update();}
     check(mid>.49f && mid<.51f && machine.progress==mid && machine.warmup==0,"pause "+id);
     for(int i=0;i<61;i++){machine.power.status=1;machine.update();}
     check(machine.items.total()==(flare?3:4) && machine.items.get(output)==machine.items.total(),"synthesis "+id);
     site.setAir();
     Log.info("PASS ORE SYNTH @",id);
     mort.techTree.each(n->check(n.content!=converter,"Mortarian ore bypass "+id));
     var tile=world.tile(30,30);
     tile.setBlock(converter,Team.sharded);
     var b=tile.build;
     check(converter.fullIcon.found() && !converter.hasPower && b.acceptItem(b,input) &&
           !b.acceptItem(b,flare?Items.thorium:Items.surgeAlloy),"converter filter "+id);
     b.handleItem(b,input);
     check(b.items.total()==1 && b.items.get(output)==1,"conversion ratio "+id);
     tile.setAir();
   }
   for(String id:new String[]{"star-smelter","stellar-forge"}){
     var crafter=(mindustry.world.blocks.production.GenericCrafter)content.block("starlight-"+id);
     var tile=world.tile(30,30);
     tile.setBlock(crafter,Team.sharded);
     var b=tile.build;
     var inputs=id.equals("star-smelter")?new String[]{"tungsten","starlight-stardust"}:
       new String[]{"starlight-staralloy","starlight-stellar-flare-ore","starlight-fission-product"};
     int[] counts=inputs.length==2?new int[]{2,4}:new int[]{4,4,2};
     for(int k=0;k<inputs.length;k++){
       var item=content.item(inputs[k]);
       check(b.acceptItem(b,item),"production input "+id+" "+item);
       b.items.add(item,counts[k]);
     }
     if(id.equals("star-smelter")){
       check(crafter.outputItem.amount==4 && crafter.craftTime==120,"smelter yield");
       b.liquids.add(content.liquid("starlight-lumina"),12);
       b.items.add(crafter.outputItem.item,17);
       check(!b.shouldConsume(),"smelter needs four free slots");
       b.items.remove(crafter.outputItem.item,17);
     }else b.liquids.add(content.liquid("starlight-lumina"),20);
     for(int tick=0;tick<crafter.craftTime+2;tick++){b.power.status=1;b.update();}
     check(b.items.total()==crafter.outputItem.amount && b.items.get(crafter.outputItem.item)==b.items.total(),"batch "+id);
     tile.setAir();
   }
   Log.info("PASS ORE ROUTES");
 }
 void checkOverload(){
   var drill=(mindustry.world.blocks.production.Drill)content.block("starlight-overload-drill");
   var tractor=(mindustry.world.blocks.production.Drill)content.block("starlight-tractor-drill");
   check(drill.size==1 && drill.tier==tractor.tier && !drill.canOverdrive,"overload specs");
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     boolean[] found={false};
     planet.techTree.each(n->{if(n.content==drill && n.parent.content==tractor)found[0]=true;});
     check(found[0] && drill.shownPlanets.contains(planet),"overload tech "+planet);
   }
   Tile tile=world.tile(40,40);
   var ore=content.block("starlight-ore-pyrite");
   tile.setOverlay(ore);
   tile.setBlock(drill,Team.sharded);
   var rig=(mindustry.world.blocks.production.Drill.DrillBuild)tile.build;
   class Grid extends mindustry.world.blocks.power.PowerGraph{
     float supply;
     Grid(){super(false);}
     public float getPowerProduced(){return supply*Time.delta/60f;}
   }
   Grid grid=new Grid();
   grid.add(rig);
   rig.update();
   for(float power:new float[]{0,100,200,400,2200,4200,2000200,200}){
     grid.supply=power;
     rig.progress=0;
     int mined=0;
     for(int i=0;i<600;i++){
       grid.update();
       rig.update();
       check(Math.abs(grid.getLastScaledPowerOut()*60f-200f)<.001f,"overload power "+grid.getLastScaledPowerOut()*60f);
       mined+=rig.items.total();
       rig.items.clear();
     }
     float rate=(mined+rig.progress())/10f;
     Log.info("OVERLOAD input @ rate @",power,rate);
     check(Math.abs(rate-(power<200?0:.36f*(1+(power-200)/4000)))<.001f,"overload rate "+rate);
   }
   for(int mask=0;mask<16;mask++){
     for(int i=0;i<4;i++){
       Tile t=tile.nearby(i);
       t.setAir();
       t.setOverlay((mask&(1<<i))!=0?ore:content.block("starlight-ore-graphite"));
       t.setBlock(drill,Team.sharded);
     }
     try{check((int)rig.getClass().getMethod("frameMask").invoke(rig)==mask,"overload mask "+mask);}
     catch(ReflectiveOperationException e){throw new AssertionError(e);}
     if(mask!=0)check(Core.atlas.find(drill.name+"-frame-"+mask).found(),"overload art "+mask);
     rig.draw();
   }
   for(int i=0;i<4;i++){tile.nearby(i).setAir();tile.nearby(i).clearOverlay();}
   try{check((int)rig.getClass().getMethod("frameMask").invoke(rig)==0,"overload detached");}
   catch(ReflectiveOperationException e){throw new AssertionError(e);}
   // Bridge two machines with pre-existing inventory and power the west end only.
   Tile left=world.tile(39,40),right=world.tile(41,40);
   tile.setAir();
   left.setOverlay(ore);right.setOverlay(ore);
   left.setBlock(drill,Team.sharded);right.setBlock(drill,Team.sharded);
   var metal=content.item("starlight-pyrite");
   left.build.items.add(metal,12);right.build.items.add(metal,19);
   tile.setBlock(drill,Team.sharded);
   Building a=left.build,b=tile.build,c=right.build;
   check(a.items==b.items && b.items==c.items && a.items.total()==31 && c.shouldConsume(),"cluster inventory");
   check(c.sense(mindustry.logic.LAccess.itemCapacity)==60,"cluster capacity");
   Tile source=world.tile(38,40),belt=world.tile(42,40);
   source.setBlock(Blocks.powerSource,Team.sharded);
   belt.setBlock(Blocks.conveyor,Team.sharded,0);
   check(a.power.graph==source.build.power.graph && a.power.graph==c.power.graph,"cluster power");
   for(var part:new Building[]{a,b,c})part.updateConsumption();
   a.power.graph.update();
   check(c.power.status>.99f && Math.abs(a.power.graph.getLastScaledPowerOut()*60-200)<.01,"cluster demand "+a.power.graph.getLastScaledPowerOut());
   for(var disabled:new Building[]{a,b,c}){
     disabled.enabled=false; disabled.updateConsumption(); a.power.graph.update();
     check(Math.abs(a.power.graph.getLastScaledPowerOut()*60-200)<.01,"cluster payment handoff");
     disabled.enabled=true; disabled.updateConsumption();
   }
   a.items.clear();
   var miner=(mindustry.world.blocks.production.Drill.DrillBuild)a;
   miner.progress=drill.getDrillTime(metal);
   var sourceType=(mindustry.world.blocks.sandbox.PowerSource)Blocks.powerSource;
   float supply=sourceType.powerProduction;
   try{
     sourceType.powerProduction=200f/60;
     a.power.graph.update();
     for(var part:new Building[]{a,b,c}){
       part.updateConsumption();
       check(part.efficiency>.999f,"200 power should run all three drills");
     }
     miner.updateTile();
   }finally{sourceType.powerProduction=supply;}
   Log.info("REMOTE belt @ left @ supply @",belt.build.items.get(metal),a.items.total(),a.power.graph.getLastScaledPowerIn()*60);
   check(belt.build.items.get(metal)==1 && a.items.empty(),"same tick remote conveyor");
   a.items.add(metal,30);
   a.items.add(metal,30);
   a.power.graph.update();
   check(!c.shouldConsume() && a.power.graph.getLastScaledPowerOut()==0,"cluster full");
   a.items.remove(metal,23);
   int saved=0;
   for(var part:new Building[]{a,b,c}){
     var bytes=new java.io.ByteArrayOutputStream();
     part.writeAll(new Writes(new java.io.DataOutputStream(bytes)));
     var copy=drill.newBuilding().create(drill,Team.sharded);
     copy.readAll(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))),part.version());
     saved+=copy.items.total();
   }
   check(saved==37 && a.items.total()==37,"cluster save "+saved);
   tile.setAir();
   check(a.items!=c.items && a.items.total()+c.items.total()==37,"cluster split");
   check(a.power.graph!=c.power.graph,"cluster grid split");
   for(var part:new Building[]{a,c}){
     part.updateConsumption();part.power.graph.update();
     check(Math.abs(part.power.graph.getLastScaledPowerOut()*60-200)<.01,"independent cluster demand");
   }
   tile.setOverlay(content.block("starlight-ore-graphite"));tile.setBlock(drill,Team.sharded);
   check(tile.build.items!=c.items && a.power.graph!=c.power.graph,"mixed ores");
   Log.info("PASS CLUSTER inventory, conveyor, power, capacity, save, split, ore isolation");
   for(Tile t:new Tile[]{source,belt,left,right}){t.setAir();t.clearOverlay();}
   tile.setAir();tile.clearOverlay();
   // Front drill touches the shard. Only the front drill has a physical output.
   var core=world.build(75,52);
   Tile front=world.tile(77,52),back=world.tile(78,52),feed=world.tile(77,53);
   float oldSupply=sourceType.powerProduction;
   boolean burn=state.rules.coreIncinerates;
   int original=core.items.get(metal);
   try{
     state.rules.coreIncinerates=false;
     sourceType.powerProduction=20000200f/60;
     front.setOverlay(ore);back.setOverlay(ore);
     front.setBlock(drill,Team.sharded);
     feed.setBlock(Blocks.powerSource,Team.sharded);
     for(int n:new int[]{1,2,9}){
       if(n==2)back.setBlock(drill,Team.sharded);
       if(n==9)for(int i=2;i<n;i++){
         Tile extra=world.tile(77+i,52);
         extra.setOverlay(ore);extra.setBlock(drill,Team.sharded);
       }
       core.items.set(metal,0);
       for(int i=0;i<n;i++){
         var minerHead=(mindustry.world.blocks.production.Drill.DrillBuild)world.build(77+i,52);
         minerHead.progress=0;
         minerHead.updateConsumption();
       }
       for(int tick=0;tick<10;tick++){
         front.build.power.graph.update();
         for(int i=0;i<n;i++)world.build(77+i,52).update();
       }
       Log.info("FLOW drills @ core @ buffer @",n,core.items.get(metal),front.build.items.total());
       check(core.items.get(metal)==300*n && front.build.items.empty(),"core throughput "+n);
     }
     for(int i=8;i>=2;i--){
       Tile extra=world.tile(77+i,52);
       extra.setAir();extra.clearOverlay();
     }
     front.build.power.graph.update();
     core.items.set(metal,core.getMaximumAccepted(metal)-5);
     back.build.update();
     check(core.items.get(metal)==core.getMaximumAccepted(metal) && back.build.items.get(metal)==25,"partial core intake");
     core.items.set(metal,0);
     front.build.efficiency=0;front.build.updateTile();
     check(core.items.get(metal)==25 && front.build.items.empty(),"flush after core space available");
     front.setAir();
     ((mindustry.world.blocks.production.Drill.DrillBuild)back.build).progress=25*drill.getDrillTime(metal);
     back.build.efficiency=1;back.build.updateTile();
     check(core.items.get(metal)==25 && back.build.items.total()==20,"disconnected core still receiving");
     Log.info("PASS FLOW core throughput, backpressure and disconnect");
   }finally{
     for(Tile t:new Tile[]{front,back,feed}){t.setAir();t.clearOverlay();}
     core.items.set(metal,original);
     state.rules.coreIncinerates=burn;
     sourceType.powerProduction=oldSupply;
   }
   Log.info("PASS OVERLOAD");
 }
 void checkDrillWater(){
   checkOverload();
   Tile tile=world.tile(30,30);
   var ore=content.block("starlight-ore-pyrite");
   var mineral=content.item("starlight-pyrite");
   for(String id:new String[]{"hydraulic","tractor","slag","flare"}){
     var drill=(mindustry.world.blocks.production.Drill)content.block("starlight-"+id+"-drill");
     int low=30-(drill.size-1)/2;
     for(int x=low;x<low+drill.size;x++)for(int y=low;y<low+drill.size;y++)world.tile(x,y).setOverlay(ore);
     tile.setBlock(drill,Team.sharded);
     var rig=(mindustry.world.blocks.production.Drill.DrillBuild)tile.build;
     float base=drill.size*drill.size/drill.getDrillTime(mineral);
     for(int phase=0;phase<3;phase++){
       boolean wet=phase==1;
       int mined=0;
       float start=0;
       for(int i=0;i<840;i++){
         if(rig.power!=null)rig.power.status=1;
         if(wet && rig.liquids!=null)rig.liquids.add(Liquids.water,.1f);
         if(i==240)start=rig.progress();
         rig.update();
         if(i>=240)mined+=rig.items.get(mineral);
         rig.items.clear();
       }
       float rate=(mined+rig.progress()-start)/600f;
       Log.info("WATER @ phase @ rate @/s factor @",id,phase,rate*60,rate/base);
       float boost=id.equals("hydraulic")?4f:2.56f;
       check(Math.abs(rate/base-(wet?boost:1f))<.002f,"water speed "+id+" phase "+phase);
       check(rig.liquids!=null && rig.liquids.get(Liquids.water)<.001f,"water usage "+id);
     }
     tile.setAir();
     for(int x=low;x<low+drill.size;x++)for(int y=low;y<low+drill.size;y++)world.tile(x,y).clearOverlay();
   }
   state.map=new mindustry.maps.Map(arc.struct.StringMap.of("name","ClusterCheck"));
   var overload=content.block("starlight-overload-drill");
   for(int x=40;x<43;x++)for(int y=40;y<43;y++){
     Tile t=world.tile(x,y);t.setOverlay(ore);t.setBlock(overload,Team.sharded);
   }
   world.tile(39,40).setBlock(Blocks.powerSource,Team.sharded);
   world.tile(43,42).setBlock(Blocks.conveyor,Team.sharded,0);
   world.build(40,40).items.add(mineral,151);
   var file=new arc.files.Fi("cluster.msav");
   mindustry.io.SaveIO.save(file);
   logic.reset();
   mindustry.io.SaveIO.load(file);
   var far=world.build(42,42);
   check(far.items.total()==151 && far.items==world.build(40,40).items,"cluster reload "+far.items.total());
   check(far.power.graph==world.build(39,40).power.graph,"cluster reload grid");
   for(int x=40;x<43;x++)for(int y=40;y<43;y++)world.build(x,y).updateConsumption();
   far.power.graph.update();
   check(Math.abs(far.power.graph.getLastScaledPowerOut()*60-200)<.01,"3x3 demand");
   Log.info("PASS CLUSTER 9 drills @ power/s",far.power.graph.getLastScaledPowerOut()*60);
   far.efficiency=0;far.updateTile();
   check(world.build(43,42).items.get(mineral)>0 && far.items.total()+world.build(43,42).items.total()==151,"automatic conveyor");
   Log.info("PASS CLUSTER 3x3 map reload, grid and automatic conveyor");
   Log.info("PASS DRILL WATER");
 }
 void checkPyrite(){
   var pyrite=content.item("starlight-pyrite");
   var ore=content.block("starlight-ore-pyrite");
   var factory=content.block("starlight-pyrite-converter");
   var drill=(mindustry.world.blocks.production.Drill)content.block("starlight-hydraulic-drill");
   check(pyrite.fullIcon.found() && factory.fullIcon.found() && drill.rotatorRegion.found() && drill.topRegion.found(),"pyrite sprites");
   for(var region:ore.variantRegions)check(region.found(),"ore sprite");
   var local=arc.struct.Seq.with(Items.graphite, Items.tungsten, Items.silicon);
   for(var item:content.items())if(item.name.startsWith("starlight-"))local.add(item);
   for(var block:content.blocks())if(block.name.startsWith("starlight-")){
     for(var req:block.requirements)check(local.contains(req.item),"unavailable build material "+block);
     for(var node:block.techNodes)for(var req:node.requirements)check(local.contains(req.item),"unavailable research material "+block);
     for(var consumer:block.consumers)if(consumer instanceof mindustry.world.consumers.ConsumeItems inputs)for(var req:inputs.items)check(local.contains(req.item),"unavailable input "+block);
   }
   Tile tile=world.tile(30,30);
   tile.setBlock(factory,Team.sharded);
   var plant=tile.build;
   check(!factory.hasPower && factory.alwaysUnlocked && plant.acceptItem(plant,Items.copper) && !plant.acceptItem(plant,Items.lead),"converter input");
   check(!plant.acceptItem(plant,Items.graphite) && plant.acceptStack(Items.graphite,1,null)==0,"reject graphite");
   plant.handleItem(plant,Items.copper);
   check(plant.items.get(pyrite)==1 && plant.items.total()==1,"instant single");
   int amount=plant.acceptStack(Items.copper,50,null);
   plant.handleStack(Items.copper,amount,null);
   check(amount==19 && plant.items.get(pyrite)==20 && !plant.acceptItem(plant,Items.copper),"instant bulk and full");
   var dest=world.tile(31,30);
   dest.setBlock(Blocks.router,Team.sharded);
   plant.updateTile();
   check(dest.build.items.get(pyrite)==1 && plant.items.get(pyrite)==19,"converter output");
   dest.setAir();
   tile.setAir();
   var converter=content.block("starlight-tungsten-converter");
   tile.setBlock(converter,Team.sharded);
   var machine=tile.build;
   check(converter.fullIcon.found() && !converter.hasPower && converter.alwaysUnlocked,"tungsten converter");
   check(!machine.acceptItem(machine,Items.copper) && machine.acceptStack(Items.titanium,30,null)==20,"titanium only");
   check(machine.acceptItem(machine,Items.titanium) && machine.acceptStack(content.item("starlight-stardust"),1,null)==0,"reject lumen crystal");
   machine.handleStack(Items.titanium,20,null);
   check(machine.items.get(Items.tungsten)==20 && !machine.acceptItem(machine,Items.titanium),"instant tungsten");
   dest.setBlock(Blocks.router,Team.sharded);
   machine.updateTile();
   check(dest.build.items.get(Items.tungsten)==1,"tungsten output");
   dest.setAir();
   tile.setAir();
   var tractor=(mindustry.world.blocks.production.Drill)content.block("starlight-tractor-drill");
   check(tractor.rotatorRegion.found() && tractor.topRegion.found() && tractor.itemRegion.found(),"tractor layers");
   check(tractor.size==2 && tractor.consPower.usage*60==30 && tractor.requirements.length==3,"tractor specs");
   for(var req:tractor.requirements)check(req.amount==(req.item==Items.silicon?15:req.item==pyrite || req.item==content.item("starlight-stardust")?30:-1),"tractor cost");
   for(int x=30;x<=31;x++)for(int y=30;y<=31;y++)world.tile(x,y).setOverlay(content.block("starlight-ore-mortarian-tungsten"));
   check(!drill.canMine(tile) && tractor.canMine(tile),"tungsten hardness");
   tile.setBlock(tractor,Team.sharded);
   for(int i=0;i<350;i++){tile.build.power.status=0;tile.build.update();}
   check(tile.build.items.total()==0,"unpowered tractor");
   for(int i=0;i<350;i++){tile.build.power.status=1;tile.build.update();}
   check(tile.build.items.get(Items.tungsten)>0,"powered tractor");
   tile.setAir();
   Log.info("PASS TUNGSTEN");
   for(int x=30;x<=31;x++)for(int y=30;y<=31;y++)world.tile(x,y).setOverlay(content.block("starlight-ore-nova-slag"));
   check(!drill.canMine(tile) && tractor.canMine(tile),"slag hardness");
   tile.setBlock(tractor,Team.sharded);
   for(int i=0;i<350;i++){tile.build.power.status=1;tile.build.update();}
   check(tile.build.items.get(content.item("starlight-nova-slag"))>0,"tractor slag output");
   tile.setAir();
   var flareDrill=(mindustry.world.blocks.production.Drill)content.block("starlight-flare-drill");
   var slagDrill=(mindustry.world.blocks.production.Drill)content.block("starlight-slag-drill");
   check(slagDrill.region.found() && slagDrill.rotatorRegion.found() && slagDrill.topRegion.found() && slagDrill.itemRegion.found(),"slag drill layers");
   check(slagDrill.size==3 && slagDrill.consPower.usage*60==30 && slagDrill.requirements.length==4,"slag drill specs");
   var cost=new mindustry.world.modules.ItemModule();
   for(var req:slagDrill.requirements)cost.add(req.item,req.amount);
   check(cost.get(content.item("starlight-nova-slag"))==15 && cost.get(content.item("starlight-solid-water"))==30 &&
         cost.get(Items.graphite)==30 && cost.get(Items.tungsten)==45,"slag drill cost");
   var mortarian=content.planet("starlight-mortarian");
   boolean[] inTree={false};
   mortarian.techTree.each(n->{if(n.content==slagDrill && n.parent.content==tractor)inTree[0]=true;});
   check(slagDrill.shownPlanets.contains(mortarian) && inTree[0],"slag drill research");
   for(int x=29;x<=31;x++)for(int y=29;y<=31;y++)world.tile(x,y).setOverlay(content.block("starlight-ore-stellar-flare-ore"));
   for(var b:content.blocks())if(b instanceof mindustry.world.blocks.production.Drill d)
       check(d.canMine(tile)==(d==slagDrill || d==flareDrill),"flare mining gate "+b);
   tile.setBlock(slagDrill,Team.sharded);
   for(int i=0;i<300;i++){tile.build.power.status=0;tile.build.update();}
   check(tile.build.items.total()==0,"unpowered slag drill");
   for(int i=0;i<300;i++){tile.build.power.status=1;tile.build.update();}
   check(tile.build.items.get(content.item("starlight-stellar-flare-ore"))>0,"powered flare output");
   check(flareDrill.size==4 && flareDrill.region.width==128 && flareDrill.tier==slagDrill.tier && flareDrill.health==slagDrill.health &&
         flareDrill.itemCapacity==slagDrill.itemCapacity && flareDrill.consPower.usage*60==120,"flare drill specs");
   for(var mineral:content.items())if(mineral.hardness<=slagDrill.tier)
     check(Math.abs(flareDrill.getDrillTime(mineral)*27f/16f-slagDrill.getDrillTime(mineral))<.001f,"drill speed "+mineral);
   var oreItem=content.item("starlight-stellar-flare-ore");
   var ingot=content.item("starlight-flare-alloy");
   var synth=content.block("starlight-flare-alloy-synthesizer");
   check(ingot.fullIcon.found() && synth.region.found() && Core.atlas.find(synth.name+"-die").found() && Core.atlas.find(synth.name+"-ingot").found() &&
       flareDrill.rotatorRegion.found() && flareDrill.topRegion.found() && flareDrill.itemRegion.found(),"flare art");
   check(synth.size==4 && Math.abs(synth.consPower.usage*60-400)<.001f,"synth specs");
   cost.clear();cost.add(java.util.Arrays.asList(synth.requirements));
   check(cost.total()==630 && cost.get(Items.tungsten)==150 && cost.get(oreItem)==100 && cost.get(Items.silicon)==200 &&
       cost.get(content.item("starlight-staralloy"))==80 && cost.get(content.item("starlight-solid-water"))==100,"synth cost");
   cost.clear();cost.add(java.util.Arrays.asList(flareDrill.requirements));
   check(cost.total()==110 && cost.get(Items.tungsten)==40 && cost.get(oreItem)==30 && cost.get(Items.graphite)==30 &&
       cost.get(ingot)==10,"drill cost");
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,mortarian}){
     boolean[] linked={false};
     planet.techTree.each(n->{if(n.content==flareDrill && n.parent.content==ingot && n.parent.parent.content==synth &&
       n.parent.parent.parent.content==oreItem)linked[0]=true;});
     check(linked[0] && synth.shownPlanets.contains(planet) && flareDrill.shownPlanets.contains(planet),"flare research "+planet);
   }
   float baseline=0;
   for(var testDrill:new mindustry.world.blocks.production.Drill[]{slagDrill,flareDrill}){
     tile.setAir();
     for(int x=29;x<29+testDrill.size;x++)for(int y=29;y<29+testDrill.size;y++)world.tile(x,y).setOverlay(content.block("starlight-ore-stellar-flare-ore"));
     tile.setBlock(testDrill,Team.sharded);
     var rig=(mindustry.world.blocks.production.Drill.DrillBuild)tile.build;
     for(int i=0;i<150;i++){rig.power.status=0;rig.update();}
     check(rig.items.total()==0,"unpowered "+testDrill);
     rig.warmup=1;
     int mined=0;
     for(int i=0;i<1101;i++){rig.power.status=1;rig.update();mined+=rig.items.get(oreItem);rig.items.clear();}
     float yieldWithProgress=mined+rig.progress();
     Log.info("FLARE RATE @ mined @ progress @",testDrill,mined,rig.progress());
     if(testDrill==slagDrill)baseline=yieldWithProgress;
     else check(baseline>0 && Math.abs(yieldWithProgress/baseline-3f)<.0001f,"measured drill multiplier "+yieldWithProgress/baseline);
   }
   tile.setAir();tile.setBlock(synth,Team.sharded);
   var press=tile.build;
   var fluid=content.liquid("starlight-lumina");
   press.items.add(oreItem,4);press.items.add(Items.tungsten,4);press.items.add(content.item("starlight-stardust"),6);
   press.liquids.add(fluid,5);
   for(int i=0;i<130;i++){press.power.status=1;press.update();}
   check(press.items.total()==14 && press.liquids.get(fluid)==5,"short fluid");
   press.liquids.add(fluid,7);
   for(int i=0;i<130;i++){press.power.status=0;press.update();}
   check(press.items.total()==14 && press.liquids.get(fluid)==12,"unpowered press");
   for(int i=1;i<=240;i++){
     press.power.status=1;press.update();
     check(press.items.get(ingot)==i/120*2 && press.liquids.get(fluid)==12-i/120*6,"casting cycle "+i);
   }
   check(press.items.total()==4,"ingot yield");
   Log.info("PASS FLARE ALLOY 2 batches, 3x extraction");
   tile.setAir();
   for(int x=29;x<=32;x++)for(int y=29;y<=32;y++)world.tile(x,y).clearOverlay();
   Log.info("PASS FLARE ORES");
   checkMine(ore,pyrite,drill);
   checkMine(content.block("starlight-ore-graphite"),Items.graphite,drill);
   checkMine(content.block("starlight-ore-solid-water"),content.item("starlight-solid-water"),drill);
   Log.info("PASS PYRITE AND GRAPHITE AND SOLID WATER");
 }
 void checkMine(Block ore,mindustry.type.Item mineral,mindustry.world.blocks.production.Drill drill){
   Tile tile=world.tile(30,30);
   for(var region:ore.variantRegions)check(region.found(),"ore sprite "+ore);
   for(int x=30;x<=31;x++)for(int y=30;y<=31;y++)world.tile(x,y).setOverlay(ore);
   boolean solid=mineral==content.item("starlight-solid-water");
   for(var type:new mindustry.type.UnitType[]{UnitTypes.alpha,UnitTypes.beta,UnitTypes.gamma,UnitTypes.evoke,UnitTypes.incite,UnitTypes.emanate}){
     if(!solid && type.mineTier==3)continue;
     var miner=type.create(Team.sharded);
     miner.set(tile);
     if(solid)check(!miner.canMine(mineral) && !miner.validMine(tile),"core exclusion "+type);
     else check(miner.canMine(mineral) && miner.validMine(tile) && miner.getMineResult(tile)==mineral,"core mining "+type);
   }
   check(!drill.hasPower && drill.canMine(tile),"drill tier");
   tile.setBlock(drill,Team.sharded);
   var rig=(mindustry.world.blocks.production.Drill.DrillBuild)tile.build;
   for(int i=0;i<350;i++)rig.update();
   check(rig.items.get(mineral)>0,"dry drill "+mineral);
   float dry=rig.lastDrillSpeed;
   rig.items.clear();
   rig.liquids.add(Liquids.water,20f);
   for(int i=0;i<60;i++)rig.update();
   check(Math.abs(rig.liquids.get(Liquids.water)-14)<.01f,"water consumption "+rig.liquids.get(Liquids.water));
   for(int i=0;i<300;i++){rig.liquids.add(Liquids.water,.1f);rig.update();rig.items.clear();}
   Log.info("DRILL @ dry @ wet @",mineral,dry,rig.lastDrillSpeed);
   check(dry>0 && Math.abs(rig.lastDrillSpeed/dry-4)<.01f,"water boost "+mineral);
   rig.liquids.clear();
   for(int i=0;i<350;i++)rig.update();
   check(Math.abs(rig.lastDrillSpeed/dry-1)<.01f && rig.items.get(mineral)>0,"dry recovery "+mineral);
   tile.setAir();
   for(int x=30;x<=31;x++)for(int y=30;y<=31;y++)world.tile(x,y).clearOverlay();
 }
 void checkCompactSupport(){
   for(var block:content.blocks()){
     if(block.name.startsWith("starlight-") && block.hasLiquids && !block.outputsLiquid)
       check(content.liquids().contains(liquid->block.consumesLiquid(liquid)),"unused liquid slot "+block);
   }
   var site=world.tile(30,30);
   for(String id:new String[]{"overload-drill","compact-mender","compact-shield"}){
     var block=content.block("starlight-"+id);
     block.checkStats();
     site.setBlock(block,Team.sharded);
     check(!block.hasLiquids && site.build.liquids==null,"liquid slot "+id);
     for(var l:content.liquids())check(!site.build.acceptLiquid(site.build,l),"liquid input "+id);
     site.setAir();
     if(id.startsWith("compact")){
       check(block.size==1 && block.region.width==32 && block.techNodes.size==2,"support art or research "+id);
       for(var stack:block.requirements)check(java.util.Set.of("starlight-pyrite","silicon","graphite","starlight-solid-water","starlight-stardust").contains(stack.item.name),"material "+stack.item);
     }
   }
   site.setBlock(content.block("starlight-compact-mender"),Team.sharded);
   var m=(mindustry.world.blocks.defense.MendProjector.MendBuild)site.build;
   var targets=new Tile[]{world.tile(27,26),world.tile(31,31),world.tile(35,30),world.tile(28,32),world.tile(34,34),world.tile(35,31),world.tile(24,30)};
   for(int i=0;i<targets.length;i++){
     targets[i].setBlock(i==1?Blocks.thoriumWallLarge:Blocks.thoriumWall,i==3?Team.crux:Team.sharded);
     targets[i].build.health=100;
   }
   m.charge=0;
   m.power.status=0;
   for(int n=0;n<180;n++){m.updateConsumption();m.updateTile();}
   check(m.charge==0 && targets[0].build.health==100,"unpowered repair");
   m.power.status=1;
   for(int n=0;n<180;n++){m.updateConsumption();m.updateTile();}
   for(int i=0;i<targets.length;i++){
     var b=targets[i].build;
     check(Math.abs(b.health-100-(i<3?.06f*b.maxHealth:0))<.01f,"circular repair "+i+" "+b.health);
     targets[i].setAir();
   }
   site.setAir();
   site.setBlock(content.block("starlight-compact-shield"),Team.sharded);
   var shield=(mindustry.world.blocks.defense.ForceProjector.ForceBuild)site.build;
   shield.power.status=1;
   for(int n=0;n<400;n++){shield.updateConsumption();shield.updateTile();}
   check(!shield.broken && Math.abs(shield.realRadius()-48)<.1f,"small shield radius "+shield.realRadius());
   var pellet=new mindustry.entities.bullet.BasicBulletType(1,20);
   var enemy=pellet.create(null,Team.crux,shield.x+39,shield.y,180);
   var outside=pellet.create(null,Team.crux,shield.x+50,shield.y,180);
   var ally=pellet.create(null,Team.sharded,shield.x,shield.y,0);
   Groups.bullet.updatePhysics();
   shield.deflectBullets();
   check(!enemy.isAdded() && outside.isAdded() && ally.isAdded() && shield.buildup>0,"small shield interception");
   outside.remove();
   ally.remove();
   shield.buildup=605;
   shield.updateTile();
   check(shield.broken,"small shield break");
   for(int n=0;n<1250;n++)shield.updateTile();
   check(!shield.broken,"small shield recovery");
   site.setAir();
   Log.info("PASS COMPACT SUPPORT");
 }
 void checkRegeneration(){
   var site=world.tile(30,30);
   checkCompactSupport();
   var array=content.block("starlight-flare-battery");
   check(array.size==6 && array.consPower.buffered && array.consPower.capacity==1000000f,"storage array");
   for(var p:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     int[] links={0};
     p.techTree.each(n->{if(n.content==array && n.parent.content==content.item("starlight-flare-alloy"))links[0]++;});
     check(links[0]==1 && array.shownPlanets.contains(p),"array research "+p);
   }
   var projector=(mindustry.world.blocks.defense.MendProjector)content.block("starlight-star-mender");
   site.setBlock(projector,Team.sharded);
   var node=(mindustry.world.blocks.defense.MendProjector.MendBuild)site.build;
   var lumina=content.liquid("starlight-lumina");
   check(node.acceptLiquid(node,lumina) && node.acceptLiquid(node,Liquids.cryofluid) &&
       !node.acceptLiquid(node,Liquids.water) && projector.topRegion.found(),"regen inputs");
   Tile[] targets={world.tile(40,30),world.tile(46,30),world.tile(49,30)};
   for(var t:targets)t.setBlock(Blocks.thoriumWallLarge,Team.sharded);
   node.heat=1;node.charge=0;node.power.status=1;
   for(var liquid:new mindustry.type.Liquid[]{null,lumina,Liquids.cryofluid,null}){
     node.liquids.clear();
     if(liquid!=null)node.handleLiquid(node,liquid,24f);
     for(var t:targets){t.build.health=100;indexer.notifyHealthChanged(t.build);}
     for(int tick=1;tick<=240;tick++){
       node.updateConsumption();node.updateTile();
       check(node.range()==(liquid==null?100f:128f),"regen range "+liquid+" at "+tick+" = "+node.range());
       if(tick<240)for(var t:targets)check(t.build.health==100,"early repair "+tick);
     }
     for(int i=0;i<targets.length;i++){
       var b=targets[i].build;
       float amount=(i==0 || i==1 && liquid!=null)?b.maxHealth*.14f:0;
       check(Math.abs(b.health-100-amount)<.01f,"regen "+liquid+" target "+i+" hp "+b.health);
     }
     if(liquid!=null)check(node.liquids.get(liquid)<.001f,"regen flow");
     Log.info("PASS REGEN @ radius @ pulse 240 ticks",liquid,node.range());
   }
   for(var t:targets)t.setAir();
   site.setAir();
 }
 void checkGeminiAmmo(){
   var tile=world.tile(30,30);
   var block=content.block("starlight-gemini");
   check(((mindustry.world.blocks.defense.turrets.BaseTurret)block).range==75*tilesize,"Gemini target range");
   block.checkStats();
   tile.setBlock(block,Team.sharded);
   var gun=tile.build;
   var alloy=content.item("starlight-staralloy");
   var flare=content.item("starlight-flare-alloy");
   var crystal=content.item("starlight-stardust");
   var slag=content.item("starlight-nova-slag");
   var victim=UnitTypes.dagger.spawn(Team.crux,gun.x+120,gun.y);
   victim.maxHealth=victim.health=30000;victim.armor=0;
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(var item:new mindustry.type.Item[]{alloy,flare,crystal,slag}){
     check(gun.acceptItem(gun,item),"Gemini rejected "+item);
     gun.handleItem(gun,item);
   }
   check(gun.getMaximumAccepted(alloy)==59 && gun.getMaximumAccepted(slag)==59 && !gun.acceptItem(gun,Items.copper),"Gemini capacity");
   for(int i=0;i<2;i++){
     Reflect.set(gun,"laserTime",160f);
     Reflect.set(gun,"seekerTime",6f);
     for(int t=0;t<30;t++){
       gun.updateConsumption();gun.updateTile();
       if(Groups.bullet.contains(b->b.owner==gun))break;
     }
     var shots=Groups.bullet.copy().select(b->b.owner==gun);
     check(shots.size==2 && gun.items.total()==2-2*i,"Gemini volley "+shots.size+" ammo "+gun.items.total());
     var beam=shots.find(b->b.type instanceof mindustry.entities.bullet.LaserBulletType);
     var pod=shots.find(b->b!=beam);
     check(beam.damage==(i==0?2760:1920) && pod.damage==(i==0?70:30),"Gemini damage");
     check(((mindustry.entities.bullet.LaserBulletType)beam.type).length==75*tilesize && pod.type.speed*pod.type.lifetime==30*tilesize,"Gemini ammunition range");
     victim.y+=48;
     float before=pod.rotation();
     pod.type.updateHoming(pod);
     check(arc.math.Angles.within(pod.rotation(),before,.01f)==(i==0),"Gemini guidance "+i);
     Log.info("PASS GEMINI beam @ pod @ turn @",beam.damage,pod.damage,pod.rotation()-before);
     victim.y-=48;
     for(var b:shots)b.remove();
   }
   victim.remove();tile.setAir();
 }
 void checkKuiperAmmo(){
   var site=world.tile(30,30);
   var block=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block("starlight-star-turret");
   var ore=content.item("starlight-stellar-flare-ore");
   site.setBlock(block,Team.sharded);
   var gun=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)site.build;
   check(gun.acceptItem(gun,ore) && !gun.acceptItem(gun,content.item("starlight-starcore")) &&
     gun.acceptItem(gun,content.item("starlight-stardust")) && gun.acceptItem(gun,content.item("starlight-staralloy")),"Kuiper ammo");
   var round=block.ammoTypes.get(ore);
   check(round.damage==120 && round.reloadMultiplier==1 && round.ammoMultiplier==1 && block.reload==7.5f &&
     round.fragBullets==8 && round.splashDamage==85,"Kuiper flare round");
   gun.handleStack(ore,20,null);
   gun.rotation=0;
   for(int tick=0;tick<120;tick++){
     gun.control(mindustry.logic.LAccess.shoot,(gun.x+96)/8,gun.y/8,1,0);
     gun.updateConsumption();gun.updateTile();
   }
   Log.info("KUIPER shots @ in 120 ticks ammo @",gun.totalShots,gun.totalAmmo);
   check(gun.totalShots==16 && gun.totalAmmo==4,"Kuiper rate "+gun.totalShots);
   for(var b:Groups.bullet.copy())if(b.owner==gun){b.hit=true;b.remove();}
   site.setAir();
 }
 void checkStarterGuns(){
   for(boolean scatter:new boolean[]{false,true}){
     var block=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block(scatter?"starlight-duststorm":"starlight-glint");
     var parent=content.block(scatter?"starlight-dust-harvester":"starlight-stardust-collector");
     check(block.techNodes.contains(n->n.planet==Planets.serpulo && n.parent.content==parent),"starter tech "+block);
     check(block.size==2 && block.region.found() && block.targetAir && block.targetGround,"starter art/targets "+block);
     check(block.requirements.length==4,"starter cost");
     for(String req:(scatter?"starlight-pyrite/90 starlight-solid-water/50 graphite/20 starlight-cosmic-dust/40":"starlight-pyrite/45 graphite/30 silicon/15 starlight-stardust/20").split(" ")){
       var parts=req.split("/");
       check(java.util.Arrays.stream(block.requirements).anyMatch(r->r.item.name.equals(parts[0]) && r.amount==Integer.parseInt(parts[1])),"cost "+req);
     }
     var ammo=content.item(scatter?"starlight-cosmic-dust":"starlight-stardust");
     Tile tile=world.tile(30,30);
     tile.setBlock(block,Team.sharded);
     var gun=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)tile.build;
     check(gun.acceptItem(gun,ammo) && !gun.acceptItem(gun,Items.copper),"starter ammo "+block);
     gun.handleStack(ammo,scatter?2:1,null);
     gun.rotation=0;
     for(int volley=0;volley<2;volley++){
       for(int t=1;t<=(scatter?48:15);t++){
         gun.control(mindustry.logic.LAccess.shoot,(gun.x+96)/8,gun.y/8,1,0);
         gun.updateConsumption();gun.updateTile();
         if(t<block.reload)check(!Groups.bullet.contains(bl->bl.owner==gun),"early shot "+block);
       }
       var shots=Groups.bullet.copy().select(bl->bl.owner==gun);
       check(shots.size==1 && gun.totalAmmo==1-volley,"starter count "+block+" "+shots.size+" ammo "+gun.totalAmmo);
       float lo=360,hi=-360;
       for(var shot:shots){
         float angle=arc.math.Mathf.mod(shot.rotation()+180,360)-180;
         lo=Math.min(lo,angle);hi=Math.max(hi,angle);
         check(shot.damage==(scatter?1:25) && shot.type.speed*shot.lifetime+block.shootY>=block.range,"shot damage/range");
         if(scatter){
           check(gun.range()==168 && shot.type.status.speedMultiplier==.8f,"dust wave stats");
           Unit[] targets={
             UnitTypes.dagger.spawn(Team.crux,gun.x+60,gun.y),
             UnitTypes.flare.spawn(Team.crux,gun.x+120,gun.y+35),
             UnitTypes.flare.spawn(Team.crux,gun.x+168,gun.y),
             UnitTypes.flare.spawn(Team.crux,gun.x+169,gun.y),
             UnitTypes.flare.spawn(Team.crux,gun.x+110,gun.y-40),
             UnitTypes.dagger.spawn(Team.sharded,gun.x+80,gun.y)
           };
           for(var u:targets){u.health=u.maxHealth=100;u.armor=3;}
           state.teams.updateTeamStats(); Groups.unit.updatePhysics();
           float[] before=new float[targets.length];
           for(int i=0;i<targets.length;i++)before[i]=targets[i].dst(gun);
           for(int t=0;t<50 && shot.isAdded();t++)shot.update();
           for(int i=0;i<targets.length;i++){
             var u=targets[i];
             float delta=u.dst(gun)-before[i];
             Log.info("DUST @ hp @ displacement @ slow @ range @",i,u.health,delta,u.getDuration(shot.type.status),shot.dst(gun));
             check(u.health==(i<3?99:100) && Math.abs(delta-(i<3?24:0))<.01f &&
               u.getDuration(shot.type.status)==(i<3?180:0),"dust target "+i);
             u.remove();
           }
         }
         shot.remove();
       }
       check(Math.abs(hi-lo)<0.1f,"starter spread "+(hi-lo));
       Log.info("STARTER @ volley @ pellets @ spread @ ammo @",block,volley,shots.size,hi-lo,gun.totalAmmo);
     }
     tile.setAir();
   }
 }
 void checkCooling() throws Exception{
   var lumina=content.liquid("starlight-lumina");
   var tile=world.tile(90,100);
   for(var block:orderedGuns()){
     var gun=(mindustry.world.blocks.defense.turrets.BaseTurret)block;
     check(gun.coolant!=null && gun.coolant.optional && gun.coolant.booster && !gun.coolant.update,"coolant consumer "+gun);
     mindustry.world.consumers.ConsumeLiquid fuel=gun.findConsumer(c->c instanceof mindustry.world.consumers.ConsumeLiquid && !c.optional);
     float base=0;
     for(var liquid:new mindustry.type.Liquid[]{null,Liquids.water,Liquids.cryofluid,lumina}){
       tile.setBlock(gun,Team.sharded);
       var m=tile.build;
       if(m.power!=null)m.power.status=1;
       if(gun instanceof mindustry.world.blocks.defense.turrets.ItemTurret it){
         var ammo=it.ammoTypes.keys().next();
         m.handleStack(ammo,it.ammoPerShot,null);
       }else if(gun.name.equals("starlight-gemini")){
         m.handleItem(m,content.item("starlight-staralloy"));
       }else for(var c:gun.consumers)if(c instanceof mindustry.world.consumers.ConsumeItems ci)
         for(var r:ci.items)m.handleStack(r.item,r.amount,null);
       check(!m.acceptLiquid(m,Liquids.oil),"oil accepted "+gun);
       if(liquid!=null){
         check(m.acceptLiquid(m,liquid),"coolant rejected "+gun+" "+liquid);
         m.handleLiquid(m,liquid,2);
       }
       if(fuel!=null){
         float amount=fuel.amount*(fuel.update?((mindustry.world.blocks.defense.turrets.Turret)gun).reload:1);
         m.handleLiquid(m,fuel.liquid,amount);
       }
       float before=m.liquids.get(lumina);
       m.updateConsumption();m.updateTile();
       float progress=m instanceof mindustry.world.blocks.defense.turrets.Turret.TurretBuild tb?
         tb.reloadCounter:m.getClass().getField("laserTime").getFloat(m);
       if(liquid==null){
         base=progress;
         check(base>0,"no base reload "+gun);
       }else{
         float ratio=progress/base;
         check(Math.abs(ratio-(1f+.5f*liquid.heatCapacity))<.001f,"boost "+gun+" "+liquid+" "+ratio);
         if(liquid!=lumina)check(Math.abs(m.liquids.get(liquid)-1.9f)<.001f,"coolant use "+gun);
       }
       float used=(fuel!=null && fuel.update?fuel.amount:0)+(liquid==lumina?.1f:0);
       check(Math.abs(before-m.liquids.get(lumina)-used)<.001f,"fuel debit "+gun+" "+liquid);
       tile.setAir();
     }
     Log.info("PASS COOLANT @",gun);
   }
 }
 void checkSolarCharge(){
   var turret=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block("starlight-eternal-turret");
   check(java.util.Arrays.stream(turret.requirements).anyMatch(r->r.item==content.item("starlight-stellar-remnant") && r.amount==20),"Yaori build cost");
   var fuel=content.liquid("starlight-lumina");
   var core=content.item("starlight-starcore");
   check(turret.range==800 && turret.ammoTypes.get(core).range==800 && turret.canOverdrive,"solar range/overdrive");
   turret.checkStats();
   for(int boost:new int[]{1,2}){
     Tile tile=world.tile(30,30);
     tile.setBlock(turret,Team.sharded);
     var gun=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)tile.build;
     check(gun.acceptLiquid(gun,fuel) && gun.acceptLiquid(gun,Liquids.water) && !gun.acceptLiquid(gun,Liquids.oil),"solar liquid filter");
     int load=boost==1?10:100;
     gun.handleStack(core,9,null);
     gun.handleLiquid(gun,fuel,1000);
     gun.updateConsumption();gun.updateTile();
     check(!gun.hasAmmo() && gun.reloadCounter==0 && gun.totalAmmo==9,"insufficient cores");
     gun.liquids.clear();
     gun.handleStack(core,load-9,null);
     gun.handleLiquid(gun,fuel,999);
     gun.updateConsumption();gun.updateTile();
     check(!gun.hasAmmo() && gun.reloadCounter==0 && gun.totalAmmo==load,"incomplete fuel "+gun.reloadCounter);
     gun.handleLiquid(gun,fuel,1);
     if(boost>1)gun.applyBoost(boost,4000);
     for(int i=0;i<3600/boost;i++){
       check(gun.reloadCounter<3600,"early charge");
       gun.updateConsumption();gun.updateTile();
     }
     check(gun.reloadCounter==3600 && gun.liquids.get(fuel)==1000,"charge "+boost+" "+gun.reloadCounter+" "+gun.liquids.get(fuel));
     for(int i=0;i<60;i++){gun.updateConsumption();gun.updateTile();}
     check(gun.liquids.get(fuel)==1000,"idle drain");
     gun.rotation=0;
     gun.control(mindustry.logic.LAccess.shoot,(gun.x+160)/8,gun.y/8,1,0);
     gun.updateConsumption();gun.updateTile();
     var shot=Groups.bullet.find(bl->bl.owner==gun);
     check(shot!=null && gun.liquids.get(fuel)==0 && gun.totalAmmo==load-10,"solar discharge "+gun.totalAmmo+" "+gun.liquids.get(fuel));
     shot.remove();
     tile.setAir();
     Log.info("PASS SOLAR boost @",boost);
   }
 }
 void checkOldPlan(int oldIndex,int expected) throws Exception{
   b.currentPlan=oldIndex;b.progress=50;
   var data=new java.io.ByteArrayOutputStream();
   b.write(new Writes(new java.io.DataOutputStream(data)));
   b.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(data.toByteArray()))),(byte)3);
   check(b.currentPlan==expected && b.progress==(expected<0?0:50),"legacy assembly "+oldIndex);
 }
 UnitFactoryBuild b;
 Unit sampleTank, referenceTank;
 Unit[] show=new Unit[15];
 void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 void tick(int n){for(int i=0;i<n;i++){b.updateConsumption();b.updateTile();}}
 Building patch;
 // Render a half-speed T5 shot against a fixed impact point without advancing the world.
 final Bullet previewShell = Bullet.create();
 void drawImpact(Unit u){
   Draw.proj(0,0,280,157.5f);
   u.set(43,79);
   u.rotation=0;
   var mount=u.mounts[0];
   var gun=mount.weapon;
   var type=gun.bullet;
   float tick=(frame-3)*.5f;
   float age=tick-gun.shoot.firstShotDelay;
   mount.rotation=0;
   mount.charging=age<0;
   mount.charge=mount.charging?tick/gun.shoot.firstShotDelay:0;
   mount.recoil=age<0?0:arc.math.Mathf.clamp(1-age/gun.recoilTime);
   u.type.draw(u);
   if(age<0)return;
   float x=u.x+gun.y+gun.shootY, y=u.y;
   var flash=type.shootEffect;
   if(age<flash.lifetime)flash.render(1,type.hitColor,age,flash.lifetime,0,x,y,null);
   float flight=140f/type.speed;
   float hit=age-flight;
   if(hit<0){
     var b=previewShell;
     b.type=type;
     b.time=age;
     b.lifetime=type.lifetime;
     b.vel.set(type.speed,0);
     b.rotation(0);
     b.set(x+age*type.speed,y);
     b.trail=new mindustry.graphics.Trail(type.trailLength);
     for(float t=age-(int)age;t<=age;t++)b.trail.update(x+t*type.speed,y);
     Draw.z(type.layer);
     type.draw(b);
   }else if(hit<type.hitEffect.lifetime){
     var impact=type.hitEffect;
     impact.render(2,type.hitColor,hit,impact.lifetime,0,x+flight*type.speed,y,null);
   }
 }
 mindustry.entities.bullet.BulletType[] helix=new mindustry.entities.bullet.BulletType[2];
 Bullet[] volley=new Bullet[2];
 void checkNetDamage(Building wall,Block mat,Team team){
   var near=wall.tile.nearby(-1,0);
   var diagonal=wall.tile.nearby(1,1);
   near.setBlock(mat,team);diagonal.setBlock(mat,team);
   float start=wall.health;
   for(int i=0;i<60;i++){near.build.updateTile();diagonal.build.updateTile();}
   check(wall.health==start-1,"stacked mat corrosion "+wall.health);
   near.setAir();diagonal.setAir();
   for(int model=1;model<=15;model++){
     var unit=content.unit("starlight-astral-"+model+"-blighted").create(team);
     var shot=Bullet.create();
     shot.owner=unit;shot.type=unit.type.weapons.first().bullet;shot.team=team;shot.damage=shot.type.damage;
     shot.buildingDamageMultiplier=shot.type.buildingDamageMultiplier;
     float before=wall.health;
     wall.collision(shot);
     check(wall.health==before-1,"infected hit "+model+" "+wall.health);
     if(shot.type.splashDamage>0 && shot.type.splashDamageRadius>0){
       wall.damage(shot,team,shot.type.splashDamage);
       check(wall.health==before-1,"duplicate splash "+model);
     }
   }
   // Exercise the engine's deferred splash pass against the direct and adjacent cells.
   var oldRuns=Time.getRuns();
   double oldClock=Time.getInternalTime();
   float oldDelta=Time.delta;
   Time.setRuns(new arc.struct.Seq<>());
   try{
     near.setBlock(wall.block,wall.team);
     var tank=content.unit("starlight-astral-15-blighted").create(team);
     var shell=tank.type.weapons.first().bullet.create(tank,team,wall.x,wall.y,0);
     float direct=wall.health,adjacent=near.build.health;
     wall.collision(shell);
     shell.type.createSplashDamage(shell,wall.x,wall.y);
     shell.hit=true;shell.remove();
     Time.update();
     check(wall.health==direct-1 && near.build.health==adjacent-1,
       "net splash "+(direct-wall.health)+" adjacent "+(adjacent-near.build.health));
     Log.info("PASS NET deferred splash and direct hit");
   }finally{
     near.setAir();
     Time.setRuns(oldRuns);Time.setInternalTime(oldClock);Time.delta=oldDelta;
   }
   var ordinary=content.unit("starlight-astral-1").create(team);
   var shot=Bullet.create();
   shot.type=ordinary.type.weapons.first().bullet;shot.team=team;shot.owner=ordinary;shot.damage=40f;
   shot.buildingDamageMultiplier=shot.type.buildingDamageMultiplier;
   float before=wall.health;
   wall.collision(shot);
   check(wall.health==before-40,"normal projectile "+wall.health);
   ordinary.apply(content.statusEffect("starlight-pollution"),60);
   wall.collision(shot);
   check(wall.health==before-41,"temporary pollution "+wall.health);
   near.setBlock(Blocks.copperWall,wall.team);
   float copper=near.build.health;
   near.build.collision(shot);
   check(near.build.health==copper-40,"other wall damage");
   near.setAir();
   var plane=content.unit("starlight-astral-8-blighted").create(team);
   plane.set(wall.x,wall.y);
   plane.elevation=1;plane.rotation=0;plane.vel.set(plane.type.speed,0);
   before=wall.health;
   for(var ability:plane.abilities)if(ability.getClass().getSimpleName().equals("AssaultLightning"))
     for(int i=0;i<24;i++)ability.update(plane);
   check(wall.health==before-1,"infected aircraft discharge "+before+" -> "+wall.health);
   wall.health=start;
   Log.info("PASS NET damage: 15 types, corrosion, discharge, normal and temporary pollution");
 }
 void checkColonyWaves(){
   var rules=state.rules;
   var wait=rules.waitEnemies;
   int win=rules.winWave, wave=state.wave, enemies=state.enemies;
   var swarm=new arc.struct.Seq<mindustry.gen.Unit>();
   var regular=content.unit("starlight-astral-1").create(rules.waveTeam);
   state.set(mindustry.core.GameState.State.paused);
   try{
     // The host recounts enemies even while paused, without simulating combat.
     rules.waitEnemies=true;
     state.wave=5;
     rules.winWave=10;
     for(int i=1;i<=15;i++){
       var u=content.unit("starlight-astral-"+i+"-blighted").create(rules.waveTeam);
       u.set(240,240);
       u.add();
       swarm.add(u);
       check(u.targetable(rules.defaultTeam) && u.hittable(),"untargetable factory unit "+u.type);
     }
     regular.set(250,250);
     regular.apply(content.statusEffect("starlight-pollution"),600f);
     regular.add();
     logic.update();
     check(state.enemies==1 && logic.isWaitingWave(),"mixed wave enemies "+state.enemies);
     regular.remove();
     logic.update();
     check(state.enemies==0 && !logic.isWaitingWave(),"factory units blocked wave");
     rules.waitEnemies=false;
     state.wave=rules.winWave+1;
     logic.update();
     check(state.enemies==0 && !logic.isWaitingWave() && swarm.count(u->u.isAdded())==15,"factory units blocked victory");
     Log.info("PASS COLONY WAVES");
   }finally{
     if(regular.isAdded())regular.remove();
     swarm.each(u->u.remove());
     rules.waitEnemies=wait;
     rules.winWave=win;
     state.wave=wave;
     state.enemies=enemies;
     state.set(mindustry.core.GameState.State.playing);
   }
 }
 void checkColony(){
   var mat=content.block("starlight-blight-mat");
   var netBlock=content.block("starlight-interception-net");
   var guard=content.block("starlight-blight-node");
   check(((mindustry.world.blocks.defense.Wall)netBlock).autotile,"wall autotile");
   for(int i=0;i<47;i++)check(Core.atlas.find(netBlock.name+"-"+i).found(),"wall shape "+i);
   var pyrite=content.item("starlight-pyrite");
   var team=state.rules.waveTeam;
   var core=Team.sharded.core();
   int wave=state.wave;
   boolean infinite=state.rules.infiniteResources;
   state.rules.infiniteResources=false;
   check(netBlock.instantBuild && netBlock.techNodes.size==2 && netBlock.requirements.length==1 && netBlock.requirements[0].item==pyrite && netBlock.requirements[0].amount==1,"net recipe "+netBlock.instantBuild+" trees "+netBlock.techNodes.size+" "+java.util.Arrays.toString(netBlock.requirements));
   core.items.set(pyrite,4);
   Build.beginPlace(UnitTypes.alpha.create(Team.sharded),netBlock,Team.sharded,67,52,0,null);
   check(world.tile(67,52).block()==netBlock && core.items.get(pyrite)==3,"net placement "+core.items.get(pyrite));
   state.rules.infiniteResources=infinite;
   checkNetDamage(world.tile(67,52).build,mat,team);
   var a=world.tile(68,52);
   a.setBlock(mat,team);
   var captured=world.tile(69,52);
   captured.setBlock(Blocks.router,Team.sharded);
   var original=captured.build;
   original.items.add(Items.copper,1);
   for(int i=0;i<24000 && original.team!=team;i++)a.build.updateTile();
   check(captured.build==original && original.team==team && original.items.has(Items.copper),"capture");
   check(world.tile(67,52).team()==Team.sharded,"immune net");
   var left=world.tile(73,52);
   var right=world.tile(77,52);
   left.setBlock(mat,team); right.setBlock(mat,team);
   float hp=core.health;
   for(int i=0;i<60;i++){left.build.updateTile();right.build.updateTile();}
   check(core.team==Team.sharded && core.health==hp-80,"core contact "+hp+" to "+core.health);
   core.health=hp;
   var nests=new Block[5];
   for(int i=0;i<5;i++){
     nests[i]=content.block("starlight-blight-factory-t"+(i+1));
     check(nests[i].size==new int[]{3,3,5,7,9}[i] && nests[i].region.found(),"nest size/art");
   }
   state.wave=1;
   // Only the center ticks. A closed patch must neither form a nest nor miss a diagonal breach.
   var inside=world.tile(55,80);
   for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)inside.nearby(dx,dy).setBlock(mat,team);
   for(int i=0;i<1200;i++)inside.build.updateTile();
   check(inside.block()==mat,"enclosed mat formed a factory");
   var hole=inside.nearby(1,-1);
   hole.setAir();
   for(int i=0;i<24000 && hole.block()==Blocks.air;i++)inside.build.updateTile();
   check(hole.block()==mat && hole.team()==team,"diagonal breach did not wake mat");
   for(int i=0;i<600;i++)inside.build.updateTile();
   check(inside.block()==mat,"resealed mat formed a factory");
   for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)inside.nearby(dx,dy).setAir();
   Log.info("PASS MAT enclosed, diagonal wake and reseal");
   for(int x:new int[]{35,42,43}){
     for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)world.tile(x+dx,80+dy).setBlock(mat,team);
     var center=world.tile(x,80);
     // Block outward growth so the footprint stays deterministic during the spacing test.
     for(int dx=-1;dx<=1;dx++)center.nearby(dx,2).setBlock(Blocks.stoneWall);
     var rim=center.nearby(0,1);
     for(int i=0;i<299;i++)rim.build.updateTile();
     check(center.block()==mat,"early nest");
     rim.build.updateTile();
     for(int dx=-1;dx<=1;dx++)center.nearby(dx,2).setAir();
     check(center.block()==(x==42?mat:nests[0]),"nest spacing "+x+" "+center.block());
   }
   var nest=world.tile(35,80);
   for(int i=0;i<786;i++)nest.build.updateTile();
   var child=Groups.unit.find(u->u.team==team && u.within(nest,2));
   check(child!=null && (child.type==content.unit("starlight-astral-1-blighted") || child.type==content.unit("starlight-astral-2-blighted")),"hatch");
   child.update();
   check(child.hasEffect(content.statusEffect("starlight-pollution")),"hatch skin");
   child.remove();
   for(int i=0;i<30000 && !Groups.build.contains(b->b.block==guard);i++)nest.build.updateTile();
   check(Groups.build.contains(b->b.block==guard),"node seeding");
   var tower=world.tile(18,70);
   tower.setBlock(guard,team);
   var victim=UnitTypes.flare.spawn(Team.sharded,tower.worldx(),tower.worldy()-16*tilesize);
   victim.armor=0;
   victim.health=1000;
   state.teams.updateTeamStats();
   Groups.unit.updatePhysics();
   for(int i=0;i<60;i++)tower.build.updateTile();
   check(!Groups.bullet.contains(b->b.type.getClass().getSimpleName().equals("HelixBolt")),"node outside range");
   victim.set(tower.worldx(),tower.worldy()-14*tilesize);
   victim.updateLastPosition();
   state.teams.updateTeamStats();
   Groups.unit.updatePhysics();
   for(int i=0;i<60;i++)tower.build.updateTile();
   var pair=Groups.bullet.copy().select(b->b.type.getClass().getSimpleName().equals("HelixBolt"));
   check(pair.size==2 && victim.health==1000,"paired volley "+pair.size);
   for(int i=0;i<2;i++)helix[i]=pair.get(i).type;
   for(var bolt:pair)check(bolt.type.speed*bolt.lifetime==15f*tilesize,"node projectile range");
   check(!helix[0].trailColor.equals(helix[1].trailColor),"two colors");
   var barrierTest=world.tile(67,52).build;
   float previousHp=barrierTest.health;
   for(var bolt:pair)barrierTest.collision(bolt);
   check(barrierTest.health==previousHp-2,"node bolts vs net");
   Log.info("PASS NET two node bolts, two damage");
   float separation=0;
   for(int j=0;j<61;j++){
     Groups.bullet.updatePhysics(); Groups.unit.updatePhysics(); Groups.bullet.update(); Groups.bullet.collide();
     float dx=pair.first().x-pair.peek().x;
     if(j==0)separation=dx;
     if(j==7)check(dx*separation<0,"helix crossing");
   }
   check(victim.health==940,"node damage "+victim.health);
   victim.remove();
   // A real obstacle must survive every expansion attempt.
   var blocked=world.tile(151,100);
   blocked.setBlock(nests[1],team);
   var barrier=world.tile(153,100);
   barrier.setBlock(netBlock,Team.sharded);
   state.wave=31;
   for(int tick=0;tick<60000;tick++)blocked.build.updateTile();
   check(blocked.block()==nests[1] && barrier.block()==netBlock && barrier.team()==Team.sharded,"blocked upgrade");
   int[] waves={20,30,60,100};
   for(int i=0;i<4;i++){
     var t=world.tile(24+20*i,115);
     t.setBlock(nests[i],team);
     state.wave=waves[i];
     for(int k=0;k<600;k++)t.build.updateTile();
     check(t.block()==nests[i],"early upgrade");
     state.wave++;
     for(int k=0;k<599;k++)t.build.updateTile();
     check(t.block()==nests[i],"upgrade interval");
     for(int k=0;k<200 && t.block()==nests[i];k++){
       for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++){
         var neighbor=world.tile(t.x+dx,t.y+dy);
         if(neighbor.block()==guard)neighbor.setAir();
       }
       for(int tick=0;tick<600 && t.block()==nests[i];tick++)t.build.updateTile();
     }
     check(t.block()==nests[i+1],"upgrade "+i+" "+t.block());
   }
   state.wave=wave;
   state.wave=1;
   var bay=world.tile(112,105);
   var bans=state.rules.bannedUnits;
   int verified=0;
   for(int tier=1;tier<=5;tier++){
     var plans=factory(tier).plans;
     for(var plan:plans){
       if(plan.unit.name.startsWith("starlight-astral-mender-")){
         check(!plan.unit.isEnemy && content.unit(plan.unit.name+"-blighted")==null,"civilian "+plan.unit);
         continue;
       }
       state.rules.bannedUnits=bans.copy();
       for(var alt:plans)if(alt!=plan)state.rules.bannedUnits.add(alt.unit);
       bay.setBlock(nests[tier-1],team);
       int ticks=(int)Math.ceil(plan.time*(1.2f/1.1f)/state.rules.unitBuildSpeed(team));
       for(int i=0;i<ticks/2;i++)bay.build.updateTile();
       var bytes=new java.io.ByteArrayOutputStream();
       bay.build.write(new Writes(new java.io.DataOutputStream(bytes)));
       byte rev=bay.build.version();
       bay.setAir();
       bay.setBlock(nests[tier-1],team);
       bay.build.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))),rev);
       state.rules.bannedUnits=bans;
       for(int i=ticks/2;i<ticks-1;i++)bay.build.updateTile();
       check(!Groups.unit.contains(u->u.team==team && u.within(bay,2)),"early hatch "+plan.unit);
       bay.build.updateTile();
       var spawned=Groups.unit.find(u->u.team==team && u.within(bay,2));
       var reduced=content.unit(plan.unit.name+"-blighted");
       check(reduced!=null && reduced.health==plan.unit.health*.5f && reduced.armor==plan.unit.armor*.5f &&
         reduced.speed==plan.unit.speed*.5f && reduced.hidden,"stats "+plan.unit);
       check(Math.abs(reduced.maxRange-plan.unit.maxRange*.5f)<.1f,"range "+plan.unit+" "+reduced.maxRange+" / "+plan.unit.maxRange);
       for(int k=0;k<plan.unit.weapons.size;k++){
          var normal=plan.unit.weapons.get(k);
          var infected=reduced.weapons.get(k);
          check(infected.reload==normal.reload*2f && infected.bullet.damage==normal.bullet.damage*.5f,"DPS "+plan.unit);
          check(Math.abs(infected.bullet.range-normal.bullet.range*.5f)<.1f,"gun range "+plan.unit+" "+infected.bullet.range+" / "+normal.bullet.range);
       }
       check(spawned!=null && spawned.type==reduced,"timed hatch "+plan.unit+" "+ticks);
       check(!spawned.isEnemy() && plan.unit.isEnemy,"wave count "+plan.unit);
       spawned.remove();
       bay.setAir();
       verified++;
     }
   }
   state.wave=wave;
   check(verified==15,"all hatch plans");
   Log.info("PASS COLONY 15 halved models +20% hatch time with save reload");
 }
 void checkColonyPayloads(){
   var site=world.tile(150,90);
   var landing=world.tile(175,90);
   for(int i=1;i<=7;i++){
     var type=content.block("starlight-blight-"+(i<=5?"factory-t"+i:i==6?"node":"mat"));
     site.setBlock(Blocks.payloadSource,Team.sharded);
     var source=(mindustry.world.blocks.payloads.PayloadSource.PayloadSourceBuild)site.build;
     source.configBlock=type;
     source.updateTile();
     var payload=(mindustry.world.blocks.payloads.BuildPayload)source.payload;
     check(payload!=null && payload.block()==type && payload.build.isPayload(),"source payload "+type);
     source.draw();
     payload.set(source.x+8,source.y,0);
     payload.draw();
     source.payload=null;
     site.setAir();
     payload.place(landing);
     check(landing.build==payload.build && !payload.build.isPayload(),"landed "+type);
     landing.build.draw();
     landing.build.updateTile();
     landing.setAir();
   }
   Log.info("PASS COLONY PAYLOADS");
 }
 Building firstMat(Block mat){
   for(Tile t:world.tiles)if(t.block()==mat)return t.build;
   return null;
 }
 boolean matNeighbor(Tile t,Block mat){
   for(var d:arc.math.geom.Geometry.d8){
     Tile n=t.nearby(d);
     if(n!=null && n.block()==mat && n.team()==t.team())return true;
   }
   return false;
 }
 void checkMat(){
   Block mat=content.block("starlight-blight-mat");
   check(mat!=null && mat.region.found() && Core.atlas.find(mat.name+"-heart").found() && !mat.solid,"mat art");
   var origin=world.tile(125,85);
   var oldPlanet=state.rules.planet;
   state.rules.planet=Planets.serpulo;
   origin.setOverlay(Blocks.spawn);
   spawner.reset();
   state.rules.waves=true;
   state.rules.spawns.clear();
   var g=new SpawnGroup(UnitTypes.dagger);
   g.unitAmount=4;
   state.rules.spawns.add(g);
   state.wave=1;
   check(firstMat(mat)==null,"early mat");
   int before=Groups.unit.count(u->u.team==state.rules.waveTeam);
   logic.runWave();
   check(Groups.unit.count(u->u.team==state.rules.waveTeam)>before,"first wave enemies");
   check(firstMat(mat)==null && !state.rules.tags.containsKey(mat.name),"no first wave mat");
   logic.runWave();
   check(firstMat(mat)==null,"no second wave mat");

   for(int i=0;i<12;i++){
     check(Core.atlas.find(mat.name+"-bud-"+i).found(),"mat bud "+i);
     if(i<8)check(Core.atlas.find(mat.name+"-edge-"+i).found(),"mat corner "+i);
     if(i<6)check(Core.atlas.find(mat.name+"-scale-"+i).found(),"mat seam "+i);
   }
   check(Core.atlas.find(mat.name+"-fold").found(),"mat diagonal fold");
   float oldRadius=state.rules.dropZoneRadius;
   state.rules.dropZoneRadius=3*tilesize;
   var originalRules=state.rules;
   check(originalRules.planet==Planets.serpulo,"manual Serpulo test");
   state.rules=new Rules();
   state.rules.planet=Planets.erekir;
   state.rules.waves=true;
   Events.fire(new EventType.WaveEvent());
   var seed=firstMat(mat);
   check(seed!=null && seed.team==state.rules.waveTeam && seed.within(origin,12f),"wild patch");
   seed.tile.setAir();
   Events.fire(new EventType.WaveEvent());
   check(firstMat(mat)==null,"no reseeding");
   state.rules=originalRules;
   // Run through the normal building scheduler, including a manually placed neutral patch.
   var corner=world.tile(0,0);
   for(int x=0;x<2;x++)for(int y=0;y<2;y++)world.tile(x,y).setFloor(Blocks.deepwater.asFloor());
   corner.setBlock(mat);
   origin.setFloor(Blocks.metalFloor.asFloor());
   origin.setOverlay(Blocks.spawn);
   origin.setBlock(mat,Team.sharded);
   for(int tick=0;tick<3600;tick++){
     if(matNeighbor(origin,mat)
       && matNeighbor(corner,mat))break;
     Groups.build.update();
     Events.fire(EventType.Trigger.afterGameUpdate);
   }
   check(matNeighbor(origin,mat),"manual on spawn");
   check(matNeighbor(corner,mat),"manual neutral deep water at edge");
   for(Tile t:world.tiles)if(t.block().name.startsWith("starlight-blight-"))t.setAir();
   check(origin.overlay()==Blocks.spawn,"spawn preserved");
   Log.info("PASS MAT Serpulo manual, water, edge, spawn, Erekir seed");
   Tile existing=world.tile(121,85);
   existing.setBlock(mat,state.rules.waveTeam);
   patch=existing.build;
   var wall=world.tile(120,85);
   wall.setBlock(Blocks.copperWall,Team.sharded);
   var water=world.tile(121,86);
   water.setFloor(Blocks.water.asFloor());
   for(int i=0;i<119;i++)patch.updateTile();
   check(!matNeighbor(existing,mat),"no early spread");
   var bytes=new java.io.ByteArrayOutputStream();
   patch.write(new Writes(new java.io.DataOutputStream(bytes)));
   patch.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))),patch.version());
   var copy=new java.io.ByteArrayOutputStream();
   patch.write(new Writes(new java.io.DataOutputStream(copy)));
   check(java.util.Arrays.equals(bytes.toByteArray(),copy.toByteArray()),"mat state roundtrip");
   patch.updateTile();
   int fills=0, wet=0, zone=0;
   for(int trial=0;trial<1000;trial++){
     int added=0;
     for(var offset:arc.math.geom.Geometry.d8){
       var t=existing.nearby(offset);
       if(t.block()==mat){
         check(t.team()==patch.team,"spread team");
         if(t==water)wet++;
         if(t.dst(origin)<=state.rules.dropZoneRadius)zone++;
         t.setAir();added++;
       }
     }
     check(added<=1,"single growth");
     fills+=added;
     for(int i=0;i<60;i++)patch.updateTile();
     for(var offset:arc.math.geom.Geometry.d8)check(existing.nearby(offset).block()!=mat,"odd second growth");
     for(int i=0;i<60;i++)patch.updateTile();
   }
   check(fills>=130 && fills<=270 && wall.block()==Blocks.copperWall && wet>0 && zone>0,"growth "+fills);
   Log.info("SPREAD @ / 1000",fills);
   state.rules.planet=content.planet("starlight-mortarian");
   int slow=0;
   for(int trial=0;trial<4000;trial++){
     for(var offset:arc.math.geom.Geometry.d8){
       var t=existing.nearby(offset);
       if(t.block()==mat){t.setAir();slow++;}
     }
     for(int i=0;i<120;i++)patch.updateTile();
   }
   check(slow>=300 && slow<=500,"Mortarian spread "+slow);
   Log.info("MORTARIAN SPREAD @ / 4000",slow);
   state.rules.dropZoneRadius=oldRadius;
   state.rules.planet=oldPlanet;
   Log.info("PASS MAT growth");
 }
 void checkEnemyWaves(){
   Rules saved=state.rules;
   int savedWave=state.wave;
   int[] first={1,20,40,60,100};
   int[] tier={0,0,1,1,2,2,2,2,3,3,3,3,4,4,4};
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir}){
     var rules=state.rules=new Rules();
     rules.planet=planet;
     rules.env=planet.defaultEnv;
     var original=rules.spawns=arc.struct.Seq.with(new SpawnGroup(UnitTypes.dagger));
     var legacy=new SpawnGroup(content.unit("starlight-astral-15"));
     legacy.begin=99;legacy.max=1;legacy.spacing=30;
     original.add(legacy);
     rules.waves=false;
     state.wave=1;
     Events.fire(new EventType.SaveLoadEvent(false));
     check(rules.spawns==original,"waves disabled");
     rules.waves=true;
     Events.fire(new EventType.PlayEvent());
     check(original.size==2 && rules.spawns.first()==original.first() && !rules.spawns.contains(legacy,true),"legacy waves");
     rules.tags.put("starlight-waves-seed","87123985");
     Events.fire(new EventType.SaveLoadEvent(false));
     int[] previous=new int[5], chances=new int[5];
     int stages=0, emptyWaves=0, mixedWaves=0;
     int seen=0, increments=0, rolls=0, active=0;
     for(int wave=1;wave<=300;wave++){
       check(state.wave==wave,"wave number");
       if(wave==8 || wave==63){
         var copy=rules.copy();
         state.rules=copy;
         Events.fire(new EventType.SaveLoadEvent(false));
         check(copy.spawns.size==rules.spawns.size,"reload groups");
         for(int i=0;i<copy.spawns.size;i++){
           var a=copy.spawns.get(i);var b=rules.spawns.get(i);
           check(a.type==b.type && a.unitAmount==b.unitAmount,"reroll");
         }
         rules=copy;
       }
       int[] counts=new int[5];
       int pending=0, participating=0;
       for(var group:rules.spawns){
         if(group.type==UnitTypes.dagger)continue;
         int id=Integer.parseInt(group.type.name.substring("starlight-astral-".length()))-1;
         check(group.begin==wave-1 && group.end==wave-1 && wave>=first[tier[id]],"early tier "+wave);
         counts[tier[id]]+=group.getSpawned(wave-1);
         pending|=1<<id;
       }
       for(int t=0;t<5 && wave>=first[t];t++){
         int base=rules.tags.getInt("starlight-waves-base-"+t);
         check(wave==first[t]?base==1:base>=previous[t] && base<=previous[t]+1,"growth");
         int chance=rules.tags.getInt("starlight-waves-chance-"+t);
         if(base>previous[t])check(chance==10,"chance reset");
         else check(chances[t]<100 && chance==Math.min(100,chances[t]+10),"chance increase");
         stages|=chance==10?1:chance==20?2:4;
         chances[t]=chance;
         check(counts[t]==0 || counts[t]==base,"spawn count");
         if(wave>first[t]){rolls++;increments+=base-previous[t];}
         if(counts[t]>0){active++;participating++;}
         previous[t]=base;
       }
       if(participating==0)emptyWaves++;
       if(participating>1)mixedWaves++;
       if((pending & ~seen)!=0){
         var team=rules.waveTeam;
         int before=Groups.unit.count(u->u.team==team && u.type.name.startsWith("starlight-astral-"));
         logic.runWave();
         check(Groups.unit.count(u->u.team==team && u.type.name.startsWith("starlight-astral-"))==before+java.util.Arrays.stream(counts).sum(),"enemy count "+wave);
         seen|=pending;
       }else{
         state.wave++;
         Events.fire(new EventType.WaveEvent());
       }
     }
     check(seen==32767 && stages==7 && increments>rolls*.21 && increments<rolls*.32 && active>(rolls+5)*.07 && active<(rolls+5)*.13,"distribution "+seen+" "+increments+"/"+rolls);
     check(emptyWaves>0 && mixedWaves>0,"independent tier rolls");
     Log.info("SPAWN ROLLS @ @ / @, empty @, mixed @",planet.name,active,rolls+5,emptyWaves,mixedWaves);
     Log.info("PASS ENEMY WAVES 15 @ growth @ / @",planet.name,increments,rolls);
     rules.tags.remove("starlight-waves-growth-step");
     rules.tags.put("starlight-waves-chance-0","80");
     int savedBase=rules.tags.getInt("starlight-waves-base-0");
     Events.fire(new EventType.SaveLoadEvent(false));
     check(rules.tags.getInt("starlight-waves-base-0")==savedBase &&
           rules.tags.getInt("starlight-waves-chance-0")==10,"upgrade keeps count and resets odds");
     rules.spawns=arc.struct.Seq.with(new SpawnGroup(UnitTypes.flare));
     Events.fire(new EventType.SaveLoadEvent(false));
     check(!rules.spawns.contains(g->!g.type.flying),"air map");
   }
   var campaign=state.rules=new Rules();
   campaign.planet=Planets.serpulo;
   campaign.sector=Planets.serpulo.getStartSector();
   campaign.waves=true;
   campaign.spawns=arc.struct.Seq.with(new SpawnGroup(UnitTypes.reign),new SpawnGroup(content.unit("starlight-astral-15")));
   state.wave=100;
   Events.fire(new EventType.SaveLoadEvent(false));
   check(!factory(5).isVisible() && factory(4).isVisible(),"campaign build menu");
   check(b.block==factory(5),"existing T5");
   b.currentPlan=0; b.progress=5; b.efficiency=1;
   b.updateTile();
   check(!b.shouldConsume() && b.progress==5,"existing T5 suspended");
   check(campaign.isBanned(factory(5)) && !campaign.isBanned(factory(4)) && !campaign.isBanned(UnitTypes.reign),"Serpulo limit");
   for(var plan:factory(5).plans)check(plan.unit.isBanned(),"T5 unit ban");
   boolean seenT4=false;
   for(;state.wave<=300;state.wave++){
     Events.fire(new EventType.WaveEvent());
     for(var group:campaign.spawns){
       check(!factory(5).plans.contains(plan->plan.unit==group.type),"T5 in campaign");
       if(factory(4).plans.contains(plan->plan.unit==group.type))seenT4=true;
     }
   }
   check(seenT4,"T4 still available");
   Log.info("PASS SERPULO T4 CAP");
   state.rules=saved;
   state.wave=savedWave;
 }
 void checkDrive(Unit u){
   var t=u.type;
   var ref=switch(t.name){
     case "starlight-astral-1" -> UnitTypes.stell;
     case "starlight-astral-3" -> UnitTypes.locus;
     case "starlight-astral-7" -> UnitTypes.precept;
     case "starlight-astral-11" -> UnitTypes.vanquish;
     default -> UnitTypes.conquer;
   };
   Unit vanilla=ref.create(u.team);
   vanilla.set(u.x,u.y);
   check(u.getClass()==vanilla.getClass() && t instanceof mindustry.type.unit.TankUnitType,"native hull");
   check(t.omniMovement==ref.omniMovement && t.rotateMoveFirst==ref.rotateMoveFirst && t.faceTarget==ref.faceTarget,"steering flags");
   check(t.speed==ref.speed && t.drag==ref.drag && t.accel==ref.accel,"native motion");
   check(!t.drawCell && Core.atlas.find(t.weapons.first().name+"-deck").found(),"rotating star deck");
   check(Core.atlas.find(t.weapons.first().name+"-armor").found(),"fixed armor");
   check(EntityMapping.map("starlight-assault-tank").get() instanceof TankUnit,"legacy mapping");
   check(!t.omniMovement && t.rotateMoveFirst && t.rotateSpeed==ref.rotateSpeed,"tank steering "+t);
   u.rotation=vanilla.rotation=90;
   u.vel.setZero();
   for(int angle:new int[]{0,180,270,90}){
     for(int i=0;i<240;i++){
       u.movePref(new arc.math.geom.Vec2().trns(angle,t.speed));
       vanilla.movePref(new arc.math.geom.Vec2().trns(angle,ref.speed));
       if(angle==0 && i==0) check(u.vel.y>0 && Math.abs(u.vel.x)<.001f && u.rotation>85 && u.rotation<90,"no strafe "+t);
       check(u.rotation==vanilla.rotation && u.vel.epsilonEquals(vanilla.vel,.0001f),"native turn "+t);
     }
   }
   Log.info("PASS DRIVE @ @",t.name,ref.name);
   u.rotation=90;u.vel.setZero();
   var bytes=new java.io.ByteArrayOutputStream();
   u.write(new Writes(new java.io.DataOutputStream(bytes)));
   Unit restored=(Unit)EntityMapping.map(u.classId()).get();
   restored.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))));
   check(restored.getClass()==u.getClass() && restored.type==t && restored.mounts.length==u.mounts.length,"tank restore "+t);
 }
 void checkBastion(Unit u){
   u.vel.setZero(); // Measure the spread without inherited factory ejection velocity.
   for(var w:u.type.weapons){
     check(Math.abs(w.range()-17*8)<.01f,"Bastion range "+w.name);
     if(w.rotate)check(w.shoot.shots==1 && w.reload==28,"Bastion secondary");
     else check(w.reload==90 && w.alternate && w.shoot.shots==4 && w.bullet.damage*4==425 && w.bullet.splashDamage==0,"Bastion shotgun");
   }
   int volleys=0;
   for(int tick=0;tick<100;tick++)for(var m:u.mounts){
     int before=Groups.bullet.size();
     m.weapon.update(u,m);
     if(m.weapon.rotate || Groups.bullet.size()==before)continue;
     check(Groups.bullet.size()==before+4,"four simultaneous pellets");
     for(int i=1;i<4;i++){
       var a=Groups.bullet.index(before+i).vel;
       var b=Groups.bullet.index(before+i-1).vel;
       double gap=Math.toDegrees(Math.atan2(Math.abs(a.crs(b)),a.dot(b)));
       check(Math.abs(gap-7f)<.1f,"pellet spacing "+gap);
     }
     check(Math.abs(tick-45*volleys)<=1,"Bastion alternating interval");
     Log.info("BASTION volley @ tick @ side @",volleys++,tick,m.weapon.x);
   }
   check(volleys==3,"Bastion alternating volleys");
 }
 void checkRail(Unit u,int model){
   var main=u.mounts[0];var weapon=main.weapon;
   for(String suffix:new String[]{"-deck","-fin","-armor","-heat"}){
     check(Core.atlas.find(weapon.name+suffix).found(),"rail layer "+model+suffix);
   }
   int oldReload=switch(model){case 1->20;case 3->29;case 7->21;case 11->31;default->43;};
   int tiles=switch(model){case 1->21;case 3->18;case 7->25;case 11->42;default->72;};
   int escortTiles=switch(model){case 7->25;case 11->27;case 15->46;default->0;};
   check(weapon.rotateSpeed*60==(model==15?180:360),"main rotation "+model);
   check(weapon.reload==2*oldReload && weapon.shoot.firstShotDelay==Math.round(.60f*weapon.reload),"cycle "+model);
   float baseSpeed=5.5f+model*.35f;
   check(weapon.bullet.speed==2*baseSpeed && weapon.shake>0 && weapon.recoilTime>9f+model*.55f,"rail tuning "+model);
   check(Math.abs(weapon.range()-tiles*8)<.01f && Math.abs(u.type.range-(tiles*8-4))<.01f,"range "+model);
   for(int i=1;i<u.mounts.length;i++){
     var pod=u.mounts[i].weapon;
     // Mindustry doubles each mirrored pod’s cycle for alternating fire.
     check(pod.bullet.speed==baseSpeed && pod.reload==28 && Math.abs(pod.range()-escortTiles*8)<.01f,"escort "+model+" reload "+pod.reload+" range "+pod.range()+" lifetime "+pod.bullet.lifetime);
   }
   check(!weapon.mirror&&!weapon.alternate&&weapon.x==0&&weapon.shootX==0,"cradle "+model);
   check(u.mounts.length==(model<7?1:3),"guns "+model);
   if(model==11 || model==15){
     var reference=(mindustry.entities.bullet.BasicBulletType)((mindustry.world.blocks.defense.turrets.ItemTurret)Blocks.spectre).ammoTypes.get(Items.pyratite);
     for(int i=1;i<=2;i++){
       var pod=u.mounts[i].weapon;
       var shell=(mindustry.entities.bullet.BasicBulletType)pod.bullet;
       check(pod.region.found() && pod.heatRegion.found() && pod.name.endsWith("-shoulder"),"shoulder art");
       check(shell.frontColor.equals(reference.frontColor) && shell.backColor.equals(reference.backColor) &&
         shell.sprite.equals(reference.sprite) && shell.width==reference.width && shell.height==reference.height &&
         shell.shootEffect==reference.shootEffect,"Spectre style");
       check(shell.homingPower>0 && shell.status==weapon.bullet.status && !shell.makeFire && shell.damage==(int)weapon.bullet.damage/4,"shoulder stats");
     }
   }
   int delay=(int)weapon.shoot.firstShotDelay;
   var saved=Time.getRuns();
   double clock=Time.getInternalTime();
   Time.setRuns(new arc.struct.Seq<>());
   try{
     weapon.update(u,main);
     check(delay>0&&main.charging,"no charge "+model);
     for(int i=1;i<delay;i++){
       Time.update();
       weapon.update(u,main);
       check(main.charging && main.charge>0 && Groups.bullet.find(b->b.owner==u && b.type==weapon.bullet)==null,"early firing "+model);
     }
     Time.update();
     var shot=Groups.bullet.find(b->b.owner==u && b.type==weapon.bullet);
     check(!main.charging && shot!=null,"release "+model);
     Log.info("RAIL @ delay @ offset @ @",model,delay,shot.originX-u.x,shot.originY-u.y);
     check(Math.abs(shot.originX-u.x)<.05f&&Math.abs(shot.originY-u.y-weapon.y-weapon.shootY)<.05f,"muzzle "+model);
     for(int tick=0;tick<8;tick++)Time.update();
     check(Groups.bullet.count(b->b.owner==u&&b.type==weapon.bullet)==(model==3?3:model==11?5:1),"salvo "+model);
     for(int i=0;i<100;i++){
       Time.update();
       for(var mount:u.mounts)mount.weapon.update(u,mount);
     }
     for(int i=0;i<delay+8;i++)Time.update();
   }finally{Time.setRuns(saved);Time.setInternalTime(clock);}
 }
 void checkShoulderLaser(Unit u,Unit enemy){
   var saved=Time.getRuns();
   double clock=Time.getInternalTime();
   Time.setRuns(new arc.struct.Seq<>());
   try{
     var beam=u.type.weapons.find(w->w.rotate).bullet;
     check(beam.chargeEffect==Fx.none,"no detached charge effect");
     check(beam instanceof mindustry.entities.bullet.LaserBulletType && beam.damage==200 && beam.range==288,"laser tuning");
     check(u.type.weapons.count(w->!w.rotate && w.reload==45 && w.alternate && w.bullet.damage==400 && Math.abs(w.range()-288f)<.01f)==2,"Riftspine main guns");
     check(u.type.weapons.count(w->w.rotate && w.shoot.firstShotDelay==54 && w.reload==108)==2,"Riftspine charge");
     Unit rear=UnitTypes.reign.spawn(Team.crux,u.x,u.y+140);
     state.teams.updateTeamStats();
     Groups.unit.updatePhysics();
     float rearHp=rear.health, hp=enemy.health;
     for(int i=0;i<85;i++){
       for(var m:u.mounts)if(m.weapon.rotate)m.weapon.update(u,m);
       Time.update();
       int shots=Groups.bullet.count(b->b.owner==u && b.type==beam);
       if(i<53)check(shots==0,"early laser");
       if(shots>0)break;
     }
     check(Groups.bullet.count(b->b.owner==u && b.type==beam)==1,"single beam");
     check(enemy.health<hp && rear.health<rearHp,"instant piercing laser damage");
     rear.remove();
     for(int i=0;i<60;i++){
       for(var m:u.mounts)if(m.weapon.rotate)m.weapon.update(u,m);
       Time.update();
     }
     check(Groups.bullet.count(b->b.owner==u && b.type==beam)==2,"overlapping lasers");
     for(int side:new int[]{-1,1})check(Groups.bullet.contains(b->b.owner==u && b.type==beam && (b.originX-u.x)*side>0),"laser side "+side);
     Log.info("PASS SHOULDER LASERS");
   }finally{Time.setRuns(saved);Time.setInternalTime(clock);}
 }
 void checkLegacy(){
   for(int n:new int[]{1,3,7,11,15}){
     var type=content.unit("starlight-astral-"+n);
     MechUnit old=MechUnit.create();
     old.team=Team.sharded;
     old.setType(type);
     old.set(300,320);
     old.rotation=164;
     old.baseRotation(254);
     old.health=100;
     old.shield=30;
     old.stack.set(Items.copper,3);
     old.apply(StatusEffects.wet,90);
     old.add();
     int id=old.id;
     Events.fire(new EventType.SaveLoadEvent(false));
     Unit tank=Groups.unit.getByID(id);
     check(tank instanceof TankUnit && tank.type==type && tank.controller().unit()==tank,"legacy entity "+n);
     check(tank.x==300 && tank.y==320 && tank.rotation==164 && tank.health==100 && tank.shield==30 &&
       tank.stack.amount==3 && tank.getDuration(StatusEffects.wet)==90,"legacy state "+n);
     checkDrive(tank);
     tank.remove();
   }
   var base=content.unit("starlight-astral-13");
   var oldUnit=base.spawn(Team.sharded,320,320);
   oldUnit.health=1234;
   oldUnit.apply(content.statusEffect("starlight-pollution"),Float.MAX_VALUE);
   Events.fire(new EventType.SaveLoadEvent(false));
   Events.fire(new EventType.SaveLoadEvent(false));
   check(oldUnit.type==content.unit(base.name+"-blighted") && oldUnit.health==617 &&
     oldUnit.mounts[0].weapon==oldUnit.type.weapons.first() && oldUnit.abilities.length==base.abilities.size,"legacy blight");
   oldUnit.remove();
   Log.info("PASS LEGACY TANKS");
 }
 void checkNova(){
   var turret=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block("starlight-eternal-turret");
   var star=turret.ammoTypes.get(content.item("starlight-starcore"));
   check(star.damage==12000,"Yaori ammo");
   float x=440,y=800;
   Unit center=UnitTypes.dagger.spawn(Team.crux,x,y);
   Unit edge=UnitTypes.flare.spawn(Team.crux,x+200,y);
   Unit ally=UnitTypes.dagger.spawn(Team.sharded,x,y);
   for(Unit u:new Unit[]{center,edge,ally}){u.health=u.maxHealth=50000;u.armor=0;}
   state.teams.updateTeamStats();
   Bullet shot=star.create(null,Team.sharded,x-32,y,0,-1,1,1,null,null,x,y);
   for(int i=0;i<100;i++)shot.update();
   check(center.health==38000 && shot.isAdded(),"nova impact "+center.health);
   var tile=world.tile(56,100);
   tile.setBlock(Blocks.copperWall,Team.crux);
   var wall=tile.build;
   wall.health=wall.maxHealth=50000;
   float initial=edge.health;
   shot.update();
   check(edge.health==initial,"ahead of nebula");
   for(int i=1;i<60;i++)shot.update();
   check(center.health==32000 && edge.health<initial && wall.health==44000,"nebula DPS "+center.health+" "+edge.health+" "+wall.health);
   edge.set(x+500,y);
   state.teams.updateTeamStats();
   float escaped=edge.health;
   for(int i=60;i<168;i++)shot.update();
   check(!shot.isAdded() && center.health==21200 && edge.health==escaped && ally.health==50000,"nebula expiry "+center.health);
   center.remove();edge.remove();ally.remove();tile.setAir();
   Log.info("PASS NOVA 12000 + 16800");
 }
 void checkResearch(){
   var dialog=ui.research;
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     dialog.rebuildTree(planet.techTree);
     int entries=0, units=0;
     check(factory(5).techNodes.contains(n->n.planet==planet)==(planet!=Planets.serpulo),"T5 branch "+planet);
     for(var view:dialog.nodes){
       var node=view.node;
       if(!node.content.name.startsWith("starlight-"))continue;
       if(planet.techTree.children.contains(node)){
         Log.info("ENTRY @ @ visible @ selectable @ objectives @",planet.name,node.content.name,view.visible,view.selectable,node.objectives);
         if(view.visible)entries++;
       }
       if(node.content instanceof mindustry.type.UnitType)units++;
     }
     check(planet.techTree.children.contains(n->n.content.name.equals("starlight-core-pyrite"))==(planet!=Planets.erekir),"core branch "+planet.name);
     check(entries==(planet==Planets.erekir?3:planet==Planets.serpulo?5:4) && units==(planet==Planets.serpulo?15:18),"research UI "+planet.name+" "+entries+" "+units);
     for(int tier=1;tier<=(planet==Planets.serpulo?4:5);tier++)for(var plan:factory(tier).plans){
       var node=plan.unit.techNodes.find(n->n.planet==planet);
       for(var stack:plan.requirements){
         check(node.objectives.contains(o->o instanceof Objectives.Research r && r.content==stack.item),"missing material "+stack.item);
         check(java.util.Arrays.stream(node.requirements).anyMatch(r->r.item==stack.item && r.amount>0),"research cost "+stack.item);
       }
     }
     Log.info("PASS RESEARCH @ entries @ units @",planet.name,entries,units);
   }
 }
 void checkMaterialGate(){
   var dialog=ui.research;
   var collector=content.block("starlight-stardust-collector");
   var crystal=content.item("starlight-stardust");
   var dust=content.item("starlight-cosmic-dust");
   var alloy=content.item("starlight-staralloy");
   var core=content.item("starlight-starcore");
   var harvester=content.block("starlight-dust-harvester");
   var pyrite=content.item("starlight-pyrite");
   var solid=content.item("starlight-solid-water");
   var cost=new mindustry.world.modules.ItemModule();
   cost.add(java.util.Arrays.asList(harvester.requirements));
   check(cost.total()==85 && cost.get(pyrite)==40 && cost.get(solid)==30 && cost.get(Items.graphite)==15,"dust cost");
   for(var node:harvester.techNodes){
     cost.clear();
     cost.add(java.util.Arrays.asList(node.requirements));
     int graphiteCost=(int)(75*node.researchCostMultipliers.get(Items.graphite,1f));
     check(cost.total()==350+graphiteCost && cost.get(pyrite)==200 && cost.get(solid)==150 && cost.get(Items.graphite)==graphiteCost,"dust research "+node.planet+" "+java.util.Arrays.toString(node.requirements));
   }
   cost.clear();
   cost.add(java.util.Arrays.asList(collector.requirements));
   check(cost.total()==145 && cost.get(pyrite)==60 && cost.get(dust)==40 && cost.get(Items.graphite)==20 && cost.get(Items.silicon)==25,"collector recipe");
   for(var node:collector.techNodes){
     cost.clear();
     cost.add(java.util.Arrays.asList(node.requirements));
     check(cost.get(Items.lead)==0 && cost.get(dust)==250 && cost.get(Items.graphite)==(int)(20*node.researchCostMultipliers.get(Items.graphite,1f)),"collector research");
   }
   for(var item:new mindustry.type.Item[]{pyrite,solid,Items.graphite,dust,Items.silicon})item.quietUnlock();
   dialog.rebuildTree(Planets.serpulo.techTree);
   int ready=0;
   for(var v:dialog.nodes){
     if((v.node.content==harvester || v.node.content==collector) && v.visible && v.selectable)ready++;
   }
   check(ready==2,"starter buildings after silicon");
   Items.tungsten.quietUnlock();
   harvester.quietUnlock();
   collector.quietUnlock();
   for(var item:new mindustry.type.Item[]{dust,crystal,alloy,core,Items.tungsten,content.item("starlight-solid-water"),content.item("starlight-nova-slag"),content.item("starlight-stellar-flare-ore")})item.quietUnlock();
   dialog.rebuildTree(Planets.serpulo.techTree);
   boolean assemblyReady=false;
   for(var v:dialog.nodes)if(v.node.content==f)assemblyReady=v.visible && v.selectable;
   check(assemblyReady,"assembly after materials");
   Log.info("PASS STARTER BRANCH");
   for(int tier=1;tier<=5;tier++)factory(tier).quietUnlock();
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     for(var item:new mindustry.type.Item[]{Items.silicon,dust,crystal,alloy,core,Items.tungsten,content.item("starlight-solid-water"),content.item("starlight-nova-slag"),content.item("starlight-stellar-flare-ore")}){
       item.clearUnlock();
       for(int tier=1;tier<=(planet==Planets.serpulo?4:5);tier++)for(var plan:factory(tier).plans){
         var node=plan.unit.techNodes.find(n->n.planet==planet);
         boolean missing=java.util.Arrays.stream(plan.requirements).anyMatch(s->s.item==item);
         check(node.objectives.contains(o->!o.complete())==missing,"material gate "+item+" "+plan.unit);
       }
       item.quietUnlock();
     }
     dialog.rebuildTree(planet.techTree);
     int available=0;
     for(var v:dialog.nodes){
       if(v.node.parent!=null && v.node.parent.content==f && v.node.content instanceof mindustry.type.UnitType && v.visible && v.selectable)available++;
     }
     check(available==3,"T1 research after assembly "+planet.name+" "+available);
     var vesper=content.unit("starlight-astral-8");
     boolean vesperReady=false;
     for(var v:dialog.nodes)if(v.node.content==vesper)vesperReady=v.visible && v.selectable;
     check(!content.unit("starlight-astral-4").unlocked() && vesperReady,"Vesper independent of Crescent "+planet.name);
     Log.info("AIR BRANCH independent @",planet.name);
   }
   Log.info("PASS MATERIAL GATES");
 }
 void checkSortie(mindustry.type.UnitType type,boolean enemy){
   float start=Time.time;
   var camera=Core.camera.position.cpy();
   Core.camera.position.set(1200,800);
   var team=enemy?state.rules.waveTeam:Team.sharded;
   Unit jet=type.spawn(team,1030,800);
   Unit victim=UnitTypes.dagger.spawn(enemy?Team.sharded:Team.crux,1220,800);
   victim.health=victim.maxHealth=10000;victim.armor=0;
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   int before=Groups.effect.count(e->e.effect==Fx.chainLightning);
   if(!enemy){
     for(int t=0;t<40;t++){Time.time++;jet.update();}
     check(jet.within(1030,800,10),"standby");
     jet.command().commandTarget(victim);
   }
   float nearest=1000,peak=0;
   for(int t=0;t<145;t++){
     Time.time++;jet.update();
     nearest=Math.min(nearest,jet.dst(victim));
     peak=Math.max(peak,jet.vel.len());
   }
   int arcs=Groups.effect.count(e->e.effect==Fx.chainLightning)-before;
   Log.info("SORTIE @ @ @ distance @ peak @ arcs @ damage @",type.name,team,jet.controller().getClass(),nearest,peak,arcs,10000-victim.health);
   check(peak>=type.speed*.99f && nearest<30 && victim.health<10000 && arcs>0,"live strike "+type);
   victim.remove();
   if(!enemy){
     for(int t=0;t<150;t++){Time.time++;jet.update();}
     check(jet.within(1030,800,18),"return home "+jet.x+","+jet.y);
   }
   for(var bl:Groups.bullet.copy())if(bl.owner==jet)bl.remove();
   jet.remove();
   Time.time=start;Core.camera.position.set(camera);
 }
 void checkStrike(mindustry.type.UnitType type,int model){
   var ship=type.create(Team.sharded);
   float speed=(model==8?5f:4.3f)*4f/3f;
   check(type.speed==speed && type.health==(model==8?1350:2750),"strike stats");
   if(model==10){
     check(type.range==320f && type.maxRange==320f,"T4 assault targeting");
     check(type.weapons.count(w->w.bullet.homingPower>0 && Math.abs(w.range()-320f)<.01f)==2,"T4 main guns 40 tiles");
     check(type.weapons.count(w->w.bullet.homingPower==0 && Math.abs(w.range()-240f)<.01f)==2,"T4 escorts 30 tiles");
   }
   if(model==8)for(var w:type.weapons){
     check(Math.abs(w.bullet.damage-(w.shoot.shots==3?88f:21.6f))<.001f,"T3 assault weapon damage "+w.bullet.damage);
   }
   ship.set(1200,800);ship.rotation=90;ship.elevation=1;
   var ability=java.util.Arrays.stream(ship.abilities).filter(a->a.getBundle().equals("ability.starlight-assault-lightning")).findFirst().orElseThrow();
   check(!ability.localized().contains("???"),"strike label");
   Unit target=UnitTypes.dagger.spawn(Team.crux,1230,800);
   Unit ally=UnitTypes.dagger.spawn(Team.sharded,1200,800);
   Unit air=UnitTypes.flare.spawn(Team.crux,1202,800);
   Unit far=UnitTypes.dagger.spawn(Team.crux,1280,800);
   for(var v:new Unit[]{target,ally,air,far}){v.health=v.maxHealth=5000;v.armor=0;}
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   for(float angle:new float[]{0,-90,90,180}){
     ship.vel.trns(angle,angle==90?speed*.74f:speed);
     for(int i=0;i<60;i++)ability.update(ship);
     check(target.health==5000,"strike inactive "+angle);
   }
   ship.vel.set(0,speed);
   for(int i=0;i<60;i++)ability.update(ship);
   Log.info("STRIKE @ health @ speed @ damage @",model,type.health,type.speed,5000-target.health);
   check(target.health==5000-(model==8?180:480),"strike DPS");
   target.remove();state.teams.updateTeamStats();Groups.unit.updatePhysics();
   var tile=world.tile(151,99);
   tile.setBlock(Blocks.copperWall,Team.crux);
   float hp=tile.build.health;
   for(int i=0;i<12;i++)ability.update(ship);
   check(tile.build.health<hp,"strike building "+model);
   check(air.health==5000 && ally.health==5000 && far.health==5000,"strike filtering");
   tile.setAir();ally.remove();air.remove();far.remove();
 }
 void checkRiftspine(mindustry.type.UnitType type){
   check(type.range==288 && type.maxRange==288,"Riftspine engagement range");
   var mech=type.create(Team.sharded);
   var tank=content.unit("starlight-astral-15").create(Team.sharded);
   check(tank.abilities.length==1 && tank.abilities[0] instanceof mindustry.entities.abilities.ForceFieldAbility,"Terminus shield only");
   check(mech.maxHealth==50000 && mech.armor==30 && mech.abilities[0] instanceof mindustry.entities.abilities.ForceFieldAbility field && field.max==6000,"Riftspine defense");
   var repair=java.util.Arrays.stream(mech.abilities).filter(a->a.getBundle().equals("ability.starlight-riftspine-repair")).findFirst().orElseThrow();
   check(!repair.localized().contains("???"),"repair label");
   mech.health=20000;
   mech.shield=6000;
   for(int i=0;i<479;i++)repair.update(mech);
   mech.mounts[0].totalShots++;
   repair.update(mech);
   check(mech.health==20000 && repair.data==0,"shot interrupts");
   for(int i=0;i<479;i++)repair.update(mech);
   mech.shield-=100;
   repair.update(mech);
   check(mech.health==20000 && repair.data==0,"shield interrupts");
   for(int i=0;i<479;i++)repair.update(mech);
   mech.health-=100;
   repair.update(mech);
   check(mech.health==19900 && repair.data==0,"damage interrupts");
   mech.mounts[2].charging=true;
   for(int i=0;i<500;i++)repair.update(mech);
   check(mech.health==19900 && repair.data==0,"charging interrupts");
   mech.mounts[2].charging=false;
   for(int i=1;i<=660;i++){
     repair.update(mech);
     check(mech.health==19900+2500*(Math.max(0,i-300)/180),"repair timing "+i+" "+mech.health);
   }
   mech.health=mech.maxHealth-1;
   for(int i=0;i<180;i++)repair.update(mech);
   check(mech.health==mech.maxHealth,"repair cap");
   Log.info("PASS RIFTSPINE repair 2500 after 480 ticks, then every 180 ticks");
 }
 void checkStockPanel(){
   var stock=Team.sharded.core().items;
   for(int grade=1;grade<=5;grade++){
     var site=world.tile(100,96);
     var bay=factory(grade);
     site.setBlock(bay,Team.sharded);
     var rig=(UnitFactoryBuild)site.build;
     var panel=new arc.scene.ui.layout.Table();
     rig.displayConsumption(panel);
     panel.act(1f/60);
     for(int i=0;i<bay.plans.size;i++){
       rig.currentPlan=i;
       panel.act(1f/60);
       var plan=bay.plans.get(i);
       var icons=new arc.struct.Seq<mindustry.ui.ReqImage>();
       panel.forEach(e->{if(e instanceof mindustry.ui.ReqImage req)icons.add(req);});
       check(icons.size>=plan.requirements.length,"material widgets "+grade);
       stock.clear();
       panel.act(1f/60);
       int missing=icons.count(r->!r.valid());
       for(var cost:plan.requirements)stock.set(cost.item,cost.amount);
       panel.act(1f/60);
       check(missing-icons.count(r->!r.valid())==plan.requirements.length,"inventory refresh "+grade);
       stock.clear();
     }
     rig.currentPlan=-1;
     panel.act(1f/60);
     site.setAir();
     Log.info("PASS STOCK PANEL T@",grade);
   }
 }
 void checkFoundryDistance(){
   var core=Team.sharded.core();
   var stock=core.items;
   for(int tier=1;tier<=5;tier++){
     var bay=factory(tier);
     var plan=bay.plans.first();
     for(int distance:new int[]{79,80,81}){
       var site=world.tile(core.tileX()+distance,core.tileY());
       site.setBlock(bay,Team.sharded);
       var rig=(UnitFactoryBuild)site.build;
       rig.currentPlan=0;
       rig.power.status=1;
       rig.progress=plan.time-1;
       if(tier>=4)rig.handleLiquid(rig,content.liquid("starlight-lumina"),bay.liquidCapacity);
       stock.clear();
       for(var cost:plan.requirements)stock.set(cost.item,cost.amount);
       var panel=new arc.scene.ui.layout.Table();
       rig.displayConsumption(panel);panel.act(1f/60);
       var icons=new arc.struct.Seq<mindustry.ui.ReqImage>();
       panel.forEach(e->{if(e instanceof mindustry.ui.ReqImage req)icons.add(req);});
       int missing=icons.count(r->!r.valid());
       rig.updateConsumption();rig.updateTile();
       if(distance<80){
         check(rig.payload!=null && stock.empty(),"nearby core T"+tier);
       }else{
         check(rig.payload==null && rig.progress==plan.time-1 && stock.has(plan.requirements),"far pause T"+tier);
         for(var cost:plan.requirements){
           check(rig.acceptItem(rig,cost.item),"external input T"+tier);
           rig.handleStack(cost.item,cost.amount,rig);
         }
         panel.act(1f/60);
         check(missing-icons.count(r->!r.valid())==plan.requirements.length,"far panel T"+tier);
         rig.updateConsumption();rig.updateTile();
         check(rig.payload!=null && rig.items.empty() && stock.has(plan.requirements),"local debit T"+tier);
       }
       rig.payload=null; // Avoid deploying test units when the temporary bay is removed.
       stock.clear();site.setAir();
     }
   }
   var site=world.tile(core.tileX()+64,core.tileY()+48);
   site.setBlock(factory(1),Team.sharded);
   var rig=(UnitFactoryBuild)site.build;
   rig.currentPlan=0;rig.power.status=1;
   var second=world.tile(site.x+10,site.y);
   second.setBlock(Blocks.coreShard,Team.sharded);
   var recipe=factory(1).plans.first().requirements;
   for(var cost:recipe)second.build.items.set(cost.item,cost.amount);
   rig.updateConsumption();rig.updateTile();
   check(rig.progress>0,"nearest friendly core");
   float before=rig.progress;
   second.setAir();
   for(var cost:recipe)core.items.set(cost.item,cost.amount);
   rig.updateConsumption();rig.updateTile();
   check(rig.progress==before && core.items.has(recipe),"lost nearby core, diagonal 80");
   core.items.clear();site.setAir();
   Log.info("PASS FOUNDRY DISTANCE T1-T5 79/80/81, local supply, UI and core removal");
 }
 void checkSharedStock(){
   var stock=Team.sharded.core().items;
   var bay=factory(1);
   var plan=bay.plans.first();
   var a=world.tile(24,40);
   var c=world.tile(32,40);
   a.setBlock(bay,Team.sharded);
   c.setBlock(bay,Team.sharded);
   var first=(UnitFactoryBuild)a.build;
   var second=(UnitFactoryBuild)c.build;
   for(var rig:new UnitFactoryBuild[]{first,second}){
     rig.currentPlan=0;
     rig.power.status=1;
     rig.progress=plan.time-1;
   }
   for(var cost:plan.requirements)stock.set(cost.item,cost.amount);
   first.items.add(Items.silicon,2);
   first.updateConsumption();first.updateTile();
   check(first.payload!=null && first.items.empty() && stock.get(Items.silicon)==2,"local stock first");
   second.updateConsumption();second.updateTile();
   check(second.payload==null && second.progress==plan.time-1,"one batch shared");
   for(var cost:plan.requirements)stock.set(cost.item,cost.amount);
   second.updateConsumption();second.updateTile();
   check(second.payload!=null && stock.empty(),"resume after core refill");
   for(var rig:new UnitFactoryBuild[]{first,second}){
     var unit=rig.payload.unit;
     for(int i=0;i<120;i++){rig.updateConsumption();rig.updateTile();}
     check(rig.payload==null && unit.isAdded(),"shared core exit");
     unit.remove();
   }
   a.setAir();c.setAir();
   Log.info("PASS SHARED CORE");
 }
 void checkPower() throws Exception{
   var fusion=content.block("starlight-corona-generator");
   var node=(mindustry.world.blocks.power.PowerNode)content.block("starlight-star-power-node");
   check(fusion.size==6 && node.maxNodes==30 && node.laserRange==35,"power parameters");
   for(var block:new Block[]{fusion,node}){
     block.checkStats();
     check(block.techNodes.size==2 && block.region.width==block.size*32,"power assets "+block);
   }
   var tile=world.tile(30,30);
   tile.setBlock(fusion,Team.sharded);
   var gen=tile.build;
   var core=content.item("starlight-starcore");
   var liquid=content.liquid("starlight-lumina");
   var remnant=content.item("starlight-stellar-remnant");
   check(remnant.techNodes.size==2 && remnant.fullIcon.found() && fusion.outputsItems(),"remnant setup");
   check(!gen.acceptItem(gen,remnant),"reject external remnants");
   gen.items.add(core,4);
   gen.updateConsumption();gen.updateTile();
   check(gen.items.get(core)==4 && gen.getPowerProduction()==0,"no fluid");
   gen.liquids.add(liquid,90);
   for(int i=1;i<=480;i++){
     if(i==121){
       var buf=new java.io.ByteArrayOutputStream();
       gen.write(new Writes(new java.io.DataOutputStream(buf)));
       var engine=(mindustry.world.blocks.power.PowerGenerator.GeneratorBuild)gen;
       engine.generateTime=0;
       gen.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),gen.version());
       check(Math.abs(engine.generateTime-.5f)<.0001f,"saved reaction");
       float stored=gen.liquids.get(liquid);
       gen.liquids.clear();
       for(int j=0;j<200;j++){
         gen.updateConsumption();gen.updateTile();
         check(Math.abs(gen.getPowerProduction()*60-(20000+580000*(j+1)/300f))<1,"ramp "+j);
         if(j==149){
           buf.reset();
           gen.write(new Writes(new java.io.DataOutputStream(buf)));
           gen.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),gen.version());
         }
       }
       gen.liquids.add(liquid,stored+22);
       for(int j=0;j<220;j++){
         if(j==80){
           float left=gen.liquids.get(liquid);
           gen.liquids.clear();
           for(int k=1;k<=20;k++){
             gen.updateConsumption();gen.updateTile();
             check(Math.abs(gen.getPowerProduction()*60-(20000+580000*(120+k)/300f))<1,"reheat "+k);
           }
           gen.liquids.add(liquid,left);
         }
         if(j==155){
           buf.reset();
           gen.write(new Writes(new java.io.DataOutputStream(buf)));
           gen.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),gen.version());
         }
         gen.updateConsumption();gen.updateTile();
         int heat=(j<80?200:220)-j-1;
         check(Math.abs(gen.getPowerProduction()*60-(20000+580000*heat/300f))<1,"cooling "+j+" power "+gen.getPowerProduction()*60);
         check(Math.abs(engine.generateTime-.5f)<.0001f && gen.items.get(core)==2,"reaction held "+j);
       }
       check(Math.abs(gen.liquids.get(liquid)-stored)<.002f,"cooling liquid");
       Log.info("PASS RECOVERY");
     }
     gen.updateConsumption();gen.updateTile();
     check(Math.abs(gen.getPowerProduction()*60-20000)<.1f,"generation tick "+i+" output "+gen.getPowerProduction());
     check(gen.items.get(core)==(i<=240?2:0),"core rate "+i);
     check(gen.items.get(remnant)==Math.min(10,(i/240)*6),"remnant overflow "+i);
   }
   gen.updateConsumption();gen.updateTile();
   check(gen.getPowerProduction()==0 && Math.abs(gen.liquids.get(liquid)-42)<.002f,"fuel exhausted "+gen.liquids.get(liquid));
   gen.items.set(remnant,fusion.itemCapacity);
   gen.items.add(core,2);
   for(int i=0;i<240;i++){
     gen.updateConsumption();gen.updateTile();
     check(Math.abs(gen.getPowerProduction()*60-20000)<.1f,"blocked output");
   }
   check(gen.items.get(remnant)==10 && gen.items.get(core)==0,"discard all overflow");
   gen.liquids.add(liquid,60);
   gen.items.clear();
   gen.items.add(core,1);
   gen.updateConsumption();gen.updateTile();
   check(gen.getPowerProduction()==0 && gen.items.get(core)==1,"one core is insufficient");
   gen.items.add(core,1);
   var receiver=world.tile(34,30);
   receiver.setBlock(Blocks.conveyor,Team.sharded,0);
   gen.updateProximity();
   for(int i=0;i<240;i++){gen.updateConsumption();gen.updateTile();}
   check(receiver.build.items.get(remnant)>0 && receiver.build.items.get(remnant)+gen.items.get(remnant)==6 && !gen.items.has(core),"remnant conveyor");
   receiver.setAir();
   gen.items.add(core,2);
   for(int i=0;i<120;i++){gen.updateConsumption();gen.updateTile();}
   gen.liquids.clear();
   var near=world.tile(49,30);
   var far=world.tile(51,30);
   near.setBlock(Blocks.copperWallLarge,Team.sharded);
   far.setBlock(Blocks.copperWall,Team.crux);
   near.build.health=near.build.maxHealth=far.build.health=far.build.maxHealth=20000;
   var victim=UnitTypes.flare.spawn(Team.crux,gen.x+159,gen.y);
   var safe=UnitTypes.flare.spawn(Team.sharded,gen.x+161,gen.y);
   for(var u:new Unit[]{victim,safe}){u.health=u.maxHealth=20000;u.armor=0;}
   Groups.unit.updatePhysics();
   for(int i=1;i<=300;i++){gen.updateConsumption();gen.updateTile();}
   check(Math.abs(gen.getPowerProduction()*60-600000)<1 && tile.build==gen,"peak output");
   var nova=(mindustry.entities.Effect)Reflect.get(fusion,"supernova");
   var cameraPos=Core.camera.position.cpy();
   Core.camera.position.set(gen.x,gen.y);
   try{
     check(nova.shouldCreate(),"effects disabled");
     for(int i=0;i<12;i++){gen.updateConsumption();gen.updateTile();}
     check(Groups.effect.count(e->e.effect==nova && e.x==gen.x && e.y==gen.y)==1,"missing or duplicate local supernova");
   }finally{Core.camera.position.set(cameraPos);}
   check(tile.build==null,"corona destroyed");
   check(near.build.health==14000 && far.build.health==20000,"blast buildings "+near.build.health+" "+far.build.health);
   check(victim.health==14000 && safe.health==20000,"blast units "+victim.health+" "+safe.health);
   victim.remove();safe.remove();near.setAir();far.setAir();
   Log.info("PASS RUNAWAY");
   // Hit an idle generator at full coolant, then a running one after 100 dry ticks.
   for(int elapsed:new int[]{0,100}){
     tile.setBlock(fusion,Team.sharded);
     var damaged=tile.build;
     near.setBlock(Blocks.copperWallLarge,Team.sharded);
     near.build.health=near.build.maxHealth=20000;
     damaged.liquids.add(liquid,100);
     if(elapsed>0){
       damaged.items.add(core,2);
       damaged.updateConsumption();damaged.updateTile();
       damaged.liquids.clear();
       for(int i=0;i<elapsed;i++){damaged.updateConsumption();damaged.updateTile();}
     }
     damaged.damage(Team.crux,damaged.health-1);
     damaged.heal();
     check(damaged.health==damaged.maxHealth,"nonlethal hit locked corona");
     damaged.damage(Team.crux,damaged.health);
     check(tile.build==damaged && damaged.health==1 && !damaged.canPickup() && !fusion.canBreak(tile),"corona lethal lock");
     damaged.enabled=false;
     damaged.liquids.clear();
     damaged.liquids.add(liquid,100);
     for(int i=1;i<=312-elapsed;i++){
       if(i==60){
         var buf=new java.io.ByteArrayOutputStream();
         damaged.write(new Writes(new java.io.DataOutputStream(buf)));
         tile.setAir();tile.setBlock(fusion,Team.sharded);
         damaged=tile.build;
         damaged.health=1;
         damaged.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),damaged.version());
         damaged.liquids.add(liquid,100);
         damaged.items.add(core,2);
       }
       damaged.damage(99999);
       damaged.heal();damaged.heal(99);
       damaged.updateConsumption();damaged.updateTile();
       if(i<312-elapsed)check(tile.build==damaged && damaged.health==1 && damaged.getPowerProduction()==0 && near.build.health==20000,"irreversible countdown "+i);
     }
     check(tile.build==null && near.build.health==14000,"ruptured blast once "+elapsed);
     near.setAir();
   }
   Log.info("PASS CORONA LETHAL");
   tile.setBlock(node,Team.sharded);
   for(int d:new int[]{35,37}){
     var dest=world.tile(30+d,30);
     dest.setBlock(Blocks.battery,Team.sharded);
     check(node.linkValid(tile.build,dest.build)==(d==35),"node reach "+d);
     dest.setAir();
   }
   for(int i=0;i<31;i++){
     var dest=world.tile(35+i%8*2,34+i/8*2);
     dest.setBlock(Blocks.battery,Team.sharded);
     tile.build.configured(null,dest.pos());
     check(tile.build.power.links.size==Math.min(30,i+1),"power links "+i);
   }
   tile.setAir();
   for(int i=0;i<31;i++)world.tile(35+i%8*2,34+i/8*2).setAir();
   Log.info("PASS CORONA AND NODE");
   var relay=(mindustry.world.blocks.power.PowerNode)content.block("starlight-flare-relay");
   check(relay.laserRange==200 && relay.maxNodes==4 && relay.region.found() && relay.region.width==96,"relay specs");
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     int[] count={0};
     planet.techTree.each(n->{if(n.content==relay && n.parent.content==content.item("starlight-flare-alloy"))count[0]++;});
     check(count[0]==1 && relay.shownPlanets.contains(planet) && relay.databaseTabs.contains(planet),"relay tech "+planet);
   }
   var origin=world.tile(4,108);
   origin.setBlock(relay,Team.green);
   for(int d:new int[]{201,200,180,160,140,120}){
     var dest=world.tile(4+d,108);
     dest.setBlock(Blocks.battery,Team.green);
     if(!origin.build.power.links.contains(dest.pos()))origin.build.configured(null,dest.pos());
     boolean linked=d<=200 && d>=140;
     check(origin.build.power.links.contains(dest.pos())==linked &&
           dest.build.power.links.contains(origin.pos())==linked &&
           (dest.build.power.graph==origin.build.power.graph)==linked,"relay range/cap "+d);
   }
   check(origin.build.power.links.size==4,"four relay links");
   origin.setAir();
   for(int d:new int[]{201,200,180,160,140,120})world.tile(4+d,108).setAir();
   Log.info("PASS FLARE RELAY");
 }
 void checkGenerator(){
   var hydro=content.block("starlight-hydro-generator");
   var cost=new mindustry.world.modules.ItemModule();
   cost.add(java.util.Arrays.asList(hydro.requirements));
   check(hydro.size==2 && hydro.fullIcon.found() && hydro.techNodes.size==2 && cost.total()==20 &&
       cost.get(Items.graphite)==10 && cost.get(content.item("starlight-pyrite"))==10,"hydro specs");
   var spot=world.tile(40,40);
   spot.setBlock(hydro,Team.sharded);
   var plant=spot.build;
   check(plant.acceptLiquid(plant,Liquids.water) && !plant.acceptLiquid(plant,Liquids.oil),"water only");
   for(int cycle=0;cycle<2;cycle++){
     plant.updateConsumption();plant.updateTile();
     check(plant.getPowerProduction()<.0001f,"hydro residual "+plant.getPowerProduction());
     plant.updateConsumption();plant.updateTile();
     check(plant.getPowerProduction()==0,"dry hydro");
     plant.liquids.add(Liquids.water,6);
     float energy=0;
     for(int tick=0;tick<60;tick++){
       plant.updateConsumption();plant.updateTile();
       energy+=plant.getPowerProduction();
     }
     check(Math.abs(energy-50)<.01f && plant.liquids.get(Liquids.water)<.001f,"hydro energy "+energy);
   }
   spot.setAir();
   Log.info("PASS HYDRO");

   Tile tile=world.tile(30,30);
   tile.setBlock(content.block("starlight-stardust-generator"),Team.sharded);
   var gen=tile.build;
   var fuel=content.item("starlight-stardust");
   gen.items.add(fuel,20);
   for(int i=1;i<=600;i++){
     gen.updateConsumption();
     gen.updateTile();
     if(i%60==0)check(gen.items.get(fuel)==20-i/30,"fuel at tick "+i+" remaining "+gen.items.get(fuel));
   }
   tile.setAir();
 }
 Building logisticsSite(int x,int y,Block block,int rotation){
   var site=world.tile(x,y);
   site.setBlock(block,Team.sharded,rotation);
   site.build.efficiency=1;
   return site.build;
 }
 Block fluid(String kind){return content.block("starlight-star-"+kind);}
 void checkCondenser(){
   var block=(mindustry.world.blocks.production.GenericCrafter)content.block("starlight-stardust-collector");
   var crystal=content.item("starlight-stardust");
   check(block.size==2 && block.region.width==64 && block.fullIcon.found(),"condenser icon");
   for(String key:new String[]{"bed","nw","ne","se","sw","gem","cap","light"}){
     var layer=Core.atlas.find(block.name+"-"+key);
     int side=key.equals("gem")?24:64;
     check(layer.found() && layer.width==side && layer.height==side,"collector "+key);
   }
   check(block.craftTime==120 && Math.abs(block.consPower.usage-1.2f)<.001f,"condenser consumption");
   var rig=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)logisticsSite(140,30,block,0);
   rig.power.status=1;
   for(int i=0;i<60;i++)rig.update();
   float half=rig.progress;
   check(Math.abs(half-.5f)<.001f && rig.items.total()==0,"collector half "+half);
   rig.power.status=0;
   for(int i=0;i<90;i++)rig.update();
   check(rig.progress==half && rig.warmup==0 && rig.items.total()==0,"collector stopped");
   rig.power.status=1;
   for(int i=0;i<59;i++)rig.update();
   check(rig.items.total()==0,"collector early output");
   rig.update();
   check(rig.items.get(crystal)==8 && rig.progress<.001f,"collector resumed");
   rig.items.clear();
   rig.power.status=.5f;
   for(int i=0;i<120;i++)rig.update();
   check(Math.abs(rig.progress-half)<.001f,"collector partial power");
   rig.items.add(crystal,block.itemCapacity);
   float held=rig.progress;
   for(int i=0;i<120;i++)rig.update();
   check(rig.progress==held && rig.warmup==0,"collector full");
   rig.tile.setAir();
   Log.info("PASS CONDENSER cycle, blackout, resume, partial power, full");
 }
 void checkDustSeparator(){
   var block=content.block("starlight-dust-separator");
   var dust=content.item("starlight-cosmic-dust");
   var crystal=content.item("starlight-stardust");
   check(block.size==2 && block.fullIcon.found() && block.techNodes.size>0,"dust separator");
   check(block.requirements.length==3 && java.util.Arrays.stream(block.requirements).anyMatch(s->s.item==dust && s.amount==20),
       "separator dust cost");
   for(var layer:new String[]{"fan","tray","cover","icon"})check(Core.atlas.has(block.name+"-"+layer),"separator "+layer);
   var rig=(mindustry.world.blocks.production.Separator.SeparatorBuild)logisticsSite(140,30,block,0);
   rig.power.status=1;
   rig.items.add(dust,1);
   for(int i=0;i<80;i++)rig.update();
   check(rig.progress==0 && rig.items.total()==1,"incomplete feed");
   rig.items.clear();
   int crystals=0;
   for(int batch=0;batch<2000;batch++){
     rig.items.add(dust,2);
     int seed=rig.seed;
     for(int i=0;i<59;i++)rig.update();
     check(rig.items.total()==2 && rig.items.get(dust)==2,"early output");
     if(batch==0){
       var bytes=new java.io.ByteArrayOutputStream();
       rig.write(new Writes(new java.io.DataOutputStream(bytes)));
       rig.seed++;rig.progress=0;
       rig.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))),rig.version());
       check(rig.seed==seed && rig.progress>.97f,"restored batch");
     }
     var expected=arc.math.Mathf.randomSeed(seed,0,4)==0?crystal:Items.silicon;
     rig.update();
     int amount=expected==crystal?4:2;
     check(rig.items.total()==amount && rig.items.get(expected)==amount && rig.seed==seed+1,"dust output "+batch+" "+rig.items+" "+rig.progress);
     if(expected==crystal)crystals++;
     rig.items.clear();
   }
   check(crystals>320 && crystals<480,"distribution "+crystals);
   for(int amount:new int[]{2,4}){
     while((arc.math.Mathf.randomSeed(rig.seed,0,4)==0)!=(amount==4))rig.seed++;
     rig.items.clear();
     rig.items.add(dust,2);rig.items.add(Items.silicon,21-amount);
     for(int i=0;i<90;i++)rig.update();
     check(rig.items.get(dust)==2 && rig.progress==0,"batch capacity "+amount);
     rig.items.remove(Items.silicon,1);
     for(int i=0;i<60;i++)rig.update();
     check(rig.items.total()==20 && rig.items.get(dust)==0,"resume "+amount);
   }
   rig.tile.setAir();
   Log.info("PASS DUST SEPARATOR @ crystal batches out of 2000",crystals);
 }
 void checkBridgeFilters(){
   for(String name:new String[]{"traction-bridge","gravity-bridge","star-liquid-bridge"}){
     var block=(ItemBridge)content.block("starlight-"+name);
     boolean pipe=block.hasLiquids;
     var a=(ItemBridge.ItemBridgeBuild)logisticsSite(134,30,block,0);
     var b=(ItemBridge.ItemBridgeBuild)logisticsSite(134+block.range,30,block,0);
     var feed=logisticsSite(133,30,pipe?Blocks.conduit:Blocks.conveyor,0);
     a.configured(null,b.pos());
     a.updateProximity();b.updateProximity();
     var uiTable=new arc.scene.ui.layout.Table();
     a.buildConfiguration(uiTable);
     check(uiTable.getChildren().size==1 && uiTable.getChildren().first() instanceof arc.scene.ui.ImageButton,"bridge button "+name);
     uiTable.pack();
     a.updateTableAlign(uiTable);
     if(!pipe){
       var anchor=Core.input.mouseScreen(a.x,a.y-block.size*tilesize/2f-1f);
       check(Math.abs(uiTable.x+uiTable.getWidth()/2f-anchor.x+Core.scene.marginLeft)<.1f &&
             Math.abs(uiTable.y+uiTable.getHeight()-anchor.y+Core.scene.marginBottom)<.1f,"button below bridge "+name);
     }
     var previous=Core.scene.getDialog();
     uiTable.getChildren().first().fireClick();
     if(pipe){
       var picker=Core.scene.getDialog();
       check(picker!=null && picker!=previous && picker.cont.getChildren().size>=2,"bridge dialog "+name);
       picker.hide(null);
     }else{
       check(Core.scene.getDialog()==previous && uiTable.getChildren().size==2,"inline bridge picker "+name);
       ((arc.scene.ui.layout.Table)uiTable.getChildren().first()).getChildren().first().fireClick();
       check(uiTable.getChildren().size==1,"collapse picker "+name);
     }
     check(a.link==b.pos(),"dismiss picker without relink "+name);
     var ore=content.item("starlight-pyrite");
     var fluid=content.liquid("starlight-lumina");
     check(pipe?a.acceptLiquid(feed,Liquids.water) && a.acceptLiquid(feed,fluid):
       a.acceptItem(feed,Items.copper) && a.acceptItem(feed,ore),"unfiltered "+name);
     uiTable.getChildren().first().fireClick();
     var selection=Core.scene.getDialog();
     var target=pipe?Liquids.water.uiIcon:Items.copper.uiIcon;
     var option=(pipe?selection.cont:uiTable).find(e->e instanceof arc.scene.ui.ImageButton button &&
         button.getStyle().imageUp instanceof arc.scene.style.TextureRegionDrawable icon && icon.getRegion()==target);
     check(option!=null,"filter choice "+name);
     option.fireClick();
     for(int i=0;pipe && i<30 && selection.isShown();i++)selection.act(1f/60f);
     check((pipe?!selection.isShown():uiTable.getChildren().size==1 && selection==previous) && a.link==b.pos() && (pipe?!a.acceptLiquid(feed,fluid):!a.acceptItem(feed,ore)),"apply picker "+name);
     uiTable.getChildren().first().fireClick();
     var clear=Core.scene.getDialog();
     (pipe?clear.cont:(arc.scene.ui.layout.Table)uiTable.getChildren().first()).getChildren().peek().fireClick();
     for(int i=0;pipe && i<30 && clear.isShown();i++)clear.act(1f/60f);
     check((pipe?!clear.isShown():uiTable.getChildren().size==1 && clear==previous) && a.link==b.pos() && (pipe?a.acceptLiquid(feed,fluid):a.acceptItem(feed,ore)),"clear picker "+name);
     if(pipe)a.liquids.add(Liquids.water,4);else a.items.add(Items.copper,1);
     a.configured(null,pipe?fluid:ore);
     check(a.link==b.pos(),"filter relink "+name);
     var data=new java.io.ByteArrayOutputStream();
     a.write(new Writes(new java.io.DataOutputStream(data)));
     a.configured(null,null);
     a.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(data.toByteArray()))),a.version());
     check(a.link==b.pos(),"restore link "+name);
     if(pipe){
       check(a.acceptLiquid(feed,fluid) && !a.acceptLiquid(feed,Liquids.water),"filtered input "+name);
       b.configured(null,Liquids.water);
       a.handleLiquid(feed,fluid,3);
       check(b.liquids.currentAmount()==0,"blocked liquid endpoint");
       b.configured(null,null);
       a.updateTransport(b);
       check(b.liquids.get(fluid)==3 && a.liquids.get(Liquids.water)==4,"liquid selection");
       b.liquids.clear();
       a.configured(null,null);
       a.updateTransport(b);
       check(b.liquids.get(Liquids.water)==4,"restored water");
     }else{
       check(a.acceptItem(feed,ore) && !a.acceptItem(feed,Items.copper),"filtered input "+name);
       b.configured(null,Items.copper);
       a.handleItem(feed,ore);
       for(int i=0;i<15;i++)a.updateTransport(b);
       check(b.items.total()==0 && a.items.total()==2,"blocked item endpoint");
       b.configured(null,null);
       for(int i=0;i<15;i++)a.updateTransport(b);
       check(b.items.get(ore)==1 && a.items.get(Items.copper)==1,"item selection");
       a.configured(null,null);
       for(int i=0;i<15;i++)a.updateTransport(b);
       check(b.items.get(Items.copper)==1,"restored copper");
     }
     check(a.link==b.pos(),"clear broke link "+name);
     a.configured(null,pipe?fluid:ore);
     a.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(data.toByteArray(),0,data.size()-2))),(byte)1);
     check(pipe?a.acceptLiquid(feed,Liquids.water):a.acceptItem(feed,Items.copper),"legacy filter "+name);
     a.tile.setAir();b.tile.setAir();feed.tile.setAir();
     Log.info("PASS BRIDGE FILTER @",name);
   }
 }
 void checkBranch(boolean liquid){
   var block=(ItemBridge)(liquid?fluid("liquid-bridge"):content.block("starlight-traction-bridge"));
   int span=block.range;
   var a=(ItemBridge.ItemBridgeBuild)logisticsSite(134,30,block,0);
   var b=(ItemBridge.ItemBridgeBuild)logisticsSite(134+span,30,block,0);
   var c=logisticsSite(134+2*span,30,block,0);
   a.link=b.pos(); b.link=c.pos();
   var sinks=new Building[8];
   for(int i=0;i<8;i++){
     var v=arc.math.geom.Geometry.d4(i%4);
     sinks[i]=logisticsSite((i<4?a:b).tileX()+v.x,30+v.y,liquid?Blocks.liquidRouter:Blocks.router,0);
   }
   for(var site:new Building[]{a,b,c})site.updateProximity();
   int sent=0;
   for(int tick=0;tick<900;tick++){
     if(liquid){
       if(a.liquids.get(Liquids.water)<5){a.handleLiquid(sinks[2],Liquids.water,1);sent++;}
     }else if(a.acceptItem(sinks[2],Items.graphite)){a.handleItem(sinks[2],Items.graphite);sent++;}
     a.updateTile();b.updateTile();
   }
   float sum=0;
   for(int i=0;i<11;i++){
     var site=i<8?sinks[i]:i==8?c:i==9?b:a;
     float q=liquid?site.liquids.get(Liquids.water):site.items.total();
     if(i<9)check(i==2?q==0:q>0,"branch "+liquid+" port "+i+" amount "+q);
     sum+=q;
     site.tile.setAir();
   }
   check(Math.abs(sum-sent)<.01f,"bridge conservation "+liquid+" "+sum+" of "+sent);
   Log.info("PASS BRANCH @ @",block,sent);
 }
 void checkFlowingBridge(String kind){
   var block=(ItemBridge)fluid("liquid-bridge");
   var water=Liquids.water;
   var pipe=fluid(kind);
   var sites=new arc.struct.Seq<Building>();
   var a=(ItemBridge.ItemBridgeBuild)logisticsSite(134,30,block,0);
   var b=(ItemBridge.ItemBridgeBuild)logisticsSite(140,30,block,0);
   var c=(ItemBridge.ItemBridgeBuild)logisticsSite(146,30,block,0);
   a.link=b.pos(); b.link=c.pos();
   var supply=logisticsSite(133,30,pipe,0);
   sites.add(a,b,c); sites.add(supply);
   Building[] ports=new Building[5],tanks=new Building[5];
   for(int i=0;i<5;i++){
     var v=arc.math.geom.Geometry.d4(i%4);
     int x=i==4?146:140;
     ports[i]=logisticsSite(x+v.x,30+v.y,pipe,i%4);
     tanks[i]=logisticsSite(x+2*v.x,30+2*v.y,fluid("liquid-router"),0);
     sites.add(ports[i],tanks[i]);
   }
   for(var site:sites)site.updateProximity();
   double[] out=new double[5];
   float now=Time.time;
   for(int tick=0;tick<600;tick++){
     Time.time++;
     supply.liquids.add(water,.8f);
     supply.update();a.update();b.update();c.update();
     for(int i=0;i<5;i++){
       ports[i].update();
       out[i]+=tanks[i].liquids.get(water);
       tanks[i].liquids.clear();
     }
   }
   Time.time=now;
   Log.info("BRIDGE FLOW @ @",kind,java.util.Arrays.toString(out));
   double total=0;
   for(double q:out){check(Math.abs(q-96)<.1,"bridge flow "+kind+" "+q);total+=q;}
   for(var site:sites)total+=site.liquids.get(water);
   check(Math.abs(total-480)<.02,"bridge accounting "+total);
   // One blocked outlet and one with room for only half a unit.
   ports[0].liquids.set(water,pipe.liquidCapacity);
   ports[1].liquids.set(water,pipe.liquidCapacity-.5f);
   b.liquids.set(water,6.5f);
   b.update();
   check(Math.abs(ports[1].liquids.get(water)-pipe.liquidCapacity)<.001f,"partial branch");
   // The last bridge forwards its share to its outlet in the same update.
   for(var dest:new Building[]{ports[2],ports[3],ports[4]})
     check(Math.abs(dest.liquids.get(water)-2f)<.001f,"blocked branch redistribution "+dest);
   for(var site:sites)site.tile.setAir();
 }
 void checkExtractor(){
   var pump=(mindustry.world.blocks.production.SolidPump)fluid("extractor");
   check(pump.size==1 && pump.attribute==mindustry.world.meta.Attribute.water && pump.techNodes.any() &&
       Math.abs(pump.consPower.usage*60-200)<.001f && pump.rotatorRegion.found() && pump.topRegion.found() && pump.liquidRegion.found(),"extractor config");
   var tile=world.tile(140,30);
   var old=tile.floor();
   for(var floor:new Block[]{Blocks.stone,content.block("starlight-astral-grass")}){
     tile.setFloor(floor.asFloor());
     var site=logisticsSite(140,30,pump,0);
     site.updateProximity();
     site.power.status=0;
     for(int i=0;i<60;i++){site.updateConsumption();site.updateTile();}
     check(site.liquids.get(Liquids.water)==0,"dry without power");
     site.power.status=1;
     for(int i=0;i<60;i++){site.updateConsumption();site.updateTile();}
     float amount=site.liquids.get(Liquids.water);
     check(Math.abs(amount-(floor==Blocks.stone?48:55.2f))<.01f,"groundwater "+floor+" "+amount);
     Log.info("PASS EXTRACTOR @ @",floor,amount);
     tile.setAir();
   }
   tile.setFloor(old);
 }
 void checkFluids(){
   checkExtractor();
   checkBridgeFilters();
   checkBranch(false);
   checkBranch(true);
   checkFlowingBridge("conduit");
   checkFlowingBridge("armored-conduit");
   var pyrite=content.item("starlight-pyrite");
   var lumina=content.liquid("starlight-lumina");
   var water=Liquids.water;
   for(var part:content.blocks()){
     boolean belt=part.name.startsWith("starlight-traction-");
     if(!belt && part!=fluid("extractor") && !(part.name.startsWith("starlight-star-") && part.category==mindustry.type.Category.liquid))continue;
     var solid=content.item("starlight-solid-water");
     var crystal=content.item("starlight-stardust");
     check(part.fullIcon.found(),"fluid/traction icon "+part);
     var costs=new mindustry.world.modules.ItemModule();
     costs.add(java.util.Arrays.asList(part.requirements));
     if(!belt){
       // Order: pyrite, graphite, solid water, crystal.
       int[] expected=switch(part.name.substring("starlight-star-".length())){
         case "pump" -> new int[]{12,5,0,0};
         case "turbopump" -> new int[]{45,25,0,0};
         case "extractor" -> new int[]{35,20,15,10};
         case "water-pump" -> new int[]{20,15,10,0};
         case "conduit" -> new int[]{0,1,2,0};
         case "armored-conduit" -> new int[]{0,3,5,1};
         case "liquid-bridge" -> new int[]{0,5,10,0};
         case "liquid-router","liquid-junction" -> new int[]{0,2,4,0};
         case "liquid-container" -> new int[]{35,0,30,0};
         case "liquid-tank" -> new int[]{0,35,60,0};
         default -> throw new AssertionError(part);
       };
       check(java.util.Arrays.equals(expected,new int[]{costs.get(pyrite),costs.get(Items.graphite),costs.get(solid),costs.get(crystal)})
          && costs.total()==java.util.Arrays.stream(expected).sum(),"recipe "+part);
     }else if(part.name.equals("starlight-traction-armored-belt")){
       check(costs.get(pyrite)==1 && costs.get(solid)==3 && costs.total()==4,"armored traction recipe");
     }else{
       check(part.requirements.length==(part.name.equals("starlight-traction-belt")?1:2),"traction cost "+part);
       for(var stack:part.requirements)check(stack.item==pyrite || stack.item==Items.graphite,"traction material "+part);
     }
     for(var node:part.techNodes){
       for(var stack:node.requirements)check(costs.has(stack.item),"research material "+part);
       var n=node;
       while(n.parent!=null && n.content!=pyrite)n=n.parent;
       check(n.content==pyrite,"pyrite branch "+part);
     }
   }
   var junction=fluid("liquid-junction");
   var bridge=(ItemBridge)fluid("liquid-bridge");
   check(bridge.range==6 && !bridge.hasPower && bridge.bridgeRegion.found() && bridge.endRegion.found() && bridge.arrowRegion.found(),"liquid bridge");
   for(String kind:new String[]{"conduit","armored-conduit"}){
     var pipe=(mindustry.world.blocks.liquid.Conduit)fluid(kind);
     check(pipe.junctionReplacement==junction && pipe.bridgeReplacement==bridge && pipe.capRegion.found(),"pipe shortcuts "+kind);
     for(int i=0;i<5;i++)check(pipe.topRegions[i].found() && pipe.botRegions[i].found(),"pipe joint "+i);
     var left=logisticsSite(149,30,pipe,0);
     var down=logisticsSite(150,29,pipe,1);
     var cross=logisticsSite(150,30,junction,0);
     var right=logisticsSite(151,30,pipe,0);
     var up=logisticsSite(150,31,pipe,1);
     left.liquids.add(water,10);down.liquids.add(lumina,10);
     left.updateTile();down.updateTile();
     check(right.liquids.get(water)>0 && up.liquids.get(lumina)>0 && right.liquids.get(lumina)==0 && up.liquids.get(water)==0,"crossing "+kind);
     for(var b:new Building[]{left,down,cross,right,up})b.tile.setAir();
   }
   var a=(ItemBridge.ItemBridgeBuild)logisticsSite(140,30,bridge,0);
   var b=(ItemBridge.ItemBridgeBuild)logisticsSite(146,30,bridge,0);
   var bridgeEnd=logisticsSite(152,30,bridge,0);
   a.link=b.pos();b.link=bridgeEnd.pos();a.liquids.add(lumina,30);
   a.updateTile();
   check(bridgeEnd.liquids.get(lumina)==30 && a.liquids.get(lumina)==0 && b.liquids.get(lumina)==0,"instant bridge transfer");
   a.tile.setAir();b.tile.setAir();bridgeEnd.tile.setAir();
   var route=logisticsSite(140,30,fluid("liquid-router"),0);
   var small=logisticsSite(141,30,fluid("liquid-container"),0);
   var big=logisticsSite(138,30,fluid("liquid-tank"),0);
   route.updateProximity();route.liquids.add(water,40);
   for(int i=0;i<10;i++)route.updateTile();
   check(small.liquids.get(water)>0 && big.liquids.get(water)>0,"tank distribution");
   for(var site:new Building[]{route,small,big}){
     check(((mindustry.world.blocks.liquid.LiquidRouter)site.block).bottomRegion.found(),"tank bottom "+site);
     site.tile.setAir();
   }
   for(String kind:new String[]{"pump","turbopump","water-pump"}){
     var pump=fluid(kind);
     var floor=world.tile(140,30).floor();
     for(int x=139;x<142;x++)for(int y=29;y<32;y++)world.tile(x,y).setFloor((mindustry.world.blocks.environment.Floor)content.block("starlight-astral-water"));
     if(kind.equals("water-pump")){
       check(pump.size==3 && pump.hasPower && pump.consPower.usage==2.5f && pump.region.width==96 && pump.fullIcon.found() && pump.techNodes.size>0,"water pump");
       check(pump.canPlaceOn(world.tile(140,30),Team.sharded,0),"water placement");
     }
     var site=logisticsSite(140,30,pump,0);
     site.updateProximity();
     if(kind.equals("water-pump")){
       site.power.status=0;
       for(int tick=0;tick<60;tick++){site.updateConsumption();site.updateTile();}
       check(site.liquids.get(water)==0,"water pump unpowered");
     }
     if(site.power!=null)site.power.status=1;
     for(int tick=0;tick<60;tick++){site.updateConsumption();site.updateTile();}
     check(Math.abs(site.liquids.get(water)-(kind.equals("water-pump")?240:pump.size==1?12:60))<.01f,"pump rate "+site.liquids.get(water));
     if(pump.hasPower){
       check(Core.atlas.has(pump.name+"-rotor") && Core.atlas.has(pump.name+"-hub"),"impeller layers");
       check(site.warmup()>.95f && site.totalProgress()>0,"impeller spin");
       site.power.status=0;
       for(int tick=0;tick<60;tick++){site.updateConsumption();site.updateTile();}
       check(site.warmup()==0,"impeller power off");
       site.power.status=1;
       site.liquids.set(water,pump.liquidCapacity);
       float stopped=site.totalProgress();
       for(int tick=0;tick<65;tick++){site.updateConsumption();site.updateTile();}
       check(site.totalProgress()==stopped,"impeller full");
       Log.info("PASS IMPELLER @",pump.name);
     }
     site.tile.setAir();
     for(int x=139;x<142;x++)for(int y=29;y<32;y++)world.tile(x,y).setFloor(Blocks.tar.asFloor());
     check(pump.canPlaceOn(world.tile(140,30),Team.sharded,0),"oil placement "+kind);
     var oilSite=logisticsSite(140,30,pump,0);
     oilSite.updateProximity();
     if(oilSite.power!=null)oilSite.power.status=1;
     for(int tick=0;tick<60;tick++){oilSite.updateConsumption();oilSite.updateTile();}
     float oilRate=(pump.size==3?240f:pump.size==2?60f:12f)*Blocks.tar.asFloor().liquidMultiplier;
     check(Math.abs(oilSite.liquids.get(Liquids.oil)-oilRate)<.01f && oilSite.liquids.get(water)==0,"oil rate "+kind);
     oilSite.tile.setAir();
     for(int x=139;x<142;x++)for(int y=29;y<32;y++)world.tile(x,y).setFloor(floor);
   }
   var press=content.block("starlight-water-solidifier");
   var solid=content.item("starlight-solid-water");
   check(press.size==2 && !press.hasPower && press.fullIcon.found() && press.techNodes.size>0,"solidifier setup");
   check(Core.atlas.has(press.name+"-cover") && Core.atlas.has(press.name+"-bottom"),"solidifier glass layers");
   var machine=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)logisticsSite(140,30,press,0);
   machine.liquids.add(water,5f);
   for(int i=0;i<90;i++)machine.update();
   check(machine.items.empty() && Math.abs(machine.progress-.5f)<.001f,"pause "+machine.progress);
   machine.liquids.add(water,5f);
   for(int i=0;i<30;i++)machine.update();
   check(machine.items.get(solid)==4 && machine.liquids.get(water)<.001f,"single batch "+machine.progress);
   for(int i=0;i<240;i++){machine.liquids.add(water,10f/60);machine.update();}
   check(machine.items.get(solid)==20,"continuous "+machine.items.get(solid));
   machine.liquids.add(water,10f);
   for(int i=0;i<60;i++)machine.update();
   check(machine.liquids.get(water)==10f,"full output");
   machine.tile.setAir();
   var shore=world.tile(139,30);
   var oldFloor=shore.floor();
   shore.setFloor(Blocks.water.asFloor());
   var source=logisticsSite(139,30,fluid("pump"),0);
   var adjacent=logisticsSite(140,30,press,0);
   source.updateProximity();adjacent.updateProximity();
   for(int i=0;i<180;i++){source.update();adjacent.update();}
   check(adjacent.items.get(solid)>=4,"first solid water without conduit");
   source.tile.setAir();adjacent.tile.setAir();shore.setFloor(oldFloor);
   Log.info("PASS SOLIDIFIER");
   Log.info("PASS FLUID SYSTEM");
 }
 void checkGravityRates(){
   float now=Time.time;
   try{
     for(String kind:new String[]{"router","sorter","inverted-sorter","overflow","underflow","junction","bridge","unloader"}){
       boolean unload=kind.equals("unloader");
       var part=content.block("starlight-gravity-"+kind);
       var input=logisticsSite(unload?148:149,30,unload?Blocks.container:Blocks.itemSource,0);
       var gate=logisticsSite(150,30,part,0);
       var remote=kind.equals("bridge")?logisticsSite(158,30,part,0):null;
       if(remote!=null)((ItemBridge.ItemBridgeBuild)gate).link=remote.pos();
       var sink=logisticsSite(remote==null?151:159,30,unload?Blocks.router:Blocks.container,0);
       if(gate instanceof mindustry.world.blocks.distribution.Sorter.SorterBuild sorter)
           sorter.sortItem=kind.equals("sorter")?Items.copper:Items.lead;
       // Three one-slot receivers avoid the single-router throughput limit.
       Building[] receivers=unload ? new Building[]{sink,logisticsSite(150,29,Blocks.router,0),
           logisticsSite(150,31,Blocks.router,0)} : new Building[]{sink};
       input.updateProximity();gate.updateProximity();sink.updateProximity();
       if(remote!=null)remote.updateProximity();
       int count=0;
       for(int tick=0;tick<720;tick++){
         Time.time=(int)now+tick;
         if(unload)input.items.set(Items.copper,250);
         if(!unload && gate.acceptItem(input,Items.copper))gate.handleItem(input,Items.copper);
         if(part.update)gate.updateTile();
         if(remote!=null)remote.updateTile();
         for(var receiver:receivers){
           if(tick>=120)count+=receiver.items.total();
           if(unload)receiver.removeStack(Items.copper,1);
           else receiver.items.clear();
         }
       }
       Log.info("GRAVITY @ delivered @ in 10 seconds",kind,count);
       check(count==(unload?1800:300),"gravity throughput "+kind+" "+count);
       if(unload){receivers[1].tile.setAir();receivers[2].tile.setAir();}
       sink.tile.setAir();gate.tile.setAir();input.tile.setAir();
       if(remote!=null)remote.tile.setAir();
     }
   }finally{Time.time=now;}
 }
 void checkLogistics(){
   float now=Time.time;
   for(int rate:new int[]{8,20}){
     String prefix=rate==8?"starlight-traction-":"starlight-gravity-";
     var belt=(Conveyor)content.block(prefix+"belt");
     var bridge=(ItemBridge)content.block(prefix+"bridge");
     var junction=content.block(prefix+"junction");
     check(belt.bridgeReplacement==bridge && belt.junctionReplacement==junction,"auto placement "+prefix);
     check(!bridge.hasPower && bridge.range==(rate==8?5:8) && bridge.arrowRegion.found() &&
       bridge.bridgeRegion.found() && bridge.endRegion.found(),"bridge art and range");
     for(String kind:new String[]{"junction","bridge","router","sorter","inverted-sorter","overflow","underflow"}){
       var part=content.block(prefix+kind);
       check(part.region.found() && part.techNodes.contains(n->n.planet==Planets.serpulo),"logistics "+part);
     }
     for(String kind:new String[]{"router","sorter","inverted-sorter","overflow","underflow"}){
       boolean sorting=kind.endsWith("sorter");
       for(boolean second:new boolean[]{false,true}){
         var input=logisticsSite(149,30,belt,0);
         var gate=logisticsSite(150,30,content.block(prefix+kind),0);
         var front=logisticsSite(151,30,belt,0);
         var side=logisticsSite(150,31,belt,1);
         gate.updateProximity();
         if(sorting)((mindustry.world.blocks.distribution.Sorter.SorterBuild)gate).sortItem=Items.copper;
         boolean forward=kind.equals("sorter") || kind.equals("overflow");
         if(second && !sorting && !kind.equals("router")){
           (forward?front:side).tile.setAir();
           gate.updateProximity();
         }
         var item=sorting && second?Items.lead:Items.copper;
         check(gate.acceptItem(input,item),"gate accepts "+kind);
         gate.handleItem(input,item);
         if(kind.equals("router")){
           for(int tick=0;tick<12;tick++)gate.updateTile();
           check(front.items.total()+side.items.total()==1,"router output");
         }else{
           check((forward!=second?front:side).items.get(item)==1,"gate route "+kind+" "+second);
         }
         input.tile.setAir();gate.tile.setAir();front.tile.setAir();side.tile.setAir();
       }
     }
     Log.info("LOGISTICS routing passed @",prefix);
     for(boolean crossing:new boolean[]{true,false}){
       int span=crossing?0:bridge.range;
       var sites=new arc.struct.Seq<Building>();
       var west=logisticsSite(148,30,Blocks.itemSource,0);
       var south=logisticsSite(150,28,Blocks.itemSource,0);
       var a=logisticsSite(149,30,belt,0);
       var b=logisticsSite(150,29,belt,1);
       var center=logisticsSite(150,30,crossing?junction:bridge,0);
       sites.add(west,south,a,b);sites.add(center);
       if(!crossing){
         var receiver=logisticsSite(150+span,30,bridge,0);
         ((ItemBridge.ItemBridgeBuild)center).link=receiver.pos();
         sites.add(receiver);
         world.tile(152,30).setBlock(Blocks.copperWall,Team.sharded);
         check(bridge.linkValid(center.tile,receiver.tile),"bridge link");
       }
       var east=logisticsSite(152+span,30,Blocks.container,0);
       var north=logisticsSite(150,32,Blocks.container,0);
       sites.add(logisticsSite(151+span,30,belt,0));
       if(crossing)sites.add(logisticsSite(150,31,belt,1));
       sites.add(east,north);
       for(var s:sites)s.updateProximity();
       for(int t=0;t<840;t++){
         Time.time=(int)now+t;
         if(a.acceptItem(west,Items.copper))a.handleItem(west,Items.copper);
         if(crossing && b.acceptItem(south,Items.lead))b.handleItem(south,Items.lead);
         for(var s:sites)if(s.block==belt || s.block==bridge || s.block==junction)s.updateTile();
         if(t==239){east.items.clear();north.items.clear();}
       }
       Log.info("LOGISTICS @ crossing @ east @ north @",prefix,crossing,east.items.total(),north.items.total());
       check(east.items.get(Items.copper)==10*rate && north.items.get(Items.lead)==(crossing?10*rate:0)
           && east.items.get(Items.lead)==0 && north.items.get(Items.copper)==0,"logistics throughput "+prefix);
       for(var s:sites)s.tile.setAir();
       if(!crossing)world.tile(152,30).setAir();
     }
   }
   Time.time=now;
 }
 void checkStackBelt(){
   var belt=(mindustry.world.blocks.distribution.StackConveyor)content.block("starlight-gravity-stack-belt");
   check(belt.speed==((Conveyor)content.block("starlight-gravity-belt")).speed && belt.itemCapacity==32,"stack speed");
   check(belt.edgeRegion.found() && belt.stackRegion.found() && belt.region.found(),"stack artwork");
   for(var part:belt.regions)check(part.found(),"stack deck");
   for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
     int[] count={0};
     planet.techTree.each(n->{if(n.content==belt && n.parent.content==content.item("starlight-flare-alloy"))count[0]++;});
     check(count[0]==1 && belt.shownPlanets.contains(planet),"stack tech "+planet);
   }
   for(boolean curve:new boolean[]{false,true})for(boolean reverse:new boolean[]{false,true}){
     var source=logisticsSite(125,30,Blocks.itemSource,0);
     var line=new Building[6];
     for(int i=0;i<6;i++){
       boolean turn=curve && i>=3;
       line[i]=logisticsSite(turn?129:126+i,turn?30+i-3:30,belt,turn?1:0);
     }
     var sink=logisticsSite(curve?129:132,curve?33:30,Blocks.container,0);
     for(var part:line)part.updateProximity();
     int sent=0,delivered=0,start=0;
     for(int tick=0;tick<840;tick++){
       for(int n=0;n<32;n++){
         if(!line[0].acceptItem(source,Items.copper))break;
         line[0].handleItem(source,Items.copper);
         sent++;
         check(!line[0].acceptItem(source,Items.lead),"stack mixed items");
       }
       for(int i=0;i<6;i++)line[reverse?5-i:i].updateTile();
       delivered+=sink.items.total();
       sink.items.clear();
       if(tick==239)start=delivered;
     }
     Log.info("STACK curve @ reverse @ delivered @ in 600 ticks",curve,reverse,delivered-start);
     check(delivered-start==2400,"stack throughput");
     sink.items.set(Items.copper,sink.block.itemCapacity);
     for(int tick=0;tick<120;tick++){
       while(line[0].acceptItem(source,Items.copper)){line[0].handleItem(source,Items.copper);sent++;}
       for(var part:line)part.updateTile();
     }
     sink.items.clear();
     for(int tick=0;tick<120;tick++)for(var part:line)part.updateTile();
     check(delivered+sink.items.total()==sent,"stack jam recovery "+sent+" "+delivered+" "+sink.items.total());
     for(var part:line)part.tile.setAir();
     source.tile.setAir();sink.tile.setAir();
   }
 }
 void checkBelts(){
   checkStackBelt();
   for(int rate : new int[]{8,20})for(boolean armored:new boolean[]{false,true}){
     String family=rate==8?"starlight-traction-":"starlight-gravity-";
     var normal=(Conveyor)content.block(family+"belt");
     var belt=(Conveyor)content.block(family+(armored?"armored-belt":"belt"));
     if(armored){
       check(belt.noSideBlend && belt.health==normal.health*2 && belt.techNodes.contains(n->n.parent.content==normal),"armored stats "+belt);
       check(belt.bridgeReplacement==normal.bridgeReplacement && belt.junctionReplacement==normal.junctionReplacement,"armored shortcuts");
       var cost=new mindustry.world.modules.ItemModule();
       cost.add(java.util.Arrays.asList(belt.requirements));
       for(var stack:normal.requirements){
         check(cost.get(stack.item)==stack.amount,"armored recipe "+stack);
         cost.remove(stack.item,stack.amount);
       }
       check(cost.total()==3 && cost.get(content.item("starlight-solid-water"))==3,"armored water");
       for(int shape=0;shape<5;shape++)for(int f=0;f<16;f++)
         check(Core.atlas.find(belt.name+"-"+shape+"-"+f).found(),"armored animation");
       var test=logisticsSite(126,30,belt,0);
       var rear=logisticsSite(125,30,Blocks.itemSource,0);
       check(test.acceptItem(rear,Items.copper),"rear feed");
       for(var input:new Block[]{Blocks.itemSource,Blocks.router,Blocks.conveyor,normal,belt}){
         var side=logisticsSite(126,29,input,1);
         test.updateProximity();
         check(test.acceptItem(side,Items.copper)==(input instanceof Conveyor),"side feed "+input);
         side.tile.setAir();
       }
       rear.tile.setAir();test.tile.setAir();
       Log.info("PASS ARMORED @",belt);
     }
     var base=(Conveyor)(rate==8?Blocks.conveyor:Blocks.titaniumConveyor);
     check(Math.abs(belt.speed-base.speed*(rate==8?1.5f:2f))<0.00001f && belt.displayedSpeed==rate,"belt speeds");
     check(belt.techNodes.contains(n->n.planet==Planets.serpulo),"belt tech");
     for(var row:belt.regions)for(var r:row)check(r.found(),"belt frame "+belt);
     for(boolean curve:new boolean[]{false,true})for(boolean reverse:new boolean[]{false,true}){
       var source=world.tile(125,30);
       source.setBlock(Blocks.itemSource,Team.sharded);
       var line=new Conveyor.ConveyorBuild[6];
       for(int i=0;i<6;i++){
         boolean turn=curve && i>=3;
         var site=world.tile(turn?129:126+i,turn?30+i-3:30);
         site.setBlock(belt,Team.sharded,turn?1:0);
         line[i]=(Conveyor.ConveyorBuild)site.build;
       }
       var end=world.tile(curve?129:132,curve?33:30);
       end.setBlock(Blocks.container,Team.sharded);
       for(var part:line){part.updateProximity();part.efficiency=1;}
       int sent=0,start=0;
       for(int tick=0;tick<840;tick++){
         if(line[0].acceptItem(source.build,Items.copper)){
           line[0].handleItem(source.build,Items.copper);
           sent++;
         }
         for(int i=0;i<6;i++)line[reverse?5-i:i].updateTile();
         if(tick==239)start=end.build.items.total();
       }
       int count=end.build.items.total()-start;
       Log.info("BELT @ curve @ reverse @ 600 ticks @",belt,curve,reverse,count);
       check(count==rate*10,"throughput "+count);
       int delivered=end.build.items.total();
       end.build.items.set(Items.copper,Blocks.container.itemCapacity);
       for(int tick=0;tick<200;tick++){
         if(line[0].acceptItem(source.build,Items.copper)){
           line[0].handleItem(source.build,Items.copper);sent++;
         }
         for(var part:line)part.updateTile();
       }
       end.build.items.clear();
       for(int tick=0;tick<400;tick++)for(var part:line)part.updateTile();
       check(delivered+end.build.items.total()==sent,"belt jam recovery");
       for(var part:line)part.tile.setAir();
       source.setAir();end.setAir();
     }
   }
 }
 void checkFieldWall() throws Exception{
   var wall=content.block("starlight-field-wall");
   check(wall.drawDynamic && !wall.enableDrawStatus && wall.size==1 && wall.health==1080 && wall.requirements.length==3 && wall.techNodes.size==2 &&
       Math.abs(wall.consPower.usage*60-10)<.001,"field wall definition");
   for(var stack:wall.requirements)check(stack.amount==6,"wall price");
   for(int x=40;x<=42;x++)world.tile(x,50).setBlock(wall,Team.sharded);
   Building a=world.build(40,50),c=world.build(42,50);
   var strength=a.getClass().getField("shield");
   world.tile(40,51).setBlock(Blocks.copperWall,Team.sharded);
   var rear=world.build(40,51);
   var beam=new mindustry.entities.bullet.LaserBulletType();
   beam.damage=80;beam.length=60;
   a.power.status=0;
   beam.create(null,Team.crux,a.x,a.y-32,90).remove();
   check(!a.absorbLasers() && a.health<1080 && rear.health<rear.maxHealth,"unpowered laser");
   a.heal();rear.heal();
   world.tile(39,50).setBlock(Blocks.powerSource,Team.sharded);
   for(int x=40;x<=42;x++)world.build(x,50).updateConsumption();
   a.power.graph.update();
   check(Math.abs(a.power.graph.getPowerNeeded()*60-30)<.001,"wall consumption "+a.power.graph.getPowerNeeded());
   check(a.power.graph==c.power.graph && c.absorbLasers(),"wall conduction "+c.power.status);
   beam.create(null,Team.crux,a.x,a.y-32,90).remove();
   check(a.health==1080 && rear.health==rear.maxHealth && strength.getFloat(a)==420 && strength.getFloat(c)==500,
       "powered laser "+a.health+" "+rear.health+" "+strength.getFloat(a));
   for(int i=0;i<60;i++)a.updateTile();
   check(strength.getFloat(a)==450,"regen "+strength.getFloat(a));
   var round=new mindustry.entities.bullet.BasicBulletType(20,700);
   round.pierceBuilding=true;round.absorbable=false;
   var shot=round.create(null,Team.crux,a.x,a.y-10,90);
   shot.update();
   shot.update();
   check(!shot.isAdded() && !a.absorbLasers() && a.health==1080 && rear.health==rear.maxHealth,"piercing impact "+shot.isAdded()+" "+shot.y+" "+a.health+" "+rear.health+" "+strength.getFloat(a));
   var bytes=new java.io.ByteArrayOutputStream();
   a.write(new Writes(new java.io.DataOutputStream(bytes)));
   strength.setFloat(a,500);
   a.read(new Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))),a.version());
   a.power.status=0;
   a.updateTile();
   a.power.status=1;
   for(int i=0;i<899;i++)a.updateTile();
   check(!a.absorbLasers() && c.absorbLasers(),"independent cooldown");
   a.updateTile();
   check(a.absorbLasers() && strength.getFloat(a)==500,"field restart");
   var laser=new mindustry.entities.bullet.ContinuousLaserBulletType();
   laser.length=60;laser.damage=75;
   var ray=laser.create(null,Team.crux,a.x,a.y-32,90);
   laser.applyDamage(ray);
   laser.applyDamage(ray);
   check(ray.damage==75 && strength.getFloat(a)==350 && rear.health==rear.maxHealth,
       "continuous "+ray.damage+" "+strength.getFloat(a)+" "+rear.health);
   ray.remove();
   var pellet=new mindustry.entities.bullet.BasicBulletType(1,20);
   var edge=pellet.create(null,Team.crux,a.x-5.5f,a.y-5.5f,0);
   var outside=pellet.create(null,Team.crux,a.x-5.7f,a.y,0);
   var ally=pellet.create(null,Team.sharded,a.x,a.y,0);
   Groups.bullet.updatePhysics();
   a.updateTile();
   check(!edge.isAdded() && outside.isAdded() && ally.isAdded() && strength.getFloat(a)==330.5f,"square boundary");
   outside.remove();ally.remove();
   world.tile(40,49).setBlock(wall,Team.sharded);
   var front=world.build(40,49);
   front.power.status=1;
   var fast=round.create(null,Team.crux,a.x,a.y-16,90);
   fast.update();
   Groups.bullet.updatePhysics();
   a.updateTile();
   front.updateTile();
   check(!fast.isAdded() && !front.absorbLasers() && a.absorbLasers(),"front shield first");
   front.tile.setAir();
   var graze=round.create(null,Team.crux,a.x-5.5f,a.y-10,90);
   graze.update();
   Groups.bullet.updatePhysics();
   a.updateTile();
   check(!graze.isAdded() && !a.absorbLasers(),"swept shield edge");
   world.tile(41,50).setAir();
   c.power.graph.update();
   check(a.power.graph!=c.power.graph && !c.absorbLasers(),"wall split "+c.power.status);
   world.tile(41,50).setBlock(wall,Team.sharded);
   a.power.graph.update();
   check(c.absorbLasers() && !a.absorbLasers(),"wall reconnection");
   for(int x=39;x<=42;x++)world.tile(x,50).setAir();
   rear.tile.setAir();
   Log.info("PASS FIELD WALL");
 }
 void checkWarehouses(){
   var home=world.tile(155,107);
   home.setBlock(Blocks.coreShard,Team.green);
   var core=(mindustry.world.blocks.storage.CoreBlock.CoreBuild)home.build;
   int original=core.storageCapacity;
   for(boolean big:new boolean[]{false,true}){
     var store=content.block(big?"starlight-large-warehouse":"starlight-small-warehouse");
     int capacity=big?10000:1000, size=big?4:2;
     check(store instanceof mindustry.world.blocks.storage.StorageBlock && store.size==size &&
       store.health==(big?1000:400) && store.buildTime==(big?600:360) && store.itemCapacity==capacity,
       "warehouse stats "+store+" "+store.buildTime);
     check(store.region.found() && store.region.width==size*32 && store.region.height==size*32,"warehouse texture");
     for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
       int[] matches={0}, tungsten={0};
       planet.techTree.each(n->{
         if(n.content==Items.tungsten)tungsten[0]++;
         if(n.content==store && n.parent.content==(big?content.item("starlight-nova-slag"):Items.tungsten))matches[0]++;
       });
       check(matches[0]==1 && tungsten[0]==1 && store.shownPlanets.contains(planet) && store.databaseTabs.contains(planet),
         "warehouse research "+planet+" "+store+" "+matches[0]+" "+tungsten[0]);
     }
     var solo=world.tile(170,107);
     solo.setBlock(store,Team.green);
     solo.build.items.set(Items.graphite,capacity);
     check(!solo.build.acceptItem(solo.build,Items.graphite) && solo.build.acceptItem(solo.build,Items.tungsten)
       && solo.build.getMaximumAccepted(Items.tungsten)==capacity,"warehouse per item");
     solo.setAir();
     var linked=world.tile(home.x+1+size/2,home.y);
     linked.setBlock(store,Team.green);
     core.onProximityUpdate();
     check(linked.build.items==core.items && core.storageCapacity==original+capacity,"warehouse merge "+core.storageCapacity);
     linked.setAir();
     core.onProximityUpdate();
     check(core.storageCapacity==original,"warehouse detach");
   }
   home.setAir();
   Log.info("PASS WAREHOUSES");
 }
 void checkMaterialWalls() throws Exception{
   var bits=mindustry.world.blocks.defense.Wall.WallBuild.class.getDeclaredField("autotileBits");
   bits.setAccessible(true);
   var center=world.tile(30,30);
   for(String material:"pyrite mortarian-tungsten nova-slag staralloy stellar-flare-ore flare-alloy stellar-remnant".split(" ")){
     var wall=(mindustry.world.blocks.defense.Wall)content.block("starlight-"+material+"-wall");
     check(wall.size==1 && wall.autotile && wall.category==mindustry.type.Category.defense,"wall "+material);
     check(wall.techNodes.size==2 && wall.shownPlanets.contains(content.planet("starlight-mortarian")),"wall tech "+material);
     check(wall.requirements.length==1 && wall.requirements[0].item.name.equals(material.equals("mortarian-tungsten")?"tungsten":"starlight-"+material),"material "+material);
     for(int i=0;i<47;i++)check(Core.atlas.has(wall.name+"-"+i),"wall region "+i);
     center.setBlock(wall,Team.sharded);
     world.tile(31,30).setBlock(wall,Team.sharded);
     world.tile(30,31).setBlock(wall,Team.crux);
     world.tile(29,30).setBlock(Blocks.copperWall,Team.sharded);
     check(bits.getInt(center.build)==1,"east only "+material);
     world.tile(30,31).setBlock(wall,Team.sharded);
     world.tile(31,31).setBlock(wall,Team.sharded);
     check(bits.getInt(center.build)==7,"corner "+material);
     for(int x=29;x<=31;x++)for(int y=30;y<=31;y++)if(x!=30||y!=30)world.tile(x,y).setAir();
     check(mindustry.world.blocks.TileBitmask.values[bits.getInt(center.build)]==39,"split "+material+" bits="+bits.getInt(center.build));
     center.setAir();
   }
   var hypha=(mindustry.world.blocks.defense.Wall)content.block("starlight-hypha-wall");
   check(hypha.autotile && hypha.drawCached && hypha.drawDynamic,"hypha wall layers");
   for(int i=0;i<47;i++)check(Core.atlas.has(hypha.name+"-"+i),"missing hypha border "+i);
   center.setBlock(hypha,Team.sharded);
   world.tile(31,30).setBlock(hypha,Team.sharded);
   world.tile(30,31).setBlock(hypha,Team.crux);
   check(bits.getInt(center.build)==1,"hypha team boundary");
   world.tile(30,31).setBlock(hypha,Team.sharded);
   world.tile(31,31).setBlock(hypha,Team.sharded);
   check(bits.getInt(center.build)==7,"hypha fused corner");
   world.tile(31,30).setAir();world.tile(30,31).setAir();world.tile(31,31).setAir();
   check(mindustry.world.blocks.TileBitmask.values[bits.getInt(center.build)]==39,"hypha split "+bits.getInt(center.build));
   center.setAir();
   Log.info("PASS MATERIAL WALLS");
 }
 void runChecks() throws Exception{
   checkWarehouses();
   checkMaterialWalls();
   checkFieldWall();
   f=(UnitFactory)b.block;
   checkResearch();
   checkStockPanel();
   checkLegacy();
   checkNova();
   checkPyrite();
   checkOreRoutes();
   checkTungstenLine();
   checkTungstenGuns();
   checkMyco();
   checkMiasma();
   checkPurge();
   checkCracker();
   checkRegeneration();
   checkGeminiAmmo();
   checkKuiperAmmo();
   checkStarterGuns();
   checkMeteor();
   checkProgression();
   checkArsenal();
   checkDaybreakTargets();
   checkSolarCharge();
   checkCooling();
   checkGenerator();
   checkPower();
   checkBelts();
   checkLogistics();
   checkGravityRates();
   checkFluids();
   checkDustSeparator();
   checkCondenser();
   check(!mods.getMod("starlight").hasContentErrors(),"no starlight content errors");
   Log.info("FOUND @ plans @ tech @ art @ @ @",f,f.plans.size,f.techNodes.size,f.region.found(),f.topRegion.found(),f.outRegion.found());
   for(int grade=1;grade<=5;grade++){
     var bay=factory(grade);
     check(bay.size==new int[]{0,3,3,5,5,7}[grade] && bay.plans.size==new int[]{0,3,3,5,4,3}[grade],"factory tier "+grade);
     check(bay.techNodes.size==(grade==5?2:3) && bay.configurable && bay.region.width==bay.size*32 && bay.topRegion.found() && bay.outRegion.found(),"factory assets "+grade);
     if(grade>1)for(var n:bay.techNodes)check(n.parent.content==factory(grade-1),"factory parent");
     check(bay.buildTime==60*new int[]{0,5,10,40,120,180}[grade],"build time T"+grade);
     check(bay.hasLiquids==(grade>=4),"liquid support T"+grade);
     Log.info("COST T@ @ ticks @",grade,bay.buildTime,java.util.Arrays.toString(bay.requirements));
     bay.checkStats();
   }
   state.rules.unitCap=100;
   checkSharedStock();
   checkFoundryDistance();
   int[] grades={1,1,2,2,3,3,3,3,4,4,4,4,5,5,5};
   int[] parents={0,0,1,2,3,4,3,0,5,8,7,6,9,12,11};
   for(int i=0;i<15;i++){
     int tier=i+1;
     int grade=grades[i];
     int planIndex=i-new int[]{0,0,2,4,8,12}[grade];
     var bay=factory(grade);
     if(planIndex==0){
       var tile=world.tile(100,70);
       tile.setAir();
       tile.setBlock(bay,Team.sharded);
       b=(UnitFactoryBuild)tile.build;
       if(grade==5){checkOldPlan(0,-1);checkOldPlan(12,0);checkOldPlan(14,2);}
     }
     var p=bay.plans.get(planIndex);var t=p.unit;
     int hp=switch(tier){case 1->290;case 2->140;case 4->500;case 6->1000;case 12->9000;case 14->28000;case 3->845;case 5->1100;case 7->2000;case 11->10000;case 13->50000;case 15->32500;default->0;};
     if(grade==3 || grade==4){
       var allowed=arc.struct.Seq.with(Items.silicon,Items.tungsten,content.item("starlight-cosmic-dust"),content.item("starlight-stardust"));
       if(grade==3)allowed.add(content.item("starlight-solid-water"));
       else allowed.add(content.item("starlight-nova-slag"),content.item("starlight-staralloy"));
       for(var cost:p.requirements)check(cost.amount>0 && allowed.remove(cost.item),"unexpected T"+grade+" material "+cost.item);
       check(allowed.isEmpty(),"missing T"+grade+" material "+allowed);
     }
     if(grade==5){
       int[] counts=new int[][]{{1000,650,600,3000,1500,200,100},{1200,550,590,4000,1900,220,100},{1500,750,650,4000,3000,250,120}}[planIndex];
       var materials=new mindustry.type.Item[]{Items.silicon,content.item("starlight-nova-slag"),content.item("starlight-stellar-flare-ore"),content.item("starlight-cosmic-dust"),content.item("starlight-stardust"),content.item("starlight-staralloy"),content.item("starlight-starcore")};
       check(p.requirements.length==counts.length,"T5 ingredient count");
       for(int k=0;k<materials.length;k++){
         var item=materials[k];int count=counts[k];
         check(java.util.Arrays.stream(p.requirements).anyMatch(r->r.item==item && r.amount==count),"T5 recipe "+tier+" "+item.name);
       }
       if(tier==13)checkRiftspine(t);
     }
     if(tier==8 || tier==10){checkSortie(t,false);checkSortie(t,true);checkStrike(t,tier);}
     if(tier==1 || tier==3){
       var main=t.weapons.first();
       check(main.bullet.damage==(tier==1?40f:31.2f) && main.shoot.shots==(tier==1?1:3),"tank main gun "+tier);
     }
     if(tier==12){
       var gun=t.weapons.first();
       check(t.weapons.size==7 && t.engines.size==3 && !gun.rotate && gun.x==0 && gun.reload==78 &&
         gun.bullet instanceof mindustry.entities.bullet.LaserBulletType beam &&
         beam.damage==500 && beam.length==240,"polar laser and engines "+t.engines.size);
       for(int depth=0;depth<4;depth++){
         var wall=world.tile(165+depth,115);
         wall.setBlock(Blocks.copperWall,Team.crux);
         wall.build.health=wall.build.maxHealth=2000;
       }
       var ray=gun.bullet.create(null,Team.sharded,155*8,115*8,0);
       check(Math.abs(ray.fdata-96)<.01f,"polar beam length "+ray.fdata);
       ray.remove();
       for(int depth=0;depth<4;depth++){
         var wall=world.tile(165+depth,115);
         check(wall.build.health==(depth<3?1500:2000),"polar penetration "+depth+" hp "+wall.build.health);
         wall.setAir();
       }
       var emptyRay=gun.bullet.create(null,Team.sharded,155*8,115*8,0);
       check(emptyRay.fdata==240,"polar unobstructed range");
       emptyRay.remove();
       Log.info("PASS POLAR PIERCE");
       for(int k=1;k<t.weapons.size;k++){
         var pod=t.weapons.get(k);
         check(pod.bullet.damage==80 && pod.reload==28 && pod.bullet.speed==4.85f &&
           Math.abs(pod.bullet.range-160)<.1f && Math.abs(pod.bullet.speed*pod.bullet.lifetime-160)<.1f,"polar pod "+k);
       }
     }
     if(tier==14){
       float dps=0;
       for(var mount:t.weapons){
         check(mount.shoot.shots==1,"Dusk single shot");
         if(Math.abs(mount.x)>15f){
           check(mount.rotate && mount.layerOffset<0 && mount.bullet instanceof mindustry.entities.bullet.BasicBulletType &&
               mount.bullet.speed*mount.bullet.lifetime==232 && mount.bullet.trailLength==0,"Dusk outer bolt");
         }else{
           check(!mount.rotate && mount.bullet instanceof mindustry.entities.bullet.LaserBulletType beam && beam.length==(mount.x==0?304:232),
               "Dusk laser range");
         }
         dps+=mount.bullet.damage*60f/mount.reload;
       }
       check(t.weapons.size==5 && Math.abs(dps-3400f)<.01f,"Dusk battery");
       check(Core.atlas.has("clear") && t.weapons.first().heatRegion==Core.atlas.find("clear"),"Dusk flash without barrel overlay");
       check(t.health==28000 && t.armor==17 && t.abilities.contains(a ->
         a instanceof mindustry.entities.abilities.ForceFieldAbility f && f.max==5005),"Dusk defenses");
     }
     if(tier==5)for(var w:t.weapons)check(w.bullet.damage==105 && w.bullet.pierceCap==3,"Lance piercing damage");
     if(hp>0)check(t.health==hp,"health "+tier);
     Log.info("UNIT @ tech @ range @ weapons @ loaded @ @",t.name,t.techNodes.size,t.range,t.weapons.size,t.region.found(),t.fullIcon.found());
     t.checkStats();
     check(t.fullIcon!=t.region&& t.techNodes.size==(grade==5?2:3)&&t.region.found()&&t.fullIcon.found()&&t.cellRegion.found()&&t.range>0&&!t.isBanned(),"unit data "+tier);
     boolean tank=tier==1||tier==3||tier==7||tier==11||tier==15;
     check(t.flying==(tier%2==0),"air");
     if(tank){
       check(t.treadRegion.found() && t.treadRegions.length==2,"tracks "+tier);
       check(t.treadRects[0].height>t.treadRects[1].height && t.treadRects[0].y < -t.region.width*.65f,"long bow "+tier);
       for(var belt:t.treadRegions)for(var region:belt)check(region.found(),"tread frame "+tier);
     }else if(!t.flying)check(t.legRegion.found()&&t.baseRegion.found(),"legs");
     for(var w:t.weapons)check(w.region.found() && w.bullet.damage>0,"weapon "+w.name);
     check(t.name.equals("starlight-astral-"+(i+1)) && t.localizedName.startsWith("T"+grades[i]+" · "), "grade "+t.localizedName);
     if(t.flying){
       boolean fast=tier==8 || tier==10;
       check(t.description.contains(fast?"高速突击线":"空中攻击线") || t.description.contains(fast?"High-Speed Assault":"Air Attack"),"air branch label "+t.name);
       Log.info("AIR BRANCH @ parent @",t.name,t.techNodes.first().parent.content);
     }
     for(var node:t.techNodes){
       int parent=parents[i];
       check(node.parent.content==(parent==0?bay:content.unit("starlight-astral-"+parent)),"research parent "+t.name);
       check(node.parent.planet==node.planet && node.depth-node.parent.depth==1,"planet "+t.name);
     }
     b.currentPlan=planIndex;b.progress=0;b.items.clear();b.power.status=1;tick(3);
     check(b.progress==0,"no material");
     for(var cost:p.requirements){
       check(b.acceptItem(b,cost.item) && b.getMaximumAccepted(cost.item)>=cost.amount,"input "+cost.item.name);
       b.team.core().items.add(cost.item,cost.amount);
     }
     int batch = grade==5?2000:grade==4?1000:0;
     var lumina=content.liquid("starlight-lumina");
     float delivered=0f;
     if(batch>0){
       check(bay.liquidCapacity>batch && b.acceptLiquid(b,lumina) && !b.acceptLiquid(b,Liquids.water),"factory liquid filter "+grade);
       b.liquids.clear(); // Isolate this recipe from the last conduit test's surplus.
       b.handleLiquid(b,lumina,batch-1);
       tick(4);
       check(b.progress==0 && b.liquids.get(lumina)==batch-1,"insufficient liquid "+tier);
       if(tier==11 || tier==13){
         // Exercise the engine's pressure-based flow from a real adjacent conduit.
         var pipe=logisticsSite(b.tileX()+bay.size/2+1,b.tileY(),content.block("starlight-star-conduit"),2);
         for(int step=0;step<120 && b.liquids.get(lumina)<batch;step++){
           pipe.liquids.set(lumina,pipe.block.liquidCapacity);
           pipe.moveLiquid(b,lumina);
         }
         pipe.tile.setAir();
       }else{
         b.handleLiquid(b,lumina,1);
       }
       delivered=b.liquids.get(lumina);
       check(delivered>=batch && delivered<=bay.liquidCapacity,"conduit stalled T"+grade+" "+delivered);
     }
     b.power.status=0;tick(2);check(b.progress==0,"no power");
     b.power.status=1;tick((int)p.time-1);
     check(b.payload==null && b.progress==p.time-1,"production "+b.progress+" "+p.time+" eff "+b.efficiency);
     var buf=new java.io.ByteArrayOutputStream();
     b.write(new arc.util.io.Writes(new java.io.DataOutputStream(buf)));
     b.currentPlan=-1;b.progress=0;
     b.read(new arc.util.io.Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(buf.toByteArray()))),b.version());
     check(b.currentPlan==planIndex && b.progress==p.time-1,"read progress "+tier);
     if(batch>0) check(b.liquids.get(lumina)==delivered,"early liquid consumption "+tier);
     check(b.team.core().items.has(p.requirements) && b.items.empty(),"core prepaid "+tier);
     tick(1);check(b.payload!=null && b.payload.unit.type==t && b.items.empty(),"payload");
     check(b.team.core().items.empty(),"core debit "+tier);
     if(batch>0) check(b.liquids.get(lumina)==delivered-batch,"liquid cost "+tier);
     Unit u=b.payload.unit;
     check((u instanceof Tankc)==tank,"chassis "+tier);
     tick(120);check(b.payload==null && u.isAdded(),"exit "+tier+" status "+b.status()+" cap "+mindustry.entities.Units.getCap(u.team)+" count "+u.team.data().countType(t)+" banned "+t.isBanned()+" payload "+b.payload);
     if(tank)checkDrive(u);
     u.rotation=90;
     u.aim(u.x,u.y+100);u.controlWeapons(true,true);
     Unit enemy=UnitTypes.reign.spawn(Team.crux,u.x,u.y+85);
     enemy.health=enemy.maxHealth=1000000;enemy.armor=0;
     state.teams.updateTeamStats();
     int before=Groups.bullet.size();
     if(tier==13){
       checkShoulderLaser(u,enemy);
       for(int tick=0;tick<90;tick++)for(var m:u.mounts)if(!m.weapon.rotate)m.weapon.update(u,m);
       for(var m:u.mounts)if(!m.weapon.rotate)check(m.totalShots==2,"Riftspine 2 shots per arm in 90 ticks: "+m.totalShots);
       Log.info("PASS RIFTSPINE 4 main shots in 90 ticks");
     }else if(tier==9)checkBastion(u);
     else if(tank)checkRail(u,tier);
     else for(int x=0;x<100;x++)for(var mount:u.mounts)mount.weapon.update(u,mount);
     check(Groups.bullet.size()>before,"fire "+tier);
     if(u instanceof Mechc){
       for(var mount:u.mounts)check(mount.weapon.parentizeEffects,"mech muzzle follow "+tier);
       float scale=t.region.width/256f;
       float x=scale*(tier==5?23:tier==9?25:26);
       float y=scale*(tier==5?19:tier==9?22:25);
       for(int side:new int[]{-1,1}){
         var gun=t.weapons.find(w->!w.rotate && Math.abs(w.x-side*x)<.01f);
         check(gun!=null && Groups.bullet.contains(shot->shot.owner==u && shot.type==gun.bullet &&
           Math.abs(shot.originX-u.x-side*x)<.05f && Math.abs(shot.originY-u.y-y)<.05f),"side muzzle "+tier+" "+side);
       }
     }
     int shots=Groups.bullet.size()-before;
     for(int j=0;j<65;j++){
        Groups.bullet.updatePhysics(); Groups.unit.updatePhysics(); Groups.bullet.update(); Groups.bullet.collide();
     }
     check(enemy.health<1000000,"damage "+tier);
     enemy.update();
     check(enemy.hasEffect(content.statusEffect("starlight-mark")),"mark "+tier);
     Log.info("IMPACT @ @",tier,1000000-enemy.health);
     enemy.remove();
     u.remove();
     show[i]=t.create(Team.sharded);show[i].rotation=90;
     if(show[i] instanceof Mechc m)m.baseRotation(90);
     Log.info("PASS tier @ shots @",tier,shots);
   }
   for(int tier=1;tier<=5;tier++){
     check(content.unit("starlight-aberration-"+tier)==null && content.unit("starlight-wild-"+tier)==null,"removed enemy "+tier);
   }
   state.set(mindustry.core.GameState.State.playing);
   try{checkColonyWaves();checkMat();checkEnemyWaves();checkColony();checkColonyPayloads();}finally{state.set(mindustry.core.GameState.State.menu);}
   checkMaterialGate();
   Log.info("PASS ALL TIERS");
 }
 public void init(){
  Events.on(EventType.ClientLoadEvent.class,e->Core.app.post(()->{
    if("difficulty".equals(System.getProperty("tankPreview"))){RimCheck.difficulty();return;}
    if("rim".equals(System.getProperty("tankPreview"))){RimCheck.run();return;}
    if("outbreak".equals(System.getProperty("tankPreview"))){InfectionCheck.outbreak();return;}
    if("infection".equals(System.getProperty("tankPreview"))){InfectionCheck.start();return;}
    if("cores".equals(System.getProperty("tankPreview"))){CoreCheck.start();return;}
    if("defenses".equals(System.getProperty("tankPreview"))){DefenseCheck.start();return;}
    if("balance".equals(System.getProperty("tankPreview"))){CampaignBalance.start();return;}
    if("mortarian".equals(System.getProperty("tankPreview"))){MortarianCheck.start();return;}
    var sample=new arc.files.Fi("drive.msav");
    if(sample.exists()){
      mindustry.io.SaveIO.load(sample);
      Groups.unit.each(u->{if(u.type.name.startsWith("starlight-astral-")) Log.info("SAVED @ @ id @ angle @ base @",u.type,u.getClass(),u.id,u.rotation,u instanceof Mechc m?m.baseRotation():u.rotation);});
      Groups.unit.each(u->{if(u.type.name.startsWith("starlight-astral-") && u.type instanceof mindustry.type.unit.TankUnitType)
        check(u instanceof TankUnit && u.controller().unit()==u,"saved chassis "+u.type);});
      var old=Groups.unit.find(u->u.type==content.unit("starlight-astral-15"));
      if(old!=null){
        var copy=new arc.files.Fi("roundtrip.msav");
        int id=old.id;
        float hp=old.health, angle=old.rotation;
        mindustry.io.SaveIO.save(copy);
        mindustry.io.SaveIO.load(copy);
        sampleTank=Groups.unit.getByID(id);
        check(sampleTank instanceof TankUnit && sampleTank.health==hp && sampleTank.rotation==angle,"roundtrip T5");
        referenceTank=UnitTypes.conquer.create(sampleTank.team);
        referenceTank.rotation=angle;
        sampleTank.vel.setZero();
        Log.info("PASS ROUNDTRIP T5");
      }
      Log.info("PASS SAVE SAMPLE");
      logic.reset();
    }
    world.loadGenerator(210,140,tiles->{
       tiles.fill();
       for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());
       tiles.get(75,52).setBlock(Blocks.coreShard,Team.sharded);
       Tile tile=tiles.get(100,70);
       tile.setBlock(factory(1),Team.sharded);
       b=(UnitFactoryBuild)tile.build;
    });
    Events.run(EventType.Trigger.uiDrawEnd,()->{
      if(++frame<0)return;
      float oldDelta=Time.delta,oldTime=Time.time;Time.delta=1;
      if(frame>=3)Time.time=2f*(frame-3);
      if("solar".equals(System.getProperty("tankPreview"))){
        try{checkSolarCharge();}catch(Throwable t){t.printStackTrace();}
        finally{Time.delta=oldDelta;Core.app.exit();}
        return;
      }
      if("drills".equals(System.getProperty("tankPreview"))){
        try{checkDrillWater();}catch(Throwable t){t.printStackTrace();}
        finally{Time.delta=oldDelta;Core.app.exit();}
        return;
      }
      if("rail-audio".equals(System.getProperty("tankPreview"))){
        try{
          check(Core.audio.initialized(),"audio device");
          int tier=0;
          var clips=new java.util.ArrayList<arc.audio.Sound>();
          for(int id:new int[]{1,3,7,11,15}){
            String key="starlight-rail-"+(++tier)+"-";
            var shot=tier==1?((mindustry.world.blocks.defense.turrets.Turret)Blocks.duo).shootSound:tree.loadSound(key+"shot");
            for(String variant:new String[]{"","-blighted"}){
              var tank=content.unit("starlight-astral-"+id+variant);
              var main=tank.weapons.first();
              check(tank.weapons.allMatch(gun->gun.chargeSound==mindustry.gen.Sounds.none),tank.name+" silent charge");
              check(main.shoot.firstShotDelay>0,tank.name+" charge delay");
              check(main.shootSound==shot,key+"shot");
              check(main.bullet.hitSound==tree.loadSound(key+"hit"),key+"hit");
            }
            for(String suffix:new String[]{"shot","hit"}){
              var sound=suffix.equals("shot")?shot:tree.loadSound(key+suffix);
              if(frame==0)sound.checkLazyLoad(()->{});
              clips.add(sound);
            }
          }
          var wormhole=(mindustry.world.blocks.distribution.MassDriver)content.block("starlight-wormhole");
          for(var cue:new arc.audio.Sound[]{wormhole.shootSound,wormhole.receiveSound}){
            if(frame==0)cue.checkLazyLoad(()->{});
            clips.add(cue);
          }
          var ember=tree.loadSound("starlight-ember-pulse");
          for(var gun:content.unit("starlight-pilot-nova").weapons)check(gun.shootSound==ember,"Ember shot sound");
          if(frame==0)ember.checkLazyLoad(()->{});
          clips.add(ember);
          var daybreak=(mindustry.world.blocks.defense.turrets.Turret)content.block("starlight-daybreak");
          check(daybreak.shootSound==tree.loadSound("starlight-daybreak"),"daybreak sound");
          if(frame==0)daybreak.shootSound.checkLazyLoad(()->{});
          clips.add(daybreak.shootSound);
          if(frame<120 && clips.stream().anyMatch(s -> !s.valid()))return;
          for(var sound:clips){
            check(sound.valid() && sound.getLength()>0f,"decode "+sound.file);
            check(sound.play(.1f)>=0,"play "+sound.file);
            Log.info("RAIL SOUND @ @",sound.file,sound.getLength());
          }
          Log.info("PASS RAIL AUDIO");
        }catch(Throwable t){t.printStackTrace();}
        finally{Time.delta=oldDelta;}
        Core.app.exit();
        return;
      }
      boolean tankArt="tank-art".equals(System.getProperty("tankPreview"));
      boolean mechArt="mech-art".equals(System.getProperty("tankPreview"));
      boolean liveT6="t6-live".equals(System.getProperty("tankPreview"));
      boolean liveT7="t7-live".equals(System.getProperty("tankPreview"));
      if(frame==0 && liveT7){
        T7Check.run();
      }else if(frame==0 && liveT6){
        T6Check.run();
      }else if(frame==0 && mechArt){
        for(int id:new int[]{5,9,13}){
          var type=content.unit("starlight-astral-"+id);
          Unit u=show[id-1]=type.create(Team.sharded);
          check(u instanceof Mechc && type.fullIcon.found() && type.cellRegion.found(),"mech "+id);
          for(String part:new String[]{"","-leg","-base"}){
            String name=type.name+part;
            check(Core.atlas.find(name).found() && Core.atlas.find(name+"-blighted").found(),name);
          }
          float scale=type.region.width/256f;
          for(var w:type.weapons){
            check(w.region.found() && Core.atlas.find(w.name+"-blighted").found(),w.name);
            if(w.rotate)continue;
            check(w.heatRegion.found() && Math.abs(w.shootY-scale*(id==5?19:id==9?22:25))<.01f,"arm muzzle "+id);
            Log.info("ARM @ x @ mirrored @",id,w.x,w.flipSprite);
          }
        }
      }else if(frame==0 && tankArt){
        for(int id:new int[]{1,3,7,11,15}){
          var type=content.unit("starlight-astral-"+id);
          Unit unit=show[id-1]=type.create(Team.sharded);
          checkDrive(unit);
          check(type.fullIcon.found() && type.treadRegion.found(),"tank art "+id);
          for(String suffix:new String[]{"","-deck","-armor","-fin"}){
            var name=unit.mounts[0].weapon.name+suffix;
            check(Core.atlas.find(name).found() && Core.atlas.find(name+"-blighted").found(),name);
          }
        }
        Log.info("PASS TANK ART");
      }else if(frame==0){try{runChecks();}catch(Throwable t){t.printStackTrace();}}
      Draw.flush();var m=new arc.math.Mat().set(Draw.proj());
      Draw.proj(0,0,340,191.25f);
      Draw.color(.09f,.09f,.145f,1);Fill.rect(170,96,340,192);Draw.reset();
      Draw.sort(true);
      boolean recovery="recovery".equals(System.getProperty("tankPreview"));
      if(liveT7){
        T7Check.draw(frame);
      }else if(liveT6){
        T6Check.draw(frame);
      }else if(frame>=3 && ("t6".equals(System.getProperty("tankPreview")) || "t6-fire".equals(System.getProperty("tankPreview")))){
        T6Preview.draw(frame-3,"t6-fire".equals(System.getProperty("tankPreview")));
      }else if(frame>=3 && "wormhole".equals(System.getProperty("tankPreview"))){
        Draw.proj(120,368,208,117);
        Draw.z(1);
        var stone=Blocks.stone.variantRegions;
        for(int tx=14;tx<43;tx++)for(int ty=45;ty<63;ty++)
          Draw.rect(stone[(tx*71+ty*13+tx*ty)%stone.length],tx*8,ty*8,8,8);
        var units=new mindustry.world.blocks.distribution.MassDriver.MassDriverBuild[5];
        for(int i=0;i<5;i++){
          var t=world.tile(new int[]{18,27,36,22,32}[i],new int[]{55,55,55,48,48}[i]);
          if(frame==3)t.setBlock(content.block("starlight-wormhole"),Team.sharded);
          units[i]=(mindustry.world.blocks.distribution.MassDriver.MassDriverBuild)t.build;
        }
        units[0].link=units[1].pos();
        units[1].link=units[2].pos();
        if(frame>=26 && (frame-26)%30==0)units[0].items.add(Items.copper,100);
        if(frame>=26 && (frame-26)%30==0)units[2].items.clear();
        for(var u:units){
          u.power.status=u==units[3]?0:1;
          for(int i=0;i<2;i++){u.updateConsumption();u.updateTile();}
        }
        for(var u:units){
          Draw.z(30);u.draw();
          try{u.getClass().getMethod("drawBand").invoke(u);}catch(Exception ex){throw new RuntimeException(ex);}
        }
      }else if(frame>=3 && "polar".equals(System.getProperty("tankPreview"))){
        Draw.proj(610,563,250,140.625f);
        if(frame==3){
          wingPilot=content.unit("starlight-astral-12").spawn(Team.sharded,650,632);
          wingPilot.rotation=0;wingPilot.elevation=1;
        }
        for(var shot:Groups.bullet.copy())if(shot.owner==wingPilot)shot.update();
        for(var mount:wingPilot.mounts){
          mount.aimX=895;mount.aimY=632;mount.shoot=true;
          mount.weapon.update(wingPilot,mount);
        }
        int beams=0,bolts=0;
        float wing=0;
        for(var shot:Groups.bullet)if(shot.owner==wingPilot && shot.time==0){
          if(shot.type==wingPilot.mounts[0].weapon.bullet)beams++;
          else{
            check(wing*(shot.originY-wingPilot.y)>=0,"split polar volley");
            wing=shot.originY-wingPilot.y;
            bolts++;
          }
        }
        check(beams==((frame-3)%78==0?1:0) && (bolts==0 || bolts==3),"polar cadence");
        if(beams+bolts>0)Log.info("POLAR tick @ beams @ bolts @ wing @",frame-3,beams,bolts,wing);
        var type=wingPilot.type;
        type.drawEngines(wingPilot);type.drawOutline(wingPilot);type.drawWeaponOutlines(wingPilot);
        type.drawBody(wingPilot);type.drawCell(wingPilot);type.drawWeapons(wingPilot);Draw.reset();
        for(var shot:Groups.bullet.copy())if(shot.owner==wingPilot)shot.draw();
      }else if(frame>=3 && "dusk-fire".equals(System.getProperty("tankPreview"))){
        Draw.proj(646,597,128,72);
        if(frame==3){
          wingPilot=content.unit("starlight-astral-14").spawn(Team.sharded,684,629);
          wingPilot.rotation=12;
          wingPilot.elevation=1;
        }
        var prior=Time.getRuns();
        double clock=Time.getInternalTime();
        Time.setRuns(wingRuns);
        try{
          for(var shot:Groups.bullet.copy())if(shot.owner==wingPilot)shot.update();
          Time.update();
          wingPilot.aim(934,682);
          wingPilot.controlWeapons(true,true);
          for(var mount:wingPilot.mounts)mount.weapon.update(wingPilot,mount);
          var type=wingPilot.type;
          type.drawEngines(wingPilot);type.drawOutline(wingPilot);type.drawWeaponOutlines(wingPilot);
          type.drawBody(wingPilot);type.drawCell(wingPilot);type.drawWeapons(wingPilot);Draw.reset();
          for(var shot:Groups.bullet.copy())if(shot.owner==wingPilot)shot.draw();
        }finally{Time.setRuns(prior);Time.setInternalTime(clock);}
      }else if(frame>=3 && "dusk".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,142,79.875f);
        for(int id:new int[]{12,14}){
          var type=content.unit("starlight-astral-"+id);
          var u=type.create(Team.sharded);
          u.set(id==12?38:103,41);
          u.rotation=90;u.elevation=1;
          type.drawEngines(u);type.drawOutline(u);type.drawWeaponOutlines(u);
          type.drawBody(u);type.drawCell(u);type.drawWeapons(u);Draw.reset();
        }
      }else if(frame>=3 && "angular-air".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,216,121.5f);
        int[] ids={2,4,6,12,14};
        float[] xs={17,43,78,124,181};
        for(int row=0;row<2;row++)for(int i=0;i<ids.length;i++){
          var type=content.unit("starlight-astral-"+ids[i]);
          var u=type.create(row==0?Team.sharded:Team.crux);
          u.set(xs[i],row==0?90:31);
          u.rotation=row==0?90:55;
          u.elevation=1;
          for(var mount:u.mounts)mount.rotation=(row==0?0:32)+(frame-3)*4;
          type.drawEngines(u);type.drawOutline(u);type.drawWeaponOutlines(u);
          type.drawBody(u);type.drawCell(u);type.drawWeapons(u);Draw.reset();
        }
      }else if(frame>=3 && "wingfire".equals(System.getProperty("tankPreview"))){
        Draw.proj(640,570,192,108);
        if(frame==3){
          wingPilot=content.unit("starlight-pilot-flare").spawn(Team.sharded,685,624);
          wingPilot.rotation=0;wingPilot.elevation=1;
          wingTarget=UnitTypes.reign.spawn(Team.crux,807,624);
          wingTarget.health=wingTarget.maxHealth=100000;
          state.teams.updateTeamStats();Groups.unit.updatePhysics();

          for(int t=0;t<85;t++)for(var a:wingPilot.abilities)a.update(wingPilot);
        }
        var prior=Time.getRuns();
        double clock=Time.getInternalTime();
        Time.setRuns(wingRuns);
        try{
          wingTarget.hitTime=Math.max(0,wingTarget.hitTime-.25f);
          for(var shot:Groups.bullet.copy())if(shot.owner==wingPilot){
            shot.update();
            if(shot.isAdded() && shot.type instanceof mindustry.entities.bullet.MissileBulletType &&
                shot.within(wingTarget,wingTarget.hitSize/2f))shot.collision(wingTarget,shot.x,shot.y);
          }
          Time.update();
          for(var mount:wingPilot.mounts){
            mount.aimX=wingTarget.x;mount.aimY=wingTarget.y;mount.shoot=true;
            mount.weapon.update(wingPilot,mount);
          }
          for(var u:new Unit[]{wingPilot,wingTarget}){
            var type=u.type;
            type.drawEngines(u);type.drawOutline(u);type.drawWeaponOutlines(u);
            type.drawBody(u);type.drawCell(u);type.drawWeapons(u);
          }
          boolean animated=renderer.animateShields;
          renderer.animateShields=false;
          for(var a:wingPilot.abilities)a.draw(wingPilot);
          renderer.animateShields=animated;
          Draw.reset();
          for(var shot:Groups.bullet.copy())if(shot.owner==wingPilot)shot.draw();
        }finally{Time.setRuns(prior);Time.setInternalTime(clock);}
      }else if(frame>=3 && "overload".equals(System.getProperty("tankPreview"))){
        Draw.proj(296,299,64,36);
        for(int i=0;i<10;i++){
          var site=world.tile(i==9?39:41+i%3,i==9?40:39+i/3);
          if(frame==3){
            site.setOverlay(content.block("starlight-ore-pyrite"));
            site.setBlock(content.block("starlight-overload-drill"),Team.sharded);
          }
        }
        for(int i=0;i<10;i++){
          var site=world.tile(i==9?39:41+i%3,i==9?40:39+i/3);
          var head=(mindustry.world.blocks.production.Drill.DrillBuild)site.build;
          head.timeDrilled=frame+i*2;head.draw();
        }
      }else if(frame>=3 && (recovery || "runaway".equals(System.getProperty("tankPreview")))){
        var bay=content.block("starlight-corona-generator");
        var site=world.tile(24,52);
        if(frame==3){
          site.setBlock(bay,Team.sharded);
          site.build.items.add(content.item("starlight-starcore"),2);
          site.build.liquids.add(content.liquid("starlight-lumina"),50);
        }
        float zoom=arc.math.Interp.smooth.apply(arc.math.Mathf.clamp((frame-48)/98f));
        float h=recovery?60:48+128*zoom;
        Draw.proj(196-h*16/9,420-h,h*32/9,h*2);
        Core.camera.position.set(196,420);
        int stride=recovery?6:3;
        int ticks=(frame-3)*stride;
        for(int i=0;i<stride && site.build!=null;i++){
          if(recovery && ticks+i==342)site.build.liquids.add(content.liquid("starlight-lumina"),50);
          if(ticks+i==120)site.build.liquids.clear();
          site.build.updateConsumption();site.build.updateTile();
        }
        Draw.z(30);
        if(site.build!=null)site.build.draw();
        else{
          var fx=(mindustry.entities.Effect)Reflect.get(bay,"supernova");
          // Only render an effect actually emitted by the destroyed generator.
          var live=Groups.effect.find(v->v.effect==fx && v.x==196 && v.y==420);
          int age=ticks+stride-432;
          if(age<fx.lifetime){
            check(live!=null,"no live nova at "+age);
            live.time=age;
            live.draw();
          }
        }
      }else if(frame>=3 && "particle-field".equals(System.getProperty("tankPreview"))){
        Draw.proj(128,336,160,90);
        mindustry.core.Renderer.laserOpacity=1;
        var emitter=content.block("starlight-particle-field-emitter");
        var feed=world.tile(19,50);
        var middle=world.tile(26,48);
        var second=world.tile(19,44);
        var refinery=world.tile(33,50);
        var smelter=world.tile(33,44);
        if(frame==3){
          check(emitter.region.found() && emitter.region.width==64 && emitter.configurable,"emitter icon and links");
          for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
            int[] count={0};
            planet.techTree.each(n->{if(n.content==emitter && n.parent.content==fluid("liquid-tank"))count[0]++;});
            check(count[0]==1 && emitter.shownPlanets.contains(planet),"emitter research "+planet);
          }
          for(var t:new Tile[]{feed,middle,second})t.setBlock(emitter,Team.sharded);
          refinery.setBlock(content.block("starlight-star-refinery"),Team.sharded);
          smelter.setBlock(content.block("starlight-star-smelter"),Team.sharded);
          feed.build.liquids.add(Liquids.water,1f);
          feed.build.onConfigureBuildTapped(feed.build);
          var nearby=(arc.math.geom.Point2[])feed.build.config();
          check(nearby.length>0,"auto-link");
          for(var pt:nearby)check(world.build(feed.x+pt.x,feed.y+pt.y)!=smelter.build,"auto-link liquid filter");
          feed.build.onConfigureBuildTapped(feed.build);
          check(((arc.math.geom.Point2[])feed.build.config()).length==0,"clear links");
          feed.build.onConfigureBuildTapped(middle.build);
          middle.build.configured(null,refinery.pos());
          second.build.configured(null,smelter.pos());
        }
        var fluid=content.liquid("starlight-lumina");
        Time.time=frame-3;
        feed.build.liquids.set(Liquids.water,100);
        second.build.liquids.set(fluid,100);
        refinery.build.liquids.clear();
        smelter.build.liquids.clear();
        for(var t:new Tile[]{feed,middle,second})t.build.updateTile();
        check(refinery.build.liquids.get(Liquids.water)>0 && smelter.build.liquids.get(fluid)>0,"emitter delivery");
        for(var t:new Tile[]{feed,middle,second,refinery,smelter}){
          Draw.z(30);
          t.build.draw();
        }
      }else if(frame>=3 && "pulse".equals(System.getProperty("tankPreview"))){
        Draw.proj(128,336,208,117);
        Core.camera.position.set(232,394);
        Core.camera.width=208;Core.camera.height=117;
        mindustry.core.Renderer.laserOpacity=1;
        var left=world.tile(19,50);
        var right=world.tile(39,54);
        var down=world.tile(33,44);
        if(frame==3){
          left.setBlock(content.block("starlight-flare-relay"),Team.sharded);
          right.setBlock(left.block(),Team.sharded);
          down.setBlock(content.block("starlight-star-power-node"),Team.sharded);
          for(var dest:new Tile[]{right,down}){
            if(!left.build.power.links.contains(dest.pos()))left.build.configured(null,dest.pos());
          }
        }
        for(var site:new Tile[]{left,right,down}){
          Draw.z(30);
          Draw.rect(site.block().region,site.build.x,site.build.y);
          site.build.draw();
        }
      }else if(frame>=3 && "power".equals(System.getProperty("tankPreview"))){
        Draw.proj(160,388,112,63);
        var reactor=world.tile(24,52);
        var relay=world.tile(31,52);
        if(frame==3){
          reactor.setBlock(content.block("starlight-corona-generator"),Team.sharded);
          relay.setBlock(content.block("starlight-star-power-node"),Team.sharded);
          relay.build.configured(null,reactor.pos());
          reactor.build.items.add(content.item("starlight-starcore"),2);
          reactor.build.liquids.add(content.liquid("starlight-lumina"),60);
        }
        for(int tick=0;tick<2;tick++){
          reactor.build.updateConsumption();
          reactor.build.updateTile();
        }
        Draw.z(30);
        reactor.build.draw();
        Draw.z(30);
        // PowerNode caches its base in the map layer. The build draws links only.
        Draw.rect(relay.block().region,relay.build.x,relay.build.y);
        relay.build.draw();
      }else if(frame>=3 && "storage-array".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,192,108);
        for(int i=0;i<3;i++){
          for(int k=0;k<2;k++){
            var block=content.block(k==0?"starlight-star-battery":"starlight-flare-battery");
            var cell=world.tile(125+i*9,30+k*9);
            if(frame==3)cell.setBlock(block,Team.sharded);
            var battery=cell.build;
            battery.x=32+i*64;
            battery.y=k==0?79:36;
            battery.power.status=i*.5f;
            Draw.z(30);
            battery.draw();
          }
        }
      }else if(frame==3 && "compact".equals(System.getProperty("tankPreview"))){
        Draw.proj(160,393,80,45);
        for(int i=0;i<2;i++){
          var tile=world.tile(23+4*i,52);
          tile.setBlock(content.block("starlight-compact-"+(i==0?"mender":"shield")),Team.sharded);
          tile.build.power.status=1;
          tile.build.updateConsumption();
          tile.build.updateTile();
          Draw.z(30);
          Draw.rect(tile.block().region,tile.build.x,tile.build.y);
          tile.build.draw();
        }
      }else if(frame==3 && "shield-edge".equals(System.getProperty("tankPreview"))){
        Draw.proj(160,396,96,54);
        var tile=world.tile(25,52);
        tile.setBlock(content.block("starlight-aegis-projector"),Team.sharded);
        var shield=(mindustry.world.blocks.defense.ForceProjector.ForceBuild)tile.build;
        shield.warmup=shield.efficiency=1f;
        shield.broken=false;
        shield.radscl=.18f;
        boolean animated=renderer.animateShields;
        renderer.animateShields=false;
        Draw.z(30);
        shield.draw();
        renderer.animateShields=animated;
      }else if(frame==3 && ("strike".equals(System.getProperty("tankPreview")) || "arcs".equals(System.getProperty("tankPreview")))){
        Draw.proj(0,0,128,72);
        for(int i=0;i<2;i++){
          var u=show[7+2*i];
          u.set(32+64*i,36);
          u.rotation=90;u.elevation=1;
          u.vel.set(0,u.type.speed);
          u.type.draw(u);
          if("arcs".equals(System.getProperty("tankPreview"))){
            var end=new arc.math.geom.Vec2(u.x+(i==0?-24:26),u.y-22);
            var color=mindustry.graphics.Pal.lancerLaser;
            Fx.chainLightning.render(17+i,color,4,Fx.chainLightning.lifetime,0,u.x,u.y,end);
            Fx.hitLancer.render(12+i,color,4,Fx.hitLancer.lifetime,0,end.x,end.y,null);
          }
        }
      }else if(frame==3 && "menu".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,128,72);
        int idx=0;
        for(String name:new String[]{"glint","duststorm","star-turret","gemini"}){
          var block=content.block("starlight-"+name);
          float center=16+32*idx;
          Draw.z(30);
          Draw.rect(block.uiIcon,center,59,20,20);
          Draw.rect(block.fullIcon,center,42,6,6);
          var tile=world.tile(18+4*idx,53);
          tile.setBlock(block,Team.sharded);
          tile.build.x=center;
          tile.build.y=14;
          if(tile.build instanceof mindustry.world.blocks.defense.turrets.Turret.TurretBuild gun)gun.rotation=50;
          tile.build.draw();
          idx++;
        }
      }else if(frame==3 && "starters".equals(System.getProperty("tankPreview"))){
        Draw.proj(144,372,96,54);
        int index=0;
        for(var block:new Block[]{Blocks.salvo,content.block("starlight-glint"),content.block("starlight-duststorm"),Blocks.scorch,
                                  Blocks.scatter,content.block("starlight-glint"),content.block("starlight-duststorm"),Blocks.duo}){
          var tile=world.tile(19+3*(index%4),51-3*(index/4));
          tile.setBlock(block,Team.sharded);
          var gun=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)tile.build;
          gun.rotation=index<4?90:35;
          Draw.z(30);
          gun.draw();
          index++;
        }
      }else if(frame>=3 && "cracker".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(140,30);
        if(frame==3){
          tile.setBlock(content.block("starlight-slag-cracker"),Team.sharded);
          tile.build.items.add(content.item("starlight-nova-slag"),12);
          tile.build.liquids.add(content.liquid("starlight-lumina"),24);
        }
        for(int i=0;i<4;i++){tile.build.power.status=1;tile.build.update();}
        Draw.proj(tile.build.x-24,tile.build.y-13.5f,48,27);
        Draw.z(mindustry.graphics.Layer.block);
        tile.build.draw();
      }else if(frame>=3 && "flare-alloy".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(140,30);
        var rig=world.tile(145,30);
        if(frame==3){
          tile.setBlock(content.block("starlight-flare-alloy-synthesizer"),Team.sharded);
          tile.build.liquids.add(content.liquid("starlight-lumina"),24);
          tile.build.items.add(Items.tungsten,8);
          tile.build.items.add(content.item("starlight-stellar-flare-ore"),8);
          tile.build.items.add(content.item("starlight-stardust"),12);
          for(int i=144;i<=147;i++)for(int j=29;j<=32;j++)world.tile(i,j).setOverlay(content.block("starlight-ore-stellar-flare-ore"));
          rig.setBlock(content.block("starlight-flare-drill"),Team.sharded);
          ((mindustry.world.blocks.production.Drill.DrillBuild)rig.build).warmup=1;
        }
        for(int i=0;i<2;i++){
          tile.build.power.status=1;tile.build.update();
          rig.build.power.status=1;rig.build.update();
        }
        Draw.proj(tile.build.x-20,tile.build.y-22.5f,80,45);
        Draw.z(mindustry.graphics.Layer.block);
        tile.build.draw();rig.build.draw();
      }else if(frame>=3 && "slag-drill".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(140,30);
        if(frame==3){
          for(int i=-1;i<2;i++)for(int j=-1;j<2;j++)world.tile(140+i,30+j).setOverlay(content.block("starlight-ore-stellar-flare-ore"));
          tile.setBlock(content.block("starlight-slag-drill"),Team.sharded);
          for(int i=0;i<260;i++){tile.build.power.status=1;tile.build.update();}
        }
        tile.build.power.status=1;
        tile.build.update();
        Draw.proj(tile.build.x-24,tile.build.y-13.5f,48,27);
        Draw.z(mindustry.graphics.Layer.block);
        tile.build.draw();
      }else if(frame>=3 && "tractor".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(140,30);
        if(frame==3){
          for(int i=0;i<2;i++)for(int j=0;j<2;j++)world.tile(140+i,30+j).setOverlay(Blocks.oreTungsten);
          tile.setBlock(content.block("starlight-tractor-drill"),Team.sharded);
          for(int i=0;i<260;i++){tile.build.power.status=1;tile.build.update();}
        }
        tile.build.power.status=1;
        tile.build.update();
        Draw.proj(tile.build.x-16,tile.build.y-9,32,18);
        Draw.z(mindustry.graphics.Layer.block);
        tile.build.draw();
      }else if(frame>=3 && "drill".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,60,33.75f);
        for(int k=0;k<3;k++){
          int tx=140+k*4;
          var tile=world.tile(tx,30);
          if(frame==3){
            var ore=content.block("starlight-ore-"+new String[]{"pyrite","graphite","solid-water"}[k]);
            for(int i=0;i<2;i++)for(int j=0;j<2;j++)world.tile(tx+i,30+j).setOverlay(ore);
            tile.setBlock(content.block("starlight-hydraulic-drill"),Team.sharded);
            for(int i=0;i<300;i++)tile.build.update();
            tile.build.x=10+20*k;tile.build.y=16.875f;
          }
          tile.build.update();
          Draw.z(mindustry.graphics.Layer.block);
          tile.build.draw();
        }
      }else if(frame==3 && "converter".equals(System.getProperty("tankPreview"))){
        var block=content.block("starlight-pyrite-converter");
        Draw.proj(0,0,32,18);
        Draw.z(mindustry.graphics.Layer.block);
        Draw.rect(block.fullIcon,6,9,8,8);
        for(int i=0;i<2;i++){
          var site=logisticsSite(140+i,30,block,0);
          site.x=17+8*i;site.y=9;
          if(i==1)site.handleItem(site,Items.copper);
          site.draw();
        }
      }else if(frame>=3 && "separator".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,40,22.5f);
        for(int k=0;k<2;k++){
          var tile=world.tile(140+k*5,30);
          if(frame==3){
            tile.setBlock(content.block("starlight-dust-separator"),Team.sharded);
            tile.build.items.add(content.item("starlight-cosmic-dust"),2);
            tile.build.x=10+20*k;tile.build.y=11.25f;
            var rig=(mindustry.world.blocks.production.Separator.SeparatorBuild)tile.build;
            while((arc.math.Mathf.randomSeed(rig.seed,0,4)==0)!=(k==1))rig.seed++;
          }
          tile.build.power.status=1;
          if(frame>3)for(int tick=0;tick<2;tick++)tile.build.update();
          Draw.z(mindustry.graphics.Layer.block);
          tile.build.draw();
        }
      }else if(frame>=3 && "solidifier".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(140,30);
        if(frame==3){
          tile.setBlock(content.block("starlight-water-solidifier"),Team.sharded);
          tile.build.liquids.add(Liquids.water,10);
        }
        Draw.proj(tile.build.x-16,tile.build.y-9,32,18);
        if(frame>3)for(int tick=0;tick<2;tick++)tile.build.update();
        Draw.z(mindustry.graphics.Layer.block);
        tile.build.draw();
      }else if(frame>=3 && "impellers".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,56,31.5f);
        Draw.z(mindustry.graphics.Layer.block);
        for(int i=0;i<2;i++){
          int tx=140+6*i;
          if(frame==3){
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)world.tile(tx+dx,30+dy).setFloor(Blocks.water.asFloor());
            var pump=logisticsSite(tx,30,fluid(i==0?"water-pump":"turbopump"),0);
            pump.updateProximity();
            pump.x=16+27*i;pump.y=15.75f;
          }
          var pump=world.tile(tx,30).build;
          pump.power.status=frame<81?1f:0f;
          for(int tick=0;tick<2;tick++){
            pump.updateConsumption();pump.updateTile();
            if(pump.liquids.get(Liquids.water)>pump.block.liquidCapacity*.65f)
              pump.liquids.set(Liquids.water,pump.block.liquidCapacity*.65f);
          }
          pump.draw();
        }
      }else if(frame==3 && "turbopump".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,48,27);
        Draw.z(mindustry.graphics.Layer.block);
        for(int i=0;i<2;i++){
          int tx=140+5*i;
          for(int dx=0;dx<2;dx++)for(int dy=0;dy<2;dy++)world.tile(tx+dx,30+dy).setFloor(Blocks.water.asFloor());
          var pump=logisticsSite(tx,30,fluid("turbopump"),0);
          pump.updateProximity();
          pump.power.status=i;
          for(int tick=0;tick<80;tick++){pump.updateConsumption();pump.updateTile();}
          pump.x=12+24*i;pump.y=13.5f;
          pump.draw();
        }
      }else if(frame==3 && "tanks".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,96,54);
        Draw.z(mindustry.graphics.Layer.block);
        for(int i=0;i<3;i++){
          for(int k=0;k<2;k++){
            var block=fluid(k==0?"liquid-container":"liquid-tank");
            var tank=logisticsSite(140+5*i,30+5*k,block,0);
            tank.x=22+28*i;tank.y=k==0?40:15;
            if(i!=0)tank.liquids.add(i==1?Liquids.water:content.liquid("starlight-lumina"),block.liquidCapacity);
            tank.draw();
          }
        }
        Draw.rect(fluid("pump").fullIcon,6,40);
        Draw.rect(fluid("pump").fullIcon,6,15);
      }else if(frame==3 && "plague-fluid".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,112,63);
        for(int row=0;row<2;row++){
          var pipe=(mindustry.world.blocks.liquid.Conduit)fluid(row==0?"conduit":"armored-conduit");
          for(int k=0;k<7;k++){
            int shape=Math.max(0,k-2);
            Draw.color(row==0?Liquids.water.color:content.liquid("starlight-lumina").color);
            Draw.rect(pipe.botRegions[shape],10+10*k,55-12*row,10,10);Draw.reset();
            Draw.rect(pipe.topRegions[shape],10+10*k,55-12*row,10,10);
          }
        }
        int col=0;
        for(String kind:new String[]{"pump","liquid-junction","liquid-bridge","liquid-router"}){
          Draw.rect(fluid(kind).fullIcon,87+12*(col%2),55-12*(col/2),10,10);
          col++;
        }
        for(int i=0;i<3;i++){
          var tank=logisticsSite(130+5*i,30,fluid("liquid-tank"),0);
          tank.x=16+i*27;tank.y=18;
          tank.liquids.add(Liquids.water,i*1200);
          tank.draw();
        }
        var small=logisticsSite(150,30,fluid("liquid-container"),0);
        small.x=96;small.y=18;
        small.liquids.add(content.liquid("starlight-lumina"),800);
        small.draw();
      }else if(frame==3 && "fluids".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,112,63);
        for(int row=0;row<2;row++){
          var pipe=(mindustry.world.blocks.liquid.Conduit)fluid(row==0?"conduit":"armored-conduit");
          for(int k=0;k<5;k++){
            Draw.color(.17f,.39f,.63f,1);Draw.rect(pipe.botRegions[k],11+14*k,51-14*row,11,11);Draw.reset();
            Draw.rect(pipe.topRegions[k],11+14*k,51-14*row,11,11);
          }
        }
        Draw.rect(content.item("starlight-cosmic-dust").fullIcon,92,45,26,26);
        int col=0;
        for(String kind:new String[]{"pump","turbopump","liquid-junction","liquid-bridge","liquid-router","liquid-container","liquid-tank"}){
          var block=fluid(kind);
          float size=block.size==1?11:14;
          Draw.rect(block.fullIcon,11+15*col++,15,size,size);
        }
      }else if(frame>=3 && "stack-belt".equals(System.getProperty("tankPreview"))){
        Draw.proj(988,219,96,54);
        var belt=content.block("starlight-gravity-stack-belt");
        int[][] path={{125,32,0},{126,32,0},{127,32,0},{128,32,0},{129,32,3},{129,31,3},{129,30,3},
          {129,29,0},{130,29,0},{131,29,0},{132,29,0},{133,29,0}};
        if(frame==3){
          for(var pt:path)logisticsSite(pt[0],pt[1],belt,pt[2]);
          logisticsSite(124,32,Blocks.itemSource,0);
          logisticsSite(134,29,Blocks.container,0);
        }
        var first=world.build(125,32);
        var source=world.build(124,32);
        for(int tick=0;tick<(frame==3?120:1);tick++){
          for(int i=0;i<4 && first.acceptItem(source,Items.tungsten);i++)first.handleItem(source,Items.tungsten);
          for(int i=path.length-1;i>=0;i--){
            var pt=path[i];
            world.build(pt[0],pt[1]).updateTile();
          }
          world.build(134,29).items.clear();
        }
        for(var pt:path){
          var part=world.build(pt[0],pt[1]);
          Draw.z(29);
          part.drawCached();
          part.draw();
        }
      }else if(frame>=3 && ("belt-turn".equals(System.getProperty("tankPreview")) || "armored-turn".equals(System.getProperty("tankPreview")))){
        Draw.proj(992,204,128,72);
        Time.time=frame-3;
        for(int row=0;row<2;row++){
          boolean armored="armored-turn".equals(System.getProperty("tankPreview"));
          var belt=content.block((row==0?"starlight-traction-":"starlight-gravity-")+(armored?"armored-belt":"belt"));
          int left=125+8*row;
          int[][] path={{0,7,0},{1,7,0},{2,7,0},{3,7,0},{4,7,3},{4,6,3},{4,5,3},{4,4,2},{3,4,2},{2,4,2},{1,4,3},{1,3,3},{1,2,3},{1,1,0},{2,1,0},{3,1,0},{4,1,0},{5,1,0},{6,1,0}};
          if(frame==3){
            for(var pt:path)logisticsSite(left+pt[0],26+pt[1],belt,pt[2]);
            logisticsSite(left-1,33,Blocks.itemSource,0);
            logisticsSite(left+2,31,belt,1);
            logisticsSite(left+2,32,belt,1);
          }
          for(int yy=31;yy<=32;yy++)world.tile(left+2,yy).build.draw();
          var src=world.tile(left-1,33).build;
          var first=world.tile(left,33).build;
          if((frame-3)%22==0 && first.acceptItem(src,Items.copper))first.handleItem(src,Items.copper);
          for(int pos=path.length-1;pos>=0;pos--){
            var pt=path[pos];
            var b=(Conveyor.ConveyorBuild)world.tile(left+pt[0],26+pt[1]).build;
            b.updateProximity();b.efficiency=1;b.updateTile();b.draw();
          }
        }
      }else if(frame==3 && "logistics".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,96,54);
        String[] kinds={"junction","bridge","router","sorter","inverted-sorter","overflow","underflow"};
        Block[] vanilla={Blocks.junction,Blocks.itemBridge,Blocks.router,Blocks.sorter,Blocks.invertedSorter,Blocks.overflowGate,Blocks.underflowGate};
        for(int row=0;row<3;row++)for(int col=0;col<7;col++){
          var block=row==0?vanilla[col]:content.block("starlight-"+(row==1?"traction-":"gravity-")+kinds[col]);
          if(block!=null)Draw.rect(block.fullIcon,12+12*col,45-12*row,9,9);
        }
        for(int row=0;row<3;row++){
          var block=(mindustry.world.blocks.distribution.ItemBridge)(row==0?Blocks.itemBridge:content.block(row==1?"starlight-traction-bridge":"starlight-gravity-bridge"));
          if(block==null)continue;
          float x=8+row*28;
          Draw.rect(block.bridgeRegion,x+12,8,20,6);
          for(int i=0;i<2;i++)Draw.rect(block.endRegion,x+4+16*i,8,i*180f);
          Draw.rect(block.arrowRegion,x+12,8);
        }
      }else if(frame==3 && "gravity-unloader".equals(System.getProperty("tankPreview"))){
        var part=(mindustry.world.blocks.storage.Unloader)content.block("starlight-gravity-unloader");
        var belt=(Conveyor)content.block("starlight-gravity-belt");
        check(part.region.found() && part.region.width==32 && part.centerRegion.found(),"unloader layers");
        Draw.proj(180,402,64,36);
        Draw.z(30);
        for(int x=23;x<=30;x++)Draw.rect(belt.regions[0][0],8*x,420);
        var choices=new mindustry.type.Item[]{null,content.item("starlight-stellar-flare-ore"),content.item("starlight-pyrite")};
        for(int i=0;i<3;i++){
          var tile=world.tile(24+i*2,52);
          tile.setBlock(part,Team.sharded);
          var gate=(mindustry.world.blocks.storage.Unloader.UnloaderBuild)tile.build;
          gate.y=420;
          gate.sortItem=choices[i];
          gate.draw();
        }
      }else if(frame>=3 && "flare-round".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(130,30);
        var turret=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block("starlight-star-turret");
        if(frame==3){
          tile.setBlock(turret,Team.sharded);
          var ore=content.item("starlight-stellar-flare-ore");
          var round=(mindustry.entities.bullet.BasicBulletType)turret.ammoTypes.get(ore);
          check(round.frontRegion.found() && round.backRegion.found() &&
            round.frontRegion.width==64 && round.backRegion.width==64,"flare projectile layers");
          tile.build.handleStack(ore,12,null);
          ((mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)tile.build).reloadCounter=turret.reload-1;
        }
        var gun=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)tile.build;
        gun.rotation=0;
        gun.control(mindustry.logic.LAccess.shoot,(gun.x+200)/8,gun.y/8,1,0);
        gun.updateConsumption();gun.updateTile();
        Draw.proj(gun.x-20,gun.y-45,160,90);
        Draw.z(30);
        gun.draw();
        for(var b:Groups.bullet.copy())if(b.owner==gun){
          b.update();
          Draw.z(100);
          b.draw();
        }
      }else if(frame>=3 && "arbalest".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(130,30);
        if(frame==3){
          tile.setBlock(content.block("starlight-arbalest"),Team.sharded);
          var gun=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)tile.build;
          for(int i=0;i<4;i++)UnitTypes.flare.spawn(Team.crux,gun.x+125+4*i,gun.y+9-6*i);
          state.teams.updateTeamStats();
          Groups.unit.updatePhysics();
          gun.rotation=0;
          gun.power.status=1;
          gun.items.add(content.item("starlight-stellar-flare-ore"),1);
          gun.reloadCounter=gun.block instanceof mindustry.world.blocks.defense.turrets.Turret t?t.reload:0;
          gun.control(mindustry.logic.LAccess.shoot,(gun.x+180)/8,gun.y/8,1,0);
          gun.update();
          check(gun.totalShots==4 && gun.items.total()==0,"arbalest one ore per volley");
        }
        Draw.proj(tile.build.x-24,tile.build.y-36,128,72);
        Draw.z(30);
        tile.build.draw();
        for(var b:Groups.bullet.copy())if(b.owner==tile.build){
          b.update();
          Draw.z(100);
          b.draw();
        }
      }else if(frame>=3 && "empty-arcs".equals(System.getProperty("tankPreview"))){
        Draw.proj(180,348,256,144);
        Core.camera.position.set(308,420);
        for(int i=0;i<2;i++){
          var tile=world.tile(26,56-8*i);
          var block=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-"+(i==0?"arclet":"fluxstorm"));
          if(frame==3){
            tile.setBlock(block,Team.sharded);
            var gun=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)tile.build;
            gun.rotation=0;
            gun.power.status=1;
            if(i==1)gun.liquids.add(content.liquid("starlight-lumina"),15);
            gun.reloadCounter=block.reload;
            float aim=gun.x+(i==0?145:200);
            gun.control(mindustry.logic.LAccess.shoot,aim/8,gun.y/8,1,0);
            gun.update();
            check(gun.totalShots==1,"empty fire "+block);
            emptyArcs[i]=Groups.effect.find(f->f.data instanceof arc.math.geom.Vec2 end &&
                end.within(aim,gun.y,1) && Math.abs(f.x-gun.x-block.shootY)<1);
            check(emptyArcs[i]!=null,"no discharge "+block);
            Log.info("PASS EMPTY ARC @",block);
          }
          Draw.z(30);
          tile.build.draw();
          var fx=emptyArcs[i];
          if(frame-3<fx.lifetime)fx.effect.render(fx.id,fx.color,frame-3,fx.lifetime,fx.rotation,fx.x,fx.y,fx.data);
        }
      }else if(frame>=3 && "dust-wave".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(30,30);
        var gun=(mindustry.world.blocks.defense.turrets.ItemTurret)content.block("starlight-duststorm");
        if(frame==3){
          tile.setBlock(gun,Team.sharded);
          ((mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)tile.build).rotation=0;
          dustSeed=gun.ammoTypes.values().next().create(tile.build,Team.sharded,tile.build.x+7,tile.build.y,0).id;
        }
        Draw.proj(tile.build.x-15,tile.build.y-54,192,108);
        Draw.z(30);
        tile.build.draw();
        for(var b:Groups.bullet.copy())if(b.owner==tile.build){
          b.update();
          Draw.z(100);
          if(b.isAdded())b.draw();
        }
        var wave=gun.ammoTypes.values().next();
        float elapsed=frame-2-wave.lifetime;
        var tail=wave.despawnEffect;
        if(elapsed>=0 && elapsed<tail.lifetime){
          tail.render(dustSeed,arc.graphics.Color.white,elapsed,tail.lifetime,0,
              tile.build.x+wave.rangeOverride,tile.build.y,dustSeed);
        }
      }else if(frame>=3 && "projectors".equals(System.getProperty("tankPreview"))){
        Draw.proj(164,390,64,36);
        var left=world.tile(22,50);
        var right=world.tile(26,51);
        if(frame==3){
          left.setBlock(content.block("starlight-star-mender"),Team.sharded);
          right.setBlock(content.block("starlight-aegis-projector"),Team.sharded);
        }
        var node=(mindustry.world.blocks.defense.MendProjector.MendBuild)left.build;
        var dome=(mindustry.world.blocks.defense.ForceProjector.ForceBuild)right.build;
        check(((mindustry.world.blocks.defense.MendProjector)node.block).topRegion.found() &&
          ((mindustry.world.blocks.defense.ForceProjector)dome.block).topRegion.found(),"projector masks");
        node.heat=frame==3?0:1;
        dome.buildup=frame==3?0:1800;
        dome.broken=true;
        Draw.z(30);
        node.drawCached();
        node.draw();
        Draw.reset();
        dome.draw();
      }else if(frame==3 && "buildings".equals(System.getProperty("tankPreview"))){
        Draw.proj(156,368,128,72);
        int index=0;
        for(String name:new String[]{"aegis-projector","stellar-forge","star-smelter","star-refinery",
                                     "star-mender","star-battery","stardust-collector","stardust-generator"}){
          var tile=world.tile(21+4*(index%4),52-4*(index/4));
          tile.setBlock(content.block("starlight-"+name),Team.sharded);
          tile.build.x=172+32*(index%4);
          tile.build.y=420-32*(index/4);
          Draw.reset();
          Draw.z(30);
          if(name.equals("star-mender")) Draw.rect(tile.block().region,tile.build.x,tile.build.y);
          else tile.build.draw();
          index++;
        }
      }else if(frame==3 && "turret-edges".equals(System.getProperty("tankPreview"))){
        Draw.proj(160,400,104,58.5f);
        int pos=23;
        for(String name:new String[]{"star-turret","gemini"}){
          var tile=world.tile(pos,53);
          tile.setBlock(content.block("starlight-"+name),Team.sharded);
          Draw.z(30);
          tile.build.draw();
          pos+=7;
        }
      }else if(frame>=3 && "foundries".equals(System.getProperty("tankPreview"))){
        Draw.proj(160,360,256,144);
        int x=20;
        for(int tier=1;tier<=5;tier++){
          var bay=factory(tier);
          x+=bay.size/2+1;
          var tile=world.tile(x,54);
          if(frame==3)tile.setBlock(bay,Team.sharded);
          var rig=(UnitFactoryBuild)tile.build;
          if(frame==4){
            rig.currentPlan=0;
            var plan=bay.plans.first();
            rig.progress=plan.time*.4f;
            for(var cost:plan.requirements)rig.items.add(cost.item,cost.amount);
            if(tier>=4)rig.handleLiquid(rig,content.liquid("starlight-lumina"),bay.liquidCapacity);
          }
          rig.power.status=frame<61?1:0;
          for(int step=0;step<2;step++){
            rig.updateConsumption();
            rig.updateTile();
          }
          Draw.z(30);
          rig.draw();
          x+=bay.size/2+2;
        }
      }else if(frame>=3 && "laser".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,164,92.25f);
        Unit u=show[12];
        float tick=frame-3;
        u.set(35+tick*.60f,46);
        u.rotation=arc.math.Mathf.sin(tick/17f)*24;
        var legs=(Mechc)u;
        legs.baseRotation(0);
        legs.walkTime(tick*.6f);
        for(var pod:u.mounts)if(pod.weapon.rotate){
          var w=pod.weapon;
          pod.rotation=Math.signum(w.x)*14-u.rotation*.6f;
          float phase=(tick+(w.x<0?w.reload/2:0))%w.reload;
          pod.charging=phase<w.shoot.firstShotDelay;
          pod.charge=pod.charging?phase/w.shoot.firstShotDelay:0;
          pod.recoil=0;
        }
        // Observe the actual weapon render, including the temporary gait offset.
        var fx=Fx.lancerLaserCharge;
        var original=fx.renderer;
        int[] draws={0};
        fx.renderer=chargeFx->{
          for(var pod:u.mounts)if(pod.weapon.rotate && pod.charging){
            var w=pod.weapon;
            var muzzle=new arc.math.geom.Vec2(w.x,w.y).rotate(u.rotation-90).add(u.x,u.y)
              .add(new arc.math.geom.Vec2(w.shootX,w.shootY).rotate(u.rotation+pod.rotation-90));
            check(muzzle.dst(chargeFx.x,chargeFx.y)<.02f && Math.abs(chargeFx.fin()-pod.charge)<.001f,"moving charge "+frame);
          }
          draws[0]++;
          original.get(chargeFx);
        };
        try{u.type.draw(u);}finally{fx.renderer=original;}
        check(draws[0]==1,"one active shoulder "+frame);
        if(frame==110)Log.info("PASS MOVING CHARGE");
        for(var pod:u.mounts)if(pod.weapon.rotate && !pod.charging){
          var w=pod.weapon;var type=w.bullet;
          float elapsed=(tick+(w.x<0?w.reload/2:0))%w.reload-w.shoot.firstShotDelay;
          if(elapsed>=type.lifetime)continue;
          float ang=u.rotation+pod.rotation;
          float x=u.x+arc.math.Angles.trnsx(u.rotation-90,w.x,w.y)+arc.math.Angles.trnsx(ang,w.shootY);
          float y=u.y+arc.math.Angles.trnsy(u.rotation-90,w.x,w.y)+arc.math.Angles.trnsy(ang,w.shootY);
          Draw.z(mindustry.graphics.Layer.bullet);
          var shot=previewShell;
          shot.type=type;shot.lifetime=type.lifetime;shot.time=elapsed;
          shot.set(x,y);shot.rotation(ang);shot.fdata=type.range;
          type.draw(shot);
        }
      }else if(frame>=3 && "edges".equals(System.getProperty("tankPreview"))){
        // Equal zoom and rotation for comparing antialiasing at oblique angles.
        Draw.proj(0,0,124,69.75f);
        Draw.color(.51f,.46f,.44f,1);Fill.rect(62,35,124,70);Draw.reset();
        for(int i=0;i<2;i++){
          Unit u=i==0?show[12]:UnitTypes.reign.create(Team.sharded);
          u.set(31+i*62,35);
          u.rotation=107+7*(frame-3);
          ((Mechc)u).baseRotation(u.rotation);
          u.type.draw(u);
        }
      }else if(frame>=3 && "mech".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,192,108);
        var refs=new mindustry.type.UnitType[]{UnitTypes.fortress,UnitTypes.scepter,UnitTypes.reign};
        for(int i=0;i<3;i++)for(int row=0;row<2;row++){
          Unit u=row==0?show[4+i*4]:refs[i].create(Team.sharded);
          u.set(30+i*62,27+row*54);
          u.rotation=90;
          var mech=(Mechc)u;
          mech.baseRotation(frame>=8?135:90);
          mech.walkTime((frame-3)*u.type.mechStride*.5f);
          if(frame==3)for(var w:u.type.weapons)Log.info("MECH @ @ xy @ @ shoot @ rotate @ stride @",u.type,w.name,w.x,w.y,w.shootY,w.rotate,u.type.mechStride);
          u.type.draw(u);
        }
      }else if(frame>=3 && "impact".equals(System.getProperty("tankPreview")) && show[14]!=null){
        drawImpact(show[14]);
      }else if(frame>=3 && sampleTank!=null && Boolean.getBoolean("tankPreview")){
        Draw.proj(0,0,200,112.5f);
        for(Unit u:new Unit[]{sampleTank,referenceTank}){
          u.set(u==sampleTank?50:150,56);
          for(int tick=0;tick<2;tick++) u.movePref(new arc.math.geom.Vec2().trns(38,u.type.speed));
          ((Tankc)u).treadTime((frame-3)*u.type.speed*4f);
          u.type.draw(u);
        }
        check(sampleTank.rotation==referenceTank.rotation && sampleTank.vel.epsilonEquals(referenceTank.vel,.0001f),"saved drive");
      }else if(mechArt){
        Draw.proj(0,0,142,79.875f);
        for(int i=0;i<3;i++){
          Unit u=show[4+i*4];
          if(frame==3){
            var effect=content.statusEffect("starlight-pollution");
            u.set(500,500);u.apply(effect,600f);u.update();
            check(u.hasEffect(effect),"infected mech "+i);
          }
          u.set(20+i*46,40);u.rotation=90;
          Mechc walking=(Mechc)u;
          walking.baseRotation(frame==2?132:90);
          walking.walkTime((frame%3)*u.type.mechStride*.5f);
          for(var mount:u.mounts){
            mount.rotation=mount.weapon.rotate && frame==2?35:0;
            mount.heat=mount.recoil=frame==1 && mount.weapon.x>0?1f:0f;
            mount.charging=frame==2 && mount.weapon.rotate;
            mount.charge=mount.charging?.72f:0f;
          }
          Draw.z(75);u.type.draw(u);
        }
        if(frame==3)Log.info("PASS MECH ART");
      }else if(tankArt){
        Draw.proj(0,0,180,101.25f);
        int[] ids={1,3,7,11,15},xs={13,35,64,102,150};
        for(int i=0;i<ids.length;i++){
          Unit u=show[ids[i]-1];
          if(frame==3){
            u.apply(content.statusEffect("starlight-pollution"),600f);
            u.update();
          }
          u.set(xs[i],40);
          u.rotation=90;
          ((Tankc)u).treadTime(frame*3);
          var main=u.mounts[0];
          main.rotation=frame==1?27:0;
          main.charging=frame==1;
          main.charge=frame==1?.8f:0;
          main.recoil=frame==2?.87f:0;
          Draw.z(75);
          u.type.draw(u);
        }
      }else if(frame>=3 && Boolean.getBoolean("tankPreview") && show[14]!=null){
        Draw.proj(0,0,210,118.125f);
        int[] xs={15,41,75,119,176}, ids={1,3,7,11,15};
        for(int i=0;i<5;i++){
          Unit u=show[ids[i]-1];
          u.set(xs[i],49);
          ((Tankc)u).treadTime((frame-3)*u.type.speed*2f);
          var main=u.mounts[0];
          // Half-speed preview with the actual charge, burst and return timings.
          float tick=((frame-3)%208)*.5f;
          float aim=arc.math.Mathf.clamp(tick/9f)-arc.math.Mathf.clamp((tick-95f)/9f);
          main.rotation=-18f*(1f-aim*aim*(3f-2f*aim));
          float elapsed=tick-8f, delay=main.weapon.shoot.firstShotDelay;
          main.charging=elapsed>=0 && elapsed<delay;
          main.charge=main.charging?elapsed/delay:0;
          float since=elapsed-delay;
          if(since>=0 && main.weapon.shoot.shotDelay>0){
            float gap=main.weapon.shoot.shotDelay;
            since-=gap*Math.min((int)(since/gap),main.weapon.shoot.shots-1);
          }
          main.recoil=main.heat=since<0?0:arc.math.Mathf.clamp(1f-since/main.weapon.recoilTime);
          u.type.draw(u);
        }
      }else if(frame>=3 && "pollution".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,352,198);
        Draw.color(.23f,.23f,.29f,1);Fill.rect(176,99,352,198);Draw.reset();
        var effect=content.statusEffect("starlight-pollution");
        check(effect!=null && effect.fullIcon.found(),"pollution status");
        for(int i=0;i<15;i++){
          Unit u=show[i];
          int model=i+1;
          var type=u.type;
          if(frame==3){
            check(!u.hasEffect(effect),"clean "+model);
            check(Core.atlas.find(type.name+"-blighted").found(),"body "+model);
            if(u instanceof Mechc)for(String s:new String[]{"-leg","-base"})
              check(Core.atlas.find(type.name+s+"-blighted").found(),"mech "+model+s);
            for(var gun:type.weapons)check(Core.atlas.find(gun.name+"-blighted").found(),"gun "+gun.name);
            if(u instanceof Tankc)for(String s:new String[]{"-armor","-deck","-fin"})
              check(Core.atlas.find(u.mounts[0].weapon.name+s+"-blighted").found(),"tank "+model+s);
            u.set(500,500);
            u.apply(effect,60f);
            u.update();
            check(u.hasEffect(effect) && u.speedMultiplier==.5f && u.damageMultiplier==.5f && u.healthMultiplier==.5f,"infected "+model);
            u.unapply(effect);
            u.update();
            check(!u.hasEffect(effect),"clean again "+model);
          }
          if(frame==4){
            type=content.unit(type.name+"-blighted");
            u=show[i]=type.create(Team.sharded);
            u.set(500,500);u.apply(effect,600f);u.update();
            check(u.damageMultiplier==1f && u.speedMultiplier==1f,"double penalty "+model);
          }
          if(frame>3)check(u.hasEffect(effect),"skin "+model);
          int[] order={0,1,5,6,10,2,3,4,7,12,8,9,11,13,14};
          int index=order[i];
          u.set(35.2f+index%5*70.4f,168-index/5*63-(u instanceof Tankc?6:0));
          u.rotation=90;
          if(u instanceof Mechc m1)m1.baseRotation(90);
          for(var mount:u.mounts){mount.rotation=0;mount.recoil=0;mount.heat=0;}
          var original=type.region;var leg=type.legRegion;var weapon=u.mounts[0].weapon.region;
          Draw.z(75);
          type.draw(u);
          check(original==type.region && leg==type.legRegion && weapon==u.mounts[0].weapon.region,"skin leaked "+model);
        }
        if(frame==5)Log.info("PASS POLLUTION 15");
        if(frame>=49){
          Draw.flush();
          Draw.proj(0,0,180,101.25f);
          Draw.z(4);
          Draw.color(.23f,.23f,.29f,1);Fill.rect(90,50.625f,180,102);Draw.reset();
          for(int n=0;n<3;n++){
            Unit u=show[n+12];
            u.set(30+60*n,52-(n==2?6:0));
            float turn=arc.math.Mathf.sin((frame-49)*.146f)*12f;
            u.rotation=90+turn;
            if(u instanceof Mechc mech){mech.baseRotation(90);mech.walkTime((frame-49)*.7f);}
            if(u instanceof Tankc tank){tank.treadTime((frame-49)*.7f);u.mounts[0].rotation=-turn*2;}
            Draw.z(75);
            u.type.draw(u);
          }
        }
      }else if(frame>=3 && "all-edges".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,360,202.5f);
        Draw.color(.42f,.38f,.37f,1);Fill.rect(180,101.25f,360,203);Draw.reset();
        for(int i=0;i<15;i++){
          Unit u=show[i];
          u.rotation=107+7*(frame-3);
          if(u instanceof Mechc mech)mech.baseRotation(u.rotation);
          u.set(36+i%5*72,169-i/5*67-(u instanceof Tankc ? 8 : 0));
          Draw.z(75);
          u.type.draw(u);
        }
      }else if(frame>=3 && "lumen".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,288,162);
        var crystal=content.item("starlight-stardust");
        var alloy=content.item("starlight-staralloy");
        for(int i=0;i<2;i++){
          var item=i==0?crystal:alloy;
          float x=84+i*120;
          Draw.rect(item.fullIcon,x,99,98,98);
          Draw.rect(item.uiIcon,x-10,30,16,16);
          Draw.rect(item.uiIcon,x+10,30,8,8);
        }
        if(frame==3)Log.info("PASS LUMEN @ @ @ @",crystal.localizedName,alloy.localizedName,
          content.liquid("starlight-lumina").localizedName,content.block("starlight-star-smelter").localizedName);
      }else if(frame>=3 && "strikes".equals(System.getProperty("tankPreview"))){
        boolean solar=frame>=37;
        int age=frame-(solar?37:3);
        var tile=world.tile(90,100);
        if(age==0)tile.setBlock(content.block(solar?"starlight-sundrop":"starlight-daybreak"),Team.sharded);
        var gun=(mindustry.world.blocks.defense.turrets.PowerTurret.PowerTurretBuild)tile.build;
        float x=gun.x+262,y=gun.y;
        Draw.proj(gun.x-65,y-69,480,270);
        Core.camera.position.set(x,y);
        if(age==0){
          gun.rotation=0;
          var type=gun.peekAmmo();
          float offset=((mindustry.world.blocks.defense.turrets.Turret)gun.block).shootY;
          type.create(gun,gun.team,gun.x+offset,y,0,-1,1,1,null,null,x,y);
        }
        Draw.z(40);gun.draw();
        for(var shot:Groups.bullet.copy())if(shot.owner==gun){
          if(age>0)shot.update();
          if(shot.isAdded())shot.draw();
        }
        if(solar && age>=90){
          var burst=(mindustry.entities.Effect)Reflect.get(gun.peekAmmo(),"solarBurst");
          var live=Groups.effect.find(v->v.effect==burst && v.x==x && v.y==y);
          check(live!=null,"no solar impact");
          live.time=age-90;
          live.draw();
        }
      }else if(frame>=3 && "props".equals(System.getProperty("tankPreview"))){
        String[] ids="ember-vent twin-vent rift-vent plum-orb halo-orb bud-orb star-colony blister-clump cup-cluster quill-fan shale sandstone cyst-stone vein-stone crystal-spur".split(" ");
        Draw.proj(0,0,112,63);
        Draw.z(0);Draw.color(.18f,.16f,.23f,1);Fill.rect(56,31.5f,112,63);Draw.reset();
        for(int i=0;i<ids.length;i++){
          var prop=content.block("starlight-astral-prop-"+ids[i]);
          Draw.z(32);
          Draw.rect(prop.region,16+20*(i%5),51.5f-20*(i/5));
        }
      }else if(frame>=3 && System.getProperty("tankPreview","").startsWith("field-wall")){
        Draw.proj(668,770.75f,104,58.5f);
        Draw.z(0);Draw.color(.16f,.17f,.22f,1);Fill.rect(720,800,104,58.5f);Draw.reset();
        boolean animated=renderer.animateShields;
        renderer.animateShields="field-wall".equals(System.getProperty("tankPreview"));
        if(renderer.animateShields){
          renderer.effectBuffer.resize(Core.graphics.getWidth(),Core.graphics.getHeight());
          Draw.drawRange(mindustry.graphics.Layer.shields,1f,
            ()->renderer.effectBuffer.begin(arc.graphics.Color.clear),
            ()->{renderer.effectBuffer.end();renderer.effectBuffer.blit(mindustry.graphics.Shaders.shield);});
        }
        for(int y=98;y<=102;y++)for(int x=86;x<=94;x++){
          if(y==100)continue;
          var t=world.tile(x,y);
          if(frame==3)t.setBlock(content.block("starlight-field-wall"),Team.sharded);
          t.build.power.status=y>100?1:0;
        }
        for(int y=98;y<=102;y++)for(int x=86;x<=94;x++){
          if(y==100)continue;
          var wall=world.build(x,y);
          Draw.z(30);wall.drawCached();wall.draw();wall.drawStatus();
        }
        renderer.animateShields=animated;
      }else if(frame>=3 && "cascade".equals(System.getProperty("tankPreview"))){
        var tile=world.tile(90,100);
        if(frame==3)tile.setBlock(content.block("starlight-cascade"),Team.sharded);
        var gun=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)tile.build;
        Draw.proj(gun.x-45,gun.y-44,288,162);
        if(frame==3){
          gun.items.add(content.item("starlight-nova-slag"),6);
          gun.liquids.add(content.liquid("starlight-lumina"),12);
          gun.target=UnitTypes.dagger.spawn(Team.crux,gun.x+176,gun.y+6);
          gun.rotation=gun.angleTo(gun.target);
          gun.reloadCounter=117;
          state.teams.updateTeamStats();Groups.unit.updatePhysics();
        }
        var prior=Time.getRuns();
        double clock=Time.getInternalTime();
        Time.setRuns(cascadeRuns);
        try{
          for(var shot:Groups.bullet.copy())if(shot.owner==gun){
            float tx=shot.aimX,ty=shot.aimY;
            shot.update();
            if(!shot.isAdded()){
              check(shot.within(tx,ty,.02f),"missed cascade landing");
              landings.add(new Landing(frame,tx,ty));
            }
          }
          gun.power.status=1;
          gun.control(mindustry.logic.LAccess.shoot,(gun.x+176)/8f,(gun.y+6)/8f,1,0);
          Time.update();
          gun.update();
          Draw.z(40);gun.draw();
          Draw.z(45);
          Draw.rect(UnitTypes.dagger.fullIcon,gun.x+176,gun.y+6,90);
          for(var impact:landings){
            int t=frame-impact.frame();
            if(t<Fx.blastExplosion.lifetime)
              Fx.blastExplosion.render(impact.frame(),arc.graphics.Color.orange,t,Fx.blastExplosion.lifetime,0,impact.x(),impact.y(),null);
          }
          if(frame==80){
            check(landings.size==6,"expected six landings, got "+landings.size);
            Log.info("PASS CASCADE LANDINGS 6");
          }
          Draw.z(110);
          for(var shot:Groups.bullet.copy())if(shot.owner==gun)shot.draw();
        }finally{Time.setRuns(prior);Time.setInternalTime(clock);}
      }else if(frame>=3 && "mat-saws".equals(System.getProperty("tankPreview"))){
        Draw.proj(152,197,176,99);
        var sawSite=world.tile(30,30);
        var plots=new Tile[]{sawSite.nearby(-7,-3),sawSite.nearby(1,5),sawSite.nearby(8,-2)};
        if(frame==3){
          sawSite.setBlock(content.block("starlight-mat-harvester"),Team.sharded);
          for(var target:plots)target.setBlock(content.block("starlight-cultivated-mat"),Team.sharded);
        }
        float oldSawDelta=Time.delta;
        Time.delta=1f;
        Draw.z(30);
        for(var target:plots)if(target.build!=null)target.build.draw();
        sawSite.build.power.status=1;
        sawSite.build.update();
        sawSite.build.draw();
        Time.delta=oldSawDelta;
      }else if(frame>=3 && "culture".equals(System.getProperty("tankPreview"))){
        var bed=world.tile(30,30);
        var crop=content.block("starlight-cultivated-mat");
        Draw.proj(211.5f,217.5f,80f,45f);
        Time.time=1000+(frame-3)*2;
        Time.delta=1;
        if(frame==3){
          bed.setBlock(content.block("starlight-culture-bed"),Team.sharded);
          bed.build.items.add(content.item("starlight-dormant-spore"),3);
          bed.build.items.add(content.item("starlight-cosmic-dust"),12);
          bed.build.liquids.add(Liquids.water,36);
          for(int dx=2;dx<=4;dx++)for(int dy=-1;dy<=1;dy++){
            if(dx!=3 || dy!=0)bed.nearby(dx,dy).setBlock(crop,Team.sharded);
          }
          bed.nearby(5,2).setBlock(crop,Team.sharded);
        }
        for(int i=0;i<2;i++){bed.build.power.status=1;bed.build.update();}
        Draw.z(30);
        for(int dx=-3;dx<=5;dx++)for(int dy=-2;dy<=2;dy++){
          var t=bed.nearby(dx,dy);
          if(t.block()==crop)t.build.draw();
        }
        Draw.z(31);
        bed.build.draw();
      }else if(frame>=3 && "myco-pair".equals(System.getProperty("tankPreview"))){
        Draw.proj(226,224.25f,56,31.5f);
        float savedDelta=Time.delta;
        Time.delta=1f;
        for(int i=0;i<2;i++){
          var site=world.tile(30+6*i,30);
          if(frame==3){
            site.setBlock(content.block(i==0?"starlight-purge-mixer":"starlight-sap-extractor"),Team.sharded);
            for(var c:site.block().consumers){
              if(c instanceof mindustry.world.consumers.ConsumeItems in)
                for(var req:in.items)site.build.items.add(req.item,req.amount*2);
              if(c instanceof mindustry.world.consumers.ConsumeLiquid liq)
                site.build.liquids.add(liq.liquid,liq.amount*240);
            }
          }
          var part=site.build;
          part.x=240+28*i;part.y=240;
          for(int n=0;n<2;n++){part.power.status=1;part.update();}
          Draw.z(30);part.draw();
        }
        Time.delta=savedDelta;
      }else if(frame>=3 && "sap-press".equals(System.getProperty("tankPreview"))){
        Draw.proj(216,226.5f,48,27);
        var press=world.tile(30,30);
        if(frame==3){
          press.setBlock(content.block("starlight-sap-extractor"),Team.sharded);
          press.build.items.add(content.item("starlight-fungal-mass"),6);
        }
        float beforeDelta=Time.delta;
        Time.delta=1f;
        for(int n=0;n<2;n++){press.build.power.status=1;press.build.update();}
        Draw.z(30);press.build.draw();
        Time.delta=beforeDelta;
      }else if(frame>=3 && "spore-life".equals(System.getProperty("tankPreview"))){
        Draw.proj(214,224.25f,56,31.5f);
        float savedTime=Time.time,savedDelta=Time.delta;
        Time.time=(frame-3)*2f; Time.delta=1;
        for(int i=0;i<2;i++){
          var loc=world.tile(30+i*6,30);
          if(frame==3){
            loc.setBlock(content.block("starlight-"+mycoLine[i]),Team.sharded);
            for(var c:loc.block().consumers)if(c instanceof mindustry.world.consumers.ConsumeItems in)
              for(var req:in.items)loc.build.items.add(req.item,req.amount);
          }
          var part=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)loc.build;
          if(i==1){
            for(int tick=0;tick<2;tick++){part.power.status=1;part.update();}
          }else{
            part.progress=((frame-3)%60)/60f;part.warmup=1;
          }
          part.x=i==0?228:254;part.y=240;
          Draw.z(30);part.draw();
        }
        Time.time=savedTime;Time.delta=savedDelta;
      }else if(frame>=3 && "myco".equals(System.getProperty("tankPreview"))){
        Draw.proj(100,100,164,92.25f);
        for(int i=0;i<mycoLine.length;i++){
          var loc=world.tile(22+i*6,28);
          if(frame==3)loc.setBlock(content.block("starlight-"+mycoLine[i]),Team.sharded);
          var part=loc.build;
          part.x=i<6?117+i*26:120+(i-6)*31;
          part.y=i<6?165:127;
          if(part instanceof mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild maker){
              maker.progress=((frame-3)%60)/60f;maker.warmup=1f;
          }
          if(i==8){
              part.items.set(content.item("starlight-fungal-mass"),12);
              part.liquids.set(Liquids.water,30);part.power.status=1;part.update();part.update();
          }
          if(i==9){part.health=500;part.drawCached();}
          if(i==10){
              part.liquids.set(content.liquid("starlight-purge-fluid"),20);
              part.power.status=1;part.update();part.update();
          }
          Draw.z(30);part.draw();
        }
      }else if(frame>=3 && "miasma-art".equals(System.getProperty("tankPreview"))){
        var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-miasma");
        var sap=content.liquid("starlight-eclipse-sap");
        Draw.z(30);
        if(frame<6){
          // Inventory, dry, coolant only, full, mixed, and a rotated hot head.
          Draw.proj(180,184,144,81);
          Draw.rect(gun.fullIcon,204,244,32,32);
          for(int i=1;i<=5;i++){
            var t=world.tile(25+i%3*6,i<3?30:25);
            if(frame==3){
              t.setBlock(gun,Team.sharded);
              if(i>=3)t.build.liquids.add(sap,gun.liquidCapacity);
              if(i==2 || i==4)t.build.liquids.add(Liquids.water,120);
            }
            var mistHead=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)t.build;
            mistHead.rotation=i==5?34:90;
            mistHead.heat=i==5?1:0;
            mistHead.draw();
          }
        }else{
          var t=world.tile(30,30);
          Draw.proj(220,208,128,72);
          if(frame==6){
            t.setBlock(gun,Team.sharded);
            t.build.liquids.add(sap,180);
          }
          var mistHead=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)t.build;
          mistHead.rotation=90f*(1f-arc.math.Interp.smooth.apply(arc.math.Mathf.clamp((frame-6)/30f)));
          if(frame==40){
            mistHead.useAmmo();
            gun.shootType.create(mistHead,mistHead.team,mistHead.x+gun.shootY,mistHead.y,0f);
          }
          mistHead.heat=frame<40?0f:arc.math.Mathf.clamp(1f-(frame-40)/gun.cooldownTime);
          mistHead.draw();
          var cloud=Groups.bullet.find(b->b.owner==mistHead);
          if(cloud!=null){
            cloud.update();
            if(cloud.isAdded()){Draw.z(110);cloud.type.draw(cloud);}
          }
        }
      }else if(frame>=3 && "hypha-wall".equals(System.getProperty("tankPreview"))){
        Draw.proj(180,180,128,72);
        String[] layout={"#  ###########","             #","#######   #  #","#######  ### #","#######   #  #","          #  #","##############"};
        var hypha=content.block("starlight-hypha-wall");
        if(frame==3){
          for(int row=0;row<layout.length;row++)for(int col=0;col<layout[row].length();col++){
            if(layout[row].charAt(col)=='#')world.tile(24+col,30-row).setBlock(hypha,Team.sharded);
          }
          world.tile(27,27).build.damage(120f);
        }
        float originalTime=Time.time;
        Time.time=frame*3f;
        for(int row=0;row<layout.length;row++)for(int col=0;col<layout[row].length();col++){
          var section=world.tile(24+col,30-row).build;
          if(section!=null && section.block==hypha){
            Draw.z(30);section.drawCached();section.draw();
          }
        }
        Time.time=originalTime;
      }else if(frame>=3 && "tungun".equals(System.getProperty("tankPreview"))){
        drawTungstenGuns();
      }else if(frame>=3 && ("miasma".equals(System.getProperty("tankPreview")) || "purge".equals(System.getProperty("tankPreview")))){
        boolean purging="purge".equals(System.getProperty("tankPreview"));
        var loc=world.tile(30,30);
        var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block(purging?"starlight-purge-mist":"starlight-miasma");
        int age=(frame-3)*2;
        if(frame==3){
          loc.setBlock(gun,Team.sharded);
          if(purging){
            String[] patch={"  ###     ##"," ######    #","########    ","#####  ##   "," ###    ### ","   ##    #  "};
            for(int row=0;row<patch.length;row++)for(int col=0;col<patch[row].length();col++)
              if(patch[row].charAt(col)=='#')world.tile(89+col,33-row).setBlock(content.block("starlight-blight-mat"),Team.crux);
          }
          loc.build.liquids.add(content.liquid(purging?"starlight-purge-fluid":"starlight-eclipse-sap"),120);
        }
        var miasma=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)loc.build;
        miasma.rotation=0;
        if(frame==3){
          miasma.useAmmo();
          gun.shootType.create(miasma,miasma.team,miasma.x+gun.shootY,miasma.y,0f);
        }
        var cloud=Groups.bullet.find(b->b.owner==miasma);
        if(cloud!=null){
          float mistDelta=Time.delta;
          Time.delta=1f;
          if(frame>3)for(int t=0;t<2 && cloud.isAdded();t++)cloud.update();
          Time.delta=mistDelta;
          mistX=cloud.x;
        }
        float eye=Math.max(miasma.x+52,mistX), width=(purging?260:208)+60*arc.math.Interp.smooth.apply(arc.math.Mathf.clamp((age-gun.shootType.lifetime+63)/130f));
        Draw.proj(eye-width/2,miasma.y-width*9/32,width,width*9/16);
        Draw.z(20);
        Draw.color(arc.graphics.Color.lightGray,.09f);
        Lines.stroke(.18f);
        for(int i=-9;i<125;i+=2)Lines.line(miasma.x+8*i,miasma.y-90,miasma.x+8*i,miasma.y+90);
        for(int i=-9;i<=9;i+=2)Lines.line(miasma.x-80,miasma.y+8*i,miasma.x+1100,miasma.y+8*i);
        Draw.color(mindustry.graphics.Pal.accent,.38f);
        Lines.stroke(.45f);
        Lines.circle(miasma.x,miasma.y,gun.range);
        Draw.reset();
        if(purging)for(int x=89;x<=100;x++)for(int y=28;y<=33;y++){
          var patch=world.build(x,y);
          if(patch!=null){Draw.z(25);patch.draw();}
        }
        miasma.heat=arc.math.Mathf.clamp(1f-age/gun.cooldownTime);
        Draw.z(30);miasma.draw();
        Draw.z(110);
        if(cloud!=null && cloud.isAdded())cloud.type.draw(cloud);
        else{
          var fx=gun.shootType.despawnEffect;
          var tail=new mindustry.entities.Effect.EffectContainer();
          tail.time=age-gun.shootType.lifetime;
          tail.lifetime=fx.lifetime;
          tail.x=mistX;tail.y=miasma.y;
          if(tail.time>=0 && tail.time<=tail.lifetime)fx.render(tail);
        }
      }else if(frame>=3 && "water-grower".equals(System.getProperty("tankPreview"))){
        Draw.proj(216,226.5f,48,27);
        var tankSite=world.tile(30,30);
        if(frame==3){
          tankSite.setBlock(content.block("starlight-lumen-grower"),Team.sharded);
          tankSite.build.items.add(content.item("starlight-cosmic-dust"),16);
          tankSite.build.liquids.add(Liquids.water,20f);
        }
        float poolDelta=Time.delta,poolTime=Time.time;
        Time.delta=1f;Time.time=(frame-3)*2f;
        // Let two full batches finish. Then show a dry bed, refill it without
        // power and restore supply. None of these changes should reseed it.
        if(frame==134)tankSite.build.liquids.add(Liquids.water,15f);
        if(frame==145)tankSite.build.items.add(content.item("starlight-cosmic-dust"),8);
        for(int n=0;n<2;n++){
          tankSite.build.power.status=frame>=132 && frame<145?0f:1f;
          tankSite.build.update();
        }
        Draw.z(30);tankSite.build.draw();
        Time.delta=poolDelta;Time.time=poolTime;
      }else if(frame>=3 && "press-line".equals(System.getProperty("tankPreview"))){
        Draw.proj(210,222,64,36);
        float pressDelta=Time.delta,pressTime=Time.time;
        Time.delta=1f;
        Time.time=2f*(frame-3);
        for(int i=0;i<2;i++){
          var site=world.tile(30+i*5,30);
          if(frame==3){
            site.setBlock(content.block("starlight-"+tungstenLine[i*4]),Team.sharded);
            for(var c:site.block().consumers){
              if(c instanceof mindustry.world.consumers.ConsumeItems in)
                for(var req:in.items)site.build.items.add(req.item,req.amount);
              if(c instanceof mindustry.world.consumers.ConsumeLiquid liq)
                site.build.liquids.add(liq.liquid,liq.amount*120);
            }
          }
          var part=site.build;
          for(int tick=0;tick<2;tick++){part.power.status=1;part.update();}
          part.x=i==0?226:254;
          part.y=239;
          Draw.z(30);part.draw();
        }
        Time.delta=pressDelta;Time.time=pressTime;
      }else if(frame>=3 && "factory-art".equals(System.getProperty("tankPreview"))){
        Draw.proj(-4,-2.25f,200,112.5f);
        String[][] rows={
          {"pyrite-converter","tungsten-converter","slag-converter","flare-converter","dust-compressor","dust-separator","water-solidifier"},
          {"star-refinery","star-smelter","gel-mixer","lumen-spinner","spore-inducer","tissue-recycler"},
          {"large-lumen-refinery","stellar-forge","alloy-mill","slag-synthesizer","flare-synthesizer","lumen-grower"},
          {"hypha-loom","tissue-vat","culture-bed","sap-extractor","purge-mixer","flare-alloy-synthesizer"}
        };
        Time.delta=1f;
        Time.time=2f*(frame-4);
        for(int row=0;row<rows.length;row++)for(int col=0;col<rows[row].length;col++){
          String key=rows[row][col];
          var block=content.block("starlight-"+key);
          float px=row==0?19+25*col:16+32*col;
          float py=new float[]{97,76,51,19}[row];
          Draw.z(30);
          if(frame==3){
            if(!block.fullIcon.found())throw new AssertionError(key);
            Draw.rect(block.fullIcon,px,py);
            continue;
          }
          var site=world.tile(18+col*8,38+row*8);
          if(frame==4)site.setBlock(block,Team.sharded);
          var part=site.build;
          if(part!=null){
            // Step internal mechanisms and supplies. Keep the planting bed
            // on preview progress so it doesn't place a crop in the test world.
            if(key.equals("culture-bed")){
              var bed=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)part;
              bed.progress=((frame-4)%60)/60f;
              bed.warmup=1f;
            }else if(block.size>1){
              for(var c:block.consumers){
                if(c instanceof mindustry.world.consumers.ConsumeItems in)
                  for(var req:in.items)part.items.set(req.item,req.amount);
                if(c instanceof mindustry.world.consumers.ConsumeLiquid liq)
                  part.liquids.set(liq.liquid,block.liquidCapacity);
              }
              for(int tick=0;tick<2;tick++){
                if(part.power!=null)part.power.status=1;
                part.update();
              }
            }
            part.x=px;part.y=py;
            Draw.z(30);
            part.draw();
          }else Draw.rect(block.region,px,py);
        }
      }else if(frame>=3 && "collectors".equals(System.getProperty("tankPreview"))){
        Draw.proj(216,224.25f,56,31.5f);
        Time.delta=1;
        for(int i=0;i<2;i++){
          var tile=world.tile(30+5*i,30);
          if(frame==3)tile.setBlock(content.block(i==0?"starlight-dust-harvester":"starlight-stardust-collector"),Team.sharded);
          var rig=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)tile.build;
          rig.x=230+28*i;
          rig.y=240;
          rig.power.status=1;
          rig.items.clear();
          if(frame==3)rig.warmup=1;
          else for(int tick=0;tick<2;tick++)rig.update();
          Draw.z(30);
          rig.draw();
        }
      }else if(frame>=3 && "sealed-line".equals(System.getProperty("tankPreview"))){
        Draw.proj(210,215,88,49.5f);
        String[] sealedLine={"dust-compressor","gel-mixer","alloy-mill","stardust-collector"};
        for(int i=0;i<sealedLine.length;i++){
          var site=world.tile(30+i*5,30);
          if(frame==3){
            site.setBlock(content.block("starlight-"+sealedLine[i]),Team.sharded);
          }
          var lineMachine=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)site.build;
          lineMachine.progress=((frame-3)%60)/60f;lineMachine.warmup=1f;
          lineMachine.x=new float[]{222,240,262,284}[i];
          lineMachine.y=240;
          Draw.z(30);lineMachine.draw();
        }
      }else if(frame>=3 && "tungsten-line".equals(System.getProperty("tankPreview"))){
        Draw.proj(208,208,114,64.125f);
        for(int i=0;i<tungstenLine.length;i++){
          var site=world.tile(30+i*5,30);
          if(frame==3)site.setBlock(content.block("starlight-"+tungstenLine[i]),Team.sharded);
          var lineMachine=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)site.build;
          lineMachine.progress=((frame-3)%60)/60f;lineMachine.warmup=1f;
          lineMachine.x=i<3?220+18*i:278+26*(i-3);
          lineMachine.y=240;
          Draw.z(30);lineMachine.draw();
        }
      }else if(frame>=3 && "ore-synth".equals(System.getProperty("tankPreview"))){
        Draw.proj(228,226.5f,48,27);
        for(int i=0;i<2;i++){
          var site=world.tile(30+i*3,30);
          if(frame==3)site.setBlock(content.block(i==0?"starlight-slag-synthesizer":"starlight-flare-synthesizer"),Team.sharded);
          var machine=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)site.build;
          machine.progress=((frame-3)%60)/60f;machine.warmup=Math.min(1f,machine.progress*120f*.019f);
          Draw.z(30);machine.draw();
        }
      }else if(frame>=3 && "turret-art".equals(System.getProperty("tankPreview"))){
        var sorted=orderedGuns();
        Draw.z(30);
        if(frame<5){
          Draw.proj(0,0,1152,648);
          for(int i=0;i<sorted.size;i++){
            var gun=sorted.get(i);
            float x=72+192*(i%6), y=570-157*(i/6);
            float w=frame==3?112:gun.size*19f;
            Draw.rect(gun.fullIcon,x,y,w,w);
            Draw.rect(gun.fullIcon,x+84,y,40,40);
            mindustry.ui.Fonts.def.draw(gun.localizedName,x,y-63,mindustry.graphics.Pal.accent,1f,false,arc.util.Align.center);
          }
        }else{
          Draw.proj(70,85,496,279);
          for(int i=0;i<sorted.size;i++){
            var gun=sorted.get(i);
            var t=world.tile(17+9*(i%6),39-7*(i/6));
            if(frame==5)t.setBlock(gun,Team.sharded);
            var head=(mindustry.world.blocks.defense.turrets.BaseTurret.BaseTurretBuild)t.build;
            head.rotation=90-(frame-5)*28;
            if(head instanceof mindustry.world.blocks.defense.turrets.Turret.TurretBuild hot)hot.heat=frame==5?0:.8f;
            Draw.z(30);head.draw();
          }
        }
      }else if(frame>=3 && "progression".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,1152,648);
        var sorted=orderedGuns();
        for(int i=0;i<sorted.size;i++){
          var gun=sorted.get(i);
          float x=96+192*(i%6), y=577-158*(i/6);
          Draw.rect(gun.fullIcon,x,y,98,98);
          mindustry.ui.Fonts.def.draw(String.format(java.util.Locale.ROOT,"%02d   %s",i+1,gun.localizedName),x,y-66,
              mindustry.graphics.Pal.accent,1f,false,arc.util.Align.center);
        }
      }else if(frame==3 && "early-pair".equals(System.getProperty("tankPreview"))){
        Draw.proj(140,378,96,54);
        for(int i=0;i<4;i++){
          var tile=world.tile(20+6*(i%2),52-3*(i/2));
          tile.setBlock(content.block(i%2==0?"starlight-shrike":"starlight-arclet"),Team.sharded);
          var gun=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)tile.build;
          gun.rotation=i<2?90:32;
          gun.heat=i<2?0:.8f;
          Draw.z(30);
          gun.draw();
        }
      }else if(frame>=3 && "meltwave".equals(System.getProperty("tankPreview"))){
        var gun=content.block("starlight-meltwave");
        var site=world.tile(126,115);
        if(frame==3)site.setBlock(gun,Team.sharded);
        var mount=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)site.build;
        float mx=mount.x,my=mount.y;
        Draw.proj(mx-54,my-22.5f,80,45);
        Draw.rect(Core.atlas.find(gun.name+"-base"),mx-28,my);
        Draw.rect(gun.region,mx-28,my);
        if(frame==3){
          mount.rotation=45;
          mount.reloadCounter=6;
          mount.liquids.add(content.liquid("starlight-lumina"),16);
          var dummy=UnitTypes.dagger.spawn(Team.crux,mx+65,my+65);
          dummy.health=dummy.maxHealth=10000;
          mount.target=dummy;
          state.teams.updateTeamStats();Groups.unit.updatePhysics();
        }
        Time.time=frame-3;
        Time.delta=1f;
        mount.power.status=1;
        mount.update();
        Draw.z(40);mount.draw();
        if(frame==32)check(mount.totalShots>0,"meltwave preview fire");
      }else if(frame>=3 && "arsenal".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,320,180);
        for(int i=0;i<guns.length;i++){
          var gun=content.block("starlight-"+guns[i]);
          float x=i<5?32+64*i:i<8?96+(i-5)*64:32+(i-8)*64;
          float y=i<5?151:i<8?96:36;
          Draw.rect(Core.atlas.find(gun.name+"-base"),x,y);
          Draw.rect(gun.region,x,y);
        }
      }else if(frame>=3 && "meteor-icon".equals(System.getProperty("tankPreview"))){
        var gun=content.block("starlight-meteor");
        Draw.proj(0,0,160,90);
        Draw.rect(gun.fullIcon,42,40,76,76);
        Draw.rect(gun.uiIcon,119,40,48,48);
      }else if(frame>=3 && "meteor".equals(System.getProperty("tankPreview"))){
        var site=world.tile(126,115);
        var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-meteor");
        if(frame==3)site.setBlock(gun,Team.sharded);
        var turret=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)site.build;
        var x=turret.x;var y=turret.y;
        Draw.proj(x-37,y-45,160,90);
        if(frame==3){
          turret.rotation=0;
          turret.power.status=1;
          turret.reloadCounter=28;
          turret.target=UnitTypes.dagger.spawn(Team.crux,x+56,y);
          for(int i=1;i<=3;i++)UnitTypes.dagger.spawn(Team.crux,x+56+i*19,y);
          Groups.unit.each(u->{if(u.within(x+85,y,35)){u.rotation=180;u.armor=0;u.health=u.maxHealth=10000;}});
          state.teams.updateTeamStats();Groups.unit.updatePhysics();
        }
        Time.time=frame-3;
        turret.update();
        Draw.z(40);turret.draw();
        Groups.unit.each(u->{
          if(u.within(x+85,y,35)){
            u.type.draw(u);
            u.hitTime=Math.max(0,u.hitTime-1f/9f);
          }
        });
        for(var shot:Groups.bullet.copy())if(shot.owner==turret){
          shot.draw();shot.update();
        }
      }else if(frame>=3 && "bloom".equals(System.getProperty("tankPreview"))){
        int cx=131,cy=31;
        var mat=content.block("starlight-blight-mat");
        var wall=content.block("starlight-interception-net");
        Draw.proj(cx*8-68,cy*8-34.25f,136,76.5f);
        var team=Team.crux;
        String[] lines={".......#######.",".......#..#..#.",".......#..#....",".......#####...","..........#....",".......#######.",".......#..####.",".......#..####.","..............."};
        if(frame==3){
          for(int row=0;row<9;row++)for(int col=0;col<15;col++){
            var t=world.tile(cx+col-7,cy+4-row);
            t.setAir();
            if(lines[row].charAt(col)=='#')t.setBlock(wall,Team.sharded);
          }
        }
        int tick=frame-3;
        for(int dx=-6;dx<=-2;dx++)for(int dy=-2;dy<=2;dy++){
          int d=Math.abs(dx+4)+Math.abs(dy);
          if(tick==d*6)world.tile(cx+dx,cy+dy).setBlock(mat,team);
        }
        if(tick==41)world.tile(cx-4,cy).setBlock(content.block("starlight-blight-factory-t1"),team);
        if(tick==70)world.tile(cx+3,cy+1).setAir();
        if(tick==82)world.tile(cx+3,cy+1).setBlock(wall,Team.sharded);
        Draw.z(75);
        for(int dx=-7;dx<=7;dx++)for(int dy=-4;dy<=4;dy++){
          var t=world.tile(cx+dx,cy+dy);
          if(t.build==null || t.build.tile!=t)continue;
          if(t.block()==wall)t.build.drawCached();
          else t.build.draw();
        }
      }else if(frame>=3 && "seams".equals(System.getProperty("tankPreview"))){
        var mat=content.block("starlight-blight-mat");
        var node=content.block("starlight-blight-node");
        int cx=140,cy=33;
        Draw.proj(cx*8-80,cy*8-45,160,90);
        Draw.color(.66f,.61f,.68f,1);Fill.rect(cx*8,cy*8,160,92);Draw.reset();
        if(frame==3){
          for(int dx=-9;dx<=9;dx++)for(int dy=-4;dy<=4;dy++){
            var t=world.tile(cx+dx,cy+dy);
            t.setBlock(dy==4 || dx==-1 && dy>=-2 || (dx+3*dy)%11==0?node:mat,Team.crux);
          }
          world.tile(cx-6,cy+2).setBlock(content.block("starlight-blight-factory-t2"),Team.crux);
          world.tile(cx-5,cy-2).setBlock(content.block("starlight-blight-factory-t3"),Team.crux);
          world.tile(cx+4,cy).setBlock(content.block("starlight-blight-factory-t4"),Team.crux);
        }
        Draw.z(75);
        for(int dx=-9;dx<=9;dx++)for(int dy=-4;dy<=4;dy++){
          var t=world.tile(cx+dx,cy+dy);
          if(t.build.tile==t)t.build.draw();
        }
      }else if(frame>=3 && "colony".equals(System.getProperty("tankPreview"))){
        Draw.proj(0,0,288,162);
        int start=0;
        for(int i=1;i<=5;i++){
          var type=content.block("starlight-blight-factory-t"+i);
          var site=world.tile(25+i*14,20);
          if(frame==3)site.setBlock(type,Team.crux);
          site.build.set(12+start+4*type.size,96);
          site.build.draw();
          int radius=type.size/2+1;
          for(int col=-radius;col<radius;col++){
            var edge=world.tile(site.x+col,site.y+radius);
            if(frame==3)edge.setBlock(content.block("starlight-blight-mat"),Team.crux);
            edge.build.set(site.build.x+8*col,site.build.y+8*radius);
            edge.build.draw();
          }
          start+=8*(type.size+1);
        }
        Draw.rect(content.block("starlight-blight-node").region,24,26,20,20);
        for(int i=0;i<2;i++){
          if(helix[i]==null)continue;
          if(frame==3)volley[i]=helix[i].create(null,Team.crux,24f,26f,0f);
          if(volley[i].isAdded()){
            volley[i].update();
            volley[i].draw();
          }
        }
      }else if(frame>=3 && patch!=null){
        if(frame==3){
          var mat=patch.block;
          // A hollow colony, narrow necks, diagonal contact and an isolated patch.
          String[] layout={"......#.....",".###...##..#",".####.###...","###.######..","..######..#.","...##...##.."};
          for(int row=0;row<layout.length;row++)for(int col=0;col<layout[row].length();col++){
            if(layout[row].charAt(col)=='#')world.tile(38+col,100-row).setBlock(mat,state.rules.waveTeam);
          }
          patch=world.tile(43,97).build;
        }
        Draw.proj(patch.x-44,patch.y-23,96,54);
        Draw.z(75);
        for(int row=0;row<6;row++)for(int col=0;col<12;col++){
          var t=world.tile(38+col,100-row);
          if(t.block()==patch.block)t.build.draw();
        }
      }
      else for(int i=0;i<15;i++){
        var type=content.unit("starlight-astral-"+(i+1));
        var u=show[i]==null?type.create(Team.sharded):show[i];u.rotation=90;
        if(u instanceof Mechc mech)mech.baseRotation(90);
        u.set(34+i%5*68,160-i/5*64-(u instanceof Tankc ? 8 : 0));
        Draw.z(75);
        if(frame==0)Draw.rect(type.fullIcon,u.x,u.y);
        else if(frame==1)type.draw(u);
        else if(i==7){Draw.z(30);b.x=170;b.y=96;b.draw();}
      }
      Draw.flush();Draw.sort(false);Draw.proj(m);Time.delta=oldDelta;Time.time=oldTime;
      ScreenUtils.saveScreenshot(Core.files.absolute("frames/"+frame+".png"));
      if(frame>=3+Integer.getInteger("previewFrames",0))Core.app.exit();
    });
  }));
 }
}
