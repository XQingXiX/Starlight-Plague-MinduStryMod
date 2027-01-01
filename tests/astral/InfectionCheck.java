package test;

import arc.*;
import arc.graphics.g2d.Draw;
import arc.util.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.Building;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;
import static mindustry.Vars.*;

public class InfectionCheck{
    static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    static CoreBuild setup(boolean infected){
        logic.reset();
        state.rules.planet=infected?content.planet("starlight-mortarian"):Planets.serpulo;
        state.rules.waves=false;
        player.team(Team.sharded);
        world.loadGenerator(90,64,tiles->{
            tiles.fill();
            for(Tile t:tiles)t.setFloor(content.block("starlight-astral-slate").asFloor());
            tiles.get(32,32).setBlock(content.block("starlight-core-pyrite"),Team.sharded);
            tiles.get(64,32).setBlock(Blocks.coreShard,Team.sharded);
            tiles.get(64,52).setBlock(content.block("starlight-core-tungsten"),Team.crux);
            for(int x=35;x<=51;x++)tiles.get(x,32).setBlock(Blocks.copperWall,Team.sharded);
            tiles.get(29,29).setBlock(Blocks.copperWall,Team.sharded);
            tiles.get(32,27).setBlock(Blocks.copperWall,Team.sharded);
            tiles.get(32,35).setBlock(Blocks.battery,Team.sharded);
        });
        return (CoreBuild)world.build(32,32);
    }
    static void advance(Building b,int ticks){
        Time.delta=1f;
        for(int i=0;i<ticks;i++)b.updateTile();
    }
    static void strike(CoreBuild b){
        b.iframes=0;
        b.damage(Team.crux,b.maxHealth+50);
    }

