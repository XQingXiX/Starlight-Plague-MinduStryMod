"""Layered drill housings, replaceable cutters and ore-coloured hub windows."""
from gen_block_sprites import save, box, poly, turn, ring, facet, repeat

pit,seat,dark,steel,face,light,glint='30313e 424451 5c5f71 787d90 989eae b0b9c4 ccd5dd'.split()
rim=(light,'dbe3eb',light,face,'686d80','505465','686d80',face)
recess=(seat,pit,seat,dark,steel,face,steel,dark)

def draw_drill(large):
    name='flare-drill' if large else 'slag-drill'
    r=32 if large else 24
    hub=9 if large else 7
    deep,body,edge,accent=('335774 4985a6 83cfe3 f9be67' if large else
                           '60445c 935e77 cd90a0 f59863').split()
    base=box(steel,-r,-r,2*r,2*r)+poly(face,-r,-r,r,-r,r,r)
    base+=box(dark,2-r,2-r,2*r-4,2*r-4,3)
    # Texture coordinates have +Y down. Light comes from the north-east.
    corner_edges=(edge,'b0e7f2' if large else 'f4b4b4',edge,body)
    for i in range(4):
        hi,mid,lo=(glint,light,steel) if i==1 else (steel,'676a7e',seat) if i==3 else (light,face,dark)
        reach=19 if large else 14
        corner=poly(seat,0,0,reach+4,0,reach+4,5,5,reach+4,0,reach+4)
        corner+=poly(lo,0,0,reach,0,reach,6,6,reach,0,reach)
        corner+=poly(mid,0,0,reach,0,reach,3,3,reach,0,reach)
        corner+=poly(hi,0,0,reach,0,reach,2,2,2,2,reach,0,reach)
        corner+=poly(deep,2,reach-6,reach-6,2,reach-1,2,2,reach-1)
        corner+=poly(corner_edges[i],2,reach-6,reach-6,2,reach-3,2,2,reach-3)
        if large:
            corner+=box(lo,3,3,6,6,2)+box(mid,4,4,4,4,1)
        base+=turn(f'<g transform="translate({-r} {-r})">{corner}</g>',90*i)
    base+=ring(pit,r-2)+facet(r-2,r-5,rim)+facet(r-5,r-7,recess)
    w=8 if large else 6
    bracket=box(seat,-w,-r,w*2,8,2)+box(deep,1-w,1-r,w*2-2,6,1)
    bracket+=box(body,1-w,1-r,w*2-2,4,1)+box(edge,1-w,1-r,w*2-2,2)
    if large:
        bracket+=box(pit,-4,-r,8,6)+box(accent,-2,1-r,4,3)
    else:
        bracket+=box(accent,-3,3-r,6,2)
    for i in range(4):
        # Keep amber indicator brightness constant on shaded supports.
        panel=bracket if i<2 else bracket.replace('#'+body,'#'+deep).replace('#'+edge,'#'+body)
        base+=turn(panel,i*90)
    save(name,r,base)
    if large:
        tooth=poly(dark,-4,-7,-8,-17,-4,-22,4,-23,9,-20,6,-16,2,-15,3,-8)
        tooth+=poly(steel,-4,-7,-7,-16,-3,-21,4,-22,8,-20,4,-17,-1,-16,0,-8)
        tooth+=poly(face,-4,-7,-7,-16,-3,-21,1,-18,-3,-15,0,-8)
        tooth+=poly(light,-6,-17,-3,-22,4,-23,9,-20,4,-19,0,-19,-3,-15)
        tooth+=poly(edge,-3,-15,1,-18,6,-18,3,-15,0,-14,-1,-10)
        rotor=repeat(tooth,6)
    else:
        tooth=poly(dark,-6,-4,-10,-10,-5,-15,5,-16,10,-12,7,-8,1,-9,2,-4)
        tooth+=poly(steel,-6,-4,-9,-10,-4,-14,5,-15,9,-12,1,-11,-2,-8,0,-4)
        tooth+=poly(face,-6,-4,-9,-10,-5,-15,0,-13,-5,-9,-2,-5)
        tooth+=poly(light,-9,-11,-5,-15,5,-16,10,-12,4,-13,-3,-12,-6,-9)
        tooth+=poly(accent,-3,-10,0,-12,6,-12,8,-10,2,-10,-1,-8)
        rotor=repeat(tooth)
    save(name+'-rotator',r,rotor+ring(seat,hub+1))
    # Stationary translucent facets shade the moving head without duplicating
    # the rotor. The zero-opacity regions leave the side faces untouched.
    a=r-7
    sectors=facet(a,hub,('ffffff',)*8).splitlines()
    cover=''
    for sector,opacity in zip(sectors,(.07,.14,.07,0,-.17,-.31,-.17,0)):
        if opacity:
            tint='d6edff' if opacity>0 else pit
            cover+=f'<g opacity="{abs(opacity)}">'+sector.replace('ffffff',tint)+'</g>\n'
    cover+=ring(body,hub)+facet(hub,hub-2,rim)+ring(pit,hub-2)
    if large:
        cover+=repeat(box(accent,-2,-9,4,3))
    save(name+'-top',r,cover)
    save(name+'-item',r,ring('ffffff',4 if large else 3))

if __name__=='__main__':
    draw_drill(False)
    draw_drill(True)
