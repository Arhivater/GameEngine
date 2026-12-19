package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;

import static GamePackage.ArcherPose.Action;
import static GamePackage.ArcherPose.Point;

/** Human Archer death and remains use the same spatial body and gear as the living unit. */
final class ArcherRemains {
    private static final int MARK = 0x58000000;
    static final double RELEASE = .34, REST = .87;
    private static final Point GROUND_AXIS = new Point(.92,-.39,0).unit();
    private static final Point GROUND_FRONT = new Point(.39,.92,0).unit();
    private static final List<Action> SAVE_ACTIONS = List.of(Action.IDLE, Action.WALK, Action.SHOOT,
            Action.HURT, Action.HEAL, Action.STRETCH, Action.WIPE);

    record Encoded(int dx, int dy) {}
    record Snapshot(int heading, Action action, int sample, int stride, int grade, int offset, int rise, int side) {
        ArcherPose standing() {
            int samples = stride>0 ? Animation.WALK_SAMPLES : action==Action.SHOOT ? BowArt.SAMPLES : Animation.POSES;
            double distance = stride==0 ? 0 : stride==2 ? Landscape.TILE*Math.sqrt(2) : Landscape.TILE;
            return new ArcherPose(action,sample/(double)samples,distance,grade,action==Action.SHOOT ? sample : 0);
        }

        TeamLivery fabric(Mission m, SideColors colors) {
            var owner = side==0 ? m.TheHuman : side==1 ? m.enemy : m.nature;
            return colors.inWorld(m,owner);
        }
    }

    private record Reel(Action action, int sample, int stride, int grade, int direction, int frame, boolean bones,
                        TeamLivery fabric) {}

