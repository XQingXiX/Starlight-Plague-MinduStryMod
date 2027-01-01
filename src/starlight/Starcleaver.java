package starlight;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.content.Fx;
import mindustry.entities.Damage;
import mindustry.entities.abilities.RepairFieldAbility;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.bullet.ContinuousLaserBulletType;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Bullet;
import mindustry.gen.Building;
import mindustry.gen.Healthc;
import mindustry.gen.Sounds;
import mindustry.gen.Unit;
import mindustry.gen.UnitEntity;
import mindustry.graphics.Drawf;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.type.weapons.PointDefenseWeapon;
import mindustry.world.meta.Env;

/** Sandbox flagship. The sprite pivots in gen_t7 are in half-world units. */
final class Starcleaver{
    private static final Color blue=Color.valueOf("609eff"), ice=Color.valueOf("83eeff"),
        gold=Color.valueOf("ffdb81"), amber=Color.valueOf("ff944b");

    static void load(){
        var u=new UnitType("astral-19"){
            @Override public void drawEngines(Unit unit){
                super.drawEngines(unit);
                PolarNight.exhaust(unit);
            }
        };
        u.constructor=UnitEntity::create;
        u.flying=true;
        u.alwaysUnlocked=true;
        u.envDisabled=Env.underwater;
        u.outlines=false;
        u.health=300000;
        u.armor=55;
        u.speed=1.05f;
        u.accel=.04f;
        u.drag=.045f;
        u.rotateSpeed=1.05f;
        u.itemCapacity=240;
        u.hitSize=104;
        // Leave enough distance beyond the fork for both beams to reach the cursor.
        u.aimDst=96;
        u.range=u.maxRange=64*8f;
        u.engineOffset=72;
        u.engineSize=8;
        u.engineColor=u.trailColor=ice;
        u.trailLength=30;
        for(int side:Mathf.signs){
            u.engines.add(new UnitType.UnitEngine(31*side,-54,5,-90));
            u.weapons.add(new Blade(u.name,side));
        }
        for(int row=0;row<2;row++){
            for(int side:Mathf.signs)u.weapons.add(lance(u.name,side,row));
        }
        u.weapons.add(fork(u.name));
        for(int side:Mathf.signs)u.weapons.add(guard(u.name,side));
        var field=new RepairFieldAbility(4500,240,24*8f);
        field.randDesync=0;
        u.abilities.add(field);
    }

    // Both fixed guns read one ray from the midpoint of the two muzzles.
    // Keep the selection on the ship, never on a weapon shared by the whole fleet.
    private static final class FocusMount extends WeaponMount{
        Healthc hit;
        float fx,fy;

        FocusMount(Weapon weapon){
            super(weapon);
        }

        void acquire(Unit unit,Bullet b,float reach){
            float forward=weapon.y+weapon.shootY;
            float mx=unit.x+Angles.trnsx(unit.rotation,forward);
            float my=unit.y+Angles.trnsy(unit.rotation,forward);
            float angle=Angles.moveToward(unit.rotation,Angles.angle(mx,my,aimX,aimY),42f);
            float distance=Math.min(reach,Mathf.dst(mx,my,aimX,aimY));
            hit=Damage.linecast(b,mx,my,angle,distance);
            if(hit!=null){
                fx=hit.x();
                fy=hit.y();
            }else{
                fx=mx+Angles.trnsx(angle,distance);
                fy=my+Angles.trnsy(angle,distance);
            }
        }
    }

    private static final class FocusBeam extends ContinuousLaserBulletType{
        FocusBeam(){
            super(1200);
        }

        @Override public float currentLength(Bullet b){
            return b.fdata;
        }

        @Override public void applyDamage(Bullet b){
            // A second line collision here would hit flankers or pierce past the focus.
            if(!(b.data instanceof Healthc h) || !h.isValid() || !b.within(h,length))return;
            float before=b.damage;
            if(h instanceof Unit u && u.team!=b.team && u.hittable()){
                u.collision(b,u.x,u.y);
                b.collision(u,u.x,u.y);
            }else if(h instanceof Building wall && wall.team!=b.team && wall.collide(b)){
                float hp=wall.health;
                wall.collision(b);
                hit(b,wall.x,wall.y);
                if(testCollision(b,wall))hitTile(b,wall,wall.x,wall.y,hp,false);
            }
            b.damage=before;
        }

