package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

final class RunCarry {
   static FootmanPose.Arm arm(FootmanPose.Joint var0, int var1, double var2) {
      double var4 = Math.cos(var2 - 0.38);
      FootmanPose.Point var6 = var0.at((double)var1 * 7.45, 0.0, 0.1);
      FootmanPose.Point var7 = var1 < 0 ? var0.at(-10.0, 6.65 + 0.85 * var4, -12.7 - 0.6 * var4) : var0.at(5.65, 6.25 - 0.52 * var4, -9.6 + 0.32 * var4);
      FootmanPose.Point var8 = var6.to(var7);
      double var9 = var8.length();
      FootmanPose.Point var11 = var8.scale(1.0 / var9);
      FootmanPose.Point var12 = var0.side().scale((double)var1 * (var1 < 0 ? 0.24 : 0.16)).add(var0.front().scale(-0.44)).add(var0.up().scale(-0.78));
      FootmanPose.Point var13 = var12.add(var11.scale(-var11.dot(var12))).unit();
      double var14 = 9.4;
      double var16 = 8.9;
      double var18 = (var14 * var14 - var16 * var16 + var9 * var9) / (2.0 * var9);
      FootmanPose.Point var20 = var6.add(var11.scale(var18)).add(var13.scale(Math.sqrt(Math.max(0.0, var14 * var14 - var18 * var18))));
      return new FootmanPose.Arm(var6, var20, var7);
   }

   static FootmanPose.Joint sword(FootmanPose.Arm var0, double var1) {
      double var3 = -0.19 - 0.045 * Math.sin(var1);
      double var5 = 0.8 + 0.032 * Math.cos(var1 - 0.3);
      FootmanPose.Point var7 = new FootmanPose.Point(Math.cos(var3), -Math.sin(var3), 0.0);
      FootmanPose.Point var8 = new FootmanPose.Point(Math.sin(var3) * Math.cos(var5), Math.cos(var3) * Math.cos(var5), Math.sin(var5));
      return new FootmanPose.Joint(var0.hand(), var7, var8.cross(var7).scale(-1.0), var8);
   }

   static FootmanPose.Joint shield(FootmanPose.Arm var0, double var1) {
      FootmanPose.Point var3 = var0.elbow();
      FootmanPose.Point var4 = var0.hand();
      FootmanPose.Point var5 = var3.to(var4);
      double var6 = 0.64;
      FootmanPose.Point var8 = var3.add(var5.scale(0.58)).move(0.0, 0.0, 2.1);
      return new FootmanPose.Joint(var8, var6).offset(0.0, 2.0, 0.0);
   }

   static boolean shieldFront(FootmanPose var0, double var1, double var3) {
      return var0.runBoot && var0.shield.front().y() * var3 - var0.shield.front().x() * var1 > -0.04;
   }

   static boolean rearForearm(FootmanPose var0, double var1) {
      return var0.runBoot && var1 < -0.9;
   }

   private static double px(FootmanPose.Point var0, double var1, double var3) {
      return 1.5 * (68.0 + var0.x() * var3 + var0.y() * var1);
   }

   private static double py(FootmanPose.Point var0, double var1, double var3, double var5) {
      double var7 = 0.24 + (var5 - 0.24) * Math.clamp(1.0 - var0.z() / 25.0, 0.0, 1.0);
      return 1.5 * (84.0 - var0.z() + var7 * (var0.y() * var3 - var0.x() * var1));
   }

   static void glove(
      Graphics2D var0,
      BufferedImage var1,
      double var2,
      double var4,
      boolean var6,
      FootmanPose var7,
      FootmanPose.Arm var8,
      double var9,
      double var11,
      double var13
   ) {
      if (var7.runBoot && var8 == var7.right) {
         FootmanPose.Point var15 = var8.hand();
         FootmanPose.Point var16 = var8.elbow();
         double var17 = px(var15, var9, var11) - px(var16, var9, var11);
         double var19 = py(var15, var9, var11, var13) - py(var16, var9, var11, var13);
         Graphics2D var21 = (Graphics2D)var0.create();
         var21.translate((double)Math.round(px(var15, var9, var11)), (double)Math.round(py(var15, var9, var11, var13)));
         var21.rotate(Math.atan2(var19, var17));
         Art.poly(var21, 1445664, new double[]{-3.3, -2.7, 0.9, -3.4, 3.8, -1.7, 3.8, 1.8, 1.4, 3.1, -3.6, 2.4});
         Art.poly(var21, 3678506, new double[]{-2.8, -1.7, 1.4, -2.4, 2.8, -1.6, 2.8, 1.5, 0.9, 2.2, -2.7, 1.5});
         Art.poly(var21, 6701359, new double[]{-2.7, -1.55, 1.4, -2.1, 2.35, -1.15, 0.85, 0.85, -2.2, 0.65});
         Art.box(var21, 9986875, -1.35, -1.55, 2.1, 1.0);
         var21.dispose();
      } else {
         FootmanParts.stamp(var0, var1, var2, var4, var6);
      }
   }

   static boolean shieldBeforeNear(FootmanPose var0, double var1, double var3) {
      return var1 >= -0.01 && var3 > 0.22 && shieldFront(var0, var1, var3);
   }

   static FootmanPose.Joint readableBlade(FootmanPose var0, double var1, double var3) {
      FootmanPose.Joint var5 = var0.sword;
      if (var0.runBoot && !(var3 >= -0.9) && !(var1 <= -0.53) && !(var1 >= -0.15)) {
         double var6 = Math.asin(var5.up().z());
         double var8 = -0.75;
         FootmanPose.Point var10 = new FootmanPose.Point(Math.cos(var8), -Math.sin(var8), 0.0);
         FootmanPose.Point var11 = new FootmanPose.Point(Math.sin(var8) * Math.cos(var6), Math.cos(var8) * Math.cos(var6), Math.sin(var6));
         return new FootmanPose.Joint(var5.origin(), var10, var10.cross(var11), var11);
      } else {
         return var5;
      }
   }

   static double bladePixels(double var0, FootmanPose var2, double var3) {
      return var2.runBoot && !(var3 < 0.86) ? var0 + Math.clamp((var3 - 0.86) / 0.085, 0.0, 1.0) * Math.clamp(32.0 - var0, 0.0, 10.0) : var0;
   }

   static boolean bladeBehind(FootmanPose var0, double var1) {
      return var0.runBoot && var1 < -0.38;
   }
}
