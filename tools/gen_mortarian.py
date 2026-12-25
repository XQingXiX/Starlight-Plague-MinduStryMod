"""Mortarian's 32px terrain. Reference palette only, all tile geometry is generated locally."""
from random import Random
from gen_block_sprites import save, poly, box

rng = Random(73091)
r, pick = rng.randint, rng.choice

def flecks(colors, count, size=1):
    return ''.join(box(pick(colors), r(-16,15), r(-16,15), r(1,size+1), r(1,size)) for _ in range(count))

def chip(c,x,y,w,h):
    return poly(c,x,y+2,x+3,y,x+w,y,x+w-2,y+h-1,x+w-5,y+h,x-2,y+h)

def crystal(x,y,blue):
    a,b,c = ('335270','2e9299','78d6df') if blue else ('854573','ed5d53','ffa45e')
    return (poly(a,x-3,y+2,x-2,y-1,x+2,y-3,x+3,y+2,x,y+3)
        +poly(b,x-2,y+1,x,y-2,x+2,y-2,x+1,y+1,x-1,y+2)+box(c,x,y-1,1,2))

def terrain(kind,i):
    base={'sand':'87809b','water':'294b69','slate':'514660','grass':'594369'}
    art=box(base[kind],-16,-16,32,32)
    if kind=='sand':
        for _ in range(5):
            x,y=r(-20,12),r(-16,15)
            art+=poly('7b748f',x,y+2,x+7,y+2,x+10,y,x+17,y,x+12,y+2,x+9,y+4,x+2,y+4)
            art+=box('9992a8',x+3,y+4,5,1)
        art+=flecks(['736982','a39caf','928ba4'],27)
        if i%3==0: art+=chip('70667f',-5,2,7,4)+chip('aaa4b6',-5,1,6,3)
    if kind=='water':
        for _ in range(7):
            x,y=r(-18,12),r(-15,15)
            art+=chip(pick(['294862','2b506e','2b536e']),x,y,r(8,16),4)
        if i in (2,4):art+=box('3c687e',-4,1,8,1)+box('39627c',2,0,6,1)
    if kind=='grass':
        for _ in range(17):
            x,y=r(-17,15),r(-18,15)
            art+=chip(pick(['523c64','634c72','604667','654775']),x,y,r(5,10),r(4,7))
        for _ in range(7):
            x,y=r(-16,13),r(-12,14)
            art+=poly('443652',x,y,x-1,y-4,x+2,y-1,x+5,y-5,x+4,y-1,x+2,y+1)
            art+=poly(pick(['82638a','755584','8c6290']),x,y,x+1,y-3,x+2,y-1,x+6,y-6,x+3,y)
        art+=flecks(['806380','4b395d','957090'],14)
        if i in (2,7):
            x,y=r(-10,10),r(-10,10)
            art+=crystal(x,y,i%2)+box('70b2be' if i%2 else 'd47868',x+4,y-3,2,2)
    if kind=='slate':
        for _ in range(8):
            x,y=r(-19,14),r(-18,12)
            art+=chip(pick(['493e57','5d4e6b','594d6a']),x,y,r(6,16),r(4,9))
        art+=flecks(['41384f','6b5978','615274'],18,2)
    return art

for kind,n in [('water',5),('sand',7),('slate',6),('grass',9)]:
    for i in range(1,n+1):
        save(f'astral-{kind}{i}',16,terrain(kind,i),32)

# Continuous 8x8 field with shallow, chipped ledges. Wrap facets across atlas cuts.
from wall_masks import wall_masks
from gen_block_sprites import turn

