package GamePackage;

import static java.lang.Math.*;

// In the archer's frame: left, forward and up. Only projection depends on the camera.
final class ArcherPose {
    enum Action {IDLE, WALK, SHOOT, HURT, HEAL, STRETCH, WIPE}

    record Point(double side, double forward, double up) {
        Point add(Point p) {
            return new Point(side + p.side, forward + p.forward, up + p.up);
        }

        Point sub(Point p) {
            return new Point(side - p.side, forward - p.forward, up - p.up);
        }

        Point scale(double k) {
            return new Point(side*k, forward*k, up*k);
        }

        Point to(Point p, double t) {
            return add(p.sub(this).scale(t));
        }

        double dot(Point p) {
            return side*p.side + forward*p.forward + up*p.up;
        }

        double length() {
            return sqrt(dot(this));
        }

        Point unit() {
            double length=length();
            return length<1.e-8 ? new Point(0,1,0):scale(1/length);
        }
    }

    record Leg(Point hip, Point knee, Point ankle, Point toe) {}
    record Arm(Point shoulder, Point elbow, Point hand) {}
    static final Point UP = new Point(0,0,1);
    static final double LEG = 13.25, ARM = 10.15;
    final Point waist, chest, head, across, forward, spine;
    final Leg leftLeg, rightLeg;
    final Arm left, right;
    final Point quiver, quiverBase, bowAxis, bowFront;
    final Point stringNock, arrow, tip;
    final double headTurn, tension;
    final Action action;

    private static double ease(double t) {
        double x=Math.clamp(t,0,1);
        return x*x*(3-2*x);
    }

    private static Point mix(Point a, Point b, double x) {
        return a.to(b,ease(x));
    }

    private static Point reachable(Point start, Point wanted, double segment) {
        Point span=wanted.sub(start);
        return span.length()>segment*2-.08 ? start.add(span.unit().scale(segment*2-.08)):wanted;
    }

    // Bend in the plane of the limb and its pole, keeping both segments rigid.
    private static Point joint(Point start, Point end, Point pole, double radius) {
        Point span = end.sub(start);
        Point axis = span.unit();
        Point normal=pole.sub(axis.scale(axis.dot(pole)));
        if (normal.length()<1.e-6) {
            var fallback=new Point(1,0,0);
            normal=fallback.sub(axis.scale(axis.dot(fallback)));
        }
        return start.to(end,.5).add(normal.unit().scale(sqrt(max(0,radius*radius-span.dot(span)*.25))));
    }

    private Leg leg(int side, boolean moving, double phase, double stride, double grade) {
        Point hip=waist.add(new Point(side*3.25,side*.95,0));
        Gait.Foot foot=Gait.foot(phase,stride,6.35);
        double slope=moving && stride>0 ? grade/stride/1.5:0;
        double forward=moving ? foot.along():side*3.4;
        double lift=moving ? foot.lift():0;
        Point goal=new Point(side*4.6,forward,2.4+lift+forward*slope);
        Point ankle=reachable(hip,goal,LEG);
        Point knee=joint(hip,ankle,new Point(side*.24,1,.1),LEG);
        double tilt=moving && !foot.planted() ? sin(phase*2*PI)*.21:0;
        Point toe=ankle.add(new Point(side*.24,1,slope+tilt).unit().scale(5.65));
        return new Leg(hip,knee,ankle,toe);
    }

    private static Arm arm(Point shoulder, Point wanted, int side) {
        Point hand=reachable(shoulder,wanted,ARM);
        return new Arm(shoulder,joint(shoulder,hand,new Point(side*.74,-1,-.38),ARM),hand);
    }

    Point mount(double x, double y, double z) {
        return chest.add(across.scale(x)).add(forward.scale(y)).add(spine.scale(z));
    }

    ArcherPose() {
        this(Action.IDLE,0,0,0,0);
    }

