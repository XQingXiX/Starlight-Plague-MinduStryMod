package starlight;

import arc.graphics.Color;
import starlight.world.blocks.FieldWall;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.content.Fx;
import mindustry.entities.Damage;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Sounds;

/** 曜日按发射时锁定的坐标减速飞行，抵达后悬停并触发超新星。 */
public class EternalStarBulletType extends BulletType{
    private static final float maxDistance = 100f * mindustry.Vars.tilesize;
    private static final float arrival = .9f;
    private static final float flightSpeed = 2.7f;
    // Preserve the old spatial damage cadence and the final 14-tile exclusion.
    private static final float coronaSpacing = 54f;
    private static final float quietDistance = 14f * mindustry.Vars.tilesize;
    public float coronaRadius = 6f * mindustry.Vars.tilesize;
    public float coronaDamage = 500f;
    public float explosionRadius = 50f * mindustry.Vars.tilesize;
    public float explosionDamage = 12000f;
    private static final float nebulaDps = 6000f;

    public static final Color starLightColor = Color.valueOf("ffb347");

    public final Effect explosionEffect = new Effect(SolarDraw.nebulaLifetime, 1200f, e ->
        SolarDraw.nova(e.x, e.y, e.time, explosionRadius, e.id));

    public EternalStarBulletType(){
        speed = flightSpeed;
        damage = explosionDamage;
        ammoMultiplier = 1f;
        reloadMultiplier = 1f;
        rangeOverride = maxDistance;
        lifetime = duration(maxDistance) + 60f;

        collides = false;
        collidesTiles = false;
        collidesAir = false;
        collidesGround = false;
        hittable = false;
        reflectable = false;
        absorbable = false;
        keepVelocity = false;
        removeAfterPierce = false;

        hitEffect = Fx.none;
        despawnEffect = Fx.none;
        shootEffect = Fx.none;
        smokeEffect = Fx.none;
        trailEffect = Fx.none;
        hitSound = Sounds.none;
        despawnSound = Sounds.none;

        drawSize = 560f;
        hitSize = 10f;
        hitColor = starLightColor;
    }

    @Override
    public void init(Bullet b){
        super.init(b);

        StarState s = new StarState();
        s.sx = b.x;
        s.sy = b.y;
        float ex = b.aimX(), ey = b.aimY();
        if(ex < -1000f || ey < -1000f || (ex == -1f && ey == -1f)){
            ex = b.x + Angles.trnsx(b.rotation(), maxDistance);
            ey = b.y + Angles.trnsy(b.rotation(), maxDistance);
        }
        float distance = Mathf.dst(b.x, b.y, ex, ey);
        float scale = distance > maxDistance ? maxDistance / distance : 1f;
        s.ex = scale == 1f ? ex : b.x + (ex - b.x) * scale;
        s.ey = scale == 1f ? ey : b.y + (ey - b.y) * scale;
        s.totalDist = Math.min(distance, maxDistance);
        s.duration = duration(s.totalDist);
        b.data = s;
        b.vel.set(0f, 0f);
    }

    @Override
    public void update(Bullet b){
        super.update(b);
        if(!(b.data() instanceof StarState s)){
            b.hit(true);
            b.remove();
            return;
        }

        if(s.exploded){
            if(!mindustry.Vars.net.client()){
                float dt = Math.min(Time.delta, b.lifetime - b.time);
                float radius = SolarDraw.nebulaRadius(b.time + dt, explosionRadius);
                float amount = nebulaDps * dt / 60f;
                Units.nearbyEnemies(b.team, b.x, b.y, radius, u -> {
                    if(u.isValid() && u.hittable()) u.damage(amount);
                });
                Units.nearbyBuildings(b.x, b.y, radius, build -> {
                    if(build.team != b.team && build.isValid()) build.damage(b, b.team, amount);
                });
            }
            return;
        }

        s.elapsed += Time.delta;
        float t = s.elapsed / s.duration;
        s.progress = travel(t);
        if(t >= arrival){
            b.set(s.ex, s.ey);
        }else{
            b.set(Mathf.lerp(s.sx, s.ex, s.progress), Mathf.lerp(s.sy, s.ey, s.progress));
        }
        b.vel.setZero();

        var field = FieldWall.firstField(b.team, b.lastX, b.lastY, b.x, b.y);
        if(field != null){
            field.collision(b);
            return;
        }
        // Distance thresholds prevent the slowdown or hover from adding extra hits.
        while(s.nextHit <= s.progress * s.totalDist && s.nextHit < s.totalDist - quietDistance){
            if(!mindustry.Vars.net.client()){
                float u = s.nextHit / s.totalDist;
                Damage.damage(b.team, Mathf.lerp(s.sx, s.ex, u), Mathf.lerp(s.sy, s.ey, u),
                    coronaRadius, coronaDamage, true, true, true, false, b);
            }
            s.nextHit += coronaSpacing;
        }
        if(t >= 1f) explode(b, s);
    }

