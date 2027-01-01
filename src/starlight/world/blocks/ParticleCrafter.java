package starlight.world.blocks;

import arc.Core;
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
    private static final Color ash = Color.valueOf("babcc3");
    private final boolean crystal;
    private static final Color frost = Color.valueOf("bdfaff");
    private static final Color lumen = Color.valueOf("56cee9");
    private static final String[] corners = {"nw", "ne", "se", "sw"};
    private transient TextureRegion bed, cap, gem, light;
    private final TextureRegion[] slides = new TextureRegion[4];

    @Override
    public void load(){
        super.load();
        if(crystal){
            bed = Core.atlas.find(name + "-bed");
            cap = Core.atlas.find(name + "-cap");
            light = Core.atlas.find(name + "-light");
            for(int i = 0; i < slides.length; i++){
                slides[i] = Core.atlas.find(name + "-" + corners[i]);
            }
            gem = Core.atlas.find(name + "-gem");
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
            if(crystal){
                condense(progress());
                Draw.reset();
                drawTeamTop();
                return;
            }
            super.draw();
            if(warmup <= 0.001f) return;
            float z = Draw.z();
            Draw.z(Layer.blockOver);
            collect(progress());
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
            // All four slides share the canvas pivot. The cover hides their outer ends.
            float clamp = ease(p / .31f) - ease((p - .43f) / .3f);
            float grow = ease((p - .12f) / .57f);
            float drop = ease((p - .81f) / .19f);
            float power = warmup * (.26f + .74f * (ease(p / .32f) - ease((p - .73f) / .22f)));
            Draw.rect(bed, x, y);
            for(int i = 0; i < slides.length; i++){
                int sx = i == 0 || i == 3 ? -1 : 1, sy = i < 2 ? 1 : -1;
                float offset = .5f - 1.25f * clamp;
                Draw.rect(slides[i], x + sx * offset, y + sy * offset);
            }
            if(warmup > .001f){
                // Inward streams converge on the seed before the slides retract.
                float flux = warmup * clamp;
                float stroke = Lines.getStroke();
                Draw.color(lumen, flux * .75f);
                Lines.stroke(.32f);
                for(int i = 0; i < 4; i++){
                    float a = 45f + 90f * i;
                    Lines.lineAngle(x, y, a, 4.55f - clamp * 1.7f);
                }
                Lines.stroke(stroke);
                // Particles taper away at both ends, including the craft loop boundary.
                for(int i = 0; i < 12; i++){
                    float t = (p * 2f + i / 12f) % 1f;
                    float a = 90f * (i % 4) + (i / 4 - 1) * 12f + 30f * t;
                    float r = 8.5f - 7.8f * t;
                    float f = Mathf.sin(t * Mathf.pi);
                    Draw.color(i % 3 == 0 ? frost : lumen, power * f);
                    Fill.square(x + Angles.trnsx(a, r), y + Angles.trnsy(a, r), .38f * f, 45f);
                }
                Draw.reset();
            }
            if(grow > 0f && drop < 1f){
                // Settle into the well after the crystal has reached its full height.
                float size = 6f * grow * (1f - drop);
                float flash = warmup * (ease((p - .64f) / .1f) - ease((p - .74f) / .09f));
                Draw.mixcol(Color.white, .68f * flash);
                Draw.rect(gem, x, y - 1.85f * drop, size, size);
                Draw.mixcol();
            }
            Draw.rect(cap, x, y);
            Draw.alpha(power);
            Draw.rect(light, x, y);
        }
    }
}
