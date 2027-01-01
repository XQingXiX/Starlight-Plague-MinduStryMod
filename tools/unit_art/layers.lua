-- Aseprite owns the layered documents. Only init reads the generated masks.
local p = app.params
local function file(name) return app.fs.joinPath(p.dir, name) end
local function create(stem, names)
  local first = Image{fromFile=file(names[1]..".png")}
  local s = Sprite(first.width, first.height, ColorMode.RGB)
  local palette = Palette{fromFile=file("palette.gpl")}
  s:setPalette(palette)
  for i,name in ipairs(names) do
    local layer = i == 1 and s.layers[1] or s:newLayer()
    layer.name = name
    local image = Image{fromFile=file(name..".png")}
    if layer:cel(1) then s:deleteCel(layer:cel(1)) end
    s:newCel(layer, 1, image, Point(0,0))
  end
  s:saveAs(file(stem..".aseprite"))
  s:close()
end
local function export(stem)
  local s = app.open(app.fs.joinPath(p.source, stem..".aseprite"))
  assert(#s.frames == 1 and s.colorMode == ColorMode.RGB, "Expected one RGB frame")
  local cell = nil
  for _,layer in ipairs(s.layers) do
    if layer.name == "cell" then
      assert(not cell and stem == "body", "Duplicate or misplaced cell")
      cell = layer
    end
  end
  if stem == "body" then
    assert(cell, "Missing top-level cell layer")
    for _,layer in ipairs(s.layers) do
      if layer ~= cell then layer.isVisible = false end
    end
    cell.isVisible = true
    local mask = Image(s.spec)
    mask:drawSprite(s, 1)
    mask:saveAs(file("cell.png"))
    s:close()
    s = app.open(app.fs.joinPath(p.source, stem..".aseprite"))
    for _,layer in ipairs(s.layers) do
      if layer.name == "cell" then layer.isVisible = false end
    end
  end
  local img = Image(s.spec)
  img:drawSprite(s, 1)
  img:saveAs(file(stem..".png"))
  s:close()
end
if p.mode == "init" then
  create("body", {"frame","armor","trim","cell"})
  create("weapon", {"barrel","housing","rail"})
else
  export("body")
  export("weapon")
end
