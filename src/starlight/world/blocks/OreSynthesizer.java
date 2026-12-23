package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.graphics.Drawf;
import mindustry.type.ItemStack;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.consumers.ConsumeItems;

public class OreSynthesizer extends GenericCrafter{
    public boolean crystallize;
    private TextureRegion bed, tool, hot;
    private ItemStack[] feed = new ItemStack[0];
    private static final Color rose = Color.valueOf("d05977"), heat = Color.valueOf("ffaf66"),
        gold = Color.valueOf("ffeb95"), cool = Color.valueOf("834763");

    public OreSynthesizer(String name){
        super(name);
        buildType = OreBuild::new;
    }

    @Override public void init(){
        super.init();
        for(var consumer : consumers){
            if(consumer instanceof ConsumeItems inputs) feed = inputs.items;
        }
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

        // One icon per recipe ingredient. Only GenericCrafter commits the batch.
        private void ingredient(int index, float angle, float radius, float size, float alpha){
            if(size<=0 || alpha<=0) return;
            Draw.color(Color.white,alpha);
            Draw.rect(feed[index].item.fullIcon,x+Angles.trnsx(angle,radius),
                y+Angles.trnsy(angle,radius),size,size);
        }

        private void stir(){
            float melt = phase(.26f,.49f);
            float chill = phase(.58f,.79f);
            float molten = melt*(1f-chill);
            float angle = 240f*phase(.23f,.76f);
            if(warmup>0){
                Draw.color(rose,heat,melt);
                if(chill>0) Draw.color(heat,cool,chill);
                Draw.alpha(phase(.23f,.36f)*warmup*(1f-phase(.78f,.96f)));
                Fill.poly(x,y,8,5.175f-1.275f*chill,22.5f);
                Draw.color(gold,molten*warmup);
                for(int i=0;i<3;i++){
                    float a=angle+120f*i+30f;
                    Fill.circle(x+Angles.trnsx(a,3.225f),y+Angles.trnsy(a,3.225f),.48f);
                }
                for(int i=0;i<feed.length;i++){
                    float enter=phase(.035f*i,.15f+.035f*i);
                    ingredient(i,30f+i*120f+angle,7.95f-5.325f*enter-1.725f*melt,
                        3.9f*enter*(1f-melt),Mathf.clamp(warmup*3f)*enter*(1f-melt));
                }
                product(phase(.78f,.88f)*(1f-phase(.94f,1f)));
            }
            Draw.reset();
            Draw.rect(tool,x,y,angle);
        }

        private void press(){
            float enter = phase(0f,.19f);
            float close = phase(.27f,.54f);
            float travel = close*(1f-phase(.65f,.87f))*warmup;
            float glow = phase(.44f,.55f)*(1f-phase(.65f,.85f))*warmup;
            float fuse = phase(.38f,.54f);
            // Feed from behind each diagonal shoe, then compress into the shared die.
            for(int i=0;i<feed.length;i++){
                ingredient(i,135f+i*90f,7.35f-4.38f*enter-2.85f*close,
                    3.7f*enter*(1f-fuse),Mathf.clamp(warmup*3f)*enter*(1f-fuse));
            }
            product(phase(.65f,.86f)*(1f-phase(.94f,1f)));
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

        private void product(float scale){
            if(scale<=0f || warmup<=0f) return;
            Draw.color(Color.white,warmup);
            Draw.rect(outputItem.item.fullIcon,x,y,8f*scale,8f*scale);
        }
    }
}
