package starlight;

import arc.math.Rand;
import arc.struct.Seq;
import mindustry.game.SpawnGroup;
import mindustry.type.UnitType;
import static mindustry.Vars.*;

public final class AstralWaves{
    private static final double spawnChance = .10;
    private static final int growthStep = 10;
    private static final String key = "starlight-waves-";
    private static final int[] oldFirst = {1,4,13,16,25,29,33,37,49,55,61,67,80,90,100};
    // A single-wave group never repeats. Its unused spacing identifies our entries after save/load.
    private static final int marker = 718325;

    private static boolean generated(SpawnGroup g){
        return g.begin == g.end && g.spacing == marker && g.type != null &&
            g.type.name.startsWith("starlight-astral-");
    }

    private static Seq<UnitType> candidates(int tier, boolean ground){
        var rules = state.rules;
        var pool = new Seq<UnitType>();
        for(int model : AstralUnits.tiers[tier]){
            var type = AstralUnits.line[model-1];
            if(!ground && !type.flying) continue;
            if(rules.isBanned(type) || !type.supportsEnv(rules.env)) continue;
            if(rules.spawns.contains(g -> g.type == type && (g.team == null || g.team == rules.waveTeam))) continue;
            pool.add(type);
        }
        return pool;
    }
    // Only migrate the exact fixed schedules emitted by the previous release.
    private static boolean previousSchedule(SpawnGroup g){
        if(g.team != null || g.spawn != -1 || g.max != 1 || g.unitAmount != 1 ||
            g.effect != null || g.items != null || g.payloads != null || g.shields != 0 ||
            g.shieldScaling != 0 || g.unitScaling != SpawnGroup.never) return false;
        for(int i = 0; i < AstralUnits.line.length; i++){
            if(g.type != AstralUnits.line[i]) continue;
            int last = i < 2 ? 17 : i < 4 ? 35 : i < 8 ? 67 : SpawnGroup.never;
            int step = i < 4 ? 6 : i < 8 ? 16 : i < 12 ? 24 : 30;
            return g.begin == oldFirst[i]-1 && g.end == last && g.spacing == step;
        }
        return false;
    }

    private static final int[] first = {1,20,40,60,100};

    // Retain the planet's wave timings and boss modifiers, including in pre-update saves.
    private static UnitType normalModel(UnitType type){
        var line = AstralUnits.line;
        for(var normal : line) if(type == normal) return normal;
        for(var normal : line) if(type == AstralUnits.infectedType(normal)) return normal;
        int model = switch(type.name){
            case "dagger", "crawler", "nova", "stell" -> 1;
            case "flare", "mono" -> 2;
            case "mace", "atrax", "pulsar", "locus" -> 3;
            case "horizon", "poly" -> 4;
            case "spiroct", "quasar" -> 5;
            case "zenith" -> 6;
            case "fortress", "precept" -> 7;
            case "mega" -> 8;
            case "arkyid", "vela" -> 9;
            case "quad" -> 10;
            case "scepter", "vanquish" -> 11;
            case "antumbra" -> 12;
            case "toxopid", "corvus" -> 13;
            case "eclipse", "oct" -> 14;
            case "reign", "conquer" -> 15;
            default -> type.flying ? 2 : 1;
        };
        return line[model-1];
    }

    public static Seq<SpawnGroup> mortarianGroups(Seq<SpawnGroup> groups){
        var result = groups;
        for(int i=0;i<groups.size;i++){
            var original = groups.get(i);
            var model = normalModel(original.type);
            if(model == original.type && original.effect != StarlightStatus.pollution && original.payloads == null) continue;
            // Vanilla defaults may be shared with the next map.
            if(result == groups) result = groups.copy();
            var group = original.copy();
            group.type = model;
            if(group.effect == StarlightStatus.pollution) group.effect = null;
            // None of the 15 regular models are payload carriers.
            group.payloads = null;
            result.set(i,group);
        }
        return result;
    }

