package starlight.world.blocks;

import arc.struct.IntSet;
import arc.util.Time;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.gen.Entityc;
import mindustry.gen.Unit;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.Wall;
import starlight.AstralUnits;
import starlight.HelixBolt;

public class InterceptionNet extends Wall{
    public InterceptionNet(String name){
        super(name);
        autotile = true;
        buildType = NetBuild::new;
    }

    private static boolean polluted(Entityc source){
        return source instanceof Unit unit && AstralUnits.isPolluted(unit);
    }

    public class NetBuild extends WallBuild{
        private transient IntSet recentBlasts;

        @Override public void damage(Bullet bullet, Team attacker, float amount){
            // Network-created node projectiles have no owner. Check the projectile itself.
            if(amount>0f && bullet!=null && (bullet.type instanceof HelixBolt ||
                polluted(bullet.owner) || (bullet.shooter!=bullet.owner && polluted(bullet.shooter)))){
                // Vanilla defers splash to the next update. Count a shell only once per wall.
                if(bullet.type!=null && bullet.type.splashDamageRadius>0f && bullet.type.splashDamage>0f){
                    if(recentBlasts==null) recentBlasts=new IntSet();
                    int id=bullet.id;
                    if(!recentBlasts.add(id)) return;
                    Time.run(2f,()->recentBlasts.remove(id));
                }
                // Building.damage divides by the target team's health multiplier.
                amount=Vars.state.rules.blockHealth(team);
            }
            super.damage(bullet,attacker,amount);
        }
    }

    // Instant placement bypasses ConstructBuild's normal material debit.
    @Override public void placeBegan(Tile tile, Block previous, Unit builder){
        super.placeBegan(tile, previous, builder);
        if(Vars.net.client() || builder == null || Vars.state.rules.infiniteResources
            || builder.team.rules().infiniteResources) return;
        var core = builder.team.core();
        if(core != null) core.items.remove(requirements[0].item, 1);
    }
}