        @Override public void draw(Bullet b){
            float x=b.aimX,y=b.aimY;
            float fade=Mathf.clamp((b.lifetime-b.time)/fadeTime);
            float w=(width+Mathf.absin(b.time,oscScl,oscMag))*fade;
            float prev=Lines.getStroke();
            for(int i=0;i<colors.length;i++){
                Draw.color(colors[i]);
                Lines.stroke(w*Mathf.lerp(1.55f,.31f,i/(colors.length-1f)));
                Lines.line(b.x,b.y,x,y);
                Fill.circle(x,y,Lines.getStroke()*.58f);
            }
            Lines.stroke(prev);
            Draw.reset();
            Drawf.light(b.x,b.y,x,y,lightStroke*fade,lightColor,.6f);
        }
    }

    private static final class Blade extends Weapon{
        Blade(String name,int side){
            super(name+"-blade-"+(side>0?"r":"l"));
            mountType=FocusMount::new;
            mirror=alternate=rotate=predictTarget=false;
            continuous=true;
            x=12.5f*side;
            y=43;
            shootY=34;
            shootCone=12;
            reload=90;
            shoot.firstShotDelay=30;
            recoil=0;
            cooldownTime=32;
            heatColor=side>0?gold:ice;
            // A single loop for the synchronous pair.
            shootSound=side>0?Sounds.beamPlasma:Sounds.none;
            var beam=new FocusBeam();
            beam.damageInterval=6;
            beam.lifetime=240;
            beam.length=64*8f;
            beam.width=8;
            beam.fadeTime=8;
            beam.colors=new Color[]{side>0?Color.valueOf("ff824c64"):Color.valueOf("4888ff65"),
                side>0?amber:blue,heatColor,Color.white};
            beam.hitColor=beam.lightColor=heatColor;
            beam.hitEffect=Fx.hitLancer;
            beam.chargeEffect=Fx.none;
            beam.status=StarlightStatus.mark;
            beam.statusDuration=180;
            bullet=beam;
        }

        // Sum one target over the full charge, firing and recovery cycle.
        @Override public float dps(){
            return bullet.continuousDamage()*bullet.lifetime/(reload+shoot.firstShotDelay+bullet.lifetime);
        }

        @Override public void update(Unit unit,WeaponMount mount){
            var lead=(FocusMount)unit.mounts[0];
            if(mount!=lead){
                mount.aimX=lead.aimX;
                mount.aimY=lead.aimY;
                mount.shoot=lead.shoot;
            }
            super.update(unit,mount);
            Bullet b=mount.bullet;
            if(b!=null && b.isAdded() && b.type==bullet)align(unit,mount,b);
        }

        @Override protected void handleBullet(Unit unit,WeaponMount mount,Bullet b){
            super.handleBullet(unit,mount,b);
            // Charged shots may spawn after the unit update for this tick.
            if(b!=null)align(unit,mount,b);
        }

        private void align(Unit unit,WeaponMount mount,Bullet b){
            var lead=(FocusMount)unit.mounts[0];
            if(mount==lead || lead.bullet==null || !lead.bullet.isAdded()){
                lead.acquire(unit,b,bullet.range);
            }
            float distance=b.dst(lead.fx,lead.fy);
            b.rotation(b.angleTo(lead.fx,lead.fy));
            b.data=distance<=bullet.range ? lead.hit : null;
            float scale=distance<=bullet.range ? 1f : bullet.range/distance;
            b.aimX=Mathf.lerp(b.x,lead.fx,scale);
            b.aimY=Mathf.lerp(b.y,lead.fy,scale);
            var stop=Damage.findAbsorber(b.team,b.x,b.y,b.aimX,b.aimY);
            if(stop!=null && stop!=lead.hit){
                b.data=null;
                b.aimX=stop.x;
                b.aimY=stop.y;
            }
            b.fdata=b.dst(b.aimX,b.aimY);
        }

