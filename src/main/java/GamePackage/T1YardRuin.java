package GamePackage;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.DoubleUnaryOperator;

import static GamePackage.Art.*;
import static GamePackage.PixelArt.shade;

/** The experimental outpost's own architectural wreck, in its existing courtyard coordinates. */
final class T1YardRuin {
    private static final double GROUND = 40;
    private static final int STONE = 0x74675b, MORTAR = 0x4a403a, SOOT = 0x3e302b;
    private static final int SPLIT = 0xba8856, TIMBER = 0x784c35;
    private static final int[][] PLAN = {
            {HallRooms.HALL.minU(),HallRooms.HALL.minV()}, {HallRooms.COUNCIL.minU(),HallRooms.HALL.minV()},
            {HallRooms.COUNCIL.minU(),HallRooms.COUNCIL.minV()}, {HallRooms.COUNCIL.maxU(),HallRooms.COUNCIL.minV()},
            {HallRooms.COUNCIL.maxU(),HallRooms.COUNCIL.maxV()}, {HallRooms.HALL.maxU(),HallRooms.COUNCIL.maxV()},
            {HallRooms.HALL.maxU(),HallRooms.HALL.maxV()}, {HallRooms.HALL.minU(),HallRooms.HALL.maxV()}
    };

    private record Point(double u, double v, double height) {}
    private record Part(double depth, Runnable paint) {}

    private T1YardRuin() {}

    private static double x(TownHall.Projection p, Point a) {
        return p.exactX(a.u,a.v);
    }

    private static double y(TownHall.Projection p, Point a) {
        return GROUND + p.exactDepth(a.u,a.v)*TownHall.HALL_PITCH-a.height;
    }

    private static void paint(Graphics2D g,TownHall.Projection p,int color,Point... corners) {
        double[] xy = new double[corners.length*2];
        for (int i=0;i<corners.length;i++) {
            xy[2*i] = x(p,corners[i]);
            xy[2*i+1] = y(p,corners[i]);
        }
        poly(g,color,xy);
    }

    private static Point at(double u,double v,double h) {
        return new Point(u,v,h);
    }

    private static Point raised(Point a,double h) {
        return at(a.u,a.v,h);
    }

    private static void stroke(Graphics2D g,TownHall.Projection p,int shade,double width,Point a,Point b) {
        line(g,shade,width,x(p,a),y(p,a),x(p,b),y(p,b));
    }

    private static double smooth(double t) {
        double n=Math.clamp(t,0,1);
        return n*n*(3-2*n);
    }

    private static void box3(Graphics2D g,TownHall.Projection p,double u,double v,double w,double l,double h,int color) {
        var a=at(u-w,v-l,0);
        var b=at(u+w,v-l,0);
        var c=at(u+w,v+l,0);
        var d=at(u-w,v+l,0);
        if (p.cos()>0) paint(g,p,shade(color,-19),d,c,raised(c,h),raised(d,h));
        else paint(g,p,shade(color,-17),a,b,raised(b,h),raised(a,h));
        if (p.sin()>0) paint(g,p,shade(color,-30),a,d,raised(d,h),raised(a,h));
        else paint(g,p,shade(color,-27),b,c,raised(c,h),raised(b,h));
        paint(g,p,color,raised(a,h),raised(b,h),raised(c,h),raised(d,h));
        stroke(g,p,shade(color,21),.9,raised(d,h),raised(c,h));
    }

