"""Build the editable SVG layers. One drawing unit is two texture pixels."""
from pathlib import Path

SVG = Path(__file__).resolve().parents[1] / 'svg'
SVG.mkdir(exist_ok=True)
K,D,S,M,L,H = '292a36 414350 585b6b 777d90 a2a9bc d2dcec'.split()
B,C,I = '397d9b 73d6ef d2fbff'.split()
PYRITE_SHADE, PYRITE_GOLD, PYRITE_LIGHT = 'c09043 eac468 fff0a7'.split()
R,G,Y = 'b76d47 f0ac57 ffe18b'.split()
W = 'ffffff'

def save(name, radius, art, size=None, width=None):
    size = size or 4*radius
    width = width or size
    half = radius * width // size
    (SVG / (name+'.svg')).write_text(
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{size}" '
        f'viewBox="{-half} {-radius} {half*2} {radius*2}" shape-rendering="crispEdges">\n{art}</svg>\n')

def poly(color,*points):
    coords = ' '.join(map(str,points))
    return f'<polygon fill="#{color}" points="{coords}"/>\n'

def box(c,x,y,w,h,cut=0):
    t=cut
    return poly(c,x+t,y,x+w-t,y,x+w,y+t,x+w,y+h-t,x+w-t,y+h,x+t,y+h,x,y+h-t,x,y+t)

def ring(c,r):
    return box(c,-r,-r,2*r,2*r,round(.58*r))

def turn(art,angle):
    return f'<g transform="rotate({angle})">\n{art}</g>\n'

def repeat(art,n=4):
    return ''.join(turn(art,360*i/n) for i in range(n))

def crystal(c,r,w):
    return poly(c,0,-r,w,-w,r,0,w,w,0,r,-w,w,-r,0,-w,-w)

def plate(x,y,w,h,t=2,colors=(L,M,S)):
    a,b,c=colors
    return (box(c,x,y,w,h,t)+poly(a,x,y+t,x+t,y,x+w-t,y,x+w,y+t,x+t,y+h,x,y+h-t)
            +box(b,x+2,y+2,w-4,h-4,max(0,t-1)))

def chassis(r):
    return (plate(-r,-r,r*2,r*2,3,(M,S,D))+box(K,2-r,2-r,2*r-4,2*r-4,4)
            +repeat(box(D,-5,-r,10,4,1)+box(S,-3,-r,6,2)))

def bearing(r,c=C):
    return ring(S,r)+ring(K,r-1)+ring(c,r-3)+ring(D,r-4)

def clamp(r,c):
    return repeat(plate(-5,-r,10,7)+box(D,-3,1-r,6,3,1)+box(c,-2,1-r,4,2))

def rotor(r,c):
    return repeat(poly(M,1,-2,2,-r+2,5,-r+3,4,-3,2,0)+poly(c,2,-r+2,5,-r+3,4,-r+5,2,-r+5))+ring(K,4)+ring(L,3)+ring(c,2)


def turret_shell(art):
    # At two texture pixels per drawing unit the outer half-stroke is 3px.
    return '<g stroke="#565666" stroke-width="3" stroke-linejoin="round">'+art+'</g>'+art

