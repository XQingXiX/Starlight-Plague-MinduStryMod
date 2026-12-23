package starlight.world.blocks;

import mindustry.gen.Posc;
import mindustry.entities.Units;

public class ShellTurret extends CenteredItemTurret{
    public ShellTurret(String name){
        super(name);
        if(name.endsWith("-shrike")) unitSort = (u,x,y) -> -u.type.speed;
        buildType = ShellBuild::new;
    }

    public class ShellBuild extends CenteredBuild{
        @Override protected void handleBullet(mindustry.gen.Bullet b,float ox,float oy,float angle){
            super.handleBullet(b,ox,oy,angle);
            if(b != null && b.type instanceof GuidedRound && target instanceof mindustry.gen.Unit unit) b.data=unit;
        }

        @Override protected boolean validateTarget(){
            return super.validateTarget() && (minRange <= 0 || target == null || !target.within(this,minRange));
        }

        @Override protected Posc findEnemy(float radius){
            if(minRange <= 0) return super.findEnemy(radius);
            return Units.bestTarget(team,x,y,radius,
                u -> !u.within(this,minRange) && u.isGrounded() && unitFilter.get(u),
                b -> !b.within(this,minRange) && buildingFilter.get(b),unitSort);
        }

        @Override protected void updateShooting(){
            if(minRange <= 0 || !targetPos.within(x,y,minRange)) super.updateShooting();
        }
    }
}