    private static void normalizeWaves(){
        var rules = state.rules;
        var planet = rules.sector == null ? rules.planet : rules.sector.planet;
        if(planet == starlight.planet.Mortarian.planet && !rules.editor && !rules.pvp){
            rules.spawns = mortarianGroups(rules.spawns);
        }
    }

    static void applyCampaignLimit(){
        normalizeWaves();
        var rules = state.rules;
        if(rules.sector == null || rules.sector.planet != mindustry.content.Planets.serpulo) return;
        var factory = content.block(starlight.world.blocks.AstralFoundry.blockName(5));
        if(rules.blockWhitelist) rules.bannedBlocks.remove(factory);
        else rules.bannedBlocks.add(factory);
        for(int id : AstralUnits.tiers[4]){
            var unit = AstralUnits.line[id-1];
            if(rules.unitWhitelist) rules.bannedUnits.remove(unit);
            else rules.bannedUnits.add(unit);
        }
        // Also drop T5 groups already scheduled in a saved campaign.
        rules.spawns = rules.spawns.select(g -> {
            for(int id : AstralUnits.tiers[4]) if(g.type == AstralUnits.line[id-1]) return false;
            return true;
        });
    }

    static void install(){
        var rules = state.rules;
        if(!rules.waves || rules.editor || rules.pvp) return;
        normalizeWaves();
        // Guests replay the host seed for wave previews. Only the host spawns enemies.
        if(net.client() && !rules.tags.containsKey(key+"seed")) return;
        var tags = rules.tags;
        int wave = Math.max(1, state.wave);
        boolean migrate = !tags.containsKey(key+"seed");
        if(migrate) tags.put(key+"seed", Long.toString(new Rand().nextLong()));
        long seed = tags.getLong(key+"seed");
        // Work on a private copy, never on the shared default waves.
        rules.spawns = rules.spawns.copy();
        rules.spawns.removeAll(g -> generated(g) || (migrate && previousSchedule(g)));
        boolean ground = rules.spawns.isEmpty() || rules.spawns.contains(g ->
            g.type != null && !g.type.flying && !g.type.naval && (g.team == null || g.team == rules.waveTeam));

        // Keep accumulated units on upgrade, but discard odds from the previous growth rule.
        if(tags.getInt(key+"growth-step", 0) != growthStep){
            for(int i = 0; i < first.length; i++) tags.remove(key+"chance-"+i);
            tags.put(key+"growth-step", Integer.toString(growthStep));
        }
        int last = tags.getInt(key+"wave", 0);
        for(int tier = 0; tier < first.length && first[tier] <= wave; tier++){
            String baseKey = key+"base-"+tier;
            String chanceKey = key+"chance-"+tier;
            int base = last > wave ? 1 : tags.getInt(baseKey, 1);
            int chance = last > wave ? growthStep : tags.getInt(chanceKey, growthStep);
            // Replay skipped waves with the same rolls. Loading the same wave does not advance growth.
            for(int w = Math.max(first[tier], last > wave ? 1 : last); w < wave; w++){
                if(new Rand(seed + 31L*w + tier).nextInt(100) < chance){
                    base++;
                    chance = growthStep;
                }else{
                    chance = Math.min(100, chance + growthStep);
                }
            }
            tags.put(baseKey, Integer.toString(base));
            tags.put(chanceKey, Integer.toString(chance));
            var pool = candidates(tier, ground);
            var random = new Rand(~seed + 31L*wave + tier);
            if(pool.isEmpty() || !random.chance(spawnChance)) continue;
            int[] amounts = new int[pool.size];
            for(int i = 0; i < base; i++) amounts[random.nextInt(pool.size)]++;
            for(int i = 0; i < pool.size; i++){
                if(amounts[i] == 0) continue;
                var group = new SpawnGroup(pool.get(i));
                group.begin = group.end = wave-1;
                group.spacing = marker;
                group.unitAmount = group.max = amounts[i];
                rules.spawns.add(group);
            }
        }
        tags.put(key+"wave", Integer.toString(wave));
    }
}
