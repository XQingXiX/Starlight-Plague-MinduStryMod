"""Starlight fluid devices. Conduits use the game's five blend indices and liquid masks."""
from gen_block_sprites import save, box, poly, ring, repeat, turn, plate, chassis, K,D,S,M,L,H,B,C,I,Y

def layer(name, art, radius=16):
    save('star-'+name, radius, art, radius*2)

def arrow(x, y, c):
    return poly(c,x-4,y-6,x,y-6,x+4,y-1,x+4,y+1,x,y+6,x-4,y+6,x,y)

for armored in [False,True]:
    name='armored-conduit' if armored else 'conduit'
    accent=Y if armored else C
    rail=box(D,-16,-16,32,9)+box(M,-16,-15,32,7)+box(L,-16,-11,32,3)
    rail+=poly(S,-10,-16,10,-16,6,-12,-6,-12)+box(accent,-4,-15,8,2)
    if armored:
        rail+=box(D,-16,-16,32,2)+box(S,-10,-15,20,9,2)+box(L,-8,-14,16,6,1)
        rail+=poly(D,-7,-14,7,-14,5,-10,-5,-10)+box(Y,-4,-14,8,3)
    corner=poly(D,-16,-16,-7,-16,-7,-12,-12,-7,-16,-7)
    corner+=poly(M,-16,-16,-8,-16,-8,-13,-13,-8,-16,-8)+poly(L,-16,-10,-10,-16,-8,-16,-8,-13,-13,-8,-16,-8)
    if armored: corner+=poly(D,-16,-16,-8,-16,-16,-8)
    corner+=box(accent,-15,-15,4 if armored else 3,4 if armored else 3)
    curve=poly(D,-16,-16,-7,-16,-7,3,-3,7,16,7,16,16,-10,16,-16,10)
    curve+=poly(M,-16,-16,-8,-16,-8,4,-4,8,16,8,16,16,-9,16,-16,9)
    curve+=poly(L,-11,-16,-8,-16,-8,4,-4,8,16,8,16,11,-6,11,-11,6)
    curve+=poly(accent,-15,4,-13,4,-13,8,-8,13,-4,13,-4,15,-9,15,-15,9)
    if armored:
        curve+=box(S,-16,-13,8,13,1)+box(Y,-14,-11,3,9)+box(S,0,8,13,8,1)+box(Y,2,11,9,3)
    tracks=arrow(-8,0,I)+arrow(7,0,I)
    cap=box(D,10,-8,6,16)+box(M,11,-7,4,14)+box(accent,12,-4,2,8)
    elbow=poly(I,-5,-12,-2,-12,-2,-3,2,1,7,1,7,4,0,4,-5,-1)+arrow(8,2,I)
    inlet=poly(I,-4,-14,4,-14,1,-10,-1,-10)
    shapes=[rail+turn(rail,180)+tracks, curve+turn(corner,90)+elbow,
        rail+turn(corner,180)+turn(corner,270)+tracks+turn(inlet,180),
        repeat(corner)+tracks+inlet+turn(inlet,180),
        turn(rail,270)+turn(corner,90)+turn(corner,180)+arrow(6,0,I)+inlet+turn(inlet,180)]
    for i,art in enumerate(shapes):
        layer(name+'-top-'+str(i),art)
    layer(name+'-cap',cap)
    layer(name,box(D,-16,-15,32,30)+shapes[0])

ports=repeat(box(D,-8,-16,16,6)+box(B,-5,-15,10,3)+box(C,-3,-15,6,2))
layer('liquid-junction',box(M,-16,-16,32,32)+ports+repeat(
    poly(L,-16,-16,-9,-16,-9,-12,-12,-9,-16,-9)+box(D,-6,-10,12,6)+box(C,-4,-10,8,3))
    +ring(S,9)+ring(L,7)+ring(D,5)+ring(C,3))
layer('liquid-bridge',box(S,-16,-16,32,32)+ports+repeat(
    poly(L,-16,-16,-9,-16,-9,-10,-12,-7,-16,-7)+poly(M,-16,-16,-11,-16,-11,-12,-16,-9))
    +ring(K,11)+ring(M,9)+ring(B,6)+ring(C,4)+ring(I,2))
layer('liquid-bridge-bridge',box(D,-16,-14,32,28)+box(M,-16,-12,32,24)+
      box(L,-16,-10,32,20)+box(B,-16,-7,32,14)+box(C,-16,-3,32,6))
