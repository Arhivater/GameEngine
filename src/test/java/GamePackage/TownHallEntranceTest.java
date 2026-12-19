package GamePackage;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

final class TownHallEntranceTest {
    private static BufferedImage model(Mission mission,double heading,int phase) {
        return model(mission,heading,phase,0);
    }

    private static BufferedImage model(Mission mission,double heading,int phase,int clock) {
        var image=new BufferedImage(410,350,BufferedImage.TYPE_INT_ARGB);
        var graphics=Art.brush(image);
        graphics.translate(205,240);
        TownHall.draw(graphics,mission.keep,heading,phase,clock);
        graphics.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    private static int sideCanopy(BufferedImage image,boolean right) {
        int count=0;
        int from=right?240:120, to=right?290:170;
        for(int y=215;y<271;y++) for(int x=from;x<to;x++) {
            int pixel=image.getRGB(x,y);
            int r=pixel>>16&255, g=pixel>>8&255, b=pixel&255;
            if ((pixel>>>24)>200 && b>g+18 && g>r+12) count++;
        }
        return count;
    }

    private static void belfryRoof(Mission mission) {
        for (int angle=0;angle<64;angle++) {
            double heading=angle/4.;
            double radians=Math.PI/2-heading*Math.PI/8;
            double cos=Math.cos(radians), sin=Math.sin(radians);
            int x=205+(int)Math.round(-18*cos-29*sin);
            int apex=240+(int)(Math.round(-29*cos+18*sin)*.46)-68-73;
            for (int wind=0;wind<Animation.POSES;wind++) {
                var image=model(mission,heading,-1,wind*3);
                boolean visible=false;
                for (int y=apex-37;y<apex+13;y++) for (int px=x-18;px<=x+18;px++) {
                    int c=image.getRGB(px,y);
                    int r=c>>16&255, g=c>>8&255, b=c&255;
                    if ((c>>>24)<180 || b<=g+17 || g<=r+12) continue;
                    assert y<apex+1 : "blue flag crosses the roof peak at "+heading+" / "+wind;
                    visible=true;
                }
                assert visible : "flag missing at "+heading+" / "+wind;
                assert !HumanAnimationTest.border(image) : "raised flag clipped at "+heading+" / "+wind;
            }
        }
    }

    private static void preview(Mission mission,Path folder) throws Exception {
        Files.createDirectories(folder);
        for (int tick=0;tick<124;tick++) {
            double heading=tick<96 ? tick/6.0 : 4;
            int phase=tick<96 || tick>118 ? -1 : tick<103 || tick>112 ? 0 : 1;
            var image=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);
            var g=Art.brush(image);
            g.setColor(new Color(0x26323b));
            g.fillRect(0,0,image.getWidth(),image.getHeight());
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif",Font.BOLD,22));
            g.drawString("Застава Т1 · объёмный вход",30,38);
            g.setFont(new Font("SansSerif",Font.PLAIN,16));
            g.drawString(tick<96 ? "Плавный оборот" : "Створки на петлях",30,63);
            var frame=model(mission,heading,phase);
            double zoom=tick<96?1.54:1.9;
            int w=(int)(410*zoom),h=(int)(350*zoom);
            g.drawImage(frame,(800-w)/2,tick<96?67:6,w,h,null);
            g.dispose();
            ImageIO.write(image,"png",folder.resolve(String.format("%03d.png",tick)).toFile());
        }
    }

    public static void main(String[] args) throws Exception {
        var mission=new Mission();
        assert mission.keep.hallTier()==1;
        int verbatimRear=0;
        for(int i=0;i<64;i++){
            double heading=i/4.;
            var closed=model(mission,heading,-1);
            var open=model(mission,heading,1);
            boolean same=Arrays.equals(pixels(closed),pixels(open));
            if (i>=32 || i==0) {
                assert same : "door opens on rear " + heading;
                verbatimRear++;
            }
            if (i>=6 && i<=26) assert !same : "front door invisible " + heading;
            assert !HumanAnimationTest.border(closed) && !HumanAnimationTest.border(open);
        }
        assert verbatimRear==33;
        for (double offset:new double[]{.5,.625,.75,.875}) {
            assert sideCanopy(model(mission,8+offset,-1),false)>6 : "left canopy popped at "+offset;
            assert sideCanopy(model(mission,16-offset,-1),true)>6 : "right canopy popped at "+offset;
        }
        assert sideCanopy(model(mission,12,-1),true)==0 && sideCanopy(model(mission,12,-1),false)==0;

        belfryRoof(mission);
        if(args.length>0) preview(mission,Path.of(args[0]));
        System.out.println("T1: inspected 64 quarter-directions; door opens from the front only; canopy stays visible on both side angles.");
    }
}
