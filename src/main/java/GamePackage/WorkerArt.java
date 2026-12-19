package GamePackage;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;

import static GamePackage.Art.*;
import static GamePackage.PixelArt.shade;
import static GamePackage.WorkerPose.*;
import static java.lang.Math.*;

/** Renders material and props on the WorkerPose rig; a camera only projects it. */
final class WorkerArt {
    enum Layer {BODY, CLOTHES, EQUIPPED, SKELETON}
    static final int WIDTH=192, HEIGHT=158, ANCHOR_X=96, ANCHOR_Y=116;
    static final int FOOT_X=ANCHOR_X, FOOT_Y=ANCHOR_Y;
    static final double WHEEL_CIRCUMFERENCE=14*PI*WORLD_PIXELS;
    static final Point PARKED_HANDLES=new Point(0,-8.4,22);
    private static final Point CART_AXLE=new Point(0,-26.4,7.55);
    private static final int INK=0x1d1924, SEAM=0x392937, WOOD=0x8c542d, WOOD_DARK=0x503427;
    private static final int HIDE=0x774632, HIDE_LIGHT=0xc18450, LINEN=0xc8ad7b, LIGHT_LINEN=0xead6a4;
    private static final int PANTS=0x555043, IRON=0x6e7c89, STEEL=0xbeccd1, BONE=0xb9a687;
    private static final double[] RING_S={-.60,.58,1,1,.59,-.60,-1,-1};
    private static final double[] RING_F={1,1,.55,-.56,-1,-1,-.57,.57};
    private record Part(double z, Runnable brush) {}
    private record Face(int color, Point[] points, Point center) {}

    private final WorkerPose p;
    private final Graphics2D g;
    private final int direction, beard, hairline, eyeColor, damage, skin, hair, cloth, clothDark, clothLight;
    private final double noseShape, chinShape, brow;
    private final boolean militia, foreman, portraitDetail;
    private final Layer layer;
    private final double fx,fy;
    private final ArrayList<Part> parts=new ArrayList<>();

    private WorkerArt(Graphics2D g,WorkerPose p,int angle,Layer layer,TeamLivery livery,int identity,int damage,boolean militia) {
        this(g,p,angle,layer,livery,identity,damage,militia,false);
    }

    private WorkerArt(Graphics2D g, WorkerPose p, int angle, Layer layer, TeamLivery livery,
                      int identity, int damage, boolean militia, boolean portraitDetail) {
        this.g=g;
        this.p=p;
        this.portraitDetail=portraitDetail;
        this.layer=layer;
        int preset=Math.floorMod(identity,9360), features=preset/13;
        int tone=Math.floorMod(preset,5);
        // Keep the foreman archetype in the stable appearance rotation. No actor, map or save ID changes.
        foreman = layer != Layer.SKELETON && features % 7 == 0 && (features != 0 || preset == 0);
        beard = foreman ? 0 : preset % 13;
        hairline = foreman ? 1 : features / 180 % 4;
        noseShape=(features/5%4-1.5)*.49;
        chinShape=(features/20%3-1)*.43;
        brow=(features/60%3-1)*.27;
        eyeColor = foreman ? 0x80969b : new int[]{0x4e3431,0x537993,0x526d42,0x727d86,0x806039}[features%5];
        this.direction=Math.floorMod(angle,16);
        this.damage=Math.clamp(damage,0,3);
        this.militia=militia;
        fx=cos(direction*PI/8);
        fy=sin(direction*PI/8);
        skin=new int[]{0xc78652,0xc17e51,0xd19361,0xaf7450,0xc28962}[tone];
        hair = foreman ? new int[]{0x77523a, 0x75563c, 0x805941, 0x6d503e, 0x795b43}[tone]
                : new int[]{0x493024, 0x684329, 0x393136, 0x76452c, 0x776a57}[tone];
        cloth=livery.paint(0x356496);
        clothDark=livery.paint(0x203650);
        clothLight=livery.paint(0x668eb7);
    }

    static BufferedImage render(WorkerPose pose,int direction,Layer layer,Prop prop,TeamLivery livery,
                                int identity,int damage,boolean militia) {
        return render(pose,direction,layer,prop,livery,identity,damage,militia,pose.phase*60,Prop.NONE,prop==Prop.CART,false);
    }

    static BufferedImage render(WorkerPose pose,int direction,Layer layer,Prop prop,TeamLivery livery,
                                int identity,int damage,boolean militia,double wheelTravel,Prop cargo,boolean cart,boolean torch) {
        var image=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=PixelArt.pixels(image);
        g.scale(2,2);
        g.translate(ANCHOR_X,ANCHOR_Y);
        var art=new WorkerArt(g,pose,direction,layer,livery,identity,damage,militia);
        art.draw(prop,wheelTravel,cargo,cart,torch);
        g.dispose();
        return image;
    }

    static void detached(Graphics2D graphics, Prop prop, int direction, Point origin, Point axis, Point workSide) {
        Graphics2D g=(Graphics2D)graphics.create();
        var art=new WorkerArt(g,new WorkerPose(Action.HOLD,0,0,false),direction,Layer.EQUIPPED,TeamLivery.BLUE,0,0,false);
        if (prop==Prop.CART) {
            art.cart(origin,0,Prop.NONE);
            art.paintParts();
        }
        else if (load(prop)) art.cargo(prop,origin,axis);
        else art.tool(prop,origin,axis,workSide);
        g.dispose();
    }

    static void detachedCart(Graphics2D graphics,int direction,Point handles,double wheelTravel,Prop cargo) {
        var g=(Graphics2D)graphics.create();
        var art=new WorkerArt(g,new WorkerPose(Action.HOLD,0,0,false),direction,Layer.EQUIPPED,TeamLivery.BLUE,0,0,false);
        art.cart(handles,wheelTravel,cargo);
        art.paintParts();
        g.dispose();
    }

    static BufferedImage portrait(int identity,int damage,boolean militia,TeamLivery livery,int frame) {
        var image=new BufferedImage(160,160,BufferedImage.TYPE_INT_RGB);
        var bg=image.createGraphics();
        grad(bg,0x57392e,0x1d202a,0,0,160,160);
        oval(bg,0x46edb269,78,78,51,53);
        for(int i=0;i<8;i++) {
            double q=i*3;
            line(bg,0x21372b36,1,q,143,158,24+q);
        }
        bg.dispose();
        var g=PixelArt.pixels(image);
        g.scale(2,2);
        g.translate(77,338);
        g.scale(4.45,4.45);
        var pose=new WorkerPose(Action.IDLE,frame/16.,60,false);
        var rig=new WorkerArt(g,pose,3,Layer.CLOTHES,livery,identity,damage,militia,true);
        // Same head and shoulder mesh as the sprite, at portrait scale; no independent identity.
        rig.draw(Prop.NONE,0,Prop.NONE,false,false);
        g.dispose();
        return image;
    }

    private double depth(Point q) { return fy*q.forward()-fx*q.side(); }
    private double x(Point q) { return WORLD_PIXELS*(fy*q.side()+fx*q.forward()); }
    private double y(Point q) {
        return -1.24*q.up()+depth(q)*(.27+(WORLD_PIXELS*Game.PITCH-.27)*Math.clamp(1-q.up()/26.,0,1));
    }
    private double order(Point q) { return depth(q)+q.up()*.29; }
    private void part(Point q,Runnable brush) { parts.add(new Part(order(q),brush)); }
    private void ink(int color,double w,Point a,Point b) {
        line(g,color,w,x(a),y(a),x(b),y(b));
    }
    private void pad(int color,Point a,double w,double h) { oval(g,color,x(a),y(a),w,h); }
    private static Point at(Point c,Point along,Point front,Point up,double x,double y,double z) {
        return c.add(along.scale(x)).add(front.scale(y)).add(up.scale(z));
    }
    private Path2D projected(Point... q) {
        var path = new Path2D.Double();
        path.moveTo(x(q[0]),y(q[0]));
        for (int i=1;i<q.length;i++) path.lineTo(x(q[i]),y(q[i]));
        path.closePath();
        return path;
    }

    private void facet(int color, Point... q) {
        g.setColor(color(color));
        g.fill(projected(q));
    }

    private Point[] ring(Point c,Point side,Point nose,double width,double thick) {
        Point[] r=new Point[8];
        for(int i=0;i<8;i++) r[i]=c.add(side.scale(width*RING_S[i])).add(nose.scale(thick*RING_F[i]));
        return r;
    }

    /** Draw an octagonal volume in camera order. Small parts sort against other anatomy at their midpoint. */
    private void shell(Point[] upper,Point[] lower,int material) {
        outline(silhouette(upper, lower), 1.7f);
        fillShell(upper, lower, material);
    }

