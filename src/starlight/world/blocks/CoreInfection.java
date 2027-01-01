package starlight.world.blocks;

import arc.Core;
import arc.Events;
import arc.math.Mathf;
import arc.struct.IntSeq;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.EventType;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.gen.Call;
import mindustry.gen.Unit;
import mindustry.world.blocks.storage.CoreBlock;
import starlight.planet.Mortarian;

import static mindustry.Vars.*;

/** Only Mortarian instantiates this build. The original core handles other planets. */
public final class CoreInfection extends CoreBlock.CoreBuild{
    private static final String packet="starlight-core-infection";
    private static final float duration=300f;
    private static CoreInfection focus;
    private static Unit held;
    private static float holdX,holdY,viewX,viewY;
    private static boolean overrideView;
    private float elapsed=-1f;
    private float cameraX,cameraY;
    private boolean friendlyHit;
    // Server snapshot in travel order. Each entry is due tick, parent position, target position.
    private IntSeq transfers;
    private int cursor;
    private float age;
    private Building[] targets;

    boolean spreading(){return transfers!=null;}

    private CoreInfection(CoreBlock core){
        core.super();
    }

    static boolean localPlanet(){
        if(state==null || state.rules==null || Mortarian.planet==null)return false;
        var rules=state.rules;
        return (rules.sector==null?rules.planet:rules.sector.planet)==Mortarian.planet;
    }

    public static void install(){
        for(var block:content.blocks()){
            if(!(block instanceof CoreBlock core) || !(core instanceof MortarianCore || core.isVanilla()))continue;
            var original=core.buildType;
            core.buildType=()->localPlanet()?new CoreInfection(core):original.get();
        }
        if(headless)return;
        Mycelium.install();
        Events.on(EventType.ResetEvent.class,e->{
            focus=null;
            held=null;
            overrideView=false;
        });
        Events.run(EventType.Trigger.beforeGameUpdate,CoreInfection::holdPilot);
        Events.run(EventType.Trigger.afterGameUpdate,CoreInfection::holdPilot);
        Events.run(EventType.Trigger.postDraw,()->{
            if(!overrideView)return;
            overrideView=false;
            Core.camera.position.set(viewX,viewY);
            Core.camera.update();
        });
        Events.run(EventType.Trigger.preDraw,CoreInfection::pullCamera);
        netClient.addPacketHandler(packet,value->{
            if(world.build(arc.util.Strings.parseInt(value)) instanceof CoreInfection core && core.susceptible()){
                core.begin();
            }
        });
    }

    // Camera-follow controls must never see the flyover as a movement target.
    static void beginView(){
        if(overrideView)return;
        viewX=Core.camera.position.x;
        viewY=Core.camera.position.y;
        overrideView=true;
        holdPilot();
    }

    private static void holdPilot(){
        if((focus==null && !Mycelium.showingIntro()) || player==null || player.dead() ||
            !player.unit().spawnedByCore || player.team()!=state.rules.defaultTeam || state.gameOver){
            held=null;
            return;
        }
        var pilot=player.unit();
        if(held!=pilot){
            held=pilot;
            holdX=pilot.x;
            holdY=pilot.y;
        }
        pilot.vel.setZero();
        pilot.set(holdX,holdY);
    }

    boolean infecting(){return elapsed>=0;}

    private boolean susceptible(){
        return localPlanet() && !state.rules.editor && !state.rules.pvp && team==state.rules.defaultTeam &&
            team!=state.rules.waveTeam;
    }

    private void begin(){
        if(elapsed>=0)return;
        elapsed=0f;
        if(net.server())Call.clientPacketReliable(packet,Integer.toString(pos()));
        focusCamera();
    }

    private void focusCamera(){
        if(headless || player==null || player.team()!=team || Core.camera==null)return;
        Mycelium.stopIntro();
        focus=this;
        cameraX=Core.camera.position.x;
        cameraY=Core.camera.position.y;
    }

    private static void pullCamera(){
        var c=focus;
        if(c==null)return;
        if(!c.isValid() || !c.susceptible() || c.elapsed<0 || player==null || player.team()!=c.team){
            focus=null;
            return;
        }
        beginView();
        float t=Mathf.clamp(c.elapsed/42f);
        t=t*t*(3f-2f*t);
        Core.camera.position.set(Mathf.lerp(c.cameraX,c.x,t),Mathf.lerp(c.cameraY,c.y,t));
    }

