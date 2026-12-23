package starlight;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.TextureRegion;
import arc.math.Interp;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.graphics.Drawf;

import static mindustry.Vars.tilesize;

/** Pure render helpers. Distances use world units and rotation uses degrees. */
public final class SolarDraw{
    public static final float starRadius = 3f * tilesize;
    private static final Color[] gas = {
        Color.valueOf("9461ff"), Color.valueOf("4cdcff"), Color.valueOf("ff559b"), Color.valueOf("ffad54")
    };
    private static final Color orange = Color.valueOf("ff812a"), red = Color.valueOf("ff3517"),
        gold = Color.valueOf("ffcf65"), ice = Color.valueOf("a6e6ff");

    private static void disc(String name, float x, float y, float diameter, float angle){
        Draw.rect(Core.atlas.find(name), x, y, diameter, diameter, angle);
    }

    private static void halo(float x, float y, float diameter, Color color, float alpha){
        Draw.color(color, alpha);
        disc("starlight-solar-halo", x, y, diameter, 0f);
    }

    private static float stage(float p, float start, float end){
        return Interp.smooth.apply(Mathf.clamp((p - start) / (end - start)));
    }

    public static float fusionRadius(float p){
        if(p < .21f || p >= .765f) return 0f;
        return Mathf.lerp(3f + 5.7f * stage(p, .24f, .56f), 2.1f, stage(p, .56f, .66f))
            * (1f - stage(p, .70f, .765f));
    }

    /** All motion follows the generator's saved fuel fraction, including the final implosion. */
    public static void fusion(float x, float y, float p, TextureRegion core, TextureRegion remnant, float alpha){
        Draw.alpha(alpha);
        // The same lift passes under the lower hatch on both trips.
        float in = stage(p, 0f, .14f) * (1f - stage(p, .17f, .29f));
        float out = stage(p, .625f, .755f) * (1f - stage(p, .872f, 1f));
        float deck = -20.5f + 15.5f * (in + out);
        if(in + out > 0f){
            float length = deck + 20.5f;
            Draw.rect(Core.atlas.find("starlight-corona-generator-rail"), x, y + deck - length / 2f, 16f, length);
            disc("starlight-corona-generator-tray", x, y + deck, 12f, 0f);
        }
        if(p < .226f){
            float lift = stage(p, .13f, .196f);
            float width = 6.6f * (1f - stage(p, .19f, .226f));
            Draw.rect(core, x, y + deck * (1f - lift), width, width, 0f);
        }
        float ignition = stage(p, .18f, .22f) * (1f - stage(p, .22f, .31f));
        float collapse = stage(p, .56f, .66f);
        float vanish = stage(p, .70f, .765f);
        if(p >= .21f && p < .765f){
            float r = fusionRadius(p);
            float heat = stage(p, .23f, .56f);
            float redness = stage(p, .335f, .56f);
            Draw.blend(Blending.additive);
            halo(x, y, r * 6f, red, alpha * (.15f + heat * .8f));
            Draw.color(gold, red, redness);
            Draw.alpha(alpha * (.45f + heat * .55f));
            disc("starlight-solar-rim", x, y, r * 3.2f, 240f * p);
            disc("starlight-solar-ejecta", x, y, r * 3.6f, -130f * p);
            Draw.blend();
            Draw.color(Color.white, red, redness * .88f);
            Draw.alpha(alpha);
            disc("starlight-solar-sun", x, y, r * 2f, p * 88f);
            Draw.blend(Blending.additive);
            Draw.color(gold, red, redness);
            Draw.alpha(alpha * (.28f + .72f * heat));
            disc("starlight-solar-plasma", x, y, r * 2f, -165f * p);
            halo(x, y, r * 2.8f, orange, alpha * .45f * heat);
            if(collapse > 0f){
                halo(x, y, r * 9f, ice, alpha * collapse);
                Draw.color(Color.white, alpha * collapse);
                Fill.circle(x, y, r);
            }
            Draw.blend();
            Draw.reset();
            Drawf.light(x, y, 12f + r * 2.8f, collapse > .6f ? ice : orange, alpha * (.3f + .6f * heat) * (1f - vanish));
        }
        // Form the remnant under the fading flash, then drop and settle it on the lift.
        if(p > .713f){
            float form = stage(p, .713f, .777f);
            float fall = Mathf.clamp((p - .758f) / .077f);
            float settle = Mathf.clamp((p - .835f) / .037f);
            float bounce = .48f * Mathf.sin(settle * Mathf.pi) * (1f - settle);
            float size = 6.8f * form;
            Draw.color(ice, Color.white, form);
            Draw.alpha(alpha * form);
            Draw.rect(remnant, x, y + deck * fall * fall + bounce, size, size, 22f * (1f - fall));
            Draw.reset();
        }
        float pulse = stage(p, .685f, .724f) * (1f - stage(p, .724f, .817f));
        if(ignition > 0f || pulse > 0f){
            float f = alpha * (ignition + .65f * pulse);
            float wave = ignition > 0f ? stage(p, .18f, .31f) : stage(p, .685f, .817f);
            Draw.blend(Blending.additive);
            halo(x, y, 56f, ignition > 0f ? gold : ice, f);
            halo(x, y, 32f, Color.white, f);
            Draw.color(Color.white, f);
            disc("starlight-solar-shock", x, y, 8f + 40f * wave, 0f);
            Draw.rect(Core.atlas.find("starlight-solar-halo"), x, y, 55f, 5f);
            Draw.blend();
            Draw.reset();
        }
        Draw.alpha(alpha);
        if(in + out > 0f) disc("starlight-corona-generator-hatch", x, y, 48f, 0f);
        Draw.reset();
    }

