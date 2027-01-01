-- aseprite -b --script-param init=1 --script art/gravity-stack-belt/tiles.lua
-- Edit the six named layers and omit init when exporting again.
local id="gravity-stack-belt"
local path="art/"..id.."/tiles.aseprite"
local names={"icon","0","1","2","edge","stack"}
if app.params.init and not app.fs.isFile(path) then
 local s=Sprite(32,32,ColorMode.RGB)
 local ink,base,rail,metal,light,cold,ice,warm,hot=0x211c35,0x38314e,0x50425f,0x716180,0x9992aa,0x397988,0x79e1d6,0xf57258,0xffbd7c
 local function rgb(c) return Color{r=c>>16,g=(c>>8)&255,b=c&255} end
 local function pixel(im,x,y,c) im:drawPixel(x,y,rgb(c)) end
 local function layer(k)
  local l=k==1 and s.layers[1] or s:newLayer()
  if l:cel(1) then s:deleteCel(l:cel(1)) end
  l.name=names[k]
  return s:newCel(l,1,Image(s.spec)).image
 end
 local icon,move,load,unload,edge,stack=layer(1),layer(2),layer(3),layer(4),layer(5),layer(6)
 for x=0,31 do for y=0,31 do
  local u,v=x-15.5,y-15.5
  local a,b=math.abs(u),math.abs(v)
  local deck=a+b>=27 and cold or base
  local arrow=b<8 and math.abs(u+b-2)<2.5
  pixel(move,x,y,arrow and rail or deck)
  if b<10 then pixel(icon,x,y,arrow and metal or deck) end
  pixel(load,x,y,a+b<=8 and (a+b<=4 and ice or cold) or deck)
  pixel(unload,x,y,math.max(a,b)<8 and math.abs(a-b)<3 and (a<4 and hot or metal) or deck)
  -- The engine rotates this east-facing edge onto each unconnected face.
  if x>=26 then
   local c=x==26 and ink or x>=30 and metal or rail
   if b<9 and x>=27 then c=b<5 and ice or cold end
   if b>12 and x>=27 then c=x>=30 and light or metal end
   pixel(edge,x,y,c)
   pixel(icon,y,31-x,c)
   pixel(icon,y,x,c)
  end
  local side=math.max(a,b)
  if side<14 and a+b<=22 then
   local c=ink
   if side<12 and a+b<=18 then c=rail end
   if side>=10 and a+b<=19 then c=u>v and light or metal end
   if a>=11 and b<5 then c=u>0 and hot or cold end
   if b>=11 and a<5 then c=ice end
   pixel(stack,x,y,c)
  end
 end end
 for _,l in ipairs(s.layers) do l.isVisible=l.name=="icon" end
 s:saveAs(path)
 s:close()
end
local s=app.open(path)
for _,key in ipairs(names) do
 for _,l in ipairs(s.layers) do l.isVisible=l.name==key end
 local image=Image(s.spec)
 image:drawSprite(s,1)
 assert(not image:isEmpty() and image.width==32 and image.height==32,key)
 image:saveAs("sprites/"..id..(key=="icon" and "" or "-"..key)..".png")
end
s:close()
