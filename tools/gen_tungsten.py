"""Tungsten production line. Bed + parked tools form each menu icon."""
from math import cos, sin, sqrt
from gen_block_sprites import crystal, facet, furnace_shell, casting, save, plate, box, repeat, ring, turn, poly, K,D,S,M,L,H,B,C,I,R,G,Y

teal,sea,ice='227781','4bdac1','b7fff1'
def mount(x,y,part):
    return f'<g transform="translate({x} {y})">\n{part}</g>\n'

def platform(r):
    corner=plate(1-r,1-r,9,9,2)+box(D,3-r,3-r,5,5,1)
    corner+=poly(L,3-r,6-r,6-r,3-r,8-r,3-r,3-r,8-r)
    return casting(r)+repeat(corner)

def port(y,c):
    return plate(-5,y,10,5,1)+box(K,-4,y+1,8,3,1)+box(c,-3,y+1,6,2)

def layers(name,r,bed,tool,placed):
    save(name+'-bed',r,bed)
    save(name+'-tool',r,tool)
    save(name,r,bed+placed)

# Drawing wheels and the take-up spool.
bed=platform(16)+box(K,-13,-8,26,16,3)+box(B,-2,-12,4,21)+box(I,-1,-11,2,23)
bed+=port(-16,Y)+plate(-8,7,16,8,2)+box(K,-6,8,12,6,1)+box(C,-4,8,8,6)
bed+=''.join(box(I,-4,y,8,1) for y in (9,11,13))
wheel=ring(D,6)+ring(L,5)+repeat(poly(S,-2,-5,1,-5,0,-2,-2,-2))
wheel+=ring(K,3)+box(G,-2,-2,4,4,1)+box(Y,-1,-2,2,2)
layers('lumen-spinner',16,bed,wheel,mount(-6,-1,wheel)+mount(6,-1,wheel))

# Sealed housings share the synthesizer's corner plates and recessed ports.
def sealed(name,r,trim,accent,emblem):
    bed=furnace_shell(r,trim,accent)
    if r==24:
        bed+=repeat(box(M,-6,-18,12,5,1)+box(D,-4,-17,8,3,1)+box(accent,-2,-17,4,2))
    layers(name,r,bed,emblem,emblem)

# Solid cast covers. The grilles line up with the exhaust in TungstenBuild.
def cover(r):
    return ring(D,r)+ring('9397a5',r-1)+facet(r-1,r-4,(L,H,L,M,S,D,S,M))

def grille(x,y):
    return (box(S,x-3,y-2,6,5,1)+box(L,x-3,y-2,6,4,1)
            +box(K,x-2,y-1,4,1)+box(K,x-2,y+1,4,1))

lid=cover(9)
lid+=box(S,-5,-3,10,7,2)+box(M,-5,-3,10,6,2)
lid+=repeat(poly(R,-5,-2,-3,-2,-1,0,-3,2,-5,2,-3,0),2)
lid+=repeat(poly(Y,-5,-2,-3,-2,-1,0,-3,0),2)
lid+=grille(-5,-6)+grille(5,-6)
sealed('dust-compressor',16,R,G,lid)

# A faceted pool with a luminous suspended seed.
pool=ring(teal,7)+ring(sea,5)+ring(teal,3)+box(Y,-2,-2,4,4,1)
pool+=poly(ice,-5,-2,-2,-5,2,-5,0,-3,-3,0,-3,2,-5,1)
sealed('gel-mixer',16,teal,sea,pool)

