package starlight.world.blocks;

import arc.math.Mathf;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import starlight.AstralUnits;
import starlight.BlightMat;

public class PurgeCloud extends MiasmaCloud{
    private static final float[] chances={.40f,.30f,.10f,.05f,.01f};

    public PurgeCloud(){
        super(60f,7f,true);
    }

    static float chance(int model){
        for(int tier=0;tier<AstralUnits.tiers.length;tier++){
            for(int id:AstralUnits.tiers[tier])if(id==model+1)return chances[tier];
        }
        return 0f;
    }

    @Override protected void contact(Bullet b,float radius){
        // The parent runs this only on the host. Record failures as well as
        // successes for the entire life of this particular cloud.
        Units.nearbyEnemies(b.team,b.x,b.y,radius,u->{
            if(u.team==b.team || u.team==Team.derelict || !u.hittable() || b.collided.contains(u.id))return;
            int model=AstralUnits.pollutedModel(u);
            if(model<0)return;
            b.collided.add(u.id);
            if(Mathf.chance(chance(model))){
                AstralUnits.reclaim(u,model,b.team);
                Fx.heal.at(u.x,u.y,0f,MycoCrafter.aqua);
            }
        });
        BlightMat.sealTouched(b.team,b.x,b.y,radius);
    }
}
