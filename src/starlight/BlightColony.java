package starlight;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.math.geom.Geometry;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Blocks;
import mindustry.entities.Predict;
import mindustry.entities.Units;
import mindustry.gen.Building;
import mindustry.gen.Call;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.ConstructBlock;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.world.meta.BuildVisibility;
import starlight.world.blocks.InterceptionNet;
import starlight.world.blocks.AstralFoundry;

import static mindustry.Vars.*;

/** Each live patch owns its clocks. No map-wide scans or client-side gameplay rolls. */
final class BlightColony{
    private static final int[] sizes = {3,3,5,7,9}, waves = {20,30,60,100};
    private static final float hatchTimeScale = 1.2f / 1.1f;
    private final BlightMat mat;
    private final Nest[] nests = new Nest[5];
    private final Node node;
    private final arc.struct.IntSet touchedCores = new arc.struct.IntSet();

    BlightColony(BlightMat mat){
        this.mat = mat;
        for(int i=0;i<nests.length;i++) nests[i] = new Nest(i);
        node = new Node();
    }

    boolean tissue(Block b){
        return b == mat || b == node || b instanceof Nest;
    }

    // One contact owns the damage tick. Only mats corrode nets by contact.
    private boolean firstContact(Building source, Building target){
        boolean netWall=target.block instanceof InterceptionNet;
        int lo = -(target.block.size-1)/2 - 1, hi = target.block.size/2 + 1;
        for(int dx=lo;dx<=hi;dx++) for(int dy=lo;dy<=hi;dy++){
            if(dx!=lo && dx!=hi && dy!=lo && dy!=hi) continue;
            Building other = world.build(target.tileX()+dx, target.tileY()+dy);
            if(other != null && other.team != target.team && (netWall ? other.block==mat : tissue(other.block))) return other == source;
        }
        return false;
    }

    private boolean onMortarian(){
        var rules = state.rules;
        return (rules.sector == null ? rules.planet : rules.sector.planet) == starlight.planet.Mortarian.planet;
    }

    private int factoryLimit(){
        return switch(starlight.planet.Mortarian.planet.campaignRules.difficulty){
            case casual -> 10;
            case easy -> 15;
            case normal -> 20;
            case hard -> 25;
            case eradication -> 30;
        };
    }

    // Inclusive square radius in tiles, measured from the candidate node's center.
    private int nodeExclusionRadius(){
        if(Legendary.active()) return 0;
        // Custom maps may have neither a campaign sector nor a planet.
        var planet=state.getPlanet();
        return switch(planet==null ? mindustry.game.Difficulty.normal : planet.campaignRules.difficulty){
            case casual -> 5;
            case easy -> 4;
            case normal -> 3;
            case hard -> 2;
            case eradication -> 1;
        };
    }

    private boolean nearNode(Tile tile, int radius){
        for(int x=tile.x-radius;x<=tile.x+radius;x++){
            for(int y=tile.y-radius;y<=tile.y+radius;y++){
                Tile nearby = world.tile(x,y);
                if(nearby != null && nearby.block()==node) return true;
            }
        }
        return false;
    }

    // Each unlocked successor adds another full allowance to this tier.
    private boolean atLimit(Building source, int tier){
        if(!onMortarian() || (source.team==state.rules.waveTeam && Legendary.active())) return false;
        int allowances = 1;
        for(int i=tier;i<waves.length && state.wave>waves[i];i++) allowances++;
        return source.team.data().getCount(nests[tier]) >= factoryLimit()*allowances;
    }

    boolean rollSpread(){
        return Mathf.chance(onMortarian() ? .10 : .20);
    }

