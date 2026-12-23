"""Build infected armor from the same SVG geometry as the normal units."""
from gen_block_sprites import SVG, save, poly, box, ring
import re

# Only the neutral metal ramps change. Team cells, exhaust and weapon heat
# are still the original layers and never go through the palette swap.
tones = {
    '252633':'19132a','373744':'201932','565666':'231a35',
    '444451':'36213f','5a5966':'492c53','484854':'392348','505263':'392348',
    '636370':'573561','686d81':'573561','868693':'764574','898fa3':'764574',
    'ababb6':'a06890','aeb9c9':'a06890','d8e2e9':'d89bb9'
}
pattern=r'astral-(?:\d+(?:-base|-leg|-shoulder|-pd|-gold|-blue)?|gun-\d+(?:-armor|-deck|-fin)?|mech-pd|pd)'
for src in SVG.glob('astral-*.svg'):
    if not re.fullmatch(pattern,src.stem): continue
    art=src.read_text()
    if not any('#'+key in art for key in tones): continue
    for a,b in tones.items(): art=art.replace('#'+a,'#'+b)
    (SVG/(src.stem+'-blighted.svg')).write_text(art)

K,D,M,L='201932 402344 733e6a aa5a83'.split()
B,C,H='23415c 218998 40e5df'.split()
# A layered, split socket with uneven cyan thorns, tipped toward local -Y.
for i,(a,b,c) in enumerate([(16,9,12),(11,15,8),(14,6,16)]):
    art=poly(K,-10,-3,-6,-9,1,-8,8,-6,10,2,5,8,-4,9,-9,5)
    art+=poly(M,-9,-3,-6,-7,1,-6,7,-5,8,2,4,7,-4,8,-7,4)
    art+=poly(L,-9,-3,-6,-7,0,-6,-5,-4,-7,2)
    for angle,l,w in [(-26,a,4),(35,b,3),(105,c,3),(211,b+1,3),(272,10,2)]:
        blade=poly(K,-w-1,-3,-w,-8,3,-l,2,-7,w,-3)
        blade+=poly(C,-w,-3,1-w,-8,3,-l,1,-6,w-1,-3)
        blade+=poly(H,1-w,-7,3,-l,-1,-6)
        art+=f'<g transform="rotate({angle+i*11})">{blade}</g>'
    art+=ring(K,7)+ring('9e3c53',6)+ring('ea6440',4)
    art+=box('ff914e',-9,3,2,2)+box('ffbc60',6,-7,2,2)
    save('astral-cyst-'+str(i),16,art,64)
    if i==0:
        heart=(SVG/'blight-mat-heart.svg').read_text().splitlines()[1:-1]
        save('pollution',16,art+'<g transform="translate(-16 -16)">'+''.join(heart)+'</g>',32)

# Separate proximal segment and hooked tip pivot around their inner joints.
arm=poly(K,-4,1,-3,-6,0,-9,5,-12,3,-5,2,0)
arm+=poly(M,-3,0,-2,-6,4,-11,1,-4,1,0)
arm+=poly(L,-3,-1,-2,-6,3,-10,-1,-4)
arm+=poly(C,-2,-4,-7,-9,-1,-6)+poly(H,-2,-5,-7,-9,-3,-7)
save('astral-tendril',12,arm,48)
claw=poly(K,-3,2,-4,-3,-1,-7,8,-11,3,-5,2,0)
claw+=poly(B,-2,1,-3,-3,0,-7,8,-11,2,-5,1,0)
claw+=poly(C,-3,-3,0,-7,8,-11,1,-5,-1,-1)
claw+=poly(H,0,-7,8,-11,0,-6)
claw+=ring(D,3)+ring(L,1.7)
save('astral-hook',12,claw,48)

# Unequal blade clusters breaking through the outside plates.
for i,(tip,lean,side) in enumerate([(-16,-4,-8),(-12,6,-10),(-15,2,-5)]):
    art=poly(K,-7,4,-6,-4,-3,-8,lean,tip,3,-6,7,-3,6,4,0,8)
    art+=poly(M,-6,3,-4,-4,1,-5,6,1,3,5,-1,6)
    art+=poly(L,-5,3,-4,-4,0,-5,-2,0,1,3)
    art+=poly(B,-4,1,-2,-7,lean,tip,3,-6,2,-2)
    art+=poly(C,-3,0,-2,-7,lean,tip,2,-6,1,-3)
    art+=poly(H,-2,-5,lean,tip,0,-6,-2,-2)
    art+=poly(K,0,4,4,-4,11,side,6,2)
    art+=poly(C,1,3,4,-3,11,side,5,1)
    art+=poly(H,3,0,5,-3,11,side)
    art+=box('ff8a4b',-2,2,2,2)
    save('astral-barbs-'+str(i),16,art,64)
