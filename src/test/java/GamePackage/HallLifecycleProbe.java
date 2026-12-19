package GamePackage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;

/** Renders the flagged building through the same live and ruin paths as the map. */
final class HallLifecycleProbe {
    private static final double INTRO_VIEW=2.5;
    private static final int CLOCK=20;
    private static final String[] STAGES={"Целая застава","Повреждение I","Повреждение II","Повреждение III"};

    private static Mission sample() {
        var m=HumanTierTest.start(80);
        m.nextWave=Mission.INTERVAL;
        check(m.keep.hallTier()==1 && m.keep.width()==6 && m.keep.height()==6,"Expected the 6×6 T1");
        return m;
    }

    private static void check(boolean ok,String message) {
        if(!ok) throw new AssertionError(message);
    }

    private static void advance(Mission m) {
        int now=m.tick;
        m.step();
        check(m.tick==now+1,"The preview simulation stopped at "+now);
    }

    private static void stage(Mission m,int n) {
        int target=m.keep.maxHealth()*(100-25*n-10)/100;
        check(m.keep.inflictDamage(m.keep.HitPoints-target),"Health stage killed the hall");
        check(Regalia.health(m.keep)==n && TownHall.collapseFrame(m.keep)==0,"Health stage "+n+" failed");
    }

    private static void destroy(Mission m) {
        check(!m.keep.inflictDamage(m.keep.HitPoints) && m.ruins!=null && TownHall.ringing(m.keep)==-1,
                "Death must stop the bell and spawn the ruin site");
    }

    private static BufferedImage render(Mission m,double heading,int phaseClock,String title,String subtitle,
                                        boolean closeBell,boolean detailRuin,boolean small) {
        var image=new BufferedImage(960,640,BufferedImage.TYPE_INT_RGB);
        var g=Art.brush(image);
        Art.grad(g,0x243039,0x192129,0,0,960,640);
        var scene=(Graphics2D)g.create();
        double scale=small?.52:detailRuin?1.19:closeBell?1.27:.77;
        double originY=small?433:detailRuin?318:closeBell?711:474;
        scene.translate(closeBell?513:480,originY);
        scene.scale(scale,scale);
        var contact=(Graphics2D)scene.create();
        Art.oval(contact,0x3c14151b,6,32,192,90);
        contact.dispose();
        var groundSite=m.keep;
        int half=new Camera(m).width(groundSite)/2;
        TownHall.courtyard(scene,half,heading,phaseClock,m.keep.alive()?Regalia.health(m.keep):3,groundSite);
        TownHall.placeOnCourtyard(scene,half);
        if(m.keep.alive()) TownHall.draw(scene,m.keep,heading,-1,phaseClock,SideColors.PLAYERS);
        else TownHall.site(scene,m,heading,TownHall.ruinFrame(m),SideColors.PLAYERS);
        scene.dispose();
        if(title!=null) {
            g.setColor(new Color(0x28333b));
            g.fillRoundRect(27,24,290,69,12,12);
            Art.title(g,title,172,54,23,Art.PAPER);
            Art.text(g,subtitle,172,77,13,Art.MUTE,true,false);
        }
        g.dispose();
        return image;
    }

    private static long fingerprint(BufferedImage image) {
        long signature=0xcbf29ce484222325L;
        for(int y=0;y<image.getHeight();y+=2) for(int x=0;x<image.getWidth();x+=2) {
            signature^=image.getRGB(x,y);
            signature*=0x100000001b3L;
        }
        return signature;
    }

    private static void write(Path path,BufferedImage image) throws Exception {
        Files.createDirectories(path.getParent());
        ImageIO.write(image,"png",path.toFile());
    }

    private static void smokeAlpha() {
        var image=new BufferedImage(320,220,BufferedImage.TYPE_INT_ARGB);
        for(int direction=0;direction<16;direction++) for(int tick=0;tick<64;tick+=4) {
            var g=Art.brush(image);
            g.setComposite(java.awt.AlphaComposite.Clear);
            g.fillRect(0,0,image.getWidth(),image.getHeight());
            g.setComposite(java.awt.AlphaComposite.SrcOver);
            g.translate(160,115);
            T1YardRuin.smoke(g,TownHall.Projection.at(direction),tick);
            g.dispose();
            int peak=0;
            for(int y=0;y<image.getHeight();y+=2) for(int x=0;x<image.getWidth();x+=2)
                peak=Math.max(peak,image.getRGB(x,y)>>>24);
            check(peak>=25 && peak<220,"Invisible or opaque ruin smoke at "+direction+"/"+tick);
        }
    }