    private static void tiles(Graphics2D g,TownHall.Projection p,Point c,double angle,double w,double l,int tile) {
        double cos=Math.cos(angle), sin=Math.sin(angle);
        Point a=tilePoint(c,cos,sin,-w,-l,3), b=tilePoint(c,cos,sin,w-3,-l,2);
        Point d=tilePoint(c,cos,sin,-w+1,l-2,.4), e=tilePoint(c,cos,sin,w,l,0);
        paint(g,p,0x672b241f,raised(a,.1),raised(b,.1),raised(e,.1),raised(d,.1));
        paint(g,p,SOOT,a,b,e,d);
        paint(g,p,tile,tilePoint(c,cos,sin,-w+1,-l+1,3.15),tilePoint(c,cos,sin,w-4,-l+1,2.1),
                tilePoint(c,cos,sin,w-1,l-.8,.25),tilePoint(c,cos,sin,-w+2,l-2.8,.65));
        for (int j=1;j<=4;j++) {
            double v=-l+.38*l*j;
            double height=3.0*(1-(v+l)/(2*l));
            Point left=tilePoint(c,cos,sin,-w+2,v,height);
            Point right=tilePoint(c,cos,sin,w-3,v+.2,height);
            stroke(g,p,shade(tile,-22),1.15,left,right);
            stroke(g,p,shade(tile,23),.85,tilePoint(c,cos,sin,-w+2,v+.74,height),right);
            for (int i=-1;i<2;i++) {
                double offset=4*i+(j%2==0 ? .8:-.8);
                stroke(g,p,shade(tile,-24),.75,tilePoint(c,cos,sin,offset,v,height),
                        tilePoint(c,cos,sin,offset,v-2.8,height+.29));
            }
        }
        stroke(g,p,SPLIT,1.8,a,d);
    }

    private static Point tilePoint(Point center,double cos,double sin,double u,double v,double rise) {
        return at(center.u+cos*u-sin*v,center.v+sin*u+cos*v,center.height+rise);
    }

    private static void sill(Graphics2D g,TownHall.Projection p,Point a,Point b,int seed,ArrayList<Part> parts) {
        double distance=Math.hypot(a.u-b.u,a.v-b.v);
        int chunks=Math.max(2,(int)Math.ceil(distance/8.5));
        for (int i=0;i<chunks;i++) {
            double t=(i+.5)/chunks;
            var middle=at(a.u+(b.u-a.u)*t,a.v+(b.v-a.v)*t,0);
            int k=seed*13+i*19;
            double width=a.u==b.u ? 2.45 : distance/chunks*.48;
            double length=a.u==b.u ? distance/chunks*.48 : 2.45;
            double height=2.2+Math.floorMod(k,7)*.47;
            parts.add(new Part(p.exactDepth(middle.u,middle.v),() ->
                    box3(g,p,middle.u,middle.v,width,length,height,shade(STONE,Math.floorMod(k,30)-13))));
        }
    }

    private static void roomSill(Graphics2D g,TownHall.Projection p,HallRooms.Room r,int seed,ArrayList<Part> parts) {
        var a=at(r.minU(),r.minV(),0);
        var b=at(r.maxU(),r.minV(),0);
        var c=at(r.maxU(),r.maxV(),0);
        var d=at(r.minU(),r.maxV(),0);
        sill(g,p,a,b,seed,parts);
        sill(g,p,b,c,seed+1,parts);
        sill(g,p,c,d,seed+2,parts);
        sill(g,p,d,a,seed+3,parts);
    }

    private static void pier(Graphics2D g,TownHall.Projection p,HallRooms.Room r) {
        box3(g,p,r.u(),r.v(),r.halfU()+1,r.halfV()+1,9,0x827464);
        box3(g,p,r.u(),r.v(),r.halfU()-3,r.halfV()-3,11,0x58463a);
        for (int u : new int[]{r.minU()+2,r.maxU()-2}) {
            for (int v : new int[]{r.minV()+2,r.maxV()-2}) {
                int h=18+Math.floorMod(u*3+v,13);
                box3(g,p,u,v,3,3,h,TIMBER);
                stroke(g,p,SPLIT,1.8,at(u-2,v,h),at(u+2,v,h-3));
            }
        }
        stroke(g,p,0x30292b,3.8,at(r.minU()+7,r.v()-8,12),at(r.u()+4,r.maxV()-5,12));
        stroke(g,p,0x9c6c47,2,at(r.minU()+7,r.v()-8,12),at(r.u()+4,r.maxV()-5,12));
    }

    private static void beam(Graphics2D g,TownHall.Projection p,Point a,Point b,int seed) {
        stroke(g,p,SOOT,6+seed%3,a,b);
        stroke(g,p,shade(TIMBER,seed%24-10),4+seed%3,a,b);
        stroke(g,p,SPLIT,1.1,raised(a,a.height+1.6),raised(b,b.height+1.6));
    }

