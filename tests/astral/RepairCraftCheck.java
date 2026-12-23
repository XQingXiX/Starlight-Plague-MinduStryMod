package test;

import arc.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.ai.UnitCommand;
import mindustry.entities.abilities.*;
import mindustry.gen.*;
import mindustry.game.Team;
import mindustry.world.blocks.units.UnitFactory;
import static mindustry.Vars.*;
/** Run with desktop.jar on the classpath and the built mod jar as the only argument. */
public class RepairCraftCheck{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  headless=true; loadLocales=false;
  Core.app=new MockApplication();Core.audio=new MockAudio();Core.files=new MockFiles();Core.settings=new Settings();
  var root=java.nio.file.Files.createTempDirectory("starlight-repair-");
  java.nio.file.Files.copy(java.nio.file.Path.of(args[0]),java.nio.file.Files.createDirectory(root.resolve("mods")).resolve("starlight.jar"));
  var dir=new arc.files.Fi(root.toFile());
  Runtime.getRuntime().addShutdownHook(new Thread(dir::deleteDirectory));
  Core.settings.setDataDirectory(dir);
  Core.bundle=I18NBundle.createEmptyBundle();
  net=new mindustry.net.Net(null); Vars.init();
  content.createBaseContent();content.createModContent();content.init();
  check(!mods.hasContentErrors());
  state.rules.unitCap=300;
  world.loadGenerator(80,80,t->{t.fill();for(var tile:t)tile.setFloor(Blocks.stone.asFloor());});
  world.tile(10,60).setBlock(Blocks.coreShard,Team.sharded);
  Time.delta=1; Time.time=5000;
  world.tile(40,45).setBlock(Blocks.thoriumWallLarge,Team.sharded);
  var wall=world.tile(40,45).build;
  var ally=UnitTypes.reign.spawn(Team.sharded,272,320);
  var foe=UnitTypes.reign.spawn(Team.crux,316,320);foe.health=500;
  for(int i=1;i<=5;i++){
   var f=(UnitFactory)content.block("starlight-astral-foundry"+(i==5?"":"-t"+i));
   System.out.println(f+" count="+f.plans.size);
   check(f.plans.size==new int[]{0,3,3,5,4,3}[i]);
   if(i>3)continue;
   var u=content.unit("starlight-astral-mender-"+i);
   System.out.println(u+" commands "+u.commands+" default "+u.defaultCommand);
   check(f.plans.peek().unit==u && u.weapons.size==(i==1?0:i) && u.techNodes.size==3);
   check(u.commands.contains(UnitCommand.mineCommand) && u.mineTier==content.unit("starlight-pilot-flare").mineTier);
   check(u.mineItems.contains(content.item("starlight-pyrite")) && u.mineItems.contains(Items.graphite));
   check(u.defaultCommand==(i==1?UnitCommand.mineCommand:UnitCommand.repairCommand));
   float factor=i==3?1.5f:1;
   if(i>1){
    check(u.commands.contains(UnitCommand.assistCommand) && u.weapons.first().range()==160*factor);
    check(u.health==420*factor && u.armor==3*factor && u.speed==3.15f*factor && u.itemCapacity==20*factor);
    check(u.buildSpeed==.5f*factor && u.mineSpeed==3*factor);
   }
   var site=world.tile(12*i,16);
   site.setBlock(f,Team.sharded);
   var bay=(UnitFactory.UnitFactoryBuild)site.build;
   bay.currentPlan=f.plans.size-1;
   var plan=f.plans.peek();
   for(var stack:plan.requirements)bay.items.add(stack.item,stack.amount);
   bay.power.status=1;
   for(int t=0;t<plan.time+2 && bay.payload==null;t++){Time.time++;bay.updateConsumption();bay.updateTile();}
   System.out.println("Assembled "+bay.payload+" in "+plan.time/60+"s stock="+bay.items.total());
   check(bay.payload!=null && bay.payload.unit.type==u && bay.items.total()==0);
   var craft=u.spawn(Team.sharded,320,320);
   state.teams.updateTeamStats();Groups.unit.updatePhysics();
   if(i==1){
    var ore=world.tile(43,40);
    craft.controller(new mindustry.entities.units.AIController(){@Override public void updateUnit(){}});
    for(var deposit:new mindustry.world.Block[]{Blocks.oreCopper,Blocks.oreCoal,content.block("starlight-ore-graphite"),content.block("starlight-ore-pyrite")}){
     ore.setOverlay(deposit);
     craft.clearItem();craft.mineTimer=0;craft.mineTile=ore;
     check(craft.validMine(ore));
     for(int tick=0;tick<120;tick++){Time.update();craft.update();}
     for(int tick=0;tick<=Fx.itemTransfer.lifetime;tick++)Time.update();
     System.out.println("Mined "+craft.stack+" in 120 ticks");
     check(craft.stack.amount==8);
    }
    ore.clearOverlay();
   }else{
    var assist=UnitCommand.assistCommand.controller.get(craft);
    check(assist instanceof mindustry.ai.types.BuilderAI ai && ai.onlyAssist);
    var pilot=UnitTypes.gamma.spawn(Team.sharded,300,300);
    var builder=Player.create();
    builder.team(Team.sharded);builder.add();builder.unit(pilot);
    pilot.addBuild(new mindustry.entities.units.BuildPlan(45,45,0,Blocks.copperWall));
    craft.controller(assist);
    for(int tick=0;tick<180;tick++){Time.time++;assist.updateMovement();}
    var controller=(mindustry.ai.types.BuilderAI)assist;
    check(controller.assistFollowing==pilot || controller.following==pilot);
    System.out.println("T"+i+" assisting player");
    builder.remove();pilot.remove();
    var field=(RepairFieldAbility)craft.abilities[0];
    check(field.range==56*factor && field.reload==500/factor);
    var far=UnitTypes.dagger.spawn(Team.sharded,430,320);
    far.health=50;ally.health=500;wall.health=500;
    state.teams.updateTeamStats();Groups.unit.updatePhysics();
    for(int tick=1;tick<field.reload;tick++)field.update(craft);
    check(ally.health==500);
    field.update(craft);
    System.out.println("Pulse T"+i+" gain "+(ally.health-500));
    check(Math.abs(ally.health-500-ally.maxHealth*.03f*factor)<.01 && far.health==50 && foe.health==500 && wall.health==500);
    ally.heal();wall.heal();far.remove();
    if(i==3){
     var shield=(ForceFieldAbility)craft.abilities[1];
     for(int t=0;t<350;t++)shield.update(craft);
     check(shield.max==300 && craft.shield==300);
    }
   }
   if(i>1)for(var target:new Healthc[]{ally,wall}){
    target.health(500);
    if(target==wall)indexer.notifyHealthChanged(wall);
    float before=0;
    for(int tick=0;tick<210;tick++){
     Time.time+=1;
     if(tick==150)before=target.health();
     for(var m:craft.mounts)m.weapon.update(craft,m);
    }
    float gain=target.health()-before;
    System.out.println("T"+i+" "+target+" repair/s="+gain+" enemy hp="+foe.health);
    check(Math.abs(gain-new int[]{0,0,60,90}[i])<.1f && foe.health==500);
    target.heal();
   }
   craft.remove();
   for(var n:u.techNodes) check(n.parent.content==(i==1?f:content.unit("starlight-astral-mender-"+(i-1))));
  }
  System.out.println("PASS");System.exit(0);
 }
}
