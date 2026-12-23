"""One-tile groundwater extractor. The stock SolidPump renderer spins the impeller."""
from gen_block_sprites import box,poly,ring,repeat,save,K,D,S,M,L,H,C,I,Y,B,W
base=box(S,-16,-16,32,32)+poly(L,-16,-16,16,-16,-16,16)
base+=ring(M,15)+ring(D,12)+ring('2a415e',10)+ring('356486',8)
base+=repeat(box(S,-5,-16,10,5)+box(M,-4,-16,8,4)+box(C,-3,-15,6,2))
base+=poly(H,-15,-15,-6,-15,-15,-6)+poly(M,15,15,6,15,15,6)
base+=poly(H,-15,7,-11,11,-15,15)+poly(M,-11,11,-7,15,-15,15)
base+=poly(H,7,-15,15,-15,11,-11)+poly(M,11,-11,15,-15,15,-7)
blades=repeat(poly(B,-1,-3,3,-8,7,-5,3,0)+poly(I,-1,-3,2,-8,5,-6,2,-2))
top=ring(D,4)+ring(Y,3)+poly('d39349',-2,2,2,-2,2,1,1,2)
for suffix,art in [('',base),('-liquid',ring(W,9)),('-rotator',blades),('-top',top)]:
    save('star-extractor'+suffix,16,art,32)