    private static void bell(Graphics2D g,TownHall.Projection p,int u,int v) {
        // Fallen hardwood yoke, perpendicular to a single bronze casting. The crown
        // still rests against it, while the flared mouth actually touches the rubble.
        beam(g,p,at(u-13,v-12,3),at(u+14,v-10,6),4);
        stroke(g,p,0x514031,2.4,at(u,v-12,7),at(u,v-9,11));
        double[][] profile={{-10,1.8},{-8,3},{-6,4.7},{-2,5.25},
                {2,5.9},{6,7.5},{8,10.1},{9.5,10.3},{10,8.4},{7,7.5},{3,5.65},{-2,3.8},{-5,1.1}};
        int slices=16;
        var faces=new ArrayList<Part>();
        for(int ring=0;ring<profile.length-1;ring++) {
            for(int i=0;i<slices;i++) {
                double a=(2*Math.PI*i)/slices,b=(2*Math.PI*(i+1))/slices;
                var q=bellPoint(u,v,profile[ring],a);
                var r=bellPoint(u,v,profile[ring+1],a);
                var t=bellPoint(u,v,profile[ring+1],b);
                var w=bellPoint(u,v,profile[ring],b);
                double normal=(a+b)/2;
                int light=(int)(33*Math.sin(normal)-15*Math.cos(normal));
                int brass=ring==7?0xc38d41:ring>=8?0x57391f:ring==6?0xd39b45:0xa77535;
                int color=shade(brass,ring>=8 ? -light/3 : light);
                double depth=(bellDepth(p,q)+bellDepth(p,r)+bellDepth(p,t)+bellDepth(p,w))/4;
                // The facets are convex on the outside and concave past the lip;
                // cull backs in screen space before sorting the visible bronze.
                double signed=(x(p,r)-x(p,q))*(y(p,w)-y(p,q))-(y(p,r)-y(p,q))*(x(p,w)-x(p,q));
                if(signed>0) faces.add(new Part(depth,()->paint(g,p,color,q,r,t,w)));
            }
        }
        var tip=at(u+.8,v+8.8,9.3);
        if (p.cos() > .11) faces.add(new Part(bellDepth(p,tip),()-> {
            stroke(g,p,0x6a4628,2,at(u,v+1,11.3),tip);
            oval(g,0x9a6836,x(p,tip),y(p,tip),2.2,1.8);
        }));
        faces.sort(Comparator.comparingDouble(Part::depth));
        for(var f:faces) f.paint.run();
    }

    private static Point bellPoint(double u,double v,double[] ring,double angle) {
        double axial=ring[0], radius=ring[1];
        return at(u+radius*Math.cos(angle),v+axial,radius*Math.sin(angle)+12.2-.17*axial);
    }

    private static double bellDepth(TownHall.Projection p,Point a) {
        return p.exactDepth(a.u,a.v)+a.height*TownHall.HALL_PITCH;
    }

    private static void wall(Graphics2D g,TownHall.Projection p,ArrayList<Part> parts,int u,int v,
                             boolean runsU,int... courses) {
        for(int i=0;i<courses.length;i++) {
            int pu=u+(runsU?8*i:0),pv=v+(runsU?0:8*i);
            int size=courses[i];
            if(size<=0) continue;
            add(parts,p,pu,pv,()->{
                double hw=runsU?4.05:3.7, hl=runsU?3.7:4.05;
                box3(g,p,pu,pv,hw,hl,size*5.2,MORTAR);
                for(int course=0;course<size;course++) {
                    var copy=(Graphics2D)g.create();
                    copy.translate(0,-course*5.2);
                    int tint=shade(STONE,Math.floorMod(pu*13+pv*17+course*23,36)-10);
                    box3(copy,p,pu,pv,hw-.22,hl-.22,4.6,tint);
                    boolean shift=(course&1)==0;
                    double seam=shift?1.6:-1.55;
                    double frontV=p.cos()>0?hl:-hl, frontU=p.sin()>0?-hw:hw;
                    stroke(copy,p,MORTAR,.82,at(pu+seam,pv+frontV,1),at(pu+seam+.2,pv+frontV,4.35));
                    stroke(copy,p,MORTAR,.75,at(pu+frontU,pv-seam,1),at(pu+frontU,pv-seam-.15,4.35));
                    copy.dispose();
                }
            });
        }
    }

