package starlight.world.blocks;

import mindustry.entities.part.DrawPart.PartProgress;
import mindustry.entities.part.RegionPart;
import mindustry.entities.pattern.ShootAlternate;
import mindustry.type.Item;
import mindustry.world.draw.DrawTurret;
import starlight.StarlightBullets;

import static mindustry.Vars.content;

/** Item turret that uses stardust, star alloy and stellar flare ore as ammunition. */
public class StarTurret extends CenteredItemTurret{
    public StarTurret(String name){
        super(name);
        // The head and barrels already include their three-pixel silhouette.
        outlineIcon = false;
        outlineRadius = 0;
        // Ten SVG units between bores, two units per world unit.
        ShootAlternate cycle = new ShootAlternate(5f);
        cycle.barrels = 3;
        shoot = cycle;
        DrawTurret mount = new DrawTurret();
        for(int i = 0; i < cycle.barrels; i++){
            RegionPart barrel = new RegionPart("-barrel");
            barrel.x = (i - 1) * cycle.spread;
            barrel.under = true;
            barrel.outline = false;
            barrel.recoilIndex = i;
            barrel.progress = barrel.heatProgress = PartProgress.recoil;
            barrel.moveY = -1.8f;
            barrel.heatColor = StarlightBullets.GOLD;
            mount.parts.add(barrel);
        }
        drawer = mount;
    }

    @Override
    public void init(){
        if(ammoTypes.isEmpty()){
            Item stardust = content.item("starlight-stardust");
            Item staralloy = content.item("starlight-staralloy");
            Item flareOre = content.item("starlight-stellar-flare-ore");

            if(stardust != null && staralloy != null && flareOre != null){
                ammo(
                    stardust, StarlightBullets.starBolt,
                    staralloy, StarlightBullets.starShell,
                    flareOre, StarlightBullets.flareOrb
                );
                limitRange(6f);
            }
        }

        super.init();
    }
}
