package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.TextureRegion;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.graphics.Layer;
import mindustry.world.blocks.production.GenericCrafter;

public class WaterSolidifier extends GenericCrafter{
    private static final Color deep = Color.valueOf("21497c"), blue = Color.valueOf("3189db"),
        foam = Color.valueOf("89ebff");

    private TextureRegion bottom, cover;

    @Override
    public void load(){
        super.load();
        bottom = Core.atlas.find(name+"-bottom");
        cover = Core.atlas.find(name+"-cover");
    }

    public WaterSolidifier(String name){
        super(name);
        buildType = SolidifierBuild::new;
    }

    public class SolidifierBuild extends GenericCrafterBuild{
        @Override
        public float getProgressIncrease(float baseTime){
            float step = super.getProgressIncrease(baseTime);
            // Avoid delaying a full 60-tick batch by a tick due to float rounding.
            return step > 0 && Math.abs(1f - progress - step) < .000001f ? 1f - progress : step;
        }

        private float phase(float start, float end){
            float t = Mathf.clamp((progress - start) / (end - start));
            return t*t*(3f-2f*t);
        }

        // Clip the circular pool to a horizontal waterline, leaving the item below it visible as it drains.
        private void water(float radius, float level){
            if(level <= -radius) return;
            if(level >= radius){
                Fill.circle(x,y,radius);
                return;
            }
            float bottom = -radius, width = 0;
            for(int i=1;i<=24;i++){
                float top = Math.min(level, radius*(i/12f-1f));
                float span = Mathf.sqrt(Math.max(0f,radius*radius-top*top));
                Fill.quad(x-width,y+bottom,x-span,y+top,x+span,y+top,x+width,y+bottom);
                if(top >= level) break;
                bottom = top;
                width = span;
            }
        }

        @Override
        public void draw(){
            if(progress <= 0f){
                super.draw();
                return;
            }
            Draw.rect(bottom,x,y);
            float z = Draw.z();
            Draw.z(Layer.blockOver);
            float pool = 4.65f * phase(0f,.31f);
            float drain = phase(.4f,.78f);
            if(progress >= .35f){
                float release = phase(.85f,1f);
                float size = 6.5f*(1f-.55f*release);
                Draw.color();
                Draw.alpha(1f-release);
                Draw.rect(outputItem.item.fullIcon,x,y-1.25f*release,size,size);
            }
            if(pool > .01f && drain < 1f){
                float level = pool*(1f-2f*drain);
                Draw.color(deep);
                water(pool,level);
                Draw.color(blue);
                water(pool*.86f,level);
                Draw.color(foam);
                Lines.stroke(.22f);
                if(drain == 0f){
                    Draw.alpha(1f-phase(.35f,.4f));
                    for(int i=0;i<3;i++) Lines.arc(x,y,pool*.74f,.16f,i*120+progress*320);
                }else{
                    float span = Mathf.sqrt(Math.max(0f,pool*pool-level*level));
                    Lines.line(x-span,y+level,x+span,y+level);
                }
            }
            for(int i=0;i<4;i++){
                float angle = i*90f;
                // Four inlets feed the central basin.
                for(int k=0;k<3;k++){
                    float t = Mathf.clamp((progress-.055f*k)/.29f);
                    if(t<=0f || t>=1f) continue;
                    float a = angle + t*t*65f, r = 4.45f-3.35f*t;
                    Draw.color(foam,blue,t);
                    Fill.circle(x+Angles.trnsx(a,r),y+Angles.trnsy(a,r),.56f*Mathf.sin(t*Mathf.pi));
                }
            }
            Draw.reset();
            // Draw the opaque rim and glass last so droplets and cargo stay inside.
            Draw.rect(cover,x,y);
            Draw.z(z);
        }
    }
}
