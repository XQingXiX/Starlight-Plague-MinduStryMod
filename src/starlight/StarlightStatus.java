package starlight;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.type.StatusEffect;

/** Status effects added by the mod. Created programmatically so bullets can reference them directly. */
public class StarlightStatus{
    public static final Color MARK_COLOR = Color.valueOf("8fe8ff");
    /** 星蚀: marks an enemy, slowing it and dealing armor-piercing damage over time. Marked enemies explode on death. */
    public static StatusEffect mark, pollution, armorBreak;

    public static void load(){
        new StatusEffect("rime-slow"){{ speedMultiplier = .80f; color = Color.valueOf("84ebff"); }};
        new StatusEffect("dust-slow"){{ speedMultiplier = .80f; color = Color.valueOf("c1c1ce"); }};
        mark = new StatusEffect("mark"){{
            color = MARK_COLOR;
            effect = Fx.hitSquaresColor;
            effectChance = 0.06f;
            applyEffect = Fx.hitLaserBlast;
            applyColor = MARK_COLOR;
            speedMultiplier = 0.82f;
            reloadMultiplier = 0.9f;
            intervalDamageTime = 60f;
            intervalDamage = 8f;
            intervalDamagePierce = true;
            outline = true;
            show = true;
        }};
        // Temporary contamination on a normal chassis must not stack with factory variant stats.
        pollution = new StatusEffect("pollution"){
            {
                color = Color.valueOf("a06890");
                effect = Fx.none;
                show = true;
            }
            @Override public void update(mindustry.gen.Unit unit, mindustry.entities.units.StatusEntry entry){
                super.update(unit,entry);
                if(AstralUnits.infectedType(unit.type)==null) return;
                unit.speedMultiplier *= .5f;
                unit.healthMultiplier *= .5f;
                unit.damageMultiplier *= .5f;
                unit.reloadMultiplier *= .5f;
                unit.armorOverride = unit.armor*.5f;
            }
        };
        armorBreak = new StatusEffect("armor-break"){
            {
                color = Color.valueOf("55efe4");
                show = true;
            }
            @Override public void update(mindustry.gen.Unit unit, mindustry.entities.units.StatusEntry entry){
                super.update(unit,entry);
                float reduced = unit.armor * .75f;
                unit.armorOverride = unit.armorOverride < 0 ? reduced : Math.min(reduced,unit.armorOverride);
            }
        };
    }
}
