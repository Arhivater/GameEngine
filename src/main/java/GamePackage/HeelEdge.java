package GamePackage;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D.Double;
import java.awt.image.BufferedImage;

final class HeelEdge {
   static Runnable begin(Graphics2D var0, BufferedImage var1, double var2, double var4, double var6) {
      double var8 = Math.abs(var6);
      if (!(var8 < 0.6) && !(Math.abs(var4 - var2) < 4.0)) {
         double var10 = 1.65 + Math.clamp((1.0 - var8) / 0.4, 0.0, 1.0) * 2.65;
         boolean var12 = var4 > var2;
         double var13 = var12 ? var2 - var10 : var2 + var10;
         int var15 = (int)Math.floor(var13 + 0.5) - (var12 ? 0 : 1);
         int var16 = var1.getHeight();
         int[] var17 = var1.getRGB(var15, 0, 1, var16, null, 0, 1);
         Shape var18 = var0.getClip();
         if (var12) {
            var0.clip(new Double(var13, -10.0, 400.0, 240.0));
         } else {
            var0.clip(new Double(-20.0, -10.0, var13 + 20.0, 240.0));
         }

         return () -> {
            var0.setClip(var18);

            for (int var6x = 0; var6x < var16; var6x++) {
               int var7 = var1.getRGB(var15, var6x);
               if (var7 != var17[var6x] && var7 >>> 24 != 0) {
                  var1.setRGB(var15, var6x, var7 & 0xFF000000 | 1445664);
               }
            }
         };
      } else {
         return null;
      }
   }
}
