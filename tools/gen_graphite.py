"""Layered graphite flakes for the three Mortarian ore variants."""
from gen_block_sprites import save, poly, turn

def flake(x,y,w,h,angle):
    layers = ''
    for offset,shade in [(3,'222231'),(2,'444653'),(1,'2f3040'),(0,'666977')]:
        layers += poly(shade,-w,offset,-w+3,-h+offset,w-1,-h+offset,w,offset,w-3,h+offset,-w+1,h+offset)
    layers += poly('a0a3ae',-w,0,-w+3,-h,w-1,-h,w-3,1-h,3-w,2-h)
    layers += poly('4d4f60',1-w,h,w-2,-h+1,w,0,w-3,h)
    return f'<g transform="translate({x} {y})">'+turn(layers,angle)+'</g>'

for i,clusters in enumerate([
    [(-8,-8,5,3,-20),(6,-8,6,4,-30),(-4,3,7,4,-25),(9,8,4,2,-15)],
    [(0,-9,6,3,15),(-10,-2,4,3,20),(5,1,7,4,24),(-5,8,5,2,15)],
    [(-5,-8,6,4,-12),(9,-6,4,2,-27),(-10,5,4,3,-15),(4,6,7,4,-24)]
],1):
    save('ore-graphite'+str(i),16,''.join(flake(*c) for c in clusters),32)
