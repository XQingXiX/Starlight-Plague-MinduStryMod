package starlight.world.blocks;

import arc.Core;
import arc.struct.Seq;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;
import mindustry.gen.Building;
import mindustry.logic.LAccess;
import mindustry.type.Item;
import mindustry.world.consumers.ConsumePower;
import mindustry.world.modules.ItemModule;
import static mindustry.Vars.tilesize;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import mindustry.world.blocks.production.Drill;

public class OverloadDrill extends Drill{
    private TextureRegion cutter, cap, lens;
    private final TextureRegion[] frames = new TextureRegion[16];

    public OverloadDrill(String name){
        super(name);
        hasLiquids=false;
        liquidCapacity=0;
        buildType = OverloadBuild::new;
        // All drills receive grid efficiency. Only the first active member requests power.
        consume(new ConsumePower(200f / 60f, 0f, false){
            @Override public float requestedPower(Building build){
                if(!(build instanceof OverloadBuild rig) || !rig.shouldConsume()) return 0f;
                for(int i=0; i<rig.slot; i++){
                    var other = rig.members.get(i);
                    if(other.enabled && other.shouldConsumePower) return 0f;
                }
                return usage;
            }
        });
    }

    @Override
    public void load(){
        super.load();
        frames[0] = Core.atlas.find(name+"-hd");
        cutter = Core.atlas.find(name+"-cutter");
        cap = Core.atlas.find(name+"-cap");
        lens = Core.atlas.find(name+"-lens");
        for(int i=1; i<frames.length; i++) frames[i] = Core.atlas.find(name+"-frame-"+i);
    }

    public class OverloadBuild extends DrillBuild{
        // All members use the same native inventory, including dump(), unloaders and logic.
        private Seq<OverloadBuild> members = Seq.with(this);
        private int slot;
        private boolean syncing;
        // Only the first member owns the route cache. Rebuild it lazily after topology changes.
        private boolean routesDirty = true;
        private OverloadBuild corePort;
        private CoreBuild receiver;

        private void findCore(){
            routesDirty = false;
            receiver = null;
            corePort = null;
            for(int i=0; i<members.size; i++){
                var port = members.get(i);
                for(int j=0; j<port.proximity.size; j++){
                    if(port.proximity.get(j) instanceof CoreBuild core && core.team == team){
                        corePort = port;
                        receiver = core;
                        return;
                    }
                }
            }
        }

        private int deliver(Item item, int count){
            var root = members.first();
            if(root.routesDirty) root.findCore();
            var core = root.receiver;
            var port = root.corePort;
            if(core == null || !core.isValid() || core.team != team || !port.canDump(core,item)
                || !core.acceptItem(port,item)) return 0;
            int amount = core.acceptStack(item,count,port);
            if(amount <= 0) return 0;
            // Match CoreBuild.handleItem accounting and let the core apply its own burn rules.
            if(team == Vars.state.rules.defaultTeam) Vars.state.stats.coreItemCount.increment(item,amount);
            if(!Vars.net.client()) core.handleStack(item,amount,port);
            return amount;
        }

        private boolean joins(Building b){
            return dominantItem != null && b instanceof OverloadBuild other && other.block == block
                && other.team == team && other.dominantItem == dominantItem;
        }

        @Override public Seq<Building> getPowerConnections(Seq<Building> out){
            super.getPowerConnections(out);
            for(int i=0; i<proximity.size; i++){
                Building b = proximity.get(i);
                if(joins(b)) out.addUnique(b);
            }
            return out;
        }

        @Override public void onProximityAdded(){
            // Drill normally resolves the ore after Building has already joined its grid.
            super.onProximityUpdate();
            super.onProximityAdded();
        }

        private void absorb(OverloadBuild other){
            if(members == other.members) return;
            if(members.size < other.members.size){
                other.absorb(this);
                return;
            }
            members.first().routesDirty = true;
            items.add(other.items);
            var smaller = other.members;
            for(int i=0; i<smaller.size; i++){
                var b = smaller.get(i);
                b.items = items;
                b.members = members;
                b.slot = members.size;
                members.add(b);
            }
        }

        private void connect(OverloadBuild skip){
            for(int i=0; i<proximity.size; i++){
                var b = proximity.get(i);
                if(b != skip && joins(b)) absorb((OverloadBuild)b);
            }
        }

        @Override public void onProximityUpdate(){
            var before = dominantItem;
            super.onProximityUpdate();
            if(before != dominantItem && members.size > 1) detach();
            connect(null);
            members.first().routesDirty = true;
        }

