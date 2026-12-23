"""Meteor's fixed turntable, symmetric focusing vanes, and firing mask."""
from gen_block_sprites import save, plate, poly, box, ring, chassis, bearing, repeat, turret_shell, crystal
ink,dark,mid,lit,silver,blue,ice,gold,sun='41414f 58596a 787b90 9ea6b7 c2ccda 467dc2 86e2ff e59f5e ffe17c'.split()
base=chassis(32)+repeat(plate(-30,-30,17,17,4,(silver,lit,mid))+box(dark,-27,-27,10,10,3)+box(mid,-25,-25,6,6,2))
base+=bearing(26,dark)+repeat(box(mid,-4,-29,8,5,1)+box(lit,-3,-29,6,2))+ring(ink,21)+ring(dark,18)
save('meteor-base',32,base)

def pair(art):
    return art+'<g transform="scale(-1 1)">'+art+'</g>'

# The twin focusing rails end 30 world units forward of the pivot.
rail=poly(dark,2,-56,6,-60,9,-57,9,-32,13,-23,13,-6,3,-7)
rail+=poly(mid,5,-59,9,-55,9,-31,12,-23,7,-25,5,-34)
rail+=poly(lit,2,-56,6,-60,6,-32,10,-24,6,-21,2,-26)
rail+=poly(silver,2,-56,6,-60,6,-49,2,-45)
rail+=poly(ink,5,-48,9,-52,9,-48,5,-44)
rail+=poly(gold,5,-47,9,-51,9,-49,5,-45)
rail+=poly(blue,1.5,-56,4,-54,4,-19,1.5,-16)
rail+=box(ice,1.5,-54,1.5,35)
for y in (-33,-26,-19):
    rail+=poly(mid,5,y,12,y+4,12,y+8,5,y+4)+poly(silver,5,y,12,y+4,12,y+6,5,y+2)

# Swept shoulders taper into a split tail. Keep the negative space behind the root.
wing=poly(ink,8,-21,15,-16,33,10,37,30,22,19,20,22,9,14)
wing+=poly(dark,9,-13,17,-10,32,9,36,28,24,15,21,17,10,10)
wing+=poly(mid,9,-20,15,-16,33,10,36,26,29,15,12,-1)
wing+=poly(lit,10,-20,15,-16,33,10,35,21,28,10,10,-6)
wing+=poly(silver,10,-20,15,-16,27,2,13,-10)
wing+=poly(ink,13,-7,26,6,29,14,14,5)
wing+=poly(blue,14,-4,25,7,26,10,14,2)
wing+=poly(ice,15,-2,24,7,15,1)
wing+=poly(gold,26,5,31,9,34,20,29,13)
wing+=poly(sun,26,5,30,8,32,14,28,10)
wing+=poly(mid,10,4,21,12,23,20,11,14)
wing+=poly(lit,10,4,21,12,22,15,11,9)
wing+=poly(dark,8,10,17,17,16,27,7,19)
wing+=poly(lit,10,13,15,17,14,23,10,19)
body=box(ink,-13,-15,26,40,8)+pair(rail+wing)
body+=plate(-13,-12,26,32,7,(silver,lit,mid))+box(dark,-9,-10,18,24,6)
body+=poly(ink,0,-17,8,-1,0,13,-8,-1)+crystal(blue,12,6)+crystal(ice,8,4)+crystal('e8fcff',5,2)
body+=pair(poly(gold,0,18,9,10,9,14,0,23)+poly(sun,0,18,9,10,9,12,0,20))
save('meteor',64,turret_shell(body))
save('meteor-heat',64,pair(box('ffffff',1.5,-55,2.5,37)+poly('ffffff',15,-2,24,7,15,1))+crystal('ffffff',12,5))
