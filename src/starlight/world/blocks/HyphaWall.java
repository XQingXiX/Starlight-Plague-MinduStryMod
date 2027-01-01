package starlight.world.blocks;

import arc.Core;
import arc.graphics.g2d.*;
import arc.util.Time;
import mindustry.world.blocks.defense.Wall;

public class HyphaWall extends Wall{
    private TextureRegion[][] face,veins;
    public HyphaWall(String name){
        super(name);
        update=autotile=true;
        buildType=HyphaBuild::new;
    }
    @Override public void init(){
        super.init();
        drawDynamic=true;
    }
    @Override public void load(){
        super.load();
        face=Core.atlas.find(name+"-face").split(32,32);
        veins=Core.atlas.find(name+"-veins").split(32,32);
    }
    public class HyphaBuild extends WallBuild{
        private float rest;
        @Override public void damage(float amount){
            if(amount>0)rest=0;
            super.damage(amount);
        }
        @Override public void updateTile(){
            super.updateTile();
            if(!damaged() || isPayload() || isHealSuppressed() || (rest+=Time.delta)<300f)return;
            float rate=20;
            for(int i=0;i<4;i++){
                var other=nearby(i);
                if(other!=null && other.block==block && other.team==team && !other.damaged())rate+=5;
            }
            heal(rate*Time.delta/60f);
        }
        private TextureRegion patch(TextureRegion[][] sheet){
            // Atlas rows run downwards while map rows run upwards.
            return sheet[Math.floorMod(tile.x,sheet.length)][Math.floorMod(-tile.y,sheet[0].length)];
        }
        @Override public void drawCached(){
            Draw.rect(patch(face),x,y);
            if(autotileBits!=255)super.drawCached();
        }
        @Override public void draw(){
            super.draw();
            if(damaged()){
                Draw.alpha(.6f+.3f*arc.math.Mathf.sin(Time.time*.1f));
                Draw.mixcol(MycoCrafter.gold,.58f);
                Draw.rect(patch(veins),x,y);
                Draw.reset();
            }
        }
    }
}
