package starlight.world.blocks;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.struct.ObjectMap;
import arc.util.Eachable;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.UnitTypes;
import mindustry.gen.BlockUnitc;
import mindustry.world.blocks.ControlBlock;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.units.BuildPlan;
import mindustry.gen.Building;
import mindustry.gen.Sounds;
import mindustry.gen.Teamc;
import mindustry.gen.Unit;
import mindustry.game.Team;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.type.Item;
import mindustry.ui.Bar;
import mindustry.world.blocks.defense.turrets.BaseTurret;
import mindustry.world.consumers.ConsumeLiquidFilter;
import mindustry.world.meta.BlockStatus;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatValues;

import static mindustry.Vars.*;
import static starlight.StarlightBullets.*;

/** One rotating mount with two independent magazines, recoil slides and clocks. */
public class GeminiTurret extends BaseTurret{
    // The SVG barrel centers sit 9 logical pixels (4.5 world units) off axis.
    private static final float lateral = 4.5f, railLength = 20.5f, podLength = 11f;
    private static final float inner = 30f * tilesize, laserPeriod = 160f, seekerPeriod = 6f;
    // Required item references are resolved by ContentParser before init().
    public Item dust, alloy, flareAlloy, slag;
    private transient TextureRegion rail, pod, hull, charge, flash;

    public GeminiTurret(String name){
        super(name);
        hasItems = acceptsItems = separateItemCapacity = true;
        outlineIcon = false;
        buildType = GeminiBuild::new;
    }

    @Override
    public void init(){
        super.init();
        updateClipRadius(32f);
        itemFilter[dust.id] = itemFilter[alloy.id] = itemFilter[flareAlloy.id] = itemFilter[slag.id] = true;
    }

