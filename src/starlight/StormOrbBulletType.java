package starlight;

import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Call;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import starlight.world.blocks.FieldWall;

import static mindustry.Vars.tilesize;

/** Straight, constant-speed plasma sphere. Distance triggers arcs, time triggers pulses. */
final class StormOrbBulletType extends BulletType{
    private static final float radius=3*tilesize, interval=30f, arcDamage=300f;
    private static final Color blue=Color.valueOf("528eff"), ice=Color.valueOf("83eeff");

    StormOrbBulletType(){
        // Travel one diameter between pulses.
        super(2*radius/interval,2400f);
        rangeOverride=54*tilesize;
        lifetime=rangeOverride/speed;
        collides=collidesTiles=keepVelocity=hittable=false;
        pierce=true;
        hitSize=2*radius;
        drawSize=360;
        layer=Layer.flyingUnit+.2f;
        status=StarlightStatus.mark;
        statusDuration=180;
        shootEffect=Fx.shootBigColor;
        smokeEffect=Fx.none;
        despawnEffect=Fx.none;
        hitColor=lightColor=ice;
    }

    @Override public void init(Bullet b){
        super.init(b);
        b.fdata=0;
    }

    @Override public void update(Bullet b){
        // Reconstruct the endpoint so rounding and a partial final frame never lose a tile.
        float end=Math.min(b.time+Time.delta,b.lifetime);
        b.set(b.originX+b.vel.x*end,b.originY+b.vel.y*end);
        var field=FieldWall.firstField(b.team,b.lastX,b.lastY,b.x,b.y);
        if(field!=null){
            field.collision(b);
            return;
        }
        if(!Vars.net.client()){
            float speed=b.vel.len(),distance=speed*end;
            while((b.fdata+1)*tilesize<=distance+.001f){
                float t=++b.fdata*tilesize/speed;
                discharge(b,b.originX+b.vel.x*t,b.originY+b.vel.y*t,(int)b.fdata);
            }
        }
        for(float t=((int)(b.time/interval)+1)*interval;t<=end;t+=interval){
            float x=b.originX+b.vel.x*t,y=b.originY+b.vel.y*t;
            pulseFx.at(x,y);
            if(!Vars.net.client())strike(b,x,y,0,0,radius,b.damage);
        }
    }

    private void discharge(Bullet b,float x,float y,int index){
        long seed=(long)b.id*65537+index*31;
        float length=Mathf.randomSeed(seed,8,16)*tilesize;
        float width=Mathf.randomSeed(seed+1,3,5)*tilesize;
        var target=Units.closestTarget(b.team,x,y,length,
            u->u.hittable() && u.within(x,y,length),building->building.within(x,y,length));
        float angle=target==null?Mathf.randomSeed(seed+2,360f):Angles.angle(x,y,target.x(),target.y());
        strike(b,x,y,Angles.trnsx(angle,length),Angles.trnsy(angle,length),width/2,b.damage*arcDamage/damage);
        // Send only the geometry. Clients never apply damage or choose a second target.
        var size=new Vec2(length,width);
        arcFx.at(x,y,angle,ice,size);
        if(Vars.net.server())Call.effect(arcFx,x,y,angle,ice,size);
    }

    // A pulse is a zero-length segment. Each target can take only one hit per event.
    private void strike(Bullet b,float x,float y,float dx,float dy,float r,float amount){
        float extent=Mathf.len(dx,dy)+r;
        Units.nearbyEnemies(b.team,x,y,extent,u->{
            if(!u.isValid() || !u.hittable() || !touches(u.x-x,u.y-y,dx,dy,r+u.hitSize/2))return;
            u.damage(amount);
            if(!u.dead)u.apply(status,statusDuration);
        });
        Units.nearbyBuildings(x,y,extent,build->{
            if(build.team!=b.team && build.block.targetable &&
                touches(build.x-x,build.y-y,dx,dy,r+build.hitSize()/2)){
                build.damage(b,b.team,amount*buildingDamageMultiplier);
            }
        });
    }

    private static boolean touches(float x,float y,float dx,float dy,float r){
        float len2=dx*dx+dy*dy;
        float t=len2==0?0:Mathf.clamp((x*dx+y*dy)/len2);
        return Mathf.dst2(x,y,t*dx,t*dy)<=r*r;
    }

    private static final Effect pulseFx=new Effect(16,100,e->{
        Draw.blend(Blending.additive);
        halo(e.x,e.y,radius*(1f+e.fin()),ice,.6f*e.fout());
        Draw.blend();
        Draw.reset();
    }).layer(Layer.flyingUnit+.25f);