    private void fillShell(Point[] upper, Point[] lower, int material) {
        ArrayList<Face> faces=new ArrayList<>(10);
        faces.add(new Face(shade(material,21),upper,upper[0].to(upper[4],.5)));
        faces.add(new Face(shade(material,-31),lower,lower[0].to(lower[4],.5)));
        for(int i=0;i<8;i++) {
            int j=(i+1)&7;
            Point center=upper[i].to(upper[j],.5).to(lower[i].to(lower[j],.5),.5);
            int sun=(int)(RING_F[i]*9-RING_S[i]*13);
            faces.add(new Face(shade(material,sun-10+(i==0 ? 8:0)),new Point[]{upper[i],upper[j],lower[j],lower[i]},center));
        }
        faces.sort(Comparator.comparingDouble(f->order(f.center)));
        for (Face f : faces) facet(f.color, f.points);
    }

    private void outline(Path2D shape, float width) {
        var edge=(Graphics2D)g.create();
        edge.setColor(color(INK));
        edge.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        edge.draw(shape);
        edge.dispose();
    }

    private record Pixel(double x,double y) {}

    private static double turn(Pixel a,Pixel b,Pixel c) {
        return (b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x);
    }

    private Path2D silhouette(Point[]... rows) {
        var points = new ArrayList<Pixel>(rows.length * 8);
        for (Point[] row : rows) {
            for (Point q : row) points.add(new Pixel(x(q), y(q)));
        }
        points.sort(Comparator.comparingDouble(Pixel::x).thenComparingDouble(Pixel::y));
        var hull=new ArrayList<Pixel>(points.size());
        for(var point:points) {
            while(hull.size()>1 && turn(hull.get(hull.size()-2),hull.getLast(),point)<=0) hull.removeLast();
            hull.add(point);
        }
        int last=hull.size();
        for(int i=points.size()-2;i>=0;i--) {
            var point=points.get(i);
            while(hull.size()>last && turn(hull.get(hull.size()-2),hull.getLast(),point)<=0) hull.removeLast();
            hull.add(point);
        }
        var shape=new Path2D.Double();
        var first=hull.getFirst();
        shape.moveTo(first.x,first.y);
        for(int i=1;i<hull.size();i++) shape.lineTo(hull.get(i).x,hull.get(i).y);
        shape.closePath();
        return shape;
    }

    private Point[] flat(Point p,double halfW,double halfD) {
        return ring(p,ACROSS,FORWARD,halfW,halfD);
    }

    private void block(Point top,Point bottom,Point side,Point front,double w,double d,int color) {
        shell(ring(top,side,front,w,d),ring(bottom,side,front,w,d),color);
    }

    /** Limb section gets a capped outline and an asymmetrical light-facing fold. */
    private void segment(Point a,Point b,double wa,double wb,int hue,boolean fold) {
        double dx=x(b)-x(a), dy=y(b)-y(a), h=hypot(dx,dy);
        if(h<.24) {
            pad(INK,b,wb+.65,wb);
            pad(hue,b,max(.4,wb-.5),max(.4,wb-.5));
            return;
        }
        var s=(Graphics2D)g.create();
        s.translate(x(a),y(a));
        s.rotate(atan2(-dx,dy));
        poly(s,INK,-wa,0,-wa*.69,-1.6,wa*.63,-1.6,wa,0,wb,h,wb*.62,h+1.6,-wb*.65,h+1.6,-wb,h);
        poly(s,shade(hue,-24),1-wa,.14,-wa*.64,-.75,wa*.61,-.65,wa-1,.2,wb-1,h,wb*.62,h+.6,1-wb,h+.25);
        double light=dx*.62+dy>=0 ? 1:-1;
        s.scale(light,1);
        poly(s,hue,1-wa,1,wa*.35,0,wb*.37,h*.78,1-wb,h);
        line(s,shade(hue,25),1.2,1.45-wa,1.1,1.5-wb,h*.53);
        if(fold && h>4) {
            line(s,shade(hue,-24),1,-wb*.66,h*.72,wb*.50,h*.58);
            line(s,shade(hue,24),.8,-wb*.48,h*.81,-wb*.03,h*.72);
        }
        s.dispose();
    }

    private boolean bones() { return layer==Layer.SKELETON; }
    private boolean dressed() { return layer!=Layer.BODY && !bones(); }

    private void boots(Leg l) {
        Point ankle=l.ankle(),toe=l.toe();
        Point direction=toe.sub(ankle).unit();
        Point heel=ankle.sub(direction.scale(1.75));
        Point nose=ankle.to(toe,.92);
        double lift=ankle.up()-2.35;
        Point sole=new Point(heel.side(),heel.forward(),max(.05,lift));
        Point cap=new Point(nose.side(),nose.forward(),max(.50,lift+toe.up()-ankle.up()+1.3));
        if(bones()) {
            ink(INK,4.6,sole,cap);
            ink(BONE,2.4,sole,cap);
            return;
        }
        int base=dressed() ? HIDE:0x67636a;
        ink(INK,8.35,sole,cap);
        ink(shade(base,-21),6.1,sole,cap);
        ink(base,5.1,heel,ankle.to(toe,.78));
        ink(shade(base,33),1.6,ankle.to(toe,.35),nose.add(UP.scale(.25)));
        ink(INK,1.4,sole.sub(UP.scale(.33)),cap.sub(UP.scale(.43)));
        if(dressed()) {
            Point cuff=ankle.to(l.knee(),.22);
            ink(HIDE_LIGHT,1.6,cuff.add(ACROSS.scale(-1.6)),cuff.add(ACROSS.scale(1.5)));
        }
    }

    private void leg(Leg l) {
        var hip=l.hip(); var knee=l.knee(); var ankle=l.ankle();
        part(hip.to(knee,.54),()->segment(hip,knee,bones() ? 2.15:5.25,bones() ? 2.1:4.15,bones() ? BONE:PANTS,true));
        part(knee.to(ankle,.5),()->{
            segment(knee,ankle,bones() ? 2.14:4.1,bones() ? 1.68:3.1,bones() ? BONE:PANTS,true);
            if(dressed()) {
                var cuff=knee.to(ankle,.36);
                segment(cuff,ankle,4,3.3,HIDE,true);
                segment(cuff,cuff.to(ankle,.24),4.45,4.3,WOOD_DARK,false);
                var light=cuff.to(ankle,.20);
                ink(HIDE_LIGHT,1.05,light.sub(ACROSS.scale(1.3)),light.add(ACROSS.scale(1.3)));
            }
        });
        part(ankle.to(l.toe(),.44),()->boots(l));
    }

    private void fingers(Point hand) {
        pad(INK,hand,4.4,3.8);
        pad(bones() ? BONE:skin,hand,3.35,2.7);
        Point mark=hand.add(UP.scale(.8));
        pad(shade(bones() ? BONE:skin,31),mark,1.85,.85);
    }

    private void armSpan(Arm arm, Point from, Point to, Runnable paint) {
        double dx = x(to)-x(from);
        double dy = y(to)-y(from);
        double length = hypot(dx,dy);
        if (arm != p.left || !p.usesGripSupport() || bones() || length < 2.5) {
            part(from.to(to,.5),paint);
            return;
        }
        // A cross-body sleeve can straddle the torso in depth. Sort the two halves
        // separately but clip the same brush, so the join gains no extra black seam.
        double ux=dx/length, uy=dy/length;
        for (int half=0; half<2; half++) {
            double near = half==0 ? -8 : length*.5;
            double far = half==0 ? length*.5 : length+8;
            double qx=x(from)+ux*near, qy=y(from)+uy*near;
            double rx=x(from)+ux*far, ry=y(from)+uy*far;
            var clip = new Path2D.Double();
            clip.moveTo(qx-uy*12,qy+ux*12);
            clip.lineTo(rx-uy*12,ry+ux*12);
            clip.lineTo(rx+uy*12,ry-ux*12);
            clip.lineTo(qx+uy*12,qy-ux*12);
            clip.closePath();
            part(from.to(to,half==0 ? .24 : .76),()->{
                var old=g.getClip();
                g.clip(clip);
                paint.run();
                g.setClip(old);
            });
        }
    }

    private void arm(Arm arm) {
        Point a=arm.shoulder(), b=arm.elbow(), c=arm.hand();
        armSpan(arm,a,b,()->{
            if(bones()) {
                segment(a,b,1.85,1.57,BONE,false);
                return;
            }
            segment(a,b,4.95,3.85,dressed() ? LINEN:0x8c877f,true);
            if(dressed()) {
                if(arm==p.left) {
                    var armBand=a.to(b,.32);
                    var armEnd=a.to(b,.54);
                    segment(armBand,armEnd,4.76,4.18,cloth,false);
                    Point stitch=armBand.to(armEnd,.63);
                    ink(clothLight,1.05,stitch.sub(p.forward.scale(1.34)),stitch.add(p.forward.scale(1.34)));
                }
                var cuff=a.to(b,.81);
                segment(cuff,b,4.1,4.0,0xaa895d,false);
                ink(LIGHT_LINEN,1.42,cuff.sub(p.forward.scale(1.4)),cuff.add(p.forward.scale(1.35)));
            }
        });
        armSpan(arm,b,c,()->{
            segment(b,c,bones() ? 1.65:3.66,bones() ? 1.25:2.67,bones() ? BONE:skin,true);
            if(dressed()) {
                var wrist=b.to(c,arm==p.right ? .80:.87);
                segment(wrist,c,3.05,2.9,HIDE,false);
                ink(shade(HIDE_LIGHT,-16),1.1,wrist.sub(p.forward.scale(1.04)),wrist.add(p.forward.scale(1.19)));
            }
        });
        part(c,()->fingers(c));
    }

