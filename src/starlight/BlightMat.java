package starlight;

import arc.Core;
import arc.Events;
import mindustry.game.EventType;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.Color;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.math.geom.Geometry;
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
    private TextureRegion heart, fold;

    private final BlightColony colony;
    private static final Color root = Color.valueOf("573561"), vein = Color.valueOf("40e5df");

    public BlightMat(){
        super("blight-mat");
        health = 180;
        envEnabled = mindustry.world.meta.Env.any;
        placeableLiquid = true;
        update = destructible = true;
        solid = rebuildable = hasShadow = drawTeamOverlay = false;
        buildVisibility = BuildVisibility.hidden;
        buildType = MatBuild::new;
        colony = new BlightColony(this);
        // Pre-change fires for each occupied tile, including the corners of large nests.
        Events.on(EventType.TilePreChangeEvent.class, e -> {
            if(colony.tissue(e.tile.block())) wakeAround(e.tile);
        });
        Events.on(EventType.BuildTeamChangeEvent.class, e -> {
            if(colony.tissue(e.build.block)) e.build.tile.getLinkedTiles(this::wakeAround);
        });
    }

    private void wakeAround(Tile changed){
        for(var dir : Geometry.d8){
            Tile neighbor = changed.nearby(dir);
            if(neighbor != null && neighbor.build instanceof MatBuild patch) patch.enclosed = false;
        }
    }

    private boolean surrounded(Tile center){
        for(var dir : Geometry.d8){
            Tile next = center.nearby(dir);
            if(next == null || !colony.tissue(next.block()) || next.team() != center.team()) return false;
        }
        return true;
    }

    // A planet restriction applies only to the initial wild patch, never to spread.
    void seedWave(){
        var rules = state.rules;
        if(net.client() || !rules.waves || rules.editor || rules.pvp || rules.tags.containsKey(name)) return;
        var planet = rules.sector == null ? rules.planet : rules.sector.planet;
        if(planet == null || planet == Planets.serpulo || spawner.getSpawns().isEmpty()) return;
        if(Groups.build.contains(b -> colony.tissue(b.block))){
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
    }

    private int connections(Tile tile){
        // Geometry.d8 starts east and proceeds counterclockwise. The ninth
        // bit wraps east around to the last (south-east) quarter.
        int mask = 0;
        for(int i=0;i<8;i++){
            Tile next = tile.nearby(Geometry.d8[i]);
            if(next != null && next.team() == tile.team() && colony.tissue(next.block())) mask |= 1 << i;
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
        int mask = connections(tile);
        float z = Draw.z();
        float phase = Time.time*.065f + tile.x*.72f + tile.y*.43f;
        float pulse = Mathf.sin(phase), swell = Mathf.sin(phase+1.7f);
        float angle = ((tile.x*31 + tile.y*17) & 3)*90f;
        if(mask == 0 && nucleus){
            Draw.rect(region, x, y, 7.85f+.44f*pulse, 7.85f+.44f*swell, angle);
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
            Draw.rect(heart, x+.26f*swell, y+.25f*pulse, 8f+pulse, 8f+swell, angle+9f*swell);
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

    public class MatBuild extends Building{
        // Derived from the live neighborhood. Never persist across a load.
        private boolean enclosed;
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
                if(next!=null && next.team()==team && colony.tissue(next.block())){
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
            if(enclosed || net.client() || isPayload()) return;
            elapsed += Time.delta;
            while(elapsed >= 60f){
                elapsed -= 60f;
                if(surrounded(tile)){
                    enclosed = true;
                    elapsed = 0f;
                    return;
                }
                seconds = (seconds+1)%10;
                colony.spread(this,seconds%2==0);
                if(seconds%5==0 && !surrounded(tile) && colony.formFromEdge(this)) return;
            }
        }

        @Override
        public void draw(){
            if(isPayload()){
                Draw.rect(region,x,y);
                return;
            }
            float t = Mathf.clamp((Time.time-born)/36f);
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
                Draw.rect(region,px,py,8f*growth,8f*growth,18f*(1f-t));
                Draw.alpha(arc.math.Interp.smooth.apply(Mathf.clamp((t-.55f)/.45f)));
            }
            drawTissue(tile,x,y,true,true);
            Draw.color();
        }

        @Override public byte version(){ return 1; }

        @Override
        public void write(Writes w){
            super.write(w);
            w.f(elapsed);
            w.b(seconds);
        }

        @Override
        public void read(Reads r, byte revision){
            super.read(r, revision);
            born = Float.NEGATIVE_INFINITY;
            enclosed = false;
            elapsed = r.f();
            seconds = revision >= 1 ? r.b() : 0;
        }
    }
}
