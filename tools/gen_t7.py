"""Starcleaver. Half-world-unit coordinates, facing north. Local origins for moving parts."""
from gen_t6 import (p, box, ring, rim, pair, at, star, diamond, mirror,
                    D,S,M,L,N,A,T,B,C,I,W,O,Y,R,save,SVG,SPRITES,render_one,svg_size)


def export(key, art, w, h):
    key='astral-19'+('-'+key if key else '')
    save(key,h//2,art,h*2,w*2)
    path=SVG/(key+'.svg')
    render_one(path,SPRITES/(key+'.png'),svg_size(path))


def nozzle(x,y,w):
    # y is the exhaust origin, not the rear edge of the hull.
    s=box(D,-w,-21,2*w,21,5)
    s+=box(S,-w+2,-19,2*w-4,14,4)
    s+=box(B,-w+3,-13,2*w-6,13,4)
    s+=box(C,-w+5,-10,2*w-10,10,3)
    s+=box(I,-w+8,-7,2*w-16,5,2)
    return at(s,x,y)


def wing():
    # Slender outriggers with a gap between the intake and the aft stabilizer.
    s=p(D,0,-58,31,-89,50,-89,66,-73,66,-52,91,-27,91,14,79,26,79,38,
        95,54,95,83,80,98,50,98,24,124,0,100)
    s+=p(S,27,-55,57,-55,84,-28,84,7,70,21,70,37,89,56,89,78,53,78,23,48)
    # Forward vane, light on the leading edge with a dark recessed blue duct.
    s+=p(S,53,-72,66,-72,84,-54,84,-34,106,-12,106,6,113,13,113,48,107,48,
         96,37,96,31,79,14,79,-14,55,-38)
    s+=p(M,62,-69,82,-49,82,-36,106,-12,106,6,113,13,113,38,101,26,
         101,12,91,2,91,-15,64,-42)
    s+=p(L,69,-49,106,-12,106,-1,69,-38)
    s+=p(L,106,6,113,13,113,25,106,18)
    s+=p(D,74,-35,98,-11,98,3,89,-6,89,-12,74,-27)
    s+=p(A,78,-27,98,-7,98,2,78,-18)
    s+=p(T,90,-15,98,-7,98,-2,90,-10)
    # The aft fork sweeps in, clear of the thrust nozzles.
    s+=p(S,83,43,92,43,113,64,113,103,93,123,93,138,85,146,80,146,
         80,110,94,96,94,77,81,64)
    s+=p(M,83,43,92,43,113,64,113,94,86,121,86,110,99,97,99,71,83,55)
    s+=p(L,83,43,92,43,113,64,113,75,83,45)
    s+=p(D,101,77,109,85,109,94,93,110,93,102,101,94)
    s+=p(O,101,85,107,91,91,107,91,99,101,89)
    s+=p(L,80,110,93,97,93,105,80,118)
    # Stepped wing root behind the beam emitter.
    s+=p(S,42,-75,53,-86,61,-86,73,-74,73,-42,88,-27,88,-15,
         73,0,49,-24,49,-49,42,-56)
    s+=p(M,42,-75,53,-86,61,-86,73,-74,73,-42,86,-29,80,-23,61,-42,42,-42)
    s+=p(L,42,-75,53,-86,61,-86,73,-74,73,-64,60,-77,54,-77,42,-65)
    s+=p(D,53,-60,61,-68,68,-61,68,-42,60,-34,53,-41)
    s+=p(O,55,-56,61,-62,66,-57,66,-48,60,-42,55,-47)
    # Bridge between the two weapon bearings, with a recessed vent.
    s+=p(S,21,-21,47,-21,71,3,71,25,90,44,90,59,66,83,21,38)
    s+=p(M,43,-13,54,-13,67,0,67,21,89,43,80,52,61,33,43,33,30,20)
    s+=p(L,67,21,89,43,83,49,61,27)
    s+=p(D,45,18,55,8,76,29,66,39)
    for i in range(3):
        s+=at(p(M,0,0,9,-9,12,-6,3,3),47+5*i,20+5*i)
    # Inboard engine block and tail rudder. Each compressor slot is
    # shadowed on its forward wall and catches light on the aft lip.
    s+=p(D,8,56,32,32,54,32,81,59,81,93,69,105,48,105,24,129,8,113)
    s+=nozzle(62,108,16)
    s+=p(S,34,63,49,48,62,48,79,65,79,88,69,98,51,98,34,81)
    s+=p(M,34,63,49,48,62,48,79,65,79,77,65,91,55,91,34,70)
    s+=p(L,34,63,49,48,62,48,79,65,79,74,60,55,50,55,34,71)

    s+=p(S,17,74,32,59,55,82,55,102,40,117,40,133,28,145,17,145)
    s+=p(M,17,74,32,59,55,82,55,96,35,116,35,128,24,139,17,132)
    s+=p(L,17,74,32,59,55,82,55,92,32,69,17,84)
    s+=p(D,26,82,33,75,46,88,46,96,26,116)
    s+=p(N,26,93,35,84,44,93,26,111)
    s+=p(A,26,93,35,84,40,89,26,103)
    for y in (67,76):
        s+=box(D,43,y,10,6,1)+box(L,44,y+3,8,3,1)
    return s


def hull():
    # Sharpen the twin engines against the broader central nozzle.
    s=pair(wing())+nozzle(0,144,21)
    s+=pair(p(S,0,57,32,57,32,111,20,123,20,132,0,132)
            +p(M,0,90,24,90,24,109,10,123,0,123)
            +p(L,0,111,24,87,24,96,0,120))
    # The dorsal spine is stepped down behind the two main emitters.
    half=p(S,0,-111,12,-99,12,-84,47,-49,47,-28,59,-16,59,18,30,47,30,61,16,75,0,75)
    half+=p(M,0,-111,12,-99,12,-84,47,-49,47,-33,0,-47)
    half+=p(L,0,-111,12,-99,12,-89,0,-101)
    half+=p(N,0,-93,7,-86,7,-59,0,-52)+p(A,0,-93,7,-86,7,-76,0,-83)
    half+=p(M,0,-49,29,-49,59,-19,59,4,45,18,0,18)
    half+=p(L,31,-47,59,-19,59,-8,31,-36)
    # Deep cooling passages, flanked by two broad folds of armour.
    half+=p(D,0,9,24,9,51,-18,51,6,14,43,0,43)
    half+=p(N,0,23,45,-22,45,-3,0,42)
    half+=p(A,0,19,45,-26,45,-12,0,33)
    half+=p(T,22,-3,45,-26,45,-20,28,-3)
    half+=p(S,0,36,47,-11,56,-2,56,17,33,40,33,57,16,74,0,74)
    half+=p(M,0,36,47,-11,56,-2,56,8,24,40,24,54,0,78)
    half+=p(L,0,36,47,-11,52,-6,0,46)
    half+=p(D,0,51,29,22,29,36,0,65)
    half+=p(O,0,55,29,26,29,36,0,65)+p(Y,0,55,11,44,11,49,0,60)
    s+=pair(half)
    # Front-lit rim, inverted highlights on the inside of the star well.
    well=ring(S,27)+at(ring(L,26),0,-2)+ring(M,23)+ring(D,20)
    well+=at(ring(S,18),0,2)+ring(N,16)+ring(A,13)+star(T,16)
    s+=at(well,0,-12)
    for x,y,size in [(71,-8,23),(75,74,23),(43,49,14)]:
        pad=ring(D,size)+at(ring(M,size-2),0,2)+ring(S,size-5)
        s+=pair(at(pad,x,y))
    return rim(s)


def prong(side):
    # Fixed forward-facing beams. The port and starboard rails follow the
    # blue and gold heat colours used by Blade. Local muzzle at (0,-68).
    low,mid,high=(R,O,Y) if side>0 else (N,A,T)
    s=box(D,-15,-64,30,104,7)
    s+=box(S,-12,-68,24,72,6)+box(M,-9,-68,18,65,4)
    s+=box(low,-6,-68,12,72,2)+box(mid,-4,-68,8,65)+box(high,-2,-68,4,60)
    # Cutaway on the inboard wall. The banks flank, rather than cover, the beam.
    s+=p(S,-19,-43,-12,-50,-8,-46,-8,-19,-4,-15,-4,13,-19,13)
    s+=p(M,-19,-43,-12,-50,-8,-46,-8,-29,-19,-18)
    s+=p(L,-19,-43,-12,-50,-8,-46,-8,-42,-19,-31)
    s+=p(S,8,-56,12,-60,21,-51,21,-37,28,-30,28,7,14,21,8,15)
    s+=p(M,8,-56,12,-60,21,-51,21,-37,28,-30,28,-14,8,6)
    s+=p(L,8,-56,12,-60,21,-51,21,-42,8,-55)
    for y in (-35,-23,-11):
        s+=at(p(S,12,0,16,-4,30,10,30,16,26,16,12,2)+p(L,12,0,16,-4,30,10,30,16,28,16),0,y)
    # Floating sleeve, long recessed optical slot, and stepped counterweight.
    s+=p(D,-19,0,-9,-10,0,-1,14,-15,24,-5,24,26,14,36,14,49,4,59,-6,59,-19,46)
    s+=p(S,-19,0,-9,-10,0,-1,14,-15,24,-5,24,20,13,31,13,44,0,57,-19,38)
    s+=p(M,-19,0,-9,-10,0,-1,14,-15,24,-5,24,11,0,35,-19,16)
    s+=p(L,-19,0,-9,-10,0,-1,14,-15,24,-5,24,3,14,-7,0,7,-9,-2,-19,8)
    s+=p(D,-10,7,0,17,15,2,15,18,0,33,-10,23)
    s+=p(low,-6,15,0,21,11,10,11,18,0,29,-6,23)
    s+=p(mid,-6,15,0,21,11,10,11,15,0,26,-6,20)
    s+=p(M,-15,30,0,45,19,26,19,35,0,54,-15,39)
    s+=p(L,-15,30,0,45,19,26,19,31,0,50,-15,35)
    s+=p(D,14,-44,21,-37,21,-30,14,-37)
    heat=box(W,-3,-68,6,48,1)+p(W,-6,15,0,21,11,10,11,15,0,26,-6,20)
    if side<0:
        s,heat=mirror(s),mirror(heat)
    return rim(s),heat


def lance():
    # The same right-lit weapon rotates on four identical sockets.
    s=box(D,-7,-36,14,32,3)+box(M,3,-34,4,25,1)
    s+=box(A,-3,-36,6,23,1)+box(T,-1,-36,4,17,1)
    s+=box(S,-11,-24,22,18,4)+box(M,0,-24,11,18,4)
    s+=box(L,5,-24,6,18,3)+box(D,-5,-24,9,15,2)+box(A,-2,-24,4,11,1)
    s+=box(D,-20,-14,40,36,10)
    s+=box(M,-20,-16,40,34,10)
    s+=p(S,-20,-6,-10,-16,-6,-16,-6,3,8,17,7,21,-10,21,-20,11)
    s+=p(L,9,-16,20,-5,20,8,10,18,4,18,13,9,13,-5,6,-12)
    s+=box(D,-11,-11,22,22,6)+box(S,-6,-11,16,22,5)
    s+=box(N,-7,-7,14,14,4)+box(A,-4,-7,11,14,4)+box(T,1,-5,6,10,2)
    s+=p(O,-9,13,9,13,4,18,-4,18)
    return rim(s),box(W,-2,-36,4,12)+box(W,-4,-4,8,8,2)


def salvo():
    # Clear central firing channel. The bolt starts 38 units above the pivot.
    s=box(S,-23,-12,46,37,10)+box(M,-13,-12,36,37,10)
    s+=p(L,14,-10,23,-1,23,15,13,25,4,25,15,14)
    for x in (-16,16):
        s+=at(box(D,-7,-38,14,40,4)+box(M,0,-38,7,40,3)+box(L,3,-35,4,29,1),x,0)
    s+=pair(box(N,9,-36,6,29,1)+box(A,9,-36,4,26,1)+box(T,9,-36,4,11,1)
            +p(S,5,-4,17,-16,23,-10,23,-4,11,8,5,8))
    s+=p(L,6,-5,17,-16,23,-10,23,-4,12,7,6,7)
    s+=p(D,-18,-12,-11,-5,-11,2,-18,-5)
    s+=p(M,18,-12,11,-5,11,2,18,-5)
    s+=at(ring(D,15)+at(ring(S,13),-2,0)+ring(R,10)+at(ring(O,8),2,0)+star(Y,8),0,5)
    heat=pair(box(W,9,-36,4,24,1))+at(ring(W,6),0,5)
    return rim(s),heat


def guard():
    s=box(D,-4,-15,8,11,1)+box(C,0,-15,4,11,1)
    s+=ring(S,11)+at(ring(L,9),2,0)+ring(D,7)+diamond(T,0,0,5,5)
    return rim(s)


def build():
    body=hull()
    cell=at(star(W,12),0,-12)+pair(p(W,101,85,107,91,97,101,97,93,101,89)
                                    +p(W,55,-56,61,-62,66,-57,66,-51,55,-47))
    full=body+cell.replace('#ffffff','#ffd37f')
    export('',body,288,320)
    export('cell',cell,288,320)
    for side,key in [(-1,'l'),(1,'r')]:
        blade,heat=prong(side)
        export('blade-'+key,blade,76,144)
        export('blade-'+key+'-heat',heat,76,144)
        full+=at(blade,25*side,-86)
    pod,heat=lance()
    export('lance',pod,80,80)
    export('lance-heat',heat,80,80)
    for side in (-1,1):
        full+=at(pod,71*side,-8)+at(pod,75*side,74)
    fork,heat=salvo()
    export('salvo',fork,88,88)
    export('salvo-heat',heat,88,88)
    full+=at(fork,0,85)
    pd=guard()
    export('guard',pd,36,36)
    full+=at(pd,43,49)+at(pd,-43,49)
    export('full',full,288,320)


if __name__=='__main__':
    build()
