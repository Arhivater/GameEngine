package GamePackage;

/** Spatial pose rig recovered from the approved T1 reference. */
final class FootmanPose {
    static final FootmanPose.Point UP = new FootmanPose.Point(0.0, 0.0, 1.0);
    final FootmanPose.Leg leftLeg;
    final FootmanPose.Leg rightLeg;
    final FootmanPose.Arm left;
    final FootmanPose.Arm right;
    final FootmanPose.Joint waist;
    final FootmanPose.Joint chest;
    final FootmanPose.Joint head;
    final FootmanPose.Joint shield;
    final FootmanPose.Joint sword;
    final double stride;
    final double breath;
    final int wounds;
    final double kneel;
    final double fall;
    final double release;
    final double flash;
    final double slash;
    private static final double LANDING = 0.07291666666666666;
    final boolean runBoot;

    FootmanPose(int var1, FootmanPose.Clip var2, int var3, int var4) {
        this(var2, var3, var4, Gait.distance(var1));
    }

    FootmanPose(FootmanPose.Clip var1, int var2, int var3, double var4) {
        this.wounds = var3;
        boolean var6 = var1 == FootmanPose.Clip.RUN;
        this.runBoot = var6;
        double var7 = var6 ? Gait.phase(var2) : Animation.actionPhase(var2);
        double var9 = (Math.PI * 2) * var7;
        double var11 = (double)var2 / 15.0;
        double var13 = var1 == FootmanPose.Clip.ATTACK ? var11 : 0.0;
        double var15 = var1 == FootmanPose.Clip.HURT ? var11 : 0.0;
        double var17 = var1 == FootmanPose.Clip.DEATH ? var11 : 0.0;
        double var19 = smooth(var15, 0.0, 0.24) - smooth(var15, 0.24, 0.88);
        this.flash = smooth(var15, 0.0, 0.12) - smooth(var15, 0.12, 0.43);
        this.release = smooth(var17, 0.09, 0.43);
        this.kneel = smooth(var17, 0.12, 0.54);
        this.fall = smooth(var17, 0.51, 0.95);
        double var21 = Math.sin(Math.PI * smooth(var17, 0.84, 1.0));
        this.slash = smooth(var13, 0.34, 0.48) - smooth(var13, 0.49, 0.69);
        double var23 = smooth(var13, 0.0, 0.32) - smooth(var13, 0.32, 0.55);
        double var25 = smooth(var13, 0.28, 0.54) - smooth(var13, 0.59, 1.0);
        double var27 = smooth(var13, 0.48, 0.68) - smooth(var13, 0.68, 1.0);
        this.stride = var6 ? Math.cos(var9) : 0.0;

        double var29 = switch (var3) {
            case 1 -> 0.14;
            case 2 -> 0.48;
            case 3 -> 1.0;
            default -> 0.0;
        };
        double var31 = var29 * (1.0 - this.fall);
        double var33 = var6 ? var31 * (1.0 - Math.sin(var9)) * 0.5 : 0.0;
        this.breath = var6 ? 0.52 * Math.cos(var9 * 2.0) : Math.sin(var9) * (1.0 + 0.48 * var31);
        double var35 = var6 ? 1.15 * Math.sin(var9) : 0.48 * Math.sin(var9 - 0.6);
        double var37 = var6 ? 0.3 * this.stride : 0.053 * Math.cos(var9);
        double var39 = 0.17 + var37 + 0.49 * var23 - 0.88 * var25 + 0.41 * var19;
        double var41 = smooth(var13, 0.17, 0.45) - smooth(var13, 0.71, 1.0);
        double var43 = Math.sin(Math.PI * var41) * 2.25;
        FootmanPose.Joint var45 = var6 ? runFoot(1, var7, var4) : boot(1, 1.7 + 7.0 * var41, var43, 0.0);
        FootmanPose.Joint var46 = var6 ? runFoot(-1, var7 + 0.5, var4) : boot(-1, -1.7, 0.0, 0.0);
        double var47 = var6 ? 3.45 - 4.1 * this.stride * this.stride + 1.35 * var33 : 0.0;
        double var49 = 3.8 * var25 - 1.5 * var23 - 2.3 * var19 + 3.0 * this.kneel - 5.0 * this.fall;
        double var51 = 28.55 - var47 - 2.6 * var25 - 2.8 * var19 - 13.0 * this.kneel - 11.0 * this.fall;
        FootmanPose.Joint var53 = new FootmanPose.Joint(new FootmanPose.Point(var35 + var31 * 0.55, var49, var51 - 1.45 * var31), -0.31 * this.stride);
        if (var6) {
            double var54 = Math.max(reach(var53, var45, 1), reach(var53, var46, -1));
            var53 = var53.offset(0.0, 0.0, -Math.max(0.0, var54));
        }

        this.waist = var53;
        this.leftLeg = this.leg(1, var45, var6 ? planted(var7) : var43 < 0.01);
        this.rightLeg = this.leg(-1, var46, !var6 || planted(var7 + 0.5));
        double var70 = 0.35 + (var6 ? 4.5 : 0.0) + 3.4 * var25 - var23 - 4.7 * var19 + 3.0 * this.kneel + 3.1 * var31 + 0.9 * var33;
        double var56 = Math.asin(var70 / 14.35) + 1.37 * this.fall;
        this.chest = new FootmanPose.Joint(
            this.waist.at(0.2 * var35 + var19, 14.35 * Math.sin(var56), 14.35 * Math.cos(var56) + this.breath * 0.62 - 0.75 * var27 - var21), var39
        );
        this.head = new FootmanPose.Joint(
            this.chest
                .origin()
                .move(0.0, 0.8 + 5.2 * this.fall - 1.6 * var19 + 1.1 * var31, 3.15 + 0.21 * Math.sin(var9 - 0.55) - var25 - 2.55 * this.fall - var31),
            0.04 + 0.055 * Math.cos(var9 - 0.4)
        );
        double var58 = var6 ? Math.cos(var9 - 0.38) : 0.0;
        FootmanPose.Point var60 = this.chest
            .at(10.95 + 0.4 * this.breath, 4.1 - 2.1 * var58 + 0.8 * var23 + 2.0 * var19, -9.1 + 1.4 * var23 - 2.0 * var25 + var19 - 3.25 * var31 - 1.3 * var58);
        FootmanPose.Point var61 = this.chest
            .at(
                -9.5 + 2.0 * var25 - 2.4 * var19,
                2.8 + 6.8 * var58 + 6.0 * var23 + 13.4 * var25,
                -18.95 + 0.5 * Math.cos(var9) + (var6 ? 5.0 + 2.7 * var58 : 0.0) + 20.0 * var23 + 12.0 * var25 - 3.2 * var27 + 3.0 * var19
            );
        FootmanPose.Arm var10001 = this.arm(1, var60);
        if (var6) {
            var10001 = RunCarry.arm(this.chest, 1, var9);
        }

        this.left = var10001;
        var10001 = this.arm(-1, var61);
        if (var6) {
            var10001 = RunCarry.arm(this.chest, -1, var9);
        }

        this.right = var10001;
        FootmanPose.Point var62 = mix(var60, new FootmanPose.Point(15.0, 2.0, 1.4), this.release);
        FootmanPose.Joint var74 = new FootmanPose.Joint(var62, 0.53 + var37 * 0.6 + 0.26 * var23 + 0.57 * var25 + 0.25 * var19 + 0.28 * var31)
            .offset(0.0, 1.65, 0.0);
        if (var6) {
            var74 = RunCarry.shield(this.left, var9);
        }

        this.shield = var74;
        FootmanPose.Point var63 = mix(var61, new FootmanPose.Point(-15.0, -7.0, 0.9), this.release);
        double var64 = 0.13
            + 0.055 * Math.sin(var9 - 0.8)
            + (var6 ? 0.48 + 0.15 * Math.cos(var9 - 0.74) : 0.0)
            + 1.64 * var23
            - 0.36 * var27
            - 0.32 * var19
            - 0.32 * var31 * (1.0 - var23 - var25);
        double var66 = -0.54 + 0.065 * Math.cos(var9) - 0.55 * var23 + 0.62 * var25 - 0.48 * var19;
        var64 *= 1.0 - this.release;
        var66 += (-0.25 - var66) * this.release;
        FootmanPose.Point var68 = new FootmanPose.Point(Math.cos(var66), -Math.sin(var66), 0.0);
        FootmanPose.Point var69 = new FootmanPose.Point(Math.sin(var66) * Math.cos(var64), Math.cos(var66) * Math.cos(var64), Math.sin(var64));
        FootmanPose.Joint var75 = new FootmanPose.Joint(var63, var68, var69.cross(var68), var69);
        if (var6) {
            var75 = RunCarry.sword(this.right, var9);
        }

        this.sword = var75;
    }