    private static float duration(float distance){
        // Integrating v = v0 * (1 - u²) gives an average travel speed of 2/3 v0.
        return Math.max(100f, 1.5f * distance / (flightSpeed * arrival));
    }

    private static float travel(float t){
        float u = Mathf.clamp(t / arrival);
        return u * (1.5f - .5f * u * u);
    }

    protected void explode(Bullet b, StarState s){
        float ex = s.ex, ey = s.ey;
        if(!mindustry.Vars.headless){
            explosionEffect.at(ex, ey, 0f);
            Effect.shake(26f, 19f, ex, ey);
            Sounds.explosionCore.at(ex, ey, .76f, .9f);
            Sounds.explosionArtilleryShockBig.at(ex, ey, 1.1f, .72f);
        }
        if(!mindustry.Vars.net.client()){
            Damage.damage(b.team, ex, ey, explosionRadius, explosionDamage, true, true, true, false, b);
        }
        // Keep the stationary projectile as the damage source even with effects disabled.
        s.exploded = true;
        b.time = 0f;
        b.lifetime = SolarDraw.nebulaLifetime;
        b.keepAlive = true; // Start the cloud clock on the next update.
        b.hit(true);
    }

    @Override
    public void draw(Bullet b){
        if(!(b.data() instanceof StarState s) || s.exploded) return;
        // Stellar evolution uses flight time, independent of the decelerating trajectory.
        float t = s.elapsed / s.duration;
        float growth = Mathf.clamp(t / arrival);
        float hover = phase(t, arrival, .982f);
        float radius = growingRadius(growth) * (1f - .96f * hover);
        // Pull light into the core for a brief beat before the shock breaks out.
        float dim = phase(t, .965f, .995f);
        SolarDraw.star(b.x, b.y, radius, growth * (1f - hover), hover * hover * (1f - dim), 1f - dim);
        if(hover > 0f) SolarDraw.preNova(b.x, b.y, hover);

        // Reconstruct the emission position so each arc detaches from the moving star.
        float lifetime = Math.min(36f, s.duration * .24f);
        int latest = (int)(s.elapsed * 6f / lifetime);
        for(int i = latest; i >= 0 && i > latest - 6; i--){
            float start = i * lifetime / 6f;
            float at = travel(start / s.duration);
            if(at > .55f) continue;
            float age = Mathf.clamp((s.elapsed - start) / lifetime);
            SolarDraw.prominence(Mathf.lerp(s.sx, s.ex, at), Mathf.lerp(s.sy, s.ey, at),
                growingRadius(start / (s.duration * arrival)), age, i, b.id);
        }
    }

    private static float growingRadius(float growth){
        return SolarDraw.starRadius * (1f + .55f * growth);
    }

    private static float phase(float progress, float start, float end){
        float t = Mathf.clamp((progress - start) / (end - start));
        return t * t * (3f - 2f * t);
    }

    public static class StarState{
        public boolean exploded;
        public float sx, sy, ex, ey;
        public float totalDist, elapsed, duration, progress;
        public float nextHit = coronaSpacing;
    }
}
