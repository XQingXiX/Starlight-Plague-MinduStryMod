package starlight.world.blocks;

import arc.Events;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Angles;
import arc.math.Mathf;
import arc.struct.ObjectMap;
import arc.util.Time;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.Effect;
import mindustry.graphics.Layer;
import mindustry.entities.bullet.BulletType;
import mindustry.game.EventType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.io.SaveFileReader.CustomChunk;
import mindustry.io.SaveVersion;
import mindustry.world.blocks.defense.turrets.Turret.TurretBuild;
import starlight.StarlightStatus;

import java.io.*;
import static mindustry.Vars.*;

public class MiasmaCloud extends BulletType{
    private static final float condense=42f, ramp=18f, duration=1800f;
    private final float radius;
    private final boolean purifying;
    private static final Color mint=Color.valueOf("64efc4"), jade=Color.valueOf("24837e"),
        foam=Color.valueOf("bcfff1"), aqua=Color.valueOf("72d8fa");
    private static final float muzzle=16f, offset=14f;
    private static final Color shadow=Color.valueOf("432c64"), mist=Color.valueOf("b569c2"),
        lilac=Color.valueOf("a8a3ee"), plum=Color.valueOf("cf75d5"),
        vapor=Color.valueOf("e6a3d5"), cyan=Color.valueOf("7ce5eb"), amber=Color.valueOf("ffcf77");

    public MiasmaCloud(){
        this(110f,5f,false);
    }

    protected MiasmaCloud(float tiles,float width,boolean purifying){
        super(1.6f,0f);
        this.purifying=purifying;
        radius=width*tilesize;
        rangeOverride=tiles*tilesize;
        // The cloud starts beyond the muzzle and travels at half speed on
        // average over its smooth acceleration ramp. Keep the original drift.
        lifetime=Mathf.ceil(condense+ramp*.5f+(rangeOverride-muzzle-offset)/speed);
        drawSize=radius*3.5f;
        collides=collidesTiles=keepVelocity=hittable=reflectable=absorbable=false;
        hitEffect=shootEffect=smokeEffect=Fx.none;
        // Only the visual effect remains after the projectile expires.
        despawnEffect=new Effect(150f,radius*2+180f,e ->
            drawMist(e.x,e.y,e.rotation,lifetime+e.time,e.fin())).layer(Layer.bullet);
        if(!purifying){
            status=StarlightStatus.erosion;
            statusDuration=duration;
        }
    }

    @Override public void init(Bullet b){
        super.init(b);
        b.fdata=b.rotation();
        // Form just beyond the muzzle, keeping the near edge over point-blank targets.
        b.set(b.x+Angles.trnsx(b.fdata,offset),b.y+Angles.trnsy(b.fdata,offset));
        b.vel.setZero();
        if(b.owner instanceof TurretBuild gun && gun.target instanceof Teamc target)b.data=target;
    }

    private float sizeAt(Bullet b){
        return radius*arc.math.Interp.smooth.apply(Mathf.clamp(b.time/condense))*Mathf.clamp((lifetime-b.time)/14f);
    }

    @Override public void update(Bullet b){
        if(b.time>=condense){
            if(b.data instanceof Teamc target && target.isAdded() && target.team()!=b.team){
                float bearing=b.angleTo(target);
                // Purge mist nudges its course by at most 9 degrees per second.
                // Release a target that has crossed behind the moving front.
                if(b.within(target,radius) || (purifying && !Angles.within(b.fdata,bearing,90f)))b.data=null;
                else b.fdata=Angles.moveToward(b.fdata,bearing,(purifying?.15f:1.2f)*Time.delta);
            }
            b.vel.trns(b.fdata,speed*arc.math.Interp.smooth.apply(Mathf.clamp((b.time-condense)/ramp)));
        }
        if(net.client() || b.time<1f || !b.timer(1,3f))return;
        contact(b,sizeAt(b));
    }