    public static void charge(float x, float y, float p, float angle){
        float contract = 1f - p * (0.55f + 0.45f * p);
        float opacity = 0.2f * Mathf.clamp(p * 24f) * Mathf.clamp((1f - p) * 6f);
        Draw.blend(Blending.additive);
        for(int i = 0; i < gas.length; i++){
            float r = (6.7f - i * 0.54f) * tilesize * contract;
            float spin = angle + i * (97f + 64f * p);
            Draw.color(gas[i], opacity);
            disc("starlight-solar-nebula", x, y, r * 2f / 0.69f, spin);
            for(int k = 0; k < 15; k++){
                float a = spin + k * 24f + 8f * Mathf.sin(k * 19f + i);
                float d = r * (1f + 0.14f * Mathf.sin(k * 4f + i));
                float size = (0.15f + 0.42f * Mathf.absin(k + i, 1f)) * contract;
                Draw.color(gas[i], Color.white, 0.45f);
                Draw.alpha(opacity * (0.65f + 0.35f * Mathf.sinDeg(angle + k * 83f)));
                Fill.square(x + Angles.trnsx(a, d), y + Angles.trnsy(a, d), size, 45f);
            }
        }
        halo(x, y, 32f + 84f * p, gold, p * 0.85f);
        Draw.blend();
        Draw.reset();
        star(x, y, starRadius * (0.045f + 0.955f * p * p), 0f, 0f, Mathf.clamp(p * 1.55f));
    }

    public static void star(float x, float y, float r, float redness, float heat, float alpha){
        float t = Time.time;
        Draw.blend(Blending.additive);
        halo(x, y, r * 6f + heat * 90f, orange, alpha * 0.58f);
        if(redness > 0f){
            // A diffuse outer envelope grows around the cooler orange-red photosphere.
            Draw.color(red, alpha * redness * .38f);
            disc("starlight-solar-nebula", x, y, r * 3.45f, t * .12f);
        }
        Draw.color(orange, red, redness);
        Draw.alpha(alpha);
        disc("starlight-solar-rim", x, y, r * 3.18f, t * .32f);
        disc("starlight-solar-rim", x, y, r * 3.23f, -t * .49f);
        Draw.blend();
        Draw.color(Color.white, red, redness * .78f);
        Draw.alpha(alpha);
        disc("starlight-solar-sun", x, y, r * 2f, t * .16f);
        Draw.blend(Blending.additive);
        Draw.color(gold, orange, redness);
        Draw.alpha(alpha * .52f);
        disc("starlight-solar-plasma", x, y, r * 2f, -t * .25f);
        if(heat > 0f){
            Draw.color(1f, 1f, 1f, heat);
            Fill.circle(x, y, r);
            halo(x, y, 45f + 105f * heat, ice, heat * .92f);
            halo(x, y, 50f, Color.white, heat);
        }
        Draw.blend();
        Draw.reset();
        Drawf.light(x, y, r * 3f + heat * 105f, heat > 0.5f ? ice : orange, alpha * .8f);
    }

