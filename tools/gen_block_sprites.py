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

# Factory castings use a single upper-right light, even on opposing faces.
def facet(r,inner,colors,cut=.58):
    def outline(a):
        b=a-round(a*cut)
        return [(-b,-a),(b,-a),(a,-b),(a,b),(b,a),(-b,a),(-a,b),(-a,-b)]
    outer,inside=outline(r),outline(inner)
    art=''
    for i,c in enumerate(colors):
        j=(i+1)%8
        art+=poly(c,*outer[i],*outer[j],*inside[j],*inside[i])
    return art

def casting(r):
    light,mid,shade,edge='b0b9c0 989aa4 6e7080 545764'.split()
    base=box(mid,-r,-r,2*r,2*r)
    base+=poly(light,-r,-r,r,-r,r,r,r-4,r-4,r-4,4-r,4-r,4-r)
    base+=poly(shade,-r,-r,4-r,4-r,4-r,r-4,r-4,r-4,r,r,-r,r)
    return base+ring(edge,r-1)+facet(r-1,r-4,(light,'c0c7cf',light,mid,shade,edge,shade,mid))

def collar(r,c):
    return (ring('494b58',r)+facet(r,r-3,('a8b0bd','bcc5cf','a8b0bd',M,'646777',S,'646777',M))
            +ring(c,r-3)+facet(r-4,r-6,(D,K,D,S,M,L,M,S)))

def furnace_shell(r,trim,accent):
    shell=casting(r)
    for i,tone in enumerate((M,L,M,S)):
        block=box(tone,1-r,1-r,10,10,2)+box(D,3-r,3-r,6,6,1)
        block+=box(accent,4-r,4-r,4,4,1)
        shell+=turn(block,90*i)
    shell+=collar(r-3,trim)+ring('353642',r-8)
    for i,tone in enumerate((L,L,M,M)):
        lug=box(S,-5,-r,10,7,2)+box(tone,-5,-r,10,5,1)
        lug+=box(D,-3,1-r,6,3,1)+box(accent,-2,1-r,4,2)
        shell+=turn(lug,i*90)
    return shell

def bearing(r,c=C):
    return ring(S,r)+ring(K,r-1)+ring(c,r-3)+ring(D,r-4)

def clamp(r,c):
    return repeat(plate(-5,-r,10,7)+box(D,-3,1-r,6,3,1)+box(c,-2,1-r,4,2))

def rotor(r,c):
    return repeat(poly(M,1,-2,2,-r+2,5,-r+3,4,-3,2,0)+poly(c,2,-r+2,5,-r+3,4,-r+5,2,-r+5))+ring(K,4)+ring(L,3)+ring(c,2)


def turret_base(r):
    # Diagonal lighting on the stationary casting. Keep the bearing quieter
    # than the weapon, especially on the small inventory icons.
    if r<=16:
        return (box('6e7080',-r,-r,2*r,2*r)+poly('b0b9c0',-r,-r,r,-r,r,r)
                +box('989aa4',2-r,2-r,2*r-4,2*r-4,3)
                +ring('757785',r-3)+ring('60616f',r-5))
    base=casting(r)+ring('707282',r-5)+ring('5c5e6b',r-8)
    return base+repeat(box('868997',-6,-r,12,5,2)+box('686a78',-4,-r,8,3,1)
                       +box('a3a8b1',-3,-r,6,1.5))

def turret_shell(art,metals=(),accents=None):
    # The dark silhouette is shared by both halves. Split the lighting in
    # turret coordinates, after local translations and reflections of parts.
    edge='<g stroke="#30313c" stroke-width="3" stroke-linejoin="round">'+art+'</g>'
    if not metals:
        return edge+art
    import re
    def face(tones,side):
        palette=dict(zip(metals,tones.split(),strict=True))
        palette.update({c:pair[side] for c,pair in (accents or {}).items()})
        return re.sub(r'#([0-9a-f]{6})',lambda m:'#'+palette.get(m[1],m[1]),art)
    shade=face('383945 464753 565766 70717f 878997',0)
    light=face('41424e 565866 797b87 9599a5 aeb5bf',1)
    return (edge+shade+'<clipPath id="lit"><rect x="0" y="-80" width="80" height="160"/></clipPath>'
            +'<g clip-path="url(#lit)">'+light+'</g>')

def gemini():
    """Up-facing turret. Each logical unit is two pixels or half a world unit."""
    edge,shade,steel,light='41424e 565766 797b87 989ca8'.split()
    amber,sun,azure,ice='d89f6b f2e878 588acb 84d9ff'.split()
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
    edge,shade,steel,lit='41424e 565766 797b87 989ca8'.split()
    bronze,gold='d89f6b f2e878'.split()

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


