package starlight.world.blocks;

import arc.math.*;
import arc.struct.Seq;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.*;

/** A single inventory payment feeds the entire volley, including mixed ammunition. */
public class GridTurret extends CenteredPowerTurret{
    private final boolean split;

    public GridTurret(String name){
        super(name);
        split = name.endsWith("-arbalest");
        boolean rail = name.endsWith("-daybreak");
        if(rail) unitSort = (u,x,y) -> -u.armor*10000f-u.dst(x,y);
        if(name.endsWith("-skyveil")) unitSort = (u,x,y) ->
            (u.type.name.endsWith("-astral-8") || u.type.name.endsWith("-astral-10") ? -1000 : 0) - u.type.speed;
        buildType = GridBuild::new;
    }

    public class GridBuild extends PowerTurretBuild{
        private final Seq<Unit> locks = new Seq<>();
        private int index;

        @Override public boolean hasAmmo(){ return canConsume(); }

        @Override public BulletType useAmmo(){
            if(!cheating()) consume();
            return shootType;
        }

        private boolean inReach(Posc pos){
            return TurretReach.contains(this,pos.getX(),pos.getY());
        }

        @Override protected Posc findEnemy(float radius){
            if(minRange <= 0) return super.findEnemy(radius);
            return Units.bestTarget(team,x,y,radius,
                u -> u.checkTarget(targetAir,targetGround) && inReach(u) && !u.within(this,minRange) && unitFilter.get(u),
                b -> inReach(b) && !b.within(this,minRange) && buildingFilter.get(b),unitSort);
        }

        @Override protected boolean validateTarget(){
            return super.validateTarget() && (target == null || inReach(target)) && (minRange <= 0 || target == null || !target.within(this,minRange));
        }

        @Override protected void updateShooting(){
            if(!canConsume() || (minRange > 0 && targetPos.within(x,y,minRange))) return;
            if(!TurretReach.contains(this,targetPos.x,targetPos.y)) return;
            super.updateShooting();
        }

        @Override protected void shoot(BulletType type){
            index = 0;
            if(split){
                locks.clear();
                Units.nearbyEnemies(team,x,y,range(),u -> {
                    if(inReach(u) && u.isFlying() && u.targetable(team) && !u.dead) locks.add(u);
                });
                locks.sort(u -> u.dst2(x,y));
            }
            super.shoot(type);
            locks.clear();
        }

        @Override protected void handleBullet(Bullet b,float ox,float oy,float angle){
            if(b == null) return;
            if(b.type instanceof GuidedRound){
                if(split && locks.any()) b.data = locks.get(index % locks.size);
                else if(target instanceof Unit u) b.data = u;
                if(b.data instanceof Unit u) b.vel.setAngle(b.angleTo(u)+angle);
            }
            TurretReach.limit(b,x,y,range());
            index++;
        }
    }
}
