package starlight.world.blocks;

import arc.Core;
import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.struct.IntSet;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.game.EventType.*;
import mindustry.core.Renderer;
import mindustry.gen.Building;
import mindustry.graphics.Layer;
import mindustry.type.Category;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

import java.util.PriorityQueue;
import static mindustry.Vars.*;
import static starlight.world.blocks.FungalBark.*;

/** Client-side colonies follow real touching buildings. No tiles or rules are edited by the flyover. */
final class Mycelium{
    private static final Seq<Colony> colonies=new Seq<>();
    private static Colony intro;
    private static boolean pending;
    private static float laser=-1;
    private static float time,originX,originY,oldScale;
    private static final float approach=48, growth=186, spread=174, linger=24, retreat=60;
    static void install(){
        Events.on(ResetEvent.class,e->reset());
        Events.on(WorldLoadEvent.class,e->{reset();pending=true;});
        Events.run(Trigger.preDraw,Mycelium::camera);
        Events.run(Trigger.draw,Mycelium::draw);
        Events.run(Trigger.postDraw,Mycelium::restoreLines);
    }

    private static void reset(){
        stopIntro();
        colonies.clear();
        pending=false;
    }

    private static void restoreLines(){
        if(laser<0)return;
        Renderer.laserOpacity=laser;
        laser=-1;
    }

    static boolean showingIntro(){return intro!=null;}

    static void stopIntro(){
        restoreLines();
        if(intro!=null)renderer.setScale(oldScale);
        intro=null;
        pending=false;
    }

    private static boolean allowed(){
        return CoreInfection.localPlanet() && !state.isEditor() && !state.rules.pvp &&
            state.rules.defaultTeam!=state.rules.waveTeam;
    }

    static float maturity(Building b){
        return intro!=null && intro.root==b?Mathf.clamp((time-approach)/growth):1f;
    }

    private static float smooth(float t){
        t=Mathf.clamp(t);
        return t*t*(3-2*t);
    }

    private static void camera(){
        if(!state.isGame() || player==null)return;
        if(!allowed() || state.gameOver || player.team()!=state.rules.defaultTeam){
            stopIntro();
            return;
        }
        if(pending){
            if(renderer.isCutscene() || ui.loadfrag.shown() || netClient.isConnecting() || state.isPaused())return;
            pending=false;
            boolean resuming=false;
            for(var root:state.rules.waveTeam.cores()){
                if(root.inFogTo(player.team()))continue;
                if(root instanceof CoreInfection c && c.spreading())resuming=true;
                var colony=new Colony(root,false);
                colonies.add(colony);
                if(intro==null || colony.score>intro.score)intro=colony;
            }
            if(resuming)intro=null;
            if(intro==null)return;
            time=0;
            var home=player.bestCore();
            originX=home==null?Core.camera.position.x:home.x;
            originY=home==null?Core.camera.position.y:home.y;
            oldScale=renderer.getScale();
        }
        if(intro==null)return;
        if(!intro.valid() || renderer.isCutscene() || intro.root.inFogTo(player.team())){
            stopIntro();
            return;
        }
        if(!state.isPaused())time+=Time.delta;
        float end=approach+growth+linger+(intro.nodes.isEmpty()?0:spread);
        float in=smooth(time/approach),out=smooth((time-end)/retreat);
        float zoom=in*(1-out);
        laser=Renderer.laserOpacity;
        Renderer.laserOpacity*=1f-.94f*zoom;
        renderer.setScale(Mathf.lerp(oldScale,renderer.maxScale(),zoom));
        float x=intro.root.x,y=intro.root.y;
        float distance=intro.front();
        for(var n:intro.route){
            float f=Mathf.clamp((distance-n.parent.dist)/(n.dist-n.parent.dist));
            x=Mathf.lerp(x,n.b.x,f);
            y=Mathf.lerp(y,n.b.y,f);
            if(f<1)break;
        }
        CoreInfection.beginView();
        var pos=Core.camera.position;
        pos.set(Mathf.lerp(originX,x,in),Mathf.lerp(originY,y,in));
        if(out>0){
            float tx=player.dead()?originX:player.x,ty=player.dead()?originY:player.y;
            pos.set(Mathf.lerp(pos.x,tx,out),Mathf.lerp(pos.y,ty,out));
        }
        if(time>=end+retreat)stopIntro();
    }

    private static boolean belt(Building b){
        return b.block instanceof Conveyor || b.block instanceof Duct || b.block instanceof StackConveyor;
    }

