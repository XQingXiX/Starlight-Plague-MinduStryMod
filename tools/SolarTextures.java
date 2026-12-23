import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import static java.lang.Math.*;

/** Offline grayscale masks and stellar photosphere. Run java tools/SolarTextures.java from the project root. */
class SolarTextures {
    static double hash(int x, int y){
        int v = x*17431 + y*92777;
        v = (v ^ (v >>> 16))*0x7feb352d;
        v = (v ^ (v >>> 15))*0x846ca68b;
        return ((v ^ (v >>> 16)) & 65535)/65535.0;
    }
    static double smooth(double t){
        t = max(0, min(1,t));
        return t*t*(3-2*t);
    }
    static double mix(double a,double b,double t){return a+(b-a)*t;}
    static double noise(double x,double y){
        int i=(int)floor(x), j=(int)floor(y);
        double u=smooth(x-i), v=smooth(y-j);
        return mix(mix(hash(i,j),hash(i+1,j),u),mix(hash(i,j+1),hash(i+1,j+1),u),v);
    }
    static double fbm(double x,double y){
        double f=0,amp=.48;
        for(int i=0;i<6;i++){
            f+=amp*noise(x,y);
            double a=x*1.72-y*1.03+17;
            y=y*1.72+x*1.03+31;
            x=a;
            amp*=.53;
        }
        return f;
    }
    static int channel(double v){return (int)round(max(0,min(1,v))*255);}
    static int rgba(double r,double g,double b,double a){
        return channel(a)<<24 | channel(r)<<16 | channel(g)<<8 | channel(b);
    }
    static int mask(double a){return rgba(1,1,1,a);}
    static int pixel(String name,double x,double y){
        double r=hypot(x,y),a=atan2(y,x);
        if(r>=1)return 0;
        if(name.equals("halo"))return mask(pow(1-r,2.6));
        if(name.equals("shock")){
            // Thin luminous leading edge with a broad, inward pressure gradient.
            double d=r-.90;
            return mask(exp(-abs(d)*155)+.55*exp(-abs(d)*(d>0?60:16)));
        }
        if(name.equals("ejecta")){
            // Turbulent shell with radial fingers and bright filament boundaries.
            double ca=cos(a),sa=sin(a);
            double plume=fbm(6*ca+3*r,6*sa-2*r);
            double warp=1.25*(fbm(x*5,y*5)-.5);
            double streak=fbm(14*ca+4*r+warp,14*sa-3*r-warp);
            double u=x*6+fbm(11*x,11*y),v=y*6+fbm(12*y,12*x);
            double gas=fbm(u*2,v*2);
            double edge=.61+.52*(plume-.5)+.23*(streak-.5)+.22*(gas-.5);
            double d=(r-edge);
            double filaments=exp(-abs(gas-.52)*36)+.5*exp(-abs(gas-.39)*55);
            double shell=exp(-abs(d)*(d>0?32:7))*(.18+filaments+.6*streak);
            double rays=pow(streak,4)*1.6*smooth((r-.24)*5)*smooth((.95-r)*3);
            return mask((shell+rays)*smooth((1-r)*12)*smooth((gas+plume-.5)*1.75));
        }
        if(name.equals("nebula")){
            double u=x*cos(r*2.4)-y*sin(r*2.4),v=x*sin(r*2.4)+y*cos(r*2.4);
            double d=r-.69-.042*sin(3*a)-.053*cos(5*a+.5)-.02*sin(9*a)
                -.18*(fbm(4*u,4*v)-.5);
            double wisps=fbm(u*12+4,v*12+3);
            double density=.32+1.6*(fbm(u*5+9,v*5)-.35)+1.4*(wisps-.5);
            return mask(smooth((1-r)*10)*exp(-d*d*65)*density);
        }
        if(name.equals("rim")){
            double plume=fbm(cos(a)*13+r*4,sin(a)*13+r*4);
            double d=(r-.63)/(.05+.25*plume*plume);
            return mask(exp(-abs(d)*1.7)*(.25+plume)*smooth((1-r)*9));
        }
        // Project turbulent granulation onto a sphere with a cooler limb.
        double z=sqrt(1-r*r),u=x/(.65+.35*z),v=y/(.65+.35*z);
        double s=fbm(u*5+18,v*5),t=fbm(v*6-5,u*6);
        double cells=fbm(23*u+6*s,23*v+6*t);
        double gas=fbm(9*u+4*t,9*v+4*s);
        double h=.28*z+.46*gas+.29*cells+.27*(s-.5)+.14*(noise(u*100,v*100)-.5);
        double filaments=exp(-abs(cells-.57)*28)*.21;
        if(name.equals("plasma"))return mask((filaments+max(0,gas-.48))*2*z);
        h+=filaments;
        return rgba(.81+.35*h,.16+.99*h,.015+.84*pow(h,3),smooth((1-r)*125));
    }
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"sun","plasma","rim","halo","nebula","shock","ejecta"}){
            int n=name.equals("ejecta")?640:name.equals("shock")?512:name.equals("halo")?128:name.equals("nebula")?384:256;
            var img=new BufferedImage(n,n,BufferedImage.TYPE_INT_ARGB);
            for(int j=0;j<n;j++)for(int i=0;i<n;i++)
                img.setRGB(i,j,pixel(name,(2*i+1.0)/n-1,(2*j+1.0)/n-1));
            ImageIO.write(img,"png",new File("sprites/solar-"+name+".png"));
        }
    }
}