def gemini():
    """Up-facing turret. Each logical unit is two pixels or half a world unit."""
    edge,shade,steel,light='484854 656576 858593 a3a3ad'.split()
    amber,sun,azure,ice='d99d73 f3e979 588acb 84d9ff'.split()
    mount=box('707080',-24,-24,48,48)+poly('afb8c0',-24,-24,24,-24,24,24)
    mount+=box('979ca5',-21,-21,42,42,4)+ring('737481',19)+ring(shade,16)
    mount+=repeat(box('646571',-4,-24,8,4,1)+box('8e919e',-3,-24,6,2))
    save('gemini',24,mount)

    def layer(part,art):
        save('gemini-'+part,43 if part in ('rail','charge') else 38,art)

    # The laser has a narrow split muzzle and a continuous luminous channel.
    rail=box(shade,-13.5,-39.5,9,41,1)
    rail+=poly(shade,-13,-38,-12,-39,-9,-39,-9,1,-13,1)
    rail+=poly(steel,-9,-39,-6,-39,-5,-38,-5,1,-9,1)
    rail+=box(edge,-10,-39.5,2,32)
    rail+=box(shade,-14.5,-23.5,11,24,2)
    rail+=poly(shade,-14,-21,-12,-23,-9,-23,-9,0,-14,0)
    rail+=poly(steel,-9,-23,-6,-23,-4,-21,-4,0,-9,0)
    for y in (-33,-18):
        rail+=poly(amber,-13,y,-9,y-4,-9,y,-13,y+4)
        rail+=poly(sun,-9,y-4,-5,y,-5,y+4,-9,y)
    rail+=box(edge,-11,-26,4,22,1)
    channel=box(sun,-10,-37,2,31)
    layer('rail',turret_shell(rail+channel))
    layer('charge',channel.replace(sun,W))

    # The short launcher has a broad collar around a recessed bore.
    pod=box(shade,3.5,-20.5,11,21,2)
    pod+=poly(shade,4,-18,6,-20,9,-20,9,0,4,0)
    pod+=poly(steel,9,-20,12,-20,14,-18,14,0,9,0)
    pod+=box(edge,7,-20.5,4,8,1)
    bore=box(ice,8,-20,2,5,1)
    pod+=poly(azure,4,-18,9,-13,9,-10,4,-15)
    pod+=poly(ice,9,-13,14,-18,14,-15,9,-10)
    layer('pod',turret_shell(pod+bore))
    layer('flash',bore.replace(ice,W))

    # Paired swept wings frame the central star. Keep both slides clear.
    def mirror(art):
        return '<g transform="scale(-1 1)">'+art+'</g>'
    hull=box(edge,-5,-8,10,21,2)
    for left,face,lit,accent in [(True,shade,steel,amber),(False,steel,light,ice)]:
        wing=poly(face,2,-3,8,-9,12,-9,19,-2,19,9,14,14,14,19,6,11,2,14)
        wing+=poly(lit,11,-9,12,-9,19,-2,19,1,11,-7)
        wing+=poly(edge,6,-6,9,-9,9,-2,16,5,16,9,6,-1)
        wing+=poly(accent,3,0,14,11,14,16,3,5)
        wing+=poly(accent,14,-4,19,1,19,6,14,1)
        hull+=mirror(wing) if left else wing
    hull+=poly(edge,0,-10,5,-5,5,14,0,18,-5,14,-5,-5)
    hull+=poly(shade,0,-9,0,17,-4,13,-4,-5)
    hull+=poly(steel,0,-9,4,-5,4,13,0,17)
    hull+=poly(edge,0,-5,3,1,6,4,3,7,0,13,-3,7,-6,4,-3,1)
    hull+=poly(sun,0,-2,0,10,-1,6,-4,4,-1,2)
    hull+=poly(ice,0,-2,1,2,4,4,1,6,0,10)
    layer('hull',turret_shell(hull))


