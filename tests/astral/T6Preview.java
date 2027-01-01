package test;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.util.Log;
import arc.util.serialization.JsonReader;
import arc.util.serialization.JsonValue;
import mindustry.content.Blocks;
import mindustry.game.Team;

/** Only linked into the isolated test client. Nothing here spawns a unit or a bullet. */
final class T6Preview {
    static final Color ice=Color.valueOf("5ceaff"), blue=Color.valueOf("649aff"),
        gold=Color.valueOf("ffda80"), hot=Color.valueOf("ff8846");
    static JsonValue frames;

    static TextureRegion region(JsonValue f,String key){
        String name="starlight-"+f.getString("id")+(key.isEmpty()?"":"-"+key);
        var r=Core.atlas.find(name);
        if(!r.found() || r.width!=f.getInt("width") || r.height!=f.getInt("height"))
            throw new AssertionError("Missing or misaligned T6 sprite "+name);
        return r;
    }

    static void load(){
        frames=new JsonReader().parse(Core.files.absolute("t6-mounts.json").readString());
        for(int i=0;i<3;i++){
            var f=frames.get(i);
            var full=region(f,"full");
            if(full.width!=new int[]{288,320,256}[i] || full.height!=(i==0?192:384))
                throw new AssertionError("T6 canvas "+i);
            for(var key:f.get("layers")) region(f,key.asString());
            for(var gun:f.get("mounts")){
                region(f,gun.name+"-heat");
                if(gun.get("shots").size==0)
                    throw new AssertionError("No shots "+gun.name);
            }
        }
        Log.info("PASS T6 LAYERS");
    }

    static void draw(int frame,boolean firing){
        if(frames==null)load();
        Draw.proj(0,0,1152,648);
        var stone=Blocks.stone.variantRegions;
        Draw.z(1);
        if(firing) Draw.color(.34f,.37f,.46f,1);
        else Draw.color(.63f,.66f,.76f,1);
        for(int x=0;x<=36;x++)for(int y=0;y<=21;y++)
            Draw.rect(stone[(x*71+y*13+x*y)%stone.length],x*32,y*32,32,32);
        Draw.reset();
        for(int i=0;i<3;i++){
            var f=frames.get(i);
            var full=region(f,"full");
            float x=new float[]{188,576,956}[i];
            Draw.z(30);
            if(!firing){
                Draw.rect(full,x,408,full.width,full.height);
                drawLayers(f,x,108,.5f,-1);
            }else{
                int t=frame%96;
                float y=i==0?246:238;
                Draw.color(0,0,0,.38f);
                Draw.rect(full,x-9,y-(i==1?29:10),full.width,full.height);
                Draw.reset();
                if(i==1){
                    float phase=Mathf.sinDeg(360f*t/16f);
                    plume(x,y-175,17,28+phase*4);
                    plume(x-70,y-148,13,22+phase*3);
                    plume(x+70,y-148,13,22+phase*3);
                }
                drawLayers(f,x,y,1,t);
            }
        }
        Draw.reset();
    }

    static void plume(float x,float y,float r,float length){
        Draw.color(blue,.42f);
        Fill.tri(x-r,y,x+r,y,x,y-length);
        Draw.color(ice,.82f);
        Fill.tri(x-r*.75f,y,x+r*.75f,y,x,y-length*.7f);
        Draw.reset();
    }

    // Test units are aligned to screen pixels. SVG coordinates are +Y down.
    static void drawLayers(JsonValue f,float x,float y,float scale,int t){
        for(var part:f.get("layers")){
            String key=part.asString();
            var gun=f.get("mounts").get(key);
            var r=region(f,key);
            if(t<0 || gun==null){
                if(key.equals("cell"))Draw.color(t<0?Team.crux.color:Team.sharded.color);
                Draw.rect(r,x,y,r.width*scale,r.height*scale);
                Draw.reset();
                continue;
            }
            String style=gun.getString("style");
            float age=100, charge=0;
            for(var shot:gun.get("shots")){
                int dt=t-shot.asInt();
                if(dt>=0)age=Math.min(age,dt);
                if(dt<0 && (style.equals("beam") || style.equals("arc")))
                    charge=Math.max(charge,Mathf.clamp(1+dt/8f));
            }
            float cooldown=switch(style){case "shell" -> 17; case "beam" -> 15; case "arc" -> 12; default -> 6;};
            float recoil=2*gun.getFloat("kick")*(age<1?.35f:Mathf.pow(Mathf.clamp(1-(age-1)/cooldown),2));
            float a=aim(gun,t), c=Mathf.cosDeg(a), s=Mathf.sinDeg(a);
            float mx=2*gun.getFloat("x"), my=-2*gun.getFloat("y");
            float dx=x+mx-mx*c+(my+recoil)*s, dy=y+my-mx*s-(my+recoil)*c;
            Draw.rect(r,dx,dy,r.width,r.height,a);
            Color color=switch(style){case "arc" -> ice; case "pulse" -> blue; case "beam" -> gold; default -> hot;};
            float heat=Math.max(charge*.72f,Mathf.clamp(1-age/(cooldown+3)));
            if(heat>0){
                Draw.blend(Blending.additive);
                Draw.color(color,style.equals("rocket")?heat*.36f:heat);
                Draw.rect(region(f,key+"-heat"),dx,dy,r.width,r.height,a);
                Draw.blend();Draw.reset();
            }
            int index=0;
            for(var shot:gun.get("shots")){
                int dt=t-shot.asInt();
                if(dt>=0 && dt<22){
                    float angle=aim(gun,shot.asInt()), dist=2*gun.getFloat("length");
                    float gx=x+mx, gy=y+my;
                    // The flash stays on the moving muzzle. Projectiles leave its firing pose.
                    float fx=gx-s*(dist-recoil), fy=gy+c*(dist-recoil);
                    if(style.equals("rocket")){
                        gx+=(index%2==0?-10:10)*Math.signum(mx);
                        gy+=index<2?8:-8;
                        fx=gx;fy=gy;
                        angle=-Math.signum(mx)*(index%2==0?5:12);
                        Draw.color(hot,Mathf.clamp(1-dt/7f));
                        Fill.circle(gx,gy,5);
                        Draw.reset();
                    }else{
                        dist-=.7f*gun.getFloat("kick");
                        gx-=Mathf.sinDeg(angle)*dist;
                        gy+=Mathf.cosDeg(angle)*dist;
                    }
                    Draw.z(50);
                    boolean tethered=style.equals("beam") || style.equals("arc");
                    fire(style,color,tethered?fx:gx,tethered?fy:gy,fx,fy,angle,dt);
                    Draw.z(30);
                }
                index++;
            }
        }
    }

