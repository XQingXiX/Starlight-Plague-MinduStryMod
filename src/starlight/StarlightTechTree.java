package starlight;

import mindustry.content.Planets;
import mindustry.content.TechTree.TechNode;
import mindustry.ctype.UnlockableContent;
import mindustry.game.Objectives.Produce;
import mindustry.game.Objectives.Research;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.type.Liquid;
import mindustry.type.Planet;
import starlight.world.blocks.AstralFoundry;

import static mindustry.Vars.content;

/**
 * Serpulo stops at T4. Erekir and Mortarian have the full assembly branch.
 *
 * The JSON "research" fields are intentionally not used because they can only attach a
 * single node to one planet's tree.
 */
public class StarlightTechTree{
    private static final String[] MOD_CONTENT = {
        "starlight-dormant-spore", "starlight-fungal-mass", "starlight-living-hypha",
        "starlight-eclipse-sap", "starlight-purge-fluid",
        "starlight-lumen-fiber", "starlight-lumen-gel",
        "starlight-dust-harvester", "starlight-cosmic-dust", "starlight-stardust", "starlight-staralloy", "starlight-starcore", "starlight-lumina",
        "starlight-stardust-collector", "starlight-star-smelter", "starlight-star-refinery", "starlight-large-lumen-refinery",
        "starlight-stellar-forge", "starlight-stardust-generator", "starlight-star-battery",
        "starlight-corona-generator", "starlight-stellar-remnant", "starlight-star-power-node",
        "starlight-flare-alloy-synthesizer", "starlight-flare-alloy", "starlight-flare-drill",
        "starlight-slag-cracker", "starlight-fission-product",
        "starlight-star-mender", "starlight-star-turret", "starlight-meteor", "starlight-gemini", "starlight-aegis-projector", "starlight-eternal-turret"
    };