    static final class Node implements Comparable<Node>{
        final Building b;
        final Node parent;
        final float dist,cost;
        final int belts,turns;
        Node(Building b,Node parent,float penalty){
            this.b=b;
            this.parent=parent;
            float length=parent==null?0:(parent.b.block.size+b.block.size)*.5f;
            dist=parent==null?0:parent.dist+length;
            cost=parent==null?0:parent.cost+length+penalty;
            belts=(parent==null?0:parent.belts)+(belt(b)?1:0);
            turns=parent==null?0:parent.turns+(belt(b) && belt(parent.b) && b.rotation%2!=parent.b.rotation%2?1:0);
        }
        public int compareTo(Node other){
            int order=Float.compare(cost,other.cost);
            return order!=0?order:Integer.compare(b.pos(),other.b.pos());
        }
    }

    static final class Colony{
        final Building root;
        final Seq<Node> nodes=new Seq<>(), route=new Seq<>();
        float score,extent=1;
        final boolean takeover;
        float age;
        Colony(Building root,boolean takeover){
            this.takeover=takeover;
            this.root=root;
            var seen=new IntSet();
            var queue=new PriorityQueue<Node>();
            queue.add(new Node(root,null,0));
            Node tip=null;
            while(!queue.isEmpty() && (takeover || nodes.size<640)){
                var n=queue.remove();
                if(!seen.add(n.b.pos()))continue;
                if(n.parent!=null){
                    nodes.add(n);
                    extent=Math.max(extent,n.dist);
                    float rank=n.belts==0?n.dist:belt(n.b)?n.belts*10f+n.turns*18f-n.cost+40f:0;
                    if(rank>score){score=rank;tip=n;}
                }
                for(var b:n.b.proximity){
                    if(b.team!=root.team || b instanceof CoreBuild || seen.contains(b.pos()) ||
                        !b.isValid())continue;
                    if(takeover){
                        if(b.dst2(root)>16f*16f*tilesize*tilesize)continue;
                    }else if(b.inFogTo(player.team()))continue;
                    // Prefer the actual transport turns over shortcuts through adjacent rows.
                    boolean parallel=belt(n.b) && belt(b) && b.front()!=n.b && n.b.front()!=b;
                    boolean line=b.block.category==Category.distribution;
                    var next=new Node(b,n,parallel?40:line?0:6);
                    if(takeover || next.dist<=32)queue.add(next);
                }
            }
            if(takeover)nodes.sort((a,b)->Float.compare(a.dist,b.dist));
            for(;tip!=null && tip.parent!=null;tip=tip.parent)route.add(tip);
            route.reverse();
        }
        float speed(){
            // A parent must switch teams at least one tick before its child.
            return Math.min(1f,Math.max(1f/7f,extent/120f));
        }
        boolean valid(){
            return root.isValid() && root.team==state.rules.waveTeam;
        }
        float front(){
            return extent*Mathf.clamp((time-approach-growth)/spread);
        }
    }

    static void captured(Colony colony){
        colonies.removeAll(c->c.root==colony.root);
        colonies.add(colony);
    }

    private static void draw(){
        if(colonies.isEmpty() || !allowed())return;
        float z=Draw.z();
        Draw.z(Layer.blockOver+.05f);
        var cam=Core.camera;
        colonies.removeAll(c->!c.valid());
        for(var colony:colonies){
            float front=Float.MAX_VALUE;
            if(colony==intro)front=colony.front();
            else if(colony.takeover){
                if(!state.isPaused())colony.age+=Time.delta;
                front=colony.age*colony.speed();
            }
            for(var n:colony.nodes){
                var b=n.b;
                var a=n.parent.b;
                if(front<=n.parent.dist || Math.abs(b.x-cam.position.x)>cam.width/2+80 ||
                    Math.abs(b.y-cam.position.y)>cam.height/2+80 || !b.isValid() || !a.isValid() ||
                    a.team!=colony.root.team || (b.team!=a.team && !(colony.takeover &&
                        front<n.dist+2f && b.team==state.rules.defaultTeam)) || b.inFogTo(player.team()) || a.inFogTo(player.team()))continue;
                float g=Mathf.clamp((front-n.parent.dist)/(n.dist-n.parent.dist));
                trace(a,b,g);
            }
        }
        Draw.reset();
        Draw.z(z);
    }

