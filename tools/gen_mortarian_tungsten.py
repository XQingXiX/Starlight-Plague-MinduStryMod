"""Six 32 px wolframite outcrops with blue steel faces and astral inclusions."""
from gen_block_sprites import save, poly

def ore(x,y,s,angle,kind):
    # Tabular crystals, deep purple host rock and a broken silver bevel.
    art=poly('31283f',-8,0,-4,-7,3,-8,8,-4,8,2,3,8,-5,7,-8,4)
    art+=poly('47405c',-7,0,-3,-5,6,-4,7,3,2,7,-5,6)
    art+=poly('536578',-7,-1,-3,-6,3,-7,7,-4,6,2,2,6,-5,5,-7,3)
    art+=poly('768a9a',-7,-1,-3,-6,3,-7,7,-4,5,0,1,3,-5,2)
    art+=poly('9fb8c7',-7,-1,-3,-6,3,-7,7,-4,1,-2,-3,1,-6,0)
    art+=poly('d6e3e6',-6,-2,-3,-6,3,-7,0,-5,-3,-4)
    art+=poly('65798e',-5,2,1,3,5,0,2,5,-4,4)
    if kind!=0:
        art+=poly('394058',-4,5,-1,0,3,-2,6,-5,4,-1,1,1)
        art+=poly('238b9c',-3,4,-1,0,3,-2,1,1)
        art+=poly('63e3db',-2,2,-1,0,1,0)
        if kind==2:
            art+=poly('b34d52',1,-1,4,-4,6,-3,5,0,2,1)
            art+=poly('ff9657',2,-1,4,-4,5,-2,4,0)
            art+=poly('ffe29c',3,-2,4,-3,4,-1)
    return f'<g transform="translate({x} {y}) rotate({angle}) scale({s})">{art}</g>'

layouts=[
    [(-9,-8,.69,-15,0),(9,8,.63,-7,1),(-5,7,.96,-18,2),(7,-6,.95,-8,0)],
    [(7,-9,.65,19,1),(-9,8,.62,-18,0),(6,5,1.04,16,2),(-6,-5,.95,7,0)],
    [(-10,-9,.54,0,0),(-6,7,.83,12,1),(9,-7,.72,4,0),(6,8,.65,26,0),(-2,-3,1.02,-15,2)],
    [(0,-10,.58,15,1),(-8,5,.84,-12,0),(5,8,.81,-8,1),(6,-3,1.07,-22,0)],
    [(-8,9,.62,18,2),(9,-8,.65,4,0),(-6,-5,1.02,21,1),(6,5,.96,8,0)],
    [(-9,-6,.71,-9,0),(0,10,.53,10,0),(9,4,.72,0,1),(-5,4,.88,-20,0),(4,-7,.93,-12,2)]
]
for i,layout in enumerate(layouts,1):
    save('ore-mortarian-tungsten'+str(i),16,''.join(ore(*piece) for piece in layout),32)
