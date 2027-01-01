"""Layered SVG source for nova slag industry. Coordinates are half texture pixels."""
from gen_block_sprites import casting, save, plate, box, repeat, ring, turn, poly, chassis, K,D,S,M,L,H,B,C,I,R,G,Y,W

abyss,skin,fold,cap,pink='231f35 493352 704670 a66088 df928f'.split()
deep,teal,ice='285867 52dbd8 b9fff3'.split()
def at(x,y,p):
    return f'<g transform="translate({x} {y})">{p}</g>'
def node(c,x,y,r):
    return box(c,x-r,y-r,r*2,r*2,max(1,round(r*.55)))
def bud(x,y,r,c=G):
    return node(abyss,x,y,r+1)+node(fold,x,y,r)+node(cap,x-1,y-1,r-1)+node(c,x,y,max(1,r-2))
def port(r,c):
    return plate(-5,-r,10,6,1,(M,S,D))+box(K,-4,1-r,8,4,1)+box(c,-3,1-r,6,2)
def body(r,c=teal):
    d=casting(r)+ring(abyss,r-3)
    for i,shade in enumerate(('65456c','906184','65456c','4e355a')):
        panel=box(S,1-r,1-r,9,9,2)+box(K,2-r,2-r,7,7,2)
        panel+=poly(shade,2-r,6-r,6-r,2-r,9-r,2-r,2-r,9-r)
        panel+=poly(fold,2-r,9-r,9-r,2-r,9-r,5-r,5-r,9-r)
        d+=turn(panel+port(r,c),90*i)
    return d

def utility_body(r,c=teal):
    d=chassis(r)+ring(abyss,r-3)
    corner=plate(-r+1,-r+1,9,9,2,(L,M,S))+box(K,-r+3,-r+3,5,5,1)
    corner+=poly(fold,-r+2,-r+5,-r+5,-r+2,-r+8,-r+2,-r+2,-r+8)
    return d+repeat(corner+port(r,c))
def machine(name,r,b,t,placement=None):
    save(name+'-bed',r,b);save(name+'-tool',r,t)
    save(name,r,b+(t if placement is None else placement))
def spiral(r,c):
    vane=poly(fold,-3,-r,r*.4,-r,r*.7,-r*.7,2,-3,0,-4,2,-r+3,-3,-r+2)
    vane+=poly(c,-3,-r,r*.4,-r,r*.6,-r+2,-2,-r+2)
    return repeat(vane,3)+ring(abyss,4)+ring(cap,3)+ring(c,2)

# Distinct small inventory silhouettes.
spore=ring(abyss,7)+ring(fold,6)+poly(cap,-6,-2,-2,-6,2,-6,-2,-2,-4,3,-6,1)
spore+=poly(teal,-2,-3,1,-4,0,-1,4,0,5,3,1,1,-2,2)+node(Y,-1,-1,1.5)
save('dormant-spore',8,spore)
mass=bud(2,-3,3,teal)+bud(-3,-1,4)+bud(3,3,4,teal)+bud(-3,4,2)
save('fungal-mass',8,mass)
strand=poly(skin,-7,3,-3,-2,0,-2,5,-7,7,-5,3,0,-1,1,-5,6)
strand+=poly(teal,-7,3,-3,-2,0,-2,5,-7,5,-5,1,-1,-2,0,-6,5)
save('living-hypha',8,strand+at(0,2,strand)+node(G,0,0,2)+node(Y,0,-1,1))

# Three fixed receivers point toward the seed at the focus.
receptor=poly(skin,-5,-10,5,-10,7,-7,3,-4,0,-6,-3,-4,-7,-7)
receptor+=poly(fold,-5,-9,5,-9,3,-6,0,-4,-3,-6)
receptor+=poly(Y,-4,-9,0,-7,4,-9,2,-6,0,-5,-2,-6)
focus=ring(abyss,4)+ring(fold,3)+ring(teal,2)+node(ice,0,0,1)
machine('spore-inducer',16,body(16,G)+ring(fold,11)+ring(abyss,10)+repeat(receptor,3),focus)
machine('tissue-recycler',16,body(16,pink)+ring(K,11),repeat(poly(S,-2,-10,4,-10,7,-6,1,-3,-2,-4)+poly(L,-2,-10,4,-10,6,-8,1,-6))+bud(0,0,4))
# A recessed pool of viscous lumen gel. Meniscus, trapped bubbles and broad reflections.
vat=body(24,teal)+ring(S,19)+ring(abyss,17)+ring('16505b',16)
vat+=poly('227781',-15,-5,-7,-15,6,-15,15,-6,15,5,7,14,-5,15,-15,7)
vat+=poly('39b89f',-14,-5,-6,-14,6,-14,14,-6,14,4,9,10,2,12,-7,11,-14,6)
vat+=poly('4bdac1',-14,-5,-6,-14,6,-14,12,-8,6,-9,0,-5,-7,-3,-11,5,-14,3)
vat+=poly(ice,-13,-5,-6,-13,0,-13,-2,-11,-6,-10,-11,-4,-11,0,-13,-1)
vat+=poly(teal,4,12,10,8,13,3,13,7,8,12)
for x,y,r in [(-10,6,2),(10,-6,2),(6,-11,1),(-6,11,1),(12,1,1),(-12,2,1),(3,12,1)]:
    vat+=node('227781',x,y,r)+node(ice,x-.5,y-.5,r*.55)