    static void smoke(Graphics2D g,TownHall.Projection p,int tick) {
        // Smouldering beams in two fixed cells, not steam issuing from a vanished chimney.
        var previousPaint = g.getPaint();
        int[][] sources={{-20,-35,7},{60,-13,4}};
        for(int s=0;s<sources.length;s++) {
            var n=sources[s];
            for(int i=0;i<8;i++) {
                double age=Math.floorMod(tick+i*8+23*s,64)/64.;
                double u=n[0] + (13+4*s)*age + Math.sin(age*7+2*s)*3*age;
                double v=n[1]-20*age;
                var center=at(u,v,n[2]+(66-14*s)*age);
                double radius=(4+17*age)*(1-.18*s);
                int alpha=(int)((136-23*s)*Math.min(1,age*10)*Math.pow(1-age,1.3));
                if (alpha < 3) continue;
                float px = (float)x(p,center);
                float py = (float)y(p,center);
                float spread = (float)radius;
                float[] stops = {0, .54f, 1};
                java.awt.Color[] tints = {
                        new java.awt.Color(176,161,149,alpha),
                        new java.awt.Color(176,161,149,alpha/3),
                        new java.awt.Color(176,161,149,0)
                };
                g.setPaint(new java.awt.RadialGradientPaint(px,py,spread,stops,tints));
                g.fill(new java.awt.geom.Ellipse2D.Float(px-spread,py-spread,2*spread,2*spread));
            }
        }
        g.setPaint(previousPaint);
    }

    private static void floor(Graphics2D g,TownHall.Projection p,HallRooms.Room r,int color,int wood) {
        double a=r.minU()+2,b=r.maxU()-2,c=r.minV()+2,d=r.maxV()-2;
        paint(g,p,color,at(a,c,.28),at(b,c,.28),at(b,d,.28),at(a,d,.28));
        for(int i=r.minU()+5;i<r.maxU()-3;i+=6) {
            double from=c+Math.floorMod(i*11,5),to=d-Math.floorMod(i*13,5);
            stroke(g,p,wood,1.05,at(i,from,.42),at(i,to,.42));
            for(int v=(int)c+10+Math.floorMod(i,9);v<d-4;v+=13)
                stroke(g,p,wood,.75,at(i,v,.47),at(i+4,v,.47));
        }
    }

    private static void burnedFloor(Graphics2D g,TownHall.Projection p,int u,int v,int r,int hash) {
        var outline=new Point[11];
        for(int j=0;j<outline.length;j++) {
            double angle=j*2*Math.PI/outline.length;
            double radius=r*(.72+Math.floorMod(hash+j*13,17)*.016);
            outline[j]=at(u+Math.cos(angle)*radius,v+Math.sin(angle)*radius,.65);
        }
        paint(g,p,0xa3322723,outline);
        for(int n=0;n<11;n++) {
            double uu=u+Math.floorMod(hash+n*17,2*r)-r;
            double vv=v+Math.floorMod(hash+n*19,2*r)-r;
            if(Math.hypot(uu-u,(vv-v)*1.12)>r*.8) continue;
            stroke(g,p,0x8975695d,1.05,at(uu,vv,.71),at(uu+3+n%3,vv-1,.71));
        }
    }