    private void trunk() {
        Point top=p.mount(0,0,1.0), ribs=p.mount(0,0,-6.8), belt=p.mount(0,0,-13.1), hem=p.mount(0,1.0,-17.1);
        if(bones()) {
            ink(INK,5.6,p.waist,p.chest);
            ink(BONE,3.8,p.waist,p.chest);
            for (int i=0;i<5;i++) {
                Point root=p.mount(0,0,-2.5-i*1.65);
                for(int s:new int[]{-1,1}) {
                    Point a=root.add(p.across.scale(s*(5.6-i*.2))).add(p.forward.scale(1.0));
                    Point b=root.add(p.across.scale(s*(3.25-i*.18))).add(p.forward.scale(4.0)).sub(p.spine.scale(.95));
                    ink(INK,2.4,root,a);
                    ink(BONE,1.4,root,a);
                    ink(BONE,1.45,a,b);
                }
            }
            ink(BONE,4.0,p.waist.sub(p.across.scale(3.9)),p.waist.add(p.across.scale(3.9)));
            return;
        }
        int shirt=dressed() ? LINEN:0x817e76;
        shell(ring(top,p.across,p.forward,7.85,4.55),ring(ribs,p.across,p.forward,7.6,4.45),shirt);
        shell(ring(ribs,p.across,p.forward,7.55,4.45),ring(belt,p.across,p.forward,5.05,3.7),dressed() ? cloth:0x77736a);
        shell(ring(belt,p.across,p.forward,5.4,3.7),ring(hem,p.across,p.forward,6.45,3.77),dressed() ? clothDark:0x6d6960);
        if(!dressed()) return;

        // A turned cloth collar carries the owner hue at card scale too.
        if (depth(p.forward)>.04) {
            var collar=p.mount(0,4.74,.35);
            var dip=p.mount(0,4.97,-3.22);
            facet(clothDark,collar.sub(p.across.scale(3.28)),collar.add(p.across.scale(3.28)),dip);
            ink(clothLight,.86,collar.sub(p.across.scale(2.94)),dip);
        } else {
            var back=p.mount(0,-4.58,-.32);
            ink(cloth,2.38,back.sub(p.across.scale(3.68)),back.add(p.across.scale(3.68)));
        }
        if (depth(p.forward)>.04) {
            Point neck=p.mount(0,4.25,.78), edge=p.mount(0,4.79,-4.75);
            ink(0x5c4333,2.6,neck,edge);
            ink(0xe4c898,1,neck.add(p.across.scale(.70)),edge.add(p.across.scale(.60)));
            for(int i=1;i<=3;i++) pad(0x77614e,neck.to(edge,i*.24),.83,.65);
            Point a=p.mount(-5.3,4.3,-1.7), b=p.mount(3.4,5,-12.1);
            ink(INK,3.85,a,b);
            ink(HIDE,2.48,a,b);
            ink(HIDE_LIGHT,.85,a.to(b,.1),a.to(b,.35));
            if (foreman && !militia) {
                foremanApron();
            }
            if (!militia) {
                workwear(a, b);
            }
            if (!foreman || militia) {
                Point badge = p.mount(4.2, 4.72, -5.7);
                ink(clothDark, 4.9, badge, badge.sub(p.spine.scale(4.3)));
                ink(cloth, 3.25, badge, badge.sub(p.spine.scale(4)));
                ink(clothLight, .85, badge, badge.sub(p.spine.scale(1.3)));
            }
            if(militia) {
                for (int i=0;i<3;i++) {
                    Point l=p.mount(-5.7,4.85,-3-i*2.7), r=p.mount(4.45,4.93,-3-i*2.7);
                    ink(0x43312b,3.15,l,r);
                    ink(0x84644a,1.8,l,r);
                    pad(0xbda381,l.to(r,.83),.63,.65);
                }
            }
        }
        if (depth(p.forward)<-.12) {
            Point a=p.mount(-5.35,-4.40,-1.8), b=p.mount(3.7,-4.46,-11.8);
            ink(SEAM,3.4,a,b);
            ink(HIDE,2.17,a,b);
            ink(HIDE_LIGHT,.82,a.to(b,.18),a.to(b,.57));
            Point seam=p.mount(3.2,-4.55,-6.45);
            ink(clothLight,1.25,seam,seam.sub(p.spine.scale(4.35)));
        }
        for (int k:new int[]{-1,1}) {
            if(depth(p.across.scale(k))>0) {
                Point p0=p.mount(k*7.28,-2.6,-7.3);
                Point p1=p.mount(k*5.45,-1.55,-12.35);
                ink(clothDark,2.1,p0,p1);
                ink(clothLight,.75,p0.to(p1,.16),p0.to(p1,.61));
            }
        }
        Point upper=p.mount(0,0,-12.1), bottom=p.mount(0,0,-14.5);
        block(upper,bottom,p.across,p.forward,5.7,3.83,WOOD_DARK);
        if(depth(p.forward)>.04) {
            Point clasp=p.mount(.35,4.06,-13.37);
            pad(INK,clasp,2.5,2);
            pad(0xc0a16c,clasp,1.75,1.45);
            pad(SEAM,clasp,.83,.73);
        }
        if (damage>0) {
            boolean front=depth(p.forward)>0;
            int sign=front ? 1:-1;
            for(int i=0;i<damage;i++) {
                Point a=p.mount(-2.2+i*2.5,4.71*sign,-6.75-i*2.05);
                Point b=a.add(p.across.scale(2.4+i*.52)).sub(p.spine.scale(1.45+i*.36));
                ink(damage==3 ? 0x7d4838:SEAM,1.05+i*.13,a,b);
                ink(0xc1aa80,.66,a.to(b,.12),a.to(b,.41));
            }
        }
    }

    private void foremanApron() {
        Point left = p.mount(-3.17, 4.80, -5.18);
        Point right = p.mount(3.21, 4.79, -5.38);
        Point lowerLeft = p.mount(-3.72, 4.23, -10.97);
        Point lowerRight = p.mount(3.51, 4.21, -11.10);
        facet(clothDark, left, right, lowerRight, lowerLeft);
        facet(cloth, left.to(right, .12), right.to(left, .12), lowerRight.to(lowerLeft, .11), lowerLeft.to(lowerRight, .11));
        ink(clothLight, .72, left.to(right, .14), right.to(left, .14));
        ink(clothDark, 1.32, p.mount(4.55, 4.21, -1.60), right.to(left, .14));
        pad(0xb69b70, right.to(left, .14).sub(p.spine.scale(.62)), .91, .86);
    }

    private void workwear(Point strapTop, Point strapEnd) {
        // Worn linen and two stitches where the old satchel strap was repaired.
        Point fold = p.mount(3.90, 4.65, -2.57);
        Point crease = p.mount(5.87, 4.51, -3.58);
        ink(0xa58a64, .72, fold, crease);
        ink(0xe4c89a, .64, fold.add(p.spine.scale(.62)), crease.to(fold, .32).add(p.spine.scale(.40)));
        for (int i = 0; i < 2; i++) {
            Point stitch = strapTop.to(strapEnd, .33 + i * .081).add(p.forward.scale(.1));
            ink(0xc29d71, .59, stitch.sub(p.across.scale(.58)), stitch.add(p.across.scale(.57)).add(p.spine.scale(.68)));
        }
    }

    private void pouch() {
        Point top=p.mount(-5.75,-.85,-13.4), bottom=p.mount(-6.48,-1.05,-18.5);
        block(top,bottom,p.across,p.forward,2.95,2.41,HIDE);
        Point point=top.sub(p.across.scale(2.51));
        if(depth(p.across)<.06) {
            ink(HIDE_LIGHT,1.05,point.sub(p.forward.scale(1.10)),point.add(p.forward.scale(1.5)));
            pad(0xc6a06c,point.sub(p.spine.scale(1.86)),.9,.85);
        }
    }