vat+=repeat(plate(-24,-6,7,12,2)+box(K,-23,-4,4,8,1)+box(G,-22,-3,2,6),2)

# Uneven fruiting bodies with two independently illuminated networks of fissures.
def fruit(x,y,r):
    return (node('19172a',x,y,r)+node('35223f',x,y-1,r-1)
            +node('51305e',x-1,y-2,r-2)+node('2b1c39',x+1,y+1,r-2)
            +node('694173',x-r*.42,y-r*.55,1))
cluster=fruit(-6,-5,5)+fruit(5,-6,6)+fruit(8,3,5)+fruit(-7,4,6)+fruit(1,7,5)+fruit(0,0,9)
amber=poly('ffb740',-5,-6,-1,-4,0,-1,4,1,4,5,2,2,-2,0,-3,-3)
amber+=poly(Y,-2,-2,1,-1,3,-4,6,-5,3,-2,2,1,-1,0)
amber+=poly(G,-11,3,-8,4,-7,8,-9,6,-11,7,-10,5)+poly(Y,2,-10,5,-9,7,-11,6,-8,3,-8)
azure=poly('45bfff',-6,-1,-4,2,-1,3,0,7,-2,5,-5,4,-5,6,-7,5,-5,3)
azure+=poly('7beaff',-5,2,-2,2,0,0,-1,4,-4,3)+poly('45bfff',7,1,10,3,12,2,10,5,8,4)
azure+=poly('7beaff',-9,-6,-7,-8,-5,-7,-7,-6,-7,-4)+poly('45bfff',-2,9,1,8,4,9,1,10)
# Raised glass with a polished lip, reflected strips and a clear central window.
def translucent(alpha,art):
    return f'<g opacity="{alpha}">{art}</g>'
glass=translucent(.085,ring('9edcff',17))
glass+=translucent(.65,repeat(poly('82b5d2',-7,-17,7,-17,9,-15,-8,-15,-15,-8,-15,-9)))
glass+=poly('d6f4ff',-16,-7,-7,-16,6,-16,7,-15,-7,-15,-15,-7,-15,4,-16,3)
glass+=translucent(.23,poly('e7fcff',-14,-5,-5,-14,4,-14,-14,4))
glass+=translucent(.16,poly('e7fcff',-13,6,6,-13,8,-11,-11,8))
glass+=translucent(.35,poly('bcecff',2,14,14,2,14,6,6,14))
glass+=poly(W,-13,-6,-6,-13,-2,-13,-5,-11,-11,-5,-13,-3)
glass+=poly(I,9,12,13,8,13,10,11,12)
save('tissue-vat-glass',24,glass)
machine('tissue-vat',24,vat,cluster,cluster+amber+azure+glass)
save('tissue-vat-amber',24,amber)
save('tissue-vat-azure',24,azure)

# Nursery: a recessed agar basin, four corner reservoirs and sliding split shutters.
from gen_block_sprites import SVG, facet
nursery=casting(24)+ring('4d405d',22)+ring('343046',20)
nursery+=facet(20,17,(L,H,L,M,S,D,S,M))+ring('211c35',17)+ring('473653',16)
nursery+=ring('614966',14)+ring('503d5b',12)+ring('362c4b',8)+ring('23535d',5)+ring('58b5aa',3)
for i,shade in enumerate((M,L,M,S)):
    manifold=poly(shade,-24,-12,-12,-24,-6,-24,-6,-20,-20,-6,-24,-6)
    manifold+=poly('39334e',-23,-14,-14,-23,-9,-23,-23,-9)
    manifold+=poly('735781',-23,-23,-13,-23,-23,-13)
    manifold+=poly('a281a5',-22,-22,-16,-22,-22,-16)
    manifold+=poly('386073',-21,-14,-14,-21,-10,-21,-21,-10)
    manifold+=poly('64dfcd',-20,-14,-14,-20,-12,-20,-20,-12)
    manifold+=poly('c1fff0',-18,-16,-14,-20,-12,-20)
    manifold+=poly('303346',-16,-13,-13,-16,-8,-11,-11,-8)
    manifold+=poly('79e1d6',-15,-13,-13,-15,-10,-12,-12,-10)
    manifold+=box('393346',-7,-24,14,6,2)+box(shade,-5,-24,10,5,1)
    manifold+=box('4d3855',-3,-24,6,4)+box('ffaf81',-2,-23,4,2)
    nursery+=turn(manifold,90*i)