    /** A free-moving 90–120 degree arc, measured from its launch point. */
    public static void prominence(float x, float y, float launchRadius, float u, int i, int seed){
        Draw.blend(Blending.additive);
        float start = seed % 360 + i * 137.5f + u * 13f;
        float sweep = 90f + (i % 5) * 7.5f;
        float strength = Mathf.clamp(u * 9f) * Mathf.clamp((1f - u) * 4f);
        float r = Mathf.lerp(launchRadius, 20f * tilesize, u * (1.45f - .45f * u));
        float bend = 14f * Mathf.sin(u * Mathf.pi);
        // Join radial cross-sections into a continuous ribbon with feathered edges.
        float edge = Color.toFloatBits(1f, .1f, .02f, 0f);
        float hot = Color.toFloatBits(1f, .7f, .25f, strength);
        float px = 0f, py = 0f, dx = 0f, dy = 0f;
        for(int j = 0; j <= 48; j++){
            float k = j / 48f, a = start + sweep * k;
            float wave = Mathf.sin(k * Mathf.pi);
            float d = r - bend * (1f - wave) + 1.3f * Mathf.sin(39f*k + i) * (1f - u);
            float w = (.25f + 3.6f * wave) * (.85f + .15f * Mathf.sin(58f*k + i));
            float vx = Angles.trnsx(a, 1f), vy = Angles.trnsy(a, 1f);
            float nx = x + vx*d, ny = y + vy*d, wx = vx*w, wy = vy*w;
            if(j > 0){
                Fill.quad(px-dx, py-dy, edge, px, py, hot, nx, ny, hot, nx-wx, ny-wy, edge);
                Fill.quad(px, py, hot, px+dx, py+dy, edge, nx+wx, ny+wy, edge, nx, ny, hot);
            }
            px = nx;
            py = ny;
            dx = wx;
            dy = wy;
        }
        Draw.blend();
        Draw.reset();
    }

    public static void preNova(float x, float y, float hover){
        float pull = 1f - hover;
        Draw.color(Color.black, .72f * hover);
        disc("starlight-solar-halo", x, y, 360f, 0f);
        Draw.blend(Blending.additive);
        Draw.color(orange, ice, hover);
        Draw.alpha(.88f * Mathf.clamp(hover * 5f));
        disc("starlight-solar-shock", x, y, 12f + 184f * pull, 0f);
        for(int i = 0; i < 22; i++){
            float a = i * 137.5f;
            float d = 4f + pull * (58f + 52f * Mathf.absin(i, 1f));
            Drawf.tri(x + Mathf.cosDeg(a)*d, y + Mathf.sinDeg(a)*d, 1.6f, 35f * pull, a);
        }
        halo(x, y, 22f + 100f * pull, ice, hover);
        Draw.color(Color.white, hover);
        Fill.circle(x, y, 2.1f);
        Draw.blend();
        Draw.reset();
    }

    private static float expand(float t){
        float remaining = 1f - Mathf.clamp(t);
        return 1f - remaining * remaining * remaining;
    }

    private static void shock(float x, float y, float r, float alpha, Color color){
        if(alpha <= 0f || r <= 0f) return;
        Draw.color(color, alpha);
        disc("starlight-solar-shock", x, y, 2f * r / .9f, 0f);
    }

