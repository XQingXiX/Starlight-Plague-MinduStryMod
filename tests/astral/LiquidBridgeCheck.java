package test;

import arc.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.game.Team;
import mindustry.world.blocks.distribution.ItemBridge.ItemBridgeBuild;
import static mindustry.Vars.*;
/** Run with desktop.jar on the classpath and the built mod jar as the only argument. */
public class LiquidBridgeCheck{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  headless=true; loadLocales=false;
  Core.app=new MockApplication();Core.audio=new MockAudio();Core.files=new MockFiles();Core.settings=new Settings();
  var root=java.nio.file.Files.createTempDirectory("starlight-liquid-bridge-");
  java.nio.file.Files.copy(java.nio.file.Path.of(args[0]),java.nio.file.Files.createDirectory(root.resolve("mods")).resolve("starlight.jar"));
  var dataDir=new arc.files.Fi(root.toFile());
  Runtime.getRuntime().addShutdownHook(new Thread(dataDir::deleteDirectory));
  Core.settings.setDataDirectory(dataDir);
  Core.bundle=I18NBundle.createEmptyBundle();
  net=new mindustry.net.Net(null); Vars.init();
  content.createBaseContent();content.createModContent();content.init();
  check(!mods.hasContentErrors());
  world.loadGenerator(80,80,t->{t.fill();for(var tile:t)tile.setFloor(Blocks.stone.asFloor());});
  Time.delta=1;
  var water=Liquids.water;
  var bridge=content.block("starlight-star-liquid-bridge");
  var router=content.block("starlight-star-liquid-router");
  for(int y:new int[]{12,26,40,54,68}){
   for(int x:new int[]{24,30,36})world.tile(x,y).setBlock(bridge,Team.sharded);
   var a=(ItemBridgeBuild)world.tile(24,y).build;
   var b=(ItemBridgeBuild)world.tile(30,y).build;
   var c=(ItemBridgeBuild)world.tile(36,y).build;
   a.link=b.pos();b.link=c.pos();
   world.tile(22,y).setBlock(content.block("starlight-star-liquid-container"),Team.sharded);
   var source=a.nearby(2);
   if(y<=40){
    // Keep tanks separated from other routers; touching vessels equalize independently.
    world.tile(31,y).setBlock(content.block("starlight-water-solidifier"),Team.sharded);
    world.tile(30,y+1).setBlock(router,Team.sharded);
    world.tile(30,y-2).setBlock(content.block("starlight-water-solidifier"),Team.sharded);
    if(y==12)world.tile(29,y).setBlock(router,Team.sharded);
    else world.tile(28,y-1).setBlock(content.block(y==26?"starlight-star-liquid-container":"starlight-star-liquid-tank"),Team.sharded);
   }else{
    var pipe=content.block(y==54?"starlight-star-conduit":"starlight-star-armored-conduit");
    for(int dir=0;dir<4;dir++){
     b.tile.nearby(dir).setBlock(pipe,Team.sharded,dir);
     b.tile.nearby(dir).nearby(dir).setBlock(router,Team.sharded);
    }
   }
   for(var tile:world.tiles)if(tile.build!=null){tile.build.updateProximity();tile.build.efficiency=1;}
   source.liquids.add(water,40);
   source.updateTile();
   check(source.liquids.get(water)==20);
   for(int dir=0;dir<4;dir++)check(b.nearby(dir).liquids.get(water)==4);
   for(int tick=0;tick<60;tick++){
    Time.time++;
    for(int dir=0;dir<4;dir++){
     var dest=b.nearby(dir);
     if(y>40 || dest.block instanceof mindustry.world.blocks.liquid.LiquidRouter)dest.updateTile();
    }
    a.updateTile();b.updateTile();c.updateTile();
   }
   float[] received=new float[5];
   for(int dir=0;dir<4;dir++){
    var dest=b.nearby(dir);
    received[dir]=(y>40?dest.nearby(dir):dest).liquids.get(water);
   }
   received[4]=c.liquids.get(water);
   System.out.println(b.nearby(2).block+" after 60 ticks "+java.util.Arrays.toString(received));
   for(float amount:received)check(Math.abs(amount-4)<.001f);
   if(y<=40){
    var sink=b.nearby(2);
    sink.liquids.set(water,sink.block.liquidCapacity);
    a.handleLiquid(source,water,8);
    check(c.liquids.get(water)==6);
    sink.liquids.clear();
    a.handleLiquid(source,water,10);
    check(sink.liquids.get(water)==2 && c.liquids.get(water)==8);
    a.handleLiquid(source,water,20);
    var plant=b.nearby(0);
    for(int tick=0;tick<61;tick++){
     Time.time++;
     plant.updateConsumption();
     plant.updateTile();
    }
    check(plant.items.get(content.item("starlight-solid-water"))==4);
    sink.liquids.set(water,2);
    a.link=-1;
    check(b.acceptLiquid(sink,water));
    float before=c.liquids.get(water);
    sink.updateTile();
    check(sink.liquids.get(water)<2 && c.liquids.get(water)>before);
   }
  }
  // A local storage feed and an adjacent router at the inlet.
  world.tile(52,24).setBlock(bridge,Team.sharded);
  world.tile(58,24).setBlock(bridge,Team.sharded);
  world.tile(50,24).setBlock(content.block("starlight-star-liquid-container"),Team.sharded);
  world.tile(52,23).setBlock(router,Team.sharded);
  var inlet=(ItemBridgeBuild)world.tile(52,24).build;
  var end=world.tile(58,24).build;
  inlet.link=end.pos();
  var tank=inlet.nearby(2);
  var outlet=inlet.nearby(3);
  tank.liquids.add(water,40);
  tank.updateTile();
  for(int i=0;i<60;i++)outlet.updateTile();
  System.out.println("inlet "+tank.liquids.get(water)+" local "+outlet.liquids.get(water)+" remote "+end.liquids.get(water));
  check(tank.liquids.get(water)==20 && outlet.liquids.get(water)==10 && end.liquids.get(water)==10);
  System.out.println("PASS");System.exit(0);
 }
}
