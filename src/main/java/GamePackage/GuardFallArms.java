package GamePackage;

final class GuardFallArms {
   private static final int RELEASE_FRAME = 8;
   private static final FootmanPose.Arm[][] FRAMES = new FootmanPose.Arm[16][2];

   static FootmanPose.Arm at(FootmanPose var0, int var1, boolean var2) {
      if (var1 <= 8) {
         return var2 ? var0.left : var0.right;
      } else {
         int var3 = var2 ? 0 : 1;
         FootmanPose.Arm var4 = FRAMES[var1][var3];
         if (var4 != null) {
            return var4;
         } else {
            FootmanPose var5 = GuardAftermath.deathPose(8);
            FootmanPose.Arm var6 = var2 ? var5.left : var5.right;
            FootmanPose.Point var7 = (var2 ? var0.left : var0.right).shoulder();
            FootmanPose.Point var8 = var6.shoulder().to(var6.hand());
            double var9 = var2 ? 1.0 : -1.0;
            double var11 = (double)(var1 - 8) / 7.0;
            double var13 = var11 * var11 * (3.0 - 2.0 * var11);
            double var15 = Math.max(1.8 - var7.z(), var8.z() * (1.0 - var13) + (1.8 - var7.z()) * var13);
            FootmanPose.Point var17 = new FootmanPose.Point(
               var8.x() * (1.0 - var13) + var9 * (var2 ? 5.4 : 5.8) * var13,
               var8.y() * (1.0 - var13) - (var2 ? 16.5 : 15.7) * var13 - 3.8 * Math.pow(Math.sin(Math.PI * var13), 2.0),
               var15
            );
            double var18 = var6.shoulder().to(var6.elbow()).length();
            double var20 = var6.elbow().to(var6.hand()).length();
            double var22 = Math.min(var17.length(), var18 + var20 - 0.15);
            FootmanPose.Point var24 = var17.unit();
            FootmanPose.Point var25 = var7.add(var24.scale(var22));
            double var26 = (var22 * var22 + var18 * var18 - var20 * var20) / (2.0 * var22);
            double var28 = Math.sqrt(Math.max(0.0, var18 * var18 - var26 * var26));
            FootmanPose.Point var30 = var7.add(var24.scale(var26));
            FootmanPose.Point var31 = var8.unit();
            FootmanPose.Point var32 = var6.shoulder().to(var6.elbow());
            var32 = var32.add(var31.scale(-var32.dot(var31))).unit();
            FootmanPose.Point var33 = var32.scale(1.0 - var13).add(new FootmanPose.Point(var9 * 0.93, -0.2, -0.16).scale(var13));
            FootmanPose.Point var34 = var33.add(var24.scale(-var33.dot(var24))).unit();
            FootmanPose.Point var35 = var30.add(var34.scale(var28));
            FootmanPose.Arm var36 = new FootmanPose.Arm(var7, var35, var25);
            FRAMES[var1][var3] = var36;
            return var36;
         }
      }
   }
}