# The gel bed is seen from straight above. Water sits over the whole culture.
frame=casting(24)+ring('444959',21)
frame+=facet(22,18,('aeb8c4','ced9df','b5bfcb','9299a9','70778b','5c6377','737b8e','949cae'))
frame+=facet(18,16,('3d465d','434e64','56607a','74839a','8ea1b0','77879d','52657c','3d4b63'))
frame+=ring('333849',16)+ring('46495c',15)
frame+=facet(15,13,('383c51','383c51','434658','55596b','65687a','535868','474a5b','3f4357'))
frame+=repeat(poly('393e51',-4,-13,4,-13,4,-11,1,-8,-1,-8,-4,-11))
frame+=ring('36394b',9)+ring('515567',8)+ring('414354',6)
lamps=repeat(box('95ffed',-2,-24,4,2))
for angle,tone in enumerate(('979fad','bcc7ce','979fad','6e7487')):
    # Two planes on each corner and a recessed, inward pointing water channel.
    block=poly(tone,-24,-24,-13,-24,-13,-19,-19,-13,-24,-13)
    block+=poly('50586a',-24,-17,-17,-24,-13,-24,-13,-19,-19,-13,-24,-13)
    block+=poly('3a91ad',-24,-20,-20,-24,-15,-24,-15,-20,-20,-15,-24,-15)
    block+=poly('74dae5',-20,-24,-15,-24,-15,-20,-20,-15,-20,-20)
    block+=poly('b6f4f6',-20,-20,-15,-20,-20,-15)
    block+=poly('5a6477',-17,-12,-12,-17,-9,-14,-14,-9)
    block+=poly('303849',-15,-12,-12,-15,-9,-12,-12,-9)
    block+=poly('ffbb79',-14,-12,-12,-14,-11,-13,-13,-11)
    frame+=turn(block,90*angle)
    rail=poly('5b6274',-7,-24,7,-24,7,-21,4,-18,-4,-18,-7,-21)
    rail+=poly(tone,-5,-24,5,-24,5,-21,3,-19,-3,-19,-5,-21)
    rail+=box('3c5671',-3,-24,6,3)+box('41687b',-2,-24,4,2)
    frame+=turn(rail,90*angle)
save('lumen-grower-bed',24,frame)
save('lumen-grower-lights',24,lamps)

def opacity(alpha,art):
    return f'<g opacity="{alpha}">{art}</g>\n'

# Translucent water, with the meniscus following all eight faces of the tank.
water=opacity(.29,ring('207ec1',16))
water+=opacity(.55,facet(16,14,('16466b','195281','278ac2','52bace','73e0ef','549cd1','2a78a3','1b486f')))
water+=opacity(.24,poly('8ae4ff',-16,-3,-3,-16,5,-16,-16,5))
water+=opacity(.24,poly('ccfbff',-15,7,7,-15,8,-14,-14,8))
water+=opacity(.18,poly('a1e9ff',-5,16,16,-5,16,-2,-2,16))
water+=opacity(.62,poly('a7efff',-14,6,-6,14,1,14,-5,13,-11,7))
water+=opacity(.66,poly('adeaff',14,-5,14,3,13,1,13,-5,10,-8))
water+=opacity(.76,poly('e0ffff',-13,-5,-8,-10,-9,-7,-11,-5))
water+=opacity(.55,box('d7fbff',5,11,3,1)+box('c3ffff',-4,-14,5,1))
save('lumen-grower-water',24,water)

grain=poly('3b354f',-4,0,-2,-3,1,-4,4,-1,3,2,0,4,-3,3)
grain+=poly('766b89',-4,0,-2,-3,1,-4,4,-1,2,2,-2,2)
grain+=poly('ada4bc',-3,-1,-2,-3,1,-4,3,-2,0,1,-3,1)
grain+=poly('e1daeb',-2,-3,1,-4,0,-2,-2,-1)
grain+=poly('ff9865',0,1,2,-1,2,1,0,2)
save('lumen-grower-tool',4,grain)

# A wide, uneven carpet of small grains, with the flecks of fallen star dust.
dust=poly('464059',-13,-4,-7,-10,1,-12,9,-9,12,-4,12,6,5,11,-4,12,-11,7)
dust+=poly('6f647e',-12,-4,-6,-10,2,-11,10,-7,11,4,6,10,-4,11,-10,6)
for i in range(68):
    a=i*2.39996
    r=12.7*sqrt(i/68)
    x,y=round(cos(a)*r,2),round(sin(a)*r,2)
    scale=.28+.05*(i*7%6)
    chip=grain.replace('ff9865',('81748e','79e1d6','ff9966','9a8ca4')[i%4])
    if i%3: chip=chip.replace('e1daeb','b8aec7').replace('ada4bc','91879f')
    dust+=mount(x,y,f'<g transform="rotate({i*37%90-45}) scale({scale:.2f})">{chip}</g>')
