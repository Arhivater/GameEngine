package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

final class RearDetails {
   static final BufferedImage TURN = rearTurn();

   private static BufferedImage rearTurn() {
      BufferedImage var0 = FootmanParts.HAIR;
      BufferedImage var1 = new BufferedImage(var0.getWidth(), var0.getHeight(), 2);
      var1.setRGB(0, 0, var1.getWidth(), var1.getHeight(), var0.getRGB(0, 0, var1.getWidth(), var1.getHeight(), null, 0, var1.getWidth()), 0, var1.getWidth());
      int var2 = -3446447;
      int var3 = -6790341;
      int var4 = -10075857;
      int var5 = -13098710;
      int var6 = -15331552;
      var1.setRGB(2, 5, var3);
      var1.setRGB(3, 5, var4);
      var1.setRGB(2, 6, var2);
      var1.setRGB(3, 6, var3);
      var1.setRGB(4, 6, var4);
      var1.setRGB(2, 7, var3);
      var1.setRGB(3, 7, var2);
      var1.setRGB(4, 7, var4);
      var1.setRGB(2, 8, var6);
      var1.setRGB(3, 8, var3);
      var1.setRGB(4, 8, var4);
      var1.setRGB(3, 9, var6);
      var1.setRGB(4, 9, var4);
      var1.setRGB(11, 6, var5);
      var1.setRGB(11, 7, var5);
      return var1;
   }

   static void stamp(Graphics2D var0, BufferedImage var1, double var2, double var4, boolean var6, double var7, double var9) {
      if (var1 == FootmanParts.HAIR && var9 < -0.55 && Math.abs(var7) > 0.63 && Math.abs(var7) < 0.77) {
         var1 = TURN;
      }

      FootmanParts.stamp(var0, var1, var2, var4, var6);
   }

   static boolean shinInFront(FootmanPose var0, double var1) {
      return var0.runBoot && var1 < -0.9;
   }
}
