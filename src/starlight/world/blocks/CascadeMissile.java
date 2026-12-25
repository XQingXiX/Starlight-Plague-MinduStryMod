package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.entities.bullet.ArtilleryBulletType;
import mindustry.gen.Bullet;
import mindustry.graphics.*;

/** Keep the artillery simulation, projecting the visible climb and dive over their own anchors. */
public class CascadeMissile extends ArtilleryBulletType{
    private TextureRegion missile;
    private static final Color fire=Color.valueOf("ff8641"), core=Color.valueOf("fff4c1"),
        vapor=Color.valueOf("bbbdca");

    @Override public void load(){
        super.load();
        missile=Core.atlas.find("starlight-cascade-missile");
    }

    @Override public void despawned(Bullet b){
        // The last physics step can overshoot a fractional flight time.
        if(b.time>=b.lifetime && b.owner instanceof CascadeTurret.CascadeBuild) b.set(b.aimX,b.aimY);
        super.despawned(b);
    }

    @Override public void draw(Bullet b){
        float z=Draw.z();
        boolean up=b.fin()<.5f;
        float phase=up?b.fin()*2f:(b.fin()-.5f)*2f;
        float alpha=Mathf.clamp((up?1f-phase:phase)*4f);
        float altitude=up?phase*phase:1f-phase*phase;
        float baseX=up?b.originX:b.aimX, baseY=up?b.originY:b.aimY;
        float drift=Mathf.randomSeedRange(b.id,9f);
        float x=baseX+drift*altitude;
        float y=baseY+altitude*83f;
        float size=1f+.45f*altitude;
        float reveal=up?Mathf.clamp(.18f+phase*3.8f):1f;
        float len=17f*size*reveal, width=7.2f*size;
        float dir=up?1f:-1f;
        float centerY=y+len*.46f;
        Draw.z(Layer.bullet-.1f);
        if(!up){
            // Converging brackets identify this particular missile's impact, not the whole salvo.
            Draw.color(hitColor,alpha*.82f);
            Lines.stroke(.8f);
            for(int i=0;i<4;i++) Lines.arc(baseX,baseY,3f+altitude*7f,.14f,90*i+20);
        }
        Draw.color(0f,0f,0f,.29f*alpha);
        Draw.rect(missile,baseX-altitude*19f,baseY-altitude*11f,width,len*.64f,up?0f:180f);
        Draw.z(Layer.flyingUnit+1f);
        float tail=centerY-dir*len*.41f;
        float burn=up?Mathf.clamp(phase*5f):.87f;
        float plume=burn*(12f+altitude*18f+Mathf.sin(b.time*2f)*2f);
        if(up) plume=Math.min(plume,tail-baseY+1f);
        float angle=up?270f:90f;
        for(int i=1;i<=7;i++){
            float t=i/7f;
            float dist=t*plume*1.35f;
            if(up && dist>tail-baseY) continue;
            Draw.color(vapor,alpha*.38f*(1f-.7f*t));
            Fill.circle(x+Mathf.sin(b.id+i*7f+b.time*.28f)*t*2f,tail-dir*dist,(1.6f+2.4f*t)*burn);
        }
        Draw.color(fire,alpha*.85f);
        Drawf.tri(x,tail,5f*size,plume,angle);
        Draw.color(core,alpha);
        Drawf.tri(x,tail,2.7f*size,plume*.68f,angle);
        Drawf.light(x,tail,18f*size,fire,.7f*burn*alpha);
        Draw.color(Color.white,alpha);
        Draw.rect(missile,x,centerY,width,len,up?0f:180f);
        Draw.reset();
        Draw.z(z);
    }
}