save('lumen-grower-dust',24,dust)

# Local coordinates have a root at (0,12) and tip at (0,-12). A darker
# lower facet ties each prism into the bed as its side faces widen.
def prism(ridge,shoulder,shade):
    k=shoulder
    art=poly('204065',0,-12,6,k,5,8,2,12,-2,12,-5,8,-6,k+1)
    art+=poly(shade,0,-12,5,k,4,7,1,12,-1,12,-4,7,-5,k+1)
    art+=poly('479fc7',-5,k+1,ridge,k+3,0,11,-4,7)
    art+=poly('74d8ef',ridge,k+3,5,k,4,5,0,11)
    art+=poly('9beaf6',0,-12,5,k,ridge,k+3,-5,k+1)
    art+=poly('e0fdff',0,-12,5,k,ridge,k+3)
    art+=poly('5bb8df',0,-12,ridge,k+3,-5,k+1)
    art+=poly('b5f8ff',ridge,k+3,5,k,4,k+3,ridge,2)
    art+=poly(shade,-4,4,0,8,4,5,1,12,-1,12)
    return art

prisms={'left':prism(1,-5,'346691'), 'right':prism(-1,-4,'356696'), 'center':prism(-1,-5,'317eaa')}
for side,gem in prisms.items():
    save('lumen-grower-'+side,12,gem,width=24)
# Irregular radial growth around a common nucleation point. The last
# shard is closest to the viewer. Width and length are in world units.
group=''
for side,angle,w,h in [
    ('left',-86,1.85,4.35), ('right',50,2,4.1), ('left',159,1.65,4.6),
    ('right',-17,2.3,5.05), ('left',-158,2.75,5.8), ('right',81,2.85,6.45),
    ('left',-51,3.05,6.8), ('right',128,3.5,6.1),
    ('center',-118,3.3,7.15), ('center',19,3.85,7.35)]:
    gem=prisms[side]
    group+=turn(f'<g transform="scale({w/6} {h/12}) translate(0 -12)">{gem}</g>',angle)
heart=poly('27567f',-4,-1,-1,-4,3,-3,4,1,1,4,-3,3)
heart+=poly('43a8d8',-4,-1,-1,-4,3,-3,4,1,1,3,-3,2)
heart+=poly('87e8f9',-4,-1,-1,-4,3,-3,0,0,-3,2)
heart+=poly('e3ffff',0,0,3,-3,4,1,1,3)
heart+=poly('66cfee',-3,2,0,0,1,3)
save('lumen-grower-heart',4,heart)
save('lumen-grower',24,frame+dust+group+heart+water+lamps)

# Recessed graphite cap and the four-point inlay of the smaller synthesizer.
# Double slots sit directly under the mill's exhaust at (+/-3.5, 5) world units.
lid=ring('353642',15)+facet(15,13,(D,K,D,S,M,S,S,D))
lid+=crystal(R,13,5)+crystal(G,11,4)+crystal(Y,9,3)
lid+=poly('fff1bd',0,-9,3,-3,9,0,0,0)
for x in (-7,7):
    lid+=box(D,x-3,-12,6,4,1)+box(K,x-2,-11,4,1)+box(K,x-2,-9,4,1)
    lid+=box(M,x-2,-10,4,1)
    lid+=box(R,x-2,9,4,2,1)+box(G,x-1,9,2,1)
sealed('alloy-mill',24,R,G,lid)

# Item icons use the same 32 px canvas as the existing material set.
strand=poly(B,-6,5,-6,3,3,-6,5,-6,5,-4,-4,5)+poly(I,-6,3,3,-6,5,-6,-4,3)
strand+=poly(C,-6,3,-4,3,-4,5,-6,5)
save('lumen-fiber',8,mount(-2,-2,strand)+strand+mount(2,2,strand)+
     poly(R,-5,-3,-3,-5,5,3,3,5)+poly(Y,-5,-3,-4,-4,4,4,3,5))
