package test;
import arc.*;
import arc.util.*;
import arc.files.Fi;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.content.*;
import mindustry.world.blocks.units.UnitFactory.UnitFactoryBuild;
import static mindustry.Vars.*;

public class Multiplayer extends mindustry.mod.Mod{
    final boolean host="host".equals(System.getProperty("peer"));
    int step, reclaimedId;
    Unit infected;
    long start, planDeadline;
    Fi flag(String name){return new Fi("/tmp/work/"+name);}
    void signal(String name){flag(name).writeString("ready");}
    boolean got(String name){return flag(name).exists();}
    void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    public void init(){
        Events.on(EventType.ClientLoadEvent.class,e->Core.app.post(()->{
            player.name=host?"Host":"Guest";
            Core.settings.put("name",player.name);
            if(!host){
                content.unit("starlight-astral-15").quietUnlock();
                content.item("starlight-starcore").quietUnlock();
            }
            start=System.currentTimeMillis();
            Events.run(EventType.Trigger.update,()->{
                try{
                    if(got("failed")){Core.app.exit();return;}
                    if(System.currentTimeMillis()-start>24000)throw new AssertionError("timeout "+step);
                    tick();
                }catch(Throwable t){
                    Log.err("NETTEST failure at "+step,t);
                    signal("failed");Core.app.exit();
                }
            });
        }));
    }
    void checkTree(boolean ready){
        var tree=ui.research;
        tree.rebuildTree(Planets.serpulo.techTree);
        var unit=content.unit("starlight-astral-2");
        for(var view:tree.nodes){
            if(view.node.content==unit){
                check(view.visible && view.selectable==ready,"guest material objective "+ready);
                Log.info("NETTEST guest T1 visible @ selectable @",view.visible,view.selectable);
                return;
            }
        }
        throw new AssertionError("missing guest technology node");
    }
    int novaCount(){
        var block=content.block("starlight-corona-generator");
        var fx=(mindustry.entities.Effect)Reflect.get(block,"supernova");
        return Groups.effect.count(v->v.effect==fx);
    }
    void detonateGenerator(){
        var site=world.tile(30,74);
        site.setBlock(content.block("starlight-corona-generator"),Team.sharded);
        var gen=site.build;
        gen.items.add(content.item("starlight-starcore"),2);
        gen.liquids.add(content.liquid("starlight-lumina"),10);
        float delta=Time.delta;
        try{
            Time.delta=1;
            gen.updateConsumption();gen.updateTile();
            gen.liquids.clear();
            for(int i=0;i<312;i++){gen.updateConsumption();gen.updateTile();}
        }finally{Time.delta=delta;}
        check(site.build==null && novaCount()==1,"host local nova "+novaCount());
        Log.info("NETTEST host nova emitted");
    }
    boolean strikeVisible(){
        return Groups.effect.contains(e->e.effect==Fx.chainLightning && e.data instanceof arc.math.geom.Vec2);
    }
    void tick() throws Exception{
        var first=content.unit("starlight-astral-1");
        var second=content.unit("starlight-astral-2");
        if(host){
            if(step==0){
                state.map=new mindustry.maps.Map(arc.struct.StringMap.of("name","StarlightTest"));
                state.rules.sector=Planets.serpulo.sectors.first();
                state.rules.waves=true;
                state.rules.waveTimer=false;
                state.rules.canGameOver=false;
                state.rules.spawns=arc.struct.Seq.with(new SpawnGroup(UnitTypes.dagger));
                state.rules.tags.put("starlight-waves-seed","87123985");
                world.loadGenerator(120,100,tiles->{
                    tiles.fill();
                    for(var t:tiles)t.setFloor(Blocks.stone.asFloor());
                    tiles.get(30,50).setBlock(Blocks.coreShard,Team.sharded);
                    tiles.get(40,50).setBlock(content.block("starlight-astral-foundry-t1"),Team.sharded);
                    tiles.get(60,50).setBlock(content.block("starlight-astral-foundry"),Team.sharded);
                    tiles.get(100,50).setOverlay(Blocks.spawn);
                });
                for(int i=0;i<3;i++){
                    var block=content.block("starlight-"+new String[]{"traction-bridge","gravity-bridge","star-liquid-bridge"}[i]);
                    int y=54+i*2;
                    world.tile(34,y).setBlock(block,Team.sharded);
                    world.tile(38,y).setBlock(block,Team.sharded);
                    var bridge=world.build(34,y);
                    bridge.configured(null,world.build(38,y).pos());
                    bridge.configured(null,i==2?Liquids.water:Items.copper);
                }
                content.block("starlight-stardust-collector").quietUnlock();
                Items.silicon.quietUnlock();
                content.item("starlight-cosmic-dust").quietUnlock();
                first.quietUnlock();
                content.block("starlight-astral-foundry-t1").quietUnlock();
                player.team(Team.sharded);
                player.add();
                logic.play();
                net.host(6567);
                player.admin=true;
                Log.info("NETTEST hosting @",mods.getModStrings());
                signal("host-ready");step++;
            }else if(step==1 && got("joined") && Groups.player.size()>=2){
                content.item("starlight-stardust").unlock();
                second.unlock();
                var factory=(UnitFactoryBuild)world.build(60,50);
                factory.configured(null,2);
                check(factory.currentPlan!=2,"locked index accepted");
                factory.configured(null,content.unit("starlight-astral-15"));
                check(factory.currentPlan!=2,"locked type accepted");
                first.spawn(Team.sharded,320,340);
                logic.runWave();
                Log.info("NETTEST host wave @ players @",state.wave,Groups.player.size());
                step++;
            }else if(step==2 && ((UnitFactoryBuild)world.build(40,50)).currentPlan==1){
                var bay=(UnitFactoryBuild)world.build(40,50);
                var plan=((mindustry.world.blocks.units.UnitFactory)bay.block).plans.get(1);
                var stock=bay.team.core().items;
                for(var cost:plan.requirements)stock.set(cost.item,cost.amount+3);
                bay.progress=plan.time-.01f;
                bay.power.status=1;
                bay.updateConsumption();bay.updateTile();
                check(bay.payload!=null && bay.items.empty(),"host core production");
                for(var cost:plan.requirements)check(stock.get(cost.item)==3,"host core debit "+cost.item.name);
                for(int i=0;i<3;i++){
                    var bridge=world.build(34,54+i*2);
                    check(i==2 ? bridge.acceptLiquid(bridge,Liquids.cryofluid) && !bridge.acceptLiquid(bridge,Liquids.water)
                        : bridge.acceptItem(bridge,Items.lead) && !bridge.acceptItem(bridge,Items.copper),"guest bridge config "+i);
                }
                Log.info("NETTEST host accepted guest bridge filters");
                Log.info("NETTEST host accepted guest plan");
                detonateGenerator();
                signal("configured");step++;
            }else if(step==3 && got("test-sortie")){
                var jet=content.unit("starlight-astral-8").spawn(Team.sharded,145,365);
                var target=UnitTypes.reign.spawn(Team.crux,340,365);
                jet.command().commandTarget(target);
                step++;
            }else if(step==4 && strikeVisible()){
                Log.info("NETTEST host lightning visible");
                var mat=content.block("starlight-blight-mat");
                for(int i=0;i<12;i++)world.tile(63+i,11).setNet(mat,Team.crux,0);
                infected=content.unit(second.name+"-blighted").spawn(Team.crux,500,90);
                infected.apply(content.statusEffect("starlight-pollution"),Float.MAX_VALUE);
                signal("local-lightning");step++;
            }else if(step==5 && got("observed-infection")){
                var gun=(mindustry.world.blocks.defense.turrets.PowerTurret)content.block("starlight-purge-mist");
                var base=Team.sharded.core();
                infected.set(500,90);
                state.teams.updateTeamStats();Groups.unit.updatePhysics();
                for(int i=0;i<100 && infected.team==Team.crux;i++){
                    var cloud=gun.shootType.create(base,base.team,infected.x-14,infected.y,0f);
                    cloud.time=42;cloud.update();cloud.remove();
                }
                check(infected.team==Team.sharded && infected.type==second,"server reclamation");
                signal("purified");step++;
            }else if(step==6 && got("finished"))Core.app.exit();
        }else{
            if(step==0 && got("host-ready")){
                Log.info("NETTEST joining @",mods.getModStrings());
                mindustry.core.NetClient.connect("127.0.0.1",6567);
                player.name="Guest";
                step++;
            }else if(step==1 && net.client() && state.isGame() && !netClient.isConnecting()){
                Log.info("NETTEST joined campaign @ wave @ players @",state.isCampaign(),state.wave,Groups.player.size());
                check(state.isCampaign() && first.unlockedHost() && !second.unlockedHost(),"initial research");
                check(world.build(40,50) instanceof UnitFactoryBuild,"factory");
                var high=(UnitFactoryBuild)world.build(60,50);
                check(high.block.size==7 && world.build(40,50).block.size==3,"tier sizes");
                var last=content.unit("starlight-astral-15");
                Log.info("NETTEST T5 guest local owned, host unlocked @, foundry selectable @",last.unlockedHost(),last.unlockedNow());
                check(!last.unlockedHost(),"host has no T5");
                checkTree(false);
                for(int i=0;i<3;i++){
                    var bridge=world.build(34,54+i*2);
                    check(i==2 ? bridge.acceptLiquid(bridge,Liquids.water) && !bridge.acceptLiquid(bridge,Liquids.cryofluid)
                        : bridge.acceptItem(bridge,Items.copper) && !bridge.acceptItem(bridge,Items.lead),"initial bridge "+i);
                }
                Log.info("NETTEST bridge filters loaded from host");
                signal("joined");step++;
            }else if(step==2 && state.wave>=2 && Groups.unit.contains(u->u.type==first)){
                Log.info("NETTEST guest wave @ rules wave @ live research @ enemies @",state.wave,state.rules.tags.get("starlight-waves-wave"),second.unlockedHost(),Groups.unit.count(u->u.team==state.rules.waveTeam));
                check(second.unlockedHost() && content.item("starlight-stardust").unlockedHost(),"live research");
                check(!content.unit("starlight-astral-15").unlockedNow(),"guest research leaked into factory");
                check(state.rules.tags.getInt("starlight-waves-wave")==state.wave,"wave plan stale");
                check(second.unlockedNow(),"fresh unit selectable");
                check(!content.item("starlight-starcore").unlockedHost(),"guest material leaked");
                checkTree(true);
                for(int i=0;i<3;i++)world.build(34,54+i*2).configure(i==2?Liquids.cryofluid:Items.lead);
                world.build(40,50).configure(1);
                step++;
            }else if(step==3 && got("configured") && Team.sharded.core().items.get(Items.silicon)==3 && novaCount()>0){
                // Inventory, the explosion and the factory configuration arrive separately.
                if(planDeadline==0)planDeadline=System.currentTimeMillis()+2000;
                if(((UnitFactoryBuild)world.build(40,50)).currentPlan!=1 && System.currentTimeMillis()<planDeadline)return;
                check(novaCount()==1,"duplicate guest effect");
                Log.info("NETTEST guest nova received");
                var panel=new arc.scene.ui.layout.Table();
                world.build(40,50).displayConsumption(panel);
                panel.act(1f/60);
                panel.act(1f/60);
                Log.info("NETTEST guest factory material panel refreshed");
                check(Team.sharded.core().items.get(content.item("starlight-stardust"))==3,"synced core debit");
                check(((UnitFactoryBuild)world.build(40,50)).currentPlan==1,"guest factory plan");
                signal("test-sortie");step++;
            }else if(step==4 && got("local-lightning") && strikeVisible()){
                Log.info("NETTEST guest lightning visible");
                step++;
            }else if(step==5){
                var u=Groups.unit.find(a->a.team==Team.crux && a.type==content.unit(second.name+"-blighted"));
                if(u==null)return;
                reclaimedId=u.id;
                signal("observed-infection");step++;
            }else if(step==6 && got("purified")){
                var u=Groups.unit.getByID(reclaimedId);
                if(u==null || u.team!=Team.sharded || u.type!=second || u.mounts[0].weapon!=second.weapons.first())return;
                var near=world.build(63,11);
                var far=world.build(74,11);
                if(near==null || far==null)return;
                var available=near.block.getClass().getMethod("canSeal",Building.class);
                if((Boolean)available.invoke(null,near))return;
                check((Boolean)available.invoke(null,far),"guest seal spread beyond mist");
                Log.info("NETTEST guest direct mat contact only");
                check(u.maxHealth==second.health && u.getDuration(content.statusEffect("starlight-pollution"))==0,"guest purification");
                Log.info("NETTEST guest restored friendly unit, health and mounts");
                Log.info("NETTEST PASS");signal("finished");step++;
            }else if(step==7)Core.app.exit();
        }
    }
}