def kuiper():
    """Three identical slides, aligned with ShootAlternate and shootY."""
    name='star-turret'
    edge,shade,steel,lit='484854 656576 858593 a0a0ad'.split()
    bronze,gold='d99d73 f3e979'.split()

    # Keep the muzzle at -40 and leave a gap even between the thick collars.
    tube=box(shade,-1.5,-38,3,40,1)
    tube+=box(shade,-1.5,-36,1.5,34)+box(steel,0,-36,1.5,34)
    tube+=box(shade,-2.5,-38.5,5,8,1)
    tube+=poly(shade,-2,-37,-1,-38,0,-38,0,-31,-2,-33)
    tube+=poly(steel,0,-38,1,-38,2,-37,2,-33,0,-31)
    tube+=box(shade,-2.5,-22.5,5,23,1)
    tube+=poly(shade,-2,-21,0,-23,0,0,-2,0)
    tube+=poly(steel,0,-23,2,-21,2,0,0,0)
    band=poly(bronze,-2,-19,0,-21,0,-16,-2,-14)
    band+=poly(gold,0,-21,2,-19,2,-14,0,-16)
    tube+=band
    heat=box(W,-2,-38,4,5,1)+band.replace(bronze,W).replace(gold,W)
    tube=turret_shell(tube)
    save(name+'-barrel',42,tube)
    save(name+'-barrel-heat',42,heat)

    def mirror(art):
        return '<g transform="scale(-1 1)">'+art+'</g>'

    # Three guide slots between the swept side plates.
    head=box(edge,-13,-7,26,17,2)
    for left,metal,trim,accent in [(True,shade,steel,bronze),(False,steel,lit,gold)]:
        wing=poly(metal,2,-6,13,-6,16,-9,19,-6,19,8,15,12,15,17,
                  13,19,5,11,2,14)
        wing+=poly(trim,16,-9,19,-6,19,-2,16,-5,13,-2,13,-6)
        wing+=poly(edge,12,-7,14,-9,14,1,7,8,7,4,12,-1)
        wing+=poly(accent,7,9,19,-3,19,3,7,15)
        wing+=poly(edge,6,15,15,6,15,9,8,16)
        wing+=poly(accent,11,13,15,9,15,12,13,15)
        head+=mirror(wing) if left else wing
    for x in (-10,0,10):
        head+=box(edge,x-2.5,-7.5,5,8,1)
        head+=poly(shade,x-1.5,-7,x,-7,x,-2,x-1.5,-3)
        head+=poly(steel,x,-7,x+1.5,-7,x+1.5,-3,x,-2)
    head+=poly(edge,0,-2,7,5,7,12,0,19,-7,12,-7,5)
    head+=poly(shade,0,-1,0,18,-6,12,-6,5)
    head+=poly(steel,0,-1,6,5,6,12,0,18)
    head+=poly(edge,0,1,6,7,6,11,0,17,-6,11,-6,7)
    core=poly(bronze,0,4,0,14,-2,11,-5,9,-2,7)
    core+=poly(gold,0,4,2,7,5,9,2,11,0,14)
    head=turret_shell(head+core)
    save(name,42,head)
    save(name+'-heat',42,core.replace(bronze,W).replace(gold,W))
    rails=''.join(f'<g transform="translate({x} 0)">{tube}</g>' for x in (-10,0,10))
    save(name+'-preview',42,rails+head)

