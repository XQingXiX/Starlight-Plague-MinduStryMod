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
    if kind == 'pyrite':
        # Terraced square cleavage in ochre, brass and pale gold.
        return (path('bd853e','M0 0H15V6H22V16H8V11H0Z M22 16H32V27H16V22H22Z')
                +path('f2c868','M0 0H14V4H20V12H10V8H0Z M22 16H32V24H18V20H22Z')
                +path('ffdf87','M0 0H14V3H5V6H0Z M22 16H32V19H22Z')
                +path('eec065','M0 18H7V23H13V32H0Z M26 5H32V11H26Z'))
    if kind == 'mortarian-tungsten':
        # Cold-rolled interlocking slabs with broad, offset scarf joints.
        return (path('546583','M-8 24L3 13H10L27 -4H35L14 17H7L0 24Z')
                +path('99aec5','M-8 20L3 9H10L27 -8H35L14 13H7L0 20Z')
                +path('899eb4','M4 32L14 22H21L30 13H37L23 27H17L12 32Z')
                +path('b4c6d5','M10 9L17 2H21L14 9Z'))
    if kind == 'nova-slag':
        # Broken violet crust, a hot seam and cooler teal inclusions.
        return (path('603960','M0 8L8 6L15 12L25 11L32 8V18L24 22L13 19L7 15L0 18Z')
                +path('b979a1','M0 5L9 1L20 9L14 10L8 6L0 8Z M25 8L32 5V8Z M12 22L25 24L20 30L6 26Z')
                +path('377787','M18 20L26 14L33 14L25 19Z')
                +path('c74e62','M0 11L8 9L16 14L26 13L32 11V15L25 15L15 18L8 13L0 15Z')
                +path('ff9250','M2 12L8 10L17 15L22 15L15 16L8 12Z')
                +path('ffe18b','M5 11L8 10L12 13Z'))
    if kind == 'staralloy':
        # Brushed silver-blue faces with deep amber laminations.
        return (path('597e97','M-10 32L22 0H30L-2 32Z')
                +path('cce5e7','M-18 32L14 0H21L-11 32Z')
                +path('effaff','M-6 20L8 6L16 4L2 18Z')
                +path('b37548','M-8 32L24 0H30L-2 32Z')
                +path('edaa54','M-8 32L24 0H28L-4 32Z')
                +path('ffdb91','M1 23L11 13L15 13L5 23Z'))
    if kind == 'stellar-flare-ore':
        # Turquoise fracture planes beneath a branching incandescent fault.
        return (path('225472','M0 0H32V13L22 20L17 7L7 18L0 13Z')
                +path('20bcc8','M0 13L7 18L14 13L11 25L0 29Z M22 20L32 13V29L28 24L18 27Z')
                +path('67e9ec','M7 18L11 25L3 27Z M22 20L32 13L28 19Z')
                +path('307887','M11 25L18 27L25 32H8Z')
                +path('694066','M0 3L10 8L20 0H26L14 14L7 11L0 13Z')
                +path('ce5053','M0 6L10 9L20 2L27 4L32 6V10L22 7L13 13L7 10H0Z')
                +path('ff9a44','M0 7L11 10L20 3L32 7V9L21 6L12 12Z')
                +path('ffec9c','M13 9L20 3L24 6L20 5Z'))
    if kind == 'flare-alloy':
        # Swept yellow melt folds through cobalt. Curves meet at the same
        # tangent across the period, with a thin ice-blue reflection.
        def fold(c, start, end, skew):
            # Rise one full tile per period. Horizontal tangents at the
            # boundary let each stratum fan out towards the middle.
            return path(c, f'M0 {start}C{skew} {start} {32-skew} {start-32} 32 {start-32}'
                           f'V{end-32}C{32-skew} {end-32} {skew} {end} 0 {end}Z')
        return (fold('2e53a1',29,42,16)
                +fold('6bb7ef',20,33,14)
                +fold('aaeaff',24,31,14)
                +fold('ee902a',29,41,16)
                +fold('ffcc45',28,39,16)
                +fold('ffef94',28,33,16)
                +fold('fffcde',27,29,16)
                +path('ffdd67','M9 13Q14 4 27 -6Q19 -3 9 13Z')
                +path('c1f2ff','M3 18Q10 17 15 9Q11 18 3 18Z'))
    # Amethyst fracture planes. Adjacent tiles share their boundary vertices.
    return (path('9993cb','M0 0H20L9 13L0 20Z M20 0H32V20Z')
            +path('bfb6f3','M0 0H20L4 6Z')
            +path('53517a','M9 13L20 0L16 15L0 20Z M20 32L32 20V32Z')
            +path('8581b6','M0 20L16 15L9 25L0 32Z M20 0L32 20L16 15Z')
            +path('484366','M9 25L16 15L32 20Z')
            +path('a49dd8','M9 25L32 20L20 32Z'))

def surface(kind):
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
