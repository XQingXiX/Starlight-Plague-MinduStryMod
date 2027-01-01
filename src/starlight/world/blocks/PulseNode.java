package starlight.world.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.core.Renderer;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.world.blocks.power.PowerNode;

/** Both node sizes share vanilla link handling. Only the long-range end paints a braid. */
public class PulseNode extends PowerNode{
    public boolean pulse;
    private static final Color blue=Color.valueOf("55baff"), gold=Color.valueOf("ffb744");

    public PulseNode(String name){
        super(name);
        buildType=PulseBuild::new;
    }

    @Override public void init(){
        super.init();
        if(pulse) clipSize=Math.max(clipSize,2f*laserRange*Vars.tilesize+48f);
    }

    @Override public void drawLaser(float x,float y,float x2,float y2,int from,int to){
        // Vanilla chooses the newer node to draw. A later-built Lumen node must not
        // add its own straight line over a relay's particles.
        if(!pulse && Vars.world.buildWorld(x2,y2) instanceof PulseBuild other && other.isRelay())return;
        super.drawLaser(x,y,x2,y2,from,to);
    }

    public class PulseBuild extends PowerNodeBuild{
        boolean isRelay(){return pulse;}

        @Override public void draw(){
            if(!pulse){super.draw();return;}
            if(Renderer.laserOpacity<=.001f || isPayload() || team==Team.derelict)return;
            float z=Draw.z();
            Draw.z(powerLayer);
            for(int i=0;i<power.links.size;i++){
                Building other=Vars.world.build(power.links.get(i));
                if(other==null || other.team!=team || (other.block==block && other.pos()<pos()))continue;
                braid(x,y,other.x,other.y,block.size,other.block.size);
            }
            Draw.reset();
            Draw.z(z);
        }
    }

    private static void braid(float x,float y,float tx,float ty,int from,int to){
        float dx=tx-x,dy=ty-y,len=Mathf.len(dx,dy);
        if(len<1f)return;
        dx/=len;dy/=len;
        float inset=from*Vars.tilesize*.5f-1.5f;
        x+=dx*inset;y+=dy*inset;
        len-=inset+to*Vars.tilesize*.5f-1.5f;
        if(len<1f)return;

        // Project the camera onto the link. Keep sampling anchored to the source
        // so particles don't jump as the camera moves along a 200-tile connection.
        var cam=Core.camera;
        float cx=cam.position.x-x,cy=cam.position.y-y;
        float mid=cx*dx+cy*dy, half=(cam.width*Math.abs(dx)+cam.height*Math.abs(dy))*.5f+6f;
        if(Math.abs(cx*dy-cy*dx)>(cam.width*Math.abs(dy)+cam.height*Math.abs(dx))*.5f+6f)return;
        float start=Math.max(0f,mid-half),end=Math.min(len,mid+half);
        if(end<=start)return;
        float step=Mathf.clamp(cam.width/Core.graphics.getWidth()*3.8f,1.45f,5f);
        float amplitude=Math.min(2.45f,len*.13f);
        float wave=2f*Mathf.pi/Math.min(38f,Math.max(12f,len));
        float spin=Time.time*(2f*Mathf.pi/170f);
        float offset=(Time.time*(37f*1.45f/170f))%step;
        float first=Math.max(0f,Mathf.floor((start-offset)/step)*step)+offset;
        for(float d=first;d<=end;d+=step){
            float phase=d*wave-spin;
            float depth=Mathf.cos(phase);
            float side=Mathf.sin(phase)*amplitude*Mathf.clamp(Math.min(d,len-d)/6f);
            float spark=Mathf.maxZero(Mathf.cos(d*.115f-spin*3f));
            spark*=spark;
            spark=spark*spark*spark;
            for(int pass=0;pass<2;pass++){
                int sign=(depth>0f)==(pass==1)?1:-1;
                float front=.5f+.5f*sign*depth;
                float radius=(.48f+.28f*front+.34f*spark)*Math.max(1f,step*.45f);
                float px=x+dx*d-dy*side*sign,py=y+dy*d+dx*side*sign;
                Draw.color(sign>0?blue:gold,Color.white,.15f*front+.55f*spark);
                float alpha=Renderer.laserOpacity*(.48f+.52f*front);
                Draw.alpha(alpha*.17f);
                Fill.square(px,py,radius*1.85f,45f);
                Draw.alpha(alpha);
                Fill.square(px,py,radius,45f);
            }
        }
    }
}