        // Divide each item type across consecutive slots. Rotate the remainder so that
        // even mixed inventories stay within the per-tile limit in the save file.
        private ItemModule share(int index, int size){
            var part = new ItemModule();
            int[] start = {0};
            items.each((item, count) -> {
                int amount = count/size + (Math.floorMod(index-start[0],size) < count%size ? 1 : 0);
                if(amount > 0) part.add(item,amount);
                start[0] = (start[0]+count)%size;
            });
            return part;
        }

        private void detach(){
            if(members.size == 1) return;
            var old = members;
            old.remove(this,true);
            var overflow = new ItemModule();
            int excess = items.total() - old.size*itemCapacity;
            while(excess-- > 0) overflow.add(items.take(),1);
            for(int i=0; i<old.size; i++){
                var b = old.get(i);
                b.items = share(i,old.size);
                b.routesDirty = true;
                b.members = Seq.with(b);
                b.slot = 0;
            }
            routesDirty = true;
            items = overflow;
            members = Seq.with(this);
            slot = 0;
            // The old proximity lists still contain the tile being removed.
            for(int i=0; i<old.size; i++) old.get(i).connect(this);
        }

        @Override public void onProximityRemoved(){
            detach();
            super.onProximityRemoved();
        }

        @Override public void changeTeam(Team next, boolean update){
            if(next != team) detach();
            super.changeTeam(next,update);
        }

        @Override public void writeBase(Writes write){
            // A save contains one share per tile. A live sync replaces the pooled inventory.
            var pool = items;
            try{
                if(!syncing && members.size > 1) items = share(slot,members.size);
                super.writeBase(write);
            }finally{
                items = pool;
            }
        }

        @Override public void writeSync(Writes write){
            syncing = true;
            try{ super.writeSync(write); }
            finally{ syncing = false; }
        }

        private int capacity(){
            return itemCapacity * members.size;
        }

        @Override public int getMaximumAccepted(Item item){
            return capacity();
        }

        @Override public double sense(LAccess sensor){
            return sensor == LAccess.itemCapacity ? capacity() : super.sense(sensor);
        }

        @Override public boolean shouldConsume(){
            return enabled && dominantItem != null && items.total() < capacity();
        }

        @Override
        public void updateTile(){
            // There is no per-tile transfer. Each outlet can pull directly every tick.
            if(items.any()){
                Item stored = items.first();
                int sent = deliver(stored,items.get(stored));
                if(sent > 0) items.remove(stored,sent);
                if(items.any()) dump(items.first());
            }
            boolean mining = dominantItem != null && efficiency >= 0.99999f && items.total() < capacity();
            warmup = Mathf.approachDelta(warmup, mining ? 1f : 0f, warmupSpeed);
            lastDrillSpeed = 0f;
            if(!mining) return;

            // Already normalized per tick and net of all consumers, including this drill.
            var grid = power.graph;
            float surplus = Math.max(0f, grid.getLastScaledPowerIn() - grid.getLastScaledPowerOut());
            float speed = 1f + surplus / consPower.usage * 0.05f;
            float duration = getDrillTime(dominantItem);
            lastDrillSpeed = speed / duration;
            timeDrilled = (timeDrilled + delta() * speed) % (360f / rotateSpeed);
            progress += delta() * speed;
            if(progress >= duration){
                // Multiple items may complete in one tick. Stop when the output buffer fills.
                int count = (int)(progress / duration);
                progress %= duration;
                // Bypass the shared buffer for the complete batch, including remote miners.
                int sent = deliver(dominantItem,count);
                if(sent > 0){
                    produced(dominantItem,sent);
                    count -= sent;
                }
                boolean empty = items.empty();
                for(int i=0; i<count && items.total()<capacity(); i++) offload(dominantItem);
                // An outlet that updated earlier can dispatch the first ore immediately.
                if(empty && items.any()){
                    for(int i=0; i<members.size; i++){
                        var port = members.get(i);
                        if(port != this && port.enabled && port.dump(dominantItem)) break;
                    }
                }
                drillEffect.at(x, y, dominantItem.color);
            }
        }

        public int frameMask(){
            int mask = 0;
            if(dominantItem != null){
                for(int i=0; i<4; i++){
                    if(joins(nearby(i))) mask |= 1 << i;
                }
            }
            return mask;
        }

        @Override
        public void draw(){
            Draw.rect(frames[frameMask()], x, y, tilesize, tilesize);
            drawDefaultCracks();
            Draw.rect(cutter, x, y, tilesize, tilesize, timeDrilled * rotateSpeed);
            Draw.rect(cap, x, y, tilesize, tilesize);
            if(dominantItem != null){
                Draw.color(dominantItem.color);
                Draw.rect(lens, x, y, tilesize, tilesize);
                Draw.color();
            }
        }
    }
}
