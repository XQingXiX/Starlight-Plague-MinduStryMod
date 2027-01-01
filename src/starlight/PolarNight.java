package starlight;

import arc.graphics.Color;
import arc.graphics.Blending;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.Draw;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Damage;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Bullet;
import mindustry.gen.Sounds;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.type.UnitType;

final class PolarNight{
    private static final float grid=45f/64f, spacing=7f*grid;
    private static final Color blue=Color.valueOf("489aff"), gold=Color.valueOf("ffcf56");

    static void configure(UnitType type, float damage, float reload, int tiles){
        type.range=tiles*8f;
        type.maxRange=type.range;
        type.engineOffset=28f*grid;
        type.engineSize=3.1f;
        for(int side:new int[]{-1,1}){
            type.engines.add(new UnitType.UnitEngine(side*16f*grid,-17f*grid,2.1f,-90f));
        }
        var gun=new BlightedSkin.Gun("starlight-astral-gun-12"){
            @Override protected float bulletRotation(Unit u, WeaponMount mount, float x, float y){
                return u.rotation;
            }
        };
        gun.mirror=false;
        gun.rotate=false;
        gun.shootCone=5f;
        gun.x=0;
        gun.y=16*grid;
        gun.shootY=14*grid;
        gun.reload=reload;
        gun.recoil=2.4f;
        gun.recoilTime=22f;
        gun.heatColor=gold;
        gun.shootSound=Sounds.shootLancer;
        gun.predictTarget=false;
        var beam=new LaserBulletType(damage){
            @Override public void init(Bullet b){
                // Use the game's first hit distance, not a cap on the number of targets.
                float first=Damage.findPierceLength(b,1,laserAbsorb,length);
                float reach=Math.min(length,first+2f*Vars.tilesize);
                float actual=Damage.collideLaser(b,reach,largeHit,laserAbsorb,pierceCap);
                laserEffect.at(b.x,b.y,b.rotation(),actual*.75f);
            }
        };
        beam.length=tiles*8f;
        beam.width=12;
        beam.sideLength=12;
        beam.lifetime=15;
        beam.colors=new Color[]{Color.valueOf("3278ff85"),blue,gold,Color.valueOf("fff3b4")};
        beam.hitColor=gold;
        beam.hitEffect=Fx.hitLancer;
        beam.shootEffect=Fx.lancerLaserShoot;
        beam.status=StarlightStatus.mark;
        beam.statusDuration=162f;
        gun.bullet=beam;
        type.weapons.add(gun);
        for(int lane=-1;lane<=1;lane++)type.weapons.add(new WingGun(lane));
    }

    private static final float duskGrid=51f/64f;

    static void dusk(UnitType type, float damage, float reload, int tiles){
        type.range=type.maxRange=tiles*8f;
        type.engineOffset=37f*duskGrid;
        type.engineSize=3.7f;
        float wingRange=(tiles-9)*8f;
        type.weapons.add(new DuskGun(0,20,19,damage,reload,type.range));
        for(int side:new int[]{-1,1}){
            type.engines.add(new UnitType.UnitEngine(side*14*duskGrid,-28*duskGrid,2.5f,-90f));
            type.weapons.add(new DuskGun(side*12,17,13.3f,720,60,wingRange));
            type.weapons.add(new DuskGun(side*20,16,8.55f,190,30,wingRange));
        }
    }