    private static FootmanPose.Point mix(FootmanPose.Point var0, FootmanPose.Point var1, double var2) {
        return var0.add(var0.to(var1).scale(var2));
    }

    private static double smooth(double var0, double var2, double var4) {
        double var6 = Math.clamp((var0 - var2) / (var4 - var2), 0.0, 1.0);
        return var6 * var6 * (3.0 - 2.0 * var6);
    }

    private static FootmanPose.Point bend(FootmanPose.Point var0, FootmanPose.Point var1, FootmanPose.Point var2, double var3) {
        FootmanPose.Point var5 = var0.to(var1);
        FootmanPose.Point var6 = var5.unit();
        FootmanPose.Point var7 = var2.add(var6.scale(-var6.dot(var2))).unit();
        double var8 = Math.sqrt(Math.max(0.0, var3 * var3 - var5.dot(var5) / 4.0));
        return var0.add(var5.scale(0.5)).add(var7.scale(var8));
    }

    private static double sinceLanding(double var0) {
        double var2 = var0 - 0.07291666666666666;
        return var2 - Math.floor(var2);
    }

    private static boolean planted(double var0) {
        return sinceLanding(var0) < 0.3333333333333333;
    }

    private static FootmanPose.Joint runFoot(int var0, double var1, double var3) {
        double var5 = sinceLanding(var1);
        double var7 = var3 * (0.17708333333333334 - var5);
        if (planted(var1)) {
            double var15 = -0.14 * (1.0 - smooth(var5, 0.0, 0.07)) + 0.25 * smooth(var5, 0.2, 0.3333333333333333);
            return boot(var0, var7, 0.0, var15);
        } else {
            double var9 = (var5 - 0.3333333333333333) * 1.5;
            double var11 = Math.sin(Math.PI * var9) * (6.6 + 1.8 * Math.sin((Math.PI * 2) * var9));
            double var13 = 0.25 + 0.15 * smooth(var9, 0.0, 0.25) - 0.54 * smooth(var9, 0.25, 0.92);
            return boot(var0, var7 + var3 * smooth(var9, 0.0, 1.0), var11, var13);
        }
    }

