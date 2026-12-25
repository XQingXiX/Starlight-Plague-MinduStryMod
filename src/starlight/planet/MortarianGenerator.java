package starlight.planet;

import arc.graphics.Color;
import arc.math.*;
import arc.math.geom.Vec3;
import mindustry.content.Blocks;
import mindustry.game.Schematics;
import mindustry.game.Waves;
import mindustry.maps.generators.PlanetGenerator;
import mindustry.type.Sector;
import mindustry.world.TileGen;

import static mindustry.Vars.state;
import static starlight.planet.Mortarian.*;

final class MortarianGenerator extends PlanetGenerator{
    // Temporary campaign testing switch. Never grant a base or edit save progress.
    private static final boolean testDirectLandings=true;

    // Large sprites have a single replaceable anchor. Keep the whole silhouette on open ground.
    private boolean clearForBones(int x,int y,int radius){
        for(int i=x-radius;i<=x+radius;i++)for(int j=y-1;j<=y+1;j++){
            var t=tiles.getn(i,j);
            if(t.block()!=Blocks.air || t.overlay()!=Blocks.air || t.floor().isLiquid)return false;
        }
        for(int i=x-5;i<=x+5;i++)for(int j=y-5;j<=y+5;j++){
            var block=tiles.getn(i,j).block();
            for(var relic:remains)if(block==relic)return false;
        }
        return true;
    }

    private boolean canGrowColossal(int x,int y){
        for(int i=x;i<=x+1;i++)for(int j=y;j<=y+1;j++){
            var t=tiles.getn(i,j);
            if(t.block()!=Blocks.air || t.overlay()!=Blocks.air ||
                (t.floor()!=sporeMoss && t.floor()!=veinSlate && t.floor()!=taintedSand))return false;
        }
        for(int i=x-8;i<=x+9;i++)for(int j=y-8;j<=y+9;j++){
            if(tiles.getn(i,j).block() instanceof mindustry.world.blocks.environment.TreeBlock)return false;
        }
        return true;
    }

    @Override public boolean allowLanding(Sector sector){
        return testDirectLandings || super.allowLanding(sector);
    }

    @Override public Sector findLaunchCandidate(Sector target,Sector current){
        if(!testDirectLandings)return super.findLaunchCandidate(target,current);
        if(current!=null && current.planet==target.planet && current.hasBase() && !current.isAttacked())return current;
        var nearby=super.findLaunchCandidate(target,current);
        if(nearby!=null)return nearby;
        return target.planet.sectors.find(s->s.hasBase() && !s.isAttacked());
    }

    private final Perlin globe = new Perlin(127439);
    private final Color sea=Color.valueOf("244368"), shoals=Color.valueOf("388197"),
        beach=Color.valueOf("a19bb4"), meadow=Color.valueOf("694c83"),
        highland=Color.valueOf("493955"), peak=Color.valueOf("9687b1"),
        ember=Color.valueOf("ff8657"), ice=Color.valueOf("54d6da");

    private float altitude(Vec3 v){
        return globe.field(v.x*2.6f+8, v.y*2.6f, v.z*2.6f);
    }

    @Override public float getHeight(Vec3 v){
        return .075f + Math.max(0f, altitude(v)+.12f)*.32f;
    }

    @Override public void getColor(Vec3 v,Color out){
        float h=altitude(v);
        if(h<-.12f) out.set(sea).lerp(shoals,Mathf.clamp((h+.4f)*3f)).a(.22f);
        else if(h<-.025f) out.set(beach);
        else if(h<.23f) out.set(meadow).lerp(highland,h*2);
        else out.set(highland).lerp(peak,Mathf.clamp((h-.23f)*2f));
    }

    @Override public boolean isEmissive(){return true;}

    @Override public void getEmissiveColor(Vec3 v,Color out){
        float n = globe.sample(v.x*11,v.y*11,v.z*11);
        float edge = Math.abs(altitude(v)-.08f);
        out.set(n>0 ? ember : ice).mul(Mathf.clamp((.095f-edge)*12f)*Mathf.clamp(Math.abs(n)*3f)).a(1);
    }

    @Override public int getSectorSize(Sector sector){return 288;}

    @Override protected void genTile(Vec3 position,TileGen tile){
        tile.floor = rock;
    }

