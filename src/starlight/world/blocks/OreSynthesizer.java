package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.graphics.Drawf;
import mindustry.world.blocks.production.GenericCrafter;

public class OreSynthesizer extends GenericCrafter{
    public boolean crystallize;
    private TextureRegion bed, tool, hot;
    private static final Color rose = Color.valueOf("d05977"), heat = Color.valueOf("ffaf66"),
        gold = Color.valueOf("ffeb95"), cool = Color.valueOf("834763"), cyan = Color.valueOf("79e9f4");

    public OreSynthesizer(String name){
        super(name);
        buildType = OreBuild::new;
    }

    @Override public void load(){
        super.load();
        bed = Core.atlas.find(name+"-bed");
        tool = Core.atlas.find(name+"-tool");
        if(crystallize) hot = Core.atlas.find(name+"-hot");
    }

    public class OreBuild extends GenericCrafterBuild{
        private float phase(float start, float end){
            return Interp.smooth.apply(Mathf.clamp((progress-start)/(end-start)));
        }

        @Override public void draw(){
            Draw.rect(bed,x,y);
            if(crystallize) press();
            else stir();
            Draw.reset();
            drawTeamTop();
        }

        private void stir(){
            float melt = phase(.26f,.49f);
            float chill = phase(.58f,.79f);
            float angle = 240f*phase(.23f,.76f);
            if(warmup>0){
                float strength = warmup*phase(0f,.16f)*(1f-phase(.86f,1f));
                Draw.color(rose,heat,melt);
                if(chill>0) Draw.color(heat,cool,chill);
                Draw.alpha(strength);
                Fill.poly(x,y,8,5.1f-1.1f*chill,22.5f);

                // Three currents follow the rotor and contract as the pool cools.
                Draw.color(gold,strength*(1f-chill));
                Lines.stroke(.55f+.3f*melt);
                for(int i=0;i<3;i++){
                    Lines.arc(x,y,3.7f-1.3f*melt,.22f,angle+120f*i+12f,36);
                }
                Lines.stroke(1f);
                Draw.color(gold,strength*melt*(1f-chill));
                Fill.poly(x,y,8,1.45f,22.5f);
            }
            Draw.reset();
            Draw.rect(tool,x,y,angle);
        }

        private void press(){
            float close = phase(.27f,.54f);
            float travel = close*(1f-phase(.65f,.87f))*warmup;
            float glow = phase(.44f,.55f)*(1f-phase(.65f,.85f))*warmup;
            // The die's four traces squeeze together, then fade as the jaws release.
            float charge=warmup*phase(0f,.18f)*(1f-phase(.77f,.99f));
            if(charge>0){
                float radius=4.1f-2.9f*travel;
                Draw.color(cyan,gold,glow);
                Draw.alpha(charge);
                Lines.stroke(.65f);
                for(int i=0;i<4;i++){
                    float a=i*90f;
                    float cx=x+Angles.trnsx(a,radius), cy=y+Angles.trnsy(a,radius);
                    float dx=Angles.trnsx(a+90f,radius*.65f), dy=Angles.trnsy(a+90f,radius*.65f);
                    Lines.line(cx-dx,cy-dy,cx+dx,cy+dy,false);
                }
                Lines.stroke(1f);
            }
            for(int i=0;i<4;i++){
                float a=90f*i;
                float shift=3.12f*travel;
                float px=x+Angles.trnsx(a-45f,shift), py=y+Angles.trnsy(a-45f,shift);
                Draw.reset();
                Draw.rect(tool,px,py,a);
                if(glow>0){
                    Draw.alpha(glow);
                    Draw.rect(hot,px,py,a);
                }
            }
            if(glow>0){
                Draw.color(heat,.62f*glow);
                Draw.rect("circle-shadow",x,y,12f*glow,12f*glow);
                Draw.color(gold,glow);
                Fill.circle(x,y,1.125f*glow);
                Drawf.light(x,y,18f,heat,.72f*glow);
            }
        }
    }
}
