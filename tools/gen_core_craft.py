"""Mortarian aircraft. Nose up, two pixels per unit. Facets meet without strokes."""
import re
from gen_block_sprites import save, poly, box

def pair(piece):
    return piece+'<g transform="scale(-1 1)">'+piece+'</g>'

# Directional light from the upper left. Each plate has its own crest,
# sloped side and a short shadow on the lower deck.
def facet(value,*points):
    color='f5fbff' if value>0 else '222640'
    return f'<g opacity="{abs(value)/100}">'+poly(color,*points)+'</g>'

def outline(name,x,y,art):
    # Two texture pixels, expanded before supersampling. Interior faces are
    # opaque and the whole silhouette is drawn behind the hull just once.
    mask=re.sub(r'fill="#[0-9a-f]+"', 'fill="#454656"', art)
    mask=re.sub(r' opacity="[^"]+"', '', mask)
    save(name+'-outline',y,'<g stroke="#454656" stroke-width="2" stroke-linejoin="round">'+mask+'</g>',y*4,x*4)

def craft(kind,x,y,wing,hull,cell):
    outline('pilot-'+kind,x,y,pair(wing)+hull)
    for suffix,art in [('',pair(wing)+hull),('-cell',cell)]:
        save('pilot-'+kind+suffix,y,art,y*4,x*4)

def weapon(kind,r,body,heat):
    # The moving barrel carries its highlights through recoil.
    edge={'pyrite':(0,-6,2,-5,2,2,0,4),
          'tungsten':(0,-12,3,-6,3,6,0,10),
          'nova':(0,-10,2,-8,3,6,0,10),
          'flare':(4,-12,6,-7,6,5,2,9,4,1)}[kind]
    body+=facet(-30,*edge)
    if kind=='flare':
        body+=facet(32,-4,-12,-6,-7,-6,5,-4,7)
        body+=facet(-26,0,0,3,5,0,10)
    outline('pilot-'+kind+'-gun',r,r,body)
    save('pilot-'+kind+'-gun',r,body,r*4)
    save('pilot-'+kind+'-gun-heat',r,heat,r*4)

S,M,L,H='65697e 898fa4 aeb7c8 d2dae0'.split()
A,B,C='c77b47 f2b85e ffe296'.split()
T,U,V='5088a3 68c5d8 aff4ed'.split()
O,F='c9694b ff975d'.split()
W='ffffff'

# Goldwing: swept fins with inset gold rails and a split exhaust.
wing=poly(S,0,-12,4,-5,7,-8,8,-1,11,6,11,13,7,9,4,15,0,15)
wing+=poly(M,0,-12,4,-5,7,-8,8,-1,11,6,11,10,6,5,3,12,0,11)
wing+=poly(L,0,-12,4,-5,7,-8,8,-1,11,6,7,3,4,0,1,3)
wing+=poly(H,0,-12,3,-6,2,-1,0,-5)
wing+=poly(A,5,-2,9,4,9,8,5,3)
wing+=poly(B,5,-2,9,4,9,6,5,1)
wing+=poly(C,5,-2,7,1,7,3,5,1)
wing+=poly(T,3,6,6,3,6,7,3,11)
wing+=poly(V,3,6,6,3,6,5,3,8)
hull=poly(M,0,-10,4,-4,4,6,0,12,-4,6,-4,-4)
hull+=poly(A,0,-6,3,-1,3,3,0,7,-3,3,-3,-1)
hull+=poly(B,0,-6,3,-1,0,4,-3,-1)
hull+=poly(C,0,-5,1,-1,0,2,-1,-1)
hull+=facet(40,-11,6,-8,-1,-7,-8,-6,-3,-7,1)
hull+=facet(-39,7,-8,8,-1,11,6,11,13,9,9,9,4,6,-1)
hull+=facet(-35,0,-6,4,-4,4,6,0,12,2,5,2,-1)
hull+=box(U,-2,12,4,2,1)
craft('pyrite',12,16,wing,hull,poly(W,0,5,1,7,3,8,1,9,0,11,-1,9,-3,8,-1,7))
weapon('pyrite',7,poly(L,-2,-4,0,-6,2,-4,2,2,0,4,-2,2)+box(B,-1,-4,2,6,1),box(W,-1,-5,2,7,1))