    // Fractured original cladding: stone footing below, upright remnant
    // above, with the exposed side thickness visible during the orbit.
    private static void brokenCladding(Graphics2D g,TownHall.Projection p,ArrayList<Part> parts,
                                       int u,int v,boolean alongU,int tint,int... heights) {
        for(int i=0;i<heights.length;i++) {
            if(heights[i]<1) continue;
            int a=u+(alongU?5*i:0),b=v+(alongU?0:5*i);
            int h=heights[i],j=i;
            int c=shade(tint,Math.floorMod(a*13+b*7,15)-8);
            add(parts,p,a,b,()->{
                double hw=alongU?2.45:1.55,hl=alongU?1.55:2.45;
                box3(g,p,a,b,hw+.37,hl+.37,5,0x827565);
                double l=h+Math.floorMod(a+b,3),r=h-2-Math.floorMod(a-b,4);
                var aa=at(a-hw,b-hl,5);var bb=at(a+hw,b-hl,5);
                var cc=at(a+hw,b+hl,5);var dd=at(a-hw,b+hl,5);
                var ta=raised(aa,l);var tb=raised(bb,alongU?r:l);
                var tc=raised(cc,r);var td=raised(dd,alongU?l:r);
                if(p.cos()<0) paint(g,p,shade(c,8),aa,bb,tb,ta);
                else paint(g,p,shade(c,-5),dd,cc,tc,td);
                if(p.sin()>0) paint(g,p,shade(c,-16),aa,dd,td,ta);
                else paint(g,p,shade(c,-11),bb,cc,tc,tb);
                paint(g,p,j%3==0?0xc08e60:0x9d7151,ta,tb,tc,td);
                if(j%2==0) {
                    var q=alongU?(p.cos()>0?dd:aa):(p.sin()>0?aa:bb);
                    stroke(g,p,shade(c,-30),1.25,raised(q,5.15),raised(q,h-2));
                }
            });
        }
    }

    private static void entrance(Graphics2D g,TownHall.Projection p,ArrayList<Part> parts,TeamLivery owner) {
        var entry=HallRooms.VESTIBULE;
        int v=entry.maxV();
        // Keep the doorway empty. The stone stairs still point to the two
        // broken jambs, so this end of the ruin remains the unmistakable front.
        for(int i=0;i<3;i++) {
            int k=i, row=v+3+i*5;
            for(int u:new int[]{-14,-5,4,13}) {
                int stoneU=u;
                add(parts,p,stoneU,row,()->box3(g,p,stoneU,row,4.35,2.4,
                        6-k*2+(stoneU==-14?.5:0),shade(0x9b8872,(stoneU+k)%7-3)));
            }
        }
        for(int sign:new int[]{-1,1}) {
            int u=sign*17;
            add(parts,p,u,v,()->{
                box3(g,p,u,v,3.8,3.6,6,0x8b7b69);
                box3(g,p,u,v,2.7,2.35,sign<0?27:16,0x594033);
                double h=sign<0?27:16;
                stroke(g,p,SPLIT,1.5,at(u-2,v,h),at(u+2,v,h-2));
                stroke(g,p,0x976746,1.2,at(u-sign*1.65,v,6),at(u-sign*1.65,v,h-2));
            });
        }
        brokenCladding(g,p,parts,-19,v-6,false,0x664737,21,24,16);
        // A fragment of the front's diamond plate lies beside, not across, the threshold.
        add(parts,p,25,v+7,()->{
            var a=at(26,v-.5,3.8);var b=at(32,v+6,3.2);
            var c=at(24,v+12,1.2);var d=at(18,v+5,1.8);
            paint(g,p,0x4c3830,a,b,c,d);
            paint(g,p,owner.paint(0x4f6b8d),at(26,v+2,3.75),at(29,v+6,3.2),
                    at(24,v+9,1.9),at(21,v+5,2.3));
            stroke(g,p,0xb59159,1.2,a,d);
        });
    }

    private static void fallScatter(Graphics2D g,TownHall.Projection p,ArrayList<Part> parts,
                                    HallRooms.Room r,int seed) {
        for(int i=0;i<18;i++) {
            int u=r.minU()+5+Math.floorMod(seed+i*11,r.maxU()-r.minU()-10);
            int v=r.minV()+5+Math.floorMod(seed*17+i*7,r.maxV()-r.minV()-10);
            double size=1.1+Math.floorMod(seed+i*9,8)*.21;
            double height=.9+Math.floorMod(seed+i*7,9)*.26;
            int c=shade(i%4==0?0x8a6c4f:0x807064,Math.floorMod(u*i+v,21)-10);
            add(parts,p,u,v,()->box3(g,p,u,v,size,size*.74,height,c));
        }
    }

