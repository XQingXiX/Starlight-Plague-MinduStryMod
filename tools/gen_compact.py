"""One-tile field equipment. Separate emissive masks for the vanilla projector renderers."""
from gen_block_sprites import save, repeat, box, poly, ring, K, D, S, M, L, H, W

def housing(accent):
    jaw=(poly(D,-12,-14,-7,-16,7,-16,12,-14,7,-9,-7,-9)
        +poly(M,-11,-14,-8,-16,8,-16,11,-14,7,-11,-7,-11)
        +poly(L,-10,-14,-7,-16,6,-16,4,-14)
        +box(K,-5,-16,10,5,1)+box(accent,-3,-15,6,2)
        +poly(S,-16,-10,-10,-16,-6,-12,-12,-6)
        +poly(L,-15,-10,-10,-15,-8,-13,-13,-8)
        +poly(H,-15,-10,-10,-15,-11,-12)
        +poly('bd8448',-13,-9,-9,-13,-8,-11,-11,-8)
        +poly('ffda86',-13,-10,-10,-13,-9,-12,-12,-9))
    return box(K,-16,-16,32,32,4)+repeat(jaw)+ring(K,10)

def cross(c):
    return box(c,-2,-7,4,14)+box(c,-7,-2,14,4)

mender=(housing('79dec0')+ring('26564e',9)+ring('367f6b',8)+ring('193f3e',7)
        +cross('84eec2')+box('d0ffda',-2,-5,2,7)+box('d0ffda',-6,-2,12,2))
save('compact-mender',16,mender,32)
save('compact-mender-top',16,cross(W)+repeat(box(W,-3,-15,6,2)),32)

def hexagon(c,r):
    return poly(c,0,-r,.87*r,-.5*r,.87*r,.5*r,0,r,-.87*r,.5*r,-.87*r,-.5*r)

shield=(housing('68baf4')+hexagon('3374af',11)+hexagon('87dbff',10)+hexagon('263650',8)
        +poly('3676ae',0,-6,5,-3,5,2,0,7,-5,2,-5,-3)
        +poly('5cbaf7',0,-6,5,-3,0,0,-5,-3)+poly('a1edff',-5,-3,0,0,0,6,-5,2)
        +poly('defaff',0,-6,3,-4,-2,-2,-5,-3))
save('compact-shield',16,shield,32)
save('compact-shield-top',16,hexagon(W,9)+repeat(box(W,-3,-15,6,2)),32)
