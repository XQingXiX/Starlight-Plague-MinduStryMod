package starlight;

import arc.math.Angles;
import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.Vars;
import mindustry.ai.types.CommandAI;
import mindustry.ai.types.FlyingAI;
import mindustry.gen.Teamc;
import mindustry.gen.Unit;
import mindustry.type.UnitType;

/** Keep normal selection/command handling, but fly through targets instead of holding gun range. */
final class AssaultAI extends CommandAI{
    private final Pass pass = new Pass();
    private Vec2 home;

    static void apply(UnitType type){
        type.aiController = Raider::new;
        type.controller = u -> u.team == Vars.state.rules.waveTeam || u.team.isAI()
            ? new Raider() : new AssaultAI();
    }

    @Override public void defaultBehavior(){
        if(attackTarget != null && !invalid(attackTarget)){
            if(home == null) home = new Vec2(unit.x, unit.y);
            updateTargeting();
            pass.fly(unit, attackTarget);
            return;
        }

        if(home != null){
            if(attackTarget != null){
                attackTarget = null;
                targetPos = null;
            }
            // Explicit orders and queued waypoints supersede the automatic return.
            if(targetPos == null && commandQueue.isEmpty()) commandPosition(home);
            home = null;
            pass.clear();
        }
        super.defaultBehavior();
    }

    /** Wave aircraft retain vanilla FlyingAI target selection, including distant cores. */
    private static final class Raider extends FlyingAI{
        final Pass pass = new Pass();

        @Override public void updateMovement(){
            if(target == null){
                pass.clear();
                super.updateMovement();
            }else{
                pass.fly(unit, target);
            }
        }
    }

    private static final class Pass{
        final Vec2 thrust = new Vec2();
        float exitTime;
        Teamc last;

        void clear(){
            last = null;
            exitTime = 0f;
        }

        void fly(Unit unit, Teamc target){
            float speed = unit.speed();
            if(last != target){
                last = target;
                exitTime = 0f;
            }
            // Carry the aircraft beyond the strike point before banking for another pass.
            if(exitTime <= 0f && unit.within(target, speed * 2f)) exitTime = 14f;
            if(exitTime > 0f){
                exitTime -= Time.delta;
            }else{
                unit.rotation = Angles.moveToward(unit.rotation, unit.angleTo(target), 14f * Time.delta);
            }
            unit.moveAt(thrust.trns(unit.rotation, speed), 1f);
        }
    }
}
