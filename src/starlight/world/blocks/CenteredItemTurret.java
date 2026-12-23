package starlight.world.blocks;

import arc.graphics.Pixmap;
import arc.graphics.g2d.TextureRegion;
import mindustry.graphics.MultiPacker;
import mindustry.world.blocks.defense.turrets.ItemTurret;

/** Turret heads can extend past the base and use differently padded animation layers. */
public class CenteredItemTurret extends ItemTurret{
    public CenteredItemTurret(String name){
        super(name);
        buildType = CenteredBuild::new;
    }

    public class CenteredBuild extends ItemTurretBuild{
        @Override protected void handleBullet(mindustry.gen.Bullet b,float ox,float oy,float angle){
            super.handleBullet(b,ox,oy,angle);
            TurretReach.limit(b,x,y,range());
        }
    }

    @Override public void init(){
        TurretCooling.install(this);
        super.init();
    }

    @Override
    public void createIcons(MultiPacker packer){
        packIcon(packer, name, icons());
    }

    static void packIcon(MultiPacker packer, String name, TextureRegion[] layers){
        // Match the in-world rotation pivots before fitting the complete head to the menu tile.
        int size = 0;
        for(var layer : layers) size = Math.max(size, Math.max(layer.width, layer.height));
        Pixmap head = new Pixmap(size, size);
        Pixmap base = packer.get(layers[0]).crop();
        try{
            for(int i = 1; i < layers.length; i++){
                var part = packer.get(layers[i]).crop();
                head.draw(part, (size - part.width)/2, (size - part.height)/2, true);
                part.dispose();
            }
            int left = size, top = size, right = -1, bottom = -1;
            for(int y = 0; y < size; y++) for(int x = 0; x < size; x++){
                if(head.getA(x, y) == 0) continue;
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
            }
            if(right >= left){
                int w = right - left + 1, h = bottom - top + 1;
                float scale = Math.min(1f, (base.width - 4f) / Math.max(w, h));
                int dw = Math.round(w * scale), dh = Math.round(h * scale);
                base.draw(head, left, top, w, h, (base.width-dw)/2, (base.height-dh)/2, dw, dh, true, true);
            }
            packer.add(MultiPacker.PageType.main, "block-" + name + "-full", base);
        }finally{
            base.dispose();
            head.dispose();
        }
    }
}