    void spread(Building source, boolean attempt){
        if(source.isHealSuppressed() || source instanceof BlightMat.TissueBuild t && t.sealed)return;
        int r = source.block.size/2 + 1;
        boolean grow = attempt && rollSpread();
        Tile target = null;
        touchedCores.clear();
        int count = 0;
        for(int dx=-r;dx<=r;dx++) for(int dy=-r;dy<=r;dy++){
            if(Math.abs(dx)!=r && Math.abs(dy)!=r) continue;
            Tile t = world.tile(source.tileX()+dx,source.tileY()+dy);
            if(t == null) continue;
            Building other = t.build;
            if(other != null){
                if(other.team == source.team || tissue(other.block)) continue;
                if(other.block instanceof InterceptionNet){
                    if(source.block==mat && firstContact(source,other)) other.damage(state.rules.blockHealth(other.team));
                    continue;
                }
                if(other.block instanceof CoreBlock){
                    if(touchedCores.add(other.pos()) && firstContact(source,other)) other.damagePierce(80f);
                    continue;
                }
                if(other.block instanceof ConstructBlock || !other.block.destructible && !other.block.update) continue;
            }else if(t.block() != Blocks.air) continue;
            if(grow && Mathf.random(++count-1)==0) target = t;
        }
        if(target != null){
            if(target.build == null){
                target.setNet(mat, source.team, 0);
                if(target.build instanceof BlightMat.MatBuild patch) patch.growFrom(source);
            }
            else Call.setTeam(target.build, source.team);
        }
    }

    // A full 3x3 always has an enclosed center. Only a live rim tile may initiate it.
    boolean formFromEdge(Building edge){
        if(atLimit(edge,0)) return false;
        for(var dir : Geometry.d8){
            Tile center = edge.tile.nearby(dir);
            if(center != null && center.block()==mat && center.team()==edge.team && form(center.build)) return true;
        }
        return false;
    }

    private boolean form(Building center){
        int x = center.tileX(), y = center.tileY();
        for(int dx=-1;dx<=1;dx++) for(int dy=-1;dy<=1;dy++){
            Tile t = world.tile(x+dx,y+dy);
            if(t == null || t.block()!=mat || t.team()!=center.team || !BlightMat.canSeal(t.build) || t.build.isHealSuppressed()) return false;
        }
        for(int dx=-7;dx<=7;dx++) for(int dy=-7;dy<=7;dy++){
            Building b = world.build(x+dx,y+dy);
            if(b != null && b.block instanceof Nest && b.dst2(center) < 64f*tilesize*tilesize) return false;
        }
        center.tile.setNet(nests[0], center.team, 0);
        return true;
    }

    private abstract static class Growth extends Block{
        Growth(String name, int width, int hp){
            super(name);
            size = width;
            health = hp;
            suppressable = true;
            envEnabled = mindustry.world.meta.Env.any;
            placeableLiquid = true;
            update = destructible = true;
            solid = rebuildable = canOverdrive = hasShadow = drawTeamOverlay = false;
            buildVisibility = BuildVisibility.hidden;
        }
    }

    private class Nest extends Growth{
        final int level;
        Nest(int level){
            super("blight-factory-t"+(level+1), sizes[level], new int[]{800,1600,3600,7200,14000}[level]);
            this.level = level;
            buildType = NestBuild::new;
        }

        TextureRegion heart, veins;
        AstralFoundry foundry;

        @Override public void init(){
            super.init();
            foundry = (AstralFoundry)content.block(AstralFoundry.blockName(level+1));
        }

        @Override public void load(){
            super.load();
            heart = Core.atlas.find(name+"-heart");
            veins = Core.atlas.find(name+"-veins");
        }

        public class NestBuild extends BlightMat.TissueBuild{
            float clock, growth, incubation;
            int seconds;
            float born = Float.NEGATIVE_INFINITY;

            @Override public void created(){
                super.created();
                if(!headless && !world.isGenerating() && !state.isEditor()) born = Time.time;
            }