    private void face() {
        Point h=p.head;
        Point aa=new Point(cos(p.headTurn),sin(p.headTurn),0);
        Point up=p.spine, front=up.cross(aa).unit(), side=front.cross(up).unit();
        double visible=depth(front), sideView=depth(side);
        int chin=bones() ? BONE:skin;
        int mane=bones() ? 0xc3b497:hairline==3 ? skin:hair;
        Point crown = at(h, side, front, up, foreman ? -.46 : hairline==1 ? -.78:hairline==2 ? .74:-.31,
                -.84, foreman ? 5.86 : 5.35);
        Point skull=at(h,side,front,up,0,-.37,1.60);
        Point jaw=at(h,side,front,up,0,.37,-4.68-chinShape);
        Point[] skinRim = ring(skull, side, front, 4.17, 3.83);
        Point[] hairRim = ring(skull, side, front, 4.22, 3.88);
        Path2D neckJoin = null;
        if (!bones()) {
            if (portraitDetail) {
                neckJoin = portraitNeck(h, side, front, up);
            } else {
                Point neck = p.mount(0, .65, 2.2);
                ink(shade(skin, -23), 5.4, neck, h.sub(up.scale(4.8)));
            }
            // Leave room for the forehead instead of letting the cap edge double as an eyebrow.
            double split = hairline == 1 ? .33 : hairline == 2 ? -.43 : .15;
            for (int i = 0; i < 2; i++) {
                Point lift = up.scale(1.02 + (i == 0 ? split : -split));
                skinRim[i] = skinRim[i].add(lift);
                hairRim[i] = hairRim[i].add(lift);
            }
            if (foreman) {
                hairRim[0] = hairRim[0].add(front.scale(.30)).sub(up.scale(.58));
                hairRim[1] = hairRim[1].add(front.scale(.19)).add(up.scale(.24));
                hairRim[6] = hairRim[6].sub(up.scale(.25));
                hairRim[7] = hairRim[7].sub(up.scale(.28));
            }
        }
        Point[] chinRim = ring(jaw, side, front, (bones() ? 2.9 : 3.24) + chinShape, 2.75);
        if (!bones()) {
            // Keep a broad chin and let the corners rise into the jaw, rather than a square block.
            for (int i : new int[]{2, 3, 6, 7}) {
                chinRim[i] = chinRim[i].add(up.scale(.58));
            }
        }
        Point[] crownRim = ring(crown, side, front, foreman ? 3.33 : 3.12, foreman ? 2.99 : 2.77);
        if (foreman) {
            crownRim[0] = crownRim[0].add(up.scale(.21));
            crownRim[1] = crownRim[1].sub(up.scale(.34));
        }
        HeadSpace head = new HeadSpace(h, side, front, up);
        if (bones()) {
            shell(skinRim, chinRim, chin);
            shell(crownRim, hairRim, mane);
            skullFace(head, visible, sideView);
        } else {
            // One silhouette for the whole head; the hairline and jaw are not black seams.
            Path2D headOutline = silhouette(crownRim, hairRim, chinRim);
            if (foreman && !portraitDetail && abs(sideView) > .85) {
                // Close subpixel gaps between the cap, hair and cheek in the edge-on raster.
                g.setColor(color(shade(skin, -53)));
                g.fill(headOutline);
            }
            if (neckJoin == null) {
                outline(headOutline, 1.40f);
            } else {
                // Only the two jaw corners remain silhouetted; the middle is
                // inside the neck volume, not a cut-out edge above the collar.
                var openOutline = new Area(new java.awt.geom.Rectangle2D.Double(-300,-300,600,600));
                openOutline.subtract(new Area(neckJoin));
                var originalClip = g.getClip();
                g.clip(openOutline);
                outline(headOutline, 1.40f);
                g.setClip(originalClip);
            }
            fillShell(skinRim, chinRim, chin);
            fillShell(crownRim, hairRim, mane);
            if (foreman && !portraitDetail) {
                mapNeck(jaw, side, front, up);
            }
            liveFace(head, skull, visible, sideView, foreman && !portraitDetail ? silhouette(skinRim, chinRim) : null);
        }
    }

    private void mapNeck(Point jaw, Point side, Point front, Point up) {
        // The small sprite needs a solid neck between the jaw and the collar.
        // Overlap only the inside of the jaw's lower edge; keep the outer silhouette.
        Point top = jaw.sub(front.scale(.65)).add(up.scale(.30));
        Point base = p.mount(0, 1.17, 1.17);
        Point l = top.sub(side.scale(1.70));
        Point r = top.add(side.scale(1.70));
        Point lowerL = base.sub(p.across.scale(1.96));
        Point lowerR = base.add(p.across.scale(1.96));
        facet(shade(skin, -26), l, r, lowerR, lowerL);
        if (depth(side) >= 0) {
            facet(shade(skin, -12), top, r, lowerR, base);
        } else {
            facet(shade(skin, -12), l, top, base, lowerL);
        }
    }

    private Path2D portraitNeck(Point h, Point side, Point front, Point up) {
        // A continuous tapered neck goes through a V opening in the shirt, then
        // the collar folds sit over its base. The face is still the same mesh.
        Point top = h.sub(up.scale(4.23)).add(front.scale(1.22));
        Point left = top.sub(side.scale(1.98));
        Point right = top.add(side.scale(1.87));
        Point collarL = p.mount(-2.39, 3.04, 1.14);
        Point collarR = p.mount(2.33, 3.23, .98);
        Point throat = p.mount(.10, 4.13, .36);
        facet(shade(skin, -30), left, right, collarR, throat, collarL);
        facet(shade(skin, -9), left.to(right, .29), right.to(left, .16),
                collarR.to(throat, .22), throat, collarL.to(throat, .47));
        Point shadowL = left.to(collarL,.36);
        Point shadowR = right.to(collarR,.36);
        facet(shade(skin, -25), left, right, shadowR, shadowL);

        Point leftFold = p.mount(-3.64, 3.76, 1.17);
        Point rightFold = p.mount(3.63, 3.80, 1.08);
        Point leftTip = p.mount(-1.07, 4.73, -1.65);
        Point rightTip = p.mount(1.17, 4.77, -1.56);
        facet(shade(LINEN, -18), leftFold, collarL, throat, leftTip);
        facet(shade(LINEN, 4), rightFold, collarR, throat, rightTip);
        ink(shade(LINEN, -32), .58, collarL, throat);
        ink(shade(LINEN, 21), .63, throat, collarR);
        return projected(left.to(right,.10), right.to(left,.10), collarR, throat, collarL);
    }

    private record HeadSpace(Point center, Point side, Point front, Point up) {
        Point point(double x, double y, double z) {
            return at(center, side, front, up, x, y, z);
        }
    }

    private void skullFace(HeadSpace head, double facing, double sideView) {
        if (facing < -.12) {
            return;
        }
        int near = sideView >= 0 ? 1 : -1;
        Point forehead = head.point(-.08, 3.49, 2.22);
        Point nose = head.point(0, 5.07 + noseShape, -.80 - .39 * noseShape);
        Point base = head.point(0, 3.70, -2.05);
        facet(0x80715f, forehead, nose, base, forehead.add(head.side.scale(near * 1.12)).sub(head.up.scale(2.73)));
        ink(0xd0b997, 1.03, forehead, nose);
        if (facing > -.03) {
            for (int s = -1; s <= 1; s += 2) {
                if (facing >= .58 || s == near) {
                    pad(0x40342e, head.point(s * 1.95, 3.63, .68), 1.65, 1.48);
                }
            }
        }
        if (facing > -.04) {
            Point mouth = head.point(.27, 3.06, -3.29);
            ink(0x736453, .85, mouth.sub(head.side.scale(.98)), mouth.add(head.side.scale(.96)));
        }
    }

