package starlight.world.blocks;

import mindustry.Vars;
import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.io.TypeIO;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.Tile;
import mindustry.world.blocks.liquid.LiquidBridge;
import mindustry.world.blocks.liquid.LiquidRouter;

public class BranchLiquidBridge extends LiquidBridge{
    // Synchronous handlers can feed back through adjacent routers. Visit each
    // linked bridge at most once per transfer, without recursive calls.
    private boolean forwarding;
    private long transferId;

    public BranchLiquidBridge(String name){
        super(name);
        buildType=BranchBuild::new;
        // Leave Point2 and Integer configurations to the vanilla link editor.
        config(Liquid.class,(BranchBuild b,Liquid value)->b.selectFilter(value));
        configClear((BranchBuild b)->b.selectFilter(null));
    }

    public class BranchBuild extends LiquidBridgeBuild{
        private Liquid filter;
        private boolean buffered;

        private void selectFilter(Liquid value){
            filter=value;
            // Select the active liquid without deleting the previous buffer.
            if(value!=null) liquids.add(value,0f);
            else{
                buffered=true;
                restoreBufferedLiquid();
            }
            noSleep();
        }

        @Override public void buildConfiguration(Table table){
            BridgeFilterUI.build(this,table,Vars.content.liquids(),()->filter);
        }

        @Override public void updateTableAlign(Table table){
            BridgeFilterUI.align(this,table);
        }

        @Override public void drawSelect(){
            super.drawSelect();
            if(filter!=null) drawItemSelection(filter);
        }

        @Override public boolean acceptLiquid(Building source,Liquid liquid){
            return (filter==null || filter==liquid) && super.acceptLiquid(source,liquid);
        }

        @Override public boolean canDumpLiquid(Building other,Liquid liquid){
            return (filter==null || filter==liquid) && super.canDumpLiquid(other,liquid);
        }

        @Override public byte version(){ return 2; }

        @Override public void write(Writes out){
            super.write(out);
            TypeIO.writeLiquid(out,filter);
        }

        @Override public void read(Reads in,byte revision){
            super.read(in,revision);
            selectFilter(revision>=2 ? TypeIO.readLiquid(in) : null);
        }

        private void restoreBufferedLiquid(){
            if(!buffered || liquids.currentAmount()>0f) return;
            for(Liquid l:Vars.content.liquids()){
                if(liquids.get(l)>0f){
                    liquids.add(l,0f);
                    return;
                }
            }
            buffered=false;
        }

        private long visited;
        private Building input;
        private int localOutputs;
        private final Building[] ports=new Building[5];

        @Override protected boolean checkAccept(Building source,Tile end){
            // Tanks and routers actively dump into emptier neighbors. A relay empties
            // immediately, so accepting that return flow would drain its own outlets.
            if(source != null && source.block instanceof LiquidRouter){
                if(hasUpstream()) return false;
                if(input != null && input != source && proximity.contains(input,true)){
                    for(int side=0;side<4;side++){
                        if((localOutputs & (1<<side)) != 0 && nearby(side)==source) return false;
                    }
                }
            }
            // A local feed can also enter underneath the outgoing span.
            return super.checkAccept(source,end) ||
                (source!=null && source.block!=block && proximity.contains(source,true) && linkValid(tile,end));
        }

        private boolean hasUpstream(){
            // The first instant transfer can arrive before updateTile registers incoming.
            if(input instanceof BranchBuild && input.tile != null && input.tile.build == input && linked(input)) return true;
            for(int i=0;i<incoming.size;i++){
                if(linked(Vars.world.build(incoming.get(i)))) return true;
            }
            return false;
        }

        @Override public void onProximityUpdate(){
            super.onProximityUpdate();
            localOutputs=0;
        }

        @Override public void handleLiquid(Building source,Liquid liquid,float amount){
            if(amount>0) input=source;
            super.handleLiquid(source,liquid,amount);
            if(amount>0 && !forwarding) flush();
        }

        @Override protected boolean checkDump(Building other){
            return other!=input && !linked(other) && other.pos()!=link;
        }

        @Override public void updateTransport(Building bridge){
            flush();
        }

        @Override public void doDump(){
            flush();
        }

        private void flush(){
            if(forwarding || !enabled || liquids.currentAmount()<=0f) return;
            forwarding=true;
            try{
                long id=++transferId;
                BranchBuild node=this;
                while(node.enabled && node.visited!=id){
                    node.visited=id;
                    Tile end=Vars.world.tile(node.link);
                    BranchBuild next=linkValid(node.tile,end) && end.build instanceof BranchBuild b ? b : null;
                    if(next!=null && (!next.enabled || next.visited==id)) next=null;
                    if(!node.distribute(next)) break;
                    node=next;
                }
            }finally{
                forwarding=false;
            }
        }

        private boolean distribute(Building bridge){
            Liquid liquid=liquids.current();
            if(filter!=null && filter!=liquid) return false;
            float remaining=liquids.get(liquid);
            if(remaining<=0f) return false;
            boolean sent=false;
            int count=0;
            // A remote incoming link occupies no local pipe face.
            for(int side=0;side<5;side++){
                Building dest=side==4?bridge:nearby(side);
                if(dest==null || dest.team!=team || !dest.block.hasLiquids) continue;
                if(side!=4){
                    if(!checkDump(dest)) continue;
                    dest=dest.getLiquidDestination(this,liquid);
                    if(dest==null || dest==this || dest.team!=team || !checkDump(dest)) continue;
                }
                if(dest.liquids==null || dest.liquids.get(liquid)>=dest.block.liquidCapacity-.0001f
                    || !dest.acceptLiquid(this,liquid)) continue;
                boolean seen=false;
                for(int i=0;i<count;i++) if(ports[i]==dest) seen=true;
                if(!seen) ports[count++]=dest;
            }
            // Split one inventory snapshot. Reassign any share a nearly full port cannot take.
            int used=count;
            while(count>0 && remaining>0f){
                float share=remaining/count;
                int open=0;
                for(int i=0;i<count;i++){
                    var dest=ports[i];
                    float free=dest.block.liquidCapacity-dest.liquids.get(liquid);
                    float amount=Math.min(remaining,Math.min(share,free));
                    if(amount<=0) continue;
                    dest.handleLiquid(this,liquid,amount);
                    liquids.remove(liquid,amount);
                    remaining-=amount;
                    if(dest==bridge) sent=moved=true;
                    else if(dest.block instanceof LiquidRouter){
                        // Only mark actual deliveries. A second supply is still allowed.
                        for(int side=0;side<4;side++) if(nearby(side)==dest) localOutputs|=1<<side;
                    }
                    if(free>share) ports[open++]=dest;
                }
                if(open==count) break;
                count=open;
            }
            java.util.Arrays.fill(ports,0,used,null);
            if(filter==null && remaining<=0f) restoreBufferedLiquid();
            return sent;
        }
    }
}
