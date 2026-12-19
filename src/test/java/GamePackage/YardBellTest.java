package GamePackage;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Real ability + renderer, not a harness that injects bell motion. */
final class YardBellTest {
    private static BufferedImage render(Mission m,double heading) {
        var image=new BufferedImage(960,640,BufferedImage.TYPE_INT_RGB);
        var g=Art.brush(image);
        Art.grad(g,0x243039,0x192129,0,0,960,640);
        g.translate(480,430);
        g.scale(.65,.65);
        int half=new Camera(m).width(m.keep)/2;
        TownHall.courtyard(g,half,heading,m.tick*3,Regalia.health(m.keep),m.keep);
        TownHall.placeOnCourtyard(g,half);
        TownHall.draw(g,m.keep,heading,-1,m.tick*3,SideColors.PLAYERS);
        g.dispose();
        return image;
    }

    private static boolean same(BufferedImage a,BufferedImage b) {
        for(int y=0;y<a.getHeight();y++)
            for(int x=0;x<a.getWidth();x++)
                if(a.getRGB(x,y)!=b.getRGB(x,y)) return false;
        return true;
    }

    private static int audiblePixels(BufferedImage ring,BufferedImage quiet,double heading) {
        var p=TownHall.Projection.at(heading);
        var tower=HallRooms.STAIRS;
        double center=480+.65*p.exactX(tower.u(),tower.v());
        int count=0;
        for(int y=110;y<350;y++) for(int x=0;x<ring.getWidth();x++) {
            double fromTower=Math.abs(x-center);
            if(fromTower<17 || fromTower>42) continue;
            int pixel=ring.getRGB(x,y), background=quiet.getRGB(x,y);
            int r=pixel>>16&255,g=pixel>>8&255,b=pixel&255;
            if(r>170 && g>116 && g-b>=47 && (background>>16&255)<100) count++;
        }
        return count;
    }

    public static void main(String[] args) throws Exception {
        var active=Trials.start(0,2);
        var passive=Trials.start(0,2);
        int start=active.tick;
        assert TownHall.ringing(active.keep)==-1;
        assert active.mobilization.call(active.keep) : "trial must have workers within the muster radius";
        assert active.keep.musterReady==start+Mobilization.COOLDOWN;
        double maxSwing=0,maxTravel=0;
        int strikes=0;
        for(int age=0;age<4*Mission.SECOND;age++) {
            active.tick=start+age;
            assert TownHall.ringing(active.keep)==age;
            var pose=YardBell.at(age);
            maxSwing=Math.max(maxSwing,Math.abs(pose.swing()));
            maxTravel=Math.max(maxTravel,Math.abs(pose.swing()-pose.tongue()));
            if(pose.strike()>.1) strikes++;
        }
        assert maxSwing>.35 && maxSwing<=.4;
        assert maxTravel>.30 && maxTravel<=.3701;
        assert strikes>=8;
        assert Math.abs(YardBell.at(1).swing())<.01 && Math.abs(YardBell.at(79).swing())<.01;
        assert YardBell.at(0).equals(YardBell.at(80));
        assert YardBell.at(22).spread()>YardBell.at(21).spread();
        assert YardBell.at(22).strike()<YardBell.at(21).strike();
        assert YardBell.at(72).strike()==0;
        int changed=0,leastAura=Integer.MAX_VALUE;
        Path out=args.length==0?null:Path.of(args[0]);
        if(out!=null) Files.createDirectories(out);
        for(int i=0;i<16;i++) {
            double heading=i;
            active.tick=passive.tick=start+21;
            var ring=render(active,heading);
            var quiet=render(passive,heading);
            if(!same(ring,quiet)) changed++;
            int visible=audiblePixels(ring,quiet,heading);
            assert visible>=32 : "Too little visible sound at "+heading+": "+visible;
            leastAura=Math.min(leastAura,visible);
            if(out!=null) ImageIO.write(ring,"png",out.resolve("%02d.png".formatted(i)).toFile());
            active.tick=passive.tick=start+4*Mission.SECOND;
            assert TownHall.ringing(active.keep)==-1;
            assert same(render(active,heading),render(passive,heading));
        }
        assert changed==16 : "no render difference on some camera directions: "+changed;
        System.out.println("OK — muster call, fixed four-second timeline, distinct body/clapper pose, 16 views, identical idle after settle, at least "+leastAura+" gold pixels outside tower");
    }
}
