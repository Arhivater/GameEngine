package GamePackage;

import static java.lang.Math.*;

/** The worker's own space: across to his left, forward and up; no camera or game state. */
final class WorkerPose {
    enum Action {IDLE, STRETCH, WIPE, WALK, CARRY, CART, CHOP, MINE, UNLOAD,
        BUILD, REPAIR, RESTORE, DIG, SEARCH, SHORE, LAMP, TORCH, LOAD, INSTALL,
        HURT, HEAL, ATTACK, HOLD, DEATH}
    enum Prop {NONE, AXE, PICK, HAMMER, SHOVEL, WOOD, GOLD, CRYSTAL, LANTERN, TORCH, CART, SPEAR}

    static final double WORLD_PIXELS=1.43;
    static final double THIGH=13.7, SHIN=13.1, UPPER=9.6, FORE=9.1;
    static final Point UP=new Point(0,0,1), FORWARD=new Point(0,1,0), ACROSS=new Point(1,0,0);
    record Point(double side, double forward, double up) {
        Point add(Point p) { return new Point(side+p.side,forward+p.forward,up+p.up); }
        Point sub(Point p) { return new Point(side-p.side,forward-p.forward,up-p.up); }
        Point scale(double k) { return new Point(k*side,k*forward,k*up); }
        Point to(Point p,double t) { return add(p.sub(this).scale(t)); }
        double dot(Point p) { return side*p.side+forward*p.forward+up*p.up; }
        double length() { return sqrt(dot(this)); }
        Point unit() {
            double length=length();
            return length<1e-8 ? FORWARD:scale(1/length);
        }
        Point cross(Point p) {
            return new Point(forward*p.up-up*p.forward,up*p.side-side*p.up,side*p.forward-forward*p.side);
        }
    }
    record Leg(Point hip, Point knee, Point ankle, Point toe, boolean planted) {}
    record Arm(Point shoulder, Point elbow, Point hand) {}
    private record Reach(Point joint, Point end) {}
    private record Goal(double bend, double yaw, double drop, double shift, double gaze,
                        Point primary, Point assist, Point grip, boolean twoHands) {}

    final Action action;
    private final Action toolAction;
    final double phase, headTurn, pelvicYaw;
    final boolean loaded;
    final Point waist, chest, head, across, forward, spine, gripAxis;
    final Arm left, right;
    final Leg leftLeg, rightLeg;

    WorkerPose(Action action, double phase, double stride, boolean loaded) {
        this(action,phase,stride,loaded,0,0);
    }

    WorkerPose(Action action,double phase,double stride,boolean loaded,int damage) {
        this(action,phase,stride,loaded,damage,0);
    }

