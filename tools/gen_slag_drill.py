"""Fourfold cutting head and fixed faceted housing for the 3x3 slag drill."""
from gen_block_sprites import save, poly, box, ring, repeat, turn, crystal

pit,deep,shade,mid,face,edge='251d38 382643 513350 76466c a06690 c18ba8'.split()
cold,sea,cyan,ice='25455c 238595 42dbce b2fff1'.split()
rust,fire,gold,hot='aa424b ff7947 ffd170 fff3b9'.split()

base=box(shade,-24,-24,48,48)+poly(mid,-24,-24,24,-24,24,24)
base+=repeat(box(deep,-7,-24,14,6)+box(cold,-5,-23,10,3)+box(cyan,-4,-23,8,1))
for i,c in enumerate([face,edge,face,mid]):
    plate=poly(deep,-24,-20,-20,-24,-7,-24,-7,-18,-18,-7,-24,-7)
    plate+=poly(c,-24,-20,-20,-24,-7,-24,-7,-21,-21,-7,-24,-7)
    plate+=poly([mid,face,mid,shade][i],-22,-19,-19,-22,-9,-22,-22,-9)
    plate+=poly(shade,-22,-17,-17,-22,-13,-22,-22,-13)
    plate+=poly(fire,-22,-19,-19,-22,-16,-22,-22,-16)
    plate+=poly(gold,-22,-19,-19,-22,-17,-22,-22,-17)
    base+=turn(plate,i*90)
base+=ring(face,20)+poly(deep,-20,-8,-8,-20,8,-20,20,-8,20,8,14,14,-14,-14)
base+=ring(pit,18)+ring(cold,16)+ring(pit,14)
save('slag-drill',24,base)

blade=poly(sea,-6,-4,-8,-10,-2,-17,5,-17,11,-12,8,-9,3,-12,0,-9,1,-4)
blade+=poly(cyan,-8,-10,-2,-17,5,-17,9,-14,0,-14,-5,-8,-5,-5)
blade+=poly(ice,-8,-10,-2,-17,5,-17,-1,-16,-7,-9)
blade+=poly(rust,-3,-10,0,-14,6,-14,11,-12,8,-9,3,-11,0,-8)
blade+=poly(fire,-3,-10,0,-14,6,-14,11,-12,2,-12,-1,-9)
blade+=poly(gold,0,-14,6,-14,11,-12,1,-13,-3,-10)
save('slag-drill-rotator',24,repeat(blade)+ring(deep,9)+ring(fire,8))
cap=ring(edge,7)+poly(mid,-7,-3,3,7,-3,7,-7,3)+ring(shade,6)
cap+=crystal(gold,8,3)+ring(pit,4)
save('slag-drill-top',24,cap)
save('slag-drill-item',24,ring('ffffff',3))