    private static final class DuskGun extends BlightedSkin.Gun{
        DuskGun(int lane,int forward,float muzzle,float damage,float interval,float range){
            super("starlight-"+(lane==0?"astral-gun-14":Math.abs(lane)==12?"astral-14-blue":"astral-14-gold"));
            boolean heavy=lane==0, outer=Math.abs(lane)==20;
            mirror=alternate=false;
            rotate=outer;
            useAttackRange=heavy;
            if(outer){
                layerOffset=-.01f;
                rotateSpeed=8f;
            }
            x=lane*duskGrid;
            y=forward*duskGrid;
            shootY=muzzle*duskGrid;
            shootCone=6f;
            reload=interval;
            recoil=heavy?2.66f:outer?.7f:1.4f;
            recoilTime=interval*.25f;
            heatColor=heavy || outer?gold:blue;
            shootSound=heavy?Sounds.shootLancer:outer?Sounds.shootDuo:Sounds.shootLaser;
            shootSoundVolume=heavy?1f:.32f;
            predictTarget=false;
            if(outer){
                var bolt=new BasicBulletType(8f,damage,"starlight-bullet-bolt");
                bolt.lifetime=range/bolt.speed;
                bolt.keepVelocity=false;
                bolt.width=7f;
                bolt.height=13f;
                bolt.homingPower=.08f;
                bolt.homingRange=88f;
                // A continuous trail at this flight speed looks like another pair of lasers.
                bolt.trailLength=0;
                bolt.frontColor=Color.valueOf("fff6cf");
                bolt.hitColor=bolt.backColor=gold;
                bolt.shootEffect=Fx.shootSmallColor;
                bolt.hitEffect=bolt.despawnEffect=Fx.hitBulletColor;
                bullet=bolt;
            }else{
                var beam=new LaserBulletType(damage);
                beam.length=range;
                beam.width=beam.sideLength=heavy?17:10;
                beam.lifetime=heavy?18:10;
                beam.colors=new Color[]{Color.valueOf("3278ff80"),heatColor,heatColor.cpy().lerp(Color.white,.6f),Color.white};
                beam.hitColor=heatColor;
                beam.hitEffect=Fx.hitLancer;
                beam.shootEffect=Fx.lancerLaserShoot;
                if(heavy){
                    shoot.firstShotDelay=30f;
                    chargeSound=Sounds.chargeLancer;
                    beam.chargeEffect=Fx.none;
                    shake=2.5f;
                }
                bullet=beam;
            }
            bullet.status=StarlightStatus.mark;
            bullet.statusDuration=174f;
        }

        @Override public void load(){
            super.load();
            // The main barrel already has a muzzle flash. Skip the rectangular heat overlay.
            if(x==0f)heatRegion=arc.Core.atlas.find("clear");
        }

        @Override protected float bulletRotation(Unit unit,WeaponMount mount,float x,float y){
            return rotate ? super.bulletRotation(unit,mount,x,y) : unit.rotation;
        }

        @Override public void update(Unit unit,WeaponMount mount){
            if(mount.charging) mount.reload=Math.max(mount.reload,unit.reloadMultiplier*Time.delta+.01f);
            super.update(unit,mount);
        }

        @Override public void draw(Unit unit,WeaponMount mount){
            super.draw(unit,mount);
            if(Math.abs(x)>15f || !mindustry.Vars.renderer.enableEffects) return;
            float q=mount.charging?Mathf.clamp(mount.charge):0f;
            float tail=Mathf.clamp(mount.recoil);
            if(q+tail<=0f) return;
            float a=unit.rotation, dx=Mathf.cosDeg(a), dy=Mathf.sinDeg(a);
            float reach=y+shootY-recoil*Mathf.pow(tail,recoilPow);
            float mx=unit.x+dx*reach+dy*x, my=unit.y+dy*reach-dx*x;
            float flash=Mathf.clamp(5f*tail-4f), power=q+tail*tail;
            float r=(x==0?4f:2.2f)*power;
            float z=Draw.z(), stroke=Lines.getStroke();
            Draw.z(z+.01f);
            Draw.blend(Blending.additive);
            try{
                // Pulse advances along the two cheeks, in the moving gun's local frame.
                if(q>0f){
                    // Only illuminate the moving pulse, never the whole length of the gun.
                    for(int i=0;i<3;i++){
                        float f=q*1.5f-i/3f;
                        if(f<0f) continue;
                        f%=1f;
                        float back=13f*(1f-f), glow=Mathf.sin(f*Mathf.pi);
                        Draw.color(blue,gold,f);
                        Draw.alpha(.72f*glow);
                        for(int side:Mathf.signs){
                            float off=side*(1.6f+back*.14f);
                            Fill.circle(mx-dx*back-dy*off,my-dy*back+dx*off,.65f*glow);
                        }
                    }
                    for(int i=0;i<10;i++){
                        float f=(q*1.7f+i*.1f)%1f, angle=i*137.5f+q*q*180f;
                        float dist=(1f-f)*14f;
                        Draw.color(i%2==0?gold:blue);
                        Draw.alpha(q*Mathf.sin(f*Mathf.pi));
                        Drawf.tri(mx+Mathf.cosDeg(angle)*dist,my+Mathf.sinDeg(angle)*dist,
                            1.3f,3.5f,angle);
                    }
                    Lines.stroke(.85f*q);
                    Draw.color(blue,Color.white,q);
                    Draw.alpha(q);
                    Lines.circle(mx,my,13f-9f*q);
                }
                if(tail>0){
                    Draw.color(heatColor);
                    Draw.alpha(tail*tail);
                    Lines.stroke(1.5f*tail);
                    Lines.circle(mx,my,(x==0?25f:12f)*(1f-tail)+2f);
                    for(int side:Mathf.signs) Drawf.tri(mx,my,r,flash*r*4f,a+90f*side);
                }
                Draw.color(heatColor);
                Draw.alpha(.32f);
                Fill.circle(mx,my,r*1.65f);
                Draw.color(heatColor,Color.white,.45f+flash*.55f);
                Fill.circle(mx,my,r);
                Draw.color(Color.white);
                Fill.circle(mx,my,r*.53f);
                Drawf.light(mx,my,r*7,heatColor,.68f*power);
            }finally{
                Draw.blend();
                Draw.reset();
                Lines.stroke(stroke);
                Draw.z(z);
            }
        }
    }

