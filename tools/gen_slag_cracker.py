"""Faceted plague alloy frame, glass viewport, lift and spent slag."""
from gen_block_sprites import save, poly, box, ring, repeat, turn, crystal

name='slag-cracker'
pit,night,dark,base,mid,light,rim='1b1b30 292239 422944 613a5e 89557c b1789e dca8bb'.split()
teal,aqua,ice='28758a 42daca a3ffeb'.split()
ember,orange,gold='a7444f ff814d ffd481'.split()
well=box(pit,-24,-24,48,48)+ring('263048',14)+ring('192134',12)
for x in (-10,7):
    well+=box('455170',x,-13,3,29)+box('71869a',x,-10,1,22)
    for y in range(-9,12,4):
        well+=box('242639',x,y,3,2)
well+=box(pit,-6,-11,12,29,3)
for y in range(-10,14,5):
    well+=poly('383551',-4,y,0,y+2,4,y,4,y+2,0,y+4,-4,y+2)
well+=repeat(box(night,-21,-7,4,14))
save(name+'-bottom',24,well)
tray=box('343046',-12,-8,24,16,4)+box('788398',-12,-8,24,14,4)
tray+=box('4b5065',-10,-7,20,12,3)+box('2b2c43',-8,-7,16,12,3)
tray+=poly('a2aabc',-10,4,-7,6,7,6,10,4,8,7,-8,7)
for x in (-11,9):
    tray+=box(aqua,x,-3,2,5)
save(name+'-tray',12,tray)

# The moving platform always stays inside the opaque lower sill.
frame=''
for i,c in enumerate([mid,light,mid,base]):
    part=poly(dark,-24,-24,0,-24,0,-15,-7,-15,-15,-7,-15,0,-24,0)
    part+=poly(c,-24,-21,-21,-24,-7,-24,-7,-21,-21,-7,-24,-7)
    part+=poly([base,mid,base,dark][i],-23,-19,-19,-23,-10,-23,-23,-10)
    part+=poly(night,-21,-17,-17,-21,-13,-21,-21,-13)
    part+=poly(orange,-21,-18,-18,-21,-15,-21,-21,-15)
    part+=poly(gold,-21,-18,-18,-21,-17,-21,-21,-17)
    part+=poly([dark,base,dark,night][i],-20,-8,-8,-20,-6,-18,-18,-6)
    part+=poly([light,rim,light,mid][i],-18,-7,-7,-18,-6,-17,-17,-6)
    part+=poly(teal,-14,-10,-10,-14,-9,-13,-13,-9)
    part+=poly(aqua,-13,-11,-11,-13,-10,-12,-12,-10)
    frame+=turn(part,i*90)
for a in (0,180):
    frame+=turn(box(night,-22,-7,6,14,2)+box(teal,-21,-6,3,12,1)+box('253552',-21,-5,2,10),a)
    sill=box(base,-8,-24,16,8,2)+box(mid,-7,-24,14,6,1)
    sill+=box(dark,-6,-24,12,5,1)
    for x in (-5,3):
        sill+=box(orange,x,-23,2,3)
    sill+=poly(gold,0,-24,2,-22,0,-19,-2,-22)
    frame+=turn(sill,a)
# Transparent glass with diagonal specular bands, inside the octagonal gasket.
glass='<g opacity=".09">'+ring('80caff',15)+'</g>'
glass+='<g opacity=".18">'+poly('d7faff',-15,-6,-6,-15,1,-15,-15,1)+poly('d7faff',-15,4,4,-15,6,-15,-15,6)+'</g>'
glass+='<g opacity=".1">'+poly(ice,0,15,15,0,15,5,5,15)+'</g>'
glass+=poly('70a8ba',-15,-7,-7,-15,6,-15,7,-14,-6,-14,-15,-5)
cover=glass+frame
save(name+'-cover',24,cover)
save(name,24,well+cover)

art=poly('273b3d',-15,-4,-10,-11,0,-14,8,-12,14,-5,12,4,7,12,-3,15,-13,9)
art+=poly('48605a',-13,-4,-9,-9,1,-12,7,-10,12,-4,10,4,6,10,-3,13,-11,8)
art+=poly('839f8c',-13,-4,-9,-9,1,-12,7,-10,12,-4,4,2,-4,5,-11,2)
art+=poly('afc4ac',-12,-4,-8,-9,1,-12,5,-10,0,-5,-6,-2)
art+=poly('d5dec5',-8,-8,0,-11,-3,-8,-7,-6)
art+=poly('526f64',-12,-3,-5,0,0,-3,2,-7,6,-9,3,-3,6,0,-3,6,-11,2)
art+=poly('324941',-11,1,-4,3,1,-2,4,-1,-3,7,-10,4)
art+=poly('83b99c',-10,1,-5,2,-2,1,-4,4)
art+=poly('738e7d',-10,6,-3,9,3,5,8,5,5,9,-3,12)
art+=poly('a3b69a',5,1,11,-4,9,2,6,4)
save('fission-product',16,art,size=32)
