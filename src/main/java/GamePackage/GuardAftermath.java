package GamePackage;

import GamePackage.Aftermath.Trace;
import GamePackage.Scenario.Key;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

final class GuardAftermath {
   private static final int CARRY = 18260;
   private static final int INK_EDGE = 1577762;
   private static final int BONE = 12823688;
   private static final int BONE_LIGHT = 15193006;
   private static final int BONE_DARK = 8679509;
   private static final int STEEL = 8885671;
   private static final double PITCH = Game.PITCH * 1.2;
   private static final FootmanPose END = new FootmanPose(FootmanPose.Clip.DEATH, 15, 0, 20.0);
   private static final ThreadLocal<GuardAftermath.BodyPass> BODY_PASS = new ThreadLocal<>();
   private static final double BLADE_LENGTH = 24.0;
   private static final double SIDE_SWEEP = 0.82;
   static final double CONTACT_FRAME = 8.0;
   private static final FootmanPose CONTACT = deathPose(8);
   private static final FootmanPose.Point CONTACT_AXIS = incline(CONTACT.sword.up(), -CONTACT.right.hand().z() / 24.0, 0.82);
   static final FootmanPose.Point GROUND_TIP = CONTACT.right.hand().add(CONTACT_AXIS.scale(24.0));
   private static final GuardAftermath.BladePose CONTACT_BLADE = new GuardAftermath.BladePose(
      CONTACT.right.hand(), GROUND_TIP, CONTACT.right.hand().add(CONTACT_AXIS.scale(-5.9))
   );
   static final int SHIELD_CONTACT_FRAME = 7;
   private static final BufferedImage[] RESTING_SHIELD = new BufferedImage[16];
   private static final BufferedImage[][] BODY = new BufferedImage[16][16];

   static Trace mark(Trace var0, Mission var1, GameEntity var2) {
      return var2.origin == GamePrototype.Guard && var2.owner == var1.TheHuman && Kingdom.human(var2)
         ? new Trace(var0.x(), var0.y(), var0.layer(), var0.born(), var0.seed(), var0.type(), Math.floorMod(var2.shownFacing, 16), 18260, false)
         : var0;
   }

   static boolean draw(Graphics2D var0, Trace var1, int var2, int var3, Camera var4, Mission var5) {
      if (!var1.strike() && var1.type() == GamePrototype.Guard && var1.dy() == 18260 && var1.dx() >= 0 && var1.dx() < 16) {
         int var6 = var5.rules.get(Key.BODY) * 20;
         int var7 = var5.rules.get(Key.BONES) * 20;
         if (var2 >= var6 + var7) {
            return true;
         } else {
            int var8 = var4.facing(var1.dx());
            int var9 = var3 == 0 ? 16 : (var3 == 1 ? 8 : 1);
            int var10 = Math.min(15, Math.max(0, var2 * 15 / var9));
            GuardAftermath.Projection var11 = new GuardAftermath.Projection(var8);
            Graphics2D var12 = (Graphics2D)var0.create();
            var12.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            boolean var13 = var2 >= var6;
            double var14 = var13 ? 15.0 : (double)var10;
            GuardAftermath.BladePose var16 = bladePose(var14);
            boolean var17 = var11.depth(var16.hilt) >= 0.0 || var14 >= 8.0 && clearPlantedSword(var8);
            if (var13 || var10 >= 12) {
               shadow(var12, var11);
            }

            BufferedImage var18 = groundShield(var8, var13 ? 15 : var10);
            if (var18 != null) {
               var12.drawImage(var18, -102, -105, null);
            }

            if (!var17) {
               sword(var12, var11, var16, var14);
            }

            if (!var13) {
               var12.drawImage(body(var8, var10), -102, -105, null);
            } else {
               skeleton(var12, var11, var8);
            }

            if (var17) {
               sword(var12, var11, var16, var14);
            }

            var12.dispose();
            return true;
         }
      } else {
         return false;
      }
   }

   private static BufferedImage body(int var0, int var1) {
      BufferedImage var2 = BODY[var0][var1];
      if (var2 != null) {
         return var2;
      } else {
         FootmanPose var3 = new FootmanPose(FootmanPose.Clip.DEATH, var1, 0, 20.0);
         FootmanPrototype.Kit var4 = var1 < 7 ? FootmanPrototype.Kit.FULL : FootmanPrototype.Kit.ARMOUR;
         BODY_PASS.set(new GuardAftermath.BodyPass(var1, var0));

         BufferedImage var5;
         try {
            var5 = new FootmanPrototype(var3, var0, PITCH).draw(var4);
         } finally {
            BODY_PASS.remove();
         }

         BufferedImage var6 = aftermathScale(var5);
         BODY[var0][var1] = var6;
         return var6;
      }
   }

