-- Run from the project root with aseprite -b --script art/storage/warehouse.lua
-- Add --script-param init=1 before --script to generate missing editable sources.
local function rgb(c) return Color{r=(c>>16)&255,g=(c>>8)&255,b=c&255} end
local plate={0x6e7080,0x989aa4,0xb0b9c0}
local well={0xb0b9c0,0x989aa4,0x6e7080}
local dark={0x4a4b53,0x6e7080,0x989aa4}
local ice={0x497b9a,0x73c8df,0xb8f2fa}
local gold={0xad7048,0xe7a15d,0xffdc88}
local function design(n)
 local s=Sprite(n,n,ColorMode.RGB)
 local r=n/2
 local big=n==128
 local im
 local function layer(name)
  local l=name=="shell" and s.layers[1] or s:newLayer()
  l.name=name
  if l:cel(1) then s:deleteCel(l:cel(1)) end
  im=s:newCel(l,1,Image(s.spec)).image
 end
 -- Shade clipped octagons in global screen space, including the corner locks.
 local function panel(cx,cy,w,h,k,t,p)
  for y=-h,h-1 do for x=-w,w-1 do
   local u,v=x+.5,y+.5
   local a,b=w-math.abs(u),h-math.abs(v)
   local d=(a+b-k)*.707107
   if d>=0 then
    local shade=2
    if math.min(a,b,d)<t then
     local normal
     if d<math.min(a,b) then normal=u-v
     elseif a==b then normal=u-v
     elseif a<b then normal=u else normal=-v end
     shade=normal==0 and 2 or normal>0 and 3 or 1
    end
    im:drawPixel(r+cx+x,r+cy+y,rgb(p[shade]))
   end
  end end
 end
 layer("shell")
 local rim=big and 8 or 5
 panel(0,0,r,r,0,rim,plate)
 local m=r-rim
 panel(0,0,m,m,big and 17 or 10,rim,well)
 layer("hatch")
 local slot={0x6e7080,0x6e7080,0x6e7080}
 panel(0,0,big and 49 or 22,big and 49 or 22,big and 22 or 11,0,slot)
 if big then
  panel(0,0,48,48,24,8,dark)
  panel(0,0,40,40,20,7,plate)
  panel(0,0,32,32,22,6,well)
  panel(0,0,27,27,23,6,dark)
 else
  panel(0,0,19,19,10,5,plate)
  panel(0,0,14,14,7,5,well)
 end
 layer("locks")
 for i=-1,1,2 do for j=-1,1,2 do
  if big then
   panel(i*42,j*42,13,13,6,4,plate)
   panel(i*42,j*42,7,7,4,4,dark)
  else
   panel(i*19,j*19,6,6,4,4,plate)
  end
 end end
 for i=-1,1,2 do
  if big then
   panel(i*50,0,10,18,6,4,plate)
   panel(0,i*50,18,10,6,4,plate)
   panel(i*50,0,4,10,3,4,ice)
   panel(0,i*50,10,4,3,4,ice)
  end
 end
 layer("seal")
 local z=big and 19 or 10
 panel(0,0,z,z,big and 15 or 6,big and 7 or 4,plate)
 local a=big and 10 or 5
 panel(0,0,a,a,big and 9 or 3,4,big and gold or ice)
 return s
end
for _,size in ipairs({"small","large"}) do
 local id=size.."-warehouse"
 local file="art/storage/"..id..".aseprite"
 local n=size=="small" and 64 or 128
 if app.params.init and not app.fs.isFile(file) then
  local s=design(n)
  s:saveAs(file)
  s:close()
 end
 local s=app.open(file)
 assert(s.width==n and s.height==n and #s.frames==1)
 local im=Image(s.spec)
 im:drawSprite(s,1)
 im:saveAs("sprites/"..id..".png")
 s:close()
end
