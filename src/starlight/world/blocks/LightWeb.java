package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.Intersector;
import arc.struct.Seq;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.world.blocks.defense.turrets.Turret.TurretBuild;

import static mindustry.Vars.*;

/** The same segments are used for rendering and for each cutting pulse. */
public class LightWeb extends BulletType{
    private static final float reach=240f, link=80f;
    private static final Color blue=Color.valueOf("5dcdf8"), gold=Color.valueOf("ffd486");

    public LightWeb(){
        super(.001f,42f);
        lifetime=84f;
        rangeOverride=reach;
        drawSize=540f;
        collides=collidesTiles=keepVelocity=hittable=reflectable=absorbable=false;
        shootEffect=smokeEffect=hitEffect=despawnEffect=Fx.none;
    }

    private static class Web{
        final Seq<Teamc> nodes=new Seq<>(5);
        final Seq<Healthc> victims=new Seq<>();
        float x,y,next;

        boolean valid(Teamc t,Bullet b){
            return t!=null && t.team()!=Team.derelict && t.team()!=b.team &&
                t instanceof Healthc h && h.isValid() && t.within(x,y,reach) &&
                (!(t instanceof Unit u) || u.targetable(b.team));
        }

        void acquire(Bullet b){
            Teamc first=nodes.firstOpt();
            nodes.clear();
            if(!valid(first,b)){
                first=Units.closestTarget(b.team,b.aimX,b.aimY,link,u->valid(u,b),a->valid(a,b));
            }
            if(first==null)return;
            nodes.add(first);
            Units.nearbyEnemies(b.team,first.x(),first.y(),link,u->{
                if(nodes.size<5 && valid(u,b) && !nodes.contains(u,true))nodes.add(u);
            });
            if(nodes.size<5)indexer.allBuildings(first.x(),first.y(),link,a->{
                if(nodes.size<5 && valid(a,b) && !nodes.contains(a,true))nodes.add(a);
            });
        }

        void strands(Bullet b,boolean draw){
            if(nodes.isEmpty())return;
            Teamc first=nodes.first();
            segment(b,b,first,draw);
            for(int i=1;i<nodes.size;i++){
                var n=nodes.get(i);
                segment(b,first,n,draw);
                if(i>1 && n.within(nodes.get(i-1),link))segment(b,nodes.get(i-1),n,draw);
            }
        }

        void segment(Bullet b,Posc from,Posc to,boolean draw){
            float ax=from.x(),ay=from.y(),bx=to.x(),by=to.y();
            if(draw){
                float glow=.5f+.5f*Mathf.cos(b.time*Mathf.pi/6f);
                Draw.color(blue,.26f);
                Lines.stroke(2.6f+glow);
                Lines.line(ax,ay,bx,by);
                Draw.color(blue,Color.white,.42f+.55f*glow);
                Lines.stroke(.65f+.35f*glow);
                Lines.line(ax,ay,bx,by);
                if(from==b){
                    // Two fine filaments cross around the main cutting thread.
                    float dx=bx-ax,dy=by-ay,len=Math.max(1f,Mathf.len(dx,dy));
                    Lines.stroke(.45f);
                    for(int side:Mathf.signs){
                        float px=ax,py=ay;
                        Draw.color(side==1?gold:blue,.84f);
                        for(int k=1;k<=24;k++){
                            float along=k/24f, bend=side*2.4f*Mathf.sin(along*Mathf.pi)*Mathf.sin(k*.72f-b.time*.19f);
                            float nx=ax+dx*along-dy/len*bend,ny=ay+dy*along+dx/len*bend;
                            Lines.line(px,py,nx,ny,false);
                            px=nx;py=ny;
                        }
                    }
                }
                Draw.color(gold);
                float t=(b.time%12f)/12f;
                Fill.square(Mathf.lerp(ax,bx,t),Mathf.lerp(ay,by,t),1.1f,45f);
                return;
            }
            float mx=(ax+bx)/2f,my=(ay+by)/2f,r=Mathf.dst(ax,ay,bx,by)/2f+2f;
            Units.nearbyEnemies(b.team,mx,my,r,u->{
                if(valid(u,b) && Intersector.distanceSegmentPoint(ax,ay,bx,by,u.x,u.y)<=u.hitSize/2f+1f)victims.addUnique(u);
            });
            indexer.allBuildings(mx,my,r,a->{
                if(valid(a,b) && Intersector.distanceSegmentPoint(ax,ay,bx,by,a.x,a.y)<=a.hitSize()/2f+1f)victims.addUnique(a);
            });
        }
    }

    @Override public void init(Bullet b){
        super.init(b);
        b.vel.setZero();
        Web w=new Web();
        w.x=b.x;w.y=b.y;
        if(b.owner instanceof TurretBuild gun){
            w.x=gun.x;w.y=gun.y;
            if(gun.target instanceof Teamc t && w.valid(t,b))w.nodes.add(t);
        }
        b.data=w;
    }

    @Override public void update(Bullet b){
        Web w=(Web)b.data;
        if(b.owner instanceof TurretBuild gun){
            if(!gun.isValid() || gun.team!=b.team){b.remove();return;}
            b.set(gun.x+Angles.trnsx(gun.rotation,11f),gun.y+Angles.trnsy(gun.rotation,11f));
        }
        if(b.time<w.next)return;
        w.next+=12f;
        w.acquire(b);
        if(net.client())return;
        w.victims.clear();
        w.strands(b,false);
        for(Healthc h:w.victims){
            if(h instanceof Building a)a.damage(b,b.team,b.damage);
            else h.damage(b.damage);
        }
    }

    @Override public void draw(Bullet b){
        Web w=(Web)b.data;
        w.strands(b,true);
        for(Teamc n:w.nodes){
            Draw.color(gold);
            Fill.square(n.x(),n.y(),1.9f,45f);
            Draw.color(Color.white);
            Fill.square(n.x(),n.y(),1f,45f);
        }
        Lines.stroke(1f);
        Draw.reset();
    }
}