   static BufferedImage groundShield(int var0, int var1) {
      if (var1 < 7) {
         return null;
      } else {
         BufferedImage var2 = RESTING_SHIELD[var0];
         if (var2 == null) {
            FootmanPrototype var3 = new FootmanPrototype(deathPose(7), var0, PITCH);
            var2 = aftermathScale(var3.aftermathShield());
            RESTING_SHIELD[var0] = var2;
         }

         return var2;
      }
   }

   private static BufferedImage aftermathScale(BufferedImage var0) {
      BufferedImage var1 = new BufferedImage(var0.getWidth(), 135, 2);
      Graphics2D var2 = Art.brush(var1);
      var2.drawImage(var0, 0, 0, var1.getWidth(), var1.getHeight(), null);
      var2.dispose();
      return var1;
   }

   static boolean hideCachedBodyBlade() {
      return BODY_PASS.get() != null;
   }

   static FootmanPose.Arm bodyLeft(FootmanPose var0) {
      GuardAftermath.BodyPass var1 = BODY_PASS.get();
      return var1 == null ? var0.left : GuardFallArms.at(var0, var1.frame, true);
   }

   static FootmanPose.Arm bodyRight(FootmanPose var0) {
      GuardAftermath.BodyPass var1 = BODY_PASS.get();
      return var1 == null ? var0.right : GuardFallArms.at(var0, var1.frame, false);
   }

   static FootmanPose.Joint bodyBoot(FootmanPose.Leg var0) {
      GuardAftermath.BodyPass var1 = BODY_PASS.get();
      return var1 == null ? var0.boot() : fallBoot(var0, var1.frame);
   }

   static boolean bootBehindLeg() {
      GuardAftermath.BodyPass var0 = BODY_PASS.get();
      return var0 != null && bootsAreFar(var0.frame, var0.facing);
   }

   private static boolean bootsAreFar(int var0, int var1) {
      return var0 >= 4 && var1 >= 1 && var1 <= 7;
   }

   static FootmanPose.Joint fallBoot(FootmanPose.Leg var0, int var1) {
      FootmanPose.Joint var2 = var0.boot();
      if (var1 <= 2) {
         return var2;
      } else {
         double var3 = Math.copySign(1.0, var2.origin().x());
         double var5 = Math.clamp((double)(var1 - 2) / 6.0, 0.0, 1.0);
         double var7 = var5 * var5 * (3.0 - 2.0 * var5);
         double var9 = var3 * (0.14 + 0.09 * var7);
         double var11 = 0.25 * var7;
         FootmanPose.Point var13 = new FootmanPose.Point(Math.sin(var9) * Math.cos(var11), Math.cos(var9) * Math.cos(var11), -Math.sin(var11));
         FootmanPose.Point var14 = new FootmanPose.Point(Math.cos(var9), -Math.sin(var9), 0.0);
         return new FootmanPose.Joint(var2.origin(), var14, var13, var14.cross(var13));
      }
   }

   private static void shadow(Graphics2D var0, GuardAftermath.Projection var1) {
      GuardAftermath.Screen var2 = var1.point(0.0, -15.0, 0.0);
      GuardAftermath.Screen var3 = var1.point(0.0, 16.0, 0.0);
      Art.line(var0, 1695616800, 12.0, var2.x, var2.y, var3.x, var3.y);
   }

   private static void joint(Graphics2D var0, GuardAftermath.Screen var1, GuardAftermath.Screen var2, double var3, int var5) {
      Art.line(var0, 1577762, var3 + 1.6, var1.x, var1.y, var2.x, var2.y);
      Art.line(var0, var5, var3, var1.x, var1.y, var2.x, var2.y);
   }