    private final LinkedHashMap<Reel,BufferedImage> cache = new LinkedHashMap<>(128,.75f,true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Reel,BufferedImage> entry) {
            return size()>256;
        }
    };

    static boolean applies(Aftermath.Trace trace) {
        return !trace.strike() && trace.type()==GamePrototype.Archer;
    }

    static boolean isSnapshot(Aftermath.Trace trace) {
        return applies(trace) && (trace.dx()&0xff000000)==MARK;
    }

    static Encoded capture(Mission mission, GameEntity e) {
        var camera = new Camera(mission);
        var live = ArcherVisual.sample(e,camera,SideColors.PLAYERS,true);
        int world = Math.floorMod(live.facing()-(int)Math.round(camera.heading()),Animation.DIRECTIONS);
        int a = Math.clamp(SAVE_ACTIONS.indexOf(live.action()),0,SAVE_ACTIONS.size()-1);
        int side = e.owner==mission.TheHuman ? 0 : e.owner==mission.enemy ? 1 : 2;
        int offsetX = camera.unitX(e)-(e.x*60+30);
        int offsetY = camera.unitY(e)-(e.y*60+30);
        int offset = Math.min(63, Math.max(Math.abs(offsetX),Math.abs(offsetY)));
        int rise = Math.clamp(camera.unitRise(e),0,127);
        int stride = live.stride()<=0 ? 0 : live.stride()>Landscape.TILE+.1 ? 2 : 1;
        int grade = Math.clamp((int)Math.round(live.grade()/8),-8,7)+8;
        int dx = MARK | world | a<<4 | side<<7;
        int dy = Math.clamp(live.frame(),0,63) | offset<<6 | rise<<12 | stride<<19 | grade<<21;
        return new Encoded(dx,dy);
    }

    static Snapshot decode(Aftermath.Trace trace, Mission mission) {
        if (!isSnapshot(trace)) {
            // Old v16 slots have only a world direction vector for corpses.
            // There is no surviving owner/cycle identity in a legacy trace.
            int dir = GameEntity.direction(trace.dx(),trace.dy());
            int rise = mission.map().elevation!=null && mission.map().elevation.levelGround(trace.x(),trace.y())
                    ? 8*mission.map().altitude[trace.x()][trace.y()] : 0;
            return new Snapshot(dir,Action.IDLE,0,0,0,0,rise,0);
        }
        int a=trace.dx(), b=trace.dy();
        int action=(a>>>4)&7;
        return new Snapshot(a&15,SAVE_ACTIONS.get(action<SAVE_ACTIONS.size() ? action : 0),b&63,(b>>>19)&3,
                (((b>>>21)&15)-8)*8,(b>>>6)&63,(b>>>12)&127,(a>>>7)&3);
    }

    record BowRest(Point grip, Point axis, Point front) {}

    static BowRest flight(ArcherPose release, double progress) {
        if (progress<=RELEASE) {
            return new BowRest(release.left.hand(),release.bowAxis,release.bowFront);
        }
        var original = release.left.hand();
        var landed = new Point(24,original.forward()+7,2.4);
        if (progress>=REST) {
            return new BowRest(landed,GROUND_AXIS,GROUND_FRONT);
        }
        double t = (progress-RELEASE)/(REST-RELEASE);
        double move = t*(2-t);
        var axis = release.bowAxis.to(GROUND_AXIS,move).unit();
        var frontGuide = release.bowFront.to(GROUND_FRONT,move);
        var front = frontGuide.sub(axis.scale(frontGuide.dot(axis))).unit();
        var grip = original.to(landed,move).add(ArcherPose.UP.scale(4*t*(1-t)*(1-t)));
        return new BowRest(grip,axis,front);
    }

    private static double depth(Point point, int direction) {
        double spin = direction*Math.PI/8;
        return point.forward()*Math.sin(spin)-point.side()*Math.cos(spin)+point.up()*.32;
    }

    private static BufferedImage render(Reel key) {
        double phase = key.frame/(double)(Animation.POSES-1);
        var live = new Snapshot(0,key.action,key.sample,key.stride,key.grade,0,0,0).standing();
        var pose = ArcherPose.fall(live,phase);
        boolean attached = !key.bones && phase<=RELEASE;
        var layer = key.bones ? ArcherArt.Stage.SKELETON : attached ? ArcherArt.Stage.EQUIPPED : ArcherArt.Stage.QUIVER;
        var body = new ArcherArt(key.direction,pose,key.fabric,3).renderRemains(layer);
        if (attached) {
            return body;
        }
        var image = new BufferedImage(ArcherArt.REMAINS_WIDTH,ArcherArt.REMAINS_HEIGHT,BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(ArcherArt.REMAINS_X,ArcherArt.REMAINS_Y);
        var bow = flight(ArcherPose.fall(live,RELEASE),phase);
        boolean near = depth(bow.grip,key.direction)>=depth(pose.waist,key.direction);
        if (!near) {
            ArcherArt.detachedBow(g,key.direction,bow.grip,bow.axis,bow.front);
        }
        g.drawImage(body,-ArcherArt.REMAINS_X,-ArcherArt.REMAINS_Y,null);
        if (near) {
            ArcherArt.detachedBow(g,key.direction,bow.grip,bow.axis,bow.front);
        }
        g.dispose();
        return image;
    }

    void draw(Graphics2D graphics, Mission m, Aftermath.Trace trace, int age, int mode, SideColors colors, Camera camera) {
        var snapshot = decode(trace,m);
        boolean bones = age>=m.rules.get(Scenario.Key.BODY)*Mission.SECOND;
        int frame = bones ? Animation.POSES-1 : WorkerRemains.frame(age+camera.tickFraction(),mode);
        int dir = camera.facing(snapshot.heading);
        var key = new Reel(snapshot.action,snapshot.sample,snapshot.stride,snapshot.grade,dir,frame,bones,snapshot.fabric(m,colors));
        var image = cache.computeIfAbsent(key,ArcherRemains::render);
        double heading = snapshot.heading*Math.PI/8;
        int x = trace.x()*60+30-(int)Math.round(Math.cos(heading))*snapshot.offset;
        int y = trace.y()*60+30-(int)Math.round(Math.sin(heading))*snapshot.offset;
        var g = camera.upright(graphics,x,y);
        g.translate(x,y+19-snapshot.rise);
        g.scale(1,1/Game.PITCH);
        g.drawImage(image,-ArcherArt.REMAINS_X,-ArcherArt.REMAINS_Y,null);
        g.dispose();
    }
}
