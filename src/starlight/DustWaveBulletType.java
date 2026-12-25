package starlight;

import arc.graphics.Color;
import starlight.world.blocks.FieldWall;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Angles;
import arc.math.Mathf;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.Effect;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;

/** One swept front, independent of the number of dust motes drawn. */
public class DustWaveBulletType extends BulletType{
    private static final float halfArc=18f;
    private static final Color shadow=Color.valueOf("838394"), ash=Color.valueOf("c1c1ce"), glint=Color.valueOf("f4eee0");

    public DustWaveBulletType(){
        collides=collidesTiles=false;
        pierce=true;
        pierceArmor=true;
        keepVelocity=false;
        drawSize=160f;
        hitEffect=Fx.none;
        despawnEffect=new Effect(27f,180f,e -> {
            float x=e.x-Angles.trnsx(e.rotation,rangeOverride);
            float y=e.y-Angles.trnsy(e.rotation,rangeOverride);
            drawCloud(x,y,e.rotation,rangeOverride,lifetime+e.time,e.fin(),e.data instanceof Integer id?id:e.id);
        });
        shootEffect=Fx.none;
        smokeEffect=Fx.none;
    }

    @Override public void init(Bullet b){
        super.init(b);
        if(b.owner instanceof mindustry.gen.Building gun){
            b.originX=gun.x;
            b.originY=gun.y;
        }
        b.fdata=0;
    }

    private boolean swept(Bullet b,float x,float y,float radius){
        float d=Mathf.dst(b.originX,b.originY,x,y);
        return d>=b.fdata && d<=radius && Angles.within(b.rotation(),Angles.angle(b.originX,b.originY,x,y),halfArc);
    }

    @Override public void update(Bullet b){
        var field = FieldWall.firstField(b.team, b.lastX, b.lastY, b.x, b.y);
        if(field != null){
            field.collision(b);
            return;
        }
        if(Vars.net.client()) return;
        float radius=Math.min(rangeOverride,b.dst(b.originX,b.originY));
        float width=radius*.33f+2f;
        float depth=radius-b.fdata+radius*.06f+2f;
        // Query a box around the advancing crescent, then test the exact swept sector.
        float extent=Mathf.len(width,depth);
        Units.nearbyEnemies(b.team,b.x-extent,b.y-extent,extent*2,extent*2,u->{
            if(!u.isValid() || !u.hittable() || b.hasCollided(u.id) || !swept(b,u.x,u.y,radius)) return;
            b.collided.add(u.id);
            u.damagePierce(b.damage);
            if(u.dead) return;
            u.apply(status,statusDuration);
            // Fixed travel, independent of mass. Short collision-aware steps respect walls.
            float distance=Math.max(.001f,u.dst(b.originX,b.originY));
            float step=Vars.tilesize*.5f/distance;
            float dx=(u.x-b.originX)*step, dy=(u.y-b.originY)*step;
            for(int i=0;i<6;i++)u.move(dx,dy);
        });
        Units.nearbyBuildings(b.x,b.y,extent,build->{
            if(build.team==b.team || !build.block.targetable || b.hasCollided(build.id) || !swept(b,build.x,build.y,radius)) return;
            b.collided.add(build.id);
            build.damage(b,b.team,b.damage*buildingDamageMultiplier);
        });
        b.fdata=radius;
    }

    @Override public void despawned(Bullet b){
        if(!b.absorbed && b.dst(b.originX,b.originY)>=rangeOverride-.1f){
            despawnEffect.at(b.x,b.y,b.rotation(),Color.white,b.id);
        }
    }

    @Override public void draw(Bullet b){
        drawCloud(b.originX,b.originY,b.rotation(),b.dst(b.originX,b.originY),b.time,0f,b.id);
    }

    private static float smooth(float t){
        t=Mathf.clamp(t);
        return t*t*(3f-2f*t);
    }

    // Continue the same seeded eddies after the damaging front is gone.
    private void drawCloud(float x,float y,float angle,float r,float age,float tail,int id){
        float open=smooth((age+1f)/8f), spread=halfArc*(.48f+.52f*open);
        float drift=1f-(1f-tail)*(1f-tail);
        float breakup=smooth((age-lifetime*.66f)/(lifetime*.34f+15f));
        float depth=Math.min(r*.48f,4f+r*.055f);
        float opacity=smooth((age+1f)/5f)*(1f-smooth(tail));
        float front=r+8f*(1f-Mathf.pow(1f-tail,9f));
        for(int layer=0;layer<3;layer++){
            Draw.color(layer==0?shadow:layer==1?ash:glint);
            for(int i=0;i<=32;i++){
                float t=i/32f, edge=smooth(Math.min(t,1f-t)*5f);
                float curl=Mathf.sin(i*.81f+age*.16f+layer);
                float a=angle+(2*t-1)*spread*(1f+.2f*drift);
                float d=front-depth*(.2f+(2-layer)*.39f)+curl*(.6f+breakup*3f);
                Draw.alpha(opacity*edge*(1f-breakup)*(layer==2?.19f:.38f));
                Fill.circle(x+Angles.trnsx(a,d),y+Angles.trnsy(a,d),
                    depth*(.54f-.125f*layer)*(.88f+.12f*curl));
            }
        }
        for(int i=0;i<86;i++){
            long seed=id*401L+i*4L;
            float flow=Mathf.randomSeed(seed,-1f,1f);
            float a=angle+spread*flow+(1f+drift*5f)*Mathf.sin(i+age*.095f);
            float lag=Mathf.randomSeed(seed+1,.08f,1.75f);
            float d=front-depth*lag+breakup*Mathf.randomSeed(seed+2,-12f,6f);
            float scale=Mathf.randomSeed(seed+3,.5f,1.7f);
            float alpha=opacity*(1f-smooth((tail-.12f*scale)*1.25f))*(1f-.45f*flow*flow);
            boolean mist=i%3==0;
            Draw.color(mist?ash:i%2==0?glint:shadow,alpha*(mist?.23f:.68f));
            Fill.circle(x+Angles.trnsx(a,d),y+Angles.trnsy(a,d),
                scale*(mist?2.5f+drift*1.6f:1f-tail*.65f)*(.45f+.55f*open));
        }
        Draw.reset();
    }
}
