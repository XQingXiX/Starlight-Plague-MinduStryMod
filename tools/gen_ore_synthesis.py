"""Editable 96px ore furnaces. Compose the same parked parts for the build menu."""
from pathlib import Path
svg = Path(__file__).resolve().parents[1]/'svg'

def path(c,d):
    return f'<path fill="#{c}" d="{d}"/>\n'

def repeat(n,parts):
    return ''.join(f'<g transform="rotate({360*i/n:g})">\n{parts}</g>\n' for i in range(n))

def save(name,body):
    (svg/(name+'.svg')).write_text('<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="-32 -32 64 64">\n'+body+'</svg>\n')

D,K,S,M,L,H='343444 494b5a 696c7d 9296a5 b2bcc6 d3dce2'.split()
base=path(S,'M-32-32H32V32H-32Z')+path(M,'M-32-32H32V32L25 25H-25V-25Z')+path(L,'M-32-32H32V32L28 28V-28H-28Z')
# Refractory collar, exhaust slots and pink ceramic feeder blocks.
bed=base+path(K,'M-11-27H11L27-11V11L11 27H-11L-27 11V-11Z')
bed+=repeat(4,
 path(L,'M-29-29H-13L-29-13Z')+path(M,'M-29-29L-21-21L-29-13Z')+
 path(K,'M-26-26H-19L-26-19Z')+
 path('996175','M-9-32H9V-25L5-20H-5L-9-25Z')+
 path('d08a91','M-7-32H7V-27L4-24H-4L-7-27Z')+
 path('ffe0a7','M-4-30H4V-27H-4Z')+
 path(M,'M-23-12L-12-23H-8L-8-19L-19-8H-23Z')+
 path(L,'M-23-12L-12-23H-8L-21-10Z')+
 path('ad706c','M-8-20H8L20-8H17L7-17H-8Z'))
bed+=path(D,'M-7-18H7L18-7V7L7 18H-7L-18 7V-7Z')
bed+=path('743f56','M-5-13H5L13-5V5L5 13H-5L-13 5V-5Z')
rotor=repeat(3,path(S,'M-6-15L0-17L6-15L8-11L4-7H-2L-2-10L-7-12Z')+
 path(L,'M-6-15L0-17L6-15L3-11H-2L-7-13Z')+
 path('f3b07a','M-2-10H5L3-7H-2Z'))
save('slag-synthesizer-bed',bed)
save('slag-synthesizer-tool',rotor)
save('slag-synthesizer',bed+rotor)
# Diagonal guide rails flank an empty compression chamber. Axial ports supply the cooling loops.
bed=base+path(K,'M-14-29H14L29-14V14L14 29H-14L-29 14V-14Z')
bed+=repeat(4,
 path(S,'M-31-31H-19L-7-19L-19-7L-31-19Z')+
 path(D,'M-28-28H-20L-6-14L-14-6L-28-20Z')+
 path(M,'M-27-24L-23-28L-9-14L-13-10Z')+
 path('428baf','M-26-24L-24-26L-12-14L-14-12Z')+
 path(L,'M-14-30H14L9-25H-9Z')+
 path(M,'M-14-30L-9-25H9L14-30V-26L6-18H-6L-14-26Z')+
 path(S,'M-9-25H9L6-22H-6Z')+
 path(K,'M-5-32H5V-25L2-22H-2L-5-25Z')+
 path('6fe1e7','M-3-30H3V-26H-3Z')+
 path('418eaa','M-7-18H7L4-15H-4Z'))
bed+=path(D,'M-6-14H6L14-6V6L6 14H-6L-14 6V-6Z')
jaw=path(S,'M-23-16L-16-23L-6-13V-8L-8-6H-13Z')+path(L,'M-23-17L-17-23L-7-13L-13-7Z')+path(M,'M-23-17L-20-20L-10-10L-13-7Z')+path(K,'M-19-15L-15-19L-12-16L-16-12Z')+path('ffd780','M-18-15L-15-18L-13-16L-16-13Z')+path('73e0ed','M-12-8L-8-12L-6-10L-10-6Z')
# The hot insert follows the same axis and travel as the moving jaw.
tip=path('ff793d','M-15-9L-9-15L-6-12V-8L-8-6H-12Z')+path('fff6b2','M-12-8L-8-12L-6-10L-10-6Z')
save('flare-synthesizer-hot',tip)
save('flare-synthesizer-bed',bed)
save('flare-synthesizer-tool',jaw)
save('flare-synthesizer',bed+repeat(4,jaw))
