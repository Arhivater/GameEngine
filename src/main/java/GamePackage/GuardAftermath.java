package GamePackage;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import static GamePackage.Art.*;

final class GuardAftermath {
    static final int CARRY = 0x4754;
    private static final int LIVE = 0x48000000;
    private static final int CENTRE_Y = 16;
    private static final int INK_EDGE = 0x181322;
    private static final int BONE = 0xc3ac88;
    private static final int BONE_LIGHT = 0xe7d3ae;
    private static final int BONE_DARK = 0x847055;
    private static final int STEEL = 0x8795a7;
    private static final double PITCH = Game.PITCH * 1.2;
    private static final FootmanPose END = new FootmanPose(FootmanPose.Clip.DEATH, 15, 0, 20.0);
    private record BodyPass(int frame, int facing) {}
    private static final ThreadLocal<BodyPass> BODY_PASS = new ThreadLocal<>();
    private static final double BLADE_LENGTH = 24.0;
    private static final double SIDE_SWEEP = .82;
    static final double CONTACT_FRAME = 8.0;
    private static final FootmanPose CONTACT = deathPose((int) CONTACT_FRAME);
    private static final FootmanPose.Point CONTACT_AXIS = incline(CONTACT.sword.up(), -CONTACT.right.hand().z() / BLADE_LENGTH, SIDE_SWEEP);
    static final FootmanPose.Point GROUND_TIP = CONTACT.right.hand().add(CONTACT_AXIS.scale(BLADE_LENGTH));
    private static final BladePose CONTACT_BLADE = new BladePose(CONTACT.right.hand(), GROUND_TIP,
            CONTACT.right.hand().add(CONTACT_AXIS.scale(-5.9)));
    static final int SHIELD_CONTACT_FRAME = 7; // First native pose with release == 1.
    private static final BufferedImage[] RESTING_SHIELD = new BufferedImage[16];
    private static final BufferedImage[][] BODY = new BufferedImage[16][16];

    // Reuse the two existing v15 trace fields. The released golden preview
    // stored plain facing with this same marker; historic ordinary traces used vectors.
    static Aftermath.Trace mark(Aftermath.Trace trace, Mission mission, GameEntity entity) {
        if (entity.origin != GamePrototype.Guard || !Kingdom.human(entity)) {
            return trace;
        }
        var camera = new Camera(mission);
        boolean moving = Gait.moving(entity);
        int facing = moving ? GameEntity.direction(Map.dx[entity.movedir],Map.dy[entity.movedir]) : entity.shownFacing;
        int offsetX = camera.unitX(entity)-(entity.x*60+30);
        int offsetY = camera.unitY(entity)-(entity.y*60+30);
        int offset = Math.min(63, Math.max(Math.abs(offsetX), Math.abs(offsetY)));
        int rise = Math.clamp(camera.unitRise(entity),0,127);
        int snapshot = LIVE | (rise << 10) | (offset << 4) | (facing & 15);
        return new Aftermath.Trace(trace.x(),trace.y(),trace.layer(),trace.born(),trace.seed(),
                trace.type(),snapshot,CARRY,false);
    }

    private static boolean liveTrace(Aftermath.Trace trace) {
        return (trace.dx() & 0xff000000)==LIVE;
    }

    static boolean isSnapshot(Aftermath.Trace trace) {
        return !trace.strike() && trace.type()==GamePrototype.Guard && trace.dy()==CARRY &&
                (liveTrace(trace) || trace.dx()>=0 && trace.dx()<16);
    }

    static boolean usesGuardArt(Aftermath.Trace trace) {
        // Only Human Guards ever emitted these traces. Old untagged vectors
        // now select the same art, but still mean their original bearing.
        return !trace.strike() && trace.type()==GamePrototype.Guard;
    }

    static int worldFacing(Aftermath.Trace trace) {
        return isSnapshot(trace) ? trace.dx()&15 : GameEntity.direction(trace.dx(),trace.dy());
    }

    static int groundOffset(Aftermath.Trace trace) {
        return liveTrace(trace) ? (trace.dx()>>>4)&63 : 0;
    }

    static int rise(Aftermath.Trace trace) {
        return liveTrace(trace) ? (trace.dx()>>>10)&127 : 0;
    }

    static void drawGround(Graphics2D graphics, Aftermath.Trace trace, int age, int mode, Camera camera, Mission mission) {
        double heading = worldFacing(trace)*Math.PI/8;
        int distance = groundOffset(trace);
        int x = trace.x()*60+30-(int)Math.round(Math.cos(heading))*distance;
        int y = trace.y()*60+30-(int)Math.round(Math.sin(heading))*distance;
        int height = isSnapshot(trace) ? rise(trace) :
                mission.map().elevation != null && mission.map().elevation.levelGround(trace.x(),trace.y())
                        ? 8 * mission.map().altitude[trace.x()][trace.y()] : 0;
        var local = camera.upright(graphics,x,y);
        local.translate(x,y+CENTRE_Y-height);
        local.scale(1,1/Game.PITCH);
        draw(local,trace,age,mode,camera,mission);
        local.dispose();
    }

