package GamePackage;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.shade;

/** Optional T1 relief: drafted face by face, projected from the hall's local ground plane. */
final class HallYard {
    static final boolean ENABLED = Boolean.getBoolean("tesil.experimentalHallYard");
    static final int U=HallRooms.WORK.u(), V=HallRooms.WORK.v();
    static final int HALF_U=HallRooms.WORK.halfU(), HALF_V=HallRooms.WORK.halfV();
    static final int STOCK_U=HallRooms.RECEIVING.u(), STOCK_V=HallRooms.RECEIVING.v();
    static final int STOCK_W=HallRooms.RECEIVING.halfU(), STOCK_L=HallRooms.RECEIVING.halfV();
    static final int WATER_U=HallRooms.WATER.u(), WATER_V=HallRooms.WATER.v();
    static final int WATER_W=HallRooms.WATER.halfU(), WATER_L=HallRooms.WATER.halfV();
    private static final int FLOOR = 40, TIMBER = 0x805034, TRIM = 0xbf8e57, STONE = 0x756963;
    private static final int BACK=HallRooms.WORK.minV(), FRONT=HallRooms.WORK.maxV();
    private static final int OUTER=HallRooms.WORK.minU();
    static final int ROOF_INNER=HallRooms.HALL.minU();
    static final double ROOF_SLOPE=-29.0/(ROOF_INNER-OUTER);
    private record Point(double u, double v, double z) {}
    private record Face(int color, Point[] corners) {}

    private HallYard() {}

    static void paving(Graphics2D ground, double scale, int edge, int damage) {
        var g = (Graphics2D) ground.create();
        g.clipRect(-edge + 5, -edge + 5, 2 * edge - 10, 2 * edge - 10);
        g.scale(scale, scale);
        // A thin verge remains outside the expanded enclosure, not a second empty yard.
        int rim=HallRooms.PALISADE;
        box(g,0x645b48,-rim,-rim,2*rim,2*rim);
        for(int u=-101;u<102;u+=10) for(int v=-101;v<102;v+=11) {
            int k=Math.floorMod(u*13+v*7,17);
            if(k<8) box(g,shade(0x70694d,k-5),u+k%4,v,3+k%6,2+k%3);
        }
        var yard=HallRooms.TURN;
        box(g,0x82705b,yard.minU(),yard.minV(),yard.maxU()-yard.minU(),yard.maxV()-yard.minV());
        // Curving wheel tracks wear only the turning court. The doorway has its own stone path.
        for(int sign:new int[]{-1,1}) {
            for(int n=0;n<12;n++) {
                double a=(n/12.)*Math.PI, b=((n+1)/12.)*Math.PI;
                line(g,0x6a594a,2.1,sign*35+18*Math.cos(a),99-18*Math.sin(a),
                        sign*35+18*Math.cos(b),99-18*Math.sin(b));
            }
        }
        box(g,0x6e6154,-25,43,50,62);
        for(int v=45;v<=102;v+=8)
            for(int u=-22;u<24;u+=12)
                box(g,shade(0x9b8a73,(v+u)%8-4),u,v,10,6);
        for (var room : new HallRooms.Room[]{HallRooms.WORK,HallRooms.RECEIVING,HallRooms.WATER,HallRooms.TIMBER}) {
            int u0=room.minU(),v0=room.minV(),u1=room.maxU(),v1=room.maxV();
            box(g,0x584b42,u0,v0,u1-u0,v1-v0);
            box(g,damage<2?0x8e795f:0x71604f,u0+2,v0+2,u1-u0-4,v1-v0-4);
            for (int v=v0+5;v<v1-2;v+=7) {
                line(g,0x655445,.9,u0+2,v,u1-2,v);
                for (int u=u0+7+Math.floorMod(v,3)*2;u<u1-4;u+=11)
                    line(g,0x71604e,.75,u,v,u,v+5);
            }
        }
        // A continuous service surface links the rear shop lane and cistern
        // to the east-facing grain door. No objects in the turning throat.
        poly(g,0x786952,-97,-62,-8,-62,-8,-94,44,-94,49,-83,44,-74,15,-74,7,-54,-97,-54);
        for (int u=-96;u<-10;u+=10) {
            box(g,shade(0x95816a,u%7),u,-61,8,2);
        }
        for (int v=-92;v<-69;v+=7) {
            for (int u=-4+Math.floorMod(v,3);u<44;u+=10)
                box(g,shade(0x99846c,(v+u)%5),u,v,8,5);
        }
        // A fork off the entry lane reaches the pantry step and loading deck.
        poly(g,0x7d6b57,18,79,41,79,41,44,68,44,68,50,53,50,53,89,18,89);
        for (int v=51;v<84;v+=7) box(g,shade(0x9a8670,v%5),43,v,8,5);
        for (int u=25;u<44;u+=9) box(g,0x97836a,u,81,7,6);
        var ramp=HallRooms.GRAIN_APRON;
        // Flare the service paving at the loading apron; the barrels stay to the east.
        for(int i=0;i<2;i++) for(int v=ramp.minV();v<ramp.maxV()-2;v+=6)
            box(g,shade(0x9b886c,Math.floorMod(v+i,5)),ramp.maxU()+i*7,v,6,5);
        var prep=HallRooms.PREP;
        box(g,0x584b42,prep.minU(),prep.minV(),28,28);
        for (int v=prep.minV()+2;v<prep.maxV()-2;v+=5) box(g,0x968167,prep.minU()+2,v,24,4);
        var toolSteps=HallRooms.TOOL_STEPS;
        // A short spur below the steps meets the entry paving without crossing it.
        for(int i=0;i<3;i++)
            box(g,shade(0x90806a,-3*i),toolSteps.maxU()-20+i*8,toolSteps.maxV()+i,7,5);
        // The narrow east wall strip is a drain, not an inaccessible second yard.
        for(int v=-65;v<87;v+=7) {
            box(g,0x584d43,96,v,5,6);
            box(g,0x93806c,99,v,2,6);
        }
        g.dispose();
    }

