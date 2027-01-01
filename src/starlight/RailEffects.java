package starlight;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import mindustry.entities.Effect;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.Vars;
import mindustry.gen.Sounds;
import mindustry.graphics.Drawf;
import mindustry.type.Weapon;

final class RailEffects{
    static void configure(Weapon gun, BasicBulletType shell, int model){
        // The five-way spread stacks flashes and sound at one origin.
        boolean spread = model == 11;
        float size = spread ? .68f : .5f + model * .06f;
        Color tint = shell.hitColor;
        int tier = switch(model){
            case 1 -> 1;
            case 3 -> 2;
            case 7 -> 3;
            case 11 -> 4;
            case 15 -> 5;
            default -> throw new IllegalArgumentException("Unknown rail model " + model);
        };
        String prefix = "starlight-rail-" + tier + "-";
        gun.shootSound = tier == 1 ? Sounds.shootDuo : Vars.tree.loadSound(prefix + "shot");
        shell.hitSound = Vars.tree.loadSound(prefix + "hit");
        gun.chargeSound = Sounds.none;
        gun.soundPitchMin = .97f;
        gun.soundPitchMax = 1.035f;
        gun.shootSoundVolume = switch(tier){
            case 1 -> .56f;
            case 2 -> .49f;
            case 3 -> .71f;
            case 4 -> .78f;
            default -> .94f;
        };
        shell.hitSoundVolume = switch(tier){
            case 1 -> .22f;
            case 2 -> .18f;
            case 3 -> .29f;
            case 4 -> .21f;
            default -> .56f;
        };
        // Weapon applies shake on bullet release. Simultaneous impulses use the maximum.
        gun.shake = 1.8f + model * .22f;
        gun.recoil *= 1.55f;

        shell.width *= 1.12f;
        shell.height = shell.width * 2.05f;
        shell.trailLength = spread ? 7 : 7 + model/2;
        shell.trailWidth = shell.width * .23f;
        shell.lightRadius = 30f * size;
        shell.lightOpacity = .65f;
        shell.hitShake = size * 1.3f;

        shell.shootEffect = new Effect(11f, 130f, e -> {
            float f = e.fout(), reach = size * f * f;
            Draw.color(tint, Color.white, f);
            Drawf.tri(e.x, e.y, 10f*reach, 39f*reach, e.rotation);
            for(int side : Mathf.signs){
                Drawf.tri(e.x, e.y, 6f*reach, 22f*reach, e.rotation + side*105f);
            }
            Lines.stroke(1.6f*size*f);
            Lines.circle(e.x, e.y, size*(2f+14f*e.finpow()));
            Drawf.light(e.x, e.y, size*40f, tint, .8f*f);
        });

        shell.hitEffect = shell.despawnEffect = new Effect(22f, 180f, e -> {
            float f = e.fout(), wave = e.finpow();
            float radius = size * (3f + 24f*wave);
            Draw.color(tint, Color.white, f*f);
            Lines.stroke(size*3f*f*f);
            Lines.circle(e.x, e.y, radius);
            // Each spark keeps its bearing as it slows and cools.
            for(int i=0; i<12; i++){
                float angle = i*30f + Mathf.randomSeed(e.id*31L+i, 0f, 24f);
                float dist = radius * Mathf.randomSeed(e.id*47L+i, .55f, 1.55f);
                float x = e.x + Mathf.cosDeg(angle)*dist, y = e.y + Mathf.sinDeg(angle)*dist;
                Drawf.tri(x, y, 2.5f*size*f, 13f*size*f, angle+180f);
            }
            for(int i=0; i<6; i++){
                Drawf.tri(e.x, e.y, 7f*size*f*f, (i%3 == 0 ? 38f : 25f)*size*f*f, 60f*i);
            }
            float core = 12f*size*f*f*f;
            Fill.circle(e.x, e.y, core);
            Draw.color(Color.white);
            Fill.circle(e.x, e.y, core*.64f);
            Drawf.light(e.x, e.y, 52f*size, tint, .9f*f);
        });
    }
}
