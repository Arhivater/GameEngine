package GamePackage;

import java.awt.BasicStroke;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import static GamePackage.Art.*;
import static java.lang.Math.*;

/** Portrait coordinates are relative to the bridge of the nose, in a 160px frame. */
final class LeifPortrait {
    private static final int[] HAIR = {0x873f2b, 0x98482c, 0xad5d35, 0x763537, 0x874432};
    private final double yaw, pitch, sway, glance, blink, pain, breath, cast;
    private final int hair, wounds;

    private LeifPortrait(GameEntity e, int tick, int look, int stage) {
        int id = e == null ? 0 : e.id;
        double phase = (tick + id * 5.) * 2 * PI / 84;
        double turn = e == null ? phase : tick * .034 + id;
        double cycle = phase * (1 + stage * .24);
        breath = sin(cycle);
        wounds = stage;
        hair = HAIR[floorMod(look, HAIR.length)];
        pain = e == null ? 0 : clamp((e.hurtUntil - tick) / 8., 0, 1);
        cast = e != null && e.motion == GameEntity.Motion.HEAL && e.duration > 0
                ? sin(PI * e.cadre / e.duration) : 0;
        yaw = .78 * sin(turn) + .12 * sin(2 * turn);
        pitch = 1.6 * cos(turn) + stage * .9 + cast * 1.6;
        sway = 3.6 * sin(turn - .45) + 1.2 * sin(phase - .6);
        glance = 1.65 * tanh(3 * sin(turn + .48)) * (1 - cast);
        double lid = max(0, 1 - abs(floorMod(tick + id * 13, e == null ? 84 : 103) - 66) / 3.);
        blink = max(lid, max(pain * .92, cast * .65));
    }

    static BufferedImage draw(GameEntity e, int tick, int look, int stage) {
        int size = e == null ? 144 : 160;
        var image = new BufferedImage(size / 2, size / 2, BufferedImage.TYPE_INT_RGB);
        var g = PixelArt.pixels(image);
        g.scale(size / 160., size / 160.);
        grad(g, 0x302438, 0x121426, 0, 0, 160, 160);
        light(g, 0xdfdd8135, 14, 55, 107);
        light(g, 0xb23965af, 151, 72, 81);
        new LeifPortrait(e, tick, look, stage).paint(g, e, tick);
        g.dispose();
        return PixelArt.finish(image, e == null ? 6 : 4);
    }

    private void paint(Graphics2D g, GameEntity e, int tick) {
        double x = 80 + 2 * yaw - 3 * pain;
        double y = 54 + breath + pitch * .35;
        var h = (Graphics2D)g.create();
        h.translate(x, y);
        h.scale(.94, .96);
        h.rotate(.025 * yaw - .08 * pain - .016 * wounds);
        // Hair behind the shoulders turns opposite the nose.
        var back = (Graphics2D)h.create();
        back.translate(-4 * yaw, 0);
        fill(back, 0x241527, -39, -9, -38,-58, 34,-68, 40,-11,
                40,13, 36,34, 52+sway,59, 25,76, -26,74, -49+sway,58,
                -36,37, -42,15, -39,-9);
        back.dispose();

        var body = (Graphics2D)g.create();
        body.translate(80, 61);
        body.scale(3.62, 3.62);
        var collar = (Graphics2D)body.create();
        collar.translate(0, breath * .45);
        torso(collar);
        collar.dispose();
        neck(body, (x - 80 + yaw * 3) / 3.62, (y + .96 * (36 + pitch) - 61) / 3.62);

        light(g, 0x48ffd99e, 61, 110, 30);
        light(g, 0x68351a3c, 122, 132, 45);
        face(h, e != null && e.poisonUntil > tick);
        for (int side : new int[]{-1, 1}) {
            locks(h, side);
        }
        h.dispose();
        if (e != null) {
            Regalia.status(body, e, tick, breath);
        }
        body.dispose();
    }

    private void neck(Graphics2D g, double jaw, double chin) {
        // Only the upper attachment follows the jaw. The clavicles move with the chest.
        double base = 12 + breath * .45;
        var skin = curve(jaw-3.1,chin-4, jaw-2.6,chin, -3,base-2, -4.1,base-1.6,
                -5,base-1.1, -6.6,base-.7, -7,base+.1,
                -3,base+1.6, 3,base+1.6, 7,base+.1,
                6.6,base-.7, 5,base-1.1, 4.1,base-1.6,
                3,base-2, jaw+2.6,chin, jaw+3.1,chin-4);
        g.setPaint(new GradientPaint(0,(float)chin-.6f,color(0x995650),
                0,(float)base,color(0xd89b7e)));
        g.fill(skin);
        stroke(g, curve(jaw-2.2,chin+.2, -2.3,base-2, -2.8,base-1, -4.7,base-.6),
                0x62ffcf9c, .58);
    }