    private static FootmanPose.Joint boot(int var0, double var1, double var3, double var5) {
        FootmanPose.Joint var7 = new FootmanPose.Joint(new FootmanPose.Point((double)var0 * 3.85, var1, var3), 0.13 * (double)var0);
        if (var5 == 0.0) {
            return var7;
        } else {
            double var8 = var5 > 0.0 ? 4.6 : -2.35;
            FootmanPose.Point var10 = var7.front.scale(Math.cos(var5)).add(UP.scale(-Math.sin(var5)));
            FootmanPose.Point var11 = var7.at(0.0, var8, 0.0).add(var10.scale(-var8));
            return new FootmanPose.Joint(var11, var7.side, var10, var7.side.cross(var10));
        }
    }

    private static double reach(FootmanPose.Joint var0, FootmanPose.Joint var1, int var2) {
        FootmanPose.Point var3 = var1.at(0.0, 0.0, 2.4).to(var0.at((double)var2 * 3.25, 0.0, 0.0));
        return var3.z - Math.sqrt(Math.max(0.0, 696.9599999999999 - var3.x * var3.x - var3.y * var3.y));
    }

    private FootmanPose.Leg leg(int var1, FootmanPose.Joint var2, boolean var3) {
        FootmanPose.Point var4 = this.waist.at((double)var1 * 3.25, 0.0, 0.0);
        FootmanPose.Point var5 = bend(var4, var2.at(0.0, 0.0, 2.4), new FootmanPose.Point(0.14 * (double)var1, 1.0, 0.0), 13.25);
        if (this.kneel > 0.0) {
            FootmanPose.Point var6 = new FootmanPose.Point(4.5 * (double)var1, (double)(6 + var1) - 16.0 * this.fall, 2.9);
            FootmanPose.Point var7 = new FootmanPose.Point(5.1 * (double)var1, -6.6 + (double)var1 - 11.0 * this.fall, 1.3);
            var2 = new FootmanPose.Joint(mix(var2.origin(), var7, this.kneel), (double)var1 * (0.13 + 2.63 * this.kneel));
            var5 = mix(var5, var6, this.kneel);
        }

        return new FootmanPose.Leg(var4, var5, var2, var3 && this.kneel == 0.0);
    }

