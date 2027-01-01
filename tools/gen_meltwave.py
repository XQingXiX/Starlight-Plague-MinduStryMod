"""Meltwave. Two texture pixels per unit, muzzle at (0, -20)."""
from gen_block_sprites import box, poly, repeat, save, turret_base

def group(name, art):
    return f'<g id="{name}">\n{art}</g>\n'

def mirrored(art):
    return art + '<g transform="scale(-1 1)">\n' + art + '</g>\n'

def generate():
    mount = turret_base(24)
    lug = poly('656776',15,-21,21,-21,21,-15)+poly('c3cad1',17,-21,21,-21,21,-17)
    save('meltwave-base',24,group('bearing',mount)+group('anchors',repeat(lug)))

    # The entire casting rotates as one. Only its silhouette takes a stroke.
    edge = [(0,-20),(3,-20),(5,-22),(8,-22),(11,-19),(11,-10),
            (15,-14),(20,-9),(20,-3),(22,-1),(22,8),(17,13),
            (14,13),(8,19),(4,19),(2,17),(0,17)]
    hull = edge+[(-x,y) for x,y in edge[-2:0:-1]]
    skin = poly('575865',*(v for p in hull for v in p))
    body = group('casting',skin.replace('<polygon','<polygon stroke="#393946" stroke-width="3" stroke-linejoin="round"'))
    heat = ''
    for sign,side,palette in [(1,'right','696b79 888c99 a7adb8 c9cfd5 e87749 ffa35a'),
                              (-1,'left','515362 6c6f7e 898d9b a3a8b3 c65c41 ea854d')]:
        d,m,l,h,r,a=palette.split()
        def p(c,*xy):
            return poly(c,*(v if i%2 else sign*v for i,v in enumerate(xy)))
        # Sloping return manifolds and two overlapping cooling vanes.
        s=p(d,0,-20,3,-20,8,-15,8,-5,16,-9,20,4,17,13,14,13,8,19,4,19,2,17,0,17)
        s+=p(m,3,10,12,1,18,7,14,13,8,19,4,19,7,16,7,14)
        s+=p(l,3,10,9,4,13,8,7,14)
        s+=p('70cee4' if sign==1 else '579fc1',5,10,10,5,12,7,7,12)
        for x,y in [(15,-14),(17,-6)]:
            def fin(c,*coords):
                return p(c,*(v+(y if i%2 else x) for i,v in enumerate(coords)))
            s+=fin(d,0,0,5,5,5,14,0,19,-6,13,-6,6)
            s+=fin(m,0,0,5,5,5,11,0,16,-6,10,-6,6)
            s+=fin(l,0,0,5,5,-1,11,-6,6)
            s+=fin(h,0,0,5,5,3,7,-2,2)
            s+=fin(d,-6,6,-1,11,-1,13,-6,8)
        body+=group(side+'-vanes',s)
        # Split refractory mouth and hot feed channels.
        s=p(m,3,-20,5,-22,8,-22,11,-19,11,-5,5,1,3,-1)
        s+=p(l,3,-20,5,-22,8,-22,8,-9,3,-4)
        s+=p(h,3,-20,5,-22,8,-22,11,-19,8,-16,5,-19,3,-17)
        rail=(3,-16,6,-13,6,-7,12,-1,12,5,9,8,9,1,3,-5)
        s+=p(r,*rail)+p(a,3,-16,6,-13,6,-7,3,-4)
        s+=p(a,6,-7,12,-1,12,2,6,-4)
        s+=p('ffda83',9,-4,12,-1,12,2,9,-1)
        body+=group(side+'-feed',s)
        heat+=group(side+'-heat',p('ffffff',*rail)+p('999999',3,-20,5,-22,8,-22,11,-19,8,-16,5,-19,3,-17))
        s=p(m,0,-6,6,0,6,7,3,10,3,14,0,17)
        s+=p(l,0,-6,6,0,6,4,0,-2)
        s+=p(d,0,6,6,0,6,5,0,11)
        s+=p(r,0,3,4,-1,4,3,0,7)
        body+=group(side+'-breech',s)
    throat=box('bc543c',-1.5,-20,3,12,1)+box('ffbd60',-1.5,-20,3,6,.5)
    core=poly('ffdf8c',0,-2,3,1,0,4,-3,1)
    body+=group('aperture',throat+core)
    heat+=group('aperture-heat',box('ffffff',-1.5,-20,3,12,.5)+mirrored(poly('cecece',0,3,4,-1,4,3,0,7))+core.replace('ffdf8c','ffffff'))
    save('meltwave',28,body)
    save('meltwave-heat',28,heat)

if __name__=='__main__':
    generate()
