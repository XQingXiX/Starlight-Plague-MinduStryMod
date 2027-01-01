package starlight.world.blocks;

import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.entities.Units;
import mindustry.gen.*;
import mindustry.game.Team;
import mindustry.graphics.Drawf;
import mindustry.type.Liquid;
import mindustry.world.*;
import mindustry.world.consumers.ConsumeLiquidFilter;
import starlight.*;
import static mindustry.Vars.*;

public class SporeSprayer extends Block{
    private static final float radius=7*tilesize;
    @arc.util.Nullable private Liquid sap,purge;

    public SporeSprayer(String name){
        super(name);
        update=solid=true;
        buildType=SprayBuild::new;
        clipSize=radius*2+16;
    }
    @Override public void init(){
        sap=content.liquid("starlight-eclipse-sap");
        purge=content.liquid("starlight-purge-fluid");
        consume(new ConsumeLiquidFilter(l->l==sap || l==purge,3f/60f));
        super.init();
    }
    @Override public void drawPlace(int x,int y,int rotation,boolean valid){
        Drawf.dashCircle(x*tilesize+offset,y*tilesize+offset,radius,MycoCrafter.aqua);
    }

    public class SprayBuild extends Building{
        private float clock;
        @Override public boolean acceptLiquid(Building source,Liquid liquid){
            return (liquid==sap || liquid==purge) && (liquids.current()==liquid || liquids.currentAmount()<.05f);
        }
        @Override public void updateTile(){
            if(isPayload() || efficiency<=0)return;
            clock+=edelta();
            if(clock<60f)return;
            clock%=60f;
            if(net.client())return;
            if(liquids.current()==sap){
                Units.nearbyEnemies(team,x,y,radius,u->u.apply(StarlightStatus.mark,120f));
            }else{
                for(int dx=-6;dx<=7;dx++)for(int dy=-6;dy<=7;dy++){
                    Tile t=tile.nearby(dx,dy);
                    if(t==null || t.build==null || t.build.tile!=t || t.team()==team || t.team()==Team.derelict || !within(t.build,radius))continue;
                    if(t.block() instanceof BlightMat || t.block().name.startsWith("starlight-blight-factory-") ||
                        t.block().name.equals("starlight-blight-node")){
                        t.build.applyHealSuppression(100f,MycoCrafter.aqua);
                        if(t.block() instanceof BlightMat)t.build.damagePierce(30f);
                    }
                }
            }
        }
        @Override public void drawSelect(){Drawf.dashCircle(x,y,radius,MycoCrafter.aqua);}
        @Override public void draw(){
            super.draw();
            if(efficiency<=0)return;
            float t=clock/60f;
            Draw.color(liquids.current().color,.48f*(1f-t));
            Draw.rect("circle-shadow",x,y,14f,14f);
            for(int i=0;i<16;i++){
                float a=i*22.5f+20f*t;
                Fill.circle(x+Angles.trnsx(a,radius*t),y+Angles.trnsy(a,radius*t),.85f);
            }
            Draw.reset();
        }
    }
}