# A scalloped outer lip slides away as the branching crown unfolds.
petal=poly('393348',-9,-3,-6,-7,6,-7,9,-3,6,1,0,4,-6,1)
petal+=poly('836389',-8,-3,-5,-6,5,-6,8,-3,5,0,0,3,-5,0)
petal+=poly('b596b2',-8,-3,-5,-6,5,-6,7,-4,-4,-4,-6,-1)
petal+=poly('4d385c',-6,-2,0,0,6,-2,4,0,0,2,-4,0)
petal+=poly('95fbe0',-4,-3,0,-2,4,-3,0,0)
# Keep the same base, edge, scale and bud artwork as wild mats. The socket
# changes from a coral star to a pale split seed with a warm germ.
seed=node('211c35',0,0,4)+node('286072',0,0,3.25)
seed+=poly('67ddc8',-3,0,-1,-3,1,-3,0,0,-2,2)+poly('a3fff1',-1,3,1,-1,3,-2,3,1,1,3)
seed+=node('ffe1a3',0,0,1)
save('cultivated-mat-heart',8,seed)
wild=(SVG/'blight-mat.svg').read_text().splitlines()
skinArt='<g transform="translate(-8 -8) scale(.5)">'+''.join(wild[1:7])+'</g>'
save('cultivated-mat',8,skinArt+seed)
save('culture-bed-petal',10,petal)
save('culture-bed-bed',24,nursery)
save('culture-bed-tool',8,skinArt+seed)
cover=translucent(.09,ring('c6ffe8',15))
cover+=translucent(.35,poly('eeffff',-14,-5,-6,-14,0,-14,-14,0))
cover+=poly('d2fff6',-14,-6,-6,-14,-3,-14,-14,-3)
cover+=translucent(.5,poly('b2fff6',5,13,13,5,13,8,8,13))
save('culture-bed-glass',24,cover)
save('culture-bed',24,nursery+repeat(at(0,-14,petal))+skinArt+seed+cover)
b=body(24)+box(abyss,-7,-20,14,40,3)+repeat(box(M,-7,-20,14,5,1)+box(G,-5,-19,10,2),2)
wheel=ring(K,8)+ring(L,7)+ring(skin,5)+repeat(box(cap,-1,-7,2,4))+ring(teal,3)+ring(deep,2)
weave=''.join(poly(teal if i%2 else pink,-4,y,4,y+3,4,y+5,-4,y+2) for i,y in enumerate(range(-15,13,4)))
machine('hypha-loom',24,b,wheel,weave+at(-12,0,wheel)+at(12,0,wheel))
# Opposed spore cartridges, a top dosing port and a bottom collector.
mint='64efc4'
mix=casting(24)+ring('524c65',22)+ring('343247',20)
for i,(steel,shade) in enumerate([(M,S),(L,M),(M,S),(S,D)]):
    shoulder=poly(steel,-24,-10,-10,-24,-6,-24,-6,-19,-19,-6,-24,-6)
    shoulder+=poly(shade,-24,-14,-14,-24,-10,-24,-24,-10)
    shoulder+=poly('4c365a',-23,-23,-12,-23,-23,-12)
    shoulder+=poly('936492',-22,-22,-15,-22,-22,-15)
    shoulder+=poly('373346',-21,-12,-12,-21,-8,-21,-21,-8)
    shoulder+=poly('35887f',-20,-12,-12,-20,-10,-20,-20,-10)
    shoulder+=poly(mint,-18,-13,-13,-18,-11,-18,-18,-11)
    mix+=turn(shoulder,90*i)
mix+=ring('858699',17)+ring('43465b',15)+ring('192937',14)+ring('255060',13)
mix+=ring('287278',11)+ring('215263',9)+ring('23364b',6)
# Dosing channel and outlet sight windows
for i,col in enumerate((teal,mint)):
    pipe=plate(-6,-24,12,9,2,(L,M,S))+box(K,-4,-24,8,11,1)
    pipe+=box('265760',-3,-24,6,11)+box(col,-2,-24,4,10)
    pipe+=box(ice,-2,-23,1,7)+plate(-5,-17,10,4,1,(H,M,S))+box(D,-3,-16,6,2)
    mix+=turn(pipe,i*180)