    record WorkshopMesh(TownHall.Projection p,ArrayList<Face> faces) {
        void paint(Graphics2D g) { draw(g,p,faces); }

        YardDepth.Surface surface() {
            return YardDepth.union(faces.stream().map(f-> {
                double[] xyz=new double[f.corners.length*3];
                for(int i=0;i<f.corners.length;i++) {
                    var q=f.corners[i];
                    xyz[3*i]=q.u; xyz[3*i+1]=q.v; xyz[3*i+2]=q.z;
                }
                return YardDepth.polygon(p,xyz);
            }).toArray(YardDepth.Surface[]::new));
        }
    }

    static final int TOOL_SADDLE_BACK=17;
    private static double saddleZ(double u,double v) {
        double join=HallRooms.TOOL_BAY.minV()-2;
        double t=(v-TOOL_SADDLE_BACK)/(join-TOOL_SADDLE_BACK);
        double upper=u<=ROOF_INNER ? roofHeight(u):
                -68+34*Math.abs(u-HallRooms.HALL.u())/37.;
        return upper*(1-t)+TownHall.toolRoofHeight(u)*t;
    }

    static WorkshopMesh toolSaddle(TownHall.Projection p,TeamLivery owner) {
        var r=HallRooms.TOOL_BAY;
        var faces=new ArrayList<Face>();
        int rear=TOOL_SADDLE_BACK, seam=r.minV()-2;
        // Tapered saddle: the high edge is seated on each parent slope;
        // the low edge lands exactly at the back course of the tool bay.
        for(int u=r.minU()-2;u<r.maxU()+2;) {
            int u1=Math.min(u+7,r.maxU()+2);
            if(u<ROOF_INNER && u1>ROOF_INNER) u1=ROOF_INNER;
            double a=saddleZ(u,rear), b=saddleZ(u1,rear), c=saddleZ(u1,seam), d=saddleZ(u,seam);
            // The four corners of a valley tile need not be coplanar.
            // Two triangles make depth unambiguous through side-on views.
            int color=owner.paint(shade(0x3e608b,Math.floorMod(u,4)*2-12));
            face(faces,color,u,rear,a,u1,rear,b,u,seam,d);
            face(faces,shade(color,3),u1,rear,b,u1,seam,c,u,seam,d);
            u=u1;
        }
        int u=r.minU()-2;
        face(faces,0x76513b,u,rear,saddleZ(u,rear),u,seam,saddleZ(u,seam),
                u,seam,saddleZ(u,seam)+4,u,rear,saddleZ(u,rear)+4);
        return new WorkshopMesh(p,faces);
    }

