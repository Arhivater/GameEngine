package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;

import static GamePackage.WorkerPose.Point;
import static GamePackage.WorkerPose.Prop;
import static GamePackage.WorkerPose.Action;

/** Render-only continuation of the Worker/Militia pose after the real death event. */
final class WorkerRemains {
    static final int PHASES = Animation.POSES;
    private static final int MARK = 0x56000000;
    private static final double RELEASE = .40, LANDED = .85;
    private static final double WHEEL_STEP = WorkerArt.WHEEL_CIRCUMFERENCE/48;
    private static final double FULL_TICKS = 12, SHORT_TICKS = 5;

    // Stable keys for the existing two 32-bit trace fields; do not reorder.
    private static final List<Action> ACTIONS = List.of(Action.IDLE, Action.STRETCH, Action.WIPE,
            Action.WALK, Action.CARRY, Action.CART, Action.CHOP, Action.MINE, Action.UNLOAD, Action.BUILD,
            Action.REPAIR, Action.RESTORE, Action.DIG, Action.SEARCH, Action.SHORE, Action.LAMP,
            Action.TORCH, Action.INSTALL, Action.HURT, Action.HEAL, Action.ATTACK, Action.HOLD, Action.LOAD);
    private static final List<Prop> PROPS = List.of(Prop.NONE, Prop.AXE, Prop.PICK, Prop.HAMMER, Prop.SHOVEL,
            Prop.WOOD, Prop.GOLD, Prop.CRYSTAL, Prop.LANTERN, Prop.TORCH, Prop.CART, Prop.SPEAR);

    record Encoded(int dx, int dy) {}

    record Snapshot(int direction, Action action, Prop prop, Prop cargo, boolean loaded, boolean cart,
                    boolean torch, int side, double phase, double stride, int xOffset, int yOffset, int rise,
                    double wheelTravel, int grade) {
        Player owner(Mission m) {
            return side == 0 ? m.TheHuman : side == 1 ? m.enemy : m.nature;
        }

        WorkerPose livePose() {
            return new WorkerPose(action,phase,stride,loaded,3,grade);
        }

        Prop portable() {
            if (prop == Prop.CRYSTAL || !cart && cargo == Prop.CRYSTAL) return Prop.NONE;
            if (prop == Prop.WOOD || prop == Prop.GOLD) return prop;
            if (!cart && (cargo == Prop.WOOD || cargo == Prop.GOLD)) return cargo;
            if (prop != Prop.NONE && prop != Prop.CART) return prop;
            return torch ? Prop.TORCH : Prop.NONE;
        }
    }

    private record Reel(Action action, int direction, int identity, int phase, double livePhase, double stride,
                        boolean loaded, boolean militia, boolean bones, TeamLivery fabric, Prop prop, Prop cargo,
                        boolean cart, double wheelTravel, int grade) {}

