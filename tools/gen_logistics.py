"""One tile per logistics block. Keep the central sorter window transparent."""
from gen_block_sprites import save, box, poly, turn, repeat, PYRITE_GOLD, PYRITE_LIGHT
import gen_belts as belt


for name, color, lamp in [('traction-', PYRITE_GOLD, PYRITE_LIGHT),('gravity-', belt.GRAVITY_TIP,belt.GRAVITY_GLOW)]:
    fast = name == 'gravity-'
    D,S,M,L = (belt.GRAVITY_TRACK,belt.GRAVITY_STEP,belt.GRAVITY_PLATE,belt.GRAVITY_EDGE) if fast else ('494b56','5b5d6b','6e7080','999caa')
    def draw(part, art):
        save(name+part,16,art,32)

    base = box(M,-16,-16,32,32)
    ports = repeat(box(D,-8,-16,16,5))
    tabs = repeat(box(color,-4,-14,8,2)+box(lamp,-2,-14,4,2))
    bolt = box(D,-5,-5,10,10,3)+box(belt.GRAVITY_HOT if fast else color,-4,-4,8,8,2)+box(lamp,-2,-2,4,4,1)
    corner = poly(L,-16,-11,-11,-16,-8,-16,-8,-11,-11,-8,-16,-8)
    cross = base+ports+repeat(corner)+box(S,-9,-9,18,18,4)
    cross += poly(L,-8,-5,-5,-8,5,-8,8,-5,8,5,5,8,-8,-5)
    cross += repeat(poly(color,-3,-12,3,-12,1,-10,-1,-10))+box(lamp,-3,-3,6,6,2)
    draw('junction',cross)
    socket = base+repeat(poly(L,-12,-16,-5,-16,0,-11,-8,-8,-16,-12,-16,-16))
    socket += repeat(poly(D,-12,-9,-9,-12,-3,-7,4,-7,7,-4,7,4,0,0,-7,0,-7,-4))
    draw('bridge',socket+bolt)
    draw('bridge-end',box(M,-12,-12,24,24,4)+box(L,-9,-9,18,19,3)+box(color,-6,-9,12,3,1))
    draw('bridge-bridge',box(M,-16,-16,32,32)+box(L,-16,-11,32,22)+box(color,-16,-13,32,2)+box(color,-16,11,32,2))
    save(name+'bridge-arrow',8,poly(S,-4,-8,0,-8,5,-2,5,2,0,8,-4,8,0,0)+poly(lamp,-3,-6,0,-6,4,0,0,6,-3,6,1,0),16)
    rim = poly(L,-12,-12,8,-12,12,-8,12,12,8,8,8,-5,5,-8,-8,-8)
    draw('router',base+ports+rim+tabs+bolt)
    # Four separate side plates expose the item tint drawn underneath by SorterBuild.
    side = poly(M,-16,-16,16,-16,16,-8,8,-8,8,-5,5,-8,-5,-8,-8,-5,-8,-8,-16,-8)
    body = repeat(side)+ports+poly(L,-12,-8,-8,-12,8,-12,12,-8,12,8,8,12,5,8,8,5,8,-5,5,-8,-5,-8,-8,-5,-12,-8)
    inverse = ''.join(turn(poly(c,-4,-12,4,-12,1,-8,-1,-8),90*i)
                      for i,c in enumerate([lamp,lamp,belt.GRAVITY_HOT,belt.GRAVITY_HOT] if fast else ['ffd17b','ffd17b','d78469','d78469']))
    for inv in (False,True):
        frame = body+tabs+(inverse if inv else '')
        draw('inverted-sorter' if inv else 'sorter',frame)
        draw('underflow' if inv else 'overflow',box(D,-8,-8,16,16)+frame+box(M,-4,-4,8,8,2))

    if fast:
        # Match the belt deck at each port and leave the native 10px filter window clear.
        ink,deck,steel,edge=belt.GRAVITY_INK,D,M,L
        blue,ice=belt.GRAVITY_VEIN,color
        face=box(deck,-16,-16,32,32)+box(ink,-13,-13,26,26,6)
        intake=box(ink,-6,-16,12,8)+box(S,-5,-16,10,6)
        intake+=poly(blue,-5,-15,0,-12,5,-15,5,-11,0,-8,-5,-11)
        intake+=poly(ice,-5,-16,0,-13,5,-16,5,-13,0,-10,-5,-13)
        face+=repeat(intake)
        jaw=poly(S,-16,-16,-6,-16,-6,-11,-11,-6,-16,-6)
        jaw+=poly(M,-16,-16,-6,-16,-6,-13,-13,-6,-16,-6)
        jaw+=poly(L,-16,-16,-6,-16,-6,-14,-12,-14,-14,-12,-14,-6,-16,-6)
        jaw+=poly(D,-14,-9,-9,-14,-7,-12,-12,-7)
        jaw+=poly(belt.GRAVITY_HOT,-12,-8,-8,-12,-6,-10,-10,-6)
        jaw+=poly(lamp,-12,-9,-9,-12,-7,-10,-10,-7)
        face+=repeat(jaw)
        face+=box(steel,-8,-8,16,16,5)
        face+=poly(edge,-8,-3,-3,-8,3,-8,8,-3,8,0,3,-5,-3,-5,-8,0)
        face+=box(ink,-6,-6,12,12,4)+box(D,-4,-4,8,8,2)
        draw('unloader',face)
