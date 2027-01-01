package starlight;

import arc.graphics.Color;
import arc.util.Time;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;
import arc.math.geom.Rect;
import mindustry.content.Fx;
import mindustry.graphics.Pal;
import mindustry.content.UnitTypes;
import mindustry.gen.EntityMapping;
import mindustry.gen.TankUnit;
import mindustry.type.unit.TankUnitType;
import mindustry.entities.abilities.ForceFieldAbility;
import mindustry.entities.abilities.RepairFieldAbility;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.LaserBulletType;
import arc.graphics.g2d.Draw;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.entities.units.WeaponMount;
import mindustry.entities.pattern.ShootSpread;
import mindustry.gen.MechUnit;
import mindustry.gen.Sounds;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.meta.Env;

public final class AstralUnits{
    public static final UnitType[] line = new UnitType[15];
    private static final UnitType[] infected = new UnitType[15];

    public static boolean isPolluted(Unit unit){
        if(unit.hasEffect(StarlightStatus.pollution) || unit.getDuration(StarlightStatus.pollution)>0f) return true;
        for(UnitType type : infected) if(type==unit.type) return true;
        return false;
    }

    /** Zero-based model index for a factory variant or a temporarily infected chassis. */
    public static int pollutedModel(Unit unit){
        if(unit.dead || unit.health<=0f || !unit.isAdded())return -1;
        for(int i=0;i<line.length;i++){
            if(infected[i]==unit.type)return i;
            if(line[i]==unit.type)return unit.getDuration(StarlightStatus.pollution)>0f?i:-1;
        }
        return -1;
    }

    // setType reuses equally sized mount and ability arrays. The two variants
    // have identical layouts but different weapons, ranges and ability values.
    private static void restoreEquipment(Unit unit){
        unit.abilities=new Ability[0];
        unit.setType(unit.type);
        unit.setupWeapons(unit.type);
    }

    private static void syncEquipment(Unit unit){
        if(mindustry.Vars.net.client() && unit.mounts.length>0 && unit.mounts[0].weapon!=unit.type.weapons.first()){
            restoreEquipment(unit);
        }
    }

    public static void reclaim(Unit unit,int model,mindustry.game.Team owner){
        if(mindustry.Vars.net.client() || unit.team==owner || model<0 || pollutedModel(unit)!=model)return;
        float fraction=unit.healthf();
        boolean weakened=unit.type==infected[model];
        unit.unapply(StarlightStatus.pollution);
        unit.unapply(StarlightStatus.erosion);
        unit.team.data().updateCount(unit.type,-1);
        unit.team(owner);
        unit.type=line[model];
        owner.data().updateCount(unit.type,1);
        restoreEquipment(unit);
        unit.health=unit.maxHealth*fraction;
        if(weakened)unit.shield*=2f;
        unit.isShooting=false;
        unit.resetController();
    }

    static UnitType infectedType(UnitType normal){
        for(int i=0;i<line.length;i++) if(line[i]==normal) return infected[i];
        return null;
    }

    private static final Color cold = Color.valueOf("51e5ec"), hot = Color.valueOf("ff8b50");
    // Permanent model IDs shared by factory plans and enemy waves.
    public static final int[][] tiers = {{1,2},{3,4},{5,6,7,8},{9,10,11,12},{13,14,15}};
    private enum Mode {bolt, seeker, burst, fan, shotgun, pierce, blast, arc, laser}

    public static void load(){
        // Saves from the previous build used a TankUnit subclass with no extra data.
        EntityMapping.register("starlight-assault-tank", TankUnit::create);
        models(false);
        models(true);
    }

