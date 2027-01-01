package starlight.world.blocks;

import arc.Core;
import arc.Events;
import arc.graphics.g2d.Draw;
import arc.math.Mathf;
import arc.math.Interp;
import arc.math.geom.Point2;
import arc.struct.ObjectSet;
import arc.struct.FloatSeq;
import arc.util.Time;
import mindustry.game.EventType;
import mindustry.graphics.Layer;
import arc.math.Angles;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;

import mindustry.gen.Building;
import mindustry.gen.Teamc;
import mindustry.type.Item;
import mindustry.world.blocks.distribution.MassDriver;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/** A mass driver with instantaneous, whole-inventory transfers and a shared receiving port. */
public class Wormhole extends MassDriver{
    private static final int receiveRate=5000;

    private final WormholeDraw visuals=new WormholeDraw();
    private final ObjectSet<WormholeBuild> links=new ObjectSet<>();

    public Wormhole(String name){
        super(name);
        buildType=WormholeBuild::new;
        config(Integer.class,(WormholeBuild b,Integer target)->b.connect(target));
        config(Point2.class,(WormholeBuild b,Point2 point)->
            b.connect(Point2.pack(b.tileX()+point.x,b.tileY()+point.y)));
        Events.on(EventType.ResetEvent.class,e->links.clear());
        if(!Vars.headless)Events.run(EventType.Trigger.draw,()->{
            // Keep the crossing section visible even if neither endpoint is on screen.
            var cam=Core.camera;
            for(var b:links){
                var to=b.destination;
                if(to==null || Math.abs(b.x+to.x-2*cam.position.x)>cam.width+Math.abs(to.x-b.x)+20 ||
                    Math.abs(b.y+to.y-2*cam.position.y)>cam.height+Math.abs(to.y-b.y)+20)continue;
                b.drawBand();
            }
        });
    }

    @Override public void load(){
        super.load();
        visuals.load(name);
        baseRegion=Core.atlas.find(name+"-base");
    }

    @Override public void setStats(){
        super.setStats();
        stats.remove(Stat.receiveRate);
        stats.add(Stat.receiveRate,receiveRate,StatUnit.itemsSecond);
    }

    public class WormholeBuild extends MassDriverBuild{
        private float receiveDelay;
        private double outputFraction;
        private float spinup,spin,phase,opening;
        private int visibleRole;
        private WormholeBuild destination;
        private int incoming;
        // A busy receiver can have more than one expanding wave at once.
        private final FloatSeq arrivals=new FloatSeq(3);
        private float sentAt=Float.NEGATIVE_INFINITY;

        private void connect(int target){
            if(target!=-1 && (target==pos() || Vars.world.build(target) instanceof WormholeBuild other &&
                other.team==team && other.link==pos()))return;
            link=target;
            refreshDestination();
        }

        private void refreshDestination(){
            var next=linkValid()?(WormholeBuild)Vars.world.build(link):null;
            // Resolve reciprocal links left in older saves before either side can fire.
            if(next!=null && next.link==pos()){
                if(pos()>next.pos())link=-1;
                next=null;
            }
            if(destination==next)return;
            detach();
            destination=next;
            if(next!=null){
                next.incoming++;
                links.add(this);
            }
        }

        private void detach(){
            if(destination==null)return;
            destination.waitingShooters.remove(this);
            destination.incoming--;
            destination=null;
            links.remove(this);
        }

        @Override public void onRemoved(){
            detach();
            super.onRemoved();
        }

        @Override public void pickedUp(){
            detach();
            super.pickedUp();
        }

        public void drawBand(){
            if(destination!=null && enabled && efficiency>0 && destination.enabled && destination.efficiency>0)
                WormholeDraw.band(x,y,destination.x,destination.y,Math.min(opening,destination.opening));
        }

        @Override public void draw(){
            float z=Draw.z();
            Draw.rect(baseRegion,x,y);
            Draw.z(Layer.turret);
            Draw.rect(region,x,y,spin);
            if(opening>0f){
                Draw.z(Layer.turret+.1f);
                visuals.aperture(x,y,visibleRole,phase,opening);
            }
            if(arrivals.size>0 || Time.time-sentAt<WormholeDraw.pulseLife){
                Draw.z(Layer.turret+.2f);
                if(Time.time-sentAt<WormholeDraw.pulseLife)
                    WormholeDraw.pulse(x,y,Time.time-sentAt,true);
                for(int i=0;i<arrivals.size;i++)
                    WormholeDraw.pulse(x,y,Time.time-arrivals.get(i),false);
            }
            Draw.z(z);
        }


