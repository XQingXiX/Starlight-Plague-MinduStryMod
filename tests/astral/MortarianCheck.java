package test;

import arc.*;
import arc.graphics.g2d.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.world.*;
import mindustry.type.Planet;
import static mindustry.Vars.*;

public class MortarianCheck{
    static Planet planet;
    static Block[] terrain;
    static int frame=-4;
    static void check(boolean pass,String label){
        if(!pass) throw new AssertionError(label);
    }

    static boolean tungstenVisible(){
        try{
            var hidden=Rules.class.getField("hiddenBuildItems").get(state.rules);
            return !((arc.struct.ObjectSet<?>)hidden).toSeq().contains(item -> item == Items.tungsten);
        }catch(NoSuchFieldException ignored){
            return !Items.tungsten.isHidden();
        }catch(IllegalAccessException e){
            throw new AssertionError(e);
        }
    }

    static long generate(int id,int seed){
        logic.reset();
        var params=new WorldParams();
        params.seedOffset=seed;
        world.loadSector(planet.sectors.get(id),params);
        return validate();
    }

    static long validate(){
        check(!state.rules.attackMode && state.rules.winWave>0,"survival objective");
        var core=state.rules.defaultTeam.core();
        check(core!=null && state.rules.sector.planet==planet,"campaign core");
        check(tungstenVisible(),"hidden tungsten on Mortarian");
        check(!state.rules.isBanned(content.block("starlight-astral-foundry")),"T5 allowed");
        check(state.rules.waves && !state.rules.spawns.isEmpty(),"waves");
        for(var g:state.rules.spawns){
            check(g.type.name.matches("starlight-astral-([1-9]|1[0-5])"),"unexpected wave unit "+g.type);
            check(g.effect!=content.statusEffect("starlight-pollution") && g.payloads==null,"infected wave");
        }
        check(!state.rules.isBanned(Blocks.duo),"vanilla buildings");
        long hash=1;
        int[] counts=new int[terrain.length];
        Tile spawn=null;
        for(Tile t:world.tiles){
            check(t.build==null || t.build==core,"unexpected building");
            check(t.drop()==null && (t.overlay()==Blocks.air || t.overlay()==Blocks.spawn),"ore or overlay");
            hash=31*hash+t.floorID()*1000000L+t.blockID()*1000L+t.overlayID();
            if(t.overlay()==Blocks.spawn) spawn=t;
            for(int i=0;i<terrain.length;i++){
                if(t.floor()==terrain[i] || t.block()==terrain[i] || t.overlay()==terrain[i]) counts[i]++;
            }
        }
        for(int i=0;i<counts.length;i++) check(counts[i]>0,"missing "+terrain[i]);
        check(spawn!=null && world.getDarkness(spawn.x,spawn.y)==0,"spawn");
        var queue=new java.util.ArrayDeque<Tile>();
        var visited=new java.util.HashSet<Tile>();
        queue.add(spawn);
        while(!queue.isEmpty()){
            Tile t=queue.remove();
            for(int i=0;i<4;i++){
                Tile n=t.nearby(i);
                if(n==null || !visited.add(n)) continue;
                if(n.build==core) return hash;
                if(!n.solid() && !n.floor().isLiquid) queue.add(n);
            }
        }
        throw new AssertionError("blocked path");
    }

