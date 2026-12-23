"""Organic growths and the pyrite containment mesh."""
from gen_block_sprites import save, box, ring, repeat, poly, turn

ink, root, flesh, ridge, pink, pearl = '201932 392142 573561 87537b d374a3 ffd1cf'.split()
from math import pi, sin, cos
from random import Random

deep,vein,ice,red,amber,light='23415c 218998 40e5df bc4450 ff8145 ffd083'.split()

def shape(c,points):
    return poly(c,*(round(v,2) for p in points for v in p))

def cell(x,y,r,c,n=8):
    a=rng.random()
    return shape(c,[(x+d*cos(a+i*2*pi/n),y+d*sin(a+i*2*pi/n))
                    for i in range(n) for d in [r*rng.uniform(.85,1.14)]])

def bud(x,y,r):
    return (cell(x,y,r,ink)+cell(x,y,r*.83,red)+cell(x,y-.09*r,r*.58,amber,6)
            +cell(x-r*.17,y-r*.26,r*.26,light,5))

def branch(a,b,w):
    x,y=a
    dx,dy=b[0]-x,b[1]-y
    d=(dx*dx+dy*dy)**.5
    def p(t,h):
        return x+dx*t-dy*h*w/d,y+dy*t+dx*h*w/d
    bend=rng.uniform(-.9,.9)
    art=''
    for c,k in [(deep,1.45),(vein,1)]:
        art+=shape(c,[p(0,-k),p(.5,bend-.66*k),b,p(.5,bend+.66*k),p(0,k)])
    return art+shape(ice,[p(.14,-.54),p(.5,bend-.58),p(.91,bend*.18),p(.5,bend+.06)])

for tier,size in enumerate((3,3,5,7,9),1):
    rng=Random(271+tier)
    # A folded skin with small spore pockets between the main vascular trunks.
    edge=[]
    for side in range(4):
        for i in range(4*size):
            x,y=-48+24*i/size,-48+rng.uniform(24,56)/size
            for _ in range(side): x,y=-y,x
            edge.append((x,y))
    body=shape(flesh,edge)
    for i in range(size*size*2):
        limit=46-32/size
        x,y=rng.uniform(-limit,limit),rng.uniform(-limit,limit)
        r=rng.uniform(9,24)/size
        body+=cell(x,y,r,root,6)+cell(x,y-r*.3,r*.72,ridge,6)
        if i%3==0: body+=cell(x,y,r*.34,amber,5)
    membrane,body=body,""
    hub=13+tier
    body+=cell(0,0,hub*1.65,ink,15)+cell(0,0,hub*1.5,deep,13)
    sacs=''
    count=5+tier*2
    for i in range(count):
        a=(i+rng.uniform(-.21,.21))*2*pi/count
        def point(t,offset=0):
            u,v=cos(a+offset),sin(a+offset)
            k=t*47/max(abs(u),abs(v))
            return u*k,v*k
        joint=point(rng.uniform(.5,.64),.16)
        tip=point(1)
        w=5.2-tier*.42
        body+=branch((0,0),joint,w*1.65)+branch(joint,tip,w)
        body+=branch(joint,point(.96,.39),w*.72)
        body+=branch(point(.32,.12),point(.82,-.19),w*.9)
        if i%2==0 or tier>2:
            x,y=point(rng.uniform(.62,.8),.22)
            r=rng.uniform(.79,1.06)*(8-tier*.59)
            sacs+=cell(x,y,r*1.45,deep)+cell(x,y,r*1.23,vein)+bud(x,y,r)
            if tier>=3: sacs+=bud(x+r,y+r*.6,r*.5)
    body+=sacs
    # Interleaving chitin plates cup the central brood sac.
    for i in range(5+tier):
        plate=poly(ink,-4,-12,-12,-19,-7,-29,-5,-23,6,-18,8,-10)
        plate+=poly(vein,-3,-13,-10,-19,-7,-26,-6,-21,5,-17,6,-11)
        plate+=poly(ice,-7,-25,-5,-20,4,-17,-5,-18,-8,-20)
        body+=turn(plate,360*i/(5+tier)+tier*14)
    body+=cell(0,0,15,ink,12)+cell(0,0,13,red,11)
    heart=cell(0,0,10,amber,9)+cell(-1,-1,6,light,7)
    for i in range(tier):
        a=2*pi*i/tier+.6
        heart+=cell(8*cos(a),8*sin(a),1.6,light,5)
    name='blight-factory-t'+str(tier)
    save(name,48,membrane+body+heart,size*32)
    save(name+"-veins",48,body,size*32)
    save(name+'-heart',16,heart,size*12)
bud=ring(root,14)+ring(flesh,12)
bud+=repeat(poly(ink,-6,-5,-5,-14,3,-8,6,-3,1,1)+poly(ridge,-4,-12,3,-6,2,-2,-3,-6),5)
save('blight-node',16,bud+ring(ink,8)+ring(pink,6)+ring(pearl,3),32)
mesh=box('333747',-16,-16,32,32,3)+box('616477',-13,-13,26,26)
for x in (-8,0,8):
    mesh+=box('292a36',x-3,-12,6,24)
mesh+=repeat(box('8c94a6',-11,-16,22,4)+box('dbac60',-5,-16,10,3)+box('ffdf88',-13,-13,5,5,1))
mesh+=repeat(poly('939aac',-12,-10,-10,-12,0,-2,0,2))
save('interception-net',16,mesh+ring('414659',7)+ring('eac468',5)+ring('fff0a7',3),32)

from wall_masks import wall_masks
for index,mask in enumerate(wall_masks):
    tile=box('333747',-16,-16,32,32)+box('616477',-14,-14,28,28,3)
    for side in range(4):
        east,north,corner=(mask & (1<<((side*2+bit)%8)) for bit in (0,2,1))
        # Artwork coordinates run downward, whereas world coordinates run upward.
        art=''
        if east:
            art+=box('616477',9,-14,7,28)
            art+=box('404354',0,-9,16,18)+box('292a36',0,-6,16,12)
            art+=box('b57b42',0,-3,16,6)+box('ffdb83',0,-1.5,16,3)
        else:
            art+=box('8c94a6',11,-16,5,32)+box('b9bfca',13,-16,2,32)
            art+=box('44485b',8,-6,3,12)+box('dbac60',10,-4,3,8)
        tile+=turn(art,-90*side)
    for side in range(4):
        a,b,c=(mask & (1<<((side*2+bit)%8)) for bit in (0,2,1))
        if a and b:
            art=box('616477',9,-16,7,7) if c else poly('8c94a6',9,-16,16,-16,16,-9)
        elif a or b:
            art=box('8c94a6',11,-16,5,5)+box('b9bfca',11,-15,5,2) if a else box('8c94a6',11,-16,5,5)+box('b9bfca',13,-16,2,5)
        else:
            art=poly('414659',9,-16,16,-16,16,-9)+box('ffdf88',10,-13,3,3)
        tile+=turn(art,-90*side)
    if mask not in (17,68):
        tile+=ring('333747',7)+ring('dbac60',5)+ring('fff0a7',3)
    save('interception-net-'+str(index),16,tile if mask else mesh+ring('414659',7)+ring('eac468',5)+ring('fff0a7',3),32)
