package starlight.world.blocks;

import mindustry.game.Team;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;

public class MortarianCore extends CoreBlock{
    public MortarianCore(String name){
        super(name);
    }

    @Override public boolean canPlaceOn(Tile tile,Team team,int rotation){
        if(tile!=null && tile.build instanceof CoreInfection core && core.infecting())return false;
        if(!super.canPlaceOn(tile,team,rotation))return false;
        if(mindustry.Vars.state.isEditor() || !(tile.block() instanceof CoreBlock previous))return true;
        // Existing vanilla saves can enter the chain at the next larger footprint.
        if(size==5)return previous.size<5;
        return previous.size==switch(size){
            case 6 -> 5;
            case 7 -> 6;
            case 9 -> 7;
            default -> -1;
        };
    }
}
