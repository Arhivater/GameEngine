package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import static GamePackage.Landscape.TILE;

// Compare the painted surface with navigation and the minimap.
class SurfaceProbe {
    private static BufferedImage paint(Landscape ground, Mission m, int x, int y, int width) throws Exception {
        var image = new BufferedImage(width * TILE, TILE, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(image);
        try {
            g.translate(-x * TILE, -y * TILE);
            g.setClip(x * TILE, y * TILE, image.getWidth(), image.getHeight());
            // The first pass may show the minimap while the terrain is being painted.
            ground.draw(g, m);
            for (int i = 0; i < 500 && !ground.ready(); i++) {
                Thread.sleep(10);
            }
            if (!ground.ready()) {
                throw new IllegalStateException("Terrain timeout");
            }
            ground.draw(g, m);
            if (!ground.ready()) {
                throw new IllegalStateException("Missing terrain chunk");
            }
            return image;
        } finally {
            g.dispose();
        }
    }

    private static void check(Mission m, Landscape ground, int x, int y, boolean wet) {
        Map map = m.GameMap;
        assert map.water[x][y] == wet;
        assert map.free(x, y) == !wet;
        assert map.allowsCargo(1, x, y) == !wet;
        var worker = new GameEntity(GamePrototype.Worker, map, m.TheHuman, x - 1, y, 0, true);
        assert map.canStep(worker, x - 1, y, 0) == !wet;
        worker.transport = 1;
        assert map.canStep(worker, x - 1, y, 0) == !wet;
        int pixel = ground.chart.getRGB(x * 3 + 1, y * 3 + 1);
        assert ((pixel & 0xffffff) == 0x427896) == wet;
    }

    private static int compare(int size, BufferedImage sheet, int row) throws Exception {
        String source = new MapEditor(size, 1627).copy().terrain().source();
        Mission before = Skirmish.withTerrain(size, 1627, 0, 2, TerrainLayout.parse(source));
        int river = before.layout == null ? Crossing.RIVER : before.layout.mid - 1;
        String edits = "\nsurface 1 1 bridge\nsurface 1 1 water\nsurface " + river + " 1 bridge\nsurface " + (river + 1) + " 1 bridge\n";
        edits += "surface " + river + " 3 bridge\nsurface " + river + " 3 floor\n";
        Mission after = Skirmish.withTerrain(size, 1627, 0, 2, TerrainLayout.parse(source + edits));
        Mission loaded = SaveGame.decode(SaveGame.encode(after));
        var restored = new Landscape(loaded);
        var original = new Landscape(before);
        var edited = new Landscape(after);
        int unchanged = 0;
        var g = Art.brush(sheet);
        try {
            for (Mission m : new Mission[]{after, loaded}) {
                assert !m.terrain().bridge(1, 1);
                assert !m.terrain().bridge(river, 3);
                assert m.terrain().bridge(river, 1) && m.terrain().bridge(river + 1, 1);
            }
            check(before, original, river, 3, true);
            check(after, edited, river, 3, false);
            var dry = paint(edited, after, river, 3, 1);
            var wet = paint(original, before, river, 3, 1);
            assert ContactSheet.hash(dry) != ContactSheet.hash(wet) : "River still covers the dry cell";
            var neighbor = paint(original, before, river + 1, 3, 1);
            assert ContactSheet.hash(neighbor) == ContactSheet.hash(paint(edited, after, river + 1, 3, 1))
                    : "Dry brush changed the other half of the river";
            for (int x : new int[]{1, river}) {
                boolean bridge = x == river;
                int width = bridge ? 2 : 1;
                for (int i = x; i < x + width; i++) {
                    check(before, original, i, 1, bridge);
                    check(after, edited, i, 1, !bridge);
                }
                var a = paint(original, before, x, 1, width);
                var b = paint(edited, after, x, 1, width);
                var c = paint(restored, loaded, x, 1, width);
                assert Arrays.equals(b.getRGB(0, 0, width * TILE, TILE, null, 0, width * TILE),
                        c.getRGB(0, 0, width * TILE, TILE, null, 0, width * TILE)) : "Reload changed surface";
                int y = row++ * 76;
                String label = size + (bridge ? "  bridge" : "  water");
                Art.text(g, label, 10, y + 40, 15, Art.PAPER, false, false);
                g.drawImage(a, 130, y + 8, null);
                g.drawImage(b, 280, y + 8, null);
                for (int i = 0; i < width; i++) {
                    int u = i * TILE;
                    boolean same = Arrays.equals(a.getRGB(u, 0, TILE, TILE, null, 0, TILE),
                            b.getRGB(u, 0, TILE, TILE, null, 0, TILE));
                    if (same) {
                        unchanged++;
                    }
                    System.out.printf("%s (%d,1) navigation and minimap OK, painted tile %s%n",
                            label, x + i, same ? "UNCHANGED" : "changed");
                }
            }
        } finally {
            g.dispose();
            restored.close();
            original.close();
            edited.close();
        }
        return unchanged;
    }

    public static void main(String[] args) throws Exception {
        if (!SurfaceProbe.class.desiredAssertionStatus()) {
            throw new IllegalStateException("Run with -ea");
        }
        var sheet = new BufferedImage(410, 304, BufferedImage.TYPE_INT_RGB);
        int unchanged = compare(80, sheet, 0) + compare(128, sheet, 2);
        ImageIO.write(sheet, "png", new File("build/surface-before-after.png"));
        assert unchanged == 0 : "Unchanged terrain cells after edits: " + unchanged + "/6";
        System.out.println("OK • water and bridge edits, six cells, including chunk boundary and reload");
    }
}