socket=box('39344b',12,-7,12,14,2)+box('1e1b31',10,-4,14,8,1)
socket+=box('644666',12,-2,11,4)+box('c988a6',13,-1,10,2)
mix+=repeat(socket,2)
# This whole impeller sits beneath the inspection glass.
blade=poly('183747',-2,-2,-8,-4,-11,-1,-12,-4,-8,-9,-2,-11,0,-9,-4,-7,-5,-5,0,-3)
blade+=poly('4da79d',-3,-2,-8,-5,-11,-2,-10,-6,-6,-9,-2,-10,-5,-7,-5,-5,0,-3)
blade+=poly('98f8cb',-11,-3,-10,-6,-6,-9,-2,-10,-7,-7)
impeller=repeat(blade,3)+ring(D,4)+ring(L,3)+ring('285263',2)+ring(ice,1)
inject=box(S,-5,-4,10,8,1)+box('aba8bd',-4,-4,6,8,1)
inject+=box('704670',-3,-3,6,6,1)+box('c384a2',-2,-2,3,4)+box('ffe8cd',-5,-2,1,4)
lid=translucent(.12,ring('b3faef',14))
lid+=translucent(.15,poly('daffff',-13,-4,-4,-13,4,-13,-13,4))
lid+=translucent(.65,poly('f6ffff',-11,-3,-4,-10,-2,-10,-10,-2))
lid+=translucent(.46,poly('cefff4',6,9,10,5,10,7,8,9))
for i in range(2):
    bracket=plate(19,-7,5,14,1,(L,M,S))+box(D,20,-4,4,8,1)+box('ad71a0',21,-3,2,6)
    bracket+=box('e5adbe',21,-3,2,2)
    bracket+=poly(L,12,-6,16,-9,20,-9,20,-5,15,-5,14,-3,12,-3)
    bracket+=poly(S,12,6,16,9,20,9,20,5,15,5,14,3,12,3)
    lid+=turn(bracket,180*i)
save('purge-mixer-glass',24,lid)
save('purge-mixer-injector',5,inject)
machine('purge-mixer',24,mix,impeller,impeller+repeat(at(17,0,inject),2)+lid)

# Four radial pistons under a single sealed sight glass.
press=casting(24)+ring('5e5c70',21)+ring('373449',18)+ring('474055',16)
for i,(steel,accent) in enumerate([('999bab','9863a3'),('bfc9d1','d599ce'),('999bab','9863a3'),('737488','714579')]):
    casing=poly(steel,-24,-13,-13,-24,-6,-24,-6,-20,-20,-6,-24,-6)
    casing+=poly(accent,-24,-24,-12,-24,-24,-12)
    casing+=poly('50425f',-22,-15,-15,-22,-11,-22,-22,-11)
    casing+=poly('79e1d6',-20,-16,-16,-20,-14,-20,-20,-14)
    casing+=poly('69697b',-7,-24,7,-24,7,-20,4,-17,-4,-17,-7,-20)
    casing+=box(steel,-5,-24,10,6,1)+box('393749',-3,-23,6,5,1)+box(accent,-2,-22,4,3)
    casing+=box('2a263d',-4,-17,8,12,1)+box('625c74',-2,-16,4,11)
    casing+=poly('2d263f',-12,-9,-9,-12,-3,-6,-6,-3)
    casing+=poly('724875',-11,-9,-9,-11,-3,-5,-5,-3)
    press+=turn(casing,90*i)
press+=ring('32293e',9)+ring('604460',8)+ring('41304d',7)
# The rear of each press head rides in a guide. The chamfered noses meet
# just short of the central well even at maximum compression.
jaw=box('57566b',-4,-5,8,10,2)
jaw+=poly('b1bcc5',-4,-3,-2,-5,2,-5,4,-3,4,0,0,4,-4,3)
jaw+=poly('8c8fa2',-1,-4,2,-4,4,-2,4,3,2,4,-1,4)
jaw+=poly('574563',-1,-4,2,0,-1,4,-3,2,-3,-2)
jaw+=poly('d397dc',-2,-3,1,0,-2,3)
jaw+=box('f3c4d5',-4,-2,1,4)
pulp=node('362337',0,0,7)+node('73445e',0,0,6)
pulp+=bud(-3,-2,4,'f57258')+bud(3,-2,4,'79e1d6')+bud(0,3,4,'ffbd7c')
pulp+=poly('ffe4b1',-4,-3,-3,-4,-2,-3,-4,-1)
sap=ring('723c7c',8)+ring('9c549c',7)+ring('bd70ae',5)
sap+=poly('e897cc',-5,-1,-1,-5,2,-5,-2,-2,-3,1,-5,2)
sap+=box('f3b8db',1,2,2,2,1)
capGlass=translucent(.09,ring('c2f1fb',17))
capGlass+=translucent(.70,repeat(poly('90a1b1',-7,-17,7,-17,8,-16,-7,-16,-16,-7,-16,-8)))
capGlass+=translucent(.12,poly('edfaff',-16,-5,-5,-16,3,-16,-16,3))
capGlass+=translucent(.12,poly('d6edff',-10,11,11,-10,14,-7,-7,14))
capGlass+=translucent(.50,poly('f7ffff',-12,-2,-3,-11,0,-11,-11,0))
capGlass+=translucent(.48,poly('f7ffff',3,10,10,3,10,5,5,10))
capGlass+=poly('b8e4ec',-15,-7,-7,-15,-3,-15,-7,-14,-14,-7,-15,-3)
capGlass+=poly('9dcedb',8,14,14,8,14,10,10,14)
# Intake stays open below the chamber. The fourth jaw rides on the shuttle.
press+=box('2c293f',-10,8,20,16)
for sign in (-1,1):
    press+=box('605b77',sign*8-1,7,2,16)+box('a8abba',sign*8-1,9,1,14)
    press+=box('504661',sign*5-1,10,2,13)
