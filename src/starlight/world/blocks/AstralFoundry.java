package starlight.world.blocks;

import arc.Core;
import arc.scene.ui.layout.Table;
import mindustry.ui.ReqImage;
import mindustry.world.consumers.ConsumeItemDynamic;
import mindustry.core.UI;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.Color;
import arc.math.Interp;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Eachable;
import mindustry.entities.units.BuildPlan;
import mindustry.content.Items;
import mindustry.gen.Building;
import mindustry.world.consumers.ConsumeLiquid;
import mindustry.world.modules.ItemModule;
import mindustry.world.meta.Stat;
import mindustry.world.meta.Stats;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.world.blocks.units.UnitFactory;
import starlight.AstralUnits;
import starlight.RepairCraft;
import static mindustry.Vars.content;

public class AstralFoundry extends UnitFactory{
    private TextureRegion arm, forearm, torch, cap, rest;
    private static final Color arcBlue = Color.valueOf("73deff"), hot = Color.valueOf("ff913c");
    public int tier;
    public float luminaPerUnit;

    public static String blockName(int tier){
        return "starlight-astral-foundry" + (tier == 5 ? "" : "-t" + tier);
    }

    private boolean campaignRestricted(){
        var sector = mindustry.Vars.state.rules.sector;
        return tier == 5 && sector != null && sector.planet == mindustry.content.Planets.serpulo;
    }

    @Override public boolean isVisible(){
        return !campaignRestricted() && super.isVisible();
    }

    public AstralFoundry(String name){
        super(name);
        // Preserve UnitFactory's selected-plan lookup and rule-based unit cost multiplier.
        ConsumeItemDynamic local = findConsumer(c -> c instanceof ConsumeItemDynamic);
        removeConsumer(local);
        consume(new CoreMaterials(local));
        buildType = AstralBuild::new;
        noUpdateDisabled = false; // Allow the arms to fold when disabled.
    }

    private static class CoreMaterials extends ConsumeItemDynamic{
        CoreMaterials(ConsumeItemDynamic local){
            super(local.items);
        }

        private static final float supplyRadius = 80f * mindustry.Vars.tilesize;

        // Use building centers, including the half-tile offset of even-sized cores.
        private ItemModule nearbyStock(Building bay){
            var core = bay.closestCore();
            return core != null && bay.dst2(core) < supplyRadius * supplyRadius ? core.items : null;
        }

        private int available(Building bay, Item item, ItemModule stock){
            return bay.items.get(item) + (stock == null ? 0 : stock.get(item));
        }

        @Override public float efficiency(Building bay){
            var stock = nearbyStock(bay);
            float scale = multiplier.get(bay);
            for(var cost : items.get(bay)){
                if(available(bay, cost.item, stock) < Math.round(cost.amount * scale)) return 0f;
            }
            return 1f;
        }

        @Override public void trigger(Building bay){
            // The host owns the shared stockpile. No material is reserved while assembling.
            if(mindustry.Vars.net.client()) return;
            var stock = nearbyStock(bay);
            float scale = multiplier.get(bay);
            for(var cost : items.get(bay)){
                int needed = Math.round(cost.amount * scale);
                int local = Math.min(needed, bay.items.get(cost.item));
                if(local > 0) bay.items.remove(cost.item, local);
                if(stock != null && needed > local) stock.remove(cost.item, needed - local);
            }
        }

        @Override public void build(Building bay, Table table){
            table.table(row -> {
                ItemStack[][] shown = {null};
                row.update(() -> {
                    var recipe = items.get(bay);
                    if(recipe == shown[0]) return;
                    shown[0] = recipe;
                    row.clearChildren();
                    int n = 0;
                    for(var cost : recipe){
                        int needed = Math.round(cost.amount * multiplier.get(bay));
                        // Vanilla 160.8 lacks the MindustryX stock-supplier overload.
                        row.table(slot -> {
                            slot.add(new ReqImage(cost.item.uiIcon,
                                () -> available(bay, cost.item, nearbyStock(bay)) >= needed)).size(32);
                            slot.row();
                            slot.label(() -> UI.formatAmount(available(bay, cost.item, nearbyStock(bay))) + "/" + needed)
                                .fontScale(.75f);
                        }).padRight(8);
                        if(++n % 4 == 0) row.row();
                    }
                });
            });
        }
    }

    @Override public void load(){
        super.load();
        arm = Core.atlas.find(name + "-arm");
        forearm = Core.atlas.find(name + "-forearm");
        torch = Core.atlas.find(name + "-torch");
        cap = Core.atlas.find(name + "-cap");
        rest = Core.atlas.find(name + "-rest");
    }