        @Override public void draw(Unit unit,WeaponMount m){
            super.draw(unit,m);
            if(!m.charging || !mindustry.Vars.renderer.enableEffects)return;
            float a=unit.rotation-90f, q=m.charge;
            float mx=unit.x+Angles.trnsx(a,x,y+shootY), my=unit.y+Angles.trnsy(a,x,y+shootY);
            float z=Draw.z();
            Draw.z(z+.05f);
            Draw.color(heatColor);
            for(int i=0;i<4;i++){
                float f=(q*1.6f+i*.25f)%1f;
                float angle=a+90*i+q*130;
                Drawf.tri(mx+Angles.trnsx(angle,15*(1-f)),my+Angles.trnsy(angle,15*(1-f)),
                    q*2,5*q,angle+180);
            }
            Fill.circle(mx,my,4.2f*q);
            Draw.color(Color.white);
            Fill.circle(mx,my,2.5f*q);
            Drawf.light(mx,my,27*q,heatColor,.65f*q);
            Draw.reset();
            Draw.z(z);
        }
    }

    private static BasicBulletType round(float speed,float damage,int tiles,Color color){
        var b=new BasicBulletType(speed,damage,"starlight-bullet-bolt");
        b.keepVelocity=false;
        b.lifetime=tiles*8f/speed;
        b.width=9;
        b.height=19;
        b.hitSize=7;
        b.trailLength=3;
        b.trailWidth=1.6f;
        b.backColor=b.trailColor=b.hitColor=b.lightColor=color;
        b.frontColor=Color.white;
        b.hitEffect=b.despawnEffect=Fx.hitBulletColor;
        b.shootEffect=Fx.shootSmallColor;
        b.status=StarlightStatus.mark;
        b.statusDuration=180;
        return b;
    }

    private static Weapon lance(String name,int side,int row){
        var w=new Weapon(name+"-lance"){
            @Override public float dps(){return bullet.damage*shotsPerSec();}
        };
        w.mirror=w.alternate=w.useAttackRange=false;
        w.rotate=true;
        w.rotateSpeed=6;
        w.x=(row==0?35.5f:37.5f)*side;
        w.y=row==0?4f:-37f;
        w.shootY=18;
        w.recoil=2.5f;
        w.reload=8;
        w.shoot.firstShotDelay=2*row+(side>0?4:0);
        w.heatColor=ice;
        w.shootSound=Sounds.shootLaser;
        w.shootSoundVolume=.18f;
        var bolt=round(16,1200,60,blue);
        bolt.pierce=bolt.pierceBuilding=true;
        bolt.pierceCap=4;
        w.bullet=bolt;
        return w;
    }

    private static Weapon fork(String name){
        var w=new Weapon(name+"-salvo"){
            // Count one pulse per crossing. Arc damage depends on nearby targets.
            @Override public float dps(){return bullet.damage*shotsPerSec();}
        };
        w.mirror=w.alternate=w.useAttackRange=false;
        w.rotate=true;
        w.rotateSpeed=4;
        w.x=0;
        w.y=-42.5f;
        w.shootY=19;
        w.recoil=2;
        w.reload=120;
        w.shootSound=Sounds.shootBeamPlasma;
        w.shootSoundVolume=.6f;
        w.heatColor=gold;
        w.bullet=new StormOrbBulletType();
        return w;
    }

    private static Weapon guard(String name,int side){
        var w=new PointDefenseWeapon(name+"-guard"){
            @Override public float dps(){return 0f;}
        };
        w.mirror=w.alternate=false;
        w.x=21.5f*side;
        w.y=-24.5f;
        w.shootY=7.5f;
        w.recoil=.5f;
        w.reload=8;
        w.rotateSpeed=18;
        w.targetInterval=3;
        w.color=ice;
        w.shootSound=Sounds.shootLaser;
        w.shootSoundVolume=.25f;
        w.bullet=new BulletType(0,220);
        w.bullet.rangeOverride=22*8f;
        w.bullet.shootEffect=w.bullet.hitEffect=Fx.pointHit;
        w.bullet.smokeEffect=Fx.none;
        return w;
    }
}
