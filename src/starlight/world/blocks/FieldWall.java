package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.geom.Intersector;
import arc.util.Time;
import arc.util.io.*;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.bullet.ContinuousBulletType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.graphics.Layer;
import mindustry.ui.Bar;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.*;

public class FieldWall extends Wall{
    private static final float radius = Vars.tilesize * .7f, capacity = 500f, delay = 900f;
    private static final Color field = Color.valueOf("65edff");

    public FieldWall(String name){
        super(name);
        update = hasPower = conductivePower = true;
        flashHit = true;
        enableDrawStatus = false;
        canOverdrive = false;
        buildType = FieldWallBuild::new;
    }

    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.shieldHealth, capacity);
        stats.add(Stat.regenerationRate, 30f, StatUnit.perSecond);
        stats.add(Stat.cooldownTime, delay / 60f, StatUnit.seconds);
    }

    @Override public void setBars(){
        super.setBars();
        addBar("field", (FieldWallBuild b) -> new Bar(
            () -> Core.bundle.get("stat.shieldhealth") + " " +
                (b.cooldown > 0 ? Mathf.ceil(b.cooldown / 60f) + "s" : Integer.toString(Mathf.ceil(b.shield))),
            () -> b.cooldown > 0 ? Color.orange : field,
            () -> b.cooldown > 0 ? 1f - b.cooldown / delay : b.shield / capacity));
    }

    // Mod attacks that resolve directly without vanilla bullet collisions.
    public static FieldWallBuild firstField(Team team, float x, float y, float ex, float ey){
        FieldWallBuild[] result = {null};
        mindustry.core.World.raycastEachWorld(x, y, ex, ey, (tx, ty) -> {
            if(Vars.world.build(tx, ty) instanceof FieldWallBuild wall && wall.team != team && wall.absorbLasers()){
                result[0] = wall;
                return true;
            }
            return false;
        });
        return result[0];
    }

    public class FieldWallBuild extends WallBuild{
        public float shield = capacity, cooldown;
        private float flash;

        private boolean powered(){
            return enabled && power.status >= .999f;
        }

        @Override public boolean absorbLasers(){
            return powered() && shield > 0;
        }

        void intercept(float amount){
            flash = 1f;
            shield = Math.max(0, shield - Math.max(0, amount));
            if(shield == 0) cooldown = delay;
            Fx.absorb.at(x, y, field);
        }

        @Override public boolean collision(Bullet b){
            if(b.team == team || !absorbLasers()) return super.collision(b);
            intercept(b.type.shieldDamage(b));
            // Stop the rest of this hit list. ContinuousBulletType.applyDamage
            // restores the original damage after each pulse.
            b.damage = 0;
            if(b.isAdded() && !(b.type instanceof ContinuousBulletType)){
                b.hit = true;
                b.absorb();
            }
            return false;
        }

        @Override public void damage(Bullet b, Team source, float amount){
            if(source != team && absorbLasers()) intercept(amount);
            else super.damage(b, source, amount);
        }

        @Override public void updateTile(){
            super.updateTile();
            flash = Math.max(0, flash - Time.delta / 10f);
            if(!powered()) return;
            if(cooldown > 0){
                cooldown = Math.max(0, cooldown - Time.delta);
                if(cooldown > 0) return;
                shield = capacity;
            }
            shield = Math.min(capacity, shield + Time.delta * .5f);
            // Check the path across the overhang as well as the bullet center.
            // Tile raycasts still handle arbitrarily fast direct impacts.
            float reach = radius + 2 * Vars.tilesize;
            Groups.bullet.intersect(x-reach, y-reach, reach*2, reach*2, this::checkShot);
        }

        private void checkShot(Bullet b){
            if(shield <= 0 || b.team == team || !b.isAdded() || b.vel.isZero(.01f)) return;
            if(Math.abs(b.x-x) <= radius && Math.abs(b.y-y) <= radius){
                collision(b);
                return;
            }
            if(b.justSpawned) return;
            float ex = b.x + b.vel.x * Time.delta, ey = b.y + b.vel.y * Time.delta;
            if(!Intersector.intersectSegmentRectangle(b.x, b.y, ex, ey,
                x-radius, y-radius, radius*2, radius*2)) return;
            // A rear wall may update first. Only intercept when no other
            // powered wall stands between the shot and this field.
            float t = Mathf.clamp(((x-b.x)*(ex-b.x) + (y-b.y)*(ey-b.y)) / Mathf.dst2(b.x,b.y,ex,ey));
            var front = firstField(b.team,b.x,b.y,Mathf.lerp(b.x,ex,t),Mathf.lerp(b.y,ey,t));
            if(front == null || front == this) collision(b);
        }

        @Override public void draw(){
            super.draw();
            if(!absorbLasers()) return;
            float z = Draw.z();
            Draw.color(team.color, Color.white, flash);
            if(Vars.renderer.animateShields){
                // The projector shader merges touching silhouettes on Layer.shields.
                Draw.z(Layer.shields + .001f * flash);
                Fill.square(x, y, radius);
            }else{
                Draw.z(Layer.shields);
                drawStaticField();
            }
            Draw.reset();
            Draw.z(z);
        }

        private boolean covered(int dx, int dy){
            return Vars.world.build(tile.x + dx, tile.y + dy) instanceof FieldWallBuild other
                && other.team == team && other.absorbLasers();
        }

        private void drawStaticField(){
            // Each adjacent pair overlaps by 0.4 tiles. Give shared strips
            // and corners one owner so the translucent fill never stacks.
            float inner = Vars.tilesize - radius;
            float band = radius - inner, offset = Vars.tilesize / 2f;
            boolean left = covered(-1,0), right = covered(1,0);
            boolean down = covered(0,-1), up = covered(0,1);
            Draw.alpha(.09f + .08f * flash);
            Fill.square(x, y, inner);
            for(int i=-1; i<=1; i+=2){
                if(i>0 || !left) Fill.rect(x+i*offset,y,band,2*inner);
                if(i>0 || !down) Fill.rect(x,y+i*offset,2*inner,band);
                for(int j=-1; j<=1; j+=2){
                    if((i<0 && left) || (j<0 && (down || covered(i,j)))) continue;
                    Fill.square(x+i*offset,y+j*offset,band/2f);
                }
            }
            Draw.alpha(1f);
            Lines.stroke(.55f);
            for(int i=-1; i<=1; i+=2){
                if(!(i<0 ? left : right)){
                    float low = covered(i,-1) ? inner : radius;
                    float high = covered(i,1) ? inner : radius;
                    Lines.line(x+i*radius,y-low,x+i*radius,y+high);
                }
                if(!(i<0 ? down : up)){
                    float low = covered(-1,i) ? inner : radius;
                    float high = covered(1,i) ? inner : radius;
                    Lines.line(x-low,y+i*radius,x+high,y+i*radius);
                }
            }
        }

        @Override public void write(Writes w){
            super.write(w);
            w.f(shield);
            w.f(cooldown);
        }

        @Override public void read(Reads r, byte revision){
            super.read(r,revision);
            shield = r.f();
            cooldown = r.f();
        }
    }
}