    private static final Effect arcFx=new Effect(12,340,e->{
        if(!(e.data instanceof Vec2 size))return;
        float stroke=Lines.getStroke(), a=e.rotation, fade=e.fout();
        float ux=Angles.trnsx(a,1), uy=Angles.trnsy(a,1);
        int steps=Math.round(size.x/9);
        for(int i=0;i<=steps;i++){
            float d=size.x*i/steps;
            Fill.light(e.x+ux*d,e.y+uy*d,12,size.y*.5f,Tmp.c1.set(blue).a(.11f*fade),Tmp.c2.set(blue).a(0));
        }
        for(int layer=0;layer<2;layer++){
            Draw.color(layer==0?ice:Color.white,fade*(layer==0?.6f:1f));
            float x=e.x,y=e.y;
            for(int i=1;i<=steps;i++){
                long seed=e.id*37L+i;
                float along=size.x*i/steps, offset=i==steps?0:Mathf.randomSeedRange(seed,size.y*.23f);
                float nx=e.x+along*ux-offset*uy,ny=e.y+along*uy+offset*ux;
                float w=(layer==0?4:1.5f)*fade*(1f-.5f*i/steps);
                Lines.stroke(w);
                Lines.line(x,y,nx,ny);
                if(i%4==2){
                    float branch=a+(i%8==2?1:-1)*Mathf.randomSeed(seed+101,35,75);
                    float bx=nx+Angles.trnsx(branch,10),by=ny+Angles.trnsy(branch,10);
                    Lines.stroke(w*.55f);
                    Lines.line(nx,ny,bx,by);
                    Lines.line(bx,by,bx+ux*11,by+uy*11);
                }
                x=nx;
                y=ny;
            }
        }
        Lines.stroke(stroke);
        Draw.reset();
    }).layer(Layer.flyingUnit+.1f);

    private static void halo(float x,float y,float r,Color color,float alpha){
        Fill.light(x,y,48,r,Tmp.c1.set(color).a(alpha),Tmp.c2.set(color).a(0));
    }

    // Short irregular channels grow from the hot core, flicker and break up
    // at the boundary. Only the separate tile discharges deal arc damage.
    private static void filament(Bullet b,float r,int index){
        float cycle=b.time/5f+index*.37f;
        long seed=997L*b.id+index*113L+(int)cycle*41L;
        float angle=index*45f+Mathf.randomSeedRange(seed,23f)+b.time*1.6f;
        float flash=Mathf.sin((cycle%1f)*Mathf.pi);
        float reach=r*(.79f+Mathf.randomSeed(seed+1,.31f));
        float ux=Angles.trnsx(angle,1),uy=Angles.trnsy(angle,1);
        float x=b.x+ux*r*.29f,y=b.y+uy*r*.29f;
        for(int i=1;i<=7;i++){
            float d=Mathf.lerp(r*.29f,reach,i/7f);
            float drift=r*Mathf.randomSeedRange(seed+17+i,.15f);
            float nx=b.x+d*ux-drift*uy,ny=b.y+d*uy+drift*ux;
            Draw.color(blue,.5f*flash);
            Lines.stroke(2.4f);
            Lines.line(x,y,nx,ny);
            Draw.color(ice,Color.white,flash);
            Draw.alpha(flash);
            Lines.stroke(1.25f-.1f*i);
            Lines.line(x,y,nx,ny);
            if(i==5){
                float a=angle+Mathf.randomSeedRange(seed+39,68f);
                Lines.stroke(.46f);
                Lines.lineAngle(nx,ny,a,r*.26f);
            }
            x=nx;
            y=ny;
        }
    }

    @Override public void draw(Bullet b){
        float prev=Lines.getStroke(), x=b.x,y=b.y;
        float open=Mathf.clamp(b.time/12f);
        if(open==0f)return;
        float pulse=Mathf.pow(1f-b.time%interval/interval,5f);
        float r=radius*open*(.97f+.025f*Mathf.sin(b.time*.82f)+pulse*.08f);
        Draw.blend(Blending.additive);
        halo(x,y,r*1.95f,blue,.46f);
        halo(x,y,r*1.12f,blue,.95f);
        halo(x,y,r*.94f,ice,.86f);
        for(int i=0;i<8;i++)filament(b,r,i);
        // Cover the roots of the filaments in a soft, uninterrupted core.
        Draw.reset();
        halo(x,y,r*.83f,ice,1f);
        halo(x,y,r*(.71f+.12f*pulse),Color.white,1f);
        halo(x,y,r*.54f,Color.white,1f);
        Draw.blend();
        Drawf.light(x,y,r*2.8f,ice,.8f);
        Lines.stroke(prev);
        Draw.reset();
    }
}