def power_blocks():
    # Four coolant manifolds surround two counter-rotating magnetic rings.
    name='corona-generator'
    corner=plate(-48,-48,31,31,6)+plate(-45,-45,23,23,5,(H,L,M))
    corner+=box(D,-42,-42,17,17,4)+box(K,-39,-39,13,13,3)
    corner+=box(B,-37,-37,9,9,2)+box(C,-36,-36,7,7,2)+box(I,-35,-35,4,4,1)
    corner+=box(D,-23,-46,8,14,2)+''.join(box(L,-22,y,6,2) for y in (-44,-40,-36))
    corner+=box(D,-46,-23,14,8,2)+''.join(box(L,x,-22,2,6) for x in (-44,-40,-36))
    coil=plate(-14,-48,28,19,4)+box(D,-11,-46,22,14,3)
    coil+=box(K,-8,-44,16,11,2)+box(R,-6,-42,12,8,2)
    coil+=''.join(box(Y,x,-41,2,6) for x in (-4,0,4))
    hub=chassis(48)+repeat(corner)+bearing(38,B)+repeat(coil)
    hub+=ring(M,32)+ring(K,30)+ring(D,27)+ring(K,22)+ring(R,16)+ring(D,14)
    hub+=repeat(poly(R,-3,-10,0,-15,3,-10,2,-7,-2,-7),8)
    hub+=ring(K,10)+ring('202135',8)+crystal(D,5,1)
    shard=poly(K,-13,-4,-6,-13,5,-11,13,-5,10,7,3,13,-9,9)
    shard+=poly('66618d',-11,-4,-6,-11,5,-9,11,-4,8,6,3,11,-8,8)
    shard+=poly('bdb5ff',-11,-4,-6,-11,5,-9,0,-6,-6,-5,-8,8)
    shard+=poly('45405f',0,-6,11,-4,3,11,-5,6,-6,-5)
    shard+=poly('938bd3',11,-4,8,6,3,11,4,4)
    shard+=poly('827bb1',-6,-5,0,-6,6,-3,1,3,-5,6)
    shard+=poly('a49cdd',-6,-5,0,-6,6,-3,-2,-1)
    shard+=poly('d3ceff',-6,-5,0,-6,2,-5,-5,-3)
    save('stellar-remnant',16,shard)
    # Lower loading hatch masks the tray as it travels under the casing.
    hatch=box(K,-13,32,26,16,2)+plate(-13,34,26,14,2)
    hatch+=box(D,-10,35,20,10,2)+box(K,-8,36,16,7,1)
    hatch+=''.join(box(Y,x,37,2,5) for x in (-5,-1,3))
    hatch+=box(L,-11,33,22,1)
    save(name,48,hub+hatch)
    save(name+'-hatch',48,hatch)
    tray=box(K,-11,-6,22,12,2)+plate(-10,-5,20,10,2)
    tray+=box(D,-7,-4,14,8,2)+box(K,-5,-3,10,6,1)
    for x in (-9,7):
        tray+=box(B,x,-3,2,6)+box(C,x,-2,2,4)
    save(name+'-tray',12,tray)
    rail=box(K,-8,0,16,32)+box(S,-7,0,14,32)+box(D,-4,0,8,32)
    rail+=box(L,-7,0,2,32)+box(M,5,0,2,32)
    rail+=''.join(box(M,-3,y,6,1) for y in range(2,32,4))
    save(name+'-rail',16,'<g transform="translate(0 -16)">'+rail+'</g>')
    vane=poly(S,-11,-27,-6,-30,7,-30,11,-26,7,-22,-7,-22)
    vane+=poly(L,-10,-27,-6,-30,7,-30,4,-27)+box(M,-6,-27,13,4,1)
    vane+=box(B,-5,-26,10,3)+box(C,-3,-26,7,2)
    save(name+'-rotor',48,repeat(vane,8))
    save(name+'-inner',48,repeat(poly(R,-7,-20,3,-21,7,-18,-3,-16)
         +poly(Y,-7,-20,3,-21,5,-20,-4,-18),12))
    save(name+'-glow',48,''.join(turn(box(W,-5,-41,11,6,1),a) for a in (0,90,270)))
    bolt=poly(Y,1,-7,-6,1,-1,1,-2,7,6,-2,1,-2)
    post=plate(-5,-16,10,8,2,(H,L,M))+box(D,-3,-15,6,6,1)+box(C,-2,-14,4,4,1)
    save('star-power-node',16,chassis(16)+repeat(plate(-15,-15,10,10,2)
         +box(D,-13,-13,6,6,1)+box(Y,-12,-12,4,4,1))+repeat(post)
         +ring(K,11)+ring(L,10)+ring(B,8)+ring(D,7)+bolt)

