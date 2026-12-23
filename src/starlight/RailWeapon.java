package starlight;

import arc.Core;
import arc.graphics.g2d.TextureRegion;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.type.Weapon;

/** One rotating cradle, one charge cycle, one centerline. */
final class RailWeapon extends Weapon{
    private final float scale;
    private final int segments;
    private TextureRegion deck, armor, fin, infectedDeck, infectedArmor, infectedFin, infectedRails;
    private static final Color blue = Color.valueOf("559aff"), amber = Color.valueOf("ffb552");

    RailWeapon(int model, float span){
        super("starlight-astral-gun-" + model);
        scale = span / 64f;
        segments = switch(model){case 1 -> 4; case 3 -> 5; case 7 -> 6; case 11 -> 7; case 15 -> 8; default -> 0;};
        recoilTime = 16f + model * 1.2f;
        mirror = alternate = false;
        x = 0f;
        y = 9f * scale;
    }

    @Override public void load(){
        super.load();
        infectedDeck = Core.atlas.find(name+"-deck-blighted");
        infectedArmor = Core.atlas.find(name+"-armor-blighted");
        infectedFin = Core.atlas.find(name+"-fin-blighted");
        infectedRails = Core.atlas.find(name+"-blighted");
        fin = Core.atlas.find(name + "-fin");
        deck = Core.atlas.find(name + "-deck");
        armor = Core.atlas.find(name + "-armor");
    }

    @Override public void update(Unit unit, WeaponMount mount){
        // An overdrive must not start another volley while the first is still charging.
        if(mount.charging) mount.reload = Math.max(mount.reload, unit.reloadMultiplier * Time.delta + .01f);
        super.update(unit, mount);
    }

    @Override public void draw(Unit unit, WeaponMount mount){
        float z = Draw.z();
        try{
            Draw.z(z + .01f);
            drawTurret(unit, mount);
        }finally{
            Draw.z(z);
        }
    }

    private void drawTurret(Unit unit, WeaponMount mount){
        float hull = unit.rotation, aim = hull + mount.rotation;
        float ax = unit.x + Angles.trnsx(hull, y);
        float ay = unit.y + Angles.trnsy(hull, y);
        boolean infected = BlightedSkin.active(unit);
        Draw.rect(infected ? infectedDeck : deck, ax, ay, aim-90f);
        Draw.color(unit.type.cellColor(unit));
        Draw.rect(unit.type.cellRegion, ax, ay, aim-90f);
        Draw.color();

        // The slide takes the impact first, then returns under damping.
        float age = 1f - Mathf.clamp(mount.recoil);
        float ticks = age * recoilTime;
        float slide = smooth(ticks / 3f) * (1f - smooth((ticks - 3f) / (recoilTime - 3f)));
        float dx = Mathf.cosDeg(aim), dy = Mathf.sinDeg(aim);
        float px = ax - dx * recoil * slide, py = ay - dy * recoil * slide;
        Draw.rect(infected ? infectedRails : region, px, py, aim-90f);

        // Reserve the final five ticks for one pulse before the projectile leaves.
        float delay = shoot.firstShotDelay;
        float left = mount.charging ? delay * (1f - mount.charge) : delay;
        float charge = Mathf.clamp((delay - left) / (delay - 5f));
        float pulse = smooth((5f-left)/2f) * smooth(left/3f);
        float flash = 1f - smooth(ticks / 5f);
        float residual = (1f - age) * (1f - age);
        // Open the shutters during spin-up and vent through the return stroke.
        float open = Math.max(smooth(charge/.72f), 1f-smooth(age/.82f));
        float gap = (2.6f*open + 1.4f*slide)*scale;
        if(open > 0f){
            Draw.color(blue, Color.white, pulse);
            Draw.alpha(open);
            for(int side : Mathf.signs){
                float offset = side*12f*scale;
                Fill.rect(ax-dy*offset, ay+dx*offset, 2.4f*scale, 10f*scale, aim-90f);
            }
            Draw.color();
        }
        for(int side : Mathf.signs){
            Draw.rect(infected ? infectedFin : fin, ax-dy*gap*side-dx*slide*scale, ay+dx*gap*side-dy*slide*scale,
                side*fin.width*Draw.scl, fin.height*Draw.scl, aim-90f);
        }
        Draw.rect(infected ? infectedArmor : armor, ax, ay, aim-90f);
        if(ticks < 16f) drawExhaust(ax, ay, dx, dy, ticks, slide);
        if(charge == 0f && residual == 0f) return;

        float stroke = Lines.getStroke();
        Draw.blend(Blending.additive);
        try{
            float star = smooth(charge / .35f) * (1f - .68f * smooth(charge));
            Draw.color(amber, Math.max(star, pulse));
            Draw.rect(unit.type.cellRegion, ax, ay, aim-90f);
            Drawf.light(ax-dx*15f*scale, ay-dy*15f*scale, 13f*scale, amber, .46f*star);

            drawTracks(px, py, dx, dy, charge, residual, pulse);
            // The blue reactor contracts into the muzzle as the rails fill.
            float reactor = smooth(charge/.35f)*(1f-smooth((charge-.62f)/.38f));
            Draw.color(blue, reactor);
            Fill.square(ax+dx*2f*scale, ay+dy*2f*scale, (3.5f-1.8f*charge)*scale, aim+45f);
            Draw.color(amber, Math.max(residual, .72f*smooth(charge)));
            Draw.rect(heatRegion, px, py, aim-90f);

            // The charge stays between the tips. Release at the projectile origin
            // while the moving rails withdraw from the flash.
            float focus = smooth((charge - .48f) / .52f);
            float power = Math.max(focus, flash);
            if(power > 0f){
                float mx = ax + dx*shootY, my = ay + dy*shootY;
                float r = scale * (1f + 1.45f*focus + 2.6f*flash + 1.6f*pulse);
                if(pulse > 0f){
                    Draw.color(Color.white, pulse);
                    for(int side : Mathf.signs){
                        Drawf.tri(mx, my, 2.5f*scale, 18f*scale*pulse, aim+side*90f);
                    }
                }
                Draw.color(blue, amber, Math.max(pulse, flash));
                Draw.alpha(.28f*power);
                Fill.circle(mx, my, r*2f);
                Draw.color(amber, power);
                for(int side : Mathf.signs){
                    Drawf.tri(mx, my, r*1.25f, scale*(7f - 3f*focus + 4f*flash), aim+side*90f);
                }
                Drawf.tri(mx, my, r*1.6f, r*(1.6f+3f*flash), aim);
                Drawf.tri(mx, my, r*1.35f, r*2f, aim+180f);
                Draw.color(Color.white, power);
                Fill.circle(mx, my, r*.76f);
                Drawf.light(mx, my, r*6f, amber, .72f*power);
            }
        }finally{
            Lines.stroke(stroke);
            Draw.blend();
            Draw.reset();
        }
    }