# Frostwing: a single long swept leading edge, split trailing tips.
wing=poly(S,0,-25,5,-12,6,-5,15,14,15,28,8,20,4,13,4,29,0,30)
wing+=poly(M,0,-25,5,-12,6,-5,15,14,15,24,6,11,3,21,0,25)
wing+=poly(L,0,-25,5,-12,6,-5,15,14,15,19,5,1,0,-7)
wing+=poly(H,0,-24,3,-16,5,-5,2,-9)
wing+=poly(T,4,-3,12,12,12,18,4,7)
wing+=poly(U,4,-3,12,12,12,15,4,2)
wing+=poly(V,4,-3,8,4,8,7,4,0)
wing+=poly(L,4,6,7,11,4,23,2,19)
hull=poly(T,0,-15,4,-6,4,5,0,14,-4,5,-4,-6)
hull+=poly(U,0,-15,3,-6,3,3,0,9,-3,3,-3,-6)
hull+=poly(V,0,-13,2,-6,0,0,-2,-6)
hull+=box(U,-3,26,6,2)
hull+=facet(40,-15,14,-6,-5,-5,-12,-4,-5,-6,0,-15,19)
hull+=facet(-35,5,-12,6,-5,15,14,15,24,12,18,12,12,5,0)
hull+=facet(-44,3,-12,6,-5,7,11,4,20,4,5)
hull+=facet(35,-4,-6,0,-15,0,0,-3,5)
hull+=facet(-24,0,-15,4,-6,4,5,0,14,0,9,2,3,2,-6)
hull+=facet(32,-7,11,-4,6,-4,13,-5,17)
hull+=facet(-42,4,13,8,18,15,24,15,28,8,20)
hull+=facet(-35,-4,18,0,23,4,18,4,26,-4,26)
hull+=facet(32,-3,26,3,26,1,27,-3,27)
craft('tungsten',16,32,wing,hull,poly(W,-4,9,0,15,4,9,4,15,0,22,-4,15))
weapon('tungsten',13,poly(M,0,-12,3,-6,3,6,0,10,-3,6,-3,-6)+
       poly(L,0,-12,2,-6,2,3,0,6,-2,3,-2,-6)+box(U,-1,-10,2,12,1),box(W,-1,-11,2,14,1))

# Emberwing: stepped shoulder turbines and a long central dart.
wing=poly(S,0,-33,6,-23,8,-13,12,-18,15,-9,15,3,23,21,23,34,15,27,12,30,6,30,4,33,0,33)
wing+=poly(M,0,-33,6,-23,8,-13,12,-18,15,-9,15,3,23,21,23,30,14,21,10,29,4,26,0,32)
wing+=poly(L,0,-33,6,-23,8,-13,12,-18,15,-9,15,3,10,-2,6,2,0,-8)
wing+=poly(H,0,-33,5,-23,6,-16,0,-22)
wing+=poly(L,15,3,23,21,23,25,15,13)
wing+=poly(F,15,6,21,18,21,22,15,14)
wing+=poly(S,6,1,11,-4,15,1,15,9,11,13,6,8)
wing+=poly(M,6,1,11,-4,15,1,15,6,11,10,6,5)
wing+=poly(U,7,2,11,-2,15,2,11,7)
wing+=poly(V,7,2,11,-2,15,2,11,4)
wing+=poly(U,10,-11,12,-14,13,-10,13,-5,10,-8)
wing+=poly(L,6,6,13,14,13,26,7,20)
wing+=poly(F,7,13,13,19,13,25,7,19)
wing+=poly(O,7,19,13,25,12,28,7,23)
wing+=poly(S,6,26,12,26,13,29,12,30,6,30,5,29)
hull=poly(M,0,-26,6,-15,6,18,0,26,-6,18,-6,-15)
hull+=poly(T,0,-14,5,-6,5,4,0,12,-5,4,-5,-6)
hull+=poly(U,0,-10,2,-4,5,0,2,2,0,8,-2,2,-5,0,-2,-4)
hull+=poly(V,0,-6,2,0,0,4,-2,0)
hull+=poly(F,-6,9,0,16,6,9,6,15,0,22,-6,15)
hull+=box(S,-4,29,8,4,1)
# Faceted nacelles rise over the swept wings.
hull+=pair(facet(-42,13,10,16,6,18,21,15,27,11,30,13,24))
hull+=facet(36,-23,21,-15,3,-15,9,-21,21,-23,25)
hull+=facet(-30,15,3,23,21,23,30,18,23,18,14)
for x in (-11,11):
    hull+=facet(36,x-4,-9,x+1,-16,x-1,-8,x-1,-3,x-4,0)
    hull+=facet(-37,x+1,-14,x+4,-7,x+4,1,x+1,-2)
    hull+=facet(42,x-4,2,x,-2,x,3)
    hull+=facet(-32,x,-2,x+4,2,x,7)
    hull+=facet(-33,x-4,5,x,9,x+4,5,x+4,9,x,14,x-4,10)
    hull+=facet(26,x-2,12,x+2,16,x+2,23,x-2,19)
