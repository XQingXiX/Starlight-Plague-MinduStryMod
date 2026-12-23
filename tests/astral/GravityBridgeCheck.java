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
public class GravityBridgeCheck{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  headless=true; loadLocales=false;
  Core.app=new MockApplication();Core.audio=new MockAudio();Core.files=new MockFiles();Core.settings=new Settings();
  var root=java.nio.file.Files.createTempDirectory("starlight-gravity-bridge-");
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
  var link=content.block("starlight-gravity-bridge");
  var belt=content.block("starlight-gravity-belt");
  for(int i=0;i<3;i++)world.tile(24+8*i,32).setBlock(link,Team.sharded);
  var a=(ItemBridgeBuild)world.tile(24,32).build;
  var b=(ItemBridgeBuild)world.tile(32,32).build;
  var c=(ItemBridgeBuild)world.tile(40,32).build;
  a.link=b.pos();b.link=c.pos();
  world.tile(23,32).setBlock(Blocks.itemSource,Team.sharded);
  var source=world.tile(23,32).build;
  int sent=0, injected=0;
  for(var node:new ItemBridgeBuild[]{b,c}){
   for(int dir=0;dir<4;dir++){
    node.tile.nearby(dir).setBlock(belt,Team.sharded,dir);
    node.tile.nearby(dir).nearby(dir).setBlock(Blocks.router,Team.sharded);
   }
  }
  for(var tile:world.tiles)if(tile.build!=null){tile.build.updateProximity();tile.build.efficiency=1;}
  int[][] counts=new int[2][4];
  for(int tick=0;tick<1800;tick++){
   Time.time+=1;
   if(a.acceptItem(source,Items.copper)){a.handleItem(source,Items.copper);sent++;injected++;}
   a.updateTile();b.updateTile();c.updateTile();
   for(int j=0;j<2;j++)for(int dir=0;dir<4;dir++){
    var conveyor=(j==0?b:c).nearby(dir);
    var sink=conveyor.nearby(dir);
    conveyor.updateTile();
    // Block the west-facing belt, then release it.
    if(j==0 && dir==2 && tick>=600 && tick<1200)continue;
    counts[j][dir]+=sink.items.total();
    sink.removeStack(Items.copper,1);
   }
   if(tick%600==599){
    System.out.println("relay / end = "+java.util.Arrays.deepToString(counts));
    for(int j=0;j<2;j++)for(int dir=0;dir<4;dir++)
     check(tick==1199 && j==0 && dir==2 ? counts[j][dir]==0 : counts[j][dir]>0);
    int stock=0;
    for(var tile:world.tiles)if(tile.build!=null && tile.build.items!=null)stock+=tile.build.items.total();
    for(var row:counts)for(int q:row)sent-=q;
    check(stock==sent);
    check(injected-a.items.total()==(tick+1)/2);
    counts=new int[2][4];
   }
  }
  // At a local inlet, never send back into the feeding router.
  var inlet=world.tile(24,55);
  inlet.setBlock(link,Team.sharded);
  world.tile(32,55).setBlock(link,Team.sharded);
  var start=(ItemBridgeBuild)inlet.build;
  start.link=world.tile(32,55).pos();
  start.efficiency=1;
  for(int i=0;i<4;i++)inlet.nearby(i).setBlock(Blocks.router,Team.sharded);
  start.updateProximity();
  for(int i=0;i<8;i++){
   if(start.acceptItem(start.nearby(2),Items.copper))start.handleItem(start.nearby(2),Items.copper);
   start.updateTile();
  }
  for(int i=0;i<4;i++)check(start.nearby(i).items.total()==(i==2?0:1));
  check(world.tile(32,55).build.items.total()==1);
  System.out.println("PASS");System.exit(0);
 }
}
