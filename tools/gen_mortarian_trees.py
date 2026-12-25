"""Bare trees viewed from above. Use a shared skeleton for bark and shadow."""
from math import sin, cos, atan2
from random import Random
from gen_block_sprites import save, poly

ink,shade,bark,ridge,lit='130f20 21152e 352042 51305f 714573'.split()
gold=('ac642f','ffc646','ffe493')
blue=('264ca0','479eff','88dfff')

def ribbon(points,widths,left=-1,right=1):
    edges=[[],[]]
    for i,((x,y),w) in enumerate(zip(points,widths)):
        a,b=points[max(0,i-1)],points[min(i+1,len(points)-1)]
        angle=atan2(b[1]-a[1],b[0]-a[0])
        for path,d in zip(edges,(left,right)):
            path.append((round(x-sin(angle)*w*d,2),round(y+cos(angle)*w*d,2)))
    return [v for pt in edges[0]+edges[1][::-1] for v in pt]

def tree(name,size,seed,limbs):
    rng=Random(seed)
    branches=[]
    def grow(pts,width,depth,tone):
        n=len(pts)
        taper=[width*(1-i/(n-1))**.83+.24 for i in range(n)]
        if depth:
            sign=rng.choice([-1,1])
            for i in range(1,n-1):
                x,y=pts[i]
                u,v=pts[i-1]
                sign=-sign
                angle=atan2(y-v,x-u)+sign*rng.uniform(.72,1.35)
                side=[(x,y)]
                length=rng.uniform(9,15) if depth==2 else rng.uniform(5,9)
                for j in range(3 if depth==2 else 2):
                    angle+=rng.uniform(-.6,.6)
                    x+=length*cos(angle)
                    y+=length*sin(angle)
                    side.append((x,y))
                if max(abs(k) for pt in side for k in pt)>107: continue
                grow(side,taper[i]*.66,depth-1,tone)
        branches.append((pts,taper,depth,tone))

    for i,pts in enumerate(limbs):
        grow(pts,rng.uniform(7,10),2,blue if (i+seed)%2 else gold)

    art=shadow=''
    # Short, broad roots lie below the forked crown.
    for i in range(8):
        a=i*.785+rng.uniform(-.22,.22)
        pts=[(0,0),(12*cos(a),12*sin(a)),(23*cos(a+.32),23*sin(a+.32)),(35*cos(a+.18),35*sin(a+.18))]
        art+=poly(ink,*ribbon(pts,[8,6,3,.2]))+poly(shade,*ribbon(pts,[6,4,2,0]))
    for pts,ws,depth,tone in branches:
        outline=poly(ink,*ribbon(pts,[w*1.16+.38 for w in ws[:-1]]+[.08]))
        shadow+=outline
        art+=outline+poly(shade,*ribbon(pts,ws))
        art+=poly(bark,*ribbon(pts,ws,-.77,.39))
        if depth:
            art+=poly(ridge,*ribbon(pts,ws,-.74,-.32))
            art+=poly(lit,*ribbon(pts[1:4],ws[1:4],-.76,-.61))
        # Broken seams in the wood, never dots or foliage on the twig ends.
        if depth==2 or (depth==1 and rng.random()<.43):
            start=rng.randrange(1,3) if depth==2 else 0
            cut=pts[start:start+3]
            w=ws[start]
            seam=[.08,w*.24,.05]
            art+=poly(tone[0],*ribbon(cut,[.1,w*.43,.1]))
            art+=poly(tone[1],*ribbon(cut,seam))
            art+=poly(tone[2],*ribbon(cut,seam,-.77,-.18))
    # A broken, off-axis trunk; alternating bark flutes converge into a split.
    trunk=[(-16,17),(-5,7),(-4,-3),(5,-13),(7,-25)]
    art+=poly(ink,*ribbon(trunk,[1,12,13,6,0]))
    art+=poly(bark,*ribbon(trunk,[.5,10,11,5,0]))
    art+=poly(ridge,*ribbon(trunk,[0,9,10,5,0],-.97,-.48))
    art+=poly(shade,-11,13,-4,6,-5,-4,5,-12,0,-2,1,6)
    art+=poly(ink,-5,-1,3,-9,0,-2,2,2,-2,7)
    art+=poly(blue[1],-13,11,-9,4,-10,-3,-4,-9,-7,-2,-7,5)
    art+=poly(gold[1],-4,10,3,4,6,-6,6,3,3,7)
    if name=='colossal-tree':
        # Interlocking bark talons surround a hollow socket for the moving heart.
        for i in range(7):
            a=i*360/7
            art+=f'<g transform="rotate({a})">'
            art+=poly(ink,-5,6,-21,-5,-25,-21,-19,-30,-18,-18,-9,-14,4,-17,13,-9)
            art+=poly(bark,-7,1,-19,-6,-23,-20,-20,-25,-19,-16,-10,-12,3,-15,10,-8)
            art+=poly(ridge,-18,-8,-22,-20,-19,-15,-10,-11,2,-14,-4,-9)
            art+=poly((blue if i%2 else gold)[1],-19,-13,-12,-9,-5,-10,-12,-7)
            art+='</g>'
        art+='<circle r="16" fill="#130d21"/>'
    save('astral-'+name,112,art,size)
    save('astral-'+name+'-shadow',112,'<g opacity=".32">'+shadow+'</g>',size)

