package GamePackage;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.shade;

/** Optional T1 relief: drafted face by face, projected from the hall's local ground plane. */
final class HallYard {
    static final boolean ENABLED = Boolean.getBoolean("tesil.experimentalHallYard");
    static final int U = -76, V = -10, HALF_U = 23, HALF_V = 30;
    static final int STOCK_U = 59, STOCK_V = 82, STOCK_W = 23, STOCK_L = 13;
    static final int WATER_U = 57, WATER_V = -81, WATER_W = 25, WATER_L = 13;
    private static final int FLOOR = 40, TIMBER = 0x805034, TRIM = 0xbf8e57, STONE = 0x756963;
    private static final int BACK = -38, FRONT = 18, INNER = -54, OUTER = -98;
    private record Point(double u, double v, double z) {}
    private record Face(int color, Point[] corners) {}

    private HallYard() {}

    static void paving(Graphics2D ground, double scale, int edge, int damage) {
        var g = (Graphics2D) ground.create();
        g.clipRect(-edge + 5, -edge + 5, 2 * edge - 10, 2 * edge - 10);
        g.scale(scale, scale);
        // Delivery apron, a worn slab under the lean-to, and a narrow drain behind.
        box(g, 0x675b51, -100, -42, 48, 96);
        box(g, damage < 2 ? 0x8b7b68 : 0x766657, -97, -39, 43, 89);
        for (int v = -36; v < 50; v += 9) {
            line(g, 0x6a5a50, .85, -97, v, -54, v);
            for (int u = -92 + ((v + 36) / 9 % 2) * 5; u < -58; u += 10) {
                line(g, 0x726257, .65, u, v, u, v + 9);
            }
        }
        box(g, 0x544d4b, 35, 69, 49, 26);
        box(g, 0x877862, 36, 70, 47, 24);
        for (int u = 40; u < 83; u += 7) {
            line(g, 0x6e6055, .8, u, 70, u, 94);
        }
        box(g, 0x776b5e, 37, -96, 46, 22);
        box(g, 0x8e7c63, 39, -94, 43, 18);
        for (int u = 43; u < 82; u += 9) {
            line(g, 0x6a5a50, .9, u, -94, u, -76);
        }
        box(g, 0x52494a, -95, -89, 130, 7);
        line(g, 0x897864, 1.4, -95, -90, 35, -90);
        for (int u = -90; u < 34; u += 12) {
            line(g, 0x706058, .9, u, -89, u, -83);
        }
        g.dispose();
    }

    static void workshop(Graphics2D g, TownHall.Projection p, TeamLivery owner, int damage) {
        var faces = new ArrayList<Face>();
        // Solid rear panel replaces the opened fence segment; the public face is the work bay.
        if (damage < 3) {
            for (int v = -34; v < 17; v += 8) {
                cuboid(faces, -74, -70, v, Math.min(v + 8, 17), 5, 39,
                        shade(TIMBER, v % 3 * 5), p);
            }
        }
        for (int v : damage < 3 ? new int[]{-34, 14} : new int[]{-34}) {
            cuboid(faces, -95, -86, v - 4, v + 4, 33, FLOOR, STONE, p);
            cuboid(faces, -92, -88, v - 2, v + 2, damage < 3 ? -5 : 24, 34, TIMBER, p);
        }
        // Raised bench and laid-out lumber, rather than a second residential facade.
        if (damage < 3) {
            cuboid(faces, -86, -74, -26, 7, 23, 28, TRIM, p);
            for (int v : new int[]{-23, 4}) {
                cuboid(faces, -83, -79, v - 2, v + 2, 27, FLOOR, TIMBER, p);
            }
            cuboid(faces, -84, -77, -22, -9, 20, 23, 0xac8c58, p);
            cuboid(faces, -82, -76, -4, 5, 21, 23, 0x837f6f, p);
            // Knee braces connect the outer posts to the carrier, not to the house render.
            face(faces, shade(TRIM, -11), -89, -34, 7, -89, -34, 1,
                    -89, -21, -8, -89, -21, -3);
            face(faces, shade(TRIM, -11), -89, 14, 7, -89, 14, 1,
                    -89, 1, -8, -89, 1, -3);
            roof(faces, p, owner, damage);
        } else {
            for (int i = 0; i < 3; i++) {
                cuboid(faces, -88 + 3 * i, -85 + 3 * i, -24 + 8 * i, -8 + 8 * i,
                        37 - i, FLOOR, shade(TIMBER, -17), p);
            }
        }
        draw(g, p, faces);
    }

    static void stores(Graphics2D g, TownHall.Projection p, int damage) {
        var faces = new ArrayList<Face>();
        cuboid(faces, 38, 78, 72, 92, 37, FLOOR, TIMBER, p);
        if (damage < 3) {
            for (int i = 0; i < 3; i++) {
                int u = 39 + 11 * i;
                cuboid(faces, u, u + 10, 74, 84, 26 + i * 2, 37, shade(TRIM, i * -6), p);
                cuboid(faces, u - .2, u + 10.2, 73.8, 84.2, 29 + i * 2, 31 + i * 2, TIMBER, p);
            }
            cuboid(faces, 71, 79, 76, 84, 31, 37, 0x988369, p);
            cuboid(faces, 44, 71, 86, 90, 33, 37, 0xb18a57, p);
        }
        draw(g, p, faces);
    }

    static void waterStation(Graphics2D g, TownHall.Projection p, int damage) {
        var faces = new ArrayList<Face>();
        cuboid(faces, 36, 82, -94, -74, 37, FLOOR, TIMBER, p);
        if (damage < 3) {
            barrel(faces, p, 50, -83, 8, 21, 37, true);
            barrel(faces, p, 66, -83, 6, 25, 37, false);
            cuboid(faces, 73, 80, -87, -77, 29, 37, 0xa1845d, p);
        }
        draw(g, p, faces);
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
