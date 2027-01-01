package starlight;

import arc.graphics.Color;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.content.Fx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Bullet;

import static mindustry.Vars.tilesize;

/** Two opposite phases share an aim line. Move the hitboxes along with the trails. */
public final class HelixBolt extends BasicBulletType{
    static final float reach = 15f * tilesize;
    private final float side;

    HelixBolt(int side, String color){
        super(4f, 30f);
        this.side = side;
        lifetime = reach / speed;
        keepVelocity = false;
        width = 4f;
        height = 6f;
        hitSize = 7f;
        shrinkX = shrinkY = 0f;
        trailLength = 23;
        trailWidth = 1.55f;
        trailColor = hitColor = backColor = lightColor = Color.valueOf(color);
        frontColor = backColor.cpy().lerp(Color.white,.55f);
        hitEffect = despawnEffect = Fx.hitBulletColor;
    }

    @Override public void update(Bullet b){
        float offset = side * (2f + 2f * Mathf.clamp(b.time / 5f))
            * Mathf.cos(b.time * (2f * Mathf.pi) / 14f);
        float normal = b.rotation() + 90f;
        b.set(b.x + Angles.trnsx(normal, offset - b.fdata), b.y + Angles.trnsy(normal, offset - b.fdata));
        b.fdata = offset;
        super.update(b);
    }
}