    private static void models(boolean blight){
        // Stable model ID, durability, armor, speed, engagement range in tiles, damage, reload, firing pattern.
        unit(blight, 1,  290, 1, 1.15f, 21, 40, 20, Mode.bolt);
        unit(blight, 2,  140, 1, 3.65f, 16, 23, 18, Mode.seeker);
        unit(blight, 3,  845, 3, 1.05f, 18, 31.2f, 29, Mode.burst);
        unit(blight, 4,  500, 3, 3.15f, 16, 25, 24, Mode.fan);
        unit(blight, 5,  1100, 6, .94f, 24, 105, 32, Mode.pierce);
        unit(blight, 6,  1000, 5, 2.80f, 22, 95, 26, Mode.blast);
        unit(blight, 7,  2000, 9, .84f, 25, 125, 21, Mode.arc);
        unit(blight, 8,  1350, 7, 20f/3f, 28, 88, 34, Mode.burst);
        unit(blight, 9,  8800, 12, .75f, 17, 425, 45, Mode.shotgun);
        unit(blight, 10, 2750, 10, 17.2f/3f, 40, 185, 14, Mode.seeker);
        unit(blight, 11, 10000, 16, .72f, 42, 195, 31, Mode.fan);
        unit(blight, 12, 9000, 13, 1.95f, 30, 500, 78, Mode.laser);
        unit(blight, 13, 50000, 30, .64f, 36, 400, 22.5f, Mode.pierce);
        unit(blight, 14, 28000, 17, 1.65f, 38, 1800, 90, Mode.laser);
        unit(blight, 15, 32500, 25, .58f, 72, 1950, 43, Mode.blast);
    }

    // Track edge and muzzle distances use the 64-unit design grid in gen_astral.py.
    private static int bowExtension(int model){
        return model >= 11 ? 20 : 16;
    }

    private static int barrel(int model){
        return switch(model){
            case 1 -> 23;
            case 3 -> 27;
            case 7 -> 31;
            case 11 -> 29;
            case 15 -> 36;
            default -> 0;
        };
    }