    // Split at the shared edge so that even an off-centre factory port stays on the footprint.
    private static void trace(Building a,Building b,float g){
        float half=a.block.size*tilesize*.5f,other=b.block.size*tilesize*.5f;
        float dx=b.x-a.x,dy=b.y-a.y;
        boolean horizontal=Math.abs(dx)>Math.abs(dy);
        float px=horizontal?a.x+Math.signum(dx)*half:(half>other?b.x:a.x);
        float py=horizontal?(half>other?b.y:a.y):a.y+Math.signum(dy)*half;
        int seed=b.pos()*0x9e3779b9+Integer.rotateLeft(a.pos(),13);
        seed^=seed>>>16;
        float split=half/(half+other);
        float r=1.32f+Mathf.randomSeedRange(seed,.22f);
        // Neighbouring halves meet at a single displaced port, inside the shared edge.
        float shift=Mathf.randomSeedRange(seed+18,1.05f);
        if(horizontal)py+=shift;
        else px+=shift;
        // Grow from beneath the core cap too. Join normals can differ at both the port
        // and the building centre, so bridge the outer and inner skins independently.
        float first=Mathf.clamp(g/split);
        filament(a.x,a.y,px,py,first,seed,r);
        if(!(a instanceof CoreBuild))joint(a.x,a.y,r*smooth(first*3));
        if(g<=split)return;
        float t=(g-split)/(1-split);
        filament(px,py,b.x,b.y,t,seed+71,r);
        joint(px,py,r);
        if(t>.8f)joint(b.x,b.y,r*smooth((t-.8f)*5));
    }

    private static void joint(float x,float y,float r){
        if(r<.01f)return;
        float z=Draw.z();
        Draw.z(z-.01f);
        Draw.color(ink);
        Fill.circle(x,y,r*1.02f);
        Draw.z(z+.01f);
        Draw.color(shadow);
        Fill.circle(x,y,r*.74f);
        Draw.color();
        Draw.z(z);
    }

    private static void filament(float x,float y,float ex,float ey,float progress,int seed,float radius){
        float dx=ex-x,dy=ey-y,len=Mathf.len(dx,dy);
        if(len<.01f)return;
        float nx=-dy/len,ny=dx/len;
        float bend=Mathf.randomSeedRange(seed,Math.min(2.1f,len*.22f));
        float mx=x+dx*.52f+nx*bend,my=y+dy*.52f+ny*bend;
        if((seed&3)==0 || len>7){
            float g=smooth((progress-.34f)/.66f);
            float side=(seed&8)==0?1:-1;
            float bx=x+.34f*dx+nx*bend*.8976f,by=y+.34f*dy+ny*bend*.8976f;
            float reach=g*side*(1.7f+Mathf.randomSeedRange(seed+13,.68f));
            float tx=bx+dx*.21f*g+nx*reach,ty=by+dy*.21f*g+ny*reach;
            twig(bx,by,tx,ty,tx+dx*.32f*g+nx*reach*.23f,ty+dy*.32f*g+ny*reach*.23f,radius*.6f*g);
        }
        // Draw a continuous strip with a tapered growth front and a raised purple facet.
        float ax=x,ay=y,aw=radius*smooth(progress*3);
        int count=Math.max(4,(int)(len/2));
        for(int i=1;i<=count;i++){
            float t=Math.min(progress,i/(float)count);
            float offset=4*t*(1-t)*bend;
            float bx=x+t*dx+nx*offset,by=y+t*dy+ny*offset;
            float bw=radius*(1-.18f*Mathf.sin(Mathf.pi*t))*smooth((progress-t)*3+progress*progress);
            Draw.color(ink);
            Fill.quad(ax+nx*aw,ay+ny*aw,ax-nx*aw,ay-ny*aw,bx-nx*bw,by-ny*bw,bx+nx*bw,by+ny*bw);
            Draw.color(shadow);
            Fill.quad(ax+nx*aw*.8f,ay+ny*aw*.8f,ax-nx*aw*.74f,ay-ny*aw*.74f,
                bx-nx*bw*.74f,by-ny*bw*.74f,bx+nx*bw*.8f,by+ny*bw*.8f);
            Draw.color(ridge);
            Fill.quad(ax+nx*aw*.76f,ay+ny*aw*.76f,ax+nx*aw*.42f,ay+ny*aw*.42f,
                bx+nx*bw*.42f,by+ny*bw*.42f,bx+nx*bw*.76f,by+ny*bw*.76f);
            ax=bx;ay=by;aw=bw;
            if(t>=progress)break;
        }
        Draw.color();
        if((seed&2)==0 || len>6){
            float g=smooth((progress-.55f)/.43f);
            split(x,y,mx,my,ax,ay,radius*.56f*g,(seed&16)==0);
        }
    }
}
