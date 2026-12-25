"""Small, overhead Mortarian props. One SVG per editor entry."""
from gen_block_sprites import poly, save, turn

ink='20182e'
purple='3b254e 653873 9955a0 e493cd'.split()
ice='273050 395a90 518ed2 86e2fa'.split()
amber='542a46 9c4756 ec834b ffdb72'.split()
rock='33293f 514764 786d87 aca0ad'.split()

def path(color,d):
    return f'<path fill="#{color}" d="{d}"/>\n'

def oval(c,x,y,w,h):
    return f'<ellipse fill="#{c}" cx="{x}" cy="{y}" rx="{w}" ry="{h}"/>\n'

def at(art,x,y,s=1,r=0):
    return f'<g transform="translate({x} {y}) rotate({r}) scale({s})">{art}</g>\n'

def emit(name,art,size=48):
    shadow='<g opacity=".36">'+oval('15101f',0,5,18,13)+'</g>'
    save('astral-prop-'+name,24,shadow+art,size)

def pearl(p):
    a,b,c,d=p
    return (oval(ink,0,0,10,10)+oval(a,0,-.5,9,9)
        +path(b,'M-8 1Q-9 -7 -2 -9Q7 -10 9 -2L6 3L2 2L-1 6L-6 5Z')
        +path(c,'M-7 -1Q-6 -9 2 -8L6 -5L4 -2L0 -3L-3 1Z')
        +oval(d,-3,-5,2,1.4))

# Globular crowns, with a skirt of roots just visible below the rim.
roots=''.join(turn(poly(ink,-6,10,-7,17,-1,22,-2,16,5,11),i) for i in range(0,360,60))
emit('plum-orb',roots+at(pearl(purple),0,-1,1.85)
     +oval('be70b6',9,-4,2.5,3)+oval('be70b6',6,1,1.6,1.6),52)
emit('halo-orb',roots+at(pearl(ice),0,-1,1.72)
     +path('ad633c','M-19 6Q-10 16 10 5L20 -5L16 3Q-3 21 -18 10Z')
     +path('ffd772','M-19 6Q-5 16 19 -4Q6 15 -16 10Z'),52)
emit('bud-orb',roots+at(pearl(amber),0,-2,1.65)
     +''.join(at(pearl(purple),x,y,s) for x,y,s in [(-11,8,.8),(0,13,.68),(11,10,.62),(15,2,.44)]),52)

# Subsided rims and fissures. Leave a dark throat in each opening.
rim=(path(ink,'M-21 1L-16 -13L-5 -20L7 -17L17 -12L21 3L14 16L-2 20L-16 14Z')
     +path(rock[1],'M-19 2L-14 -12L-5 -17L9 -15L17 -8L18 4L11 14L-3 17L-13 12Z')
     +path(rock[2],'M-19 2L-14 -12L-5 -17L9 -15L16 -8L2 -11L-9 -5L-14 9Z M-9 12L5 8L16 6L11 14L-3 17Z')
     +path(rock[3],'M-14 -12L-5 -17L3 -15L-6 -14L-17 -4Z M-8 12L11 9L4 13Z'))
def throat(p):
    return (path(p[0],'M-13 -3L-4 -12L7 -10L13 -2L9 8L-3 12L-11 7Z')
        +path(p[2],'M-12 1L-5 -8L6 -7L12 -2L7 7L-3 9Z')
        +path(p[3],'M-11 1L-5 -8L6 -7L-3 -4Z M-5 7L9 4L5 8Z')
        +path('170f25','M-9 2L-3 -5L5 -5L9 0L4 6L-4 6Z'))
emit('ember-vent',rim+throat(amber),60)
emit('twin-vent',turn(rim,35)+at(throat(ice),-5,-3,.76)+at(throat(ice),7,6,.58,27),56)
emit('rift-vent',rim+path(ink,'M-16 16L-9 -2L-1 -4L-5 -20L7 -8L19 -13L11 0L5 3L2 19L-3 6Z')
     +path('984977','M-13 12L-7 -1L2 -3L-3 -15L6 -5L16 -10L9 -1L3 2L2 14L-1 3Z')
     +path('ff8ba1','M-9 6L-5 -1L4 -2L1 -8L6 -3L14 -8L8 -1L2 1L2 8L0 1Z'),56)

