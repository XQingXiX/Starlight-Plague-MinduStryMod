package starlight.world.blocks;

import arc.Core;
import mindustry.world.blocks.defense.ForceProjector;

public class CompactShield extends ForceProjector{
    public CompactShield(String name){
        super(name);
        // ForceProjector installs a coolant consumer in its constructor.
        removeConsumer(coolantConsumer);
        coolantConsumer=null;
        consumeCoolant=hasLiquids=hasItems=false;
        liquidCapacity=0;
    }

    @Override public void load(){
        super.load();
        topRegion=Core.atlas.find(name+"-top");
    }
}
