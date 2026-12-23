package starlight.world.blocks;

import arc.math.Mathf;
import mindustry.gen.Bullet;
import mindustry.world.blocks.defense.turrets.Turret.TurretBuild;

final class TurretReach{
    static boolean contains(TurretBuild gun, float x, float y){
        float range = gun.range();
        return Mathf.dst2(gun.x,gun.y,x,y) <= range*range;
    }

    // Keep the firing center even if the turret is dismantled. A homing round can
    // use its extra flight time to turn, but cannot leave the original range circle.
    static void limit(Bullet shot, float x, float y, float range){
        if(shot == null || shot.vel.isZero()) return;
        var previous = shot.mover;
        shot.mover = b -> {
            if(previous != null) previous.move(b);
            float dx = b.x-x, dy = b.y-y;
            if(dx*dx+dy*dy <= range*range) return;
            float scale = range/Mathf.len(dx,dy);
            b.set(x+dx*scale,y+dy*scale);
            b.time = b.lifetime;
        };
    }
}