def projectors():
    # Corner armor shares the same light direction on both chassis.
    def armor(r,span):
        a=box(D,-r,-r,r*2,r*2)
        for i,(lit,face) in enumerate([(L,M),(H,L),(L,M),(M,S)]):
            x=-r
            y=x+span
            p=poly(face,x,x,y,x,y,x+4,x+4,y,x,y)
            p+=poly(lit,x,x,y,x,y,x+2,x+2,x+2,x+2,y,x,y)
            p+=poly(S,x+3,y,x+3,y-3,y-3,x+3,y,x+3)
            a+=turn(p,90*i)
        return a

    mint,jade,leaf,pale='7ff1bf 397d76 50bd99 d1ffe3'.split()
    node=armor(16,11)+ring(S,12)+ring(K,10)
    # The four intakes point into the cross. Leave dark gaps at the corners.
    vane=poly(M,-5,-16,5,-16,5,-12,2,-9,-2,-9,-5,-12)
    vane+=poly(jade,-5,-16,5,-16,5,-13,1,-9,-1,-9,-5,-13)
    vane+=poly(mint,-5,-16,-2,-16,0,-14,2,-16,5,-16,1,-12,-1,-12)
    vane+=poly(leaf,-2,-16,2,-16,0,-14)
    vane+=poly(L,-12,-9,-9,-12,-6,-9,-9,-6)
    vane+=poly(Y,-11,-9,-9,-11,-7,-9,-9,-7)
    vane+=poly(S,-14,-12,-12,-14,-10,-14,-14,-10)
    node+=repeat(vane)+ring('32545d',8)+ring('253945',7)
    cross=box(W,-2,-6,4,12)+box(W,-6,-2,12,4)
    node+=cross.replace(W,mint)+box(pale,-2,-2,4,4)
    node+=repeat(poly(leaf,-2,-6,2,-6,2,-4,-2,-4))
    save('star-mender',16,node)
    save('star-mender-top',16,cross+repeat(poly(W,-4,-16,-2,-16,0,-14,2,-16,4,-16,1,-13,-1,-13)))

    # Atmosphere: four field coils and a faceted lens crossed by an orbital band.
    navy,deep,sky,water,light='263954 27589c 3989dc 62c9f6 b7f3ff'.split()
    dome=armor(24,17)+ring(S,20)+ring(K,18)
    brace=poly(D,-21,-13,-13,-21,-10,-18,-18,-10)
    brace+=poly(M,-20,-14,-14,-20,-12,-18,-18,-12)
    brace+=poly(L,-17,-11,-11,-17,-8,-14,-14,-8)
    brace+=poly(S,-17,-11,-14,-14,-11,-11,-14,-8)
    brace+=poly(Y,-15,-12,-12,-15,-10,-13,-13,-10)
    brace+=poly(S,-21,-17,-17,-21,-15,-21,-21,-15)
    coil=poly(S,-7,-24,7,-24,7,-18,4,-14,-4,-14,-7,-18)
    coil+=poly(L,-7,-24,7,-24,7,-20,4,-17,-4,-17,-7,-20)
    coil+=box(navy,-5,-24,10,6,2)+box(sky,-4,-24,8,5,1)
    coil+=box(water,-3,-24,6,3)+box(light,-2,-24,4,2)
    coil+=poly(G,-4,-17,4,-17,2,-15,-2,-15)
    dome+=repeat(brace+coil)+ring(navy,14)
    def path(c,d):
        return f'<path fill="#{c}" d="{d}"/>'
    arc='M-16 8 Q-20 3 2 -5 Q17 -10 17 -6 Q19 -1 0 6 Q-13 11 -16 8Z'
    orbit='M-16 8 Q-7 10 12 -2 Q19 -6 15 -7 Q19 -7 17 -3 Q12 3 -7 9 Q-16 12 -16 8Z'
    dome+=path(G,arc)+path(navy,'M-15 7 Q-16 3 4 -4 Q17 -9 15 -5 L0 4Z')
    dome+=f'<circle r="12" fill="#{deep}"/>'
    cap='M-12 0 A12 12 0 0 1 12 0 Q5 -15 -12 0Z'
    dome+=path(sky,'M-12 0 A12 12 0 0 1 12 0 L5 5 L-5 6Z')
    dome+=path(water,'M-11 2 Q-6 -12 7 -8 L11 -3 L4 -5 L-2 -4Z')
    dome+=path(light,cap)
    dome+=path(navy,'M-8 8 Q3 13 11 3 Q6 17 -8 8Z')
    dome+=path(Y,orbit)+crystal(I,5,1.5)
    save('aegis-projector',24,dome)
    save('aegis-projector-top',24,path(W,cap)+crystal(W,5,1.5)+repeat(box(W,-3,-24,6,3)+box(W,-2,-17,4,2)))