    WorkerPose(Action action,double phase,double stride,boolean loaded,int damage,double grade) {
        this.action=action;
        toolAction=action;
        this.phase=Math.clamp(phase,0,1);
        this.loaded=loaded;
        double t=this.phase, s=sin(2*PI*t), c=cos(2*PI*t);
        boolean moving=travels(action) && stride>0;
        double length=Math.clamp(stride>0 ? stride:60,40,85)/WORLD_PIXELS;
        Gait.Foot lf=Gait.foot(t,length,loaded ? 4.5:6.7);
        Gait.Foot rf=Gait.foot(t+.5,length,loaded ? 4.5:6.7);
        double distance=moving ? max(abs(lf.along()),abs(rf.along())):0;
        double kneeRoom=moving ? sqrt(max(1,25.9*25.9-pow(distance+1.6,2)))+2.4:27;
        double down=moving ? (loaded ? 1.25:0)+.7*(1-cos(4*PI*t)) : 0;
        var goal=goal(action,t,s,c);
        double height=(moving ? 26.35:27.76)+(.32*s)-down-goal.drop-Math.clamp(damage,0,3)*.51;
        if (moving) {
            height=min(height,kneeRoom);
        }
        waist=new Point(moving ? .58*s:.55*s,goal.shift,height);
        double bend=goal.bend+(action==Action.DEATH ? 0:Math.clamp(damage,0,3)*.035), yaw=goal.yaw;
        spine=new Point(moving ? -.038*s:.03*c,sin(bend),cos(bend)).unit();
        Point untwisted=spine.cross(ACROSS).unit();
        Point level=untwisted.cross(spine).unit();
        across=level.scale(cos(yaw)).add(untwisted.scale(sin(yaw)));
        forward=untwisted.scale(cos(yaw)).sub(level.scale(sin(yaw)));
        pelvicYaw=moving ? -.18*s : yaw*.32-.035*c;
        chest=waist.add(spine.scale(14.55));
        head=chest.add(spine.scale(8.7)).add(forward.scale(1.05));
        headTurn=goal.gaze;
        leftLeg=leg(1,lf,moving,t,action,grade,length);
        rightLeg=leg(-1,rf,moving,t+.5,action,grade,length);
        Point axis=goal.grip.unit();
        if (goal.twoHands) {
            Point h=mount(goal.primary.side,goal.primary.forward,goal.primary.up);
            Point separation=axis.scale(5.2);
            if (action==Action.CARRY || action==Action.CART || action==Action.UNLOAD ||
                    action==Action.INSTALL || action==Action.LOAD || action==Action.LAMP) {
                separation=mount(goal.assist.side,goal.assist.forward,goal.assist.up).sub(h);
            }
            // Project the whole grip into the intersection of both reachable
            // volumes. Never shorten one arm or let a hand leave the shaft.
            h = reachableGrip(h, separation);
            right=arm(-1,h);
            left=arm(1,h.add(separation));
            gripAxis=axis;
        } else {
            Point r=mount(goal.primary.side,goal.primary.forward,goal.primary.up);
            Point l=mount(goal.assist.side,goal.assist.forward,goal.assist.up);
            if(action==Action.DEATH) {
                double settle=smooth((t-.37)/.61);
                r=r.to(new Point(-13.0,chest.forward+9.75,2.7),settle);
                l=l.to(new Point(12.8,chest.forward+7.78,2.45),settle);
                r=new Point(r.side,r.forward,max(2.15,r.up));
                l=new Point(l.side,l.forward,max(2.15,l.up));
            }
            right=arm(-1,r);
            left=arm(1,l);
            gripAxis=axis;
        }
    }

    private WorkerPose(WorkerPose live, WorkerPose target, double blend) {
        action=Action.DEATH;
        toolAction=live.toolAction;
        phase=target.phase;
        loaded=live.loaded;
        waist=live.waist.to(target.waist,blend);
        spine=live.spine.to(target.spine,blend).unit();
        Point rough=live.across.to(target.across,blend).unit();
        forward=spine.cross(rough).unit();
        across=forward.cross(spine).unit();
        chest=waist.add(spine.scale(14.55));
        head=chest.add(spine.scale(8.7)).add(forward.scale(1.05));
        headTurn=lerp(live.headTurn,target.headTurn,blend);
        pelvicYaw=lerp(live.pelvicYaw,target.pelvicYaw,blend);
        leftLeg=blendLeg(live.leftLeg,target.leftLeg,blend);
        rightLeg=blendLeg(live.rightLeg,target.rightLeg,blend);
        gripAxis=live.gripAxis.to(target.gripAxis,blend).unit();
        Point hand = live.right.hand.to(target.right.hand, blend);
        if (phase <= .40 && twoHandedStrike(toolAction)) {
            Point separation = gripAxis.scale(5.2);
            hand = reachableGrip(hand, separation);
            left = arm(1, hand.add(separation));
        } else {
            left = arm(1, live.left.hand.to(target.left.hand, blend));
        }
        right = arm(-1, hand);
    }

    static WorkerPose fall(WorkerPose live, double phase) {
        if (phase<=0) return live;
        var down=new WorkerPose(Action.DEATH,phase,0,live.loaded);
        if (phase>=.78) return down;
        return new WorkerPose(live,down,smooth(phase/.78));
    }

    static boolean travels(Action a) {
        return a==Action.WALK || a==Action.CARRY || a==Action.CART;
    }