tray=box('343247',-10,-9,20,19,3)+box('98a1b6',-9,-9,18,18,3)
tray+=box('52506a',-8,-7,16,15,2)+box('30263e',-7,-6,14,13,2)
for sign in (-1,1):
    tray+=box('76dace',sign*8-1,-3,2,6)
tray+=box('bfc9d1',-6,7,12,2,1)
gate=plate(-11,19,22,5,1,(L,M,S))+box('36364a',-8,20,16,4,1)
gate+=box('72567a',-6,21,12,2)+box('dfa6cc',-3,21,6,2)
capGlass+=gate
save('sap-extractor-tray',10,tray)
save('sap-extractor-stop',5,turn(jaw,90))
save('sap-extractor-glass',24,capGlass)
save('sap-extractor-pulp',8,pulp)
save('sap-extractor-sap',8,sap)
machine('sap-extractor',24,press,jaw,sap+at(13,0,jaw)+turn(at(13,0,jaw),180)+turn(at(13,0,jaw),-90)+capGlass)
# Three open sockets. The inventory icon shows the same blades in their docks.
deck=body(24,G)+ring('50425f',19)+ring('716180',18)+ring('50425f',15)
dock=ring('363147',10)+ring('262339',8)+ring('50425f',6)+ring('353449',4)+ring(deep,3)+ring(teal,2)
deck+=repeat(at(0,-12,dock),3)
deck+=repeat(poly('9992aa',-3,6,3,6,3,16,0,18,-3,16)+poly('716180',0,7,3,6,3,16,0,18)+box('397988',-1,9,2,6),3)
deck+=ring('303049',5)+ring('9992aa',4)+ring('55435e',3)+ring('ffbd7c',2)
# Hooked carbide tips and a hot hub stay legible when the cutter spins.
tooth=poly('282438',-4,-2,-3,-6,1,-9,6,-8,3,-5,3,-2,1,1)
tooth+=poly('8d91a3',-3,-2,-2,-6,1,-8,5,-8,2,-5,2,-2,0,0)
tooth+=poly('d7e2eb',-2,-5,1,-8,5,-8,2,-6,0,-4)
tooth+=poly('79e1d6',-2,-4,0,-6,1,-5,0,-3,-2,-2)
blade=repeat(tooth,3)+ring('27273c',4)+ring('796780',3)+ring('f57258',2)+ring('ffce89',1)
save('mat-harvester-bed',24,deck)
save('mat-harvester-blade',10,blade)
save('mat-harvester',24,deck+repeat(at(0,-12,blade),3))
save('spore-sprayer',16,utility_body(16)+repeat(turn(plate(-3,-17,6,9,1)+box(teal,-2,-16,4,3),45))+ring(K,9)+ring(fold,7)+ring(teal,5)+ring(abyss,4)+ring(G,2))
b=utility_body(32,G)+ring(S,27)+ring(abyss,25)+ring(fold,22)+ring(skin,19)
b+=repeat(at(0,-23,bud(0,0,5,teal)),8)+ring(abyss,15)+ring(cap,13)+ring(G,10)+ring(Y,7)
save('myco-reactor',32,b)
save('myco-reactor-rotor',32,spiral(18,G)+ring(Y,3))
save('myco-reactor-glow',32,ring(W,8)+repeat(node(W,0,-23,2),8))
def hypha_wall():
    import random
    from wall_masks import wall_masks
    rng=random.Random(173)
    # One continuous six-tile sheet. Opposite boundaries share the same branches.
    period=192
    def path(c,w,points):
        coords=' '.join(f'{x},{y}' for x,y in points)
        return f'<polyline fill="none" stroke="#{c}" stroke-width="{w}" stroke-linejoin="round" stroke-linecap="round" points="{coords}"/>'
    surface=''
    for _ in range(135):
        x,y=rng.randrange(period),rng.randrange(period)
        surface+=poly(rng.choice(['493151','583958','694261','402c4e']),
                      x-10,y-1,x-3,y-8,x+9,y-5,x+13,y+2,x+2,y+8,x-8,y+6)
    dark=filaments=lit=''
    for vertical in [False,True]:
        for i in range(6):
            edge=rng.randrange(6,26)+32*i
            points=[(0,edge)]
            for x in range(8,period,8):
                y=points[-1][1]+rng.choice([-7,-5,-2,3,5,6])
                y=max(edge-15,min(edge+15,y))
                if x>=period-16:y=(y+edge)//2
                points.append((x+rng.randint(-2,2),y))
            points.append((period,edge))
            if vertical:points=[(y,x) for x,y in points]
            dark+=path('271e38',4.6,points)
            filaments+=path('88527a',2.7,points)
            for k in range(1,len(points)-1):
                x,y=points[k]
                if rng.random()<.40:
                    branch=[points[k-1],(x,y)]
                    tone=rng.choice(['eab073','c57d98','c57d98','72c9c4'])
                    lit+=path(tone,1.55,branch)
                sign=rng.choice([-1,1])
                dx,dy=rng.randint(-6,6),sign*rng.randint(4,8)
                if vertical:dx,dy=dy,dx
                tip=(x+dx,y+dy)
                twig=[(x,y),tip,(tip[0]+rng.randint(-7,7),tip[1]+rng.randint(-6,6))]
                dark+=path('30223d',2.45,twig)
                filaments+=path(rng.choice(['a76589','805178','b07491']),1.15,twig)
                if rng.random()<.35:
                    filaments+=path('b07491',1,[tip,(tip[0]-dy,tip[1]+dx)])
    def wrap(art):
        refs=''.join(f'<use xmlns:xlink="http://www.w3.org/1999/xlink" xlink:href="#sheet" x="{x}" y="{y}"/>'
                     for x in (-period,0,period) for y in (-period,0,period))
        return '<defs><g id="sheet">'+art+'</g></defs>'+refs
    face=wrap(surface+dark+filaments+lit)
    save('hypha-wall-face',96,box('523453',-96,-96,192,192)+at(-96,-96,face),192)
    save('hypha-wall-veins',96,at(-96,-96,wrap(filaments+lit)),192)

    # Native eight-neighbour masks draw only the exposed bark.
    def border(mask):
        art=''
        for i,tone in enumerate(('a16b92','b07893','38243f','2b2137')):
            def joined(k):return mask & (1<<((2*i+k)%8))
            a,b=(-16 if joined(2) else -11),(16 if joined(-2) else 11)
            strip=''
            if not joined(0):
                strip=poly(tone,11,a,16,-16,16,16,11,b)
                strip+=poly('684365',11,a,13,a,13,b,11,b)
                strip+=box(abyss,15,-16,1,32)
            elif joined(2) and not joined(1):
                strip=poly(tone,11,-16,16,-16,16,-11)
            art+=turn(strip,-90*i)
        return art
    save('hypha-wall',16,box('523453',-16,-16,32,32)+at(-48,-48,face)+border(0),32)
    for n,mask in enumerate(wall_masks):
        save('hypha-wall-'+str(n),16,border(mask),32)

