package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Log;
import mindustry.gen.Bullet;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.Vars;
import mindustry.graphics.Layer;
import mindustry.content.Fx;
import mindustry.content.Liquids;
import mindustry.world.consumers.Consume;
import mindustry.entities.Damage;
import mindustry.entities.Units;
import mindustry.game.Team;
import mindustry.type.StatusEffect;
import mindustry.world.blocks.defense.ForceProjector;

/**
 * 大气层: a force projector that periodically emits a pulse damaging and marking enemies inside its shield radius.
 * Uses {@code -top} for the shield overlay sprite.
 */
public class AegisProjector extends ForceProjector{
    /** Ticks between pulses. */
    public float pulseInterval = 240f;
    /** Damage dealt to enemies in range per pulse. */
    public float pulseDamage = 45f;
    /** Duration of 星蚀 applied by each pulse. */
    public float pulseStatusDuration = 300f;
    public Color pulseColor = Color.valueOf("8fe8ff");

    public AegisProjector(String name){
        super(name);
        // Use the vanilla phase channel for the break threshold, bar and logic sensor.
        // This is only a gate. The existing coolant consumer handles all liquid use.
        itemConsumer = new Consume(){
            @Override public float efficiency(Building build){
                return ((AegisBuild)build).phaseHeat;
            }
        };
    }

    @Override
    public void load(){
        super.load();
        // ContentRegions only handles vanilla classes, so load the inherited topRegion manually for mod subclasses.
        if(topRegion == null || !topRegion.found()){
            topRegion = Core.atlas.find(name + "-top");
        }
    }

    public class AegisBuild extends ForceBuild{
        public float pulseTimer;

        // Only hold attribution during the synchronous damage -> killed call.
        private Team attacker;
        private Bullet projectile;

        @Override public void damage(Bullet bullet, Team source, float amount){
            if(source == team && team != Team.derelict) return;
            Bullet previous = projectile;
            projectile = bullet;
            try{
                super.damage(bullet, source, amount);
            }finally{
                projectile = previous;
            }
        }

        @Override public void damage(Team source, float amount){
            if(source == team && team != Team.derelict) return;
            Team previous = attacker;
            attacker = source;
            try{
                super.damage(source, amount);
            }finally{
                attacker = previous;
            }
        }

        @Override public void killed(){
            if(!Vars.net.client()){
                var bullet = projectile;
                var owner = bullet == null ? null : bullet.owner;
                String weapon = owner instanceof Building b && b.block != null ? b.block.name :
                    owner instanceof Unit u && u.type != null ? u.type.name : "unknown";
                StringBuilder cause = new StringBuilder();
                for(var frame : new Throwable().getStackTrace()){
                    String cls = frame.getClassName();
                    if(cls.equals(AegisBuild.class.getName()) || cls.equals(Building.class.getName())
                        || cls.equals("mindustry.world.Tile") || cls.equals("mindustry.gen.Call")) continue;
                    if(cause.length() > 0) cause.append(" <- ");
                    cause.append(cls).append('.').append(frame.getMethodName());
                    if(cause.length() >= 160) break;
                }
                Log.info("[starlight/aegis] destroyed sector=@ wave=@ tile=(@,@) team=@ hp=@ broken=@ buildup=@ source=@ owner=@ bullet=@ cause=@",
                    Vars.state.rules.sector, Vars.state.wave, tileX(), tileY(), team, health, broken, buildup,
                    attacker, weapon, bullet == null || bullet.type == null ? "-" : bullet.type.id, cause);
            }
            super.killed();
        }

        @Override
        public void updateTile(){
            phaseHeat = enabled && efficiency > 0f && liquids != null &&
                liquids.current() == Liquids.cryofluid && coolantConsumer.efficiency(this) > 0f ? 1f : 0f;
            if(phaseHeat > 0f && buildup > 0f){
                // ForceBuild applies the coolant's heat-capacity factor before it checks
                // break/restart thresholds. Offset the difference on this shield only.
                float water = 1f + (Liquids.water.heatCapacity - .4f) * .9f;
                float cryo = 1f + (Liquids.cryofluid.heatCapacity - .4f) * .9f;
                float base = broken ? cooldownBrokenBase : cooldownNormal;
                buildup += delta() * base * cooldownLiquid * (cryo - 1.3f * water);
            }
            super.updateTile();

            if(team == Team.derelict || broken || efficiency <= 0f){
                pulseTimer = 0f;
                return;
            }

            pulseTimer += delta();
            if(pulseTimer >= pulseInterval){
                pulseTimer = 0f;
                pulse();
            }
        }

