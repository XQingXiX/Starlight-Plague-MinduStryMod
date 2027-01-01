"""T6 art only. Coordinates relative to centre, nose up, 2 pixels per drawing unit."""
import json
from gen_block_sprites import box, poly as p, ring, save
from gen_astral import (K,D,S,M,L,H,amber as O,rust as R,gold as Y,azure as A,
                        sky as T,navy as N,B,C,I,W,pair,at,star,drive,silhouette)
from render_svg import render_one,svg_size,SVG,SPRITES


def rim(art):
    return silhouette(art,128,3)


def mirror(art):
    return '<g transform="scale(-1 1)">'+art+'</g>\n'


def diamond(c,x,y,w,h):
    return p(c,x,y-h,x+w,y,x,y+h,x-w,y)


def bearing(x,y,r):
    return at(ring(K,r)+ring(S,r-2)+ring(D,r-4)+ring(L,r-6),x,y)


def chevron(x,y,w,h,c):
    return at(pair(p(c,0,0,w,-w, w,h-w,0,h)),x,y)


class Frame:
    """One source for icon stacking, exported sprite layers and preview pivots."""
    def __init__(self,model,width,height):
        self.name=f'astral-{model}'
        self.w,self.h=width,height
        self.layers={}
        self.heat={}
        self.mounts={}

    def layer(self,key,art):
        self.layers[key]=art

    def weapon(self,key,art,heat,x,y,length,kick,style,angle,shots,twins=True):
        for index,side in enumerate((1,-1) if twins else (1,)):
            name=key+('-r','-l')[index] if twins else key

            def place(a):
                located=at(a,x,y)
                return located if side==1 else mirror(located)

            self.layer(name,place(rim(art)))
            self.heat[name+'-heat']=place(heat)
            self.mounts[name]=dict(x=side*x,y=y,length=length,kick=kick,style=style,
                                   angle=angle*side,shots=shots[index] if twins else shots)

    def export(self):
        full=''.join(self.layers.values()).replace('#ffffff','#ffd37f')
        for part,art in {**self.layers,**self.heat,'full':full}.items():
            name=self.name+('-'+part if part else '')
            save(name,self.h//4,art,self.h,self.w)
            path=SVG/(name+'.svg')
            render_one(path,SPRITES/(name+'.png'),svg_size(path))
        return dict(id=self.name,width=self.w,height=self.h,layers=list(self.layers),mounts=self.mounts)


def mech():
    f=Frame(16,288,192)
    # Split sabatons behind a short, deep pelvis.
    foot=box(D,-11,-13,22,37,5)+box(S,-10,-4,20,24,4)
    foot+=p(M,-10,6,8,0,10,8,-6,17,-10,14)+box(D,-8,17,16,4,1)+box(M,-7,17,14,1.5)
    leg=at(rim(foot),28,22)
    f.layer('leg-r',leg)
    f.layer('leg-l',mirror(leg))
    f.layer('base',rim(box(D,-42,-11,84,32,8)+pair(bearing(28,12,12))))
    # A crown of spines and slotted orange vanes frame the recessed star.
    half=p(D,0,-26,14,-20,26,-30,37,-25,44,-13,57,-8,53,20,38,32,24,29,15,39,0,28)
    half+=p(S,8,-15,14,-33,24,-45,24,-33,19,-18)
    half+=p(L,11,-19,15,-33,24,-45,19,-29)+p(C,13,-20,18,-29,23,-34,21,-26)
    half+=p(S,15,-7,28,-32,37,-37,42,-18,39,8,21,14)
    half+=p(M,14,-6,26,-29,37,-37,33,-24,21,-4)
    half+=p(L,15,-10,27,-32,37,-37,32,-30,24,-21)
    half+=p(D,18,-7,28,-23,38,-29,35,-13,23,-5)
    half+=p(R,18,-7,29,-21,37,-25,32,-14,24,-10)+p(O,18,-7,29,-21,37,-25,34,-20,27,-16)
    half+=p(M,14,3,26,-6,40,-10,45,12,30,22,22,19,18,27)
    half+=p(L,14,3,26,-6,40,-10,36,-4,26,0,18,8)
    half+=p(S,8,13,20,5,29,16,24,33,15,43,14,28)
    half+=p(M,10,13,20,8,25,16,21,28,18,21)
    half+=p(R,15,20,21,26,17,38,15,29)+p(O,15,20,20,25,17,32)
    half+=bearing(31,12,11)
    half+=p(D,0,-42,9,-30,12,-15,21,-7,21,7,12,19,8,34,0,44)
    half+=p(M,0,-42,8,-30,9,-17,0,-25)+p(L,0,-42,3,-32,0,-26)
    half+=p(S,0,-34,7,-27,8,-22,0,-28)+p(C,0,-25,10,-18,12,-12,0,-19)
    for y,w in [(30,9),(20,13),(11,18)]:
        half+=p(S,0,y-9,w,y-6,w-3,y+5,0,y+13)
        half+=p(M,0,y-7,w,y-6,w-3,y,0,y+9)+p(L,0,y+4,w,y-6,w-3,y,0,y+9)
        half+=p(B,0,y-6,4,y-2,0,y+4)
    half+=p(O,5,10,20,2,18,10,9,16)
    starwell=at(ring(K,17)+ring(S,15)+ring(D,13)+ring(B,10)+star(C,15)+star(I,8),0,-3)
    f.layer('',rim(pair(half)+starwell+pair(p(L,2,-20,10,-20,19,-11,13,-11))))
    # Forked magnetic drivers. A pale split jacket slides with each barrel.
    arm=p(D,-13,-27,-7,-46,5,-46,10,-37,10,-23,11,-16,14,19,12,28,-6,40,-15,26,-15,-8)
    arm+=p(M,-13,-27,-7,-46,0,-46,-3,-23,-12,-11)
    arm+=p(L,-13,-27,-7,-46,-4,-46,-7,-27,-13,-20)
    arm+=p(S,2,-46,6,-46,11,-39,9,-20,3,-13)
    arm+=p(L,2,-46,6,-46,11,-39,9,-32,4,-38)
    arm+=box(B,-4,-46,8,34,2)+box(C,-2.5,-46,5,32,1)+box(I,-1,-46,2,18)
    arm+=p(M,-13,-20,-18,-34,-20,-27,-19,-12,-10,-2,-5,-5)
    arm+=p(O,-19,-24,-12,-17,-10,-10,-18,-16)
    arm+=p(M,4,-17,13,-35,12,-11,7,0)
    arm+=p(L,6,-18,13,-35,13,-25,8,-12)
    for y in (-17,-9,-1):
        arm+=p(S,6,y,11,y-7,16,y-3,11,y,9,y+6)
        arm+=p(L,6,y,11,y-7,16,y-3,12,y-3,8,y+3)
    arm+=p(S,-15,-8,-6,-16,2,-10,10,-16,11,-9,1,0,-5,-6,-14,2)
    arm+=p(L,-14,-9,-6,-17,1,-12,8,-19,10,-16,1,-7,-6,-12)
    arm+=p(M,-15,2,-5,-5,3,2,13,-7,16,2,16,16,4,26,-4,35,-15,25)
    arm+=p(L,-15,2,-5,-5,4,3,14,-6,15,0,4,10,-6,2,-15,9)
    arm+=p(D,-12,12,-4,5,4,12,16,1,16,16,5,27,-5,32,-12,23)
    arm+=p(R,-3,12,3,17,16,5,16,17,4,29,-3,23)+p(O,-3,12,3,17,16,5,16,11,3,23,-3,18)
    arm+=p(M,-14,16,-6,23,-2,31,-6,38,-14,28)+p(C,-13,20,-8,24,-6,32,-13,26)
    arm+=p(L,2,29,15,18,12,28,-5,40,1,31)+p(S,4,32,12,26,10,31,-5,40)
    arm+=p(S,-2,-35,4,-40,9,-36,5,-35,0,-31,-7,-36,-6,-39)
    arm+=p(L,-6,-39,0,-35,5,-40,9,-36,5,-37,0,-32,-7,-36)
    arm+=p(D,-9,5,-3,11,-3,20,-9,15)+p(C,-8,8,-5,11,-5,15,-8,13)
    for j in range(3):
        arm+=p(D,6+j*3,12-j*3,8+j*3,10-j*3,8+j*3,13-j*3,6+j*3,15-j*3)
    f.weapon('rail',arm,box(W,-2.5,-46,5,7,1)+box(W,-2.5,-32,5,15,1)+p(W,-3,12,3,17,16,5,16,11,3,23,-3,18),54,0,46,6,'arc',0,([8,61],[24,61]))
    # Independent short-range turrets on the two shoulder rings.
    pod=box(D,-4,-17,8,18,2)+box(M,-3,-17,6,14,1)+box(O,-1.5,-17,3,11)
    pod+=pair(p(S,0,-6,7,-10,10,-6,10,6,4,12,0,12)
              +p(M,0,-5,7,-10,9,-5,6,3,0,8)+p(L,1,-4,7,-10,6,-4,1,1)
              +p(O,2,7,9,1,8,6,3,11))
    pod+=diamond(D,0,1,6,7)+diamond(C,0,1,4,5)+diamond(I,0,-1,3,2)
    f.weapon('pod',pod,box(W,-1.5,-17,3,11),30,11,17,2.8,'bolt',12,([33,38,43],[36,41,46]))
    f.layer('cell',pair(p(W,3,-18,10,-18,16,-12,10,-12))+diamond(W,0,31,4,8))
    return f


def air():
    f=Frame(17,320,384)
    # Split swept wings, with a deep notch behind each forward spar.
    fin=p(D,7,-10,45,-15,59,12,78,38,78,54,58,39,37,35,16,56)
    fin+=p(S,28,-7,56,7,75,39,77,50,47,32,28,32)
    fin+=p(M,32,-1,52,11,71,36,47,24,27,24)
    fin+=p(L,40,4,53,11,72,37,54,21)
    fin+=p(A,35,12,69,33,73,42,38,21)+p(T,42,16,69,33,70,37)
    # The lower blade is offset from the exhaust and carries the return stripe.
    fin+=p(S,40,20,52,36,64,68,66,78,46,58,37,36)
    fin+=p(L,46,33,52,39,61,61,50,48)
    fin+=p(Y,52,48,59,55,63,66,54,56)
    fin+=drive(35,70,18)
    fin+=p(D,8,8,31,4,48,25,49,68,36,62,23,69,16,48)
    fin+=p(M,16,12,29,11,45,29,47,59,37,52,23,61)
    fin+=p(L,19,22,35,31,36,51,23,43)+p(Y,26,35,42,45,44,53,26,43)
    fin+=p(S,23,50,34,57,45,52,45,57,34,63,23,58)
    # Open, forked wing tips; the middle spar links to the outboard gun.
    fin+=p(D,22,-9,46,-32,56,-59,60,-46,55,-15,42,4)
    fin+=p(M,32,-19,47,-35,56,-59,55,-39,48,-21)
    fin+=p(T,46,-29,54,-43,53,-35,47,-24)
    fin+=p(S,9,-14,49,-26,66,-44,78,-77,78,-38,74,-31,78,-22,78,-10,69,-3,71,4,52,12,37,8,21,17)
    fin+=p(M,17,-14,52,-26,70,-46,78,-77,74,-30,76,-25,64,-6,23,11)
    fin+=p(L,22,-16,50,-26,66,-44,78,-77,73,-39,54,-17,24,-5)
    fin+=p(H,69,-45,78,-77,73,-43,68,-35)
    fin+=p(D,65,-26,75,-39,75,-24,67,-14,61,-15)
    fin+=p(A,23,0,56,-14,76,-33,76,-21,59,-5,23,12)
    fin+=p(T,23,0,56,-14,76,-33,76,-28,57,-10,23,5)
    fin+=p(Y,48,3,62,-4,74,-15,74,-8,62,2,49,10)
    fin+=bearing(56,-15,12)
    fin+=p(S,13,-5,20,-37,31,-58,45,-41,45,-9,31,7,28,19,18,22)
    fin+=p(M,18,-4,25,-39,30,-55,42,-35,41,-15,31,1,29,12)
    fin+=p(L,25,-8,37,-21,40,-13,30,4)
    fin+=p(A,20,4,38,-10,36,0,19,13)
    # A pair of tapering intake blades breaks up the aft wing roots.
    fin+=p(S,21,26,39,3,45,9,42,21,33,33,25,38)
    fin+=p(D,25,24,39,7,42,13,32,27)
    for j in range(3):
        fin+=p(M,28+3*j,21-4*j,30+3*j,18-4*j,36+3*j,21-4*j,34+3*j,24-4*j)
    fin+=p(L,23,28,36,14,30,25,25,30)
    fin+=p(A,24,46,37,55,46,48,45,53,37,60,24,51)
    # An open prow straddles the travelling gold lance.
    spine=p(D,0,-53,18,-71,22,-55,18,-33,24,-14,24,14,16,51,10,83,0,89)
    spine+=p(S,0,-42,12,-56,18,-71,18,-36,23,-12,22,17,15,49,0,68)
    spine+=p(L,13,-52,18,-71,19,-58,16,-39)
    spine+=p(M,0,-39,16,-50,18,-27,13,-15,0,-23)
    spine+=p(N,0,-31,17,-45,20,-28,0,-8)
    spine+=p(A,0,-22,19,-40,20,-30,0,-9)+p(T,0,-22,19,-40,19,-35,0,-16)
    spine+=p(L,0,-7,22,-28,23,-16,0,7)+p(M,0,0,22,-21,21,-10,0,14)
    spine+=p(L,0,39,22,16,15,54,0,72)+p(M,0,50,17,32,12,62,0,79)
    spine+=p(A,0,33,24,9,22,23,0,47)+p(T,0,33,24,9,23,15,0,39)
    spine+=p(Y,0,61,14,46,12,55,0,70)
    spine+=p(S,0,-8,21,11,21,18,0,38)+p(D,0,-3,17,12,17,17,0,33)
    spine+=p(N,0,1,15,15,0,31)+p(A,0,1,15,15,0,23)
    spine+=p(D,0,51,15,36,13,42,0,55)
    spine+=p(T,9,2,21,-9,20,-2,14,7)
    f.layer('',rim(pair(fin)+drive(0,83,22)+pair(spine)))
    beam=box(R,-4,-62,8,44,2)+box(O,-3,-62,6,44,1)+box(Y,-1.5,-62,3,43)
    beam+=pair(p(S,4,-61,10,-51,13,-32,13,-7,0,6,0,-17,4,-28)
               +p(M,4,-61,10,-51,12,-25,7,-14,4,-23)
               +p(L,5,-59,10,-51,9,-31,5,-26)
               +p(H,5,-59,8,-54,8,-44,5,-47)
               +p(D,0,-18,12,-31,13,-18,0,-2)
               +p(O,0,-16,13,-29,13,-18,0,-5)+p(Y,0,-16,13,-29,13,-24,0,-11)
               +p(L,0,0,12,-12,12,-7,0,5))
    f.weapon('spear',beam,box(W,-2,-62,4,44,1),0,-32,62,7,'beam',0,[43],False)
    winggun=box(N,-4,-44,8,40,1)+box(T,-2.5,-44,5,34)+box(I,-1,-44,2,24)
    winggun+=pair(p(S,4,-43,10,-34,12,-12,12,6,0,27,0,3)
                  +p(M,4,-43,10,-33,10,5,0,21,0,4,4,-8)
                  +p(L,4,-43,8,-36,8,-14,4,-10)+p(H,4,-43,8,-36,8,-29,4,-34)
                  +p(D,0,-10,12,-21,12,-11,0,1)
                  +p(A,0,-5,12,-17,12,-8,0,5)+p(T,0,-5,12,-17,12,-13,0,-1)
                  +p(S,0,8,11,-2,10,9,0,21)+p(A,0,12,11,1,10,9,0,21))
    winggun+=diamond(N,0,5,5,6)+diamond(T,0,5,3,4)
    f.weapon('lance',winggun,box(W,-2.5,-44,5,34)+diamond(W,0,5,3,4),33,-32,44,5,'pulse',0,([13,26,69],[19,32,69]))
    stub=box(S,-4,-20,8,20,2)+box(L,-3,-20,6,14,1)+box(Y,-1.5,-20,3,13)
    stub+=pair(p(S,0,-7,8,-12,10,-6,10,6,0,15)
               +p(M,0,-6,8,-12,8,1,0,10)+p(L,0,-6,8,-12,6,-6,0,0)
               +p(A,0,6,9,-2,9,3,0,12))
    stub+=diamond(D,0,0,6,6)+diamond(Y,0,0,4,4)
    f.weapon('pod',stub,box(W,-1.5,-20,3,13),56,-15,20,3,'bolt',-13,([4,9,14,56,61],[7,12,17,59,64]))
    f.layer('cell',at(star(W,12),0,15)+pair(p(W,67,-43,72,-51,72,-43,67,-36)))
    return f


def tank():
    f=Frame(18,256,384)
    # Broad flanking tracks split at the waist. Each shoe has an exposed return edge.
    track=''
    for y,h in [(-79,70),(5,84)]:
        track+=box(K,32,y,28,h,5)+box(D,34,y+2,24,h-4,4)
        for j in range(y+4,y+h-5,6):
            track+=box(S,34,j,24,4,1)+box(M,36,j,20,1)
    f.layer('treads',rim(pair(track)))
    body=box(D,-39,-61,78,150,12)+box(S,-34,-60,68,138,10)
    body+=box(K,-24,-71,48,82,6)
    # Wide split ram with swept orange bars, recessed exhaust and exposed track cutouts.
    armor=p(D,19,-52,27,-71,42,-71,62,-51,62,-27,53,-18,60,-11,60,11,50,22,36,24,21,7)
    armor+=p(S,21,-49,28,-71,42,-71,62,-51,62,-36,50,-24,43,-24,30,-10,21,-16)
    armor+=p(M,23,-54,28,-71,42,-71,59,-54,59,-41,42,-55,26,-37)
    armor+=p(L,24,-56,28,-71,42,-71,59,-54,54,-53,40,-65,33,-65)
    armor+=p(D,26,-44,39,-59,61,-38,61,-27,51,-18,37,-29,30,-19)
    armor+=p(R,25,-49,39,-63,61,-41,61,-29,39,-50,25,-35)
    armor+=p(O,25,-49,39,-63,61,-41,61,-35,39,-56,25,-42)
    armor+=p(Y,25,-49,39,-63,44,-58,39,-59,25,-45)
    armor+=p(M,25,-22,38,-37,53,-23,46,-18,34,-22,29,-14)
    armor+=p(L,29,-26,38,-37,49,-26,39,-31)
    armor+=p(M,43,-9,56,-15,62,-9,62,6,53,15,39,15)
    armor+=p(S,48,-3,59,-11,59,5,48,15,43,7)
    armor+=p(O,52,0,62,-8,62,0,52,9)
    armor+=p(D,23,30,44,18,60,28,60,57,55,62,62,69,62,85,54,94,21,94,14,85)
    armor+=p(M,31,44,55,35,59,43,50,60,62,72,62,83,53,91,30,91,20,81)
    armor+=p(L,26,73,41,57,51,61,61,73,49,67,40,67)
    armor+=p(S,25,74,41,58,55,75,60,84,54,90,32,90)
    armor+=p(R,23,76,40,59,61,79,61,87,54,87,40,72,27,85)
    armor+=p(O,23,76,40,59,61,79,61,85,40,66,24,82)
    armor+=p(Y,23,76,38,61,40,63,25,78)
    armor+=bearing(46,38,15)
    armor+=p(D,29,85,40,74,53,87,46,87,40,81,35,86)
    armor+=p(L,46,66,53,62,61,70,54,68,50,70)
    body+=pair(armor)
    body+=box(D,-21,42,42,52,7)+box(M,-19,47,38,44,6)+box(S,-16,53,32,34,4)
    body+=pair(box(K,4,57,10,26,2)+''.join(box(M,5,y,8,2) for y in range(59,82,5)))
    body+=box(D,-6,55,12,38,3)+box(L,-3,60,6,22,2)+box(O,-3,84,6,5,1)
    body+=at(ring(K,38)+ring(S,35)+ring(D,32),0,3)
    f.layer('',rim(body))
    # Independent rails slide under the stationary mantlet, with stepped muzzle brakes.
    barrel=box(D,-10,-94,20,106,5)+box(S,-8,-87,16,81,3)
    barrel+=box(M,-8,-86,5,72,2)+box(D,-3,-89,8,72,2)+box(O,-1,-92,3,52,1)
    barrel+=p(S,-10,-71,-10,-89,-6,-94,6,-94,10,-89,10,-73,5,-68,-5,-68)
    barrel+=p(M,-10,-89,-6,-94,6,-94,10,-89,10,-81,0,-77,-10,-81)
    barrel+=p(L,-10,-89,-6,-94,6,-94,10,-89,6,-89,1,-91,-5,-90,-6,-79,-10,-81)
    barrel+=box(K,-5,-94,10,7,1)+box(Y,-4,-94,8,3,1)
    barrel+=box(D,-5,-85,10,5,1)+box(M,-4,-84,8,2)
    for y in (-76,-57,-38):
        barrel+=box(D,-10,y,20,10,2)+box(M,-10,y,20,7,2)+box(L,-7,y,14,2)
        barrel+=box(S,-6,y+3,12,3,1)
    barrel+=box(S,-10,-31,20,38,4)+box(M,-7,-28,14,28,2)+box(D,-4,-26,8,24,2)
    barrel+=box(O,-2,-24,4,17,1)
    heat=box(W,-4,-94,8,3,1)+box(W,-1,-66,3,9)+box(W,-1,-47,3,7)
    f.weapon('rail',barrel,heat,12,0,94,11,'shell',0,([7,65],[29,65]))
    # Staggered missile wells on the forward track housings.
    rack=box(D,-11,-10,22,20,5)+box(M,-10,-10,20,16,4)+box(L,-7,-10,14,3,1)
    lights=''
    for x in (-5,5):
        for y in (-4,4):
            rack+=at(ring(K,4.5)+ring(R,3)+ring(O,2.2)+ring(Y,1.2),x,y)
            lights+=at(ring(W,2),x,y)
    f.weapon('rack',rack,lights,42,-59,4,0,'rocket',0,([34,38,42,46],[36,40,44,48]))
    # T5 Terminus' blue optic and armored V are pushed apart into two heavy jaws.
    cheek=p(D,0,-26,9,-18,28,-44,36,-44,47,-29,47,-7,40,0,48,8,38,25,25,30,21,48,12,59,0,66)
    cheek+=p(S,7,-12,30,-42,36,-42,45,-27,45,-10,34,1,13,19,4,10)
    cheek+=p(M,8,-9,30,-42,36,-42,44,-30,44,-22,37,-16,20,4)
    cheek+=p(L,10,-12,30,-42,36,-42,44,-30,33,-35,16,-12)
    cheek+=p(H,20,-27,30,-42,35,-42,28,-37)
    cheek+=p(D,22,-13,34,-29,40,-23,40,-14,21,6)
    cheek+=p(M,25,-17,34,-29,40,-23,37,-21,34,-23)
    cheek+=p(R,6,1,14,8,44,-22,44,-9,14,20,5,12)
    cheek+=p(O,6,1,14,8,44,-22,44,-16,14,14,5,7)
    cheek+=p(Y,25,-3,44,-22,44,-19,25,0)
    cheek+=p(M,18,20,39,-2,46,7,36,21,23,27)
    cheek+=p(L,20,18,39,-2,41,2,30,14)
    cheek+=p(S,4,14,16,20,23,16,20,43,11,55,0,61,0,20)
    cheek+=p(M,0,48,16,36,16,47,0,61)
    cheek+=p(O,0,53,16,40,15,46,0,58)
    cheek+=p(D,12,18,20,11,16,33,10,42)
    cheek+=p(L,13,20,18,15,16,24,13,28)
    cheek+=p(S,20,-13,30,-26,36,-20,36,-15,24,-3,20,-6)
    cheek+=p(L,21,-14,30,-26,35,-21,30,-22)
    for y in (-15,-10):
        cheek+=p(D,24,y,30,y-6,33,y-3,27,y+3)
    cheek+=p(R,22,19,38,3,36,10,24,22)
    cheek+=p(O,22,19,38,3,37,6,23,21)
    turret=pair(cheek)+diamond(K,0,-6,17,19)+diamond(M,0,-6,16,16)
    turret+=chevron(0,-9,9,4,L)+diamond(N,0,-3,11,10)+diamond(A,0,-5,10,7)+p(T,0,-12,8,-6,-8,-6)
    turret+=at(ring(K,14)+ring(S,12)+ring(D,10),0,32)
    f.layer('turret',rim(turret))
    pod=box(D,-5,-26,10,26,2)+box(M,-4,-26,8,19,1)+box(L,-4,-26,3,15,1)
    pod+=box(K,-3,-26,6,6,1)+box(T,-2,-26,4,3)
    pod+=pair(p(D,0,-8,8,-15,14,-9,14,7,6,16,0,16)
              +p(M,0,-7,8,-15,13,-10,12,5,0,14)
              +p(L,4,-7,8,-15,13,-10,10,-8,8,-11)
              +p(S,0,7,13,-5,13,6,0,17)
              +p(O,0,10,13,-2,13,3,0,15))
    pod+=diamond(K,0,-1,10,10)+diamond(N,0,-1,8,8)+diamond(A,0,-3,7,6)+p(T,0,-9,6,-4,-6,-4)
    f.weapon('pod',pod,box(W,-2,-26,4,4),46,39,26,4,'pulse',-9,([18,23,42,47],[16,21,39,44]))
    f.layer('cell',at(star(W,10),0,32)+pair(p(W,33,77,40,70,47,77,40,74)))
    return f


def build():
    docs=SVG.parent/'docs'
    docs.mkdir(exist_ok=True)
    manifest=[model().export() for model in (mech,air,tank)]
    (docs/'t6-mounts.json').write_text(json.dumps(manifest,indent=2)+'\n')


if __name__=='__main__':
    build()
