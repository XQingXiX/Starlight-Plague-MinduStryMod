package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.gen.Building;
import mindustry.world.Block;
import mindustry.world.blocks.production.Pump;
import mindustry.world.draw.*;

/** Keep the impeller and the intake effects on the same pump warmup clock. */
public class ImpellerPump extends Pump{
    public ImpellerPump(String name){
        this(name, false);
    }

    protected ImpellerPump(String name, boolean gravity){
        super(name);
        float speed = gravity ? -1.45f : 2.65f;
        drawer = new DrawMulti(new DrawDefault(), new DrawRegion("-rotor", speed),
            new DrawBlock(){
                TextureRegion wave;

                @Override public void load(Block block){
                    if(gravity) wave = Core.atlas.find(block.name + "-wave");
                }

                @Override public void draw(Building build){
                    var pump = (PumpBuild)build;
                    if(pump.liquidDrop == null || pump.warmup() <= 0f) return;
                    float time = pump.totalProgress();
                    Draw.color(pump.liquidDrop.color, Color.white, .65f);
                    if(gravity){
                        for(int i = 0; i < 2; i++){
                            float t = (time / 48f + i * .5f) % 1f;
                            float diameter = Mathf.lerp(17f, 7f, t);
                            Draw.alpha(pump.warmup() * .62f * Mathf.sin(t * Mathf.pi));
                            Draw.rect(wave, pump.x, pump.y, diameter, diameter);
                        }
                    }else{
                        for(int i = 0; i < 4; i++){
                            float t = (time / 32f + i * .25f) % 1f;
                            float angle = time * speed + 90f * i + 135f - 36f * t;
                            float distance = Mathf.lerp(5.2f, 2.65f, t);
                            Draw.alpha(pump.warmup() * Mathf.sin(t * Mathf.pi));
                            Fill.circle(pump.x + Angles.trnsx(angle, distance),
                                pump.y + Angles.trnsy(angle, distance), .42f);
                        }
                    }
                    Draw.color();
                }
            }, new DrawRegion("-hub"), new DrawPumpLiquid());
    }
}
