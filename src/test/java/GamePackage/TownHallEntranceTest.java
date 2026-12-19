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
        var image=new BufferedImage(410,350,BufferedImage.TYPE_INT_ARGB);
        var graphics=Art.brush(image);
        graphics.translate(205,240);
        TownHall.draw(graphics,mission.keep,heading,phase,0);
        graphics.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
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
        if(args.length>0) preview(mission,Path.of(args[0]));
        System.out.println("T1: inspected 64 quarter-directions; door opens from the front only and keeps its complete silhouette.");
    }
}