    static void checkLimits(arc.files.Fi save){
        var team=state.rules.waveTeam;
        var mat=content.block("starlight-blight-mat");
        var t1=content.block("starlight-blight-factory-t1");
        var t2=content.block("starlight-blight-factory-t2");
        var original=planet.campaignRules.difficulty;
        float delta=Time.delta;
        Time.delta=1f;
        try{
            state.wave=20;
            for(int i=0;i<100;i++)world.tile(10+5*(i%15),10+5*(i/15)).setBlock(t1,team);
            for(int i=0;i<20;i++)world.tile(10+5*(i%10),45+5*(i/10)).setBlock(t2,team);
            mindustry.io.SaveIO.save(save);
            logic.reset();
            mindustry.io.SaveIO.load(save);
            check(team.data().getCount(t1)==100 && team.data().getCount(t2)==20,"factory counts after reload");
            var site=world.tile(90,25);
            int count=100;
            record Limit(int wave,Difficulty difficulty,int cap){}
            for(var test:new Limit[]{
                new Limit(101,Difficulty.normal,100),
                new Limit(61,Difficulty.normal,80),
                new Limit(31,Difficulty.normal,60),
                new Limit(21,Difficulty.normal,40),
                new Limit(20,Difficulty.eradication,30),
                new Limit(20,Difficulty.hard,25),
                new Limit(20,Difficulty.normal,20),
                new Limit(20,Difficulty.easy,15),
                new Limit(20,Difficulty.casual,10)
            }){
                state.wave=test.wave();
                planet.campaignRules.difficulty=test.difficulty();
                int cap=test.cap();
                while(count>cap){
                    --count;
                    world.tile(10+5*(count%15),10+5*(count/15)).setAir();
                }
                for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)site.nearby(x,y).setBlock(mat,team);
                for(int i=0;i<300;i++)site.build.updateTile();
                check(site.block()==mat,"blocked T1 "+test+" "+team.data().getCount(t1));
                --count;
                world.tile(10+5*(count%15),10+5*(count/15)).setAir();
                for(int i=0;i<300;i++)site.build.updateTile();
                check(site.block()==t1,"refill "+cap);
                site.setAir();
            }
            state.wave=21;
            planet.campaignRules.difficulty=Difficulty.normal;
            var source=world.tile(10,10);
            for(int i=0;i<60000 && source.block()==t1;i++)source.build.updateTile();
            check(source.block()==t1 && team.data().getCount(t2)==20,"T2 cap");
            state.wave=31;
            for(int i=0;i<60000 && source.block()==t1;i++)source.build.updateTile();
            check(source.block()==t2 && team.data().getCount(t2)==21,"T2 cap growth");
            Log.info("PASS FACTORY LIMITS");
        }finally{
            Time.delta=delta;
            planet.campaignRules.difficulty=original;
        }
    }

    static void start(){
        try{
            planet=content.planet("starlight-mortarian");
            check(!mods.getMod("starlight").hasContentErrors(),"content errors");
            check(planet.alwaysUnlocked && planet.accessible && planet.isLandable(),"landing");
            check(planet.techTree!=Planets.serpulo.techTree && content.block("starlight-glint").shownPlanets.contains(planet),"tech");
            terrain=new Block[]{content.block("starlight-astral-water"),content.block("starlight-astral-grass"),
                content.block("starlight-astral-sand"),content.block("starlight-astral-cliff"),content.block("starlight-astral-slate")};
            for(int i=0;i<5;i++) for(var r:terrain[i].variantRegions) check(r.found(),"sprite "+terrain[i]);
            var surfaceOre=content.block("starlight-ore-mortarian-tungsten");
            check(surfaceOre.variantRegions.length==6 && surfaceOre.itemDrop==Items.tungsten,"local tungsten");
            for(var sprite:surfaceOre.variantRegions)check(sprite.found() && sprite.width==32,"ore sprite");
            logic.reset();
            world.loadSector(Planets.serpulo.getStartSector(),new WorldParams());
            for(Tile t:world.tiles)check(t.overlay()!=Blocks.oreTungsten && t.overlay()!=surfaceOre,"unexpected Serpulo tungsten");
            check(tungstenVisible(),"hidden tungsten");
            check(content.block("starlight-tungsten-converter").shownPlanets.contains(Planets.serpulo),"conversion on Serpulo");
            check(!content.block("starlight-tungsten-converter").shownPlanets.contains(planet),"converter restricted");
            long baseline=generate(0,0);
            check(generate(0,1)!=baseline,"seed");
            for(int i=1;i<planet.sectors.size;i++) check(generate(i,0)!=baseline,"sector "+i);
            check(generate(0,0)==baseline,"repeat");
            var save=new arc.files.Fi("mortarian.msav");
            mindustry.io.SaveIO.save(save);
            logic.reset();
            mindustry.io.SaveIO.load(save);
            check(validate()==baseline,"save terrain");
            world.tile(100,100).setOverlay(surfaceOre);
            mindustry.io.SaveIO.save(save);
            logic.reset();
            mindustry.io.SaveIO.load(save);
            check(world.tile(100,100).overlay()==surfaceOre,"preserve player edits");
            checkLimits(save);
            generate(0,0);
            Log.info("MORTARIAN @ sectors, save OK",planet.sectors.size);
            state.set(mindustry.core.GameState.State.menu);
            Events.run(EventType.Trigger.uiDrawEnd,MortarianCheck::draw);
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }

    static void draw(){
        if(++frame<0)return;
        try{
            Draw.flush();
            var m=new arc.math.Mat().set(Draw.proj());
            if(frame==0){
                var p=new mindustry.graphics.g3d.PlanetParams();
                p.planet=planet;
                p.camPos.set(planet.position).scl(-1f).nor().rotate(arc.math.geom.Vec3.Y,65f).add(0f,.2f,0f).nor();
                p.zoom=.66f;
                p.drawUi=false;
                p.drawSkybox=true;
                p.alwaysDrawAtmosphere=true;
                renderer.planets.render(p);
            }else if(frame==1){
                int x=0,y=0,best=-1;
                for(int a=56;a<200;a+=3)for(int b=56;b<210;b+=3){
                    int[] count=new int[5];
                    for(int i=a;i<a+32;i++)for(int j=b;j<b+18;j++){
                        Tile t=world.tile(i,j);
                        for(int k=0;k<5;k++) if((t.block()==Blocks.air?t.floor():t.block())==terrain[k]) count[k]++;
                    }
                    int score=java.util.Arrays.stream(count).min().getAsInt();
                    if(score>best){best=score;x=a;y=b;}
                }
                Draw.proj(x*8-4,y*8-4,256,144);
                for(int i=x-1;i<=x+32;i++)for(int j=y-1;j<=y+18;j++){
                    Tile t=world.tile(i,j);
                    t.floor().drawBase(t);
                    if(t.floor()==terrain[0]) t.floor().drawNonLayer(t,mindustry.graphics.CacheLayer.normal);
                }
                for(int i=x-1;i<=x+32;i++)for(int j=y-1;j<=y+18;j++){
                    Tile t=world.tile(i,j);
                    if(t.block()==terrain[3])t.block().drawBase(t);
                }
            }
            Draw.flush();
            Draw.proj(m);
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/"+(frame==0?"planet":"terrain")+".png"));
            if(frame==1){Log.info("PASS MORTARIAN");Core.app.exit();}
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }
}