hypha_wall()

# Miasma. One unit in these drawings is half a world unit. The flared
# atomizer ends at y=-32, on the existing 16-unit firing axis.
def paired(art):
    return art+'<g transform="scale(-1 1)">'+art+'</g>'

base=casting(32)+ring('707282',27)+ring('5c5e6b',24)
base+=repeat(poly('868997',-8,-32,8,-32,8,-30,5,-27,-5,-27,-8,-30)
             +box('686a78',-5,-32,10,4,1)+box('a3a8b1',-4,-32,8,2))
save('miasma-base',32,base)

# A single outline surrounds the stepped silhouette. Opposite halves of
# the same casting have different values, like the two sides of a fold.
edge,slot,steel,lit,rim='30313c 41424e 565766 797b87 989ca8'.split()
half=[0,-24,2,-24,5,-32,12,-32,15,-29,15,-23,11,-18,
      11,-14,16,-19,21,-19,30,-10,30,1,26,5,30,9,30,17,20,27,
      13,27,10,24,5,29,-.1,29]
gun=paired(poly(edge,*half))
# Central flow slot with a stepped throat between two angled lips.
gun+=box('4c3b58',-3,-24,6,25,2)
gun+=poly('bd69b7',-2,-24,2,-24,2,-17,0,-15,-2,-17)
gun+=poly('f6badd',0,-24,2,-24,2,-17,0,-15)
gun+=box(edge,-2,-13,4,11,1)
liquid=top=hot=''
for side,face,bevel,shadow,dye,gloss in [
    (-1,steel,'70717f',slot,'b066b7','d483c2'),
    ( 1,lit,rim,'606270','e598ce','ffcae1')]:
    def mirror(part):
        return f'<g transform="scale({side} 1)">{part}</g>'
    # The lower lobes wrap around two recessed cell-fluid windows.
    lobe=poly(face,10,9,19,1,23,5,28,10,28,16,19,25,14,25,10,21)
    lobe+=poly(shadow,11,17,18,20,27,11,28,12,28,16,19,25,14,25,10,21)
    lobe+=poly(bevel,21,6,24,7,28,11,28,15,25,12,20,17,17,14)
    window=poly(W,13,10,19,4,25,10,25,13,18,20,15,20,12,17)
    lobe+=poly('46364f',12,9,19,2,26,9,26,14,19,21,14,21,11,18)
    lobe+=poly('3b354b',13,10,19,4,25,10,25,13,18,20,15,20,12,17)
    lobe+=poly('54445f',13,10,19,4,22,7,13,16)
    liquid+=mirror(window)
    top+=mirror(poly(gloss,17,16,22,11,23,12,18,17,17,17))
    top+=mirror(poly('fff1f8',20,13,22,11,23,12,21,14))
    # Forward shoulder, with a wide dye path folding toward the throat.
    vane=poly(face,8,-8,17,-17,20,-17,28,-9,28,0,24,4,17,4,10,11)
    vane+=poly(bevel,11,-10,18,-17,20,-17,28,-9,28,-5,19,-14,11,-6)
    vane+=poly(shadow,16,1,23,1,28,-4,28,0,23,5,17,5,10,12,10,7)
    vane+=poly(slot,9,-5,17,-13,20,-13,26,-7,26,-2,23,1,18,-4,10,4)
    vane+=poly(dye,10,-9,14,-13,24,-3,24,1,20,5,16,5,20,0)
    vane+=poly(gloss,11,-10,14,-13,17,-10,14,-7)
    vane+=poly(shadow,10,5,16,-1,18,1,11,9)
    vane+=poly(bevel,15,-14,18,-14,26,-6,26,-3)
    vane+=poly(slot,18,-14,21,-14,26,-9,26,-6)
    # Rear compression housing, tapering to a point behind the pivot.
    cowling=poly(face,0,-3,6,-9,11,-4,14,0,14,16,4,27,0,27)
    cowling+=poly(shadow,0,21,10,11,10,3,14,-1,14,16,4,27,0,27)
    cowling+=poly(dye,2,17,10,9,12,11,12,14,5,21,2,21)
    cowling+=poly(gloss,7,12,10,9,12,11,12,14,11,15)
    cowling+=poly(slot,0,15,0,9,7,2,9,4,9,6)
    cowling+=poly(bevel,0,8,5,3,7,5,2,10,2,15,0,17)
    cowling+=poly(slot,0,18,3,21,3,26,0,26)
    # Splayed lips with an open center and an undercut between the body
    # and the nozzle. Bright stripes on the inside feed one mist cloud.
    horn=poly(edge,0,8,9,-1,11,-17,7,-23,3,-23,3,-11,0,-8)
    horn+=poly(face,4,-24,6,-30,11,-30,13,-28,13,-23,9,-19,9,-6,4,-1,4,-17,3,-21)
    horn+=poly(bevel,6,-30,11,-30,13,-28,13,-24,8,-26,5,-23)
    horn+=poly(shadow,9,-19,13,-23,13,-26,9,-25,6,-22,6,-16)
    horn+=poly(dye,6,-30,9,-30,9,-27,6,-23,6,-20,9,-17,9,-12,4,-17,4,-24)
    horn+=poly(gloss,6,-30,9,-30,9,-27,4,-21,4,-24)
    horn+=poly(gloss,4,-17,6,-19,9,-16,9,-12)
    horn+=poly(bevel,5,-13,8,-10,8,-7,5,-4)
    gun+=mirror(lobe+vane+cowling+horn)
    hot+=mirror(poly(W,6,-30,9,-30,9,-27,6,-23,6,-20,9,-17,9,-12,4,-17,4,-24))
    hot+=mirror(translucent(.45,poly(W,10,-9,14,-13,24,-3,24,1,20,5,16,5,20,0)))