    private static double lerp(double a,double b,double t) { return a+(b-a)*t; }
    private static double smooth(double t) {
        t=Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }

    Point mount(double x,double y,double z) {
        return chest.add(across.scale(x)).add(forward.scale(y)).add(spine.scale(z));
    }
    private Point hip(int sign) {
        return waist.add(new Point(sign*3.65*cos(pelvicYaw),sign*3.65*sin(pelvicYaw),0));
    }
    private static Reach hinge(Point start,Point end,Point pole,double a,double b) {
        Point delta=end.sub(start), axis=delta.unit();
        double raw=delta.length();
        double len=Math.clamp(raw,abs(a-b)+.02,a+b-.02);
        Point norm=pole.sub(axis.scale(axis.dot(pole)));
        if (norm.length()<.001) {
            norm=ACROSS.sub(axis.scale(axis.side));
        }
        double along=(a*a-b*b+len*len)/(2*len);
        Point joint=start.add(axis.scale(along)).add(norm.unit().scale(sqrt(max(0,a*a-along*along))));
        return new Reach(joint,len==raw ? end:start.add(axis.scale(len)));
    }

    private static Point limit(Point target,Point center,double length) {
        Point d=target.sub(center);
        return d.length()>length ? center.add(d.unit().scale(length)):target;
    }

    private Point reachableGrip(Point hand, Point separation) {
        Point right = mount(-7.9, .05, -.65);
        Point left = mount(7.9, .05, -.65).sub(separation);
        for (int i = 0; i < 8; i++) {
            hand = limit(limit(hand, right, UPPER + FORE - .04), left, UPPER + FORE - .04);
        }
        return hand;
    }

    boolean usesGripSupport() {
        return twoHandedStrike(action);
    }

    private Arm arm(int side, Point target) {
        Point sh=mount(side*7.9,.05,-.65);
        Point pole=new Point(side*.78,-.9,-.47);
        if (side == 1 && usesGripSupport()) {
            // Lead the supporting elbow around the front of the ribs rather than
            // folding the upper arm through the chest on a cross-body backswing.
            pole = across.scale(.85).add(forward.scale(1.43)).sub(spine.scale(.29));
        }
        if (action==Action.DEATH) pole=new Point(side*.85,.17,.42);
        var reach=hinge(sh,target,pole,UPPER,FORE);
        return new Arm(sh,reach.joint,reach.end);
    }
    private Leg blendLeg(Leg a,Leg b,double blend) {
        Point hip=a.hip.to(b.hip,blend);
        Point end=a.ankle.to(b.ankle,blend);
        Point pole=a.knee.sub(a.hip).to(b.knee.sub(b.hip),blend);
        Reach reach=hinge(hip,end,pole,THIGH,SHIN);
        return new Leg(hip,reach.joint,reach.end,reach.end.add(a.toe.sub(a.ankle).to(b.toe.sub(b.ankle),blend)),false);
    }

    private Leg leg(int sign,Gait.Foot foot,boolean moving,double cycle,Action action,double grade,double stride) {
        double f=sign==1 ? -1.65:2.5;
        double x=sign*5.2, y=f, z=2.55, toes=-.98;
        boolean planted=true;
        Point pole=new Point(sign*.20,1,-.10);
        if (moving) {
            y=foot.along();
            z+=foot.lift()+grade*foot.along()/(stride*1.24);
            planted=foot.planted();
            if (!planted) toes+=Gait.ankleRoll(cycle)*.35;
        } else if (action==Action.DEATH) {
            double t=smooth((phase-.16)/.84);
            x+=sign*2.7*t;
            y=lerp(f,sign==1 ? -23:-19,t);
            z=lerp(z,2.4,t);
            pole=new Point(sign*.17,1,lerp(-.10,1.05,t));
            toes=lerp(toes,-.85,t);
        }
        Point h=hip(sign);
        var reach=hinge(h,new Point(x,y,z),pole,THIGH,SHIN);
        Point end=reach.end;
        return new Leg(h,reach.joint,end,end.add(new Point(sign*.7,5.25,toes)),planted);
    }