    private static void qa(Path out) throws Exception {
        smokeAlpha();
        var m=sample();
        byte[] intact=SaveGame.encode(m);
        check(m.mobilization.call(m.keep) && TownHall.ringing(m.keep)==0,"Real mobilization failed");
        int start=m.tick;
        for(int k=0;k<16;k++) {
            double view=INTRO_VIEW+k;
            var poses=new HashSet<Long>();
            for(int t=0;t<4*Mission.SECOND;t+=5) {
                m.tick=start+t;
                poses.add(fingerprint(render(m,view,CLOCK,null,null,false,false,true)));
            }
            check(poses.size()>=4,"Bell didn't visibly move at angle "+k);
        }
        m.tick=start+4*Mission.SECOND;
        check(TownHall.ringing(m.keep)==-1,"Bell never settled");
        m=SaveGame.decode(intact);
        long[][] hashes=new long[4][16];
        for(int n=0;n<4;n++) {
            if(n!=0) stage(m,n);
            for(int t=0;t<Mission.SECOND;t++) advance(m);
            byte[] before=SaveGame.encode(m);
            for(int angle=0;angle<16;angle++) {
                double view=INTRO_VIEW+angle;
                var img=render(m,view,CLOCK,null,null,false,false,true);
                hashes[n][angle]=fingerprint(img);
                if(n>0) check(hashes[n][angle]!=hashes[n-1][angle],"No damage change at stage "+n+", angle "+angle);
                write(out.resolve("damage-"+n).resolve("%02d.png".formatted(angle)),img);
            }
            check(Arrays.equals(before,SaveGame.encode(m)),"Drawing mutated a live save");
        }
        // Freeze idle and the camera while the actual world clock advances.
        // On this frame the impact has ended, so only ongoing smoke can move.
        int severeTick=m.tick;
        var severeStill=render(m,4.7,CLOCK,null,null,false,false,false);
        m.tick+=13;
        check(fingerprint(severeStill)!=fingerprint(render(m,4.7,CLOCK,null,null,false,false,false)),
                "Severe damage has no moving smoke");
        m.tick=severeTick;
        destroy(m);
        int fallStart=m.tick;
        for(int angle=0;angle<16;angle++) {
            double view=INTRO_VIEW+angle;
            var phases=new HashSet<Long>();
            for(int f=0;f<16;f+=2) {
                m.tick=fallStart+2*f;
                var img=render(m,view,CLOCK,null,null,false,false,true);
                phases.add(fingerprint(img));
                write(out.resolve("fall-%02d".formatted(f)).resolve("%02d.png".formatted(angle)),img);
            }
            check(phases.size()>=5,"Collapse is not an animation at angle "+angle);
        }
        m.tick=fallStart+32;
        var saved=SaveGame.encode(m);
        var loaded=SaveGame.decode(saved);
        check(loaded.keep.destroyedAt==m.keep.destroyedAt && loaded.ruins!=null,"Ruin was not saved");
        for(int angle=0;angle<16;angle++) {
            double view=INTRO_VIEW+angle;
            var old=render(m,view,CLOCK,null,null,false,true,false);
            var newer=render(loaded,view,CLOCK,null,null,false,true,false);
            check(fingerprint(old)==fingerprint(newer),"Ruin changed on reload at "+angle);
            write(out.resolve("ruins").resolve("%02d.png".formatted(angle)),old);
        }
        long smolder=fingerprint(render(loaded,6.3,CLOCK,null,null,false,true,false));
        loaded.tick+=11; // Ruin pose still fully settled.
        check(smolder!=fingerprint(render(loaded,6.3,CLOCK,null,null,false,true,false)),
                "Settled ruin has no moving smoke");
        check(Arrays.equals(saved,SaveGame.encode(m)),"Drawing mutated the destroyed site");
        System.out.println("OK — mobilization/settle, three damage stages, eight collapse samples per angle and stable ruins after reload, all 16 angles");
    }

    private static void film(Path out) throws Exception {
        var m=sample();
        int i=0;
        for(int t=-8;t<4*Mission.SECOND+8;t++) {
            if(t==0) check(m.mobilization.call(m.keep),"Real mobilization blocked");
            double view=INTRO_VIEW+t*.030;
            String name=t<0?"Застава Т1":t<4*Mission.SECOND?"Мобилизация":"Колокол стихает";
            write(out.resolve("%03d.png".formatted(i++)),render(m,view,m.tick,name,
                    "Звонница · ход игры",true,false,false));
            if(t>=0) advance(m);
        }
        for(int n=1;n<=3;n++) {
            stage(m,n);
            for(int t=0;t<(n==3?43:23);t++) {
                double view=2.5+(n-1)*1.12+Math.min(t,23)*.04;
                write(out.resolve("%03d.png".formatted(i++)),render(m,view,m.tick,STAGES[n],
                        n==3 && t>=23?"Опоры звонницы и дым над кровлей":"Следы удара остаются на постройке",n==3 && t>=23,false,false));
                advance(m);
            }
        }
        destroy(m);
        for(int t=0;t<34;t++) {
            write(out.resolve("%03d.png".formatted(i++)),render(m,4.7+t*.048,m.tick,"Обрушение",
                    "Продолжение той же последовательности",false,false,false));
            advance(m);
        }
        for(int t=0;t<104;t++) {
            write(out.resolve("%03d.png".formatted(i++)),render(m,6.332+16*t/103.,m.tick,"Руины заставы",
                    "След зала, основания пристроек и звонницы",false,true,false));
            advance(m);
        }
        System.out.println("OK — "+i+" native simulation ticks at "+Mission.SECOND+" fps");
    }

    public static void main(String[] args) throws Exception {
        check(HallYard.ENABLED,"Set -Dtesil.experimentalHallYard=true");
        Path out=Path.of(args[0]);
        if(args.length>1 && args[1].equals("film")) film(out);
        else qa(out);
    }
}