    private static final Color steam = Color.valueOf("aab9ca");

    private void drawExhaust(float ax, float ay, float dx, float dy, float ticks, float slide){
        // Two side ports on the sliding rails and a pair behind the breech.
        for(int side : Mathf.signs){
            for(int i=0; i<7; i++){
                float t = (ticks - i*.65f) / 11f;
                if(t <= 0f || t >= 1f) continue;
                float travel = 1f - (1f-t)*(1f-t);
                float drift = Mathf.sin(i*4f+side)*travel;
                float radius = scale*(1.2f + 3.7f*travel + .45f*drift);
                Draw.color(Color.white, steam, travel);
                Draw.alpha(.65f*smooth(t*6f)*(1f-t));
                float along = scale*(15f-9f*travel+3f*drift) - recoil*slide;
                float across = side*scale*(11f+17f*travel+drift);
                Fill.circle(ax+dx*along-dy*across, ay+dy*along+dx*across, radius);
                along = -scale*(18f+19f*travel+drift);
                across = side*scale*(6f+6f*travel-2f*drift);
                Fill.circle(ax+dx*along-dy*across, ay+dy*along+dx*across, radius*.86f);
            }
        }
        Draw.color();
    }

    private void drawTracks(float px, float py, float dx, float dy, float charge, float residual, float pulse){
        float step = (shootY - 14f*scale) / segments;
        float front = (charge - .08f) * (segments+1) / .8f;
        Lines.stroke(scale*1.55f);
        for(int i=0; i<segments; i++){
            float wave = smooth(front-i);
            float peak = wave * (1f - smooth((front-i-1f)/2f));
            float light = Math.max(.32f*wave + .68f*peak, residual*.38f);
            if(light <= 0f) continue;
            Draw.color(blue, Color.white, Math.max(.55f*peak,pulse));
            Draw.alpha(Math.max(light, pulse));
            float start = 12f*scale + i*step;
            for(int side : Mathf.signs){
                float offset = side*7f*scale;
                float bx = px + dx*start - dy*offset, by = py + dy*start + dx*offset;
                Lines.line(bx, by, bx+dx*step*.77f, by+dy*step*.77f, false);
            }
        }
    }

    private static float smooth(float t){
        t = Mathf.clamp(t);
        return t*t*(3f - 2f*t);
    }
}