def tendril(x,y,p,s):
    return (poly(ink,-5,7,x-2,y,x+2,y,3,10,0,15)
            +poly('ae82b2',-2,7,x-1,y,x+1,y,1,10)
            +at(pearl(p),x,y,s))
emit('star-colony',''.join(tendril(x,y,p,.52) for x,y,p in
     [(-13,-9,ice),(3,-14,purple),(14,-1,ice),(-11,9,purple),(7,12,purple)])+at(pearl(amber),0,4,.64),40)
emit('blister-clump',''.join(at(pearl(p),x,y,s) for x,y,s,p in
     [(6,-10,.85,purple),(-9,-6,.73,amber),(12,2,.68,amber),(-12,9,.56,purple),(2,7,1.05,purple)]),42)
def cup(x,y,r,s):
    return at(path(ink,'M-8 -7L-4 10L3 14L9 7L8 -7Z')+poly('824572',-6,-6,-3,9,1,10,3,-6)
        +oval('eea05e',0,-6,8,6)+oval('52223f',0,-6,5,3.5)+oval('ffc876',-3,-3,3,1),x,y,s,r)
emit('cup-cluster',cup(6,-5,28,.93)+cup(-8,1,-31,1)+cup(5,10,15,.66),44)
emit('quill-fan',''.join(turn(poly(ink,-5,8,-6,-3,0,-20,5,-8,4,7)
    +poly('3f6095',-3,5,-4,-3,0,-17,3,-7,1,7)+poly('72d4eb',-4,-3,0,-17,0,-7),r)
    for r in [-88,77,-52,39,-10])+at(pearl(purple),0,8,.8),40)

def stone(p):
    a,b,c,d=p
    return (poly(ink,-17,4,-12,-9,-3,-15,11,-12,17,-2,12,11,1,15,-13,12)
        +poly(a,-15,4,-10,-8,9,-10,15,-2,10,10,0,13,-11,10)
        +poly(b,-15,4,-10,-8,9,-10,14,-3,5,6,-4,9)
        +poly(c,-10,-8,-3,-13,10,-10,5,-1,-5,2,-13,-1)
        +poly(d,-10,-8,-3,-13,7,-10,-4,-9,-11,-4))
emit('shale',stone(rock)+poly(ink,-8,-12,-1,-4,-6,6,-4,-3)+at(stone(rock),13,11,.48),44)
emit('sandstone',at(stone('56404a 896068 b48273 e5b28a'.split()),-6,-3,.9)
     +at(stone('56404a 896068 b48273 e5b28a'.split()),8,8,.67,-14),42)
emit('cyst-stone',stone(purple)+at(pearl(amber),9,-7,.73)+at(pearl(amber),-1,-10,.45)
     +at(pearl(amber),13,3,.41),44)
emit('vein-stone',turn(stone(rock),-20)+path('25203c','M-16 7L-6 -5L2 -3L8 -16L7 1L0 4L-3 14L-5 1Z')
     +path('5fc4ef','M-12 5L-6 -3L3 -1L7 -12L5 0L0 2L-3 9L-4 -1Z'),46)
def shard(x,y,s,r):
    return at(poly(ink,-6,7,-6,-10,0,-19,6,-10,6,7,0,12)
        +poly('563b79',-4,7,-4,-10,0,-16,4,-10,4,7,0,10)
        +poly('9571c2',-4,6,-4,-10,0,-16,0,9)+poly('dfb9ff',-4,-10,0,-16,4,-10,0,-6),x,y,s,r)
emit('crystal-spur',at(stone(rock),0,6,.88)+shard(-9,2,.78,-31)+shard(10,3,.65,39)+shard(1,-1,1.06,8),48)

