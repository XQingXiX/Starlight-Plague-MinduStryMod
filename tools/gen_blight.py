"""Keep the original Blight Mat's moving crown separate from the joined substrate."""
from gen_block_sprites import SVG, save, poly, box
from random import Random
import re

ink, flesh, ridge = '211c35 50425f 786780'.split()
# NE corner. Bits are east, northeast, north. The edge ends match across
# rotated quarters, including the inside of a one-cell hole.
paths = [
    '-3,2 1,2 6,5 12,2 15,7 12,12 14,15 14,19',
    '-3,2 1,2 6,5 12,2 16,4 19,4',
    '-3,2 1,2 6,5 13,1 15,3 12,12 14,15 14,19',
    '-3,2 1,2 6,5 12,2 16,2 19,2',
    None,
    '-3,-3 14,-3 14,0 16,2 19,2',
    None, None
]
for mask in range(8):
    path=paths[{4:1,6:3}.get(mask,mask)]
    if path:
        art=f'<polygon points="-4,20 {path} 20,20" fill="#{flesh}"/>'
        art+=f'<polyline points="{path}" fill="none" stroke="#{ink}" stroke-width="2.6" stroke-linejoin="round"/>'
        if mask!=5:
            art+=poly(ridge,1,4,6,7,11,4,8,8,5,9)
        if mask in (4,6):
            art='<g transform="matrix(0 -1 -1 0 16 16)">'+art+'</g>'
    else:
        art=box(flesh,0,0,16,16)
    save('blight-mat-edge-'+str(mask),8,'<g transform="translate(-8 -8)">'+art+'</g>',16)

# A broad piece of the membrane overlaps both diagonal mats. Only its
# exposed sides have a border. No decoration links the cores.
art=poly(ink,-10,1,-6,-2,-4,-6,1,-9,9,-1,6,5,2,6,-1,10)
art+=poly(flesh,-12,4,-5,-1,-3,-5,6,-11,11,-5,5,4,1,5,-5,12)
art+=poly(ridge,-6,1,-2,-4,4,-6,0,-3,-1,1)
save('blight-mat-fold',16,art,32)

# Reuse the original facets, spines and spores. Keep the central socket
# fixed while varying the length and sweep of the outer spines.
layers=(SVG/'blight-mat.svg').read_text().splitlines()[3:-1]
for n in range(12):
    rng=Random(n)
    def bend(m):
        x,y=map(int,m.groups())
        if n and max(abs(x-16),abs(y-16))>=8:
            x=max(0,min(32,x+rng.randint(-2,2)))
            y=max(0,min(32,y+rng.randint(-2,2)))
        return f'{x} {y}'
    crown=''.join(layers[:2])+re.sub(r'(\d+) (\d+)',bend,''.join(layers[2:4]))+layers[4]
    if n==0:
        crown+=layers[5]
    else:
        for x,y in rng.sample([(5,6),(13,4),(26,6),(26,21),(9,25),(21,27),(4,17)],rng.randint(2,4)):
            crown+=box('f57258',x,y,rng.choice((2,3)),3)
    save('blight-mat-bud-'+str(n),16,'<g transform="translate(-16 -16)">'+crown+'</g>',32)

# Small transverse scales across a shared border, never reaching the sockets.
def scale(x,y,r):
    return (poly('372d49',x-r,y,x-1,y-r,x+r,y-2,x+2,y+r,x-2,y+r-1)
        +poly('675674',x-r+1,y,x,y-r+1,x+r-1,y-2,x+1,y+r-2)
        +poly('95869e',x-r+1,y,x,y-r+1,x+r-1,y-2,x,y-2))

def spine(x,y):
    return (poly('303e59',x-3,y+3,x-2,y-2,x+4,y-6,x+1,y+1)
        +poly('397988',x-2,y+2,x-1,y-2,x+4,y-6,x,y+1)
        +poly('79e1d6',x-1,y-2,x+4,y-6,x,y-1))

def seed(x,y):
    return (box('913e59',x-2,y-2,5,5,1)+box('f57258',x-1,y-1,3,3)
        +box('ffbd7c',x-1,y-1,1.5,1.5))

for i,art in enumerate([
    scale(-1,3,5)+scale(1,-3,4)+spine(0,0),
    scale(1,-2,5)+scale(-2,4,4)+seed(0,-1),
    scale(-2,-3,4)+scale(1,2,5)+poly(ridge,-4,7,1,4,4,5,1,6),
    scale(0,1,6)+spine(-2,3)+spine(1,0),
    scale(1,3,4)+scale(-1,-2,5)+seed(1,3)+box('f57258',-3,-4,2,2),
    scale(2,-3,4)+scale(-1,2,5)+spine(-1,1)+box('f57258',2,3,2,2)
]):
    save('blight-mat-scale-'+str(i),8,art,16)
