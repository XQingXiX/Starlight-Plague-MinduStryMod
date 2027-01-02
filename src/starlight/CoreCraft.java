package starlight;

import arc.Core;
import arc.Events;
import arc.struct.ObjectFloatMap;
import mindustry.content.Planets;
import mindustry.entities.Damage;
import mindustry.entities.bullet.BulletType;
import mindustry.game.EventType;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.gen.Unit;
import mindustry.gen.Bullet;
import mindustry.entities.abilities.ForceFieldAbility;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.entities.units.WeaponMount;
import mindustry.graphics.Drawf;
import mindustry.content.Fx;
import mindustry.content.UnitTypes;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.gen.Sounds;
import mindustry.type.Weapon;
import mindustry.type.UnitType;

/** Independent core aircraft, registered after the combat lines to keep their IDs stable. */
final class CoreCraft extends UnitType{
    private static final float buildingScale=.1f;

    private CoreCraft(String name){
        super(name);
        // The SVG exporter supplies antialiased hull and weapon silhouettes.
        outlines=false;
    }

    @Override public void killed(Unit unit){
        super.killed(unit);
        // UnitEntity.destroy already handles cargo for units not spawned by a core.
        if(!unit.spawnedByCore || unit.stack.amount <= 0) return;
        var item = unit.stack.item;
        if(item.explosiveness <= 0f && item.flammability <= 1f && item.charge <= 0f) return;

        // Match v160's cargo calculation at the crash site. The hull effect has already played.
        int amount = unit.stack.amount;
        var rules = Vars.state.rules;
        Damage.dynamicExplosion(unit.x, unit.y, item.flammability * amount / 1.9f,
            2f + item.explosiveness * amount * 1.53f, item.charge * Mathf.pow(amount, 1.11f) * 160f,
            (unit.bounds() + legLength / 1.7f) / 2f, rules.damageExplosions && rules.unitCrashDamage(unit.team) > 0f,
            item.flammability > 1f, unit.team, Fx.none);
    }

    @Override public void update(Unit unit){
        super.update(unit);
        if(!unit.spawnedByCore || !unit.isPlayer())return;
        var owner=unit.getPlayer();
        float distance;
        if(owner==Vars.player && !Vars.headless && Core.camera!=null){
            distance=unit.dst(Core.camera.position);
        }else if(Vars.net.server() && owner.con!=null && owner.con.viewWidth>0){
            distance=unit.dst(owner.con.viewX,owner.con.viewY);
        }else return;

        // Mindustry resets the per-unit multiplier before applying statuses each tick.
        float t=Mathf.clamp((distance/Vars.tilesize-12f)/28f);
        unit.speedMultiplier*=1f+t*t*(3f-2f*t);
    }

    @Override public void drawEngines(Unit unit){
        super.drawEngines(unit);
        // Derive thrust from motion so observers also see the pilot's boost.
        float thrust=Mathf.clamp(unit.vel.len()/speed-1f);
        if(thrust>0 && unit.elevation>0){
            float angle=unit.rotation-90f;
            for(var engine:engines){
                float x=unit.x+Angles.trnsx(angle,engine.x,engine.y);
                float y=unit.y+Angles.trnsy(angle,engine.x,engine.y);
                float radius=engine.radius*unit.elevation;
                float length=radius*(1f+thrust*(5f+Mathf.absin(Time.time,2f,.55f)));
                float back=angle+engine.rotation;
                Draw.color(unit.team.color,.24f*thrust);
                Drawf.tri(x,y,radius*2.8f,length*1.22f,back);
                Draw.color(unit.team.color);
                Drawf.tri(x,y,radius*2f,length,back);
                Draw.color(engineColorInner);
                Drawf.tri(x,y,radius*1.1f,length*.65f,back);
            }
            Draw.reset();
        }
    }

