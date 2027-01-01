package starlight.world.blocks;

import mindustry.gen.Building;
import starlight.BlightMat;
import starlight.AstralUnits;
import mindustry.world.consumers.ConsumeLiquid;
import mindustry.world.draw.DrawTurret;
import mindustry.world.meta.Stat;
import mindustry.world.meta.Stats;

import static mindustry.Vars.content;

/** A batch of sap pays for a whole cloud. Coolant is handled separately by GridTurret. */
public class MiasmaTurret extends GridTurret{
    public MiasmaTurret(String name){
        super(name);
    }

    @Override public void init(){
        boolean purifying=shootType instanceof PurgeCloud;
        var sap=content.liquid(purifying?"starlight-purge-fluid":"starlight-eclipse-sap");
        if(purifying){
            unitFilter=u->AstralUnits.pollutedModel(u)>=0;
            buildingFilter=BlightMat::canSeal;
        }
        // The reservoir windows display the ammunition, even with a separate coolant supply.
        if(drawer instanceof DrawTurret head)head.liquidDraw=sap;
        consume(new ConsumeLiquid(sap,60f){
            @Override public float efficiency(Building b){
                return b.liquids.get(liquid)>=amount ? 1f : 0f;
            }
            @Override public void trigger(Building b){
                b.liquids.remove(liquid,amount);
            }
            @Override public void display(Stats stats){
                stats.add(Stat.input,liquid,amount,false);
            }
        }.update(false));
        super.init();
    }
}