        @Override
        public void draw(){
            super.draw();
            if(team == Team.derelict || broken || efficiency <= 0f || pulseInterval <= 0f) return;

            // The four capacitors fill in sequence before the shield pulse.
            float charge = 4f * pulseTimer / pulseInterval;
            for(int i = 0; i < 4; i++){
                Draw.color(pulseColor, Color.white, Mathf.clamp(charge - i));
                Draw.alpha(warmup * Mathf.clamp(charge - i));
                float angle = 90f - i * 90f;
                float cx = x + Angles.trnsx(angle, 8.5f), cy = y + Angles.trnsy(angle, 8.5f);
                float edge = pixelRadius(4);
                Fill.poly(cx, cy, 4, 1.768f - edge, 90f);
                float lit = Draw.getColorPacked();
                Draw.alpha(0f);
                band(cx, cy, 4, 90f, 1.768f - edge, 1.768f + edge, lit, Draw.getColorPacked());
            }
            Draw.reset();
        }

        // Feather one screen pixel across the edge, independently of camera zoom.
        private float pixelRadius(int n){
            float pixelsPerUnit = Math.abs(Draw.proj().val[0]) * Core.graphics.getWidth() * .5f;
            return Math.min(.7f, .5f / (pixelsPerUnit * Mathf.cosDeg(180f / n)));
        }

        private void band(float cx, float cy, int n, float rotation, float inner, float outer, float a, float b){
            for(int i = 0; i < n; i++){
                float start = rotation + i * 360f / n, end = rotation + (i + 1) * 360f / n;
                float ax = Mathf.cosDeg(start), ay = Mathf.sinDeg(start);
                float bx = Mathf.cosDeg(end), by = Mathf.sinDeg(end);
                Fill.quad(cx + ax * inner, cy + ay * inner, a, cx + ax * outer, cy + ay * outer, b,
                    cx + bx * outer, cy + by * outer, b, cx + bx * inner, cy + by * inner, a);
            }
        }

        @Override
        public void drawShield(){
            // The animated pass requires an opaque mask for the game's shield shader.
            if(Vars.renderer.animateShields){
                super.drawShield();
                return;
            }
            float r = realRadius();
            if(broken || r <= .001f) return;
            Draw.z(Layer.shields);
            Draw.color(team.color, Color.white, Mathf.clamp(hit));
            float solid = Draw.getColorPacked();
            Draw.alpha(.09f + Mathf.clamp(.08f * hit));
            float fill = Draw.getColorPacked();
            float half = Math.min(r, .75f / Mathf.cosDeg(180f / sides));
            float edge = Math.min(half, pixelRadius(sides));
            float inside = Math.max(0f, r - half - edge);
            Fill.poly(x, y, sides, inside, shieldRotation);
            band(x, y, sides, shieldRotation, inside, r - half + edge, fill, solid);
            band(x, y, sides, shieldRotation, r - half + edge, r + half - edge, solid, solid);
            Draw.alpha(0f);
            band(x, y, sides, shieldRotation, r + half - edge, r + half + edge, solid, Draw.getColorPacked());
            Draw.reset();
        }

        public void pulse(){
            float r = realRadius();
            if(team == Team.derelict || r <= 0f || !isValid()) return;

            if(!Vars.headless){
                Fx.pointShockwave.at(x, y, r, pulseColor);
            }

            if(Vars.net.client()){
                return;
            }

            // Campaign relaunch turns surviving structures into derelicts. The complete
            // blast helper damages them once per tile, including explosive wreckage.
            Units.nearbyEnemies(team, x, y, r, unit -> {
                if(unit.team == Team.derelict || !unit.hittable() || !unit.checkTarget(true, true) || !unit.within(x, y, r)) return;
                // Keep the standard radial damage falloff and outward impulse.
                float distance = unit.dst(x, y);
                float strength = 1f - distance / r;
                unit.damage(pulseDamage * Mathf.lerp(.4f, 1f, strength));
                if(distance > .001f){
                    float push = 2f * strength / (distance * unit.mass());
                    unit.vel.add((unit.x - x) * push, (unit.y - y) * push);
                }
            });
            Units.nearbyBuildings(x, y, r, target -> {
                if(target.team != team && target.team != Team.derelict && target.isValid() && target.within(x, y, r)){
                    target.damage(team, pulseDamage);
                }
            });

            StatusEffect mark = Vars.content.statusEffect("starlight-mark");
            if(mark != null){
                Damage.status(team, x, y, r, mark, pulseStatusDuration, true, true, 0.9f);
            }
        }
    }
}
