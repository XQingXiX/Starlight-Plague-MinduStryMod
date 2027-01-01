package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.entities.Effect;
import mindustry.gen.Call;
import mindustry.gen.Groups;
import mindustry.gen.Sounds;
import mindustry.graphics.Layer;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.power.ConsumeGenerator;
import mindustry.world.draw.*;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatValues;
import starlight.SolarDraw;

public class CoronaGenerator extends ConsumeGenerator{
    private static final int remnantsPerCycle = 6;
    private static final float growthTicks = 300f, collapseTicks = 12f;
    private static final float giantRadius = 5f * Vars.tilesize, blastRadius = 20f * Vars.tilesize;
    private static final float blastDamage = 6000f, peakPower = 600000f / 60f;
    public final Effect supernova = new Effect(SolarDraw.nebulaLifetime, blastRadius * 3f,
        e -> SolarDraw.nova(e.x, e.y, e.time, blastRadius, e.id));
    public Item core, remnant;
    public mindustry.type.Liquid coolant;

    @Override public boolean outputsItems(){ return true; }

    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.output, StatValues.items(itemDuration, new ItemStack(remnant, remnantsPerCycle)));
    }

    public CoronaGenerator(String name){
        super(name);
        buildType = CoronaBuild::new;
        noUpdateDisabled = false;
        updateClipRadius(giantRadius * 3f);
        DrawGlowRegion glow = new DrawGlowRegion("-glow");
        glow.color = Color.valueOf("ffce75");
        glow.glowIntensity = .55f;
        glow.glowScale = 8f;
        drawer = new DrawMulti(new DrawDefault(), new DrawRegion("-rotor", 1.2f),
            new DrawRegion("-inner", -1.8f), glow);
    }

    @Override public void init(){
        super.init();
        // Damage is resolved only by the server. Clients need the current growth phase too.
        if(!Vars.headless) Vars.netClient.addPacketHandler(name + "-rupture", data -> {
            if(!Vars.net.client() || !Vars.state.isGame()) return;
            int sep = data.indexOf(':');
            if(sep > 0 && Vars.world.build(arc.util.Strings.parseInt(data.substring(0, sep))) instanceof CoronaBuild gen
                && gen.block == this){
                gen.runaway = arc.util.Strings.parseFloat(data.substring(sep + 1));
                gen.rupture();
            }
        });
    }

    @Override public boolean canBreak(Tile tile){
        return !(tile.build instanceof CoronaBuild gen && gen.ruptured) && super.canBreak(tile);
    }

    public class CoronaBuild extends ConsumeGeneratorBuild{
        private float runaway;

        private boolean ruptured;

        private void rupture(){
            ruptured = true;
            productionEfficiency = 0f;
            noSleep();
        }

        @Override public float handleDamage(float amount){
            if(ruptured) return 0f;
            float hit = super.handleDamage(amount);
            if(hit < health || hit <= 0f) return hit;
            rupture();
            if(Vars.net.server()) Call.clientPacketReliable(name + "-rupture", pos() + ":" + runaway);
            // Keep the building alive for the existing animation. detonate() calls kill() directly.
            return health - 1f;
        }

        @Override public void heal(float amount){ if(!ruptured) super.heal(amount); }
        @Override public void heal(){ if(!ruptured) super.heal(); }
        @Override public boolean canPickup(){ return !ruptured && super.canPickup(); }
        @Override public boolean canBeReplaced(Block other){ return !ruptured && super.canBeReplaced(other); }

        @Override public byte version(){ return 3; }

        @Override public void write(Writes write){
            super.write(write);
            write.f(runaway);
            write.bool(ruptured);
        }

        @Override public void read(Reads read, byte revision){
            super.read(read, revision);
            runaway = revision >= 2 ? read.f() : 0f;
            ruptured = revision >= 3 && read.bool();
            if(ruptured) productionEfficiency = 0f;
        }

        @Override public boolean shouldConsume(){
            return !ruptured && runaway < growthTicks && super.shouldConsume();
        }

        @Override public void draw(){
            super.draw();
            if(!ruptured && generateTime <= 0f) return;
            float cycle = generateTime > 0f ? 1f - generateTime : .5f;
            float growth = Mathf.clamp(runaway / growthTicks);
            // Crossfade the normal reaction and giant over the final half-second of cooling.
            float mix = arc.math.Interp.smooth.apply(Mathf.clamp(growth * 10f));
            if(mix < 1f) SolarDraw.fusion(x, y, cycle, core.fullIcon, remnant.fullIcon, 1f - mix);
            if(mix <= 0f) return;
            float z = Draw.z();
            Draw.z(Layer.effect);
            float collapse = Mathf.clamp((runaway - growthTicks) / collapseTicks);
            float radius = Mathf.lerp(SolarDraw.fusionRadius(cycle), giantRadius, growth);
            SolarDraw.star(x, y, radius * (1f - collapse * collapse), Mathf.clamp(.35f + growth), collapse, mix);
            Draw.z(z);
        }

        @Override public void updateTile(){
            if(ruptured && runaway < growthTicks){
                runaway = Math.min(growthTicks, runaway + Time.delta);
                return;
            }
            if(items.has(remnant) && timer(timerDump, dumpTime)) dump(remnant);
            if(runaway >= growthTicks){
                productionEfficiency = 0f;
                runaway += Time.delta;
                if(runaway >= growthTicks + collapseTicks && !Vars.net.client() && !dead) detonate();
                return;
            }
            float remaining = generateTime;
            super.updateTile();
            if(remaining > 0f && (runaway > 0f || (enabled && efficiency <= 0f && liquids.get(coolant) <= 0f))){
                // Hold the reaction at its saved phase until the star returns to that radius.
                generateTime = remaining;
                if(efficiency > 0f){
                    runaway = Math.max(0f, runaway - Time.delta * efficiency);
                }else if(liquids.get(coolant) <= 0f){
                    runaway = Math.min(growthTicks, runaway + Time.delta);
                }else{
                    // Disabled with coolant present: retain the thermal state without generating.
                    productionEfficiency = 0f;
                    return;
                }
                productionEfficiency = Mathf.lerp(1f, peakPower / powerProduction, runaway / growthTicks);
                return;
            }
            if(efficiency <= 0f){
                generateTime = remaining;
                return;
            }
            generateTime = (remaining > 0f ? remaining : 1f) - edelta() / itemDuration;
            if(generateTime < .00001f){
                generateTime = 0f;
                for(int i = 0; i < remnantsPerCycle; i++){
                    if(items.get(remnant) < itemCapacity) offload(remnant);
                    else if(put(remnant)) produced(remnant);
                    else break;
                }
            }
        }

        @Override public void onDestroyed(){
            // The collapse has its own single damage event, independent of stored fuel.
            if(runaway < growthTicks + collapseTicks) super.onDestroyed();
        }

        private void detonate(){
            // Call.effectReliable sends to remote clients only. Play locally for solo/host.
            if(Vars.net.server()) Call.effectReliable(supernova, x, y, 0f, Color.white);
            if(!Vars.headless){
                supernova.at(x, y, 0f, Color.white);
                Sounds.explosionCore.at(x, y);
                Effect.shake(8f, 30f, x, y);
            }
            kill();
            Groups.unit.intersect(x - blastRadius, y - blastRadius, blastRadius * 2f, blastRadius * 2f, u -> {
                if(u.isValid() && u.hittable() && u.within(x, y, blastRadius)) u.damage(blastDamage);
            });
            // Check anchors once so a multiblock takes the same hit as a single tile.
            int reach = (int)(blastRadius / Vars.tilesize) + 1;
            for(int tx = tileX() - reach; tx <= tileX() + reach; tx++){
                for(int ty = tileY() - reach; ty <= tileY() + reach; ty++){
                    var target = Vars.world.build(tx, ty);
                    if(target != null && target != this && target.tileX() == tx && target.tileY() == ty
                        && target.within(x, y, blastRadius)) target.damage(blastDamage);
                }
            }
        }
    }
}
