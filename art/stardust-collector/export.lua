-- Run from the repository root with aseprite -b --script art/stardust-collector/export.lua
local name = "stardust-collector"
local s = app.open("art/"..name.."/collector.aseprite")
assert(s.width == 64 and s.height == 64 and #s.frames == 1 and s.colorMode == ColorMode.RGB)
-- The four slides and the cover share the bed's pivot. Only the central crystal is cropped.
local order = {"bed","nw","ne","se","sw","gem","cap","light"}
local composite = Image(s.spec)
local out = {}
assert(#s.layers == #order, "Check the layer list before exporting")
for _,key in ipairs(order) do
  local found = 0
  for _,layer in ipairs(s.layers) do
    layer.isVisible = layer.name == key
    if layer.isVisible then found=found+1 end
  end
  assert(found==1, "Expected one "..key.." layer")
  local img=Image(s.spec)
  img:drawSprite(s,1)
  assert(not img:isEmpty(), key.." is blank")
  if key~="light" then composite:drawImage(img) end
  if key=="gem" then
    for px in img:pixels() do
      assert(app.pixelColor.rgbaA(px())==0 or (px.x>=20 and px.x<44 and px.y>=20 and px.y<44),
             "Crystal exceeds its 24px opening")
    end
    img=Image(img,Rectangle(20,20,24,24))
  end
  out["-"..key]=img
end
out[""]=composite
for suffix,img in pairs(out) do img:saveAs("sprites/"..name..suffix..".png") end
s:close()
