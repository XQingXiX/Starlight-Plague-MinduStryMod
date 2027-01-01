package starlight.world.blocks;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.Tmp;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.type.ItemStack;
import mindustry.world.consumers.ConsumeItems;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.consumers.ConsumeLiquid;
import mindustry.world.meta.*;

public class FlareSynthesizer extends GenericCrafter{
    private static final Color molten = Color.valueOf("ffb450"), hot = Color.valueOf("fff3ba");
    public Liquid fluid;
    public float fluidPerBatch;
    private TextureRegion die, ingot;
    private ItemStack[] materials = new ItemStack[0];

    public FlareSynthesizer(String name){
        super(name);
        buildType = SynthBuild::new;
    }

    @Override public void init(){
        // Commit liquid with the solids, even when overdriven or interrupted mid-cycle.
        consume(new ConsumeLiquid(fluid,fluidPerBatch){
            @Override public float efficiency(Building b){ return b.liquids.get(liquid)>=amount ? 1f : 0f; }
            @Override public void trigger(Building b){ b.liquids.remove(liquid,amount); }
            @Override public void display(Stats s){ s.add(Stat.input,liquid,amount,false); }
        }.update(false));
        super.init();
        for(var consumer : consumers){
            if(consumer instanceof ConsumeItems inputs) materials = inputs.items;
        }
    }

    @Override public void load(){
        super.load();
        die = Core.atlas.find(name+"-die");
        ingot = Core.atlas.find(name+"-ingot");
    }

    public class SynthBuild extends GenericCrafterBuild{
        @Override public float getProgressIncrease(float baseTime){
            float step = super.getProgressIncrease(baseTime);
            return step>0 && Math.abs(1f-progress-step)<.00001f ? 1f-progress : step;
        }

        private float phase(float a,float b){
            return Interp.smooth.apply(Mathf.clamp((progress-a)/(b-a)));
        }

        private void glow(float cx,float cy,float radius,float intensity){
            if(intensity<=0f) return;
            Draw.color();
            Draw.blend(Blending.additive);
            var shade = Tmp.c1.set(molten).a(intensity);
            Fill.light(cx,cy,32,radius,shade,Tmp.c2.set(shade).a(0f));
            Draw.blend();
        }

        @Override public void draw(){
            super.draw();
            float clamp = phase(.20f,.34f)-phase(.73f,.88f);
            float heat = phase(.34f,.47f)-phase(.64f,.78f);
            float melt = phase(.42f,.56f), pool = melt-phase(.57f,.74f);
            float head = 5.75f*phase(.52f,.61f), tail = 5.75f*phase(.69f,.76f);
            float fill = phase(.57f,.74f), cool = phase(.71f,.80f), exit = phase(.81f,.995f);

            // The feed port drops a sample of each solid into the crucible.
            if(melt<1f){
                for(int i=0;i<materials.length;i++){
                    float start = .025f*i, feed = phase(start,start+.16f);
                    float size = 3.6f*(1f-melt)*Math.min(feed*4f,1f);
                    if(size<=0f) continue;
                    Draw.mixcol(hot,heat*.75f);
                    Draw.rect(materials[i].item.fullIcon,x+(i-1)*2.8f*feed,y+10f*(1f-feed),size,size);
                }
                Draw.reset();
            }

            if(pool>0f){
                Draw.color(molten);
                Fill.rect(x,y,5.6f*pool,2.6f*pool);
                for(int side : Mathf.signs) Fill.circle(x+side*2.8f*pool,y,1.3f*pool);
                Draw.color(hot);
                Fill.rect(x,y,6.4f*pool,1.2f*pool);
                glow(x,y,6f,.65f*pool);
            }
            for(int side : Mathf.signs){
                if(head>tail){
                    float mid = y+side*(head+tail)/2f;
                    Draw.color(molten);
                    Fill.rect(x,mid,1.35f,head-tail);
                    float tip = Math.min(.85f,(head-tail)*.5f)*(1f-fill);
                    Fill.circle(x,y+side*head,tip);
                    Draw.color(hot);
                    Fill.rect(x,mid,.55f,head-tail);
                    Fill.circle(x,y+side*head,tip*.55f);
                }
                if(fill>0f){
                    // Spread from the inner lip to the far wall, then eject both castings.
                    float h = 3.5f*phase(.57f,.66f), w = 8f*fill;
                    float cy = y+side*(4f+h/2f);
                    // The pool recedes as the blue and gold grain solidifies.
                    Draw.color(molten,1f-cool);
                    Fill.rect(x,cy,w,h);
                    Draw.color(hot,.85f*(1f-cool));
                    Fill.rect(x,cy+h*.31f,w,h*.18f);
                    if(cool>0f && exit<1f){
                        // Slide each ingot under its outer housing. Rotating the lower
                        // casting also rotates the clipped leading edge toward its port.
                        float lip=10.5f, inner=Mathf.lerp(4f,lip,exit);
                        float visible=Math.min(h,lip-inner);
                        if(visible>0f){
                            var slice=Tmp.tr1;
                            slice.set(ingot);
                            slice.v=Mathf.lerp(ingot.v2,ingot.v,visible/h);
                            Draw.color(Color.white,cool);
                            Draw.rect(slice,x,y+side*(inner+visible*.5f),w,visible,side==1?0f:180f);
                        }
                    }
                    glow(x,cy,6f,fill*(1f-cool)*.65f);
                }
                Draw.reset();
                float dx = 10.8f-3.3f*clamp;
                Draw.rect(die,x+side*dx,y,side==1?0f:180f);
                if(heat>0f){
                    float strip = x+side*(dx-1.5f);
                    Draw.color(Color.white,heat);
                    Fill.rect(strip,y,1f,4f);
                    glow(strip,y,5f,.88f*heat);
                }
                Draw.reset();
            }
        }
    }
}
