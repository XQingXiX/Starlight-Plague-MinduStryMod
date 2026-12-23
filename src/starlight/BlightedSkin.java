package starlight;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.type.Weapon;

/** Cosmetic layers. Coordinates use the 64-unit hull grid in gen_astral.py. */
final class BlightedSkin{
    // x, forward, size, outward angle. Keep the central team marks and guns clear.
    private static final int[][] sockets = {
        {-19, 10, 9, 42},
        {-9, 0, 10, 38},
        {18, 13, 9, -38},
        {16, 6, 9, -46},
        {-9, 6, 10, 28, 17,-4,6,-110},
        {-17, 9, 9, 67, 9,-7,6,-155},
        {-19,20,9,40, 18,-17,7,-125},
        {-4,11,8,30, 10,-18,6,-119},
        {10,5,9,-45, -21,6,7,71},
        {4,16,8,-40, -12,-17,7,135},
        {19,23,10,-40, -18,-16,8,130},
        {-9,3,7,37, 16,-9,7,-134},
        {-11,6,10,35, 20,8,8,-75, 5,-10,6,-157},
        {21,11,9,-38, -17,-10,8,130, -8,13,6,21},
        {-20,25,10,40, 19,-17,8,-126, 22,15,7,-62}
    };

    private static final int[][] barbs = {
        {19,-7,7,-111}, {17,0,8,-62}, {-19,-16,9,126},
        {-22,6,8,61}, {17,4,8,-62}, {24,0,8,-70},
        {-20,-10,8,122, 21,23,7,-53}, {-14,-10,8,98},
        {-9,-8,8,147, 22,-4,8,-103}, {-14,5,8,50, 19,-10,7,-82},
        {-22,22,9,48, 21,-8,8,-129}, {28,14,8,-50, -21,-10,8,120},
        {-22,-3,9,123, 10,8,7,-28}, {-18,14,9,43, 23,-10,8,-120},
        {-22,-10,9,118, 19,30,9,-45, 4,-21,7,-169}
    };

    private final int model;
    private final TextureRegion[] cysts = new TextureRegion[3], spikes = new TextureRegion[3];
    private TextureRegion heart, arm, hook, body, base, leg;

    BlightedSkin(int model){ this.model = model; }

    static boolean active(Unit unit){
        return unit.hasEffect(StarlightStatus.pollution);
    }

    void load(String name){
        body = Core.atlas.find(name+"-blighted");
        base = Core.atlas.find(name+"-base-blighted");
        leg = Core.atlas.find(name+"-leg-blighted");
        for(int i=0;i<cysts.length;i++) cysts[i] = Core.atlas.find("starlight-astral-cyst-"+i);
        for(int i=0;i<spikes.length;i++) spikes[i] = Core.atlas.find("starlight-astral-barbs-"+i);
        heart = Core.atlas.find("starlight-blight-mat-heart");
        arm = Core.atlas.find("starlight-astral-tendril");
        hook = Core.atlas.find("starlight-astral-hook");
    }

    void drawBody(Unit u){
        u.type.applyColor(u);
        Draw.rect(body,u.x,u.y,u.rotation-90f);
        Draw.reset();
    }

    // Mech gait and weapon recoil remain entirely in the native draw routines.
    void drawLegs(Unit u, Runnable draw){
        var type = u.type;
        var oldLeg = type.legRegion;
        var oldBase = type.baseRegion;
        try{
            type.legRegion = leg;
            type.baseRegion = base;
            draw.run();
        }finally{
            type.legRegion = oldLeg;
            type.baseRegion = oldBase;
        }
    }

    static class Gun extends Weapon{
        private TextureRegion infected;
        Gun(String name){ super(name); }
        @Override public void load(){
            super.load();
            infected = Core.atlas.find(name+"-blighted");
        }
        @Override public void draw(Unit u, WeaponMount m){
            if(!active(u)){
                super.draw(u,m);
                return;
            }
            var old = region;
            try{
                region = infected;
                super.draw(u,m);
            }finally{
                region = old;
            }
        }
    }

    void drawGrowth(Unit u){
        float z=Draw.z(), scale=(9f+3f*model)/64f, angle=u.rotation-90f;
        float time=Time.time*.073f+u.id*.71f;
        var points=sockets[model-1];
        Draw.z(z+.025f);
        var tips=barbs[model-1];
        for(int i=0;i<tips.length;i+=4){
            float x=u.x+Angles.trnsx(angle,tips[i]*scale,tips[i+1]*scale);
            float y=u.y+Angles.trnsy(angle,tips[i]*scale,tips[i+1]*scale);
            float r=scale*tips[i+2]*2f;
            Draw.rect(spikes[(model+i)%3],x,y,r,r*(1f+.055f*Mathf.sin(time+i)),
                angle+tips[i+3]+3f*Mathf.sin(time*.8f+i));
        }
        for(int i=0;i<points.length;i+=4){
            float x=u.x+Angles.trnsx(angle,points[i]*scale,points[i+1]*scale);
            float y=u.y+Angles.trnsy(angle,points[i]*scale,points[i+1]*scale);
            cluster(x,y,scale*points[i+2],angle+points[i+3],time+i*.61f,(model+i)%3);
        }
        Draw.z(z);
    }

    private void cluster(float x,float y,float size,float rot,float t,int kind){
        float wave=Mathf.sin(t), twist=Mathf.sin(t*1.34f+kind);
        // Two articulated limbs bend independently, with the hook fixed to the elbow.
        for(int side:Mathf.signs){
            float a=rot+side*(118f+kind*9f+15f*Mathf.sin(t+side));
            float len=size*(side==1?1.40f:1.12f);
            Draw.rect(arm,x,y,side*len*2.4f,len*2.4f,a);
            float ex=x+Angles.trnsx(a,side*.33f*len,.90f*len);
            float ey=y+Angles.trnsy(a,side*.33f*len,.90f*len);
            Draw.rect(hook,ex,ey,side*len*2.15f,len*2.15f,a+side*(46f+22f*twist));
        }
        Draw.rect(cysts[kind],x,y,size*(3.1f+.14f*wave),size*(3.1f+.22f*twist),rot+5f*wave);
        Draw.rect(heart,x+.06f*size*twist,y+.05f*size*wave,
            size*(3.05f+.38f*wave),size*(3.05f+.34f*twist),rot+9f*twist);
    }
}
