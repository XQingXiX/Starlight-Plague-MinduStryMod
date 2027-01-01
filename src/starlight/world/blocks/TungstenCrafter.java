package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Liquids;
import mindustry.world.blocks.production.GenericCrafter;

/** Production effects advance with the recipe, including when overdriven or interrupted. */
public class TungstenCrafter extends GenericCrafter{
    private static final Color ice=Color.valueOf("c3ffff"), gold=Color.valueOf("ffe597");
    private final String machine;
    private final boolean covered;
    private TextureRegion bed,tool,center,left,right,sediment,heart,water,lamps;
    private final boolean grower;

    public TungstenCrafter(String name){
        super(name);
        machine=name.startsWith("starlight-") ? name.substring("starlight-".length()) : name;
        grower=machine.equals("lumen-grower");
        covered=machine.equals("dust-compressor") || machine.equals("alloy-mill");
        buildType=TungstenBuild::new;
    }

    @Override public void load(){
        super.load();
        bed=Core.atlas.find(name+"-bed");
        tool=Core.atlas.find(name+"-tool");
        if(grower){
            center=Core.atlas.find(name+"-center");
            left=Core.atlas.find(name+"-left");
            right=Core.atlas.find(name+"-right");
            sediment=Core.atlas.find(name+"-dust");
            heart=Core.atlas.find(name+"-heart");
            water=Core.atlas.find(name+"-water");
            lamps=Core.atlas.find(name+"-lights");
        }
    }

    public class TungstenBuild extends GenericCrafterBuild{
        private long smokeHistory;
        private float smokeClock,waterOpacity;

        @Override public void updateTile(){
            super.updateTile();
            if(grower){
                // Use actual water in the tank even when the power is out.
                float wet=liquids.get(Liquids.water)>.0001f?1f:0f;
                waterOpacity=Mathf.approachDelta(waterOpacity,wet,.1f);
                return;
            }
            if(!covered)return;
            // One bit per tick over the 48-tick plume lifetime. Brief interruptions
            // leave gaps in the plume without spawning or erasing older smoke.
            float next=smokeClock+arc.util.Time.delta;
            int ticks=Math.min(48,(int)next-(int)smokeClock);
            smokeClock=next%48f;
            if(ticks>0){
                long emitted=efficiency>0f ? (1L<<ticks)-1 : 0L;
                smokeHistory=((smokeHistory<<ticks)|emitted)&((1L<<48)-1);
            }
        }

        private void coveredPress(boolean large){
            Draw.rect(tool,x,y);
            if(smokeHistory==0L)return;
            // The casting stays still. Offset the two plumes and neighboring machines.
            float clock=smokeClock+pos()%47;
            float ventX=large?3.5f:2.5f, ventY=large?5f:3f;
            for(int side:Mathf.signs)for(int i=0;i<4;i++){
                float t=((clock+side*5f+48f+i*12f)%48f)/48f;
                if((smokeHistory & (1L<<(int)(t*48f)))==0L)continue;
                float drift=Mathf.sin(clock/13f+i+side)*.65f;
                float dx=side*ventX+t*(side*1.6f+drift);
                float dy=ventY+t*(large?9f:7f);
                Draw.color(Color.lightGray,Color.white,t);
                Draw.alpha(.58f*(1f-t)*Mathf.clamp(8f*t));
                Fill.circle(x+dx,y+dy,.62f+t*(large?2.65f:2.1f));
            }
        }

        @Override public float getProgressIncrease(float baseTime){
            float step=super.getProgressIncrease(baseTime);
            // Round the final fractional tick when the liquid tank runs dry.
            return step>0 && Math.abs(1f-progress-step)<.00001f ? 1f-progress : step;
        }

        // The first batch permanently establishes the culture, including across saves.
        private boolean mature;

        @Override public void craft(){
            super.craft();
            if(grower)mature=true;
        }

        @Override public byte version(){return grower ? (byte)1 : super.version();}

        @Override public void write(Writes out){
            super.write(out);
            if(grower)out.bool(mature);
        }

        @Override public void read(Reads in,byte revision){
            super.read(in,revision);
            if(grower){
                mature=revision>=1 ? in.bool() : warmup>0f;
                waterOpacity=liquids.get(Liquids.water)>.0001f?1f:0f;
            }
        }

        private float phase(float from,float to){
            return Interp.smooth.apply(Mathf.clamp((progress-from)/(to-from)));
        }

