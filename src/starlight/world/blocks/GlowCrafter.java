package starlight.world.blocks;

import arc.graphics.Color;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.draw.DrawDefault;
import mindustry.world.draw.DrawRegion;
import mindustry.world.draw.DrawGlowRegion;
import mindustry.world.draw.DrawMulti;

/** GenericCrafter with an additive pulsing glow overlay (uses the {@code -glow} sprite). */
public class GlowCrafter extends GenericCrafter{
    public GlowCrafter(String name){
        super(name);
        if(name.endsWith("large-lumen-refinery")) buildType = RefineryBuild::new;

        DrawGlowRegion glow = new DrawGlowRegion("-glow");
        glow.color = Color.valueOf("8fe8ff");
        glow.glowIntensity = 0.55f;
        glow.alpha = 0.85f;
        glow.glowScale = 14f;

        drawer = new DrawMulti(new DrawDefault(), new DrawRegion("-rotor", name.endsWith("refinery") ? -1.2f : 1.65f), glow);
    }

    public class RefineryBuild extends GenericCrafterBuild{
        @Override
        public float getProgressIncrease(float baseTime){
            // Finish on tick 60 even when the last fraction of a 20-water input rounds down.
            float step = super.getProgressIncrease(baseTime);
            return step > 0f && Math.abs(1f - (progress + step)) < .00001f ? 1f - progress : step;
        }
    }
}