rng.seed(9417)
cells = [[] for _ in range(64)]
for i in range(280):
    x,y=r(0,255),r(0,255)
    w,h=r(6,23),r(4,14)
    c=pick(['5f5271','635674','544965','514662','605473','594b68'])
    art=poly(c,0,h*.6,w*.32,1,w*.66,2,w,0,w*.83,h*.62,w*.5,h,w*.26,h*.8,1,h)
    if i%6==0:
        art+=poly('736282',0,h*.6,w*.32,1,w*.66,2,w*.32,3)
    for row in range(y//32,(y+h)//32+1):
        for col in range(x//32,(x+w)//32+1):
            cells[(row%8)*8+col%8].append(f'<g transform="translate({x-col*32-16} {y-row*32-16})">{art}</g>')
for i,layers in enumerate(cells,1):
    save(f'astral-cliff{i}',16,box('5a4d6b',-16,-16,32,32)+''.join(layers),32)

# Each open face has a broken inner lip and a slate-colored toe. Joined faces
# continue to the tile boundary. Concave notches only appear at missing diagonals.
for index,mask in enumerate(wall_masks):
    art=''
    for side in range(4):
        def joined(offset):
            return mask & (1<<((side*2+offset)%8))
        rim=''
        light=side in (0,1)
        c='796989' if light else '40364f'
        if not joined(0):
            a=-16 if joined(2) else -9
            b=16 if joined(-2) else 9
            rim+=poly(c,16,-16,16,16,10,b,11,7,8,3,9,0,12,-3,12,-6,10,a)
            rim+=poly('8a7999' if light else '493d58',16,-16,16,16,13,b,14,6,12,2,14,-2,14,-6,13,a)
            rim+=poly('514660',16,-16,16,16,15,b,14,8,15,4,15,-5,14,-9,15,a)
        if not joined(0) and not joined(2):
            rim+=poly('514660',9,-16,16,-16,16,-9,14,-10,12,-13)
        if joined(0) and joined(2) and not joined(1):
            rim+=poly(c,10,-16,16,-16,16,-10,12,-12)
            rim+=poly('514660',14,-16,16,-16,16,-14)
        art+=turn(rim,-90*side)
    save(f'astral-cliff-{index}',16,art,32)

# Infected terrain. Draw on a wrapping 256 px canvas so veins, sand ripples
# and rock shelves can cross tile boundaries without restarting every 32 px.
from math import cos, sin, pi, floor

def stroke(color, width, points):
    coords=' '.join(f'{x:.1f},{y:.1f}' for x,y in points)
    return f'<polyline points="{coords}" fill="none" stroke="#{color}" stroke-width="{width}" stroke-linejoin="bevel"/>'

def stamp(x,y,art,bounds):
    left,top,right,bottom=bounds
    for row in range(floor((y+top)/32),floor((y+bottom)/32)+1):
        for col in range(floor((x+left)/32),floor((x+right)/32)+1):
            cells[(row%8)*8+col%8].append(f'<g transform="translate({x-col*32-16} {y-row*32-16})">{art}</g>')

def scatter(art,bounds):
    stamp(r(0,255),r(0,255),art,bounds)

def spores(x,y,water=False):
    shade,rim,tip=('235569','347679','60a99b') if water else ('4c3054','955070','e49488')
    for ox,oy,s in [(0,0,7),(5,-3,4),(-4,-3,3)]:
        art=box(shade,0,1,s,s, s//3)+box(rim,0,0,s,s-1,s//3)+box(tip,1,1,max(1,s//2),1)
        stamp(x+ox,y+oy,art,(0,0,s,s+1))

def vein(x,y,angle,n,colors,branch=True):
    pts=[(0,0)]
    for i in range(n):
        angle+=rng.uniform(-.75,.75)
        step=r(5,12)
        pts.append((pts[-1][0]+step*cos(angle),pts[-1][1]+step*sin(angle)))
        if branch and i%3==1:
            vein(x+round(pts[-1][0]),y+round(pts[-1][1]),angle+pick([-1,1]),r(2,4),colors,False)
    a,b=zip(*pts)
    art=stroke(colors[0],4 if branch else 2,pts)+stroke(colors[1],1.7 if branch else .8,pts)
    if branch:
        art+=stroke(colors[2],1,pts[2:5])
    stamp(x,y,art,(min(a)-3,min(b)-3,max(a)+3,max(b)+3))

def shelf(palette,w,h):
    dark,base,mid,lit=palette
    a,b=r(2,w//3),r(w//2,w-3)
    return (poly(dark,0,h//2,a,2,b,0,w,h//3,w-3,h-2,a,h+2,1,h)
        +poly(base,0,h//2,a,2,b,0,w,h//3,b,h-2,a,h,1,h-2)
        +poly(mid,0,h//2,a,2,b,0,w,h//3,b,h//2,a+1,h-3)
        +poly(lit,0,h//2,a,2,b,0,a+1,4))

def infected(kind,seed,base):
    rng.seed(seed)
    for cell in cells: cell.clear()
    if kind in ('tainted-sand','bloom-water'):
        wet=kind=='bloom-water'
        for _ in range(210 if wet else 245):
            w=r(12,42)
            h=r(2,5)
            c=pick(['255564','295e6a','245162']) if wet else pick(['976b80','92677a','9e7182'])
            light=pick(['387781','306472']) if wet else pick(['bc8891','b7828a'])
            art=poly(c,0,h,w//3,h-1,w//2,0,w,0,w-5,2,w//2+2,2,w//3,h+2,4,h+2)
            art+=stroke(light,1,[(3,h+2),(w//3,h+2),(w//2+2,2),(w-6,2)])
            scatter(art,(-1,-1,w+1,h+4))
        if wet:
            # Floating teal films, open contours and broken ripple highlights.
            for _ in range(29):
                w=r(14,33)
                art=poly('306f74',0,7,7,2,w-5,0,w,3,w-8,7,5,10)
                art+=stroke('44968b',1.6,[(0,7),(7,2),(w-5,0),(w,3),(w-8,7)])
                art+=stroke('68b3a0',1,[(6,3),(12,2),(17,2)])
                x,y=r(0,255),r(0,255)
                stamp(x,y,art,(-1,-1,w+1,11))
                if r(0,2)==0: spores(x+3,y+3,True)
        else:
            for _ in range(13):
                x,y=r(0,255),r(0,255)
                vein(x,y,rng.random()*2*pi,6,('865972','734763','cc8689'))
                spores(x,y)
    elif kind=='spore-moss':
        for _ in range(660):
            scatter(chip(pick(['56375b','6c4068','66365a','503356']),0,0,r(7,16),r(5,10)),(-2,0,17,11))
        for _ in range(30):
            x,y=r(0,255),r(0,255)
            vein(x,y,rng.random()*2*pi,8,('442a4e','904b77','bd6888'))
            spores(x,y)
        for _ in range(140):
            scatter(poly('85456c',0,6,1,0,3,4,7,1,5,6)+poly('b16281',1,1,3,4,2,5), (0,0,8,7))
    else:
        cliff=kind!='vein-slate'
        ramp={'vein-slate':'302c49 42395a 494261 5a5272',
              'cyst-crag':'493046 87536c a46579 c4868a',
              'reef-crag':'253345 446777 59818a 80a59e'}[kind].split()
        for _ in range(245 if cliff else 295):
            w,h=r(14,36),r(9,23)
            scatter(shelf(ramp,w,h),(0,0,w,h+3))
        for _ in range(14 if cliff else 19):
            x,y=r(0,255),r(0,255)
            rose=kind=='cyst-crag'
            vein(x,y,rng.random()*2*pi,8,('542f4b','bd6077','ffafa0') if rose else ('28273f','427380','65b4ab'))
            if rose: spores(x,y)
            else: stamp(x,y,crystal(0,0,True),(-3,-3,4,4))
    for _ in range(490):
        scatter(box(pick({'tainted-sand':['ca9192','84596c'],'bloom-water':['3d7a7c','316675'],
            'spore-moss':['b36880','6e485d'],'vein-slate':['66587b','352c48'],
            'cyst-crag':['c78d8b','653d59'],'reef-crag':['8fb1a8','354458']}[kind]),0,0,r(1,3),1),(0,0,3,1))
    for i,layers in enumerate(cells,1):
        save(f'astral-{kind}{i}',16,box(base,-16,-16,32,32)+''.join(layers),32)

for seed,(kind,base) in enumerate([('tainted-sand','a97a86'),('bloom-water','275967'),
        ('spore-moss','603758'),('vein-slate','413953'),('cyst-crag','805069'),('reef-crag','466777')]):
    infected(kind,8172+seed,base)

# Exposed cliff edges have a bright broken lip, a stepped face and a basal shadow.
for kind,palette in [('cyst-crag','38253c 5b344d 86475f bc7280 e6a090'),
                     ('reef-crag','202537 303e54 456175 6e9a9b 9fc5ad')]:
    toe,deep,face,lit,lip=palette.split()
    for index,mask in enumerate(wall_masks):
        art=''
        for side in range(4):
            def join(d): return mask & (1<<((2*side+d)%8))
            rim=''
            high=side in (0,1)
            if not join(0):
                a=-16 if join(2) else -9
                b=16 if join(-2) else 9
                rim+=poly(lit if high else deep,16,-16,16,16,9,b,10,7,7,4,8,1,11,-2,10,-7,9,a)
                rim+=poly(face,16,-16,16,16,12,b,13,7,10,4,11,2,13,-1,12,-6,12,a)
                rim+=poly(toe,16,-16,16,16,14,b,15,7,13,4,15,1,14,-6,14,a)
                rim+=stroke(lip if high else lit,1.3,[(9,a),(10,-7),(11,-2),(8,1),(7,4),(10,7),(9,b)])
                rim+=poly(deep,10,-7,14,-5,14,-2,12,-4)
            if not join(0) and not join(2):
                rim+=poly(toe,8,-16,16,-16,16,-8,13,-10,11,-13)
            if join(0) and join(2) and not join(1):
                rim+=poly(lit if high else deep,8,-16,16,-16,16,-8,12,-10,11,-13)
                rim+=poly(toe,13,-16,16,-16,16,-13)
            art+=turn(rim,-90*side)
        save(f'astral-{kind}-{index}',16,art,32)

# Depth bands share the same wide ripples. Sand is visible under the shoals,
# while the two deep-water palettes have long, darker submerged currents.
def water_band(kind, seed, palette, shoal=False, bloom=False):
    base, low, mid, high, flash = palette.split()
    rng.seed(seed)
    for cell in cells: cell.clear()
    if shoal:
        for _ in range(120):
            w,h=r(9,31),r(3,8)
            scatter(shelf([low,base,mid,high],w,h),(-1,-1,w+1,h+3))
        for _ in range(90):
            w=r(2,6)
            scatter(chip(low,0,1,w+3,4)+chip(mid,0,0,w+3,3)+box(high,1,0,w,1),(-3,-1,w+5,6))
    else:
        for _ in range(56):
            w=r(24,63)
            scatter(poly(low,0,9,12,4,w-16,5,w,0,w-6,6,w-22,10,9,9),(-1,-1,w+1,11))
    for _ in range(132 if shoal else 79):
        w=r(18,44)
        pts=[(0,5),(w*.25,5),(w*.45,1),(w*.74,2),(w,0)]
        art=stroke(mid,3,pts)+stroke(high,1,pts[1:])
        if r(0,4)==0: art+=stroke(flash,1.2,pts[1:3])
        scatter(art,(-2,-2,w+2,8))
    if bloom:
        # Small broken surface films around drifting spore sacs.
        for _ in range(22 if shoal else 14):
            x,y=r(0,255),r(0,255)
            w=r(12,27)
            film=stroke(high,1.6,[(1,7),(0,5),(6,1),(w-5,0),(w,3),(w-6,6)])
            stamp(x,y,film,(-1,-1,w+1,9))
            for a,b,s in [(3,4,5),(8,6,3),(10,2,2)]:
                stamp(x+a,y+b,box(low,0,0,s,s,1)+box(flash,1,0,s-2 if s>2 else 1,2),(-1,-1,s+1,s+1))
    for i,layers in enumerate(cells,1):
        save(f'astral-{kind}{i}',16,box(base,-16,-16,32,32)+''.join(layers),32)

water_band('shoal',12311,'517991 42677e 628ba0 79a6b6 abd4da',True)
water_band('bloom-shoal',12312,'4b898a 376971 609b92 82b6a2 c3dfaa',True,True)
water_band('deep-sea',12313,'162944 12243d 1b324f 203e5c 315570')
water_band('bloom-deep-sea',12314,'173345 122a40 193e4e 23555e 489486',False,True)