    // Contact is at .50, the existing work event for repair/extraction. Each cycle
    // loads, strikes, takes the weight back and resets without snapping at the seam.
    private static final double[] STRIKE_TIME = {0, .13, .31, .50, .61, .78, 1};
    private record Strike(double bend, double yaw, double drop, double shift, Point hand, Point axis) {
        Strike blend(Strike next, double f) {
            return new Strike(lerp(bend, next.bend, f), lerp(yaw, next.yaw, f), lerp(drop, next.drop, f),
                    lerp(shift, next.shift, f), hand.to(next.hand, f), swingAxis(axis, next.axis, f));
        }
    }

    private static Point swingAxis(Point a, Point b, double f) {
        double arc = acos(Math.clamp(a.dot(b), -1, 1));
        if (arc < .001) {
            return a.to(b, f).unit();
        }
        double scale = sin(arc);
        return a.scale(sin((1-f)*arc)/scale).add(b.scale(sin(f*arc)/scale)).unit();
    }

    private static Strike key(double bend, double yaw, double drop, double shift,
                              double x, double y, double z, double ax, double ay, double az) {
        return new Strike(bend, yaw, drop, shift, new Point(x, y, z), new Point(ax, ay, az).unit());
    }

    private static final Strike[] CONSTRUCTION = {
        key(.18,.04,.65,.25, -7, 7,-9, -.06,.42,.90),
        key(.10,.18,.54,0, -8, 4,-4, -.14,.13,.98),
        key(-.04,.35,.72,-.9, -9, 2, 6, -.22,-.42,.88),
        key(.35,-.20,2.1,1.9, -4.4,12,-9, .06,.96,-.24),
        key(.29,-.10,1.65,1.24, -5.2,9.7,-6.8, .03,.84,.54),
        key(.22,-.02,1.0,.62, -6.4,7.8,-9.6, -.11,.55,.83)
    };
    private static final Strike[] REPAIR = {
        key(.23,.03,.82,.59, -6.5,8,-11, .0,.65,.76),
        key(.22,.10,.79,.53, -7,7,-9, -.06,.54,.84),
        key(.15,.16,.68,.26, -7.5,5.3,-1.7, -.16,.22,.96),
        key(.33,-.11,1.52,1.16, -5,11,-10.4, .04,.98,-.19),
        key(.26,-.04,1.02,.92, -5.7,9.2,-8.5, -.03,.89,.45),
        key(.25,.02,.91,.72, -6.1,8.5,-11.4, -.08,.69,.72)
    };
    private static final Strike[] PICK = {
        key(.26,.09,1.0,.20, -7.3,6.0,-11, .06,.60,.80),
        key(.13,.25,.68,-.25, -7.9,4.0,-4, -.06,.29,.95),
        key(-.09,.37,.79,-1.12, -6.1,2.1,8.2, .11,-.26,.96),
        key(.59,-.19,3.8,2.3, -4.3,12.7,-15.8, .09,.77,-.63),
        key(.53,-.14,3.07,1.93, -4.9,11.45,-13.7, .07,.81,-.58),
        key(.34,.0,1.51,.85, -6.3,8.6,-10.6, .01,.82,.57)
    };
    private static final Strike[] DIGGING = {
        key(.28,.11,1.2,.36, -7.2,7,-11, .03,.64,.77),
        key(.19,.21,.97,.03, -7.8,5.5,-6, -.06,.37,.92),
        key(.02,.29,1.02,-.58, -6.6,3.7,4.5, .08,-.24,.96),
        key(.62,-.13,4.3,2.45, -4.3,12,-17.35, .04,.73,-.68),
        key(.55,-.10,3.7,2.21, -4.95,10.6,-15.0, .08,.87,-.48),
        key(.38,.01,2.03,1.25, -5.9,8.8,-11.6, -.02,.89,.45)
    };
    private static final Strike[] CHOPPING = {
        key(.16,.15,.98,.30, -7.5,7.5,-11, .26,.41,.88),
        key(.10,.38,.72,-.10, -8.4,4.2,-7, .37,.18,.91),
        key(.08,.58,.91,-.76, -7.4,2.4,2.5, -.13,-.25,.95),
        key(.26,-.48,2.9,1.6, -4.9,14,-12.1, .27,.47,.84),
        key(.29,-.52,2.2,1.1, -2.9,12.3,-13.6, .44,.53,.73),
        key(.21,-.14,1.37,.46, -4.9,9.1,-13, .36,.54,.76)
    };