def large_refinery():
    name='large-lumen-refinery'
    # Four glass reservoirs with diagonal intake manifolds around the impeller.
    vat=plate(-22,-22,15,19,4,(H,L,M))+box(K,-20,-20,11,15,3)
    vat+=box(B,-19,-19,9,13,3)+box(C,-18,-18,7,10,2)+box(I,-17,-17,3,6,1)
    vat+=box(S,-22,-10,15,3,1)+box(M,-22,-10,15,1)
    port=plate(-7,-23,14,11,2)+box(K,-5,-22,10,8,2)
    port+=''.join(box(L,-3,y,6,1) for y in (-21,-19,-17))
    base=casting(24)+repeat(vat)+repeat(port)+collar(15,B)+ring(K,10)+ring(B,8)+ring(D,7)
    base+=repeat(plate(-4,-17,8,6,1,(H,L,S))+box(D,-2,-16,4,3)+box(C,-1,-16,2,2))
    blade=poly(B,-2,-3,0,-10,4,-9,6,-6,3,-6,1,-2)
    blade+=poly(C,-2,-3,0,-10,4,-9,1,-7,0,-3)
    save(name,24,base)
    save(name+'-rotor',24,repeat(blade,6)+ring(K,5)+ring(L,4)+ring(B,3)+crystal(I,3,1))
    save(name+'-glow',24,repeat(box(W,-17,-17,3,6,1)+box(W,-1,-16,2,2)))

def wormhole():
    purple,shade,violet,lit='7956a9','332748','574078','b495ed'
    tower=plate(-31,-31,20,20,4,(lit,purple,violet))+plate(-29,-29,16,16,4)
    tower+=box(shade,-27,-27,12,12,3)+box(violet,-25,-25,8,8,2)+box(K,-24,-24,6,6,2)+box(C,-23,-23,4,4,1)
    vent=plate(-8,-32,16,14,3,(lit,purple,violet))+box(shade,-6,-31,12,13,2)+box(K,-4,-30,8,10,2)
    vent+=''.join(box(C,-3,y,6,1.5) for y in (-29,-26,-23))
    shell=chassis(32)+repeat(tower)+bearing(26,purple)+repeat(vent)
    shell+=ring(shade,21)+ring(violet,19)+ring(K,18)+ring(shade,15)+ring('201932',13)
    shell+=crystal('574078',10,3)+crystal(lit,6,2)+crystal(I,3,1)
    save('wormhole-base',32,shell)
    key=box(shade,-4,-22,8,9,2)+plate(-3.5,-21.5,7,7,1.5,(Y,G,R))+box(K,-2,-20,4,4,1)
    key+=poly(C,4,-19,6,-18,6,-16,4,-16)
    save('wormhole',32,repeat(key,8))

def lumen_storage():
    # Native Battery draws the charge mask between the casting and its rim.
    bright,mid,low,recess='b0b9c0 989aa4 6e7080 4a4b53'.split()
    for large in (False,True):
        name='flare-battery' if large else 'star-battery'
        r=96 if large else 32
        cell='ffad60' if large else '86dbe9'
        gold=('ffdc8b','f7b75d','db8f4b','a56138')
        shell=box(mid,-r,-r,r*2,r*2)+poly(bright,-r,-r,r,-r,r,r)
        shell+=poly(low,-r,-r,r,r,-r,r)
        bevel=11 if large else 5
        shell+=box(mid,bevel-r,bevel-r,(r-bevel)*2,(r-bevel)*2,bevel)
        cap=''
        for i in range(4):
            lit=i<2
            h,m,s=(gold[:3] if lit else gold[1:])
            # Folded copper busbars flank each inlet and fan out to the banks.
            for sign in (-1,1):
                def strip(c,*xy):
                    return poly(c,*(v*sign if j%2==0 else v for j,v in enumerate(xy)))
                if large:
                    part=strip(s,7,-96,22,-96,22,-81,44,-59,34,-49,7,-76)
                    part+=strip(m,7,-96,22,-96,22,-85,46,-61,37,-52,7,-82)
                    part+=strip(h,7,-96,13,-96,13,-84,40,-57,36,-53,7,-82)
                else:
                    part=strip(s,3,-32,10,-32,10,-26,16,-20,11,-15,3,-23)
                    part+=strip(m,3,-32,10,-32,10,-28,17,-21,12,-16,3,-25)
                    part+=strip(h,3,-32,6,-32,6,-27,14,-19,12,-17,3,-26)
                cap+=turn(part,i*90)
            if large:
                # One continuous brace per corner, separate from both busbars.
                shade=(bright,mid,low,mid)[i]
                corner=poly(shade,29,-88,63,-88,88,-63,88,-29,78,-29,29,-78)
                corner+=poly('c9d2dd' if i==0 else mid,29,-88,63,-88,88,-63,88,-56,56,-80,29,-80)
                corner+=poly(recess,40,-78,54,-78,78,-54,78,-40)
                corner+=poly('769fc6',48,-76,53,-76,76,-53,76,-48)
                corner+=poly('b1dcf5',48,-76,53,-76,65,-64,60,-64)
                cap+=turn(corner,90*i)
        if large:
            # Four banks of six cells around a larger, independently framed hub.
            shell+=ring(low,70)+facet(70,62,(bright,'c7d0da',bright,mid,low,recess,low,mid))
            shell+=ring(recess,62)
            group=box('747a89',-25,-59,50,34,5)+box('9299a6',-23,-57,46,30,4)
            group+=box('586173',-21,-55,42,28,4)
            shell+=repeat(group)
            cap+=repeat(box(recess,-5,-96,10,27)+box('7795b6',-3,-96,6,21))
            shell+=ring(mid,24)+facet(24,19,(bright,'c7d0da',bright,mid,low,recess,low,mid))+ring(recess,18)
            slots=[(x,y,6) for x in (-14,0,14) for y in (-48,-34)]
            power=repeat(''.join(box(W,x-k,y-k,2*k,2*k,4) for x,y,k in slots))+ring(W,14)
        else:
            shell+=ring(low,22)+facet(22,18,(bright,'c9d0d8',bright,mid,low,recess,low,mid))+ring('787d8c',18)
            shell+=ring(recess,15)
            power=ring(W,6)+repeat(box(W,-3,-14,6,6,2))
        save(name,r,shell+cap+power.replace(W,cell),2*r)
        save(name+'-power',r,power,2*r)
        save(name+'-top',r,cap,2*r)

