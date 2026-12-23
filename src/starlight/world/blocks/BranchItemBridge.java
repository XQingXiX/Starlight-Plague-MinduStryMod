package starlight.world.blocks;

import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.io.TypeIO;
import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.world.blocks.distribution.ItemBridge;

public class BranchItemBridge extends ItemBridge{
    public BranchItemBridge(String name){
        super(name);
        buildType=BranchBuild::new;
        // Leave Point2 and Integer configurations to the vanilla link editor.
        config(Item.class,(BranchBuild b,Item value)->b.selectFilter(value));
        configClear((BranchBuild b)->b.selectFilter(null));
    }

    public class BranchBuild extends ItemBridgeBuild{
        private Item filter;

        private void selectFilter(Item value){
            filter=value;
            noSleep();
        }

        @Override public void buildConfiguration(Table table){
            BridgeFilterUI.itemButton(this,table,()->filter);
        }

        @Override public void drawSelect(){
            super.drawSelect();
            if(filter!=null) drawItemSelection(filter);
        }

        @Override public boolean acceptItem(Building source,Item item){
            return (filter==null || filter==item) && super.acceptItem(source,item);
        }

        @Override public boolean canDump(Building other,Item item){
            return (filter==null || filter==item) && super.canDump(other,item);
        }

        @Override public byte version(){ return 2; }

        @Override public void write(Writes out){
            super.write(out);
            TypeIO.writeItem(out,filter);
        }

        @Override public void read(Reads in,byte revision){
            super.read(in,revision);
            selectFilter(revision>=2 ? TypeIO.readItem(in) : null);
        }

        private Building input;
        private int cursor;

        @Override public void handleItem(Building source,Item item){
            if(!linked(source)) input=source;
            super.handleItem(source,item);
        }

        @Override protected boolean checkDump(Building other){
            return other!=input && !linked(other);
        }

        // Share one transport budget across the long link and four local ports.
        @Override public void updateTransport(Building bridge){
            transportCounter+=edelta();
            while(transportCounter>=transportTime){
                transportCounter-=transportTime;
                // Hold already buffered items of other types until the filter is cleared.
                Item item=filter;
                if(item==null) item=items.take();
                else if(items.has(item)) items.remove(item,1);
                else continue;
                if(item==null) continue;
                boolean sent=false;
                for(int i=0;i<5;i++){
                    int port=cursor;
                    cursor=(cursor+1)%5;
                    Building target=port==0?bridge:nearby(port-1);
                    if(target==null || target.team!=team || (port!=0 && (target==bridge || !canDump(target,item)))) continue;
                    if(!target.acceptItem(this,item)) continue;
                    target.handleItem(this,item);
                    moved|=port==0;
                    sent=true;
                    break;
                }
                if(!sent){
                    items.add(item,1);
                    items.undoFlow(item);
                }
            }
        }
    }
}
