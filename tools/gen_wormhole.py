"""Bake the lensed disk, its shearing flow and a separate rotating relay core."""
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, map_coordinates

root=Path(__file__).resolve().parents[1]/'sprites'
size=256
scale=2
n=size*scale
y,x=(np.mgrid[:n,:n]+.5-n/2)*(38/n)
b=np.hypot(x,y)
critical=np.sqrt(27)

def smooth(z):
    z=np.clip(z,0,1)
    return z*z*(3-2*z)

def image(rgb,alpha):
    return Image.fromarray(np.uint8(np.clip(np.dstack([rgb,alpha]),0,1)*255+.5))

def save(name,rgb,alpha):
    image(rgb,alpha).resize((size,size),Image.Resampling.BOX).save(root/f'wormhole-{name}.png')

# Schwarzschild null rays, G=M=c=1. Integrate u=1/r from an observer at infinity.
# Tabulate by impact parameter, then sample where the ray crosses the disk plane.
def rays():
    beta=np.arange(1,28.001,.005)
    u=np.zeros_like(beta)
    v=1/beta
    step=.005
    table=np.zeros((1900,len(beta)),dtype=np.float32)
    for i in range(1,len(table)):
        v+=.5*step*u*(3*u-1)
        u=np.clip(u+step*v,0,.5)
        v+=.5*step*u*(3*u-1)
        table[i]=u
    return table

table=rays()
tilt=np.deg2rad(78)
phi=np.arctan2(np.cos(tilt),y/b*np.sin(tilt))
layers=[]
for order in range(3):
    angle=phi+order*np.pi
    u=map_coordinates(table,[angle/.005,(b-1)/.005],order=1)
    r=1/np.maximum(u,.001)
    radiance=smooth((r-5.8)/.85)*smooth((17-r)/6)*(7/np.maximum(r,6))**1.35
    azimuth=np.arctan2(np.cos(angle)/np.sin(tilt),x/b*np.sin(angle))
    # Doppler asymmetry with compressed contrast for small in-game sizes.
    doppler=1/np.maximum(.5,1+x*np.sin(tilt)/np.maximum(r,6)**1.5)
    light=radiance*doppler**1.42*[1,.68,.4][order]
    layers.append((r,azimuth,light))

def flow(r,a,t):
    # Adjacent orbital bands crossfade between periodic speeds. Inner gas
    # overtakes the outer gas without a discontinuity at the end of the loop.
    speed=np.clip(3*(6/np.maximum(r,6))**1.5,1,3)
    k=np.floor(speed)
    f=smooth(speed-k)
    def clumps(v):
        return (.5+.5*np.sin(2*v+.92*r+.47*np.cos(4*v+2*r)))**3*.62+(.5+.5*np.sin(5*v+2.2*r))**5*.38
    return (1-f)*clumps(a-k*t)+f*clumps(a-(k+1)*t)

# Semi-transparent gas, a thin critical curve and a soft scattering halo.
intensity=np.zeros_like(x)
for r,a,L in layers:
    knots=.82+.15*np.cos(6*r+.8*np.sin(a*3))+.13*np.cos(14*r+np.sin(a+r))+.11*np.cos(27*r)
    intensity+=L*knots
curve=np.exp(-((b-critical)/.092)**2)*(.47-.20*x/b)
intensity+=curve
bloom=gaussian_filter(intensity,3)*.24+gaussian_filter(intensity,12)*.42+gaussian_filter(intensity,25)*.35
inside=smooth((critical+.07-b)/.16)
shadow=smooth((10.7-b)/5.2)
for mode in ('black','white','relay'):
    cold={'black':0.,'white':1.,'relay':smooth(.48+(x+1.55*np.sin(.82*y+.33*x)+.8*np.sin(1.7*b+.6*y))/5)}[mode]
    tint=np.array([1.,.34,.075])+np.asarray(cold)[...,None]*np.array([-.88,.27,.925])
    lum=(intensity*1.62+bloom*.96)[...,None]
    energy=lum*tint+lum**2*.14
    if mode=='white':
        # A luminous interior with a cooler limb, not a uniform clipped white disc.
        energy+=inside[...,None]*(.32+4.5*np.clip(1-(b/critical)**2,0,1)[...,None]**1.18)*np.array([.62,1.16,2.25])
    rgb=1-np.exp(-energy)
    alpha=np.maximum(rgb.max(axis=-1),np.maximum(shadow,1-np.exp(-3.5*intensity-1.1*bloom)))
    if mode=='relay':
        alpha*=1-inside*np.exp(-4*intensity)
        rgb*=(1-inside*np.exp(-4*intensity))[...,None]
    save(mode,rgb/np.maximum(alpha[...,None],.001),alpha)

# A moving, off-centre shear field tears bright gas into unequal curved streams.
# Periodic distortion allows the first and last frames to interpolate seamlessly.
def relay_core():
    side=96
    gy,gx=(np.mgrid[:side*2,:side*2]+.5-side)*1.12/side
    mask=smooth((1.025-np.hypot(gx,gy))/.035)
    atlas=Image.new('RGBA',(8*side,6*side))
    for i in range(48):
        t=2*np.pi*i/48
        u=gx+.12*np.sin(t+2*gy)+.048*np.cos(7*gy+2*t)
        v=gy+.085*np.sin(4*gx-2*t)+.05*np.sin(8*gx+3*gy+t)
        rad=np.hypot(u,v)
        angle=4.6*rad+.65*np.sin(3*u-2*v+t)+.32*np.cos(7*v-t)
        a=u*np.cos(angle)-v*np.sin(angle)
        c=u*np.sin(angle)+v*np.cos(angle)
        field=(.74*np.sin(4.3*a+.85*np.sin(5*c+t))+.47*np.cos(6.7*c-2*a-t)
               +.25*np.sin(11*a+9*c+2*t)+.14*np.cos(19*c-5*a+t)
               +.08*np.sin(27*a+14*c-2*t)-.18)
        glow=smooth(.5+field*1.5)
        rim=np.exp(-(field/.23)**2)
        rgb=(np.array([.005,.003,.021])+glow[...,None]*np.array([.96,.99,.99])
             +rim[...,None]*np.array([.08,.23,.42]))
        tile=image(rgb,mask).resize((side,side),Image.Resampling.BOX)
        atlas.paste(tile,(i%8*side,i//8*side))
    atlas.save(root/'wormhole-duality.png')

relay_core()

# One shared luminous flow map, 48 frames with transparent margins.
sheet=Image.new('RGBA',(8*192,6*144))
for idx in range(48):
    gas=sum(flow(r,a,idx*np.pi/24)*L for r,a,L in layers)
    f=np.clip(1.4*gas+gaussian_filter(gas,3)*.6,0,1)
    tile=image(np.ones((n,n,3)),f).crop((0,n//8,n,7*n//8)).resize((192,144),Image.Resampling.BOX)
    sheet.paste(tile,(idx%8*192,idx//8*144))
sheet.save(root/'wormhole-flow.png')
