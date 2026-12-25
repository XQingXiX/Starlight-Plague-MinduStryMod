package starlight.world.blocks;

import arc.Core;
import arc.math.Mathf;
import arc.struct.Seq;
import mindustry.content.Fx;
import mindustry.gen.Building;
import mindustry.graphics.Drawf;
import mindustry.world.blocks.defense.MendProjector;

import static mindustry.Vars.*;

public class CompactMender extends MendProjector{
    private static final int reach=2;

    public CompactMender(String name){
        super(name);
        hasItems=hasLiquids=false;
        liquidCapacity=0;
        range=(reach+.5f)*tilesize;
        buildType=CompactBuild::new;
    }

    @Override public void load(){
        super.load();
        topRegion=Core.atlas.find(name+"-top");
    }

    @Override public void drawPlace(int x,int y,int rotation,boolean valid){
        Drawf.dashSquare(baseColor,x*tilesize,y*tilesize,range*2);
    }

    public class CompactBuild extends MendBuild{
        private final Seq<Building> repaired=new Seq<>();

        @Override public void drawSelect(){
            Drawf.dashSquare(baseColor,x,y,range*2);
        }

        @Override public void updateTile(){
            boolean active=enabled && efficiency>0 && !checkSuppression();
            heat=smoothEfficiency=Mathf.lerpDelta(heat,active?efficiency:0f,.08f);
            if(!active)return;
            charge+=edelta();
            if(charge<reload)return;
            charge%=reload;
            // All four corners count. A building overlapping several tiles gets one pulse.
            for(int dx=-reach;dx<=reach;dx++)for(int dy=-reach;dy<=reach;dy++){
                Building b=world.build(tile.x+dx,tile.y+dy);
                if(b==null || b.team!=team || !b.damaged() || b.isHealSuppressed() || repaired.contains(b,true))continue;
                repaired.add(b);
                b.heal(b.maxHealth*healPercent/100f);
                b.recentlyHealed();
                Fx.healBlockFull.at(b.x,b.y,b.block.size,baseColor,b.block);
            }
            if(repaired.any())mendSound.at(x,y,1f,mendSoundVolume);
            repaired.clear();
        }
    }
}