if __name__=='__main__':
    tree('hollow-tree',224,137,[
        [(0,0),(-14,-9),(-32,-9),(-43,-23),(-65,-26),(-79,-39),(-98,-42)],
        [(0,0),(2,-14),(-8,-35),(-5,-52),(-21,-71),(-25,-94)],
        [(0,0),(18,-6),(28,-27),(51,-36),(60,-57),(77,-68),(81,-88)],
        [(0,0),(19,8),(41,4),(61,15),(80,10),(97,18)],
        [(0,0),(9,17),(7,34),(22,55),(20,72),(34,92)],
        [(0,0),(-17,12),(-31,32),(-52,37),(-60,58),(-80,66)]])
    tree('fork-tree',176,318,[
        [(0,0),(-19,-2),(-37,-21),(-57,-17),(-72,-31),(-96,-33)],
        [(0,0),(-11,-13),(-12,-37),(-31,-57),(-36,-79),(-49,-92)],
        [(0,0),(18,-13),(34,-12),(52,-36),(55,-60),(75,-81)],
        [(0,0),(14,14),(40,18),(58,38),(76,43),(90,60)],
        [(0,0),(-7,22),(-21,40),(-21,66),(-38,78),(-42,95)]])
    tree('crooked-tree',144,289,[
        [(0,0),(-19,-14),(-25,-38),(-47,-54),(-50,-79),(-72,-91)],
        [(0,0),(19,-8),(32,-29),(58,-31),(70,-55),(85,-62)],
        [(0,0),(12,23),(36,33),(43,59),(70,74),(78,91)],
        [(0,0),(-24,6),(-39,27),(-63,27),(-81,52),(-98,54)]])
    # Long hooked leaders and a second, lower tier of spreading limbs.
    tree('giant-tree',256,751,[
        [(0,0),(-18,-3),(-39,-19),(-61,-17),(-78,-32),(-93,-29),(-111,-39)],
        [(0,0),(10,18),(31,29),(36,51),(55,68),(74,69),(91,86)],
        [(0,0),(-18,10),(-38,9),(-55,25),(-75,24),(-94,40),(-111,41)],
        [(0,0),(21,-7),(38,-24),(63,-23),(74,-38),(95,-43),(103,-62)],
        [(0,0),(-9,-21),(-30,-34),(-32,-56),(-53,-69),(-60,-89),(-78,-95)],
        [(0,0),(21,7),(42,4),(61,18),(80,14),(94,26),(111,21)],
        [(0,0),(-6,22),(-25,36),(-34,62),(-58,72),(-68,91),(-87,97)],
        [(0,0),(8,-23),(3,-44),(18,-62),(12,-83),(21,-98),(19,-111)],
        [(0,0),(-9,17),(-2,36),(-12,56),(-7,76),(-20,95),(-17,111)]])
    tree('colossal-tree',512,2107,[
        [(0,0),(-21,-4),(-37,-18),(-54,-19),(-71,-33),(-89,-28),(-100,-38),(-111,-39)],
        [(0,0),(8,17),(28,32),(29,53),(42,64),(62,67),(68,84),(83,92)],
        [(0,0),(-20,8),(-41,3),(-54,13),(-74,10),(-86,19),(-104,18),(-111,27)],
        [(0,0),(19,-6),(29,-24),(52,-36),(58,-53),(78,-61),(80,-78),(98,-89)],
        [(0,0),(-8,-19),(-27,-30),(-30,-48),(-48,-61),(-51,-78),(-70,-93),(-75,-105)],
        [(0,0),(19,9),(36,4),(58,12),(71,28),(89,29),(97,46),(110,52)],
        [(0,0),(-17,16),(-26,37),(-43,42),(-56,60),(-76,60),(-87,75),(-100,77)],
        [(0,0),(10,-14),(7,-34),(21,-47),(18,-66),(32,-79),(29,-96),(39,-111)],
        [(0,0),(-5,22),(4,37),(-8,56),(-4,74),(-18,87),(-16,101),(-26,111)],
        [(0,0),(22,-9),(42,-8),(59,-21),(76,-17),(90,-27),(102,-21),(111,-23)],
        [(0,0),(-12,-15),(-8,-29),(-15,-51),(-9,-68),(-19,-85),(-14,-99),(-19,-110)]])
    # Each shell curls around the nucleus. Its pivot is the center of the hollow.
    for key,palette in [('ember',('581c32','b83e24','ff792b','ffb649','fff1ac')),
                        ('azure',('17264d','264bbe','218bff','49d9ff','d9fcff'))]:
        d,m,h,l,w=palette
        shell=poly(d,-29,7,-31,-7,-24,-21,-10,-29,7,-30,21,-21,27,-9,20,-16,9,-17,1,-12,-2,0,-12,11,-22,14)
        shell+=poly(m,-27,6,-29,-6,-22,-20,-8,-27,7,-28,19,-20,12,-20,0,-15,-5,0,-16,10,-22,11)
        shell+=poly(h,-24,7,-26,-7,-19,-20,-6,-25,8,-26,13,-22,-3,-17,-9,-2,-17,7)
        shell+=poly(l,-23,1,-23,-9,-16,-19,-2,-23,5,-22,-8,-17,-13,-6)
        shell+=poly(w,-20,-7,-17,-15,-8,-20,-12,-15)
        shell+=poly(d,-25,9,-17,3,-12,-5,-14,3,-21,11)
        save('astral-colossal-tree-'+key,36,shell,80)
    heart=poly(ink,-13,-5,-6,-13,5,-14,13,-6,14,5,5,13,-6,12,-14,5)
    heart+=poly('ff7326',-11,2,-9,-7,0,-11,9,-6,3,-5,-3,2,-4,8)
    heart+=poly('ffda83',-9,0,-6,-7,1,-8,-5,-3)
    heart+=poly('238fff',-3,10,3,3,5,-4,10,-5,11,4,5,10)
    heart+=poly('98fbff',1,8,5,2,7,-3,8,3)
    save('astral-colossal-tree-heart',16,heart,32)
