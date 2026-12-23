package starlight.world.blocks;

import arc.util.Time;
import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.world.Block;
import mindustry.world.blocks.distribution.*;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/** Gravity distribution parts retain the native routing rules and save formats. */
public final class GravityLogistics{
    private static final float period=2f;

    private static void rate(Block part){
        part.stats.remove(Stat.itemsMoved);
        part.stats.add(Stat.itemsMoved,60f/period,StatUnit.itemsSecond);
    }

    // Instant-transfer gates can receive multiple offers in a single tick.
    // Only a committed transfer spends the slot, never a routing probe.
    private static final class Clock{
        float next;
        boolean ready(){
            return Time.time>=next || Time.time<next-period;
        }
        void spent(){
            next=Time.time+period;
        }
    }

    public static class Filter extends Sorter{
        public Filter(String name){
            super(name);
            buildType=FilterBuild::new;
        }
        @Override public void setStats(){super.setStats();rate(this);}
        public class FilterBuild extends SorterBuild{
            private final Clock slot=new Clock();
            @Override public boolean acceptItem(Building source, Item item){
                return slot.ready() && super.acceptItem(source,item);
            }
            @Override public void handleItem(Building source, Item item){
                slot.spent();
                super.handleItem(source,item);
            }
        }
    }

    public static class Gate extends OverflowGate{
        public Gate(String name){
            super(name);
            buildType=GateBuild::new;
        }
        @Override public void setStats(){super.setStats();rate(this);}
        public class GateBuild extends OverflowGateBuild{
            private final Clock slot=new Clock();
            @Override public boolean acceptItem(Building source, Item item){
                return slot.ready() && super.acceptItem(source,item);
            }
            @Override public void handleItem(Building source, Item item){
                slot.spent();
                super.handleItem(source,item);
            }
        }
    }

    public static class Distributor extends Router{
        public Distributor(String name){
            super(name);
            buildType=DistributorBuild::new;
        }
        @Override public void setStats(){super.setStats();rate(this);}
        public class DistributorBuild extends RouterBuild{
            // Vanilla speed only delays transfers to other instant blocks or routers.
            @Override public Building getTileTarget(Item item,mindustry.world.Tile from,boolean flip){
                return time<1f ? null : super.getTileTarget(item,from,flip);
            }
        }
    }

    public static class Crossing extends Junction{
        public Crossing(String name){
            super(name);
            buildType=CrossingBuild::new;
        }
        public class CrossingBuild extends JunctionBuild{
            private final float[] wait=new float[4];
            @Override public void updateTile(){
                for(int dir=0;dir<4;dir++){
                    wait[dir]=Math.max(0f,wait[dir]-delta());
                    if(wait[dir]>0f)continue;
                    Item item=buffer.poll(dir,speed/timeScale());
                    if(item==null)continue;
                    Building out=nearby(dir);
                    if(out==null || out.team!=team || !out.acceptItem(this,item))continue;
                    out.handleItem(this,item);
                    buffer.remove(dir);
                    wait[dir]=period;
                }
            }
        }
    }

    public static class Link extends BranchItemBridge{
        public Link(String name){
            super(name);
            buildType=LinkBuild::new;
        }
        @Override public void setStats(){super.setStats();rate(this);}
        public class LinkBuild extends BranchBuild{
            private float wait;
            @Override public void doDump(){
                wait=Math.max(0f,wait-delta());
                if(wait<=0f && dump())wait=transportTime;
            }
        }
    }
}