    static WorkshopMesh grainRamp(TownHall.Projection p) {
        var r=HallRooms.GRAIN_APRON;
        var faces=new ArrayList<Face>();
        double a=r.minU(),b=r.maxU(),c=r.minV(),d=r.maxV();
        double top=HallRooms.GRAIN_SILL,lip=39,ground=FLOOR+1, landing=a+3;
        cuboid(faces,a,landing,c,d,top,ground,0x897761,p);
        face(faces,0xa18b72,landing,c,top,b,c,lip,b,d,lip,landing,d,top);
        if(p.cos()>=0)
            face(faces,0x736350,landing,d,top,b,d,lip,b,d,ground,landing,d,ground);
        else face(faces,0x736350,landing,c,top,b,c,lip,b,c,ground,landing,c,ground);
        if(p.sin()<0) face(faces,0x6a5a50,b,c,lip,b,d,lip,b,d,ground,b,c,ground);
        for(int v=r.minV()+6;v<r.maxV()-2;v+=6)
            face(faces,0x82715f,landing,v,top-.08,b,v,lip-.08,b,v+.55,lip-.08,landing,v+.55,top-.08);
        return new WorkshopMesh(p,faces);
    }

    static WorkshopMesh toolSteps(TownHall.Projection p) {
        var r=HallRooms.TOOL_STEPS;
        var faces=new ArrayList<Face>();
        for(int i=0;i<3;i++) {
            int v=r.minV()+4*i;
            int rise=HallRooms.TOOL_THRESHOLD+i*3;
            cuboid(faces,r.minU(),r.maxU(),v,v+4,rise,FLOOR,shade(STONE,9+i*3),p);
            // A light nosing and recessed riser make the three levels legible
            // under the warm torchlight, even at game scale.
            face(faces,0xac9780,r.minU(),v+2.8,rise-.08,r.maxU(),v+2.8,rise-.08,
                    r.maxU(),v+4,rise-.08,r.minU(),v+4,rise-.08);
            if(p.cos()>.001) {
                double vf=v+4.05;
                face(faces,0x64574e,r.minU(),vf,rise+.9,r.maxU(),vf,rise+.9,
                        r.maxU(),vf,rise+1.9,r.minU(),vf,rise+1.9);
            }
        }
        return new WorkshopMesh(p,faces);
    }