    static void foundation(Graphics2D g,TownHall.Projection p) {
        var points = new Point[PLAN.length];
        for (int i=0;i<points.length;i++) {
            points[i]=at(PLAN[i][0],PLAN[i][1],.22);
        }
        paint(g,p,0xb4564940,points);
        floor(g,p,HallRooms.HALL,0xbd6b5140,0x91694c36);
        floor(g,p,HallRooms.COUNCIL,0xbb775940,0x8c584230);
        floor(g,p,HallRooms.VESTIBULE,0xa481705e,0x775b4c42);
        floor(g,p,HallRooms.PANTRY,0xa67d684f,0x8a615546);
        floor(g,p,HallRooms.GRAIN,0x9b695642,0x734e4232);
        burnedFloor(g,p,-20,-35,14,9);
        burnedFloor(g,p,60,-13,15,37);
        burnedFloor(g,p,12,-9,12,17);
    }

    static void settled(Graphics2D g,TownHall.Projection p,int frame,TeamLivery owner) {
        var parts = new ArrayList<Part>();
        // Fixed outlines and rubble are keyed to the original L plan, never the camera.
        if (frame>=7) {
            add(parts,p,HallRooms.STAIRS.u(),HallRooms.STAIRS.v(),() -> pier(g,p,HallRooms.STAIRS));
            add(parts,p,-61,-20,() -> bell(g,p,-61,-20));
            add(parts,p,59,-2,() -> {
                box3(g,p,59,-2,7,5,11,0x8c7160);
                box3(g,p,61,-4,4,3,16,0x78584a);
                box3(g,p,53,3,3,2,4,0xa6866d);
            });
        }
        if (frame>=9) {
            for (int i=0;i<PLAN.length;i++) {
                int j=(i+1)%PLAN.length;
                sill(g,p,at(PLAN[i][0],PLAN[i][1],0),at(PLAN[j][0],PLAN[j][1],0),i,parts);
            }
            roomSill(g,p,HallRooms.VESTIBULE,11,parts);
            roomSill(g,p,HallRooms.PANTRY,16,parts);
            roomSill(g,p,HallRooms.TOOL_BAY,18,parts);
            // Give the store only surviving corners, to show a separate outbuilding.
            var store=HallRooms.GRAIN;
            sill(g,p,at(store.minU(),store.minV(),0),at(store.maxU(),store.minV(),0),20,parts);
            sill(g,p,at(store.minU(),store.minV(),0),at(store.minU(),store.maxV(),0),21,parts);
            entrance(g,p,parts,owner);
            // Standing fragments are on the original sills and rise as staggered
            // masonry courses, leaving genuine breaks to read the ruined L plan.
            wall(g,p,parts,-33,-52,false,5,5,4,3,2);
            wall(g,p,parts,-29,-55,true,6,5,4,3);
            wall(g,p,parts,44,-65,true,2,2,3,3);
            brokenCladding(g,p,parts,51,-65,true,0x775640,10,19,23,15,9);
            brokenCladding(g,p,parts,60,35,true,0xb7875b,14,22,25,17,11);
            brokenCladding(g,p,parts,-49,43,true,0x6a4834,8,15,17,12,7);
            wall(g,p,parts,71,-62,false,5,5,4,2);
            wall(g,p,parts,31,0,false,2,4,5,4);
            wall(g,p,parts,-11,28,true,1,2,3,2,1);
        }
        if (frame>=10) {
            int tile=owner.paint(0x3e608b);
            fallScatter(g,p,parts,HallRooms.HALL,13);
            fallScatter(g,p,parts,HallRooms.COUNCIL,41);
            fallScatter(g,p,parts,HallRooms.PANTRY,57);
            add(parts,p,-43,-56,() -> tiles(g,p,at(-43,-56,.3),-.35,15,12,shade(tile,-10)));
            add(parts,p,4,-21,() -> tiles(g,p,at(4,-21,.3),.28,18,13,tile));
            add(parts,p,61,-46,() -> tiles(g,p,at(61,-46,.3),-.37,13,9,shade(tile,7)));
            add(parts,p,44,21,() -> tiles(g,p,at(44,21,.3),.42,16,8,shade(tile,-12)));
            for (int i=0;i<8;i++) {
                int n=i, u=-52+i*12, v=(i%2==0 ? -47:16)+Math.floorMod(i*11,16);
                add(parts,p,u,v,() -> beam(g,p,at(u-9,v-8,3),at(u+11,v+6,1),n));
                int crockU=u+6, crockV=v-9;
                add(parts,p,crockU,crockV,() -> box3(g,p,crockU,crockV,2,2,1.5+(n%4),0x726257));
            }
        }
        if (frame>=12) {
            for (int u : new int[]{-87,-48,42,87}) {
                int v=HallRooms.PALISADE;
                add(parts,p,u,v,() -> {
                    box3(g,p,u,v,2.8,3.1,7,TIMBER);
                    beam(g,p,at(u,v,6),at(u+7,v-17,1),u);
                });
            }
            int[] sideValues={-HallRooms.PALISADE,HallRooms.PALISADE};
            for (int side : sideValues) {
                for (int v : new int[]{-85,-31,39,85}) {
                    add(parts,p,side,v,() -> box3(g,p,side,v,2.6,2.9,8+Math.floorMod(v,5),TIMBER));
                }
            }
        }
        parts.sort(Comparator.comparingDouble(Part::depth));
        for (Part part : parts) {
            part.paint.run();
        }
    }

