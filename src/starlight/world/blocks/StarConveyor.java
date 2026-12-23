package starlight.world.blocks;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Geometry;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.Autotiler.SliceMode;
import mindustry.gen.Building;
import mindustry.type.Item;
import mindustry.world.Edges;
import mindustry.world.blocks.distribution.Conveyor;

/** Keep belt travel speed independent of the number of items admitted per second. */
public class StarConveyor extends Conveyor{
    private static final int frames=16;
    private final TextureRegion[][] motion=new TextureRegion[5][frames];

    @Override public void load(){
        super.load();
        for(int shape=0;shape<motion.length;shape++){
            for(int frame=0;frame<frames;frame++){
                motion[shape][frame]=Core.atlas.find(name+"-"+shape+"-"+frame);
            }
        }
    }

    public StarConveyor(String name){
        super(name);
        buildType = StarBeltBuild::new;
    }

    @Override public boolean blends(Tile tile,int rotation,int otherX,int otherY,int otherRotation,Block other){
        // Let vanilla choose the same corner and junction shapes for the armored variants.
        if(noSideBlend) return ((Conveyor)Blocks.armoredConveyor).blends(tile,rotation,otherX,otherY,otherRotation,other);
        return super.blends(tile,rotation,otherX,otherY,otherRotation,other);
    }

    public class StarBeltBuild extends ConveyorBuild{
        // Vanilla's 0.4 tile gap would require eight whole ticks on the traction belt.
        private static final float gap = 0.31f;
        private float cooldown;

        @Override public void draw(){
            // One synchronized tread per tile, including mirrored elbows.
            int frame=enabled && clogHeat<=.5f && !Vars.state.rules.editor ?
                (int)(Time.time*speed*frames*timeScale*efficiency)%frames : 0;
            Draw.z(29.5f);
            for(int dir=0;dir<4;dir++){
                if((blending & 1<<dir)==0)continue;
                int side=Mathf.mod(rotation-dir,4);
                var strip=sliced(motion[0][frame],dir==0?SliceMode.top:SliceMode.bottom);
                Draw.rect(strip,x+6*Geometry.d4x(side),y+6*Geometry.d4y(side),side*90f);
            }
            float angle=rotation*90f;
            Draw.z(29.8f);
            Draw.rect(motion[blendbits][frame],x,y,8f*blendsclx,8f*blendscly,angle);
            for(int i=0;i<len;i++){
                float forward=ys[i]*8f-4f, across=xs[i]*4f;
                if(blendbits==1 && ys[i]>=.5f){
                    // Vanilla side insertions start at progress .5 on the input edge.
                    float theta=(ys[i]-.5f)*Mathf.pi;
                    forward=4f*(1f-Mathf.cos(theta));
                    across=blendscly*4f*(1f-Mathf.sin(theta));
                }
                float px=x+Angles.trnsx(angle,forward,across);
                float py=y+Angles.trnsy(angle,forward,across);
                Draw.z(29.9f+.01f*(px/Vars.world.unitWidth()+py/Vars.world.unitHeight()));
                Draw.rect(ids[i].fullIcon,px,py,5f,5f);
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            if(len >= ids.length || cooldown > 0.0001f || (source.block.rotate && source == next)) return false;
            var edge = Edges.getFacingEdge(source.tile, tile);
            if(edge == null) return false;
            int dir = Math.abs(edge.relativeTo(tile.x, tile.y) - rotation);
            if(dir == 0) return len == 0 || ys[0] >= gap;
            if(noSideBlend && !(source.block instanceof Conveyor)) return false;
            return dir % 2 == 1 && (len == 0 || ys[0] >= 0.5f + gap);
        }

        @Override
        public void handleItem(Building source, Item item){
            // A side input is admitted only when the entire first half is free.
            mid = 0;
            super.handleItem(source, item);
            minitem = ys[0];
            cooldown = 60f / displayedSpeed + Math.min(0f, cooldown);
        }

        @Override
        public void updateTile(){
            float dt = edelta();
            // Carry fractional ticks for alternating 8/7-tick admissions, without banking idle time.
            cooldown = cooldown > 0f ? cooldown - dt : 0f;
            if(len == 0){
                minitem = 1f;
                clogHeat = 0f;
                if(cooldown <= 0f) sleep();
                return;
            }

            float move = speed * dt;
            float limit = aligned ? 1f - Math.max(0f, gap - nextc.minitem) : 1f;
            for(int i = len - 1; i >= 0; i--){
                xs[i] = Mathf.approach(xs[i], 0f, move * 2f);
                ys[i] = Math.max(ys[i], Math.min(ys[i] + move, limit));
                if(i == len - 1 && dt > 0f && ys[i] >= 1f && pass(ids[i])){
                    if(aligned) nextc.xs[nextc.lastInserted] = xs[i];
                    items.remove(ids[i], 1);
                    len--;
                    limit = 1f - gap;
                }else{
                    limit = ys[i] - gap;
                }
            }
            minitem = len == 0 ? 1f : ys[0];
            clogHeat = minitem < gap ? Mathf.lerpDelta(clogHeat, 1f, 0.02f) : 0f;
            noSleep();
        }
    }
}
