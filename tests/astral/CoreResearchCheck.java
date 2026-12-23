package test;

import arc.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.game.Team;
import mindustry.world.blocks.units.UnitFactory;
import static mindustry.Vars.*;
/** Run with desktop.jar on the classpath and the built mod jar as the only argument. */
public class CoreResearchCheck{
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
  var mortarian=content.planet("starlight-mortarian");
  check(Planets.serpulo.defaultCore==Blocks.coreShard);
  check(mortarian.defaultCore==content.block("starlight-core-pyrite"));
  var a=mortarian.techTree;
  var b=Planets.serpulo.techTree;
  for(var p:new mindustry.type.Planet[]{mortarian,Planets.serpulo,Planets.erekir}){
   System.out.println(p+" branches "+p.techTree.children.map(n->n.content.name).select(v->v.startsWith("starlight-")));
  }
  int tier=0;
  for(String id:new String[]{"pyrite","tungsten","nova","flare"}){
   var core=content.block("starlight-core-"+id);
   System.out.println(core+" unlocked="+core.unlocked()+" planets="+core.shownPlanets+" nodes="+core.techNodes.size);
   check(core.unlocked()==(tier==0) && core.alwaysUnlocked==(tier==0));
   var m=core.techNodes.find(n->n.planet==mortarian);
   var s=core.techNodes.find(n->n.planet==Planets.serpulo);
   check(core.techNodes.size==2 && m.parent==a && s.parent==b);
   check(a.children.contains(m) && b.children.contains(s));
   check(core.shownPlanets.contains(mortarian) && core.shownPlanets.contains(Planets.serpulo) && !core.shownPlanets.contains(Planets.erekir));
   check(core.databaseTabs.contains(mortarian) && core.databaseTabs.contains(Planets.serpulo));
   check(m.finishedRequirements==s.finishedRequirements && m.requirements.length==(tier==0?0:core.requirements.length));
   for(int i=0;i<m.requirements.length;i++){
    check(s.requirements[i].item==m.requirements[i].item && s.requirements[i].amount==m.requirements[i].amount);
   }
   a=m;b=s;tier++;
  }
  System.out.println("PASS");System.exit(0);
 }
}