        // Include the last tile and measure from the centers of both even-sized blocks.
        private boolean reachable(Building other){
            return other!=null && other!=this && other.block==block && other.team==team &&
                dst2(other)<=range*range;
        }

        @Override protected boolean linkValid(){
            return link!=-1 && reachable(Vars.world.build(link));
        }

        @Override protected boolean shooterValid(Building other){
            return reachable(other) && other.isValid() && other.enabled && other.efficiency>0f &&
                ((WormholeBuild)other).link==pos();
        }

        @Override public boolean onConfigureBuildTapped(Building other){
            if(other==this || link==other.pos())return super.onConfigureBuildTapped(other);
            if(!reachable(other))return true;
            if(((WormholeBuild)other).link==pos())return false;
            configure(other.pos());
            return false;
        }

        @Override public int acceptStack(Item item,int amount,Teamc source){
            return Math.min(Math.max(0,itemCapacity-items.total()),super.acceptStack(item,amount,source));
        }

        @Override public boolean canDump(Building to,Item item){
            return !(to instanceof WormholeBuild other && other.link==pos()) && super.canDump(to,item);
        }

        @Override public void updateTile(){
            refreshDestination();
            state=DriverState.idle;
            if(!Vars.headless){
                for(int i=arrivals.size-1;i>=0;i--){
                    if(Time.time-arrivals.get(i)>=WormholeDraw.pulseLife)arrivals.removeIndex(i);
                }
                spinup=Mathf.approach(spinup,enabled?efficiency:0f,Time.delta/60f);
                spin=(spin+6f*Interp.smooth.apply(spinup)*Time.delta)%360f;
                int role=enabled && efficiency>0 ? (destination!=null?1:0) | (incoming>0?2:0) : 0;
                // Close the old aperture before a role change. Reconnecting mid-collapse
                // reverses the motion without resetting the orientation.
                if(opening==0f){
                    visibleRole=role;
                    phase=0f;
                }
                if(visibleRole!=0){
                    boolean active=visibleRole==role;
                    opening=Mathf.approach(opening,active?1f:0f,Time.delta/(active?42f:18f));
                    phase=(phase+Time.delta)%7200f;
                }
            }
            if(!enabled || efficiency<=0f)return;
            float dt=edelta();
            reloadCounter=Math.max(0f,reloadCounter-dt/reload);
            receiveDelay=Math.max(0f,receiveDelay-dt);
            boolean sending=destination!=null;
            // Drop stale queue entries when a sender is removed, reconfigured or loses power.
            Building head;
            while((head=currentShooter())!=null && (!shooterValid(head) || head.items.empty()))waitingShooters.remove(head);

            if(sending){
                var target=destination;
                float aim=angleTo(target);
                rotation=Angles.moveToward(rotation,aim,rotateSpeed*dt);
                state=DriverState.shooting;
                if(items.any() && reloadCounter<=.00001f && Angles.within(rotation,aim,.01f)){
                    target.waitingShooters.add(this);
                    if(target.currentShooter()==this && target.enabled && target.efficiency>0f &&
                        target.receiveDelay<=.00001f && target.items.total()+items.total()<=itemCapacity){
                        fire(target);
                    }
                }
            }else{
                if(head!=null){
                    state=DriverState.accepting;
                    rotation=Angles.moveToward(rotation,angleTo(head),rotateSpeed*dt);
                }
                // Never unload into adjacent belts while a configured destination is offline.
                if(link==-1 && items.any()){
                    outputFraction+=dt*receiveRate;
                    int budget=(int)(outputFraction/60);
                    outputFraction-=budget*60;
                    for(int n=0;n<budget && items.any();n++){
                        if(!dump())break;
                    }
                }
            }
        }

        @Override protected void fire(MassDriverBuild destination){
            var target=(WormholeBuild)destination;
            // A full load occupies the receiving port for 18 ticks. All sources share it.
            target.receiveDelay=items.total()*60f/receiveRate;
            target.items.add(items);
            items.clear();
            target.waitingShooters.remove(this);
            reloadCounter=1f;
            if(!Vars.headless){
                sentAt=Time.time;
                target.arrivals.add(sentAt);
                shootSound.at(x,y,1f+Mathf.range(.2f),shootSoundVolume);
                receiveSound.at(target.x,target.y,1f+Mathf.range(.2f),shootSoundVolume);
            }
        }

        @Override public void write(Writes w){
            super.write(w);
            w.f(reloadCounter);
            w.f(receiveDelay);
        }

        @Override public void read(Reads r,byte revision){
            super.read(r,revision);
            reloadCounter=r.f();
            receiveDelay=r.f();
        }
    }
}
