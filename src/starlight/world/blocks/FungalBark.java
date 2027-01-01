package starlight.world.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;

/** Shared by the core tendrils and the strands following the conveyor network. */
final class FungalBark{
    static final Color ink=Color.valueOf("130f20"), shadow=Color.valueOf("261932"),
        ridge=Color.valueOf("442951"), blue=Color.valueOf("609eff"), gold=Color.valueOf("ffbd42");
    private static final Color cobalt=Color.valueOf("33378c"), amber=Color.valueOf("ac4930"),
        frost=Color.valueOf("b5eaff"), lemon=Color.valueOf("fff299");

    // Triangulate across the elbow. A diagonal between the tips cuts across the bark on bends.
    static void split(float x,float y,float mx,float my,float ex,float ey,float width,boolean warm){
        if(width<=.001f)return;
        float dx=ex-x,dy=ey-y;
        float inv=width/Math.max(.001f,Mathf.len(dx,dy));
        float nx=-dy*inv,ny=dx*inv;
        Draw.color(warm?amber:cobalt);
        Fill.quad(mx-nx,my-ny,ex,ey,mx+nx,my+ny,x,y);
        Draw.color(warm?gold:blue);
        Fill.quad(mx-nx*.55f,my-ny*.55f,ex,ey,mx+nx*.64f,my+ny*.64f,x,y);
        Draw.color(warm?lemon:frost);
        Fill.tri(x,y,mx-nx*.24f,my-ny*.24f,mx+nx*.36f,my+ny*.36f);
        Draw.color();
    }

    static void twig(float x,float y,float mx,float my,float ex,float ey,float w){
        float dx=ex-x,dy=ey-y;
        float inv=w/Math.max(.001f,Mathf.len(dx,dy));
        float nx=-dy*inv,ny=dx*inv;
        for(int i=0;i<2;i++){
            float k=i==0?1f:.54f;
            Draw.color(i==0?ink:ridge);
            float u=nx*k,v=ny*k;
            Fill.quad(x+u,y+v,x-u,y-v,mx-u*.55f,my-v*.55f,mx+u*.55f,my+v*.55f);
            Fill.tri(mx+u*.55f,my+v*.55f,mx-u*.55f,my-v*.55f,ex,ey);
        }
        Draw.color();
    }
}
