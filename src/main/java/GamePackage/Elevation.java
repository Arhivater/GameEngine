package GamePackage;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import static GamePackage.Art.*;

final class Elevation {
    private static final int TILE = Landscape.TILE;
    private final Map map;
    final TerrainLayout layout;
    private final byte[][] rampTile, heights;
    private final boolean[][] owned;
    private final byte[] edges;

    private Elevation(Map map, TerrainLayout layout) {
        this.map = map;
        this.layout = layout;
        rampTile = new byte[map.width][map.height];
        heights = new byte[map.width][];
        owned = new boolean[map.width][map.height];
        edges = new byte[map.width * map.height * 4];
        for (int x = 0; x < map.width; x++)
            heights[x] = map.altitude[x].clone();
    }

    static void attach(Map map, TerrainLayout layout) {
        if (layout == null) return;
        if (map.depth != 0) throw new IllegalArgumentException("Рельеф применяется только к поверхности.");
        Elevation terrain = new Elevation(map, layout);
        if (layout == TerrainLayout.AUTO) {
            terrain.automatic();
        } else {
            for (TerrainLayout.Area area : layout.areas) terrain.terrace(area);
            for (TerrainLayout.Ramp ramp : layout.ramps) terrain.connect(ramp);
            for (int x = 0; x < map.width; x++)
                for (int y = 0; y < map.height; y++)
                    if (terrain.owned[x][y]) {
                        map.altitude[x][y] = terrain.heights[x][y];
                        if (map.floor[x][y] == Map.STEEP) map.floor[x][y] = Map.FLOOR;
                    }
        }
        map.elevation = terrain;
    }

    private void terrace(TerrainLayout.Area area) {
        if (!map.inside(area.x(), area.y()) || !map.inside(area.u(), area.v()))
            throw new IllegalArgumentException("Область рельефа выходит за границы карты.");
        for (int x = area.x(); x <= area.u(); x++)
            for (int y = area.y(); y <= area.v(); y++) {
                if (map.water[x][y]) continue;
                owned[x][y] = true;
                heights[x][y] = (byte)area.height();
            }
    }

    private void connect(TerrainLayout.Ramp ramp) {
        for (int i = 0; i < ramp.width(); i++) {
            int x = ramp.x() + Math.abs(ramp.dy()) * i, y = ramp.y() + Math.abs(ramp.dx()) * i;
            int u = x + ramp.dx(), v = y + ramp.dy();
            int direction = direction(x, y, u, v);
            if (!manages(x, y) || !manages(u, v) || heights[u][v] != heights[x][y] + 1 || direction < 0
                    || edge(x, y, u, v) != 0 || ramp.cargo() && (!cargoSurface(x, y) || !cargoSurface(u, v)))
                throw new IllegalArgumentException("Неверный подъём " + ramp.id() + " (" + x + "," + y + ").");
            link(x, y, u, v, direction, (byte)(ramp.cargo() ? 2 : 1));
        }
    }

    private boolean manages(int x, int y) {
        return map.inside(x, y) && owned[x][y];
    }

    private static int direction(int x, int y, int u, int v) {
        if (x == u && y != v && Math.abs(y - v) == 1) return v < y ? 1 : 3;
        if (y == v && Math.abs(x - u) == 1) return u > x ? 0 : 2;
        return -1;
    }

    private int edge(int x, int y, int u, int v) {
        int direction = direction(x, y, u, v);
        return direction < 0 || !map.inside(x, y) || !map.inside(u, v) ? 0
                : edges[map.index(x, y) * 4 + direction];
    }

    private void link(int x, int y, int u, int v, int direction, byte profile) {
        edges[map.index(x, y) * 4 + direction] = profile;
        edges[map.index(u, v) * 4 + (direction + 2) % 4] = profile;
        rampTile[x][y] = (byte)Math.max(rampTile[x][y], profile);
        rampTile[u][v] = (byte)Math.max(rampTile[u][v], profile);
    }

    private boolean land(int x, int y) {
        return map.inside(x, y) && !map.water[x][y] && !map.wall(x, y);
    }

    private boolean cargoSurface(int x, int y) {
        if (!land(x, y)) return false;
        int f = map.floor[x][y];
        return f != Map.FORD && f != Map.NARROW && f != Map.LOOSE
                && (f != Map.STEEP || layout != TerrainLayout.AUTO && manages(x, y));
    }

    private boolean bankPair(int x, int y, int u, int v, int a, int b, int c, int d) {
        return cargoSurface(x, y) && cargoSurface(u, v) && cargoSurface(a, b) && cargoSurface(c, d)
                && heights[x][y] == heights[a][b] && heights[u][v] == heights[c][d];
    }

    private void automatic() {
        for (int x = 0; x < map.width; x++)
            for (int y = 0; y < map.height; y++)
                owned[x][y] = land(x, y);
        for (int x = 0; x < map.width; x++)
            for (int y = 0; y < map.height; y++) {
                if (!manages(x, y)) continue;
                for (int direction = 0; direction < 4; direction++) {
                    int dx = Map.dx[direction * 2], dy = Map.dy[direction * 2];
                    int u = x + dx, v = y + dy;
                    if (!manages(u, v) || heights[u][v] != heights[x][y] + 1) continue;
                    boolean cargo = bankPair(x, y, u, v, x - dy, y + dx, u - dy, v + dx)
                            || bankPair(x, y, u, v, x + dy, y - dx, u + dy, v - dx);
                    link(x, y, u, v, direction, (byte)(cargo ? 2 : 1));
                }
            }
    }