    protected void contact(Bullet b,float r){
        Units.nearbyEnemies(b.team,b.x,b.y,r,u->{
            if(u.team==Team.derelict || !u.hittable() || b.collided.contains(u.id))return;
            b.collided.add(u.id);
            u.apply(status,duration);
        });
        indexer.allBuildings(b.x,b.y,r,build->{
            if(build.team==b.team || build.team==Team.derelict || !build.isValid() || b.collided.contains(build.id))return;
            b.collided.add(build.id);
            var exposure=affected.get(build);
            if(exposure==null || exposure.team!=build.team){
                exposure=new Exposure(build);
                affected.put(build,exposure);
            }
            exposure.remaining=duration;
        });
    }

    // A brief spray from the two inner lips joins the stationary cloud.
    // Its origin is the original firing point, even if the turret turns away.
    private void atomize(Bullet b){
        float t=b.time;
        if(t>=condense*.74f)return;
        float dx=Mathf.cosDeg(b.fdata),dy=Mathf.sinDeg(b.fdata);
        float fade=Mathf.clamp(t/3f)*Mathf.clamp((condense*.74f-t)/12f);
        for(int side:Mathf.signs){
            for(int i=0;i<9;i++){
                float f=(t-i*1.65f)/14f;
                if(f<=0f || f>=1f)continue;
                float back=offset*(1f-f);
                float spread=side*(3.3f*(1f-f)+f*Mathf.sin(7f*f+i)*2.2f);
                float px=b.x-back*dx-dy*spread,py=b.y-back*dy+dx*spread;
                float size=3.2f+f*9f;
                Draw.color(i%3==0?(purifying?foam:vapor):(purifying?mint:mist),fade*(1f-f*f)*.29f);
                Draw.rect("circle-shadow",px,py,size,size);
                if(i%3==0){
                    Draw.color(i==3?cyan:(purifying?foam:vapor),.62f*fade*(1f-f));
                    Fill.circle(px,py,.52f);
                }
            }
        }
        Draw.reset();
    }

    @Override public void draw(Bullet b){
        atomize(b);
        drawMist(b.x,b.y,b.fdata,b.time,0f);
    }

    // Each moving eddy has a soft body and a ribbon with translucent edges.
    // The last flight frame and the first dispersal frame share the same field.
    private void drawMist(float x,float y,float heading,float age,float disperse){
        float formed=arc.math.Interp.smooth.apply(Mathf.clamp(age/condense));
        float r=radius*formed;
        float gather=(1f-formed)*(1f-formed);
        float bloom=arc.math.Interp.smooth.apply(disperse);
        float fade=Mathf.clamp(age/16f)*(1f-bloom);
        // Slow the spin as the eddies separate. Ease the plume forward while
        // the lighter wisps peel away farther than the dense patches.
        float t=age-disperse*disperse*64f;
        float drift=14f*(1f-Mathf.pow(1f-disperse,6));
        x+=Mathf.cosDeg(heading)*drift;
        y+=Mathf.sinDeg(heading)*drift;
        for(int i=0;i<11;i++){
            float sign=(i&1)==0?1f:-1f;
            float phase=i*2.39996f;
            float spin=sign*(.011f+.003f*(i%4));
            float a=phase+heading*Mathf.degRad+spin*t+.32f*Mathf.sin(.037f*t+phase);
            float pulse=Mathf.sin(.048f*t+phase);
            float orbit=r*(.31f+.058f*(i%5)+.105f*pulse)+gather*(6f+i%5*3.4f);
            float scatter=(36f+(i*13)%37)*bloom;
            float ox=x+Mathf.cos(a)*(orbit+scatter),oy=y+Mathf.sin(a)*(orbit+scatter);
            float width=(r+4f)*(.94f+.1f*(i%3)+.13f*pulse)*(1f+.38f*bloom);
            float alpha=fade*(1f-disperse*.12f*(i%5));
            Draw.color(i%3==0?(purifying?jade:shadow):(purifying?mint:mist),.14f*alpha);
            Draw.rect("circle-shadow",ox,oy,width,width*.79f,a*Mathf.radDeg);
            Draw.color(i%3==0?(purifying?mint:mist):(purifying?foam:vapor),.10f*alpha);
            Draw.rect("circle-shadow",ox,oy,width*.57f,width*.84f,a*Mathf.radDeg);
            if(formed<.01f)continue;

            // Advect the tapered strand around a local vortex. Its head folds
            // inwards, its tail stretches into the neighbouring stream.
            float angle=a+sign*(.052f*t+phase);
            float swirl=r*(.22f+.06f*Mathf.cos(.035f*t-phase));
            float curl=3.9f+.85f*Mathf.sin(.043f*t+phase);
            Color tint=purifying?(i%3==0?aqua:i%3==1?foam:mint):(i%3==0?lilac:i%3==1?vapor:plum);
            float clear=Color.toFloatBits(tint.r,tint.g,tint.b,0f);
            float lx=0f,ly=0f,lw=0f,lh=0f,last=clear;
            for(int j=0;j<=14;j++){
                float u=j/14f, v=1f-u;
                float theta=angle+sign*curl*u;
                float nx=Mathf.cos(theta),ny=Mathf.sin(theta);
                float length=swirl*(1.52f-1.2f*u);
                float tail=v*v*(.28f*r+scatter*.35f);
                float px=ox+length*nx-Mathf.cos(a)*tail,py=oy+length*ny-Mathf.sin(a)*tail;
                float envelope=Mathf.sin(u*Mathf.pi);
                float w=swirl*(.11f+.38f*envelope)*(1f+.32f*pulse);
                float wx=nx*w,wy=ny*w;
                float c=Color.toFloatBits(tint.r,tint.g,tint.b,alpha*envelope*(.14f+.055f*pulse));
                if(j>0){
                    Fill.quad(lx,ly,last,lx+lw,ly+lh,clear,px+wx,py+wy,clear,px,py,c);
                    Fill.quad(lx,ly,last,px,py,c,px-wx,py-wy,clear,lx-lw,ly-lh,clear);
                }
                if(j==11){
                    Draw.color(i%2==0?cyan:(purifying?foam:amber),.55f*alpha);
                    Fill.circle(px,py,.44f+.17f*pulse);
                }
                lx=px;ly=py;lw=wx;lh=wy;last=c;
            }
        }
        Draw.reset();
    }