            private boolean upgrade(){
                if(atLimit(this,level+1)) return false;
                int r = sizes[level+1]/2;
                for(int dx=-r;dx<=r;dx++) for(int dy=-r;dy<=r;dy++){
                    Tile t = world.tile(tileX()+dx,tileY()+dy);
                    if(t == null) return false;
                    if(t.build == this || (t.block()==mat && t.team()==team && BlightMat.canSeal(t.build))) continue;
                    if(t.block()!=Blocks.air || t.build!=null) return false;
                }
                tile.setNet(nests[level+1],team,0);
                return true;
            }

            private void seedNode(){
                int radius = nodeExclusionRadius();
                Tile choice = null;
                int count = 0;
                boolean peripheral = false;
                for(int dx=-8;dx<=8;dx++) for(int dy=-8;dy<=8;dy++){
                    if(dx*dx+dy*dy>64) continue;
                    Tile t = world.tile(tileX()+dx,tileY()+dy);
                    if(t==null || t.block()!=mat || t.team()!=team || !BlightMat.canSeal(t.build)) continue;
                    boolean outside = Math.max(Math.abs(dx),Math.abs(dy)) > 4;
                    if(peripheral && !outside) continue;
                    if(radius > 0 && nearNode(t,radius)) continue;
                    if(outside && !peripheral){
                        peripheral = true;
                        count = 0;
                    }
                    if(Mathf.random(++count-1)==0) choice = t;
                }
                if(choice != null) choice.setNet(node,team,0);
            }

            // Choose once per cycle so a slow model cannot hatch on a faster model's timer.
            int planIndex = -1;

            private void incubate(){
                var plans = foundry.plans;
                if(planIndex < 0 || planIndex >= plans.size || AstralUnits.infectedType(plans.get(planIndex).unit) == null || state.rules.isBanned(plans.get(planIndex).unit)){
                    planIndex = -1;
                    int count = 0;
                    for(int i=0;i<plans.size;i++){
                        var type = plans.get(i).unit;
                        if(AstralUnits.infectedType(type) != null && !state.rules.isBanned(type) && Mathf.random(++count-1)==0) planIndex=i;
                    }
                    if(planIndex < 0) return;
                }
                var plan = plans.get(planIndex);
                float duration = plan.time * hatchTimeScale;
                incubation += Time.delta * state.rules.unitBuildSpeed(team);
                if(incubation < duration) return;
                var infected = AstralUnits.infectedType(plan.unit);
                // Apply map bans to the selectable model and count its hidden counterpart too.
                if(!Units.canCreate(team,plan.unit) || (infected.useUnitCap &&
                    team.data().countType(infected)+team.data().countType(plan.unit) >= Units.getCap(team))){
                    incubation = duration;
                    return;
                }
                var unit = infected.create(team);
                unit.set(x,y);
                unit.apply(StarlightStatus.pollution, Float.MAX_VALUE);
                unit.add();
                incubation -= duration;
                planIndex = -1;
            }

            @Override public void updateTile(){
                if(net.client() || isPayload() || BlightMat.campaignBlocked()) return;
                incubate();
                if(sealed)return;
                clock += Time.delta;
                if(level < waves.length && state.wave > waves[level]){
                    growth += Time.delta;
                    if(growth >= 600f){
                        growth -= 600f;
                        if(Mathf.chance(level < 2 ? .15 : .10) && upgrade()) return;
                    }
                }else growth = 0f;
                if(clock >= 60f){
                    clock -= 60f;
                    seconds = (seconds+1)%10;
                    spread(this,seconds%2==0);
                    if(seconds%5==0){
                        if(Mathf.chance(.2)) seedNode();
                    }
                }
            }