        // Dust enters through the four corner ports, settles in the middle,
        // then spreads over the floor of the tank. It stays there after startup.
        private void seedBed(){
            float spread=mature?1f:phase(.09f,.37f);
            if(spread>0f){
                Draw.alpha(Mathf.clamp(spread*3f));
                Draw.rect(sediment,x,y,24f*spread,24f*spread);
                Draw.reset();
            }
            if(spread>=1f)return;
            for(int i=0;i<24;i++){
                float t=Mathf.clamp((progress-(i/4)*.029f-(i%4)*.009f)/.18f);
                if(t<=0f || t>=1f)continue;
                float a=45f+(i%4)*90f;
                float target=i*137.5f;
                float r=(i/4)*.86f;
                float f=Interp.smooth.apply(t);
                float px=Mathf.lerp(5.7f*Mathf.cosDeg(a),r*Mathf.cosDeg(target),f);
                float py=Mathf.lerp(5.7f*Mathf.sinDeg(a),r*Mathf.sinDeg(target),f);
                float size=(1.2f+i%3*.38f)*Mathf.clamp(t*5f)*Mathf.clamp((1f-t)*4f);
                Draw.rect(tool,x+px,y+py,size,size,i*43f+95f*t);
            }
        }

        // Angle is clockwise from north. Each tip extends from a fixed root
        // before its side facets widen. Once grown, ignore later recipe cycles.
        private void sprout(TextureRegion shard,float angle,float width,float length,float start,float end){
            float u=mature?1f:phase(start,end);
            if(u<=0f)return;
            float thick=mature?1f:phase(start+.06f,end+.055f);
            float span=width*(.36f*u+.64f*thick);
            float sx=Mathf.sinDeg(angle)*length*u,sy=Mathf.cosDeg(angle)*length*u;
            Draw.rect(shard,x+sx*.5f,y+sy*.5f,span,length*u,-angle);
            if(mature || progress<=end-.04f || progress>=end+.1f)return;
            float r=.74f*phase(end-.04f,end+.03f)*(1f-phase(end+.03f,end+.1f));
            float px=x+sx,py=y+sy;
            Draw.color(ice);
            Fill.quad(px-r,py,px,py+r*.27f,px+r,py,px,py-r*.27f);
            Fill.quad(px,py+r,px+r*.27f,py,px,py-r,px-r*.27f,py);
            Draw.reset();
        }

        private void pool(){
            seedBed();
            // Short offshoots lie beneath the longer principal axes.
            sprout(left,-86,1.85f,4.35f,.53f,.79f);
            sprout(right,50,2f,4.1f,.58f,.88f);
            sprout(left,159,1.65f,4.6f,.48f,.74f);
            sprout(right,-17,2.3f,5.05f,.41f,.72f);
            sprout(left,-158,2.75f,5.8f,.50f,.83f);
            sprout(right,81,2.85f,6.45f,.37f,.76f);
            sprout(left,-51,3.05f,6.8f,.31f,.68f);
            sprout(right,128,3.5f,6.1f,.35f,.81f);
            sprout(center,-118,3.3f,7.15f,.27f,.71f);
            sprout(center,19,3.85f,7.35f,.23f,.63f);
            float core=mature?1f:phase(.20f,.61f);
            if(core>0f)Draw.rect(heart,x,y,4f*core,4f*core);
            if(waterOpacity>0f){
                Draw.alpha(waterOpacity);
                Draw.rect(water,x,y);
            }
            Draw.alpha(Mathf.clamp(power.status));
            Draw.rect(lamps,x,y);
            Draw.reset();
        }

        @Override public void draw(){
            Draw.rect(bed,x,y);
            switch(machine){
                case "lumen-spinner" -> {
                    Draw.color(gold, warmup);
                    Fill.rect(x,y+4.4f,1.2f,2.6f);
                    Draw.color(ice,warmup);
                    Fill.rect(x,y-.8f,.55f,6.5f);
                    Fill.rect(x,y-4f-3f*(progress*6%1),4f,.55f);
                    Draw.reset();
                    for(int sign:Mathf.signs){
                        Draw.rect(tool,x+sign*3f,y+.5f,sign*progress*720f);
                    }
                }
                case "dust-compressor" -> coveredPress(false);
                case "alloy-mill" -> coveredPress(true);
                case "gel-mixer" -> {
                    float pulse=Mathf.sin(progress*Mathf.pi);
                    Draw.alpha(.68f+.32f*warmup);
                    Draw.mixcol(Color.white,.36f*warmup*pulse*pulse);
                    Draw.rect(tool,x,y);
                }
                case "lumen-grower" -> pool();
            }
            Draw.reset();
            drawTeamTop();
        }
    }
}
