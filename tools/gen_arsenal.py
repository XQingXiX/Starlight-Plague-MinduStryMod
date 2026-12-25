"""Editable turret sprites. Coordinates are half-world units about the turntable."""
from gen_block_sprites import save, plate, poly, box, ring, chassis, bearing, repeat, turret_shell, crystal, turn
import json
from pathlib import Path
ink,dark,mid,lit,silver,blue,ice,gold,sun,white='404151 606275 7b8093 a0a8b6 c6d0da 477fcc 89dbff e79250 ffdb78 ffffff'.split()

def pair(a):
    return a+'<g transform="scale(-1 1)">'+a+'</g>'

def at(x,y,a):
    return f'<g transform="translate({x} {y})">'+a+'</g>'

def armor(x,y,w,h,t):
    return plate(x,y,w,h,t,(silver,lit,mid))

def wing(x,y,w,h,sweep,c):
    return at(x,y, poly(dark,0,0,w,sweep,w,sweep+h,w-4,sweep+h+2,0,h)+
        poly(lit,0,0,w,sweep,w,sweep+h-5,0,h-3)+poly(silver,0,0,w,sweep,w,sweep+3,0,3)+
        poly(mid,2,6,w-2,sweep+5,w-2,sweep+h-6,2,h-4)+
        poly(c,2,6,w-2,sweep+5,w-2,sweep+8,2,9))

def tube(x,y,w,h,c):
    return at(x,y,box(dark,-w/2,0,w,h,1)+box(lit,-w/2+1,0,w*.45,h,1)+
        box(ink,-w/2-1,0,w+2,5,1)+box(mid,-w/2,1,w,3,1)+box(c,-w/2+1,3,w-2,1.6)+
        box(mid,-w/2-1,h*.6,w+2,h*.4,2)+box(silver,-w/2,h*.6,w*.5,h*.35,1))

def pod(x,y,w,h,n,c):
    a=armor(x,y,w,h,3)+box(dark,x+2,y+2,w-4,h-4,2)
    for k in range(n):
        yy=y+3+k*(h-6)/n
        a+=box(ink,x+3,yy,w-6,(h-6)/n-1,1)+box(c,x+4,yy+1,w-8,(h-6)/n-3,1)
    return a

def hub(r,c,star=False):
    gem=crystal if star else lambda col,a,b:ring(col,a)
    return ring(mid,r+2)+ring(ink,r)+gem(blue if c==ice else gold,r-1,(r-1)/2)+gem(c,r-3,(r-3)/2)+gem(white,(r-3)*.45,(r-3)*.2)

def vents(x,y,n):
    return ''.join(box(dark,x,y+i*4,6,2,1) for i in range(n))

def shrike():
    # Single guided dart on a rail, flanked by swept stabilisers and paired magazines.
    vane=(poly(dark,3,-10,7,-7,14,4,14,12,8,9,4,14,2,9)
        +poly(mid,4,-8,8,-6,14,4,14,9,8,5,4,10)
        +poly(lit,4,-10,8,-7,14,4,9,1,5,-3)
        +poly(silver,5,-9,8,-7,14,4,11,1)
        +poly(blue,6,-3,12,3,12,6,6,1)
        +poly(ice,7,-2,10,1,10,3,7,0)
        +poly(lit,4,3,9,6,5,12,3,10)
        +poly(ink,4,5,7,7,5,10,4,9)
        +poly(gold,7,8,10,9,9,11,6,10))
    rail=box(ink,-4,-14,8,27,2)+pair(box(mid,2,-14,2,16,1)+box(silver,2,-13,1,10))
    dart=(poly(lit,0,-18,2,-14,2,-8,4,-4,4,-1,0,-3,-4,-1,-4,-4,-2,-8,-2,-14)
        +poly(silver,0,-18,0,-4,-2,-8,-2,-14)
        +poly(sun,0,-18,2,-14,2,-12,-2,-12,-2,-14)
        +box(gold,-2,-12,4,2)+box(ice,-1,-8,2,4))
    breech=pair(poly(mid,0,1,5,-2,5,7,0,13)+poly(lit,0,1,5,-2,5,2,0,6)
        +poly(silver,0,1,5,-2,5,0,0,3)+poly(dark,0,6,4,3,4,7,0,11)
        +poly(sun,0,6,3,4,3,6,0,9))
    return pair(vane)+rail+dart+breech