gel=poly(teal,-7,1,-4,-4,1,-7,6,-4,7,2,4,6,-3,7,-7,4)
gel+=poly(sea,-7,1,-4,-4,1,-7,6,-4,5,1,1,4,-4,4)+poly(ice,-5,0,-3,-4,1,-6,3,-5,-1,-2,-2,0)
gel+=box(Y,1,-2,3,3,1)+box(G,-3,1,2,2)+box(ice,3,3,2,2)
save('lumen-gel',8,gel)

# Tungsten defence. Match the bearing and split lighting of the other 3x3 guns.
# One SVG unit is two pixels. The origin is the mechanical pivot on every layer.
def turret(name,head,heat):
    from gen_block_sprites import turret_base, turret_shell
    colors={B:('345f96','498ec5'), C:('60acdf','8fddff'), I:('a5e4ff','e4ffff'),
            G:('d78a50','ffbf62'), Y:('ffc56c','fff0a4'),
            teal:('226467','258578'), sea:('39ac9b','62e4bd'), ice:('74e4cc','c2fff0')}
    save(name+'-base',24,turret_base(24))
    save(name,24,turret_shell(head,(K,D,S,M,L),colors))
    save(name+'-heat',24,heat)

def mirror(art):
    return art+'<g transform="scale(-1 1)">'+art+'</g>'

def lightweaver():
    # Two forked shuttle guides feed the needle at shootY=11.
    w='ffffff'
    spine=box(D,-6,-13,12,34,4)+box(K,-4,-11,8,28,3)
    shuttle=poly(S,4,-15,7,-20,10,-17,10,-8,14,-4,14,8,9,13,6,17,3,14,3,4,6,0,6,-8,4,-10)
    shuttle+=poly(M,4,-15,7,-20,10,-17,10,-8,14,-4,11,-1,7,-5,7,-13)
    shuttle+=poly(D,7,-20,10,-17,10,-8,14,-4,13,-2,8,-7,8,-16)
    shuttle+=poly(B,4,-15,7,-18,7,-7,11,-3,9,-1,4,-6)
    guide=poly(w,4,-15,6,-17,6,-7,4,-9)
    shuttle+=guide.replace(w,C)
    # Swept-back tension arms with a pair of gold wraps over each fiber bundle.
    arm=poly(D,8,3,16,-5,21,0,21,9,16,14,16,17,12,21,9,21,5,17,5,11,8,8)
    arm+=poly(S,8,3,16,-5,21,0,21,6,12,15,12,18,9,18,6,15,6,10,8,8)
    arm+=poly(M,8,3,16,-5,21,0,21,3,16,-2,8,6)
    arm+=poly(K,8,8,16,0,19,3,19,6,10,15,8,13)
    arm+=poly(B,8,9,16,1,19,4,10,13,8,11)
    arm+=poly(C,8,9,16,1,17.5,2.5,8.5,11.5,8,11)
    for x,y in [(14,3),(11,6)]:
        arm+=mount(x,y,poly(G,-1,0,0,-1.5,4,2.5,3,4)+poly(Y,-1,0,0,-1.5,2,.5,1,2))
    arm+=poly(M,6,14,10,18,16,12,16,15,11,20,9,20,6,17)
    # The web starts exactly at the point of the needle.
    needle=poly(S,0,-22,2,-20,2,-11,5,-8,5,-5,0,-1,-5,-5,-5,-8,-2,-11,-2,-20)
    needle+=poly(B,0,-22,2,-20,2,-12,0,-10,-2,-12,-2,-20)
    tip=poly(w,0,-22,1,-21,1,-13,0,-12,-1,-13,-1,-21)
    needle+=tip.replace(w,I)
    needle+=mirror(poly(M,0,-9,3,-6,3,-4,0,-7))
    shuttle+=poly(S,0,16,5,11,7,14,7,17,3,21,0,21)
    shuttle+=poly(M,0,16,5,11,7,13,0,20)
    shuttle+=poly(D,0,19,6,13,7,14,0,21)
    # Interlock the two paths. A short recessed section separates the crossover.
    warp=poly(w,-6,10,4,0,4,-4,6,-6,6,1,-3,10,0,13,4,9,6,10,0,16)
    weft=poly(w,6,10,4.5,11.5,-6,1,-6,-6,-4,-4,-4,0)
    head=spine+mirror(shuttle+arm)+needle+warp.replace(w,C)
    head+=poly(K,-3,4,-1,2,3,6,1,8)
    head+=weft.replace(w,G)+poly(Y,-1,3,0,4,1,5,-.5,6.5,-2.5,4.5)
    heat=tip+mirror(guide)+warp+weft
    turret('lightweaver',head,heat)

