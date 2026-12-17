package GamePackage;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import static GamePackage.Game.*;
import static GamePackage.Landscape.TILE;

/** World stays north-up; only view coordinates and appearance change. */
final class Camera {
    private final int turn, centerX, centerY;
    private final double fraction;

    Camera(Mission m) {
        this(m,0);
    }

    Camera(Mission m, double fraction) {
        this.fraction = fraction;
        turn = m.cameraTurn;
        centerX = m.cameraX + WORLD_W / 2;
        centerY = m.cameraY + WORLD_H / 2;
    }

    static int dx(int turn, int x, int y) {
        return switch (turn & 3) {
            case 1 -> -y;
            case 2 -> -x;
            case 3 -> y;
            default -> x;
        };
    }

    static int dy(int turn, int x, int y) {
        return dx(turn, y, -x);
    }

    int facing(int direction) {
        return (direction + turn * 4) & 15;
    }

    int width(GameEntity e) {
        return ((turn & 1) == 0 ? e.width() : e.height()) * TILE;
    }

    int height(GameEntity e) {
        return ((turn & 1) == 0 ? e.height() : e.width()) * TILE;
    }

    int orientation(GameEntity e) {
        return (e.rotation + turn) & 3;
    }

    Point local(int x, int y) {
        return new Point(WORLD_W / 2 + dx(turn, x - centerX, y - centerY),
                WORLD_H / 2 + dy(turn, x - centerX, y - centerY));
    }

    Point world(Point p) {
        return unproject((int)Math.floor(p.x / ZOOM), (int)Math.floor((p.y - TOP) / GROUND_Y));
    }

    Point unproject(int u, int v) {
        int x = u - WORLD_W / 2, y = v - WORLD_H / 2;
        return new Point(centerX + dx(-turn, x, y), centerY + dy(-turn, x, y));
    }

    Rectangle bounds() {
        Point a = unproject(0, 0), b = unproject(WORLD_W, WORLD_H);
        return new Rectangle(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.abs(b.x - a.x), Math.abs(b.y - a.y));
    }

    Graphics2D ground(Graphics2D g) {
        Graphics2D world = (Graphics2D)g.create();
        world.clipRect(0, TOP, WIDTH, BOTTOM - TOP);
        world.translate(0, TOP);
        world.scale(ZOOM, GROUND_Y);
        world.translate(WORLD_W / 2, WORLD_H / 2);
        world.transform(java.awt.geom.AffineTransform.getQuadrantRotateInstance(turn));
        world.translate(-centerX, -centerY);
        return world;
    }

    Graphics2D upright(Graphics2D world, int x, int y) {
        Graphics2D g = (Graphics2D)world.create();
        g.transform(java.awt.geom.AffineTransform.getQuadrantRotateInstance(-turn, x, y));
        return g;
    }

    double walkProgress(GameEntity e) {
        return Gait.progress(e,fraction);
    }

    int actionPose(GameEntity e) {
        return Animation.actionPose(e,fraction);
    }

    int unitX(GameEntity e) {
        double offset = Gait.moving(e) ? (walkProgress(e)-1)*Map.dx[e.movedir] : 0;
        return (int)Math.round(e.centerX()*30+TILE*offset);
    }

    int unitY(GameEntity e) {
        double offset = Gait.moving(e) ? (walkProgress(e)-1)*Map.dy[e.movedir] : 0;
        return (int)Math.round(e.centerY()*30+TILE*offset);
    }

    int unitRise(GameEntity e) {
        if(e.origin.air || e.location.elevation==null || !e.location.elevation.levelGround(e.x,e.y)) return 0;
        return (int)Math.round(8*e.location.altitude[e.x][e.y]+(walkProgress(e)-1)*Gait.riseDelta(e));
    }

    int unitFacing(GameEntity e) {
        if (!e.origin.air && Gait.moving(e))
            return facing(GameEntity.direction(Map.dx[e.movedir],Map.dy[e.movedir]));
        return facing(e.shownFacing);
    }

    int foot(GameEntity e) {
        if (!e.mobile()) return local(e.centerX() * 30, e.centerY() * 30).y + height(e) / 2 - 6;
        return local(unitX(e), unitY(e)).y + 19 - unitRise(e) + (e.origin.air ? 9946 : 0);
    }

    static Rectangle clip(Graphics2D g, Map map) {
        Rectangle clip = g.getClipBounds();
        Rectangle extent = new Rectangle(0, 0, map.width * TILE, map.height * TILE);
        return clip == null ? extent : clip.intersection(extent);
    }

    static int clampOrigin(int value, int extent, int axis, int span) {
        if (extent <= span) return (extent - axis) / 2;
        return Math.clamp(value, span / 2 - axis / 2, extent - (span - span / 2) - axis / 2);
    }
}
