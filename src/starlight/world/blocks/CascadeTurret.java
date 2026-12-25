package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.pattern.ShootBarrel;
import mindustry.gen.Bullet;
import mindustry.graphics.*;

/** Each triplet of the shoot pattern is both a launch point and a local barrel pivot. */
public class CascadeTurret extends GridTurret{
    private static final Color steel=Color.valueOf("c6d0da"), bore=Color.valueOf("404151"),
        hot=Color.valueOf("ff9848"), bright=Color.valueOf("ffe49a");

    public CascadeTurret(String name){
        super(name);
        buildType = CascadeBuild::new;
    }

    public class CascadeBuild extends GridBuild{
        private final Vec2 aim = new Vec2();
        private final float[] pulse = new float[6];

        @Override public boolean shouldTurn(){
            return queuedBullets == 0 && super.shouldTurn();
        }

        @Override protected void updateShooting(){
            if(queuedBullets == 0) super.updateShooting();
        }

        @Override protected void shoot(BulletType type){
            // Keep one impact disk even if the target disappears during the salvo.
            aim.set(targetPos);
            super.shoot(type);
        }

        @Override protected void handleBullet(Bullet b,float ox,float oy,float angle){
            if(b == null) return;
            float[] ports = ((ShootBarrel)shoot).barrels;
            for(int i=0;i<pulse.length;i++){
                if(ox!=ports[3*i] || oy!=ports[3*i+1]) continue;
                pulse[i]=1f;
                float theta=i*137.508f+id*17f+totalShots*3f;
                float radius=i*7.6f;
                float tx=aim.x+Angles.trnsx(theta,radius), ty=aim.y+Angles.trnsy(theta,radius);
                // Clip each scattered landing point, including delayed shots.
                float distance = dst(tx,ty);
                if(distance > range()){
                    float scale = range()/distance;
                    tx = x+(tx-x)*scale;
                    ty = y+(ty-y)*scale;
                }
                b.aimX=tx;
                b.aimY=ty;
                float speed=b.vel.len();
                b.vel.set(tx-b.x,ty-b.y).setLength(speed);
                b.lifetime=b.dst(tx,ty)/b.vel.len();
                TurretReach.limit(b,x,y,range());
                break;
            }
        }

        @Override public void updateTile(){
            for(int i=0;i<pulse.length;i++) pulse[i]=Math.max(0f,pulse[i]-Time.delta/48f);
            super.updateTile();
        }

        @Override public void draw(){
            super.draw();
            float z=Draw.z(), rot=rotation-90f;
            float[] ports=((ShootBarrel)shoot).barrels;
            Draw.z(Layer.turretHeat+.01f);
            for(int i=0;i<pulse.length;i++){
                float h=pulse[i];
                if(h<=0f) continue;
                float dx=ports[3*i], dy=ports[3*i+1];
                float px=x+Angles.trnsx(rot,dx,dy), py=y+Angles.trnsy(rot,dx,dy);
                // Spent tubes stay dark before the next nose rises into position.
                float age=(1f-h)*48f, flash=Mathf.clamp(1f-age/7f);
                Draw.color(bore);
                Fill.poly(px,py,8,3f,rot+22.5f);
                Draw.color(hot,bright,flash);
                Fill.poly(px,py,8,1.6f*Mathf.clamp((age-31f)/17f)+2.7f*flash,rot+22.5f);
                if(age<18f){
                    float t=age/18f;
                    Draw.color(steel,.42f*(1f-t));
                    for(int j=0;j<6;j++){
                        float angle=60*j+rot+12*i, d=2f+t*(6f+j%3);
                        Fill.circle(px+Angles.trnsx(angle,d),py+Angles.trnsy(angle,d),.8f+1.8f*t);
                    }
                    Draw.color(bright,flash);
                    Lines.stroke(1.1f*flash);
                    Lines.circle(px,py,3f+5f*(1f-flash));
                    Drawf.light(px,py,22f,hot,.7f*flash);
                }
            }
            Draw.reset();
            Draw.z(z);
        }
    }
}