    static void register(){
        float swift=UnitTypes.beta.speed*4f/3f;
        var gold=gun("pyrite",4.5f,3f,9,"ffca61");
        gold.bullet=bolt(gold,6,9,15,4);
        var primary=craft("pyrite",gold,UnitTypes.alpha,UnitTypes.alpha.speed,7,0,0);
        primary.itemCapacity=50;
        primary.buildSpeed=.75f;

        var frost=gun("tungsten",9f,6f,24,"71e6ff");
        frost.shoot.shots=3;
        frost.shoot.shotDelay=3;
        frost.bullet=bolt(frost,8,18,22,5);
        frost.bullet.homingPower=.025f;
        frost.bullet.homingRange=6f*Vars.tilesize;
        var intermediate=craft("tungsten",frost,UnitTypes.beta,swift,14,16,0);
        intermediate.health=300f;
        intermediate.armor=5f;
        intermediate.itemCapacity=70;
        intermediate.buildSpeed=1f;
        intermediate.mineSpeed=9f;
        intermediate.mineRange=10f*Vars.tilesize;
        intermediate.buildRange=32f*Vars.tilesize;
        intermediate.range=22f*Vars.tilesize;

        // Mirroring doubles each side's reload. Two 12-tick mounts alternate every 6 ticks.
        var ember=gun("nova",8f,5f,6,"ff9257");
        ember.x=6f;
        ember.mirror=true;
        ember.alternate=false;
        ember.recoil=.75f;
        ember.recoilTime=3f;
        ember.shootSound=Vars.tree.loadSound("starlight-ember-pulse");
        ember.shootSoundVolume=.54f;
        ember.soundPitchMin=.96f;
        ember.soundPitchMax=1.04f;
        var seekers=bolt(ember,7,150,30,6);
        seekers.homingDelay=5;
        seekers.homingPower=.065f;
        seekers.homingRange=72;
        ember.bullet=seekers;
        var large=craft("nova",ember,UnitTypes.gamma,swift*1.25f,18,24,4.5f);
        large.range=30f*Vars.tilesize;
        large.health=900f;
        large.armor=10f;
        large.itemCapacity=100;
        large.buildSpeed=1.75f;
        large.mineSpeed=14f;
        large.mineRange=15f*Vars.tilesize;
        large.buildRange=35f*Vars.tilesize;
        large.abilities.add(new ForceFieldAbility(24f,1f,300f,300f));

        // The wing sockets are at SVG (+/-15,-38), with the lens at y=-54.
        // UnitType doubles the reload when it creates the mirrored mount.
        var star=gun("flare",19f,8f,30,"55efe4");
        star.x=7.5f;
        star.mirror=true;
        star.alternate=false; // WingLaser schedules the half-cycle on each successful shot.
        star.recoil=3f;
        star.recoilTime=8f; // UnitType doubles this to 16 ticks for mirrored guns.
        star.recoilPow=2f;
        star.shootSoundVolume=.32f;
        var beam=new LaserBulletType(600f);
        beam.length=40*8;
        beam.status=StarlightStatus.armorBreak;
        beam.statusDuration=300f;
        beam.width=10;
        beam.sideLength=8;
        beam.lifetime=14;
        beam.colors=new Color[]{Color.valueOf("17759baa"),star.heatColor,Color.white};
        beam.hitColor=star.heatColor;
        beam.shootEffect=Fx.lancerLaserShoot;
        beam.hitEffect=Fx.hitLancer;
        star.bullet=beam;
        star.shootSound=Sounds.shootLancer;
        var pilot=craft("flare",star,UnitTypes.gamma,50f*Vars.tilesize/60f,26,32,7.5f);
        pilot.health=1500f;
        pilot.armor=15f;
        pilot.itemCapacity=150;
        pilot.buildSpeed=2.4f;
        pilot.mineSpeed=20f;
        pilot.mineRange=20f*Vars.tilesize;
        pilot.buildRange=40f*Vars.tilesize;
        pilot.range=30f*Vars.tilesize;
        pilot.maxRange=beam.length;
        pilot.abilities.add(new ForceFieldAbility(34f,1f,600f,300f));

        UnitType[] aircraft={UnitTypes.alpha,UnitTypes.beta,UnitTypes.gamma,primary,intermediate,large,pilot};
        Events.on(EventType.WorldLoadEvent.class,e->applyPlanet(aircraft));
        Events.on(EventType.PlayEvent.class,e->applyPlanet(aircraft));
        Events.on(EventType.ResetEvent.class,e->restoreDamage());
    }

