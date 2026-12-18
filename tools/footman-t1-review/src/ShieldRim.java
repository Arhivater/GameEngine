package GamePackage;
import java.awt.*;
import java.awt.geom.*;
final class ShieldRim {
 static boolean beforeArm(FootmanPose pose,double dx,double dy){
    // 08–11: the shield stands behind the visible pauldron in these rear projections.
    return pose.runBoot && (dy<-.90 || (dy<-.65 && dx>.65));
 }
 static void paintBeforeArm(Graphics2D g,FootmanPose pose,double dx,double dy) {
    if(beforeArm(pose,dx,dy))polygon(g,0x160f20,new double[]{-13,-15,13,-15,12,1,9,9,0,17,-9,9,-12,1},true);
 }
 static Area stroke(Shape shape,float width){
     return new Area(new BasicStroke(width,BasicStroke.CAP_BUTT,BasicStroke.JOIN_BEVEL).createStrokedShape(shape));
 }
 static void polygon(Graphics2D g,int color,double[] xy,boolean rim) {
   if(!rim){Art.poly(g,color,xy);return;}
   Path2D p=new Path2D.Double();p.moveTo(xy[0],xy[1]);
   for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
   p.closePath();
   var transform=g.getTransform();
   Shape projected=transform.createTransformedShape(p);
   Area silhouette=new Area(projected);
   Area innerRim=stroke(projected,2.6f);innerRim.intersect(silhouette);
   var copy=(Graphics2D)g.create();copy.setTransform(new AffineTransform());
   copy.setColor(new Color(color));copy.fill(innerRim);
   // Lit top and outward side use the original palette of the metal bands.
   boolean left=projected.getBounds2D().getCenterX()<102;
   Path2D lip=new Path2D.Double();
   for(int i=0;i<5;i++){
       int j=left?new int[]{1,0,6,5,4}[i]:i;
       if(i==0)lip.moveTo(xy[j*2],xy[j*2+1]);else lip.lineTo(xy[j*2],xy[j*2+1]);
   }
   Area steel=stroke(transform.createTransformedShape(lip),4.8f);
   steel.intersect(silhouette);
   steel.subtract(stroke(projected,2.0f));
   copy.setColor(new Color(0x69728a));copy.fill(steel);
   copy.dispose();
 }
}