hull+=facet(30,-6,-15,-2,-22,-2,-12,-6,-5)
hull+=facet(-43,4,-22,8,-13,8,-4,6,1,6,17,9,22,7,30,3,31,0,26,5,17,5,-10)
hull+=facet(33,-5,-6,0,-14,0,0,-5,4)
hull+=facet(-28,0,0,5,-6,5,4,0,12)
hull+=facet(35,-6,9,0,16,0,19,-6,13)
hull+=facet(-27,0,16,6,9,6,15,0,22)
# Recessed exhaust lips end before the plume centres (0,36) and (±9,32).
hull+=pair(poly('424857',5,26,13,26,12,30,6,30)+box(T,6,27,6,2)+box(V,7,28,4,1))
hull+=box('424857',-4,30,8,3,1)+box(T,-3,30,6,2)+box(V,-2,31,4,1)
# Keep the central nose as a fixed construction tip.
hull+=poly(L,0,-38,3,-33,4,-22,6,-17,0,-11,-6,-17,-4,-22,-3,-33)
hull+=poly(H,0,-38,2,-33,2,-22,0,-19,-2,-22,-2,-33)
hull+=pair(poly(F,0,-21,5,-16,5,-13,0,-18))+facet(-30,0,-38,3,-33,4,-22,6,-17,0,-11)
craft('nova',24,40,wing,hull,poly(W,0,21,2,24,4,26,2,27,0,30,-2,27,-4,26,-2,24))
# Pivot (±12,-16), muzzle (±12,-26) in the local two-pixel grid.
weapon('nova',11,poly(S,-2,-10,2,-10,3,-6,3,7,0,10,-3,7,-3,-6)+
       box(L,-2,-10,4,14,1)+box(H,-1,-9,2,10)+box(F,-2,-9,4,3)+
       poly(U,-3,1,0,4,3,1,3,5,0,8,-3,5),box(W,-2,-10,4,8,1))

# Starwing: matched wing emitters, overlapping lateral vanes, and a recessed stellar drive.
wing=poly(S,0,-22,15,-12,22,-1,24,11,31,24,31,38,24,32,19,47,11,47,6,39,5,53,0,54)
wing+=poly(M,1,-16,19,-8,24,11,31,24,31,34,21,23,17,42,8,35,0,43)
wing+=poly(L,19,-1,24,11,31,24,31,28,20,13)
wing+=poly(U,21,10,28,20,28,25,21,16)
wing+=poly(F,25,23,29,29,29,32,25,27)
wing+=poly(L,8,16,20,5,21,23,16,36,8,29)
wing+=poly(M,8,19,16,11,16,25,11,31,8,28)
wing+=poly(T,11,28,19,19,19,25,11,34)
wing+=poly(V,11,28,19,19,19,22,11,31)
wing+=box(U,11,43,8,3,1)
# The two identical rail seats sit on x=+/-15. Their forward tips are weapon layers.
rail=poly(S,8,-30,15,-42,22,-35,22,12,17,20,7,12)
rail+=poly(M,8,-30,15,-42,22,-35,22,5,17,14,8,6)
rail+=poly(L,8,-30,15,-42,22,-35,22,-16,8,-28)
rail+=poly(T,8,-28,22,-14,22,-8,8,-22)
rail+=poly(U,8,-28,22,-14,22,-11,8,-25)
rail+=poly(L,8,-20,22,-6,22,0,8,-14)
for y in (-13,-6,1):
    rail+=poly(S,11,y,19,y+8,19,y+14,11,y+6)