# Weathered bone, with a violet underside and creeping mycelial cords.
dark,base,bone,sun='574158 99808a d2bba3 f8e2bb'.split()
def plate(d,c=bone,w=2):
    return f'<path fill="#{c}" stroke="#{ink}" stroke-width="{w}" stroke-linejoin="round" d="{d}"/>'

def mold(d,spots):
    cords=''.join(f'<path fill="none" stroke="#{c}" stroke-width="{w}" stroke-linecap="round" d="{d}"/>'
                  for c,w in [('301c43',3.7),('9b539d',1.65)])
    return cords+''.join(at(pearl(p),x,y,r/10) for x,y,r,p in spots)

def relic(name,w,h,art):
    shadow=f'<g opacity=".4" transform="translate(1 3)">{art}</g>'
    # Solid shadow follows the gaps between ribs.
    import re
    save('astral-prop-'+name,h//2,re.sub('#[0-9a-f]{6}', '#150f21',shadow)+art,h,w)


# A bent spinal column with incomplete pairs of hooked ribs.
rib=plate('M-6 2Q-12 -17 2 -31L18 -38L27 -36L13 -32Q-4 -20 4 0Z',base,2.4)
rib+=path(bone,'M-6 -4Q-9 -19 3 -30L18 -37L23 -36L10 -31Q-3 -22 0 -6Z')
rib+=path(sun,'M-6 -10Q-6 -26 11 -33L17 -35L6 -28L-2 -17Z')
chest=''
for i,(x,y,s) in enumerate([(-53,5,.69),(-39,2,.93),(-24,-2,1.05),(-8,-4,1),(8,-4,.91),(24,-2,.76),(39,1,.55)]):
    chest+=at(rib,x,y,s,i*4-12)
    if i!=5:chest+=at('<g transform="scale(1 -1)">'+rib+'</g>',x,y,s*.96,12-i*4)
chest+=plate('M21 -2L30 0L31 11L26 17L26 12L21 14Z')
chest+=plate('M-73 13L-45 -3L-12 -10L21 -8L57 0L77 12L56 11L17 3L-21 4L-54 13Z',dark)
vert=(plate('M-8 -5L-3 -10L3 -8L6 -5L5 2L9 6L2 9L-6 6L-4 1Z',base)
    +path(bone,'M-7 -5L-2 -9L4 -6L3 1L-2 4Z')+path(sun,'M-6 -5L-2 -8L3 -6L-2 -4L-4 0Z'))
for i in range(-5,6):
    chest+=at(vert,i*13,-4+i*i*.55,1.06-abs(i)*.075,i*4)
chest+=mold('M-66 14L-53 6L-37 7L-26 -3L-28 -19L-23 -27M-37 7L-41 20L-38 27M-27 -3L-11 1L0 -5L16 -3L25 5L40 2L48 10M18 -2L21 -16L30 -23M2 -4L3 12L12 24L21 26',
    [(-54,10,4,purple),(-40,5,8,purple),(-33,10,5,ice),(-43,15,4,amber),(-29,-7,6,purple),(-28,-15,3,ice),(-21,-1,3,amber),(6,14,6,purple),(11,21,4,ice),(20,-6,7,purple),(23,-14,4,amber),(28,1,5,ice),(39,3,4,purple)])
relic('rib-cage',160,96,chest)

# A shattered limb with exposed marrow and loose splinters.
shank=(plate('M-9 -17L-5 -23L1 -22L5 -18L11 -18L14 -12L10 -7L4 -6L1 8L-5 3L-9 5L-5 -9Z',base)
    +path(bone,'M-8 -16L-4 -22L2 -20L5 -16L10 -17L12 -13L6 -11L0 -10L-4 1L-3 -10Z')
    +path(sun,'M-7 -16L-3 -21L2 -19L-2 -17L-3 -12Z')+path(dark,'M1 -19L5 -15L10 -16L3 -12Z'))
debris=at(shank,5,-4,1,36)+at(shank,-8,11,.76,222)
debris+=plate('M-23 -7L-19 -14L-13 -12L-10 -4L-17 1Z M7 19L15 10L12 21Z M-3 15L1 14L1 23Z',bone)
debris+=mold('M-22 16L-11 15L-6 7L-7 -2L3 -5L10 -15L17 -17M-7 0L-15 -5L-19 -10M-5 5L4 8L10 6',
    [(-16,-5,5,purple),(-8,2,7,purple),(-13,9,4,ice),(-1,6,4,amber),(8,-10,5,purple),(15,-15,3,ice)])
relic('marrow-shards',64,64,debris)

# Compact barrel chest. Keep the historical map key and the original 96 px canvas.
barrel=''
arch=(plate('M-2 -4Q-31 -10 -34 6L-32 15L-24 21L-26 10Q-23 1 -2 5Z',base)
      +path(bone,'M-3 -3Q-30 -9 -33 7L-30 14L-30 8Q-25 -2 -4 2Z')
      +path(sun,'M-9 -4Q-25 -7 -31 2L-20 -2L-10 -1Z'))
for y,s in [(19,.58),(8,.88),(-4,1.06),(-17,1),(-28,.72)]:
    barrel+=at(arch,0,y,s)+at('<g transform="scale(-1 1)">'+arch+'</g>',0,y,s*.96,-4)
barrel+=plate('M-5 -35L5 -32L4 28L0 39L-5 29Z',dark)
for i in range(-3,4):
    barrel+=at(vert,0,i*11,.94-.09*abs(i),90)
barrel+=mold('M-28 -16L-20 -20L-9 -14L-2 -16L4 0L17 6L23 19M0 0L-6 9L-14 10L-18 17M6 -21L15 -26L21 -24',
    [(-23,-18,6,purple),(-14,-15,4,ice),(-21,-24,3,amber),(13,5,7,purple),(20,9,4,purple),(21,16,3,ice),(-8,9,4,amber),(16,-26,4,purple)])
relic('horned-skull',96,96,turn(barrel,19))

# A single femur with a worn joint and a split condyle.
leg=(plate('M-49 -5L-46 -15L-36 -18L-28 -13L-26 -6Q-4 -2 27 -7L36 -14L45 -12L48 -4L44 1L48 8L41 15L34 14L26 7Q-2 3 -31 9L-38 14L-46 10L-42 1Z',base,2.6)
    +path(bone,'M-48 -5L-44 -14L-36 -16L-30 -12L-27 -4L-7 -2L29 -5L38 -12L45 -9L43 -4L36 0L42 7L37 10L27 4L0 2L-35 6L-39 10L-42 6L-38 0Z')
    +path(sun,'M-46 -6L-42 -13L-34 -13L-40 -10L-43 -4ZM-24 -2L-6 0L24 -4L13 0L-18 2ZM33 -6L38 -11L44 -9L39 -8Z')
    +path(dark,'M45 -2L36 0L42 4L40 1ZM-9 5L-13 0L-8 2L-4 -1L-7 3L-4 5Z'))
leg+=mold('M-41 6L-32 0L-31 -8L-21 -2L-15 3M10 3L17 -3L25 0L31 6L40 9',
    [(-34,-5,6,purple),(-27,-1,4,ice),(-38,2,3,amber),(24,0,5,purple),(31,5,3,ice)])
relic('long-bone',128,64,turn(leg,-16))

# Isolated vertebra with a hollow canal and chipped lateral processes.
joint=(plate('M-21 -6L-13 -5L-8 -11L-4 -20L3 -18L6 -11L12 -6L20 -8L17 2L10 5L8 14L1 17L-9 13L-11 5L-19 3Z',base)
    +path(bone,'M-20 -5L-10 -4L-4 -17L1 -16L5 -8L11 -4L18 -6L14 0L6 1L4 9L-6 10L-10 1L-17 1Z')
    +path(sun,'M-12 -3L-5 -12L-3 -7L-9 -1ZM-7 7L4 5L-1 9Z')
    +path(ink,'M-6 -2L-2 -7L4 -5L6 0L1 4L-5 2Z'))
relic('vertebra',48,48,turn(joint+mold('M-16 0L-9 2L-5 10L5 12',[(-11,1,4,purple),(-7,7,3,ice),(2,12,3,purple)]),-23))

# A three-toed paw, with knuckles still attached.
claw=(plate('M-5 1L-6 -7L-1 -15L9 -21L4 -10L4 -3L0 3Z',base)
    +path(bone,'M-4 0L-5 -7L0 -14L6 -18L0 -8L1 -3Z')+at(vert,0,5,.65))
paw=at(claw,-15,4,.88,-40)+at(claw,-2,-6,1.05,-10)+at(claw,12,1,.95,23)
paw+=at(vert,-3,16,1.15,29)+mold('M-19 6L-8 10L0 2L12 8L17 1M-8 10L-6 19',
    [(-12,8,5,purple),(-6,13,3,ice),(8,6,4,purple),(13,4,2.7,amber)])
relic('talons',64,64,at(paw,0,-1,.93))

# A thin scapula with an eroded opening along the raised ridge.
blade=(plate('M-37 -12L-30 -26L-15 -31L9 -23L20 -12L17 -7L26 -8L40 8L37 20L25 26L13 21L10 13L-17 16L-25 8Z',base,3)
    +path(bone,'M-35 -12L-29 -25L-14 -29L9 -21L15 -12L10 -4L19 -5L33 9L29 15L12 9L-16 13L-23 6Z')
    +path(sun,'M-34 -12L-28 -24L-15 -28L3 -21L-16 -22L-27 -17ZM-28 -10L-12 -9L19 7L-14 -4Z')
    +path(dark,'M-30 -11L-10 -6L21 10L-16 0ZM29 23L22 16L31 17L38 10L36 18Z')
    +path(ink,'M-13 -16L-4 -18L3 -14L5 -7L-7 -10Z M-22 10L-13 5L-17 11Z'))
blade+=mold('M-25 1L-16 5L-6 2L5 6L16 5L22 11L33 13M5 6L10 -7L5 -16',
    [(-18,3,7,purple),(-11,8,4,ice),(-24,-2,3,amber),(11,2,5,purple),(7,-7,3,ice),(26,13,5,purple)])
relic('shoulder-blade',96,96,turn(blade,-13))

# A disarticulated half-cage and a small arcing thorax.
fan=plate('M-50 17L-3 11L45 21L43 28L9 24L-46 28Z',dark)
for x,s,r in [(-43,.8,-23),(-28,1.05,-10),(-12,1.23,0),(5,1.1,12),(22,.93,23),(37,.6,32)]:
    y=16+abs(x)*.12
    fan+=at(rib,x,y,s,r)+at(vert,x,y,.86,r)
fan+=mold('M-43 7L-29 12L-16 18L-2 12L2 -3L16 -10M-18 18L-19 3L-14 -6M-1 12L14 18L28 16L33 9',
    [(-40,9,4,ice),(-24,12,7,purple),(-17,6,4,purple),(-15,-3,3,amber),(2,-2,6,purple),(10,-8,3,ice),(23,17,5,purple),(30,12,3,amber)])
relic('rib-fan',128,96,at(fan,-7,0,.94,-6))
curl=''
for x,y,s,r in [(-28,10,.37,-40),(-20,2,.53,-25),(-10,-3,.64,-13),(0,-4,.65,4),(11,-2,.55,20),(21,3,.44,31),(28,10,.31,49)]:
    curl+=at(rib,x,y,s,r)+at('<g transform="scale(1 -1)">'+rib+'</g>',x,y,s*.8,r+10)+at(vert,x,y,.69,r)
curl+=mold('M-26 6L-17 2L-12 -9L-1 -10L4 0L17 6L22 12',
    [(-18,1,5,purple),(-11,-8,3,ice),(0,-9,4,purple),(12,4,4,amber),(18,7,3,purple)])
relic('curved-ribs',96,64,curl)
