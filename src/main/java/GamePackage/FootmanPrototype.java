package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

final class FootmanPrototype {
   static final double SCALE = 1.5;
   static final int WIDTH = 204;
   static final int HEIGHT = 162;
   private static final int LINEN = 15325103;
   private static final int FOLD = 10191208;
   private static final int STAIN = 7418412;
   private final FootmanPose pose;
   private final double dx;
   private final double dy;
   private final double groundPitch;
   private final BufferedImage image = new BufferedImage(204, 162, 2);
   private final Graphics2D g = PixelArt.pixels(this.image);
   private boolean armour;
   private boolean full;
   private boolean rimShield;

   FootmanPrototype(FootmanPose var1, int var2) {
      this(var1, var2, Game.PITCH);
   }

   FootmanPrototype(FootmanPose var1, int var2, double var3) {
      this.groundPitch = var3;
      this.pose = var1;
      double var5 = (Math.PI * 2) * (double)var2 / 16.0;
      this.dx = Math.cos(var5);
      this.dy = Math.sin(var5);
      this.g.scale(2.0, 2.0);
   }

   private double lateral(FootmanPose.Point var1) {
      return var1.x() * this.dy + var1.y() * this.dx;
   }

   private double depth(FootmanPose.Point var1) {
      return var1.y() * this.dy - var1.x() * this.dx;
   }

   private double x(FootmanPose.Point var1) {
      return 1.5 * (68.0 + this.lateral(var1));
   }

   private double y(FootmanPose.Point var1) {
      double var2 = 0.24 + (this.groundPitch - 0.24) * Math.clamp(1.0 - var1.z() / 25.0, 0.0, 1.0);
      return 1.5 * (84.0 - var1.z() + var2 * this.depth(var1));
   }

   private Graphics2D layer(double var1, double var3) {
      Graphics2D var5 = (Graphics2D)this.g.create();
      var5.translate((double)Math.round(var1), (double)Math.round(var3));
      return var5;
   }

   private Graphics2D bone(FootmanPose.Point var1, FootmanPose.Point var2) {
      Graphics2D var3 = this.layer(this.x(var1), this.y(var1));
      var3.rotate(Math.atan2(this.x(var1) - this.x(var2), this.y(var2) - this.y(var1)));
      return var3;
   }

   private double span(FootmanPose.Point var1, FootmanPose.Point var2) {
      return Math.max(3.0, Math.hypot(this.x(var2) - this.x(var1), this.y(var2) - this.y(var1)));
   }

   BufferedImage draw(FootmanPrototype.Kit var1) {
      this.armour = var1 != FootmanPrototype.Kit.DOUBLET;
      this.full = var1 == FootmanPrototype.Kit.FULL;
      boolean var2 = this.dx < -0.01;
      if (this.full && this.pose.release > 0.0) {
         this.blade();
         if (this.pose.release > 0.8 || this.depth(this.pose.shield.front()) < 0.0) {
            this.shield();
         }
      }

      boolean var3 = this.depth(this.pose.leftLeg.knee()) > this.depth(this.pose.rightLeg.knee());
      this.leg(var3 ? this.pose.rightLeg : this.pose.leftLeg, true);
      this.leg(var3 ? this.pose.leftLeg : this.pose.rightLeg, false);
      this.arm(var2 ? GuardAftermath.bodyRight(this.pose) : GuardAftermath.bodyLeft(this.pose), true);
      if (this.full && RunCarry.bladeBehind(this.pose, this.dy)) {
         this.blade();
      }

      if (RunCarry.rearForearm(this.pose, this.dy)) {
         this.arm(var2 ? GuardAftermath.bodyLeft(this.pose) : GuardAftermath.bodyRight(this.pose), false);
      }

      this.torso();
      this.neck();
      this.head();
      FootmanPose.Arm var10001 = var2 ? GuardAftermath.bodyLeft(this.pose) : GuardAftermath.bodyRight(this.pose);
      if (!RunCarry.rearForearm(this.pose, this.dy)) {
         if (RunCarry.shieldBeforeNear(this.pose, this.dx, this.dy)) {
            this.shield();
         }

         this.arm(var10001, false);
      }

      if (this.full
         && (
            this.pose.release == 0.0 && this.depth(this.pose.shield.front()) > -0.04
               || this.pose.release > 0.0 && this.pose.release <= 0.8 && this.depth(this.pose.shield.front()) >= 0.0
         )) {
         if (!this.pose.runBoot) {
            this.shield();
         }
      }

      if (this.pose.flash > 0.0) {
         this.sparks();
      }

      this.g.dispose();
      return this.image;
   }

