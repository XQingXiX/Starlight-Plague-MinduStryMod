"""Mortarian cores. Eight construction units per tile, upper right light source."""
from gen_block_sprites import save, poly, box, repeat, turn, ring

def diamond(c,r):
    return poly(c,0,-r,r,0,0,r,-r,0)

def mirror(art):
    return art+'<g transform="scale(-1 1)">'+art+'</g>'

def star(c,r,n):
    return repeat(poly(c,-n,-n,-1,-r,1,-r,n,-n,n,n,-n,n))

def half(art):
    return '<clipPath id="lit"><path d="M-60 -60H60V60Z"/></clipPath><g clip-path="url(#lit)">'+art+'</g>'

def emit(name,r,art):
    save(name,r,art,r*8)

def structure(t,r,bright):
    # All coloured channels run through the frame. The visible team mask occupies
    # the brightest facets, with baked-in material colours on either side.
    if t==0:
        dark,body,edge,shine,metal,accent=('73737e 9899a2 b4b8be d1c6a1 e3b65e ffdb86' if bright else
            '50515d 71727e 96969f b4a589 ba7d49 dba451').split()
    elif t==1:
        dark,body,edge,shine,metal,accent=('5d6676 8a98ac b1bbc6 c6d5d9 7cb8cd a4e2ec' if bright else
            '414957 657181 8996a8 98adbb 527995 679fb5').split()
    elif t==2:
        dark,body,edge,shine,metal,accent=('605669 918494 b4abb5 edb99c e8ab69 ffda8b' if bright else
            '453e52 6d5e72 908396 c97966 b86555 e99554').split()
    else:
        dark,body,edge,shine,metal,accent=('545669 878b9f b1b9c4 a1d7d7 53b9c5 89e3dc' if bright else
            '3c4052 60687e 8791a4 739cae 3a8199 4da7b6').split()
    hot='ffb16a' if bright else 'd37556'
    glow='ffdb80' if bright else 'e89961'
    art=box(body if t==0 else dark,-r,-r,2*r,2*r,0 if t<2 else 3)
    if t==0:
        # Compact mineral press with wide corner castings and an inset collar.
        corner=poly(edge,-20,-20,-9,-20,-9,-15,-15,-9,-20,-9)
        corner+=poly(body,-17,-15,-15,-17,-10,-17,-10,-15,-15,-10,-17,-10)
        corner+=box(dark,-15,-15,3,3,1)
        rail=poly(metal,-9,-20,-6,-20,-6,-15,-14,-7,-14,-4,-17,-4,-17,-9,-9,-17)
        socket=box(edge,-6,-20,12,6,2)+box(body,-4,-19,8,4,2)
        art+=repeat(corner+mirror(rail)+socket)
        art+=ring(edge,14)+ring(metal,12)+ring(body,10)+ring(dark,8)
        art+=repeat(poly(body,-5,-20,5,-20,5,-17,2,-14,-2,-14,-5,-17))
        art+=repeat(poly(shine,-3,-14,3,-14,3,-11,1,-9,-1,-9,-3,-11))
        art+=box(metal,-6,-6,12,12,3)+diamond(accent,5)
    elif t==1:
        # Two sliding tungsten cheek plates on either side of each loading port.
        corner=poly(edge,-24,-24,-12,-24,-12,-20,-20,-12,-24,-12)
        corner+=poly(body,-23,-23,-15,-23,-15,-21,-21,-15,-23,-15)
        corner+=poly(dark,-19,-21,-17,-21,-17,-19,-19,-17,-21,-17,-21,-19)
        rail=poly(metal,-12,-24,-8,-24,-8,-19,-14,-13,-14,-9,-17,-9,-17,-15,-12,-20)
        plate=poly(edge,-8,-24,8,-24,8,-18,5,-15,-5,-15,-8,-18)
        plate+=box(body,-5,-22,10,6,2)+box(accent,-3,-21,6,3,1)
        art+=repeat(corner+mirror(rail)+plate)
        art+=repeat(poly(body,-13,-17,-7,-17,-7,-11,-11,-7,-17,-7,-17,-13))
        art+=ring(body,16)+ring(dark,13)
        art+=repeat(poly(edge,-14,-10,-10,-14,-6,-14,-6,-11,-11,-6,-14,-6))
        art+=repeat(poly(metal,-3,-16,3,-16,3,-11,6,-8,-6,-8,-3,-11))
        art+=repeat(poly(shine,-6,-24,6,-24,6,-22,4,-20,-4,-20,-6,-22)+box(metal,-3,-22,6,4,2))
        art+=diamond(shine,10)+box(body,-7,-7,14,14,3)+diamond(metal,7)
    elif t==2:
        # Flared slag channels turn into a single gold band around the center.
        corner=poly(body,-28,-25,-25,-28,-12,-28,-12,-24,-24,-12,-28,-12)
        corner+=poly(edge,-26,-23,-23,-26,-16,-26,-16,-23,-23,-16,-26,-16)
        corner+=poly(dark,-24,-22,-22,-24,-19,-24,-19,-22,-22,-19,-24,-19)
        rail=poly(metal,-17,-28,-12,-28,-12,-25,-7,-20,-7,-15,-11,-15,-11,-19,-17,-25)
        fin=poly(edge,-7,-27,-5,-25,-5,-20,-2,-17,-2,-14,-6,-14,-9,-17,-9,-22,-12,-25,-12,-28,-8,-28)
        art+=repeat(corner+mirror(rail+fin))
        art+=repeat(box(body,-4,-28,8,12,2)+box(hot,-3,-26,6,8,2))
        art+=repeat(poly(shine,-21,-14,-14,-21,-11,-18,-11,-15,-16,-10,-19,-10))
        art+=repeat(poly(metal,-19,-15,-15,-19,-7,-11,-11,-7))
        art+=ring(body,15)+ring(dark,12)
        art+=repeat(poly(accent,-6,-15,6,-15,3,-12,-3,-12))
        art+=box(metal,-10,-10,20,20,4)+box(hot,-8,-8,16,16,3)
        art+=repeat(poly(glow,-8,-6,-6,-8,-3,-8,0,-5,3,-8,6,-8,8,-6,8,-3,5,0,-5,0,-8,-3))
        art+=diamond(hot,5)
    else:
        # The center tier has a split shell with two staggered rows of radial clamps.
        corner=poly(body,-36,-32,-32,-36,-15,-36,-15,-32,-32,-15,-36,-15)
        corner+=poly(edge,-36,-32,-32,-36,-22,-36,-22,-32,-32,-22,-36,-22)
        corner+=poly(body,-34,-31,-31,-34,-26,-34,-26,-31,-31,-26,-34,-26)
        corner+=poly(metal,-36,-24,-24,-36,-19,-36,-36,-19)
        corner+=poly(dark,-28,-21,-21,-28,-17,-28,-17,-25,-25,-17,-28,-17)
        corner+=poly(accent,-25,-20,-20,-25,-15,-20,-20,-15)
        corner+=poly(metal,-22,-18,-18,-22,-10,-14,-14,-10)
        rail=poly(metal,-19,-36,-14,-36,-14,-32,-8,-26,-8,-17,-12,-17,-12,-24,-19,-31)
        rail+=poly(edge,-13,-35,-10,-35,-6,-31,-6,-26,-13,-33)
        rail+=poly(shine,-17,-24,-14,-21,-14,-17,-17,-14,-21,-14,-24,-17)
        rail+=poly(dark,-21,-17,-17,-21,-14,-18,-18,-14)
        cap=box(body,-6,-36,12,14,3)+box(dark,-4,-34,8,10,2)
        cap+=poly(hot,-4,-29,0,-25,4,-29,4,-25,0,-21,-4,-25)
        cap+=box(glow,-3,-34,6,4,1)
        art+=repeat(corner+mirror(rail)+cap)
        art+=repeat(mirror(poly(body,-12,-36,-8,-36,-6,-34,-6,-30,-12,-36)))
        art+=repeat(poly(edge,-8,-22,-4,-22,0,-18,4,-22,8,-22,8,-17,4,-13,-4,-13,-8,-17))
        art+=ring(body,17)+ring(dark,14)
        art+=repeat(poly(accent,-7,-17,7,-17,4,-14,-4,-14))
        art+=repeat(poly(metal,-14,-11,-11,-14,-7,-14,-14,-7))
        art+=box(body,-11,-11,22,22,3)+turn(star(hot,14,5),45)+star(glow,13,5)+star(hot,8,3)
    return art

for t,kind in enumerate(['pyrite','tungsten','nova','flare']):
    r=[20,24,28,36][t]
    name='core-'+kind
    emit(name,r,structure(t,r,False)+half(structure(t,r,True)))
    white='ffffff'
    # Orthogonal steps give exact team-colour texels even at the sloped edges.
    span=[2,4,3,5][t]
    team=''
    for j in range(4*span):
        width=round(4*span-(j+.5)*[.65,1,.65,.85][t])*.25
        team+=box(white,-width,j*.25,2*width,.25)+box(white,-width,-(j+1)*.25,2*width,.25)
    w=[3,2,2,3][t]
    y=[-19,-15,-26,-34][t]
    team+=repeat(box(white,-w,y+.5 if t==0 else y+1,2*w,2))
    emit(name+'-team',r,team)
    for i in (1,2):
        w=5+t
        hull=box('696b7b' if i==1 else '4b4c5b',r-6,-w-2,9,2*w+4,2)
        hull+=box('9195a4',r-5,-w,7,2*w,1)+box('e69863',r,-w,3,2*w,1)
        hull+=box('ffda82',r+1,1-w,2,2*w-2)
        emit(name+'-thruster'+str(i),r+3,hull)
