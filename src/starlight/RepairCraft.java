package starlight;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.ai.UnitCommand;
import mindustry.Vars;
import mindustry.ai.types.MinerAI;
import mindustry.ai.types.RepairAI;
import mindustry.content.UnitTypes;
import mindustry.entities.abilities.ForceFieldAbility;
import mindustry.entities.abilities.RepairFieldAbility;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import mindustry.type.weapons.RepairBeamWeapon;
import mindustry.world.meta.Env;

/** Civilian models stay separate from the combat and infected wave pools. */
public final class RepairCraft{
    public static final UnitType[] line = new UnitType[3];

    static void load(){
        craft(1,56);
        craft(2,80);
        craft(3,108);
    }

    private static void craft(int tier, int pixels){
        boolean miner=tier==1;
        float factor=tier==3?1.5f:1f;
        var u = line[tier-1] = new UnitType("astral-mender-" + tier){
            @Override public void init(){
                // Include mod ores after content loading. MinerAI filters for deposits on this map.
                mineItems=Vars.content.items().select(item -> item.hardness<=mineTier);
                super.init();
            }
        };
        u.constructor=UnitEntity::create;
        u.flying=true;
        u.isEnemy=false;
        u.envDisabled=Env.underwater;
        u.mineTier=UnitTypes.gamma.mineTier;
        u.mineFloor=UnitTypes.gamma.mineFloor;
        u.mineWalls=UnitTypes.gamma.mineWalls;
        // With hardness scaling off, the engine requires 65 progress per item.
        u.mineHardnessScaling=!miner;
        u.mineSpeed=miner?Math.nextUp(65f/15f):3f*factor;
        u.buildSpeed=miner?0f:.5f*factor;
        u.aiController=miner?MinerAI::new:RepairAI::new;
        u.commands=Seq.with(UnitCommand.moveCommand,UnitCommand.mineCommand);
        if(!miner)u.commands.add(UnitCommand.assistCommand,UnitCommand.repairCommand);
        u.defaultCommand=miner?UnitCommand.mineCommand:UnitCommand.repairCommand;
        u.health=miner?120:420*factor;
        u.armor=miner?1:3*factor;
        u.speed=miner?3.45f:3.15f*factor;
        u.accel = .085f;
        u.drag = .05f;
        u.rotateSpeed = 8f - tier;
        u.hitSize = pixels * .18f;
        u.itemCapacity = miner?10:(int)(20*factor);
        u.outlines = false;
        u.range = u.maxRange = miner?u.mineRange:20f*factor*Vars.tilesize;
        u.engineColor = u.trailColor = Color.valueOf("51e5ec");
        u.trailLength = 5 + tier;
        // Match the nozzle and emitter centers in gen_support.py.
        float scale = pixels / 256f;
        u.engineOffset = 23 * scale;
        u.engineSize = 5 * scale;
        u.mineBeamOffset=u.buildBeamOffset=12*scale;
        if(miner)return;

        // Two or three emitters at 30 HP/s give 60 and 90 HP/s respectively.
        beam(u,(tier==2?16:13)*scale,17*scale,30);
        if(tier==3)beam(u,0,12*scale,30);
        u.abilities.add(new RepairFieldAbility(0f,500f/factor,7f*factor*Vars.tilesize,3f*factor));
        if(tier==3)u.abilities.add(new ForceFieldAbility(24f,1f,300f,300f));
    }

    private static void beam(UnitType u, float x, float y, int perSecond){
        var w = new RepairBeamWeapon();
        w.x = x;
        w.y = y;
        w.shootY = 0f;
        w.mirror = x != 0;
        w.alternate = false;
        w.targetUnits = w.targetBuildings = true;
        w.repairSpeed = perSecond / 60f;
        w.beamWidth = .65f + perSecond * .01f;
        w.laserColor = Color.valueOf("7ceba3");
        w.bullet = new BulletType();
        w.bullet.rangeOverride = u.range;
        w.bullet.damage = 0f;
        w.bullet.collidesTeam = true;
        u.weapons.add(w);
    }
}