            @Override public void draw(){
                // A carried building has no world footprint. Use the standalone sprite.
                if(isPayload()){
                    Draw.rect(region,x,y);
                    return;
                }
                // The central patch overlaps the rim, including the transparent parts of the sprite.
                Draw.color(BlightMat.root);
                Fill.square(x,y,(size-1.5f)*tilesize/2f);
                Draw.color();
                int r = size/2;
                for(int i=-r;i<r;i++){
                    drawBorder(i,r);
                    drawBorder(r,-i);
                    drawBorder(-i,-r);
                    drawBorder(-r,i);
                }
                float z = Draw.z();
                float t = Mathf.clamp((Time.time-born)/72f);
                float growth = arc.math.Interp.smooth.apply(t);
                if(t<1f){
                    // Old spore clusters retract toward the new nucleus as the veins unfurl.
                    Draw.z(z+.002f);
                    for(int dx=-r;dx<=r;dx++) for(int dy=-r;dy<=r;dy++){
                        float k = 1f-arc.math.Interp.smooth.apply(Mathf.clamp(t*1.5f-.3f*Mathf.dst(dx,dy)/r));
                        if(k>0) mat.drawBud(tile.nearby(dx,dy),x+dx*tilesize*k,y+dy*tilesize*k,k);
                    }
                }
                Draw.z(z+.0025f);
                float span = size*tilesize*(.1f+.9f*growth);
                Draw.rect(veins,x,y,span,span,-18f*(1f-growth));
                float pulse = Mathf.sin(Time.time*.065f + tile.x*.72f + tile.y*.43f);
                float width = size*tilesize/3f * (1.09f + .09f*pulse);
                width *= .1f+.9f*growth+.15f*Mathf.sin(t*Mathf.pi);
                Draw.rect(heart,x,y,width,width,4f*pulse);
                Draw.z(z);
            }

            private void drawBorder(int dx,int dy){
                mat.drawTissue(tile.nearby(dx,dy),x+dx*tilesize,y+dy*tilesize,false,false);
            }

            @Override public byte version(){ return 2; }
            @Override public void write(Writes w){
                super.write(w);
                w.f(clock); w.f(growth); w.f(incubation); w.b(seconds); w.b(planIndex); w.bool(sealed);
            }
            @Override public void read(Reads r,byte revision){
                super.read(r,revision);
                born = Float.NEGATIVE_INFINITY;
                clock=r.f(); growth=r.f(); incubation=r.f(); seconds=r.b();
                planIndex = revision >= 1 ? r.b() : -1;
                sealed=revision>=2 && r.bool();
            }
        }
    }

    private class Node extends Growth{
        final HelixBolt gold = new HelixBolt(1,"ffcf38"), blue = new HelixBolt(-1,"359aff");

        Node(){
            super("blight-node",1,400);
            buildType = NodeBuild::new;
        }
        public class NodeBuild extends BlightMat.TissueBuild{
            @Override public void draw(){
                // A carried building has no world footprint. Use the standalone sprite.
                if(isPayload()){
                    Draw.rect(region,x,y);
                    return;
                }
                mat.drawTissue(tile,x,y,true,false);
                float z = Draw.z();
                Draw.z(z+.003f);
                float width = 6.5f + .22f*Mathf.sin(Time.time*.065f + tile.x*.72f + tile.y*.43f);
                Draw.rect(region,x,y,width,width);
                Draw.z(z);
            }

            float clock;
            boolean attempt;
            @Override public byte version(){ return 1; }
            @Override public void write(Writes w){
                super.write(w);
                w.bool(sealed);
            }
            @Override public void read(Reads r,byte revision){
                super.read(r,revision);
                sealed=revision>=1 && r.bool();
            }
            @Override public void updateTile(){
                if(net.client() || isPayload() || BlightMat.campaignBlocked()) return;
                clock += Time.delta;
                if(clock < 60f) return;
                clock -= 60f;
                spread(this,attempt);
                attempt = !attempt;
                var target = Units.closestTarget(team,x,y,HelixBolt.reach);
                if(target != null){
                    float angle = angleTo(Predict.intercept(this,target,gold.speed));
                    gold.createNet(team,x,y,angle,gold.damage,1f,1f);
                    blue.createNet(team,x,y,angle,blue.damage,1f,1f);
                }
            }
        }
    }
}
