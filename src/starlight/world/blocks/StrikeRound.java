package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.Vec2;
import arc.struct.Seq;
import mindustry.entities.*;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.*;
import mindustry.graphics.Layer;
import mindustry.graphics.Drawf;
import mindustry.world.blocks.defense.turrets.Turret.TurretBuild;

/** Instant arcs, thermal cone, single-target rail and the delayed solar impact. */
public class StrikeRound extends BulletType{
    private static final float jumpRange=20f*mindustry.Vars.tilesize;
    private static final Effect link = new Effect(12f,850f,e -> {
        if(!(e.data instanceof Vec2 end)) return;
        float px=e.x, py=e.y;
        int steps=8;
        for(int i=1;i<=steps;i++){
            float t=i/(float)steps;
            float dx=Mathf.lerp(e.x,end.x,t)+(i==steps?0:Mathf.randomSeedRange(e.id+i,4f));
            float dy=Mathf.lerp(e.y,end.y,t)+(i==steps?0:Mathf.randomSeedRange(e.id-i,4f));
            Draw.color(e.color);
            Lines.stroke(e.fout()*2.6f);
            Lines.line(px,py,dx,dy);
            Draw.color(Color.white);
            Lines.stroke(e.fout()*1.1f);
            Lines.line(px,py,dx,dy);
            px=dx; py=dy;
        }
    });

    // A missed first strike is visual only. All forks share the flash's lifetime.
    private static final Effect discharge=new Effect(15f,680f,e -> {
        if(!(e.data instanceof Vec2 end)) return;
        float dx=end.x-e.x,dy=end.y-e.y,len=Mathf.len(dx,dy);
        if(len<.01f) return;
        float nx=-dy/len,ny=dx/len;
        boolean heavy=e.rotation>1f;
        float flash=e.fout()*(.76f+.24f*Mathf.cos(e.time*1.25f));
        int steps=Mathf.clamp(Mathf.ceil(len/12f),5,28);
        int spacing=heavy?3:4;
        float px=e.x,py=e.y;
        for(int i=1;i<=steps;i++){
            long seed=e.id*103L+i;
            float t=(float)i/steps;
            float offset=i==steps?0:Mathf.randomSeedRange(seed,Math.min(heavy?8f:5f,len*.08f));
            float x=e.x+dx*t+nx*offset,y=e.y+dy*t+ny*offset;
            boltSegment(px,py,x,y,e.color,flash,e.rotation*(1.15f-.4f*t));
            if(i%spacing==2 && i<steps){
                float side=(i/spacing%2==0?1f:-1f);
                float angle=Angles.angle(dx,dy)+side*Mathf.randomSeed(seed+43,26f,59f);
                float reach=Math.min(len*(1f-t)*.88f,Mathf.randomSeed(seed+79,.15f,.29f)*len);
                float sx=x,sy=y;
                for(int j=1;j<=4;j++){
                    float a=angle+Mathf.randomSeedRange(seed+137*j,23f);
                    float ex=sx+Angles.trnsx(a,reach*.25f),ey=sy+Angles.trnsy(a,reach*.25f);
                    boltSegment(sx,sy,ex,ey,e.color,flash*e.fout(),e.rotation*(.8f-.13f*j));
                    if(heavy && j==2){
                        float fork=a-side*64;
                        boltSegment(ex,ey,ex+Angles.trnsx(fork,reach*.32f),ey+Angles.trnsy(fork,reach*.32f),
                            e.color,flash*e.fout(),.45f);
                    }
                    sx=ex;sy=ey;
                }
            }
            px=x;py=y;
        }
        Draw.color(e.color,flash);
        for(int i=0;i<7;i++){
            float a=Mathf.randomSeed(e.id+i,0f,360f),d=e.finpow()*e.rotation*Mathf.randomSeed(e.id-i,4f,13f);
            Lines.stroke(e.fout()*e.rotation);
            Lines.lineAngle(end.x+Angles.trnsx(a,d),end.y+Angles.trnsy(a,d),a,4f*e.fout());
        }
        Draw.color(Color.white,flash);
        Fill.circle(end.x,end.y,e.rotation*2.4f*e.fout());
        Draw.reset();
    });

    private static void boltSegment(float x,float y,float ex,float ey,Color color,float intensity,float scale){
        Draw.color(color,.2f*intensity);
        Lines.stroke(5f*scale);
        Lines.line(x,y,ex,ey);
        Draw.color(color,intensity);
        Lines.stroke(2.5f*scale);
        Lines.line(x,y,ex,ey);
        Draw.color(Color.white,intensity);
        Lines.stroke(scale);
        Lines.line(x,y,ex,ey);
    }

    private static final Effect jet = new Effect(10,450,e -> {
        Draw.color(e.color,Color.white,e.fout()*.5f);
        for(int i=-4;i<=4;i++){
            float a=e.rotation+i*2;
            float len=(Float)e.data*(1f-Math.abs(i)*.075f)*e.fin();
            Lines.stroke(4*e.fout());
            Lines.lineAngle(e.x+Angles.trnsx(a,len),e.y+Angles.trnsy(a,len),a,24*e.fout());
        }
    });

