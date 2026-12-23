package starlight.world.blocks;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.units.BuildPlan;
import arc.util.Eachable;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.world.consumers.ConsumeLiquid;
import mindustry.world.draw.DrawBlock;
import starlight.SolarDraw;
import starlight.StarlightBullets;

import static mindustry.Vars.*;

/**
 * 6x6 曜日：
 * - 每次发射消耗 10 恒星核心 + 1000 辉液，基础充能时间 60 秒；
 * - 充能时炮塔上方星云凝聚为恒星，底座纹路亮起 #ff6921；
 * - 充能完成瞬间底座纹路变为 #ffd800，荡起一圈先快后慢扩张至 20 格并停下的黄色涟漪，随后发射恒星。
 */
public class EternalTurret extends ItemTurret{
    private static final float liquidPerShot = 1000f;
    @arc.util.Nullable private Liquid lumina;
    public Color chargeColor = Color.valueOf("ff6921");
    public Color chargedColor = Color.valueOf("ffd800");
    public float rippleMaxRadius = 20f * 8f; // 20 tiles
    public float rippleExpandTime = 72f;
    public float rippleHoldTime = 36f;
    public float chargedFlashTime = 60f;
    public TextureRegion patternRegion, rotorRegion;

    public EternalTurret(String name){
        super(name);

        rotate = false;
        rotateDraw = false;
        drawArrow = false;
        outlinedIcon = 0;
        shootX = 0f;
        shootY = 0f;
        inaccuracy = 0f;
        recoil = 0f;
        ammoPerShot = 10;
        maxAmmo = 100;
        itemCapacity = 100;
        liquidCapacity = liquidPerShot;
        drawer = new DrawBlock();
    }

    @Override
    public void init(){
        if(ammoTypes.isEmpty()){
            Item core = content.item("starlight-starcore");
            if(core != null && StarlightBullets.eternalStar != null){
                ammo(core, StarlightBullets.eternalStar);
            }
        }
        lumina = content.liquid("starlight-lumina");
        // A fixed batch is reserved throughout charging and spent only on firing.
        consume(new ConsumeLiquid(lumina, liquidPerShot){
            @Override public float efficiency(mindustry.gen.Building build){
                return build.liquids.get(liquid) >= amount ? 1f : 0f;
            }
            @Override public void display(mindustry.world.meta.Stats stats){
                stats.add(mindustry.world.meta.Stat.input, liquid, amount, false);
            }
        }.update(false));
        TurretCooling.install(this);
        super.init();
        updateClipRadius(Math.max(rippleMaxRadius, 90f));
    }

    @Override
    public void load(){
        super.load();
        rotorRegion = Core.atlas.find(name + "-rotor");
        patternRegion = Core.atlas.find(name + "-pattern");
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{region, rotorRegion};
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        drawDefaultPlanRegion(plan, list);
        Draw.rect(rotorRegion, plan.drawx(), plan.drawy());
    }

    public class EternalTurretBuild extends ItemTurretBuild{
        public float chargedTimer;
        public float rippleTimer = -1f;
        public float nebulaTime;
        public boolean wasFull;

        @Override
        public boolean hasAmmo(){
            return liquids.get(lumina) >= liquidPerShot && super.hasAmmo();
        }

        @Override
        protected void updateReload(){
            if(hasAmmo()) super.updateReload();
        }

        @Override
        protected void updateCooling(){
            if(hasAmmo()) super.updateCooling();
        }

        @Override
        protected void shoot(BulletType type){
            if(!hasAmmo()) return;
            super.shoot(type);
            liquids.remove(lumina, liquidPerShot);
            onChargeComplete();
        }

        public void onChargeComplete(){
            chargedTimer = chargedFlashTime;
            rippleTimer = 0f;
        }

        @Override
        public void updateTile(){
            super.updateTile();

            boolean fullNow = hasAmmo() && reloadCounter >= reload - 0.001f;
            if(fullNow && !wasFull){
                onChargeComplete();
            }
            wasFull = fullNow;

            if(chargedTimer > 0f){
                chargedTimer -= Time.delta;
            }
            if(rippleTimer >= 0f){
                rippleTimer += Time.delta;
                if(rippleTimer > rippleExpandTime + rippleHoldTime){
                    rippleTimer = -1f;
                }
            }
            if(hasAmmo() && efficiency > 0f){
                float p = Mathf.clamp(reloadCounter / reload);
                nebulaTime = (nebulaTime + delta() * (0.12f + 2.5f * p * p)) % 360f;
            }
        }

        @Override
        public void draw(){
            Draw.rect(region, x, y);

            boolean hasAmmoNow = hasAmmo();
            float progress = Mathf.clamp(reloadCounter / reload);
            boolean full = hasAmmoNow && reloadCounter >= reload - 0.001f;
            boolean charged = full || chargedTimer > 0f;
            boolean charging = hasAmmoNow && !charged && reloadCounter > 0f;

            Draw.rect(rotorRegion, x, y, nebulaTime);
            if(patternRegion.found()){
                if(charged){
                    Draw.color(chargedColor);
                    Draw.rect(patternRegion, x, y);
                    Draw.color();
                }else if(charging){
                    Draw.color(chargeColor);
                    Draw.alpha(0.24f + 0.6f * progress + Mathf.absin(8f, 0.15f));
                    Draw.rect(patternRegion, x, y);
                    Draw.color();
                }
            }

            drawRipple();

            if(hasAmmoNow && progress > 0f){
                float z = Draw.z();
                Draw.z(Layer.turret + 0.1f);
                SolarDraw.charge(x, y, progress, nebulaTime);
                Draw.z(z);
            }
        }

        public void drawRipple(){
            if(rippleTimer < 0f || rippleMaxRadius <= 0f) return;

            float t = rippleTimer;
            float expand = Mathf.clamp(t / rippleExpandTime);
            // fast at first, then slower, stopping at radius 20 tiles
            float radius = rippleMaxRadius * (1f - Mathf.pow(1f - expand, 3f));
            float alpha = 1f;
            if(t > rippleExpandTime){
                alpha = 1f - Mathf.clamp((t - rippleExpandTime) / rippleHoldTime);
            }
            if(alpha <= 0f) return;

            float z = Draw.z();
            Draw.z(Layer.blockAdditive + 0.5f);
            Draw.blend(Blending.additive);

            Draw.color(1f, 0.847f, 0f, alpha * 0.95f);
            Lines.stroke(Mathf.lerp(1.4f, 0.55f, expand));
            Lines.circle(x, y, radius);

            Draw.color(1f, 0.847f, 0f, alpha * 0.5f);
            Lines.stroke(0.55f);
            Lines.circle(x, y, Math.max(0f, radius - 3f));

            Draw.blend();
            Draw.reset();
            Draw.z(z);
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            Drawf.dashCircle(x, y, range, chargedColor);
        }
    }
}
