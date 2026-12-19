package GamePackage;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D.Double;

final class ShieldRim {
   static boolean beforeArm(FootmanPose var0, double var1, double var3) {
      return var0.runBoot && (var3 < -0.9 || var3 < -0.65 && var1 > 0.65);
   }

   static void paintBeforeArm(Graphics2D var0, FootmanPose var1, double var2, double var4) {
      if (beforeArm(var1, var2, var4)) {
         polygon(var0, 1445664, new double[]{-13.0, -15.0, 13.0, -15.0, 12.0, 1.0, 9.0, 9.0, 0.0, 17.0, -9.0, 9.0, -12.0, 1.0}, true);
      }
   }

   static Area stroke(Shape var0, float var1) {
      return new Area(new BasicStroke(var1, 0, 2).createStrokedShape(var0));
   }

   static void polygon(Graphics2D var0, int var1, double[] var2, boolean var3) {
      if (!var3) {
         Art.poly(var0, var1, var2);
      } else {
         Double var4 = new Double();
         var4.moveTo(var2[0], var2[1]);

         for (byte var5 = 2; var5 < var2.length; var5 += 2) {
            var4.lineTo(var2[var5], var2[var5 + 1]);
         }

         var4.closePath();
         AffineTransform var14 = var0.getTransform();
         Shape var6 = var14.createTransformedShape(var4);
         Area var7 = new Area(var6);
         Area var8 = stroke(var6, 2.6F);
         var8.intersect(var7);
         Graphics2D var9 = (Graphics2D)var0.create();
         var9.setTransform(new AffineTransform());
         var9.setColor(new Color(var1));
         var9.fill(var8);
         boolean var10 = var6.getBounds2D().getCenterX() < 102.0;
         Double var11 = new Double();

         for (int var12 = 0; var12 < 5; var12++) {
            int var13 = var10 ? new int[]{1, 0, 6, 5, 4}[var12] : var12;
            if (var12 == 0) {
               var11.moveTo(var2[var13 * 2], var2[var13 * 2 + 1]);
            } else {
               var11.lineTo(var2[var13 * 2], var2[var13 * 2 + 1]);
            }
         }

         Area var15 = stroke(var14.createTransformedShape(var11), 4.8F);
         var15.intersect(var7);
         var15.subtract(stroke(var6, 2.0F));
         var9.setColor(new Color(6910602));
         var9.fill(var15);
         var9.dispose();
      }
   }
}
