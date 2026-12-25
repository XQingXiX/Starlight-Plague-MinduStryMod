package starlight.planet;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.gen.Building;
import mindustry.gen.Bullet;
import mindustry.world.Tile;
import mindustry.world.blocks.environment.TreeBlock;

import static mindustry.Vars.tilesize;

final class ColossalTree extends TreeBlock{
    private TextureRegion ember, azure, heart;

    ColossalTree(){
        super("astral-colossal-tree");
        size=2;
        buildType=Trunk::new;
        clipSize=24*tilesize;
        solid=targetable=destructible=update=breakable=instantDeconstruct=false;
        allowedInPayloads=rebuildable=false;
        alwaysReplace=true;
    }

    private static final class Trunk extends Building{
        @Override public boolean collide(Bullet bullet){return false;}
        @Override public void damage(float amount){}
    }

    // Share one anchor across four tiles without giving the decoration an update tick.
    @Override public boolean hasBuilding(){return true;}
    @Override public boolean canBreak(Tile tile){return false;}

    @Override public void load(){
        super.load();
        ember=Core.atlas.find(name+"-ember");
        azure=Core.atlas.find(name+"-azure");
        heart=Core.atlas.find(name+"-heart");
    }

    @Override public void drawBase(Tile tile){
        if(!tile.isCenter())return;
        float x=tile.worldx()+offset, y=tile.worldy()+offset;
        float phase=Time.time/19f+Mathf.randomSeed(tile.pos(),0f,Mathf.PI2);
        float angle=90f*Mathf.randomSeed(tile.pos(),0,3)+Mathf.sin(phase*.34f)*.65f;
        float span=16f*tilesize, z=Draw.z();
        Draw.z(69f);
        Draw.rect(customShadowRegion,x+shadowOffset,y+shadowOffset,span,span,angle);
        Draw.z(71f);
        Draw.rect(region,x,y,span,span,angle);
        // Two curling lobes contract in sequence around a smaller pulsing nucleus.
        Draw.z(71.01f);
        lobe(ember,x,y,angle,phase);
        lobe(azure,x,y,angle+180f,phase-1.6f);
        float pulse=Mathf.sin(phase*2f-.8f);
        Draw.z(71.02f);
        Draw.rect(heart,x+.45f*Mathf.sin(phase),y+.38f*Mathf.cos(phase),
            8f+pulse,8f-.6f*pulse,angle+18f*Mathf.sin(phase-.5f));
        Draw.z(z);
    }

    private void lobe(TextureRegion part,float x,float y,float angle,float phase){
        Draw.rect(part,x,y,20f+1.6f*Mathf.sin(phase),20f+1.8f*Mathf.cos(phase),
            angle+12f*Mathf.sin(phase+.7f));
    }
}
