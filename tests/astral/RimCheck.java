package test;

import arc.*;
import arc.graphics.g2d.*;
import arc.scene.ui.TextButton;
import arc.struct.Seq;
import arc.util.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.world.*;
import mindustry.world.blocks.distribution.MassDriver;
import mindustry.world.blocks.distribution.MassDriver.MassDriverBuild;
import static mindustry.Vars.*;

public class RimCheck{
    static Block mat;
    static final String key="starlight-legendary";
    static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    static void step(){
        Time.delta=1;
        Events.fire(EventType.Trigger.afterGameUpdate);
    }
    static int active() throws Exception{
        var field=mat.getClass().getDeclaredField("rim");
        field.setAccessible(true);
        var buckets=(Seq<?>)field.get(mat);
        int count=0;
        for(var b:buckets)count+=((Seq<?>)b).size;
        return count;
    }
    static class Counter extends SpriteBatch{
        int sprites;
        @Override protected void draw(TextureRegion r,float x,float y,float ox,float oy,float w,float h,float rot){sprites++;}
        int sample(Building b,int span,float cx,float zoom){
            sprites=0;
            Core.camera.width=span*8;
            Core.camera.height=span*4;
            Core.camera.position.set(cx,b.y);
            float previous=renderer.camerascale;
            try{
                renderer.camerascale=zoom;
                Draw.batch(this,()->{b.draw();b.drawCracks();});
            }finally{renderer.camerascale=previous;}
            return sprites;
        }
    }
    static void setup(boolean carpet){
        logic.reset();
        state.rules.waves=false;
        state.rules.canGameOver=false;
        state.rules.planet=Planets.serpulo;
        world.loadGenerator(128,128,tiles->{
            tiles.fill();
            for(Tile t:tiles){
                t.setFloor(Blocks.stone.asFloor());
                if(carpet && t.x>=10 && t.x<110 && t.y>=10 && t.y<110)t.setBlock(mat,Team.crux);
            }
            tiles.get(4,4).setBlock(Blocks.coreShard,Team.sharded);
            tiles.get(118,118).setOverlay(Blocks.spawn);
        });
        player.team(Team.sharded);
        state.set(mindustry.core.GameState.State.playing);
    }
    static void campaignIsolation(){
        setup(false);
        state.rules.sector=Planets.serpulo.sectors.get(99);
        state.wave=45;
        var patch=world.tile(40,40);
        patch.setBlock(mat,Team.sharded);
        var nest=world.tile(70,70);
        nest.setBlock(content.block("starlight-blight-factory-t1"),Team.sharded);
        var node=world.tile(90,90);
        node.setBlock(content.block("starlight-blight-node"),Team.sharded);
        for(int i=0;i<3600;i++){
            step();
            nest.build.updateTile();
            node.build.updateTile();
        }
        int count=0;
        for(Tile t:world.tiles)if(t.block().name.startsWith("starlight-blight-"))count++;
        check(count==11 && Groups.unit.isEmpty(),"Serpulo colony active "+count);
        state.rules.sector=null;
    }
    static void sandBed(){
        setup(false);
        var sector=Planets.serpulo.sectors.get(99);
        state.rules.sector=sector;
        var crop=content.block("starlight-cultivated-mat");
        var spore=content.item("starlight-dormant-spore");
        var dust=content.item("starlight-cosmic-dust");
        var site=world.tile(60,60);
        for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++){
            site.nearby(dx,dy).setFloor(Blocks.darksand.asFloor());
        }
        site.setBlock(content.block("starlight-culture-bed"),Team.sharded);
        // First eligible spot is plain sand. Its only free neighbours are dark sand.
        site.nearby(-2,-2).setFloor(Blocks.sand.asFloor());
        site.nearby(-3,-2).setOverlay(Blocks.oreCopper);
        site.nearby(-2,-3).setFloor(Blocks.sandWater.asFloor());
        site.nearby(-3,-3).setBlock(Blocks.router,Team.sharded);
        var bed=site.build;
        bed.items.add(spore,1);
        bed.items.add(dust,4);
        bed.liquids.add(Liquids.water,24);
        for(int i=0;i<120;i++){
            Time.delta=1;
            bed.power.status=1;
            bed.update();
            step();
        }
        check(site.nearby(-2,-2).block()==crop && bed.items.empty(),"Serpulo sand bed planting");
        var file=new arc.files.Fi("sand-bed.msav");
        SaveIO.save(file);
        logic.reset();
        SaveIO.load(file);
        state.set(mindustry.core.GameState.State.playing);
        check(state.rules.sector==sector,"sand bed campaign restore");
        site=world.tile(60,60);
        int children=0;
        for(int i=0;i<7200 && children==0;i++){
            step();
            if(i%60==59)for(var dir:arc.math.geom.Geometry.d8){
                var tile=site.nearby(-2,-2).nearby(dir);
                if(tile.block()==crop && tile.floor()==Blocks.darksand && tile.team()==Team.sharded)children++;
            }
        }
        check(children>0,"no cultivated spread onto dark sand after reload");
        check(site.nearby(-3,-2).block()==Blocks.air && site.nearby(-3,-2).overlay()==Blocks.oreCopper &&
            site.nearby(-2,-3).block()==Blocks.air && site.nearby(-3,-3).block()==Blocks.router,"sand crop boundaries");
        state.rules.sector=null;
        Log.info("PASS RIM SERPULO SAND BED and dark sand spread after reload");
    }

    static void crops() throws Exception{
        setup(false);
        var crop=content.block("starlight-cultivated-mat");
        check(Core.atlas.has(crop.name+"-heart"),"crop nucleus");
        var a=world.tile(25,25);
        var b=world.tile(65,65);
        a.setBlock(crop,Team.sharded);
        b.setBlock(mat,Team.crux);
        check(a.build.getClass()==b.build.getClass(),"crop rim type "+a.build.getClass());
        // Remove each new daughter immediately, so only the original two clocks advance.
        int farm=0,wild=0;
        for(int trial=0;trial<2000;trial++){
            Time.delta=60;
            a.build.updateTile();b.build.updateTile();
            for(var dir:arc.math.geom.Geometry.d8){
                var t=a.nearby(dir);
                if(t.block()==crop){farm++;t.setAir();}
                var u=b.nearby(dir);
                if(u.block()==mat){wild++;u.setAir();}
            }
            if(trial==0)check(wild==0,"early wild roll");
        }
        check(farm>310 && farm<490 && wild>135 && wild<265,"rolls "+farm+"/"+wild);
        Log.info("RIM crop trials @ wild @",farm,wild);
        setup(false);
        for(int i=40;i<45;i++)for(int j=40;j<45;j++)world.tile(i,j).setBlock(crop,Team.sharded);
        step();
        check(active()==16,"cultivated rim "+active());
        world.tile(42,42).setAir();step();
        check(active()==24,"cultivated hole");
        world.tile(42,42).setBlock(crop,Team.sharded);step();
        check(active()==16,"cultivated seal");
        var save=new arc.files.Fi("cultivated.msav");
        SaveIO.save(save);logic.reset();SaveIO.load(save);
        state.set(mindustry.core.GameState.State.playing);
        check(active()==16 && world.tile(42,42).block()==crop,"crop reload");
        var ore=world.tile(45,42);ore.setOverlay(Blocks.oreCopper);
        var water=world.tile(45,43);water.setFloor(Blocks.water.asFloor());
        var router=world.tile(45,44);router.setBlock(Blocks.router,Team.crux);
        state.rules.sector=Planets.serpulo.sectors.get(99);
        for(int i=0;i<1800;i++)step();
        int count=0;
        for(var t:world.tiles){
            if(t.block()==crop)count++;
            check(!t.block().name.startsWith("starlight-blight-"),"wild conversion "+t.block());
        }
        state.rules.sector=null;
        check(count>25 && ore.block()==Blocks.air && water.block()==Blocks.air &&
            router.team()==Team.crux && router.block()==Blocks.router,"crop boundaries "+count);
        Log.info("PASS RIM CROPS @",count);
    }

    static void edges() throws Exception{
        mat=content.block("starlight-blight-mat");
        setup(true);
        step();
        check(active()==396,"initial rim "+active());
        check(!Groups.build.contains(b->b.block==mat),"regular mat updates");
        var center=world.tile(64,64);
        center.setAir();step();
        check(active()==404,"hole "+active());
        center.setBlock(mat,Team.sharded);step();
        check(active()==405,"enemy tissue");
        center.build.changeTeam(Team.crux);step();
        check(active()==396,"reseal");
        center.setBlock(content.block("starlight-blight-factory-t1"),Team.crux);step();
        check(active()==396,"full nest");
        center.setAir();step();
        check(active()==412,"nest hole "+active());
        for(int i=-1;i<=1;i++)for(int k=-1;k<=1;k++)center.nearby(i,k).setBlock(mat,Team.crux);
        step();
        check(active()==396,"repair");
        var b=center.build;
        var counter=new Counter();
        Time.time+=60;
        int near=counter.sample(b,160,b.x,2f),mid=counter.sample(b,48,b.x,1.99f);
        int far=counter.sample(b,200,b.x,1f),outside=counter.sample(b,48,0,2.01f);
        check(counter.sample(b,200,b.x,2.01f)>4,"wide zoom");
        b.health=b.maxHealth/2;
        check(counter.sample(b,48,0,1.99f)==0,"offscreen cracks");
        counter.dispose();
        check(near>4 && mid==4 && far==4 && outside==0,"LOD "+near+"/"+mid+"/"+far+"/"+outside);
        var save=new arc.files.Fi("rim.msav");
        SaveIO.save(save);logic.reset();SaveIO.load(save);
        state.set(mindustry.core.GameState.State.playing);
        check(active()==396 && world.tile(64,64).build.isValid(),"rim reload "+active());
        Log.info("RIM 10000 patches, @ active, sprites @/@/@/@, save OK",active(),near,mid,far,outside);
        for(int i=0;i<180;i++)step();
        check(active()!=396,"sleeping edge");
    }
    static void difficulty(){
        var dialog=ui.campaignRules;
        var mort=content.planet("starlight-mortarian");
        mort.campaignRules.difficulty=Difficulty.eradication;
        dialog.show(mort);
        int[] frame={0};
        Events.run(EventType.Trigger.uiDrawEnd,()->{
            try{
                TextButton legend=dialog.cont.find(key);
                check(legend!=null && legend.getButtonGroup().getButtons().size==6,"missing choice");
                var original=(TextButton)legend.getButtonGroup().getButtons().get(4);
                check(legend.getButtonGroup().getAllChecked().size==1,"exclusive");
                switch(++frame[0]){
                    case 25 -> {
                        check(original.isChecked() && !legend.isChecked(),"initial eradication");
                        original.fireClick();
                        legend.fireClick();
                    }
                    case 35 -> {
                        check(legend.isChecked(),"legendary selected");
                        Events.fire(new EventType.ResizeEvent());
                    }
                    case 50 -> {
                        check(legend.isChecked() && !original.isChecked(),"resize");
                        check(legend.x>original.x && legend.y==original.y && legend.getWidth()==original.getWidth(),"alignment");
                        ScreenUtils.saveScreenshot(Core.files.absolute("frames/legendary.png"));
                        dialog.hide(null);
                        dialog.show(Planets.erekir);
                    }
                    case 75 -> {
                        check(legend.isChecked(),"global choice");
                        original.fireClick();
                        dialog.hide(null);
                        dialog.show(mort);
                    }
                    case 105 -> {
                        check(!legend.isChecked() && original.isChecked() && !Core.settings.getBool(key),"restored difficulty");
                        ScreenUtils.saveScreenshot(Core.files.absolute("frames/vanilla.png"));
                        Log.info("PASS DIFFICULTY");
                        Core.app.exit();
                    }
                }
            }catch(Throwable e){e.printStackTrace();Core.app.exit();}
        });
    }

    // With 30 T1 factories already present no native preset can grow a 31st
    // before wave 21. Exercise the host's actual Legendary toggle and save.
    static void factoryLimit(TextButton box) throws Exception{
        var rules=state.rules;
        var enemy=rules.waveTeam;
        rules.planet=content.planet("starlight-mortarian");
        state.wave=1;
        var nest=content.block("starlight-blight-factory-t1");
        for(int i=0;i<30;i++)world.tile(12+i%6*12,12+i/6*12).setBlock(nest,enemy);
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)
            world.tile(96+dx,76+dy).setBlock(mat,enemy);
        var colonyField=mat.getClass().getDeclaredField("colony");colonyField.setAccessible(true);
        var colony=colonyField.get(mat);
        var form=colony.getClass().getDeclaredMethod("formFromEdge",Building.class);
        form.setAccessible(true);
        var edge=world.build(95,76);
        check(!(Boolean)form.invoke(colony,edge),"native factory cap");
        box.fireClick();
        check((Boolean)form.invoke(colony,edge) && world.tile(96,76).block()==nest,"legendary T1 cap");
        var near=world.tile(98,76);
        near.setBlock(mat,enemy);
        world.tile(99,76).setBlock(mat,enemy);
        mat.getClass().getMethod("sealTouched",Team.class,float.class,float.class,float.class)
            .invoke(null,Team.sharded,near.build.x,near.build.y,2f);
        var roll=colony.getClass().getDeclaredMethod("rollSpread");roll.setAccessible(true);
        int hits=0;
        for(int i=0;i<10000;i++)if((Boolean)roll.invoke(colony))hits++;
        check(hits>850 && hits<1150,"legendary growth "+hits);
        Log.info("PASS PURGE legendary factory 31 on wave 1, spread @ / 10000",hits);
    }

    static void waves() throws Exception{
        setup(false);
        ui.campaignRules.show(Planets.serpulo);
        TextButton box=ui.campaignRules.cont.find(key);
        check(box!=null && box.getText().toString().equals("传奇"),"legendary button");
        var group=box.getButtonGroup();
        check(group.getButtons().size==6 && group.getButtons().peek()==box,"six difficulty choices");
        var normal=(TextButton)group.getButtons().get(Difficulty.normal.ordinal());
        var rules=state.rules;
        var enemy=rules.waveTeam;
        var original=spawner;
        factoryLimit(box);
        check(Core.settings.getBool(key) && rules.unitHealth(enemy)==2.5f && rules.unitHealth(Team.sharded)==1,"enabled "+box.isChecked()+" "+Core.settings.getBool(key)+" "+rules.unitHealth(enemy));
        box.fireClick();
        box.parent.act(0);
        check(box.isChecked() && group.getAllChecked().size==1 && Core.settings.getBool(key),"repeat choice");
        var save=new arc.files.Fi("legendary.msav");
        SaveIO.save(save);logic.reset();SaveIO.load(save);
        state.set(mindustry.core.GameState.State.playing);
        check(state.rules.unitHealth(enemy)==2.5f,"health on reload");
        var saved=world.build(98,76);
        check(saved!=null && !(Boolean)mat.getClass().getMethod("canSeal",Building.class).invoke(null,saved),"persistent purge");
        var factory=world.build(96,76);
        var seal=factory.getClass().getSuperclass().getDeclaredField("sealed");seal.setAccessible(true);
        check(!seal.getBoolean(factory) && (Boolean)mat.getClass().getMethod("canSeal",Building.class).invoke(null,world.build(99,76)),
            "purge propagated to neighboring factory or mat on reload");
        Log.info("PASS PURGE saved sector, local seal only");
        normal.fireClick();
        check(normal.isChecked() && !box.isChecked() && state.rules.unitHealth(enemy)==1 && spawner==original,"restore");
        for(var diff:Difficulty.values()){
            for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian"),null}){
                setup(false);
                rules=state.rules;
                if(planet!=null){
                    rules.sector=planet.getStartSector();
                    planet.campaignRules.difficulty=diff;
                    planet.campaignRules.apply(planet,rules);
                }
                float nativeHp=rules.unitHealth(enemy),building=rules.blockHealth(enemy);
                var ground=new SpawnGroup(UnitTypes.dagger);
                ground.unitAmount=3;
                var boss=new SpawnGroup(UnitTypes.flare);
                boss.effect=StatusEffects.boss;
                boss.unitAmount=1;
                rules.spawns=Seq.with(ground,boss);
                world.tile(118,10).setOverlay(Blocks.spawn);
                spawner.reset();
                rules.waves=true;
                state.wave=1;
                box.fireClick();
                check(rules.unitHealth(enemy)==2.5f && rules.blockHealth(enemy)==building,"health "+planet+" "+diff);
                spawner.spawnEnemies();
                int n=Groups.unit.count(u->u.team==enemy && u.type==UnitTypes.dagger);
                int m=Groups.unit.count(u->u.team==enemy && u.type==UnitTypes.flare);
                check(n==18 && m==6,"count "+n+"/"+m+" "+planet+" "+diff);
                var vanilla=(TextButton)group.getButtons().get(diff.ordinal());
                vanilla.fireClick();
                check(vanilla.isChecked() && !box.isChecked() && !Core.settings.getBool(key),"vanilla choice "+diff);
                check(rules.unitHealth(enemy)==nativeHp && spawner==original,"native "+diff);
                state.rules.sector=null;
            }
        }
        setup(false);
        state.rules.pvp=true;
        box.fireClick();
        check(state.rules.unitHealth(enemy)==1 && spawner==original,"pvp");
        Log.info("LEGENDARY all presets, 3 planets and custom, boss, save, rollback OK");
    }
    static void refinery(){
        setup(false);
        Time.delta=1;
        var block=content.block("starlight-large-lumen-refinery");
        var crystal=content.item("starlight-stardust");
        var fluid=content.liquid("starlight-lumina");
        for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
            boolean[] found={false};
            planet.techTree.each(n->{if(n.content==block && n.parent.content==content.block("starlight-star-refinery"))found[0]=true;});
            check(found[0],"refinery research "+planet);
        }
        for(String suffix:new String[]{"","-rotor","-glow"})check(Core.atlas.has(block.name+suffix),"layer "+suffix);
        var tile=world.tile(50,50);
        tile.setBlock(block,Team.sharded);
        var b=tile.build;
        b.items.add(crystal,4);
        b.liquids.add(Liquids.water,20);
        for(int i=0;i<60;i++){b.power.status=0;b.update();}
        check(b.liquids.get(Liquids.water)==20 && b.items.total()==4,"unpowered refinery");
        for(int i=0;i<60;i++){b.power.status=1;b.update();}
        check(b.items.empty() && b.liquids.get(Liquids.water)<.001f && Math.abs(b.liquids.get(fluid)-20)<.001f,
            "refinery "+b.items.total()+" water "+b.liquids.get(Liquids.water)+" lumina "+b.liquids.get(fluid));
        b.liquids.add(Liquids.water,20);
        for(int i=0;i<60;i++){b.power.status=1;b.update();}
        check(b.liquids.get(Liquids.water)==20,"no crystals");
        Log.info("PASS LARGE REFINERY");
    }
    static MassDriverBuild driver(int x,int y){
        var t=world.tile(x,y);
        t.setBlock(content.block("starlight-wormhole"),Team.sharded);
        return (MassDriverBuild)t.build;
    }

    static void drive(MassDriverBuild b){
        b.power.status=1;
        b.update();
    }

    static void wormhole() throws Exception{
        logic.reset();
        Time.delta=1f;
        state.rules.planet=Planets.serpulo;
        state.rules.canGameOver=false;
        world.loadGenerator(220,100,tiles->{
            tiles.fill();
            for(var t:tiles)t.setFloor(Blocks.stone.asFloor());
        });
        state.set(mindustry.core.GameState.State.playing);
        var out=driver(190,50);
        var block=(MassDriver)out.block;
        var cost=new mindustry.type.ItemSeq();
        for(var stack:block.requirements)cost.add(stack.item,stack.amount);
        String[] materials={"cosmic-dust","stardust","nova-slag","stellar-flare-ore","flare-alloy","starcore","stellar-remnant"};
        int[] amounts={1000,2000,600,400,200,50,100};
        check(block.requirements.length==materials.length,"wormhole ingredient count");
        for(int i=0;i<materials.length;i++)
            check(cost.get(content.item("starlight-"+materials[i]))==amounts[i],"wormhole cost "+materials[i]);
        check(block.size==4 && block.itemCapacity==1500 && block.range==167*8 &&
            block.consPower.usage==10 && block.reload==60 && block.rotateSpeed==12,"wormhole specs");
        check(block.localizedName.equals("\"虫洞\"") && block.baseRegion.found() && block.region.found() &&
              block.fullIcon.found(),"wormhole art/name "+block.localizedName);
        for(var planet:new mindustry.type.Planet[]{Planets.serpulo,Planets.erekir,content.planet("starlight-mortarian")}){
            boolean[] found={false};
            planet.techTree.each(n->{if(n.content==block)found[0]=true;});
            check(found[0],"wormhole tech "+planet);
        }
        var a=driver(23,50);
        var far=driver(22,40);
        var vanilla=(MassDriver)Blocks.massDriver;
        check(block.shootSound==vanilla.shootSound && block.receiveSound==vanilla.receiveSound &&
              block.shootSoundVolume==vanilla.shootSoundVolume,"wormhole mass driver sounds");
        check(block.knockback==0,"recoil");
        a.configured(null,out.pos());
        check(a.link==out.pos(),"wormhole config");
        out.configured(null,a.pos());
        check(out.link==-1 && a.link==out.pos(),"reciprocal config");
        out.configured(null,new arc.math.geom.Point2(-167,0));
        check(out.link==-1 && !out.onConfigureBuildTapped(a),"reciprocal schematic / tap");
        out.link=a.pos();
        drive(a);drive(out);drive(a);
        check(out.link==-1 && a.link==out.pos(),"legacy reciprocal repair");
        out.power.status=0;out.update();
        far.link=out.pos();
        check(a.acceptItem(a,Items.copper) && !far.acceptItem(far,Items.copper),"wormhole range");
        a.rotation=180;
        a.items.add(Items.copper,1000);
        check(a.acceptStack(Items.lead,1500,null)==500,"mixed input capacity");
        a.items.add(Items.lead,500);
        for(int i=0;i<15;i++)drive(a);
        check(arc.math.Angles.within(a.rotation,0,.1f) && a.items.total()==1500,"unpowered target");
        out.items.add(Items.lead,1);
        drive(out);drive(a);
        check(a.items.total()==1500 && out.items.total()==1,"no room");
        var sentAt=a.getClass().getDeclaredField("sentAt");
        var arrivals=out.getClass().getDeclaredField("arrivals");
        sentAt.setAccessible(true);arrivals.setAccessible(true);
        var pulses=(arc.struct.FloatSeq)arrivals.get(out);
        check(pulses.size==0 && sentAt.getFloat(a)==Float.NEGATIVE_INFINITY,"blocked transfer pulse");
        out.items.clear();
        drive(a);
        check(a.items.empty() && out.items.get(Items.lead)==500 && out.items.get(Items.copper)==1000,"mixed arrival");
        check(pulses.size==1 && pulses.first()==Time.time && sentAt.getFloat(a)==Time.time,"paired pulses");
        var file=new arc.files.Fi("wormhole.msav");
        SaveIO.save(file);logic.reset();SaveIO.load(file);
        state.set(mindustry.core.GameState.State.playing);
        a=(MassDriverBuild)world.build(23,50);
        out=(MassDriverBuild)world.build(190,50);
        check(a.link==out.pos() && out.items.total()==1500 && a.reloadCounter==1,"wormhole reload");
        out.items.clear();
        a.items.add(Items.copper,1500);
        for(int n=0;n<59;n++){drive(out);drive(a);}
        check(a.items.total()==1500,"early launch");
        drive(out);drive(a);
        check(out.items.total()==1500 && a.items.empty(),"60 tick launch");
        var senders=new MassDriverBuild[]{a,driver(70,20),driver(80,75),driver(125,40)};
        for(var b:senders){
            b.link=out.pos();b.rotation=b.angleTo(out);
        }
        world.tile(194,50).setBlock(Blocks.vault,Team.sharded);
        var sink=world.build(194,50);
        int received=0;
        int[] launches=new int[4];
        for(int tick=1;tick<=1800;tick++){
            drive(out);
            received+=sink.items.total();
            sink.items.clear();
            for(int i=0;i<4;i++){
                var b=senders[i];
                if(b.items.empty())b.items.add(Items.copper,1500);
                drive(b);
                if(b.items.empty())launches[i]++;
            }
            check(out.items.total()<=1500,"wormhole overflow");
        }
        Log.info("WORMHOLE received @, launches @",received,java.util.Arrays.toString(launches));
        check(received==150000 && out.items.total()==1500,"wormhole throughput "+received);
        for(int count:launches)check(count==25,"wormhole fairness");
        var incoming=out.getClass().getDeclaredField("incoming");
        incoming.setAccessible(true);
        check(incoming.getInt(out)==4,"all connected inputs");
        senders[0].configured(null,-1);
        senders[1].tile.setAir();
        check(incoming.getInt(out)==2,"disconnect and removal");
        senders[2].configured(null,senders[3].pos());
        check(incoming.getInt(out)==1 && incoming.getInt(senders[3])==1,"relay");
        senders[2].configured(null,-1);
        check(incoming.getInt(senders[3])==0,"relay cleared");
        var spin=out.getClass().getDeclaredField("spin");
        spin.setAccessible(true);
        float before=spin.getFloat(out);
        drive(out);
        check(Math.abs((spin.getFloat(out)-before+360)%360-6)<.01f,"powered orbit");
        var open=out.getClass().getDeclaredField("opening");
        var role=out.getClass().getDeclaredField("visibleRole");
        open.setAccessible(true);
        role.setAccessible(true);
        check(open.getFloat(out)==1 && role.getInt(out)==2,"white aperture");
        for(int i=0;i<20;i++){out.power.status=0;out.update();}
        check(open.getFloat(out)==0,"unpowered close");
        for(int i=0;i<21;i++)drive(out);
        check(Math.abs(open.getFloat(out)-.5f)<.001f,"opening midpoint");
        for(int i=0;i<22;i++)drive(out);
        check(open.getFloat(out)==1,"open");
        senders[3].configured(null,-1);
        for(int i=0;i<20;i++)drive(out);
        check(role.getInt(out)==0 && open.getFloat(out)==0,"unlink close");
        Log.info("PASS WORMHOLE");
    }

    static void icons(){
        int total=0, missing=0;
        for(var group:content.getContentMap())for(var entry:group){
            if(!(entry instanceof mindustry.ctype.UnlockableContent c) || !c.name.startsWith("starlight-"))continue;
            total++;
            boolean full=c.fullIcon!=null && c.fullIcon.found();
            boolean ui=c.uiIcon!=null && c.uiIcon.found();
            if(!full || !ui){
                Log.info("MISSING @ @ full @ ui @",c.getContentType(),c.name,full,ui);
                missing++;
            }
        }
        Log.info("ICON CHECK @ entries, @ missing",total,missing);
        check(total>0 && missing==0,"missing content icons "+missing);
    }

    static void run(){
        try{
            icons();wormhole();refinery();edges();crops();sandBed();campaignIsolation();waves();
            Log.info("PASS RIM AND LEGENDARY");
        }catch(Throwable t){t.printStackTrace();}
        Core.app.exit();
    }
}