    private static void add(ArrayList<Part> parts,TownHall.Projection p,double u,double v,Runnable paint) {
        parts.add(new Part(p.exactDepth(u,v),paint));
    }

    static int delay(TownHall.Projection p,int x,double depth) {
        double u=p.cos()*x-p.sin()*depth, v=p.sin()*x+p.cos()*depth;
        if (Math.abs(u)>99 || Math.abs(v)>99) return 7;
        if (u<-36 && u>-66 && v<-25 && v>-58) return 0; // Tower shafts go first.
        if (u>44 && v>-25 && v<35) return 1; // Brick flue and pantry.
        if (u>37 && v<-29) return 3; // Council gable.
        if (Math.abs(u)<34 && v<25) return 4; // Long hall.
        return 5; // Porch and yard wings.
    }

    static void fallingPiece(Graphics2D g, TownHall.Projection p,int x,double depth, int frame,
                             DoubleUnaryOperator edge,java.util.function.Consumer<Graphics2D> draw) {
        int delay=delay(p,x,depth);
        if (frame<=delay) {
            draw.accept(g);
            return;
        }
        double t=(frame-delay)/7.;
        if (t>=1) return;
        double shift=smooth(t);
        var section=(Graphics2D)g.create();
        // Clip each fragment to the front of its original world-space footing,
        // not to one horizontal screen line through neighboring structures.
        var gate=new Path2D.Double();
        gate.moveTo(-235,-310);
        gate.lineTo(235,-310);
        for (int at=235;at>=-235;at-=4) {
            double row=edge==null ? depth : edge.applyAsDouble(at);
            gate.lineTo(at,GROUND+row*TownHall.HALL_PITCH+2);
        }
        gate.closePath();
        section.clip(gate);
        double moveU=13*shift, moveV=5*shift;
        section.translate(p.exactX(moveU,moveV),p.exactDepth(moveU,moveV)*TownHall.HALL_PITCH+208*t*t);
        draw.accept(section);
        section.dispose();
    }

    static void dust(Graphics2D g,TownHall.Projection p,int frame,int band) {
        int[][] nuclei = {
                {HallRooms.STAIRS.u(),HallRooms.STAIRS.v(),2},
                {HallRooms.PANTRY.u(),HallRooms.PANTRY.v(),4},
                {HallRooms.HALL.u(),HallRooms.HALL.v(),6}
        };
        for (int piece=0;piece<nuclei.length;piece++) {
            var n=nuclei[piece];
            double t=(frame-n[2])/7.0;
            if (t<=0 || t>=1) continue;
            for (int i=0;i<7;i++) {
                double a=(i*2.39+piece)*Math.PI;
                double spread=8+t*(10+2*i);
                var center=at(n[0]+Math.cos(a)*spread,n[1]+Math.sin(a)*spread,3+t*(8+i%3*4));
                int fade=(int)(72*Math.sin(Math.PI*t));
                oval(g,fade<<24 | (band>=3 ? 0xb69b77:0xaa9279),
                        x(p,center),y(p,center),4+i%4+t*8,2.4+i%4+t*5);
            }
        }
    }