    @Override public void damage(Team source,float amount){
        friendlyHit=source==team;
        try{super.damage(source,amount);}
        finally{friendlyHit=false;}
    }

    @Override public float handleDamage(float amount){
        if(elapsed>=0)return 0f;
        float hit=super.handleDamage(amount);
        // Unattributed damage includes the colony's direct contact damage.
        if(hit>0 && health-hit<=1f && !friendlyHit && susceptible()){
            begin();
            return health-1f;
        }
        return hit;
    }

    @Override public void heal(float amount){
        if(elapsed<0)super.heal(amount);
    }

    @Override public void heal(){
        if(elapsed<0)super.heal();
    }

    @Override public void updateTile(){
        super.updateTile();
        if(transfers!=null && !net.client())transfer();
        if(elapsed<0)return;
        if(!susceptible()){
            release();
            return;
        }
        health=1f;
        if(!headless && focus==null)focusCamera();
        elapsed=Math.min(duration,elapsed+Time.delta);
        if(elapsed>=duration && !net.client())capture();
    }

    private void release(){
        if(focus==this)focus=null;
        elapsed=-1f;
    }

    @Override public void changeTeam(Team next,boolean update){
        boolean captured=elapsed>=0 && next!=team;
        if(captured){
            release();
            if(next==state.rules.waveTeam && team.cores().contains(c->c!=this && c.isValid() &&
                !(c instanceof CoreInfection i && i.infecting()))){
                var colony=new Mycelium.Colony(this,true);
                if(!headless)Mycelium.captured(colony);
                if(!net.client() && !colony.nodes.isEmpty()){
                    transfers=new IntSeq();
                    targets=new Building[colony.nodes.size];
                    age=0;
                    cursor=0;
                    for(var n:colony.nodes){
                        targets[transfers.size/3]=n.b;
                        transfers.add(Mathf.ceil(n.dist/colony.speed()),n.parent.b.pos(),n.b.pos());
                    }
                }
            }
        }else{
            transfers=null;
            targets=null;
        }
        super.changeTeam(next,update);
        if(captured){
            health=maxHealth;
            healthChanged();
        }
    }

    private void transfer(){
        if(team!=state.rules.waveTeam || !localPlanet() || state.rules.editor || state.rules.pvp){
            transfers=null;
            targets=null;
            return;
        }
        if(targets==null){
            // Save chunks are read before the world has finished loading.
            targets=new Building[transfers.size/3];
            for(int i=0;i<targets.length;i++)targets[i]=world.build(transfers.get(i*3+2));
        }
        age+=Time.delta;
        while(cursor<transfers.size && transfers.get(cursor)<=age){
            int due=transfers.get(cursor);
            var batch=new IntSeq();
            while(cursor<transfers.size && transfers.get(cursor)==due){
                var parent=world.build(transfers.get(cursor+1));
                var b=targets[cursor/3];
                cursor+=3;
                if(b==null || !b.isValid() || b.team!=state.rules.defaultTeam || b instanceof CoreBlock.CoreBuild ||
                    parent==null || parent.team!=team)continue;
                batch.add(b.pos());
            }
            if(batch.size>0)Call.setTeams(batch.toArray(),team);
        }
        if(cursor==transfers.size){
            transfers=null;
            targets=null;
        }
    }

    private void capture(){
        Call.setTeam(this,state.rules.waveTeam);
    }

    @Override public void draw(){
        super.draw();
        if(!localPlanet())return;
        if(team==state.rules.waveTeam)CoreGrowth.draw(this,Mycelium.maturity(this));
        else if(elapsed>=0)CoreGrowth.draw(this,elapsed/duration);
    }

    @Override public byte version(){return 3;}
    @Override public void write(Writes w){
        super.write(w);
        w.f(elapsed);
        w.s(transfers==null?0:(transfers.size-cursor)/3);
        if(transfers!=null){
            w.f(age);
            for(int i=cursor;i<transfers.size;i++)w.i(transfers.get(i));
        }
    }
    @Override public void read(Reads r,byte revision){
        super.read(r,revision);
        elapsed=revision>=2?r.f():-1f;
        int pending=revision>=3?r.us():0;
        transfers=null;
        targets=null;
        cursor=0;
        if(pending>0){
            age=r.f();
            transfers=new IntSeq(pending*3);
            for(int i=0;i<pending*3;i++)transfers.add(r.i());
        }
    }
}
