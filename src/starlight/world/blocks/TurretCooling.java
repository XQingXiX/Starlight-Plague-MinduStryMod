package starlight.world.blocks;

import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.defense.turrets.ReloadTurret;
import mindustry.world.consumers.ConsumeCoolant;
import mindustry.world.consumers.ConsumeLiquid;

/** Native reload cooling, with a protected supply for turrets that also burn Lumina. */
final class TurretCooling extends ConsumeCoolant{
    private final Liquid fuel;
    private final float reserve;

    static void install(ReloadTurret turret){
        if(turret.coolant != null || turret.findConsumer(c -> c instanceof ConsumeCoolant) != null) return;
        ConsumeLiquid input = turret.findConsumer(c -> c instanceof ConsumeLiquid && !c.optional);
        ConsumeCoolant cooler = input == null ? new ConsumeCoolant(.1f) :
            new TurretCooling(input.liquid, input.amount * (input.update ? turret.reload : 1f));
        cooler.maxTemp = .55f;
        turret.coolant = cooler;
    }

    private TurretCooling(Liquid fuel, float reserve){
        super(.1f);
        this.fuel = fuel;
        this.reserve = reserve;
    }

    @Override public Liquid getConsumed(Building build){
        // A pipe may have just delivered fuel. Prefer a dedicated coolant even then.
        for(var liquid : Vars.content.liquids()){
            if(liquid != fuel && build.liquids.get(liquid) > 0f && filter.get(liquid)) return liquid;
        }
        // Only offer a complete cooling step above one unboosted reload's fuel.
        return build.liquids.get(fuel) >= reserve + amount * build.edelta() && filter.get(fuel) ? fuel : null;
    }
}