    static WorkshopMesh workshop(TownHall.Projection p, int damage) {
        var faces = new ArrayList<Face>();
        for (int v : damage < 3 ? new int[]{-15,3,20} : new int[]{-15}) {
            cuboid(faces, -95, -86, v - 4, v + 4, 33, FLOOR, STONE, p);
            cuboid(faces, -92, -88, v - 2, v + 2, damage < 3 ? -10 : 24, 34, TIMBER, p);
        }
        if (damage<3) {
            // Bearing beam touches each post and the underside of the lean-to.
            cuboid(faces,-93,-87,-19,23,-10,-6,TIMBER,p);
            for (int u=-87;u<-55;u+=5)
                cuboid(faces,u,Math.min(u+5,-55),-19,-16,roofHeight(u)+4,38,
                        shade(TIMBER,(u%4)*2),p);
        }
        // Raised bench and laid-out lumber, rather than a second residential facade.
        if (damage < 3) {
            cuboid(faces, -86, -74, -12, 9, 23, 28, TRIM, p);
            for (int v : new int[]{-10, 7}) {
                cuboid(faces, -83, -79, v - 2, v + 2, 27, FLOOR, TIMBER, p);
            }
            cuboid(faces, -84, -77, -9, -3, 20, 23, 0xac8c58, p);
            cuboid(faces, -82, -76, 1, 7, 21, 23, 0x837f6f, p);
            // Knee braces connect the outer posts to the carrier, not to the house render.
            face(faces, shade(TRIM, -11), -89, -14, 7, -89, -14, 1,
                    -89, -3, -8, -89, -3, -3);
            face(faces, shade(TRIM, -11), -89, 14, 7, -89, 14, 1,
                    -89, 1, -8, -89, 1, -3);
            // The doubled workbench and the spaced posts cover the longer work bay.
            cuboid(faces,-89,-75,12,22,23,28,TRIM,p);
            for(int v:new int[]{14,20}) cuboid(faces,-85,-80,v-2,v+2,27,FLOOR,TIMBER,p);
            cuboid(faces,-86,-78,15,20,19,23,0xa68753,p);
        } else {
            for (int i = 0; i < 3; i++) {
                cuboid(faces, -88 + 3 * i, -85 + 3 * i, -14 + 6 * i, -6 + 6 * i,
                        37 - i, FLOOR, shade(TIMBER, -17), p);
            }
        }
        return new WorkshopMesh(p,faces);
    }

    static void stores(Graphics2D g, TownHall.Projection p, int damage) {
        var faces=new ArrayList<Face>();
        // Outer rack only: the cart can pull off the center lane without hitting the store-room steps.
        cuboid(faces,77,97,46,87,36,FLOOR,TIMBER,p);
        if(damage<3) {
            for(int i=0;i<4;i++) {
                int v=49+9*i;
                cuboid(faces,80,94,v,v+7,27+i%2*3,36,shade(TRIM,i*-4),p);
                cuboid(faces,79.8,94.2,v-.2,v+7.2,30+i%2*3,32+i%2*3,TIMBER,p);
            }
        }
        draw(g,p,faces);
    }

    static void timberPlatform(Graphics2D g,TownHall.Projection p,int damage) {
        var faces=new ArrayList<Face>();
        var room=HallRooms.TIMBER;
        cuboid(faces,room.minU()+2,room.maxU()-2,room.minV()+2,room.maxV()-2,35,FLOOR,TIMBER,p);
        if(damage<3) {
            for(int i=0;i<4;i++) {
                double u=-94+i*7;
                cuboid(faces,u,u+6,-2+room.minV()+7,room.maxV()-5,22+i%2*2,35,shade(TRIM,i*3-10),p);
            }
            cuboid(faces,-94,-66,66,71,20,23,0x684d37,p);
            cuboid(faces,-94,-66,84,89,20,23,0x684d37,p);
        }
        draw(g,p,faces);
    }

    static void timberPrep(Graphics2D g,TownHall.Projection p,int damage) {
        var faces=new ArrayList<Face>();
        // Two low trestles carry uncut timber between the shop and rear store.
        for (int v : new int[]{-51,-32}) {
            for(int u : new int[]{-94,-77}) cuboid(faces,u,u+3,v,v+4,30,FLOOR,TIMBER,p);
            cuboid(faces,-96,-71,v,v+4,27,31,TRIM,p);
        }
        if (damage<3) for(int i=0;i<3;i++) {
            double u=-94+7*i;
            cuboid(faces,u,u+5,-53+i,-28-i,23+i%2,27,shade(TRIM,-5-i*4),p);
        }
        draw(g,p,faces);
    }

