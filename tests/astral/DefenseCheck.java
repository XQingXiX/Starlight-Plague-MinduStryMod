package test;

import mindustry.content.Blocks;
import mindustry.game.Rules;
import arc.*;
import arc.util.Log;
import mindustry.type.*;
import mindustry.world.*;
import static mindustry.Vars.*;

public class DefenseCheck{
    static boolean structure(Tile t){
        return t.build!=null && !t.block().name.equals("starlight-astral-colossal-tree");
    }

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

    // With a reference map, preserve its ore layout, including deposits under former drills.
    static void exportEmpty(Planet p,int id) throws Exception{
        String number=String.format(java.util.Locale.ROOT,"%03d",id);
        String file="Mortarian-"+number+"-T6.msav";
        var out=new arc.files.Fi("frames/"+file);
        var reference=new arc.files.Fi("reference/"+file);
        var rules=state.rules;
        rules.sector=null;
        if(reference.exists()){
            logic.reset();
            editor.beginEdit(mindustry.io.MapIO.createMap(reference,true));
        }
        int n=world.width()*world.height();
        var floors=new Block[n];
        var blocks=new Block[n];
        var overlays=new Block[n];
        var ores=new java.util.HashSet<Block>();
        int spawns=0;
        for(var t:world.tiles){
            floors[t.array()]=t.floor();
            blocks[t.array()]=!structure(t)?t.block():Blocks.air;
            overlays[t.array()]=t.overlay();
            if(t.overlay()==Blocks.spawn)spawns++;
            if(t.drop()!=null)ores.add(t.overlay());
        }
        check(ores.size()==6 && spawns>0,"missing ore or spawn "+id);
        for(var t:world.tiles)if(structure(t) && t.isCenter())t.setAir();
        state.rules=rules;
        String title="T6 毁灭以上 · 莫塔里安 "+number;
        var tags=arc.struct.StringMap.of("name",title,"description",title+" ｜ 威胁值 1.20",
            "rules",mindustry.io.JsonIO.write(rules));
        mindustry.io.MapIO.writeMap(out,new mindustry.maps.Map(out,world.width(),world.height(),tags,true));
        logic.reset();
        var map=mindustry.io.MapIO.createMap(out,true);
        check(map.name().equals(title) && map.rules().planet==p && !map.rules().attackMode,"metadata");
        editor.beginEdit(map);
        for(var t:world.tiles){
            int i=t.array();
            check(!structure(t) && floors[i]==t.floor() && blocks[i]==t.block() && overlays[i]==t.overlay(),"changed tile "+t);
        }
        Log.info("FORT @ no buildings, @ ore types, @ tiles verified",id,ores.size(),n);
    }

    static boolean exportOres(int id,int tier) throws Exception{
        String file=String.format(java.util.Locale.ROOT,"Mortarian-%03d-T%d.msav",id,tier);
        var ref=new arc.files.Fi("reference/"+file);
        if(!ref.exists())return false;
        var out=new arc.files.Fi("frames/"+file);
        var map=mindustry.io.MapIO.createMap(ref,true);
        check(map.width==world.width() && map.height==world.height(),"size "+file);
        int n=map.width*map.height;
        var generated=new Block[n];
        for(var t:world.tiles)if(t.drop()!=null)generated[t.array()]=t.overlay();
        logic.reset();
        editor.beginEdit(map);
        state.rules=map.rules();
        String raw=map.tags.get("genfilters","");
        if(!raw.isEmpty()){
            var filters=maps.readFilters(raw);
            filters.removeAll(f->f instanceof mindustry.maps.filters.OreFilter);
            map.tags.put("genfilters",mindustry.io.JsonIO.write(filters));
        }
        var blocks=new Block[n];
        var floors=new Block[n];
        var overlays=new Block[n];
        var teams=new int[n];
        int added=0, buildings=0;
        for(var t:world.tiles){
            int i=t.array();
            blocks[i]=t.block();
            floors[i]=t.floor();
            teams[i]=t.team().id;
            if(structure(t) && t.isCenter())buildings++;
            if(generated[i]!=null && t.overlay()==Blocks.air && t.block()==Blocks.air && !t.floor().isLiquid){
                t.setOverlay(generated[i]);
                added++;
            }
            overlays[i]=t.overlay();
        }
        mindustry.io.MapIO.writeMap(out,new mindustry.maps.Map(out,map.width,map.height,map.tags,true));
        logic.reset();
        var saved=mindustry.io.MapIO.createMap(out,true);
        check(saved.name().equals(map.name()) && saved.rules().planet==map.rules().planet,"metadata "+file);
        check(saved.tags.get("genfilters","").equals(map.tags.get("genfilters","")),"filters "+file);
        editor.beginEdit(saved);
        var ores=new java.util.HashSet<Block>();
        for(var t:world.tiles){
            int i=t.array();
            check(blocks[i]==t.block() && floors[i]==t.floor() && teams[i]==t.team().id
                && overlays[i]==t.overlay(),"changed tile "+t);
            if(t.drop()!=null)ores.add(t.overlay());
        }
        check(ores.size()==Math.min(6,tier+2),"minerals "+file);
        Log.info("FORT ores @ types @ added @ buildings @",file,ores.size(),added,buildings);
        return true;
    }

    static void start(){
        try{
            var p=content.planet("starlight-mortarian");
            directLandings(p);
            p.updateBaseCoverage();
            int[] counts=new int[6];
            float[] threats={.15f,.35f,.6f,.85f,1f,1.2f};
            for(var sector:p.sectors){
                if(sector==p.getStartSector()){
                    check(sector.preset!=null && sector.hasEnemyBase(),"landing attack preset");
                    continue;
                }
                check(!sector.generateEnemyBase && !sector.hasEnemyBase(),"unexpected attack sector "+sector.id);
                int level=java.util.Arrays.binarySearch(threats,sector.threat);
                if(level<0)continue;
                counts[level]++;
                logic.reset();
                world.loadSector(sector,new WorldParams());
                check(!state.rules.attackMode && state.rules.winWave>0,"objective "+sector.id);
                for(var t:world.tiles)check(!structure(t) || t.build==state.rules.defaultTeam.core(),"unexpected base "+t);
                if(level==5)exportEmpty(p,sector.id);
                if(level==5 || exportOres(sector.id,level+1)){
                    logic.reset();
                    world.loadSector(sector,new WorldParams());
                }
                for(var t:world.tiles)if(t.drop()!=null)t.clearOverlay();
                var core=state.rules.defaultTeam.core();
                check(core!=null && state.rules.waveTeam.core()==null,"cores");
                core.tile.setAir();
                for(var t:world.tiles){
                    if(t.overlay()==Blocks.spawn)t.clearOverlay();
                    check(!structure(t) && t.drop()==null && t.overlay()==Blocks.air,"non-terrain "+t);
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
                for(var t:world.tiles) check(!structure(t) && t.drop()==null && t.overlay()==Blocks.air,"roundtrip "+t);
                Log.info("FORT terrain @ threat @",sector.id,sector.threat);
            }
            for(int n:counts)check(n==5,"resource tier coverage");
            Log.info("PASS FORT");
        }catch(Throwable t){t.printStackTrace();}
        Core.app.exit();
    }
}