    static void impact(Graphics2D g,TownHall.Projection p,int damage,int frame,TeamLivery owner) {
        var hall=HallRooms.HALL;
        var pantry=HallRooms.PANTRY;
        var stairs=HallRooms.STAIRS;
        var cover=YardDepth.union(YardDepth.house(p,hall,false,hall.halfU()+4,hall.halfV()+6,-34,34),
                YardDepth.house(p,pantry,true,pantry.halfV()+2,pantry.halfU()+2,-12,26),
                YardDepth.box(p,stairs.u(),stairs.v(),stairs.halfU(),stairs.halfV(),-84,41));
        double t=(frame+.5)/Animation.POSES;
        int tile=owner.paint(0x3e608b);
        for(int side:new int[]{-1,1}) {
            int u0=hall.u()+side*23;
            int v0=hall.v()+side*20;
            for(int i=0;i<4+2*damage;i++) {
                double local=Math.clamp((t-(i%3)*.035)*1.25,0,1);
                int color=i%3==0?tile:i%3==1?TIMBER:STONE;
                double u=u0+side*(4+(9+i%4*3)*local), v=v0+(i%5-2)*(1+4*local);
                double height=(82-i%4*5)*(1-local*local)+29*local*(1-local);
                double x=p.exactX(u,v),depth=p.exactDepth(u,v),y=GROUND+depth*TownHall.HALL_PITCH-height;
                if(depth+.8<cover.front(x,y) || local>=1) continue;
                var chip=(Graphics2D)g.create();
                chip.translate(x,y);
                chip.rotate(i+local*4);
                double w=i%3==0?2.8:1.55;
                poly(chip,color,-w,-1,w,-.7,w+.8,.6,-w+.25,2);
                line(chip,shade(color,35),.67,-w,-1,w,-.72);
                chip.dispose();
            }
            if(t>.42) for(int i=0;i<4;i++) {
                double age=(t-.42)/.58;
                double u=u0+side*(25+i*2+age*7),v=v0+i*4-7;
                double x=p.exactX(u,v),depth=p.exactDepth(u,v);
                double y=GROUND+depth*TownHall.HALL_PITCH-age*(5+i*2);
                if(depth+.8<cover.front(x,y)) continue;
                int color=((int)(62*Math.sin(Math.PI*age))<<24)|0xa89176;
                oval(g,color,x,y,3.8+age*8,2.1+age*4.5);
            }
        }
    }

    static void tornBoards(Graphics2D g,int half,int top,int damage,boolean plaster) {
        if (damage<1) return;
        double u=half*.48;
        double v=top+(31-top)*.69;
        line(g,0x55362e,1.35,u-7,v-2,u-3,v+1);
        line(g,0x55362e,1.35,u-3,v+1,u-4,v+5);
        line(g,0xcb965e,.9,u-5,v-1,u-2,v+2);
        if (damage>=2) {
            poly(g,0x9f351f1b,u-12,v-3,u-3,v-8,u+1,v-4,u+8,v-1,u+4,v+4,u-1,v+2,u-8,v+8);
            line(g,plaster ? 0xe9b585 : SPLIT,1.55,u-12,v-3,u-3,v-8);
            line(g,SPLIT,1.1,u+8,v-1,u+4,v+4);
        }
        if (damage>=3) {
            poly(g,0x33262b,u-13,v-2,u-6,v-13,u-1,v-11,u+2,v-5,u+9,v-6,u+6,v+9,u-2,v+13,u-9,v+7);
            line(g,0xe2a467,1.75,u-13,v-2,u-6,v-13);
            line(g,0x9e6740,2.2,u-9,v+6,u-2,v+13);
            line(g,SPLIT,1.3,u-12,v+1,u-5,v-2);
            line(g,SPLIT,1.3,u+1,v+5,u+7,v+1);
        }
    }
}