    private static void unit(boolean blight, int model, int hp, int armor, float speed, int tiles, float damage, float reload, Mode mode){
        UnitType chassis = switch(model){
            case 1 -> UnitTypes.stell;
            case 3 -> UnitTypes.locus;
            case 7 -> UnitTypes.precept;
            case 11 -> UnitTypes.vanquish;
            case 15 -> UnitTypes.conquer;
            default -> null;
        };
        boolean tank = chassis != null;
        // Vanilla UnitFactory uses unlockedNow(), which also accepts the guest's solo progress.
        String name = "astral-" + model + (blight ? "-blighted" : "");
        var skin = new BlightedSkin(model);
        UnitType u = tank ? new TankUnitType(name){
            @Override public boolean unlockedNow(){ return unlockedNowHost(); }
            @Override public void init(){
                if(blight) inheritRange(this,line[model-1]);
                super.init();
            }
            @Override public void load(){
                super.load();
                if(blight){
                    var base = line[model-1];
                    cellRegion = base.cellRegion;
                    treadRegion = base.treadRegion;
                    treadRegions = base.treadRegions;
                }
                skin.load(line[model-1].name);
            }
            @Override public void update(Unit u){
                super.update(u);
                if(!blight) syncEquipment(u);
            }
            @Override public void drawBody(Unit u){
                if(BlightedSkin.active(u)) skin.drawBody(u);
                else super.drawBody(u);
            }
            @Override public void drawWeapons(Unit u){
                super.drawWeapons(u);
                if(BlightedSkin.active(u)) skin.drawGrowth(u);
            }
        } : new UnitType(name){
            @Override public void drawMech(mindustry.gen.Mechc mech){
                Unit u=(Unit)mech;
                if(BlightedSkin.active(u)) skin.drawLegs(u,()->super.drawMech(mech));
                else super.drawMech(mech);
            }
            @Override public boolean unlockedNow(){ return unlockedNowHost(); }
            @Override public void init(){
                if(blight) inheritRange(this,line[model-1]);
                super.init();
            }
            @Override public void load(){
                super.load();
                if(blight){
                    var base = line[model-1];
                    cellRegion = base.cellRegion;
                    treadRegion = base.treadRegion;
                    treadRegions = base.treadRegions;
                }
                skin.load(line[model-1].name);
            }
            @Override public void drawEngines(Unit u){
                super.drawEngines(u);
                if(model==12 || model==14) PolarNight.exhaust(u);
            }
            @Override public void update(Unit u){
                super.update(u);
                if(!blight) syncEquipment(u);
            }
            @Override public void drawBody(Unit u){
                if(BlightedSkin.active(u)) skin.drawBody(u);
                else super.drawBody(u);
            }
            @Override public void drawWeapons(Unit u){
                super.drawWeapons(u);
                if(BlightedSkin.active(u)) skin.drawGrowth(u);
            }
        };
        if(blight){
            infected[model-1] = u;
            // Continuous factory reinforcements must not hold the wave or victory counter open.
            u.isEnemy = false;
            u.hidden = true;
        }else line[model-1] = u;
        u.flying = model % 2 == 0;
        u.constructor = tank ? chassis.constructor : u.flying ? UnitEntity::create : MechUnit::create;
        u.envDisabled = Env.underwater;
        u.health = hp;
        u.armor = armor;
        // Match target acquisition to the full main gun range.
        if(model == 10 || model == 13) u.range = u.maxRange = tiles * 8f;
        if(tank){
            u.speed = chassis.speed;
            u.accel = chassis.accel;
            u.drag = chassis.drag;
            u.rotateSpeed = chassis.rotateSpeed;
            u.floorMultiplier = chassis.floorMultiplier;
        }else{
            u.speed = speed;
            u.accel = u.flying ? .075f : .18f;
            u.drag = u.flying ? .045f : .3f;
            u.rotateSpeed = (u.flying ? 7f : 5.8f) - model * .24f;
            u.baseRotateSpeed = u.rotateSpeed;
        }
        u.outlines = false;
        u.hitSize = 7f + model * 2.65f;
        u.itemCapacity = 10 + model * 5;
        float span = 9f + 3f * model;
        u.engineColor = u.trailColor = cold;
        if(u.flying){
            u.engineOffset = span * (model == 8 || model == 10 ? 35f / 64f : .35f);
            u.engineSize = span * .085f;
            u.trailLength = 5 + model;
        }else if(barrel(model)>0){
            u.drawCell = false; // RailWeapon draws the team star on the rotating deck.
            float scale = span / 16f;
            int edge = switch(model){case 1 -> 23; case 3 -> 24; case 7 -> 25; case 11 -> 27; default -> 28;};
            int left = Math.round(13 * scale), width = Math.round(edge * scale) - left;
            int rear = Math.round(29 * scale), gap = Math.round(5 * scale);
            int front = Math.round((29 + bowExtension(model)) * scale);
            u.treadFrames = Math.round(4 * scale);
            u.treadRects = new Rect[]{new Rect(left,-front,width,front-gap), new Rect(left,gap,width,rear-gap)};
            u.crushDamage = 0f;
            u.crushFragile = false;
            u.mechSideSway = u.mechFrontSway = 0f;
        }else{
            u.mechStride = span * .25f;
            u.mechSideSway = u.hitSize * .035f;
            u.mechFrontSway = u.hitSize * .025f;
            u.mechStepParticles = model >= 7;
        }
        if(model==14) PolarNight.dusk(u, damage, reload, tiles);
        else if(mode==Mode.laser) PolarNight.configure(u, damage, reload, tiles);
        else u.weapons.add(gun(model, span, tiles, damage, reload, mode, false));
        if(model >= 7 && mode!=Mode.laser){
            // Shoulder guns retain their own range when the main gun is rebalanced.
            int escortTiles = switch(model){
                case 7 -> 25;
                case 10 -> 30;
                case 11 -> 27;
                case 15 -> 46;
                default -> tiles;
            };
            float escortDamage = switch(model){
                case 8 -> 27f * .8f; // Original secondary damage was rounded down before scaling.
                case 13 -> 200f;
                default -> (int)damage/4;
            };
            u.weapons.add(gun(model, span, escortTiles, escortDamage, 14f, model >= 11 ? Mode.seeker : Mode.bolt, true));
        }
        if(model == 8 || model == 10) AssaultAI.apply(u);
        if(model == 8) u.abilities.add(new AssaultLightning(blight ? 18f : 36f, blight ? 3f : 6f, blight ? 24f : 12f));
        if(model == 10) u.abilities.add(new AssaultLightning(blight ? 40f : 80f, blight ? 4f : 8f, blight ? 20f : 10f));
        if(model == 6 || model == 12 || model == 14){
            u.abilities.add(new RepairFieldAbility(model * model * 2f, 180f, 40f + model * 6f));
        }
        if(model == 9 || model == 11 || model >= 13){
            // Dusk keeps its original field capacity independently of the hull rebalance.
            float shield = model == 13 ? 6000f : model == 14 ? 5005f : hp * .13f;
            u.abilities.add(new ForceFieldAbility(span * 1.18f, model * .24f, shield, 480f));
        }
        if(model == 13) u.abilities.add(new RiftspineRepair());
        if(blight) weaken(u);
    }