    private void liveFace(HeadSpace head, Point skull, double facing, double sideView, Path2D faceContour) {
        int near = sideView >= 0 ? 1 : -1;
        boolean mapFace = faceContour != null;
        boolean profile = mapFace && facing < .33 && abs(sideView) > .85;
        boolean cap = foreman && dressed() && !militia;
        if (facing < -.18 && hairline != 3) {
            Point back = skull.sub(head.front.scale(3.82));
            facet(hair, back.sub(head.side.scale(3.38)).add(head.up.scale(1.70)),
                    back.add(head.side.scale(3.35)).add(head.up.scale(1.9)),
                    head.point(near * 3.38, -2.31, -.84),
                    back.sub(head.up.scale(4.6)), back.sub(head.side.scale(3.32)).sub(head.up.scale(2.3)));
            ink(shade(hair, 17), .84, back.sub(head.side.scale(1.40)), back.add(head.side.scale(.95)).add(head.up.scale(2.2)));
        }
        if (abs(sideView) > .3) {
            ear(head, near);
        }
        if (mapFace) {
            foremanLocks(head, facing, sideView, cap);
        }
        if (facing > (mapFace ? -.16 : -.09)) {
            // Face planes are attached to the head; never painted on its back as a flat overlay.
            for (int s = -1; s <= 1; s += 2) {
                double cheekFacing = facing + .57 * s * sideView;
                if (cheekFacing > .08) {
                    cheek(head, s);
                }
            }
            if (hairline != 3 && !foreman) {
                hairAtTemple(head, near, facing);
            }
            if (profile) {
                mapProfile(head, near);
            }
            boolean pairedEyes = eyeVisible(facing, sideView) && eyeVisible(facing, -sideView);
            for (int s = -1; s <= 1; s += 2) {
                boolean profileSocket = mapFace && facing > -.13 && s * sideView > .96;
                if (eyeVisible(facing, s * sideView) || profileSocket) {
                    if (faceContour != null) {
                        mapForemanEye(head, s, faceContour, pairedEyes);
                    } else {
                        eye(head, s);
                    }
                }
            }
            if (!profile) {
                if (foreman) {
                    foremanMouth(head, facing, near);
                }
                if (mapFace) {
                    mapNose(head, sideView);
                } else {
                    nose(head, facing, sideView);
                }
            }
            if (!foreman) {
                chinAndMouth(head, facing, near);
            }
            if (damage >= 2 && facing > .25) {
                Point scrape = head.point(near * 2.95, 3.28, -1.32);
                ink(0x92543e, .64, scrape, scrape.sub(head.up.scale(.96)));
            }
        }
        if (foreman && !mapFace) {
            foremanLocks(head, facing, sideView, cap);
        }
        if (cap) {
            woolCap(head);
        }
        if (militia) {
            helmet(head.center, head.side, head.front, head.up);
        }
    }

    private void mapNose(HeadSpace head, double sideView) {
        // At three quarters use one joined plane under the highlight, not two
        // separately rasterized triangles competing with the near eye or moustache.
        Point bridge = head.point(0, 3.78, .95);
        Point tip = head.point(0, 4.77 + noseShape * .33, -.95);
        Point lower = head.point(0, 3.92, -1.91);
        Point l = head.point(-.91, 3.70, -1.37);
        Point r = head.point(.91, 3.70, -1.37);
        facet(shade(skin, -11), bridge, l, lower, r, tip);
        facet(shade(skin, 18), bridge, tip, lower, sideView >= 0 ? r : l);
        ink(shade(skin, -23), .59, lower.to(l,.63), lower.to(r,.63));
    }

    private void mapProfile(HeadSpace head, int near) {
        // At the game scale a nose built from separate lit triangles can turn into
        // a disconnected cross. Draw one continuous brow-to-chin silhouette first.
        Point bridge = head.point(0, 3.64, 1.15);
        Point noseTip = head.point(0, 4.65 + noseShape * .32, -.99);
        Point noseBase = head.point(0, 4.00, -1.65);
        Point upperLip = head.point(0, 3.84, -2.29);
        Point lowerLip = head.point(0, 3.68, -3.12);
        Point chin = head.point(0, 3.66, -4.48 - chinShape * .18);
        Point jaw = head.point(near * 2.75, 2.5, -4.57);
        Point earFront = head.point(near * 3.67, .23, -1.83);
        Point temple = head.point(near * 3.35, 1.51, 1.34);
        facet(shade(skin, 3), temple, bridge, noseTip, noseBase, upperLip, lowerLip, chin, jaw, earFront);
        facet(shade(skin, 14), bridge, noseTip, noseBase, head.point(near * 1.64, 2.90, -.89));
        ink(shade(skin, -30), .62, bridge.to(noseTip, .35), noseTip);
        ink(shade(skin, -32), .62, noseTip, noseBase.to(upperLip,.22));
        Point underNose = head.point(near * .57, 3.81, -2.06);
        Point underCheek = head.point(near * 1.82, 2.95, -2.45);
        facet(0x563925, underNose, underCheek, underCheek.sub(head.up.scale(.66)),
                lowerLip.to(chin, .20));
        ink(shade(skin, 12), .69, chin.to(jaw, .23), chin.to(jaw, .67));
    }

    private void foremanLocks(HeadSpace head, double facing, double sideView, boolean cap) {
        int near = sideView >= 0 ? 1 : -1;
        if (abs(sideView) > .20) {
            Point part = head.point(near * 3.70, 1.99, 2.43);
            Point hook = head.point(near * 4.14, portraitDetail ? 2.01 : 1.40, .98);
            Point tip = head.point(near * 3.58, portraitDetail ? 1.65 : .82, portraitDetail ? -1.03 : -.73);
            Point root = head.point(near * 4.13, .80, -.13);
            Point back = head.point(near * 4.46, -1.84, .89);
            Point curl = head.point(near * 4.38, -1.19, -1.31);
            facet(shade(hair, -17), part, hook, tip, root, curl, back);
            ink(shade(hair, 17), .85, hook, root.to(tip, .66));
            if (facing + abs(sideView) * .65 > .12) {
                if (portraitDetail) {
                    ink(0x95816f, .65, part.to(hook, .42), hook.to(root, .58));
                } else {
                    ink(0x8e7768, .57, part.to(hook, .34), hook.to(root, .36));
                }
            }
        }
        if (facing < -.17) {
            Point v = head.point(0, -4.08, -1.73);
            facet(shade(hair, -11), head.point(-3.58,-2.61,.39),head.point(3.79,-2.62,.39),
                    head.point(3.39,-2.71,-1.23), head.point(2.15,-3.70,-2.60),
                    head.point(.62,-3.89,-1.99),v.sub(head.up.scale(.66)),
                    head.point(-2.87,-3.20,-2.25));
        }
        if (!cap && facing > .15) {
            // Different wave heights at the part; all points share the head's basis and turn with it.
            Point from = head.point(1.40, 2.45, 5.34);
            Point bend = head.point(-.44, 3.64, 4.70);
            Point shoulder = head.point(-2.51, 3.55, 3.72);
            Point tip = head.point(-1.85, 3.82, 2.34);
            Point under = head.point(-.18, 3.93, 3.14);
            facet(shade(hair, 14), from, bend, shoulder, tip, under);
            facet(shade(hair, -15), shoulder, tip, under, head.point(-.78, 3.89, 3.52));
            ink(shade(hair, 35), .77, from, bend);
            ink(shade(hair, 26), .72, bend, shoulder.to(tip, .22));

            Point other = head.point(3.00, 2.92, 3.68);
            Point otherTip = head.point(1.74, 3.84, 2.94);
            Point sidePart = from.to(bend, .34).add(head.front.scale(.2));
            facet(shade(hair, 9), from, other, otherTip, sidePart);
            ink(shade(hair, 24), .66, sidePart, other.to(otherTip, .42));
        }
    }

    private void woolCap(HeadSpace head) {
        if (!portraitDetail) {
            // At map scale the knitted stitches can rasterize as a second row of pupils.
            // Raise only the lower edge and use one quiet cuff instead of separate stitches.
            Point[] crown = ring(head.point(-.32, -.78, 6.87), head.side, head.front, 2.88, 2.54);
            Point[] seam = ring(head.point(0, -.54, 4.82), head.side, head.front, 4.16, 3.64);
            Point[] hem = ring(head.point(0, -.52, 3.65), head.side, head.front, 4.19, 3.83);
            outline(silhouette(crown, seam, hem), .96f);
            fillShell(crown, seam, 0x4c3a34);
            fillShell(seam, hem, 0x5b463c);
            return;
        }
        Point[] top = ring(head.point(-.32, -.78, 6.87), head.side, head.front, 2.88, 2.54);
        Point[] shoulder = ring(head.point(0, -.54, 4.48), head.side, head.front, 4.21, 3.67);
        Point[] welt = ring(head.point(0, -.47, 2.85), head.side, head.front, 4.30, 3.94);
        // Rolled, faceted knitted cuff; the rim sits on the head and does not billboard.
        outline(silhouette(top, shoulder, welt), 1.28f);
        fillShell(top, shoulder, 0x4c3a34);
        fillShell(shoulder, welt, 0x59423a);
        for (int i = 0; i < welt.length; i++) {
            int j = (i+1) % welt.length;
            Point outward = welt[i].to(welt[j], .50).sub(head.center);
            if (depth(outward.sub(head.up.scale(outward.dot(head.up)))) > .07) {
                for (double u : new double[]{.21,.68}) {
                    Point lower = welt[i].to(welt[j], u);
                    Point upper = shoulder[i].to(shoulder[j], u);
                    ink(0x7a5a4c, .58, lower.to(upper, .12), lower.to(upper, .78));
                }
            }
        }
    }