    @Override
    public boolean outputsItems(){
        return false;
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.ammo, StatValues.ammo(ObjectMap.of(
            alloy, geminiLaser, flareAlloy, geminiFlareLaser, dust, geminiSeeker, slag, geminiSlag)));
    }

    @Override
    public void setBars(){
        super.setBars();
        removeBar("items");
        addBar("gemini-alloy", b -> magazine(b, alloy));
        addBar("gemini-flare", b -> magazine(b, flareAlloy));
        addBar("gemini-slag", b -> magazine(b, slag));
        addBar("gemini-dust", b -> magazine(b, dust));
    }

    private Bar magazine(Building b, Item item){
        return new Bar(() -> item.localizedName + "  " + b.items.get(item) + " / " + itemCapacity,
            () -> item.color, () -> (float)b.items.get(item) / itemCapacity);
    }

    @Override
    public void load(){
        super.load();
        rail = Core.atlas.find(name + "-rail");
        pod = Core.atlas.find(name + "-pod");
        hull = Core.atlas.find(name + "-hull");
        charge = Core.atlas.find(name + "-charge");
        flash = Core.atlas.find(name + "-flash");
    }

    @Override
    public void createIcons(mindustry.graphics.MultiPacker packer){
        CenteredItemTurret.packIcon(packer, name, icons());
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{region, rail, pod, hull};
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        for(TextureRegion part : icons()) Draw.rect(part, plan.drawx(), plan.drawy());
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, inner, CYAN);
    }

    public class GeminiBuild extends BaseTurretBuild implements ControlBlock{
        private final BlockUnitc pilot = (BlockUnitc)UnitTypes.block.create(team);

        @Override
        public Unit unit(){
            pilot.tile(this);
            pilot.team(team);
            pilot.rotation(rotation);
            return (Unit)pilot;
        }

        public Teamc target;
        public float laserTime, seekerTime;
        private float railHeat, podHeat, scan, best;

        @Override
        public BlockStatus status(){
            return items.empty() ? BlockStatus.noInput : super.status();
        }

        @Override
        public int getMaximumAccepted(Item item){
            // Each barrel has one shared 60-round magazine, including mixed loads.
            if(item==alloy || item==flareAlloy) return itemCapacity-items.get(item==alloy?flareAlloy:alloy);
            if(item==dust || item==slag) return itemCapacity-items.get(item==dust?slag:dust);
            return 0;
        }

        private boolean hasRail(){ return items.has(flareAlloy) || items.has(alloy); }
        private boolean hasPod(){ return items.has(slag) || items.has(dust); }

        @Override
        public float estimateDps(){
            return (items.has(flareAlloy) ? geminiFlareLaser.damage : items.has(alloy) ? geminiLaser.damage : 0f) * 60f / laserPeriod
                + (items.has(slag) ? geminiSlag.damage : items.has(dust) ? geminiSeeker.damage : 0f) * 60f / seekerPeriod;
        }

        private void consider(Unit u){
            float d = dst2(u);
            if(d <= best && u.isValid() && u.targetable(team) && !u.inFogTo(team)){
                best = d;
                target = u;
            }
        }

        private void considerBuilding(Building b){
            float d = dst2(b);
            if(d <= best && b.team != team && b.team != Team.derelict && b.block.targetable &&
                b.isValid() && !b.inFogTo(team)){
                best = d;
                target = b;
            }
        }

        private void acquire(float limit){
            target = null;
            best = limit * limit;
            Units.nearbyEnemies(team, x, y, limit, this::consider);
            // Compare center distances, without the default building-priority bias.
            indexer.allBuildings(x, y, Mathf.sqrt(best) + .01f, this::considerBuilding);
            scan = 5f;
        }

        @Override
        public void updateTile(){
            railHeat = Mathf.approach(railHeat, 0f, delta() / 22f);
            podHeat = Mathf.approach(podHeat, 0f, delta() / 5f);
            boolean manual = unit().isPlayer();
            if(manual){
                target = null;
                scan = 0f;
                pilot.ammo((float)items.total() / (2 * itemCapacity));
            }
            boolean longReady = hasRail(), shortReady = hasPod();
            if(!enabled || (!manual && !longReady && !shortReady)){
                target = null;
                scan = 0f;
                return;
            }

            float dt = edelta();
            if(dt <= 0f) return;
            // Both magazines share one coolant flow. Overdrive is already included in edelta().
            float reloadStep = dt;
            if((longReady && laserTime < laserPeriod) || (shortReady && seekerTime < seekerPeriod)){
                if(coolant instanceof ConsumeLiquidFilter filter){
                    float fraction = filter.efficiency(this);
                    if(fraction > 0f){
                        reloadStep += dt * filter.amount * fraction * filter.getConsumed(this).heatCapacity * coolantMultiplier;
                        filter.update(this);
                    }
                }
            }
            if(!manual){
                float limit = longReady ? range : inner;
                scan -= dt;
                boolean firing = (longReady && laserTime + reloadStep >= laserPeriod) ||
                    (shortReady && seekerTime + reloadStep >= seekerPeriod && target != null && dst2(target) <= inner * inner);
                if(scan <= 0f || (target != null && (firing || dst2(target) > limit * limit ||
                    Units.invalidateTarget(target, team, x, y, limit) || target.inFogTo(team)))){
                    acquire(limit);
                }
            }
            boolean aligned = false;
            float ax = manual ? pilot.aimX() : target == null ? x : target.x();
            float ay = manual ? pilot.aimY() : target == null ? y : target.y();
            float distance = dst(ax, ay);
            if(manual || target != null){
                float aim = angleTo(ax, ay);
                // Align the left bore with the lock so its beam runs along the barrel.
                if(longReady){
                    aim -= (float)Math.toDegrees(Math.asin(lateral / Math.max(distance, lateral)));
                }
                rotation = Angles.moveToward(rotation, aim, rotateSpeed * dt);
                aligned = Angles.within(rotation, aim, 1f) && (!manual || pilot.isShooting());
                pilot.rotation(rotation);
            }

            if(shortReady){
                if(seekerTime < seekerPeriod) seekerTime += reloadStep;
                if(aligned && distance <= inner){
                    while(seekerTime >= seekerPeriod && hasPod()){
                        fireSeeker(ax, ay);
                        seekerTime -= seekerPeriod;
                    }
                }
                seekerTime = Math.min(seekerTime, seekerPeriod);
            }
            if(longReady){
                if(laserTime < laserPeriod) laserTime += reloadStep;
                if(aligned && distance <= range && laserTime >= laserPeriod){
                    fireLaser(ax, ay);
                    laserTime -= laserPeriod;
                }
                laserTime = Math.min(laserTime, laserPeriod);
            }
        }

        private void fireSeeker(float ax, float ay){
            float mx = x + Angles.trnsx(rotation, podLength, -lateral);
            float my = y + Angles.trnsy(rotation, podLength, -lateral);
            float aim = Angles.angle(mx, my, ax, ay);
            boolean straight=items.has(slag);
            var round=straight ? geminiSlag : geminiSeeker;
            TurretReach.limit(round.create(this, team, mx, my, aim, -1f, 1f, 1f, straight ? null : target),x,y,inner);
            if(!cheating()) items.remove(straight ? slag : dust, 1);
            podHeat = 1f;
            if(!headless){
                round.shootEffect.at(mx, my, aim, round.hitColor);
                Sounds.shootDuo.at(mx, my, 1.24f, .42f);
            }
        }

        private void fireLaser(float ax, float ay){
            // Trace under the left rail, retaining point-blank hits and the 75-tile reach.
            float bx = x + Angles.trnsx(rotation, 0f, lateral);
            float by = y + Angles.trnsy(rotation, 0f, lateral);
            float aim = Angles.angle(bx, by, ax, ay);
            boolean boosted=items.has(flareAlloy);
            var beam=boosted ? geminiFlareLaser : geminiLaser;
            beam.create(this, team, bx, by, aim);
            if(!cheating()) items.remove(boosted ? flareAlloy : alloy, 1);
            railHeat = 1f;
            if(!headless){
                float mx = bx + Angles.trnsx(aim, railLength), my = by + Angles.trnsy(aim, railLength);
                beam.shootEffect.at(mx, my, aim, GOLD);
                Sounds.shootOmura.at(mx, my, .93f, .85f);
                Effect.shake(3f, 9f, mx, my);
            }
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            Drawf.dashCircle(x, y, inner, CYAN);
        }

        @Override
        public void draw(){
            float z = Draw.z(), a = rotation - 90f;
            float dx = Mathf.cosDeg(rotation), dy = Mathf.sinDeg(rotation);
            float lx = x - dx * railHeat * 2.4f, ly = y - dy * railHeat * 2.4f;
            float sx = x - dx * podHeat, sy = y - dy * podHeat;
            Draw.rect(region, x, y);
            Draw.z(Layer.turret - .5f);
            Drawf.shadow(rail, lx - 2f, ly - 2f, a);
            Drawf.shadow(pod, sx - 2f, sy - 2f, a);
            Drawf.shadow(hull, x - 2f, y - 2f, a);
            Draw.z(Layer.turret);
            Draw.rect(rail, lx, ly, a);
            Draw.rect(pod, sx, sy, a);
            Draw.blend(Blending.additive);
            Draw.color(1f, .87f, .18f, Math.max(railHeat, hasRail() ? laserTime / laserPeriod * .55f : 0f));
            Draw.rect(charge, lx, ly, a);
            Draw.color(.16f, .48f, 1f, podHeat);
            Draw.rect(flash, sx, sy, a);
            Draw.blend();
            Draw.reset();
            Draw.rect(hull, x, y, a);
            Draw.z(z);
        }

        @Override
        public void write(Writes out){
            super.write(out);
            out.f(rotation);
            out.f(laserTime);
            out.f(seekerTime);
        }

        @Override
        public void read(Reads in, byte revision){
            super.read(in, revision);
            rotation = in.f();
            laserTime = Math.min(in.f(), laserPeriod);
            seekerTime = in.f();
        }
    }
}