def arclet():
    # Two open induction jaws close around the central emitter at y=-14.
    jaw=(poly(dark,2,0,8,-6,8,-9,4,-13,5,-16,11,-12,14,-5,13,3,8,9,4,6)
        +poly(mid,5,-16,11,-12,14,-5,11,-1,8,-4,8,-9,4,-13)
        +poly(silver,5,-16,11,-12,12,-9,8,-11,4,-13)
        +poly(blue,4,-13,8,-11,10,-7,8,-3,5,-2,7,-8)
        +poly(ice,4,-13,7,-11,8,-7,6,-5,6,-9)
        +poly(lit,9,-3,14,-6,14,1,9,6,5,4)
        +poly(silver,9,-3,14,-6,14,-3,9,0))
    for y in (-1,3):
        jaw+=poly(dark,8,y+3,14,y,14,y+2,8,y+5)
    cap=pair(poly(dark,0,-4,9,1,8,10,4,13,0,13)
        +poly(mid,0,0,8,3,7,9,0,12)
        +poly(lit,0,6,8,2,7,6,0,10)
        +poly(blue,0,8,7,4,6,7,0,11)
        +poly(sun,5,7,7,6,7,9,5,10))
    coil=ring(ink,6)+ring(blue,4.8)+ring(ice,3.3)+crystal(white,3,1)
    return pair(jaw)+cap+box(blue,-1.6,-12,3.2,12,1)+poly(ice,0,-14,2,-10,0,-5,-2,-10)+coil


def head(name):
    if name=='grit':
        return tube(0,-9,5,10,sun)+box(mid,-5,-2,10,8,2)+pair(box(lit,3,-3,3,7,1))+box(sun,-2,0,4,4,1)
    if name=='shrike':
        return shrike()
    if name=='crag':
        return pair(armor(6,-7,7,17,2)+vents(6,0,2))+at(0,-2,ring(mid,11)+ring(silver,9)+ring(dark,7)+ring(ink,5)+ring(gold,3))+box(sun,-4,8,8,3,1)
    if name=='arclet':
        return arclet()
    if name=='rime':
        return tube(0,-17,7,18,ice)+pair(wing(3,-8,11,13,5,ice)+box(blue,6,4,4,7,1))+ring(dark,6)+repeat(box(ice,-1,-6,2,6),6)+ring(white,2)
    if name=='splitter':
        return pair(tube(4,-34,6,34,sun)+wing(7,-13,12,23,7,blue)+vents(11,7,3))+armor(-8,-11,16,29,5)+box(ink,-4,-14,8,25,3)+box(sun,-2,-32,4,33,1)+at(0,7,hub(6,sun,True))
    if name=='skyveil':
        return ring(dark,16)+pair(turn(pod(7,-17,13,27,3,ice)+box(mid,8,10,10,6,2),6))+tube(0,-22,9,22,sun)+armor(-6,-7,12,24,3)+hub(6,ice)
    if name=='meltwave':
        return pair(armor(8,-8,12,24,4)+box(dark,10,-5,8,16,2)+box(gold,12,-3,4,12,1))+tube(0,-20,17,27,sun)+pair(poly(mid,5,-19,13,-22,11,-9,5,-5))+ring(dark,11)+repeat(box(gold,-2,-10,4,6,1),8)+hub(6,sun)
    if name=='daybreak':
        rails=tube(7,-60,10,64,sun)+box(blue,1,-56,3,53)
        for y in (-45,-37,-29,-21):
            rails+=poly(mid,9,y,16,y+4,16,y+9,9,y+5)+poly(silver,9,y,16,y+4,16,y+6,9,y+2)
        return pair(rails+wing(11,-22,21,29,22,ice)+wing(12,-7,16,18,20,gold)+vents(18,9,4))+armor(-13,-14,26,43,7)+box(dark,-9,-17,18,38,5)+box(sun,-2,-51,4,52)+hub(11,sun,True)
    if name=='cascade':
        return ring(dark,31)+pair(armor(13,-18,20,39,6)+vents(25,5,3)+wing(8,10,17,14,6,gold))+''.join(at(x,y,ring(mid,10)+ring(silver,8)+ring(dark,6)+ring(ink,5)+ring(gold,3)) for x in [-20,0,20] for y in [-18,2])+at(0,19,hub(7,sun))
    if name=='arbalest':
        return ring(dark,22)+pair(wing(8,-7,19,18,13,blue)+tube(7,-32,9,32,ice)+tube(19,-23,9,31,sun)+pod(12,-7,12,21,2,ice))+armor(-9,-12,18,34,6)+at(0,4,hub(8,ice,True))+poly(sun,0,20,-7,12,0,15,7,12)
    if name=='fluxstorm':
        coils=poly(mid,7,-12,12,-28,18,-25,26,-10,24,8,16,17,12,10,18,-5,14,-14)+poly(silver,7,-12,12,-28,18,-25,14,-23,11,-11)
        for j in range(4):
            coils+=turn(box(dark,14,-15+j*6,11,5,1)+box(ice,16,-15+j*6,7,3,1),-12)
        return ring(dark,18)+pair(coils+wing(5,8,14,14,5,blue))+ring(lit,14)+ring(ink,12)+repeat(box(blue,-2,-12,4,5,1),8)+hub(8,ice,True)
    if name=='sundrop':
        fins=wing(15,-26,22,34,15,gold)+wing(17,-7,23,24,10,blue)+wing(13,6,18,21,11,sun)+vents(24,15,3)
        return ring(dark,35)+pair(fins)+at(0,-5,ring(mid,30)+ring(silver,27)+ring(dark,24)+ring(ink,21)+repeat(box(gold,-2,-24,4,8,1),12)+ring(dark,17)+repeat(turn(box(mid,-4,-19,8,12,2),22.5),8)+hub(14,sun,True))+at(0,28,armor(-12,-7,24,14,4)+box(dark,-8,-4,16,8,2)+box(ice,-6,-2,12,4,1))