    // Classify by distance from dry land. Infection boundaries and map edges
    // are not shorelines. The pass only replaces liquid with another liquid.
    private void waterDepths(){
        for(var tile:tiles){
            if(!tile.floor().isLiquid) continue;
            int nearest=26;
            for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++){
                int d=dx*dx+dy*dy;
                if(d>=nearest) continue;
                var other=tiles.get(tile.x+dx,tile.y+dy);
                if(other!=null && !other.floor().isLiquid) nearest=d;
            }
            boolean infected=tile.floor()==bloomWater;
            if(nearest<=4) tile.setFloor(infected ? bloomShoal : shoal);
            else if(nearest>25) tile.setFloor(infected ? bloomDeepSea : deepSea);
        }
    }

    @Override protected void generate(){
        Perlin field = new Perlin(127439L + 65537L*sector.id + seed);
        float angle=rand.random(360f);
        float dx=Mathf.cosDeg(angle), dy=Mathf.sinDeg(angle);
        int cx=width/2, cy=height/2;
        int startX=cx-Math.round(dx*72), startY=cy-Math.round(dy*72);
        int endX=cx+Math.round(dx*72), endY=cy+Math.round(dy*72);
        float biome=altitude(sector.tile.v)*.18f;
        float phase=rand.random(2f*Mathf.pi);
        pass((x,y)->{
            // Warp the shoreline and the longer ridges on different scales.
            float u=x+14f*field.sample(x/55f,y/55f,3.7f);
            float v=y+14f*field.sample(x/55f,y/55f,7.9f);
            float z=field.field(u/62f,v/62f,1.27f)+biome;
            float ridge=field.field(u/42f,v/32f,6.13f)+z*.38f;
            float detail=field.sample(x/8f,y/8f,8.7f);
            float along=(x-cx)*dx+(y-cy)*dy, side=(y-cy)*dx-(x-cx)*dy;
            float bend=18f*Mathf.sin(along/24f+phase)*Mathf.clamp(1f-along*along/5184f);
            float ends=Math.min(Mathf.dst(x,y,startX,startY),Mathf.dst(x,y,endX,endY));
            float lane=Math.abs(side-bend)-7f-detail*4f;
            float margin=Math.min(ends-13f,Math.max(Math.abs(along)-72f,lane));
            float dry=Mathf.clamp(1f-margin/10f);
            z=Math.max(z, -.55f+.48f*dry);
            floor=z<-.26f ? water : z<-.105f ? sand : z>.29f ? rock : grass;
            block=ore=Blocks.air;
            if(z>-.14f && ridge>.18f+.95f*dry){
                floor=rock;
                if(margin>0f && ridge>.26f+.95f*dry) block=wall;
            }
            // A continuous infection field crosses shorelines without moving the
            // original waterline, walkable route, spawn or cliff footprints.
            float infection=field.sample(u/34f,v/34f,12.38f)
                + .34f*field.sample(x/12f,y/12f,19.7f) + .1f*detail;
            if(infection>-.055f){
                if(floor==water) floor=bloomWater;
                else if(floor==sand) floor=taintedSand;
                else if(floor==grass) floor=sporeMoss;
                else floor=veinSlate;
                if(block==wall) block=infection>.19f ? cystCrag : reefCrag;
            }
        });
        waterDepths();
        // A jittered grid leaves space for the branches. Keep the route and both
        // landing clearings open, without consuming the campaign random stream.
        var trees=new Rand(920117L+65537L*sector.id+seed);
        int hollowCount=0;
        for(int i=4;i<width-7;i+=6)for(int j=4;j<height-7;j+=6){
            int x=i+trees.random(3), y=j+trees.random(3);
            var tile=tiles.getn(x,y);
            if(tile.block()!=Blocks.air || (tile.floor()!=sporeMoss && tile.floor()!=taintedSand && tile.floor()!=veinSlate)) continue;
            float along=(x-cx)*dx+(y-cy)*dy, side=(y-cy)*dx-(x-cx)*dy;
            float bend=18f*Mathf.sin(along/24f+phase)*Mathf.clamp(1f-along*along/5184f);
            if(Math.abs(along)<89f && Math.abs(side-bend)<17f) continue;
            float grove=field.sample(x/22f,y/22f,23.71f);
            if(!trees.chance((tile.floor()==sporeMoss ? .38f : .12f)*Mathf.clamp(.65f+grove*2f))) continue;
            tile.setBlock(tile.floor()==taintedSand || trees.chance(.28) ? crookedTree :
                trees.chance(.5) ? forkTree : (++hollowCount%5==0 ? giantTree : hollowTree));
        }
        // Separate seed keeps the original trees, terrain and wave rolls intact.
        var scatter=new Rand(411317L+65537L*sector.id+seed);
        for(int i=3;i<width-6;i+=4)for(int j=3;j<height-6;j+=4){
            int x=i+scatter.random(2), y=j+scatter.random(2);
            var tile=tiles.getn(x,y);
            var ground=tile.floor();
            if(tile.block()!=Blocks.air || ground.isLiquid || tile.overlay()!=Blocks.air) continue;
            float along=(x-cx)*dx+(y-cy)*dy, side=(y-cy)*dx-(x-cx)*dy;
            float bend=18f*Mathf.sin(along/24f+phase)*Mathf.clamp(1f-along*along/5184f);
            if(Math.abs(along)<89f && Math.abs(side-bend)<17f) continue;
            float patch=field.sample(x/14f,y/14f,31.8f);
            if(!scatter.chance((ground==sporeMoss ? .33f : .19f)*Mathf.clamp(.7f+patch))) continue;
            if(ground==rock || ground==veinSlate){
                tile.setBlock(scatter.chance(.18) ? vents[scatter.random(vents.length-1)] :
                    ground==rock ? stones[0] : stones[scatter.random(2,4)]);
            }else if(ground==sand || ground==taintedSand){
                tile.setBlock(ground==sand || scatter.chance(.54) ? stones[1] :
                    scatter.chance(.35) ? vents[1] : colonies[2]);
            }else if(ground==sporeMoss){
                tile.setBlock(scatter.chance(.38) ? orbs[scatter.random(orbs.length-1)] : colonies[scatter.random(colonies.length-1)]);
            }else{
                tile.setBlock(scatter.chance(.55) ? stones[0] : colonies[3]);
            }
        }
        // Only the normal campaign landing creates buildings.
        tiles.getn(endX,endY).setOverlay(Blocks.spawn);
        Schematics.placeLaunchLoadout(startX,startY);
        float difficulty=sector.id==planet.startSector ? .12f : Mathf.clamp(sector.threat);
        state.rules.waves=true;
        int oreCount=MortarianDefenses.oreCount(sector.id);
        if(oreCount>0){
            new MortarianDeposits(tiles,tiles.getn(startX,startY),97123L+65537L*sector.id+seed).generate(oreCount);
        }
        // Only use vacant sites after ore placement. Never reroll the existing groves or deposits.
        var ancient=new Rand(710339L+65537L*sector.id+seed);
        for(int attempt=0, placed=0;attempt<5000 && placed<2;attempt++){
            int x=ancient.random(12,width-13), y=ancient.random(12,height-13);
            float along=(x-cx)*dx+(y-cy)*dy, side=(y-cy)*dx-(x-cx)*dy;
            if(Math.abs(along)<96f && Math.abs(side)<42f)continue;
            if(Mathf.dst2(x,y,startX,startY)<36*36 || Mathf.dst2(x,y,endX,endY)<36*36)continue;
            if(!canGrowColossal(x,y))continue;
            tiles.getn(x,y).setBlock(colossalTree);
            placed++;
        }
        var bones=new Rand(820357L+65537L*sector.id+seed);
        for(int attempt=0,placed=0;attempt<2400 && placed<12;attempt++){
            int x=bones.random(10,width-11), y=bones.random(10,height-11);
            var tile=tiles.getn(x,y);
            if(tile.floor()!=sporeMoss && tile.floor()!=taintedSand && tile.floor()!=veinSlate)continue;
            if(Mathf.dst2(x,y,startX,startY)<24*24 || Mathf.dst2(x,y,endX,endY)<24*24)continue;
            float along=(x-cx)*dx+(y-cy)*dy, side=(y-cy)*dx-(x-cx)*dy;
            if(Math.abs(along)<96f && Math.abs(side)<42f)continue;
            int type=placed%remains.length;
            if(!clearForBones(x,y,(type==1 || type==3 || type==7) ? 2 : 1))continue;
            tile.setBlock(remains[type]);
            placed++;
        }
        state.rules.attackMode=sector.info.attack=false;
        state.rules.winWave=sector.info.winWave=15+5*(int)(difficulty*7);
        state.rules.waveSpacing=60f*Mathf.lerp(100f,60f,difficulty);
        state.rules.spawns=starlight.AstralWaves.mortarianGroups(
            Waves.generate(difficulty,new Rand(127439L+sector.id+seed),false,false,false));
    }
}
