package starlight.planet;

import java.util.Random;

/** Seed-local 3D gradient noise. Never change Arc's process-wide noise tables. */
final class Perlin{
    private final int[] p = new int[512];

    Perlin(long seed){
        Random random = new Random(seed);
        for(int i=0; i<256; i++) p[i] = i;
        for(int i=255; i>0; i--){
            int j = random.nextInt(i+1), value = p[j];
            p[j] = p[i];
            p[i] = value;
        }
        System.arraycopy(p, 0, p, 256, 256);
    }

    private static float fade(float t){
        return t*t*t*(t*(6*t-15)+10);
    }

    private static float mix(float a, float b, float t){
        return a + (b-a)*t;
    }

    private static float grad(int hash, float x, float y, float z){
        int h = hash & 15;
        float u = h < 8 ? x : y, v = h < 4 ? y : h == 12 || h == 14 ? x : z;
        return ((h&1)==0 ? u : -u) + ((h&2)==0 ? v : -v);
    }

    float sample(float x, float y, float z){
        int ix=(int)Math.floor(x), iy=(int)Math.floor(y), iz=(int)Math.floor(z);
        x-=ix; y-=iy; z-=iz;
        int a=p[ix&255]+(iy&255), b=p[(ix&255)+1]+(iy&255);
        int aa=p[a]+(iz&255), ab=p[a+1]+(iz&255), ba=p[b]+(iz&255), bb=p[b+1]+(iz&255);
        float u=fade(x), v=fade(y);
        return mix(
            mix(mix(grad(p[aa],x,y,z), grad(p[ba],x-1,y,z),u),
                mix(grad(p[ab],x,y-1,z), grad(p[bb],x-1,y-1,z),u),v),
            mix(mix(grad(p[aa+1],x,y,z-1), grad(p[ba+1],x-1,y,z-1),u),
                mix(grad(p[ab+1],x,y-1,z-1), grad(p[bb+1],x-1,y-1,z-1),u),v),fade(z));
    }

    float field(float x,float y,float z){
        return sample(x,y,z) + .50f*sample(x*2,y*2,z*2) + .25f*sample(x*4,y*4,z*4)
            + .125f*sample(x*8,y*8,z*8);
    }
}
