package starlight;

import arc.util.Log;
import arc.util.Reflect;
import arc.struct.Seq;
import mindustry.entities.units.StatusEntry;
import mindustry.Vars;
import mindustry.gen.Groups;
import mindustry.gen.MechUnit;
import mindustry.gen.Payloadc;
import mindustry.gen.Unit;
import mindustry.type.unit.TankUnitType;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.payloads.UnitPayload;

/** Old saves select MechUnit by entity ID before reading the actual unit type. */
final class LegacyTanks{
    private static boolean legacy(Unit u){
        if(!(u instanceof MechUnit) || !(u.type instanceof TankUnitType)) return false;
        for(var type : AstralUnits.line) if(type == u.type) return true;
        return false;
    }

    static void migrate(){
        if(Vars.net.client()) return;
        int count = 0;
        for(Unit old : Groups.unit.copy()){
            if(old instanceof Payloadc carrier){
                for(Payload p : carrier.payloads()) migratePayload(p);
            }
            if(!legacy(old)){
                migrateBlight(old);
                continue;
            }
            Unit tank = convert(old);
            var controller = old.controller();
            old.remove();
            migrateBlight(tank);
            tank.add();
            tank.controller(controller);
            count++;
        }
        Groups.build.each(b -> migratePayload(b.getPayload()));
        if(count > 0) Log.info("[starlight] Migrated @ legacy tank chassis.", count);
    }

    private static void migratePayload(Payload p){
        if(p instanceof UnitPayload cargo){
            if(legacy(cargo.unit)) cargo.unit = convert(cargo.unit);
            migrateBlight(cargo.unit);
        }
    }

    // Old nests marked regular units with an indefinite status. Keep their health fraction.
    private static void migrateBlight(Unit unit){
        if(unit.getDuration(StarlightStatus.pollution) < Float.MAX_VALUE/2f) return;
        var type = AstralUnits.infectedType(unit.type);
        if(type == null) return;
        unit.health *= .5f;
        unit.shield *= .5f;
        unit.abilities = new mindustry.entities.abilities.Ability[0];
        unit.setType(type);
        unit.setupWeapons(type);
    }

    private static Unit convert(Unit old){
        Unit tank = old.type.create(old.team);
        tank.id = old.id;
        tank.set(old.x, old.y);
        tank.rotation = old.rotation;
        tank.vel.set(old.vel);
        tank.elevation = old.elevation;
        tank.health = old.health;
        tank.shield = old.shield;
        tank.flag = old.flag;
        tank.spawnedByCore = old.spawnedByCore;
        tank.stack = old.stack;
        tank.mineTile = old.mineTile;
        tank.plans = old.plans;
        tank.updateBuilding = old.updateBuilding;
        tank.isShooting = old.isShooting;
        tank.aimX = old.aimX;
        tank.aimY = old.aimY;
        tank.mounts = old.mounts;
        tank.abilities = old.abilities;
        // Vanilla has no statuses() accessor. Transfer complete entries including dynamic multipliers.
        Seq<StatusEntry> previous = Reflect.get(MechUnit.class, old, "statuses");
        Seq<StatusEntry> restored = Reflect.get(mindustry.gen.TankUnit.class, tank, "statuses");
        restored.addAll(previous);
        previous.clear();
        tank.updateLastPosition();
        return tank;
    }
}