def gel_mortar():
    # Stubby flanged tube (shootY=9), braced against two stepped recoil buffers.
    w='ffffff'
    body=box(D,-11,-11,22,32,6)
    buffer=poly(D,8,-6,12,-10,16,-10,21,-5,21,2,19,4,22,7,22,12,16,18,11,18,7,14)
    buffer+=poly(S,10,5,17,2,22,7,22,10,16,16,11,16,8,13)
    buffer+=poly(M,11,11,18,4,21,7,18,7,11,14)
    buffer+=poly(K,11,15,20,6,21,8,14,15)
    buffer+=poly(sea,13,15,21,7,21,10,16,15)
    buffer+=poly(S,9,-6,13,-10,16,-10,21,-5,21,0,14,7,10,7,8,5)
    buffer+=poly(M,10,-7,13,-10,16,-10,21,-5,21,-2,16,-7,13,-7,10,-4)
    buffer+=poly(D,10,-1,15,-6,19,-2,19,0,14,5,10,5)
    feed=poly(w,11,1,15,-3,18,0,14,4,11,4)
    buffer+=feed.replace(w,teal)+poly(sea,11,1,15,-3,17,-1,12,4,11,4)
    tube=box(S,-9,-15,18,21,4)+mirror(box(M,5,-12,3,13,1))
    tube+=box(D,-5,-11,10,13,2)
    tube+=mirror(poly(teal,0,-7,5,-7,5,-4,0,-2)+poly(sea,0,-7,5,-7,5,-6,0,-4))
    tube+=box(D,-11,-21,22,12,4)+box(S,-11,-21,22,10,4)
    tube+=mirror(poly(M,0,-21,7,-21,11,-17,11,-15,6,-19,0,-19))
    tube+=box(K,-8,-19,16,7,2.5)
    lip=poly(w,-7,-15,-4,-18,4,-18,7,-15,5,-13,-5,-13)
    tube+=lip.replace(w,teal)+poly(sea,-5,-14,-3,-16,3,-16,5,-14,4,-13,-4,-13)
    tube+=mirror(poly(M,0,-12,6,-12,9,-15,9,-12,6,-10,0,-10))
    # A gel charge under glass, held by a thick cradle with a split heel.
    cradle=poly(S,0,-3,6,-3,11,2,11,13,5,19,0,19)
    cradle+=poly(M,0,-3,6,-3,11,2,11,9,8,12,8,4,4,0,0,0)
    cradle+=poly(D,0,14,6,14,11,9,11,13,5,19,0,19)
    cradle+=poly(M,0,16,5,16,9,12,9,15,5,19,0,19)
    cradle+=poly(G,0,16,3,16,3,19,0,19)
    charge=mount(0,7,ring(K,8)+ring(teal,6.5))
    charge+=poly(sea,-6.5,4.5,-2.5,.5,2.5,.5,6.5,4.5,6.5,7,3,10,-3,10,-6.5,7)
    glint=poly(w,-5,5,-2,2,2,2,0,4,-1,4,-4,7,-5,7)
    charge+=glint.replace(w,ice)+box(ice,2,6,2,2,.6)
    turret('gel-mortar',body+mirror(buffer)+tube+mirror(cradle)+charge,
           lip+mirror(feed)+mount(0,7,ring('888888',5))+glint)

lightweaver()
gel_mortar()
save('gel-bound',8,ring(teal,7)+ring(sea,5)+repeat(box(D,-1,-7,2,4),4)+box(ice,-2,-2,4,4,1))
