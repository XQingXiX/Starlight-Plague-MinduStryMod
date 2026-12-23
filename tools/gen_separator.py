"""A centrifugal blower, dust tray on rails and a recessed delivery slot."""
from gen_block_sprites import save, box, poly, ring, plate, chassis, repeat, turn, K,D,S,M,L,H,B,C,I,Y

def at(x,y,art):
    return f'<g transform="translate({x} {y})">{art}</g>'

body=chassis(32)+box(D,-29,-28,58,56,5)+box(K,-30,-18,60,36)
# Recessed bed under the sliding pan. Only the two runners remain exposed.
body+=box('373743',-18,-15,36,30,3)+box('30303d',-17,-12,34,24,2)
for y in [-17,14]:
    body+=box(D,-30,y,60,3)+box(L,-28,y+1,56,1)
cap=plate(-19,-30,38,11,3)+box(D,-11,-28,22,6,2)+box(S,-9,-27,18,4,1)
cap+=box(K,-5,-27,10,4,1)+box(Y,-3,-26,6,2)
body+=cap+turn(cap,180)
# The rail passes below the two armored tunnels. Their inside lips overlap the moving artwork.
end=box(K,-31,-29,15,58,3)+plate(-30,-28,13,56,3)
for y in [-25,15]:
    end+=box(D,-28,y,9,10,2)+box(Y,-26,y+3,5,3)
end+=box(D,-19,-17,3,34)+box(L,-19,-16,1,32)
cover=end+turn(end,180)
cover+=at(-23,0,ring(K,9)+ring(L,8)+ring(K,7))
cover+=box(K,19,-12,10,24,2)
for y in range(-10,11,5):
    cover+=box(S,20,y-1,8,3,1)+box(C,21,y-1,6,1)
blade=poly(B,-1,-1,-4,-5,-3,-8,1,-9,5,-7,3,-4,1,-2)
blade+=poly(C,-3,-5,-3,-8,1,-9,5,-7,1,-6,-1,-3)
blade+=poly(I,-3,-8,1,-9,4,-7,0,-8)
fan=repeat(blade,5)+ring(K,3)+ring(Y,2)
# Raised steel rim, inset floor and a pair of gold handles.
tray=box(K,-16,-16,32,32,4)+box(M,-15,-15,30,30,4)
tray+=poly(H,-15,-11,-11,-15,11,-15,14,-12,-11,-12,-15,-8)
tray+=box(D,-13,-13,26,26,3)+box('88899b',-12,-10,24,22,2)
tray+=poly(L,-12,8,-9,10,9,10,12,8,10,12,-10,12)
handle=box(K,-6,-16,12,4,1)+box(Y,-4,-15,8,2)
tray+=handle+turn(handle,180)
save('dust-separator',32,body,64)
save('dust-separator-fan',10,fan,20)
save('dust-separator-tray',16,tray,32)
save('dust-separator-cover',32,cover,64)
save('dust-separator-icon',32,body+tray+cover+at(-23,0,'<g transform="scale(.8)">'+fan+'</g>'),64)
