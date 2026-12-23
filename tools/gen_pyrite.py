"""Editable pyrite cubes, hydraulic drill layers and copper converter."""
from gen_block_sprites import save, poly, box, ring, repeat, turn, chassis, K,D,S,M,L

brass, gold, light, glint = '815736','c09043','eac468','fff0a7'

def cube(x,y,r):
    return (poly(brass,x-r,y-r//2,x,y-r,x+r,y-r//2,x+r,y+r//2,x,y+r,x-r,y+r//2)
        +poly(gold,x-r,y-r//2,x,y,x,y+r,x-r,y+r//2)
        +poly(light,x-r,y-r//2,x,y-r,x+r,y-r//2,x,y)
        +poly(glint,x-r,y-r//2,x,y-r,x+2,y-r+1,x-r+2,y-r//2+1))

save('pyrite',16,cube(-6,-5,8)+cube(7,3,8)+cube(-4,6,9),32)
for i,coords in enumerate([
    [(-8,-6,5),(3,-10,4),(8,2,5),(-4,6,6)],
    [(-10,-8,3),(3,-5,7),(-8,4,5),(5,9,4)],
    [(-6,-8,6),(8,-5,4),(-8,7,4),(4,5,6)]
],1):
    save('ore-pyrite'+str(i),16,''.join(cube(*args) for args in coords),32)

# The stationary jaw plates use the ore's diagonal light and shadow.
base=chassis(16)+ring(D,13)+ring('353542',11)
for i in range(4):
    face,edge=[(gold,light),(light,glint),(gold,light),(brass,gold)][i]
    plate=poly(face,-15,-13,-13,-15,-6,-15,-6,-12,-12,-6,-15,-6)
    plate+=poly(edge,-15,-13,-13,-15,-6,-15,-8,-13,-12,-13,-15,-10)
    base+=turn(plate+box(light if i<2 else gold,-3,-15,6,2),90*i)
save('hydraulic-drill',16,base)
blade=poly(brass,-3,-3,-4,-8,-1,-13,5,-12,3,-9,1,-5,2,-2)
blade+=poly(gold,-3,-3,-4,-8,-1,-13,5,-12,1,-9,-1,-4)
blade+=poly(light,-4,-8,-1,-13,5,-12,2,-10,-1,-9,-3,-5)
blade+=poly(glint,-2,-11,-1,-13,5,-12,2,-11)
save('hydraulic-drill-rotator',16,repeat(blade)+ring(S,6)+ring(light,5))
save('hydraulic-drill-top',16,ring(gold,4)+ring(D,3)+ring(glint,2))
save('hydraulic-drill-item',16,ring('ffffff',2))

# Two opposing press jaws surround a recessed work chamber.
base=box(S,-16,-16,32,32)+repeat(poly(M,-16,-16,-5,-16,-5,-11,-11,-5,-16,-5))
base+=poly(L,-16,-16,-6,-16,-6,-13,-13,-6,-16,-6)
base+=repeat(poly(D,-5,-16,5,-16,5,-10,-5,-10))
base+=ring(D,12)+ring(M,10)
def jaw(shade,face):
    metal=poly(shade,-13,-5,-8,-10,-2,-10,-2,-6,-6,-2,-6,2,-2,6,-2,10,-8,10,-13,5)
    return metal+poly(face,-13,-5,-8,-10,-2,-10,-2,-6,-6,-2,-6,1,-13,1)
press=base
base+=jaw('bb674e','f39c6a')+turn(jaw(light,gold),180)
base+=ring(D,6)+ring(S,4)
save('pyrite-converter',16,base,32)
save('tungsten-converter',16,press+jaw('5864ab','8c9fff')+turn(jaw('a3bbc9','768a9a'),180)+ring(D,6)+ring(S,4),32)