   private static void skeleton(Graphics2D var0, GuardAftermath.Projection var1, int var2) {
      GuardAftermath.Screen var3 = var1.point(END.waist.origin());
      GuardAftermath.Screen var4 = var1.point(END.chest.origin());
      GuardAftermath.Screen var5 = var1.point(END.head.origin());

      for (FootmanPose.Leg var9 : new FootmanPose.Leg[]{END.leftLeg, END.rightLeg}) {
         FootmanPose.Joint var10 = fallBoot(var9, 15);
         GuardAftermath.Screen var11 = var1.point(var9.hip());
         GuardAftermath.Screen var12 = var1.point(var9.knee());
         GuardAftermath.Screen var13 = var1.point(var10.origin());
         GuardAftermath.Screen var14 = var1.point(var10.at(0.0, 3.1, 0.0));
         boolean var15 = bootsAreFar(15, var2);
         if (var15) {
            joint(var0, var13, var14, 2.1, 12823688);
         }

         joint(var0, var11, var12, 3.8, 12823688);
         joint(var0, var12, var13, 2.7, 8679509);
         if (!var15) {
            joint(var0, var13, var14, 2.1, 12823688);
         }
      }

      for (FootmanPose.Arm var24 : new FootmanPose.Arm[]{GuardFallArms.at(END, 15, true), GuardFallArms.at(END, 15, false)}) {
         GuardAftermath.Screen var26 = var1.point(var24.shoulder());
         GuardAftermath.Screen var28 = var1.point(var24.elbow());
         GuardAftermath.Screen var29 = var1.point(var24.hand());
         joint(var0, var26, var28, 3.0, 12823688);
         joint(var0, var28, var29, 2.6, 8679509);
      }

      for (int var17 = 0; var17 < 4; var17++) {
         double var20 = -1.5 + (double)var17 * 1.65;
         GuardAftermath.Screen var25 = var1.point(END.chest.at(-3.9 + (double)var17 * 0.25, var20, 0.0));
         GuardAftermath.Screen var27 = var1.point(END.chest.at(3.9 - (double)var17 * 0.25, var20, 0.0));
         joint(var0, var25, var27, 1.9, var17 % 2 == 0 ? 15193006 : 12823688);
      }

      joint(var0, var3, var4, 3.0, 8679509);
      GuardAftermath.Screen var18 = var1.point(END.leftLeg.hip());
      GuardAftermath.Screen var21 = var1.point(END.rightLeg.hip());
      joint(var0, var18, var3.mix(var21, 0.22), 3.0, 12823688);
      joint(var0, var21, var3.mix(var18, 0.22), 3.0, 12823688);
      Art.oval(var0, 1577762, var3.x, var3.y, 2.1, 1.45);
      Art.oval(var0, 1577762, var5.x, var5.y + 1.5, 7.3, 5.0);
      Art.oval(var0, 15193006, var5.x, var5.y + 1.5, 5.8, 4.0);
      if (var1.sin >= 0.7) {
         Art.box(var0, 1577762, var5.x - 2.6, var5.y + 1.0, 1.5, 1.5);
         Art.box(var0, 1577762, var5.x + 1.2, var5.y + 1.0, 1.5, 1.5);
      } else if (var1.sin > -0.2) {
         Art.box(var0, 1577762, var5.x + (var1.cos < 0.0 ? -2.8 : 1.2), var5.y + 1.0, 1.5, 1.5);
      }

      Graphics2D var23 = (Graphics2D)var0.create();
      var23.translate(var5.x, var5.y - 8.333333333333334);
      var23.scale(1.0, 0.8333333333333334);
      FootmanParts.stamp(var23, Math.abs(var1.cos) > 0.6 ? FootmanParts.HELMET_SIDE : FootmanParts.HELMET, 0.0, 0.0, var1.cos > 0.01);
      var23.dispose();
   }

   static FootmanPose deathPose(int var0) {
      return new FootmanPose(FootmanPose.Clip.DEATH, var0, 0, 20.0);
   }

   private static FootmanPose.Point incline(FootmanPose.Point var0, double var1, double var3) {
      double var5 = Math.sqrt((1.0 - var1 * var1) / (var0.x() * var0.x() + var0.y() * var0.y()));
      double var7 = Math.cos(var3);
      double var9 = Math.sin(var3);
      return new FootmanPose.Point((var0.x() * var7 - var0.y() * var9) * var5, (var0.y() * var7 + var0.x() * var9) * var5, var1);
   }

   private static double outwardTurn(double var0) {
      double var2 = Math.clamp((var0 - 1.0) / 7.0, 0.0, 1.0);
      return 0.82 * var2 * var2 * (3.0 - 2.0 * var2);
   }

   static GuardAftermath.BladePose bladePose(double var0) {
      if (var0 <= 8.0) {
         int var5 = (int)Math.floor(var0);
         double var6 = var0 - (double)var5;
         FootmanPose var8 = deathPose(var5);
         FootmanPose var9 = deathPose(Math.min(8, var5 + 1));
         FootmanPose.Point var2 = lerp(var8.right.hand(), var9.right.hand(), var6);
         FootmanPose.Point var10 = lerp(var8.sword.up(), var9.sword.up(), var6).unit();
         double var11 = Math.clamp((var0 - 2.0) / 6.0, 0.0, 1.0);
         double var13 = var11 * var11 * (3.0 - 2.0 * var11);
         FootmanPose.Point var3 = incline(var10, Math.max(-var2.z() / 24.0, var10.z() + (CONTACT_AXIS.z() - var10.z()) * var13), outwardTurn(var0));
         FootmanPose.Point var4 = var2.add(var3.scale(24.0));
         return new GuardAftermath.BladePose(var2, var4, var2.add(var3.scale(-5.9)));
      } else {
         return CONTACT_BLADE;
      }
   }