    private void torso(Graphics2D g) {
        // The sleeves hang behind the fitted bodice. Leave space under the arms.
        for (int side : new int[]{-1, 1}) {
            var arm = (Graphics2D)g.create();
            arm.scale(side, 1);
            var sleeve = curve(9,11, 18,9, 20,16, 23,29,
                    19,30, 16,30, 14,29, 13,20, 10,20, 9,11);
            stroke(arm, sleeve, INK, 1);
            arm.setPaint(new GradientPaint(12,21,color(0x291733),20,19,color(0x723565)));
            arm.fill(sleeve);
            stroke(arm, curve(14,22, 15,21, 17,20, 19,20), 0x4b2348, .65);
            arm.dispose();
        }
        var bodice = curve(-10,10, -15,17, -9,23, -8,30,
                -4,31, 4,31, 8,30, 9,23, 15,17, 10,10,
                7,8, -7,8, -10,10);
        stroke(g, bodice, INK, 1.2);
        g.setPaint(new GradientPaint(0,12,color(0x73335c),0,28,color(0x341731)));
        g.fill(bodice);
        for (int side : new int[]{-1, 1}) {
            var shoulder = (Graphics2D)g.create();
            shoulder.scale(side, 1);
            stroke(shoulder, curve(10,18, 10,22, 6,24, 5,29), 0xb77457, .56);
            var cape = curve(7,9, 13,8, 15,11, 20,12,
                    18,16, 14,17, 11,15, 10,13, 9,10, 7,9);
            stroke(shoulder, cape, 0x492539, 1.2);
            shoulder.setPaint(new GradientPaint(13,10,color(0xffedce),14,16,color(0xb59088)));
            shoulder.fill(cape);
            stroke(shoulder, curve(11,15, 14,17, 18,16, 20,12), GOLD, .65);
            shoulder.dispose();
        }
        var front = (Graphics2D)g.create();
        front.translate(0,17.2);
        front.scale(1.43,1.07);
        Regalia.priestBodice(front,.94,-breath);
        diamond(front,0x206660,0,3.7,.98);
        diamond(front,0x87feda,-.08,3.5,.4);
        front.dispose();
    }

    private void face(Graphics2D g, boolean poisoned) {
        double chin = yaw * 6;
        var skin = new Path2D.Double();
        skin.moveTo(-28,-20);
        skin.lineTo(-8,-36);
        skin.lineTo(26,-23);
        skin.lineTo(28,5);
        skin.lineTo(19+chin*.65,23+pitch);
        skin.lineTo(chin+6,35+pitch);
        skin.lineTo(chin-5,36+pitch);
        skin.lineTo(-19+chin*.65,24+pitch);
        skin.lineTo(-28,7);
        skin.closePath();
        stroke(g, skin, 0x884840, 2);
        g.setColor(color(0xb76d59));
        g.fill(skin);
        var plane = (Graphics2D)g.create();
        plane.clip(skin);
        plane.translate(yaw * 8, pitch);
        poly(plane, 0xe7a881, -29,-16, 15,-24, 21,3, 17,21, 4,34, -9,33, -24,16);
        poly(plane, 0xf6c29a, -24,-14, 14,-17, 7,-8, -3,-4, -6,8, -14,16, -24,10);
        poly(plane, 0xf6bf98, -10,16, 1,13, 10,16, 6,22, -9,23);
        poly(plane, 0xffc7a2, -7,27, 4,27, 1,32, -5,32);
        for (int side : new int[]{-1, 1}) {
            eye(plane, side);
        }
        double tip = yaw * 4;
        poly(plane, 0xb86c5d, 1,-4, 4,-6, 3,5, tip+5,12, tip,15, tip-4,13, tip+1,12);
        poly(plane, 0xffd5a5, -2,1, 1,4, tip+1,11, tip-4,12);
        double lip = 21 + wounds * .45;
        double corner = lip + wounds * .6 + pain * 1.6 - .35 * breath;
        poly(plane, 0x974452, -8,corner, -3,lip-2, 1,lip-1, 3,lip-2, 8,corner,
                3,lip+2, -4,lip+2);
        line(plane, 0x753041, 2, -7,corner, 7,lip);
        line(plane, 0xe78376, 1.8, -3,lip+2, 2,lip+2);
        if (wounds > 0) {
            line(plane, 0x902d38, 1.7, -21,6, -15,14);
        }
        if (wounds >= 2) {
            oval(plane, 0x70412846, 15,7, 7,3);
            line(plane, 0x852537, 1.6, 7,19, 8,24);
        }
        if (wounds == 3) {
            line(plane, 0x912639, 2, -15,-17, -10,-7);
            oval(plane, 0x531832, 0,lip+1, 5,1.8);
        }
        if (poisoned) {
            line(plane, 0x54733f, 2, 23,1, 18,9);
            line(plane, 0x54733f, 1.5, 18,9, 20,16);
            line(plane, 0x678e43, 1.5, 18,9, 14,12);
        }
        plane.dispose();
        double jewel = yaw * 9;
        var band = curve(-31,-22, -19,-22, jewel-6,-18, jewel,-17,
                jewel+6,-18, 19,-22, 31,-22);
        stroke(g, band, 0x874031, 3.6);
        stroke(g, band, GOLD, 2);
        diamond(g, GOLD, jewel,-17,5);
        diamond(g, 0x167467, jewel,-17,3);
        oval(g, 0x9ffff1, jewel-.5,-18,1,1);
    }