    // Buildings lack unit status slots. Track only active instances, never replacement blocks.
    private static final ObjectMap<Building,Exposure> affected=new ObjectMap<>();
    private static class Exposure{
        final Team team;
        float remaining,elapsed;
        Exposure(Building b){team=b.team;}
    }

    public static void install(){
        Events.on(EventType.ResetEvent.class,e->affected.clear());
        Events.run(EventType.Trigger.afterGameUpdate,()->{
            if(net.client() || affected.isEmpty())return;
            var it=affected.entries();
            while(it.hasNext()){
                var entry=it.next();
                var build=entry.key;
                var effect=entry.value;
                if(!build.isValid() || build.team!=effect.team){
                    it.remove();
                    continue;
                }
                float dt=Math.min(effect.remaining,Time.delta);
                effect.remaining-=dt;
                effect.elapsed+=dt;
                if(effect.elapsed>=12f || effect.remaining<=0f){
                    build.damagePierce(effect.elapsed*StarlightStatus.erosion.damage,false);
                    effect.elapsed=0f;
                    if(!headless)Fx.hitSquaresColor.at(build.x,build.y,mist);
                }
                if(effect.remaining<=0f)it.remove();
            }
        });
        SaveVersion.addCustomChunk("starlight-erosion",new CustomChunk(){
            public boolean shouldWrite(){return !affected.isEmpty();}
            public boolean writeNet(){return false;}
            public void write(DataOutput out)throws IOException{
                out.writeInt(affected.size);
                for(var entry:affected){
                    var b=entry.key;
                    out.writeInt(b.pos());
                    out.writeInt(b.isValid()?entry.value.team.id:-1);
                    out.writeFloat(entry.value.remaining);
                    out.writeFloat(entry.value.elapsed);
                }
            }
            public void read(DataInput in)throws IOException{
                affected.clear();
                for(int n=in.readInt();n>0;n--){
                    var b=world.build(in.readInt());
                    int team=in.readInt();
                    float time=in.readFloat(),elapsed=in.readFloat();
                    if(b==null || b.team.id!=team)continue;
                    var e=new Exposure(b);
                    e.remaining=time;
                    e.elapsed=elapsed;
                    affected.put(b,e);
                }
            }
        });
    }
}