# Split spine and a small vent in the cap. Keep the crease between the
# two lips clear all the way to the cloud's point of origin.
gun+=poly(slot,0,-11,5,-6,5,1,0,6,-5,1,-5,-6)
gun+=poly('717382',0,-9,4,-5,4,0,0,4,-4,0,-4,-5)
gun+=poly(rim,0,-9,4,-5,4,0,0,4)
gun+=box('39384a',-2,-6,4,7,2)
gun+=box('77dcd6',-1,-4,2,4,1)
gun+=box('75d9d5',-1,20,2,4,1)
hot+=box(W,-2,-24,4,7,1)+box(W,-1,-4,2,4,1)
save('miasma',32,gun)
save('miasma-liquid',32,liquid)
save('miasma-top',32,top)
save('miasma-heat',32,hot)
save('erosion',8,ring(abyss,7)+ring(fold,6)+poly('f6a6cc',-5,-2,-2,-4,0,-1,4,-5,2,0,5,2,1,2,-2,6,-1,1)+node(teal,-3,-1,1))

# Purging Fluid atomizer. A wide fan of slotted nozzles above two fluid
# reservoirs shares the turntable, window positions and firing axis of Miasma.
save('purge-mist-base',32,base)
save('purge-mist-liquid',32,liquid)
save('purge-mist-top',32,top.replace('d483c2','55bfad').replace('ffcae1','baffee'))
half=[0,-32,6,-32,11,-27,15,-27,20,-22,20,-16,24,-16,30,-10,
      30,2,26,6,30,10,30,17,20,27,13,27,10,24,5,29,-.1,29]
