#!/usr/bin/env python3
"""Generate the English and Simplified Chinese bundle files."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BUNDLES = ROOT / "bundles"
BUNDLES.mkdir(exist_ok=True)

EN = {
    "block.starlight-flare-battery.name": "Flare Energy Array",
    "block.starlight-flare-battery.description": "Stores up to 1,000,000 power. The cell lights indicate its charge.",
    "block.starlight-particle-field-emitter.name": "Particle Field Emitter",
    "block.starlight-particle-field-emitter.description": "Feed one liquid through a conduit. Tap to link compatible factories or other emitters. Tap the emitter again to auto-link or clear its links. Red channels carry particles matching the liquid. Each link transfers up to 120 units/s.",
    "block.starlight-gravity-stack-belt.name": "Gravity Stack Conveyor",
    "block.starlight-gravity-stack-belt.description": "Loads 32 identical items per stack. Moves stacks at gravity belt speed and distributes items at the end. Full throughput: 240 items per second.",
    "block.starlight-flare-relay.name": "Pulse Relay",
    "block.starlight-flare-relay.description": "Connects up to 4 power links within 200 tiles. Blue and gold particles spiral along each link.",
    "block.starlight-small-warehouse.name": "Small Warehouse",
    "block.starlight-small-warehouse.description": "Stores up to 1,000 of each item. Place next to a core to expand its storage.",
    "block.starlight-large-warehouse.name": "Large Warehouse",
    "block.starlight-large-warehouse.description": "Stores up to 10,000 of each item. Place next to a core to expand its storage.",
    "difficulty.starlight-legendary": "Legendary",
    "block.starlight-wormhole.name": '"Wormhole"',
    "block.starlight-wormhole.description": "Links to another wormhole within 167 tiles. Turns at 720°/s and sends up to 1,500 items once per second. Multiple senders share a receiving rate of 5,000 items/s. Leave the receiver unlinked to unload.",
    "setting.starlight-legendary.name": "Legendary (global)  •  Enemy health 250%, wave count 300%",
    "setting.starlight-legendary.description": "Enemy health 250%, wave count 300%. Applies to all campaigns and custom PvE games. The host controls multiplayer difficulty.",
    "item.starlight-flare-alloy.name": "Stellar Flare Alloy",
    "item.starlight-flare-alloy.description": "An iridescent ingot cast from tungsten, stellar flare ore and lumen crystals.",
    "block.starlight-flare-alloy-synthesizer.name": "Stellar Flare Alloy Synthesizer",
    "block.starlight-flare-alloy-synthesizer.description": "Casts two stellar flare alloy ingots every 2 seconds using 2 tungsten, 2 stellar flare ore, 3 lumen crystals and 6 lumina.",
    "block.starlight-flare-drill.name": "Stellar Flare Drill",
    "block.starlight-flare-drill.description": "Mines ores up to hardness 8 at three times the speed of a slag drill when both drills fully cover the same type of ore. Supplying 6 water per second increases steady output to 2.56 times the base rate.",
    "block.starlight-slag-converter.name": "Nova Slag Converter",
    "block.starlight-slag-converter.description": "On Serpulo, instantly converts one thorium into one nova slag without power.",
    "block.starlight-flare-converter.name": "Stellar Flare Converter",
    "block.starlight-flare-converter.description": "On Serpulo, instantly converts one surge alloy into one stellar flare ore without power.",
    "item.starlight-fission-product.name": "Fission Product",
    "item.starlight-fission-product.description": "Gray-green residue left after nova slag releases its energy.",
    "block.starlight-slag-cracker.name": "Slag Cracker",
    "block.starlight-slag-cracker.description": "Draws 300 power over one second on cold start. Converts 6 nova slag and 12 lumina into 10 fission products every 6 seconds, generating 1,024 power per second. Requires a new start after a shutdown.",
    "bar.starlight-ignition": "Ignition",
    "item.starlight-nova-slag.name": "Nova Slag",
    "item.starlight-nova-slag.description": "A violet mineral with seams of molten starlight. Mined with a tractor drill.",
    "block.starlight-ore-nova-slag.name": "Nova Slag Deposit",
    "item.starlight-stellar-flare-ore.name": "Stellar Flare Ore",
    "item.starlight-stellar-flare-ore.description": "A dense crystal with a brilliant core. Mined with a slag drill or a stellar flare drill.",
    "block.starlight-ore-stellar-flare-ore.name": "Stellar Flare Deposit",
    "block.starlight-ore-mortarian-tungsten.name": "Mortarian Tungsten Ore",
    "block.starlight-ore-graphite.name": "Graphite Ore",
    "block.starlight-star-water-pump.description": "Pumps water or oil. Uses 150 power per second and extracts 240 units per second when all nine tiles cover the same liquid at standard efficiency.",
    "block.starlight-star-water-pump.name": "Gravity Pump",
    "block.starlight-water-solidifier.name": "Water Solidifier",
    "block.starlight-water-solidifier.description": "Converts 10 units of water into 4 solid water per second without power.",
    "block.starlight-ore-solid-water.name": "Solid Water Ore",
    "item.starlight-solid-water.description": "A water-bearing mineral stable at ambient temperatures. Use a hydraulic drill to mine it. Core units cannot extract it.",
    "item.starlight-solid-water.name": "Solid Water",
    "item.starlight-pyrite.name": "Pyrite",
    "item.starlight-pyrite.description": "A basic construction material. Core units can mine it directly.",
    "block.starlight-ore-pyrite.name": "Pyrite Ore",
    "block.starlight-tractor-drill.name": "Tractor Drill",
    "block.starlight-overload-drill.name": "Overload Drill",
    "block.starlight-overload-drill.description": "Mines tier 5 ores and below at 0.36 items/s. An entire active cluster draws 200 power/s. Items are available instantly at every outlet. Every 200 surplus power/s on the grid adds 5% of base speed without limit or additional draw. Adjacent allied overload drills mining the same ore share storage (20 per drill) and power. Connect a conveyor and power anywhere on the cluster. If any drill touches the core, the entire cluster delivers directly at full speed.",
    "block.starlight-tractor-drill.description": "Uses power to mine surface tungsten, nova slag and other ores up to hardness 5. Supplying 6 water per second increases steady output to 2.56 times the base rate.",
    "block.starlight-slag-drill.name": "Slag Drill",
    "block.starlight-slag-drill.description": "Uses power to mine stellar flare ore and other ores up to hardness 8. Supplying 6 water per second increases steady output to 2.56 times the base rate.",
    "block.starlight-hydraulic-drill.name": "Hydraulic Drill",
    "block.starlight-hydraulic-drill.description": "Mines solid water and ores up to tier 3 without power or water. Supplying 6 water per second quadruples output.",
    "block.starlight-tungsten-converter.name": "Tungsten Converter",
    "block.starlight-tungsten-converter.description": "Instantly converts one titanium into one tungsten without power.",
    "block.starlight-pyrite-converter.name": "Pyrite Converter",
    "block.starlight-pyrite-converter.description": "Instantly converts each unit of copper into one unit of pyrite without power.",
    "sector.starlight-landing.name": "Landing Site",
    "sector.starlight-landing.description": "Destroy the enemy core in the north to secure your landing site.",
    "techtree.starlight-mortarian": "Mortarian",
    "planet.starlight-mortarian.name": "Mortarian",
    "planet.starlight-mortarian.description": "A violet world of tidal basins, crystalline meadows and fractured slate.",
    "block.starlight-astral-water.name": "Astral Shallows",
    "block.starlight-astral-bloom-deep-sea.name": "Spore Deep Sea",
    "block.starlight-astral-deep-sea.name": "Astral Deep Sea",
    "block.starlight-astral-bloom-shoal.name": "Spore Shoal",
    "block.starlight-astral-shoal.name": "Astral Shoal",
    "block.starlight-astral-sand.name": "Astral Sand",
    "block.starlight-astral-grass.name": "Astral Grass",
    "block.starlight-astral-slate.name": "Astral Slate",
    "block.starlight-astral-cliff.name": "Astral Cliff",
    "block.starlight-astral-tainted-sand.name": "Blighted Sand",
    "block.starlight-astral-bloom-water.name": "Spore Shallows",
    "block.starlight-astral-spore-moss.name": "Spore Moss",
    "block.starlight-astral-vein-slate.name": "Veined Slate",
    "block.starlight-astral-cyst-crag.name": "Cyst Crag",
    "block.starlight-astral-reef-crag.name": "Mycelial Reef",
    "block.starlight-astral-hollow-tree.name": "Hollow Blight Tree",
    "block.starlight-astral-fork-tree.name": "Forked Blight Tree",
    "block.starlight-astral-crooked-tree.name": "Crooked Blight Tree",
    "block.starlight-astral-giant-tree.name": "Giant Blight Tree",
    "block.starlight-astral-colossal-tree.name": "Colossal Plague Tree",
    "block.starlight-glint.name": "Glint",
    "block.starlight-glint.description": "Fires precise crystal bolts at ground and air targets. Each Lumen Crystal supplies two shots.",
    "block.starlight-duststorm.name": "Duststorm",
    "block.starlight-duststorm.description": "Consumes one Fallen Star Dust to launch a curved dust wave. Deals 1 damage, pushes enemy units back 3 tiles and slows them by 20% for 3 seconds.",
    "item.starlight-cosmic-dust.name": "Fallen Star Dust",
    "item.starlight-cosmic-dust.description": "Violet-gray dust flecked with cyan and ember-colored crystals.",
    "block.starlight-dust-harvester.name": "Fallen Star Dust Collector",
    "block.starlight-dust-separator.name": "Dust Separator",
    "block.starlight-dust-separator.description": "Separates 2 Fallen Star Dust every second into either 2 silicon (80%) or 4 lumen crystals (20%).",
    "block.starlight-dust-harvester.description": "Uses power to collect two units of fallen star dust every half second.",
    "item.starlight-stardust.name": "Lumen Crystal",
    "item.starlight-stardust.description": "A blue crystal condensed from high-purity crystalline matter formed in the Big Bang.\nUsed in crafting and power generation.",
    "item.starlight-staralloy.name": "Lumina Alloy",
    "item.starlight-staralloy.description": "A curious material made by fusing tungsten with lumen crystals.\nUsed to build advanced facilities and forge star cores.",
    "item.starlight-stellar-remnant.name": "Stellar Remnant",
    "item.starlight-stellar-remnant.description": "Dense crystalline matter left behind after a miniature star collapses in the Corona Fusion Generator.",
    "item.starlight-starcore.name": "Star Core",
    "item.starlight-starcore.description": "Combining lumina alloy with radioactive material triggers a tiny nuclear fusion reaction.\nThe resulting core powers advanced equipment.",
    "liquid.starlight-lumina.name": "Lumina",
    "liquid.starlight-lumina.description": "A blue liquid extracted from lumen crystals, with an exceptionally high heat capacity.\nAn excellent coolant and a key ingredient in star cores.",
    "status.starlight-armor-break.name": "Armor Break",
    "status.starlight-armor-break.description": "Reduces unit armor by 25% for 5 seconds. Repeated hits refresh the duration.",
    "status.starlight-pollution.name": "Lumen Contamination",
    "status.starlight-pollution.description": "Blight growths cover the armor of Starlight units. Contaminated units have halved combat stats.",
    "status.starlight-mark.name": "Star Mark",
    "status.starlight-mark.description": "Marked by starlight. The target is slowed, takes armor-piercing damage over time, and releases a starlight nova when destroyed.",
    "block.starlight-stardust-collector.name": "Lumen Crystal Condenser",
    "block.starlight-stardust-collector.description": "Uses power to condense airborne crystal fragments into Lumen Crystals.",
    "item.starlight-lumen-fiber.name": "Lumen Fiber",
    "item.starlight-lumen-fiber.description": "A fine tungsten filament for precision rollers and Lightweaver ammunition.",
    "item.starlight-lumen-gel.name": "Lumen Gel",
    "item.starlight-lumen-gel.description": "A translucent gel rich in lumina. Used as a crystal growth medium and Stasis ammunition.",
    "block.starlight-lumen-spinner.name": "Lumen Wire Mill",
    "block.starlight-lumen-spinner.description": "Draws tungsten and lumen crystals into filaments using lumina.",
    "block.starlight-gel-mixer.name": "Lumen Gel Mixer",
    "block.starlight-gel-mixer.description": "Mixes solid water, silicon and lumina into lumen gel.",
    "block.starlight-dust-compressor.name": "Dust Compressor",
    "block.starlight-dust-compressor.description": "Compresses fallen star dust into graphite.",
    "block.starlight-lumen-grower.name": "Lumen Crystal Grower",
    "block.starlight-lumen-grower.description": "Grows lumen crystals on a gel bed using water and fallen star dust.",
    "block.starlight-alloy-mill.name": "Lumina Alloy Rolling Mill",
    "block.starlight-alloy-mill.description": "Fuses tungsten and lumen crystals with lumina and rolls the alloy into plates.",
    "item.starlight-dormant-spore.name": "Dormant Spore",
    "item.starlight-dormant-spore.description": "Seeds tissue cultures and cultivated mats.",
    "item.starlight-fungal-mass.name": "Fungal Mass",
    "item.starlight-fungal-mass.description": "Harvested or cultivated tissue for weaving, extraction, recycling and power.",
    "item.starlight-living-hypha.name": "Living Hyphae",
    "item.starlight-living-hypha.description": "Self-repairing strands woven from fungal mass and lumen fiber.",
    "liquid.starlight-eclipse-sap.name": "Fungal Cell Fluid",
    "liquid.starlight-eclipse-sap.description": "Feeds Miasma turrets.",
    "liquid.starlight-purge-fluid.name": "Purging Fluid",
    "liquid.starlight-purge-fluid.description": "Powers Cleansing Mist turrets.",
    "block.starlight-spore-inducer.name": "Spore Inducer",
    "block.starlight-spore-inducer.description": "Uses heat from nova slag to form dormant spores from dust and water.",
    "block.starlight-tissue-vat.name": "Fungal Culture Vat",
    "block.starlight-tissue-vat.description": "Grows dormant spores in lumen gel and cuts away mature fungal mass.",
    "block.starlight-hypha-loom.name": "Hypha Loom",
    "block.starlight-hypha-loom.description": "Weaves fungal mass and lumen fiber into living hyphae.",
    "block.starlight-sap-extractor.name": "Fungal Cell Fluid Extractor",
    "block.starlight-sap-extractor.description": "Presses fungal cell fluid from fungal mass for Miasma turrets.",
    "block.starlight-tissue-recycler.name": "Fungal Recycler",
    "block.starlight-tissue-recycler.description": "Reclaims 3 silicon, 3 graphite and 1 tungsten from 6 fungal mass.",
    "block.starlight-purge-mixer.name": "Inhibitor Mixer",
    "block.starlight-purge-mixer.description": "Combines dormant spores, lumen gel and lumina into purging fluid.",
    "block.starlight-culture-bed.name": "Culture Bed",
    "block.starlight-culture-bed.description": "Grows one harmless mat every 2 seconds within a 7×7 square. Avoids deposits, liquids and buildings. Pauses when full.",
    "bar.starlight-harvest-disabled": "Disabled",
    "bar.starlight-harvest-full": "Output full",
    "bar.starlight-harvest-search": "No harvestable mats nearby",
    "bar.starlight-harvest-power": "Waiting for power",
    "bar.starlight-harvest-active": "Harvesting",
    "bar.starlight-harvest-return": "Blades returning",
    "block.starlight-mat-harvester.name": "Mat Harvester",
    "block.starlight-mat-harvester.description": "Launches up to three returning saws to harvest enemy mats or friendly cultivated mats within 20 tiles. Yields 2 fungal mass and 1 dormant spore per tile. Sandbox also allows friendly wild mats. Spares factories and nodes.",
    "block.starlight-myco-reactor.name": "Fungal Reactor",
    "block.starlight-myco-reactor.description": "Consumes fungal mass and water. Requires 240 power per second to operate and generates 2,400, for a net output of 2,160 per second.",
    "block.starlight-hypha-wall.name": "Hypha Wall",
    "block.starlight-hypha-wall.description": "After 5 seconds without damage, restores 20 health per second plus 5 per adjacent intact hypha wall.",
    "block.starlight-purge-mist.name": "Cleansing Mist",
    "block.starlight-purge-mist.description": "Fires a 7-tile-radius cloud of Purging Fluid up to 60 tiles. Each cloud attempts to reclaim each infected enemy once. T1–T5 chances are 40%, 30%, 10%, 5% and 1%. Reclaimed units regain their normal stats. Only enemy mat tiles touched by the mist permanently lose the ability to spread or form factories.",
    "block.starlight-lightweaver.name": "Lightweaver",
    "block.starlight-lightweaver.description": "Weaves 2 lumen fibers into a cutting web for 1.4 seconds. Links up to five targets, hitting each enemy on the strands once per pulse.",
    "block.starlight-gel-mortar.name": "Stasis",
    "block.starlight-gel-mortar.description": "Lobs 3 lumen gel. The impact damages ground targets and leaves a pool 5 tiles in radius that slows hostile ground units by 60% for 4 seconds.",
    "status.starlight-gel-bound.name": "Gel Snare",
    "status.starlight-gel-bound.description": "Lumen gel reduces movement speed by 60%.",
    "block.starlight-miasma.name": "Miasma",
    "block.starlight-miasma.description": "Condenses 60 units of fungal cell fluid into a drifting cloud with a 5-tile radius. Range is 110 tiles. Enemy units and buildings touched by the mist take 300 damage per second for 30 seconds. Further clouds refresh the duration.",
    "status.starlight-erosion.name": "Erosion",
    "status.starlight-erosion.description": "Deals 300 damage per second for 30 seconds. Does not stack.",
    "block.starlight-cultivated-mat.name": "Cultivated Mat",
    "block.starlight-cultivated-mat.description": "Spreads twice as often as wild mats on empty land. Never converts buildings or grows factories or defense nodes.",
    "block.starlight-star-smelter.name": "Lumina Synthesizer",
    "block.starlight-star-smelter.description": "Consumes 2 tungsten, 4 lumen crystals, 12 lumina and 400 power every 2 seconds to produce 4 lumina alloy.",
    "block.starlight-star-refinery.name": "Lumen Refinery",
    "block.starlight-large-lumen-refinery.name": "Large Lumen Refinery",
    "block.starlight-large-lumen-refinery.description": "Consumes 4 lumen crystals and 20 water per second to produce 20 lumina.",
    "block.starlight-star-refinery.description": "Dissolves lumen crystals in water to extract lumina.",
    "block.starlight-stellar-forge.name": "Stellar Forge",
    "block.starlight-stellar-forge.description": "Uses lumina alloy, stellar flare ore and fission products to trigger a fusion reaction that creates a star core.\nKeep it somewhere safe…",
    "block.starlight-stardust-generator.name": "Lumen Crystal Generator",
    "block.starlight-hydro-generator.name": "Hydroelectric Plant",
    "block.starlight-hydro-generator.description": "Consumes 6 water per second to generate 50 power per second.",
    "block.starlight-slag-synthesizer.name": "Nova Slag Synthesizer",
    "block.starlight-flare-synthesizer.name": "Stellar Flare Synthesizer",
    "block.starlight-slag-synthesizer.description": "Smelts 3 pyrite, 4 fallen star dust and 2 lumen crystals into 4 nova slag every 2 seconds.",
    "block.starlight-flare-synthesizer.description": "Compresses 3 tungsten, 4 graphite, 4 silicon and 3 nova slag into 3 stellar flare ore every 2 seconds.",

    "block.starlight-stardust-generator.description": "Burns two lumen crystals per second to generate power.",
    "block.starlight-corona-generator.name": "Corona Fusion Generator",
    "block.starlight-corona-generator.description": "Generates 20,000 power per second using two star cores every 4 seconds and 6 units of Lumina per second. Produces 6 Stellar Remnants per cycle. Excess remnants are discarded. Losing Lumina during fusion causes output to rise to 600,000 power/s over 5 seconds. Restoring flow gradually shrinks the star and lowers output to 20,000 power/s. Without coolant the generator collapses and explodes, dealing 6,000 damage to all sides within 20 tiles. Lethal damage stops power generation and triggers an irreversible meltdown even while idle.",
    "block.starlight-star-power-node.name": "Lumen Power Node",
    "block.starlight-star-power-node.description": "Connects up to 30 power links within 35 tiles.",
    "block.starlight-star-battery.name": "Lumen Energy Storage",
    "block.starlight-star-battery.description": "Stores far more power than a standard battery.",
    "block.starlight-star-mender.name": "Regeneration Node",
    "block.starlight-star-mender.description": "Repairs 14% of maximum building health every 4 seconds within 12.5 tiles. Supplying 6 units of Lumina or cryofluid per second extends the radius to 16 tiles without changing the repair interval.",
    "block.starlight-traction-belt.name": "Traction Belt",
    "block.starlight-traction-belt.description": "Transports 8 items per second at 1.5 times the speed of a standard conveyor.",
    "block.starlight-gravity-belt.name": "Gravity Belt",
    "block.starlight-gravity-belt.description": "Transports 20 items per second at twice the speed of a titanium conveyor.",
    "block.starlight-meteor.name": "Meteor",
    "block.starlight-meteor.description": "Fires two laser pulses per second at air and ground targets within 50 tiles. Each beam pierces an unlimited number of targets, dealing 300 damage to each.",
    "block.starlight-gemini.name": "Gemini",
    "block.starlight-gemini.description": "The rail uses Lumina Alloy or Stellar Flare Alloy. The pod fires guided Lumina Crystal rounds or unguided Nova Slag rounds. Mixed loads prioritize Stellar Flare Alloy and Nova Slag.",
    "block.starlight-star-turret.name": "Kuiper",
    "block.starlight-star-turret.description": "Fragments from the Kuiper Belt used to be frequent visitors to Earth. Now they have a new target.",
    "block.starlight-eternal-turret.name": "Yaori",
    "block.starlight-eternal-turret.description": "A product of nuclear fusion. Looks like we’ve got plenty of suns now~ Requires 10 Star Cores and 1,000 Lumina per shot. Charges for 60 seconds when fully supplied. Supports overdrive.",
    "block.starlight-aegis-projector.name": "Atmosphere",
    "block.starlight-aegis-projector.description": "Projects a hexagonal energy shield around nearby buildings. Cryofluid increases shield capacity by 40% (2400 to 3360) and extends the radius by 6 tiles. The shield regenerates and recovers from breaks 30% faster than with water.\nPeriodically releases a starlight pulse that damages and marks enemies inside the shield.",
}

ZH = {
    "block.starlight-flare-battery.name": "炫星储能阵列",
    "block.starlight-flare-battery.description": "储存 100 万电力。电芯亮度随蓄电量变化。",
    "block.starlight-particle-field-emitter.name": "粒子场发射器",
    "block.starlight-particle-field-emitter.description": "用导管输入一种液体。选中后点击工厂或其他发射器建立或断开连接。再次点击自身可自动连接或清空连线。每条红色光道每秒最多输送 120 单位液体，粒子颜色表示正在输送的液体。配方不符时停止输送。",
    "block.starlight-gravity-stack-belt.name": "引力堆叠传送带",
    "block.starlight-gravity-stack-belt.description": "每盘装满 32 件同类物品后，以引力带的速度整盘运输，在末端分流卸货。满载时每秒输送 240 件。",
    "block.starlight-flare-relay.name": "脉冲中继站",
    "block.starlight-flare-relay.description": "蓝金粒子流交缠传输电力。连接距离为 200 格，最多建立 4 条电力连接。",
    "block.starlight-small-warehouse.name": "小仓库",
    "block.starlight-small-warehouse.description": "每种物品最多储存 1,000 个。紧邻核心放置可扩充核心容量。",
    "block.starlight-large-warehouse.name": "大仓库",
    "block.starlight-large-warehouse.description": "每种物品最多储存 10,000 个。紧邻核心放置可扩充核心容量。",
    "difficulty.starlight-legendary": "传奇",
    "block.starlight-wormhole.name": '"虫洞"',
    "block.starlight-wormhole.description": "连接 167 格内的另一座虫洞。炮台每秒旋转 720°，每秒发射一次，每次最多传送 1500 件物品。多个发送端共享每秒 5000 件的接收速率。接收端不设置目标时自动向周围卸货。",
    "setting.starlight-legendary.name": "传奇（全局）  敌人血量 250%，每波数量 300%",
    "setting.starlight-legendary.description": "敌人血量 250%，每波数量 300%。适用于全部星球战役与自定义 PvE 地图，联机由房主决定。",
    "item.starlight-flare-alloy.name": "炫星合金",
    "item.starlight-flare-alloy.description": "以钨、炫星矿和流明晶铸成的合金锭，冷却后仍有星光在金属表面流动。",
    "block.starlight-flare-alloy-synthesizer.name": "炫星合成器",
    "block.starlight-flare-alloy-synthesizer.description": "每 2 秒消耗 2 个钨、2 个炫星矿、3 个流明晶和 6 单位辉液，同时铸出 2 锭炫星合金。",
    "block.starlight-flare-drill.name": "炫星钻头",
    "block.starlight-flare-drill.description": "开采硬度不超过 8 的矿物。同种矿物满覆盖时，采矿速度为熔渣钻头的 3 倍。每秒供水 6 单位时，稳定产量提升至 2.56 倍。",
    "block.starlight-slag-converter.name": "新星熔渣转换厂",
    "block.starlight-slag-converter.description": "赛普罗专用。每输入 1 个钍，立即产出 1 个新星熔渣，无需电力。",
    "block.starlight-flare-converter.name": "炫星矿转换厂",
    "block.starlight-flare-converter.description": "赛普罗专用。每输入 1 个巨浪合金，立即产出 1 个炫星矿，无需电力。",
    "item.starlight-fission-product.name": "裂变产物",
    "item.starlight-fission-product.description": "新星熔渣释放能量后留下的灰绿色结块。",
    "block.starlight-slag-cracker.name": "熔渣裂解器",
    "block.starlight-slag-cracker.description": "冷启动需在 1 秒内输入 300 电力。每 6 秒消耗 6 个新星熔渣和 12 单位辉液，生成 10 个裂变产物，每秒发电 1024。连续运行无需额外供电，停机后需重新启动。",
    "bar.starlight-ignition": "启动充能",
    "item.starlight-nova-slag.name": "新星熔渣",
    "item.starlight-nova-slag.description": "紫红色岩壳间流淌着星光。可使用牵引钻头开采。",
    "block.starlight-ore-nova-slag.name": "新星熔渣矿脉",
    "item.starlight-stellar-flare-ore.name": "炫星矿",
    "item.starlight-stellar-flare-ore.description": "晶面下封存着炽亮的星核。可用熔渣钻头或炫星钻头开采。",
    "block.starlight-ore-stellar-flare-ore.name": "炫星矿脉",
    "block.starlight-ore-mortarian-tungsten.name": "莫塔里安钨矿脉",
    "block.starlight-ore-graphite.name": "石墨矿脉",
    "block.starlight-star-water-pump.description": "从水面或石油池抽取液体。每秒消耗 150 电力，九格全部覆盖同种标准液体时每秒抽取 240 单位。",
    "block.starlight-star-water-pump.name": "引力泵",
    "block.starlight-water-solidifier.name": "固水压制厂",
    "block.starlight-water-solidifier.description": "将水压制成固态水。每秒消耗 10 单位水，产出 4 个固态水，无需电力。",
    "block.starlight-ore-solid-water.name": "固态水矿脉",
    "item.starlight-solid-water.description": "常温下保持固态的含水矿物。核心机无法开采，可使用液能钻头采集。",
    "item.starlight-solid-water.name": "固态水",
    "item.starlight-pyrite.name": "黄铁矿",
    "item.starlight-pyrite.description": "星辉瘟疫的基础建材。核心机可直接开采黄铁矿脉。",
    "block.starlight-ore-pyrite.name": "黄铁矿脉",
    "block.starlight-tractor-drill.name": "牵引钻头",
    "block.starlight-overload-drill.name": "超载钻头",
    "block.starlight-overload-drill.description": "开采硬度不超过 5 的矿物，基础产量为每秒 0.36 个。整个集群工作时合计消耗 200 电力/秒，矿物在集群内瞬时共享。电网每富余 200 电力/秒，采速增加基础值的 5%，无上限。同队开采同种矿物的超载钻头四向相邻时共享库存和电网，每台增加 20 容量。任意一台均可接电或向外输送矿物。任一钻头紧贴核心时，整个集群的产物均可全速直送核心。",
    "block.starlight-tractor-drill.description": "消耗电力开采地表钨矿、新星熔渣及其他硬度不超过 5 的矿物。每秒供水 6 单位时，稳定产量提升至 2.56 倍。",
    "block.starlight-slag-drill.name": "熔渣钻头",
    "block.starlight-slag-drill.description": "消耗电力驱动四片切削刃，开采炫星矿及其他硬度不超过 8 的矿物。每秒供水 6 单位时，稳定产量提升至 2.56 倍。",
    "block.starlight-hydraulic-drill.name": "液能钻头",
    "block.starlight-hydraulic-drill.description": "无需水或电力即可开采固态水及硬度不超过 3 的矿物。每秒供给 6 单位水时，稳定产量提升至 4 倍。",
    "block.starlight-tungsten-converter.name": "钨转换厂",
    "block.starlight-tungsten-converter.description": "每输入 1 个钛立即产出 1 个钨，无需电力。",
    "block.starlight-pyrite-converter.name": "黄铁矿转换厂",
    "block.starlight-pyrite-converter.description": "每输入 1 个铜立即产出 1 个黄铁矿，无需电力。",
    "sector.starlight-landing.name": "降落点",
    "sector.starlight-landing.description": "摧毁北方的敌方核心，夺取降落点。",
    "techtree.starlight-mortarian": "莫塔里安",
    "planet.starlight-mortarian.name": "莫塔里安",
    "planet.starlight-mortarian.description": "紫雾笼罩的星球。青蓝色的浅海穿过银紫沙洲，草原与断崖间散落着橙红和青色的晶簇。",
    "block.starlight-astral-water.name": "星幻浅水",
    "block.starlight-astral-bloom-deep-sea.name": "孢沫深海",
    "block.starlight-astral-deep-sea.name": "星幻深海",
    "block.starlight-astral-bloom-shoal.name": "孢沫浅滩",
    "block.starlight-astral-shoal.name": "星幻浅滩",
    "block.starlight-astral-sand.name": "星幻沙地",
    "block.starlight-astral-grass.name": "星幻草地",
    "block.starlight-astral-slate.name": "星幻板岩",
    "block.starlight-astral-cliff.name": "星幻岩壁",
    "block.starlight-astral-tainted-sand.name": "疫染沙地",
    "block.starlight-astral-bloom-water.name": "孢沫浅水",
    "block.starlight-astral-spore-moss.name": "绯孢苔地",
    "block.starlight-astral-vein-slate.name": "菌脉板岩",
    "block.starlight-astral-cyst-crag.name": "囊生岩壁",
    "block.starlight-astral-reef-crag.name": "青蚀岩壁",
    "block.starlight-astral-hollow-tree.name": "空髓疫树",
    "block.starlight-astral-fork-tree.name": "分杈疫树",
    "block.starlight-astral-crooked-tree.name": "曲骨疫树",
    "block.starlight-astral-giant-tree.name": "巨型疫树",
    "block.starlight-astral-colossal-tree.name": "超巨大瘟疫树",
    "block.starlight-glint.name": "星芒",
    "block.starlight-glint.description": "将流明晶切削成晶梭，连续射击空中和地面目标。每颗流明晶可供两发。",
    "block.starlight-duststorm.name": "尘暴",
    "block.starlight-duststorm.description": "每消耗 1 份凋星微尘，发射一片弧形尘浪。造成 1 点伤害，将敌方空中和地面单位击退 3 格，并使其移动速度降至原来的 80%，持续 3 秒。",
    "item.starlight-cosmic-dust.name": "凋星微尘",
    "item.starlight-cosmic-dust.description": "从空中飘落的灰紫色微尘，夹杂着青蓝与橙红的晶粒。",
    "block.starlight-dust-harvester.name": "凋星微尘收集器",
    "block.starlight-dust-separator.name": "微尘分选厂",
    "block.starlight-dust-separator.description": "每秒分选 2 个凋星微尘。每批有 80% 概率产出 2 个硅，20% 概率产出 4 个流明晶。", 
    "block.starlight-dust-harvester.description": "通电后自动收集凋星微尘，每 0.5 秒产出 2 个。",
    "item.starlight-stardust.name": "流明晶",
    "item.starlight-stardust.description": "由宇宙爆炸时出现的高纯度晶体凝结而成的蓝色晶体。\n用于合成或者发电",
    "item.starlight-staralloy.name": "辉合金",
    "item.starlight-staralloy.description": "由钨与流明晶熔炼而成，晶体表面泛着金属光泽。\n用于建造高级设施与锻造恒星核心。",
    "item.starlight-stellar-remnant.name": "恒星遗骸",
    "item.starlight-stellar-remnant.description": "日冕聚变发电机内的微型恒星湮灭后留下的致密晶体。",
    "item.starlight-starcore.name": "恒星核心",
    "item.starlight-starcore.description": "将辉合金与放射物放置于一起触发了微型核聚变\n为尖端设备供能。",
    "liquid.starlight-lumina.name": "辉液",
    "liquid.starlight-lumina.description": "由流明晶析出的蓝色液体，拥有极高的热容。\n极佳的冷却液，也是合成恒星核心的关键材料。",
    "status.starlight-armor-break.name": "破甲",
    "status.starlight-armor-break.description": "单位护甲降至原来的 75%，持续 5 秒。再次命中刷新持续时间。",
    "status.starlight-pollution.name": "流明污染",
    "status.starlight-pollution.description": "菌核在星辉单位的装甲上蠕动，长出肢节与尖刺。侵蚀单位的战斗属性减半。",
    "status.starlight-mark.name": "星蚀",
    "status.starlight-mark.description": "被星辉标记。目标减速、持续受到穿甲伤害，并在死亡时释放星辉新星。",
    "block.starlight-stardust-collector.name": "流明晶凝聚器",
    "block.starlight-stardust-collector.description": "消耗电力，将空气中的晶体碎屑凝聚成流明晶。",
    "item.starlight-lumen-fiber.name": "流明纤维",
    "item.starlight-lumen-fiber.description": "由钨与流明晶拉制的细丝，用于制造精密轧辊，也是织光的弹药。",
    "item.starlight-lumen-gel.name": "流明凝胶",
    "item.starlight-lumen-gel.description": "富含辉液的半透明凝胶，用作流明晶的生长基床，也可供凝滞发射。",
    "block.starlight-lumen-spinner.name": "流明拉丝机",
    "block.starlight-lumen-spinner.description": "用对转滚轮将钨与流明晶拉成流明纤维。",
    "block.starlight-gel-mixer.name": "流明凝胶合成器",
    "block.starlight-gel-mixer.description": "将固态水、硅和辉液混合成流明凝胶。",
    "block.starlight-dust-compressor.name": "微尘压缩机",
    "block.starlight-dust-compressor.description": "将凋星微尘压制成石墨。",
    "block.starlight-lumen-grower.name": "流明晶增殖器",
    "block.starlight-lumen-grower.description": "用水和凋星微尘在凝胶基床上培育流明晶。",
    "block.starlight-alloy-mill.name": "辉合金轧制厂",
    "block.starlight-alloy-mill.description": "用辉液熔合钨和流明晶，连续轧制辉合金。",
    "item.starlight-dormant-spore.name": "休眠孢子",
    "item.starlight-dormant-spore.description": "用来培育菌质和种植人工菌毯。",
    "item.starlight-fungal-mass.name": "菌质",
    "item.starlight-fungal-mass.description": "来自培养舱或菌毯收割器的菌质，可供编织、提取、分解或发电。",
    "item.starlight-living-hypha.name": "活性菌丝",
    "item.starlight-living-hypha.description": "将菌质与流明纤维编织成的自愈材料。",
    "liquid.starlight-eclipse-sap.name": "真菌细胞液",
    "liquid.starlight-eclipse-sap.description": "供蚀雾炮台凝聚侵蚀性雾团。",
    "liquid.starlight-purge-fluid.name": "净蚀液",
    "liquid.starlight-purge-fluid.description": "为净雾炮台提供净化介质。",
    "block.starlight-spore-inducer.name": "孢子诱导器",
    "block.starlight-spore-inducer.description": "利用新星熔渣的热量，在水中诱导凋星微尘形成休眠孢子。",
    "block.starlight-tissue-vat.name": "菌质培养舱",
    "block.starlight-tissue-vat.description": "让休眠孢子在流明凝胶中生长，切下成熟的菌质。",
    "block.starlight-hypha-loom.name": "菌丝编织机",
    "block.starlight-hypha-loom.description": "将菌质与流明纤维交错编成活性菌丝。",
    "block.starlight-sap-extractor.name": "真菌细胞液提取器",
    "block.starlight-sap-extractor.description": "从菌质中压榨真菌细胞液，供应蚀雾炮台。",
    "block.starlight-tissue-recycler.name": "菌质分解器",
    "block.starlight-tissue-recycler.description": "每批分解 6 菌质，回收 3 硅、3 石墨和 1 钨。",
    "block.starlight-purge-mixer.name": "抑制剂合成厂",
    "block.starlight-purge-mixer.description": "用休眠孢子、流明凝胶和辉液合成净蚀液。",
    "block.starlight-culture-bed.name": "人工菌床",
    "block.starlight-culture-bed.description": "每 2 秒在中心 7×7 格内种植一格可自行扩散的人工菌毯。避开矿脉、液面及建筑。没有空位时停机。",
    "bar.starlight-harvest-disabled": "已停用",
    "bar.starlight-harvest-full": "输出已满，需留 3 个空位",
    "bar.starlight-harvest-search": "范围内没有可收割的菌毯",
    "bar.starlight-harvest-power": "等待供电",
    "bar.starlight-harvest-active": "正在收割",
    "bar.starlight-harvest-return": "飞锯回收中",
    "block.starlight-mat-harvester.name": "菌毯收割器",
    "block.starlight-mat-harvester.description": "最多同时放出三枚回旋飞锯，收割 20 格内的敌方普通菌毯或己方人工菌毯。每格回收 2 菌质和 1 休眠孢子。沙盒模式下也能收割己方普通菌毯。不会拆除工厂和防御节点。",
    "block.starlight-myco-reactor.name": "菌能反应堆",
    "block.starlight-myco-reactor.description": "消耗菌质和水，需外部供电启动。每秒耗电 240，发电 2400，净输出 2160 电力。",
    "block.starlight-hypha-wall.name": "菌丝再生墙",
    "block.starlight-hypha-wall.description": "脱战 5 秒后每秒恢复 20 点耐久。相邻的完好同类墙各提供 5 点额外恢复。",
    "block.starlight-purge-mist.name": "净雾",
    "block.starlight-purge-mist.description": "射程 60 格。每发消耗 60 净蚀液，形成半径 7 格的雾团。每团雾对每个敌方污染单位只判定一次。T1 至 T5 净化概率依次为 40%、30%、10%、5%、1%。成功后恢复正常型号并加入己方。只有雾团触及的敌方菌毯格会永久失活，无法扩张或形成工厂。",
    "block.starlight-lightweaver.name": "织光",
    "block.starlight-lightweaver.description": "每发消耗 2 流明纤维，连接最多 5 个目标，编织持续 1.4 秒的切割光网。沿线敌人每轮只受一次伤害。",
    "block.starlight-gel-mortar.name": "凝滞",
    "block.starlight-gel-mortar.description": "每发抛射 3 流明凝胶。落地时对地面目标造成范围伤害，留下半径 5 格、持续 4 秒的凝胶池，使池内敌方地面单位减速 60%。",
    "status.starlight-gel-bound.name": "凝胶束缚",
    "status.starlight-gel-bound.description": "流明凝胶附着在移动部件上，移动速度降低 60%。",
    "block.starlight-miasma.name": "蚀雾",
    "block.starlight-miasma.description": "射程 110 格。每发消耗 60 真菌细胞液，在炮口凝聚出半径 5 格的雾团，向敌人飘移。接触雾气的敌方单位与建筑每秒受到 300 点侵蚀伤害，持续 30 秒。再次命中刷新持续时间。",
    "status.starlight-erosion.name": "侵蚀",
    "status.starlight-erosion.description": "每秒受到 300 点伤害，持续 30 秒。重复施加刷新时间，伤害不叠加。",
    "block.starlight-cultivated-mat.name": "人工菌毯",
    "block.starlight-cultivated-mat.description": "每秒尝试向空地扩散一次，频率为普通菌毯的两倍。可收割，不会同化建筑，也不会生成工厂或防御节点。",
    "block.starlight-star-smelter.name": "辉合成器",
    "block.starlight-star-smelter.description": "每 2 秒消耗 2 个钨、4 个流明晶、12 单位辉液和 400 电力，产出 4 个辉合金。",
    "block.starlight-star-refinery.name": "流明精炼厂",
    "block.starlight-large-lumen-refinery.name": "大型流明精炼厂",
    "block.starlight-large-lumen-refinery.description": "每秒消耗 4 个流明晶和 20 单位水，提炼出 20 单位辉液。",
    "block.starlight-star-refinery.description": "将流明晶溶于水，提取辉液。",
    "block.starlight-stellar-forge.name": "恒星锻炉",
    "block.starlight-stellar-forge.description": "以辉合金、炫星矿、裂变产物触发聚变产生恒星核心 \n 一定要放好啊…",
    "block.starlight-stardust-generator.name": "流明晶发电机",
    "block.starlight-hydro-generator.name": "水力发电厂",
    "block.starlight-hydro-generator.description": "每秒消耗 6 单位水，输出 50 电力。无需燃料或启动电力。",
    "block.starlight-slag-synthesizer.name": "新星熔渣合成厂",
    "block.starlight-flare-synthesizer.name": "炫星矿合成厂",
    "block.starlight-slag-synthesizer.description": "每 2 秒将 3 个黄铁矿、4 个凋星微尘和 2 个流明晶熔炼成 4 个新星熔渣。",
    "block.starlight-flare-synthesizer.description": "每 2 秒将 3 个钨、4 个石墨、4 个硅和 3 个新星熔渣压制成 3 个炫星矿。",

    "block.starlight-stardust-generator.description": "每秒消耗 2 个流明晶，稳定输出电力。",
    "block.starlight-corona-generator.name": "日冕聚变发电机",
    "block.starlight-corona-generator.description": "每 4 秒消耗 2 个恒星核心，每秒消耗 6 单位辉液，输出 20,000 电力/秒。每周期产出 6 个恒星遗骸，超出容量的部分直接丢弃。聚变中断液会在 5 秒内使功率升至 600,000 电力/秒。及时补液后红巨星逐渐收缩，功率同步回落至 20,000 电力/秒。未及时补液则红巨星坍缩，发电机自毁，对 20 格内敌我单位和建筑造成一次 6,000 伤害。受到致命伤后立即停止发电并进入不可逆失控，停机时也会触发，补液和维修均无效。",
    "block.starlight-star-power-node.name": "流明电力节点",
    "block.starlight-star-power-node.description": "连接距离为 35 格，最多建立 30 条电力连接。",
    "block.starlight-star-battery.name": "流明储能装置",
    "block.starlight-star-battery.description": "储存大量电力，容量远超普通电池。",
    "block.starlight-star-mender.name": "再生节点",
    "block.starlight-star-mender.description": "每 4 秒为半径 12.5 格内的受损建筑恢复 14% 最大生命。每秒消耗 6 单位辉液或冷冻液可将半径扩大至 16 格，修复周期不变。",
    "block.starlight-traction-belt.name": "牵引带",
    "block.starlight-traction-belt.description": "以普通传送带 1.5 倍的速度运送物品，每秒输送 8 件。",
    "block.starlight-gravity-belt.name": "引力带",
    "block.starlight-gravity-belt.description": "以钛传送带 2 倍的速度运送物品，每秒输送 20 件。",
    "block.starlight-meteor.name": "流星",
    "block.starlight-meteor.description": "消耗电力，向 50 格内的空地目标每秒发射两束脉冲激光。每束激光穿透目标数量不限，每个目标受到 300 点伤害。",
    "block.starlight-gemini.name": "双子座",
    "block.starlight-gemini.description": "长炮使用辉合金或炫星合金，短炮使用流明晶追踪弹或新星熔渣直射弹。混装时优先使用炫星合金和新星熔渣。",
    "block.starlight-star-turret.name": "柯伊伯",
    "block.starlight-star-turret.description": "柯伊伯带中的碎片，在以前他们是地球上的常客，但是他们现在的目标变了",
    "block.starlight-eternal-turret.name": "曜日",
    "block.starlight-eternal-turret.description": "核聚变的产物，现在我们不缺太阳咯~ 每发消耗 10 个恒星核心和 1000 辉液。备齐后充能 60 秒，可被加速。",
    "block.starlight-aegis-projector.name": "大气层",
    "block.starlight-aegis-projector.description": "在周围建筑上方投射六边形能量护盾。供应冷冻液时，护盾容量提高 40%（2400 → 3360），半径增加 6 格。护盾恢复和破盾后的重启速度均为用水时的 1.3 倍。\n周期性释放星辉脉冲，伤害并标记护盾范围内的敌人。",
}

EN["block.starlight-blight-mat.name"] = "Blight Mat"
ZH["block.starlight-blight-mat.name"] = "星蚀菌毯"
EN["block.starlight-blight-mat.description"] = "Spreads on any terrain, even when manually placed. Does not spawn naturally on Serpulo. Captures nearby structures. Damages adjacent hostile cores for 80 per second. Forms factories on 3×3 patches."
ZH["block.starlight-blight-mat.description"] = "手动放置也会扩张，可蔓延至各类地面和水面或吞并建筑。赛普罗不会自然生成。接触敌方核心时每秒造成 80 点伤害。覆盖 3×3 地面后可形成污染工厂。"
for wall_id, zh, en in [
    ("pyrite-wall", "黄铁墙", "Pyrite Wall"),
    ("mortarian-tungsten-wall", "钨墙", "Tungsten Wall"),
    ("nova-slag-wall", "新星熔渣墙", "Nova Slag Wall"),
    ("staralloy-wall", "辉合金墙", "Lumina Alloy Wall"),
    ("stellar-flare-ore-wall", "炫星矿墙", "Stellar Flare Ore Wall"),
    ("flare-alloy-wall", "炫星合金墙", "Stellar Flare Alloy Wall"),
    ("stellar-remnant-wall", "恒星残骸墙", "Stellar Remnant Wall"),
]:
    key = "block.starlight-" + wall_id
    ZH[key + ".name"] = zh
    EN[key + ".name"] = en
    ZH[key + ".description"] = "与相邻的同阵营" + zh + "自动拼接。每格可独立修复。"
    EN[key + ".description"] = "Joins adjacent allied walls of the same material. Each tile can be repaired individually."

for key, zh, en in [
    ("ember-vent", "赤烬喷口", "Ember Vent"),
    ("twin-vent", "双孔寒泉", "Twin Frost Vent"),
    ("rift-vent", "绯裂喷口", "Crimson Rift Vent"),
    ("plum-orb", "紫绒孢子树", "Velvet Spore Tree"),
    ("halo-orb", "金环孢子树", "Halo Spore Tree"),
    ("bud-orb", "子囊孢子树", "Budding Spore Tree"),
    ("star-colony", "星芒孢子簇", "Star Spore Colony"),
    ("blister-clump", "泡囊菌簇", "Blister Colony"),
    ("cup-cluster", "蜜盏菌", "Honeycup Cluster"),
    ("quill-fan", "青针菌扇", "Azure Quill Fan"),
    ("shale", "碎层岩", "Shale Fragments"),
    ("sandstone", "砂砾岩", "Sandstone Rubble"),
    ("cyst-stone", "囊生岩块", "Cyst Boulder"),
    ("vein-stone", "蓝脉岩块", "Blue Vein Boulder"),
    ("crystal-spur", "紫晶岩簇", "Amethyst Spur"),
    ("horned-skull", "孢蚀短胸骨", "Sporebound Barrel Chest"),
    ("rib-cage", "孢蚀胸腔骨", "Sporebound Rib Cage"),
    ("marrow-shards", "孢蚀碎骨", "Sporebound Fragments"),
    ("long-bone", "孢蚀长骨", "Sporebound Long Bone"),
    ("vertebra", "孢蚀椎骨", "Sporebound Vertebra"),
    ("talons", "孢蚀爪骨", "Sporebound Talons"),
    ("shoulder-blade", "孢蚀肩胛骨", "Sporebound Scapula"),
    ("rib-fan", "孢蚀扇形残肋", "Sporebound Rib Fan"),
    ("curved-ribs", "孢蚀弯胸骨", "Sporebound Curved Ribs"),
]:
    EN[f"block.starlight-astral-prop-{key}.name"] = en
    ZH[f"block.starlight-astral-prop-{key}.name"] = zh

EN["block.starlight-compact-mender.name"] = "Small Regeneration Node"
ZH["block.starlight-compact-mender.name"] = "小型再生节点"
EN["block.starlight-compact-mender.description"] = "Repairs 6% of allied building health every 3 seconds within a 5-tile radius. Requires only power."
ZH["block.starlight-compact-mender.description"] = "每 3 秒为半径 5 格内的友方建筑恢复 6% 最大生命值。仅需供电。"
EN["block.starlight-compact-shield.name"] = "Troposphere"
ZH["block.starlight-compact-shield.name"] = "对流层"
EN["block.starlight-compact-shield.description"] = "Projects a 600-point hexagonal shield with a radius of 6 tiles. Requires only power."
ZH["block.starlight-compact-shield.description"] = "投射半径 6 格的六边形护盾，耐久 600。仅需供电。"
EN["block.starlight-field-wall.name"] = "Micro Force Wall"
ZH["block.starlight-field-wall.name"] = "微型力场墙"
EN["block.starlight-field-wall.description"] = "Conducts power between adjacent walls of this type. Each powered wall projects a separate 1.4 × 1.4 tile field that stops piercing shots and lasers. Restores 30 of 500 shield points per second. Restarts at full strength after 15 powered seconds."
ZH["block.starlight-field-wall.description"] = "同类墙体沿相邻边传电。通电后每格独立展开 1.4 × 1.4 格力场，可阻挡穿透弹和激光。护盾耐久 500，每秒恢复 30。破盾后需供电 15 秒才能满盾重启。"
EN["block.starlight-interception-net.name"] = "Interception Net"
ZH["block.starlight-interception-net.name"] = "拦截网"
EN["block.starlight-interception-net.description"] = "Builds instantly. Cannot be captured by Blight Mat. Takes 1 damage per hit from polluted units and defense nodes, and 1 per second in contact with enemy Blight Mat."
ZH["block.starlight-interception-net.description"] = "瞬间建成。菌毯无法吞并拦截网。污染单位和防御节点每次命中仅造成 1 点伤害。接触敌方菌毯时每秒损失 1 点生命，多格接触不叠加。"
EN["block.starlight-blight-node.name"] = "Blight Defense Node"
EN["block.starlight-blight-node.description"] = "Fires two intertwined projectiles at air and ground targets within 15 tiles. Each deals 30 damage. New nodes check a square extending 5, 4, 3, 2 or 1 tile in each direction for other nodes, from Casual to Eradication. Legendary has no spacing limit."
ZH["block.starlight-blight-node.description"] = "向 15 格内的空地目标发射黄蓝双螺旋弹。每颗子弹造成 30 点伤害。休闲、简单、普通、困难、毁灭难度下，生成时分别向四周检查 5、4、3、2、1 格，正方形内不能有其他节点。传奇不限间距。"
ZH["block.starlight-blight-node.name"] = "菌毯防御节点"
ZH["block.starlight-star-extractor.name"]="潮汐"
EN["block.starlight-star-extractor.name"]="Tide"
ZH["block.starlight-star-extractor.description"]="从地下抽水，每秒消耗 200 电力。标准地形每秒产水 48 单位，效率随地形含水量变化。"
EN["block.starlight-star-extractor.description"]="Extracts groundwater using 200 power per second. Produces 48 water per second at standard terrain efficiency."
for tier in range(1,6):
    key=f"block.starlight-blight-factory-t{tier}.name"
    EN[key]=f"T{tier} Blight Factory"
    ZH[key]=f"T{tier} 污染工厂"

for part, cn, en, desc, info in [
    ("pump", "瘟疫泵", "Plague Pump", "从液体地块抽取液体，无需电力。", "Extracts liquid from the floor without power."),
    ("turbopump", "凝流泵", "Hydroflux Pump", "消耗电力抽取液体，覆盖的液体地块越多，抽取量越大。", "Uses power to extract liquid from each covered liquid tile."),
    ("conduit", "瘟疫导管", "Plague Conduit", "沿箭头方向输送液体。", "Moves liquid in the direction of the arrows."),
    ("armored-conduit", "瘟疫装甲导管", "Armored Plague Conduit", "耐久更高，末端不会泄漏。限制侧面输入。", "A reinforced conduit with sealed ends. Restricts side input."),
    ("liquid-junction", "瘟疫液体交叉器", "Plague Liquid Junction", "让两路液体交叉直行，互不混合。", "Carries two crossing liquid streams straight through without mixing."),
    ("liquid-router", "瘟疫液体路由器", "Plague Liquid Router", "把输入的液体分配给相邻建筑。", "Distributes liquid to adjacent buildings."),
    ("liquid-bridge", "瘟疫导管桥", "Plague Bridge Conduit", "每段直线跨越最多 6 格，液体即时通过连续桥段，无需电力。实际流量取决于供液和接收能力。", "Moves liquid instantly across linked spans of up to 6 tiles each without power. Throughput depends on supply and receiving capacity."),
    ("liquid-container", "瘟疫储液罐", "Plague Liquid Container", "储存 800 单位液体，向相邻建筑供液。", "Stores 800 units of liquid and supplies adjacent buildings."),
    ("liquid-tank", "瘟疫大型储液罐", "Plague Liquid Tank", "储存 2400 单位液体，向相邻建筑供液。", "Stores 2,400 units of liquid and supplies adjacent buildings."),
]:
    key = "block.starlight-star-" + part
    ZH[key+".name"], EN[key+".name"] = cn, en
    ZH[key+".description"], EN[key+".description"] = desc, info

for family, cn, en, rate in [('traction','牵引','Traction',8),('gravity','引力','Gravity',20)]:
    key=f'block.starlight-{family}-armored-belt'
    ZH[key+'.name']=cn+'装甲传送带'
    EN[key+'.name']='Armored '+en+' Belt'
    ZH[key+'.description']=f'每秒输送 {rate} 件物品。侧面仅接受传送带输入，其他建筑可从后方输入。'
    EN[key+'.description']=f'Transports {rate} items per second. Accepts side input only from conveyors. Other buildings can feed it from behind.'

ZH["block.starlight-gravity-unloader.name"] = "引力装卸器"
ZH["block.starlight-gravity-unloader.description"] = "从相邻建筑卸载物品，每秒最多输送 180 件。可指定物品种类。"
EN["block.starlight-gravity-unloader.name"] = "Gravity Unloader"
EN["block.starlight-gravity-unloader.description"] = "Unloads up to 180 items per second from adjacent buildings. Can be configured to filter a specific item."

for prefix, cn, en, reach, rate in [('traction','牵引','Traction',5,8), ('gravity','引力','Gravity',8,30)]:
    for kind, title, name, desc, info in [
        ('junction','交叉器','Junction','让两条物品线路交叉通过，各自直行，互不混料。','Carries two crossing item streams straight through without mixing them.'),
        ('bridge','传送带桥','Conveyor Bridge',f'跨越地形和建筑，连接同一直线上相距最多 {reach} 格的同型桥。每秒输送 {rate} 件物品，无需电力。',f'Crosses terrain and buildings to a matching bridge up to {reach} tiles away in a straight line. Transfers {rate} items per second without power.'),
        ('router','路由器','Router','将物品轮流分配给其他相邻建筑。','Distributes items among adjacent outputs in turn.'),
        ('sorter','分类器','Sorter','选中的物品直行，其他物品从两侧输出。','Sends the selected item straight ahead and other items to the sides.'),
        ('inverted-sorter','反向分类器','Inverted Sorter','选中的物品从两侧输出，其他物品直行。','Sends the selected item to the sides and other items straight ahead.'),
        ('overflow','溢流门','Overflow Gate','优先向前输出，前方堵塞时才向两侧分流。','Sends items forward first, using the sides only when the front is blocked.'),
        ('underflow','反向溢流门','Underflow Gate','优先向两侧输出，两侧都堵塞时才向前输送。','Sends items to the sides first, using the front only when both sides are blocked.'),
    ]:
        if prefix=='gravity' and kind!='bridge':
            desc += '每路每秒最多输送 30 件物品。' if kind=='junction' else '每秒最多输送 30 件物品。'
            info += ' Up to 30 items per second per lane.' if kind=='junction' else ' Up to 30 items per second.'
        key = f'block.starlight-{prefix}-{kind}'
        ZH[key+'.name'], ZH[key+'.description'] = cn+title, desc
        EN[key+'.name'], EN[key+'.description'] = en+' '+name, info

for tier in range(1,6):
    key="block.starlight-astral-foundry"+(f"-t{tier}" if tier<5 else "")
    EN[key+".name"] = f"T{tier} · Astral Assembly Bay"
    ZH[key+".name"] = f"T{tier} · 星蚀装配厂"
    EN[key+".description"] = f"Assembles researched T{tier} units. Uses local items first. The nearest friendly core can cover missing items only when its center is less than 80 tiles from the bay center. Otherwise supply all items locally. Leave the output side clear."
    ZH[key+".description"] = f"仅装配已研究的 T{tier} 单位。优先使用厂内物品。与最近己方核心的中心距离小于 80 格时，可从核心补足缺额。达到 80 格或更远时，需自行输入全部物品。请在出口一侧留出空间。"

    if tier >= 4:
        amount = (tier - 3) * 1000
        EN[key+".description"] += f" Pipe in {amount:,} Lumina per unit, consumed on completion."
        ZH[key+".description"] += f" 辉液需单独接入，每台需备足 {amount} 辉液，装配完成时扣除。"

ZH["ability.starlight-riftspine-repair"] = "脱战修复（脱战 5 秒后，每 3 秒恢复 5% 最大生命值）"
EN["ability.starlight-riftspine-repair"] = "Out-of-combat repair (after 5 seconds, restores 5% of maximum health every 3 seconds)"

ZH["ability.starlight-assault-lightning"] = "掠地闪电（前进速度达到基础航速的 75% 时放电）"
EN["ability.starlight-assault-lightning"] = "Strafing lightning (75% forward speed)"

units = [
    (1, "火种","Kindle","轻型坦克，在双管之间蓄能，发射星蚀弹。","A light tank that charges a blight round between its twin barrels."),
    (1, "流萤","Firefly","高速拦截机，发射追踪弹追击散兵。","A swift interceptor that hunts stragglers with homing rounds."),
    (2, "裂爪","Ripper","主炮蓄能后从双管中央打出三连射，压制轻甲目标。","Charges a three-round burst between its twin barrels to suppress light armor."),
    (2, "弦月","Crescent","以扇形弹幕扫射密集的敌群。","Sweeps clustered enemies with a fan of projectiles."),
    (3, "贯星","Lance","远程穿甲机甲，一发可贯穿三个目标。","A ranged mech whose shells pierce up to three targets."),
    (3, "余晖","Afterglow","投射爆破弹，周期性修复附近友军。","Fires explosive rounds and periodically repairs nearby allies."),
    (3, "雷棘","Briar","双轨蓄能后释放分叉电弧，副炮协同射击。","Charges its twin rails to unleash branching lightning backed by secondary guns."),
    (3, "蝠翼","Vesper","三连发主炮与速射副炮协同攻击。高速前飞时，每 0.2 秒向机下 6 格内的敌方地面单位或建筑释放一道 36 伤害的闪电。","Burst cannons and rapid secondary guns. At speed, strikes a ground enemy or building within 6 tiles for 36 damage every 0.2 seconds."),
    (4, "陨垒","Bastion","以护盾掩护前线，左右主炮交替开火，每次喷射 4 枚霰弹。","Shields the front line and alternates between two cannons, firing four pellets per shot."),
    (4, "追光","Pursuit","连续发射追踪弹。高速前飞时，每秒向机下 8 格内的敌方地面单位或建筑释放 6 道闪电，每道造成 80 伤害。","Rapid homing fire. At speed, strikes ground enemies or buildings within 8 tiles six times per second for 80 damage per bolt."),
    (4, "烬卫","Cinderguard","展开护盾，以蓄能五路散射和追踪副炮封锁近处。","Projects a shield and covers its approach with charged five-way volleys and homing fire."),
    (4, "极夜","Polar Night","前掠翼支援舰。固定式主炮沿机头发射黄蓝瞬时激光，命中首个目标后最多再穿透 2 格，两翼交替发射双螺旋追踪弹，周期性修复友军。","A forward-swept gunship with a fixed forward laser that penetrates up to 2 tiles beyond its first target, alternating double-helix volleys and a repair field."),
    (5, "蚀脊","Riftspine","主炮最多贯穿五个目标，双肩副炮交替蓄能并发射穿透激光。脱战 5 秒后，每 3 秒恢复 5% 最大生命值。","Main shells pierce up to five targets. Its shoulder guns alternate charged laser shots. After 5 seconds out of combat, restores 5% of maximum health every 3 seconds."),
    (5, "暮日","Dusk","前掠翼旗舰。固定式重激光蓄能后向前发射，两翼配备固定激光和翼下可旋转的单发追踪炮，配有修复场和护盾。","A forward-swept flagship with a fixed charged laser, twin fixed wing lasers, two rotating underwing homing cannons, a repair field and a shield."),
    (5, "终焉","Terminus","重装攻城坦克，护盾下的双管主炮蓄能后发射大范围爆破弹。","A shielded siege tank that charges wide-area explosive shells between twin barrels."),
]
for tier, cn, en, zh, desc in [
    (1, "浮尘", "Drift", "专职采矿，持续开采时每秒采集 4 件。可采矿物与中心核心机相同。",
     "Mines the same ores as the Central Core craft at 4 items per second while mining."),
    (2, "凝核", "Nucleus", "可采矿、协助玩家建造或维修。双束维修光线射程 20 格，合计每秒修复 60 点。修复场每秒触发 0.12 次，为 7 格内友军恢复各自最大生命的 3%。",
     "Mines, assists builders or repairs. Twin beams restore up to 60 HP/s within 20 tiles. The repair field restores 3% of each ally’s maximum health within 7 tiles every 8.33 seconds."),
    (3, "繁星", "Starbloom", "可采矿、协助玩家建造或维修。三束维修光线射程 30 格，合计每秒修复 90 点。修复场每秒触发 0.18 次，为 10.5 格内友军恢复各自最大生命的 4.5%。护盾容量 300。",
     "Mines, assists builders or repairs. Three beams restore up to 90 HP/s within 30 tiles. The repair field restores 4.5% of each ally’s maximum health within 10.5 tiles every 5.56 seconds. Shield capacity 300."),
]:
    key = f"unit.starlight-astral-mender-{tier}"
    ZH[key+".name"] = f"T{tier} · {cn}"
    EN[key+".name"] = f"T{tier} · {en}"
    ZH[key+".description"] = "[stat]空中辅助线[] " + zh
    EN[key+".description"] = "[stat]Aerial Support[] " + desc

for model, (tier, cn, en, zh_desc, en_desc) in enumerate(units, 1):
    key = f"unit.starlight-astral-{model}"
    ZH[key+"-blighted.name"] = f"侵蚀 · {cn}"
    EN[key+"-blighted.name"] = f"Blighted {en}"
    ZH[key+".name"] = f"T{tier} · {cn}"
    EN[key+".name"] = f"T{tier} · {en}"
    if model in (8, 10):
        zh_class, en_class = "高速突击线", "High-Speed Assault"
        zh_desc = "待命时守在原地，指定敌人后全速反复掠袭，目标消失后返航。" + zh_desc
        en_desc = "Holds position until ordered to attack. Makes full-speed passes and returns when the target is gone. " + en_desc
    elif model % 2 == 0:
        zh_class, en_class = "空中攻击线", "Air Attack"
    else:
        zh_class, en_class = ("坦克","Tank") if model in (1,3,7,11,15) else ("地面机甲","Mech")
    ZH[key+".description"] = f"[stat]{zh_class}[] " + zh_desc + " 命中施加星蚀。"
    EN[key+".description"] = f"[stat]{en_class}[] " + en_desc + " Applies Star Mark on hit."

# Sandbox-only models have no infected variants or foundry plans.
for model,cn,en,zh_desc,en_desc in [
    (16,"擎岳","Atlas","重装机甲。两门贯穿电弧炮交替开火，双肩副炮三连射。","Heavy mech with alternating piercing arc cannons and twin three-round shoulder guns."),
    (17,"曜翼","Sunwing","空中旗舰。中央重光束配合双翼穿透脉冲炮，翼尖副炮发射追踪弹。","Flagship carrying a charged beam, two piercing pulse cannons and homing wingtip guns."),
    (18,"寂灭","Oblivion","攻城坦克。双联重炮交替发射爆破弹，配备两组四联导弹发射井和两门回转副炮。","Siege tank with alternating explosive cannons, two four-cell missile racks and twin secondary turrets."),
    (19,"裁星","Starcleaver","重型空中旗舰。双束激光集中灼烧同一个目标，不会穿透。四门穿透炮交替开火，背部双叉炮发射周期性脉冲的球状闪电，每飞行一格释放一道闪电。另有双近防炮和修复场。","Heavy flagship. Twin lasers focus on a single target without piercing it. Four piercing cannons fire in sequence. A forked cannon launches balls of lightning that pulse periodically and discharge an arc every tile. Equipped with twin point defenses and a repair field."),
]:
    key=f"unit.starlight-astral-{model}"
    tier=7 if model==19 else 6
    ZH[key+".name"]=f"T{tier} · {cn}"
    EN[key+".name"]=f"T{tier} · {en}"
    ZH[key+".description"]=zh_desc+" 命中施加星蚀。"
    EN[key+".description"]=en_desc+" Applies Star Mark on hit."

assert EN.keys() == ZH.keys()


# Localized descriptions for the three artillery tiers.
for key, (name, zh, en) in {
    "grit": [
        "砾星",
        "低成本补漏，射程短于火种。消耗1 黄铁矿供 4 轮。",
        "Fires four rounds per pyrite."
    ],
    "shrike": [
        "鸣镝",
        "追踪弹，优先高速空军。消耗1 石墨供 3 轮。",
        "Fires three guiding shots per graphite. Prioritizes fast aircraft."
    ],
    "crag": [
        "碎岩",
        "抛射，爆心伤害 105，半径 2.5 格，最短射程 6 格。消耗石墨 1/轮。",
        "Lobs shells at ground targets outside six tiles."
    ],
    "arclet": [
        "弧光",
        "首击限于射程内，随后最多跳跃 5 次。每次从上个命中点跳向 20 格内未击中的敌人，伤害减半。",
        "The first hit must be within turret range. Arcs up to 5 more times to new enemies within 20 tiles of the previous hit, halving damage each time."
    ],
    "rime": [
        "凝霜",
        "减速 20%，持续 1 秒，不叠加。消耗1 固态水供 2 轮。",
        "Fires two shots per solid water. Slows the target by 20% for one second."
    ],
    "splitter": [
        "裂矛",
        "最多穿透 2 个目标，第二个目标受 70% 伤害。消耗钨 1/轮。",
        "Pierces two ground targets, dealing 70% damage to the second."
    ],
    "skyveil": [
        "天幕",
        "三枚高速追踪弹，优先追光和蝠翼。消耗流明晶 1/轮。",
        "Launches three guided missiles at high-speed aircraft."
    ],
    "meltwave": [
        "熔潮",
        "窄锥热流，无限穿透，每个目标均承受完整伤害。消耗辉液 3/秒。",
        "Hits every ground target in a narrow cone without damage falloff."
    ],
    "daybreak": [
        "破晓",
        "对空对地单体瞬发，优先最远重甲，射程 18 至 95 格，首发需装填。消耗炫星合金 2/轮。",
        "Targets air and ground enemies from 18 to 95 tiles away. Prioritizes distant armored targets. Consumes 2 Stellar Flare Alloy per shot."
    ],
    "cascade": [
        "星瀑",
        "六个弹孔依次发射，间隔 4 刻，落点分布在目标周围 5 格内，每发爆炸半径 3 格，最短射程 12 格。消耗新星熔渣 6/轮、辉液 6/秒。",
        "Fires from six ports in succession, four ticks apart. Shells land within five tiles of the target."
    ],
    "arbalest": [
        "穹弩",
        "四根炮管同时发射高速导弹，可分别锁定不同空中目标，优先近敌。每轮消耗 1 个炫星矿。",
        "Fires four guided missiles from separate barrels at nearby aircraft. Consumes one Stellar Flare Ore per volley."
    ],
    "fluxstorm": [
        "磁暴",
        "首击限于射程内，随后最多跳跃 10 次。每次从上个命中点跳向 20 格内未击中的敌人，伤害减半。消耗辉液 8/秒。",
        "The first hit must be within turret range. Arcs up to 10 more times to new enemies within 20 tiles of the previous hit, halving damage each time."
    ],
    "sundrop": [
        "坠日",
        "预警 1.5 秒计入周期，半径 7 格由中心向外衰减，最短射程 25 格。消耗恒星遗骸 1/轮、辉液 12/秒。",
        "Marks a seven-tile blast zone for 1.5 seconds before impact. Consumes 1 Stellar Remnant per shot."
    ]
}.items():
    prefix = "block.starlight-" + key
    EN[prefix + ".name"] = key.title()
    ZH[prefix + ".name"] = name
    EN[prefix + ".description"] = en
    ZH[prefix + ".description"] = zh

for key, name, en in [("rime-slow", "凝霜", "Rime"), ("dust-slow", "缓慢", "Slowed")]:
    ZH["status.starlight-" + key + ".name"] = name
    EN["status.starlight-" + key + ".name"] = en

# Use the same progression as the build palette and database.
meta = (ROOT / "mod.hjson").read_text(encoding="utf-8")
order, _ = json.JSONDecoder().raw_decode(meta.split("contentOrder:", 1)[1].lstrip())
turrets = {p.stem for p in (ROOT / "content/blocks").glob("*.json")
           if json.loads(p.read_text(encoding="utf-8")).get("category") == "turret"}
ranked = [key for key in order if key in turrets]
if len(ranked) != len(turrets) or set(ranked) != turrets:
    raise ValueError("List every turret once in mod.hjson contentOrder")
for rank, key in enumerate(ranked, 1):
    desc = f"block.starlight-{key}.description"
    ZH[desc] = f"[accent]炮台强度等级 {rank:02}/{len(ranked)}[]\n" + ZH[desc]
    EN[desc] = f"[accent]Turret strength level {rank:02}/{len(ranked)}[]\n" + EN[desc]


for key,zh,en,desc,description in [
    ("pyrite","初级核心","Primary Core","莫塔里安的初始着陆核心。黄铁矿装甲保护物资仓和核心机。","Mortarian's landing core. Pyrite armor protects its stores and core unit."),
    ("tungsten","中级核心","Intermediate Core","以钨钢加固初级核心，扩大储量并部署贝塔。","Reinforces the primary core with tungsten, expands storage and deploys Beta."),
    ("nova","大型核心","Large Core","新星熔渣外甲与辉合金内环保护大型仓库，可部署伽马。","Nova slag plating and a star alloy ring protect the expanded vault. Deploys Gamma."),
    ("flare","中心核心","Central Core","炫星矿与炫星合金构成四座晶塔，提供最高的物资容量和单位上限加成。","Four stellar flare towers surround the central vault. Provides the largest storage and unit cap bonus in this series.")
]:
    prefix = "block.starlight-core-" + key
    ZH[prefix+".name"], EN[prefix+".name"] = zh,en
    ZH[prefix+".description"], EN[prefix+".description"] = desc,description


ZH["starlight.filter.items"] = "物品筛选"
ZH["starlight.filter.liquids"] = "液体筛选"
ZH["starlight.filter.clear"] = "取消筛选"
EN["starlight.filter.items"] = "Item filter"
EN["starlight.filter.liquids"] = "Liquid filter"
EN["starlight.filter.clear"] = "Clear filter"

for bridge in ("traction-bridge","gravity-bridge","star-liquid-bridge"):
    key="block.starlight-"+bridge+".description"
    resource="液体" if bridge=="star-liquid-bridge" else "物品"
    ZH[key]+=f"选中桥后点击漏斗按钮，选择允许通过的{resource}，再次点击已选图标取消筛选。默认不限种类。"
    EN[key]+=" Tap the filter button and select a resource to allow only that type through this node. Tap it again to clear the filter."
    ZH[key]+="中继节点可向四面分流，入口节点可向进料面以外的方向输出。"
    EN[key]+=" Intermediate nodes can distribute to all four sides. The inlet excludes its local feed side."

for material,cn,en,tier,grade in [
    ("pyrite","金翎","Goldwing","初级","Primary"),
    ("tungsten","霜翎","Frostwing","中级","Intermediate"),
    ("nova","烬翎","Emberwing","大型","Large"),
    ("flare","星翎","Starwing","中心","Central"),
]:
    key="unit.starlight-pilot-"+material
    ZH[key+".name"]=cn
    EN[key+".name"]=en
    ZH[key+".description"]=f"{tier}核心配备的核心机，可采矿、建造、修复建筑并抵御敌人。"
    EN[key+".description"]=f"Serves the {grade} Core. Mines resources, builds and repairs structures, and defends the base."

ZH["unit.starlight-pilot-flare.description"]="中心核心的护盾核心机。两翼每隔半秒交替发射破甲激光，每次从同侧翼下连射三枚追踪导弹。"
EN["unit.starlight-pilot-flare.description"]="Shielded Central Core craft. Alternates armor-breaking lasers every half second, launching three homing missiles from the firing wing."

def escape(value: str) -> str:
    out = []
    for ch in value:
        if ch == "\n":
            out.append("\\n")
        elif ch == "\\":
            out.append("\\\\")
        elif ord(ch) < 128:
            out.append(ch)
        else:
            out.append("\\u%04x" % ord(ch))
    return "".join(out)


def write(path: Path, data: dict):
    lines = ["# Starlight Plague / 星辉瘟疫"]
    for key in sorted(data):
        lines.append(f"{key}={escape(data[key])}")
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


write(BUNDLES / "bundle.properties", EN)
write(BUNDLES / "bundle_zh_CN.properties", ZH)
print("bundles written")