    private void foremanMouth(HeadSpace head, double facing, int near) {
        if (!portraitDetail) {
            mapMoustache(head, facing, near);
            return;
        }
        Point root = head.point(0, 4.27, -1.68);
        Point center = head.point(0, 4.22, -3.03);
        for (int s = -1; s <= 1; s += 2) {
            if (s != near && facing < .51) {
                continue;
            }
            Point bulge = head.point(s * 1.53, 4.02, -1.84);
            Point shoulder = head.point(s * 2.45, 3.78, -2.35);
            Point tip = head.point(s * 2.99, 3.43, -3.52);
            Point bottom = head.point(s * 1.59, 3.83, -3.16);
            facet(0x4d301f, root, bulge, shoulder, tip, bottom, center);
            facet(0x795034, root, bulge, shoulder, tip.to(shoulder,.42), bottom.to(center,.15));
            ink(0x996949, .58, root.to(bulge,.32), shoulder.to(tip,.34));
        }
        Point jaw = head.point(0, 3.28, -3.67);
        ink(shade(skin, -30), .56, jaw.sub(head.side.scale(.64)), jaw.add(head.side.scale(.61)));
        ink(shade(skin, 15), .63, head.point(-.51, 3.25, -4.11), head.point(.48, 3.25, -4.14));
    }

    private void mapMoustache(HeadSpace head, double facing, int near) {
        Point center = head.point(0, 4.25, -2.05);
        Point lower = head.point(0, 4.21, -3.32);
        for (int s = -1; s <= 1; s += 2) {
            if (s != near && facing < .48) {
                continue;
            }
            Point crest = head.point(s * 1.45, 4.16, -2.02);
            Point shoulder = head.point(s * 2.39, 3.72, -2.29);
            Point end = head.point(s * 2.95, 3.36, -3.24);
            Point body = head.point(s * 1.73, 3.96, -3.48);
            facet(0x513425, center, crest, shoulder, end, body, lower);
            facet(0x754b31, center, crest, shoulder, body.to(shoulder,.56), lower.to(center,.56));
        }
        // At this scale a separate mouth stroke under the moustache looks like a second moustache.
        ink(shade(skin, 12), .76, head.point(-.68, 3.21, -4.13), head.point(.62, 3.21, -4.16));
    }

    private void ear(HeadSpace head, int s) {
        Point root = head.point(s * 3.48, -.35, -.48);
        Point rim = head.point(s * 4.25, -.53, .15);
        Point lobe = head.point(s * 3.76, -.11, -1.96);
        Point bridge = head.point(s * 3.72, .46, -.86);
        facet(shade(skin, -35), root, rim, rim.sub(head.up.scale(1.13)), lobe, bridge);
        facet(shade(skin, 9), root, rim, bridge, lobe);
        ink(shade(skin, -14), .66, root.sub(head.up.scale(.34)), lobe.to(bridge, .58));
    }

    private void cheek(HeadSpace head, int s) {
        Point bridge = head.point(s * .92, 3.59, -.78);
        Point cheek = head.point(s * 2.65, 3.29, -1.02);
        Point temple = head.point(s * 3.39, 2.33, .13);
        Point jaw = head.point(s * (2.76 + chinShape * .33), 2.77, -3.69);
        Point lip = head.point(s * 1.03, 3.21, -2.52);
        facet(shade(skin, s == -1 ? 14 : 5), bridge, cheek, temple, jaw.to(cheek, .52), lip);
        facet(shade(skin, s == -1 ? -8 : -18), cheek, jaw.to(cheek, .52), jaw, lip);
        // A short weather crease from the outer corner and a longer fold next to the mouth.
        Point eyeFold = head.point(s * 2.52, 3.45, -.19);
        ink(shade(skin, -22), .58, eyeFold, head.point(s * 3.13, 2.99, -.41));
        Point noseFold = head.point(s * 1.21, 3.57, -1.61);
        ink(shade(skin, -20), .61, noseFold, head.point(s * 1.60, 3.35, -2.75));
    }

    private void hairAtTemple(HeadSpace head, int near, double facing) {
        Point rim = head.point(near * 3.29, 2.73, 1.86);
        Point root = head.point(near * 3.50, 1.77, .09);
        Point tuft = head.point(near * 2.98, 3.34, hairline == 2 ? .29 : .90);
        facet(shade(hair, -6), rim.add(head.up.scale(.82)), rim, tuft, root);
        // Silver above the ear is part of the same angled hair plane, not a dot on the face.
        Point silverTip = head.point(near * 3.53, 2.18, .64);
        Point silverRoot = head.point(near * 2.96, 3.07, 2.34);
        facet(0x756960, silverRoot, silverTip, root, tuft);
        ink(0x958477, .64, silverRoot, silverTip);
        if (facing > .36) {
            double sweep = hairline == 2 ? 1 : -1;
            Point ridge = head.point(sweep * 1.40, 2.84, 3.60);
            Point crest = head.point(sweep * 2.65, 2.59, 3.38);
            Point tip = head.point(-sweep * .58, 3.34, hairline == 1 ? 1.98 : 2.68);
            facet(shade(hair, 14), crest, ridge, tip);
        }
    }

    static boolean eyeVisible(double facing, double sideTowardCamera) {
        // The socket faces diagonally outward. The far eye disappears behind the bridge,
        // not at a fixed camera index (the head can turn independently during work).
        return facing > -.045 && facing + .64 * sideTowardCamera > .45;
    }

    private void eye(HeadSpace head, int s) {
        if (foreman) {
            foremanEye(head, s);
            return;
        }
        Point inner = head.point(s * 1.13, 3.68, .68);
        Point outer = head.point(s * 2.71, 3.31, .75);
        Point iris = head.point(s * 1.79, 3.62, .68);
        Point lower = head.point(s * 1.83, 3.59, .13);
        Point innerBrow = head.point(s * 1.08, 3.69, 1.62 - brow * .24);
        Point outerBrow = head.point(s * 2.82, 3.34, 1.64 + brow * .46);
        facet(shade(skin, -14), innerBrow, outerBrow, outer, lower, inner);
        ink(shade(skin, 11), .66, lower, outer);
        ink(shade(hair, -20), .68, inner, outer);
        pad(eyeColor, iris, .46, .43);
        ink(shade(hair, -7), .85, innerBrow, outerBrow);
        if (s == -1) {
            ink(shade(hair, 29), .47, innerBrow.to(outerBrow, .42), outerBrow);
        }
    }

    static final int PORTRAIT_FOREMAN_SCLERA = 0xe0c09d;
    static final int PORTRAIT_FOREMAN_PUPIL = 0x392b2b;

    private void foremanEye(HeadSpace head, int s) {
        Point inner = head.point(s * 1.08, 3.70, .56);
        Point outer = head.point(s * 2.76, 3.36, .65);
        Point arch = head.point(s * 1.88, 3.67, 1.08);
        Point lower = head.point(s * 1.89, 3.64, .14);
        Point outerFold = head.point(s * 2.34, 3.55, .25);
        facet(shade(skin, -30), inner, arch.add(head.up.scale(.25)), outer,
                outerFold.sub(head.up.scale(.16)), lower.sub(head.up.scale(.18)));

        // One aperture for the sclera, iris and pupil. The pupil is partially
        // covered by the upper lid, instead of sitting as a free dot on the cheek.
        Path2D aperture = projected(inner, arch, outer, outerFold, lower);
        g.setColor(color(PORTRAIT_FOREMAN_SCLERA));
        g.fill(aperture);
        var formerClip = g.getClip();
        g.clip(aperture);
        Point iris = arch.to(lower,.49).sub(head.side.scale(s*.08));
        pad(shade(eyeColor, -15), iris, .66, .72);
        pad(PORTRAIT_FOREMAN_PUPIL, iris, .43, .49);
        g.setClip(formerClip);
        ink(0x624437, .33, inner, arch);
        ink(0x624437, .33, arch, outer);
        ink(shade(skin, 12), .28, lower, outerFold);
        Point in = head.point(s * 1.06, 3.68, 1.65 + (s == 1 ? .07 : .16));
        Point peak = head.point(s * 1.86, 3.59, 2.04 + (s == 1 ? -.09 : .12));
        Point out = head.point(s * 2.84, 3.31, 1.73);
        ink(0x614329, .88, in, peak);
        ink(0x614329, .88, peak, out);
    }

    static final int MAP_FOREMAN_PUPIL = 0x342634;

