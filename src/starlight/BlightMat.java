package starlight;

import arc.Core;
import starlight.world.blocks.CultivatedMat;
import arc.Events;
import mindustry.game.EventType;
import mindustry.game.Team;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.Color;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.math.geom.Geometry;
import arc.struct.Seq;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Blocks;
import mindustry.content.Planets;
import mindustry.gen.Groups;
import mindustry.gen.Building;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BuildVisibility;

import static mindustry.Vars.*;

public class BlightMat extends Block{
    private final TextureRegion[] edges = new TextureRegion[8], buds = new TextureRegion[12];
    private final TextureRegion[] scales = new TextureRegion[6];
    private TextureRegion heart, fold, cultivatedHeart;

    private final BlightColony colony;
    static final Color root = Color.valueOf("50425f");
    private static final String sealPacket="starlight-purge-seal";
    private static final Color dormant=Color.valueOf("537f81");
    private static final Color vein = Color.valueOf("79e1d6");

    // One bucket per simulation tick. Every edge gets its actual elapsed time.
    private static final int phases=12, fullMask=0x1ff;
    private final Seq<Seq<MatBuild>> rim=new Seq<>();
    private final Seq<MatBuild> dirty=new Seq<>();
    private long tick;
    private float fraction;
    private int patches;

    public BlightMat(){
        super("blight-mat");
        health = 180;
        suppressable = true;
        envEnabled = mindustry.world.meta.Env.any;
        placeableLiquid = true;
        // Destructible buildings keep their tile, health and index without Groups.build updates.
        update = false;
        destructible = true;
        solid = rebuildable = hasShadow = drawTeamOverlay = false;
        buildVisibility = BuildVisibility.hidden;
        buildType = MatBuild::new;
        colony = new BlightColony(this);
        for(int i=0;i<phases;i++)rim.add(new Seq<MatBuild>(false,16));
        Events.on(EventType.ResetEvent.class,e->clearRim());
        Events.on(EventType.WorldLoadEvent.class,e->{
            clearRim();
            // Tile events are suppressed while the world is being generated or restored.
            for(Tile tile:world.tiles)if(tile.build instanceof MatBuild patch){
                if(tile.block()==this)patches++;
                patch.mask=-1;
                if(!net.client())refresh(patch);
            }
        });
        Events.on(EventType.TilePreChangeEvent.class,e->{
            if(e.tile.block()==this)patches--;
            if(membrane(e.tile.block()))invalidateAround(e.tile);
        });
        Events.on(EventType.TileChangeEvent.class,e->{
            if(e.tile.block()==this)patches++;
            if(membrane(e.tile.block()))invalidateFootprint(e.tile);
        });
        Events.on(EventType.BuildTeamChangeEvent.class,e->{
            if(membrane(e.build.block))invalidateFootprint(e.build.tile);
        });
        Events.run(EventType.Trigger.afterGameUpdate,this::advanceRim);
    }

    private boolean membrane(Block block){
        return block instanceof CultivatedMat || colony.tissue(block);
    }

    private void clearRim(){
        for(var bucket:rim){
            for(var patch:bucket)patch.index=-1;
            bucket.clear();
        }
        for(var patch:dirty)patch.queued=false;
        dirty.clear();
        patches=0;
        fraction=0;
        tick=0;
    }

    private void invalidateFootprint(Tile tile){
        if(tile.block().size==1)invalidateAround(tile);
        else tile.getLinkedTiles(this::invalidateAround);
    }

    private void invalidateAround(Tile tile){
        if(tile.build instanceof MatBuild patch)patch.invalidate();
        for(var dir:Geometry.d8){
            Tile other=tile.nearby(dir);
            if(other!=null && other.build instanceof MatBuild patch)patch.invalidate();
        }
    }

