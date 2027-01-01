package test;
import arc.*;
import arc.util.*;
import arc.files.Fi;
import mindustry.game.*;
import mindustry.content.*;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;
import static mindustry.Vars.*;

public class InfectionNet extends mindustry.mod.Mod{
    boolean host="host".equals(System.getProperty("peer"));
    int step;
    boolean focused;
    Fi flag(String name){return new Fi("/tmp/work/"+name);}
    void signal(String name){flag(name).writeString("ready");}
    public void init(){
        Events.on(EventType.ClientLoadEvent.class,e->Core.app.post(()->{
            player.name=host?"Host":"Guest";
            Core.settings.put("name",player.name);
            long start=System.currentTimeMillis();
            Events.run(EventType.Trigger.draw,()->{
                if(!host && step==2 && world.build(80,50)!=null && Core.camera.position.dst(world.build(80,50))<1f)focused=true;
            });
            Events.run(EventType.Trigger.update,()->{
                try{
                    if(flag("failed").exists()){Core.app.exit();return;}
                    if(System.currentTimeMillis()-start>33000)throw new AssertionError("timeout "+step);
                    tick();
                }catch(Throwable t){
                    Log.err("NETTEST failure at "+step,t);
                    signal("failed");Core.app.exit();
                }
            });
        }));
    }
    void tick() throws Exception{
        if(host){
            if(step==0){
                logic.reset();
                state.rules.loadout.clear();
                state.map=new mindustry.maps.Map(arc.struct.StringMap.of("name","InfectionTest"));
                state.rules.planet=content.planet("starlight-mortarian");
                state.rules.canGameOver=state.rules.waves=false;
                world.loadGenerator(120,100,tiles->{
                    tiles.fill();
                    for(var t:tiles)t.setFloor(Blocks.stone.asFloor());
                    tiles.get(30,50).setBlock(Blocks.coreShard,Team.sharded);
                    tiles.get(80,50).setBlock(content.block("starlight-core-pyrite"),Team.sharded);
                    tiles.get(83,50).setBlock(Blocks.copperWall,Team.sharded);
                });
                player.team(Team.sharded);player.add();
                logic.play();net.host(6567);
                signal("host-ready");step++;
            }else if(step==1 && flag("joined").exists()){
                var core=(CoreBuild)world.build(80,50);
                core.iframes=0;
                core.damage(Team.crux,core.maxHealth*2);
                Log.info("NETTEST lock @ @",core.health,core.getClass());
                step++;
            }else if(step==2 && flag("finished").exists())Core.app.exit();
        }else if(step==0 && flag("host-ready").exists()){
            mindustry.core.NetClient.connect("127.0.0.1",6567);step++;
        }else if(step==1 && net.client() && state.isGame() && !netClient.isConnecting()){
            Log.info("NETTEST guest @ @",state.rules.planet,world.build(80,50).getClass());
            signal("joined");step++;
        }else if(step==2 && world.build(80,50).health==1 && focused){
            Log.info("NETTEST client focus OK");step++;
        }else if(step==3 && world.build(80,50).team==Team.crux && world.build(83,50).team==Team.crux){
            Log.info("NETTEST PASS");signal("finished");Core.app.exit();
        }
    }
}
