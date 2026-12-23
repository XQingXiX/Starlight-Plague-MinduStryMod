package starlight.world.blocks;

import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Bullet;

public class LanceRound extends BasicBulletType{
    @Override public void handlePierce(Bullet b, float health, float x, float y){
        super.handlePierce(b,health,x,y);
        b.damage *= .7f;
    }
}