    static void waterStation(Graphics2D g, TownHall.Projection p, int damage) {
        var faces=new ArrayList<Face>();
        cuboid(faces,52,94,-96,-70,36,FLOOR,TIMBER,p);
        if(damage<3) {
            barrel(faces,p,62,-83,9,20,36,true);
            barrel(faces,p,80,-83,7,24,36,false);
            cuboid(faces,87,92,-87,-76,29,36,0xa1845d,p);
        }
        draw(g,p,faces);
    }

    private static void barrel(ArrayList<Face> faces, TownHall.Projection p, double u, double v,
                               double radius, double top, double bottom, boolean open) {
        int sides = 12;
        var lid = new double[sides * 3];
        for (int i = 0; i < sides; i++) {
            double a = i * Math.PI * 2 / sides;
            double b = (i + 1) * Math.PI * 2 / sides;
            double du = Math.cos(a), dv = Math.sin(a);
            double eu = Math.cos(b), ev = Math.sin(b);
            lid[3 * i] = u + radius * du;
            lid[3 * i + 1] = v + radius * dv;
            lid[3 * i + 2] = top;
            if (p.exactDepth(du + eu, dv + ev) < 0) continue;
            double x = u + radius * du, y = v + radius * dv;
            double x1 = u + radius * eu, y1 = v + radius * ev;
            int wood = shade(0x9a623b, (int) (18 * (du - dv)));
            face(faces, wood, x, y, top, x1, y1, top, x1, y1, bottom, x, y, bottom);
            for (double z : new double[]{top + 3, bottom - 4}) {
                face(faces, 0x484248, x, y, z, x1, y1, z, x1, y1, z + 2, x, y, z + 2);
            }
        }
        face(faces, 0xc19561, lid);
        if (open) {
            for (int i = 0; i < sides; i++) {
                lid[3 * i] = u + .69 * (lid[3 * i] - u);
                lid[3 * i + 1] = v + .69 * (lid[3 * i + 1] - v);
                lid[3 * i + 2] = top - .1;
            }
            face(faces, 0x4a5b59, lid);
        }
    }

    static double roofHeight(double u) {
        return -10+(u-OUTER)*ROOF_SLOPE;
    }

    private static void cuboid(ArrayList<Face> faces, double a, double b, double c, double d,
                               double z, double base, int material, TownHall.Projection p) {
        face(faces, shade(material, 15), a, c, z, b, c, z, b, d, z, a, d, z);
        if (p.sin() >= 0) face(faces, shade(material, -10), a, c, z, a, d, z, a, d, base, a, c, base);
        else face(faces, shade(material, -10), b, c, z, b, d, z, b, d, base, b, c, base);
        if (p.cos() >= 0) face(faces, material, a, d, z, b, d, z, b, d, base, a, d, base);
        else face(faces, material, a, c, z, b, c, z, b, c, base, a, c, base);
    }

    private static void face(ArrayList<Face> faces, int color, double... xyz) {
        var corners = new Point[xyz.length / 3];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = new Point(xyz[3 * i], xyz[3 * i + 1], xyz[3 * i + 2]);
        }
        faces.add(new Face(color, corners));
    }

    private static double depth(Face f, TownHall.Projection p) {
        double depth = 0;
        for (Point pt : f.corners) depth += p.exactDepth(pt.u, pt.v) - TownHall.HALL_PITCH * pt.z;
        return depth / f.corners.length;
    }

    private static void draw(Graphics2D g, TownHall.Projection p, ArrayList<Face> faces) {
        faces.sort(Comparator.comparingDouble(f -> depth(f, p)));
        for (var f : faces) {
            var xy = new double[f.corners.length * 2];
            for (int i = 0; i < f.corners.length; i++) {
                Point pt = f.corners[i];
                xy[i * 2] = p.exactX(pt.u, pt.v);
                xy[i * 2 + 1] = p.exactDepth(pt.u, pt.v) * TownHall.HALL_PITCH + pt.z;
            }
            poly(g, f.color, xy);
        }
    }
}
