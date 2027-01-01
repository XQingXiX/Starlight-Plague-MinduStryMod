"""Periodic material faces with bevels only on exposed sides of a wall."""
from gen_block_sprites import box, poly, save, turn
from wall_masks import wall_masks

# Body, shadow, reflected light. All artwork is in texture pixels.
materials = {
    'field':               ('858f9f','3a3a50','c2d1e1'),
    'pyrite':              ('dca851','764326','ffec99'),
    'mortarian-tungsten':  ('798da6','394866','c2cfe0'),
    'nova-slag':           ('804d79','35213f','de9ac2'),
    'staralloy':           ('87a9bb','354962','e4f9ff'),
    'stellar-flare-ore':   ('158da4','212647','77e9ee'),
    'flare-alloy':         ('4273c8','213e80','c7f2ff'),
    'stellar-remnant':     ('726d9f','322d4b','c8bfff'),
}

def path(c, d):
    return f'<path fill="#{c}" d="{d}"/>\n'

def grain(kind):
    # Shapes crossing the 32px period are wrapped in both directions below.
    if kind == 'field':
        # Flat tungsten and silicon cleavage with small stellar ore inclusions.
        return (path('768a9a','M-8 9L6 3L14 7L23 4L24 9L10 21L1 18Z')
                +path('a0b0c8','M-8 9L6 3L14 7L4 8L-2 14Z M10 21L24 9L19 18L25 24Z')
                +path('767a84','M-4 22L5 14L13 17L8 24L14 31L4 27L-2 29Z')
                +path('8e9097','M-4 22L5 14L13 17L6 18L-1 25Z')
                +path('4c5878','M5 14L10 10L18 9L24 4L19 12L12 13L9 17Z')
                +path('795290','M5 14L11 10L18 9L22 6L18 12L11 12L9 16Z')
                +path('bb475a','M6 14L11 10L18 9L22 6L17 11L12 12L9 15Z')
                +path('ffac59','M8 13L11 10L18 9L12 11Z'))

# Inset castings, with the raised plate lit from the top right. The outer
# six pixels are reserved for the game's 47 exposed-edge combinations.
plates = {
    # recessed lip, plate, bevel, material inlay, corner cut
    'pyrite':             ('af743a','e8b961','f9d580','ffd97c',3),
    'mortarian-tungsten': ('536682','899db5','a9bed2','647895',5),
    'nova-slag':          ('5f3960','965c85','ba80a1','ff9969',4),
    'staralloy':          ('63839a','a4c7d6','c8e5ed','ffca72',6),
    'stellar-flare-ore':  ('245b79','30a4b3','60c8cf','ffad66',4),
    'flare-alloy':        ('295293','548ad6','8cbaf1','ffbd5e',5),
    'stellar-remnant':    ('514e7b','827db0','aba2d8','ddd4ff',6),
}

def armour(kind):
    low,face,light,inlay,cut=plates[kind]
    base=box(materials[kind][0],-16,-16,32,32)
    base+=box(low,-10,-10,20,20,cut)
    base+=poly(light,-10,10-cut,-10+cut,10,10-cut,10,10,10-cut,10,-10+cut)
    base+=box(face,-8,-8,16,16,cut-1)
    # Interlocking shoulders and a distinct material seam on advanced walls.
    if kind=='pyrite':
        base+=box(light,-6,-8,12,3)+box(low,-8,5,10,3)
    elif kind=='mortarian-tungsten':
        base+=poly(light,-8,0,0,-8,4,-8,-8,4)
        base+=poly(inlay,-4,8,8,-4,8,0,0,8)
    elif kind=='nova-slag':
        base+=path(low,'M-8 -6L0 -1L8 -4V1L1 5L-8 0Z')
        base+=path(inlay,'M-8 -4L0 0L6 -2L0 2L-8 -1Z')
    elif kind=='staralloy':
        base+=poly(light,-8,2,2,-8,6,-6,-6,6)
        base+=poly(inlay,-6,6,6,-6,8,-4,-4,8)
    elif kind=='stellar-flare-ore':
        base+=path(low,'M-8 -3L-3 -8H3L-2 1L3 8H-3L-8 3Z')
        base+=path(inlay,'M-5 -2L2 -8L-1 -1L4 3L-3 8L0 3Z')
    elif kind=='flare-alloy':
        base+=path(light,'M-8 1L1 -8H4L-8 4Z M-4 8L8 -4V0L0 8Z')
        base+=path(inlay,'M-7 5L5 -7L7 -5L-5 7Z')
    else:
        base+=path(low,'M-8 0L0 -8L8 0L0 8Z')
        base+=path(inlay,'M-6 0L0 -6L4 -2L0 -3Z M6 0L0 6L-4 2L0 3Z')
    return base

def surface(kind):
    if kind!='field':return armour(kind)
    pattern = grain(kind)
    # A single periodic sheet, clipped only at the canvas boundary.
    return (box(materials[kind][0],-16,-16,32,32)
            +f'<defs><g id="grain">{pattern}</g></defs>'
            +''.join(f'<use xlink:href="#grain" x="{x}" y="{y}" xmlns:xlink="http://www.w3.org/1999/xlink"/>'
                     for x in (-48,-16,16) for y in (-48,-16,16)))

def tile(kind, mask):
    _, shade, high = materials[kind]
    art = surface(kind)
    for i,color in enumerate((high,high,shade,shade)):
        def joined(offset):
            return mask & (1 << ((2*i+offset)%8))
        face = ''
        if not joined(0):
            top = -16 if joined(2) else -10
            bottom = 16 if joined(-2) else 10
            face = poly(color,10,top,16,-16,16,16,10,bottom)
        elif joined(2) and not joined(1):
            face = poly(color,10,-16,16,-16,16,-10)
        if face:
            art += turn(f'<g opacity="0.78">{face}</g>', -90*i)
    return art

if __name__ == '__main__':
    for kind in materials:
        save(kind+'-wall',16,tile(kind,0),32)
        for index,mask in enumerate(wall_masks):
            save(f'{kind}-wall-{index}',16,tile(kind,mask),32)
