"""Astral sprites. Hull spans 64 units, weapon spans 32, foundry spans 112."""
from gen_block_sprites import save, box, poly, ring, repeat, W

K,D,S,M,L,H = '373744 505263 686d81 898fa3 aeb9c9 d8e2e9'.split()
O,G,Y = 'bd624b ff945b ffdb88'.split()
B,C,I = '38789d 55cede b6f6ff'.split()
V,P = '7273bb b0acff'.split()

def at(s,x,y,k=1):
    return f'<g transform="translate({x} {y}) scale({k})">{s}</g>'

def pair(s):
    return s+'<g transform="scale(-1 1)">'+s+'</g>'

def star(c,r):
    return at(poly(c,0,-6,2,-2,6,0,2,2,0,6,-2,2,-6,0,-2,-2),0,0,r/6)

def pin(x,y,r,c):
    return at(ring(K,r)+ring(S,r*.72)+ring(c,r*.42),x,y)

# Each drawing describes the starboard side, looking forward (-Y).
# Extend colour facets to the silhouette.
def blade(*p):
    return poly(S,*p)

def light(*p):
    return poly(L,*p)

def mid(*p):
    return poly(M,*p)

def drive(x,y,w):
    return at(box(B,-5,-2,10,6,2)+box(C,-5,0,10,3,1)
              +box(S,-5,-8,10,8,2)+box(M,-5,-8,10,5,2)+box(L,-3,-8,6,2),x,y,w/10)

# Attack line. Each wing carries a bearing at (13.76,-4.8).


def wing(t):
    if t==2:  # single swept knife, short inner stabilizer
        return (blade(3,-15,18,-6,29,19,14,10,8,17,3,12)
            +mid(4,-13,17,-6,29,19,15,5,6,9)
            +light(6,-13,18,-6,26,12,15,-1,6,-5)
            +poly(azure,13,2,24,12,25,15,13,7)
            +poly(Y,17,-6,20,-2,20,2,17,-1))
    if t==4:  # forward scythes; split trailing edge
        return (blade(3,-6,16,-10,29,-26,26,1,21,6,22,12,10,8,6,16)
            +mid(5,-5,17,-9,29,-26,23,1,16,6,5,3)
            +light(16,-10,29,-26,26,-14,19,-4,12,-2)
            +poly(azure,20,-1,27,-12,26,-5,20,4)
            +poly(sky,21,-3,27,-12,26,-8,21,-1)
            +mid(6,4,16,5,22,12,12,9,9,14)
            +poly(Y,10,3,14,4,18,8,14,7))
    if t==6:  # armored bomb bays with forked exhaust vanes
        return (poly(D,3,-12,15,-16,26,-3,23,12,12,21,4,11)
            +blade(7,-9,17,-17,30,1,30,11,24,6,26,17,17,11,12,26,8,19)
            +mid(15,-15,19,-14,30,1,30,8,22,0,24,12,13,5)
            +light(17,-17,30,1,30,4,17,-9)
            +poly(azure,20,-4,28,4,28,8,20,1)
            +poly(G,17,4,22,9,22,13,17,9)
            +drive(14,16,9)+mid(8,0,17,6,12,26,10,12)
            +light(9,3,14,7,12,21,11,10)
            +poly(Y,10,6,14,9,13,12,10,10))
    raise ValueError(t)

def polar():
    # Forward-swept gun deck over two separated, aft-swept engine spars.
    wing=(blade(4,-4,13,-6,26,12,26,18,5,9)
        +mid(6,-2,14,-3,26,12,26,15,10,6)
        +light(9,-3,14,-3,26,12,21,9)
        +poly(azure,11,2,23,11,23,14,11,6)
        +drive(16,15,7)
        +blade(5,-13,26,-19,30,-23,29,-5,7,3)
        +mid(6,-12,26,-19,30,-23,27,-6,7,-1)
        +light(7,-12,26,-19,30,-23,29,-17,7,-7)
        +poly(H,27,-20,30,-23,29,-17,27,-15)
        +poly(azure,7,-3,29,-11,29,-7,7,1)
        +poly(sky,12,-5,28,-11,27,-9,12,-3)
        +poly(Y,25,-4,29,-6,29,-4,25,-2))
    body=pair(wing)+drive(0,26,10)
    body+=pair(poly(D,0,-26,5,-23,10,-5,5,25,0,22)
        +blade(0,-26,5,-23,10,-5,4,19,0,23)
        +mid(0,-25,5,-23,9,-5,5,7,0,12)
        +light(3,-22,5,-20,9,-5,6,1,5,-8)
        +poly(H,4,-21,7,-10,5,-8,4,-15)
        +light(0,13,6,5,4,17,0,22)
        +mid(0,17,4,13,4,19,0,23)
        +poly(azure,0,11,7,2,6,8,0,15)
        +poly(sky,0,11,7,2,6,5,0,13)
        +poly(D,0,-5,6,2,0,10)
        +poly(Y,5,-4,8,-8,8,-4,6,-1))
    return body,at(star(W,5),0,2)

def polar_guns(px):
    # One central lance and three sockets per wing, on the 64-unit hull grid.
    gun=box(azure,-2,-14,4,15,1)+box(sky,-1,-14,2,12)
    gun+=pair(blade(1,-13,4,-11,6,0,0,9,0,-1)
        +mid(2,-13,4,-11,6,0,0,6,0,-1)
        +light(2,-13,4,-11,5,-4,2,-1)
        +poly(Y,0,0,5,-5,5,-2,0,3)
        +poly(azure,0,4,4,0,4,3,0,7))
    gun=silhouette(gun,px,2.5)
    save('astral-gun-12',32,gun,px)
    save('astral-gun-12-heat',32,box(W,-1,-14,2,12),px)
    icon=at(gun,0,-16)
    for x in (12,19,26):
        gold=x==19
        pod=box(L,-1.5,-6,3,6,.5)+box(Y if gold else sky,-.75,-6,1.5,5)
        pod+=pair(blade(0,-2,2.6,-3,2.6,1,0,4)
            +light(0,-2,2.6,-3,2.6,-1,0,0)
            +poly(G if gold else azure,0,0,2.6,-1,2.6,1,0,3))
        pod=silhouette(pod,px,1.35)
        if x!=26:
            save('astral-12-'+('gold' if gold else 'blue'),32,pod,px)
        icon+=pair(at(pod,x,-10))
    return icon

def hull(t):
    if t in sideguns: return mech_hull(t)
    nose={2:28,4:19,6:26}[t]
    w={2:6,4:7,6:8}[t]
    body=pair(wing(t))+drive(0,20,12)
    body+=pair(poly(D,0,-nose,w,-7,w+2,8,5,20,0,17)
        +blade(0,-nose,w,-7,w+2,6,0,15)
        +mid(0,-nose,w,-7,w,1,0,9)
        +light(0,-nose,w,-7,w,-3,0,-10)
        +poly(H,0,-nose,2,-nose+6,2,-11,0,-9)
        +poly(azure,0,-nose+6,w-2,-6,0,-3)
        +poly(sky,0,-nose+6,2,-10,0,-6)
        +poly(D,0,-7,w,0,0,10)
        +poly(azure,0,10,w,3,w,7,0,14)
        +poly(sky,0,10,w,3,w,5,0,12)
        +mid(0,16,6,11,5,16,0,20))
    cell=poly(W,0,-5,w-3,0,0,7,3-w,0)
    return body,cell