    private void mapForemanEye(HeadSpace head, int s, Path2D faceContour, boolean paired) {
        Point inner = head.point(s * 1.14, 3.81, .38);
        Point outer = head.point(s * 2.84, 3.40, .44);
        Point iris = head.point(s * 1.84, 3.73, .41);
        // The two visible eyes use one pixel row. Rounding each projected eye
        // separately makes one drop a full pixel with almost no head movement.
        int py = (int) floor(paired ? y(head.point(0, 3.72, .41)) : y(iris));
        var formerClip = g.getClip();
        g.clip(faceContour);
        line(g, 0xd8b087, 1, x(inner), py+.5, x(outer), py+.5);
        g.setClip(formerClip);
        // Anchor one complete pixel on the cheek, even when the projected outer rim
        // crosses a pixel center at a grazing angle. The sclera never overhangs.
        int px = (int) floor(x(iris));
        int towardCenter = x(head.center) >= px + .5 ? 1 : -1;
        for (int i=0; i<3; i++,px+=towardCenter) {
            if (faceContour.contains(px+.5,py+.5)) {
                g.setColor(color(MAP_FOREMAN_PUPIL));
                g.fillRect(px, py, 1, 1);
                break;
            }
        }
        // Keep the eyebrow warmer and wider than the pupil, with skin between it and the cap.
        Point bridge = head.point(s * 1.17, 3.77, 1.71);
        Point arch = head.point(s * 2.11, 3.62, 1.92);
        Point tip = head.point(s * 2.93, 3.37, 1.64);
        ink(0x855536, .76, bridge, arch);
        ink(0x855536, .76, arch, tip);
    }

    private void nose(HeadSpace head, double facing, double sideView) {
        Point bridge = head.point(0, 3.76, 1.57);
        Point tip = head.point(0, (foreman ? 5.19 : 4.95) + noseShape, -1.04 - noseShape * .30);
        Point septum = head.point(0, 3.91, -1.97);
        for (int s = -1; s <= 1; s += 2) {
            if (facing + s * sideView > .06) {
                Point root = head.point(s * .66, 3.62, .09);
                Point wing = head.point(s * ((foreman ? 1.04 : .93) + noseShape * .22), 3.68, -1.53);
                facet(shade(skin, s == -1 ? 23 : -11), bridge, tip, wing, root);
                facet(shade(skin, s == -1 ? -12 : -24), wing, tip, septum);
            }
        }
    }

    private void chinAndMouth(HeadSpace head, double facing, int near) {
        Point mouth = head.point(0, 3.20, -3.04);
        if (beard == 0) {
            Point chin = head.point(0, 3.13, -4.06 - chinShape * .5);
            facet(shade(skin, 11), chin.add(head.up.scale(.48)).sub(head.side.scale(.77)),
                    chin.add(head.side.scale(.84)).add(head.up.scale(.37)), chin);
        } else {
            facialHair(mouth, head.side, head.up, facing, near);
        }
        double left = facing > .46 || near == -1 ? -.97 : -.26;
        double right = facing > .46 || near == 1 ? .99 : .28;
        Point l = head.point(left, 3.14, -3.01);
        Point r = head.point(right, 3.14, -3.06);
        // The rough mouth is closed and relaxed; no angry grimace or fixed grin.
        Point center = head.point(.12, 3.29, -3.11);
        ink(shade(skin, beard == 0 ? -48 : -57), .68, l, center);
        ink(shade(skin, beard == 0 ? -48 : -57), .68, center, r);
    }

    private void facialHair(Point mouth,Point side,Point up,double facing,int near) {
        double width=facing<.46 ? 1.84:2.48;
        Point l=mouth.sub(side.scale(width)), r=mouth.add(side.scale(width));
        Point lm=l.add(up.scale(.58)), rm=r.add(up.scale(.55)), mid=mouth.add(up.scale(.8));
        Point jaw=mouth.sub(up.scale(1.93)), lj=l.sub(up.scale(1.15)), rj=r.sub(up.scale(1.18));
        int lit=shade(hair,21);
        if (beard == 1 || beard == 2 || beard == 3) {
            // Let the moustache read at RTS scale; keep the individual style silhouette.
            lm = lm.add(up.scale(.15));
            rm = rm.add(up.scale(.16));
        }
        switch(beard) {
            case 1 -> {
                Point left = lm.to(mid, .24);
                Point right = rm.to(mid, .23);
                ink(hair, 1.18, left, mid);
                ink(hair, 1.18, mid, right);
                ink(shade(hair, 38), .53, left.to(mid, .09), left.to(mid, .57));
            }
            case 2 -> facet(hair,l,mid,rm,r,mid.sub(up.scale(.69)),lm);
            case 3 -> {
                ink(hair,1.17,lm,rm);
                ink(lit,1.03,lm,lm.add(up.scale(.85)));
                ink(lit,1.03,rm,rm.add(up.scale(.85)));
            }
            case 4 -> facet(hair,mouth.sub(side.scale(.98)).sub(up.scale(.84)),
                    mouth.add(side.scale(1.01)).sub(up.scale(.88)),jaw.sub(up.scale(1.1)),jaw.sub(side.scale(.58)));
            case 5 -> {
                ink(hair,1.22,lm.to(mid,.22),rm.to(mid,.22));
                ink(hair,1.26,lm,lj);
                ink(hair,1.24,rm,rj);
                ink(hair,1.34,lj, jaw);
                ink(lit,1.34,jaw,rj);
            }
            case 6 -> {
                ink(hair,.97,l,lj);
                ink(hair,.97,lj,jaw);
                ink(hair,.97,jaw,rj);
                ink(hair,.97,rj,r);
            }
            case 7 -> {
                if(facing>.46 || near<0) ink(hair,1.5,lm.add(up.scale(.97)),lj);
                if(facing>.46 || near>0) ink(lit,1.5,rm.add(up.scale(.97)),rj);
            }
            case 8 -> {
                for(int i=-2;i<=2;i++) pad(shade(hair,8),mouth.add(side.scale(i*.83)).sub(up.scale(1.11+(i&1)*.56)),.47,.5);
            }
            default -> {
                double tip=beard==9 ? .65:beard==10 ? 1.25:2.36;
                var point=jaw.sub(up.scale(tip));
                facet(hair,l,mid.sub(up.scale(.66)),r,rj,point,lj);
                ink(lit,.77,lj.to(jaw,.17),point.to(lj,.40));
                if(beard==11) ink(0xc29d5b,.78,point.sub(side.scale(.84)),point.add(side.scale(.88)));
                if(beard==12) {
                    var fork=point.add(up.scale(.37));
                    ink(lit,.72,fork.sub(side.scale(.53)),lj.to(point,.36));
                    ink(INK,.66,fork.add(side.scale(.71)),rj.to(point,.55));
                }
            }
        }
    }

    private void helmet(Point h,Point side,Point front,Point up) {
        Point crown=h.add(up.scale(6.11));
        Point rim=h.add(up.scale(2.6));
        shell(ring(crown,side,front,2.93,2.85),ring(rim,side,front,4.72,4.21),IRON);
        var left=at(rim,side,front,up,-5.27,0,-.12);
        var right=at(rim,side,front,up,5.27,0,-.12);
        ink(INK,2.6,left,right);
        ink(0xa6a6a4,1.18,left.to(right,.13),right.to(left,.07));
    }

    private static boolean load(Prop a) { return a==Prop.WOOD || a==Prop.GOLD || a==Prop.CRYSTAL; }

    private void tool(Prop prop, Point hand, Point axis) {
        tool(prop, hand, axis, null);
    }

    private void tool(Prop prop, Point hand, Point axis, Point workSide) {
        if(prop==Prop.NONE || prop==Prop.CART) return;
        if(load(prop)) {
            cargo(prop,hand,axis);
            return;
        }
        Point a = axis.unit();
        Point side = workSide == null ? a.cross(UP).unit() : workSide;
        if (workSide == null && abs(a.dot(UP)) > .93) side = ACROSS;
        if(prop==Prop.LANTERN) {
            Point bottom=hand.sub(UP.scale(3.9));
            ink(INK,2.9,hand,bottom);
            block(bottom,bottom.sub(UP.scale(5.3)),ACROSS,FORWARD,2.48,2.24,0xab682d);
            pad(0xffc973,bottom.sub(UP.scale(2.22)),1.55,2.26);
            ink(IRON,1.45,bottom.sub(ACROSS.scale(2.05)),bottom.add(ACROSS.scale(2.05)));
            return;
        }
        double tip=switch(prop) {
            case TORCH -> 10.1;
            case AXE, PICK, SHOVEL -> 16.9;
            case SPEAR -> 22.4;
            default -> 12.35;
        };
        double reach=prop==Prop.SPEAR ? -15.0:prop==Prop.HAMMER ? -4.5:-7.9;
        Point tail=hand.add(a.scale(reach)), end=hand.add(a.scale(tip));
        ink(INK,3.38,tail,end);
        ink(WOOD,2.12,tail,end);
        ink(0xbc8150,.85,hand.to(end,.28),end);
        switch (prop) {
            case HAMMER -> {
                Point l=end.sub(side.scale(3.72)), r=end.add(side.scale(3.7));
                ink(INK,5.25,l,r);
                ink(IRON,3.9,l,r);
                ink(STEEL,1.05,l.add(UP.scale(.80)),l.to(r,.57).add(UP.scale(.80)));
            }
            case PICK -> {
                Point l=end.sub(side.scale(6.6)).sub(a.scale(3.21));
                Point r=end.add(side.scale(5.85)).sub(a.scale(4.4));
                Point m=end.add(a.scale(.2));
                ink(INK,3.5,l,m);
                ink(INK,3.3,m,r);
                ink(IRON,2.3,l,m);
                ink(IRON,2.22,m,r);
                ink(STEEL,1,l.to(m,.14),m);
            }
            case AXE -> {
                Point wing=end.add(side.scale(5.34));
                Point heel=wing.sub(a.scale(5.58));
                facet(INK,end.sub(a.scale(.83)).sub(side.scale(.8)),wing.add(a.scale(1.11)),heel.sub(a.scale(.62)),
                        end.sub(a.scale(3.3)));
                facet(IRON,end,wing,heel,end.sub(a.scale(2.92)));
                ink(STEEL,1.4,wing,heel);
            }
            case SHOVEL -> {
                Point point=end.add(a.scale(5.48));
                facet(INK,end.sub(side.scale(3.2)),point.sub(side.scale(1.7)),point.add(side.scale(1.64)),end.add(side.scale(3.25)));
                facet(IRON,end.sub(side.scale(2.25)),point.sub(side.scale(.9)),point.add(side.scale(.9)),end.add(side.scale(2.18)));
                ink(STEEL,1.1,point,end);
            }
            case SPEAR -> {
                Point spear=end.add(a.scale(7.5));
                facet(INK,end.sub(side.scale(2.1)),spear,end.add(side.scale(2.1)),end.sub(a.scale(2)));
                ink(STEEL,1.8,end,spear);
            }
            case TORCH -> {
                pad(0xd26032,end,3,4.0);
                Point flame=end.add(UP.scale(3.0));
                pad(0xffba57,flame,2.47,3.72);
                pad(0xffdf8c,flame.add(UP.scale(.43)),1.01,2.1);
            }
            default -> { }
        }
    }

