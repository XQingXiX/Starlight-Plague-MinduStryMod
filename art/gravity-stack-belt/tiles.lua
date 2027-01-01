-- aseprite -b --script-param init=1 --script art/gravity-stack-belt/tiles.lua
-- Edit the six named layers and omit init when exporting again.
local id="gravity-stack-belt"
local path="art/"..id.."/tiles.aseprite"
local names={"icon","0","1","2","edge","stack"}
-- Half profile, nose to the right. Lower thruster is in shadow.
local function paintCart(im)
 local rows={
  "................................",
  "................................",
  "................................",
  "....###################.........",
  "...#LLLLLLLLLLLLLLLLLLM#........",
  "..#LMMMMMMMMMMMMMMMMMMMS#.......",
  "..#MMSS###########SSSMMMS#......",
  ".##MS#cccccccccccc#SSSSSS##.....",
  ".#c#S#tttttttttttt#SS###LLL#....",
  ".#t#SS############SS#SMLLLLA#...",
  ".#t#SSS#DDDDDDDDDDDD#SSMLLLAA#..",
  ".#c####DDDDDDDDDDDDDD#SSMLLAAA#.",
  "..#SML#DDDDDDDDDDDDDDD#SSMLLLL#.",
  "..#SML#DDDDDDDDDDDDDDD#SSSMLLL#.",
  "..#SSM#DDDDDDDDDDDDDDD####SSSS#.",
  "..#SSM#DDDDDDDDDDDDDDD#########."
 }
 local top={L=0xc4bfd9,M=0x918aa9,S=0x605878}
 local bottom={L=0x948eaf,M=0x736b8a,S=0x494361}
 local common={["#"]=0x201c34,D=0x38334e,c=0x388694,t=0x77e5dd,A=0xffb762}
 im:clear()
 for y=0,31 do
  local row=rows[math.min(y,31-y)+1]
  assert(#row==32,row)
  for x=0,31 do
   local k=row:sub(x+1,x+1)
   local c=common[k] or (y<16 and top or bottom)[k]
   if c then im:drawPixel(x,y,Color{r=c>>16,g=(c>>8)&255,b=c&255}) end
  end
 end
end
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
 end end
 paintCart(stack)
 for _,l in ipairs(s.layers) do l.isVisible=l.name=="icon" end
 s:saveAs(path)
 s:close()
end
local s=app.open(path)
-- Pass --script-param repaint=1 to replace just the vehicle layer.
if app.params.repaint then
 for _,l in ipairs(s.layers) do
  if l.name=="stack" then
   local cel=l:cel(1)
   local im=Image(s.spec)
   paintCart(im)
   cel.image=im
   cel.position=Point(0,0)
  end
 end
 s:saveAs(path)
end
for _,key in ipairs(names) do
 for _,l in ipairs(s.layers) do l.isVisible=l.name==key end
 local image=Image(s.spec)
 image:drawSprite(s,1)
 assert(not image:isEmpty() and image.width==32 and image.height==32,key)
 image:saveAs("sprites/"..id..(key=="icon" and "" or "-"..key)..".png")
end
s:close()
