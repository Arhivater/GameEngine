package GamePackage;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import static GamePackage.Art.*;

final class ArrowArt {
    record Flight(double x, double y, double tipX, double tipY, boolean behind) {}

    static void shaft(Graphics2D g, double x, double y, double tipX, double tipY, boolean bolt) {
        double angle = Math.atan2(tipY-y, tipX-x);
        double length = Math.hypot(tipX-x,tipY-y);
        var arrow = (Graphics2D) g.create();
        arrow.translate(x,y);
        arrow.rotate(angle);
        line(arrow,INK,3.8,0,0,length,0);
        line(arrow,0xffcb80,1.8,0,0,length,0);
        double fin = Math.min(6,length*.3);
        for (int s : new int[]{-1,1}) {
            line(arrow,INK,3,fin,0,0,s*2.6);
            line(arrow,bolt ? 0x94b6d6 : PAPER,1.6,fin,0,0,s*2.6);
        }
        poly(arrow,INK,length+1,0,length-fin,-4,length-fin+1,0,length-fin,4);
        poly(arrow,0xd4e6ed,length,0,length-fin+1,-2.5,length-fin+2,0,length-fin+1,2.5);
        arrow.dispose();
    }

    private static Point2D start(BowArt bow, BowArt.Point p, double fx, double fy, GameEntity actor) {
        if (actor.origin == GamePrototype.Scout) {
            int facing = Math.floorMod((int)Math.round(Math.atan2(fy,fx)*8/Math.PI),Animation.DIRECTIONS);
            var anchor = IvaRig.projectileStart(facing,p);
            return new Point2D.Double(anchor.x(),anchor.y());
        }
        boolean human = Kingdom.human(actor);
        boolean tagr = !human && Sprites.look(actor)/10 == 2;
        var transform = AffineTransform.getScaleInstance(human ? 1.13*1.04 : tagr ? 1.13*1.08 : 1.13,
                human ? 1.1 : tagr ? 1.01 : 1);
        BowArt.aim(transform, fx, fy, BowArt.RELEASE-1);
        return transform.transform(new Point2D.Double(bow.x(p),bow.y(p)),null);
    }

    static Flight flight(GameEntity actor, Camera camera, double time) {
        GameEntity target = actor.opponent;
        if (time < BowArt.RELEASE || time >= BowArt.IMPACT || target == null || !target.alive()
                || target.location != actor.location || actor.motion != GameEntity.Motion.ATTACK) {
            return null;
        }
        double t = (time - BowArt.RELEASE) / (BowArt.IMPACT - BowArt.RELEASE);
        boolean bolt = actor.origin == GamePrototype.Crossbow;
        double angle = camera.unitFacing(actor) * Math.PI / 8;
        double fx = Math.cos(angle);
        double fy = Math.sin(angle);
        var bow = new BowArt(fx,fy,BowArt.RELEASE-1,bolt,0);
        Point2D base = start(bow,bow.arrow,fx,fy,actor);
        Point2D point = start(bow,bow.tip,fx,fy,actor);
        var from = camera.local(camera.unitX(actor),camera.unitY(actor));
        var to = camera.local(camera.unitX(target),camera.unitY(target));
        double dx = to.x - from.x - point.getX();
        double ground = to.y - from.y;
        double height = Game.PITCH * (camera.unitRise(actor) - camera.unitRise(target)
                - (target.origin.air ? 54 : 0)) - (target.mobile() ? 26 : 34) - point.getY();
        double dy = ground*Game.PITCH + height;
        double range = Math.hypot(dx,ground);
        double arc = Math.min(42,range*(bolt ? .045 : .15));
        double x = point.getX() + t*dx;
        double y = point.getY() + t*dy - 4*arc*t*(1-t);
        // Follow the tangent of the arc, starting with the shaft still on the string.
        double slope = height + 4*arc*(2*t-1);
        double ratio = (bolt ? BowArt.BOLT_LENGTH : BowArt.ARROW_LENGTH) / Math.max(1,Math.hypot(range,slope));
        double blend = Math.min(1,4*t);
        double vx = (1-blend)*(point.getX()-base.getX()) + blend*dx*ratio;
        double vy = (1-blend)*(point.getY()-base.getY()) + blend*(ground*Game.PITCH+slope)*ratio;
        // Keep the launch on the same side of the silhouette as the loaded weapon.
        return new Flight(x-vx,y-vy,x,y,bow.shaftBehind());
    }

    static Flight visible(Mission m, Camera camera, GameEntity actor) {
        GameEntity target = actor.opponent;
        if (actor.motion != GameEntity.Motion.ATTACK || !actor.origin.bow() || target == null
                || !m.world.visible(actor) || !m.world.visible(target)) {
            return null;
        }
        return flight(actor,camera,BowArt.time(actor,camera.tickFraction()));
    }

    static void draw(Graphics2D map, Camera camera, GameEntity actor, Flight arrow) {
        int x = camera.unitX(actor);
        int y = camera.unitY(actor);
        var g = camera.upright(map,x,y);
        g.translate(x, y + 19 - camera.unitRise(actor));
        g.scale(1, 1/Game.PITCH);
        shaft(g,arrow.x,arrow.y,arrow.tipX,arrow.tipY,actor.origin == GamePrototype.Crossbow);
        g.dispose();
    }
}