    static boolean hasWorkStrike(Action action) {
        return switch (action) {
            case BUILD, REPAIR, RESTORE, MINE, CHOP, DIG -> true;
            default -> false;
        };
    }

    private static boolean twoHandedStrike(Action action) {
        return action == Action.MINE || action == Action.CHOP || action == Action.DIG;
    }

    Point workToolSide() {
        return workToolSide(gripAxis);
    }

    Point workToolSide(Point axis) {
        if (!hasWorkStrike(toolAction)) {
            return null;
        }
        // The blade profile follows the stroke, not camera angle or an UP-threshold flip.
        return toolAction == Action.CHOP ? FORWARD.sub(axis.scale(axis.dot(FORWARD))).unit()
                : ACROSS.cross(axis).unit();
    }

    private static Goal workStrike(Action action, double phase) {
        Strike[] keys = switch (action) {
            case BUILD, RESTORE -> CONSTRUCTION;
            case REPAIR -> REPAIR;
            case MINE -> PICK;
            case CHOP -> CHOPPING;
            case DIG -> DIGGING;
            default -> throw new IllegalArgumentException(action.name());
        };
        int i = 0;
        while (i + 1 < keys.length && phase >= STRIKE_TIME[i + 1]) {
            i++;
        }
        double t = (phase - STRIKE_TIME[i]) / (STRIKE_TIME[i + 1] - STRIKE_TIME[i]);
        // Slow gathering of weight, accelerating downstroke, quick initial recoil.
        double f = i == 2 ? t*t*(1.68-.68*t) : i == 3 ? 1-pow(1-t,2) : smooth(t);
        Strike hit = keys[i].blend(keys[(i + 1) % keys.length], f);
        boolean twoHands = twoHandedStrike(action);
        double heavy = action == Action.RESTORE ? 1.13 : 1;
        Point brace = new Point(5.5, 9.0 + hit.shift * 1.75, -12.0 - hit.drop * .8);
        return new Goal(hit.bend * heavy, hit.yaw, hit.drop * heavy, hit.shift,
                -hit.yaw * .64, hit.hand, brace, hit.axis, twoHands);
    }

