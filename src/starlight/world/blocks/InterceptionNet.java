package starlight.world.blocks;

import mindustry.Vars;
import mindustry.gen.Unit;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.Wall;

public class InterceptionNet extends Wall{
    public InterceptionNet(String name){
        super(name);
        autotile = true;
    }

    // Instant placement bypasses ConstructBuild's normal material debit.
    @Override public void placeBegan(Tile tile, Block previous, Unit builder){
        super.placeBegan(tile, previous, builder);
        if(Vars.net.client() || builder == null || Vars.state.rules.infiniteResources
            || builder.team.rules().infiniteResources) return;
        var core = builder.team.core();
        if(core != null) core.items.remove(requirements[0].item, 1);
    }
}