def weapon(t):
    # Match the 14.08-unit muzzle offset, including the separate heat mask.
    r={2:4,4:4.5,6:5.5}[t]
    if t==4:
        gun=pair(poly(M,1,-14,3,-14,4,-11,4,0,1,0)+box(L,1,-14,1.6,10))
        heat=pair(box(W,1,-14,1.6,9))
    elif t==6:
        gun=box(M,-4,-14,8,14,1)+box(L,-4,-14,8,4,1)+box(G,-2,-10,4,3)
        heat=box(W,-2,-10,4,3)
    else:
        gun=box(azure,-2,-14,4,14)+pair(poly(L,1,-14,3,-12,3,-3,1,-4))
        heat=box(W,-1,-14,2,10)
    gun+=pair(blade(0,-5,r,-7,r,1,0,r+1)
        +mid(0,-4,r,-7,r,-1,0,r-2)
        +light(0,-4,r,-7,r,-4,0,-1)
        +poly(Y,0,0,r-1,-3,r-1,0,0,3))
    return gun,heat

# The walking line is built around a ventral power spine. All measurements
# share the 64-unit mount grid; local -Y is forward.
def mech_hull(t):
    # Paired bearings sit behind the outer armour, never on the moving guns.
    links=box(K,4,-5,20,11,3)+box(S,5,-4,18,7,2)
    links+=box(M,10,-4,10,2)+box(D,13,-4,2,9)
    if t==5:
        # Compact rangefinder on one side of the long, narrow pilot capsule.
        vane=poly(D,4,1,9,-6,13,-6,20,2,20,7,14,16,11,20,11,11,6,7)
        vane+=poly(M,6,0,10,-7,14,-7,19,-2,19,5,14,12,14,7)
        vane+=poly(L,6,0,10,-7,14,-7,19,-2,13,-4,11,-4,8,2)
        vane+=poly(S,9,0,13,-4,19,2,17,5,13,1,11,4)
        vane+=poly(C,13,4,18,0,18,4,13,10)
        vane+=poly(B,13,10,18,4,13,14)
        vane+=poly(M,7,-4,9,-12,12,-15,12,-8)
        vane+=at(ring(D,3.5)+ring(S,2.5)+ring(L,1.5),13,0)
        vane+=box(S,15,6,3,6,1)+box(L,15,6,2,3)
        body=pair(links+vane)
        body+=box(D,-5,-15,10,32,4)
        body+=pair(poly(S,0,-17,5,-12,8,1,5,10,0,16)
                   +poly(M,0,-17,5,-12,7,-1,4,-3,0,-10)
                   +poly(L,0,-17,3,-14,5,-5,0,-11)
                   +poly(amber,4,0,7,-3,6,4,3,10,3,5))
        body+=poly(K,0,-10,4,-4,2,4,0,7,-2,4,-4,-4)
        body+=poly(B,0,-8,2.8,-4,0,4,-2.8,-4)
        body+=poly(C,0,-8,2.8,-4,0,-1,-2.8,-4)+poly(I,0,-8,0,-4,-2.8,-4)
        body+=box(D,-9,-9,4,9,1)+box(M,-9,-9,3,6,1)+box(gold,-9,-9,3,2)
        cell=poly(W,0,6,2.4,9,0,15,-2.4,9)
    elif t==9:
        # Broken shield rim with two open-ended horns around a sunk field coil.
        shell=poly(D,3,-5,8,-18,15,-22,19,-19,21,-9,21,5,15,12,10,13,5,8)
        shell+=poly(S,6,0,9,-15,15,-22,19,-19,21,-9,18,0,13,6)
        shell+=poly(M,7,-4,9,-15,15,-22,19,-19,19,-12,15,-7,13,0)
        shell+=poly(L,7,-4,9,-15,15,-22,18,-20,12,-14,10,-5)
        shell+=poly(K,12,-5,14,-13,19,-18,20,-12,16,-8,14,0)
        shell+=poly(O,13,-6,15,-13,19,-17,20,-12,17,-9,14,-2)
        shell+=poly(amber,13,-6,15,-13,19,-17,19,-14,16,-11)
        shell+=poly(M,10,4,15,-1,20,-1,20,5,14,10,10,9)
        shell+=poly(L,11,4,15,0,20,0,20,2,16,2,13,6)
        shell+=poly(S,5,8,11,4,17,10,11,19,7,19,7,13)
        shell+=poly(M,6,9,11,5,14,8,9,15)
        shell+=poly(C,9,13,13,9,14,12,10,17)
        body=pair(links+shell)
        body+=at(ring(K,12)+ring(S,10)+ring(D,8),0,-1)
        arc=poly(L,0,-13,5,-13,11,-7,11,-2,8,-5,4,-9,0,-9)
        arc+=poly(B,0,-10,4,-10,9,-5,9,1,6,4,6,-4,3,-7,0,-7)
        arc+=poly(C,0,-10,4,-10,9,-5,9,-2,3,-8,0,-8)
        arc+=poly(M,0,7,5,7,11,1,11,6,6,11,0,11)
        arc+=poly(S,0,11,6,11,11,6,9,12,5,16,0,16)
        body+=pair(arc)
        body+=at(ring(K,5)+ring(O,4)+ring(amber,3),0,-1)
        body+=box(D,-5,9,10,7,2)+box(K,-3,10,6,4,1)
        body+=box(S,-2,11,4,1)+box(S,-2,13,4,1)
        body+=pair(poly(M,4,10,10,5,10,9,5,14)
                   +poly(L,4,10,10,5,9,8,4,12))
        cell=at(star(W,3.3),0,-1)+pair(poly(W,5,8,9,4,9,7,5,11))
    else:
        # Riftspine: swept back supports and open slots between the dorsal spines.
        ribs=poly(D,4,0,10,-11,14,-13,21,-7,23,5,21,11,15,14,11,23,9,15,4,10)
        ribs+=poly(S,5,-1,11,-12,16,-12,20,-8,20,-2,13,5)
        ribs+=poly(M,6,1,11,-12,15,-15,19,-11,16,-9,12,-9,9,3)
        ribs+=poly(L,6,1,8,-9,14,-16,17,-14,11,-8,10,-3)
        ribs+=poly(D,11,-5,16,-9,21,-5,18,0,13,3)
        ribs+=poly(amber,12,-5,16,-8,19,-6,16,-5,12,0)
        ribs+=poly(M,10,4,16,-1,22,3,20,9,15,11,12,17,9,11)
        ribs+=poly(L,10,4,16,-1,21,2,16,2,11,7)
        ribs+=poly(S,6,6,10,4,15,12,12,22,8,27,9,16,5,11)
        ribs+=poly(M,7,8,10,6,14,12,11,19,10,14)
        ribs+=poly(amber,9,13,12,15,10,21,8,24)
        # Antennae are staggered behind the forward lance.
        ribs+=poly(S,6,-7,8,-18,12,-24,12,-15,9,-8)
        ribs+=poly(L,8,-11,8,-18,12,-24,10,-16)
        ribs+=poly(C,8,-11,10,-16,12,-18,11,-13)
        ribs+=at(ring(K,3.5)+ring(S,2.5)+ring(L,1.5),13,4)
        ribs+=poly(D,10,10,13,12,11,16)
        body=pair(links+ribs)
        body+=poly(D,0,-27,5,-17,5,-10,9,-5,9,8,5,15,3,23,0,28,-3,23,-5,15,-9,8,-9,-5,-5,-10,-5,-17)
        body+=pair(poly(M,0,-27,4,-18,4,-11,0,-15)
                   +poly(L,0,-27,2,-21,0,-15)
                   +poly(C,0,-15,4,-12,5,-8,0,-11))
        for y,w in ((18,3.5),(12,5.5),(6,7)):
            body+=pair(poly(S,0,y-5,w,y-2,w-1,y+4,0,y+8)
                       +poly(M,0,y-5,w,y-2,w-1,y+1,0,y+5)
                       +poly(L,0,y+2,w,y-2,w-1,y+1,0,y+5)
                       +poly(B,0,y-2,2,y,0,y+4))
        body+=at(ring(K,9)+ring(D,7)+ring(B,5),0,-2)
        body+=pair(poly(L,2,-11,5,-11,9,-7,9,-4,5,-8)
                   +poly(amber,3,7,9,1,9,5,5,9))
        body+=at(star(C,7.7)+star(I,4.2),0,-2)
        body+=pair(poly(S,1,-21,4,-18,4,-15,1,-17)
                   +poly(L,1,-21,4,-18,4,-17,1,-19)
                   +poly(B,2,10,6,7,5,11,2,13))
        cell=pair(poly(W,2,-9,5,-9,8,-6,5,-6))+poly(W,0,13,2,16,0,22,-2,16)
    return body,cell

