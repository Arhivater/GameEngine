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
        for(int y=239;y<272;y++) for(int x=from;x<to;x++) {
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
            int apex=(int)Math.round(240+(-29*cos+18*sin)*.46-68-73);
            for (int wind=0;wind<Animation.POSES;wind++) {
                var image=model(mission,heading,-1,wind*3);
                boolean visible=false;
                for (int y=apex-37;y<apex+13;y++) for (int px=x-18;px<=x+18;px++) {
                    int c=image.getRGB(px,y);
                    int r=c>>16&255, g=c>>8&255, b=c&255;
                    // The saturated pennant must stay above the roof; the
                    // less saturated tiles are now blue for the player too.
                    if ((c>>>24)<180 || b-r<95 || b-g<45) continue;
                    assert y<apex+1 : "blue flag crosses the roof peak at "+heading+" / "+wind;
                    visible=true;
                }
                assert visible : "flag missing at "+heading+" / "+wind;
                assert !HumanAnimationTest.border(image) : "raised flag clipped at "+heading+" / "+wind;
            }
        }
    }

    private static void belfryOutline(Mission mission) {
        for (int angle=0;angle<64;angle++) {
            double heading=angle/4.;
            double radians=Math.PI/2-heading*Math.PI/8;
            double cos=Math.cos(radians), sin=Math.sin(radians);
            double x=-18*cos-29*sin;
            double eave=(-29*cos+18*sin)*.46-68-48;
            // Sample the central part of the most camera-facing fascia,
            // away from corner posts. The lower edge must remain legible.
            double side=Math.IEEEremainder(radians,Math.PI/2);
            double c=Math.cos(side), s=Math.sin(side);
            double x0=-27*c+27*s, x1=27*c+27*s;
            double y0=eave+(27*c+27*s)*.46;
            double y1=eave+(27*c-27*s)*.46;
            var image=new BufferedImage(600,680,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(image);
            g.translate(300,520);
            g.scale(3,3);
            TownHall.draw(g,mission.keep,heading,-1,0);
            g.dispose();
            int outlined=0;
            for (double t:new double[]{.3,.4,.5,.6,.7}) {
                int px=(int)Math.round(300+3*(x+x0+(x1-x0)*t));
                int py=(int)Math.round(520+3*(y0+(y1-y0)*t+3));
                for (int offset=-1;offset<=1;offset++) {
                    if ((image.getRGB(px,py+offset)&0xffffff)==Art.INK) { outlined++; break; }
                }
            }
            // The chimney masks part of the central strip at these two angles.
            int expected=angle==25 || angle==26 ? 2:4;
            assert outlined>=expected : "visible eave outline missing at "+heading+" ("+outlined+")";
        }
    }

    private static double fixtureX(double heading,double u,double v) {
        double a=Math.PI/2-heading*Math.PI/8;
        return u*Math.cos(a)+v*Math.sin(a);
    }

    private static BufferedImage detail(Mission mission,double heading,double x,double y) {
        var image=new BufferedImage(200,150,BufferedImage.TYPE_INT_ARGB);
        var g=Art.brush(image);
        g.translate(100-3*x,75-3*y);
        g.scale(3,3);
        TownHall.draw(g,mission.keep,heading,-1,0);
        g.dispose();
        return image;
    }

    private static void fixtureMotion(Mission mission, double u, double v,
                                      double halfPixel, double y) {
        // Compare the same camera just before/after an old whole-pixel
        // rounding threshold. Freeze wind so only the orbit can change.
        double left=4, right=4.2;
        for (int i=0;i<36;i++) {
            double mid=(left+right)*.5;
            if ((fixtureX(mid,u,v)<halfPixel)==(v<0)) left=mid;
            else right=mid;
        }
        double pivot=(left+right)*.5;
        int[] a=pixels(detail(mission,pivot-.00015,halfPixel,y));
        int[] b=pixels(detail(mission,pivot+.00015,halfPixel,y));
        int changed=0;
        for (int i=0;i<a.length;i++) if (a[i]!=b[i]) {
            int difference=Math.abs((a[i]>>>24)-(b[i]>>>24));
            for (int shift:new int[]{0,8,16}) difference+=Math.abs((a[i]>>shift&255)-(b[i]>>shift&255));
            if (difference>100) changed++;
        }
        assert changed<140 : "roof fixture jumped at "+pivot+" (strongly changed pixels: "+changed+")";
    }

    private static void staircaseRoofJoint(Mission mission) {
        // On this side the shaft's front face is exposed. Verify the seam at
        // the actual roof intersection, not the eave above the bell.
        for (double heading:new double[]{2.5,3,3.5,4}) {
            double a=Math.PI/2-heading*Math.PI/8;
            double c=Math.cos(a), s=Math.sin(a);
            double u=-25, v=-10;
            double pitch=-24-44*(1-Math.abs(u)/60.);
            var image=detail(mission,heading,c*u+s*v,pitch+.46*(c*v-s*u));
            int dark=0, trim=0;
            for (int y=63;y<76;y++) for (int x=91;x<109;x++) {
                int rgb=image.getRGB(x,y)&0xffffff;
                if (rgb==Art.INK) dark++;
                if (rgb==0xb47c50) trim++;
            }
            assert dark>=30 && trim>=2 : "stair-to-tile seam missing at "+heading+" ("+dark+", "+trim+")";
        }
    }

    private static void fenceCorners(Mission mission) {
        for (int angle=0;angle<64;angle++) {
            double heading=angle/4.;
            double radians=Math.PI/2-heading*Math.PI/8;
            double facing=Math.IEEEremainder(radians,Math.PI/2);
            double c=Math.cos(facing), s=Math.sin(facing);
            var image=model(mission,heading,-1);
            // Follow the near run to both corners. Sample the solid part of
            // the pickets, below the points but above the old horizontal rails.
            for (int sign:new int[]{-1,1}) for (double u:new double[]{64.5,65.5,66.5,68,70}) {
                int x=(int)Math.floor(205+sign*u*c+75*s);
                int y=(int)Math.floor(240+(75*c-sign*u*s)*.46+25);
                assert (image.getRGB(x,y)>>>24)>200 : "hole between corner and fence at "+heading+" / "+sign+" / "+u;
            }
        }
    }

    private static void cottageWindowBays(Mission mission) {
        for (int face=0;face<4;face++) {
            int half=(face&1)==0 ? 55:46;
            var inset=new BufferedImage(120,70,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(inset);
            g.translate(60,30);
            TownHall.cottageWindows(g,face,half,-24,0,0,TeamLivery.BLUE);
            g.dispose();
            var openings=new java.util.ArrayList<Integer>();
            int start=-1;
            for (int x=0;x<120;x++) {
                boolean frame=inset.getRGB(x,17)==0xff44332f;
                if (frame && start<0) start=x;
                if (!frame && start>=0) {
                    openings.add((start+x)/2-60);
                    start=-1;
                }
                if (x-60< -half+7 || x-60>=half-7 || face==0 && Math.abs(x-60)<=27) {
                    for (int y=0;y<70;y++) assert (inset.getRGB(x,y)>>>24)==0 : "window leaks into door/corner";
                }
            }
            var expected=switch (face) {
                case 0 -> java.util.List.of(-38,38);
                case 2 -> java.util.List.of(-23,23);
                default -> java.util.List.of(-25,0,25);
            };
            assert openings.equals(expected) : "invalid window bays on face "+face+": "+openings;
            int hinge=face==0 ? 6:7, reach=face==0 ? 10:12;
            for (int center:expected) for (int side:new int[]{-1,1}) {
                int painted=0;
                for (int u=hinge;u<reach;u++) for (int sy=20;sy<41;sy++) {
                    int rgb=inset.getRGB(60+center+side*u,sy);
                    int r=rgb>>16&255, green=rgb>>8&255, b=rgb&255;
                    if ((rgb>>>24)>200 && b>r+15 && green>r+12) painted++;
                }
                assert painted>12 : "open shutter missing on face "+face+" at "+center+" / "+side;
            }

            var front=model(mission,4+4*face,-1);
            // Confirm the same bays are lit in the assembled building.
            int y=(int)Math.floor(240+(face%2==0 ? 46:55)*.46-24+13+5);
            for (int center:expected) {
                int rgb=front.getRGB(205+center-3,y);
                assert (rgb>>16&255)>155 && (rgb>>8&255)>90 : "window hidden on face "+face+" at "+center;
            }
        }
    }

    private static void rearBannerRelief(Mission mission) {
        for (int angle:new int[]{0,8}) {
            int side=angle==0 ? -1:1;
            for (int wind=0;wind<Animation.POSES;wind++) {
                var image=model(mission,angle,-1,wind*3);
                int painted=0;
                for (int x=53;x<=62;x++) for (int y=201;y<=242;y++) {
                    int c=image.getRGB(205+side*x,y);
                    int r=c>>16&255,g=c>>8&255,b=c&255;
                    if ((c>>>24)>170 && b>g+15 && g>r+12) painted++;
                }
                assert painted>32 : "rear cloth flattened into wall at "+angle+" / "+wind;
            }
        }
        var a=model(mission,12,-1,0);
        var b=model(mission,12,-1,Animation.POSES*3/2);
        int changed=0;
        for (int x=193;x<=217;x++) for (int y=218;y<=271;y++) {
            if (a.getRGB(x,y)!=b.getRGB(x,y)) changed++;
        }
        assert changed>75 : "rear cloth has no wind motion";
    }

    private static void openChimneyMouth(Mission mission) {
        for (double heading:new double[]{0,3.8,4,8,8.33,12,15.67}) {
            double phase=Math.PI/2-heading*Math.PI/8;
            double x=fixtureX(heading,30,12);
            double y=-100+.46*(12*Math.cos(phase)-30*Math.sin(phase));
            var image=detail(mission,heading,x,y);
            int throat=0, rim=0;
            for (int py=59;py<=91;py++) for (int px=65;px<=135;px++) {
                int rgb=image.getRGB(px,py);
                if (rgb==0xff211c22) throat++;
                if (rgb==0xff9c7c64) rim++;
            }
            assert throat>25 && rim>50 : "chimney mouth closed at "+heading+" ("+throat+", "+rim+")";
        }
    }

    private static void bannerBracketOcclusion(Mission mission) {
        double[] headings={8.12,8.33,15.67};
        int[] from={215,215,250}, to={231,228,263};
        for (int i=0;i<headings.length;i++) {
            double heading=headings[i], theta=Math.PI/2-heading*Math.PI/8;
            var image=new BufferedImage(480,380,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(image);
            g.translate(240+250*Math.sin(theta),145+5*(40+50*Math.cos(theta)*.46));
            g.scale(5,5);
            TownHall.draw(g,mission.keep,heading,-1,0);
            g.dispose();
            int shingle=0;
            for (int x=from[i];x<to[i];x++) for (int y=160;y<172;y++) {
                int rgb=image.getRGB(x,y);
                assert rgb!=0xffcb9961 : "rear bracket painted over tiles at "+heading;
                if ((rgb>>>24)>200 && Math.max(rgb>>16&255,rgb&255)>(rgb>>8&255)+24) shingle++;
            }
            assert shingle>50 : "tested section of roof missing at "+heading;
        }
    }

    private static void roofCoversStairTrim(Mission mission) {
        double[] headings={10,10.25};
        int[][] points={{225,204,229,206,238,211},{208,203,216,208,225,212}};
        for (int i=0;i<headings.length;i++) {
            double heading=headings[i], a=Math.PI/2-heading*Math.PI/8;
            double x=-18*Math.cos(a)-29*Math.sin(a);
            double depth=(-29*Math.cos(a)+18*Math.sin(a))*.46;
            var image=new BufferedImage(480,380,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(image);
            g.translate(205-5*x,110+5*(73-depth));
            g.scale(5,5);
            TownHall.draw(g,mission.keep,heading,-1,0);
            g.dispose();
            // The near rake's bright edge must remain unbroken at the old
            // black overlap. staircaseRoofJoint separately requires the trim
            // where the near roof does not cover it.
            for (int k=0;k<points[i].length;k+=2) {
                int rgb=image.getRGB(points[i][k],points[i][k+1]);
                assert rgb==(0xff000000|Art.BRASS) : "stair outline obscures the rake at "+heading;
            }
            if (i==0) for (int[] point:new int[][]{{262,186},{277,197},{292,208}}) {
                int rgb=image.getRGB(point[0],point[1]);
                assert rgb==0xff895335 || rgb==0xff613a28 : "gap under the belfry deck";
            }
        }
    }

    private static int swatches(BufferedImage image,int rgb,int x0,int y0,int x1,int y1) {
        int count=0;
        for (int y=y0;y<y1;y++) for (int x=x0;x<x1;x++)
            if (image.getRGB(x,y)==(0xff000000|rgb)) count++;
        return count;
    }

    private static void entryRoofLivery(BufferedImage blue,BufferedImage red,BufferedImage neutral) {
        int tiles=0,turnedRed=0,turnedGrey=0,trim=0;
        for (int y=254;y<277;y++) for (int x=181;x<229;x++) {
            int before=blue.getRGB(x,y), after=red.getRGB(x,y), grey=neutral.getRGB(x,y);
            int b=before&255,g=before>>8&255,r=before>>16&255;
            if (b>r+22 && b>g+15) {
                tiles++;
                if ((after>>16&255)>(after&255)+25) turnedRed++;
                if (Math.abs((grey>>16&255)-(grey&255))<=2) turnedGrey++;
            }
            if (before==(0xff000000|Art.BRASS)) {
                assert before==after && before==grey : "door canopy's brass was recoloured";
                trim++;
            }
        }
        assert tiles>120 && trim>8;
        assert turnedRed>=tiles*.9 && turnedGrey>=tiles*.85 : "blue entry tiles did not follow owner";
        assert Arrays.equals(blue.getRGB(182,281,46,25,null,0,46),
                red.getRGB(182,281,46,25,null,0,46)) : "door timber or steps were recoloured";
    }

    private static void mainRoofLivery(BufferedImage blue,BufferedImage red,BufferedImage neutral) {
        int tiles=0,turnedRed=0,turnedGrey=0;
        for (int y=148;y<208;y++) for (int x=140;x<270;x++) {
            int before=blue.getRGB(x,y), after=red.getRGB(x,y), grey=neutral.getRGB(x,y);
            int b=before&255,g=before>>8&255,r=before>>16&255;
            if ((before>>>24)>200 && b>r+28 && b>g+18) {
                tiles++;
                if ((after>>16&255)>(after&255)+20) turnedRed++;
                if (Math.abs((grey>>16&255)-(grey&255))<=2) turnedGrey++;
            }
        }
        assert tiles>1200 && turnedRed>=tiles*.9 && turnedGrey>=tiles*.9 : "main roof did not follow owner";
        int gold=0;
        for (int y=151;y<173;y++) for (int x=213;x<235;x++) {
            int before=blue.getRGB(x,y);
            int r=before>>16&255,g=before>>8&255,b=before&255;
            if (r>180 && g>135 && g>b+62
                    && before==red.getRGB(x,y) && before==neutral.getRGB(x,y)) gold++;
        }
        assert gold>12;
        int bellTiles=0, bellRed=0, bellGrey=0;
        for (int y=118;y<134;y++) for (int x=207;x<240;x++) {
            int before=blue.getRGB(x,y), after=red.getRGB(x,y), grey=neutral.getRGB(x,y);
            int b=before&255,g=before>>8&255,r=before>>16&255;
            if ((before>>>24)>200 && b>r+28 && b>g+18) {
                bellTiles++;
                if ((after>>16&255)>(after&255)+20) bellRed++;
                if (Math.abs((grey>>16&255)-(grey&255))<=2) bellGrey++;
            }
        }
        assert bellTiles>120 && bellRed>=bellTiles*.9 && bellGrey>=bellTiles*.9 : "belfry roof did not follow owner";
    }

    private static void liveryFollowsOwner(Mission mission) {
        var hall=mission.keep;
        var owner=hall.owner;
        int tier=hall.capturedTier;
        hall.capturedTier=1;
        try {
            var blueFront=model(mission,4,-1);
            var blueRear=model(mission,12,-1);
            hall.owner=mission.enemy;
            var redFront=model(mission,4,-1);
            var redRear=model(mission,12,-1);
            // Change the owner on the same instance and draw the same tick
            // and direction, so a stale per-building cache would fail.
            assert swatches(blueRear,0x3f6474,153,242,257,280)>10;
            assert swatches(redRear,TeamLivery.RED.paint(0x3f6474),153,242,257,280)>10;
            assert swatches(redRear,0x3f6474,153,242,257,280)==0;
            assert swatches(blueFront,Art.BLUE,197,210,213,234)>10
                    || swatches(blueFront,Kingdom.AZURE,197,210,213,234)>10;
            assert swatches(redFront,TeamLivery.RED.paint(Kingdom.AZURE),197,210,213,234)>10;
            assert swatches(blueRear,0x233d61,193,215,217,270)
                    !=swatches(redRear,0x233d61,193,215,217,270)
                    || !Arrays.equals(blueRear.getRGB(193,215,24,55,null,0,24),redRear.getRGB(193,215,24,55,null,0,24));
            assert !Arrays.equals(blueRear.getRGB(217,60,48,68,null,0,48),redRear.getRGB(217,60,48,68,null,0,48));

            hall.owner=mission.nature;
            var neutralFront=model(mission,4,-1);
            entryRoofLivery(blueFront,redFront,neutralFront);
            mainRoofLivery(blueRear,redRear,model(mission,12,-1));
            var neutral=model(mission,12,-1);
            assert swatches(neutral,TeamLivery.NEUTRAL.paint(0x3f6474),153,242,257,280)>10;
            hall.owner=owner;
            assert Arrays.equals(pixels(model(mission,4,-1)),pixels(blueFront));
            assert Arrays.equals(pixels(model(mission,12,-1)),pixels(blueRear));
        } finally {
            hall.owner=owner;
            hall.capturedTier=tier;
        }
    }

    private static void liverySetupAndSave() throws Exception {
        var mission=new Mission();
        for (var option:TeamLivery.CHOICES) {
            mission.playerLivery=option;
            var loaded=SaveGame.decode(SaveGame.encode(mission));
            assert loaded.playerLivery==option : "player colour was lost in the save";
            assert TeamLivery.forOwner(loaded,loaded.TheHuman)==option;
            assert TeamLivery.forOwner(loaded,loaded.enemy)!=option : "opponent shares player colour";
            assert TeamLivery.forOwner(loaded,loaded.nature)==TeamLivery.NEUTRAL;
        }
        mission.playerLivery=TeamLivery.VIOLET;
        assert mission.restart().playerLivery==TeamLivery.VIOLET;
        byte[] current=SaveGame.encode(mission);
        byte[] v15=Arrays.copyOf(current,current.length-Integer.BYTES);
        var legacy=java.nio.ByteBuffer.wrap(v15);
        legacy.putInt(4,15);
        var crc=new java.util.zip.CRC32();
        crc.update(v15,0,v15.length-Long.BYTES);
        legacy.putLong(v15.length-Long.BYTES,crc.getValue());
        Path dir=Files.createTempDirectory("tesil-livery-test");
        try {
            var saves=new SaveGame(dir);
            Files.write(saves.v15,v15);
            assert saves.load().playerLivery==TeamLivery.BLUE;
            saves.save(mission);
            assert saves.load().playerLivery==TeamLivery.VIOLET;
            assert Arrays.equals(v15,Files.readAllBytes(saves.v15)) : "older slot was overwritten";
        } finally {
            try (var files=Files.list(dir)) {
                for (Path entry:files.toList()) Files.delete(entry);
            }
            Files.delete(dir);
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

        liveryFollowsOwner(mission);
        liverySetupAndSave();
        openChimneyMouth(mission);
        bannerBracketOcclusion(mission);
        rearBannerRelief(mission);
        cottageWindowBays(mission);
        fenceCorners(mission);
        fixtureMotion(mission,0,55,-.5,32);
        fixtureMotion(mission,71,71,70.5,59);
        fixtureMotion(mission,-18,-29,-17.5,-117);
        fixtureMotion(mission,30,12,29.5,-91);
        roofCoversStairTrim(mission);
        staircaseRoofJoint(mission);
        belfryOutline(mission);
        belfryRoof(mission);
        if(args.length>0) preview(mission,Path.of(args[0]));
        System.out.println("T1: inspected 64 quarter-directions; door opens from the front only; canopy and belfry outlines stay visible; flag clears the roof.");
    }
}
