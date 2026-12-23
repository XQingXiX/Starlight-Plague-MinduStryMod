package starlight;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.entities.Units;
import mindustry.gen.Bullet;
import mindustry.gen.Teamc;
import arc.math.Angles;
import arc.util.Time;

/** Ammunition types fired by the Starlight turret. */
public class StarlightBullets{
    public static final Color CYAN = Color.valueOf("8fe8ff");
    public static final Color CYAN_DEEP = Color.valueOf("2f8fb5");
    public static final Color CYAN_LIGHT = Color.valueOf("d4fcff");
    public static final Color GOLD = Color.valueOf("ffd479");
    public static final Color GOLD_DEEP = Color.valueOf("b97a2a");
    public static final Color GOLD_LIGHT = Color.valueOf("fff3c4");

    public static BasicBulletType starBolt, starShell, flareOrb, coreFragment;
    public static LaserBulletType geminiLaser, geminiFlareLaser;
    public static BasicBulletType geminiSeeker, geminiSlag;
    public static EternalStarBulletType eternalStar;

    public static void load(){
        // Cheap, fast homing shard made from stardust.
        starBolt = new BasicBulletType(7.5f, 30f){{
            sprite = "starlight-bullet-bolt";
            width = 9f;
            height = 17f;
            shrinkX = 0.55f;
            shrinkY = 0.35f;
            lifetime = 32f;
            ammoMultiplier = 3f;
            reloadMultiplier = 1.5f;
            status = StarlightStatus.mark;
            statusDuration = 120f;
            backColor = CYAN_DEEP;
            frontColor = CYAN_LIGHT;
            hitColor = CYAN;
            trailColor = CYAN;
            trailLength = 4;
            trailWidth = 1.6f;
            homingPower = 0.07f;
            homingRange = 70f;
            hitEffect = Fx.hitBulletColor;
            despawnEffect = Fx.hitBulletColor;
            shootEffect = Fx.shootSmallColor;
            smokeEffect = Fx.shootSmallSmoke;
            lightRadius = 18f;
            lightColor = CYAN;
            lightOpacity = 0.35f;
        }};

        // Heavy piercing shell made from star alloy. Chains lightning on impact.
        starShell = new BasicBulletType(6f, 70f){{
            sprite = "starlight-bullet-shell";
            width = 11f;
            height = 20f;
            shrinkX = 0.5f;
            shrinkY = 0.25f;
            lifetime = 38f;
            ammoMultiplier = 2f;
            reloadMultiplier = 1.125f;
            status = StarlightStatus.mark;
            statusDuration = 240f;
            pierceCap = 2;
            pierceDamageFactor = 0.25f;
            splashDamage = 16f;
            splashDamageRadius = 26f;
            lightning = 1;
            lightningDamage = 14f;
            lightningLength = 5;
            lightningColor = CYAN;
            knockback = 1.2f;
            backColor = GOLD_DEEP;
            frontColor = GOLD_LIGHT;
            hitColor = GOLD;
            trailColor = CYAN;
            trailLength = 6;
            trailWidth = 2.2f;
            hitEffect = Fx.hitBulletColor;
            despawnEffect = Fx.hitBulletColor;
            shootEffect = Fx.shootBigColor;
            smokeEffect = Fx.shootBigSmoke;
            lightRadius = 22f;
            lightColor = GOLD;
            lightOpacity = 0.35f;
        }};

        // Small fragments thrown out by the star core explosion.
        coreFragment = new BasicBulletType(6.5f, 12f){{
            sprite = "starlight-bullet-bolt";
            width = 7f;
            height = 13f;
            shrinkX = 0.6f;
            shrinkY = 0.4f;
            lifetime = 14f;
            ammoMultiplier = 1f;
            status = StarlightStatus.mark;
            statusDuration = 120f;
            backColor = CYAN_DEEP;
            frontColor = CYAN_LIGHT;
            hitColor = CYAN;
            trailColor = CYAN;
            trailLength = 2;
            trailWidth = 1.2f;
            hitEffect = Fx.hitBulletColor;
            despawnEffect = Fx.hitBulletColor;
            lightRadius = 10f;
            lightColor = CYAN;
        }};

        // Explosive orb made from stellar flare ore. Bursts into fragments and marks everything in range.
        flareOrb = new BasicBulletType(4.5f, 120f){{
            sprite = "starlight-bullet-core";
            width = 18f;
            height = 18f;
            shrinkX = 0f;
            shrinkY = 0f;
            spin = 3f;
            lifetime = 52f;
            ammoMultiplier = 1f;
            reloadMultiplier = 1f;
            status = StarlightStatus.mark;
            statusDuration = 360f;
            splashDamage = 85f;
            splashDamageRadius = 55f;
            splashDamagePierce = true;
            fragBullet = coreFragment;
            fragBullets = 8;
            fragSpread = 45f;
            fragRandomSpread = 20f;
            fragVelocityMin = 0.45f;
            fragVelocityMax = 0.8f;
            fragLifeMin = 0.6f;
            fragLifeMax = 0.9f;
            backColor = Color.white;
            frontColor = Color.white;
            hitColor = Color.valueOf("fff6dc");
            trailColor = CYAN;
            trailLength = 8;
            trailWidth = 3f;
            hitEffect = Fx.blastExplosion;
            despawnEffect = Fx.blastExplosion;
            shootEffect = Fx.shootBig;
            smokeEffect = Fx.shootBigSmoke;
            lightRadius = 35f;
            lightColor = Color.valueOf("ffe6b0");
            lightOpacity = 0.45f;
        }};

        // 6x6 Eternal turret projectile: nebula star with corona bursts and huge landing explosion.
        eternalStar = new EternalStarBulletType();

        geminiLaser = railBeam(1920f);
        geminiFlareLaser = railBeam(2760f);
        geminiSeeker = podRound(true);
        geminiSlag = podRound(false);
    }

    private static LaserBulletType railBeam(float power){
        return new LaserBulletType(power){{
            length = 80f * mindustry.Vars.tilesize;
            width = 13f;
            lifetime = 18f;
            sideLength = 0f;
            layer = mindustry.graphics.Layer.turret - .1f;
            laserEffect = Fx.none;
            ammoMultiplier = 1f;
            colors = new Color[]{GOLD.cpy().a(.4f), GOLD, Color.white};
            hitColor = GOLD_LIGHT;
        }};

    }

    private static BasicBulletType podRound(boolean guided){
        return new BasicBulletType(7.5f, guided ? 30f : 70f, "starlight-bullet-bolt"){
            {
                width = 6f;
                height = 12f;
                lifetime = 32f;
                ammoMultiplier = 1f;
                frontColor = guided ? CYAN_LIGHT : Color.valueOf("ffe3d6");
                backColor = guided ? CYAN_DEEP : Color.valueOf("bb88b2");
                hitColor = trailColor = lightColor = guided ? CYAN : backColor;
                trailLength = 6;
                trailWidth = 1.45f;
                homingPower = guided ? .1f : 0f;
                homingRange = guided ? 70f : 0f;
                hitEffect = despawnEffect = Fx.hitBulletColor;
                shootEffect = Fx.shootSmallColor;
            }

            @Override
            public void updateHoming(Bullet b){
                if(!guided) return;
                // Stay on the shared target even when another unit crosses the flight path.
                if(b.data instanceof Teamc lock && !Units.invalidateTarget(lock, b.team, b.x, b.y)){
                    b.vel.setAngle(Angles.moveToward(b.rotation(), b.angleTo(lock), 10f * Time.delta));
                }else{
                    super.updateHoming(b);
                }
            }
        };
    }
}
