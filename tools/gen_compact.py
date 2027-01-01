"""One-tile projectors. Projector top layers are tinted by the engine."""
from gen_block_sprites import box, poly, ring, facet, turn, repeat, save, W

deep,side,steel,lit='4a4b53 6e7080 989aa4 b0b9c0'.split()
brass,pyrite,glint='b67e41 e6b158 ffdb82'.split()
ice,blue,crystal='bce9f5 6faccb 6ce0ea'.split()
rim=(lit,'c8d3dc',lit,steel,side,deep,side,steel)
base=box(side,-16,-16,32,32)+poly(lit,-16,-16,16,-16,16,16)+box(steel,-12,-12,24,24,4)

# Recessed split bearing and two oblique jaws, with ice-blue repair lenses.
mender=base+ring(deep,12)+facet(12,9,(side,deep,side,steel,lit,steel,lit,steel))
mender+=ring(steel,7)+facet(7,4,rim)+ring(blue,4)+ring(ice,3)
for i in range(2):
    shoe=poly(brass,-16,-7,-7,-16,1,-16,-5,-10,-10,-5,-16,1)
    shoe+=poly(pyrite,-16,-7,-7,-16,-2,-16,-16,-2)
    shoe+=poly(glint,-16,-7,-7,-16,-5,-16,-16,-5)
    mender+=turn(shoe,180*i)
lens=poly(ice,5,-16,12,-16,16,-12,16,-5,12,-5,12,-9,9,-12,5,-12)
save('compact-mender',16,mender+repeat(lens,2),32)
save('compact-mender-top',16,ring(W,3)+repeat(lens,2),32)

# Four separated vanes surround a luminous crystal, without a painted badge.
shield=base+ring(deep,13)+facet(13,10,rim)+ring(side,8)+ring(deep,6)
for i in range(4):
    band=poly(glint if i<2 else pyrite,-6,-16,6,-16,3,-12,-3,-12)
    band+=poly(pyrite if i<2 else brass,-3,-12,3,-12,2,-10,-2,-10)
    shield+=turn(band,90*i)
arc=poly(crystal,-4,-8,4,-8,3,-6,-3,-6)
shield+=repeat(arc)+ring(crystal,4)+poly(ice,-4,-2,-2,-4,2,-4,4,-2,0,0,-4,1)
save('compact-shield',16,shield,32)
save('compact-shield-top',16,repeat(arc)+ring(W,2),32)
