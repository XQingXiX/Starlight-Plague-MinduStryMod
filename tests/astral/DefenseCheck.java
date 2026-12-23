package test;

import mindustry.content.Blocks;
import mindustry.game.Rules;
import arc.*;
import arc.util.Log;
import mindustry.type.*;
import mindustry.world.*;
import static mindustry.Vars.*;

public class DefenseCheck{
    static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }

    static void directLandings(Planet p) throws ReflectiveOperationException{
        var dialog=ui.planet;
        var select=mindustry.ui.dialogs.PlanetDialog.class.getDeclaredMethod("canSelect",Sector.class);
        var launcher=mindustry.ui.dialogs.PlanetDialog.class.getDeclaredMethod("findLauncher",Sector.class);
        select.setAccessible(true);
        launcher.setAccessible(true);
        var origin=p.getStartSector();
        var previous=dialog.launchSector;
        var save=origin.save;
        var hasCore=origin.info.hasCore;
        boolean waves=origin.info.waves,attack=origin.info.attack;
        try{
            for(var s:p.sectors)check((boolean)select.invoke(dialog,s),"locked on fresh campaign "+s.id);
            origin.save=control.saves.new SaveSlot(new arc.files.Fi("launch-test.msav"));
            origin.info.hasCore=true;
            origin.info.waves=origin.info.attack=false;
            check(origin.hasBase() && !origin.isAttacked(),"test base unavailable");
            dialog.launchSector=origin;
            for(var s:p.sectors){
                if(s==origin)continue;
                check((boolean)select.invoke(dialog,s) && launcher.invoke(dialog,s)==origin,"direct launch "+s.id);
                check(!s.hasBase(),"unintended capture "+s.id);
            }
            dialog.launchSector=null;
            check(launcher.invoke(dialog,p.sectors.get(17))==origin,"remote launch from menu");
            Log.info("FORT direct landing @ sectors",p.sectors.size);
        }finally{
            dialog.launchSector=previous;
            origin.save=save;
            origin.info.hasCore=hasCore;
            origin.info.waves=waves;origin.info.attack=attack;
        }
    }

    static void start(){
        try{
            var p=content.planet("starlight-mortarian");
            directLandings(p);
            p.updateBaseCoverage();
            int[] counts=new int[6];
            float[] threats={.15f,.35f,.6f,.85f,1f,1.2f};
            for(var sector:p.sectors){
                if(!sector.generateEnemyBase)continue;
                int level=java.util.Arrays.binarySearch(threats,sector.threat);
                check(level>=0 && sector!=p.getStartSector(),"tier "+sector.id);
                counts[level]++;
                logic.reset();
                world.loadSector(sector,new WorldParams());
                check(!state.rules.attackMode && state.rules.winWave>0,"objective "+sector.id);
                var core=state.rules.defaultTeam.core();
                check(core!=null && state.rules.waveTeam.core()==null,"cores");
                core.tile.setAir();
                for(var t:world.tiles){
                    if(t.overlay()==Blocks.spawn)t.clearOverlay();
                    check(t.build==null && t.drop()==null && t.overlay()==Blocks.air,"non-terrain "+t);
                }
                String name=String.format(java.util.Locale.ROOT,"Terrain-%d-%03d",level+1,sector.id);
                var out=new arc.files.Fi("frames/"+name+".msav");
                var tags=arc.struct.StringMap.of("name",name,"description","Mortarian "+sector.id+" / "+sector.threat);
                state.rules=new Rules();
                state.rules.planet=p;
                state.rules.waves=false;
                mindustry.io.MapIO.writeMap(out,new mindustry.maps.Map(out,world.width(),world.height(),tags,true));
                logic.reset();
                editor.beginEdit(mindustry.io.MapIO.createMap(out,true));
                for(var t:world.tiles) check(t.build==null && t.drop()==null && t.overlay()==Blocks.air,"roundtrip "+t);
                Log.info("FORT terrain @ threat @",sector.id,sector.threat);
            }
            for(int n:counts)check(n==5,"base coverage");
            Log.info("PASS FORT");
        }catch(Throwable t){t.printStackTrace();}
        Core.app.exit();
    }
}
