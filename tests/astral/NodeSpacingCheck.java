package test;

import arc.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.game.Team;
import mindustry.game.Difficulty;
import static mindustry.Vars.*;
/** Run with desktop.jar on the classpath and the built mod jar as the only argument. */
public class NodeSpacingCheck{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  headless=true; loadLocales=false;
  Core.app=new MockApplication();Core.audio=new MockAudio();Core.files=new MockFiles();Core.settings=new Settings();
  var root=java.nio.file.Files.createTempDirectory("starlight-node-test-");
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
  state.rules.unitCap=100;
  state.set(mindustry.core.GameState.State.playing);
  var planet=content.planet("starlight-mortarian");
  state.rules.planet=planet;
  var nest=content.block("starlight-blight-factory-t1");
  var node=content.block("starlight-blight-node");
  var mat=content.block("starlight-blight-mat");
  var origin=world.tile(32,40);
  origin.setBlock(nest,Team.crux);
  var seed=origin.build.getClass().getDeclaredMethod("seedNode");
  seed.setAccessible(true);
  var candidate=world.tile(40,40);
  for(var diff:Difficulty.values()){
   planet.campaignRules.difficulty=diff;
   int min=switch(diff){case casual->6;case easy->5;case normal->4;case hard->3;case eradication->2;};
   for(int[] dir:new int[][]{{1,0},{0,1},{0,-1},{1,1},{-1,-1}}){
    for(int gap:new int[]{min-1,min}){
     candidate.setBlock(mat,Team.crux);
     var other=world.tile(40+dir[0]*gap,40+dir[1]*gap);
     other.setBlock(node,Team.crux);
     seed.invoke(origin.build);
     if((candidate.block()==node)!=(gap==min))throw new AssertionError(diff+" gap="+gap+" dir="+java.util.Arrays.toString(dir));
     check(other.block()==node);
     candidate.setAir();other.setAir();
    }
   }
   System.out.println("PASS "+diff+" minimum "+min);
  }
  planet.campaignRules.difficulty=mindustry.game.Difficulty.casual;
  var other=world.tile(41,40);
  other.setBlock(node,Team.crux);candidate.setBlock(mat,Team.crux);
  state.rules.tags.put("starlight-legendary-base-health","1");
  seed.invoke(origin.build);check(candidate.block()==node);
  state.rules.tags.remove("starlight-legendary-base-health");
  var adjacent=world.tile(39,40);adjacent.setBlock(mat,Team.crux);
  seed.invoke(origin.build);check(candidate.block()==node && other.block()==node && adjacent.block()==mat);
  var inside=world.tile(29,40);
  inside.setBlock(mat,Team.crux);seed.invoke(origin.build);check(inside.block()==node);
  System.out.println("PASS legendary, switching difficulty, existing nodes and fallback");
  var edge=world.tile(0,10);
  var second=world.tile(8,10);
  second.setBlock(nest,Team.crux);
  edge.setBlock(mat,Team.crux);
  var corner=world.tile(5,5);
  corner.setBlock(node,Team.sharded);
  seed.invoke(second.build);check(edge.block()==mat);
  corner.setAir();seed.invoke(second.build);check(edge.block()==node);
  System.out.println("PASS map edge, diagonal cross-team block and removal");
  System.exit(0);
 }
}
