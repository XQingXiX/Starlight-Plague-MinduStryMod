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
    static Block[] terrain, trees;
    static final String[] relics={"horned-skull","rib-cage","marrow-shards","long-bone","vertebra","talons","shoulder-blade","rib-fan","curved-ribs"};
    static final String props="starlight-astral-prop-";
    static final java.util.Set<Block> seenProps=new java.util.HashSet<>();

    static int treeIndex(Tile t){
        for(int i=0;i<trees.length;i++)if(t.block()==trees[i])return i;
        return -1;
    }
    static int frame=-4, treeFrame;
    static final int samples=Integer.getInteger("previewFrames",0);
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

    static long validateLanding(){
        var start=planet.getStartSector();
        var preset=start.preset;
        var rules=state.rules;
        check(start.id==0 && rules.sector==start && preset!=null && preset.unlockedNow(),"starting sector");
        check(preset.generator.map.name().equals("MoTarian-降落点") && world.width()==140 && world.height()==220,"landing map");
        check(rules.attackMode && rules.winWave==0 && rules.waves && rules.spawns.size==5,"landing objective and waves");
        check(rules.defaultTeam.core()==world.build(55,41) && rules.defaultTeam.core().block==content.block("starlight-core-pyrite"),"landing core");
        check(rules.waveTeam.core()!=null && rules.waveTeam.core()==world.build(79,190),"enemy base");
        check(world.tile(94,184).overlay()==Blocks.spawn && rules.spawns.get(1).spawn==world.tile(94,184).pos(),"landing spawn");
        for(int i=0;i<5;i++) check(rules.spawns.get(i).type==content.unit("starlight-astral-"+(i+1)),"landing group "+i);
        int processors=0;
        long hash=1;
        for(Tile tile:world.tiles){
            if(tile.block()==Blocks.worldProcessor && tile.isCenter())processors++;
            hash=31*hash+tile.floorID()*1000000L+tile.blockID()*1000L+tile.overlayID();
        }
        check(processors==1,"world processor");
        return hash;
    }

    static long validate(){
        if(state.rules.sector==planet.getStartSector())return validateLanding();
        int oreCount=switch(state.rules.sector.id){
            case 13,16,32,33,63 -> 3;
            case 6,38,62,64,80 -> 4;
            case 25,27,40,54,78 -> 5;
            case 28,42,61,68,86,5,10,44,60,82,17,20,50,51,71 -> 6;
            default -> 0;
        };
        check(!state.rules.sector.hasEnemyBase() && !state.rules.sector.info.attack,"attack sector "+state.rules.sector.id);
        check(!state.rules.attackMode && state.rules.winWave>0,"sector objective");
        check(state.rules.waveTeam.cores().isEmpty(),"enemy cores");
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
        int[] grove=new int[trees.length];
        var ores=new java.util.HashSet<Block>();
        Tile spawn=null;
        for(Tile t:world.tiles){
            check(t.build==null || t.build==core || t.block()==trees[4],"unexpected building");
            check(t.overlay()==Blocks.air || t.overlay()==Blocks.spawn ||
                (oreCount>0 && t.drop()!=null && !t.floor().isLiquid && t.overlay().name.startsWith("starlight-ore-")),"ore or overlay");
            hash=31*hash+t.floorID()*1000000L+t.blockID()*1000L+t.overlayID();
            if(t.drop()!=null)ores.add(t.overlay());
            if(t.overlay()==Blocks.spawn) spawn=t;
            if(t.floor().isDeep()){
                for(var off:arc.math.geom.Geometry.d8){
                    var other=t.nearby(off);
                    check(other==null || other.floor().isLiquid,"deep water touches shore");
                }
            }
            if(t.block().name.startsWith(props)){
                if(seenProps.add(t.block())){
                    check(t.block().region.found() && t.block().shownPlanets.contains(planet)
                        && !t.block().localizedName.equals(t.block().name),"prop sprite "+t.block());
                }
                check(!t.solid() && t.block().alwaysReplace && !t.floor().isLiquid &&
                      !t.within(core,13*tilesize),"prop obstacle "+t);
            }
            int type=treeIndex(t);
            if(type>=0){
                if(type==4){
                    check(t.build!=null && t.team()==mindustry.game.Team.derelict && !t.block().targetable && !t.block().update,"passive tree");
                    if(t.isCenter()){
                        float health=t.build.health;
                        t.build.damage(10f);
                        check(!t.build.collide(null) && t.build.health==health,"tree combat interaction");
                        for(int dx=0;dx<2;dx++)for(int dy=0;dy<2;dy++)
                            check(world.tile(t.x+dx,t.y+dy).build==t.build,"split tree");
                    }
                }
                grove[type]++;
                check(!t.breakable() && !t.block().canBreak(t) && !mindustry.world.Build.validBreak(state.rules.defaultTeam,t.x,t.y),"removable tree "+t);
                check(t.floor()==terrain[6] || t.floor()==terrain[7] || t.floor()==terrain[9],"tree floor");
                check(!t.solid() && t.block().alwaysReplace && !t.within(core,13*tilesize),"tree obstacle");
            }
            for(int i=0;i<terrain.length;i++){
                if(t.floor()==terrain[i] || t.block()==terrain[i] || t.overlay()==terrain[i]) counts[i]++;
            }
        }
        String[] ids={"solid-water","graphite","pyrite","mortarian-tungsten","nova-slag","stellar-flare-ore"};
        for(int i=0;i<oreCount;i++)check(ores.contains(content.block("starlight-ore-"+ids[i])),"missing "+ids[i]);
        check(ores.size()==oreCount,"sector minerals "+state.rules.sector);
        for(int i=0;i<counts.length;i++) check(counts[i]>0,"missing "+terrain[i]);
        for(int i=0;i<grove.length;i++)check(grove[i]>0,"missing tree "+trees[i]);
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
            for(int dx=-1;dx<=1;dx++)site.nearby(dx,2).setBlock(Blocks.stoneWall);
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
                for(int i=0;i<300;i++)site.nearby(0,1).build.updateTile();
                check(site.block()==mat,"blocked T1 "+test+" "+team.data().getCount(t1));
                --count;
                world.tile(10+5*(count%15),10+5*(count/15)).setAir();
                for(int i=0;i<300;i++)site.nearby(0,1).build.updateTile();
                check(site.block()==t1,"refill "+cap);
                site.setAir();
            }
            for(int dx=-1;dx<=1;dx++)site.nearby(dx,2).setAir();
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
                content.block("starlight-astral-sand"),content.block("starlight-astral-cliff"),content.block("starlight-astral-slate"),
                content.block("starlight-astral-bloom-water"),content.block("starlight-astral-spore-moss"),
                content.block("starlight-astral-tainted-sand"),content.block("starlight-astral-cyst-crag"),
                content.block("starlight-astral-vein-slate"),content.block("starlight-astral-reef-crag"),
                content.block("starlight-astral-shoal"),content.block("starlight-astral-bloom-shoal"),
                content.block("starlight-astral-deep-sea"),content.block("starlight-astral-bloom-deep-sea")};
            trees=new Block[]{content.block("starlight-astral-hollow-tree"),content.block("starlight-astral-fork-tree"),
                content.block("starlight-astral-crooked-tree"),content.block("starlight-astral-giant-tree"),content.block("starlight-astral-colossal-tree")};
            int[] widths={96,160,64,128,48,64,96,128,96}, heights={96,96,64,64,48,64,96,96,64};
            for(int i=0;i<relics.length;i++){
                var b=content.block(props+relics[i]);
                check(b.size==1 && b.region.width==widths[i] && b.region.height==heights[i],"relic "+b);
            }
            check(trees[4].region.width==512 && trees[4].region.height==512 && trees[4].size==2,"colossal tree");
            for(String part:new String[]{"ember","azure","heart"})
                check(Core.atlas.find(trees[4].name+"-"+part).found(),"tree layer "+part);
            check(trees[3].region.width==256 && trees[3].region.height==256 && trees[3].size==1,"giant crown");
            for(var tree:trees)check(tree.region.found() && tree.customShadowRegion.found() && tree.shownPlanets.contains(planet),"tree sprite "+tree);
            for(int i=11;i<15;i++){
                var band=terrain[i].asFloor();
                check(band.isLiquid && band.liquidDrop==Liquids.water && band.isDeep()==(i>=13),"depth "+band);
                if(i<13)check(band.speedMultiplier>terrain[0].asFloor().speedMultiplier,"wading "+band);
            }
            var pool=terrain[5].asFloor();
            check(pool.isLiquid && pool.liquidDrop==Liquids.water && pool.speedMultiplier==terrain[0].asFloor().speedMultiplier,"infected water");
            for(int i=5;i<terrain.length;i++){
                check(terrain[i].variantRegions.length==64 && terrain[i].shownPlanets.contains(planet),"surface "+terrain[i]);
                if(i==8 || i==10)for(int k=0;k<47;k++)check(Core.atlas.find(terrain[i].name+"-"+k).found(),"rim "+i+"/"+k);
            }
            for(int i=0;i<terrain.length;i++) for(var r:terrain[i].variantRegions) check(r.found(),"sprite "+terrain[i]);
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
            check(generate(0,1)==baseline,"fixed landing map");
            Log.info("PASS MORTARIAN landing @",planet.getStartSector().preset.localizedName);
            for(int i=1;i<planet.sectors.size;i++) check(generate(i,0)!=baseline,"sector "+i);
            check(seenProps.size()==24,"decorations "+seenProps);
            Log.info("PASS MORTARIAN props @",seenProps.size());
            long t6=generate(17,0);
            check(generate(17,1)!=t6 && generate(17,0)==t6,"T6 seed repeat");
            var t6Save=new arc.files.Fi("t6.msav");
            mindustry.io.SaveIO.save(t6Save);
            logic.reset();
            mindustry.io.SaveIO.load(t6Save);
            check(validate()==t6,"save T6");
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
            // The terrain preview and colony stress test use a full-sized procedural sector.
            generate(1,0);
            checkLimits(save);
            generate(1,0);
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
            }else{
                int x=0,y=0,best=-1;
                for(int a=20;a<236;a+=3)for(int b=20;b<250;b+=3){
                    int[] count=new int[terrain.length];
                    int[] types=new int[trees.length];
                    for(int i=a;i<a+32;i++)for(int j=b;j<b+18;j++){
                        Tile t=world.tile(i,j);
                        int type=treeIndex(t);
                        if(type>=0 && i>=a+3 && i<a+29 && j>=b+3 && j<b+15)types[type]++;
                        for(int k=0;k<terrain.length;k++) if((t.block()==Blocks.air?t.floor():t.block())==terrain[k]) count[k]++;
                    }
                    int score=0;
                    for(int k=5;k<count.length;k++)score+=Math.min(55,count[k]);
                    if(frame==1)score+=Math.min(110,count[5])+Math.min(110,count[7]);
                    else score=3*Math.min(105,count[8])+3*Math.min(105,count[10])+2*Math.min(100,count[9])+Math.min(80,count[3])+Math.min(70,count[1]);
                    if(frame==3){
                        score=Math.min(80,count[6])+Math.min(70,count[7])+Math.min(65,count[5]);
                        for(int n:types)score+=Math.min(1,n)*160+Math.min(3,n)*24;
                    }
                    if(frame==4){
                        score=0;
                        for(int n:new int[]{0,5,11,12,13,14})score+=Math.min(60,count[n]);
                        score+=Math.min(65,count[2]+count[7]);
                    }
                    if(score>best){best=score;x=a;y=b;}
                }
                if(frame==3){
                    for(var tile:world.tiles)if(tile.block()==trees[4] && tile.isCenter()){
                        x=Math.max(5,Math.min(252,tile.x-15));
                        y=tile.y-8;
                        break;
                    }
                }
                Draw.proj(x*8-4,y*8-4,256,144);
                for(int i=x-1;i<=x+32;i++)for(int j=y-1;j<=y+18;j++){
                    Tile t=world.tile(i,j);
                    t.floor().drawBase(t);
                    if(t.floor().isLiquid) t.floor().drawNonLayer(t,mindustry.graphics.CacheLayer.normal);
                }
                for(int i=x-1;i<=x+32;i++)for(int j=y-1;j<=y+18;j++){
                    Tile t=world.tile(i,j);
                    if(t.block()==terrain[3] || t.block()==terrain[8] || t.block()==terrain[10])t.block().drawBase(t);
                }
                float clock=arc.util.Time.time;
                if(frame==3 && samples>0)arc.util.Time.time=treeFrame*19f*arc.math.Mathf.PI2/samples;
                for(int i=x-4;i<=x+35;i++)for(int j=y-4;j<=y+21;j++){
                    Tile t=world.tile(i,j);
                    if(treeIndex(t)>=0 || t.block().name.startsWith(props))t.block().drawBase(t);
                }
                arc.util.Time.time=clock;
            }
            Draw.flush();
            Draw.proj(m);
            if(frame==3 && samples>0){
                ScreenUtils.saveScreenshot(Core.files.absolute("frames/crown-"+treeFrame+".png"));
                if(++treeFrame<samples){frame--;return;}
            }
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/"+(frame==0?"planet":frame==1?"terrain":frame==2?"crags":frame==3?"trees":"water")+".png"));
            if(frame==4){
                // Separate close-up using the game's floor and prop renderers.
                Draw.proj(80*8-4,80*8-4,160,90);
                for(int i=80;i<100;i++)for(int j=80;j<92;j++){
                    var t=world.tile(i,j);
                    t.setFloor(terrain[9].asFloor());
                    t.floor().drawBase(t);
                }
                for(int i=0;i<relics.length;i++){
                    var t=world.tile(83+6*(i%3),89-4*(i/3));
                    t.setBlock(content.block(props+relics[i]));
                    t.block().drawBase(t);
                }
                Draw.flush();
                Draw.proj(m);
                ScreenUtils.saveScreenshot(Core.files.absolute("frames/remains.png"));
                Log.info("PASS MORTARIAN");
                Core.app.exit();
            }
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }
}
