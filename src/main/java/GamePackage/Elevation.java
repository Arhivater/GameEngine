package GamePackage;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import static GamePackage.Art.*;

final class Elevation {
    private static final int LOW_X = 39, LOW_Y = 61, HIGH_X = 54, HIGH_Y = 74;
    private static final int TILE = Landscape.TILE;
    private final Map map;
    private final List<Ramp> ramps = new ArrayList<>();
    private final byte[][] rampTile;

    private record Ramp(String id, int x, int y, int dx, int dy, int width, boolean cargo) {}

    Elevation(Map map) {
        this.map = map;
        rampTile = new byte[map.width][map.height];
    }

    static void build(Map map) {
        Elevation terrain = new Elevation(map);
        map.elevation = terrain;
        for (int x = LOW_X; x <= HIGH_X; x++)
            for (int y = LOW_Y; y <= HIGH_Y; y++) {
                map.floor[x][y] = Map.FLOOR;
                map.altitude[x][y] = 0;
            }
        terrain.terrace(45, 63, 52, 70, 1);
        terrain.terrace(47, 65, 51, 68, 2);
        terrain.connect(new Ramp("west-foot-1", 44, 66, 1, 0, 1, false));
        terrain.connect(new Ramp("west-foot-2", 46, 66, 1, 0, 1, false));
        terrain.connect(new Ramp("south-haul-1", 49, 71, 0, -1, 2, true));
        terrain.connect(new Ramp("south-haul-2", 49, 69, 0, -1, 2, true));
    }

    private void terrace(int x, int y, int u, int v, int height) {
        for (int i = x; i <= u; i++)
            for (int j = y; j <= v; j++)
                map.altitude[i][j] = (byte)height;
    }

    private void connect(Ramp ramp) {
        for (int i = 0; i < ramp.width; i++) {
            int x = ramp.x + Math.abs(ramp.dy) * i, y = ramp.y + Math.abs(ramp.dx) * i;
            int u = x + ramp.dx, v = y + ramp.dy;
            if (map.altitude[u][v] != map.altitude[x][y] + 1)
                throw new IllegalArgumentException(ramp.id);
            rampTile[x][y] = rampTile[u][v] = (byte)(ramp.cargo ? 2 : 1);
        }
        ramps.add(ramp);
    }

    private boolean manages(int x, int y) {
        return x >= LOW_X && x <= HIGH_X && y >= LOW_Y && y <= HIGH_Y;
    }

    private Ramp link(int x, int y, int u, int v) {
        for (Ramp ramp : ramps)
            for (int i = 0; i < ramp.width; i++) {
                int a = ramp.x + Math.abs(ramp.dy) * i, b = ramp.y + Math.abs(ramp.dx) * i;
                int c = a + ramp.dx, d = b + ramp.dy;
                if (x == a && y == b && u == c && v == d || x == c && y == d && u == a && v == b)
                    return ramp;
            }
        return null;
    }

    boolean allows(int transport, int x, int y, int u, int v) {
        int delta = Math.abs(map.altitude[x][y] - map.altitude[u][v]);
        if (delta == 0) return true;
        if (!manages(x, y) && !manages(u, v)) return delta <= 1;
        if (delta != 1) return false;
        Ramp ramp = link(x, y, u, v);
        return ramp != null && (ramp.cargo || transport == 0);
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
            if (height > origin && height > map.altitude[a][b] && link(a, b, p, q) == null)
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
                    && map.altitude[a][b] != map.altitude[p][q] && link(a, b, p, q) == null)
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
        for (int x = LOW_X; x <= HIGH_X; x++)
            for (int y = LOW_Y; y <= HIGH_Y; y++) {
                if (!map.known(0, x, y)) continue;
                int a = x * TILE, b = y * TILE, height = map.altitude[x][y];
                if (height > 0) box(g, height == 1 ? 0x7d81704b : 0xa39d8758, a, b, TILE, TILE);
                for (int i = 0; i < 8; i += 2) {
                    int u = x + Map.dx[i], v = y + Map.dy[i];
                    if (!map.inside(u, v) || !map.known(0, u, v) || height <= map.altitude[u][v]
                            || link(x, y, u, v) != null) continue;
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
