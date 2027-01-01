package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.Time;
import mindustry.world.consumers.ConsumeItems;

import mindustry.graphics.Drawf;
import mindustry.world.*;
import mindustry.world.blocks.production.GenericCrafter;

import static mindustry.Vars.*;

public class MycoCrafter extends GenericCrafter{
    private final String kind;
    private TextureRegion bed,tool,amber,azure,glass,pulp,sap,tray,stop,injector,spore,gel,petal;
    @arc.util.Nullable private ConsumeItems nutrients;
    @arc.util.Nullable private Block crop;
    static final Color violet=Color.valueOf("915585"), gold=Color.valueOf("ffc56e"),
        aqua=Color.valueOf("67eeec"), dark=Color.valueOf("422b53");

    public MycoCrafter(String name){
        super(name);
        kind=name.replace("starlight-","");
        buildType=MycoBuild::new;
    }

    @Override public void init(){
        super.init();
        if(kind.equals("tissue-vat")){
            for(var consumer:consumers)if(consumer instanceof ConsumeItems in)nutrients=in;
        }
        if(kind.equals("culture-bed"))crop=content.block("starlight-cultivated-mat");
    }

    @Override public void load(){
        super.load();
        bed=Core.atlas.find(name+"-bed");
        tool=Core.atlas.find(name+"-tool");
        if(nutrients!=null || kind.equals("sap-extractor"))glass=Core.atlas.find(name+"-glass");
        if(kind.equals("sap-extractor")){
            pulp=Core.atlas.find(name+"-pulp");
            sap=Core.atlas.find(name+"-sap");
            tray=Core.atlas.find(name+"-tray");
            stop=Core.atlas.find(name+"-stop");
        }
        if(kind.equals("culture-bed")){
            glass=Core.atlas.find(name+"-glass");
            petal=Core.atlas.find(name+"-petal");
        }
        if(kind.equals("purge-mixer")){
            glass=Core.atlas.find(name+"-glass");
            injector=Core.atlas.find(name+"-injector");
            spore=content.item("starlight-dormant-spore").fullIcon;
            gel=content.item("starlight-lumen-gel").fullIcon;
        }
        if(nutrients!=null){
            amber=Core.atlas.find(name+"-amber");
            azure=Core.atlas.find(name+"-azure");
        }
    }

    @Override public void drawPlace(int x,int y,int rotation,boolean valid){
        super.drawPlace(x,y,rotation,valid);
        if(crop!=null)Drawf.dashSquare(aqua,x*tilesize,y*tilesize,7*tilesize);
    }

    public class MycoBuild extends GenericCrafterBuild{
        private Tile plot;
        private float retry;
        private float growth, reserve;


        @Override public void updateTile(){
            // Check before crafting consumes the last batch. Output congestion and
            // power loss alone do not starve a culture that still has nutrients.
            if(nutrients!=null){
                if(items.has(nutrients.items)){
                    reserve=24f;
                    if(efficiency>0f)growth=Math.min(1f,growth+edelta()/80f);
                }else if(reserve>0f){
                    reserve-=delta();
                }else{
                    growth=Math.max(0f,growth-delta()/76f);
                }
            }
            super.updateTile();
        }

        private Tile findPlot(){
            // Walk the two outer rings only when a plot changes or the bed was full.
            for(int r=2;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){
                if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;
                Tile t=tile.nearby(dx,dy);
                if(CultivatedMat.open(t))return t;
            }
            return null;
        }

        @Override public void update(){
            if(crop!=null){
                if(isPayload()){plot=null;return;}
                retry-=delta();
                if(!CultivatedMat.open(plot) && retry<=0){
                    plot=findPlot();
                    retry=plot==null?20f:0f;
                }
            }
            super.update();
        }

        @Override public boolean shouldConsume(){
            return super.shouldConsume() && (crop==null || !isPayload() && CultivatedMat.open(plot));
        }

        @Override public void craft(){
            if(crop!=null){
                if(!CultivatedMat.open(plot))return;
                if(!net.client())plot.setNet(crop,team,0);
                plot=null;
            }
            super.craft();
        }

        @Override public float getProgressIncrease(float base){
            float step=super.getProgressIncrease(base);
            return step>0 && Math.abs(1-progress-step)<.00001f?1-progress:step;
        }

        @Override public void drawSelect(){
            super.drawSelect();
            if(crop!=null)Drawf.dashSquare(aqua,x,y,7*tilesize);
        }

        private float phase(float a,float b){
            return Interp.smooth.apply(Mathf.clamp((progress-a)/(b-a)));
        }

        private void strands(float grow){
            for(int i=0;i<7;i++){
                float a=360f*i/7f+Mathf.randomSeed(pos()+i,0f,22f);
                float px=x,py=y;
                for(int j=0;j<4;j++){
                    float amount=Mathf.clamp(grow*4f-j);
                    if(amount<=0)break;
                    float angle=a+Mathf.randomSeed(pos()+13*i+j,-32f,32f);
                    float nx=px+Angles.trnsx(angle,1.55f*amount),ny=py+Angles.trnsy(angle,1.55f*amount);
                    Draw.color(dark);
                    Lines.stroke(1.1f-.15f*j);
                    Lines.line(px,py,nx,ny);
                    Draw.color(i%2==0?gold:aqua);
                    Fill.circle(nx,ny,.36f*amount);
                    px=nx;py=ny;
                }
            }
            Lines.stroke(1f);
        }

