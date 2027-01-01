package starlight;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Rect;
import arc.util.Time;
import mindustry.content.Fx;
import mindustry.content.UnitTypes;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.entities.pattern.ShootBarrel;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.MechUnit;
import mindustry.gen.Sounds;
import mindustry.gen.TankUnit;
import mindustry.gen.Unit;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.type.unit.TankUnitType;
import mindustry.world.meta.Env;

/** Sandbox roster. Keep the factory, infection and campaign model indices unchanged. */
final class T6Units{
    private static final Color cyan=Color.valueOf("5ceaff"), blue=Color.valueOf("649aff"),
        gold=Color.valueOf("ffda80"), hot=Color.valueOf("ff8846");

    static void load(){
        mech();
        aircraft();
        tank();
    }

    private static void stats(UnitType type, int hp, int armor, float speed, float size, int tiles){
        type.health=hp;
        type.armor=armor;
        type.speed=speed;
        type.hitSize=size;
        type.range=type.maxRange=tiles*8f;
        type.envDisabled=Env.underwater;
        type.outlines=false;
        type.alwaysUnlocked=true;
        type.itemCapacity=100;
        type.rotateSpeed=type.flying?1.8f:1.1f;
        type.baseRotateSpeed=type.rotateSpeed;
        type.accel=type.flying?.055f:.12f;
        type.drag=type.flying?.05f:.28f;
    }

    private static void mech(){
        var u=new UnitType("astral-16"){
            @Override public void load(){
                super.load();
                // The stock walk cycle mirrors the right leg about the body origin.
                legRegion=Core.atlas.find(name+"-leg-r");
            }
        };
        u.constructor=MechUnit::create;
        stats(u,340000,45,.49f,55,44);
        u.mechStride=10f;
        u.mechStepParticles=true;
        u.mechFrontSway=u.mechSideSway=0f;
        for(int sign:Mathf.signs){
            var gun=new Mount(u,"rail",sign,54,0,46,6,72,cyan);
            gun.useAttackRange=true;
            gun.shoot.firstShotDelay=sign>0?8:44;
            gun.chargeSound=Sounds.none;
            gun.shootSound=Sounds.shootLancer;
            gun.shake=2f;
            var arc=laser(3200,44,14,cyan);
            arc.lightningSpacing=48;
            arc.lightningLength=5;
            arc.lightningDamage=90;
            arc.lightningColor=cyan;
            gun.bullet=arc;
        }
        for(int sign:Mathf.signs){
            var gun=new Mount(u,"pod",sign,30,11,17,2.8f,36,hot);
            gun.rotate=true;
            gun.shoot.shots=3;
            gun.shoot.shotDelay=4;
            gun.bullet=bolt(300,33,13,hot,7);
        }
    }

    private static void aircraft(){
        var u=new UnitType("astral-17");
        u.flying=true;
        u.constructor=UnitEntity::create;
        stats(u,120000,28,1.38f,62,48);
        u.engineColor=u.trailColor=cyan;
        u.engineSize=4.25f;
        u.engineOffset=43.5f;
        u.trailLength=23;
        var main=new Mount(u,"spear",0,0,-32,62,7,96,gold);
        main.useAttackRange=true;
        main.shoot.firstShotDelay=26;
        main.chargeSound=Sounds.chargeLancer;
        main.shootSound=Sounds.shootLancer;
        main.shake=3f;
        main.bullet=laser(6400,48,22,gold);
        for(int sign:Mathf.signs){
            u.engines.add(new UnitType.UnitEngine(sign*17.5f,-37,3.25f,-90));
            var gun=new Mount(u,"lance",sign,33,-32,44,5,24,blue);
            gun.shootSound=Sounds.shootLaser;
            var pulse=bolt(680,40,17,blue,10);
            pulse.pierce=pulse.pierceBuilding=true;
            pulse.pierceCap=3;
            gun.bullet=pulse;
        }
        for(int sign:Mathf.signs){
            var gun=new Mount(u,"pod",sign,56,-15,20,3,12,gold);
            gun.rotate=true;
            var shot=bolt(240,32,12,gold,6);
            shot.homingPower=.08f;
            shot.homingRange=96;
            gun.bullet=shot;
        }
    }