    public static final float nebulaLifetime = 168f;

    static float nebulaRadius(float t, float range){
        return range * (.05f + .62f * expand(t / 62f) + .26f * t / nebulaLifetime);
    }

    public static void nova(float x, float y, float t, float range, int seed){
        float flash = 1f - Mathf.clamp(t / 12f);
        float fire = 1f - Mathf.clamp(t / 50f);
        float fade = 1f - Mathf.clamp(t / nebulaLifetime);
        float angle = seed % 360;
        float shell = nebulaRadius(t, range);
        Draw.blend(Blending.additive);

        // A faster cold front overtakes the hot envelope. Its echo follows several ticks later.
        shock(x, y, range * expand((t + 1f) / 26f), 1f - t / 35f, ice);
        shock(x, y, range * .94f * expand((t - 4f) / 39f), .84f - t / 56f, gold);

        // Broken shells drift apart after the initial flash.
        float glow = fade * Mathf.clamp(t / 8f);
        Draw.color(red, orange, fire);
        Draw.alpha(glow);
        disc("starlight-solar-ejecta", x, y, shell * 2.8f, angle);
        Draw.color(gas[0], ice, fire);
        Draw.alpha(.86f * glow);
        disc("starlight-solar-ejecta", x, y, shell * (2.16f + .32f * fade), angle + 123f);
        Draw.color(ice, .7f * glow);
        disc("starlight-solar-nebula", x, y, shell * 1.65f, -angle + fade * 12f);
        Draw.color(orange, gold, fire);
        Draw.alpha(.66f * glow * fire);
        disc("starlight-solar-rim", x, y, shell * 2.26f, angle + 19f);

        // Ejecta form clusters and separate ballistically from the dying core.
        if(t < 103f){
            float travel = range * expand(t / 66f);
            for(int i = 0; i < 96; i++){
                float a = angle + (i / 6) * 137.5f + 16f * Mathf.sin(i * 27.1f);
                float speed = .34f + .66f * Mathf.randomSeed(seed + i * 173L);
                float alive = 1f - Mathf.clamp(t / (34f + 69f * speed));
                if(alive <= 0f) continue;
                float d = travel * speed;
                float px = x + Mathf.cosDeg(a)*d, py = y + Mathf.sinDeg(a)*d;
                float size = (i % 6 == 0 ? 3.2f : 1.2f) * alive;
                Draw.color(i % 4 == 0 ? ice : gold, red, 1f - alive);
                Draw.alpha(alive);
                Drawf.tri(px, py, size * 2.5f, d * (.04f + .68f * fire), a + 180f);
                Fill.square(px, py, size, a);
            }
        }

        // White breakout, a pair of opposing jets, then a blue compact remnant.
        float jets = 1f - Mathf.clamp(t / 36f);
        if(jets > 0f){
            float axis = 64f + angle % 32f;
            float reach = range * expand((t + 3f) / 16f);
            Draw.color(ice, jets);
            Draw.rect(Core.atlas.find("starlight-solar-halo"), x, y, reach * 2.7f, 74f * jets, axis);
            for(int i = 0; i < 2; i++){
                Drawf.tri(x, y, jets * 17f, reach, axis + i * 180f);
            }
        }
        halo(x, y, range * 1.55f, orange, fire);
        halo(x, y, range * 1.12f, ice, fire);
        if(flash > 0f){
            halo(x, y, range * 1.8f, ice, flash);
            Draw.color(Color.white, flash);
            Draw.rect(Core.atlas.find("starlight-solar-halo"), x, y, range * 2.2f, 49f * flash, 0f);
            Fill.circle(x, y, 14f + 62f * Mathf.sin(flash * Mathf.pi));
        }
        halo(x, y, 62f + 180f * fire, ice, fade);
        Draw.color(Color.white, Mathf.clamp(fade * 3f));
        Fill.circle(x, y, 3f * fade + 13f * fire);
        Draw.blend();
        Draw.reset();
        Drawf.light(x, y, range * (fire + .2f), ice, fade);
    }
}
