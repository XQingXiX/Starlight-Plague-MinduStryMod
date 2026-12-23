package starlight.world.blocks;

import arc.graphics.Color;
import mindustry.world.blocks.power.ConsumeGenerator;
import mindustry.world.consumers.ConsumeItemFilter;
import mindustry.world.draw.DrawDefault;
import mindustry.world.draw.DrawRegion;
import mindustry.world.draw.DrawGlowRegion;
import mindustry.world.draw.DrawMulti;

/** Power generator that burns stardust. */
public class StardustGenerator extends ConsumeGenerator{
    public StardustGenerator(String name){
        super(name);

        // Only accept stardust; the filter is resolved lazily by name so load order does not matter.
        consume(new ConsumeItemFilter(item -> item.name.equals("starlight-stardust")));

        DrawGlowRegion glow = new DrawGlowRegion("-glow");
        glow.color = Color.valueOf("ffd479");
        glow.glowIntensity = 0.7f;
        glow.alpha = 0.9f;
        glow.glowScale = 10f;

        drawer = new DrawMulti(new DrawDefault(), new DrawRegion("-rotor", 2.25f), glow);
    }
}