    static int frame;
    static CoreBuild model;
    static void start(){
        try{
            var c=setup(false);
            strike(c);
            check(world.build(32,32)!=c,"Serpulo death");
            c=setup(true);
            var foe=(CoreBuild)world.build(64,52);
            foe.iframes=0;
            foe.damage(Team.sharded,50);
            check(foe.health<foe.maxHealth,"enemy immune");
            c.iframes=0;
            c.damage(Team.crux,100);
            check(c.health==c.maxHealth-100,"nonlethal");
            Core.camera.position.set(400,400);
            strike(c);
            c.damagePierce(500);
            c.heal(100);
            check(c.health==1 && c.isValid(),"lock "+c.getClass()+" "+c.health);
            advance(c,100);
            Events.fire(EventType.Trigger.preDraw);
            check(Core.camera.position.dst(c)<.1f,"camera");
            Events.fire(EventType.Trigger.postDraw);
            check(Core.camera.position.dst(400,400)<.1f,"control camera restored");
            var save=new arc.files.Fi("infection.msav");
            mindustry.io.SaveIO.save(save);
            logic.reset();
            mindustry.io.SaveIO.load(save);
            c=(CoreBuild)world.build(32,32);
            advance(c,199);
            check(c.health==1 && c.team==Team.sharded,"resumed timer "+c.getClass());
            advance(c,1);
            check(c.team==Team.crux && c.health==c.maxHealth && Team.sharded.cores().size==1 && Team.crux.cores().size==2,"capture");
            advance(c,35);
            check(world.build(35,32).team==Team.crux && world.build(48,32).team==Team.sharded,"staggered transfers");
            mindustry.io.SaveIO.save(save);
            logic.reset();
            mindustry.io.SaveIO.load(save);
            c=(CoreBuild)world.build(32,32);
            advance(c,100);
            Log.info("INFECTION neighbors @ @ @",world.build(35,32).team,world.build(48,32).team,world.build(32,35).team);
            check(world.build(35,32).team==Team.crux && world.build(48,32).team==Team.crux &&
                world.build(32,35).team==Team.crux,"connected");
            check(world.build(49,32).team==Team.sharded && world.build(29,29).team==Team.sharded &&
                world.build(32,27).team==Team.sharded,"disconnected");
            var last=(CoreBuild)world.build(64,32);
            world.tile(62,32).setBlock(Blocks.copperWall,Team.sharded);
            strike(last);
            check(last.health==1,"last lock");
            advance(last,300);
            check(Team.sharded.cores().isEmpty() && world.build(62,32).team==Team.sharded,"last defeat");
            Log.info("INFECTION capture, last core, save and Serpulo OK");
            model=setup(true);
            Core.camera.position.set(302,270);
            strike(model);
            state.set(mindustry.core.GameState.State.menu);
            Events.run(EventType.Trigger.uiDrawEnd,InfectionCheck::draw);
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }

    static void draw(){
        try{
            Draw.flush();
            var proj=new arc.math.Mat().set(Draw.proj());
            if(frame<=75)Events.fire(EventType.Trigger.preDraw);
            var center=Core.camera.position;
            Draw.proj(frame<75?center.x-64:192,frame<75?center.y-36:220,128,72);
            for(int x=23;x<=47;x++)for(int y=26;y<=40;y++){
                var t=world.tile(x,y);
                t.floor().drawBase(t);
                if(t.build!=null && t.build!=model && t.isCenter())t.build.draw();
            }
            float clock=Time.time;
            Time.time=frame*4;
            model.draw();
            Draw.flush();
            Draw.proj(proj);
            Time.time=clock;
            ScreenUtils.saveScreenshot(Core.files.absolute("frames/infection-"+frame+".png"));
            advance(model,4);
            if(++frame>=Math.max(2,Integer.getInteger("previewFrames",0))){
                Log.info("PASS INFECTION");
                Core.app.exit();
            }
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }

    static void outbreak(){
        try{
            logic.reset();
            setup(true);
            world.tile(64,52).remove();
            check(state.rules.waveTeam.cores().isEmpty(),"empty base fixture");
            state.set(mindustry.core.GameState.State.playing);
            Core.camera.position.set(321,280);
            Events.fire(EventType.Trigger.preDraw);
            check(Core.camera.position.dst(321,280)<.01f,"no enemy core");
            logic.reset();
            var file=new arc.files.Fi("drive.msav");
            if(file.exists()){
                var map=mindustry.io.MapIO.createMap(file,true);
                var rules=map.applyRules(Gamemode.attack);
                world.loadMap(map,rules);
                rules.retainContentFields(state.rules);
                state.rules=rules;
                state.rules.editor=false;
                Events.fire(new EventType.RulesLoadEvent(rules));
                logic.play();
            }else{
                setup(true);
                for(int x=61;x>=50;x--)world.tile(x,52).setBlock(Blocks.conveyor,Team.crux,0);
                for(int y=51;y>=43;y--)world.tile(50,y).setBlock(Blocks.conveyor,Team.crux,1);
            }
            var home=state.rules.defaultTeam.core();
            var foe=state.rules.waveTeam.core();
            check(home!=null && foe!=null && foe.proximity.size>0,"outbreak fixture");
            check(foe.getClass().getSimpleName().equals("CoreInfection"),"enemy missing growth "+foe.getClass());
            player.team(home.team);
            player.add();
            mindustry.world.blocks.storage.CoreBlock.playerSpawn(home.tile,player);
            var pilot=player.unit();
            check(pilot.spawnedByCore,"local pilot");
            if(control.input instanceof mindustry.input.DesktopInput input)input.panning=false;
            player.set(home.x,home.y);
            Core.camera.position.set(home.x,home.y);
            state.rules.canGameOver=state.rules.waves=false;
            state.set(mindustry.core.GameState.State.playing);
            float original=renderer.getScale();
            Time.setDeltaProvider(()->4f);
            var remote=home.team.cores().find(c->c!=home);
            var view=new arc.math.geom.Vec2();
            var anchor=new arc.math.geom.Vec2();
            Events.run(EventType.Trigger.draw,()->view.set(Core.camera.position));
            Events.run(EventType.Trigger.postDraw,()->{
                try{
                    if(frame%10==0)Log.info("OUTBREAK frame @ pos @ enemy @ player @ scale @",frame,view,foe,player,renderer.getScale());
                    if(frame<Integer.getInteger("previewFrames",0))ScreenUtils.saveScreenshot(Core.files.absolute("frames/outbreak-"+frame+".png"));
                    if(frame==38)check(view.dst(foe)<5,"core focus");
                    if(frame==97)check(view.dst(foe)>tilesize*3,"belt focus");
                    if(frame==0)anchor.set(pilot.x,pilot.y);
                    if(frame>=2 && frame<120){
                        check(player.unit()==pilot && pilot.dst(anchor)<.01f,"pilot drift "+pilot.dst(anchor));
                        check(Core.camera.position.dst(home)<5,"flyover leaked into controls");
                        pilot.vel.set(2,3);
                    }
                    if(frame==129)pilot.vel.set(2,0);
                    if(++frame==136){
                        check(pilot.dst(anchor)>1,"pilot still locked");
                        check(Core.camera.position.dst(player)<20,"return");
                        check(Math.abs(renderer.getScale()-original)<.02,"zoom");
                        check(foe.isValid() && foe.team==state.rules.waveTeam && home.team==player.team(),"teams");
                        if(remote!=null){
                            anchor.set(pilot.x,pilot.y);
                            strike(remote);
                        }
                    }
                    if(remote!=null && frame>=137 && frame<207){
                        check(pilot.dst(anchor)<.01f,"capture drift");
                        if(frame==170)check(view.dst(remote)<1,"capture focus");
                        pilot.vel.set(-2,1);
                    }
                    if(remote!=null && frame==215)pilot.vel.set(2,0);
                    if(remote==null && frame==136 || frame==220){
                        if(remote!=null)check(pilot.dst(anchor)>1 && remote.team==foe.team,"capture release");
                        Log.info("PASS OUTBREAK");
                        Core.app.exit();
                    }
                }catch(Throwable t){t.printStackTrace();Core.app.exit();}
            });
        }catch(Throwable t){t.printStackTrace();Core.app.exit();}
    }
}
