package starlight.world.blocks;

import arc.Core;
import mindustry.Vars;
import mindustry.content.Liquids;
import mindustry.world.blocks.defense.MendProjector;
import mindustry.world.consumers.ConsumeLiquidFilter;

public class RegenerationNode extends MendProjector{
    public RegenerationNode(String name){
        super(name);
        buildType=NodeBuild::new;
    }

    @Override public void init(){
        var lumina=Vars.content.liquid("starlight-lumina");
        consume(new ConsumeLiquidFilter(l -> l==lumina || l==Liquids.cryofluid,6f/60f)).boost();
        super.init();
    }

    @Override public void load(){
        super.load();
        topRegion=Core.atlas.find(name+"-top");
    }

    public class NodeBuild extends MendBuild{
        @Override public float range(){
            return range+phaseHeat*phaseRangeBoost;
        }

        @Override public void updateTile(){
            // Switch the radius on the same tick as the liquid supply, including pulse ticks.
            optionalEfficiency=optionalEfficiency>0f ? 1f : 0f;
            phaseHeat=optionalEfficiency;
            super.updateTile();
        }
    }
}