    private void cargo(Prop prop,Point point,Point forward) {
        if(!load(prop)) return;
        Point c=point.add(UP.scale(2.0));
        Point across=forward.cross(UP).unit();
        if(abs(across.dot(UP))>.2) across=ACROSS;
        Point march=forward.unit();
        if(abs(march.dot(UP))>.55) march=FORWARD;
        if(prop==Prop.WOOD) {
            for(int i=-1;i<=1;i++) {
                Point b=c.add(march.scale(i*2.02)).add(UP.scale(i==0 ? 1.4:0));
                Point left=b.sub(across.scale(7.15)), right=b.add(across.scale(7.25));
                ink(INK,5.4,left,right);
                ink(0x8e5531,4.14,left,right);
                ink(0xb9844b,1.13,left.add(UP.scale(.8)),right.add(UP.scale(.8)));
                Point end=depth(across)>0 ? right:left;
                pad(0x53392b,end,1.9,2.37);
                pad(0xddad71,end,1.27,1.6);
                pad(0x865635,end,.49,.66);
            }
            for(int s:new int[]{-1,1}) {
                Point band=c.add(across.scale(s*4));
                ink(0x472e26,1.45,band.sub(march.scale(3.0)),band.add(march.scale(3.35)).add(UP.scale(1.3)));
            }
        } else if(prop==Prop.GOLD) {
            Point top=c.add(UP.scale(3.55)), low=c.sub(UP.scale(3.7));
            shell(ring(top,ACROSS,FORWARD,4.71,3.99),ring(low,ACROSS,FORWARD,6.15,4.51),HIDE);
            for (int i=0;i<4;i++) pad(i==2 ? 0xffd878:0xc7953b,top.add(new Point(i*2-3,i%2,0)),1.5,1.25);
            ink(0xe6b572,1.25,top.sub(ACROSS.scale(4.2)),top.add(ACROSS.scale(4.32)));
        } else {
            Point top=c.add(UP.scale(8.7)), heel=c.sub(UP.scale(5.37));
            Point l=c.sub(ACROSS.scale(4.72)),r=c.add(ACROSS.scale(4.85));
            facet(INK,l,top,r,heel);
            facet(0x6763e4,l.to(c,.16),top.to(c,.08),r.to(c,.12),heel.to(c,.18));
            facet(0x91ceff,l.to(c,.25),top.to(c,.12),c.add(FORWARD),heel.to(c,.38));
            ink(0xe7dffc,1.16,c,top);
        }
    }

    private void wheel(Point c,double travelled) {
        double spin=travelled*(2*PI/WHEEL_CIRCUMFERENCE);
        for(int i=0;i<16;i++) {
            double a=PI*i/8,b=PI*(i+1)/8;
            Point u=c.add(new Point(0,7*cos(a),7*sin(a)));
            Point v=c.add(new Point(0,7*cos(b),7*sin(b)));
            ink(INK,3.65,u,v);
            ink(0x9b683c,2.02,u,v);
        }
        for(int i=0;i<7;i++) {
            double a=spin+2*PI*i/7;
            Point u=c.add(new Point(0,6.17*cos(a),6.17*sin(a)));
            ink(INK,2.02,c,u);
            ink(0xb98551,.91,c,u);
        }
        pad(INK,c,2.42,2.11);
        pad(IRON,c,1.14,1.25);
    }

    /** Push-cart axle and handle points are in body space. Wheel angle follows travelled metres, not rotation. */
    private void cart(Point wrists,double travelled,Prop cargo) {
        Point axle=CART_AXLE;
        Point top=axle.add(new Point(0,.5,8.0)), bottom=axle.add(new Point(0,.5,1.7));
        for(int s:new int[]{-1,1}) {
            Point hand=wrists.add(ACROSS.scale(s*5.65)), rail=top.add(ACROSS.scale(s*7.1));
            part(hand.to(rail,.52),()->{
                ink(INK,3.35,hand,rail);
                ink(WOOD,2.1,hand,rail);
            });
            Point c=axle.add(ACROSS.scale(s*9.68));
            part(c,()->wheel(c,travelled));
        }
        part(top,()->{
            shell(flat(top,8.28,7.54),flat(bottom,6.83,6.11),0x92673f);
            for(int k=-1;k<=1;k++) {
                Point a=top.add(new Point(-7.3,k*4.16,.27)), b=top.add(new Point(7.3,k*4.16,.28));
                ink(0x4c382a,1.0,a,b);
                ink(0xb18a5b,.67,a.to(b,.07),a.to(b,.89));
            }
        });
        if(load(cargo)) {
            Point freight=top.add(UP.scale(.44));
            part(freight,()->cargo(cargo,freight,FORWARD));
        }
    }

    private void draw(Prop prop,double wheelTravel,Prop load,boolean cart,boolean torch) {
        leg(p.leftLeg);
        leg(p.rightLeg);
        part(p.chest.to(p.waist,.39),this::trunk);
        arm(p.left);
        arm(p.right);
        part(p.head,this::face);
        if(dressed()) {
            part(p.mount(-6.4,-1.55,-15.3),this::pouch);
        }
        if(layer==Layer.EQUIPPED) {
            Point hands=p.right.hand().to(p.left.hand(),.5);
            if(cart || prop==Prop.CART) {
                Point handles=p.action==Action.CART ? hands:PARKED_HANDLES;
                cart(handles,wheelTravel,load);
            }
            if(load(prop) || (prop==Prop.NONE && load(load) && !cart)) {
                Prop kind=load(prop) ? prop:load;
                part(hands.add(UP.scale(1.7)),()->cargo(kind,hands.add(FORWARD.scale(1.2)),FORWARD));
            } else if(prop!=Prop.NONE && prop!=Prop.CART) {
                Point hand=p.right.hand(), axis=p.gripAxis;
                Point workSide = p.workToolSide();
                part(hand.add(axis.scale(2.7)),()->tool(prop,hand,axis,workSide));
                part(hand.add(FORWARD.scale(.23)),()->fingers(hand));
                if (workSide != null && (prop == Prop.PICK || prop == Prop.AXE)) {
                    Point helper = p.left.hand();
                    part(helper.add(FORWARD.scale(.23)),()->fingers(helper));
                }
                if(!cart && load(load)) {
                    Point packet=p.mount(0,-6.8,-11.65);
                    part(packet,()->cargo(load,packet,FORWARD));
                }
            }
            if(torch && prop!=Prop.TORCH) {
                Point fixture=p.mount(4.25,-5.22,-12.3);
                part(fixture,()->tool(Prop.TORCH,fixture,new Point(.18,-.21,.95)));
            }
            if(p.action==Action.HEAL) {
                double lift=p.phase*5;
                Point effect=p.mount(4.2,4.4,-4.65).add(UP.scale(lift));
                part(effect,()->{
                    pad(0x80ffc86e,effect,1.8,1.8);
                    pad(0x96edc998,effect.add(new Point(-3.7,0,2.1)),.67,.67);
                });
            }
        }
        paintParts();
    }

    private void paintParts() {
        parts.sort(Comparator.comparingDouble(Part::z));
        for(Part part:parts) part.brush.run();
    }
}