    @Override public void init(Bullet b){
        super.init(b);
        if(!(b.owner instanceof TurretBuild gun)) return;
        String name=gun.block.name;
        boolean solar=name.endsWith("-sundrop"), rail=name.endsWith("-daybreak");
        if(!TurretReach.contains(gun,b.aimX,b.aimY)){
            // init runs before Bullet.add finishes. Expire without a despawn explosion.
            b.hit=true;
            b.lifetime=0f;
            return;
        }
        if(solar){
            b.set(b.aimX,b.aimY);
            return;
        }
        if(name.endsWith("-meltwave")){
            sweep(gun,b);
            return;
        }
        // Keep a beam even if the target left the search radius before firing.
        if(rail) b.data=new Vec2(b.aimX,b.aimY);
        int count=rail?1:name.endsWith("-fluxstorm")?11:6;
        float px=b.x,py=b.y;
        Seq<Teamc> struck=new Seq<>(count);
        for(int i=0;i<count;i++){
            float cx=i==0?b.aimX:px, cy=i==0?b.aimY:py;
            boolean jump=i>0;
            // Widen the index query slightly to include centers exactly on the circle.
            float radius=jump?jumpRange+1f:10f;
            Teamc next=Units.closestTarget(b.team,cx,cy,radius,
                u -> u.checkTarget(collidesAir,collidesGround) && !struck.contains(u,true) &&
                    (jump ? Mathf.dst2(cx,cy,u.x,u.y)<=jumpRange*jumpRange : inside(gun,u)),
                t -> !struck.contains(t,true) &&
                    (jump ? Mathf.dst2(cx,cy,t.x,t.y)<=jumpRange*jumpRange : inside(gun,t)));
            var field=FieldWall.firstField(b.team,px,py,next==null?cx:next.getX(),next==null?cy:next.getY());
            if(field!=null){
                if(rail) ((Vec2)b.data).set(field.x,field.y);
                else link.at(px,py,1,hitColor,new Vec2(field.x,field.y));
                field.intercept(shieldDamage(b)/(1<<i));
                break;
            }
            if(!(next instanceof Healthc victim)){
                if(!jump && !rail){
                    discharge.at(px,py,name.endsWith("-fluxstorm")?1.55f:1f,hitColor,new Vec2(b.aimX,b.aimY));
                }
                break;
            }
            struck.add(next);
            if(rail) ((Vec2)b.data).set(next.getX(),next.getY());
            else link.at(px,py,1,hitColor,new Vec2(next.getX(),next.getY()));
            px=next.getX(); py=next.getY();
            hitEffect.at(px,py,0,hitColor);
            float amount=b.damage/(1<<i);
            if(next instanceof Building building) building.damage(b,b.team,amount);
            else victim.damage(amount);
        }
    }

    private void sweep(TurretBuild gun,Bullet b){
        jet.at(b.x,b.y,gun.rotation,hitColor,Float.valueOf(gun.range()-gun.dst(b)));
        // Collect once before applying damage, as deaths may change the spatial index.
        Seq<Healthc> targets=new Seq<>();
        float radius=gun.range()+1f;
        Units.nearbyEnemies(b.team,gun.x,gun.y,radius,u -> {
            if(u.isValid() && u.isGrounded() && u.targetable(b.team) && inJet(gun,u)) targets.add(u);
        });
        Units.nearbyBuildings(gun.x,gun.y,radius,t -> {
            if(t.team!=b.team && t.block.targetable && t.isValid() && inJet(gun,t)) targets.add(t);
        });
        // Resolve all lines of sight before damaging a shield, so a breaking
        // field still stops this pulse and is charged only once.
        Seq<FieldWall.FieldWallBuild> blockers=new Seq<>();
        targets.removeAll(target -> {
            var field=FieldWall.firstField(b.team,b.x,b.y,target.getX(),target.getY());
            if(field==null) return false;
            blockers.addUnique(field);
            return true;
        });
        for(var field:blockers) field.intercept(shieldDamage(b));
        for(var target:targets){
            hitEffect.at(target.getX(),target.getY(),0,hitColor);
            if(target instanceof Building building) building.damage(b,b.team,b.damage);
            else target.damage(b.damage);
        }
    }

    private boolean inJet(TurretBuild gun,Posc target){
        return TurretReach.contains(gun,target.getX(),target.getY()) && Angles.within(gun.rotation,gun.angleTo(target),9f);
    }

    private boolean inside(TurretBuild gun, Posc target){
        if(!TurretReach.contains(gun,target.getX(),target.getY())) return false;
        return gun.minRange()<=0 || !target.within(gun,gun.minRange());
    }