    private static void tank(){
        var u=new SiegeTank();
        u.constructor=TankUnit::create;
        stats(u,210000,40,.51f,60,80);
        u.accel=UnitTypes.conquer.accel;
        u.drag=UnitTypes.conquer.drag;
        u.floorMultiplier=UnitTypes.conquer.floorMultiplier;
        u.crushDamage=0;
        u.crushFragile=false;
        u.treadFrames=12;
        u.treadRects=new Rect[]{new Rect(72,-150,44,120),new Rect(72,18,44,144)};
        u.drawCell=false;
        for(int sign:Mathf.signs){
            // Both rails traverse about the same ring, with separate muzzle offsets.
            var gun=new Mount(u,"rail",sign,0,0,94,11,100,hot);
            gun.rotate=gun.useAttackRange=true;
            gun.rotateSpeed=2.7f;
            gun.shootX=6*sign;
            gun.shoot.firstShotDelay=sign>0?8:58;
            gun.shake=4;
            gun.shootSound=Sounds.shootForeshadow;
            var shell=bolt(5600,80,24,hot,18);
            shell.hitSize=14;
            shell.splashDamage=2100;
            shell.splashDamageRadius=56;
            shell.hitEffect=Fx.blastExplosion;
            shell.shootEffect=Fx.shootBigColor;
            gun.bullet=shell;
        }
        for(int sign:Mathf.signs){
            var gun=new Mount(u,"rack",sign,42,-59,0,0,120,hot);
            gun.shootSound=Sounds.shootMissile;
            gun.shootCone=360;
            var cells=new ShootBarrel();
            cells.barrels=new float[]{-2.5f*sign,2,0, 2.5f*sign,2,0, -2.5f*sign,-2,0, 2.5f*sign,-2,0};
            cells.shots=4;
            cells.shotDelay=6;
            cells.firstShotDelay=sign>0?0:3;
            gun.shoot=cells;
            var rocket=bolt(400,60,9,hot,8);
            rocket.homingPower=.16f;
            rocket.homingRange=144;
            rocket.trailLength=14;
            rocket.frontColor=gold;
            rocket.hitEffect=Fx.blastExplosion;
            gun.bullet=rocket;
        }
        for(int sign:Mathf.signs){
            var gun=new Mount(u,"pod",sign,46,39,26,4,24,blue);
            gun.rotate=true;
            gun.shootSound=Sounds.shootLaser;
            gun.bullet=bolt(480,48,16,blue,9);
        }
    }

    private static LaserBulletType laser(float damage,int tiles,float width,Color tint){
        var beam=new LaserBulletType(damage);
        beam.length=tiles*8f;
        beam.width=beam.sideLength=width;
        beam.lifetime=15;
        beam.colors=new Color[]{Color.valueOf("427eff85"),tint,tint.cpy().lerp(Color.white,.5f),Color.white};
        beam.hitColor=tint;
        beam.hitEffect=Fx.hitLancer;
        beam.shootEffect=Fx.lancerLaserShoot;
        beam.chargeEffect=Fx.none;
        return beam;
    }

    private static BasicBulletType bolt(float damage,int tiles,float speed,Color color,float width){
        var b=new BasicBulletType(speed,damage,"starlight-bullet-bolt");
        b.width=width;
        b.height=width*1.8f;
        b.lifetime=tiles*8f/speed;
        b.keepVelocity=false;
        b.frontColor=Color.white;
        b.backColor=b.hitColor=b.trailColor=b.lightColor=color;
        b.trailWidth=width*.22f;
        b.trailLength=8;
        b.hitEffect=b.despawnEffect=Fx.hitBulletColor;
        b.shootEffect=Fx.shootSmallColor;
        return b;
    }