   private static FootmanPose.Point lerp(FootmanPose.Point var0, FootmanPose.Point var1, double var2) {
      return var0.scale(1.0 - var2).add(var1.scale(var2));
   }

   private static boolean clearPlantedSword(int var0) {
      return var0 >= 12 && var0 <= 14;
   }

   static void drawPlantedSword(Graphics2D var0, int var1) {
      sword(var0, new GuardAftermath.Projection(var1), CONTACT_BLADE, 8.0);
   }

   private static void sword(Graphics2D var0, GuardAftermath.Projection var1, GuardAftermath.BladePose var2, double var3) {
      GuardAftermath.Screen var5 = var1.point(var2.tip);
      GuardAftermath.Screen var6 = var1.point(var2.hilt);
      GuardAftermath.Screen var7 = var1.point(var2.pommel);
      double var8 = var5.x - var6.x;
      double var10 = var5.y - var6.y;
      double var12 = Math.max(0.35, Math.hypot(var8, var10));
      double var14 = -var10 / var12;
      double var16 = var8 / var12;
      double var18 = var5.x;
      double var20 = var5.y;
      double var22 = var6.x;
      double var24 = var6.y;
      if (var3 >= 8.0) {
         GuardAftermath.Screen var26 = var1.point(GROUND_TIP);
         Art.oval(var0, 1225854752, var26.x, var26.y + 0.28, 3.8, 1.05);
      }

      Art.poly(var0, 1577762, new double[]{var18, var20, var22 + var14 * 3.0, var24 + var16 * 3.0, var22 - var14 * 3.0, var24 - var16 * 3.0});
      double var30 = var5.x - var8 * 0.08;
      double var28 = var5.y - var10 * 0.08;
      Art.poly(var0, 7701403, new double[]{var30, var28, var22 + var14 * 1.9, var24 + var16 * 1.9, var22 - var14 * 1.9, var24 - var16 * 1.9});
      Art.poly(var0, 15920867, new double[]{var30, var28, var22, var24, var22 - var14 * 1.75, var24 - var16 * 1.75});
      joint(var0, var6, var7, 2.7, 6833710);
      Art.line(var0, 1577762, 3.8, var22 - var14 * 5.0, var24 - var16 * 5.0, var22 + var14 * 5.0, var24 + var16 * 5.0);
      Art.line(var0, 8885671, 1.8, var22 - var14 * 4.4, var24 - var16 * 4.4, var22 + var14 * 4.4, var24 + var16 * 4.4);
      Art.oval(var0, 8885671, var7.x, var7.y, 2.25, 1.8);
   }

   static record BladePose(FootmanPose.Point hilt, FootmanPose.Point tip, FootmanPose.Point pommel) {
   }

   private static record BodyPass(int frame, int facing) {
   }

   private static record Projection(double sin, double cos) {
      Projection(int var1) {
         this(Math.sin(Math.PI * (double)var1 / 8.0), Math.cos(Math.PI * (double)var1 / 8.0));
      }

      GuardAftermath.Screen point(FootmanPose.Point var1) {
         double var2 = 0.24 + (GuardAftermath.PITCH - 0.24) * Math.clamp(1.0 - var1.z() / 25.0, 0.0, 1.0);
         return new GuardAftermath.Screen(
            1.5 * (var1.x() * this.sin + var1.y() * this.cos), 1.25 * (-var1.z() + var2 * (var1.y() * this.sin - var1.x() * this.cos))
         );
      }

      double depth(FootmanPose.Point var1) {
         return var1.y() * this.sin - var1.x() * this.cos;
      }

      GuardAftermath.Screen point(double var1, double var3, double var5) {
         return this.point(new FootmanPose.Point(var1, var3, var5));
      }
   }

   private static record Screen(double x, double y) {
      GuardAftermath.Screen mix(GuardAftermath.Screen var1, double var2) {
         return new GuardAftermath.Screen(this.x + (var1.x - this.x) * var2, this.y + (var1.y - this.y) * var2);
      }
   }
}
