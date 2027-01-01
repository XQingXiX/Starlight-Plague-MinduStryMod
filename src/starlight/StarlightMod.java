package starlight;

import arc.Events;
import starlight.planet.Mortarian;
import arc.graphics.Color;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.game.EventType.UnitDestroyEvent;
import mindustry.gen.Groups;
import mindustry.gen.Unit;
import mindustry.mod.Mod;
import mindustry.type.StatusEffect;

/**
 * 星辉瘟疫 / Starlight Plague
 * Main mod entry point.
 */
public class StarlightMod extends Mod{
    /** Radius and damage of the nova triggered when a marked enemy dies. */
    public static final float novaRadius = 55f, novaDamage = 35f;
    public static final Color novaColor = Color.valueOf("8fe8ff");

    @Override
    public void loadContent(){
        // Programmatic content must be created here so it is registered with the mod's content prefix.
        StarlightStatus.load();
        StarlightBullets.load();
        AstralUnits.load();
        CoreCraft.register();
        RepairCraft.load();
        var mat = new BlightMat();
        Events.on(mindustry.game.EventType.WaveEvent.class, e -> mat.seedWave());
        Mortarian.load();
        T6Units.load();
        Starcleaver.load();
        // Factory plans are ready here, before ResearchDialog snapshots the first planet.
        Events.on(mindustry.game.EventType.ContentInitEvent.class, e -> {
            StarlightTechTree.load();
            Mortarian.linkResearch();
        });
    }

    @Override
    public void init(){
        starlight.world.blocks.CoreInfection.install();
        starlight.world.blocks.MiasmaCloud.install();
        BlightMat.installSealSync();
        Legendary.install();
        Events.on(mindustry.game.EventType.WorldLoadEvent.class, e -> AstralWaves.applyCampaignLimit());
        Events.on(mindustry.game.EventType.SaveLoadEvent.class, e -> LegacyTanks.migrate());
        Events.on(mindustry.game.EventType.PlayEvent.class, e -> {
            AstralWaves.applyCampaignLimit();
            AstralWaves.install();
        });
        Events.on(mindustry.game.EventType.WaveEvent.class, e -> AstralWaves.install());
        Events.on(mindustry.game.EventType.SaveLoadEvent.class, e -> {
            if(!e.isMap){
                AstralWaves.applyCampaignLimit();
                AstralWaves.install();
            }
        });

        // When a unit afflicted by 星蚀 dies, it releases a starlight nova that hurts and marks nearby allies of the dead unit.
        Events.on(UnitDestroyEvent.class, e -> {
            Unit unit = e.unit;
            StatusEffect mark = StarlightStatus.mark;
            if(unit == null || unit.team == null || mark == null || !unit.hasEffect(mark)){
                return;
            }

            float x = unit.x, y = unit.y;

            if(!Vars.headless){
                Fx.pointShockwave.at(x, y, novaRadius, novaColor);
            }

            // Only the server/singleplayer instance applies gameplay effects.
            if(Vars.net.client()){
                return;
            }

            Groups.unit.intersect(x - novaRadius, y - novaRadius, novaRadius * 2f, novaRadius * 2f, other -> {
                if(other == unit || other.dead() || other.team != unit.team || !other.within(x, y, novaRadius)){
                    return;
                }
                other.damage(novaDamage);
                if(!other.dead()){
                    other.apply(mark, 180f);
                }
            });
        });
    }
}
