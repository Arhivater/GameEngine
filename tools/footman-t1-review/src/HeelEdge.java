package GamePackage;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
final class HeelEdge {
    static Runnable begin(Graphics2D g, BufferedImage image, double heelX, double toeX, double facingX) {
        double side=Math.abs(facingX);
        if(side<.60 || Math.abs(toeX-heelX)<4) return null;
        double cap=1.65 + Math.clamp((1-side)/.40,0,1)*2.65;
        boolean right=toeX>heelX;
        double cut=right?heelX-cap:heelX+cap;
        // The clip's device-pixel edge is rounded by Java2D; select its first kept column.
        int x=(int)Math.floor(cut+.5) - (right?0:1);
        int height=image.getHeight();
        int[] before=image.getRGB(x,0,1,height,null,0,1);
        Shape old=g.getClip();
        if(right)g.clip(new Rectangle2D.Double(cut,-10,400,240));
        else g.clip(new Rectangle2D.Double(-20,-10,cut+20,240));
        return ()->{
            g.setClip(old);
            for(int y=0;y<height;y++) {
                int pixel=image.getRGB(x,y);
                // Only recolor existing pixels deposited by this boot; no added coverage.
                if(pixel!=before[y] && (pixel>>>24)!=0)image.setRGB(x,y,(pixel & 0xFF000000)|0x160F20);
            }
        };
    }
}