# stardust-collector is authored in art/stardust-collector/collector.aseprite.
def blocks():
    wormhole()
    large_refinery()
    power_blocks()
    gemini()

    name='star-refinery'
    vats=plate(-14,-14,12,28,4,(H,L,M))+box(K,-12,-10,8,20,3)+box(B,-11,-8,6,16,2)
    vats+=box(C,-10,-7,3,14,1)+box(I,-10,-6,1,8)+box(S,-14,-2,12,4,1)+box(M,-14,-2,12,2)
    save(name,16,casting(16)+repeat(vats,2)+repeat(box(S,-3,-13,6,7,1)+box(L,-1,-12,2,5),2)+collar(7,C)+ring(I,2))
    save(name+'-rotor',16,repeat(poly(C,0,-2,0,-5,3,-3,2,-1))+ring(H,2))
    save(name+'-glow',16,repeat(box(W,-10,-7,3,4)+box(W,-10,3,3,4),2))

    name='stardust-generator'
    coil=plate(-5,-16,10,9,2,(Y,G,R))+box(D,-3,-15,6,7,1)
    coil+=''.join(box(Y,-3,y,6,1) for y in (-14,-12,-10))
    save(name,16,chassis(16)+repeat(plate(-14,-14,9,9,3)+box(D,-12,-12,5,5,2))+repeat(coil)+bearing(10,G)+ring(K,5)+ring(Y,3))
    save(name+'-rotor',16,rotor(8,Y))
    save(name+'-glow',16,repeat(box(W,-2,-14,4,1)+box(W,-2,-10,4,1))+ring(W,2))

    for name,r in [('star-smelter',16),('stellar-forge',24)]:
        furnace=furnace_shell(r,R,G)
        if r==24:
            furnace+=repeat(box(M,-6,-18,12,5,1)+box(R,-4,-17,8,3,1)+box(Y,-2,-17,4,2))
        save(name,r,furnace+crystal(R,r-9,3)+crystal(Y,r-11,2))
        save(name+'-top',r,repeat(box(W,-2,1-r,4,2)))
        save(name+'-glow',r,repeat(box(W,-2,1-r,4,2)+box(W,-2,-r+6,4,1)))
        save(name+'-rotor',r,repeat(poly(G,-4,6-r,3,6-r,5,8-r,-2,8-r),8 if r==24 else 4))

    lumen_storage()

    projectors()

    kuiper()

    name='eternal-turret'
    tower=plate(-46,-46,29,29,6,('aeb5bf','797b87','565766'))
    tower+=box('565766',-39,-39,15,15,4)+box('41424e',-37,-37,11,11,3)+box(C,-34,-34,5,5,2)
    rail=plate(-12,-48,24,22,4,('989ca8','70717f','41424e'))+box('41424e',-8,-46,16,17,3)
    rail+=''.join(box('ffb561',-4,y,8,2) for y in (-42,-38,-34))
    outer=casting(48)+repeat(tower)+ring('565766',38)+repeat(rail)+ring('30313c',30)
    outer+=ring('797b87',27)+ring('41424e',24)
    outer+=repeat(plate(-5,-31,10,10,2,(Y,G,R))+box('41424e',-3,-29,6,6,1),8)
    save(name,48,outer+ring('30313c',16)+crystal(B,12,4)+crystal(I,7,2))
    save(name+'-pattern',48,repeat(''.join(box(W,-4,y,8,2) for y in (-42,-38,-34)))+repeat(box(W,-2,-28,4,4,1),8))
    save(name+'-rotor',48,repeat(poly(M,-7,-19,-4,-22,6,-22,3,-19)+box(C,-3,-21,5,2),8))

if __name__=='__main__':
    blocks()
