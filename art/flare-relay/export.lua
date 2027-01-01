-- From the repository root: aseprite -b --script art/flare-relay/export.lua
local doc=app.open("art/flare-relay/relay.aseprite")
assert(doc.width==96 and doc.height==96 and #doc.frames==1)
local image=Image(doc.spec)
image:drawSprite(doc,1)
image:saveAs("sprites/flare-relay.png")
