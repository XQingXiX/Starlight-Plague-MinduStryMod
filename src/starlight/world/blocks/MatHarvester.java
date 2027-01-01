package starlight.world.blocks;

import arc.Core;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.Time;
import mindustry.game.Gamemode;
import mindustry.game.Team;
import mindustry.ui.Bar;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.Item;
import mindustry.world.*;
import starlight.BlightMat;
import static mindustry.Vars.*;

public class MatHarvester extends Block{
    private static final int reach=20;
    @arc.util.Nullable private Item mass,spore;
    private static final float[] dockX={0f,5.196152f,-5.196152f}, dockY={6f,-3f,-3f};
    private TextureRegion bed,blade;

    public MatHarvester(String name){
        super(name);
        update=solid=hasItems=true;
        buildType=HarvesterBuild::new;
        clipSize=reach*tilesize*2+32;
    }

    @Override public void init(){
        super.init();
        mass=content.item("starlight-fungal-mass");
        spore=content.item("starlight-dormant-spore");
    }
    @Override public void load(){
        super.load();
        bed=Core.atlas.find(name+"-bed");
        blade=Core.atlas.find(name+"-blade");
    }
    @Override public void setBars(){
        super.setBars();
        addBar("harvest",(HarvesterBuild b)->new Bar(b::harvestStatus,()->MycoCrafter.aqua,()->b.clock/60f));
    }
    @Override public boolean outputsItems(){return true;}
    @Override public void drawPlace(int x,int y,int rotation,boolean valid){
        super.drawPlace(x,y,rotation,valid);
        Drawf.dashCircle(x*tilesize,y*tilesize,reach*tilesize,MycoCrafter.aqua);
    }

    public class HarvesterBuild extends Building{
        // Keep the endpoint even if the tile changes, but only cut the original crop.
        private final Tile[] targets=new Tile[3];
        private final Building[] crops=new Building[3];
        private float clock,retry;
        private int flying,cut;

        private boolean valid(Tile t){
            if(t==null || t.build==null)return false;
            if(t.block() instanceof CultivatedMat)return t.team()==team;
            if(!(t.block() instanceof BlightMat) || t.team()==Team.derelict)return false;
            return t.team()!=team || (!state.isCampaign() && state.rules.mode()==Gamemode.sandbox);
        }

        private String harvestStatus(){
            String key=!enabled?"disabled":clock>=30f?"return":
                items.total()>itemCapacity-3?"full":flying==0?"search":efficiency<=0?"power":"active";
            return Core.bundle.get("bar.starlight-harvest-"+key);
        }

        private Tile nearest(){
            Tile best=null;
            int distance=reach*reach+1;
            for(int dx=-reach;dx<=reach;dx++)for(int dy=-reach;dy<=reach;dy++){
                int d=dx*dx+dy*dy;
                if(d>=distance)continue;
                Tile t=tile.nearby(dx,dy);
                if(valid(t) && t!=targets[0] && t!=targets[1] && t!=targets[2]){
                    distance=d;
                    best=t;
                }
            }
            return best;
        }

        private void launch(){
            int count=Math.min(3,(itemCapacity-items.total())/3);
            for(int n=0;n<count;n++){
                Tile t=nearest();
                if(t==null)break;
                // Use the closest free socket to avoid crossing over the hub.
                int dock=-1;
                float best=Float.MAX_VALUE;
                for(int i=0;i<3;i++){
                    if(targets[i]!=null)continue;
                    float d=Mathf.dst2(x+dockX[i],y+dockY[i],t.worldx(),t.worldy());
                    if(d<best){best=d;dock=i;}
                }
                targets[dock]=t;
                crops[dock]=t.build;
                flying++;
            }
        }