    private void eye(Graphics2D g, int side) {
        var eye = (Graphics2D)g.create();
        // Anchor both lids on the pixel grid so a slow turn cannot erase one eye.
        var transform = eye.getTransform();
        transform.setTransform(transform.getScaleX(), transform.getShearY(),
                transform.getShearX(), transform.getScaleY(),
                rint(transform.getTranslateX()), rint(transform.getTranslateY()));
        eye.setTransform(transform);
        eye.translate(side * (12 - yaw*yaw), 0);
        eye.scale(side * (1 - .24 * side * yaw), 1);
        double tension = pain * 3 + wounds * .7 - cast + side * glance * .3;
        poly(eye, 0xc47e68, -8,-6, 3,-10, 11,-6, 5,-1, -6,1);
        stroke(eye, curve(-6,-8-tension, -1,-9-tension, 4,-11, 9,-8), 0x653036, 2.45);
        double open = (1 - blink) * (1 - wounds * .1);
        double lid = 3 - 5 * open;
        if (open > .18) {
            poly(eye, 0xf3dbbc, -7,3, -4,lid, 7,lid, 5,4, -2,5);
            double pupil = side * glance;
            box(eye, 0x54583e, pupil-2.45,lid,4.9,4-lid);
            box(eye, 0x302534, pupil-1.8,lid,3.6,3-lid);
            box(eye, 0x677754, pupil-1.3,2,2.6,2);
        }
        poly(eye, 0x432536, -7,2, -4,lid-1.2, 8,lid-1.4, 6,lid+1.2, -4,lid+1.2);
        eye.dispose();
    }

    private void locks(Graphics2D g, int side) {
        var layer = (Graphics2D)g.create();
        layer.scale(side, 1);
        double part = side * (yaw * 7 - 5);
        double temple = 27 + side * yaw * 6;
        double end = 34 + side * sway;
        double length = side == 1 ? 62 : 54;
        var lock = curve(part,-39, part+14,-51, 42,-44, 38,0,
                36,27, end+14,44, end-6,length,
                end+2,43, temple-5,24, temple,2,
                temple+4,-20, part+9,-21, part,-39);
        stroke(layer, curve(temple-1,-5, temple-5,13, end+4,39, end-6,length),
                0x45381b2a, 8);
        stroke(layer, lock, 0x2d1929, 3.5);
        layer.setPaint(new GradientPaint(16,-25,color(hair),38,17,color(0x48212a)));
        layer.fill(lock);
        var sheen = (Graphics2D)layer.create();
        sheen.clip(lock);
        light(sheen, side < 0 ? 0x44ffaf56 : 0x55ffb073, 21, -28, 17);
        light(sheen, 0x7d6384bc, 41, 15, 13);
        sheen.dispose();
        stroke(layer, curve(part+5,-39, 20,-40, 35,-31, temple+5,-4,
                temple+1,19, end+11,37, end-4,length-3), PixelArt.shade(hair, 22), 2);
        stroke(layer, curve(part+10,-36, 16,-35, 29,-29, temple+2,-17),
                side < 0 ? 0xd48651 : 0xc97449, 2.4);
        stroke(layer, curve(temple,-7, temple+1,11, temple-10,15, temple-4,31),
                0x60262b, 1.8);
        stroke(layer, curve(part+2,-40, part+7,-25, temple-1,-25, temple-2,-6),
                PixelArt.shade(hair, -17), 2.4);
        oval(layer, 0x522333, temple+4,13,4,4);
        diamond(layer, GOLD, temple+4,13,4);
        diamond(layer, 0xfff4bc, temple+4,12,2);
        layer.dispose();
    }

    private static Path2D.Double curve(double x, double y, double... points) {
        var path = new Path2D.Double();
        path.moveTo(x, y);
        for (int i = 0; i < points.length; i += 6) {
            path.curveTo(points[i], points[i+1], points[i+2], points[i+3], points[i+4], points[i+5]);
        }
        return path;
    }

    private static void fill(Graphics2D g, int rgb, double x, double y, double... points) {
        g.setColor(color(rgb));
        g.fill(curve(x, y, points));
    }

    private static void stroke(Graphics2D g, Path2D path, int rgb, double size) {
        g.setColor(color(rgb));
        g.setStroke(new BasicStroke((float)size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
    }
}