    private void refresh(MatBuild patch){
        patch.queued=false;
        boolean active=!patch.sealed && patch.tile!=null && !patch.isPayload() && patch.isValid() && patch.links()!=fullMask;
        if(active && patch.index<0){
            patch.phase=(budHash(patch.tile)>>>1)%phases;
            var bucket=rim.get(patch.phase);
            patch.index=bucket.size;
            patch.last=tick;
            bucket.add(patch);
        }else if(!active && patch.index>=0){
            var bucket=rim.get(patch.phase);
            bucket.remove(patch.index);
            if(patch.index<bucket.size)bucket.get(patch.index).index=patch.index;
            patch.index=-1;
            patch.elapsed=0;
        }
    }

    private void advanceRim(){
        if(net.client() || state.isEditor() || !state.isGame() || state.isPaused())return;
        boolean wildPaused=campaignBlocked();
        fraction+=Time.delta;
        while(fraction>=1f){
            fraction-=1f;
            // Defer membership changes until between batches. Growth can replace an
            // entire 3x3 area while we are still iterating the current bucket.
            for(int i=0;i<dirty.size;i++)refresh(dirty.get(i));
            dirty.clear();
            var bucket=rim.get((int)(++tick%phases));
            for(int i=0;i<bucket.size;i++){
                var patch=bucket.get(i);
                float delta=tick-patch.last;
                patch.last=tick;
                if(wildPaused && !(patch.block instanceof CultivatedMat))continue;
                if(patch.isValid() && (patch.enabled || !patch.block.noUpdateDisabled))patch.advance(delta);
            }
        }
    }

    // Leave saved buildings intact. Custom maps can still use hand-placed colonies.
    static boolean campaignBlocked(){
        var sector=state.rules.sector;
        return sector!=null && sector.planet==Planets.serpulo;
    }

    void seedWave(){
        var rules = state.rules;
        if(net.client() || !rules.waves || rules.editor || rules.pvp || rules.tags.containsKey(name)) return;
        var planet = rules.sector == null ? rules.planet : rules.sector.planet;
        if(planet == null || planet == Planets.serpulo || spawner.getSpawns().isEmpty()) return;
        if(patches>0 || Groups.build.contains(b -> colony.tissue(b.block))){
            rules.tags.put(name,"present");
            return;
        }
        for(Tile spawn : spawner.getSpawns()){
            // Keep the marker itself free. Stop after a single successful seed per save.
            for(int r=1;r<=8;r++){
                Tile choice = null;
                int count = 0;
                for(int dx=-r;dx<=r;dx++) for(int dy=-r;dy<=r;dy++){
                    if(Math.max(Math.abs(dx),Math.abs(dy))!=r) continue;
                    Tile t = world.tile(spawn.x+dx,spawn.y+dy);
                    if(t!=null && t.block()==Blocks.air && t.overlay()!=Blocks.spawn && Mathf.random(++count-1)==0) choice=t;
                }
                if(choice!=null){
                    choice.setNet(this,rules.waveTeam,0);
                    rules.tags.put(name,"seeded");
                    return;
                }
            }
        }
    }

    @Override
    public void load(){
        super.load();
        for(int i=0;i<edges.length;i++) edges[i] = Core.atlas.find(name+"-edge-"+i);
        for(int i=0;i<scales.length;i++) scales[i] = Core.atlas.find(name+"-scale-"+i);
        fold = Core.atlas.find(name + "-fold");
        for(int i=0;i<buds.length;i++) buds[i] = Core.atlas.find(name+"-bud-"+i);
        heart = Core.atlas.find(name + "-heart");
        cultivatedHeart=Core.atlas.find("starlight-cultivated-mat-heart");
    }

    private int connections(Tile tile){
        // Geometry.d8 starts east and proceeds counterclockwise. The ninth
        // bit wraps east around to the last (south-east) quarter.
        int mask = 0;
        for(int i=0;i<8;i++){
            Tile next = tile.nearby(Geometry.d8[i]);
            if(next != null && next.team() == tile.team() && membrane(next.block())) mask |= 1 << i;
        }
        mask |= (mask & 1) << 8;
        return mask;
    }

    private void drawSkin(float x, float y, int mask){
        for(int q=0;q<4;q++){
            var corner = Geometry.d8[q*2+1];
            Draw.rect(edges[(mask >> (2*q)) & 7], x+2*corner.x, y+2*corner.y, 4f, 4f, 90f*q);
        }
    }

