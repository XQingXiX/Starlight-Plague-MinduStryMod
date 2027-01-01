-- Run from the repository root. Pass --script-param init=1 once to create
-- the editable layers. Subsequent exports read the .aseprite document.
local path="art/particle-field-emitter/emitter.aseprite"
local output="sprites/particle-field-emitter.png"
if app.params.init and not app.fs.isFile(path) then
 local doc=Sprite(64,64,ColorMode.RGB)
 local function layer(name,first)
  local l=first and doc.layers[1] or doc:newLayer()
  l.name=name
  if l:cel(1) then return l:cel(1).image end
  return doc:newCel(l,1,Image(doc.spec)).image
 end
 local deck=layer("Cast foundation",true)
 local ports=layer("Conduit couplers")
 local poles=layer("Field coils")
 local lens=layer("Focusing aperture")
 local function rgb(hex)
  return Color{r=hex>>16,g=hex>>8&255,b=hex&255}
 end
 local ink,deep,shadow,metal,mid,light,hi=rgb(0x292936),rgb(0x41414f),rgb(0x5d6071),rgb(0x767c8e),rgb(0x939baa),rgb(0xb1bbc5),rgb(0xd1d9de)
 local ruby,red,rose,hot=rgb(0x703048),rgb(0xb74855),rgb(0xf26463),rgb(0xffbc93)
 for x=0,63 do for y=0,63 do
  local u,v=x-31.5,y-31.5
  local a,b=math.abs(u),math.abs(v)
  local d,t=math.max(a,b),math.min(a,b)
  local se=u-v
  local c=se>0 and mid or metal
  if d>29 then c=se>0 and light or shadow end
  if d<=28 then c=deep end
  if d<25 and a+b<36 then c=ink end
  deck:drawPixel(x,y,c)
  -- Four inlet saddles let the red rails read across the foundation.
  if d>=22 and t<10 and d-t>15 then
   local bright=(a>b and u>0) or (b>a and v<0)
   c=deep
   if d>23 and t<8 then c=bright and mid or metal end
   if d>28 and t<8 then c=bright and hi or mid end
   if d>=26 and t<5 then c=shadow end
   if d>=28 and t<5 then c=deep end
   if d>=29 and t<3 then c=bright and rose or red end
   ports:drawPixel(x,y,c)
  end
  -- Short diagonally braced housings, highlights fixed to north-east.
  if t>=10 and a+b>=34 and a+b<=55 and d<=30 then
   local top=se>15
   local dim=se< -15
   local side=math.abs(a-b)
   local sum=a+b
   local col=ink
   if side<=15 and d<29 then col=dim and shadow or metal end
   if side<=12 and d<29 and sum>=36 then col=top and hi or dim and metal or light end
   if side<=10 and sum>=39 and sum<53 then col=top and mid or dim and shadow or metal end
   if side<=7 and sum>=37 and sum<50 then col=deep end
   if side<=4 and sum>=36 and sum<48 then col=ruby end
   if side<=4 and sum>=38 and sum<45 then col=red end
   if side<=4 and sum>=40 and sum<44 then col=rose end
   if side<=2 and sum>=41 and sum<44 then col=hot end
   poles:drawPixel(x,y,col)
  end
  local function oct(r) return d<=r and a+b<=math.floor(1.42*r+.5) end
  if oct(23) then
   local col=ink
   if oct(21) then col=se>12 and light or se< -12 and shadow or metal end
   if oct(18) then col=se>12 and metal or se< -12 and deep or shadow end
   if oct(16) then col=ruby end
   if oct(15) then col=red end
   if oct(14) then col=rose end
   if oct(12) then col=ink end
   if t<3 and d>=12 and d<=21 then col=deep end
   if t<2 and d>=15 and d<=19 then col=se>0 and hi or mid end
   if oct(10) then col=se>5 and deep or se< -5 and mid or shadow end
   if oct(8) then col=rgb(0x342e40) end
   if oct(6) then col=ruby end
   if oct(3) then col=hot end
   lens:drawPixel(x,y,col)
  end
 end end
 doc:saveAs(path)
 doc:close()
end
local doc=app.open(path)
local image=Image(doc.spec)
image:drawSprite(doc,1)
image:saveAs(output)
doc:close()
