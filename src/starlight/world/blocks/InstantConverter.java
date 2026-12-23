package starlight.world.blocks;

import mindustry.gen.Building;
import mindustry.gen.Teamc;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.world.Block;
import mindustry.world.meta.Stat;

/** Converts items upon receipt. Only the product occupies the output buffer. */
public class InstantConverter extends Block{
    public Item inputItem, outputItem;

    public InstantConverter(String name){
        super(name);
        solid = update = hasItems = true;
        canOverdrive = false;
        buildType = ConverterBuild::new;
    }

    @Override public void init(){
        super.init();
        itemFilter[inputItem.id] = true;
    }

    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.input, new ItemStack(inputItem, 1));
        stats.add(Stat.output, new ItemStack(outputItem, 1));
    }

    public class ConverterBuild extends Building{
        @Override public boolean acceptItem(Building source, Item item){
            return enabled && item == inputItem && items.total() < itemCapacity;
        }

        @Override public int acceptStack(Item item, int amount, Teamc source){
            if(source != null && source.team() != team || !acceptItem(null,item)) return 0;
            return Math.min(amount,itemCapacity-items.total());
        }

        @Override public void handleItem(Building source, Item item){
            handleStack(item,1,source);
        }

        @Override public void handleStack(Item item, int amount, Teamc source){
            if(item != inputItem || amount <= 0) return;
            items.add(outputItem,amount);
            produced(outputItem,amount);
        }

        @Override public void updateTile(){
            if(enabled && items.has(outputItem)) dump(outputItem);
        }
    }
}