def assault_weapon(t):
    # Slim wing stores with the bore at local (0,-14).
    if t==8:
        gun=box(D,-2.5,-14,5,16,1)
        gun+=pair(poly(L,.6,-14,2,-14,2.6,-11,2.6,-4,.6,-6))
        gun+=box(O,-.6,-13,1.2,9)+box(Y,-.6,-13,1.2,4)
        gun+=pair(poly(S,0,-9,3.6,-5,3.6,1,0,6)+poly(M,0,-9,3.6,-5,3.6,-2,0,-5))
        gun+=pair(poly(G,0,-7,3.6,-3,3.6,-1,0,-5))
        heat=box(W,-.6,-14,1.2,6)
    else:
        gun=poly(D,0,-14,3,-10,4,0,0,7,-4,0,-3,-10)
        gun+=pair(poly(L,1,-13,3,-10,4,-3,1,-6)+poly(S,1,-6,4,-3,4,1,1,5))
        gun+=poly(B,0,-14,1.3,-12,1.3,-4,0,-2,-1.3,-4,-1.3,-12)
        gun+=box(C,-.8,-13,1.6,8)+box(I,-.8,-13,1.6,3)
        gun+=pair(poly(C,1,-6,4,-3,4,-1,1,-4))
        heat=box(W,-.8,-14,1.6,9)
    return gun,heat

def wing_escort(t):
    # Five design units at two pixels per unit matches the 2.5 world-unit muzzle.
    shell=poly(D,0,-5,2,-3,2.5,1,0,5,-2.5,1,-2,-3)
    shell+=poly(L,-2,-3,0,-5,0,3,-2.5,1)+poly(M,0,-5,2,-3,2.5,1,0,3)
    shell+=box(C if t==10 else G,-.65,-5,1.3,5)
    return silhouette(shell,128,1.5)

def secondary():
    return (box(M,-2,-6,4,7)+box(L,-2,-6,2,6)
            +pair(poly(L,0,-4.5,2,-4.5,4.5,-2,4.5,0,0,-2.5)
                  +poly(M,0,-2.5,4.5,0,4.5,2,2,4.5,0,4.5))
            +box(C,-1.3,-2,2.6,3.5))

# Coordinates match the fixed weapon mounts in AstralUnits.gun.
sideguns={5:(23,19),9:(25,22),13:(26,25)}

def sidegun(t):
    # Right-hand assembly. Inboard is negative X; the muzzle stays at (0,-n).
    _,n=sideguns[t]
    arm=box(K,-5,-7,10,14,3)+box(S,-5,-6,10,10,2)
    if t==5:
        # Needle accelerator with a single swept return strut.
        arm+=box(D,-2,-n,4,21,1)+box(L,-2,-n,2,15,.5)
        arm+=box(M,-3,-15,6,6,1)+box(gold,-2,-15,4,2)
        arm+=poly(S,-4,-8,0,-4,4,-13,6,-9,5,0,1,9,-5,5)
        arm+=poly(M,0,-2,4,-13,6,-9,4,0,1,5)
        arm+=poly(L,1,-4,4,-13,5,-10,3,-4,1,1)
        arm+=poly(M,-5,-6,-3,-9,0,-3,-2,4,-5,1)
        arm+=poly(D,-3,2,1,4,4,0,0,12,-3,9)
        arm+=poly(amber,-2,2,1,5,3,2,0,9)
        arm+=box(S,-3,-11,6,3,1)+box(L,-3,-11,5,1.5)
        heat=box(W,-1,-n,2,2)+poly(W,-1,-8,1,-8,0,0,-1,-2)
        arm+=heat.replace(W,C)
    elif t==9:
        # Four recessed choke ports and a transverse breech.
        arm+=box(D,-6,-n,12,17,2)+box(M,-6,-n,12,11,2)
        arm+=box(L,-5,-n,10,3,1)
        arm+=box(K,-5,-20,10,5,1)
        heat=''.join(box(W,x,-19,1.4,3) for x in (-4.3,-1.9,.5,2.9))
        arm+=heat.replace(W,amber)
        arm+=box(S,-6,-14,12,16,3)+box(M,-6,-14,12,10,2)
        arm+=box(L,-5,-14,10,2)
        arm+=poly(D,-5,-8,1,-8,6,-3,6,5,1,11,-3,6)
        arm+=poly(M,-3,-7,1,-7,6,-2,6,1,3,4,-2,0)
        arm+=poly(L,0,-7,2,-7,6,-3,6,0)
        arm+=poly(O,1,2,6,-3,6,3,2,7)
        arm+=poly(amber,1,2,6,-3,6,0,2,4)
        arm+=box(B,-4,-11,5,3,1)+box(C,-4,-11,5,1)
        arm+=poly(S,-4,-6,0,-6,4,-2,0,2,-4,1)
        arm+=box(D,-3,-5,3,6,1)+box(M,-3,-4,2,4)
    else:
        # Hooked outer blade and offset driver leave a gap around the emission path.
        arm+=poly(D,-4,-12,-2,-n,1,-n,2,-13,5,-8,5,2,0,12,-4,6)
        arm+=poly(M,-4,-12,-2,-n,0,-n,-1,-14,-1,-6,-4,-3)
        arm+=poly(L,-4,-12,-2,-n,-1,-n,-2,-13,-4,-9)
        arm+=poly(S,1,-12,4,-21,6,-16,6,-6,2,0,0,-5)
        arm+=poly(L,1,-10,4,-21,5,-17,3,-9,1,-6)
        arm+=poly(S,-3,-8,-6,-14,-7,-20,-9,-17,-9,-10,-4,-3)
        arm+=poly(M,-3,-8,-6,-14,-7,-20,-9,-17,-7,-11)
        arm+=poly(amber,-8,-13,-4,-7,-4,-4,-8,-9)
        arm+=poly(M,-4,-2,1,-7,5,-3,6,3,3,11,-2,16,-1,9,-4,5)
        arm+=poly(L,-4,-2,1,-7,5,-3,5,0,1,-4,-4,1)
        arm+=poly(D,-1,0,2,-3,5,0,3,7,0,11)
        arm+=poly(rust,0,1,5,-4,5,2,1,8)
        arm+=poly(amber,0,1,5,-4,5,-1,0,5)
        arm+=poly(D,-2,-16,1,-18,3,-16,1,-14,-2,-13)
        arm+=poly(L,-2,-16,1,-18,3,-16,0,-16,-2,-15)
        arm+=poly(D,-3,0,0,-3,0,3,-3,6)
        heat=poly(W,-1,-n,1,-n,1,-18,-1,-17)+poly(W,-1,-13,1,-14,1,-12,-1,-9)
        heat+=poly(W,1,9,4,5,2,11,-1,14)
        arm+=heat.replace(W,C)+box(I,-1,-23,1,6)
    return arm,heat