    /** Source art is full-canvas. One drawing unit is 2 texture pixels or 0.5 world units. */
    private static final class Mount extends Weapon{
        final boolean rack;
        Mount(UnitType owner,String part,int side,float px,float py,float muzzle,float kick,float interval,Color tint){
            super(owner.name+"-"+part+(side==0?"":side>0?"-r":"-l"));
            owner.weapons.add(this);
            rack=part.equals("rack");
            mirror=alternate=rotate=useAttackRange=false;
            x=side*px*.5f;
            y=-py*.5f;
            shootY=muzzle*.5f;
            shootCone=7;
            rotateSpeed=8;
            reload=interval;
            recoil=kick*.5f;
            recoilTime=Math.min(30,interval*.42f);
            cooldownTime=recoilTime;
            heatColor=tint;
            shootSound=Sounds.shootDuo;
            shootSoundVolume=kick>=6?.9f:.4f;
            layerOffset=part.equals("pod")?.03f:rack?0:.01f;
        }

        @Override public void init(){
            predictTarget=!(bullet instanceof LaserBulletType);
            bullet.status=StarlightStatus.mark;
            bullet.statusDuration=180;
            super.init();
        }

        @Override public void update(Unit unit,WeaponMount mount){
            if(mount.charging)mount.reload=Math.max(mount.reload,unit.reloadMultiplier*Time.delta+.01f);
            super.update(unit,mount);
        }

        @Override protected float bulletRotation(Unit u,WeaponMount m,float bx,float by){
            // Fixed wells and the two offset barrels converge on the common aim point.
            if(rack || (rotate && shootX!=0))return Angles.angle(bx,by,m.aimX,m.aimY);
            return super.bulletRotation(u,m,bx,by);
        }

        @Override public void draw(Unit u,WeaponMount m){
            float z=Draw.z(), hull=u.rotation-90f, a=hull+(rotate?m.rotation:0);
            float back=recoil*Mathf.pow(m.recoil,recoilPow);
            float dx=u.x+Angles.trnsx(hull,x,y)-Angles.trnsx(a,x,y+back);
            float dy=u.y+Angles.trnsy(hull,x,y)-Angles.trnsy(a,x,y+back);
            Draw.z(z+layerOffset);
            Draw.rect(region,dx,dy,a);
            float heat=Math.max(m.heat,m.charging?m.charge*.8f:0);
            if(heat>0){
                Draw.blend(Blending.additive);
                Draw.color(heatColor,heat);
                Draw.rect(heatRegion,dx,dy,a);
                Draw.blend();
                Draw.color();
            }
            Draw.z(z);
        }
    }

    private static final class SiegeTank extends TankUnitType{
        TextureRegion deck,star,chevrons;

        SiegeTank(){super("astral-18");}

        @Override public void load(){
            super.load();
            deck=Core.atlas.find(name+"-turret");
            // Leave the rear track markings on the hull as the star traverses with the deck.
            star=new TextureRegion(cellRegion,0,0,256,288);
            chevrons=new TextureRegion(cellRegion,0,288,256,96);
        }

        @Override public void drawWeapons(Unit u){
            super.drawWeapons(u);
            float z=Draw.z(), a=u.rotation+u.mounts[0].rotation;
            Draw.z(z+.02f);
            applyColor(u);
            Draw.rect(deck,u.x,u.y,a-90);
            Draw.color(cellColor(u));
            Draw.rect(star,u.x+Angles.trnsx(a,12),u.y+Angles.trnsy(a,12),a-90);
            Draw.rect(chevrons,u.x-Angles.trnsx(u.rotation,36),u.y-Angles.trnsy(u.rotation,36),u.rotation-90);
            Draw.reset();
            Draw.z(z);
        }
    }
}