    private final LinkedHashMap<Reel, BufferedImage> reels =
            new LinkedHashMap<>(128,.75f,true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<Reel,BufferedImage> entry) {
                    return size()>256;
                }
            };

    static boolean applies(GamePrototype type) {
        return type==GamePrototype.Worker || type==GamePrototype.Militia;
    }

    static boolean isSnapshot(Aftermath.Trace trace) {
        return !trace.strike() && applies(trace.type()) && (trace.dx() & 0xfe000000)==MARK;
    }

    // Pack cosmetic metadata into existing direction fields. Historic vectors (±1000)
    // cannot collide with the marker, and their save decoder and renderer stay intact.
    static Encoded capture(Mission mission, GameEntity e) {
        var camera = new Camera(mission);
        var frame = WorkerVisual.sample(e,camera,SideColors.PLAYERS,true);
        int side = e.owner==mission.TheHuman ? 0 : e.owner==mission.enemy ? 1 : 2;
        int x = camera.unitX(e)-(e.x*60+30);
        int y = camera.unitY(e)-(e.y*60+30);
        int offset = Math.min(63,Math.max(Math.abs(x),Math.abs(y)));
        int rise = Math.clamp(camera.unitRise(e),0,127);
        int grade = Math.clamp(frame.grade()/8,-8,7)+8;
        int phase = Math.clamp(frame.frame(),0,63);
        int stride = frame.stride() <= 0 ? 0 : frame.stride() > Landscape.TILE+.1 ? 2 : 1;
        int wheel = Math.floorMod(Math.round(frame.wheelTravel()/WHEEL_STEP),48);
        int direction = Math.floorMod(frame.facing()-(int)Math.round(camera.heading()),Animation.DIRECTIONS);
        int first = MARK | (direction & 15)
                | (Math.max(0,ACTIONS.indexOf(frame.action())) << 4)
                | (Math.max(0,PROPS.indexOf(frame.prop())) << 9)
                | (Math.max(0,PROPS.indexOf(frame.cargo())) << 13)
                | ((frame.loaded() ? 1 : 0) << 17) | ((frame.cart() ? 1 : 0) << 18)
                | ((frame.torch() ? 1 : 0) << 19) | (side << 20) | ((wheel & 7) << 22);
        int second = phase | (offset << 6) | (rise << 12) | (stride << 19)
                | ((wheel >>> 3) << 21) | (grade << 24);
        return new Encoded(first,second);
    }

    private static <T> T get(List<T> table, int index) {
        return table.get(index<table.size() ? index : 0);
    }

    static Snapshot decode(Aftermath.Trace trace) {
        int a=trace.dx(), b=trace.dy();
        int stride=(b>>>19)&3;
        int wheel=(((b>>>21)&7)<<3) | ((a>>>22)&7);
        int samples = stride==0 ? Animation.POSES : Animation.WALK_SAMPLES;
        int facing=a&15, offset=(b>>>6)&63;
        double angle = facing*Math.PI/8;
        int x = -(int)Math.round(Math.cos(angle))*offset;
        int y = -(int)Math.round(Math.sin(angle))*offset;
        return new Snapshot(facing,get(ACTIONS,(a>>>4)&31),get(PROPS,(a>>>9)&15),get(PROPS,(a>>>13)&15),
                (a&(1<<17))!=0,(a&(1<<18))!=0,(a&(1<<19))!=0,(a>>>20)&3,
                (b&63)/(double)samples,stride==0 ? 0 : stride==2 ? Landscape.TILE*Math.sqrt(2) : Landscape.TILE,
                x,y,(b>>>12)&127,wheel*WHEEL_STEP,(((b>>>24)&15)-8)*8);
    }

    static int frame(double age, int mode) {
        return Math.clamp((int)Math.floor(age*PHASES/(mode==0 ? FULL_TICKS : SHORT_TICKS)),0,PHASES-1);
    }

    private static double mix(double a, double b, double t) {
        return a+(b-a)*t;
    }

    private static Point mix(Point a, Point b, double t) {
        return new Point(mix(a.side(),b.side(),t),mix(a.forward(),b.forward(),t),mix(a.up(),b.up(),t));
    }

    record Resting(Point grip, Point axis, Point toolSide) {}

    // After letting go, both position and axis come from this one trajectory, never
    // from a frame-specific sprite or the camera. The last slip ends before the body.
    static Resting flight(WorkerPose release, Prop prop, double progress) {
        boolean bundles = prop == Prop.WOOD || prop == Prop.GOLD;
        Point grab = bundles ? release.right.hand().to(release.left.hand(),.5).add(WorkerPose.FORWARD.scale(1.2))
                : release.right.hand();
        Point axis = bundles ? WorkerPose.FORWARD : release.gripAxis;
        Point landed = new Point(Math.clamp(grab.side()-8,-25,19),grab.forward()+11,groundHeight(prop));
        Point groundAxis = new Point(-.44,.898,0);
        double t = Math.clamp((progress-RELEASE)/(LANDED-RELEASE),0,1);
        double slide = t*(2-t);
        var point = mix(grab,landed,slide);
        double arc = 9*t*(1-t)*(1-t);
        var turn = mix(axis,groundAxis,slide);
        var norm = Math.sqrt(turn.side()*turn.side()+turn.forward()*turn.forward()+turn.up()*turn.up());
        if (norm < .01) {
            turn = groundAxis;
            norm = 1;
        }
        Point direction = new Point(turn.side()/norm,turn.forward()/norm,turn.up()/norm);
        Point workSide = bundles ? null : release.workToolSide(direction);
        if (workSide != null && t > 0) {
            // Keep the head orientation at release, then roll it into a flat resting position.
            Point restingSide = direction.cross(WorkerPose.UP).unit();
            double angle = Math.atan2(direction.dot(workSide.cross(restingSide)), workSide.dot(restingSide)) * slide;
            workSide = workSide.scale(Math.cos(angle)).add(direction.cross(workSide).scale(Math.sin(angle))).unit();
        }
        return new Resting(new Point(point.side(),point.forward(),point.up()+arc),direction,workSide);
    }

    private static double groundHeight(Prop prop) {
        return switch (prop) {
            case WOOD, GOLD -> 3.4;
            case LANTERN -> 9.7;
            default -> 2.8;
        };
    }

    private static double depth(Point point, int direction) {
        double angle = direction*Math.PI/8;
        return point.forward()*Math.sin(angle)-point.side()*Math.cos(angle)+point.up()*.32;
    }

    private static void stamp(BufferedImage canvas, Reel key, WorkerPose live, WorkerPose pose) {
        double progress = key.phase/(double)(PHASES-1);
        boolean attached = progress<=RELEASE && !key.bones && key.prop!=Prop.NONE;
        WorkerArt.Layer layer = key.bones ? WorkerArt.Layer.SKELETON :
                attached ? WorkerArt.Layer.EQUIPPED : WorkerArt.Layer.CLOTHES;
        var body = WorkerArt.render(pose,key.direction,layer,attached ? key.prop : Prop.NONE,
                key.fabric,key.identity,3,key.militia);
        var g = Art.brush(canvas);
        g.translate(WorkerArt.ANCHOR_X,WorkerArt.ANCHOR_Y);
        Point handles = key.action==Action.CART ? mix(live.left.hand(),live.right.hand(),.5) : WorkerArt.PARKED_HANDLES;
        if (key.cart && depth(handles,key.direction)<=depth(pose.waist,key.direction)) {
            drawCart(g,key,handles);
        }
        if (!attached && key.prop!=Prop.NONE) {
            var item = flight(WorkerPose.fall(live,RELEASE),key.prop,progress);
            boolean rear = depth(item.grip,key.direction) < depth(pose.waist,key.direction);
            if (rear) WorkerArt.detached(g,key.prop,key.direction,item.grip,item.axis,item.toolSide);
            g.drawImage(body,-WorkerArt.ANCHOR_X,-WorkerArt.ANCHOR_Y,null);
            if (!rear) WorkerArt.detached(g,key.prop,key.direction,item.grip,item.axis,item.toolSide);
        } else {
            g.drawImage(body,-WorkerArt.ANCHOR_X,-WorkerArt.ANCHOR_Y,null);
        }
        if (key.cart && depth(handles,key.direction)>depth(pose.waist,key.direction)) {
            drawCart(g,key,handles);
        }
        g.dispose();
    }

    private static void drawCart(Graphics2D g, Reel key, Point handles) {
        // The trailer is not a recoverable object. The display is a fixed
        // decorative remnant, so its axle is never recomputed from limb motion.
        Prop cargo = key.cargo==Prop.CRYSTAL ? Prop.NONE : key.cargo;
        WorkerArt.detachedCart(g,key.direction,handles,key.wheelTravel,cargo);
    }

    private static BufferedImage render(Reel key) {
        var canvas = new BufferedImage(WorkerArt.WIDTH,WorkerArt.HEIGHT,BufferedImage.TYPE_INT_ARGB);
        var live = new WorkerPose(key.action,key.livePhase,key.stride,key.loaded,3,key.grade);
        var pose = WorkerPose.fall(live,key.phase/(double)(PHASES-1));
        stamp(canvas,key,live,pose);
        return canvas;
    }

    void draw(Graphics2D g, Mission m, Aftermath.Trace trace, int age, int mode, SideColors colors, Camera camera) {
        var snapshot = decode(trace);
        boolean bones = age>=m.rules.get(Scenario.Key.BODY)*Mission.SECOND;
        int phase = bones ? PHASES-1 : frame(age+camera.tickFraction(),mode);
        int direction = camera.facing(snapshot.direction);
        TeamLivery fabric = colors.inWorld(m,snapshot.owner(m));
        var key = new Reel(snapshot.action,direction,WorkerVisual.identity(trace.seed()),phase,snapshot.phase,
                snapshot.stride,snapshot.loaded,trace.type()==GamePrototype.Militia,bones,fabric,
                snapshot.portable(),snapshot.cargo,snapshot.cart,snapshot.wheelTravel,snapshot.grade);
        var sprite = reels.computeIfAbsent(key,WorkerRemains::render);
        int x = trace.x()*60+30+snapshot.xOffset;
        int y = trace.y()*60+30+snapshot.yOffset;
        var f = camera.upright(g,x,y);
        f.translate(x,y+19-snapshot.rise);
        f.scale(1,1/Game.PITCH);
        f.drawImage(sprite,-WorkerArt.ANCHOR_X,-WorkerArt.ANCHOR_Y,null);
        f.dispose();
    }
}