    // The same tissue owns each join regardless of what grows on top of it.
    void drawTissue(Tile tile, float x, float y, boolean branches, boolean nucleus){
        int mask = tile.build instanceof MatBuild patch ? patch.links() : connections(tile);
        float z = Draw.z();
        float phase = Time.time*.065f + tile.x*.72f + tile.y*.43f;
        float pulse = Mathf.sin(phase), swell = Mathf.sin(phase+1.7f);
        if(nucleus && tile.build instanceof MatBuild patch && patch.sealed)pulse=swell=0f;
        float angle = ((tile.x*31 + tile.y*17) & 3)*90f;
        boolean farmed=tile.block() instanceof CultivatedMat;
        if(mask == 0 && nucleus){
            Draw.rect(farmed ? tile.block().region : region, x, y, 7.85f+.44f*pulse, 7.85f+.44f*swell, angle);
        }else{
            drawSkin(x,y,mask);
            // Only the lower tile owns a diagonal join. Straight neighbors
            // already share a full-width, borderless purple surface.
            Draw.z(z+.001f);
            if((mask & 7)==2) Draw.rect(fold,x+4f,y+4f,8f,8f);
            if(((mask >> 2) & 7)==2) Draw.rect(fold,x-4f,y+4f,8f,8f,90f);

            int hash = budHash(tile);
            angle = ((hash >>> 12) & 3)*90f;
            // Each seam is decorated once, by its west or south tile.
            // The four-way junction and the two diagonal folds share this layer.
            Draw.z(z+.0015f);
            float size = 3.7f + .18f*swell;
            if((mask & 1)!=0) Draw.rect(scales[(hash >>> 16)%scales.length],
                x+4f, y+((hash & 3)-1.5f)*.55f, size, size, 180f*((hash >>> 2)&1));
            if((mask & 4)!=0) Draw.rect(scales[(hash >>> 8)%scales.length],
                x+(((hash >>> 20)&3)-1.5f)*.55f, y+4f, size, size, 90f+180f*((hash >>> 3)&1));
            if((mask & 7)==7) Draw.rect(scales[(hash >>> 22)%scales.length],
                x+4f, y+4f, size*1.18f, size*1.18f, angle+45f);
            if((mask & 7)==2) Draw.rect(scales[(hash >>> 13)%scales.length], x+4f, y+4f, size, size, -45f);
            if(((mask >> 2) & 7)==2) Draw.rect(scales[(hash >>> 17)%scales.length], x-4f, y+4f, size, size, 45f);
            if(branches){
                Draw.z(z+.002f);
                Draw.rect(buds[(hash >>> 4) % buds.length], x, y, 7.85f+.44f*pulse, 7.85f+.44f*swell, angle);
            }
        }
        if(nucleus){
            Draw.z(z+.003f);
            Draw.rect(farmed ? cultivatedHeart : heart, x+.26f*swell, y+.25f*pulse, 8f+pulse, 8f+swell, angle+9f*swell);
        }
        Draw.z(z);
    }

    private int budHash(Tile tile){
        int hash = tile.pos()*0x9e3779b9;
        hash ^= hash >>> 16;
        hash *= 0x85ebca6b;
        return hash ^ (hash >>> 16);
    }

    // Keep the original orientation and phase while a factory gathers its surrounding spores.
    void drawBud(Tile tile, float x, float y, float scale){
        int hash = budHash(tile);
        float angle = ((hash >>> 12)&3)*90f;
        float phase = Time.time*.065f + tile.x*.72f + tile.y*.43f;
        float pulse = Mathf.sin(phase), swell = Mathf.sin(phase+1.7f);
        Draw.rect(buds[(hash >>> 4)%buds.length],x,y,(7.85f+.44f*pulse)*scale,(7.85f+.44f*swell)*scale,angle);
        Draw.rect(heart,x+.26f*swell*scale,y+.25f*pulse*scale,(8f+pulse)*scale,(8f+swell)*scale,angle+9f*swell);
    }

