package GamePackage;

import java.awt.Graphics2D;

import static GamePackage.Art.*;

/** Matching hood details for the static HUD portrait. World art uses IvaRig. */
final class IvaModel {
    private static final int SHADE = 0x173b38;
    private static final int LINEN = 0x395b42;
    private static final int LEAF = 0x6a9356;
    private static final int RIDGE = 0xa2bd76;

    private IvaModel() {}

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
