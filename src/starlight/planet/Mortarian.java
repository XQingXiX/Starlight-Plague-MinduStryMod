package starlight.planet;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import mindustry.world.Tile;
import mindustry.world.blocks.production.Drill;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import mindustry.game.Rules;
import mindustry.content.*;
import mindustry.game.Team;
import mindustry.game.Schematic;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.content.TechTree.TechNode;
import mindustry.type.ItemStack;
import arc.struct.StringMap;
import mindustry.graphics.CacheLayer;
import mindustry.graphics.g3d.*;
import mindustry.type.Planet;
import mindustry.world.blocks.environment.*;
import mindustry.world.meta.Attribute;

public final class Mortarian{
    public static Planet planet;
    static Floor sand, grass, rock, water;
    static StaticWall wall;

    // Only restrict vanilla drills while visiting Mortarian.
    private static final Seq<Drill> restricted = new Seq<>();
    private static void restoreDrills(){
        for(var drill : restricted) drill.blockedItems.remove(Items.tungsten);
        restricted.clear();
    }

    // Some supported clients lack this field. A direct field reference breaks world sync.
    @SuppressWarnings("unchecked")
    private static void revealTungsten(Rules rules){
        try{
            Object hidden = Rules.class.getField("hiddenBuildItems").get(rules);
            if(hidden instanceof ObjectSet<?>) ((ObjectSet<mindustry.type.Item>)hidden).remove(Items.tungsten);
        }catch(NoSuchFieldException ignored){
            // These builds have no per-map hidden build item set.
        }catch(IllegalAccessException | SecurityException ex){
            arc.util.Log.warn("Starlight: cannot read hiddenBuildItems: @", ex);
        }
    }

    public static void load(){
        water = new Floor("astral-water", 5);
        water.isLiquid = water.supportsOverlay = true;
        water.speedMultiplier = .5f;
        water.liquidDrop = Liquids.water;
        water.status = StatusEffects.wet;
        water.statusDuration = 90f;
        water.cacheLayer = CacheLayer.water;
        water.albedo = .9f;
        sand = new Floor("astral-sand", 7);
        sand.attributes.set(Attribute.oil, .7f);
        rock = new Floor("astral-slate", 6);
        grass = new Floor("astral-grass", 9);
        grass.attributes.set(Attribute.water, .15f);
        wall = new StaticWall("astral-cliff"){
            // Match gen_mortarian.py. Image rows run opposite to world Y.
            private static final int side = 8;
            { variants = side * side; autotile = true; autotileMidVariants = 0; }

            @Override
            public void drawBase(Tile tile){
                int index = Math.floorMod(-tile.y, side) * side + Math.floorMod(tile.x, side);
                Draw.rect(variantRegions[index], tile.worldx(), tile.worldy());
                // Draw the exposed rim over the continuous rock field, including concave corners.
                int mask = 0;
                for(int i=0; i<8; i++){
                    if(checkAutotileSame(tile, tile.nearby(arc.math.geom.Geometry.d8[i]))) mask |= 1 << i;
                }
                if(mask != 255){
                    Draw.rect(autotileRegions[mindustry.world.blocks.TileBitmask.values[mask]], tile.worldx(), tile.worldy());
                }
                if(tile.overlay().wallOre) tile.overlay().drawBase(tile);
            }
        };

        sand.wall = rock.wall = grass.wall = wall;

        planet = new Planet("mortarian", Planets.sun, .86f, 2){
            @Override public void updateBaseCoverage(){
                super.updateBaseCoverage();
                MortarianDefenses.updateThreat(this);
            }
        };
        planet.generator = new MortarianGenerator();
        planet.meshLoader = () -> new HexMesh(planet, 6);
        planet.cloudMeshLoader = () -> new MultiMesh(
            new HexSkyMesh(planet, 19, .19f, .12f, 5, Color.valueOf("ae8ae449"), 3, .54f, 1.1f, .43f),
            new HexSkyMesh(planet, 43, -.12f, .16f, 4, Color.valueOf("86d8ed40"), 2, .5f, 1.3f, .47f));
        planet.iconColor = Color.valueOf("bc96db");
        planet.atmosphereColor = Color.valueOf("503a92");
        planet.landCloudColor = Color.valueOf("8a6ab892");
        planet.atmosphereRadIn = .02f;
        planet.atmosphereRadOut = .20f;
        planet.alwaysUnlocked = planet.allowWaves = planet.allowSelfSectorLaunch = true;
        planet.allowLaunchLoadout = planet.allowLaunchSchematics = true;
        planet.allowCampaignRules = true;
        planet.enemyInfiniteItems = false;
        planet.startSector = 0;
        MortarianDefenses.plan(planet);
        arc.Events.on(mindustry.game.EventType.ResetEvent.class, e -> restoreDrills());
        arc.Events.on(mindustry.game.EventType.WorldLoadEvent.class, e -> {
            restoreDrills();
            var sector = mindustry.Vars.state.rules.sector;
            if(sector != null && (sector.planet == Planets.serpulo || sector.planet == planet)){
                revealTungsten(mindustry.Vars.state.rules);
            }
            if(sector == null || sector.planet != planet) return;
            if(mindustry.Vars.state.rules.attackMode){
                var enemy=mindustry.Vars.state.rules.waveTeam.rules();
                enemy.cheat=enemy.infiniteResources=enemy.fillItems=false;
            }
            for(var block : mindustry.Vars.content.blocks()){
                if(block instanceof Drill drill && drill.isVanilla() && drill.tier >= Items.tungsten.hardness){
                    if(drill.blockedItems == null) drill.blockedItems = new Seq<>();
                    if(drill.blockedItems.addUnique(Items.tungsten)) restricted.add(drill);
                }
            }
        });
        planet.ruleSetter = rules -> {
            rules.waveTeam = Team.crux;
            rules.placeRangeCheck = false;
            rules.derelictRepair = true;
            rules.coreDestroyClear = true;
        };
    }