def hull_width(px):
    # Keep Reign's three pixels on large units, proportionally less on scouts.
    return min(3, px / 40)

def silhouette(art, pixels, thickness=1):
    # Stroke a copy under the complete assembly so adjoining facets stay clean.
    width=128*thickness/pixels
    return f'<g stroke="#565666" stroke-width="{width}" stroke-linejoin="round">{art}</g>'+art

def mech_pod(t):
    # Independent shoulder mounts. The beam still originates at local (0,-5).
    if t==9:
        pod=box(K,-2,-5,4,7,1)+box(L,-2,-5,4,2)
        pod+=box(D,-6,-2,12,7,2)+box(M,-6,-2,12,5,2)
        pod+=box(L,-5,-2,10,1.5)+box(S,-3,-3,6,7,1)
        pod+=box(B,-2,-2,4,5,1)+box(C,-2,-2,4,2,1)+box(gold,-2,4,4,1)
    else:
        pod=box(K,-2,-5,4,11,1)+box(C,-1,-5,2,9)+box(I,-1,-5,2,2)
        pod+=pair(poly(S,1,2,3,-4,6,-6,6,1,2,6,1,6)
                  +poly(L,1,2,3,-4,6,-6,4,0)
                  +poly(amber,3,2,6,-2,6,1,3,5))
        pod+=at(star(gold,2.5),0,4)
    return silhouette(pod,128)

def legs(t):
    # Keep each hip at y=0. A split toe and a narrower heel read during stride.
    x,w,h={5:(11,4.5,13),9:(13,6,15),13:(14,5.5,16)}[t]
    base=box(D,-x-3,-4,2*x+6,9,3)+pair(at(ring(S,4)+ring(M,2),x,0))
    base+=box(S,-7,-5,14,10,3)
    foot=box(K,-w+1,-h+3,2*w-2,2*h-5,2)
    foot+=box(D,-w+1,h-6,2*w-2,9,2)+box(S,-w+2,h-4,2*w-4,4,1)
    foot+=box(S,-w+1,1,2*w-2,h-3,2)+box(D,-w+1,h-7,2*w-2,3)
    foot+=poly(M,-w+1,6,w-1,3,w-1,9,-w+1,12)
    foot+=pair(poly(S,0,-h+4,2,-h,w,-h+3,w,-7,0,-3)
               +poly(M,0,-h+5,2,-h,w,-h+3,w,-h+7,2,-h+4,0,-h+9))
    foot+=box(D,-w,-7,2*w,14,3)+ring(S,4)+ring(M,2)
    foot+=box(amber if t==9 else C,-w+1,-h+6,2*w-2,1.5)
    return base,at(foot,x,0)

tanks = {1:(23,23), 3:(24,27), 7:(25,31), 11:(27,29), 15:(28,36)}
amber,gold,rust='ff9e54','ffda80','c56342'
azure,sky,navy='548ff0','9cdeff','36589b'

def shoulder_cannon():
    barrel=box(D,-2.3,-15,4.6,12,1)+box(M,-2.3,-15,3,10,1)+box(L,-2,-14,4,1.6)
    cap=poly(S,0,-9,6,-3,6,3,2,7,-2,7,-6,3,-6,-3)
    cap+=pair(poly(M,0,-9,6,-3,6,1,3,4,0,1)
              +poly(L,0,-9,6,-3,6,0,0,-6)
              +poly(D,0,2,5,-3,5,0,0,5))
    cap+=poly(navy,0,-5,3,-2,0,1,-3,-2)+poly(azure,0,-5,3,-2,-3,-2)
    return barrel+cap,box(W,-1.5,-14,3,2)