    boolean allows(int transport, int x, int y, int u, int v) {
        int delta = Math.abs(map.altitude[x][y] - map.altitude[u][v]);
        if (delta == 0) return true;
        if (!manages(x, y) && !manages(u, v)) return delta <= 1;
        if (delta != 1) return false;
        int profile = edge(x, y, u, v);
        return profile == 2 || profile == 1 && transport == 0;
    }

    boolean slope(int x, int y) {
        return map.inside(x, y) && rampTile[x][y] != 0;
    }

    boolean levelGround(int x, int y) {
        return manages(x, y);
    }

    // A lower observer cannot discover a plateau through its cliff face.
    boolean observes(GameEntity e, int x, int y, int u, int v) {
        if (e.origin.air || !manages(u, v)) return true;
        int n = Math.max(Math.abs(x - u), Math.abs(y - v));
        int a = x, b = y, origin = map.altitude[x][y], target = map.altitude[u][v];
        for (int i = 1; i <= n; i++) {
            int p = x + Math.round((u - x) * i / (float)n);
            int q = y + Math.round((v - y) * i / (float)n);
            int height = map.altitude[p][q];
            if (height > Math.max(origin, target)) return false;
            if (height > origin && height > map.altitude[a][b] && edge(a, b, p, q) == 0)
                return false;
            a = p;
            b = q;
        }
        return true;
    }

    // Shared vision does not make an arrow pass through a cliff.
    boolean fireLine(GameEntity e, GameEntity target) {
        if (e.origin.air || target.origin.air || !manages(e.x, e.y) && !manages(target.x, target.y)) return true;
        int x = e.x, y = e.y, u = target.x, v = target.y;
        int n = Math.max(Math.abs(x - u), Math.abs(y - v));
        int a = x, b = y;
        for (int i = 1; i <= n; i++) {
            int p = x + Math.round((u - x) * i / (float)n);
            int q = y + Math.round((v - y) * i / (float)n);
            double ray = map.altitude[x][y] + 0.65
                    + (map.altitude[u][v] - map.altitude[x][y]) * (i - 0.5) / n;
            if (ray < Math.max(map.altitude[p][q], map.altitude[a][b])
                    && map.altitude[a][b] != map.altitude[p][q] && edge(a, b, p, q) == 0)
                return false;
            if (i < n && map.altitude[p][q] > ray) return false;
            a = p;
            b = q;
        }
        return true;
    }

    int rise(GameEntity e) {
        if (!map.inside(e.x, e.y) || !manages(e.x, e.y)) return 0;
        double height = map.altitude[e.x][e.y];
        if (e.motion == GameEntity.Motion.WALK && e.duration > 0) {
            int x = e.x - Map.dx[e.movedir], y = e.y - Map.dy[e.movedir];
            if (map.inside(x, y)) height += (map.altitude[x][y] - height) * e.cadre / e.duration;
        }
        return (int)Math.round(height * 8);
    }

    void draw(Graphics2D g) {
        Rectangle clip = g.getClipBounds();
        int aX = clip == null ? 0 : Math.max(0, Math.floorDiv(clip.x, TILE));
        int aY = clip == null ? 0 : Math.max(0, Math.floorDiv(clip.y, TILE));
        int bX = clip == null ? map.width : Math.min(map.width, Math.floorDiv(clip.x + clip.width, TILE) + 1);
        int bY = clip == null ? map.height : Math.min(map.height, Math.floorDiv(clip.y + clip.height, TILE) + 1);
        for (int x = aX; x < bX; x++)
            for (int y = aY; y < bY; y++) {
                if (!manages(x, y) || !map.known(0, x, y)) continue;
                int a = x * TILE, b = y * TILE, height = map.altitude[x][y];
                if (height > 0) box(g, height == 1 ? 0x7d81704b : 0xa39d8758, a, b, TILE, TILE);
                for (int i = 0; i < 8; i += 2) {
                    int u = x + Map.dx[i], v = y + Map.dy[i];
                    if (!map.inside(u, v) || !map.known(0, u, v) || height <= map.altitude[u][v]
                            || edge(x, y, u, v) != 0) continue;
                    if (i == 0) box(g, 0xd951392b, a + TILE - 8, b, 8, TILE);
                    if (i == 2) box(g, 0xd951392b, a, b, TILE, 8);
                    if (i == 4) box(g, 0xd951392b, a, b, 8, TILE);
                    if (i == 6) box(g, 0xd951392b, a, b + TILE - 8, TILE, 8);
                }
                if (slope(x, y)) {
                    int color = rampTile[x][y] == 2 ? 0xb9c59e68 : 0xa5ccaf78;
                    box(g, color, a + 8, b + 8, TILE - 16, TILE - 16);
                    for (int k = 17; k <= 43; k += 13)
                        line(g, 0x9b78624a, 2, a + 13, b + k, a + 47, b + k);
                }
            }
    }
}
