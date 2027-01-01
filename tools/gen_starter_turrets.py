"""Starter turret heads facing up. The game supplies the standard 2x2 base."""
from gen_block_sprites import save, poly, box, turret_shell, crystal, C, I, B, Y, G, R

D,S,M,L,H='4c4d59 646674 808290 a0a3af c3c5cd'.split()

def pair(piece):
    return piece+'<g transform="scale(-1 1)">'+piece+'</g>'

def head(name,art):
    save(name,21,turret_shell(art,(D,S,M,L,H),{
        C:('51a7c6','83def5'),G:('d47953','f5aa63'),Y:('e2a962','ffe284')}),84)

# Glint: a stepped crystal lance with swept fins and an exposed feed channel.
spine=box(D,-4,-18,8,26,1)+box(S,-3,-18,6,22,1)
spine+=box(L,0,-18,3,19,1)+box(B,-1,-17,2,15)+box(I,-1,-16,2,8)
spine+=pair(poly(M,1,-18,4,-18,4,-14,1,-11)+poly(H,1,-18,4,-18,4,-17,1,-15))
spine+=box(D,-6,-6,12,18,3)
fin=poly(S,3,-4,8,-10,10,-8,10,-3,14,1,14,9,11,12,6,7,3,7)
fin+=poly(M,4,-2,8,-7,8,-2,12,2,12,8,8,4,5,4)
fin+=poly(L,4,-2,8,-9,10,-7,10,-3,8,-5,5,0)
fin+=poly(C,7,-1,13,5,13,8,7,2)
fin+=poly(D,5,4,12,11,10,12,5,7)
fin+=poly(H,10,0,12,2,12,4,10,2)
spine+=pair(fin)
breech=poly(M,0,-7,6,-1,6,9,0,14,-6,9,-6,-1)
breech+=poly(L,0,-7,6,-1,6,5,0,11)
breech+=poly(S,-6,5,0,11,6,5,6,9,0,14,-6,9)
breech+=poly(D,0,-4,4,0,4,5,0,9,-4,5,-4,0)
breech+=poly(B,0,-3,3,1,3,4,0,7,-3,4,-3,1)
breech+=poly(C,0,-3,3,1,0,7,-3,1)+poly(I,0,-3,2,1,0,3,-2,1)
head('glint',spine+breech)

# Duststorm: flared muzzle, twin recoil sleeves and a graphite breech.
body=box(D,-10,-6,20,19,4)
choke=poly(S,-11,-14,11,-14,11,-10,7,-6,7,1,-7,1,-7,-6,-11,-10)
choke+=poly(M,0,-13,10,-13,10,-10,6,-6,6,-1,0,-1)
choke+=box(L,-11,-14,22,4,1)+box(D,-8,-14,16,2)
choke+=pair(poly(H,8,-14,10,-14,11,-13,11,-11,8,-11))
choke+=box(D,-6,-9,12,7,1)
for x in (-4,0,4):
    choke+=box(M,x-1,-8,2,6)
guard=poly(M,7,-5,11,-7,14,-4,14,6,9,11,6,8,9,3)
guard+=poly(L,7,-5,11,-7,14,-4,14,-1,11,-4,8,-2)
guard+=poly(S,9,3,14,-2,14,6,9,11,7,9,10,6)
guard+=poly(G,9,2,14,-3,14,1,9,6)+poly(Y,12,-1,14,-3,14,1,12,3)
body+=choke+pair(guard)
body+=box(D,-9,-4,18,16,4)+box(M,-8,-4,16,15,3)
body+=poly(L,-8,-1,-5,-4,5,-4,8,-1,8,2,5,-1,-5,-1,-8,2)
body+=poly(S,-8,4,-4,8,4,8,8,4,8,8,5,11,-5,11,-8,8)
body+=box(D,-6,0,12,7,2)
for x in (-3,0,3):
    body+=box(H,x-1,1,2,4)
body+=poly(G,-5,8,5,8,2,11,-2,11)+poly(Y,-2,8,5,8,3,10,0,10)
head('duststorm',body)
