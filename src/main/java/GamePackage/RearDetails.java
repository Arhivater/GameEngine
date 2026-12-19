package GamePackage;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
final class RearDetails {
 static final BufferedImage TURN=rearTurn();
 private static BufferedImage rearTurn() {
  // Preserve the original nape. The near temple and cheek shift toward the travel side;
  // the far ear is hidden by the head in a rear three-quarter view.
  var hair=FootmanParts.HAIR;
  var out=new BufferedImage(hair.getWidth(),hair.getHeight(),BufferedImage.TYPE_INT_ARGB);
  out.setRGB(0,0,out.getWidth(),out.getHeight(),hair.getRGB(0,0,out.getWidth(),out.getHeight(),null,0,out.getWidth()),0,out.getWidth());
  int skin=0xffcb6951, shaded=0xff98633b,brown=0xff66412f, dark=0xff38212a,ink=0xff160f20;
  out.setRGB(2,5,shaded);out.setRGB(3,5,brown);
  out.setRGB(2,6,skin);out.setRGB(3,6,shaded);out.setRGB(4,6,brown);
  out.setRGB(2,7,shaded);out.setRGB(3,7,skin);out.setRGB(4,7,brown);
  out.setRGB(2,8,ink);out.setRGB(3,8,shaded);out.setRGB(4,8,brown);
  out.setRGB(3,9,ink);out.setRGB(4,9,brown);
  out.setRGB(11,6,dark);out.setRGB(11,7,dark);
  return out;
 }
 static void stamp(Graphics2D g,BufferedImage glyph,double x,double y,boolean flip,double dx,double dy){
  if(glyph==FootmanParts.HAIR && dy<-.55 && Math.abs(dx)>.63 && Math.abs(dx)<.77)glyph=TURN;
  FootmanParts.stamp(g,glyph,x,y,flip);
 }
 static boolean shinInFront(FootmanPose pose,double dy){return pose.runBoot && dy<-.90;}
}
