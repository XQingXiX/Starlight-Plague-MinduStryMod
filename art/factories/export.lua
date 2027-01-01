-- Headless export. Keep the machine pivot at canvas center for all runtime layers.
local source=app.params.dir or "art/factories"
local dest=app.params.out or "sprites"
local outputs={}
local crops={fan=20,tray=32,die=24,injector=20,petal=40,stop=20}
local function draw(dst,img,x,y,turn,w,h)
  local iw,ih=img.width,img.height
  w,h=w or iw,h or ih
  local cx,cy=dst.width/2+(x or 0),dst.height/2+(y or 0)
  if not turn and w==iw and h==ih then
    dst:drawImage(img,Point(cx-iw/2,cy-ih/2))
    return
  end
  local tmp=Image(dst.spec)
  local a=math.rad(turn or 0)
  local co,si=math.cos(a),math.sin(a)
  for px in tmp:pixels() do
    local dx,dy=px.x+.5-cx,px.y+.5-cy
    local u=math.floor(iw*(.5+(co*dx+si*dy)/w))
    local v=math.floor(ih*(.5+(co*dy-si*dx)/h))
    if u>=0 and u<iw and v>=0 and v<ih then px(img:getPixel(u,v)) end
  end
  dst:drawImage(tmp)
end

local function export(file)
  local name=app.fs.fileTitle(file)
  local s=app.open(source.."/"..file)
  assert(s.width==s.height and s.width%32==0 and #s.frames==1 and s.colorMode==ColorMode.RGB,name)
  local p={}
  for _,layer in ipairs(s.layers) do
    local key=layer.name:match('^[%w-]+')
    local cell=layer:cel(1)
    assert(cell and not cell.image:isEmpty(),file.." empty layer "..layer.name)
    if not p[key] then p[key]=Image(s.spec) end
    p[key]:drawImage(cell.image,cell.position)
  end
  local function art(key)
    if p[key] then return p[key] end
    return Image{fromFile="sprites/"..name.."-"..key..".png"}
  end
  -- Only the local moving components have smaller canvases.
  for k,size in pairs(crops) do
    if p[k] then
      local height=k=="die" and 48 or size
      local pad=(s.width-size)//2
      assert(pad>=0)
      for px in p[k]:pixels() do
        assert(app.pixelColor.rgbaA(px())==0 or (math.abs(px.x+.5-s.width/2)<size/2 and math.abs(px.y+.5-s.width/2)<height/2),name.." "..k.." crop")
      end
      p[k]=Image(p[k],Rectangle(pad,(s.height-height)//2,size,height))
    end
  end
  local icon=Image(s.spec)
  local function place(key,...) draw(icon,art(key),...) end
  if name=="dust-separator" then
    place("base"); place("tray"); place("cover"); place("fan",-23,0,0,16,16)
    p.icon=icon
  elseif name=="water-solidifier" then
    place("bottom"); place("cover"); p.base=icon
  elseif p.bed then
    place("bed")
    if name=="lumen-spinner" then
      place("tool",-12,-2); place("tool",12,-2)
    elseif name=="hypha-loom" then
      place("tool",-24,0); place("tool",24,0)
    elseif name=="flare-synthesizer" then
      for i=0,3 do place("tool",0,0,i*90) end
    elseif name=="sap-extractor" then
      place("sap")
      place("tool",26,0); place("tool",0,-26,-90); place("tool",-26,0,180)
    elseif name=="culture-bed" then
      for i=0,3 do
        local a=i*math.pi/2
        place("petal",28*math.sin(a),-28*math.cos(a),i*90)
      end
      place("tool")
    elseif name=="purge-mixer" then
      place("tool"); place("injector",37,0); place("injector",-37,0,180)
    elseif name=="tissue-vat" then
      place("tool"); place("amber"); place("azure")
    elseif name=="lumen-grower" then
      place("dust")
      for _,v in ipairs({{"left",-86,7,17},{"right",50,8,16},{"left",159,7,18},{"right",-17,9,20},
        {"left",-158,11,23},{"right",81,11,26},{"left",-51,12,27},{"right",128,14,24},
        {"center",-118,13,29},{"center",19,15,29}}) do
        local a=math.rad(v[2])
        place(v[1],v[4]*math.sin(a)/2,-v[4]*math.cos(a)/2,v[2],v[3],v[4])
      end
      place("heart"); place("water"); place("lights")
    else
      place("tool")
    end
    if p.glass then place("glass") end
    p.base=icon
  end
  assert(p.base and p.base.width==s.width,name.." missing base")
  for k,img in pairs(p) do
    local key=name..(k=="base" and "" or "-"..k)
    assert(not img:isEmpty(),key)
    img:saveAs(dest.."/"..key..".png")
    outputs[#outputs+1]=key
  end
  s:close()
end
for _,file in ipairs(app.fs.listFiles(source)) do
  if app.fs.fileExtension(file)=="aseprite" then export(file) end
end
table.sort(outputs)
print(table.concat(outputs,"\n"))
