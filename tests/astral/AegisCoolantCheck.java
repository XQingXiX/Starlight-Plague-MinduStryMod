package test;

import arc.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.game.Team;
import mindustry.world.blocks.defense.ForceProjector.ForceBuild;
import mindustry.logic.LAccess;
import static mindustry.Vars.*;
/** Run with desktop.jar on the classpath and the built mod jar as the only argument. */
public class AegisCoolantCheck{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  headless=true; loadLocales=false;
  Core.app=new MockApplication();Core.audio=new MockAudio();Core.files=new MockFiles();Core.settings=new Settings();
  var root=java.nio.file.Files.createTempDirectory("starlight-aegis-");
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
  var block=content.block("starlight-aegis-projector");
  world.tile(40,40).setBlock(block,Team.sharded);
  var b=(ForceBuild)world.tile(40,40).build;
  b.efficiency=b.warmup=1;
  float waterRate=0,waterBroken=0;
  for(var fluid:new mindustry.type.Liquid[]{Liquids.water,Liquids.cryofluid,null}){
   b.liquids.clear();
   if(fluid!=null)b.liquids.add(fluid,5);
   b.broken=false;b.radscl=1;b.buildup=0;b.updateTile();
   double hp=b.sense(LAccess.shield);
   float r=b.realRadius();
   b.buildup=100;b.updateTile();
   float normal=100-b.buildup;
   b.broken=true;b.buildup=100;b.updateTile();
   float broken=100-b.buildup;
   System.out.printf("%s hp=%.0f radius=%.3f normal/s=%.3f broken/s=%.3f%n",fluid,hp,r/8,normal*60,broken*60);
   if(fluid==Liquids.water){waterRate=normal;waterBroken=broken;}
   if(fluid==Liquids.cryofluid){
    check(Math.abs(normal/waterRate-1.3)<.0001 && Math.abs(broken/waterBroken-1.3)<.0001);
    check(hp==3360 && r==173);
   }else{
    check(hp==2400 && r==125);
    check(Math.abs(normal-(fluid==null?2.2:3.96))<.0001);
   }
  }
  System.out.println("PASS");System.exit(0);
 }
}