def blocks():
    power_blocks()
    gemini()
    name='stardust-collector'
    fins=poly(M,-14,-8,-8,-14,-4,-14,-14,-4)+poly(H,-14,-8,-8,-14,-6,-14,-14,-6)
    save(name,16,chassis(16)+repeat(fins)+bearing(12,B)+clamp(16,C)+ring(K,7)+crystal(C,5,2))
    save(name+'-rotor',16,rotor(10,I))
    save(name+'-glow',16,repeat(box(W,-2,-15,4,2))+ring(W,2))

    name='star-refinery'
    vats=plate(-14,-14,12,28,4,(H,L,M))+box(K,-12,-10,8,20,3)+box(B,-11,-8,6,16,2)
    vats+=box(C,-10,-7,3,14,1)+box(I,-10,-6,1,8)+box(S,-14,-2,12,4,1)+box(M,-14,-2,12,2)
    save(name,16,chassis(16)+repeat(vats,2)+repeat(box(S,-3,-13,6,7,1)+box(L,-1,-12,2,5),2)+bearing(7)+ring(I,2))
    save(name+'-rotor',16,repeat(poly(C,0,-2,0,-5,3,-3,2,-1))+ring(H,2))
    save(name+'-glow',16,repeat(box(W,-10,-7,3,4)+box(W,-10,3,3,4),2))

    name='stardust-generator'
    coil=plate(-5,-16,10,9,2,(Y,G,R))+box(D,-3,-15,6,7,1)
    coil+=''.join(box(Y,-3,y,6,1) for y in (-14,-12,-10))
    save(name,16,chassis(16)+repeat(plate(-14,-14,9,9,3)+box(D,-12,-12,5,5,2))+repeat(coil)+bearing(10,G)+ring(K,5)+ring(Y,3))
    save(name+'-rotor',16,rotor(8,Y))
    save(name+'-glow',16,repeat(box(W,-2,-14,4,1)+box(W,-2,-10,4,1))+ring(W,2))

    for name,r in [('star-smelter',16),('stellar-forge',24)]:
        corner=plate(1-r,1-r,r-5,r-5,3,(H,L,M))+box(S,3-r,3-r,r-9,r-9,2)
        if r==24:
            corner+=plate(-20,-20,12,12,3)+box(K,-18,-18,8,8,3)+box(G,-16,-16,4,4,1)
        else:
            corner+=box(G,-11,-11,3,3,1)
        furnace=chassis(r)+repeat(corner)+bearing(r-3,R)+ring(K,r-8)+clamp(r,G)
        if r==24:
            furnace+=repeat(box(M,-6,-18,12,5,1)+box(R,-4,-17,8,3,1)+box(Y,-2,-17,4,2))
        save(name,r,furnace+crystal(R,r-9,3)+crystal(Y,r-11,2))
        save(name+'-top',r,repeat(box(W,-2,1-r,4,2)))
        save(name+'-glow',r,repeat(box(W,-2,1-r,4,2)+box(W,-2,-r+6,4,1)))
        save(name+'-rotor',r,repeat(poly(G,-4,6-r,3,6-r,5,8-r,-2,8-r),8 if r==24 else 4))

    name='star-battery'
    cells=''.join(box(W,x,y,8,4,1) for x in (-10,2) for y in range(-10,10,5))
    save(name,16,chassis(16)+repeat(plate(-14,-14,12,28,3,(Y,G,R))+box(K,-11,-11,10,22,2),2)+cells.replace(W,R))
    save(name+'-power',16,cells)
    save(name+'-top',16,ring(K,7)+ring(S,6)+poly(Y,1,-5,-4,1,0,1,-1,5,4,-1,1,-1))

    projectors()

    kuiper()

    name='eternal-turret'
    tower=plate(-46,-46,29,29,6,(H,L,M))+plate(-43,-43,23,23,5)
    tower+=box(K,-40,-40,17,17,5)+box(S,-38,-38,13,13,4)+box(D,-36,-36,9,9,3)+box(C,-34,-34,5,5,2)
    rail=plate(-12,-48,24,22,4)+box(D,-9,-46,18,17,3)+box(K,-6,-44,12,14,2)
    rail+=''.join(box(G,-4,y,8,2) for y in (-42,-38,-34))
    outer=chassis(48)+repeat(tower)+bearing(38,M)+repeat(rail)+bearing(29,R)+ring(K,23)
    outer+=repeat(plate(-5,-31,10,10,2,(Y,G,R))+box(D,-3,-29,6,6,1),8)
    save(name,48,outer+ring(D,18)+ring(K,16)+crystal(B,12,4)+crystal(I,7,2))
    save(name+'-pattern',48,repeat(''.join(box(W,-4,y,8,2) for y in (-42,-38,-34)))+repeat(box(W,-2,-28,4,4,1),8))
    save(name+'-rotor',48,repeat(poly(M,-7,-19,-4,-22,6,-22,3,-19)+box(C,-3,-21,5,2),8))

if __name__=='__main__':
    blocks()
