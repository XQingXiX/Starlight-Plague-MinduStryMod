package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.graphics.Layer;
import starlight.StarlightStatus;

import static mindustry.Vars.*;

/** Parabolic shell followed by a stationary pool. Only the initial impact deals damage. */
public class GelShell extends BulletType{
    private static final Color deep=Color.valueOf("177d80"),gel=Color.valueOf("4bdac1"),ice=Color.valueOf("c1ffed");
    private static final float radius=40f, duration=240f;

    public GelShell(){
        super(4.5f,110f);
        rangeOverride=264f;
        lifetime=duration+60f;
        drawSize=130f;
        collides=collidesAir=collidesTiles=keepVelocity=reflectable=false;
        shootEffect=smokeEffect=hitEffect=despawnEffect=Fx.none;
        status=StarlightStatus.gelBound;
        statusDuration=10f;
    }

    private static class Flight{
        float x,y,dx,dy,time,next;
        boolean landed;
    }

    @Override public void init(Bullet b){
        super.init(b);
        Flight f=new Flight();
        f.x=b.x;f.y=b.y;
        f.dx=b.aimX-b.x;f.dy=b.aimY-b.y;
        if(b.aimX<0 && b.aimY<0){
            f.dx=Angles.trnsx(b.rotation(),rangeOverride);
            f.dy=Angles.trnsy(b.rotation(),rangeOverride);
        }
        f.time=Math.max(1f,Mathf.len(f.dx,f.dy)/speed);
        b.vel.setZero();
        b.lifetime=f.time+duration;
        b.data=f;
    }

    @Override public void update(Bullet b){
        Flight f=(Flight)b.data;
        float t=Mathf.clamp(b.time/f.time);
        b.set(f.x+f.dx*t,f.y+f.dy*t);
        if(t<1f || b.time<f.next)return;
        boolean impact=!f.landed;
        f.landed=true;
        f.next=b.time+6f;
        if(impact)Fx.hitLiquid.at(b.x,b.y,gel);
        if(net.client())return;
        Units.nearbyEnemies(b.team,b.x,b.y,radius,u->{
            if(!u.isGrounded() || !u.hittable() || u.team==Team.derelict)return;
            u.apply(status,statusDuration);
            if(impact)u.damage(b.damage);
        });
        if(impact)indexer.allBuildings(b.x,b.y,radius,a->{
            if(a.team!=b.team && a.team!=Team.derelict)a.damage(b,b.team,b.damage);
        });
    }

    private static float contour(float angle,float age){
        return .955f+.032f*Mathf.sinDeg(5f*angle+age*.75f)
            +.025f*Mathf.cosDeg(7f*angle-age*.58f)+.018f*Mathf.sinDeg(11f*angle+age);
    }

    private static void poolLayer(Bullet b,float age,float size,float alpha,Color color){
        Draw.color(color,alpha);
        float px=b.x+size*contour(0,age),py=b.y;
        for(int k=1;k<=48;k++){
            float angle=k*7.5f,r=size*contour(angle,age);
            float x=b.x+Angles.trnsx(angle,r),y=b.y+Angles.trnsy(angle,r);
            Fill.tri(b.x,b.y,px,py,x,y);
            px=x;py=y;
        }
    }

    @Override public void draw(Bullet b){
        Flight f=(Flight)b.data;
        float z=Draw.z();
        if(!f.landed){
            float t=Mathf.clamp(b.time/f.time),h=4f*t*(1f-t)*Math.min(32f,f.time*.8f);
            Draw.color(Color.black,.34f);
            Draw.rect("circle-shadow",b.x,b.y,10f,6f);
            Draw.color(deep);
            Fill.circle(b.x,b.y+h,4.3f);
            Draw.color(gel);
            Fill.circle(b.x,b.y+h+.5f,3.6f);
            Draw.color(ice);
            Fill.circle(b.x-1f,b.y+h+1.8f,1.2f);
        }else{
            Draw.z(Layer.debris+.2f);
            float age=b.time-f.time;
            float size=radius*Interp.pow3Out.apply(Mathf.clamp((age+1f)/13f));
            float alpha=Mathf.clamp((b.lifetime-b.time)/24f);
            poolLayer(b,age,size,.66f*alpha,deep);
            poolLayer(b,age,size*.92f,.46f*alpha,gel);
            for(int i=0;i<15;i++){
                float a=i*137.51f+age*.055f;
                float r=size*(.22f+.065f*(i%9)+.055f*Mathf.sin(age/21f+i));
                float x=b.x+Angles.trnsx(a,r),y=b.y+Angles.trnsy(a,r);
                float bubble=.9f+.52f*Mathf.sin(i+age/9f);
                Draw.color(deep,.60f*alpha);
                Fill.circle(x,y,bubble+.45f);
                Draw.color(ice,.75f*alpha);
                Fill.circle(x+.22f,y+.35f,bubble*.74f);
            }
            Lines.stroke(.55f);
            for(int i=0;i<5;i++){
                float start=i*72f+age*.24f;
                float px=0,py=0;
                Draw.color(ice,alpha*(.48f+.22f*Mathf.cos(i+age/15f)));
                for(int k=0;k<=6;k++){
                    float a=start+k*4f,r=size*.85f*contour(a,age);
                    float x=b.x+Angles.trnsx(a,r),y=b.y+Angles.trnsy(a,r);
                    if(k>0)Lines.line(px,py,x,y,false);
                    px=x;py=y;
                }
            }
            if(age<24f){
                Draw.color(ice,alpha*(1f-age/24f));
                Lines.stroke(1.6f);
                Lines.circle(b.x,b.y,size);
            }
            Lines.stroke(1f);
        }
        Draw.reset();
        Draw.z(z);
    }
}
