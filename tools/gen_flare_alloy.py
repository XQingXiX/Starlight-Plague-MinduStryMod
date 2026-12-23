"""Stellar flare ingots, twin-die casting press and four cutting shoes."""
from gen_block_sprites import save, poly, box, ring, repeat, turn, crystal, plate
ink,pit,dark,mid,face,hi='242039 302644 51365c 79527a ab7e9e dfb6cc'.split()
steel,alloy,edge='485774 7c91aa b4c8d6'.split()
deep,sea,blue,cyan,ice='233d59 216c86 2ba6bd 65e8e1 d6fff7'.split()
rust,fire,gold,white='b44154 ff7547 ffd375 fff6c3'.split()
# Cast metal: the warm vein folds around the front bevel and into the blue.
def ramp(key, colors):
    stops=''.join(f'<stop offset="{offset}%" stop-color="#{color}"/>' for offset,color in colors)
    return f'<linearGradient id="{key}">{stops}</linearGradient>'

def vein(key, path):
    return f'<path fill="url(#{key})" d="{path}"/>'

bar='<defs>'
bar+=ramp('sky',[(0,'244fce'),(29,'319dff'),(55,'a5eaff'),(75,'ffed93'),(100,'ffb528')])
bar+=ramp('surf',[(0,'ffe379'),(28,'fff4a9'),(50,'83daff'),(72,'337cf0'),(100,'243c9d')])
bar+=ramp('sun',[(0,'ff9824'),(35,'ffcf37'),(65,'fff595'),(100,'fffde0')])
bar+=ramp('base',[(0,'173884'),(32,'316cce'),(58,'75bbdf'),(76,'ffca44'),(100,'da6b23')])
bar+='</defs>'
bar+=poly('23243f',-16,-1,-9,-11,10,-11,15,-7,16,2,9,11,-11,11,-16,6)
bar+=poly('273c83',-14,-1,-8,-9,10,-9,13,-6,14,2,8,9,-10,9,-14,5)
bar+=vein('base','M-14 -1 H6 L8 9 H-10 L-14 5Z')
bar+=poly('27488a',-14,3,-10,6,7,6,8,9,-10,9,-14,5)
bar+=vein('surf','M-14 0 L5 -2 L7 6 C-3 3 -6 10 -14 4Z')
bar+=vein('sun','M-13 0 L-5 -1 C-4 4 3 2 7 5 L7 8 C1 4 -9 6 -13 0Z')
bar+=poly('3969be',5,0,12,-8,14,2,8,9)
bar+=poly('ffaf2b',7,0,12,-6,12,-2,8,4)
bar+=poly('89ceff',9,5,14,-1,14,2,9,8)
bar+=vein('sky','M-14 -1 L-8 -9 H10 L12 -7 L6 1 H-12Z')
bar+=vein('sun','M-14 -1 C-9 -6 0 -1 4 -9 H11 C6 -2 -2 -5 -5 1 H-12Z')
bar+=vein('surf','M-6 1 C-1 -6 6 -1 12 -7 L6 1Z')
bar+=poly('cef5ff',-14,-1,-8,-9,3,-9,-1,-7,-7,-7)
bar+=poly('fff9bd',3,-9,10,-9,12,-7,8,-8,2,-8)
bar+=poly('fff8d1',-14,-1,6,-1,6,1,-12,1)
bar+=poly('ffffff',-4,-4,-1,-5,1,-8,1,-5,4,-4,1,-3,-1,0,-1,-3)
save('flare-alloy',16,bar,size=32)
# Top-down cast surface fills the rectangular die. No bevel or side faces.
pool='<defs>'
pool+=ramp('pool',[(0,'2355bc'),(26,'349aff'),(52,'94dcff'),(78,'ffea86'),(100,'ffb82e')])
pool+=ramp('stream',[(0,'ffb52a'),(30,'ffe367'),(53,'fff6c0'),(78,'6cc9ff'),(100,'2966d5')])
pool+=ramp('eddy',[(0,'337ceb'),(35,'81ceff'),(70,'fff49e'),(100,'ffc53a')])
pool+='</defs>'
pool+=vein('pool','M-16 -8 H16 V8 H-16Z')
pool+=vein('stream','M-16 0 C-5 -7 3 4 16 -5 V8 H-16Z')
pool+=vein('eddy','M-16 6 C-8 1 1 8 16 0 V8 H-16Z')
pool+=vein('stream','M-12 -4 C-5 -9 4 -2 11 -6 C4 0 -5 -6 -12 -4Z')
save('flare-alloy-synthesizer-ingot',8,pool,size=16,width=32)

def hull(r):
    a=box(dark,-r,-r,2*r,2*r)+poly(mid,-r,-r,r,-r,r,r)
    for i,c in enumerate([face,hi,face,mid]):
        p=poly(c,-r,-r+4,-r+4,-r,-8,-r,-8,-r+4,-r+4,-8,-r,-8)
        p+=poly([mid,face,mid,dark][i],-r+2,-r+6,-r+6,-r+2,-11,-r+2,-r+2,-11)
        p+=poly(deep,-r+3,-r+8,-r+8,-r+3,-r+13,-r+3,-r+3,-r+13)
        p+=poly(cyan,-r+3,-r+8,-r+8,-r+3,-r+11,-r+3,-r+3,-r+11)
        a+=turn(p,90*i)
    a+=repeat(box(pit,-7,-r,14,5)+box(steel,-5,-r,10,3)+box(gold,-3,-r,6,2))
    return a