    static float aim(JsonValue gun,int t){
        float sweep=Mathf.sinDeg(360f*t/96f);
        return gun.getFloat("angle")*sweep;
    }

    static void bolt(float x,float y,float u,float v,float length,float width,Color color,float alpha){
        Draw.color(color,alpha);
        Lines.stroke(width);
        Lines.line(x,y,x+length*u,y+length*v);
    }

    static void fire(String style,Color tint,float x,float y,float fx,float fy,float angle,int t){
        float u=-Mathf.sinDeg(angle),v=Mathf.cosDeg(angle);
        boolean shell=style.equals("shell"), beam=style.equals("beam"), arc=style.equals("arc");
        float size=shell?17:beam?15:arc?13:style.equals("rocket")?7:6;
        float flash=Mathf.clamp(1-t/(size>10?6f:4f));
        if(flash>0){
            Draw.color(tint,.26f*flash);
            Fill.circle(fx,fy,2.2f*size*flash);
            Draw.color(tint);
            Fill.circle(fx,fy,size*flash);
            Draw.color(Color.white);
            Fill.circle(fx,fy,size*.64f*flash);
            for(int i=-2;i<=2;i++){
                float a=angle+90+i*31, len=size*flash*(i==0?4:2);
                float ax=Mathf.cosDeg(a),ay=Mathf.sinDeg(a);
                Fill.tri(fx-ay*size*.4f,fy+ax*size*.4f,fx+ay*size*.4f,fy-ax*size*.4f,fx+ax*len,fy+ay*len);
            }
        }
        if(beam && t<11){
            float k=Mathf.clamp((11-t)/6f);
            bolt(x,y,u,v,450,35*k,blue,.35f);
            bolt(x,y,u,v,450,20*k,gold,1);
            bolt(x,y,u,v,450,9*k,Color.white,1);
            Draw.color(gold,k);Lines.stroke(2*k);Lines.circle(x,y,14+3*t);
        }else if(arc && t<6){
            float k=1-t/6f;
            bolt(x,y,u,v,455,15*k,ice,.3f);
            bolt(x,y,u,v,455,7*k,ice,1);
            bolt(x,y,u,v,455,3*k,Color.white,1);
            for(int side:new int[]{1,-1}){
                float last=x;
                for(int i=1;i<=18;i++){
                    float next=x+side*k*(3+14*Mathf.absin((t*19+i*11+side)*1f,3,1));
                    Draw.color(ice,k);Lines.stroke(2*k);
                    Lines.line(last,y+24*(i-1),next,y+24*i);
                    last=next;
                }
            }
        }else if(style.equals("rocket")){
            float dist=7*t+.92f*t*t;
            float px=x+dist*u,py=y+dist*v;
            float trail=Math.min(dist,67);
            bolt(px,py,-u,-v,trail,6,hot,.5f);
            bolt(px,py,-u,-v,trail*.7f,3,gold,1);
            bolt(px,py,u,v,15,8,Color.darkGray,1);
            bolt(px,py,u,v,13,5,Color.lightGray,1);
            Draw.color(gold);Fill.circle(px+15*u,py+15*v,3);
        }else if(!arc && !beam){
            float dist=(shell?39:style.equals("pulse")?45:31)*t;
            float px=x+u*dist,py=y+v*dist;
            float tail=Math.min(dist,6*size);
            Draw.color(tint,.48f);
            Fill.tri(px-v*size*.55f,py+u*size*.55f,px+v*size*.55f,py-u*size*.55f,px-tail*u,py-tail*v);
            Draw.color(tint);
            Fill.poly(px,py,8,size*.59f,angle);
            Fill.tri(px-v*size*.57f,py+u*size*.57f,px+v*size*.57f,py-u*size*.57f,px+u*size*2.7f,py+v*size*2.7f);
            bolt(px,py,u,v,size*1.45f,size*.44f,Color.white,1);
            Fill.circle(px,py,size*.3f);
        }
        if(size>10 && t<12){
            float fade=1-t/12f;
            if(shell){
                Draw.color(gold,fade*.7f); Lines.stroke(3*fade);
                Lines.circle(x,y,10+t*3);
            }
            for(int i=0;i<9;i++){
                float a=angle+10+20*i, speed=2+(i*7)%6;
                float ax=Mathf.cosDeg(a),ay=Mathf.sinDeg(a);
                float sx=x+ax*(7+speed*t),sy=y+ay*(7+speed*t);
                if(shell){
                    Draw.color(.62f,.60f,.58f,fade*.43f);
                    Fill.circle(sx,sy,5+t*.8f);
                }
                bolt(sx,sy,ax,ay,9*fade,2,tint,fade);
            }
        }
        Lines.stroke(1);Draw.reset();
    }
}
