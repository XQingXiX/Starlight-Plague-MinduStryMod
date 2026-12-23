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
        });
        // Campaign entry only. Base markers do not imply a destroy-the-core objective.
        tiles.getn(endX,endY).setOverlay(Blocks.spawn);
        Schematics.placeLaunchLoadout(startX,startY);
        float difficulty=sector.id==planet.startSector ? .12f : Mathf.clamp(sector.threat);
        state.rules.waves=true;
        state.rules.attackMode=sector.info.attack=false;
        state.rules.winWave=sector.info.winWave=15+5*(int)(difficulty*7);
        state.rules.waveSpacing=60f*Mathf.lerp(100f,60f,difficulty);
        state.rules.spawns=starlight.AstralWaves.mortarianGroups(
            Waves.generate(difficulty,new Rand(127439L+sector.id+seed),false,false,false));
    }
}
