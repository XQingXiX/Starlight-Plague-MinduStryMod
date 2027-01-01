package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.math.geom.Point2;
import arc.struct.Seq;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.core.Renderer;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.world.Block;
import mindustry.world.consumers.ConsumeLiquidFilter;
import mindustry.world.meta.BlockGroup;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.tilesize;

/** Power-node controls, but links belong to the liquid network alone. */
public class ParticleFieldEmitter extends Block{
    public int rangeTiles, maxLinks;
    public float flowRate;
    private static final Color red=Color.valueOf("ff4559"), core=Color.valueOf("52162d");
    private static final float trace=.00001f;

    public ParticleFieldEmitter(String name){
        super(name);
        update=solid=hasLiquids=outputsLiquid=configurable=true;
        group=BlockGroup.liquids;
        schematicPriority=-10;
        ignoreResizeConfig=true;
        canOverdrive=false;
        buildType=EmitterBuild::new;
        config(Integer.class, (EmitterBuild b, Integer pos)->b.toggle(Vars.world.build(pos)));
        config(Point2[].class, (EmitterBuild b, Point2[] points)->b.replace(points));
        configClear((EmitterBuild b)->b.disconnect());
    }

    @Override public void init(){
        super.init();
        clipSize=Math.max(clipSize,2f*rangeTiles*tilesize+24f);
    }

    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.linkRange, rangeTiles, StatUnit.blocks);
        stats.add(Stat.powerConnections, maxLinks);
        stats.add(Stat.output, flowRate, StatUnit.liquidSecond);
    }

    @Override public void drawPlace(int x,int y,int rotation,boolean valid){
        super.drawPlace(x,y,rotation,valid);
        Drawf.dashCircle(x*tilesize+offset,y*tilesize+offset,rangeTiles*tilesize,red);
    }

    private static class Link{
        final int pos;
        float demand, glow;
        Liquid fluid;
        Link(int pos){this.pos=pos;}
    }

    public class EmitterBuild extends Building{
        private final Seq<Link> links=new Seq<>();
        private Liquid passing;
        private float pulse;

        private Link link(int pos){
            for(int i=0;i<links.size;i++)if(links.get(i).pos==pos)return links.get(i);
            return null;
        }

        private boolean reachable(Building b){
            return b!=null && b!=this && b.team==team && team!=Team.derelict && !b.isPayload()
                && b.liquids!=null && within(b,rangeTiles*tilesize);
        }

        private boolean target(Building b){
            if(!reachable(b))return false;
            if(b instanceof EmitterBuild)return true;
            switch(b.block.category){
                case crafting, production, units, power -> {
                    for(boolean input:b.block.liquidFilter)if(input)return true;
                }
                default -> {}
            }
            return false;
        }

        private void connect(Building other){
            if(links.size>=maxLinks || !target(other) || link(other.pos())!=null)return;
            if(other instanceof EmitterBuild peer && peer.link(pos())==null){
                if(peer.links.size>=maxLinks)return;
                peer.links.add(new Link(pos()));
            }
            links.add(new Link(other.pos()));
        }

        private void unlink(Link l){
            links.remove(l,true);
            if(Vars.world.build(l.pos) instanceof EmitterBuild peer){
                Link back=peer.link(pos());
                if(back!=null)peer.links.remove(back,true);
            }
        }

        private void disconnect(){
            while(links.any())unlink(links.peek());
        }

        private void toggle(Building other){
            if(other==null || isPayload())return;
            Link old=link(other.pos());
            if(old!=null)unlink(old);
            else connect(other);
        }

        private void replace(Point2[] points){
            disconnect();
            if(isPayload())return;
            for(int i=0;i<Math.min(points.length,maxLinks);i++){
                Point2 p=points[i];
                if(p!=null)connect(Vars.world.build(tileX()+p.x,tileY()+p.y));
            }
        }

        @Override public Point2[] config(){
            Point2[] result=new Point2[links.size];
            for(int i=0;i<links.size;i++)result[i]=Point2.unpack(links.get(i).pos).sub(tileX(),tileY());
            return result;
        }

        @Override public boolean onConfigureBuildTapped(Building other){
            if(other==this){
                Seq<Point2> points=new Seq<>();
                if(links.isEmpty()){
                    Seq<Building> nearby=new Seq<>();
                    Vars.indexer.eachBlock(this,rangeTiles*tilesize,this::target,nearby::add);
                    nearby.sort(b->dst2(b));
                    for(Building b:nearby){
                        if(b instanceof EmitterBuild peer && peer.links.size>=maxLinks)continue;
                        if(liquids.currentAmount()>trace && !matches(b,liquids.current()))continue;
                        points.add(new Point2(b.tileX()-tileX(),b.tileY()-tileY()));
                        if(points.size==maxLinks)break;
                    }
                }
                configure(points.toArray(Point2.class));
                deselect();
                return false;
            }
            if(!target(other))return true;
            configure(other.pos());
            return false;
        }

        @Override public void onRemoved(){
            disconnect();
            super.onRemoved();
        }

        @Override public void pickedUp(){
            disconnect();
            super.pickedUp();
        }

        @Override public boolean acceptLiquid(Building source,Liquid fluid){
            return source!=null && source.team==team && enabled && liquids.get(fluid)<liquidCapacity
                && (liquids.current()==fluid || liquids.currentAmount()<=trace);
        }

        @Override public void handleLiquid(Building source,Liquid fluid,float amount){
            if(!acceptLiquid(source,fluid) || amount<=0f)return;
            if(liquids.current()!=fluid)liquids.clear();
            super.handleLiquid(source,fluid,Math.min(amount,liquidCapacity-liquids.get(fluid)));
        }

        private boolean matches(Building b,Liquid fluid){
            if(!b.enabled || !b.acceptLiquid(this,fluid))return false;
            if(b instanceof EmitterBuild)return true;
            if(!b.block.consumesLiquid(fluid))return false;
            // Alternative coolants share a slot. Independent recipe inputs and
            // the factory's own liquid output must not lock one another out.
            for(var c:b.block.consumers){
                if(c instanceof ConsumeLiquidFilter filter && filter.consumes(fluid)){
                    Liquid active=filter.getConsumed(b);
                    if(active!=null && active!=fluid && b.liquids.get(active)>trace)return false;
                }
            }
            return true;
        }

        @Override public void updateTile(){
            if(isPayload())return;
            pulse=Math.max(0f,pulse-Time.delta);
            Liquid fluid=liquids.current();
            float available=liquids.currentAmount(), limit=flowRate*delta()/60f, total=0f, relayDemand=0f;
            for(int i=links.size-1;i>=0;i--){
                Link l=links.get(i);
                Building b=Vars.world.build(l.pos);
                if(!reachable(b) || b.pos()!=l.pos || (b instanceof EmitterBuild peer && peer.link(pos())==null)){
                    unlink(l);
                    continue;
                }
                l.glow=Math.max(0f,l.glow-Time.delta);
                l.demand=0f;
                if(!enabled || available<=0f || !matches(b,fluid))continue;
                float stored=b.liquids.get(fluid);
                float room=b.block.liquidCapacity-stored;
                // Equalize only the pressure difference. No recursive forwarding
                // or double delivery around cycles, even when both ends are fed.
                if(b instanceof EmitterBuild)room=Math.min(room,(available-stored)*.5f);
                l.demand=Mathf.clamp(room,0f,limit);
                if(b instanceof EmitterBuild)relayDemand+=l.demand;
                else total+=l.demand;
            }
            // Multiple lower-pressure neighbours must not drain the source and
            // send the same liquid straight back on their next update.
            float relayScale=relayDemand>0f?Math.min(1f,available*.5f/relayDemand):1f;
            total+=relayDemand*relayScale;
            if(total<=0f)return;
            float share=Math.min(1f,available/total);
            for(int i=0;i<links.size;i++){
                Link l=links.get(i);
                if(l.demand<=0f)continue;
                Building b=Vars.world.build(l.pos);
                float sent=Math.min(liquids.get(fluid),share*l.demand);
                if(b instanceof EmitterBuild)sent*=relayScale;
                if(sent<=0f)continue;
                b.handleLiquid(this,fluid,sent);
                liquids.remove(fluid,sent);
                if(b instanceof EmitterBuild peer)peer.link(pos()).glow=0f;
                l.fluid=fluid;
                l.glow=10f;
                passing=fluid;
                pulse=10f;
            }
        }

        @Override public void drawSelect(){
            super.drawSelect();
            Drawf.dashCircle(x,y,rangeTiles*tilesize,red);
        }

        @Override public void drawConfigure(){
            Drawf.circles(x,y,size*tilesize*.55f,Pal.accent);
            Drawf.dashCircle(x,y,rangeTiles*tilesize,red);
            Vars.indexer.eachBlock(this,rangeTiles*tilesize,this::target,b->{
                boolean linked=link(b.pos())!=null;
                Drawf.square(b.x,b.y,b.block.size*tilesize*.5f+1.5f,0f,linked?Pal.place:Pal.accent);
                if(linked)Drawf.dashLine(red,x,y,b.x,b.y);
            });
        }

        @Override public void draw(){
            super.draw();
            if(isPayload())return;
            float z=Draw.z();
            Draw.z(Layer.blockOver);
            Liquid visible=liquids.currentAmount()>trace?liquids.current():pulse>0f?passing:null;
            if(visible!=null){
                Draw.color(visible.color);
                Fill.poly(x,y,8,2.15f,22.5f);
                Draw.color(Color.white,.46f);
                Fill.square(x+.45f,y+.58f,.52f,45f);
                Draw.reset();
            }
            if(Renderer.laserOpacity>.001f){
                Draw.z(Layer.power);
                for(int i=0;i<links.size;i++){
                    Link l=links.get(i);
                    Building b=Vars.world.build(l.pos);
                    if(!reachable(b))continue;
                    if(b instanceof EmitterBuild peer){
                        if(pos()>peer.pos())continue;
                        Link back=peer.link(pos());
                        if(back!=null && back.glow>0f){
                            channel(peer,this,back);
                            continue;
                        }
                    }
                    channel(this,b,l);
                }
            }
            Draw.reset();
            Draw.z(z);
        }

        @Override public void write(Writes out){
            super.write(out);
            out.b(links.size);
            for(int i=0;i<links.size;i++)out.i(links.get(i).pos);
        }

        @Override public void read(Reads in,byte revision){
            super.read(in,revision);
            links.clear();
            int count=in.ub();
            for(int i=0;i<count;i++){
                int p=in.i();
                if(links.size<maxLinks && link(p)==null)links.add(new Link(p));
            }
        }
    }

    private static void channel(Building a,Building b,Link link){
        float dx=b.x-a.x,dy=b.y-a.y,length=Mathf.len(dx,dy);
        if(length<1f)return;
        dx/=length;
        dy/=length;
        float edge=tilesize*.5f/Math.max(Math.abs(dx),Math.abs(dy));
        float inset=a.block.size*edge-1.5f;
        float x=a.x+dx*inset,y=a.y+dy*inset;
        length-=inset+b.block.size*edge-1.5f;
        if(length<=0f)return;
        float tx=x+dx*length,ty=y+dy*length;
        float opacity=Renderer.laserOpacity;
        Draw.color(red,opacity*.2f);
        Lines.stroke(2.4f);
        Lines.line(x,y,tx,ty,false);
        Draw.color(red,opacity*.88f);
        Lines.stroke(1.58f);
        Lines.line(x,y,tx,ty,false);
        Draw.color(core,opacity);
        Lines.stroke(1.02f);
        Lines.line(x,y,tx,ty,false);
        if(link.glow<=0f)return;
        float pitch=Math.min(6f,length*.5f);
        float offset=(Time.time*.48f+a.id%7)%pitch;
        float strength=opacity*Math.min(1f,link.glow*.3f);
        float tail=Math.min(1.45f,pitch*.35f);
        Lines.stroke(.48f);
        for(float d=offset;d<length;d+=pitch){
            float px=x+d*dx,py=y+d*dy;
            float span=Math.min(d,tail);
            Draw.color(link.fluid.color,strength*.55f);
            Lines.line(px-dx*span,py-dy*span,px,py,false);
            Draw.color(link.fluid.color,strength);
            Fill.circle(px,py,.5f);
            Draw.color(Color.white,.55f*strength);
            Fill.circle(px+.14f*dx,py+.14f*dy,.2f);
        }
    }
}
