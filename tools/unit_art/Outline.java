import arc.files.Fi;
import arc.graphics.PixmapIO;
import arc.graphics.Pixmaps;
import arc.graphics.g2d.PixmapRegion;
import mindustry.graphics.Pal;

// Preview only. Mindustry adds the actual outlines when loading mod textures.
class Outline {
    public static void main(String[] paths) {
        for (int i = 0; i < paths.length; i += 2) {
            var source = PixmapIO.readPNG(new Fi(paths[i]));
            var result = Pixmaps.outline(new PixmapRegion(source), Pal.darkerMetal, 3);
            PixmapIO.writePng(new Fi(paths[i + 1]), result);
        }
    }
}