    private static Goal goal(Action action,double p,double s,double c) {
        Point idleR=new Point(-9.45,3.8+.45*s,-16.1+.36*c);
        Point idleL=new Point(9.25,2.9-.48*s,-16.6-.42*c);
        double oscillate=(1-cos(2*PI*p))*.5;
        double gather=smooth(p/.37)*(1-smooth((p-.61)/.39));
        double swing;
        if(p<.31) swing=smooth(p/.31);
        else if(p<.5) swing=lerp(1,.08,smooth((p-.31)/.19));
        else if(p<.67) swing=lerp(.08,.27,smooth((p-.50)/.17));
        else swing=.27*(1-smooth((p-.67)/.33));
        double impact=sin(PI*smooth(p));
        return switch(action) {
            case IDLE -> new Goal(.045+.02*c,.075+.036*s,0,0,.08*s,idleR,idleL,
                new Point(-.10,.35,.93),false);
            case STRETCH -> new Goal(-.09*oscillate,.15*s,-.6*oscillate,-.3,-.17*s,
                idleR.to(new Point(-13,-1,8),oscillate),idleL.to(new Point(13,-1,7),oscillate),UP,false);
            case WIPE -> new Goal(.11+.13*oscillate,-.06-.18*oscillate,.7*oscillate,.7,.25*s,
                idleR.to(new Point(-1.4,6.8,7.3),oscillate),idleL,UP,false);
            case HOLD -> new Goal(.11,.08+.04*s,.6+.24*c,0,-.11*s,
                new Point(-8,8.5,-11),new Point(7,8,-12),new Point(.08,.47,.88),false);
            case WALK -> new Goal(.115+.023*c,.2*s,0,0,-.045*s,
                new Point(-9,2.0+8*c,-15.6+2.6*s),new Point(9,2.0-8*c,-15.6-2.6*s),
                new Point(-.14,.28+.44*c,.88),false);
            case CARRY -> new Goal(.23+.04*c,.11*s,.8,.65,-.08*s,
                new Point(-4.65,11.2,-11.25+.35*s),new Point(4.65,11.1,-11.7-.35*s),FORWARD,true);
            case CART -> new Goal(.33+.02*c,.035*s,1.1,.35,-.08*s,
                new Point(-5.65,-9.0,-13.7+.24*s),new Point(5.65,-9.0,-13.7+.24*s),FORWARD,true);
            case CHOP, MINE, BUILD, REPAIR, RESTORE, DIG -> workStrike(action, p);
            case SEARCH, SHORE -> {
                double heavy=action==Action.SEARCH ? .76:.92;
                double turn=action==Action.SHORE ? -.27 : .10;
                yield new Goal(.18+(action==Action.SEARCH ? .34:.57)*impact,turn+.23*s,2.1*impact,
                    1.4*impact,action==Action.SEARCH ? .31*s:.08,
                    new Point(-5+.7*s,7.9+7.2*impact,-10+8*heavy*swing-5.8*impact),idleL,
                    new Point(-.18,.32+.43*impact,.95-1.79*impact),true);
            }
            case UNLOAD -> new Goal(.27+.6*gather,.20*s,3*gather,1.0*gather,.09*s,
                new Point(-4.65,10+6*gather,-10.5-6*gather),
                new Point(4.65,10+6*gather,-10.5-6*gather),FORWARD,true);
            case LOAD -> new Goal(.24+.63*oscillate,.14*s,4.7*oscillate,1.3*oscillate,.12*s,
                new Point(-4.4,9+6*oscillate,-9.6-6.1*oscillate),
                new Point(4.4,9+6*oscillate,-9.6-6.1*oscillate),FORWARD,true);
            case LAMP, INSTALL -> new Goal(.26+.51*gather,-.12*s,4*gather,1.35*gather,-.05*s,
                new Point(-4.4,10+4*gather,-9.5-6*gather),
                new Point(4.25,10+4*gather,-9.5-6*gather),FORWARD,true);
            case TORCH -> new Goal(.06+.16*oscillate,-.31+.13*s,1.2*oscillate,.55,.18*s,
                new Point(-8+2*s,10+2*gather,-8+11*oscillate),idleL,
                new Point(-.11,.25,.96),false);
            case HURT -> new Goal(-.28*gather+.07,-.44*gather,2.1*gather,-2.8*gather,.36*gather,
                idleR.to(new Point(-11,-1,-9),gather),idleL.to(new Point(7,11,-7),gather),UP,false);
            case HEAL -> new Goal(.19+.15*oscillate,.26*s,.9*oscillate,.3,.2*s,
                idleR.to(new Point(4.2,7,-8),oscillate),idleL.to(new Point(-4.7,7,-10),oscillate),UP,false);
            case ATTACK -> new Goal(.07+.49*impact,-.36+.63*gather,1.25*impact,1.5*impact,.06,
                new Point(-6.3,1+15*impact,-9.5+5*swing),new Point(6,10,-10),
                new Point(.12,.28+.88*impact,.92-.68*impact),true);
            case DEATH -> {
                double drop=smooth((p-.20)/.63), land=smooth((p-.54)/.45);
                yield new Goal(.06+1.42*land,.04+.18*land,20.0*drop,3.4*land,.05+.25*land,
                    new Point(-8.9,1.2-11*land,-14+15*land),new Point(9.9,4-15*land,-14.5+15.2*land),
                    new Point(-.19,.25+.58*land,.94-.89*land),false);
            }
        };
    }
}