    // Seal the actual buildings, not their coordinates. Destroying a patch
    // and subsequently placing another one starts a fresh patch.
    static abstract class TissueBuild extends Building{
        boolean sealed;
    }

    public static boolean canSeal(Building build){
        return build instanceof MatBuild patch && !patch.sealed && patch.isValid();
    }

    // A tile is touched when the closest point on its square lies in the mist.
    // Sync only the newly affected tiles, in one packet per contact scan.
    public static void sealTouched(Team owner,float x,float y,float radius){
        if(net.client() || radius<=0f)return;
        float half=tilesize*.5f, reach=radius+half;
        int left=Mathf.ceil((x-reach)/tilesize),right=Mathf.floor((x+reach)/tilesize);
        int bottom=Mathf.ceil((y-reach)/tilesize),top=Mathf.floor((y+reach)/tilesize);
        StringBuilder changed=null;
        for(int tx=left;tx<=right;tx++)for(int ty=bottom;ty<=top;ty++){
            var b=world.build(tx,ty);
            if(!canSeal(b) || b.team==owner || b.team==Team.derelict)continue;
            float dx=Math.max(0f,Math.abs(b.x-x)-half),dy=Math.max(0f,Math.abs(b.y-y)-half);
            if(dx*dx+dy*dy>radius*radius)continue;
            applySeal((MatBuild)b);
            if(net.server()){
                if(changed==null)changed=new StringBuilder();
                else changed.append(',');
                changed.append(b.pos());
            }
        }
        if(changed!=null)mindustry.gen.Call.clientPacketReliable(sealPacket,changed.toString());
    }

    static void installSealSync(){
        if(!headless)netClient.addPacketHandler(sealPacket,value->{
            if(!net.client() || !state.isGame())return;
            for(String pos:value.split(",")){
                var patch=world.build(arc.util.Strings.parseInt(pos,-1));
                if(canSeal(patch))applySeal((MatBuild)patch);
            }
        });
    }

    private static void applySeal(MatBuild patch){
        patch.sealed=true;
        patch.invalidate();
        if(!headless)mindustry.content.Fx.heal.at(patch.x,patch.y,0f,vein);
    }

    public class MatBuild extends TissueBuild{
        // Derived from the live neighborhood. Never persist across a load.
        private int index=-1, phase, mask=-1;
        private long last;
        private boolean queued;

        private int links(){
            if(mask<0)mask=connections(tile);
            return mask;
        }

        private void invalidate(){
            mask=-1;
            if(!queued && !net.client()){
                dirty.add(this);
                queued=true;
            }
        }
        private float elapsed;
        private int seconds;
        private float born = Float.NEGATIVE_INFINITY;
        private int fromX, fromY;

        @Override public void created(){
            super.created();
            if(headless || world.isGenerating() || state.isEditor()) return;
            born = Time.time;
            float oldest = born;
            for(var dir : Geometry.d8){
                Tile next = tile.nearby(dir);
                if(next!=null && next.team()==team && membrane(next.block())){
                    float since = next.build instanceof MatBuild other ? other.born : Float.NEGATIVE_INFINITY;
                    if(since >= oldest) continue;
                    oldest=since;
                    fromX=dir.x;
                    fromY=dir.y;
                }
            }
        }

        void growFrom(Building source){
            int r = source.block.size/2;
            int dx = source.tileX()-tile.x, dy = source.tileY()-tile.y;
            fromX = Math.abs(dx)>r ? Integer.signum(dx) : 0;
            fromY = Math.abs(dy)>r ? Integer.signum(dy) : 0;
        }

        @Override
        public void updateTile(){
            if(!net.client() && !isPayload())advance(Time.delta);
        }

        private void spreadCrop(){
            if(!colony.rollSpread())return;
            Tile choice=null;
            int count=0;
            for(var dir:Geometry.d8){
                var next=tile.nearby(dir);
                if(CultivatedMat.open(next) && Mathf.random(++count-1)==0)choice=next;
            }
            if(choice!=null){
                choice.setNet(block,team,0);
                if(choice.build instanceof MatBuild patch)patch.growFrom(this);
            }
        }

