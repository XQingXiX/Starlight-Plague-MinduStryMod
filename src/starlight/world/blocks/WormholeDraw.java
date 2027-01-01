package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.Interp;
import arc.util.Time;
import mindustry.graphics.Layer;

final class WormholeDraw{
    private static final Color hot=Color.valueOf("ffb459"),
        frost=Color.valueOf("a0edff"), edge=Color.valueOf("bd8aff"), dark=Color.valueOf("230f44");
    private final TextureRegion[] disks=new TextureRegion[4];
    private final TextureRegion[] duality=new TextureRegion[48];
    private final TextureRegion[] flow=new TextureRegion[48];

    void load(String name){
        disks[1]=Core.atlas.find(name+"-black");
        disks[2]=Core.atlas.find(name+"-white");
        disks[3]=Core.atlas.find(name+"-relay");
        var core=Core.atlas.find(name+"-duality");
        var sheet=Core.atlas.find(name+"-flow");
        for(int i=0;i<flow.length;i++){
            duality[i]=new TextureRegion(core,(i%8)*96,(i/8)*96,96,96);
            flow[i]=new TextureRegion(sheet,(i%8)*192,(i/8)*144,192,144);
        }
    }

    static final float pulseLife=30f;

    static void pulse(float x,float y,float age,boolean sending){
        float t=Mathf.clamp(age/pulseLife);
        float radius=6f+(sending?20f:18f)*Interp.pow2Out.apply(t);
        float fade=1f-Interp.smooth.apply(t);
        Color tint=sending?hot:frost;
        Draw.blend(arc.graphics.Blending.additive);
        Draw.color(tint,.15f*fade);
        Lines.stroke(3.1f-1.7f*t);
        Lines.poly(x,y,72,radius);
        Draw.color(tint,.55f*fade);
        Lines.stroke(1.45f-.9f*t);
        Lines.poly(x,y,72,radius);
        Draw.color(tint,Color.white,.35f);
        Draw.alpha(fade);
        Lines.stroke(.65f-.44f*t);
        Lines.poly(x,y,72,radius);
        Lines.stroke(1f);
        Draw.blend();
        Draw.reset();
    }

    void aperture(float x,float y,int role,float phase,float opening){
        float expand=Interp.smooth.apply(Mathf.clamp(opening/.72f));
        float scale=expand*(1f+.105f*Interp.smooth.apply(Mathf.clamp((1f-opening)/.28f)));
        float diameter=47f*scale;
        // Keep the projected orbital plane stable. Gas moves through the lens,
        // while the central relay streams turn and shear independently.
        float angle=13f+Mathf.sin(phase/90f)*1.5f;
        if(opening<.45f){
            Draw.color(Color.white);
            Fill.circle(x,y,1.4f*(1f-expand));
        }
        if(role==3){
            // Rotate the distorted streams beneath the foreground gas.
            float frame=phase*(duality.length/120f);
            int index=(int)frame;
            float size=diameter*(2f*1.12f*5.1961524f/38f);
            float turn=phase*3f+90f*expand;
            Draw.rect(duality[index%duality.length],x,y,size,size,turn);
            Draw.alpha(frame-index);
            Draw.rect(duality[(index+1)%duality.length],x,y,size,size,turn);
            Draw.color();
        }
        Draw.rect(disks[role],x,y,diameter,diameter,angle);
        float frame=phase*(flow.length/240f);
        if(role==2)frame=flow.length-frame%flow.length;
        int i=(int)frame;
        float mix=frame-i;
        Draw.blend(arc.graphics.Blending.additive);
        Color tint=role==1?hot:role==2?frost:Color.white;
        Draw.color(tint,1f-mix);
        Draw.rect(flow[i%flow.length],x,y,diameter,diameter*.75f,angle);
        Draw.color(tint,mix);
        Draw.rect(flow[(i+1)%flow.length],x,y,diameter,diameter*.75f,angle);
        Draw.blend();
        Draw.reset();
    }

    // A low-density violet envelope surrounds two winding streams and moving knots.
    static void band(float x,float y,float tx,float ty,float opening){
        float opacity=Interp.smooth.apply(Mathf.clamp((opening-.25f)/.6f));
        if(opacity<=0)return;
        float length=Mathf.dst(x,y,tx,ty);
        if(length<1)return;
        float dx=(tx-x)/length,dy=(ty-y)/length;
        int count=Mathf.clamp((int)(length/1.6f),20,240);
        float z=Draw.z(), time=Time.time;
        Draw.z(Layer.turret-.1f);
        for(int lane=0;lane<5;lane++){
            float px=x,py=y,pw=0;
            for(int i=0;i<=count;i++){
                float t=(float)i/count, u=t*length, env=Mathf.sin(t*Mathf.pi);
                float phase=u*.24f-time*.095f;
                float wave=env*(3.6f*Mathf.sin(u*.104f-time*.061f)+.55f*Mathf.sin(phase));
                float span=env*(2.65f+1.62f*Mathf.cos(phase*.78f));
                float offset=wave, width;
                if(lane<2){
                    width=1f+span+(lane==0?1.2f:0f);
                    Draw.color(lane==0?dark:edge,opacity*(lane==0?.59f:.16f));
                }else{
                    float twist=phase+(lane-2)*2.0944f;
                    offset+=span*Mathf.sin(twist);
                    width=.12f+.2f*(1+Mathf.cos(twist));
                    if(lane==4)Draw.color(edge,Color.white,.45f);
                    else Draw.color(hot,frost,Mathf.clamp((t-.33f)*3));
                    Draw.alpha(opacity*(.66f+.33f*Mathf.cos(twist)));
                }
                float cx=x+u*dx-offset*dy,cy=y+u*dy+offset*dx;
                if(i>0)Fill.quad(px-dy*pw,py+dx*pw,cx-dy*width,cy+dx*width,
                    cx+dy*width,cy-dx*width,px+dy*pw,py-dx*pw);
                px=cx;py=cy;pw=width;
            }
        }
        int knots=Mathf.clamp((int)(length/5),8,90);
        for(int i=0;i<knots;i++){
            float t=(i*.618034f+time*(.8f+(i%3)*.23f)/length)%1f;
            float u=t*length, env=Mathf.sin(t*Mathf.pi);
            float off=env*(2.4f*Mathf.sin(u*.064f-time*.044f)+3f*Mathf.sin(i*41+u*.24f-time*.095f));
            Draw.color(hot,frost,t);
            float sx=x+dx*u-dy*off,sy=y+dy*u+dx*off;
            Draw.alpha(opacity*env*.24f);
            Fill.circle(sx,sy,1.05f);
            Draw.color(Color.white,opacity*env);
            Fill.circle(sx,sy,.22f+.12f*(i%3));
        }
        Draw.reset();
        Draw.z(z);
    }
}