    public static void load(){
        for(Planet planet : new Planet[]{Planets.serpulo, Planets.erekir}){
            if(planet.techTree == null) continue;
            TechNode root = planet.techTree;

            var converter = node(planet,root,"starlight-pyrite-converter");
            var pyrite = node(planet,converter,"starlight-pyrite");
            transport(pyrite,"starlight-interception-net");
            var drill = node(planet,pyrite,"starlight-hydraulic-drill","starlight-pyrite/70");
            var tractor = node(planet,drill,"starlight-tractor-drill","starlight-stardust/150","silicon/75","starlight-pyrite/150");
            node(planet,tractor,"starlight-overload-drill","starlight-pyrite/125","silicon/100","starlight-stardust/100","tungsten/50");
            var deepDrill = node(planet,tractor,"starlight-slag-drill","starlight-nova-slag/75","starlight-solid-water/150","graphite/150","tungsten/225");
            if(planet == Planets.serpulo){
                show(mindustry.content.Items.tungsten,planet);
                var converterRoot = node(planet,root,"starlight-tungsten-converter");
                show(converterRoot.content,planet);
                // Mortarian omits this entire branch and relies on its ore deposits.
                var slag = transport(converterRoot, "starlight-slag-converter");
                transport(slag, "starlight-flare-converter");
            }
            show(find("starlight-nova-slag"),planet);
            show(find("starlight-stellar-flare-ore"),planet);
            var slagOre = node(planet, tractor, "starlight-nova-slag");
            // Reuse Erekir's tungsten research. The shared Serpulo/Mortarian mining
            // branch needs its own production node, independent of the converter.
            var tungsten = mindustry.content.Items.tungsten.techNodes.find(n -> n.rootNode == root);
            if(tungsten == null) tungsten = node(planet, tractor, "tungsten");
            transport(tungsten, "starlight-small-warehouse");
            transport(slagOre, "starlight-large-warehouse");
            var ore = node(planet, deepDrill, "starlight-stellar-flare-ore");
            oreSynthesis(slagOre, "starlight-slag-synthesizer");
            oreSynthesis(ore, "starlight-flare-synthesizer");
            fungalIndustry(planet, slagOre);
            var casting = node(planet, ore, "starlight-flare-alloy-synthesizer",
                "tungsten/750", "starlight-stellar-flare-ore/500", "silicon/1000",
                "starlight-staralloy/400", "starlight-solid-water/500");
            casting.objectives.add(new Research(find("starlight-lumina")));
            var ingot = node(planet, casting, "starlight-flare-alloy");
            transport(ingot, "starlight-flare-relay");
            transport(ingot, "starlight-flare-battery");
            transport(ingot, "starlight-gravity-stack-belt");
            transport(ingot, "starlight-wormhole");
            node(planet, ingot, "starlight-flare-drill", "starlight-stellar-flare-ore/150",
                "tungsten/200", "starlight-flare-alloy/50", "graphite/150");
            var solidWater = node(planet,drill,"starlight-solid-water");
            transport(transport(solidWater,"starlight-star-water-pump"),"starlight-star-extractor");
            transport(drill,"starlight-water-solidifier");
            for(var id : new String[]{"pyrite-converter","pyrite","hydraulic-drill","tractor-drill","overload-drill","slag-drill","solid-water"}){
                show(find("starlight-"+id),planet);
            }

            var pump = transport(pyrite, "starlight-star-pump");
            var hydro = node(planet, pump, "starlight-hydro-generator", "starlight-pyrite/25", "graphite/25");
            show(hydro.content, planet);
            var mender = transport(hydro, "starlight-compact-mender");
            transport(mender, "starlight-compact-shield");
            node(planet, hydro, "starlight-star-power-node", "starlight-pyrite/100", "graphite/60", "starlight-solid-water/60");
            transport(pump, "starlight-star-turbopump");
            var conduit = transport(pump, "starlight-star-conduit");
            transport(conduit, "starlight-star-armored-conduit");
            transport(transport(conduit, "starlight-star-liquid-junction"), "starlight-star-liquid-bridge");
            var splitter = transport(conduit, "starlight-star-liquid-router");
            var tank = transport(transport(splitter, "starlight-star-liquid-container"), "starlight-star-liquid-tank");
            transport(tank, "starlight-particle-field-emitter");

            TechNode harvester = node(planet, root, "starlight-dust-harvester",
                "starlight-pyrite/200", "starlight-solid-water/150", "graphite/75");
            if(harvester != null) node(planet, harvester, "starlight-cosmic-dust");
            transport(harvester,"starlight-dust-separator");

            TechNode collector = node(planet, root, "starlight-stardust-collector",
                "starlight-pyrite/350", "starlight-cosmic-dust/250", "silicon/200", "graphite/20");
            if(collector == null) continue;

            node(planet, collector, "starlight-stardust");

            {
                node(planet, collector, "starlight-glint", "starlight-pyrite/135", "graphite/90", "silicon/45", "starlight-stardust/60");
                show(content.block("starlight-glint"), planet);
                if(harvester != null){
                    node(planet, harvester, "starlight-duststorm", "starlight-pyrite/180", "starlight-solid-water/100", "graphite/40", "starlight-cosmic-dust/80");
                    show(content.block("starlight-duststorm"), planet);
                }
            }
            if(planet == Planets.serpulo){
                TechNode parent = pyrite;
                for(String prefix : new String[]{"starlight-traction-", "starlight-gravity-"}){
                    parent = transport(parent, prefix + "belt");
                    transport(parent, prefix + "armored-belt");
                    transport(transport(parent, prefix + "junction"), prefix + "bridge");
                    TechNode router = transport(parent, prefix + "router");
                    if(prefix.equals("starlight-gravity-")) transport(router, prefix + "unloader");
                    transport(transport(router, prefix + "sorter"), prefix + "inverted-sorter");
                    transport(transport(router, prefix + "overflow"), prefix + "underflow");
                }
            }

            assemblyBranch(planet, collector, planet == Planets.serpulo ? 4 : 5);

            TechNode smelter = node(planet, collector, "starlight-star-smelter",
                "starlight-pyrite/400", "tungsten/250", "silicon/200", "starlight-stardust/80");
            if(smelter != null){
                node(planet, smelter, "starlight-staralloy", "starlight-stardust/150");
                TechNode kuiper = node(planet, smelter, "starlight-star-turret",
                    "tungsten/600", "silicon/500", "starlight-staralloy/150");
                if(kuiper != null){
                    node(planet, kuiper, "starlight-meteor",
                        "starlight-pyrite/600", "graphite/750", "tungsten/300", "starlight-stardust/700", "starlight-cosmic-dust/700");
                    node(planet, kuiper, "starlight-gemini",
                        "tungsten/900", "silicon/800", "starlight-nova-slag/500", "starlight-staralloy/450");
                }
                node(planet, smelter, "starlight-aegis-projector",
                    "starlight-pyrite/900", "tungsten/700", "silicon/800", "starlight-staralloy/250");

                TechNode forge = node(planet, smelter, "starlight-stellar-forge",
                    "tungsten/800", "starlight-stellar-flare-ore/400", "silicon/600", "starlight-staralloy/250", "starlight-fission-product/100");
                if(forge != null){
                    TechNode coreNode = node(planet, forge, "starlight-starcore", "starlight-staralloy/120");
                    TechNode forgeParent = coreNode != null ? coreNode : forge;
                    node(planet, forgeParent, "starlight-eternal-turret",
                        "starlight-stellar-flare-ore/800", "silicon/700", "starlight-staralloy/500", "starlight-starcore/120", "starlight-stellar-remnant/40");
                }
            }

            TechNode refinery = node(planet, collector, "starlight-star-refinery",
                "starlight-pyrite/350", "graphite/250", "silicon/200", "starlight-solid-water/80");
            if(refinery != null){
                node(planet, refinery, "starlight-lumina");
                node(planet, refinery, "starlight-large-lumen-refinery",
                    "tungsten/500", "silicon/600", "starlight-staralloy/200", "starlight-solid-water/300");
                node(planet, refinery, "starlight-star-mender",
                    "starlight-pyrite/500", "tungsten/400", "silicon/400", "starlight-staralloy/100");
            }

            // Keep the two new materials off the existing progression path.
            transport(tractor, "starlight-dust-compressor");
            var spinner = transport(tractor, "starlight-lumen-spinner");
            var mixer = transport(tractor, "starlight-gel-mixer");
            for(var machine : new TechNode[]{spinner, mixer}){
                machine.objectives.add(new Research(find("starlight-lumina")));
            }
            var fiber = node(planet, spinner, "starlight-lumen-fiber");
            var gel = node(planet, mixer, "starlight-lumen-gel");
            transport(fiber, "starlight-lightweaver");
            transport(gel, "starlight-gel-mortar");
            transport(gel, "starlight-lumen-grower");
            var mill = transport(smelter, "starlight-alloy-mill");
            mill.objectives.add(new Produce(fiber.content));

            TechNode generator = node(planet, collector, "starlight-stardust-generator",
                "starlight-pyrite/500", "starlight-solid-water/400", "silicon/300", "starlight-stardust/100");
            if(generator != null){
                var cracker = node(planet, generator, "starlight-slag-cracker",
                    "starlight-nova-slag/1500", "silicon/1250", "starlight-solid-water/100", "tungsten/500");
                cracker.objectives.add(new Research(find("starlight-lumina")));
                node(planet, cracker, "starlight-fission-product");
                TechNode corona = node(planet, generator, "starlight-corona-generator",
                    "starlight-stellar-flare-ore/500", "starlight-staralloy/100", "starlight-solid-water/500", "starlight-nova-slag/500",
                    "graphite/700", "starlight-stardust/2000", "starlight-cosmic-dust/3000");
                if(corona != null){
                    node(planet, corona, "starlight-stellar-remnant");
                    corona.objectives.add(new Research(find("starlight-starcore")), new Research(find("starlight-lumina")));
                }
                node(planet, generator, "starlight-star-battery",
                    "starlight-pyrite/500", "tungsten/500", "silicon/400", "starlight-staralloy/120");
            }
            wall(planet, "pyrite-wall", "pyrite");
            wall(planet, "mortarian-tungsten-wall", "tractor-drill");
            wall(planet, "nova-slag-wall", "nova-slag");
            wall(planet, "staralloy-wall", "staralloy");
            wall(planet, "stellar-flare-ore-wall", "stellar-flare-ore");
            wall(planet, "field-wall", "stellar-flare-ore-wall");
            wall(planet, "flare-alloy-wall", "flare-alloy");
            wall(planet, "stellar-remnant-wall", "stellar-remnant");
            gun(planet, "grit", "pyrite");
            gun(planet, "shrike", "glint");
            gun(planet, "crag", "duststorm");
            gun(planet, "arclet", "stardust-generator");
            gun(planet, "rime", "solid-water");
            gun(planet, "splitter", "star-turret");
            gun(planet, "skyveil", "shrike", "tractor-drill");
            gun(planet, "meltwave", "star-refinery", "tractor-drill");
            gun(planet, "daybreak", "meteor", "slag-drill", "flare-alloy");
            gun(planet, "cascade", "crag", "staralloy", "slag-cracker");
            gun(planet, "arbalest", "skyveil", "staralloy", "slag-drill", "flare-alloy");
            gun(planet, "fluxstorm", "meteor", "slag-cracker");
            gun(planet, "sundrop", "daybreak", "corona-generator", "flare-alloy");
        }

        // Show all mod content in both planets' build menus and core database tabs.
        for(String name : MOD_CONTENT){
            UnlockableContent c = find(name);
            if(c != null){
                show(c, Planets.serpulo);
                show(c, Planets.erekir);
            }
        }
    }

