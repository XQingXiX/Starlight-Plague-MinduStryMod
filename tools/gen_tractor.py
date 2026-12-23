"""Layered blue steel tractor drill, with counter-bevelled bearing seat."""
from gen_block_sprites import save, poly, box, ring, repeat, turn

deep,shade,mid,face,edge='394759 53657d 728ba2 96aec2 c0d3df'.split()
ochre,gold,light='bc843d f7ca56 ffe996'.split()
base=box(mid,-16,-16,32,32)
base+=poly(shade,-16,-16,16,16,-16,16)
base+=repeat(poly(deep,-5,-16,5,-16,5,-13,-5,-13))
for i,c in enumerate([face,edge,face,mid]):
    plate=poly(c,-16,-13,-13,-16,-5,-16,-5,-13,-13,-5,-16,-5)
    plate+=poly([gold,light,gold,ochre][i],-16,-10,-10,-16,-7,-16,-16,-7)
    base+=turn(plate+box(c,-3,-15,6,2),i*90)
base+=ring(edge,13)
base+=poly(shade,-13,-5,-5,-13,5,-13,13,-5,13,5,9,9,-9,-9)
base+=ring(deep,11)
save('tractor-drill',16,base)
jaw=poly(mid,-3,-3,-4,-7,0,-11,5,-9,4,-6,1,-7,0,-3)
jaw+=poly(face,-3,-3,-4,-7,0,-11,5,-9,1,-9,-2,-6)
jaw+=poly(gold,-4,-7,0,-11,5,-9,4,-7,0,-8,-3,-5)
jaw+=poly(light,-4,-7,0,-11,5,-9,0,-9)
save('tractor-drill-rotator',16,repeat(jaw)+ring(shade,6)+ring(gold,5))
save('tractor-drill-top',16,ring(face,4)+poly(mid,-4,-2,-2,-4,4,2,2,4,-2,4,-4,2)+ring(deep,3))
save('tractor-drill-item',16,ring('ffffff',2))