    @Override public TextureRegion[] icons(){
        return new TextureRegion[]{region, outRegion, topRegion, rest};
    }

    @Override public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> plans){
        super.drawPlanRegion(plan, plans);
        Draw.rect(rest, plan.drawx(), plan.drawy());
    }

    public class AstralBuild extends UnitFactoryBuild{
        // Use actual production ticks, so the weld pauses even when an output is blocked.
        private float extension, weldTime;
        private boolean working;

        @Override public boolean shouldConsume(){
            return !campaignRestricted() && super.shouldConsume();
        }

        @Override public void updateTile(){
            if(campaignRestricted()) return;
            float before = progress;
            super.updateTile();
            working = enabled && payload == null && progress > before;
            if(working) weldTime = progress;
            extension = Mathf.approachDelta(extension, working ? 1f : 0f, 1f / 16f);
        }

        @Override public void draw(){
            super.draw();
            if(extension == 0f){
                Draw.rect(rest, x, y);
                return;
            }
            float scale = size * mindustry.Vars.tilesize / 112f;
            for(int i = 0; i < 4; i++) drawArm(i, scale, Interp.smooth.apply(extension));
            Draw.rect(cap, x, y);
        }

        private void drawArm(int i, float scale, float reach){
            float turn = i * 90f;
            float phase = weldTime / 14f + i * Mathf.pi / 2f;
            float bearing = 135f + 18f * Mathf.sin(phase);
            float radius = 25f + 3f * Mathf.cos(phase * 2f);
            float wx = Mathf.lerp(-31f, Angles.trnsx(bearing, radius), reach);
            float wy = Mathf.lerp(26f, Angles.trnsy(bearing, radius), reach);

            // The elbow is the outer intersection of two radius-21 circles.
            float dx = wx + 41f, dy = wy - 41f;
            float h = Mathf.sqrt(Math.max(0f, 441f / (dx * dx + dy * dy) - .25f));
            float ex = -41f + dx * .5f - dy * h, ey = 41f + dy * .5f + dx * h;
            float span = 56f * scale;
            Draw.rect(arm, x + scale * Angles.trnsx(turn,-41f,41f), y + scale * Angles.trnsy(turn,-41f,41f),
                span, span, turn + Mathf.angle(ex + 41f, ey - 41f));
            Draw.rect(forearm, x + scale * Angles.trnsx(turn,ex,ey), y + scale * Angles.trnsy(turn,ex,ey),
                span, span, turn + Mathf.angle(wx - ex, wy - ey));
            float tx = x + scale * Angles.trnsx(turn,wx,wy), ty = y + scale * Angles.trnsy(turn,wx,wy);
            float aim = turn + Mathf.angle(-wx,-wy);
            Draw.rect(torch, tx, ty, span, span, aim);
            if(working && extension >= 1f){
                float t = weldTime + i * 13f;
                if(t % 36f < 29f) weld(tx + Angles.trnsx(aim,10f*scale), ty + Angles.trnsy(aim,10f*scale), scale, t);
            }
        }

        // Draw short-lived streaks locally, without spawning entities or running while paused.
        private void weld(float cx, float cy, float scale, float t){
            float flash = scale * (2.4f + .7f * Mathf.sin(t * 2.3f));
            Draw.color(arcBlue, .38f);
            Fill.circle(cx, cy, flash * 1.85f);
            Draw.color(arcBlue);
            Fill.circle(cx, cy, flash);
            Draw.color(Color.white);
            Fill.circle(cx, cy, flash * .66f);
            for(int j = 0; j < 5; j++){
                float cycle = (t + j * 1.6f) / 8f;
                float age = cycle - (int)cycle;
                float angle = j * 137f + (int)cycle * 71f;
                float vx = Angles.trnsx(angle, scale), vy = Angles.trnsy(angle, scale);
                float distance = 2f + age * (7f + j * 1.4f);
                float sx = cx + vx * distance, sy = cy + vy * distance;
                float width = 1.15f * (1f - age * age);
                Draw.color(Color.white, hot, age);
                Fill.tri(sx - vy*width, sy + vx*width, sx + vy*width, sy - vx*width,
                    sx + vx*4.6f, sy + vy*4.6f);
            }
            Draw.color();
        }

        @Override public byte version(){ return 4; }

        @Override public void read(arc.util.io.Reads read, byte revision){
            super.read(read, revision);
            // The legacy 7x7 factory stored a global zero-based model index.
            if(revision < 4 && tier == 5){
                int model = currentPlan + 1;
                currentPlan = model > 0 && model <= AstralUnits.line.length
                    ? plans.indexOf(p -> p.unit == AstralUnits.line[model-1]) : -1;
                if(currentPlan < 0) progress = 0f;
            }
        }

        @Override public void configured(mindustry.gen.Unit builder, Object value){
            if(value instanceof Integer index && (index < -1 || index >= plans.size)) return;
            if(value instanceof mindustry.type.UnitType unit && !plans.contains(p -> p.unit == unit)) return;
            if(mindustry.Vars.state.isCampaign() && team == mindustry.Vars.state.rules.defaultTeam){
                var selected = value instanceof Integer i && i >= 0 && i < plans.size
                    ? plans.get(i).unit : value instanceof mindustry.type.UnitType type ? type : null;
                if(selected != null && !selected.unlockedHost()) return;
            }
            super.configured(builder, value);
        }
    }

    @Override
    public void init(){
        Item dust = content.item("starlight-cosmic-dust"), crystal = content.item("starlight-stardust");
        Item alloy = content.item("starlight-staralloy"), core = content.item("starlight-starcore");
        Item ice = content.item("starlight-solid-water"), slag = content.item("starlight-nova-slag");
        Item flare = content.item("starlight-stellar-flare-ore");
        for(int t : AstralUnits.tiers[tier-1]){
            ItemStack[] cost = switch(t){
                case 1, 2, 3, 4 -> ItemStack.with(Items.silicon, 8*t, dust, 12*t, crystal, 6*t);
                case 5 -> ItemStack.with(Items.silicon, 130, Items.tungsten, 80, ice, 40,
                    dust, 300, crystal, 150);
                case 6 -> ItemStack.with(Items.silicon, 150, Items.tungsten, 70, ice, 60,
                    dust, 400, crystal, 200);
                case 7 -> ItemStack.with(Items.silicon, 160, Items.tungsten, 120, ice, 40,
                    dust, 450, crystal, 250);
                case 8 -> ItemStack.with(Items.silicon, 180, Items.tungsten, 90, ice, 70,
                    dust, 500, crystal, 280);
                case 9 -> ItemStack.with(Items.silicon, 600, Items.tungsten, 500, slag, 350,
                    dust, 1500, crystal, 750, alloy, 60);
                case 10 -> ItemStack.with(Items.silicon, 700, Items.tungsten, 450, slag, 300,
                    dust, 1800, crystal, 900, alloy, 70);
                case 11 -> ItemStack.with(Items.silicon, 800, Items.tungsten, 750, slag, 500,
                    dust, 2000, crystal, 1200, alloy, 80);
                case 12 -> ItemStack.with(Items.silicon, 850, Items.tungsten, 550, slag, 400,
                    dust, 2200, crystal, 1100, alloy, 90);
                case 13 -> ItemStack.with(Items.silicon, 1000, slag, 650, flare, 600,
                    dust, 3000, crystal, 1500, alloy, 200, core, 100);
                case 14 -> ItemStack.with(Items.silicon, 1200, slag, 550, flare, 590,
                    dust, 4000, crystal, 1900, alloy, 220, core, 100);
                case 15 -> ItemStack.with(Items.silicon, 1500, slag, 750, flare, 650,
                    dust, 4000, crystal, 3000, alloy, 250, core, 120);
                default -> throw new IllegalArgumentException("Unknown astral model " + t);
            };
            plans.add(new UnitPlan(AstralUnits.line[t-1], (8+t*t)*60f, cost));
        }
        // Append after combat plans to preserve saved plan indices.
        if(tier <= RepairCraft.line.length){
            var cost = switch(tier){
                case 1 -> ItemStack.with(Items.silicon, 16, dust, 24, crystal, 12);
                case 2 -> ItemStack.with(Items.silicon, 32, dust, 48, crystal, 24);
                default -> ItemStack.with(Items.silicon, 150, Items.tungsten, 70, ice, 60, dust, 400, crystal, 200);
            };
            plans.add(new UnitPlan(RepairCraft.line[tier-1], switch(tier){case 1 -> 720f; case 2 -> 1440f; default -> 2640f;}, cost));
        }
        if(luminaPerUnit > 0){
            liquidCapacity = luminaPerUnit;
            // UnitFactory triggers consumers only once, when the payload is created.
            consume(new ConsumeLiquid(content.liquid("starlight-lumina"), luminaPerUnit){
                @Override public float efficiency(Building build){
                    return build.liquids.get(liquid) >= amount ? 1f : 0f;
                }

                @Override public void trigger(Building build){
                    build.liquids.remove(liquid, amount);
                }

                @Override public void display(Stats stats){
                    stats.add(Stat.input, liquid, amount, false);
                }
            }.update(false));
        }
        super.init();
    }
}