    // All three fixed barrels on a wing share the same heading and alternating clock.
    private static final class WingGun extends BlightedSkin.Gun{
        WingGun(int lane){
            super("starlight-astral-12-"+(lane==0?"gold":"blue"));
            x=(19+7*lane)*grid;
            y=10*grid;
            shootY=6*grid;
            rotate=false;
            mirror=alternate=true;
            shootCone=35f;
            useAttackRange=false;
            reload=14f;
            recoil=.55f;
            shootSound=lane==0?Sounds.shootDuo:Sounds.none;
            heatColor=lane==0?gold:blue;
            bullet=new Strand(lane);
        }

        @Override protected float bulletRotation(Unit unit,WeaponMount mount,float x,float y){
            return unit.rotation;
        }
    }

    private static final class Strand extends BasicBulletType{
        final int lane;

        Strand(int lane){
            super(4.85f,80f,"starlight-bullet-bolt");
            this.lane=lane;
            width=5f;
            height=8.25f;
            lifetime=20f*8f/speed;
            keepVelocity=false;
            homingPower=.09f;
            homingRange=88f;
            trailLength=18;
            trailWidth=lane==0?1.35f:1.05f;
            backColor=hitColor=trailColor=lightColor=lane==0?gold:blue;
            frontColor=backColor.cpy().lerp(Color.white,.5f);
            status=StarlightStatus.mark;
            statusDuration=162f;
            shootEffect=Fx.shootSmallColor;
            hitEffect=despawnEffect=Fx.hitBulletColor;
        }

        @Override public void init(Bullet b){
            super.init(b);
            if(lane==0 || !(b.owner instanceof Unit u))return;
            float right=b.rotation()-90f;
            float side=(b.x-u.x)*Angles.trnsx(right,1f)+(b.y-u.y)*Angles.trnsy(right,1f);
            b.fdata=Math.signum(side)*lane*spacing;
            b.data=b.fdata;
        }

        @Override public void updateHoming(Bullet b){
            if(!(b.data instanceof Float initial)){
                super.updateHoming(b);
                return;
            }
            // Steer from the yellow centerline, then displace the actual hitbox.
            float right=b.rotation()-90f;
            b.trns(-Angles.trnsx(right,b.fdata),-Angles.trnsy(right,b.fdata));
            super.updateHoming(b);
            b.fdata=initial*Mathf.cos(b.time*(2f*Mathf.pi)/13f);
            right=b.rotation()-90f;
            b.trns(Angles.trnsx(right,b.fdata),Angles.trnsy(right,b.fdata));
        }
    }

    static void exhaust(Unit u){
        if(u.elevation<=0)return;
        float rot=u.rotation-90f;
        for(var e:u.type.engines){
            float x=u.x+Angles.trnsx(rot,e.x,e.y), y=u.y+Angles.trnsy(rot,e.x,e.y);
            float r=e.radius*u.elevation;
            float length=r*(3.1f+Mathf.absin(Time.time,2f,.45f)+Mathf.clamp(u.vel.len()/u.type.speed));
            Draw.color(blue);
            Drawf.tri(x,y,2*r,length,rot-90f);
            Draw.color(u.type.engineColor);
            Drawf.tri(x,y,1.55f*r,length*.76f,rot-90f);
            Draw.color(Color.white);
            Drawf.tri(x,y,r,length*.49f,rot-90f);
        }
        Draw.reset();
    }
}