    private static void addCores(){
        var parent=planet.techTree;
        var serpuloParent=Planets.serpulo.techTree;
        for(String material:new String[]{"pyrite","tungsten","nova","flare"}){
            var core=(CoreBlock)mindustry.Vars.content.block("starlight-core-"+material);
            core.shownPlanets.clear();
            core.databaseTabs.clear();
            core.shownPlanets.add(Planets.serpulo);
            core.databaseTabs.add(Planets.serpulo);
            var node=new TechNode(parent,core,core.isFirstTier?ItemStack.empty:ItemStack.copy(core.requirements));
            node.planet=planet;
            parent=node;

            // Keep the same paid research when switching planets, with separate tree parents.
            var shared=new TechNode(serpuloParent,core,ItemStack.copy(node.requirements));
            shared.planet=Planets.serpulo;
            shared.finishedRequirements=node.finishedRequirements;
            serpuloParent=shared;

            // Match Mindustry's lower-left anchor for even-sized cores.
            int center=(core.size-1)/2;
            var tile=new Schematic.Stile(core,center,center,null,(byte)0);
            var loadout=new Schematic(Seq.with(tile),StringMap.of("name",core.localizedName),core.size,core.size);
            if(core.isFirstTier){
                planet.defaultCore=core;
                planet.generator.defaultLoadout=loadout;
            }
            arc.Events.on(mindustry.game.EventType.ClientLoadEvent.class,e->{
                mindustry.Vars.schematics.getLoadouts(core).insert(0,loadout);
            });
        }
    }

    /** Keep the shared unlocks while allowing a separate T5 branch. */
    public static void linkResearch(){
        starlight.StarlightTechTree.linkMortarian(planet);
        addCores();
        planet.techTree.addPlanet(planet);
        planet.techTree.addDatabaseTab(planet);
        for(String id:new String[]{"nova-slag","stellar-flare-ore"}){
            var ore=mindustry.Vars.content.block("starlight-ore-"+id);
            ore.shownPlanets.add(planet);
            ore.databaseTabs.add(planet);
            ore.itemDrop.shownPlanets.add(planet);
            ore.itemDrop.databaseTabs.add(planet);
        }
        Items.tungsten.shownPlanets.add(planet);
        Items.tungsten.databaseTabs.add(planet);
        for(var tile : new mindustry.world.Block[]{mindustry.Vars.content.block("starlight-ore-mortarian-tungsten"),sand,grass,rock,water,wall,mindustry.Vars.content.block("starlight-ore-pyrite"),mindustry.Vars.content.block("starlight-ore-graphite"),mindustry.Vars.content.block("starlight-ore-solid-water")}){
            tile.shownPlanets.add(planet);
            tile.databaseTabs.add(planet);
        }
    }
}