    private static void wall(Planet planet, String id, String parent){
        var branch = find("starlight-" + parent).techNodes.find(n -> n.planet == planet);
        var block = content.block("starlight-" + id);
        var cost = ItemStack.copy(block.requirements);
        for(var stack : cost) stack.amount *= 10;
        new TechNode(branch, block, cost).planet = planet;
        show(block, planet);
    }

    private static void gun(Planet planet, String id, String parent, String... gates){
        var block = content.block("starlight-" + id);
        var branch = find("starlight-" + parent).techNodes.find(n -> n.planet == planet);
        var node = new TechNode(branch, block, ItemStack.copy(block.requirements));
        node.planet = planet;
        for(var gate : gates) node.objectives.add(new Research(find("starlight-" + gate)));
        show(block, planet);
    }

    private static void fungalIndustry(Planet planet, TechNode slag){
        var spores = node(planet, transport(slag,"starlight-spore-inducer"),"starlight-dormant-spore");
        transport(slag,"starlight-mat-harvester");
        transport(spores,"starlight-culture-bed");
        var mass = node(planet, transport(spores,"starlight-tissue-vat"),"starlight-fungal-mass");
        var threads = node(planet, transport(mass,"starlight-hypha-loom"),"starlight-living-hypha");
        transport(threads,"starlight-hypha-wall");
        transport(threads,"starlight-myco-reactor");
        transport(mass,"starlight-tissue-recycler");
        var sap = node(planet, transport(mass,"starlight-sap-extractor"),"starlight-eclipse-sap");
        transport(sap,"starlight-miasma");
        var purge=node(planet, transport(spores,"starlight-purge-mixer"),"starlight-purge-fluid");
        transport(purge,"starlight-purge-mist");
    }

