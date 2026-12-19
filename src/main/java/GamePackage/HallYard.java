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
    static final int STOCK_U=72, STOCK_V=56, STOCK_W=11, STOCK_L=9;
    static final int WATER_U=HallRooms.WATER.u(), WATER_V=HallRooms.WATER.v();
    static final int WATER_W=HallRooms.WATER.halfU(), WATER_L=HallRooms.WATER.halfV();
    private static final int FLOOR = 40, TIMBER = 0x805034, TRIM = 0xbf8e57, STONE = 0x756963;
    private static final int BACK=HallRooms.WORK.minV(), FRONT=HallRooms.WORK.maxV();
    private static final int INNER=HallRooms.WORK.maxU(), OUTER=HallRooms.WORK.minU();
    private record Point(double u, double v, double z) {}
    private record Face(int color, Point[] corners) {}

    private HallYard() {}

    static void paving(Graphics2D ground, double scale, int edge, int damage) {
        var g = (Graphics2D) ground.create();
        g.clipRect(-edge + 5, -edge + 5, 2 * edge - 10, 2 * edge - 10);
        g.scale(scale, scale);
        // Graded verge instead of an empty carpet of tiles outside the stockade.
        for(int sign:new int[]{-1,1}) {
            var verge=(Graphics2D)g.create();
            verge.scale(sign,1);
            poly(verge,0x565645,75,-90,105,-102,108,-72,102,-35,111,-6,106,38,
                    112,61,103,84,108,96,83,98,78,79,73,55,79,31,77,-11,80,-50);
            for (int v=-90;v<92;v+=10) {
                for (int u=84;u<106;u+=8) {
                    int k=Math.floorMod(u*3+v*11,9);
                    if (k>3) box(verge,shade(0x5b5e46,k),u+k%3,v+k%2,3+k%4,2+k%3);
                }
            }
            verge.dispose();
        }
        poly(g,0x5f5a46,-78,-105,-41,-101,-19,-107,12,-100,33,-106,79,-102,86,-86,
                47,-81,14,-84,-21,-81,-47,-86,-81,-82);
        // A lived-in compound: the central lane stays free, side paths meet real rooms.
        poly(g,0x6a644c,-86,-77,84,-77,92,55,66,79,-80,72);
        for (int u=-82;u<85;u+=10) for (int v=-72;v<75;v+=11) {
            if (Math.abs(u)<28 && v>=44) continue;
            int k=Math.floorMod(u*13+v*7,17);
            if (k<8) box(g,shade(0x70694d,k-5),u+(k%4),v,3+k%6,2+k%3);
        }
        box(g,0x6f6253,-24,42,48,35);
        for (int v=46;v<=73;v+=8) {
            for (int u=-21;u<22;u+=12)
                box(g,shade(0x9b8a73,(v+u)%8-4),u,v,10,6);
        }
        box(g,0x5c5145,-101,-19,49,61);
        box(g,damage<2 ? 0x8c785f : 0x756451,-98,-17,45,57);
        for (int v=-16;v<40;v+=7) {
            line(g,0x5b4b42,.85,-98,v,-53,v);
            for (int u=-94+Math.floorMod(v,3)*2;u<-57;u+=10)
                line(g,0x726257,.65,u,v,u,v+7);
        }
        box(g,0x574c42,33,34,49,36);
        box(g,0x88765e,35,36,45,32);
        for (int u=38;u<79;u+=8) line(g,0x6e5e50,.85,u,36,u,68);
        box(g,0x625746,35,-72,45,26);
        box(g,0x8b7c63,37,-70,41,22);
        for (int u=42;u<78;u+=9) line(g,0x6d5e51,.9,u,-70,u,-48);
        g.dispose();
    }

    static void workshop(Graphics2D g, TownHall.Projection p, TeamLivery owner, int damage) {
        var faces = new ArrayList<Face>();
        // Solid rear panel replaces the opened fence segment; the public face is the work bay.
        if (damage < 3) {
            for (int v = -18; v < 17; v += 8) {
                cuboid(faces, -74, -70, v, Math.min(v + 8, 17), 5, 39,
                        shade(TIMBER, v % 3 * 5), p);
            }
        }
        for (int v : damage < 3 ? new int[]{-14, 14} : new int[]{-14}) {
            cuboid(faces, -95, -86, v - 4, v + 4, 33, FLOOR, STONE, p);
            cuboid(faces, -92, -88, v - 2, v + 2, damage < 3 ? -5 : 24, 34, TIMBER, p);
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
            roof(faces, p, owner, damage);
        } else {
            for (int i = 0; i < 3; i++) {
                cuboid(faces, -88 + 3 * i, -85 + 3 * i, -14 + 6 * i, -6 + 6 * i,
                        37 - i, FLOOR, shade(TIMBER, -17), p);
            }
        }
        draw(g, p, faces);
    }

    static void stores(Graphics2D g, TownHall.Projection p, int damage) {
        var faces=new ArrayList<Face>();
        // Side loading board is inside the fence, next to the store-room steps.
        cuboid(faces,62,81,48,65,37,FLOOR,TIMBER,p);
        if (damage<3) {
            for (int i=0;i<2;i++) {
                int v=49+8*i;
                cuboid(faces,65,78,v,v+7,27+i*3,37,shade(TRIM,i*-8),p);
                cuboid(faces,64.8,78.2,v-.2,v+7.2,30+i*3,32+i*3,TIMBER,p);
            }
        }
        draw(g,p,faces);
    }

    static void waterStation(Graphics2D g, TownHall.Projection p, int damage) {
        var faces=new ArrayList<Face>();
        cuboid(faces,38,78,-70,-50,37,FLOOR,TIMBER,p);
        if (damage<3) {
            barrel(faces,p,50,-59,8,21,37,true);
            barrel(faces,p,66,-59,6,25,37,false);
            cuboid(faces,70,77,-64,-54,29,37,0xa1845d,p);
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

    private static double roofHeight(double u) {
        return -10 - (u - OUTER) * .52;
    }

    private static void roof(ArrayList<Face> faces, TownHall.Projection p, TeamLivery owner, int damage) {
        for (int v = BACK; v < FRONT; v += 8) {
            int v1 = Math.min(v + 8, FRONT);
            if (damage == 2 && v >= -6 && v <= 3) continue;
            // Each shingle row has a lip. All plank joints share the same sloped plane.
            for (int u = OUTER; u < INNER; u += 10) {
                int u1 = Math.min(u + 10, INNER);
                double z0 = roofHeight(u), z1 = roofHeight(u1);
                int paint = owner.paint(shade(0x456182, ((v - BACK) / 8 + u / 10) % 3 * 6));
                face(faces, paint, u, v, z0, u1, v, z1, u1, v1, z1, u, v1, z0);
                if (p.sin() > 0) {
                    face(faces, shade(paint, -25), u, v, z0, u, v1, z0,
                            u, v1, z0 + 1.6, u, v, z0 + 1.6);
                }
            }
        }
        for (int v : new int[]{BACK, FRONT}) {
            face(faces, TRIM, OUTER, v, roofHeight(OUTER), INNER, v, roofHeight(INNER),
                    INNER, v, roofHeight(INNER) + 3, OUTER, v, roofHeight(OUTER) + 3);
        }
        if (p.sin() > 0) {
            face(faces, shade(TRIM, -11), OUTER, BACK, -9, OUTER, FRONT, -9,
                    OUTER, FRONT, -5, OUTER, BACK, -5);
        }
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
