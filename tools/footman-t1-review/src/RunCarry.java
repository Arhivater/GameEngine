package GamePackage;
import GamePackage.FootmanPose.*;
import GamePackage.FootmanPose.Point;
import java.awt.*;
import java.awt.image.BufferedImage;
final class RunCarry {
    static Arm arm(Joint chest, int side, double phase) {
        double wave=Math.cos(phase-.38);
        Point shoulder=chest.at(side*7.45,0,.1);
        Point hand=side<0 ? chest.at(-10.0,6.65+.85*wave,-12.7-.60*wave)
                         : chest.at(5.65,6.25-.52*wave,-9.6+.32*wave);
        Point delta=shoulder.to(hand);
        double span=delta.length();
        Point axis=delta.scale(1/span);
        Point hint=chest.side().scale(side*(side<0?.24:.16)).add(chest.front().scale(-.44)).add(chest.up().scale(-.78));
        Point bend=hint.add(axis.scale(-axis.dot(hint))).unit();
        double upper=9.4, lower=8.9, base=(upper*upper-lower*lower+span*span)/(2*span);
        Point elbow=shoulder.add(axis.scale(base)).add(bend.scale(Math.sqrt(Math.max(0,upper*upper-base*base))));
        return new Arm(shoulder,elbow,hand);
    }
    static Joint sword(Arm grip,double phase) {
        double yaw=-.19-.045*Math.sin(phase),pitch=.80+.032*Math.cos(phase-.3);
        Point side=new Point(Math.cos(yaw),-Math.sin(yaw),0);
        Point along=new Point(Math.sin(yaw)*Math.cos(pitch),Math.cos(yaw)*Math.cos(pitch),Math.sin(pitch));
        return new Joint(grip.hand(),side,along.cross(side).scale(-1),along);
    }
    static Joint shield(Arm grip,double phase) {
        Point elbow=grip.elbow(),hand=grip.hand(),forearm=elbow.to(hand);
        double yaw=.64; // stable plate direction, between the camera angle boundaries
        Point centre=elbow.add(forearm.scale(.58)).move(0,0,2.1);
        return new Joint(centre,yaw).offset(0,2.0,0);
    }
    static boolean shieldFront(FootmanPose p,double dx,double dy) {
        return p.runBoot && p.shield.front().y()*dy-p.shield.front().x()*dx>-.04;
    }
    static boolean rearForearm(FootmanPose pose,double dy) {return pose.runBoot && dy<-.90;}
    private static double px(Point p,double dx,double dy){return 1.5*(68+p.x()*dy+p.y()*dx);}
    private static double py(Point p,double dx,double dy,double groundPitch){
        final double m=.24+(groundPitch-.24)*Math.clamp(1-p.z()/25,0,1);
        return 1.5*(84-p.z()+m*(p.y()*dy-p.x()*dx));
    }
    static void glove(Graphics2D g,BufferedImage glyph,double x,double y,boolean flip,
                      FootmanPose pose,Arm arm,double dx,double dy,double groundPitch){
        if(!pose.runBoot||arm!=pose.right){FootmanParts.stamp(g,glyph,x,y,flip);return;}
        var w=arm.hand();var e=arm.elbow();
        double len=px(w,dx,dy)-px(e,dx,dy),rise=py(w,dx,dy,groundPitch)-py(e,dx,dy,groundPitch);
        var hand=(Graphics2D)g.create();
        hand.translate(Math.round(px(w,dx,dy)),Math.round(py(w,dx,dy,groundPitch)));
        hand.rotate(Math.atan2(rise,len));
        Art.poly(hand,0x160f20,-3.3,-2.7,.9,-3.4,3.8,-1.7,3.8,1.8,1.4,3.1,-3.6,2.4);
        Art.poly(hand,0x38212a,-2.8,-1.7,1.4,-2.4,2.8,-1.6,2.8,1.5,.9,2.2,-2.7,1.5);
        Art.poly(hand,0x66412f,-2.7,-1.55,1.4,-2.1,2.35,-1.15,.85,.85,-2.2,.65);
        Art.box(hand,0x98633b,-1.35,-1.55,2.1,1.0);
        hand.dispose();
    }
    static boolean shieldBeforeNear(FootmanPose pose,double dx,double dy){
        return dx>=-.01 && dy>.22 && shieldFront(pose,dx,dy);
    }
    static Joint readableBlade(FootmanPose pose,double dx,double dy){
        Joint blade=pose.sword;
        if(!pose.runBoot || dy>=-.90 || dx<=-.53 || dx>=-.15)return blade;
        // Eight-facing pixel cleanup: keep the hilt fixed and the raised blade clear of the shoulder.
        double pitch=Math.asin(blade.up().z()), yaw=-.75;
        Point side=new Point(Math.cos(yaw),-Math.sin(yaw),0);
        Point along=new Point(Math.sin(yaw)*Math.cos(pitch),Math.cos(yaw)*Math.cos(pitch),Math.sin(pitch));
        return new Joint(blade.origin(),side,side.cross(along),along);
    }
    static double bladePixels(double projected,FootmanPose pose,double dy){
        if(!pose.runBoot || dy<.86)return projected;
        // An authored sprite correction for the three head-on facings only.
        // Leave the original centreline, hilt, guard, and true side length alone.
        return projected + Math.clamp((dy-.86)/.085,0,1)*Math.clamp(32.0-projected,0,10.0);
    }
    static boolean bladeBehind(FootmanPose p,double dy) {return p.runBoot && dy<-.38;}
}