        private void nursery(){
            float grow=phase(.05f,.70f);
            float open=phase(.08f,.43f)-phase(.79f,1f);
            float release=phase(.77f,1f);
            float root=grow*(1f-phase(.73f,.91f));
            // Four slanted nutrient lines deliver water to the tray.
            for(int i=0;i<4;i++){
                float angle=45f+i*90f;
                for(int j=0;j<2;j++){
                    float t=(progress-.025f-j*.165f)/.28f;
                    if(t<=0f || t>=1f)continue;
                    float r=10f-7.8f*t;
                    Draw.color(aqua);
                    Fill.circle(x+Angles.trnsx(angle,r),y+Angles.trnsy(angle,r),.52f*Mathf.sin(t*Mathf.pi));
                }
            }
            if(root>0f)strands(root);
            Draw.reset();
            for(int i=0;i<4;i++){
                float a=i*90f;
                float r=5f+3.4f*open;
                Draw.rect(petal,x+Angles.trnsx(a+90f,r),y+Angles.trnsy(a+90f,r),a);
            }
            if(grow>0f && release==0f){
                float s=9.6f*grow;
                Draw.rect(tool,x,y,s,s,18f*(1f-grow));
            }
            Draw.rect(glass,x,y);
            // The seed leaves the opened fixture and lands on the actual selected plot.
            if(release>0f && plot!=null){
                float arc=4f*Mathf.sin(release*Mathf.pi);
                float size=Mathf.lerp(9.6f,2f,release);
                Draw.rect(tool,Mathf.lerp(x,plot.worldx(),release),Mathf.lerp(y,plot.worldy(),release)+arc,
                    size,size,90f*release);
            }
        }

        private void drawCulture(){
            if(growth<=0f)return;
            float g=Interp.smooth.apply(growth);
            float width=24f*g, height=width*(.62f+.38f*g);
            float cy=y-2.3f*(1f-g);
            Draw.alpha(Mathf.clamp(g*5f));
            Draw.rect(tool,x,cy,width,height);
            float light=Mathf.clamp((g-.23f)*1.5f);
            float clock=Time.time+pos()%101;
            Draw.alpha(light*(.72f+.28f*Mathf.sin(clock/11f)));
            Draw.rect(amber,x,cy,width,height);
            Draw.alpha(light*(.71f+.29f*Mathf.sin(clock/14f+2.3f)));
            Draw.rect(azure,x,cy,width,height);
        }

        private void induce(){
            // Stagger the flights across the cycle boundary for continuous intake.
            for(int i=0;i<10 && warmup>0f;i++){
                float t=((progress+i*.1f)%1f)/.56f;
                if(t>=1f)continue;
                float a=i*137.5f+pos()%80;
                float r=6.6f-(i%3)*.48f;
                float u=t*t;
                float bend=(i%2==0?1f:-1f)*2.1f*Mathf.sin(t*Mathf.pi);
                float dx=Angles.trnsx(a,r*(1f-u),bend),dy=Angles.trnsy(a,r*(1f-u),bend);
                float fade=warmup*Mathf.clamp(t*5f)*Mathf.clamp((1f-t)*7f);
                Draw.color(i%2==0?gold:aqua,fade*.55f);
                Lines.stroke(.32f);
                Lines.line(x+dx,y+dy,x+dx*(1f+.32f*u),y+dy*(1f+.32f*u));
                Draw.color(dark,fade);
                Fill.circle(x+dx,y+dy,.85f);
                Draw.color(i%2==0?gold:aqua,fade);
                Fill.circle(x+dx,y+dy,.46f);
            }
            Lines.stroke(1f);
            Draw.reset();
            Draw.rect(tool,x,y);
        }

        // Clip moving parts to the intake slot, even in cached/batched world draws.
        private void intake(TextureRegion region,float cy,float size){
            float top=cy+size/2f, visible=Math.min(size,top-(y-9.65f));
            if(visible<=0f)return;
            if(visible>=size){
                Draw.rect(region,x,cy,size,size);
            }else{
                var cut=arc.util.Tmp.tr1;
                cut.set(region);
                cut.v2=Mathf.lerp(region.v,region.v2,visible/size);
                Draw.rect(cut,x,top-visible/2f,size,visible);
            }
        }

