package starlight.world.blocks;

import mindustry.content.Liquids;
import mindustry.world.Tile;

public class WaterPump extends ImpellerPump{
    public WaterPump(String name){
        super(name, true);
    }

    @Override
    protected boolean canPump(Tile tile){
        if(!super.canPump(tile)) return false;
        var liquid = tile.floor().liquidDrop;
        return liquid == Liquids.water || liquid == Liquids.oil;
    }
}
