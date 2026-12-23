package starlight.world.blocks;

import mindustry.type.Item;
import mindustry.world.Tile;
import mindustry.world.blocks.production.Drill;

public class HydraulicDrill extends Drill{
    public Item solidWater;

    public HydraulicDrill(String name){
        super(name);
    }

    @Override
    public boolean canMine(Tile tile){
        // Solid water exceeds core mining tiers. Keep the normal tier limit for all other ores.
        return super.canMine(tile) || (tile != null && !tile.block().isStatic()
            && solidWater != null && tile.drop() == solidWater);
    }
}
