package starlight;

import arc.math.Angles;
import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Call;
import mindustry.gen.Building;
import starlight.world.blocks.InterceptionNet;
import mindustry.gen.Healthc;
import mindustry.gen.Unit;
import mindustry.graphics.Pal;

/** A ventral discharge during forward attack runs. Timers belong to individual aircraft. */
final class AssaultLightning extends Ability{
    private final float damage, radius, interval;

    AssaultLightning(float damage, float tiles, float interval){
        this.damage = damage;
        this.radius = tiles * Vars.tilesize;
        this.interval = interval;
    }

    @Override public String getBundle(){
        return "ability.starlight-assault-lightning";
    }

    @Override public void update(Unit unit){
        if(Vars.net.client() || unit.dead || !unit.isFlying()) return;
        float forward = Angles.trnsx(unit.rotation, unit.vel.x) + Angles.trnsy(unit.rotation, unit.vel.y);
        if(forward < unit.type.speed * .75f || !Angles.within(unit.rotation, unit.vel.angle(), 35f)){
            data = 0f;
            return;
        }
        data += Time.delta;
        if(data < interval) return;
        data %= interval;

        var target = Units.closestTarget(unit.team, unit.x, unit.y, radius,
            other -> other.isGrounded() && other.within(unit, radius), b -> b.within(unit, radius));
        // A passing arc still touches the ground on an empty stretch of the flight path.
        Vec2 end = new Vec2(unit.x, unit.y - 18f);
        if(target instanceof Healthc victim){
            end.set(target);
            if(victim instanceof Building wall && wall.block instanceof InterceptionNet && AstralUnits.isPolluted(unit)){
                wall.damage(Vars.state.rules.blockHealth(wall.team));
            }else victim.damage(damage * unit.damageMultiplier() * Vars.state.rules.unitDamage(unit.team));
        }
        // Call.effect only sends packets. Single-player and the host render locally.
        Fx.chainLightning.at(unit.x, unit.y, 0f, Pal.lancerLaser, end);
        Fx.hitLancer.at(end.x, end.y, 0f, Pal.lancerLaser);
        Call.effect(Fx.chainLightning, unit.x, unit.y, 0f, Pal.lancerLaser, end);
        Call.effect(Fx.hitLancer, end.x, end.y, 0f, Pal.lancerLaser);
    }
}
