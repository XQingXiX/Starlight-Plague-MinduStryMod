package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.Blending;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.io.*;
import arc.util.Tmp;
import mindustry.gen.Building;
import mindustry.type.*;
import mindustry.ui.Bar;
import mindustry.world.blocks.power.PowerGenerator;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

public class SlagCracker extends PowerGenerator{
    private static final int fuelAmount = 6, productAmount = 10;
    private static final float fluid = 12f, duration = 360f, ignition = 60f, drawPerTick = 5f;
    private static final Color gold = Color.valueOf("ffcf54"), blue = Color.valueOf("49bdff"),
        white = Color.valueOf("ffffce"), green = Color.valueOf("082217"),
        amber = Color.valueOf("ffad24"), azure = Color.valueOf("149bff");
    public Item fuel, product;
    public Liquid coolant;
    private TextureRegion bottom, tray, cover;

    public SlagCracker(String name){
        super(name);
        buildType = CrackerBuild::new;
        hasItems = hasLiquids = consumesPower = true;
        noUpdateDisabled = false;
    }

    @Override public void init(){
        consumeItems(new ItemStack[]{new ItemStack(fuel,fuelAmount)});
        consume(new ConsumeLiquid(coolant,fluid){
            @Override public float efficiency(Building b){
                return b.consumeTriggerValid() || b.liquids.get(liquid) >= amount ? 1f : 0f;
            }
            @Override public void trigger(Building b){ b.liquids.remove(liquid,amount); }
            @Override public void display(Stats s){ s.add(Stat.input,liquid,amount,false); }
        }.update(false));
        consume(new ConsumePowerDynamic(b -> ((CrackerBuild)b).demand()){
            @Override public float efficiency(Building b){
                return ((CrackerBuild)b).charge >= ignition ? 1f : b.power.status;
            }
        });
        super.init();
    }

    @Override public boolean outputsItems(){ return true; }

    @Override public void setStats(){
        stats.timePeriod = duration;
        super.setStats();
        stats.add(Stat.productionTime,duration/60f,StatUnit.seconds);
        stats.add(Stat.output,StatValues.items(duration,new ItemStack(product,productAmount)));
    }

    @Override public void setBars(){
        super.setBars();
        addBar("ignition",(CrackerBuild b)->new Bar("bar.starlight-ignition",gold,()->b.charge/ignition));
    }

    @Override public void load(){
        super.load();
        bottom = Core.atlas.find(name+"-bottom");
        tray = Core.atlas.find(name+"-tray");
        cover = Core.atlas.find(name+"-cover");
    }

    public class CrackerBuild extends GeneratorBuild{
        private float charge;

        @Override public boolean consumeTriggerValid(){ return generateTime > 0; }

        @Override public boolean shouldConsume(){
            return enabled && (generateTime > 0 || (items.get(product) <= itemCapacity-productAmount &&
                items.has(fuel,fuelAmount) && liquids.get(coolant) >= fluid));
        }

        private float demand(){
            if(charge >= ignition || !shouldConsume()) return 0f;
            return drawPerTick * Math.min(1f,(ignition-charge)/Math.max(delta(),.0001f));
        }

        @Override public void updateTile(){
            if(items.has(product) && timer(timerDump,dumpTime)) dump(product);
            productionEfficiency = 0f;
            if(!shouldConsume()){
                charge = 0f;
                return;
            }
            if(charge < ignition){
                charge += Math.min(ignition-charge,delta()) * power.status;
                return;
            }
            // Reserve the whole batch up front. generateTime is persisted by GeneratorBuild.
            if(generateTime <= 0f){
                consume();
                generateTime = duration;
            }
            productionEfficiency = 1f;
            generateTime -= delta();
            if(generateTime <= 0f){
                generateTime = 0f;
                for(int i=0;i<productAmount;i++) offload(product);
                if(!shouldConsume()) charge = 0f;
            }
        }

        @Override public void write(Writes w){ super.write(w); w.f(charge); }
        @Override public void read(Reads r,byte revision){ super.read(r,revision); charge=r.f(); }

        private float phase(float a,float b){
            return Interp.smooth.apply(Mathf.clamp((1f-generateTime/duration-a)/(b-a)));
        }

        // Crop the platform and its cargo at the sills before drawing the glass.
        private void onTrack(TextureRegion region,float offset,float size){
            float top = Math.min(9f,offset+size/2f);
            float bottom = Math.max(-9f,offset-size/2f);
            if(top <= bottom) return;
            var crop = Tmp.tr1;
            crop.set(region);
            crop.v = Mathf.lerp(region.v,region.v2,.5f+(offset-top)/size);
            crop.v2 = Mathf.lerp(region.v,region.v2,.5f+(offset-bottom)/size);
            Draw.rect(crop,x,y+(top+bottom)/2f,size,top-bottom);
        }

        private void bloom(float dx,float dy,float radius,Color color,float shift,float intensity){
            var tint = Tmp.c1.set(color).lerp(green,shift).a(intensity);
            Fill.light(x+dx,y+dy,32,radius,tint,Tmp.c2.set(tint).a(0f));
        }

        private void reaction(float glow,float shift){
            float hot = glow*(1f-shift);
            float pulse = 1f+.055f*Mathf.sin(generateTime*.17f);
            Draw.blend(Blending.additive);
            for(int side : Mathf.signs){
                Color hue = side<0 ? azure : amber;
                float dx = side*2f, dy = -side*1.1f;
                bloom(dx,dy,9f,hue,shift,.40f*glow);
                bloom(dx,dy,5.6f*pulse,hue,shift,.73f*glow);
                bloom(dx,dy,2.5f,hue,shift,.55f*glow);
            }
            bloom(0,0,3.9f*pulse,white,shift,.86f*glow);
            // Taper the four rays to transparent tips so the rails stay visible.
            float core = Tmp.c1.set(white).a(hot*hot).toFloatBits();
            float tip = Tmp.c1.a(0f).toFloatBits();
            float span = 6.6f*hot*pulse, width = .72f*hot;
            Fill.quad(x-span,y,tip,x,y+width,core,x+span,y,tip,x,y-width,core);
            Fill.quad(x-width,y,core,x,y+span,tip,x+width,y,core,x,y-span,tip);
            Draw.blend();
        }

        @Override public void draw(){
            if(generateTime <= 0f && charge <= 0f){ super.draw(); return; }
            Draw.rect(bottom,x,y);
            if(generateTime > 0f){
                float offset = 11.6f*(1f-phase(0f,.22f)-phase(.79f,1f));
                onTrack(tray,offset,12f);
                float glow = phase(.19f,.41f)*(1f-phase(.64f,.81f));
                float shift = phase(.45f,.67f);
                float spent = phase(.52f,.67f);
                var icon = spent < .5f ? fuel : product;
                Draw.mixcol(Tmp.c3.set(white).lerp(green,shift),glow*.97f);
                Draw.alpha(1f-phase(.33f,.43f)+spent);
                onTrack(icon.fullIcon,offset,7.6f);
                Draw.reset();
                if(glow > 0f) reaction(glow,shift);
            }
            Draw.rect(cover,x,y);
            // The two charge gauges are set into the outer casing, above the glass.
            float level = charge/ignition;
            Draw.color(gold,blue,level);
            for(int side : Mathf.signs) Fill.rect(x+side*10f,y-2.5f+2.5f*level,1f,5f*level);
            Draw.reset();
        }
    }
}
