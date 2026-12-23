package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import mindustry.content.Items;
import mindustry.graphics.Layer;
import mindustry.type.Item;
import mindustry.world.blocks.production.Separator;

public class DustSeparator extends Separator{
    // Separator.results stores probability weights, independent of the output counts.
    private static int batchSize(Item item){
        return item == Items.silicon ? 2 : 4;
    }

    private static final Color ash = Color.valueOf("9289a7"), light = Color.valueOf("d3cde2");
    private TextureRegion fan, tray, cover;
    private final TextureRegion slice = new TextureRegion();

    public DustSeparator(String name){
        super(name);
        hasLiquids = false;
        buildType = DustBuild::new;
    }

    @Override
    public void load(){
        super.load();
        fan = Core.atlas.find(name+"-fan");
        tray = Core.atlas.find(name+"-tray");
        cover = Core.atlas.find(name+"-cover");
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{Core.atlas.find(name+"-icon")};
    }

    public class DustBuild extends SeparatorBuild{
        @Override
        public boolean shouldConsume(){
            int stored = items.get(results[0].item) + items.get(results[1].item);
            return enabled && stored + batchSize(trayResult()) <= itemCapacity;
        }

        @Override
        public float getProgressIncrease(float baseTime){
            float step = super.getProgressIncrease(baseTime);
            return step > 0 && Math.abs(1f-progress-step)<.000001f ? 1f-progress : step;
        }

        // SeparatorBuild chooses one result per cycle and persists its seed and progress.
        @Override
        public void offload(Item item){
            for(int i=0;i<batchSize(item);i++) super.offload(item);
        }

        public Item trayResult(){
            int first = results[0].amount;
            return results[Mathf.randomSeed(seed,0,first+results[1].amount-1)<first ? 0 : 1].item;
        }

        private float phase(float a,float b){
            float t = Mathf.clamp((progress-a)/(b-a));
            return t*t*(3f-2f*t);
        }

        // Clip the sliding tray to the tunnel openings without scaling its cargo.
        private void traySprite(TextureRegion sprite, float cx, float cy, float size){
            float left = cx-size/2, right = cx+size/2;
            float start = Math.max(left,x-4.5f), end = Math.min(right,x+4.5f);
            if(end<=start) return;
            slice.set(sprite);
            float du = (sprite.u2-sprite.u)/size;
            slice.u += (start-left)*du;
            slice.u2 -= (right-end)*du;
            Draw.rect(slice,(start+end)/2,cy,end-start,size);
        }

        @Override
        public void draw(){
            super.draw();
            float z = Draw.z();
            Draw.z(Layer.blockOver);
            float p = progress;
            float enter = Mathf.clamp(p/.29f), exit = Mathf.clamp((p-.71f)/.29f);
            float cx = x+8f*(exit*exit-(1-enter)*(1-enter));
            traySprite(tray,cx,y,8);
            Item cargo = p < .46f ? consItems.items[0].item : trayResult();
            traySprite(cargo.fullIcon,cx,y,5.45f);

            float wind = phase(.27f,.41f)*(1-phase(.49f,.66f));
            if(wind>0){
                Draw.color(light);
                Draw.alpha(wind);
                Lines.stroke(.16f);
                for(int i=-1;i<=1;i++){
                    float dx = ((p*7+i*.37f+1)%1)*1.7f;
                    Lines.line(x-4.5f+dx,y+i*.85f,x-3+dx,y+i*.85f);
                }
                float center = x-2.4f*(1-phase(.27f,.41f))+3f*phase(.49f,.66f);
                Draw.color(ash);
                Draw.alpha(wind);
                Fill.circle(center,y,3.6f*wind);
                for(int i=0;i<30;i++){
                    float t=(i*.618f+p*1.65f)%1;
                    float v=Mathf.sin(i*7.1f+p*17);
                    Draw.color(ash,light,(i%5)*.17f);
                    Draw.alpha(wind*.9f);
                    Fill.circle(center+(t-.5f)*6,y+v*2.2f,wind*(.55f+.24f*(i%4)));
                }
            }
            Draw.reset();
            Draw.rect(cover,x,y);
            Draw.rect(fan,x-5.75f,y,4f,4f,-360*phase(.2f,.72f));
            Draw.z(z);
        }
    }
}