layer('liquid-bridge-end',box(D,-14,-14,28,28,6)+box(M,-12,-12,24,24,5)+box(C,-10,-8,4,16,1))
layer('liquid-bridge-arrow',arrow(0,0,I),8)
def router(r):
    layer('liquid-router-bottom',box(D,-r,-r,2*r,2*r)+ring(K,r-3)+ring(S,r-5),r)
    w=r-7
    rim=poly(D,-r,-r,r,-r,w,w*-1,w//2,-w,-w//2,-w,-w,-w//2,-r,-r)
    rim+=poly(M,-r,-r,r,-r,w,-w-2,-w,-w-2)+box(L,-w,-w-3,w*2,2)
    rim+=poly(S,-r,-r,-w//2,-r,-w//2,-w,-w,-w//2,-r,-w//2)
    rim+=poly(L,-r+1,-r+1,-w//2-2,-r+1,-w//2-2,-w-2,-w-2,-w//2-2,-r+1,-w//2-2)
    rim+=box(D,-r+3,-r+3,5,5,1)+box(C,-r+4,-r+4,3,3,1)
    rim+=box(D,-6,-r,12,5)+box(C,-4,-r+1,8,2)
    layer('liquid-router',repeat(rim),r)
router(16)

# Raised metal faces point upper-right. Recessed surfaces reverse the lighting.
steel, shade, lit = '9498a5','6d7082','b2bbc4'
def casing(r):
    return box(shade,-r,-r,2*r,2*r)+poly(lit,-r,-r,r,-r,r,r)

def tank(name,r):
    # Common 64-unit drawing space keeps the ports aligned on both sizes.
    large=r==48
    layer(name+'-bottom',box('49526a',-r,-r,2*r,2*r),r)
    shell=casing(32)
    shell+=box(steel,-27,-27,54,54,10)
    shell+=poly(lit,-23,-13,-13,-23,13,-23,23,-13,23,13,13,23,-13,23,-23,13)
    shell+=poly(lit,-18,-18,-13,-23,13,-23,23,-13,23,13,18,18)
    shell+=box('64697e',-18,-18,36,36,8)
    # Four split-tone inlets and matching corner accents.
    for i in range(4):
        lightSide=i<2
        pale,mid,dark=('83caee','61a2d5','4577ab') if lightSide else ('5485b7','4273a4','355482')
        inlet=poly(pale,-6,-32,6,-32,5,-27,-5,-27)
        inlet+=box(mid,-5,-27,10,6)
        inlet+=poly(dark,-5,-21,5,-21,5,-17,2,-14,-2,-14,-5,-17)
        for sign in [-1,1]:
            inlet+=poly(pale,sign*9,-32,sign*14,-32,sign*9,-27,sign*6,-27)
        if large:
            inlet+=box(steel,-8,-27,16,3)+box(pale,-4,-27,8,3)
        shell+=turn(inlet,90*i)
    if large:
        shell+=repeat(poly(steel,-32,-24,-24,-32,-19,-32,-32,-19))
    # A clear aperture exposes LiquidRouter's native fill. The highlights sit on the glass.
    w=14 if large else 13
    k=w-6
    hole=f'M {-k} {-w} H {k} L {w} {-k} V {k} L {k} {w} H {-k} L {-w} {k} V {-k} Z'
    clip=f'<defs><clipPath id="rim"><path clip-rule="evenodd" d="M-32 -32H32V32H-32Z {hole}"/></clipPath><clipPath id="glass"><path d="{hole}"/></clipPath></defs>'
    frame=clip+'<g clip-path="url(#rim)">'+shell+'</g>'
    gloss=poly('f5faff',-12,-18,-8,-18,18,8,18,12)+poly('f5faff',-18,-14,-18,-10,10,18,14,18)
    if large: gloss+=poly('f5faff',-18,-6,-18,-3,3,18,6,18)
    frame+='<g clip-path="url(#glass)" opacity=".9">'+gloss+'</g>'
    layer(name,f'<g transform="scale({r/32})">'+frame+'</g>',r)

tank('liquid-container',32)
tank('liquid-tank',48)

# The unpowered pump carries four pyrite inserts on a cast impeller.
pump=casing(16)+ring(steel,13)+ring(shade,10)
for i in range(4):
    blade=poly('c8cfd6' if i<2 else '969eac',-11,-4,-5,-11,3,-11,-2,-6,-5,-2)
    blade+=poly('eac468' if i<2 else 'c09043',-6,-16,4,-16,1,-12,-3,-12)
    pump+=turn(blade,i*90)
layer('pump',pump+ring('555b70',5))
layer('pump-liquid',ring('ffffff',3))

# Turbine pump: raised cast housing and reverse-lit bevel around the rotor well.
def turbine():
    shell=casing(32)
    shell+=box(steel,-28,-28,56,56,13)
    shell+=box(lit,-25,-25,50,50,13)
    shell+=poly(shade,-25,-12,-12,-25,12,-25,18,-19,-19,18,-25,12)
    shell+=box('566476',-22,-22,44,44,12)
    for i in range(4):
        bright=i<2
        edge=poly(steel,-32,-19,-19,-32,-13,-32,-32,-13)
        edge+=poly('c8d1d7' if bright else '818699',-32,-24,-24,-32,-19,-32,-32,-19)
        edge+=poly('eac468' if bright else 'c09043',-7,-32,7,-32,4,-27,-4,-27)
        edge+=box('fff0a7' if bright else 'eac468',-4,-32,8,2)
        shell+=turn(edge,i*90)
    layer('turbopump',shell,32)
    rotor=''
    # Swept blades with silver leading faces and cyan inlays.
    for i in range(4):
        bright=i<2
        blade=poly('838f9f' if bright else '717e90',-20,-6,-10,-21,7,-21,1,-11,-6,-5,-9,2)
        blade+=poly('c8d1d7' if bright else 'a0aaba',-20,-6,-10,-21,7,-21,-2,-16,-11,-14,-16,-6)
        blade+=poly('74d7ea' if bright else '4b9fbd',-16,-6,-11,-14,-2,-16,3,-19,-2,-12,-9,-10,-13,-5)
        rotor+=turn(blade,90*i)
    layer('turbopump-rotor',rotor,32)
    hub=ring(shade,12)+poly(lit,-8,-8,-5,-12,5,-12,12,-5,12,5,8,8)
    hub+=ring('4e5c70',9)
    layer('turbopump-hub',hub,32)
    layer('turbopump-liquid',ring('ffffff',7),32)
turbine()

# Cut item and naturally fractured ore use the same blue palette.
cube=poly('23528e',0,-15,14,-8,14,8,0,15,-14,8,-14,-8)
cube+=poly('409fee',-14,-8,0,-1,0,14,-14,7)
cube+=poly('286cc6',0,-1,14,-8,14,7,0,14)
cube+=poly('95e9fa',0,-15,14,-8,0,-1,-14,-8)
# Reflected light crosses the lid and breaks at the two vertical faces.
cube+=poly('c6f6ff',-11,-9.5,-5,-12.5,4,-3,0,-1,-3,-2.5)
cube+=poly('74ccff',-14,-8,-9,-5.5,-9,1,-14,4)
cube+=poly('3585dc',-14,7,-5,1,0,3.5,0,14)
cube+=poly('409fee',0,-1,14,-8,14,-4,0,6)
cube+=poly('86e6ff',0,-1,1,-1.5,1,12,0,14,-1,12,-1,-1.5)
cube+=poly('e5fdff',-14,-8,0,-2,14,-8,0,0)
cube+=poly('edffff',-14,-8,0,-15,5,-12.5,0,-13,-11,-6.5)
save('solid-water',16,cube,32)
def water_shard(x,y,w,h,angle,tip):
    # Asymmetric prism with a sloping termination and darker buried root.
    art=poly('23528e',tip,-9,5,-4,4,6,-1,9,-5,5,-5,-3)
    art+=poly('3286d5',tip,-9,5,-4,3,5,-1,7,-4,4,-5,-3)
    art+=poly('58c7f5',-5,-3,0,-1,-1,7,-4,4)
    art+=poly('94edff',tip,-9,5,-4,0,-1,-5,-3)
    art+=poly('dcfcff',tip,-9,0,-5,-5,-3)
    art+=poly('80e4ff',-5,-3,-3,-2,-4,4)
    art+=poly('276bb6',0,3,4,0,3,5,-1,7)
    return f'<g transform="translate({x} {y}) rotate({angle}) scale({w/10} {h/18})">{art}</g>'

# Scatter smaller splinters into the gaps between the main crystals.
for i,shards in enumerate([
    [(-9,-7,8,13,-31,-2),(1,-4,11,21,17,1),(10,-8,5,9,37,0),
     (7,5,9,15,48,-2),(-5,7,8,13,-50,2),(-11,11,4,7,-12,-1)],
    [(6,-7,9,16,40,-1),(-8,-9,7,10,-14,2),(-5,1,12,20,-32,-2),
     (9,4,7,12,19,2),(0,9,8,12,59,0),(-11,10,5,8,20,-2)],
    [(-7,-5,10,18,-48,1),(4,-10,6,9,24,-2),(8,0,10,17,14,2),
     (-11,5,5,8,-34,0),(-2,6,10,17,35,-2),(10,11,5,7,52,1)]
],1):
    save('ore-solid-water'+str(i),16,''.join(water_shard(*s) for s in shards),32)

# Large powered pump with six swept blades and corner motor housings.
blade=poly('2258a1',-32,-4,-24,-22,-8,-31,-4,-24,-12,-13,-13,-3)
blade+=poly('409fee',-32,-4,-24,-22,-8,-31,-13,-20,-22,-14,-25,-4)
blade+=poly('80e5ef',-32,-4,-24,-22,-8,-31,-21,-20)
blade+=poly(B,-23,-9,-20,-15,-13,-19,-16,-15)
brace=plate(-11,-47,22,12,3)+box(K,-8,-45,16,7,2)+box(Y,-6,-43,12,3)
brace+=poly(M,-45,-45,-15,-45,-15,-38,-38,-15,-45,-15)
brace+=poly(L,-45,-45,-15,-45,-15,-42,-40,-42,-45,-37)
brace+=plate(-40,-40,15,15,3)+box(K,-37,-37,9,9,2)+box(C,-35,-35,5,5,1)
brace+=box(D,-42,-25,5,10,1)+box(Y,-41,-23,3,6)
motor=chassis(48)+repeat(brace)+ring(K,38)+ring(L,36)+ring(D,34)+ring(K,32)
hub=ring(K,15)+ring(M,13)+ring(H,11)+ring(B,10)+ring(K,9)
layer('water-pump',motor,48)
layer('water-pump-rotor',repeat(blade,6),48)
layer('water-pump-hub',hub,48)
layer('water-pump-wave','<circle r="44" fill="none" stroke="#ffffff" stroke-width="2.5"/>',48)
layer('water-pump-liquid',ring('ffffff',8),48)

# Split the raised casting along its diagonal. The recessed lip faces the opposite way.
aqua, teal = '70d8ef','4086aa'
body=box(steel,-32,-32,64,64)
face=poly(lit,-32,-32,32,-32,32,32)
body+=poly(shade,-32,-32,32,32,-32,32)+face
# Corner shoulders and their short, stepped coolant channels.
for i in range(4):
    top,side = [(aqua,teal),(aqua,aqua),(teal,aqua),(teal,teal)][i]
    corner=poly(steel,-28,-12,-28,-20,-20,-28,-12,-28,-8,-24,-18,-24,-24,-18,-24,-8)
    corner+=poly(top,-32,-32,-14,-32,-18,-28,-26,-28,-28,-26)
    corner+=poly(side,-32,-32,-28,-26,-28,-18,-32,-14)
    body+=turn(corner,90*i)
# Four angled intakes sit directly beneath the first droplets.
for i in range(4):
    port=box(steel,-5,-29,10,10,3)
    port+=poly(shade if i<2 else lit,-4,-24,4,-24,0,-20)
    port+=poly(aqua if i<2 else teal,-4,-24,0,-28,4,-24)
    body+=turn(port,90*i)
lip=(-19,-8,-8,-19,8,-19,14,-13,-13,14,-19,8)
body+=turn(poly(lit,*lip),180)+poly(shade,*lip)
body+=repeat(box(steel,-17,-17,8,8,2))

# Full-size cover masks the contents outside the same octagon as the glass.
window='M-7 -16H7L16 -7V7L7 16H-7L-16 7V-7Z'
mask=f'<defs><clipPath id="frame"><path clip-rule="evenodd" d="M-32 -32H32V32H-32Z {window}"/></clipPath><clipPath id="pane"><path d="{window}"/></clipPath></defs>'
floor=box('404c63',-32,-32,64,64)+poly('485975',-32,-32,32,-32,32,32)
glass='<g clip-path="url(#pane)">'
glass+='<g opacity=".12">'+box('9ce4ff',-16,-16,32,32)+'</g>'
# The upper rim casts a shadow into the vessel. Reflection stays fixed above the contents.
glass+='<g opacity=".26">'+poly('192d49',-16,-16,16,-16,16,-12,-6,-12,-13,-5,-13,16,-16,16)+'</g>'
glass+='<g opacity=".43">'+poly('def6ff',-6,-10,-2,-10,10,2,10,6,7,6,-6,-7)
glass+=poly('def6ff',-10,0,-7,0,0,7,0,10,-4,10,-10,4)+'</g></g>'
cover=mask+'<g clip-path="url(#frame)">'+body+'</g>'+glass
save('water-solidifier-bottom',32,floor,64)
save('water-solidifier-cover',32,cover,64)
save('water-solidifier',32,floor+cover,64)