hull=pair(rail)
hull+=poly(S,0,-28,9,-13,9,29,0,43,-9,29,-9,-13)
hull+=poly(M,0,-28,9,-13,9,21,0,35,-9,21,-9,-13)
hull+=poly(L,0,-24,9,-10,9,4,0,14,-9,4,-9,-10)
hull+=poly(U,0,-2,4,10,10,17,4,21,0,33,-4,21,-10,17,-4,10)
hull+=poly(F,0,4,3,13,9,17,3,20,0,30,-3,20,-9,17,-3,13)
hull+=box(U,-4,49,8,3,1)
hull+=pair(facet(-32,19,-19,22,-16,22,12,17,20,9,15,9,10,17,15,19,11))
hull+=pair(facet(34,8,-28,11,-25,11,4,8,1))
hull+=facet(40,-9,-10,-4,-17,-4,9,-9,4)
hull+=facet(-33,0,-9,6,-15,9,-10,9,5,4,10,0,-2)
hull+=facet(-45,9,-10,12,-7,12,19,9,29)
hull+=facet(34,-10,17,-4,10,0,-2,0,17)
hull+=facet(-24,0,17,10,17,4,21,0,33)
hull+=facet(-36,0,35,9,21,9,29,0,43)
hull+=facet(30,-31,24,-24,11,-21,11,-24,18,-31,30)
hull+=facet(-34,21,12,31,24,31,34,28,28,23,20)
for x in (-15,15):
    hull+=facet(39,x-5,24,x-1,20,x-1,29,x-5,33)
    hull+=facet(-38,x+1,19,x+5,15,x+5,29,x+1,36)
    hull+=facet(-42,x-5,36,x,39,x+5,34,x+4,43,x-4,43)
    hull+=facet(30,x-4,43,x+4,43,x+2,44,x-4,44)
hull+=facet(-38,-6,39,0,43,6,39,5,49,-5,49)
hull+=facet(35,-4,49,4,49,2,50,-4,50)
hull+=poly(H,0,-28,4,-21,0,-17,-4,-21)+poly(V,0,-28,2,-22,0,-20,-2,-22)
for y in (-3,4,11):
    hull+=pair(box('454656',17,y-2,5,7,1))
# One sliding launcher, centered at (16, y-4) for each amber port.
slide=poly(F,-5,-6,3,2,3,6,-5,-2)+poly(C,-5,-6,-1,-2,-1,2,-5,-2)
slide+=box(S,1,2,5,5,1)+box(F,2,3,3,3,1)+box(C,2,3,2,1)
save('pilot-flare-launcher',8,slide,32)
craft('flare',32,56,wing,hull,poly(W,0,9,2,14,6,17,2,19,0,25,-2,19,-6,17,-2,14))
# Central aperture on each rail, flanked by two chamfered ceramic cheeks.
weapon('flare',17,poly(S,-6,-9,-3,-14,3,-14,6,-9,6,6,0,13,-6,6)+
       pair(poly(L,2,-13,4,-12,6,-7,6,5,2,9)+poly(H,2,-13,4,-12,4,1,2,5))+
       box(T,-3,-14,6,19,2)+box(U,-2,-16,4,17,1)+box(V,-1,-16,2,9)+
       poly(V,0,0,3,5,0,10,-3,5),box(W,-2,-16,4,17,1)+poly(W,0,0,3,5,0,10,-3,5))

# Fractured shield status glyph.
save('armor-break',16,pair(poly(U,2,-13,13,-9,13,2,8,10,1,14,3,7,8,1,8,-6,1,-8))+
     poly(C,1,-15,-5,1,0,1,-3,12,6,-3,1,-3),32)