   // $VF: Irreducible bytecode was duplicated to produce valid code
   private void leg(FootmanPose.Leg var1, boolean var2) {
      FootmanPose.Joint var3 = GuardAftermath.bodyBoot(var1);
      FootmanPose.Point var4 = var3.at(0.0, 0.0, 2.45);
      FootmanPose.Point var5 = var3.at(0.0, -2.35, 0.0);
      FootmanPose.Point var6 = var3.at(0.0, 4.6, 0.0);
      FootmanPose.Point var7 = var1.knee();
      double var11;
      double var14;
      Graphics2D var16;
      Graphics2D var25;
      int var10001;
      if (!GuardAftermath.bootBehindLeg()) {
         var14 = this.span(var1.hip(), var7);
         var16 = this.bone(var1.hip(), var7);
         Art.poly(var16, 1445664, new double[]{-5.0, -3.0, 5.0, -3.0, 6.0, 3.0, 4.0, var14 + 2.0, -4.0, var14 + 2.0, -6.0, 5.0});
         Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-4.0, -2.0, 4.0, -2.0, 5.0, 4.0, 3.0, var14, -3.0, var14, -5.0, 5.0});
         Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-4.0, 3.0, 2.0, 6.0, -2.0, 9.0, 0.0, 10.0, -3.0, var14 - 2.0});
         if (this.pose.wounds >= 3 && var1 == this.pose.rightLeg) {
            this.dressing(var16, var14 * 0.6, 4.0, true);
         }

         var16.dispose();
         boolean var10000 = RearDetails.shinInFront(this.pose, this.dy);
         if (GuardAftermath.bootBehindLeg()) {
            return;
         }

         if (!var10000) {
            var14 = this.span(var7, var4);
            var16 = this.bone(var7, var4);
            Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 4.0, -1.0, 4.6, var14 * 0.42, 3.0, var14 + 2.0, -3.2, var14 + 2.0, -4.7, var14 * 0.4});
            Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-3.0, 0.0, 3.0, 0.0, 3.6, var14 * 0.42, 2.0, var14, -2.0, var14, -3.7, var14 * 0.4});
            Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-3.0, 0.0, 1.0, 1.0, 2.0, 4.0, -1.0, 3.0, -3.0, 6.0});
            Art.poly(var16, 2629689, new double[]{-3.0, 4.0, 2.0, 2.0, 3.0, 4.0, -2.0, 5.0});
            var11 = (this.armour ? 0.32 : 0.55) * var14;
            Art.poly(var16, 1445664, new double[]{-5.0, var11, 5.0, var11 - 1.0, 3.0, var14 + 2.0, -3.0, var14 + 2.0});
            Art.poly(var16, 3678506, new double[]{-4.0, var11 + 1.0, 4.0, var11, 2.0, var14, -2.0, var14});
            Art.poly(var16, 6701359, new double[]{-4.0, var11 + 1.0, 2.0, var11, -1.0, var11 + 4.0, -2.0, var14});
            var25 = var16;
            var10001 = var2 ? 6701359 : 9986875;
         } else {
            Runnable var13 = null;
            if (this.pose.runBoot) {
               var13 = HeelEdge.begin(this.g, this.image, this.x(var5), this.x(var6), this.dx);
            }

            Art.line(this.g, 1445664, 8.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
            Art.line(this.g, 3678506, 6.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
            Art.line(this.g, 1445664, 2.0, this.x(var5), this.y(var5), this.x(var6), this.y(var6));
            Art.line(this.g, var2 ? 3678506 : 6701359, 2.0, this.x(var4), this.y(var4) - 1.0, this.x(var6), this.y(var6) - 4.0);
            var16 = this.layer(this.x(var4), this.y(var4) - 2.0);
            var16.scale(this.dx < 0.0 ? 1.0 : -1.0, 1.0);
            Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 3.0, -2.0, 3.0, 2.0, 1.0, 4.0, -4.0, 3.0});
            Art.poly(var16, 6701359, new double[]{-3.0, 0.0, 2.0, -1.0, 2.0, 2.0, -3.0, 2.0});
            Art.box(var16, var2 ? 8546647 : 9986875, -3.0, 0.0, 3.0, 1.0);
            var16.dispose();
            Art.box(this.g, var2 ? 11045232 : 9986875, (double)(Math.round(this.x(var6)) - 2L), (double)(Math.round(this.y(var6)) - 4L), 3.0, 1.0);
            if (var13 != null) {
               var13.run();
            }

            if (!GuardAftermath.bootBehindLeg() && !RearDetails.shinInFront(this.pose, this.dy)) {
               return;
            }

            var14 = this.span(var7, var4);
            var16 = this.bone(var7, var4);
            Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 4.0, -1.0, 4.6, var14 * 0.42, 3.0, var14 + 2.0, -3.2, var14 + 2.0, -4.7, var14 * 0.4});
            Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-3.0, 0.0, 3.0, 0.0, 3.6, var14 * 0.42, 2.0, var14, -2.0, var14, -3.7, var14 * 0.4});
            Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-3.0, 0.0, 1.0, 1.0, 2.0, 4.0, -1.0, 3.0, -3.0, 6.0});
            Art.poly(var16, 2629689, new double[]{-3.0, 4.0, 2.0, 2.0, 3.0, 4.0, -2.0, 5.0});
            var11 = (this.armour ? 0.32 : 0.55) * var14;
            Art.poly(var16, 1445664, new double[]{-5.0, var11, 5.0, var11 - 1.0, 3.0, var14 + 2.0, -3.0, var14 + 2.0});
            Art.poly(var16, 3678506, new double[]{-4.0, var11 + 1.0, 4.0, var11, 2.0, var14, -2.0, var14});
            Art.poly(var16, 6701359, new double[]{-4.0, var11 + 1.0, 2.0, var11, -1.0, var11 + 4.0, -2.0, var14});
            var25 = var16;
            var10001 = var2 ? 6701359 : 9986875;
         }
      } else {
         Runnable var22 = null;
         if (this.pose.runBoot) {
            var22 = HeelEdge.begin(this.g, this.image, this.x(var5), this.x(var6), this.dx);
         }

         Art.line(this.g, 1445664, 8.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
         Art.line(this.g, 3678506, 6.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
         Art.line(this.g, 1445664, 2.0, this.x(var5), this.y(var5), this.x(var6), this.y(var6));
         Art.line(this.g, var2 ? 3678506 : 6701359, 2.0, this.x(var4), this.y(var4) - 1.0, this.x(var6), this.y(var6) - 4.0);
         var16 = this.layer(this.x(var4), this.y(var4) - 2.0);
         var16.scale(this.dx < 0.0 ? 1.0 : -1.0, 1.0);
         Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 3.0, -2.0, 3.0, 2.0, 1.0, 4.0, -4.0, 3.0});
         Art.poly(var16, 6701359, new double[]{-3.0, 0.0, 2.0, -1.0, 2.0, 2.0, -3.0, 2.0});
         Art.box(var16, var2 ? 8546647 : 9986875, -3.0, 0.0, 3.0, 1.0);
         var16.dispose();
         Art.box(this.g, var2 ? 11045232 : 9986875, (double)(Math.round(this.x(var6)) - 2L), (double)(Math.round(this.y(var6)) - 4L), 3.0, 1.0);
         if (var22 != null) {
            var22.run();
         }

         if (!GuardAftermath.bootBehindLeg() && !RearDetails.shinInFront(this.pose, this.dy)) {
            return;
         }

         var14 = this.span(var7, var4);
         var16 = this.bone(var7, var4);
         Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 4.0, -1.0, 4.6, var14 * 0.42, 3.0, var14 + 2.0, -3.2, var14 + 2.0, -4.7, var14 * 0.4});
         Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-3.0, 0.0, 3.0, 0.0, 3.6, var14 * 0.42, 2.0, var14, -2.0, var14, -3.7, var14 * 0.4});
         Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-3.0, 0.0, 1.0, 1.0, 2.0, 4.0, -1.0, 3.0, -3.0, 6.0});
         Art.poly(var16, 2629689, new double[]{-3.0, 4.0, 2.0, 2.0, 3.0, 4.0, -2.0, 5.0});
         var11 = (this.armour ? 0.32 : 0.55) * var14;
         Art.poly(var16, 1445664, new double[]{-5.0, var11, 5.0, var11 - 1.0, 3.0, var14 + 2.0, -3.0, var14 + 2.0});
         Art.poly(var16, 3678506, new double[]{-4.0, var11 + 1.0, 4.0, var11, 2.0, var14, -2.0, var14});
         Art.poly(var16, 6701359, new double[]{-4.0, var11 + 1.0, 2.0, var11, -1.0, var11 + 4.0, -2.0, var14});
         var25 = var16;
         var10001 = var2 ? 6701359 : 9986875;
      }

      while (true) {
         Art.line(var25, var10001, 1.0, -3.0, var11 + 1.0, 2.0, var11);
         Art.line(var16, 1445664, 1.0, -2.0, var14 - 3.0, 2.0, var14 - 4.0);
         var16.dispose();
         boolean var28 = RearDetails.shinInFront(this.pose, this.dy);
         if (GuardAftermath.bootBehindLeg()) {
            var14 = this.span(var1.hip(), var7);
            var16 = this.bone(var1.hip(), var7);
            Art.poly(var16, 1445664, new double[]{-5.0, -3.0, 5.0, -3.0, 6.0, 3.0, 4.0, var14 + 2.0, -4.0, var14 + 2.0, -6.0, 5.0});
            Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-4.0, -2.0, 4.0, -2.0, 5.0, 4.0, 3.0, var14, -3.0, var14, -5.0, 5.0});
            Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-4.0, 3.0, 2.0, 6.0, -2.0, 9.0, 0.0, 10.0, -3.0, var14 - 2.0});
            if (this.pose.wounds >= 3 && var1 == this.pose.rightLeg) {
               this.dressing(var16, var14 * 0.6, 4.0, true);
            }

            var16.dispose();
            boolean var30 = RearDetails.shinInFront(this.pose, this.dy);
            if (GuardAftermath.bootBehindLeg()) {
               break;
            }

            if (!var30) {
               var14 = this.span(var7, var4);
               var16 = this.bone(var7, var4);
               Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 4.0, -1.0, 4.6, var14 * 0.42, 3.0, var14 + 2.0, -3.2, var14 + 2.0, -4.7, var14 * 0.4});
               Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-3.0, 0.0, 3.0, 0.0, 3.6, var14 * 0.42, 2.0, var14, -2.0, var14, -3.7, var14 * 0.4});
               Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-3.0, 0.0, 1.0, 1.0, 2.0, 4.0, -1.0, 3.0, -3.0, 6.0});
               Art.poly(var16, 2629689, new double[]{-3.0, 4.0, 2.0, 2.0, 3.0, 4.0, -2.0, 5.0});
               var11 = (this.armour ? 0.32 : 0.55) * var14;
               Art.poly(var16, 1445664, new double[]{-5.0, var11, 5.0, var11 - 1.0, 3.0, var14 + 2.0, -3.0, var14 + 2.0});
               Art.poly(var16, 3678506, new double[]{-4.0, var11 + 1.0, 4.0, var11, 2.0, var14, -2.0, var14});
               Art.poly(var16, 6701359, new double[]{-4.0, var11 + 1.0, 2.0, var11, -1.0, var11 + 4.0, -2.0, var14});
               var25 = var16;
               var10001 = var2 ? 6701359 : 9986875;
            } else {
               Runnable var24 = null;
               if (this.pose.runBoot) {
                  var24 = HeelEdge.begin(this.g, this.image, this.x(var5), this.x(var6), this.dx);
               }

               Art.line(this.g, 1445664, 8.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
               Art.line(this.g, 3678506, 6.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
               Art.line(this.g, 1445664, 2.0, this.x(var5), this.y(var5), this.x(var6), this.y(var6));
               Art.line(this.g, var2 ? 3678506 : 6701359, 2.0, this.x(var4), this.y(var4) - 1.0, this.x(var6), this.y(var6) - 4.0);
               var16 = this.layer(this.x(var4), this.y(var4) - 2.0);
               var16.scale(this.dx < 0.0 ? 1.0 : -1.0, 1.0);
               Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 3.0, -2.0, 3.0, 2.0, 1.0, 4.0, -4.0, 3.0});
               Art.poly(var16, 6701359, new double[]{-3.0, 0.0, 2.0, -1.0, 2.0, 2.0, -3.0, 2.0});
               Art.box(var16, var2 ? 8546647 : 9986875, -3.0, 0.0, 3.0, 1.0);
               var16.dispose();
               Art.box(this.g, var2 ? 11045232 : 9986875, (double)(Math.round(this.x(var6)) - 2L), (double)(Math.round(this.y(var6)) - 4L), 3.0, 1.0);
               if (var24 != null) {
                  var24.run();
               }

               if (!GuardAftermath.bootBehindLeg() && !RearDetails.shinInFront(this.pose, this.dy)) {
                  break;
               }

               var14 = this.span(var7, var4);
               var16 = this.bone(var7, var4);
               Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 4.0, -1.0, 4.6, var14 * 0.42, 3.0, var14 + 2.0, -3.2, var14 + 2.0, -4.7, var14 * 0.4});
               Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-3.0, 0.0, 3.0, 0.0, 3.6, var14 * 0.42, 2.0, var14, -2.0, var14, -3.7, var14 * 0.4});
               Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-3.0, 0.0, 1.0, 1.0, 2.0, 4.0, -1.0, 3.0, -3.0, 6.0});
               Art.poly(var16, 2629689, new double[]{-3.0, 4.0, 2.0, 2.0, 3.0, 4.0, -2.0, 5.0});
               var11 = (this.armour ? 0.32 : 0.55) * var14;
               Art.poly(var16, 1445664, new double[]{-5.0, var11, 5.0, var11 - 1.0, 3.0, var14 + 2.0, -3.0, var14 + 2.0});
               Art.poly(var16, 3678506, new double[]{-4.0, var11 + 1.0, 4.0, var11, 2.0, var14, -2.0, var14});
               Art.poly(var16, 6701359, new double[]{-4.0, var11 + 1.0, 2.0, var11, -1.0, var11 + 4.0, -2.0, var14});
               var25 = var16;
               var10001 = var2 ? 6701359 : 9986875;
            }
         } else {
            if (var28) {
               break;
            }

            Runnable var23 = null;
            if (this.pose.runBoot) {
               var23 = HeelEdge.begin(this.g, this.image, this.x(var5), this.x(var6), this.dx);
            }

            Art.line(this.g, 1445664, 8.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
            Art.line(this.g, 3678506, 6.0, this.x(var5), this.y(var5) - 3.0, this.x(var6), this.y(var6) - 2.0);
            Art.line(this.g, 1445664, 2.0, this.x(var5), this.y(var5), this.x(var6), this.y(var6));
            Art.line(this.g, var2 ? 3678506 : 6701359, 2.0, this.x(var4), this.y(var4) - 1.0, this.x(var6), this.y(var6) - 4.0);
            var16 = this.layer(this.x(var4), this.y(var4) - 2.0);
            var16.scale(this.dx < 0.0 ? 1.0 : -1.0, 1.0);
            Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 3.0, -2.0, 3.0, 2.0, 1.0, 4.0, -4.0, 3.0});
            Art.poly(var16, 6701359, new double[]{-3.0, 0.0, 2.0, -1.0, 2.0, 2.0, -3.0, 2.0});
            Art.box(var16, var2 ? 8546647 : 9986875, -3.0, 0.0, 3.0, 1.0);
            var16.dispose();
            Art.box(this.g, var2 ? 11045232 : 9986875, (double)(Math.round(this.x(var6)) - 2L), (double)(Math.round(this.y(var6)) - 4L), 3.0, 1.0);
            if (var23 != null) {
               var23.run();
            }

            if (!GuardAftermath.bootBehindLeg() && !RearDetails.shinInFront(this.pose, this.dy)) {
               break;
            }

            var14 = this.span(var7, var4);
            var16 = this.bone(var7, var4);
            Art.poly(var16, 1445664, new double[]{-4.0, -1.0, 4.0, -1.0, 4.6, var14 * 0.42, 3.0, var14 + 2.0, -3.2, var14 + 2.0, -4.7, var14 * 0.4});
            Art.poly(var16, var2 ? 2629689 : 3552332, new double[]{-3.0, 0.0, 3.0, 0.0, 3.6, var14 * 0.42, 2.0, var14, -2.0, var14, -3.7, var14 * 0.4});
            Art.poly(var16, var2 ? 3552332 : 5527410, new double[]{-3.0, 0.0, 1.0, 1.0, 2.0, 4.0, -1.0, 3.0, -3.0, 6.0});
            Art.poly(var16, 2629689, new double[]{-3.0, 4.0, 2.0, 2.0, 3.0, 4.0, -2.0, 5.0});
            var11 = (this.armour ? 0.32 : 0.55) * var14;
            Art.poly(var16, 1445664, new double[]{-5.0, var11, 5.0, var11 - 1.0, 3.0, var14 + 2.0, -3.0, var14 + 2.0});
            Art.poly(var16, 3678506, new double[]{-4.0, var11 + 1.0, 4.0, var11, 2.0, var14, -2.0, var14});
            Art.poly(var16, 6701359, new double[]{-4.0, var11 + 1.0, 2.0, var11, -1.0, var11 + 4.0, -2.0, var14});
            var25 = var16;
            var10001 = var2 ? 6701359 : 9986875;
         }
      }
   }

   private void dressing(Graphics2D var1, double var2, double var4, boolean var6) {
      var1.translate(0.0, var2);
      Art.poly(var1, 1445664, new double[]{-var4 - 1.0, -3.0, var4 + 1.0, -5.0, var4 + 1.0, 3.0, -var4 - 1.0, 4.0});
      Art.poly(var1, 10191208, new double[]{-var4, -2.0, var4, -4.0, var4, 2.0, -var4, 3.0});
      Art.poly(var1, 15325103, new double[]{-var4, -2.0, var4 - 1.0, -4.0, var4 - 1.0, -2.0, -var4, 0.0});
      Art.poly(var1, 15325103, new double[]{-var4, 0.0, var4 - 2.0, 1.0, var4 - 2.0, 2.0, -var4, 2.0});
      if (var6) {
         Art.poly(var1, 7418412, new double[]{-2.0, -1.0, 0.0, -3.0, 2.0, -2.0, 1.0, 1.0, -1.0, 2.0});
         Art.box(var1, 3678506, -1.0, -1.0, 2.0, 1.0);
      }
   }

   private void torso() {
      FootmanPose.Point var1 = this.pose.chest.origin();
      FootmanPose.Point var2 = this.pose.waist.at(0.0, 0.0, 2.2);
      Graphics2D var3 = this.layer(this.x(var1), this.y(var1));
      double var4 = this.span(var1, var2);
      double var6 = this.depth(this.pose.chest.front());
      double var8 = Math.atan2(this.x(var1) - this.x(var2), this.y(var2) - this.y(var1));
      var3.rotate(var8);
      var3.scale((double)(this.lateral(this.pose.chest.front()) > 0.0 ? -1 : 1) * (0.69 + 0.31 * Math.abs(var6)), Math.max(0.72, var4 / 18.0));
      Art.poly(
         var3,
         1445664,
         new double[]{
            -9.0,
            -2.0,
            -5.0,
            -4.0,
            5.0,
            -4.0,
            11.0,
            0.0,
            12.0,
            7.0,
            9.0,
            16.0,
            11.0,
            26.0,
            4.0,
            28.0,
            0.0,
            25.0,
            -5.0,
            28.0,
            -11.0,
            26.0,
            -9.0,
            16.0,
            -12.0,
            6.0
         }
      );
      Art.poly(
         var3,
         1718379,
         new double[]{-9.0, 0.0, 0.0, -3.0, 9.0, -1.0, 10.0, 7.0, 7.0, 17.0, 10.0, 25.0, 5.0, 26.0, 0.0, 23.0, -5.0, 26.0, -10.0, 25.0, -7.0, 17.0, -10.0, 6.0}
      );
      Art.poly(var3, 2317482, new double[]{-8.0, 0.0, 3.0, -1.0, 7.0, 3.0, -2.0, 6.0, 2.0, 9.0, -4.0, 11.0, -7.0, 19.0, -10.0, 6.0});
      Art.poly(var3, 5280975, new double[]{-7.0, 0.0, 1.0, -2.0, -5.0, 4.0, -8.0, 3.0, -6.0, 7.0, -9.0, 6.0});
      Art.poly(var3, 1580347, new double[]{8.0, 4.0, 10.0, 8.0, 6.0, 17.0, 9.0, 25.0, 3.0, 24.0, 4.0, 21.0, -2.0, 16.0, 4.0, 15.0, 0.0, 13.0, 6.0, 11.0});
      Art.poly(var3, 2317482, new double[]{-7.0, 18.0, -2.0, 19.0, -6.0, 25.0, -10.0, 25.0});
      if (var6 > 0.0) {
         for (int var10 = 0; var10 < 4; var10++) {
            Art.box(var3, 1580347, -4.0, (double)(3 + var10 * 3), 5.0, 2.0);
            Art.box(var3, 8489633, -3.0, (double)(3 + var10 * 3), 1.6, 1.0);
         }
      }

      if (this.armour) {
         double var13 = this.lateral(this.pose.chest.front()) > 0.0 ? 1.0 : -1.0;
         var3.scale(var13 * (double)(var6 >= 0.0 ? 1 : -1), 1.0);
         Art.line(var3, 1580347, 1.0, -7.0, 5.0, -6.0, 14.0);
         Art.line(var3, 1580347, 1.0, 3.0, 4.0, 2.0, 15.0);
         Art.line(var3, 1445664, 4.0, 7.0, 0.0, -7.0, 17.0);
         Art.line(var3, 6701359, 2.0, 7.0, 0.0, -7.0, 17.0);
         Art.line(var3, 9986875, 1.0, 6.0, 1.0, -6.0, 16.0);
         Art.box(var3, 1445664, -2.0, 7.0, 5.0, 4.0);
         Art.box(var3, 8489633, -2.0, 7.0, 4.0, 3.0);
         Art.box(var3, 3552332, -1.0, 8.0, 2.0, 1.0);
         var3.scale(var13 * (double)(var6 >= 0.0 ? 1 : -1), 1.0);

         for (int var12 = 0; var12 < 3; var12++) {
            Art.line(var3, 1580347, 1.0, (double)(-7 + var12 * 6), 20.0, (double)(-8 + var12 * 6), 24.0);
         }
      }

      if (this.pose.wounds >= 2) {
         Art.poly(var3, 1580347, new double[]{-9.0, 9.0, -1.0, 13.0, 7.0, 7.0, 5.0, 12.0, 6.0, 17.0, -7.0, 16.0});
         Art.poly(var3, 1445664, new double[]{-7.0, 10.0, -1.0, 12.0, 5.0, 8.0, 3.0, 12.0, -3.0, 15.0});
         Art.line(var3, 7418412, 2.0, -6.0, 12.0, -2.0, 14.0);
         Art.line(var3, 10191208, 1.0, -2.0, 12.0, 5.0, 8.0);
         Art.poly(var3, 1445664, new double[]{-9.0, 24.0, -6.0, 21.0, -6.0, 27.0, -4.0, 24.0, -3.0, 27.0, -8.0, 28.0});
      }

      if (this.pose.wounds == 3) {
         Art.poly(var3, 3678506, new double[]{-8.0, 12.0, -3.0, 10.0, 3.0, 14.0, 1.0, 17.0, -6.0, 16.0});
         Art.line(var3, 7418412, 2.0, -6.0, 13.0, 0.0, 15.0);
         Art.poly(var3, 1580347, new double[]{1.0, 20.0, 7.0, 19.0, 9.0, 26.0, 6.0, 24.0, 4.0, 27.0});
         Art.line(var3, 10191208, 1.0, 3.0, 21.0, 6.0, 24.0);
      }

      Art.poly(var3, 1445664, new double[]{-10.0, 15.0, 9.0, 16.0, 10.0, 20.0, -1.0, 21.0, -10.0, 19.0});
      Art.poly(var3, 6701359, new double[]{-9.0, 16.0, 8.0, 17.0, 8.0, 19.0, -2.0, 20.0, -9.0, 18.0});
      if (var6 > 0.0) {
         Art.box(var3, 1445664, -5.0, 15.0, 7.0, 6.0);
         Art.box(var3, 8489633, -4.0, 16.0, 5.0, 4.0);
         Art.box(var3, 3678506, -3.0, 17.0, 3.0, 2.0);
         Art.box(var3, 12175062, -4.0, 16.0, 3.0, 1.0);
      }

      if (this.armour) {
         Art.poly(var3, 1445664, new double[]{-11.0, 0.0, -5.0, -4.0, 6.0, -4.0, 11.0, 0.0, -1.0, 8.0});
         Art.poly(var3, 3552332, new double[]{-10.0, 0.0, -4.0, -3.0, 5.0, -3.0, 9.0, 0.0, -1.0, 7.0});

         for (int var14 = 0; var14 < 3; var14++) {
            for (int var11 = -7 + var14 * 2; var11 < 8 - var14 * 2; var11 += 3) {
               Art.box(var3, var11 < 0 ? 8489633 : 5527410, (double)(var11 + var14 % 2), 1.0 + (double)var14 * 1.8, 1.65, 1.0);
            }
         }

         var3.scale(this.lateral(this.pose.chest.side()) * this.lateral(this.pose.chest.front()) > 0.0 ? -1.0 : 1.0, 1.0);
         Art.poly(var3, 1445664, new double[]{3.0, 17.0, 9.0, 16.0, 11.0, 21.0, 5.0, 24.0, 3.0, 22.0});
         Art.poly(var3, 6701359, new double[]{4.0, 18.0, 8.0, 17.0, 10.0, 21.0, 6.0, 23.0, 4.0, 21.0});
         Art.line(var3, 3678506, 1.0, 4.0, 20.0, 9.0, 19.0);
         Art.box(var3, 8489633, 6.0, 19.0, 1.0, 1.0);
      }

      var3.dispose();
   }

   private void neck() {
      FootmanPose.Point var1 = this.pose.chest.origin();
      FootmanPose.Point var2 = this.pose.head.origin();
      Art.line(this.g, 1445664, 10.0, this.x(var1), this.y(var1) - 1.0, this.x(var2), this.y(var2) - 3.0);
      Art.line(this.g, this.armour ? 3552332 : 10901312, 7.0, this.x(var1), this.y(var1) - 2.0, this.x(var2), this.y(var2) - 3.0);
      Graphics2D var3 = this.layer(this.x(var1), this.y(var1));
      Art.poly(var3, 1445664, new double[]{-8.0, -4.0, -2.0, -1.0, 7.0, -5.0, 6.0, 0.0, -2.0, 3.0, -7.0, 0.0});
      Art.poly(var3, 1718379, new double[]{-7.0, -3.0, -2.0, 0.0, 6.0, -4.0, 5.0, -1.0, -2.0, 2.0, -6.0, -1.0});
      Art.line(var3, 5280975, 1.0, -6.0, -2.0, -2.0, 0.0);
      Art.line(var3, 2317482, 1.0, -2.0, 0.0, 4.0, -3.0);
      var3.dispose();
   }

   private void head() {
      FootmanPose.Point var1 = this.pose.head.origin();
      double var2 = this.x(var1);
      double var4 = this.y(var1) + 7.0 * this.pose.fall;
      boolean var6 = this.dx > 0.01;
      boolean var7 = this.pose.fall > 0.64 || this.dy < -0.45;
      BufferedImage var8 = var7 ? FootmanParts.HAIR : (this.dy < 0.48 ? FootmanParts.SIDE : (this.dy < 0.92 ? FootmanParts.TURN : FootmanParts.FACE));
      RearDetails.stamp(this.g, var8, var2, var4 - 13.0, var6, this.dx, this.dy);
      if (this.pose.wounds >= 2 && !var7) {
         double var9 = var2 + (double)(var6 ? -1 : 1) * (this.dy < 0.92 ? 0.3 : 2.0);
         Art.line(this.g, 7418412, 1.5, var9, var4 - 5.0, var9 + (double)(var6 ? 2 : -2), var4 - 3.0);
      }

      if (this.armour) {
         FootmanParts.stamp(this.g, Math.abs(this.dx) > 0.6 ? FootmanParts.HELMET_SIDE : FootmanParts.HELMET, var2, var4 - 17.0, var6);
         if (this.pose.wounds == 3) {
            Art.line(this.g, 2629689, 2.0, var2 - 2.0, var4 - 14.0, var2 + 1.0, var4 - 10.0);
            Art.box(this.g, 12175062, var2 + 1.0, var4 - 13.0, 1.0, 2.0);
         }

         if (!var7) {
            int var11 = var6 ? -1 : 1;
            Art.line(this.g, 3678506, 1.0, var2 + (double)(var11 * 4), var4 - 8.0, var2 + (double)(var11 * 2), var4 - 2.0);
         }
      }
   }

   private void arm(FootmanPose.Arm var1, boolean var2) {
      boolean var3 = var1 == this.pose.right;
      FootmanPose.Point var4 = var1.hand();
      FootmanPose.Point var5 = var1.shoulder();
      FootmanPose.Point var6 = var1.elbow();
      if (this.full && this.pose.release == 0.0 && !var3 && this.depth(this.pose.shield.front()) <= -0.04) {
         this.shield();
      }

      double var7 = this.span(var5, var6);
      Graphics2D var9 = this.bone(var5, var6);
      Art.poly(var9, 1445664, new double[]{-5.0, -3.0, 5.0, -3.0, 5.0, 6.0, 3.0, var7 + 2.0, -4.0, var7 + 2.0, -5.0, var7 * 0.6});
      Art.poly(var9, var2 ? 1580347 : 1718379, new double[]{-4.0, -2.0, 4.0, -2.0, 4.0, 6.0, 2.0, var7, -3.0, var7, -4.0, var7 * 0.6});
      Art.poly(var9, var2 ? 1718379 : 2317482, new double[]{-4.0, 0.0, 3.0, 2.0, -3.0, var7 - 2.0});
      Art.poly(var9, 1445664, new double[]{-6.0, 0.0, -3.0, -4.0, 2.0, -4.0, 5.0, -1.0, 5.0, 4.0, 1.0, 7.0, -5.0, 5.0});
      Art.poly(var9, var2 ? 1718379 : 2317482, new double[]{-5.0, 0.0, -2.0, -3.0, 2.0, -3.0, 4.0, 0.0, 3.0, 4.0, 0.0, 5.0, -4.0, 4.0});
      Art.poly(var9, var2 ? 2317482 : 5280975, new double[]{-4.0, 1.0, -2.0, -2.0, 2.0, -2.0, -2.0, 1.0, -4.0, 4.0});
      Art.line(var9, 1580347, 1.0, -4.0, 3.0, 3.0, 1.0);
      Art.poly(var9, 1580347, new double[]{-4.0, var7 - 4.0, 3.0, var7 - 6.0, 3.0, var7 - 4.0, -1.0, var7 - 3.0, 3.0, var7 - 1.0, -4.0, var7 - 2.0});
      if (this.pose.wounds > 0) {
         if (!var3 && this.pose.wounds != 3) {
            Art.line(var9, 1445664, 2.0, -4.0, 3.0, 3.0, -1.0);
            Art.line(var9, 10191208, 1.0, -2.0, 3.0, 2.0, 1.0);
         } else {
            this.dressing(var9, Math.min(6.0, var7 * 0.48), 4.0, this.pose.wounds >= 2);
         }
      }

      var9.dispose();
      var7 = this.span(var6, var4);
      var9 = this.bone(var6, var4);
      Art.poly(var9, 1445664, new double[]{-4.0, -3.0, 3.0, -3.0, 5.0, 2.0, 3.0, var7 + 2.0, -3.0, var7 + 1.0, -5.0, 1.0});
      Art.poly(var9, 1718379, new double[]{-3.0, -2.0, 2.0, -2.0, 4.0, 2.0, 2.0, var7, -2.0, var7, -4.0, 1.0});
      Art.poly(var9, 2317482, new double[]{-4.0, 2.0, 1.0, 1.0, -1.0, 3.0, 2.0, 4.0, -2.0, var7 - 2.0});
      double var10 = this.armour ? var7 * 0.41 : var7 * 0.68;
      Art.poly(var9, 3678506, new double[]{-4.0, var10, 4.0, var10 - 2.0, 3.0, var7, -3.0, var7});
      Art.poly(var9, 6701359, new double[]{-4.0, var10, 0.0, var10 - 1.0, -2.0, var7, -3.0, var7});
      Art.line(var9, 9986875, 1.0, -3.0, var10, 3.0, var10 - 2.0);
      if (this.armour) {
         Art.line(var9, 1445664, 1.0, -3.0, var7 - 3.0, 2.0, var7 - 5.0);
         Art.box(var9, 8489633, 0.0, var7 - 4.0, 1.0, 1.0);
      }

      var9.dispose();
      if (this.full && this.pose.release == 0.0 && var3) {
         if (!RunCarry.bladeBehind(this.pose, this.dy)) {
            this.blade();
         }
      }

      if (this.armour) {
         RunCarry.glove(this.g, FootmanParts.GLOVE, this.x(var4), this.y(var4) - 3.0, !var3, this.pose, var1, this.dx, this.dy, this.groundPitch);
      } else {
         var9 = this.layer(this.x(var4), this.y(var4));
         Art.poly(var9, 1445664, new double[]{-4.0, -3.0, 2.0, -4.0, 4.0, -2.0, 3.0, 3.0, 0.0, 4.0, -4.0, 3.0});
         Art.poly(var9, 6701359, new double[]{-3.0, -2.0, 1.0, -3.0, 3.0, -1.0, 2.0, 2.0, -3.0, 2.0});
         Art.box(var9, 9986875, -2.0, -2.0, 3.0, 1.0);
         Art.box(var9, 3678506, -2.0, 0.0, 4.0, 2.0);
         var9.dispose();
      }

      if (!var3 && this.full && RunCarry.shieldFront(this.pose, this.dx, this.dy) && (!var2 || !RunCarry.shieldBeforeNear(this.pose, this.dx, this.dy))) {
         this.shield();
      }

      if (!var3 && this.full && this.pose.runBoot && !RunCarry.shieldFront(this.pose, this.dx, this.dy)) {
         this.rimShield = true;
         if (!ShieldRim.beforeArm(this.pose, this.dx, this.dy)) {
            this.shield();
         }

         this.rimShield = false;
      }
   }

   private void blade() {
      if (!GuardAftermath.hideCachedBodyBlade()) {
         FootmanPose.Point var1 = RunCarry.readableBlade(this.pose, this.dx, this.dy).origin();
         FootmanPose.Point var2 = RunCarry.readableBlade(this.pose, this.dx, this.dy).at(0.0, 0.0, 28.0);
         double var3 = RunCarry.bladePixels(Math.max(11.0, this.span(var1, var2)), this.pose, this.dy);
         Graphics2D var5 = this.bone(var1, var2);
         if (this.pose.slash > 0.0) {
            double var6 = 17.0 * this.pose.slash * -Math.signum(this.dx);
            Art.poly(var5, -2034382369, new double[]{0.0, var3 - 2.0, var6 * 0.54, var3 - 6.0, var6, var3 - 15.0, var6 * 0.44, var3 - 9.0, 0.0, var3 - 7.0});
         }

         Art.line(var5, 1445664, 5.0, 0.0, -7.0, 0.0, 6.0);
         Art.line(var5, 6701359, 3.0, 0.0, -7.0, 0.0, 6.0);
         Art.box(var5, 1445664, -3.0, -10.0, 6.0, 5.0);
         Art.box(var5, 8489633, -2.0, -9.0, 4.0, 3.0);
         Art.box(var5, 12175062, -2.0, -9.0, 2.0, 1.0);
         Art.poly(var5, 1445664, new double[]{-4.0, 5.0, 4.0, 5.0, 3.0, var3 * 0.75, 0.0, var3 + 1.0, -3.0, var3 * 0.75});
         Art.poly(var5, 8489633, new double[]{-3.0, 6.0, 3.0, 6.0, 2.0, var3 * 0.75, 0.0, var3 - 2.0, -2.0, var3 * 0.75});
         Art.poly(var5, 16184801, new double[]{-3.0, 8.0, 0.0, 10.0, 0.0, var3 - 2.0, -2.0, var3 * 0.75});
         Art.poly(var5, 5527410, new double[]{0.0, 6.0, 2.0, 6.0, 1.0, var3 * 0.55, 0.0, var3 * 0.76});
         Art.poly(var5, 12175062, new double[]{0.0, var3 * 0.53, 2.0, var3 * 0.4, 2.0, var3 * 0.56, 0.0, var3 * 0.69});
         Art.poly(var5, 1445664, new double[]{-10.0, 7.0, -9.0, 4.0, -3.0, 3.0, 3.0, 3.0, 9.0, 4.0, 10.0, 7.0, 4.0, 6.0, 0.0, 8.0, -4.0, 6.0});
         Art.poly(var5, 8489633, new double[]{-9.0, 6.0, -8.0, 5.0, 0.0, 4.0, 8.0, 5.0, 9.0, 6.0, 3.0, 5.0, 0.0, 7.0, -3.0, 5.0});
         Art.box(var5, 12175062, -2.0, 4.0, 3.0, 2.0);
         var5.dispose();
      }
   }

   private void shield() {
      FootmanPose.Joint var1 = this.pose.shield;
      double var2 = this.depth(var1.front());
      Graphics2D var4 = this.layer(this.x(var1.origin()), this.y(var1.origin()) + 4.0 - 6.0 * this.pose.release);
      var4.rotate(0.08 * this.pose.stride - 0.04 * this.pose.breath);
      var4.scale(0.21 + 0.79 * Math.abs(var2) * (1.0 - this.pose.release) + 0.75 * this.pose.release, 1.0 - 0.52 * this.pose.release);
      var4.rotate(-1.3 * this.pose.release);
      ShieldRim.polygon(var4, 1445664, new double[]{-13.0, -15.0, 13.0, -15.0, 12.0, 1.0, 9.0, 9.0, 0.0, 17.0, -9.0, 9.0, -12.0, 1.0}, this.rimShield);
      if (this.rimShield) {
         var4.dispose();
      } else {
         Art.poly(var4, 5527410, new double[]{-12.0, -14.0, 12.0, -14.0, 11.0, 1.0, 8.0, 8.0, 0.0, 15.0, -8.0, 8.0, -11.0, 1.0});
         Art.poly(var4, 12175062, new double[]{-12.0, -14.0, 10.0, -14.0, -10.0, -12.0, -11.0, 1.0});
         Art.poly(var4, 1445664, new double[]{-10.0, -12.0, 10.0, -12.0, 9.0, 1.0, 7.0, 7.0, 0.0, 13.0, -7.0, 7.0, -9.0, 1.0});
         if (!(var2 >= 0.0) && !(this.pose.release > 0.45)) {
            Art.poly(var4, 3678506, new double[]{-9.0, -11.0, 9.0, -11.0, 8.0, 1.0, 6.0, 6.0, 0.0, 12.0, -6.0, 6.0, -8.0, 1.0});
            Art.line(var4, 6701359, 2.0, -7.0, -9.0, 5.0, 4.0);
            Art.line(var4, 6701359, 2.0, 7.0, -9.0, -5.0, 4.0);
         } else {
            Art.poly(var4, 1718379, new double[]{-9.0, -11.0, 9.0, -11.0, 8.0, 1.0, 6.0, 6.0, 0.0, 12.0, -6.0, 6.0, -8.0, 1.0});
            Art.poly(var4, 2317482, new double[]{-9.0, -11.0, 1.0, -11.0, 0.0, 9.0, -6.0, 6.0, -8.0, 1.0});
            Art.poly(var4, 5280975, new double[]{-9.0, -11.0, 0.0, -11.0, -7.0, -9.0, -8.0, -4.0});
            Art.line(var4, 1718379, 1.0, -4.0, -10.0, -4.0, 6.0);
            Art.line(var4, 1580347, 1.0, 5.0, -10.0, 5.0, 5.0);
            Art.poly(var4, 12175062, new double[]{-8.0, -2.0, 0.0, -9.0, 8.0, -2.0, 8.0, 3.0, 0.0, -4.0, -8.0, 3.0});
            Art.poly(var4, 16184801, new double[]{-8.0, -2.0, 0.0, -9.0, 0.0, -5.0, -8.0, 2.0});
            Art.box(var4, 2317482, -7.0, 0.0, 2.0, 1.0);
            Art.box(var4, 1718379, 3.0, -4.0, 1.0, 2.0);
            Art.poly(var4, 1445664, new double[]{-4.0, 1.0, 0.0, -3.0, 4.0, 1.0, 0.0, 5.0});
            Art.poly(var4, 5527410, new double[]{-3.0, 1.0, 0.0, -2.0, 3.0, 1.0, 0.0, 4.0});
            Art.poly(var4, 8489633, new double[]{-3.0, 1.0, 0.0, -2.0, 0.0, 3.0});
            Art.box(var4, 16184801, -1.0, 0.0, 1.0, 1.0);
         }

         for (int var8 : new int[]{-1, 1}) {
            Art.box(var4, 12175062, (double)(var8 * 10 - 1), -9.0, 2.0, 2.0);
            Art.box(var4, 8489633, (double)(var8 * 8 - 1), 4.0, 2.0, 2.0);
         }

         if (this.pose.wounds > 0) {
            Art.poly(var4, 1445664, new double[]{-13.0, -12.0, -9.0, -11.0, -5.0, -6.0, -11.0, -9.0});
            Art.line(var4, 9986875, 1.0, -10.0, -10.0, -6.0, -6.0);
         }

         if (this.pose.wounds >= 2) {
            Art.line(var4, 1445664, 2.0, -8.0, 6.0, 7.0, -6.0);
            Art.line(var4, 10191208, 1.0, -8.0, 7.0, 4.0, -3.0);
            Art.poly(var4, 6701359, new double[]{-5.0, 4.0, -2.0, 0.0, 0.0, 2.0, -4.0, 6.0});
         }

         if (this.pose.wounds == 3) {
            Art.poly(var4, 1445664, new double[]{5.0, -15.0, 13.0, -15.0, 12.0, -7.0, 9.0, -10.0, 8.0, -9.0});
            Art.line(var4, 9986875, 2.0, 5.0, -14.0, 9.0, -9.0);
            Art.poly(var4, 1445664, new double[]{3.0, 0.0, 4.0, 5.0, 1.0, 7.0, 2.0, 14.0, -1.0, 10.0, 0.0, 6.0});
            Art.line(var4, 9986875, 1.0, 2.0, 4.0, 0.0, 9.0);
         }

         ShieldRim.paintBeforeArm(var4, this.pose, this.dx, this.dy);
         var4.dispose();
      }
   }

   private void sparks() {
      FootmanPose.Point var1 = this.pose.chest.at(-4.0, 3.0, -2.0);
      double var2 = 4.0 + 8.0 * (1.0 - this.pose.flash);

      for (int var4 = 0; var4 < 6; var4++) {
         double var5 = Math.PI * (double)var4 / 3.0 + 0.28;
         double var7 = this.x(var1) + var2 * Math.cos(var5);
         double var9 = this.y(var1) + var2 * Math.sin(var5);
         Art.line(this.g, 15837239, 2.0, var7, var9, var7 + 5.0 * this.pose.flash * Math.cos(var5), var9 + 5.0 * this.pose.flash * Math.sin(var5));
         Art.box(this.g, 16184801, var7, var9, 2.0, 2.0);
      }

      if (this.pose.flash > 0.72) {
         Art.poly(
            this.g,
            16771216,
            new double[]{
               this.x(var1) - 5.0,
               this.y(var1),
               this.x(var1) - 1.0,
               this.y(var1) - 1.0,
               this.x(var1),
               this.y(var1) - 8.0,
               this.x(var1) + 1.0,
               this.y(var1) - 1.0,
               this.x(var1) + 5.0,
               this.y(var1),
               this.x(var1) + 1.0,
               this.y(var1) + 1.0,
               this.x(var1),
               this.y(var1) + 8.0,
               this.x(var1) - 1.0,
               this.y(var1) + 1.0
            }
         );
      }
   }

   final BufferedImage aftermathShield() {
      this.shield();
      this.g.dispose();
      return this.image;
   }

   static enum Kit {
      DOUBLET,
      ARMOUR,
      FULL;
   }
}
