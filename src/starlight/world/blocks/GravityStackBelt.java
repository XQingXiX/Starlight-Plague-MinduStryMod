package starlight.world.blocks;

import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.world.blocks.distribution.StackConveyor;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/** Keep the transfer animation at gravity belt speed and pace launches at the loader. */
public class GravityStackBelt extends StackConveyor{
    private static final int throughput = 240;

    public GravityStackBelt(String name){
        super(name);
        buildType = GravityStackBuild::new;
    }

    @Override public void init(){
        super.init();
        // The parent persists cooldown in tiles and subtracts speed per tick.
        recharge = speed * (60f * itemCapacity / throughput) - .00001f;
    }

    @Override public void setStats(){
        super.setStats();
        stats.remove(Stat.itemsMoved);
        stats.add(Stat.itemsMoved, throughput, StatUnit.itemsSecond);
    }

    public class GravityStackBuild extends StackConveyorBuild{
        @Override public boolean acceptItem(Building source, Item item){
            // Refill the stationary tray while the previous stack is still travelling.
            // The inherited cooldown prevents that tray from leaving early.
            if(state != stateLoad || source == this) return super.acceptItem(source, item);
            return source != front() && items.total() < getMaximumAccepted(item)
                && (items.empty() || items.has(item));
        }
    }
}
