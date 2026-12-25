package starlight.planet;

import mindustry.type.Planet;

/** Base icons and threat are strategic metadata, independent of the map seed. */
final class MortarianDefenses{
    private static final int[][] sectors={
        {13,16,32,33,63}, {6,38,62,64,80}, {25,27,40,54,78},
        {28,42,61,68,86}, {5,10,44,60,82}, {17,20,50,51,71}
    };
    private static final float[] threats={.15f,.35f,.6f,.85f,1f,1.2f};

    static int oreCount(int id){
        for(int tier=0;tier<sectors.length;tier++){
            for(int target:sectors[tier]) if(id==target)return Math.min(6,3+tier);
        }
        return 0;
    }

    static void plan(Planet planet){
        for(var sector:planet.sectors) sector.generateEnemyBase=false;
        for(var tier:sectors) for(int id:tier) planet.sectors.get(id).generateEnemyBase=true;
        updateThreat(planet);
    }

    static void updateThreat(Planet planet){
        if(planet.sectors.isEmpty()) return;
        for(int i=0;i<sectors.length;i++) for(int id:sectors[i]){
            var sector=planet.sectors.get(id);
            sector.threat=threats[i];
            if(i==5 && sector.info.name==null) sector.info.name=id+"+";
        }
    }
}