        private void strike(){
            int count=0;
            for(int i=0;i<3;i++){
                Tile t=targets[i];
                if(!valid(t) || t.build!=crops[i] || items.total()+3*(count+1)>itemCapacity)continue;
                cut|=1<<i;
                count++;
                if(!net.client())t.removeNet();
            }
            if(count>0 && !net.client()){
                Call.setItem(this,mass,items.get(mass)+2*count);
                Call.setItem(this,spore,items.get(spore)+count);
            }
        }

        private void dock(){
            for(int i=0;i<3;i++){targets[i]=null;crops[i]=null;}
            flying=cut=0;
            clock=0f;
        }

        @Override public boolean acceptItem(Building source,Item item){return false;}
        @Override public boolean shouldConsume(){
            return enabled && flying>0 && !isPayload();
        }
        @Override public void updateTile(){
            if(isPayload()){dock();return;}
            dumpAccumulate();
            if(clock==0f && flying>0){
                for(int i=0;i<3;i++){
                    if(targets[i]!=null && (!valid(targets[i]) || targets[i].build!=crops[i])){
                        dock();
                        break;
                    }
                }
            }
            if(flying==0){
                if(enabled && items.total()<=itemCapacity-3 && (retry-=Time.delta)<=0f){
                    launch();
                    retry=flying==0?30f:0f;
                }
                return;
            }
            float previous=clock;
            // Launched cutters coast home even if power is lost after the cut.
            clock+=clock>=30f?delta():edelta();
            if(previous<30f && clock>=30f)strike();
            if(clock>=60f)dock();
        }

        @Override public void drawSelect(){Drawf.dashCircle(x,y,reach*tilesize,MycoCrafter.aqua);}

        private void drawCutter(int i){
            Tile t=targets[i];
            float ox=x+dockX[i],oy=y+dockY[i];
            if(t==null || clock<=0f){
                Draw.rect(blade,ox,oy,-120f*i);
                return;
            }
            float dx=t.worldx()-ox,dy=t.worldy()-oy;
            // One continuous ellipse: the socket and crop are opposite ends.
            // Evaluate the same path a few ticks earlier to draw a tapered wake.
            float bend=.22f+.035f*i;
            float px=ox,py=oy;
            for(int j=7;j>=0;j--){
                float a=Mathf.clamp((clock-j*.85f)/60f)*Mathf.PI2;
                float along=(1f-Mathf.cos(a))*.5f,across=Mathf.sin(a)*bend;
                float nx=ox+dx*along-dy*across,ny=oy+dy*along+dx*across;
                if(j<7){
                    Draw.color(MycoCrafter.aqua,.68f*(7-j)/7f*Mathf.clamp((60f-clock)/5f));
                    Lines.stroke(.28f*(8-j));
                    Lines.line(px,py,nx,ny,false);
                }
                px=nx;py=ny;
            }
            Lines.stroke(1f);
            Draw.reset();
            float spin=clock*18f-120f*i;
            float size=10f+2f*Mathf.sin(clock*Mathf.pi/60f);
            Draw.color(0f,0f,0f,.32f);
            Draw.rect(blade,px-.75f,py-1f,size,size,spin);
            Draw.reset();
            Draw.rect(blade,px,py,size,size,spin);
            if((cut & (1<<i))!=0 && clock<42f){
                float f=(clock-30f)/12f;
                for(int j=0;j<7;j++){
                    float angle=i*37+j*137f,r=2f+f*(4f+j%3);
                    Draw.color(j%2==0?MycoCrafter.gold:MycoCrafter.aqua,1f-f);
                    Fill.square(t.worldx()+Angles.trnsx(angle,r),t.worldy()+Angles.trnsy(angle,r),
                        (1f-f)*.92f,angle+120f*f);
                }
                Draw.reset();
            }
        }

        @Override public void draw(){
            Draw.rect(bed,x,y);
            float z=Draw.z();
            for(int i=0;i<3;i++){
                Draw.z(targets[i]==null?z:Layer.turret);
                drawCutter(i);
            }
            Draw.z(z);
            drawTeamTop();
        }
    }
}
