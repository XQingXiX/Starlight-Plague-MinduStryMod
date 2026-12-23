package starlight.world.blocks;

import mindustry.graphics.MultiPacker;
import mindustry.world.blocks.defense.turrets.PowerTurret;

/** Fit oversized focusing rails and wings inside the menu icon without changing the live pivot. */
public class CenteredPowerTurret extends PowerTurret{
    public CenteredPowerTurret(String name){
        super(name);
    }

    @Override public void init(){
        TurretCooling.install(this);
        super.init();
    }

    @Override public void createIcons(MultiPacker packer){
        CenteredItemTurret.packIcon(packer, name, icons());
    }
}