        private void extract(){
            float travel=phase(0f,.30f)-phase(.75f,1f);
            float cy=y-15f*(1f-travel);
            float clamp=phase(.32f,.54f)-phase(.62f,.74f);
            float flow=phase(.43f,.58f)*(1f-phase(.71f,.98f));
            float stored=Mathf.clamp(liquids.get(outputLiquid.liquid)/liquidCapacity);
            // The previous batch remains in the well underneath the loaded tray.
            if(stored>0f)Draw.rect(sap,x,y,6.5f*stored,6.5f*stored);
            intake(tray,cy,10f);
            if(progress<.58f){
                float size=8f*(1f-.55f*clamp)*(1f-phase(.49f,.58f));
                if(size>.01f)intake(pulp,cy,size);
            }
            if(flow>0f){
                float diameter=6.4f*flow;
                Draw.rect(sap,x,y,diameter,diameter);
            }
            // Draw four streams while the press is closed.
            for(int i=0;i<4;i++){
                for(int j=0;j<3;j++){
                    float t=(progress-.46f-j*.055f)/.30f;
                    if(t<=0f || t>=1f)continue;
                    float a=i*90f+45f, r=1.65f+5.7f*t;
                    float px=x+Angles.trnsx(a,r),py=y+Angles.trnsy(a,r);
                    float size=.67f*Mathf.sin(Mathf.pi*t);
                    Draw.color(outputLiquid.liquid.color,Color.white,.24f);
                    Fill.circle(px,py,size);
                    Draw.color(Color.white,.75f);
                    Fill.circle(px+.16f,py+.16f,size*.38f);
                    Draw.reset();
                }
            }
            float offset=6.5f-2.8f*clamp;
            for(int i=0;i<3;i++){
                float a=i*90f;
                Draw.rect(tool,x+Angles.trnsx(a,offset),y+Angles.trnsy(a,offset),a);
            }
            // The rear stop travels on the same carriage and presses inwards once docked.
            intake(stop,cy-offset,5f);
            Draw.rect(glass,x,y);
        }

        private void mix(){
            float inject=phase(.04f,.23f)-phase(.29f,.46f);
            float swirl=phase(.22f,.81f);
            float reaction=phase(.27f,.59f)*(1f-phase(.78f,.98f));
            float angle=-120f*progress-360f*swirl;
            float radius=4.4f+1.8f*reaction;
            Draw.color(outputLiquid.liquid.color,.66f*reaction);
            Fill.circle(x,y,radius);
            Draw.reset();
            Draw.rect(tool,x,y,angle);
            // Two spore capsules follow opposing paths into the impeller.
            for(int side:Mathf.signs){
                float a=side>0?0f:180f;
                float t=phase(.02f,.23f), dissolve=phase(.24f,.56f);
                float r=6.9f-3.2f*t-2.8f*dissolve;
                float theta=a-360f*swirl;
                if(t>0f && dissolve<1f){
                    float size=2.8f*phase(.02f,.08f)*(1f-dissolve);
                    Draw.rect(spore,x+Angles.trnsx(theta,r),y+Angles.trnsy(theta,r),size,size,theta);
                }
                Draw.rect(injector,x+side*(9.4f-3.15f*inject),y,a);
            }
            if(progress>.12f && progress<.45f){
                float fall=phase(.12f,.45f);
                float size=3.5f*phase(.12f,.18f)*(1f-phase(.32f,.45f));
                Draw.rect(gel,x,y+6.8f*(1f-fall),size,size,fall*90f);
            }
            if(reaction>0f){
                for(int i=0;i<3;i++){
                    float start=angle+120f*i;
                    Draw.color(outputLiquid.liquid.color,Color.white,.46f);
                    Lines.stroke(.44f*reaction);
                    Lines.arc(x,y,radius-.52f,.18f,start,40);
                    Fill.circle(x+Angles.trnsx(start,radius-.52f),y+Angles.trnsy(start,radius-.52f),.43f*reaction);
                }
                Lines.stroke(1f);
                Draw.reset();
            }
            for(int j=0;j<3;j++){
                float t=(progress-.66f-j*.047f)/.24f;
                if(t<=0f || t>=1f)continue;
                Draw.color(outputLiquid.liquid.color,Color.white,.65f);
                Fill.circle(x,y-1.2f-10f*t,.72f*Mathf.sin(Mathf.pi*t));
            }
            Draw.reset();
            Draw.rect(glass,x,y);
        }

        @Override public void draw(){
            Draw.rect(bed,x,y);
            float pulse=Mathf.sin(progress*Mathf.pi);
            switch(kind){
                case "spore-inducer" -> induce();
                case "tissue-vat" -> {
                    drawCulture();
                    Draw.reset();
                    Draw.rect(glass,x,y);
                }
                case "culture-bed" -> nursery();
                case "hypha-loom" -> {
                    for(int side:Mathf.signs){
                        Draw.color(side==1?aqua:violet);
                        Lines.stroke(1.1f);
                        for(int i=0;i<16;i++){
                            float a=i*1.25f-progress*4*Mathf.pi;
                            Lines.line(x+side*2*Mathf.sin(a),y-8+i,x+side*2*Mathf.sin(a+1.25f),y-7+i);
                        }
                        Lines.stroke(1);
                        Draw.reset();
                        Draw.rect(tool,x+side*6f,y,side*progress*360f);
                    }
                }
                case "sap-extractor" -> extract();
                case "purge-mixer" -> mix();
                default -> {
                    Draw.rect(tool,x,y,progress*360f);
                    Draw.color(gold,warmup*pulse);
                    Fill.circle(x,y,1.1f+pulse*.55f);
                }
            }
            Draw.reset();
            drawTeamTop();
        }
    }
}
