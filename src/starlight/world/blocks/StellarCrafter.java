package starlight.world.blocks;

import arc.graphics.Color;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.draw.DrawDefault;
import mindustry.world.draw.DrawRegion;
import mindustry.world.draw.DrawFlame;
import mindustry.world.draw.DrawGlowRegion;
import mindustry.world.draw.DrawMulti;

/** High-tech smelter: base sprite, animated flame (uses {@code -top}) and additive glow (uses {@code -glow}). */
public class StellarCrafter extends GenericCrafter{
    protected DrawFlame flame;
    protected DrawGlowRegion glow;

    public StellarCrafter(String name){
        super(name);
        if(name.endsWith("star-smelter")) buildType = SmelterBuild::new;

        flame = new DrawFlame(Color.valueOf("ffc56a"));
        flame.flameRadius = 5f;
        flame.flameRadiusIn = 2.8f;
        flame.flameRadiusScl = 5f;
        flame.flameRadiusMag = 0.55f;
        flame.flameRadiusInMag = 0.3f;
        flame.lightRadius = 55f;
        flame.lightAlpha = 0.5f;

        glow = new DrawGlowRegion("-glow");
        glow.color = Color.valueOf("ffd479");
        glow.glowIntensity = 0.5f;
        glow.alpha = 0.8f;
        glow.glowScale = 12f;

        drawer = new DrawMulti(new DrawDefault(), new DrawRegion("-rotor", name.endsWith("forge") ? -0.55f : 0.85f), flame, glow);
    }

    public class SmelterBuild extends GenericCrafterBuild{
        @Override
        public float getProgressIncrease(float baseTime){
            float step = super.getProgressIncrease(baseTime);
            // Consuming exactly 12 lumina in 120 ticks leaves progress at 0.9999986.
            if(step > 0f && Math.abs(1f - (progress + step)) < .00001f) return 1f - progress;
            return step;
        }
    }

    @Override
    public void init(){
        super.init();

        // Scale the flame with block size (3x3 forge gets a much larger flame).
        float scale = Math.max(size, 1);
        flame.flameRadius = 1.65f * scale;
        flame.flameRadiusIn = 0.9f * scale;
        flame.lightRadius = 28f * scale;
    }
}
