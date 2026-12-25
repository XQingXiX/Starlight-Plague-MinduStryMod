package starlight.planet;

import arc.math.Mathf;
import arc.math.Rand;
import mindustry.content.Blocks;
import mindustry.maps.filters.GenerateFilter.GenerateInput;
import mindustry.maps.filters.OreFilter;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.Tiles;

import static mindustry.Vars.*;

final class MortarianDeposits{
    private final Tiles tiles;
    private final Tile landing;
    private final Rand rand;

    MortarianDeposits(Tiles tiles,Tile landing,long seed){
        this.tiles=tiles;
        this.landing=landing;
        rand=new Rand(seed);
    }

    private OreFilter ore(String id,float scale,float threshold){
        var filter=new OreFilter();
        filter.ore=content.block("starlight-ore-"+id);
        filter.seed=rand.random(1,9999999);
        filter.scl=scale;
        filter.threshold=threshold;
        return filter;
    }

    void generate(int oreCount){
        // Use the editor settings for pyrite, solid water and graphite from 013.
        var ice=ore("solid-water",20.590189f,.85111f);
        ice.tilt=.15407f;
        var carbon=ore("graphite",23,.83037f);
        carbon.octaves=1.88666f;
        carbon.falloff=.33259f;
        OreFilter[] ores={ore("pyrite",23,.81f),ice,carbon,ore("mortarian-tungsten",20,.84f),
            ore("nova-slag",18,.855f),ore("stellar-flare-ore",16,.87f)};
        var input=new GenerateInput();
        input.begin(tiles.width,tiles.height,tiles::getn);
        for(var t:tiles){
            if(t.block()!=Blocks.air || t.overlay()!=Blocks.air || t.floor().isLiquid
                || world.getDarkness(t.x,t.y)>0)continue;
            input.set(t);
            for(int i=0;i<oreCount;i++) ores[i].apply(input);
            if(input.overlay!=Blocks.air)t.setOverlay(input.overlay);
        }
        // A nearby drill footprint for each starter resource even on poor rolls.
        for(int i=0;i<3;i++){
            var ore=ores[i].ore;
            Tile best=null;
            float limit=36*36;
            for(int x=landing.x-32;x<=landing.x+32;x++)for(int y=landing.y-32;y<=landing.y+32;y++){
                float d=Mathf.dst2(x,y,landing.x,landing.y);
                if(d<9*9 || d>=limit || !patch(x,y,ore))continue;
                best=tiles.getn(x,y);
                limit=d;
            }
            if(best!=null)vein(best,ore);
        }
    }

    private boolean patch(int x,int y,Block ore){
        for(int i=-1;i<=2;i++)for(int j=-1;j<=2;j++){
            var t=tiles.get(x+i,y+j);
            if(t==null || t.block()!=Blocks.air || t.floor().isLiquid
                || (t.overlay()!=Blocks.air && t.overlay()!=ore))return false;
        }
        return true;
    }

    private void vein(Tile center,Block ore){
        for(int i=-2;i<=3;i++)for(int j=-2;j<=3;j++){
            var t=tiles.get(center.x+i,center.y+j);
            if(t==null || t.block()!=Blocks.air || t.floor().isLiquid || t.overlay()!=Blocks.air)continue;
            float d=Mathf.dst2(i,j,.5f,.5f);
            if(d<5 || (d<9 && rand.chance(.47)))t.setOverlay(ore);
        }
    }
}