    // Weapon prototypes persist across sectors. Save each original multiplier only once.
    private static final ObjectFloatMap<BulletType> savedDamage=new ObjectFloatMap<>();

    private static void restoreDamage(){
        for(var entry:savedDamage)entry.key.buildingDamageMultiplier=entry.value;
        savedDamage.clear();
    }

    private static void applyPlanet(UnitType[] aircraft){
        if(Vars.state.getPlanet()!=Planets.serpulo){
            restoreDamage();
            return;
        }
        for(var type:aircraft)for(var weapon:type.weapons){
            protectBuildings(weapon.bullet);
            if(weapon instanceof WingLaser wing)protectBuildings(wing.missile);
        }
    }

    private static void protectBuildings(BulletType bullet){
        if(savedDamage.containsKey(bullet))return;
        savedDamage.put(bullet,bullet.buildingDamageMultiplier);
        bullet.buildingDamageMultiplier=0f;
    }

    private static class WingGun extends Weapon{
        WingGun(String name){
            super(name);
        }

        @Override public void update(Unit unit,WeaponMount mount){
            boolean trigger=mount.shoot;
            mount.shoot=trigger && mount.side==flipSprite;
            super.update(unit,mount);
            mount.shoot=trigger;
        }

        @Override protected void handleBullet(Unit unit,WeaponMount mount,Bullet beam){
            super.handleBullet(unit,mount,beam);
            // Mounts update in array order. Account for the second mount ticking later
            // this frame so each wing waits exactly half a cycle at normal reload speed.
            var next=unit.mounts[otherSide];
            next.side=mount.side=!flipSprite;
            float pending=otherSide>unit.type.weapons.indexOf(this,true)?Time.delta*unit.reloadMultiplier:0f;
            next.reload=reload*.5f+pending;
        }
    }

    /** The mirrored laser mount triggers its own rack, so the two weapons cannot drift apart. */
    private static final class WingLaser extends WingGun{
        private final MissileBulletType missile=new MissileBulletType(6f,300f);

        private TextureRegion launcher;

        private static final class WingMount extends WeaponMount{
            final float[] slides=new float[3];

            WingMount(Weapon weapon){
                super(weapon);
            }
        }

        WingLaser(String name){
            super(name);
            mountType=WingMount::new;
            missile.buildingDamageMultiplier*=buildingScale;
            missile.keepVelocity=false;
            missile.lifetime=30f*Vars.tilesize/missile.speed;
            missile.homingRange=30f*Vars.tilesize;
            missile.homingPower=.42f;
            missile.homingDelay=2;
            missile.width=5f;
            missile.height=10f;
            missile.trailLength=11;
            missile.trailWidth=1.65f;
            missile.frontColor=Color.white;
            missile.backColor=missile.trailColor=Color.valueOf("ffac65");
            missile.hitEffect=Fx.blastExplosion;
        }

        @Override public void load(){
            super.load();
            launcher=Core.atlas.find("starlight-pilot-flare-launcher");
        }

        @Override public void draw(Unit unit,WeaponMount mount){
            super.draw(unit,mount);
            float rot=unit.rotation-90f, side=Math.signum(x);
            float[] slides=((WingMount)mount).slides;
            for(int slot=0;slot<slides.length;slot++){
                float dx=side*8f, dy=portY(slot)+2f-1.35f*slides[slot]*slides[slot];
                Draw.rect(launcher,unit.x+Angles.trnsx(rot,dx,dy),unit.y+Angles.trnsy(rot,dx,dy),
                    side*8f,8f,rot);
            }
        }

        private static float portY(int slot){
            return 1.5f-slot*3.5f;
        }

        @Override public void update(Unit unit,WeaponMount mount){
            float[] slides=((WingMount)mount).slides;
            for(int i=0;i<slides.length;i++)slides[i]=Math.max(0f,slides[i]-Time.delta/10f);
            super.update(unit,mount);
        }

