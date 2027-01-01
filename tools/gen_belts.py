"""Conveyor decks, facing east. The straight and the bend share a 32px phase."""
from gen_block_sprites import save, poly, box, turn

frames=16

# Blighted metal and bioluminescent inlays, shared with the gravity fittings.
GRAVITY_INK, GRAVITY_TRACK, GRAVITY_STEP = '211c35 38314e 50425f'.split()
GRAVITY_PLATE, GRAVITY_EDGE, GRAVITY_LIP = '716180 9992aa c7d4db'.split()
GRAVITY_VEIN, GRAVITY_TIP = '397988 79e1d6'.split()
GRAVITY_HOT, GRAVITY_GLOW = 'f57258 ffbd7c'.split()

def deck(fast,shape,frame,armored=False):
    if fast:
        ink,track,step = GRAVITY_INK,GRAVITY_TRACK,GRAVITY_STEP
        steel,edge = GRAVITY_PLATE,GRAVITY_EDGE
        shade,light,lamp = GRAVITY_VEIN,GRAVITY_TIP,GRAVITY_GLOW
    else:
        ink,track,step,steel,edge,shade,light,lamp='30303c 464858 5b6070 798092 b6bfca c28a48 ffce70 fff0aa'.split()
    if shape==1:
        # Top input, east output. A short 45-degree chamfer leaves straight
        # sides flush with their neighbours. Only the treads move.
        def outline(c,r):
            a=16-r
            t=round(r*.28)
            return poly(c,a,-16,16,-16,16,-a,a+t,-a,a,-a-t)
        def arrow(w):
            return poly('605370' if fast else '696e7d',-5,-w,-1,-w,5,0,-1,w,-5,w,1,0)
        art=outline(ink,32)+outline(steel,31)+outline(edge,30)+outline(steel,29)
        if armored:
            art+=outline(ink,27)+outline(edge,26)+outline(steel,25)
        span=8 if armored else 11
        art+=outline(ink,17+span)+outline(track,16+span)
        # Follow a quadratic bend, tangent to both straight portions.
        # Clip at the tile mouths so that mirrored turns use the same frame.
        art+='<defs><clipPath id="tile"><rect x="-16" y="-16" width="32" height="32"/></clipPath></defs><g clip-path="url(#tile)">'
        for x in range(-32+(frame%8)*2,32,16):
            ang=90 if x<=-8 else 0 if x>=8 else 45-45*x/8
            px,py=(0,x) if x<=-8 else (x,0) if x>=8 else ((x+8)**2/32,-(x-8)**2/32)
            art+=f'<g transform="translate({px} {py}) rotate({ang})">'+arrow(span)+'</g>'
        art+='</g>'
        art+=outline(ink,16-span)+outline(steel,15-span)+outline(edge,13-span)+outline(ink,12-span)
        return art
    def surface(c,*xy):
        # Clip in longitudinal coordinates before wrapping the moving tread.
        points=list(zip(xy[::2],xy[1::2]))
        for side in (-1,1):
            clipped=[]
            for i,(x,y) in enumerate(points):
                a,b=points[i-1]
                if (side*a>16)!=(side*x>16):
                    clipped.append((side*16,b+(side*16-a)*(y-b)/(x-a)))
                if side*x<=16:clipped.append((x,y))
            points=clipped
        if len(points)<3:return ''
        return poly(c,*(v for p in points for v in p))
    def band(c,x,y,w,h):
        return surface(c,x,y,x+w,y,x+w,y+h,x,y+h)
    art=band(track,-16,-16,32,32)
    for pos in range(-32+frame*2,33,32):
        for x in (pos-8,pos,pos+8,pos+16):
            art+=surface(step,x-4,-11,x+2,-11,x+6,0,x+2,11,x-4,11,x,0)
        # Broad gold arrowhead or paired cyan flight feathers.
        if fast:
            for x in (pos-5,pos+2):
                art+=surface(shade,x-4,-8,x,-8,x+6,0,x,8,x-4,8,x+1,0)
                art+=surface(light,x-4,-8,x-2,-8,x+4,0,x-2,8,x-4,8,x+1,0)
            art+=band(steel,pos+11,-2,4,4)
        else:
            art+=surface(shade,pos-6,-8,pos,-8,pos+8,0,pos,8,pos-6,8,pos+1,0)
            art+=surface(light,pos-6,-8,pos-2,-8,pos+5,0,pos-2,8,pos-6,8,pos+1,0)
            art+=surface(edge,pos-12,-4,pos-9,-4,pos-6,0,pos-9,4,pos-12,4,pos-9,0)
    def guard(side):
        # Interlocking ice-steel plates follow the same arc as the moving bed.
        plate,lip,shadow=(GRAVITY_EDGE,GRAVITY_LIP,GRAVITY_STEP) if fast else ('a1b4c5','d9edfa','5d6c80')
        def facet(color,*pts):
            return surface(color,*(v*side if i%2 else v for i,v in enumerate(pts)))
        a=band(ink,-16,side*8,32,side*8)
        a+=band(shadow,-16,side*10,32,side*5)
        a+=band(plate,-16,side*12,32,side*2)
        for x in (-8,8):
            a+=facet(ink,x-8,15,x-4,9,x+4,9,x+8,15)
            a+=facet(plate,x-7,15,x-4,10,x+3,10,x+7,15)
            a+=facet(lip,x-7,15,x-4,10,x+3,10,x+4,12,x-3,12)
            a+=facet(shadow,x+1,10,x+4,10,x+7,15,x+4,15)
        a+=facet(ink,-6,9,-3,7,3,7,6,9,3,14,-3,14)
        a+=facet(GRAVITY_HOT if fast else shade,-4,9,-2,8,2,8,4,9,2,12,-2,12)
        return a+band(lamp if fast else light,-2,side*8,4,side*2)
    def rail(side):
        if armored:return guard(side)
        a=band(ink,-16,side*11,32,side*5)
        a+=band(steel,-16,side*12,32,side*3)
        a+=band(edge,-16,side*14,32,side)
        a+=surface(ink,-7,side*11,7,side*11,4,side*16,-4,side*16)
        a+=band(GRAVITY_HOT if fast else shade,-4,side*12,8,side*3)+band(lamp,-3,side*13,6,side*2)
        return a
    if shape<2 or shape>4:
        return art+rail(-1)+rail(1)
    # Junctions use open mouths and radiused corner posts instead of crossing rails.
    if shape==2:art+=rail(-1)
    if shape==4:art+=turn(rail(-1),-90)
    pad=box(track,-11,-16,22,7)
    for flip in (-1,1):
        pad+=poly(ink,flip*11,-16,flip*16,-16,flip*16,-11,flip*13,-11,flip*11,-13)
        pad+=poly(steel,flip*12,-16,flip*15,-16,flip*15,-12,flip*13,-12,flip*12,-13)
    for y in range(-48+frame*2,0,16):
        if -20<=y<=-10:pad+=poly(light,-6,y-2,0,y+1,6,y-2,6,y,0,y+3,-6,y)
    return art+turn(pad,180)+(pad if shape>=3 else '')

if __name__=='__main__':
    for name in ('traction-belt','gravity-belt','traction-armored-belt','gravity-armored-belt'):
        for shape in range(7):
            for frame in range(frames if shape<=4 else 4):
                art=deck(name.startswith('gravity-'),shape,frame,'armored' in name)
                save(f'{name}-{shape}-{frame}',16,art,32)
                if shape==frame==0:save(name,16,art,32)