def tank(t,px):
    w,length=tanks[t]
    rank=list(tanks).index(t)
    reach=20 if t>=11 else 16
    length+=reach-10
    track=''
    for y in (-29-reach,5):
        span=24+reach if y<0 else 24
        track+=box('252633',13,y,w-13,span)
        for j in range(y,y+span,4):
            track+=box('444451',13,j,w-13,2.6)+box('5a5966',13,j,w-13,1)
    track=pair(track)

    # Tread contact patches are fixed by AstralUnits. The plates bridge them
    # only at the suspension pivots, leaving open track at both ends.
    body=box(D,-13,-28,26,44,6)
    body+=pair(poly(S,0,-34,14,-24,14,-9,0,-15)
               +poly(M,0,-34,14,-24,14,-20,0,-29))
    body+=box(D,-10,7,20,12+rank,4)
    body+=pair(poly(S,0,9,11,6,11,13,5,19,0,19)
               +poly(M,0,10,10,6,10,10,0,14))
    body+=box(K,-5,13,10,5+rank,1)
    for i in range(2+rank//2):
        body+=box(M,-4,14+i*2,8,1)
    if rank>=2:
        body+=pair(poly(rust,0,19,5,16,9,16,3,22,0,22)
                   +poly(amber,0,19,5,16,8,16,3,20,0,20))
    side=box(D,10,-17,w-10,27,4)
    side+=box(K,14,-8,w-15,12,2)
    side+=box(M,16,-7,3,10,1)
    if t==1:
        # Short clip-on fenders, exposed tail rollers.
        side+=poly(S,9,-28,16,-35,23,-35,26,-32,26,-21,16,-11,10,-17)
        side+=poly(M,9,-28,16,-35,23,-35,26,-32,26,-26,17,-17,10,-24)
        side+=poly(L,9,-28,16,-35,23,-35,15,-27,15,-22)
        side+=poly(rust,16,-22,23,-29,26,-26,26,-21,20,-15,16,-19)
        side+=poly(amber,16,-22,23,-29,26,-26,19,-19)
        side+=poly(S,9,9,18,0,24,6,24,15,18,21,12,21,9,18)
        side+=poly(M,10,9,18,1,24,7,24,11,16,18,10,14)
        side+=poly(L,10,9,18,1,21,4,12,13)
        side+=poly(rust,16,18,24,10,24,15,18,21)
    elif t==3:
        # Forked bow, recessed suspension and a tall rear drive guard.
        side+=poly(S,9,-31,17,-39,21,-39,21,-31,26,-26,26,-17,20,-11,10,-17)
        side+=poly(M,9,-31,17,-39,21,-39,21,-28,15,-22,10,-23)
        side+=poly(L,9,-31,17,-39,21,-39,10,-27)
        side+=poly(D,13,-21,23,-31,27,-27,27,-19,19,-11,13,-16)
        side+=poly(M,13,-21,23,-31,27,-27,18,-18)
        side+=poly(amber,14,-17,23,-26,26,-23,17,-14)
        side+=poly(S,18,-7,24,-13,28,-9,28,1,24,5,18,1)
        side+=poly(L,19,-7,24,-12,27,-9,22,-4)
        side+=poly(S,9,4,14,-1,25,10,25,21,20,26,15,26,15,19,9,13)
        side+=poly(M,10,4,14,0,25,11,25,18,17,15,10,9)
        side+=poly(L,10,4,14,0,23,9,17,9,14,6,12,8)
        side+=poly(rust,12,11,16,10,24,18,20,22)
        side+=poly(amber,12,11,16,10,21,15,18,17)
    elif t==7:
        # A long glacis drops into a narrow waist between two outriggers.
        side+=poly(S,9,-35,14,-40,18,-40,26,-32,26,-22,18,-14,9,-21)
        side+=poly(M,9,-35,14,-40,18,-40,26,-32,26,-26,18,-18,10,-26)
        side+=poly(L,10,-35,15,-40,18,-40,26,-32,26,-28,16,-36,10,-30)
        side+=poly(rust,11,-31,16,-36,24,-28,20,-24,16,-28,11,-24)
        side+=poly(amber,11,-31,16,-36,24,-28,21,-27,16,-32,11,-27)
        side+=poly(D,16,-16,25,-25,29,-21,23,-15,23,-9,16,-3)
        side+=poly(M,16,-16,25,-25,29,-21,20,-12,20,-7,16,-3)
        side+=poly(L,16,-16,25,-25,27,-23,16,-12)
        side+=poly(S,22,-9,25,-12,29,-8,29,3,24,8,20,4,23,1)
        side+=poly(amber,24,-7,27,-10,29,-8,29,-1,24,4)
    elif t==11:
        # Heavy split pauldrons and a recessed radiator between the lugs.
        side+=poly(S,9,-33,16,-40,23,-40,28,-35,28,-25,22,-19,15,-19,9,-25)
        side+=poly(M,9,-33,16,-40,23,-40,28,-35,28,-32,19,-23,10,-28)
        side+=poly(L,9,-33,16,-40,23,-40,14,-31,14,-26,9,-29)
        side+=poly(D,16,-28,24,-36,28,-32,20,-24)
        side+=poly(amber,16,-28,24,-36,26,-34,18,-26)
        side+=poly(S,15,-21,22,-28,26,-24,26,-12,20,-6,15,-11)
        side+=poly(M,15,-21,22,-28,26,-24,18,-16,18,-9,15,-12)
        side+=poly(L,15,-21,22,-28,24,-26,15,-17)
        side+=box(D,23,-19,7,17,3)+box(M,25,-17,5,12,2)
        side+=box(L,25,-15,2,8)+box(amber,28,-14,2,6)
        side+=poly(amber,10,-19,14,-23,20,-17,20,-13,17,-10,10,-17)
    else:
        # Staggered nose horns, sunken heat channels and a floating outer skirt.
        side+=poly(S,9,-36,17,-44,21,-44,21,-39,27,-33,27,-22,18,-13,9,-21)
        side+=poly(M,10,-36,18,-44,21,-44,21,-37,26,-32,26,-28,19,-21,10,-28)
        side+=poly(L,10,-36,18,-44,21,-44,14,-37,14,-30,10,-27)
        side+=poly(D,13,-28,20,-35,26,-29,26,-25,20,-30,13,-23)
        side+=poly(rust,11,-26,20,-35,25,-30,25,-25,20,-29,11,-20)
        side+=poly(amber,11,-26,20,-35,25,-30,25,-28,20,-32,11,-23)
        side+=poly(gold,11,-26,16,-31,16,-28,11,-23)
        side+=poly(D,15,-17,22,-24,22,-29,28,-35,30,-33,30,-23,26,-19,26,-14,20,-8)
        side+=poly(M,16,-17,23,-24,23,-29,28,-34,30,-32,30,-26,26,-22,26,-19,20,-13)
        side+=poly(L,16,-17,23,-24,23,-29,28,-34,29,-33,25,-28,25,-23,16,-14)
        side+=poly(S,19,-7,27,-15,27,-19,30,-16,30,-5,25,0,21,0)
        side+=poly(M,19,-7,27,-15,27,-18,30,-15,30,-11,22,-3)
        side+=poly(amber,26,-7,30,-11,30,-5,26,-1)
        for j in range(2):
            side+=poly(D,12,-18+j*5,18,-24+j*5,18,-21+j*5,12,-15+j*5)
    if t>=7:
        # Rear bogies flare out from the shoulder pivots, exposing the final track links.
        r=(24,27,29)[rank-2]
        side+=poly(D,8,8,17,-1,r,7,r,17,r-6,23,14,23,8,17)
        side+=poly(S,9,10,18,1,r,8,r,15,r-8,22,14,22,9,17)
        side+=poly(M,9,10,18,1,r,8,r,12,r-8,18,12,14)
        side+=poly(L,9,10,18,1,21,4,11,14)
        if t==11:
            side+=poly(D,9,13,15,9,27,15,27,21,23,25,16,25,9,18)
            side+=poly(S,10,13,15,10,27,15,27,19,23,23,17,23,10,16)
            side+=poly(M,12,13,19,13,23,17,27,13,27,17,22,22,20,22)
            side+=poly(rust,12,14,16,10,23,17,19,21)
            side+=poly(amber,12,14,16,10,21,15,17,19)
            side+=poly(L,22,18,27,13,27,16,22,21)
        else:
            side+=poly(D,10,13,14,9,r,23,r,26,r-7,26,10,18)
            side+=poly(rust,11,14,15,10,r,23,r,25,r-6,25)
            side+=poly(amber,11,14,15,10,r,23,r-5,23)
            side+=poly(gold,11,14,15,10,19,14,15,18)
        if t==11:
            side+=poly(M,23,9,29,3,29,12,26,15,23,12)
            side+=poly(L,23,9,29,3,29,8,23,14)
        if t==15:
            side+=poly(S,8,12,15,19,15,27,12,27,5,20,8,17)
            side+=poly(M,8,12,15,19,15,23,7,15)
            side+=poly(D,9,18,13,22,13,25,9,21)
            side+=poly(L,16,22,19,19,25,25,20,25)
            side+=poly(L,22,5,27,0,30,3,25,8)
            side+=poly(M,25,8,30,3,30,12,27,15,25,13)
    body+=pair(side)+at(ring(K,14)+ring(S,12),0,-9)

    # The turret turns as one assembly. The rail pair slides beneath its saddle.
    deck=box(K,-13,-11,26,24,6)
    deck+=poly(D,-13,0,0,-12,13,0,13,10,5,20,-5,20,-13,10)
    deck+=pair(poly(S,0,11,12,1,12,8,5,16,0,16)
               +poly(M,4,10,11,3,11,6,6,11))
    deck+=at(ring(K,7)+ring(D,5.8),0,15)
    cell=at(star(W,5.5),0,15)
    b=[12,14,15,16,17][rank]
    if rank<2:
        fin=poly(S,7,-4,b,-9,b,2,8,8,7,4)
        fin+=poly(L,7,-4,b,-9,b,-5,7,0)
    else:
        fin=poly(D,8,-4,b-3,-14,b,-11,b,-2,b-3,1,b-3,5,8,11)
        fin+=poly(M,8,-4,b-3,-14,b,-11,b,-5,10,1)
        fin+=poly(L,8,-4,b-3,-14,b,-11,9,-1)
        fin+=poly(rust,9,2,b,-5,b,0,9,7)
        fin+=poly(amber,9,2,b,-5,b,-2,9,5)
        if rank==4:
            fin+=poly(M,10,8,16,2,16,6,10,12)

    n=-length
    a=[3.1,3.5,3.7,4,4][rank]
    gun=box(D,-a,n,2*a,length+2,1)
    gun+=box(M,-a,n,2*a-1.6,length-4,1)+box(L,-a,n+1,1.5,length-6)
    # Keep the light channel under RailWeapon.drawTracks at x = +/-7.
    if rank>=2:
        gun+=box(S,-1.4,n+3,2.8,length-12)
        step=(length-14)/(rank+4)
        for i in range(rank+4):
            gun+=box(D,-.9,-12-step*(i+.77),1.8,step*.77)
    else:
        gun+=box(S,-.5,n+3,2,length-9)
    if rank==0:
        gun+=box(S,-3.5,n,7,6,1)+box(L,-3.5,n,7,3,1)
    elif rank==1:
        gun+=poly(S,-3,n+5,-3,n,2,n,5,n+3,5,n+9,2,n+12,2,n+7)
        gun+=box(L,-3,n,5,3,1)+poly(M,2,n,5,n+3,5,n+7,2,n+4)
    else:
        gun+=poly(S,-4,n+5,-4,n+2,-2,n,2,n,5,n+3,5,n+8,2,n+11,2,n+6)
        gun+=poly(M,-4,n+4,-4,n+2,-2,n,2,n,5,n+3,5,n+6,2,n+3,-2,n+3)
        gun+=poly(L,-4,n+2,-2,n,2,n,4,n+2)
        gun+=poly(amber,2,n+5,5,n+8,5,n+11,2,n+8)
        if rank>=3:
            k=n+13
            gun+=poly(D,2,k,6,k+4,6,-13,2,-9)
            gun+=poly(M,2,k,6,k+4,6,k+10,2,k+6)
            gun+=poly(L,2,k,6,k+4,6,k+6,2,k+2)
            if rank==4:
                gun+=poly(rust,3,k+7,6,k+10,6,k+16,3,k+13)
                gun+=poly(amber,3,k+7,6,k+10,6,k+13,3,k+10)
                gun+=poly(M,2,-19,5,-16,5,-12,2,-9)
    gun=pair(at(gun,7,0))
    hot=pair(box(W,5,n+1,4,1.6))

    # Blue reactor sits at (0,-2); stepped shoulders frame it without a perimeter stripe.
    if rank==0:
        armor=box(S,-9,-9,18,15,4)+box(M,-9,-10,18,13,4)
        armor+=pair(poly(L,0,-10,5,-10,9,-6,9,-2,4,-7,0,-7)
                    +poly(amber,3,1,8,-4,8,1,5,4))
    elif rank==1:
        armor=poly(S,0,-15,10,-5,10,3,5,8,-5,8,-10,3,-10,-5)
        armor+=pair(poly(M,0,-15,10,-5,10,0,0,-7)
                    +poly(L,0,-15,5,-10,0,-10)
                    +poly(amber,0,-9,10,1,7,4,0,-3))
    elif rank==2:
        armor=box(S,-10,-10,20,18,5)
        armor+=pair(poly(M,0,-13,5,-13,10,-8,10,-3,6,1,0,-4)
                    +poly(L,0,-13,5,-13,10,-8,10,-5,5,-10,0,-10)
                    +poly(amber,2,-7,10,1,10,4,7,4,0,-3)
                    +poly(M,0,1,5,6,3,8,0,8))
    else:
        armor=poly(D,0,-15,6,-9,10,-9,10,3,4,9,-4,9,-10,3,-10,-9,-6,-9)
        armor+=pair(poly(S,0,-15,9,-6,9,3,5,7,0,3)
                    +poly(M,0,-15,6,-9,6,-5,0,-9)
                    +poly(L,0,-15,3,-12,0,-12)
                    +poly(M,3,-4,9,-10,11,-8,11,-3,7,1)
                    +poly(L,3,-4,9,-10,11,-8,5,-2)
                    +poly(rust,0,0,4,-4,10,2,10,5,7,5,0,1)
                    +poly(amber,2,-2,4,-4,10,2,7,2)
                    +poly(S,0,1,6,7,3,10,0,10)
                    +poly(M,0,2,4,6,2,8,0,6))
        if rank==4:
            armor+=pair(poly(amber,0,-12,5,-7,5,-4,0,-9)
                        +poly(gold,0,-12,2,-10,0,-9)
                        +poly(M,6,4,11,9,11,12,6,8))
    armor+=poly(D,0,-8,6,-2,0,4,-6,-2)
    armor+=poly(navy,0,-6,4,-2,0,2,-4,-2)
    armor+=poly(azure,0,-6,4,-2,0,0,-4,-2)+poly(sky,0,-6,0,-3,-4,-2)

    name=f'astral-{t}'
    # Keep the steel neutral on tanks without changing the air and mech lines.
    def layer(key,art,radius):
        for color,steel in zip((D,S,M,L), ('484854','636370','868693','ababb6')):
            art=art.replace('#'+color,'#'+steel)
        art=art.replace('#565666','#373744')
        save(key,radius,art,px*radius//32,px)
    body=silhouette(body,px,hull_width(px))
    deck=silhouette(deck,px,min(2.5,px/48))
    gun=silhouette(gun,px,min(2.5,px/48))
    fin=silhouette(fin,px,1)
    armor=silhouette(armor,px,1)
    layer(name,body,56)
    layer(name+'-cell',cell,32)
    layer(name+'-treads',track,56)
    layer(name+'-base',track,56)
    save(name+'-leg',32,'',px)
    weapon=f'astral-gun-{t}'
    layer(weapon+'-deck',deck,32)
    layer(weapon+'-fin',fin,32)
    layer(weapon,gun,56)
    layer(weapon+'-armor',armor,32)
    layer(weapon+'-heat',hot,56)
    icon=track+body+at(deck+cell.replace(W,'ffd37f')+gun+pair(fin)+armor,0,-9)
    if t in (11,15):
        pod,glow=shoulder_cannon()
        pod=silhouette(pod,px,1)
        layer(name+'-shoulder',pod,16)
        layer(name+'-shoulder-heat',glow,16)
        icon+=pair(at(pod,19.2,8.96))
    elif t==7:
        pod=box(M,-2,-6,4,7)+box(L,-2,-6,2,6)
        pod+=pair(poly(L,0,-4.5,2,-4.5,4.5,-2,4.5,0,0,-2.5)
                  +poly(M,0,-2.5,4.5,0,4.5,2,2,4.5,0,4.5))
        pod+=box(azure,-1,-2,2,3)
        pod=silhouette(pod,128)
        save(name+'-pd',8,pod)
        icon+=pair(at(pod,19.2,8.96,128/px))
    layer(name+'-full',icon,64 if t==15 else 56)


def assault(t,px):
    # The longer canvas keeps the original 64-unit weapon scale and pivot.
    name=f'astral-{t}'
    advanced=t==10
    tip=-44 if advanced else -40
    wing=poly(D,3,-18,12,-12,16,1,16,5,21,14,21,24,15,20,10,26,4,18)
    wing+=poly(M,5,-16,11,-11,14,1,11,5,11,18,6,13)
    wing+=poly(L,9,-13,13,-9,15,0,12,-3)
    wing+=poly(O,9,0,15,6,15,12,9,6)+poly(G,9,0,15,6,15,9,9,3)
    wing+=poly(S,12,1,20,12,20,21,16,18,12,12)
    wing+=poly(L,14,4,20,12,20,15,14,8)
    wing+=poly(B,16,10,20,15,20,20,16,16)+poly(C,17,12,20,16,20,18,17,15)
    wing+=drive(10,26,8)
    wing+=poly(M,7,7,14,14,14,21,10,25,7,22)
    wing+=poly(L,7,9,11,13,11,21,7,17)
    wing+=poly(G,7,16,13,22,11,24,7,20)
    if advanced:
        wing+=poly(S,12,-6,16,-14,18,-10,18,4,23,13,23,26,20,22,20,12,15,4)
        wing+=poly(L,13,-5,16,-13,17,-8,17,0)
        wing+=poly(C,16,-5,18,-2,18,4,16,1)
        wing+=poly(G,20,9,23,13,23,18,20,14)
        wing+=poly(D,6,-31,10,-25,10,-14,7,-12,5,-17)
        wing+=poly(L,6,-30,9,-25,9,-17,6,-21)
        wing+=poly(C,6,-25,9,-21,9,-18,6,-22)
    body=pair(wing)+drive(0,33,12)
    half=poly(D,0,tip,4,tip+7,4,-26,8,-18,8,2,6,10,8,23,5,32,0,34)
    half+=poly(M,0,tip,3,tip+7,3,-25,7,-17,7,-10,0,-17)
    half+=poly(L,0,tip,2,tip+8,2,-24,0,-20)
    half+=poly(C,0,-20,6,-14,6,-11,0,-17)
    half+=poly(S,0,-15,6,-9,6,1,0,9)
    half+=poly(L,0,-15,5,-9,5,-6,0,-10)
    half+=poly(B,0,-9,4,-5,4,1,0,6)
    half+=poly(C,0,-8,3,-4,3,0,0,4)
    half+=poly(M,0,9,6,3,6,10,0,16)
    half+=poly(G,0,12,6,6,6,9,0,15)
    half+=poly(S,0,17,6,11,7,25,4,31,0,33)
    half+=poly(L,0,17,5,12,5,16,0,21)
    for y in (21,25):
        half+=poly(D,1,y,5,y-4,5,y-2,1,y+2)
    body+=pair(half)+at(star(I,3.5),0,-2)+pin(0,28,3.6,O)
    cell=at(star(W,2.7),0,28)+pair(poly(W,1,-28,3,-25,3,-23,1,-26))
    body=silhouette(body,px,hull_width(px))
    gun,heat=assault_weapon(t)
    gun=silhouette(gun,px,min(2.5,px/48))
    save(f'astral-gun-{t}',32,gun,px)
    save(f'astral-gun-{t}-heat',32,heat,px)
    pod=wing_escort(t)
    save(name+'-pd',8,pod,32)
    mounts=at(gun,12 if advanced else 11,-7)+at(pod,20 if advanced else 19,13,128/px)
    icon=pair(mounts)+body+cell.replace(W,'ffd37f')
    for suffix,art in [('',body),('-cell',cell),('-full',icon)]:
        save(name+suffix,48,art,px*3//2)

def dusk(px):
    # The 64-unit design grid continues beyond the nose and stern.
    wing=blade(4,-9,16,-1,24,15,24,23,16,16,9,21,5,10)
    wing+=mid(6,0,14,3,23,15,23,19,14,13,8,16)
    wing+=light(10,1,15,4,23,15,18,12)
    wing+=poly(azure,9,6,22,16,22,19,9,10)
    wing+=drive(14,26,8)
    wing+=blade(6,3,14,10,19,16,18,26,14,23,10,26,7,16)
    wing+=mid(7,7,17,16,17,23,14,20,10,23)
    wing+=light(9,10,14,15,14,20,10,23)
    wing+=poly(Y,13,12,17,16,17,19,13,15)
    # Forward swept outer blades flank a second bank of long nacelles.
    wing+=blade(4,-10,19,-19,24,-27,24,-3,18,4,9,1,5,5)
    wing+=mid(6,-9,20,-18,24,-27,23,-7,17,0,7,3)
    wing+=light(9,-11,20,-18,24,-27,23,-16,10,-5)
    wing+=poly(H,21,-20,24,-27,23,-18,21,-15)
    wing+=poly(azure,6,0,23,-12,23,-7,8,4)
    wing+=poly(sky,8,0,23,-11,23,-9,8,2)
    wing+=poly(Y,20,-2,24,-6,24,-3,20,1)
    wing+=blade(6,-14,12,-30,16,-23,16,-6,10,2,6,-2)
    wing+=mid(8,-17,12,-30,14,-24,14,-8,9,-2)
    wing+=light(10,-23,12,-30,12,-13,9,-8)
    wing+=poly(azure,9,-7,15,-13,15,-9,9,-3)
    wing+=poly(Y,10,4,16,0,16,3,10,7)
    body=pair(wing)+drive(0,35,12)
    half=poly(D,0,-33,5,-28,10,-9,10,7,6,31,0,35)
    half+=blade(0,-33,5,-28,9,-11,8,6,4,21,0,25)
    half+=mid(0,-31,4,-27,8,-11,6,1,0,-5)
    half+=light(4,-24,8,-12,8,-4,5,-7,3,-17)
    half+=poly(H,5,-21,7,-14,7,-10,5,-13)
    half+=poly(azure,0,-6,6,-12,7,-8,0,-1)
    half+=poly(sky,0,-6,6,-12,6,-10,0,-4)
    half+=light(0,18,9,7,6,21,0,29)
    half+=mid(0,24,6,17,5,27,0,33)
    half+=poly(azure,0,14,10,3,9,9,0,19)
    half+=poly(sky,0,14,9,4,9,7,0,17)
    half+=poly(Y,0,26,5,20,5,23,0,29)
    half+=poly(M,0,-4,8,3,8,7,0,15)
    half+=poly(D,0,-2,7,4,7,7,0,13)
    half+=poly(azure,0,0,5,5,0,11)
    body=silhouette(body+pair(half),px,hull_width(px))
    cell=at(star(W,5),0,5)+pair(poly(W,18,-13,20,-15,20,-12,18,-10))
    icon=body+cell.replace(W,'ffd37f')
    for suffix,x,y,k in [('',0,-20,1),('-blue',12,-17,.7),('-gold',20,-16,.45)]:
        tone=azure if x==12 else G
        glow=sky if x==12 else Y
        gun=box(D,-2,-19,4,19,1)+box(tone,-1.6,-19,3.2,15)+box(glow,-.8,-19,1.6,14)
        gun+=pair(blade(2,-18,5,-14,6,1,0,10,0,-2)
            +mid(2,-18,5,-14,5,0,0,7,0,-2,2,-6)
            +light(2,-18,4,-15,4,-5,2,-3)
            +poly(H,2,-18,4,-15,4,-11,2,-14)
            +poly(tone,0,0,6,-6,6,-2,0,4)
            +poly(glow,0,0,6,-6,6,-4,0,2)
            +poly(azure,0,6,5,1,4,5,0,9))
        gun=silhouette(at(gun,0,0,k),px,2 if x else 2.5)
        key='astral-14'+suffix if x else 'astral-gun-14'
        save(key,32,gun,px)
        save(key+'-heat',32,at(box(W,-1.5,-19,3,15),0,0,k),px)
        mount=at(gun,x,y)
        if suffix=='-gold':
            icon=pair(mount)+icon
        else:
            icon+=pair(mount) if x else mount
    for suffix,layer in [('',body),('-cell',cell),('-full',icon)]:
        save('astral-14'+suffix,44,layer,px*88//64,px)


def unit(t):
    px=36+12*t
    name=f'astral-{t}'
    if t in tanks: return tank(t,px)
    if t in (8,10): return assault(t,px)
    if t==14: return dusk(px)
    if t==12:
        body,cell=polar()
        body=silhouette(body,px,hull_width(px))
        save(name,32,body,px)
        save(name+'-cell',32,cell,px)
        save(name+'-full',32,body+cell.replace(W,'ffd37f')+polar_guns(px),px)
        return
    body,cell=hull(t)
    if t in sideguns:
        # Back the emissive cutouts with steel.
        body+=cell.replace(W,S)
    body=silhouette(body,px,hull_width(px))
    save(name,32,body,px)
    save(name+'-cell',32,cell,px)
    icon=body+cell.replace(W,'ffd37f')
    if t%2:
        base,leg=legs(t)
        base=silhouette(base,px,1)
        leg=silhouette(leg,px,min(2,px/56))
        save(name+'-base',32,base,px)
        save(name+'-leg',32,leg,px)
        icon=pair(leg)+base+icon
    if t in sideguns:
        gun,hot=sidegun(t)
        gun=silhouette(gun,px,min(2.5,px/48))
        radius=32
        icon+=pair(at(gun,sideguns[t][0],0))
    else:
        gun,hot=weapon(t)
        gun=silhouette(gun,px,min(2.5,px/48))
        radius=32
        icon+=pair(at(gun,13.76,-4.8))
    save(f'astral-gun-{t}',radius,gun,px*radius//32)
    save(f'astral-gun-{t}-heat',radius,hot,px*radius//32)
    if t>=7:
        pod=mech_pod(t) if t in sideguns else silhouette(secondary(),128)
        icon+=pair(at(pod,19.2,8.96,128/px))
    # Leave clearance for both arms and their exterior silhouette.
    radius=36 if t in sideguns else 32
    save(name+'-full',radius,icon,px*radius//32)

def foundry():
    for tier,size in enumerate((3,3,5,5,7),1):
        foundry_layers(tier,size)

def foundry_layers(tier,size):
    """Fixed assembly frame with a rotating payload exit."""
    from gen_block_sprites import turn
    name='astral-foundry'+(f'-t{tier}' if tier<5 else '')
    px=size*32
    pit,low,mid,lit='4a4b53 6e7080 989aa4 b0b9c0'.split()
    shade,face=('4084a1 77dbe6','5464b2 91baff','c78649 ffdb83',
                'bf5c53 fda26e','7765b8 c19aff')[tier-1].split()
    def diagonal(art):
        # One bevel across the whole assembly, light from the upper right.
        return ('<defs><clipPath id="sun"><path d="M-56 -56H56V56Z"/></clipPath></defs>'
                +art.replace('#'+lit,'#'+low)+'<g clip-path="url(#sun)">'+art+'</g>')

    # Inset loading table and a small locator. The unit hologram covers this area.
    base=box(pit,-56,-56,112,112)
    if tier==2:
        base+=repeat(poly(low,7,-17,13,-17,17,-13,17,-7,14,-7,7,-14))
    elif tier==3:
        base+=repeat(poly(low,4,-19,10,-19,19,-10,19,-4,15,-4,4,-15))
    elif tier==4:
        base+=repeat(poly(low,-8,-18,8,-18,5,-14,-5,-14))
        base+=repeat(poly(low,9,-14,14,-9,11,-6,6,-11))
    elif tier==5:
        base+=repeat(poly(low,-4,-18,4,-18,12,-10,9,-7,3,-13,-3,-13,-6,-16))
    base+=turn(box(low,-7,-7,14,14,2),45)
    if tier>=4:base+=turn(box(pit,-3,-3,6,6),45)

    # Three coloured edge couplers. The rotated outlet replaces the fourth.
    edge=poly(lit,-56,-56,56,-56,46,-46,-46,-46)
    edge+=poly(mid,-25,-56,25,-56,18,-49,-18,-49)
    if tier==1:
        socket=poly(shade,-16,-56,16,-56,16,-43,10,-37,-10,-37,-16,-43)
        socket+=poly(face,-16,-56,16,-56,9,-49,9,-45,-9,-45,-9,-49)
    elif tier==2:
        socket=poly(shade,-21,-56,21,-56,12,-47,12,-41,6,-35,-6,-35,-12,-41,-12,-47)
        socket+=poly(face,-13,-56,13,-56,13,-51,5,-43,-5,-43,-13,-51)
        socket+=box(lit,-4,-56,8,7)
    else:
        socket=poly(shade,-20,-56,20,-56,20,-50,8,-38,-8,-38,-20,-50)
        socket+=poly(face,-20,-56,20,-56,10,-46,-10,-46)
        if tier==3:
            socket+=poly(lit,-10,-56,10,-56,4,-50,-4,-50)
        else:
            socket+=poly(lit,-15,-56,15,-56,8,-49,8,-46,3,-41,-3,-41,-8,-46,-8,-49)
            socket+=poly(face,-8,-56,8,-56,3,-51,3,-48,0,-45,-3,-48,-3,-51)
            if tier==5:
                socket+=pair(poly(face,16,-42,21,-47,21,-42,16,-37,11,-37))
                socket+=at(turn(box('ffdb83',-2.5,-2.5,5,5),45),0,-52)
    base+=diagonal(repeat(edge+socket))
    save(name,56,base,px)
    # Two restrained chevrons, entirely outside the centre clamp.
    gate=poly(pit,32,-22,46,-22,56,-32,56,32,46,22,32,22)
    for x in (33,44):
        gate+=poly(low,x,-9,x+5,-9,x+12,0,x+5,9,x,9,x+7,0)
    save(name+'-out',56,gate,px)

    # The truss grows from four solid diagonals into a split rail and corner bays.
    if tier==1:
        corner=poly(lit,-56,-56,-45,-56,-16,-27,-27,-16,-56,-45)
    elif tier==2:
        corner=poly(lit,-56,-56,-33,-56,-33,-45,-14,-26,-26,-14,-45,-33,-56,-33)
        corner+=poly(mid,-56,-56,-45,-56,-23,-34,-34,-23,-56,-45)
    else:
        # Fixed solid supports on T3, boxed corner bays on T4 and T5.
        corner=poly(lit,-56,-56,-28,-56,-56,-28)
        if tier==3:
            corner+=poly(lit,-52,-44,-44,-52,-14,-22,-22,-14)
            corner+=poly(mid,-48,-36,-36,-48,-32,-44,-44,-32)
        else:
            corner+=poly(lit,-52,-32,-32,-52,-13,-33,-33,-13)
            corner+=poly(pit,-45,-32,-32,-45,-20,-33,-33,-20)
            if tier==5:
                corner+=poly(mid,-56,-32,-46,-22,-37,-22,-43,-28,-44,-28,-56,-40)
                corner+=poly(mid,-32,-56,-22,-46,-22,-37,-28,-43,-28,-44,-40,-56)
                corner+=poly(shade,-40,-32,-32,-40,-28,-36,-36,-28)
                corner+=poly(face,-40,-32,-32,-40,-30,-38,-38,-30)
    radius=(28,29,27,29,30)[tier-1]
    frame=repeat(corner)+ring(lit,radius)
    if tier==2:
        frame+=repeat(poly(mid,-15,-29,15,-29,11,-33,-11,-33))
    if tier in (2,4):
        frame+=repeat(poly(pit,-12,-32,12,-32,6,-26,-6,-26))
    if tier==4:
        frame+=repeat(poly(lit,-17,-23,-9,-31,9,-31,17,-23,12,-23,7,-27,-7,-27,-12,-23))
    if tier==5:
        frame+=repeat(poly(lit,-16,-29,16,-29,11,-34,-11,-34))
        frame+=repeat(poly(pit,-10,-31,10,-31,5,-27,-5,-27))
    if tier>=3:
        frame+=repeat(poly(mid,-10,-27,10,-27,7,-24,-7,-24))
    # Cut the centre out of every overlapping beam.
    clip='<defs><clipPath id="bay"><path clip-rule="evenodd" d="M-56 -56H56V56H-56Z M-9 -21H9L21 -9V9L9 21H-9L-21 9V-9Z"/></clipPath></defs>'
    save(name+'-top',56,clip+'<g clip-path="url(#bay)">'+diagonal(frame)+'</g>',px)

if __name__=='__main__':
    save('astral-pd',8,silhouette(secondary(),128))
    save('astral-mech-pd',8,mech_pod(9))
    save('astral-13-pd',8,mech_pod(13))
    for tier in range(1,16):
        unit(tier)
    foundry()