    private static void oreSynthesis(TechNode ore, String id){
        var branch = transport(ore, id);
        branch.objectives.add(new Produce(ore.content));
        if(ore.planet != Planets.serpulo){
            var shared = branch.content.techNodes.find(n -> n.planet == Planets.serpulo);
            if(shared != null) branch.finishedRequirements = shared.finishedRequirements;
        }
    }

    private static void exclusive(String id, Planet planet){
        var block = content.block("starlight-" + id);
        block.shownPlanets.clear();
        block.databaseTabs.clear();
        show(block, planet);
    }

    // Keep the common branches and completed research. Only the assembly path differs.
    public static void linkMortarian(Planet planet){
        // JSON crafters can inherit Serpulo visibility independently of their tech nodes.
        for(String ore : new String[]{"slag","flare"}){
            exclusive(ore+"-converter", Planets.serpulo);
        }
        // Planet visibility also controls custom games. Only campaign rules ban these.
        var last = (AstralFoundry)content.block(AstralFoundry.blockName(5));
        last.shownPlanets.add(Planets.serpulo);
        for(var plan : last.plans) plan.unit.shownPlanets.add(Planets.serpulo);
        var root = planet.techTree = new TechNode(null, planet, ItemStack.empty);
        root.planet = planet;
        root.name = planet.name;
        mindustry.content.TechTree.roots.add(root);
        // Both synthesizers come with the shared mining branch.
        show(find("starlight-slag-synthesizer"), planet);
        show(find("starlight-flare-synthesizer"), planet);
        for(var branch : Planets.serpulo.techTree.children){
            if(branch.content == content.block("starlight-tungsten-converter")) continue;
            if(branch.content != content.block("starlight-stardust-collector")){
                root.children.add(branch);
                continue;
            }
            var collector = new TechNode(root, branch.content, branch.requirements);
            collector.objectives = branch.objectives;
            for(var child : branch.children){
                if(child.content != content.block(AstralFoundry.blockName(1))) collector.children.add(child);
            }
            assemblyBranch(planet, collector, 5);
            collector.each(n -> {
                if(n.planet != planet) return;
                var shared = n.content.techNodes.find(other -> other.planet == Planets.serpulo);
                if(shared != null) n.finishedRequirements = shared.finishedRequirements;
            });
        }
    }