    // Separate gameplay definitions keep targeting, AI standoff distance and actual projectile
    // travel in agreement without modifying the normal units' shared weapons.
    private static void inheritRange(UnitType u, UnitType normal){
        // UnitType otherwise deducts a fixed muzzle margin a second time.
        u.range = normal.range*.5f;
        u.maxRange = normal.maxRange*.5f;
        u.fogRadius = normal.fogRadius*.5f;
    }

    private static void weaken(UnitType u){
        u.health *= .5f;
        u.armor *= .5f;
        u.speed *= .5f;
        u.accel *= .5f;
        u.rotateSpeed *= .5f;
        u.baseRotateSpeed *= .5f;
        u.itemCapacity /= 2;
        for(var w : u.weapons){
            w.reload *= 2f;
            w.rotateSpeed *= .5f;
            var b = w.bullet;
            b.damage *= .5f;
            if(b.lightningDamage>0) b.lightningDamage *= .5f;
            if(b.splashDamage>0) b.splashDamage *= .5f;
            if(b.splashDamageRadius>0) b.splashDamageRadius *= .5f;
            b.homingRange *= .5f;
            b.statusDuration *= .5f;
            if(b instanceof LaserBulletType laser) laser.length *= .5f;
            else b.speed *= .5f;
        }
        for(var a : u.abilities){
            if(a instanceof ForceFieldAbility field){
                field.max *= .5f;
                field.regen *= .5f;
                field.radius *= .5f;
            }else if(a instanceof RepairFieldAbility repair){
                repair.amount *= .5f;
                repair.range *= .5f;
            }
        }
    }

    private static final class RiftspineRepair extends Ability{
        private static final float disengage = 5f * 60f;
        private float lastHealth, lastShield;
        private int lastShots;
        private static final float interval = 3f * 60f;

        @Override public String getBundle(){
            return "ability.starlight-riftspine-repair";
        }

        @Override public void update(Unit unit){
            if(unit.dead || unit.health <= 0f) return;
            int shots = 0;
            boolean fighting = unit.health < lastHealth || unit.shield < lastShield || unit.hitTime > 0f;
            for(var mount : unit.mounts){
                shots += mount.totalShots;
                fighting |= mount.charging;
            }
            // Count actual fire, including the shoulder lasers, rather than just aiming.
            fighting |= shots != lastShots;
            lastShots = shots;
            lastShield = unit.shield;
            if(fighting || !unit.damaged()){
                data = 0f;
            }else{
                data += Time.delta;
                if(data >= disengage + interval){
                    data -= interval;
                    unit.heal(unit.maxHealth * .05f);
                    Fx.heal.at(unit.x, unit.y, unit.hitSize, Pal.heal);
                }
            }
            lastHealth = unit.health;
        }
    }

