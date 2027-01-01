package starlight.world.blocks;

import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.content.Items;
import mindustry.world.Block;
import mindustry.world.Tile;
import starlight.BlightMat;

/** Shares the wild membrane and edge scheduler, but is always a harvestable crop. */
public class CultivatedMat extends Block{
    public CultivatedMat(String name){
        super(name);
        destructible=true;
        solid=update=hasShadow=rebuildable=drawTeamOverlay=false;
        buildType=()->((BlightMat)Vars.content.block("starlight-blight-mat")).new MatBuild();
    }

    public static boolean open(Tile t){
        if(t==null || t.block()!=Blocks.air || t.overlay()!=Blocks.air)return false;
        // Sand and dark sand yield sand from the floor itself, even without an ore overlay.
        var floor=t.floor();
        return floor.placeableOn && !floor.isLiquid && (floor.itemDrop==null || floor.itemDrop==Items.sand);
    }
}
