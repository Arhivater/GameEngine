package GamePackage;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import static GamePackage.Game.*;
import static GamePackage.Landscape.TILE;

/** World stays north-up; only view coordinates and appearance change. */
final class Camera {
    static final int STEPS = 16, QUARTER = STEPS / 4;
    static final long TURN_NANOS = 225_000_000L;
    private static final double STEP = 2 * Math.PI / STEPS;

    /** Render-only state; saves keep the destination step, never a partial turn. */
    static final class Motion {
        private int destination;
        private double from, delta, shown;
        private long started, duration;
        private boolean moving;

        double heading(int saved) {
            return moving && saved == destination ? shown : saved;
        }

        void start(int saved, int target, long now) {
            from = heading(saved);
            double forward = target - from;
            forward -= STEPS * Math.floor((forward + STEPS / 2.0) / STEPS);
            if (forward == -STEPS / 2.0) forward = STEPS / 2.0;
            delta = forward;
            shown = from;
            destination = target;
            started = now;
            duration = TURN_NANOS + (long)(Math.max(0, Math.abs(delta) - 1) * 22_000_000L);
            moving = Math.abs(delta) > 1e-8;
        }

        void advance(long now) {
            if (!moving) return;
            double t = Math.clamp((now - started) / (double)duration, 0, 1);
            // Smoothstep: no jump in position at either endpoint, even if retargeted.
            shown = from + delta * t*t*(3 - 2*t);
            if (t >= 1) moving = false;
        }
    }

    /** The wheel changes orthographic scale, not camera height or simulation state. */
    static final class Zoom {
        private static final double[] LEVELS = {.8, .9, 1, 1.12, 1.25};
        static final long NANOS = 180_000_000L;
        static final double MAX = 1.25;
        private int target = 2;
        private double shown = 1, from = 1;
        private long started;

        double scale() {
            return shown;
        }

        void step(int steps, long now) {
            advance(now);
            int next = (int)Math.clamp((long)target+steps, 0, LEVELS.length-1);
            if (next != target) {
                target = next;
                from = shown;
                started = now;
            }
        }

        void advance(long now) {
            if (shown == LEVELS[target]) return;
            double t = Math.clamp((now-started)/(double)NANOS, 0, 1);
            shown = t == 1 ? LEVELS[target] : from+(LEVELS[target]-from)*t*t*(3-2*t);
        }
    }

    /** Held-key viewport travel follows render time, never simulation speed. */
    static final class Pan {
        private static final double PIXELS_PER_SECOND = 600;
        private static final long MAX_FRAME_NANOS = 40_000_000L;
        private double remainderX, remainderY;

        void reset() {
            remainderX = 0;
            remainderY = 0;
        }

        void advance(Mission mission, int horizontal, int vertical, long nanos) {
            if ((horizontal | vertical) == 0 || nanos <= 0) {
                return;
            }
            var camera = new Camera(mission);
            // A delayed repaint should not teleport the view across the map.
            double distance = PIXELS_PER_SECOND * Math.min(nanos, MAX_FRAME_NANOS)
                    / 1_000_000_000.0 / camera.zoom();
            double angle = -camera.heading() * STEP;
            double sin = Math.sin(angle), cos = Math.cos(angle);
            double x = camera.centerX + remainderX + distance * (horizontal*cos - vertical*sin);
            double y = camera.centerY + remainderY + distance * (horizontal*sin + vertical*cos);
            int requestedX = (int)Math.round(x), requestedY = (int)Math.round(y);
            int clampedX = clampCenter(requestedX, mission.map().width*TILE);
            int clampedY = clampCenter(requestedY, mission.map().height*TILE);
            mission.cameraX = clampedX - WORLD_W/2;
            mission.cameraY = clampedY - WORLD_H/2;
            remainderX = clampedX == requestedX ? x-requestedX : 0;
            remainderY = clampedY == requestedY ? y-requestedY : 0;
        }
    }

    private final int centerX, centerY;
    private final double zoom;
    private final double fraction, heading, cos, sin;

    Camera(Mission m) {
        this(m,0);
    }

    Camera(Mission m, double fraction) {
        this.fraction = fraction;
        heading = m.cameraMotion.heading(m.cameraTurn);
        cos = clean(Math.cos(heading * STEP));
        sin = clean(Math.sin(heading * STEP));
        zoom = m.cameraZoom.scale();
        centerX = clampCenter((long)m.cameraX+WORLD_W/2, m.map().width*TILE);
        centerY = clampCenter((long)m.cameraY+WORLD_H/2, m.map().height*TILE);
    }

    private static double clean(double value) {
        return Math.abs(value) < 1e-12 ? 0 : value;
    }

    static int dx(double steps, int x, int y) {
        return (int)Math.round(Math.cos(steps * STEP) * x - Math.sin(steps * STEP) * y);
    }

    static int dy(double steps, int x, int y) {
        return dx(steps, y, -x);
    }

    double heading() { return heading; }

    int facing(int direction) {
        return Math.floorMod(direction + (int)Math.round(heading), STEPS);
    }

    /** Existing facade art uses cardinal views. The hall uses its continuous projection. */
    int width(GameEntity e) {
        return (quadrant() % 2 == 0 ? e.width() : e.height()) * TILE;
    }