    static boolean draw(Graphics2D graphics, Aftermath.Trace trace, int age, int mode, Camera camera, Mission mission) {
        if (!usesGuardArt(trace)) {
            return false;
        }
        int bodyTicks = mission.rules.get(Scenario.Key.BODY) * Mission.SECOND;
        int bonesTicks = mission.rules.get(Scenario.Key.BONES) * Mission.SECOND;
        if (age >= bodyTicks + bonesTicks)
            return true;
        int facing = camera.facing(worldFacing(trace));
        int duration = mode == 0 ? 16 : mode == 1 ? 8 : 1;
        int frame = Math.clamp((int)((age+camera.tickFraction())*15/duration),0,15);
        var view = new Projection(facing);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        boolean bones = age >= bodyTicks;
        double swordFrame = bones ? 15.0 : frame;
        var blade = bladePose(swordFrame);
        boolean near = view.depth(blade.hilt) >= 0 ||
                swordFrame >= CONTACT_FRAME && clearPlantedSword(facing);
        if (bones || frame >= 12)
            shadow(g, view);
        var shield = groundShield(facing, bones ? 15 : frame);
        if (shield != null)
            g.drawImage(shield, -102, -105, null);
        if (!near)
            sword(g, view, blade, swordFrame);
        if (!bones) {
            g.drawImage(body(facing, frame), -102, -105, null);
        } else {
            skeleton(g, view, facing);
        }
        if (near)
            sword(g, view, blade, swordFrame);
        g.dispose();
        return true;
    }

    private static BufferedImage body(int facing, int frame) {
        var old = BODY[facing][frame];
        if (old != null)
            return old;
        var pose = new FootmanPose(FootmanPose.Clip.DEATH, frame, 0, 20.0);
        var kit = frame < SHIELD_CONTACT_FRAME ? FootmanPrototype.Kit.FULL : FootmanPrototype.Kit.ARMOUR;
        BufferedImage source;
        BODY_PASS.set(new BodyPass(frame,facing));
        try {
            source = new FootmanPrototype(pose, facing, PITCH).draw(kit);
        } finally {
            BODY_PASS.remove();
        }
        var image = aftermathScale(source);
        BODY[facing][frame] = image;
        return image;
    }

    static BufferedImage groundShield(int facing, int frame) {
        if (frame < SHIELD_CONTACT_FRAME)
            return null;
        var image = RESTING_SHIELD[facing];
        if (image == null) {
            var contact = new FootmanPrototype(deathPose(SHIELD_CONTACT_FRAME), facing, PITCH);
            image = aftermathScale(contact.aftermathShield());
            RESTING_SHIELD[facing] = image;
        }
        return image;
    }

