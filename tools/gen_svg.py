"""Regenerate all SVG sources from the shared Starlight palette."""
from gen_block_sprites import (B,C,D,G,H,I,K,L,M,R,S,W,Y,blocks,box,crystal,
                               plate,poly,repeat,ring,save,turn)

def alloy_icon():
    # Faceted ingot with a cool reflective face, a gold bevel and a luminous seam.
    steel,shadow,silver,bright,bronze,brass,glint = '7193ad 38546d b6d5df f5fdff a56a40 e9aa55 ffe09a'.split()
    prism=(poly(K,-8,-7,-2,-15,3,-15,8,-8,8,8,2,14,-3,14,-8,8)
           +poly(shadow,-6,-6,-1,-13,2,-13,6,-7,6,7,1,12,-2,12,-6,7)
           +poly(silver,-6,-6,-1,-13,2,-13,0,-4,-6,-1)
           +poly(bright,-6,-6,-1,-13,0,-10,-4,-5)
           +poly(steel,-6,-6,0,-4,0,10,-6,7)
           +poly(silver,-6,-3,0,0,0,5,-6,2)
           +poly(bright,-6,-2,0,1,0,3,-6,0)
           +poly(shadow,-6,4,0,7,0,10,-6,7)
           +poly(bronze,2,-13,6,-7,6,7,1,12,0,10,0,-4)
           +poly(brass,2,-13,6,-7,0,-4)
           +poly(glint,0,-4,6,-7,6,-4,0,-1)
           +poly(brass,0,4,6,1,6,6,0,9)
           +poly(glint,0,6,6,3,6,5,0,8)
           +poly(steel,-6,7,0,10,1,12,-2,12)
           +poly(C,-1,-5,1,-5,1,9,-1,10)
           +poly(I,-1,-5,1,-5,1,2,-1,3))
    twin='<g transform="translate(-9 3) scale(.57)">'+turn(prism,-18)+'</g>'
    save('staralloy',16,twin+'<g transform="translate(2 0)">'+turn(prism,24)+'</g>')

def flare_round():
    # Broken crystal plates wrap around a hot, exposed vein. Both layers spin together.
    shell=poly('252544',-14,-4,-7,-12,6,-14,13,-8,12,-2,15,2,9,11,0,14,-5,11,-11,12,-14,5)
    shell+=poly('59427b',-13,-4,-6,-11,4,-13,0,-8,-8,-5,-12,2)
    shell+=poly('ad73a4',-12,-4,-6,-11,3,-13,-2,-10,-7,-8)
    shell+=poly('1b779b',-12,4,-6,2,1,7,7,4,13,1,8,10,0,13,-4,9,-10,11)
    shell+=poly('24d2dc',-12,4,-6,2,-1,6,-4,9,-10,11)
    shell+=poly('a7fff9',-12,4,-6,2,-3,5,-8,4,-10,7)
    shell+=poly('2277a0',6,-12,12,-8,11,-2,14,2,8,4,4,1)
    shell+=poly('56e9ed',10,-7,11,-2,14,2,8,4,6,1)
    shell+=poly('a0fffc',10,-5,11,-2,8,1)
    shell+=poly('57e6f0',0,8,6,6,9,5,6,9,0,13)
    shell+=poly('217c9e',-15,-8,-12,-12,-10,-11,-12,-8)
    shell+=poly('74eef5',-15,-8,-12,-12,-12,-10)
    shell+=poly('ffb63e',11,12,14,7,15,10)
    vein=poly('bc454d',-13,3,-7,-6,-2,-7,5,-14,9,-10,8,-4,4,2,2,6,-3,4,-6,0)
    vein+=poly('ff782f',-13,3,-6,-5,-1,-6,6,-14,8,-8,5,-3,1,5,-5,-1)
    vein+=poly('ffce4c',-10,0,-5,-4,0,-5,6,-12,4,-4,1,3,-4,-2)
    vein+=poly('fffcd0',-6,-3,-1,-4,4,-9,2,-4,5,-3,1,-2,0,2,-2,-2)
    save('bullet-core-back',16,shell,size=64)
    save('bullet-core',16,vein,size=64)


def icons():
    shard=(poly(K,-5,9,-6,-5,0,-14,6,-6,5,9,0,13)
           +poly(B,-4,8,-4,-5,0,-11,4,-5,3,8,0,11)
           +poly(C,-4,-5,0,-11,1,7,-3,9)
           +poly(I,-4,-5,0,-11,0,-4,-3,2))
    save('stardust',16,turn(shard,24)+'<g transform="translate(-9 3) scale(.65)">'+turn(shard,-20)+'</g>'+crystal(I,2,1))
    alloy_icon()
    core=ring(K,14)+ring(M,12)+ring(D,10)+ring(R,9)+ring(G,7)+crystal(Y,9,4)+crystal(W,5,2)
    save('starcore',16,core+repeat(box(K,-3,-15,6,6,1)+box(C,-2,-14,4,4,1)))
    save('lumina',16,poly(K,0,-15,11,2,11,8,5,14,-5,14,-11,8,-11,2)
         +poly(B,0,-12,9,3,9,7,4,12,-4,12,-9,7,-9,3)
         +poly(C,0,-12,5,1,1,9,-5,9,-9,4)+poly(I,-3,-4,0,-8,-2,3,-6,6,-7,3))
    save('mark',16,ring(K,12)+ring(C,10)+ring(K,8)+crystal(K,16,5)+crystal(Y,13,3)+crystal(W,6,2))
    flare_round()
    for name,w,h in [('bolt',16,26),('shell',20,30)]:
        # BasicBulletType applies separate tint colors to these two masks.
        def mask(inset):
            a=w//2-inset
            b=h//2-inset
            return poly(W,0,-b,a,0,a if name=='shell' else 0,b,-a if name=='shell' else 0,b,-a,0)
        for suffix,d in [('',3),('-back',0)]:
            save('bullet-'+name+suffix,h//2,mask(d),h,w)
    save('icon',32,plate(-32,-32,64,64,7)+ring(K,28)+ring(B,25)+ring(D,22)
         +repeat(box(K,-6,-31,12,12,3)+box(C,-4,-29,8,8,2))
         +turn(crystal(B,22,5),45)+crystal(G,23,8)+crystal(Y,19,6)+crystal(W,12,3),256)

if __name__=='__main__':
    blocks()
    icons()
