package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.graphics.Layer;
import mindustry.world.blocks.production.GenericCrafter;

/** Collection effects use normalized craft progress, including partial power and overdrive. */
public class ParticleCrafter extends GenericCrafter{
    private static final Color chamber = Color.valueOf("292a36"), ash = Color.valueOf("babcc3"), blue = Color.valueOf("419dff"),
        ice = Color.valueOf("b6f7ff");
    private static final Color steel = Color.valueOf("777d90"), rim = Color.valueOf("b1b7c9"),
        shadow = Color.valueOf("191b27"), signal = Color.valueOf("73d6ef");
    private final boolean crystal;
    private transient TextureRegion lowerHousing;

    @Override
    public void load(){
        super.load();
        if(crystal){
            int height = region.height * 18 / 64;
            lowerHousing = new TextureRegion(region, 0, region.height - height, region.width, height);
        }
    }

    public ParticleCrafter(String name){
        super(name);
        crystal = name.endsWith("stardust-collector");
        buildType = ParticleBuild::new;
    }

    @Override
    public void init(){
        super.init();
        updateClipRadius(28f);
    }

    public class ParticleBuild extends GenericCrafterBuild{
        @Override
        public float getProgressIncrease(float baseTime){
            float step = super.getProgressIncrease(baseTime);
            // A sum of 120 single-precision steps can land just below one.
            if(step > 0f && Math.abs(1f - (progress + step)) < .000001f) return 1f - progress;
            return step;
        }

        @Override
        public void draw(){
            super.draw();
            if(!crystal && warmup <= 0.001f) return;
            float z = Draw.z();
            Draw.z(Layer.blockOver);
            if(crystal) condense(progress());
            else collect(progress());
            Draw.reset();
            Draw.z(z);
        }

        private void collect(float p){
            // Stagger three uneven rings so one reaches the intake as the next forms.
            float offset = Mathf.randomSeed(pos(), 0f, 360f);
            for(int i = 0; i < 3; i++){
                float t = (p + i / 3f) % 1f;
                float radius = 18f * (1f - t) + 1f;
                float spin = offset + i * 113f + (i == 1 ? -1 : 1) * (55f * t + 85f * t * t);
                float fade = warmup * Mathf.clamp(t * 6f) * Mathf.clamp((1f - t) * 6f);
                Draw.color(ash);
                Draw.alpha(fade * .62f);
                Lines.stroke(.34f + t * .23f);
                Lines.beginLine();
                for(int j = 0; j < 32; j++){
                    float a = j * 11.25f;
                    float r = radius * (1f + .12f * Mathf.sinDeg(3f*a + i*60f) + .07f * Mathf.cosDeg(5f*a + i*45f));
                    Lines.linePoint(x + Angles.trnsx(spin+a, r), y + Angles.trnsy(spin+a, r));
                }
                Lines.endLine(true);
                for(int j = 0; j < 5; j++){
                    float a = spin + 72f*j;
                    float r = radius * (.83f + .09f * (j%4));
                    Fill.square(x + Angles.trnsx(a,r), y + Angles.trnsy(a,r), .36f + .12f*(j%3), a);
                }
            }
            Lines.stroke(1f);
        }

        private float ease(float value){
            float t = Mathf.clamp(value);
            return t * t * (3f - 2f * t);
        }

        private void condense(float p){
            // Keep the static emblem hidden even when the machine stops between batches.
            Draw.color(chamber);
            Fill.circle(x, y, 3.2f);
            if(p > 0f) drawLift(p);
            if(warmup <= .001f) return;

            for(int i = 0; i < 12; i++){
                float t = (p - i * .031f) / .30f;
                if(t <= 0f || t >= 1f) continue;
                float a = i * 137.5f + 94f * ease(t);
                float r = (17f + i%4) * (1f - ease(t));
                float px = x + Angles.trnsx(a, r), py = y + Angles.trnsy(a, r);
                float fade = ease(t / .25f) * ease((1f - t) / .32f);
                float size = (.58f + .11f*(i%3)) * (.45f + .55f*fade);
                Draw.color(blue);
                Draw.alpha(warmup * fade);
                Fill.square(px, py, size, a);
                Draw.color(ice);
                Draw.alpha(warmup * fade);
                Fill.square(px, py, size*.53f, a);
            }
        }

        private void drawLift(float p){
            // The platform comes up empty and pauses before carrying the crystal down.
            float rise = ease((p - .43f) / .18f);
            float fall = Mathf.clamp((p - .55f) / .15f);
            float travel = ease((p - .77f) / .23f);
            float compression = .24f * Mathf.sinDeg(180f * Mathf.clamp((p - .70f) / .07f));
            float deck = y - 4.6f + 2.45f * rise - compression - 4.45f * travel;
            if(deck > y - 4.5f){
                Draw.color(shadow);
                Fill.rect(x, deck - .42f, 6.6f, 1.35f);
                Draw.color(steel);
                Fill.rect(x, deck - .42f, 6f, .86f);
                Draw.color(rim);
                Fill.rect(x, deck - .12f, 5.8f, .25f);
                for(int side = -1; side <= 1; side += 2){
                    Fill.rect(x + side * 2.87f, deck + .24f, .48f, .94f);
                }
                Draw.color(signal, ice, ease((p - .67f) / .04f));
                Fill.rect(x, deck - .52f, 2.1f, .32f);
            }

            float growth = ease((p - .13f) / .40f);
            float size = growth * (8.4f - 2.8f * ease(fall) - 2.4f * travel);
            // The lowest opaque pixel of the item sits about a third of its width below center.
            float center = Mathf.lerp(y + 2.05f * growth, deck + .31f * size, fall * fall);
            if(size > .01f){
                Draw.color();
                Draw.alpha(ease(growth * 3f) * (1f - ease((travel - .35f) / .65f)));
                Draw.rect(outputItem.item.fullIcon, x, center, size, size);
            }
            // Redraw the lip in front so the lift disappears inside the machine.
            Draw.color();
            Draw.rect(lowerHousing, x, y - 5.75f, 16f, 4.5f);
        }
    }
}