    private static void assemblyBranch(Planet planet, TechNode collector, int limit){
        TechNode assembly = collector, support = null;
        // Keep unit branches and their material gates independent of plan indices.
        TechNode[] models = new TechNode[AstralUnits.line.length + 1];
        for(int tier=1; tier<=limit; tier++){
            var factory = (AstralFoundry)content.block(AstralFoundry.blockName(tier));
            assembly = new TechNode(assembly, factory, ItemStack.copy(factory.requirements));
            assembly.planet = planet;
            show(factory, planet);
            // Parent 0 starts a line at its own tier's foundry.
            models[0] = assembly;
            for(int i=0; i<factory.plans.size; i++){
                var plan = factory.plans.get(i);
                if(tier <= RepairCraft.line.length && plan.unit == RepairCraft.line[tier-1]){
                    support = researchUnit(planet, support == null ? assembly : support, plan, factory);
                    continue;
                }
                int model = AstralUnits.tiers[tier-1][i];
                addModel(planet, models, model, plan, factory);
            }
        }
    }

    private static void addModel(Planet planet, TechNode[] models, int model,
                                 AstralFoundry.UnitPlan plan, AstralFoundry factory){
        int parent = switch(model){
            case 1, 2, 8 -> 0;
            case 3 -> 1;
            case 4 -> 2;
            case 5, 7 -> 3;
            case 6 -> 4;
            case 9 -> 5;
            case 10 -> 8;
            case 11 -> 7;
            case 12 -> 6;
            case 13 -> 9;
            case 14 -> 12;
            case 15 -> 11;
            default -> throw new IllegalArgumentException("Unknown astral model " + model);
        };
        models[model] = researchUnit(planet, models[parent], plan, factory);
    }

    private static TechNode researchUnit(Planet planet, TechNode parent,
                                         AstralFoundry.UnitPlan plan, AstralFoundry factory){
        ItemStack[] research = new ItemStack[plan.requirements.length];
        for(int i=0; i<research.length; i++){
            var stack = plan.requirements[i];
            research[i] = new ItemStack(stack.item, stack.amount * 3);
        }
        var node = new TechNode(parent, plan.unit, research);
        node.planet = planet;
        // UnitFactory recipes do not create material objectives automatically.
        var objectives = node.objectives;
        if(parent.content != factory) objectives.add(new Research(factory));
        for(var stack : plan.requirements){
            if(!objectives.contains(o -> o instanceof Research r && r.content == stack.item)){
                objectives.add(new Research(stack.item));
            }
        }
        show(plan.unit, planet);
        return node;
    }

    private static TechNode transport(TechNode parent, String id){
        var block = content.block(id);
        show(block, parent.planet);
        var branch = new TechNode(parent, block, block.researchRequirements());
        branch.planet = parent.planet;
        return branch;
    }

    private static void show(UnlockableContent c, Planet planet){
        c.shownPlanets.add(planet);
        c.databaseTabs.add(planet);
    }

    private static UnlockableContent find(String name){
        UnlockableContent c = content.block(name);
        if(c == null) c = content.item(name);
        if(c == null) c = content.liquid(name);
        return c;
    }

    private static TechNode node(Planet planet, TechNode parent, String name, String... requirements){
        UnlockableContent c = find(name);
        if(c == null) return null;

        TechNode node = new TechNode(parent, c, stacks(requirements));
        node.planet = planet;
        if(c instanceof Item || c instanceof Liquid){
            node.objectives.add(new Produce(c));
        }
        return node;
    }

    private static ItemStack[] stacks(String... requirements){
        ItemStack[] out = new ItemStack[requirements.length];
        for(int i = 0; i < requirements.length; i++){
            int slash = requirements[i].lastIndexOf('/');
            Item item = content.item(requirements[i].substring(0, slash));
            int amount = Integer.parseInt(requirements[i].substring(slash + 1));
            out[i] = new ItemStack(item, amount);
        }
        return out;
    }
}
