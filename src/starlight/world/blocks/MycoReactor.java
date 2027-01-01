package starlight.world.blocks;

import mindustry.world.blocks.power.ConsumeGenerator;
import mindustry.world.draw.*;

public class MycoReactor extends ConsumeGenerator{
    public MycoReactor(String name){
        super(name);
        var glow=new DrawGlowRegion("-glow");
        glow.color=MycoCrafter.gold;
        glow.glowScale=7f;
        glow.glowIntensity=.4f;
        drawer=new DrawMulti(new DrawDefault(),new DrawRegion("-rotor",1.2f),glow);
    }
}
