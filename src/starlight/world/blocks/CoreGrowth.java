package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.gen.Building;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

import static mindustry.Vars.tilesize;
import static starlight.world.blocks.FungalBark.*;

final class CoreGrowth{
    private static final Color teal=Color.valueOf("48dfd6"), light=Color.valueOf("ff7145");
    private static final int steps=16;
    private static final float[] xs=new float[steps+1],ys=new float[steps+1],widths=new float[steps+1];

    // Overlapping shelves in back-to-front order, in units of the core width.
    private record Shelf(float x,float y,float width,float height,float tilt,float start){}
    private static final Shelf[] shelves={
        new Shelf(-.32f, .30f,.38f,.29f, 32f,.43f),
        new Shelf(-.13f, .34f,.47f,.34f, 12f,.39f),
        new Shelf( .23f, .22f,.35f,.26f,-38f,.46f),
        new Shelf( .35f,-.22f,.40f,.34f,-55f,.45f),
        new Shelf(-.23f, .14f,.61f,.45f, 21f,.36f),
        new Shelf(-.26f,-.20f,.34f,.29f, 62f,.49f),
        new Shelf( .16f, .05f,.50f,.35f,-29f,.41f),
        new Shelf( .21f,-.30f,.49f,.33f,-12f,.51f),
        new Shelf(-.04f,-.19f,.44f,.34f, 15f,.47f),
        new Shelf(-.07f, .10f,.38f,.30f, 36f,.52f)
    };

    private static float rise(float p,float start,float end){
        float t=Mathf.clamp((p-start)/(end-start));
        return t*t*(3f-2f*t);
    }

    static void draw(Building core,float progress){
        float size=core.block.size*tilesize, x=core.x, y=core.y;
        float clock=Time.time+core.pos()%271;
        float z=Draw.z();
        Draw.z(Layer.blockOver+.1f);
        var spore=Core.atlas.find("starlight-core-spore");
        // Colonies rooted at the shell grow inward and bud at forks.
        for(int i=0;i<12;i++){
            float a=i*30f+7f, ux=Mathf.cosDeg(a), uy=Mathf.sinDeg(a);
            float start=.09f+.011f*((i*7)%11);
            float front=(progress-start)/.31f;
            if(front<=0)continue;
            float rim=.49f/Math.max(Math.abs(ux),Math.abs(uy));
            float px=x+size*rim*ux,py=y+size*rim*uy;
            for(int j=0;j<6;j++){
                float g=Mathf.clamp(front*6f-j);
                if(g<=0)break;
                float r=size*rim*(1f-(j+1)*.15f), bend=size*.042f*Mathf.sin(j*1.8f+i);
                float nx=x+r*ux-bend*uy,ny=y+r*uy+bend*ux;
                float w=size*(.023f-j*.0026f);
                vein(px,py,Mathf.lerp(px,nx,g),Mathf.lerp(py,ny,g),w*g);
                float fork=rise(front*6f,j+.25f,j+1.5f);
                if(j%2==0 && fork>0){
                    float side=(j+i*2)%4==0?1f:-1f;
                    float bx=px-size*fork*(ux*.055f+side*uy*.105f);
                    float by=py-size*fork*(uy*.055f-side*ux*.105f);
                    vein(px,py,bx,by,w*.62f*fork);
                    float d=size*fork*(.066f+.017f*((i+j)%3));
                    Draw.rect(spore,bx,by,d,d,a);
                }
                if(j==0 || j==3){
                    float d=size*rise(front*6f,j,j+1.4f)*(.118f+.021f*Mathf.sin(i+j));
                    Draw.rect(spore,px,py,d,d,a);
                }
                px=nx;py=ny;

            }
        }
        float mass=rise(progress,.355f,.715f);
        if(mass>0){
            float beat=Mathf.sin(clock*.083f);
            for(int i=0;i<8;i++){
                float start=.60f+.022f*((i*3)%7);
                float g=rise(progress,start,start+.26f);
                if(g>0)hypha(x,y,size,i,clock,g);
            }
            float w=size*mass;
            Draw.rect(spore,x,y,w*.59f,w*.57f);
            var cap=Core.atlas.find("starlight-core-tumor");
            for(var shelf:shelves){
                float g=rise(progress,shelf.start,shelf.start+.18f);
                if(g<=0)continue;
                float offset=size*(.45f+.55f*g);
                Draw.rect(cap,x+offset*shelf.x,y+offset*shelf.y,
                    size*g*shelf.width,size*g*shelf.height*(.85f+.15f*g+.024f*beat),shelf.tilt);
            }
            float heart=size*rise(progress,.54f,.72f)*(.32f+.012f*Mathf.sin(clock*.05f));
            if(heart>0){
                Draw.rect(Core.atlas.find("starlight-core-pith"),x,y,heart,heart);
                Drawf.light(x,y,heart*2.5f,light,.3f+.05f*beat);
            }
            // Fine airborne spores drift up from mature caps.
            for(int i=0;i<12;i++){
                float t=(clock*.009f+i*.383f)%1f;
                float a=i*137f;
                float d=size*.012f*rise(progress,.58f,.85f)*Mathf.sin(t*Mathf.pi);
                if(d<=0)continue;
                Draw.color(i%3==0?light:teal,.78f);
                Fill.circle(x+size*(.42f*Mathf.cosDeg(a)+.05f*Mathf.sin(i+t*5)),
                    y+size*(.4f*Mathf.sinDeg(a)+t*.36f),d);
            }
        }
        Draw.reset();
        Draw.z(z);
    }

