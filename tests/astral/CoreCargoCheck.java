package test;

import arc.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.type.*;
import java.nio.file.Path;
import static mindustry.Vars.*;

/** Run with desktop.jar on the classpath and the built mod jar as the only argument. */
public class CoreCargoCheck{
    static void check(boolean ok, String message){
        if(!ok) throw new AssertionError(message);
    }

    static float crash(UnitType type, Item item, int amount, boolean fromCore, boolean despawn){
        var target = UnitTypes.dagger.spawn(Team.crux,320,320);
        target.health = 10000;
        target.armor = 0;
        var craft = type.spawn(Team.sharded,320,320);
        craft.spawnedByCore = fromCore;
        craft.stack.set(item,amount);
        state.teams.updateTeamStats();
        Groups.unit.updatePhysics();
        if(despawn){
            Call.unitDespawn(craft);
        }else{
            craft.kill();
            for(int i=0;i<180 && craft.isAdded();i++){
                Time.update();
                craft.update();
            }
        }
        check(!craft.isAdded(),"unit did not disappear");
        for(int i=0;i<70;i++) Time.update();
        float loss = 10000-target.health;
        target.remove();
        return loss;
    }

    public static void main(String[] args)throws Exception{
        headless=true; loadLocales=false;
        Core.app=new MockApplication(); Core.audio=new MockAudio(); Core.files=new MockFiles(); Core.settings=new Settings();
        var root=java.nio.file.Files.createTempDirectory("starlight-cargo-");
        var dir=new arc.files.Fi(root.toFile());
        Runtime.getRuntime().addShutdownHook(new Thread(dir::deleteDirectory));
        java.nio.file.Files.copy(Path.of(args[0]),java.nio.file.Files.createDirectory(root.resolve("mods")).resolve("starlight.jar"));
        Core.settings.setDataDirectory(dir);
        Core.bundle=I18NBundle.createEmptyBundle();
        net=new mindustry.net.Net(null); Vars.init();
        content.createBaseContent();content.createModContent();content.init();
        check(!mods.hasContentErrors(),"content errors");
        state.rules.unitCap=100;
        world.loadGenerator(80,80,t->{t.fill();for(var tile:t)tile.setFloor(Blocks.stone.asFloor());});
        state.set(mindustry.core.GameState.State.playing);
        Time.delta=1;
        state.rules.damageExplosions=true;
        var blast=Items.blastCompound;
        for(var name:new String[]{"pyrite","tungsten","nova","flare"}){
            var type=content.unit("starlight-pilot-"+name);
            float small=crash(type,blast,5,true,false);
            float large=crash(type,blast,40,true,false);
            System.out.println(name+" damage "+small+" / "+large);
            check(small>0 && large>small,"blast scaling");
            float hull=crash(type,blast,0,false,false);
            float loaded=crash(type,blast,40,false,false);
            check(Math.abs(loaded-hull-large)<.01f,"native cargo damage applied more than once");
            check(crash(type,blast,0,true,false)==0,"empty");
            check(crash(type,Items.copper,40,true,false)==0,"inert");
            check(crash(type,blast,40,true,true)==0,"despawn");
            state.rules.damageExplosions=false;
            check(crash(type,blast,40,true,false)==0,"explosions off");
            state.rules.damageExplosions=true;
            state.rules.unitCrashDamageMultiplier=0;
            check(crash(type,blast,40,true,false)==0,"crash damage off");
            state.rules.unitCrashDamageMultiplier=1;
        }
        var pilot=content.unit("starlight-pilot-pyrite");
        check(crash(pilot,content.item("starlight-stardust"),40,true,false)>0,"mod explosive");
        check(!Groups.bullet.contains(b->b.type==Bullets.fireball),"unexpected fire");
        crash(pilot,Items.pyratite,40,true,false);
        check(Groups.bullet.contains(b->b.type==Bullets.fireball),"fire");
        check(!Groups.bullet.contains(b->b.type==Bullets.damageLightning),"unexpected lightning");
        crash(pilot,content.item("starlight-starcore"),40,true,false);
        check(Groups.bullet.contains(b->b.type==Bullets.damageLightning),"lightning");
        System.out.println("PASS");
        System.exit(0);
    }
}