    private static final Color fire=Color.valueOf("ff733d"), gold=Color.valueOf("ffda73");
    private static final Effect solarBurst=new Effect(58,320,e -> {
        float out=e.fout(), wave=Interp.pow3Out.apply(e.fin());
        Draw.color(fire,gold,out);
        Draw.alpha(out*.28f);
        Fill.circle(e.x,e.y,64*wave);
        Draw.alpha(out);
        Lines.stroke(5*out*out);
        Lines.circle(e.x,e.y,88*wave);
        Lines.stroke(2*out);
        Lines.circle(e.x,e.y,56*wave);
        for(int i=0;i<32;i++){
            float a=i*11.25f+Mathf.randomSeedRange(e.id+i,5);
            float r=wave*(68+Mathf.randomSeedRange(e.id-i,32));
            Draw.color(fire,gold,i%3*.47f);
            Draw.alpha(out);
            float x=e.x+Angles.trnsx(a,r),y=e.y+Angles.trnsy(a,r)-14*e.fin()*e.fin();
            Drawf.tri(x,y,(3+i%4)*out,(12+i%7*4)*out,a+180);
            Fill.circle(x,y,2.2f*out);
        }
        float flash=Mathf.clamp(1-e.time/24f);
        Draw.color(gold,Color.white,flash);
        for(int i=0;i<8;i++) Drawf.tri(e.x,e.y,18*flash,(i%2==0?99:52)*flash,45*i);
        Fill.circle(e.x,e.y,36*flash);
        Drawf.light(e.x,e.y,154,gold,out);
    });

    @Override public void despawned(Bullet b){
        super.despawned(b);
        if(splashDamageRadius>0) solarBurst.at(b.x,b.y);
    }

    private void beam(Bullet b, Vec2 end){
        float out=b.fout(), angle=b.angleTo(end);
        Draw.color(hitColor);
        Draw.alpha(.26f*out);
        Lines.stroke(15*out);
        Lines.line(b.x,b.y,end.x,end.y);
        Draw.alpha(out);
        Lines.stroke(7*out);
        Lines.line(b.x,b.y,end.x,end.y);
        for(int i=0;i<4;i++){
            Drawf.tri(b.x,b.y,9*out,23*out,angle+i*90);
            Drawf.tri(end.x,end.y,7*out,19*out,angle+45+i*90);
        }
        Lines.stroke(2*out);
        Lines.circle(end.x,end.y,23*b.finpow());
        Draw.color(Color.white);
        Lines.stroke(3*out);
        Lines.line(b.x,b.y,end.x,end.y);
        Fill.circle(b.x,b.y,6*out);
        Fill.circle(end.x,end.y,7*out);
        Drawf.light(b.x,b.y,end.x,end.y,28,hitColor,.7f*out);
    }

    // Keep the explosion anchored at the warning circle. Only the visual follows the arc.
    private void solar(Bullet b){
        float t=b.fin(), height=142+.16f*Mathf.dst(b.originX,b.originY,b.x,b.y);
        Draw.color(hitColor,Color.white,t);
        Lines.stroke(1.6f);
        Lines.circle(b.x,b.y,splashDamageRadius);
        Lines.circle(b.x,b.y,splashDamageRadius*b.fout());
        for(int i=0;i<4;i++){
            float a=i*90f+90f*t;
            Lines.lineAngle(b.x+Angles.trnsx(a,47),b.y+Angles.trnsy(a,47),a,14);
        }
        Fill.circle(b.x,b.y,3+b.finpow()*7);
        float launch=Mathf.clamp(1-b.time/22);
        Lines.stroke(3*launch);
        Lines.circle(b.originX,b.originY,24*(1-launch));
        float x=b.originX,y=b.originY;
        for(int i=20;i>=0;i--){
            float u=Math.max(0,t-i*.009f), f=Interp.smooth.apply(u);
            float nx=Mathf.lerp(b.originX,b.x,f), ny=Mathf.lerp(b.originY,b.y,f)+4*height*u*(1-u);
            float k=1-i/21f;
            if(i<20 && u>0){
                Draw.color(fire,gold,k*k);
                Draw.alpha(k*.82f);
                Lines.stroke(19*k);
                Lines.line(x,y,nx,ny);
                Draw.color(Color.white);
                Lines.stroke(6*k*k);
                Lines.line(x,y,nx,ny);
            }
            x=nx; y=ny;
        }
        float r=7+5*Mathf.sin(t*Mathf.pi)+6*t*t;
        Draw.color(fire);
        Draw.alpha(.32f);
        Fill.circle(x,y,r*1.6f);
        Draw.color(gold);
        Fill.circle(x,y,r);
        for(int i=0;i<8;i++) Drawf.tri(x,y,r*.75f,r*(i%2==0?1.65f:1.25f),45*i+t*270);
        Draw.color(Color.white);
        Fill.circle(x,y,r*.72f);
        Drawf.light(x,y,65,gold,.85f);
    }

    @Override public void draw(Bullet b){
        if(b.hit) return;
        Draw.z(Layer.effect);
        if(splashDamageRadius>0) solar(b);
        else if(b.data instanceof Vec2 end) beam(b,end);
        Draw.reset();
    }
}