    private static void vein(float x,float y,float ex,float ey,float w){
        float dx=ex-x,dy=ey-y;
        float scale=w/Math.max(.0001f,Mathf.len(dx,dy));
        for(int pass=0;pass<2;pass++){
            Draw.color(pass==0?ink:ridge);
            float r=pass==0?1f:.53f;
            float nx=-dy*scale*r,ny=dx*scale*r;
            Fill.quad(x+nx,y+ny,x-nx,y-ny,ex-nx*.64f,ey-ny*.64f,ex+nx*.64f,ey+ny*.64f);
            Fill.circle(x,y,w*r);
        }
        Draw.color();
    }

    // Side hyphae sprout only after the advancing growth front reaches their node.
    private static void hypha(float x,float y,float size,int id,float time,float growth){
        float angle=id*45f+14f+9f*Mathf.sin(id*2.3f), sign=id%2==0?1f:-1f, phase=time*.023f+id*2.4f;
        float length=size*(.60f+.084f*(id%3))/steps;
        xs[0]=x+size*.24f*Mathf.cosDeg(angle);
        ys[0]=y+size*.24f*Mathf.sinDeg(angle);
        for(int k=0;k<=steps;k++){
            float t=k/(float)steps, advance=Mathf.clamp(growth*steps-k);
            widths[k]=size*(.081f-.076f*t)*rise(growth,t-.12f,t+.045f);
            if(k==steps)break;
            float heading=angle+sign*(25f*Mathf.sin(8f*t+id)+8f*Mathf.sin(15f*t+id))
                +t*9f*Mathf.sin(phase+5*t);
            xs[k+1]=xs[k]+advance*length*Mathf.cosDeg(heading);
            ys[k+1]=ys[k]+advance*length*Mathf.sinDeg(heading);
        }
        for(int k=6+id%3;k<=13;k+=3){
            float g=rise(growth,k/(float)steps,Math.min(1f,k/(float)steps+.24f));
            if(g<=0)break;
            float side=k/3==3?-sign:sign;
            float a=angle+side*(44f+10f*Mathf.sin(id+k)+6f*Mathf.sin(phase+k));
            float len=size*g*(k<9?.255f:.16f);
            float mx=xs[k]+len*.56f*Mathf.cosDeg(a), my=ys[k]+len*.56f*Mathf.sinDeg(a);
            float ex=mx+len*.52f*Mathf.cosDeg(a-side*24f), ey=my+len*.52f*Mathf.sinDeg(a-side*24f);
            float w=size*g*(k<9?.031f:.020f);
            twig(xs[k],ys[k],mx,my,ex,ey,w);
            if(k<9){
                split(xs[k],ys[k],mx,my,Mathf.lerp(mx,ex,.6f),Mathf.lerp(my,ey,.6f),w*.38f,id%3==0);
            }
        }
        strand(ink,1f,0);
        strand(shadow,.79f,0);
        strand(ridge,.23f,.30f);
        int m=7+id%4;
        if(growth>(m-2f)/steps){
            float w=widths[m]*.58f*rise(growth,m/(float)steps,(m+2f)/steps);
            split(xs[m-2],ys[m-2],xs[m],ys[m],xs[m+3],ys[m+3],w,id%2==0);
        }
        Draw.color();
    }

    private static void strand(Color color,float scale,float offset){
        Draw.color(color);
        float ax=0,ay=0,bx=0,by=0;
        for(int k=0;k<=steps;k++){
            int lo=Math.max(0,k-1),hi=Math.min(steps,k+1);
            float dx=xs[hi]-xs[lo],dy=ys[hi]-ys[lo];
            if(k>0 && xs[k]==xs[k-1] && ys[k]==ys[k-1])break;
            float w=widths[k]/Math.max(.0001f,Mathf.len(dx,dy));
            float x=xs[k],y=ys[k]+offset*widths[k];
            float cx=x-dy*w*scale,cy=y+dx*w*scale,ex=x+dy*w*scale,ey=y-dx*w*scale;
            if(k>0)Fill.quad(ax,ay,bx,by,ex,ey,cx,cy);
            ax=cx;ay=cy;bx=ex;by=ey;
        }
    }
}
