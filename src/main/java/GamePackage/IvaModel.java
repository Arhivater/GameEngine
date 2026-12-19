package GamePackage;

import java.awt.Graphics2D;

import static GamePackage.Art.*;

/** Iva's light scout kit. The shared joints and bow rig remain responsible for motion. */
final class IvaModel {
    private static final int SHADE = 0x173b38;
    private static final int LINEN = 0x395b42;
    private static final int LEAF = 0x6a9356;
    private static final int RIDGE = 0xa2bd76;
    private static final int LEATHER = 0x67472e;

    private IvaModel() {}

    static void back(Graphics2D g, double right, double front, double stride) {
        if (front < 0) {
            return;
        }
        double hem = -right * 6 + stride * 2;
        poly(g, INK, -10,-34, 8,-32, 12,-23, hem+9,-12, hem,-7, hem-7,-11, -13,-23);
        poly(g, SHADE, -9,-32, 7,-30, 11,-23, hem+8,-13, hem,-9, hem-6,-12, -11,-23);
        poly(g, LEAF, -8,-31, 1,-30, -1,-25, -5,-21, -10,-22);
        line(g, LINEN, 1.5, 2,-28, hem+4,-13);
    }

    static void torso(Graphics2D g, double right, double front, double stride) {
        double lead = right * 3.2;
        double tail = -right * 3 + stride * 1.4;
        poly(g, INK, -11,-30, -4,-36, 7,-35, 11,-30, 7,-23, 8,-18,
                11+tail,-11, 5+tail,-7, 0,-12, -6+tail,-8, -9+tail,-12, -7,-21);
        poly(g, LINEN, -9,-29, -4,-34, 6,-33, 9,-30, 6,-23, 6,-17, 9+tail,-12,
                5+tail,-9, 0,-14, -5+tail,-10, -7+tail,-13, -5,-21);
        if (front < .35) {
            poly(g, SHADE, -4,-33, 5,-32, 8,-29, 5,-23, 0,-21, -4,-25);
            line(g, LEATHER, 2.4, -7+lead,-31, 5+lead,-19);
            line(g, RIDGE, 1.2, -8,-28, -5,-31);
            diamond(g, 0xe9c579, lead-2,-29, 2.1);
        } else {
            poly(g, SHADE, -6,-31, 6,-31, 6,-20, 1,-18, -6,-22);
            line(g, LEAF, 1.4, -3,-30, 4,-22);
        }
        line(g, INK, 3.5, -6,-19, 7,-18);
        line(g, LEATHER, 1.9, -6,-19, 7,-18);
        if (front < .35) box(g, 0xbca16c, lead-1, -20, 2.2, 1.7);
    }

    static void hood(Graphics2D g, double right, double front, double face) {
        double point = -right * 4.3;
        if (front < -.5) {
            poly(g, INK, -11,5, -10,-6, -5,-12, point,-17, 7,-12, 11,-5,
                    11,7, 5,11, -5,12);
            poly(g, SHADE, -9,4, -8,-5, -4,-11, point,-15, 6,-11, 9,-4,
                    9,6, 4,9, -4,10);
            poly(g, LEAF, -7,-6, -3,-11, point,-14, point+3,-10, -3,-5);
            line(g, LINEN, 1.3, point+1,-13, 6,5);
            return;
        }
        poly(g, INK, -11,9, -11,-4, -8,-11, point,-17, 7,-12, 11,-7,
                11,9, face+7,11, face+6,-2, face,-5, face-6,-2, face-7,10);
        poly(g, SHADE, -10,7, -10,-4, -7,-10, point,-15, 6,-11, 10,-6,
                10,7, face+8,9, face+7,-3, face,-6, face-7,-3, face-8,8);
        poly(g, LEAF, -8,-7, -5,-11, point,-14, 5,-11, 6,-8, face,-6, -6,-4);
        line(g, RIDGE, 1.2, face-6,-4, face,-6);
        if (Math.abs(right) < .75) {
            diamond(g, 0xd8bc76, face,-6, 1.35);
        }
    }
}