    // Work in the same rig for every clip. World travel is divided by the projection scale
    // so the velocity of the planted shoe cancels the velocity of the map anchor.
    ArcherPose(Action action, double phase, double stride, double grade, int shot) {
        this.action=action;
        double t=Math.clamp(phase,0,1), s=sin(2*PI*t), c=cos(2*PI*t);
        boolean moving=action==Action.WALK;
        double localStride=stride/1.5;
        int frame=Math.clamp(shot,0,BowArt.SAMPLES-1);
        double raising=action==Action.SHOOT
                ? frame<=15 ? ease(frame/15.):1-ease((frame-15)/32.)
                :0;
        double recoil=action==Action.SHOOT && frame>=16 ? sin(PI*Math.clamp((frame-16)/8.,0,1)):0;
        double event=sin(PI*t), sway=(1-c)*.5, twice=sin(4*PI*t);
        boolean idle=action==Action.IDLE;
        double bend=.064+(moving ? .15+.035*s:action==Action.SHOOT ? -.05*raising+.06*recoil:
                action==Action.HURT ? -.28*event:action==Action.HEAL ? .24*event:idle ? .066*s+.056*sway:.033*s);
        double twist=.31+(moving ? -.24+.18*s:action==Action.SHOOT ? .29*raising-.11*recoil:
                action==Action.WIPE ? .21*event:idle ? .105*s+.061*sway:.036*s);
        double lean=moving ? .58*s:idle ? 1.07*s+.42*sway:.32*s;
        double height=28.5+(moving ? -.2+.46*cos(4*PI*t):idle ? .43*s-.75*sway:.45*s);
        if(moving) {
            double advance=max(abs(Gait.foot(t,localStride,0).along()),abs(Gait.foot(t+.5,localStride,0).along()));
            // The landing knee flexes rather than stretching an ankle away from its world contact.
            height=min(height,2.4+sqrt(max(1,25.9*25.9-pow(advance+1.15,2))));
        } else if(action==Action.HURT || action==Action.HEAL) {
            height-=1.75*event;
        }
        if(!moving) {
            double horizontal=hypot(abs(lean)+1.35,2.45+(action==Action.HURT ? 1.32*event:0));
            height=min(height,2.4+sqrt(max(1,26.42*26.42-horizontal*horizontal)));
        }
        waist=new Point(lean,action==Action.HURT ? -1.32*event:0,height);
        leftLeg=leg(1,moving,t,localStride,grade);
        rightLeg=leg(-1,moving,t+.5,localStride,grade);

        spine=new Point(0,sin(bend),cos(bend));
        Point front=new Point(0,cos(bend),-sin(bend));
        across=new Point(cos(twist),0,0).add(front.scale(sin(twist)));
        forward=front.scale(cos(twist)).add(new Point(-sin(twist),0,0));
        chest=waist.add(spine.scale(14.35));
        head=chest.add(spine.scale(8.9)).add(front.scale(1.35));
        headTurn=.045+(action==Action.HURT ? .35*event:action==Action.WIPE ? -.3*event:idle ? .15*s+.085*sway:.055*s);
        quiverBase=mount(3,-7,-15);
        quiver=mount(-9.1,-6,3.4);

        Point shoulder=mount(7.25,0,0), other=mount(-7.25,0,0);
        Point ready=shoulder.add(new Point(5.1,8.5,-16.35));
        Point rest=other.add(new Point(-.3,5.4,-17.3));
        Point grip=ready, fingers=rest;
        double slope=.51, bank=.52;
        if(idle) {
            grip=ready.add(new Point(-.52*sway,1.08*s+1.15*sway,1.01*twice+.76*sway));
            fingers=rest.add(new Point(-.72*sway,-1.45*s,.83*twice-.94*sway));
            slope+=.085*s+.12*sway;
            bank+=.070*twice;
        } else if(moving) {
            grip=shoulder.add(new Point(3.9,8.3+3.1*c,-15.75+.70*s));
            fingers=other.add(new Point(-.51,5.4-8.2*c,-16.4-.92*s));
            slope=.73+.07*s;
        } else if(action==Action.SHOOT) {
            Point aim=mount(5.0,17.4,-7.1);
            grip=mix(ready,aim,raising).add(new Point(0,-1.34*recoil,.48*recoil));
            slope=.51+.35*raising;
            bank=.52-.37*raising;
        } else if(action==Action.HURT) {
            grip=mix(ready,mount(10.0,2.1,-13),event);
            fingers=mix(rest,mount(-9.0,10.3,-6),event);
            slope+=.52*event;
        } else if(action==Action.WIPE) {
            fingers=mix(rest,head.add(new Point(-3.75,4.0,3.6)),event);
        } else if(action==Action.STRETCH) {
            fingers=mix(rest,mount(-15,-1,-3.3),event);
        } else if(action==Action.HEAL) {
            fingers=mix(rest,mount(5.3,6.9,-8.6),event);
        }
        left=arm(shoulder,grip,1);
        bowAxis=new Point(0,sin(slope),cos(slope));
        bowFront=new Point(sin(bank),cos(bank)*cos(slope),-cos(bank)*sin(slope));

        Point nock=null, shaft=null, point=null;
        double draw=0;
        if(action==Action.SHOOT) {
            Point rail=left.hand.add(bowAxis.scale(1.2));
            Point shotAxis=new Point(0,1,-.068).unit();
            // The shaft passes through a single rest on the bow throughout the pull.
            // Nocking and drawing change length behind the bow, not the aiming slope.
            Point seated=rail.sub(shotAxis.scale(7.7));
            Point cheek=rail.sub(shotAxis.scale(15.1));
            Point pick=quiver.add(quiver.sub(quiverBase).unit().scale(6.6));
            Point raised=mount(-5.4,1.9,11.1);
            if(frame<4) {
                fingers=mix(rest,pick,frame/4.);
            } else if(frame<7) {
                fingers=mix(pick,raised,(frame-4)/3.);
            } else if(frame<10) {
                fingers=mix(raised,seated,(frame-7)/3.);
            } else if(frame<BowArt.RELEASE) {
                draw=ease((frame-10)/5.);
                fingers=seated.to(cheek,draw);
            } else if(frame<23) {
                fingers=mix(cheek,mount(-9.7,-2.7,-2.3),(frame-16)/7.);
            } else {
                fingers=mix(mount(-9.7,-2.7,-2.3),rest,(frame-23)/24.);
            }
            right=arm(other,fingers,-1);
            if(frame>=4 && frame<BowArt.RELEASE) {
                shaft=right.hand;
                if(frame>=10) {
                    nock=shaft;
                    Point axis=rail.sub(shaft).unit();
                    point=shaft.add(axis.scale(23));
                } else {
                    double turn=ease((frame-4)/6.);
                    Point axis=new Point(0,turn,-(1-turn)).unit();
                    point=shaft.add(axis.scale(19+4*turn));
                }
            }
        } else {
            right=arm(other,fingers,-1);
        }
        stringNock=nock;
        arrow=shaft;
        tip=point;
        tension=draw;
    }
    private record Fall(Point from, Point to, double cos, double sin) {
        Point axis(Point a) {
            return new Point(a.side,a.forward*cos+a.up*sin,a.up*cos-a.forward*sin);
        }