    private static BufferedImage aftermathScale(BufferedImage source) {
        var image = new BufferedImage(source.getWidth(), 135, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = brush(image);
        g.drawImage(source, 0, 0, image.getWidth(), image.getHeight(), null);
        g.dispose();
        return image;
    }

    static boolean hideCachedBodyBlade() {
        return BODY_PASS.get() != null;
    }

    static FootmanPose.Arm bodyLeft(FootmanPose pose) {
        var frame = BODY_PASS.get();
        return frame == null ? pose.left : GuardFallArms.at(pose,frame.frame,true);
    }

    static FootmanPose.Arm bodyRight(FootmanPose pose) {
        var frame = BODY_PASS.get();
        return frame == null ? pose.right : GuardFallArms.at(pose,frame.frame,false);
    }

    static FootmanPose.Joint bodyBoot(FootmanPose.Leg leg) {
        var frame = BODY_PASS.get();
        return frame == null ? leg.boot() : fallBoot(leg,frame.frame);
    }

    static boolean bootBehindLeg() {
        var pass = BODY_PASS.get();
        return pass != null && bootsAreFar(pass.frame,pass.facing);
    }

    private static boolean bootsAreFar(int frame, int facing) {
        return frame >= 4 && facing >= 1 && facing <= 7;
    }

    static FootmanPose.Joint fallBoot(FootmanPose.Leg leg, int frame) {
        var boot = leg.boot();
        if (frame <= 2) return boot;
        // The death rig previously spun the ankles over ninety degrees in yaw
        // while kneeling. Keep toes facing forward; lower them toward the soil
        // as the shin becomes horizontal, without moving the ankle or knee.
        double side = Math.copySign(1,boot.origin().x());
        double t = Math.clamp((frame-2)/6.0,0,1);
        double settle = t*t*(3-2*t);
        double yaw = side*(.14+.09*settle);
        double pitch = .25*settle;
        var front = new FootmanPose.Point(Math.sin(yaw)*Math.cos(pitch),
                Math.cos(yaw)*Math.cos(pitch), -Math.sin(pitch));
        var across = new FootmanPose.Point(Math.cos(yaw), -Math.sin(yaw), 0);
        return new FootmanPose.Joint(boot.origin(), across, front, across.cross(front));
    }

    private record Screen(double x, double y) {
        Screen mix(Screen other, double k) {
            return new Screen(x + (other.x - x) * k, y + (other.y - y) * k);
        }
    }

    private record Projection(double sin, double cos) {
        Projection(int facing) {
            this(Math.sin(Math.PI * facing / 8), Math.cos(Math.PI * facing / 8));
        }
        Screen point(FootmanPose.Point p) {
            double pitch = .24 + (PITCH - .24) * Math.clamp(1 - p.z()/25, 0, 1);
            return new Screen(1.5 * (p.x() * sin + p.y() * cos),
                    1.25 * (-p.z() + pitch * (p.y() * sin - p.x() * cos)));
        }
        double depth(FootmanPose.Point p) { return p.y()*sin-p.x()*cos; }
        Screen point(double x, double y, double z) {
            return point(new FootmanPose.Point(x,y,z));
        }
    }

    private static void shadow(Graphics2D g, Projection v) {
        Screen a = v.point(0,-15,0), b = v.point(0,16,0);
        line(g,0x65110f20,12,a.x,a.y,b.x,b.y);
    }

    private static void joint(Graphics2D g, Screen a, Screen b, double width, int tone) {
        line(g, INK_EDGE, width+1.6, a.x, a.y, b.x, b.y);
        line(g, tone, width, a.x, a.y, b.x, b.y);
    }

    private static void skeleton(Graphics2D g, Projection v, int facing) {
        Screen pelvis = v.point(END.waist.origin()), chest = v.point(END.chest.origin()), head = v.point(END.head.origin());
        for (var leg : new FootmanPose.Leg[]{END.leftLeg,END.rightLeg}) {
            var boot = fallBoot(leg,15);
            Screen hip = v.point(leg.hip()), knee = v.point(leg.knee()), foot = v.point(boot.origin());
            Screen toe = v.point(boot.at(0,3.1,0));
            boolean far = bootsAreFar(15,facing);
            if (far) joint(g,foot,toe,2.1,BONE);
            joint(g,hip,knee,3.8,BONE); joint(g,knee,foot,2.7,BONE_DARK);
            if (!far) joint(g,foot,toe,2.1,BONE);
        }
        for (var arm : new FootmanPose.Arm[]{GuardFallArms.at(END,15,true),GuardFallArms.at(END,15,false)}) {
            Screen a = v.point(arm.shoulder()), b = v.point(arm.elbow()), c = v.point(arm.hand());
            joint(g,a,b,3.0,BONE); joint(g,b,c,2.6,BONE_DARK);
        }
        for (int k=0;k<4;k++) {
            double y = -1.5+k*1.65;
            Screen a = v.point(END.chest.at(-3.9+k*.25,y,0));
            Screen b = v.point(END.chest.at(3.9-k*.25,y,0));
            joint(g,a,b,1.9,k%2==0?BONE_LIGHT:BONE);
        }
        joint(g,pelvis,chest,3.0,BONE_DARK);
        Screen hipL = v.point(END.leftLeg.hip()), hipR = v.point(END.rightLeg.hip());
        // Separate pelvic wings and a small socket rather than a second round head.
        joint(g,hipL,pelvis.mix(hipR,.22),3.0,BONE);
        joint(g,hipR,pelvis.mix(hipL,.22),3.0,BONE);
        oval(g,INK_EDGE,pelvis.x,pelvis.y,2.1,1.45);
        // Use the body renderer's exact helmet stamp, tilt side, scale and head anchor.
        oval(g,INK_EDGE,head.x,head.y+1.5,7.3,5.0);
        oval(g,BONE_LIGHT,head.x,head.y+1.5,5.8,4.0);
        if (v.sin >= .70) {
            box(g,INK_EDGE,head.x-2.6,head.y+1,1.5,1.5);
            box(g,INK_EDGE,head.x+1.2,head.y+1,1.5,1.5);
        } else if (v.sin > -.20) {
            box(g,INK_EDGE,head.x+(v.cos<0?-2.8:1.2),head.y+1,1.5,1.5);
        }
        var helmet = (Graphics2D)g.create();
        helmet.translate(head.x,head.y-10.0*135/162);
        helmet.scale(1,135.0/162);
        FootmanParts.stamp(helmet, Math.abs(v.cos)>.60?FootmanParts.HELMET_SIDE:FootmanParts.HELMET, 0, 0, v.cos>.01);
        helmet.dispose();
    }

    record BladePose(FootmanPose.Point hilt, FootmanPose.Point tip, FootmanPose.Point pommel) {}

    static FootmanPose deathPose(int frame) {
        return new FootmanPose(FootmanPose.Clip.DEATH, frame, 0, 20.0);
    }

    private static FootmanPose.Point incline(FootmanPose.Point a, double z, double outward) {
        double f = Math.sqrt((1-z*z)/(a.x()*a.x()+a.y()*a.y()));
        double c = Math.cos(outward), s = Math.sin(outward);
        return new FootmanPose.Point((a.x()*c-a.y()*s)*f, (a.y()*c+a.x()*s)*f, z);
    }

    private static double outwardTurn(double frame) {
        // Keep the tip outside the body's fall path; rear views should see it
        // beside the guard, not compressed straight through his outline.
        double t = Math.clamp((frame-1)/(CONTACT_FRAME-1),0,1);
        return SIDE_SWEEP*t*t*(3-2*t);
    }

    static BladePose bladePose(double frame) {
        FootmanPose.Point hilt, axis, tip;
        if (frame <= CONTACT_FRAME) {
            int k = (int)Math.floor(frame);
            double sub = frame-k;
            var a = deathPose(k);
            var b = deathPose(Math.min((int)CONTACT_FRAME,k+1));
            hilt = lerp(a.right.hand(),b.right.hand(),sub);
            var grip = lerp(a.sword.up(),b.sword.up(),sub).unit();
            // The wrist tilts down as the guard falls. The grip never leaves the hand
            // while the blade is airborne, and the tip only reaches soil at contact.
            double t = Math.clamp((frame-2)/(CONTACT_FRAME-2),0,1);
            double anticipation = t*t*(3-2*t);
            axis = incline(grip, Math.max(-hilt.z()/BLADE_LENGTH,
                    grip.z() + (CONTACT_AXIS.z()-grip.z())*anticipation),
                    outwardTurn(frame));
            tip = hilt.add(axis.scale(BLADE_LENGTH));
        } else {
            // Stop the complete pose at contact. Neither the tip nor the hilt can
            // shift between contact, the final body frame and the skeleton.
            return CONTACT_BLADE;
        }
        return new BladePose(hilt,tip,hilt.add(axis.scale(-5.9)));
    }

    private static FootmanPose.Point lerp(FootmanPose.Point a, FootmanPose.Point b, double t) {
        return a.scale(1-t).add(b.scale(t));
    }

    // From these rear directions the right forearm covers the planted hilt
    // mid-fall. Keep the exposed prop in one layer through the body and bones.
    private static boolean clearPlantedSword(int facing) {
        return facing >= 12 && facing <= 14; // Displayed as 09–11.
    }

    static void drawPlantedSword(Graphics2D g, int facing) {
        sword(g, new Projection(facing), CONTACT_BLADE, CONTACT_FRAME);
    }

    private static void sword(Graphics2D g, Projection v, BladePose p, double frame) {
        Screen tip=v.point(p.tip), grip=v.point(p.hilt), pommel=v.point(p.pommel);
        double ux=tip.x-grip.x, uy=tip.y-grip.y;
        double span=Math.max(.35,Math.hypot(ux,uy));
        double sx=-uy/span, sy=ux/span, x=tip.x,y=tip.y,a=grip.x,b=grip.y;
        if(frame>=CONTACT_FRAME) {
            var soil=v.point(GROUND_TIP);
            oval(g,0x49110f20,soil.x,soil.y+.28,3.8,1.05);
        }
        poly(g,INK_EDGE,x,y,a+sx*3,b+sy*3,a-sx*3,b-sy*3);
        double tx=tip.x-ux*.08, ty=tip.y-uy*.08;
        poly(g,0x75839b,tx,ty,a+sx*1.9,b+sy*1.9,a-sx*1.9,b-sy*1.9);
        poly(g,0xf2eee3,tx,ty,a,b,a-sx*1.75,b-sy*1.75);
        joint(g,grip,pommel,2.7,0x68462e);
        line(g,INK_EDGE,3.8,a-sx*5,b-sy*5,a+sx*5,b+sy*5);
        line(g,STEEL,1.8,a-sx*4.4,b-sy*4.4,a+sx*4.4,b+sy*4.4);
        oval(g,STEEL,pommel.x,pommel.y,2.25,1.8);
    }
}