    // Weapon.draw runs inside the mech's walking sway transform. Recompute the
    // emitter here because the shoulder also turns independently of the body.
    private static final class ShoulderLaser extends BlightedSkin.Gun{
        ShoulderLaser(){
            super("starlight-astral-13-pd");
        }

        @Override public void draw(Unit unit, WeaponMount mount){
            super.draw(unit, mount);
            if(!mount.charging || !mindustry.Vars.renderer.enableEffects) return;

            float body = unit.rotation - 90f, aim = body + mount.rotation;
            float reach = shootY - recoil * Mathf.pow(mount.recoil, recoilPow);
            float mx = unit.x + Angles.trnsx(body, x, y) + Angles.trnsx(aim, shootX, reach);
            float my = unit.y + Angles.trnsy(body, x, y) + Angles.trnsy(aim, shootX, reach);
            int seed = unit.id * 31 + mount.totalShots * 2 + (x < 0 ? 1 : 0);
            var fx = Fx.lancerLaserCharge;
            float z = Draw.z();
            fx.render(seed, bullet.hitColor, mount.charge * fx.lifetime, fx.lifetime,
                aim + 90f, mx, my, null);
            Draw.z(z);
        }
    }

    private static Weapon gun(int model, float span, int tiles, float damage, float reload, Mode mode, boolean escort){
        boolean strike = model == 8 || model == 10;
        boolean shoulder = escort && (model == 11 || model == 15);
        Color color = shoulder ? Pal.lightOrange : escort || mode == Mode.seeker || mode == Mode.arc ? cold : hot;
        boolean rails = !escort && barrel(model)>0;
        Weapon w = rails ? new RailWeapon(model, span) :
            shoulder ? new BlightedSkin.Gun("starlight-astral-" + model + "-shoulder") :
            escort && (strike || model == 7) ? new BlightedSkin.Gun("starlight-astral-" + model + "-pd") :
            escort && model == 9 ? new BlightedSkin.Gun("starlight-astral-mech-pd") :
            escort && model == 13 ? new ShoulderLaser() :
            new BlightedSkin.Gun(escort ? "starlight-astral-pd" : "starlight-astral-gun-" + model);
        boolean fixedArm = !escort && (model == 5 || model == 9 || model == 13);
        if(model == 5 || model == 9 || model == 13) w.parentizeEffects = true;
        w.rotate = !fixedArm;
        w.rotateSpeed = escort ? 9f : model == 15 ? 3f : 6f;
        if(rails){
            w.shootY = span * (barrel(model) + bowExtension(model) - 10) / 64f;
        }else{
            w.mirror = w.alternate = true;
            w.x = span * (escort ? .30f : .215f);
            w.y = span * (escort ? -.14f : .075f);
            w.shootY = shoulder ? span * 15f/64f : escort ? 2.5f : span * .22f;
        }
        if(strike){
            // Match the underwing hardpoints in gen_astral.assault, including heat and recoil.
            w.layerOffset = -.01f;
            w.x = span * ((escort ? 19f : 11f) + (model == 10 ? 1f : 0f)) / 64f;
            w.y = span * (escort ? -13f : 7f) / 64f;
            if(!escort) w.shootY = span * 14f / 64f;
        }
        if(fixedArm){
            // Muzzle at the front edge of the armour, on the 64-unit sprite grid.
            w.x = span * (model == 5 ? 23 : model == 9 ? 25 : 26) / 64f;
            w.y = 0f;
            w.shootY = span * (model == 5 ? 19 : model == 9 ? 22 : 25) / 64f;
        }
        // Keep wind-up and intra-burst timing independent of the firing cycle.
        w.reload = rails ? reload * 2f : reload;
        if(escort && barrel(model)>0) w.useAttackRange = false;
        w.recoil = escort ? .55f : span * (fixedArm ? .025f : .045f);
        w.shootSound = escort || model < 6 ? Sounds.shootDuo : Sounds.shootSalvo;
        w.heatColor = color;
        if(escort && model == 13){
            // Each mirrored mount charges within its half of the alternating cycle.
            w.predictTarget = false;
            w.shoot.firstShotDelay = .9f * 60f;
            // Mindustry doubles reload for mirrored weapons, staggering the two beams.
            w.reload = w.shoot.firstShotDelay;
            w.shootSound = Sounds.shootLancer;
            w.shootSoundVolume = .55f;
            w.heatColor = Pal.lancerLaser;
            LaserBulletType beam = new LaserBulletType(damage);
            beam.length = tiles * 8f;
            beam.width = 7f;
            beam.sideLength = 10f;
            beam.lifetime = 12f;
            beam.hitColor = Pal.lancerLaser;
            beam.hitEffect = Fx.hitLancer;
            beam.shootEffect = Fx.lancerLaserShoot;
            beam.chargeEffect = Fx.none; // Drawn by ShoulderLaser at the live muzzle.
            beam.status = StarlightStatus.mark;
            beam.statusDuration = 90f + model * 6f;
            w.bullet = beam;
            return w;
        }
        if(mode == Mode.burst){
            w.shoot.shots = 3;
            w.shoot.shotDelay = 3;
        }else if(mode == Mode.shotgun){
            w.shoot = new ShootSpread(4, 7f);
        }else if(mode == Mode.fan){
            w.shoot = new ShootSpread(model >= 11 ? 5 : 3, 7f);
        }
        if(rails) w.shoot.firstShotDelay = Math.round(w.reload * .60f);
        float speed = (5.5f + model * .35f) * (rails ? 2f : 1f);
        BasicBulletType b = shoulder ? new BasicBulletType(speed, damage) :
            new BasicBulletType(speed, damage, "starlight-bullet-bolt");
        b.width = escort ? 5f : 5f + model * .65f;
        b.height = b.width * 1.65f;
        b.lifetime = tiles * 8f / b.speed;
        b.frontColor = Color.white;
        b.backColor = b.hitColor = b.trailColor = b.lightColor = color;
        b.trailWidth = b.width * .17f;
        b.trailLength = escort ? 3 : 4 + model/2;
        b.status = StarlightStatus.mark;
        b.statusDuration = 90f + model * 6f;
        b.shootEffect = model < 8 || escort ? Fx.shootSmallColor : Fx.shootBigColor;
        b.hitEffect = b.despawnEffect = Fx.hitBulletColor;
        if(shoulder){
            // Spectre pyratite appearance only. Retain the tank's seeker behavior.
            b.width = 16f;
            b.height = 21f;
            b.frontColor = Pal.lightishOrange;
            b.backColor = Pal.lightOrange;
            b.shootEffect = Fx.shootBig;
            b.trailLength = 0;
        }
        switch(mode){
            case shotgun -> {
                // Divide the original direct damage among simultaneous pellets.
                b.damage = (float)damage / w.shoot.shots;
                b.width = 5f;
                b.height = 8f;
                b.trailLength = 3;
                b.trailWidth = .85f;
            }
            case seeker -> { b.homingPower = .09f; b.homingRange = 88f; }
            case pierce -> { b.pierce = b.pierceBuilding = true; b.pierceCap = model >= 13 ? 5 : 3; }
            case blast -> {
                b.splashDamage = damage * .55f;
                b.splashDamageRadius = 16f + model * 2f;
                b.hitEffect = Fx.blastExplosion;
            }
            case arc -> {
                b.lightning = 2; b.lightningLength = 5 + model/2;
                b.lightningDamage = damage * .25f; b.lightningColor = cold;
            }
            default -> {}
        }
        if(rails) RailEffects.configure(w, b, model);
        w.bullet = b;
        return w;
    }
}