        @Override protected void handleBullet(Unit unit,WeaponMount mount,Bullet beam){
            super.handleBullet(unit,mount,beam);
            int id=unit.id;
            int side=x<0?-1:1;
            for(int i=0;i<3;i++){
                int slot=i;
                Runnable launch=()->{
                    if(unit.id!=id || !unit.isValid() || unit.type.weapons.indexOf(this,true)<0) return;
                    float rot=unit.rotation-90f;
                    // Three amber ports under each forward wing, from nose to tail.
                    float dx=side*9.5f, dy=portY(slot);
                    float px=unit.x+Angles.trnsx(rot,dx,dy), py=unit.y+Angles.trnsy(rot,dx,dy);
                    float angle=unit.rotation-side*(10f+slot*4f);
                    missile.create(unit,unit.team,px,py,angle,-1,1,1,null,null,mount.aimX,mount.aimY);
                    ((WingMount)mount).slides[slot]=1f;
                    Fx.shootSmallColor.at(px,py,angle,missile.backColor);
                };
                if(i==0) launch.run();
                else Time.run(i*4f,launch);
            }
        }
    }

    private static Weapon gun(String material,float y,float muzzle,float reload,String tint){
        String name="starlight-pilot-"+material+"-gun";
        Weapon w=switch(material){
            case "flare" -> new WingLaser(name);
            case "nova" -> new WingGun(name);
            default -> new Weapon(name);
        };
        w.mirror=false;
        w.rotate=false;
        // Draw weapon outlines behind the hull so only exposed edges remain.
        w.top=false;
        w.x=0;
        w.y=y;
        w.shootY=muzzle;
        w.reload=reload;
        w.recoil=muzzle*.17f;
        w.heatColor=Color.valueOf(tint);
        w.shootSound=Sounds.shootDuo;
        w.shootSoundVolume=.55f;
        return w;
    }

    private static BasicBulletType bolt(Weapon gun,float speed,float damage,int tiles,float width){
        var b=new BasicBulletType(speed,damage,"starlight-bullet-bolt");
        b.width=width;
        b.height=width*1.8f;
        b.lifetime=tiles*8f/speed;
        b.frontColor=Color.white;
        b.backColor=b.trailColor=b.hitColor=b.lightColor=gun.heatColor;
        b.trailLength=6;
        b.trailWidth=width*.22f;
        b.shootEffect=Fx.shootSmallColor;
        b.hitEffect=b.despawnEffect=Fx.hitBulletColor;
        return b;
    }

    private static CoreCraft craft(String material,Weapon gun,UnitType base,float speed,float exhaust,float diameter,float side){
        var unit=new CoreCraft("pilot-"+material);
        unit.constructor=base.constructor;
        unit.controller=base.controller;
        unit.flying=true;
        unit.isEnemy=false;
        unit.targetBuildingsMobile=base.targetBuildingsMobile;
        unit.lowAltitude=base.lowAltitude;
        unit.mineSpeed=base.mineSpeed;
        unit.mineTier=base.mineTier;
        unit.buildSpeed=base.buildSpeed;
        // Centerline nose, including the barrels on the first two craft.
        unit.buildBeamOffset=switch(material){
            case "pyrite" -> 7.5f;
            case "tungsten" -> 12.5f;
            case "nova" -> 19f;
            case "flare" -> 14f;
            default -> throw new IllegalArgumentException(material);
        };
        unit.itemCapacity=base.itemCapacity;
        unit.speed=speed;
        unit.rotateSpeed=base.rotateSpeed;
        unit.accel=base.accel;
        unit.drag=base.drag;
        unit.health=base.health;
        unit.hitSize=diameter==0?base.hitSize:diameter;
        unit.fogRadius=base.fogRadius;
        unit.engineOffset=exhaust;
        unit.engineSize=side>0?3.5f:base.engineSize;
        if(side>0)for(int sign:new int[]{-1,1})
            unit.engines.add(new UnitType.UnitEngine(sign*side,-(exhaust-2f),2.4f,-90f));
        unit.wreckSoundVolume=base.wreckSoundVolume;
        unit.deathSoundVolume=base.deathSoundVolume;
        unit.alwaysUnlocked=true;
        unit.hidden=true;
        unit.outlineRadius=2;
        gun.bullet.buildingDamageMultiplier*=buildingScale;
        unit.weapons.add(gun);
        return unit;
    }
}