        Point move(Point a) {
            return to.add(axis(a.sub(from)));
        }

        Arm move(Arm arm) {
            return new Arm(move(arm.shoulder),move(arm.elbow),move(arm.hand));
        }

        Leg move(Leg leg) {
            return new Leg(move(leg.hip),move(leg.knee),move(leg.ankle),move(leg.toe));
        }
    }

    private ArcherPose(ArcherPose live, Fall fall, boolean arrowGrip) {
        action=live.action;
        waist=fall.move(live.waist);
        chest=fall.move(live.chest);
        head=fall.move(live.head);
        across=fall.axis(live.across);
        forward=fall.axis(live.forward);
        spine=fall.axis(live.spine);
        leftLeg=fall.move(live.leftLeg);
        rightLeg=fall.move(live.rightLeg);
        left=fall.move(live.left);
        right=fall.move(live.right);
        quiverBase=fall.move(live.quiverBase);
        quiver=fall.move(live.quiver);
        bowAxis=fall.axis(live.bowAxis);
        bowFront=fall.axis(live.bowFront);
        headTurn=live.headTurn;
        stringNock=arrowGrip && live.stringNock!=null ? fall.move(live.stringNock):null;
        arrow=arrowGrip && live.arrow!=null ? fall.move(live.arrow):null;
        tip=arrowGrip && live.tip!=null ? fall.move(live.tip):null;
        tension=stringNock!=null ? live.tension:0;
    }

    static ArcherPose fall(ArcherPose live, double phase) {
        if(phase<=0) return live;
        double drop=ease(phase), pitch=1.54*ease((phase-.08)/.88);
        Point waist=live.waist.to(new Point(live.waist.side(),live.waist.forward()+4.55,3.8),drop);
        Fall fall=new Fall(live.waist,waist,cos(pitch),sin(pitch));
        double floor=0;
        for(Point p:new Point[]{live.leftLeg.toe,live.rightLeg.toe,live.leftLeg.ankle,live.rightLeg.ankle,
                live.leftLeg.knee,live.rightLeg.knee,live.left.hand,live.right.hand,live.left.elbow,live.right.elbow,
                live.head,live.chest}) {
            floor=min(floor,fall.move(p).up);
        }
        // Ground contact displaces the shared model instead of clamping each limb independently.
        if(floor<0) fall=new Fall(live.waist,waist.add(UP.scale(-floor)),cos(pitch),sin(pitch));
        return new ArcherPose(live,fall,phase<.26);
    }
}
