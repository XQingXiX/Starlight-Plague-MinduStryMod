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