name='flare-alloy-synthesizer'
base=hull(32)+ring(dark,27)+ring(steel,25)+ring(edge,23)
base+=poly(alloy,-23,-10,-10,-23,10,-23,23,-10,23,10,16,16,-16,-16)
base+=ring(pit,21)+box(ink,-14,-17,28,34,5)
for a in [0,180]:
    # Square-ended cavities with a shaded lip, each fed by a central runner.
    rail=box(steel,-10,-17,20,10)+box(alloy,-10,-8,20,1)
    rail+=box(deep,-9,-16,18,8)+box(ink,-8,-15,16,7)
    rail+=box(sea,-8,-9,16,1)+box(deep,-2,-9,4,4)+box(ink,-1,-9,2,4)
    rail+=box(cyan,-6,-19,12,2)+box(ice,-4,-19,8,1)
    rail+=plate(-8,-28,16,7,2,(edge,alloy,steel))+box(pit,-5,-27,10,4,1)
    rail+=box(fire,-3,-26,6,2)
    rail+=box(deep,10,-10,20,20,2)+box(ink,11,-5,18,10)
    for track in (-8,6):
        rail+=box(steel,10,track-1,20,4)+box(alloy,10,track,20,2)+box(edge,10,track,20,1)
        rail+=box(dark,28,track-1,3,4)+box(gold,29,track,1,2)
    base+=turn(rail,a)
base+=box(deep,-10,-6,20,12,2)+box(ink,-9,-5,18,10,1)
base+=repeat(poly(dark,-22,-14,-14,-22,-11,-19,-19,-11)+poly(fire,-20,-14,-14,-20,-13,-18,-18,-13)+poly(gold,-18,-16,-16,-18,-15,-17,-17,-15))
save(name,32,base)
die=poly(dark,-6,-8,-2,-12,5,-9,6,9,-2,12,-6,8)
die+=poly(steel,-6,-8,-2,-12,5,-9,5,7,-2,10,-6,7)
die+=poly(edge,-6,-8,-2,-12,5,-9,5,-6,-2,-8,-6,-5)
die+=poly(alloy,-6,-5,-2,-8,2,-6,2,6,-2,8,-6,5)
die+=box(deep,-4,-6,4,12,1)+box(gold,-4,-4,2,8)
save(name+'-die',12,die,width=24)

name='flare-drill'
navy,well,shadow,body,lit,shine='10283e 163753 205681 327fb4 59b1e4 a4e4ff'.split()
ochre,orange,amber,sun='ab511e f77a21 ffba32 ffe482'.split()
base=box(shadow,-32,-32,64,64)+poly(body,-32,-32,32,-32,32,32)
base+=repeat(box(well,-9,-32,18,9)+box(shadow,-7,-32,14,6,1)+box(navy,-6,-31,12,4))
base+=repeat(''.join(box(orange,x,-30,2,2) for x in (-5,-1,3)))
for i,c in enumerate([lit,shine,lit,body]):
    corner=poly(well,-32,-10,-32,-27,-27,-32,-10,-32,-10,-25,-25,-10)
    corner+=poly(c,-32,-11,-32,-27,-27,-32,-11,-32,-11,-28,-28,-11)
    corner+=poly([body,lit,body,shadow][i],-30,-14,-30,-26,-26,-30,-14,-30)
    corner+=poly(ochre,-31,-22,-22,-31,-14,-31,-31,-14)
    corner+=poly(amber,-31,-22,-22,-31,-16,-31,-31,-16)
    corner+=poly(sun,-31,-22,-22,-31,-20,-31,-31,-20)
    corner+=poly(navy,-26,-13,-13,-26,-11,-24,-24,-11)
    corner+=poly(orange,-23,-15,-15,-23,-14,-22,-22,-14)
    base+=turn(corner,90*i)
base+=ring(lit,26)+poly(shadow,-26,-11,-11,-26,11,-26,26,-11,26,11,18,18,-18,-18)
base+=ring(navy,24)+ring(shadow,21)+ring(well,19)
base+=repeat(poly(ochre,-7,-27,7,-27,4,-22,-4,-22)+poly(amber,-7,-27,7,-27,4,-24,-4,-24)+box(sun,-5,-27,10,1))
save(name,32,base)
# Swept steel arms with inset gold rails and stepped orange cutting teeth.
blade=poly(shadow,-6,-4,-13,-14,-6,-22,7,-22,14,-16,8,-13,3,-12,0,-6)
blade+=poly(body,-6,-4,-12,-14,-5,-21,6,-21,1,-15,-3,-12)
blade+=poly(lit,-12,-14,-6,-22,7,-22,4,-18,-4,-18,-10,-11)
blade+=poly(shine,-12,-14,-6,-22,7,-22,4,-20,-5,-20)
blade+=poly(ochre,-6,-7,-6,-13,0,-19,9,-19,14,-16,9,-12,5,-13,2,-10,-1,-11)
blade+=poly(orange,-6,-8,-6,-13,0,-19,9,-19,14,-16,8,-14,3,-15,-1,-12)
blade+=poly(amber,-6,-12,0,-19,9,-19,14,-16,1,-16)
blade+=poly(sun,-2,-17,0,-19,9,-19,11,-18,1,-18)
blade+=poly(navy,-10,-14,-7,-17,-5,-17,-9,-12)
save(name+'-rotator',32,repeat(blade)+ring(navy,11)+ring(body,10)+ring(lit,9))
cap=ring(shadow,8)+crystal(orange,12,4)+crystal(sun,10,4)+ring(navy,5)
save(name+'-top',32,cap)
save(name+'-item',32,ring('ffffff',4))
