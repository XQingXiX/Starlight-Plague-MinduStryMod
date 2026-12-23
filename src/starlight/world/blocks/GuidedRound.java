package starlight.world.blocks;

import arc.math.Angles;
import arc.util.Time;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.*;

public class GuidedRound extends BasicBulletType{
    @Override public void updateHoming(Bullet b){
        if(b.data instanceof Unit lock && lock.isValid() && lock.team != b.team && lock.isFlying() && lock.targetable(b.team)){
            if(b.time >= homingDelay)
                b.vel.setAngle(Angles.moveToward(b.rotation(), b.angleTo(lock), homingPower*50f*Time.delta));
        }else super.updateHoming(b);
    }
}