    int height(GameEntity e) {
        return (quadrant() % 2 == 0 ? e.height() : e.width()) * TILE;
    }

    private int quadrant() { return (int)Math.round(heading / QUARTER) & 3; }

    int orientation(GameEntity e) {
        return (e.rotation + quadrant()) & 3;
    }

    double hallHeading(GameEntity e) {
        return e.rotation * QUARTER + heading;
    }

    int depth(GameEntity e) {
        return (int)Math.round(TILE * (Math.abs(sin) * e.width() + Math.abs(cos) * e.height()));
    }

    int centerX() { return centerX; }
    int centerY() { return centerY; }
    double zoom() { return zoom; }

    double localLeft() { return localPixelX(0); }
    double localRight() { return localPixelX(WIDTH); }
    double localTop() { return localPixelY(TOP); }
    double localBottom() { return localPixelY(BOTTOM); }
    double screenX(double local) { return ZOOM*(WORLD_W/2+(local-WORLD_W/2)*zoom); }
    double screenY(double local) { return TOP+GROUND_Y*(WORLD_H/2+(local-WORLD_H/2)*zoom); }

    private double localPixelX(double x) {
        return WORLD_W/2+(x/ZOOM-WORLD_W/2)/zoom;
    }

    private double localPixelY(double y) {
        return WORLD_H/2+((y-TOP)/GROUND_Y-WORLD_H/2)/zoom;
    }

    int spanX() { return span(localRight()-localLeft(), localBottom()-localTop()); }
    int spanY() { return span(localBottom()-localTop(), localRight()-localLeft()); }

    private int span(double axis, double cross) {
        return (int)Math.ceil(Math.abs(cos) * axis + Math.abs(sin) * cross - 1e-9);
    }

    Point local(int x, int y) {
        double u = x - centerX, v = y - centerY;
        return new Point(WORLD_W / 2 + (int)Math.round(cos*u - sin*v),
                WORLD_H / 2 + (int)Math.round(sin*u + cos*v));
    }

    Point world(Point p) {
        double x = localPixelX(p.x)-WORLD_W/2, y = localPixelY(p.y)-WORLD_H/2;
        return new Point(centerX + (int)Math.floor(cos*x + sin*y + 1e-9),
                centerY + (int)Math.floor(-sin*x + cos*y + 1e-9));
    }

    Point unproject(double u, double v) {
        double x = u - WORLD_W / 2, y = v - WORLD_H / 2;
        return new Point(centerX + (int)Math.round(cos*x + sin*y),
                centerY + (int)Math.round(-sin*x + cos*y));
    }

    Point[] corners() {
        return new Point[]{unproject(localLeft(),localTop()), unproject(localRight(),localTop()),
                unproject(localRight(),localBottom()), unproject(localLeft(),localBottom())};
    }

    Rectangle bounds() {
        Point[] corners = corners();
        var result = new Rectangle(corners[0]);
        for (int i = 1; i < corners.length; i++) result.add(corners[i]);
        // Cover subpixel rounding of the corners at oblique angles.
        if (cos != 0 && sin != 0) result.grow(1,1);
        return result;
    }

    Graphics2D ground(Graphics2D g) {
        Graphics2D world = (Graphics2D)g.create();
        world.clipRect(0, TOP, WIDTH, BOTTOM - TOP);
        world.translate(0, TOP);
        world.scale(ZOOM, GROUND_Y);
        world.translate(WORLD_W / 2, WORLD_H / 2);
        world.scale(zoom,zoom);
        // Keep exact coefficients at the cardinal views as well.
        world.transform(new AffineTransform(cos, sin, -sin, cos, 0, 0));
        world.translate(-centerX, -centerY);
        return world;
    }

    Graphics2D upright(Graphics2D world, int x, int y) {
        Graphics2D g = (Graphics2D)world.create();
        g.translate(x, y);
        g.transform(new AffineTransform(cos, -sin, sin, cos, 0, 0));
        g.translate(-x, -y);
        return g;
    }

    double walkProgress(GameEntity e) {
        return Gait.progress(e,fraction);
    }

    double tickFraction() {
        return fraction;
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
        if (Gait.moving(e))
            return facing(GameEntity.direction(Map.dx[e.movedir],Map.dy[e.movedir]));
        return facing(e.shownFacing);
    }

    int foot(GameEntity e) {
        if (!e.mobile()) return local(e.centerX() * 30, e.centerY() * 30).y + depth(e) / 2 - 6;
        return local(unitX(e), unitY(e)).y + 19 - unitRise(e) + (e.origin.air ? 9946 : 0);
    }

    static Rectangle clip(Graphics2D g, Map map) {
        Rectangle clip = g.getClipBounds();
        Rectangle extent = new Rectangle(0, 0, map.width * TILE, map.height * TILE);
        return clip == null ? extent : clip.intersection(extent);
    }

    static int clampCenter(long value, int extent) {
        // Keep the pivot on the map. A small inset still exposes every edge and
        // corner at every heading, even at the closest zoom. Tiny maps stay centered.
        int inset = Math.min(3*TILE, (int)(Math.min(WORLD_W,WORLD_H)/(4*Zoom.MAX)));
        if (extent <= 2*inset) return extent/2;
        return (int)Math.clamp(value, inset, extent-inset);
    }
}