    private FootmanPose.Arm arm(int var1, FootmanPose.Point var2) {
        FootmanPose.Point var3 = this.chest.at((double)var1 * 7.45, 0.0, 0.1);
        FootmanPose.Point var4 = this.chest.side.scale((double)var1 * 0.38).add(this.chest.front.scale(-1.0)).move(0.0, 0.0, -0.77);
        FootmanPose.Point var5 = var3.move((double)var1 * 4.5, 5.0, -17.9);
        var2 = mix(var2, var5, this.release);
        var2 = mix(var2, new FootmanPose.Point((double)var1 * 9.6, (double)(14 + var1 * 4), 1.78), this.fall);
        FootmanPose.Point var6 = bend(var3, var2, var4, 10.15);
        return new FootmanPose.Arm(var3, mix(var6, new FootmanPose.Point((double)(var1 * 14), (double)(5 + var1), 2.0), this.fall), var2);
    }

    static record Arm(FootmanPose.Point shoulder, FootmanPose.Point elbow, FootmanPose.Point hand) {
    }

    static enum Clip {
        IDLE,
        RUN,
        ATTACK,
        HURT,
        DEATH;

        int frames() {
            return this == RUN ? 48 : 16;
        }
    }

    static record Joint(FootmanPose.Point origin, FootmanPose.Point side, FootmanPose.Point front, FootmanPose.Point up) {
        Joint(FootmanPose.Point var1, double var2) {
            this(var1, new FootmanPose.Point(Math.cos(var2), -Math.sin(var2), 0.0), new FootmanPose.Point(Math.sin(var2), Math.cos(var2), 0.0), FootmanPose.UP);
        }

        FootmanPose.Point at(double var1, double var3, double var5) {
            return this.origin.add(this.side.scale(var1)).add(this.front.scale(var3)).add(this.up.scale(var5));
        }

        FootmanPose.Joint offset(double var1, double var3, double var5) {
            return new FootmanPose.Joint(this.at(var1, var3, var5), this.side, this.front, this.up);
        }
    }

    static record Leg(FootmanPose.Point hip, FootmanPose.Point knee, FootmanPose.Joint boot, boolean planted) {
    }

    static record Point(double x, double y, double z) {
        FootmanPose.Point add(FootmanPose.Point var1) {
            return this.move(var1.x, var1.y, var1.z);
        }

        FootmanPose.Point move(double var1, double var3, double var5) {
            return new FootmanPose.Point(this.x + var1, this.y + var3, this.z + var5);
        }

        FootmanPose.Point scale(double var1) {
            return new FootmanPose.Point(var1 * this.x, var1 * this.y, var1 * this.z);
        }

        FootmanPose.Point to(FootmanPose.Point var1) {
            return var1.move(-this.x, -this.y, -this.z);
        }

        double dot(FootmanPose.Point var1) {
            return this.x * var1.x + this.y * var1.y + this.z * var1.z;
        }

        FootmanPose.Point cross(FootmanPose.Point var1) {
            return new FootmanPose.Point(this.y * var1.z - this.z * var1.y, this.z * var1.x - this.x * var1.z, this.x * var1.y - this.y * var1.x);
        }

        double length() {
            return Math.sqrt(this.dot(this));
        }

        FootmanPose.Point unit() {
            return this.scale(1.0 / this.length());
        }
    }
}