head=paired(poly(edge,*half))
heat=''
for side,face,bevel,shadow,dye,gloss in [
    (-1,steel,'70717f',slot,'389b89','68d1b0'),
    (1,lit,rim,'606270','64efc4','baffee')]:
    def faceplate(art):
        return f'<g transform="scale({side} 1)">{art}</g>'
    window=poly(face,10,9,19,1,28,10,28,16,19,25,14,25,10,21)
    window+=poly(shadow,11,17,18,20,27,11,28,12,28,16,19,25,14,25,10,21)
    window+=poly('293e49',12,9,19,2,26,9,26,14,19,21,14,21,11,18)
    window+=poly('355460',13,10,19,4,22,7,13,16)
    shoulder=poly(face,11,-8,17,-14,23,-14,28,-9,28,1,24,5,18,0,11,7)
    shoulder+=poly(bevel,14,-11,17,-14,23,-14,28,-9,28,-5,22,-11)
    shoulder+=poly(shadow,11,1,18,-6,28,-1,28,1,24,5,18,0,11,7)
    conduit=poly(dye,12,-2,19,-9,22,-9,27,-4,27,0,20,-6,12,2)
    shoulder+=conduit+poly(gloss,19,-9,22,-9,25,-6,22,-5,20,-6,16,-2,16,-6)
    # Raked side ports and a central pressure chamber.
    jet=poly(face,5,-24,14,-25,18,-21,18,-13,9,-4,5,-8)
    jet+=poly(bevel,8,-25,14,-25,18,-21,18,-17,13,-22,8,-22)
    jet+=poly(slot,9,-24,15,-18,15,-14,8,-7,6,-10)
    duct=poly(dye,9,-23,13,-19,13,-15,8,-10,8,-16,10,-18)
    jet+=duct+poly(gloss,9,-23,13,-19,13,-16,10,-18)
    spine=poly(shadow,0,-30,5,-30,9,-26,9,-7,14,-2,14,15,4,27,0,27)
    spine+=poly(face,0,-30,5,-30,8,-27,8,-6,12,-2,12,13,0,25)
    spine+=poly(bevel,0,-30,5,-30,8,-27,8,-23,4,-27,0,-27)
    spine+=poly(slot,0,-27,4,-27,4,-10,0,-6)
    feed=poly(dye,0,-29,2,-29,2,-11,0,-9)
    spine+=feed+poly(gloss,0,-29,2,-29,2,-24,0,-22)
    spine+=poly(shadow,0,10,10,0,10,7,0,17)
    spine+=poly(dye,0,15,10,5,10,10,0,20)
    head+=faceplate(window+shoulder+jet+spine)
    heat+=faceplate((duct+feed+translucent(.4,conduit)).replace(dye,W))
head+=poly(slot,0,-8,8,0,0,9,-8,0)+poly('29545a',0,-6,6,0,0,7,-6,0)
head+=poly('68dfb9',0,-5,4,1,2,4,-2,4,-4,1)+poly('c4fff3',0,-5,4,1,2,4,0,4)
save('purge-mist',32,head)
save('purge-mist-heat',32,heat)