        private void advance(float delta){
            if(sealed)return;
            elapsed+=delta;
            while(elapsed >= 60f){
                elapsed -= 60f;
                if(isHealSuppressed() || links()==fullMask){
                    elapsed = 0f;
                    return;
                }
                // Crops get a roll each second and never enter wild contact or nest logic.
                if(block instanceof CultivatedMat){
                    spreadCrop();
                    continue;
                }
                seconds = (seconds+1)%10;
                colony.spread(this,seconds%2==0);
                if(seconds%5==0 && links()!=fullMask && colony.formFromEdge(this)) return;
            }
        }

        // The engine also draws damage cracks independently of the base sprite.
        private int detail(){
            if(!state.isGame() || state.isEditor())return 2;
            var cam=Core.camera;
            if(Math.abs(x-cam.position.x)>cam.width*.5f+tilesize ||
                Math.abs(y-cam.position.y)>cam.height*.5f+tilesize)return 0;
            return renderer.getDisplayScale()<2f?1:2;
        }

        @Override public void drawCracks(){
            if(damaged() && detail()!=0)super.drawCracks();
        }

        @Override
        public void draw(){
            if(isPayload()){
                Draw.rect(block.region,x,y);
                return;
            }
            int detail=detail();
            if(detail==0)return;
            if(detail==1){
                int bits=links();
                if(sealed)Draw.mixcol(dormant,.45f);
                if(bits==0)Draw.rect(block.region,x,y);
                else{
                    // Keep farms distinguishable when the moving crowns are culled.
                    if(block instanceof CultivatedMat)Draw.color(.73f,1f,.97f,1f);
                    drawSkin(x,y,bits);
                    Draw.color();
                }
                if(sealed)Draw.mixcol();
                return;
            }
            float t = sealed?1f:Mathf.clamp((Time.time-born)/36f);
            if(t < 1f){
                float a = x+fromX*4f, b = y+fromY*4f;
                float reach = arc.math.Interp.smooth.apply(Mathf.clamp(t*1.65f));
                float px = Mathf.lerp(a,x,reach), py = Mathf.lerp(b,y,reach);
                float growth = arc.math.Interp.smooth.apply(t);
                Draw.color(root);
                Fill.circle(px,py,.25f+3.65f*growth);
                for(int sign=-1;sign<=1;sign+=2){
                    float bend = sign*.95f*Mathf.sin(t*Mathf.pi);
                    Draw.color(vein);
                    Draw.alpha(Mathf.clamp(t*6f));
                    Fill.tri(a-.6f*fromY,b+.6f*fromX,a+.6f*fromY,b-.6f*fromX,
                        px+fromY*bend,py-fromX*bend);
                }
                Draw.color();
                Draw.rect(block.region,px,py,8f*growth,8f*growth,18f*(1f-t));
                Draw.alpha(arc.math.Interp.smooth.apply(Mathf.clamp((t-.55f)/.45f)));
            }
            if(sealed)Draw.mixcol(dormant,.45f);
            drawTissue(tile,x,y,true,true);
            if(sealed)Draw.mixcol();
            Draw.color();
        }

        @Override public byte version(){ return 2; }

        @Override
        public void write(Writes w){
            super.write(w);
            w.f(elapsed+(index>=0?tick-last:0));
            w.b(seconds);
            w.bool(sealed);
        }

        @Override
        public void read(Reads r, byte revision){
            super.read(r, revision);
            born = Float.NEGATIVE_INFINITY;
            mask=-1;
            last=tick;
            // Before 1.1.222 cultivated tiles were plain buildings with no clock.
            if(revision==0 && block instanceof CultivatedMat){
                elapsed=seconds=0;
                return;
            }
            elapsed = r.f();
            seconds = revision >= 1 ? r.b() : 0;
            sealed=revision>=2 && r.bool();
        }
    }
}