for name in 'grit shrike crag arclet rime splitter skyveil meltwave daybreak cascade arbalest fluxstorm sundrop'.split():
    cfg=json.loads((Path(__file__).resolve().parents[1]/'content/blocks'/(name+'.json')).read_text())
    r=cfg['size']*8
    base=chassis(r)
    if r>8:
        t=r*.49
        base+=repeat(armor(-r+2,-r+2,t,t,2)+box(dark,-r+4,-r+4,t*.48,t*.48,1)+box(mid,-r+5,-r+5,t*.48-2,t*.48-2,1))
    base+=bearing(r-3,mid)
    if name in ('shrike','arclet'):
        base+=repeat(poly(lit,-14,-11,-11,-14,-6,-14,-14,-6)
            +poly(mid,-14,-8,-8,-14,-5,-14,-14,-5)
            +box(gold if name=='shrike' else blue,-3,-15,6,2,1))
    save(name+'-base',r,base)
    radius=max(r+4,2*cfg['shootY']+5)
    art=head(name)
    save(name,radius,turret_shell(art))
    import re
    # Retain the transformations of each local emitter.
    mask=re.sub(r'<polygon fill="#(\w+)"[^>]*/>',lambda m:m[0].replace(m[1],white) if m[1] in (ice,sun) else '',art)
    save(name+'-heat',radius,mask)

# Starfall VLS missile, nose up. Tail fins flank the recessed exhaust bell.
missile=pair(poly('303040',0,-22,5,-14,5,5,9,12,9,20,4,17,4,22,0,22)
    +poly(mid,4,7,8,13,8,18,4,15)+poly(gold,5,10,8,14,8,16,5,14))
missile+=box(ink,-4,-13,8,32,1)+box(mid,-3,-12,6,28)+box(silver,-3,-12,4,25)
missile+=box(white,-3,-11,1,20)+poly(gold,-4,-13,0,-20,4,-13,4,-10,-4,-10)
missile+=poly(sun,-4,-13,0,-20,0,-11,-4,-11)+box(dark,-4,-6,8,3)
missile+=box(ice,-3,-5,4,1)+box(dark,-4,9,8,2)+box(gold,-3,12,6,3)+box(sun,-3,19,6,2)
save('cascade-missile',24,missile,96,40)
