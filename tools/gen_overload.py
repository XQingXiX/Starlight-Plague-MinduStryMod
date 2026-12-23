"""Overload drill with a continuous E/N/W/S bus, 4x world layers and native icon layers."""
from gen_block_sprites import save, poly, box, ring, repeat, turn

name = 'overload-drill'
pit, dark, steel, mid, silver = '292e40 464f65 69758c 949fb2 bac8d4'.split()
slag, violet, glint = '754e79 b47ca9 e5abcc'.split()
blue, water, cyan, ice = '315b98 409fee 39c7db 9deaff'.split()

def layer(suffix, art, pixels=128):
    save(name+suffix, 32, art, pixels)

for mask in range(16):
    art = box(steel,-32,-32,64,64)
    for i in range(4):
        light = (silver,silver,mid,mid)[i]
        if mask & (1<<i):
            # Continuous twin conductors across the joint, dark rail underneath.
            edge = box(dark,19,-9,13,18)+box(pit,21,-6,11,12)
            edge += box(blue,22,-5,10,10)+box(cyan,23,-3,9,6)+box(ice,24,-1,8,2)
            edge += box(mid,23,-10,6,4,1)+box(mid,23,6,6,4,1)
        else:
            edge = box(light,26,-32,6,64)
            edge += poly(dark,21,-13,26,-13,32,-7,32,7,26,13,21,13)
            edge += box(slag,23,-8,8,16,2)+box(violet,25,-7,6,14,2)
            edge += poly(glint,25,-5,27,-7,29,-7,29,3,25,7)
        art += turn(edge,-90*i)
    for i in range(4):
        # A floating mineral cleat between adjoining drill wells.
        corner = poly(dark,6,-23,14,-30,26,-30,30,-26,30,-14,23,-6)
        corner += poly(mid,8,-23,15,-28,26,-28,28,-26,28,-15,23,-8)
        corner += poly((silver,mid,steel,silver)[i],10,-23,15,-28,26,-28,19,-21)
        corner += poly(blue,14,-23,19,-28,24,-28,28,-24,28,-19,23,-14)
        corner += poly(water,15,-23,20,-28,24,-28,28,-24,23,-19)
        corner += poly(ice,16,-24,20,-28,24,-28,26,-26,21,-21)
        art += turn(corner,-90*i)
    art += ring(dark,24)+ring(mid,22)+ring(pit,20)
    art += repeat(poly(steel,-8,-22,8,-22,6,-20,-6,-20))
    if mask==0:
        layer('',art,32)
        layer('-hd',art)
    else:
        layer(f'-frame-{mask}',art)

tooth = poly(blue,-6,-5,-8,-15,-3,-19,6,-18,10,-14,5,-10,0,-11,1,-6)
tooth += poly(cyan,-6,-7,-8,-15,-3,-19,6,-18,10,-14,0,-14,-3,-7)
tooth += poly(ice,-8,-15,-3,-19,6,-18,1,-15)
tooth += poly(silver,-4,-5,-5,-11,0,-14,5,-13,1,-10,1,-6)
cutter = ring(steel,10)+repeat(tooth)
cap = ring(dark,9)+ring(silver,8)+poly(steel,-8,-3,3,8,-3,8,-8,3)+ring(pit,6)
lens = ring('ffffff',4)
for icon,hd,art in [('rotator','cutter',cutter),('top','cap',cap),('item','lens',lens)]:
    layer('-'+icon,art,32)
    layer('-'+hd,art)
