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
    private static final String[] STAGES={"100% · целая застава","75% · сколы и трещины","50% · проломы в крыше","25% · пожар"};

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
        int target=m.keep.maxHealth()*(4-n)/4;
        // Show the exact threshold used by Regalia/BuildingDamage, not an
        // arbitrary point in each band. One HP above is the previous band.
        int old=m.keep.HitPoints;
        m.keep.HitPoints=target+1;
        check(Regalia.health(m.keep)==n-1,"Incorrect boundary before damage band "+n);
        m.keep.HitPoints=old;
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
            if(title.contains("%") || !m.keep.alive()) {
                int remaining=m.keep.alive()?4-Regalia.health(m.keep):0;
                for(int cell=0;cell<4;cell++) {
                    int x=28+cell*73;
                    Art.box(g,0x151d22,x,99,69,9);
                    if(cell<remaining) Art.box(g,remaining<=1?0xd46437:0xbba16d,x+1,100,67,7);
                }
            }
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

    private static int hearthPixels(BufferedImage image) {
        int count=0;
        for(int y=0;y<image.getHeight();y++) for(int x=0;x<image.getWidth();x++) {
            int color=image.getRGB(x,y)&0xffffff;
            if(color==0xff9823 || color==0xffec8b || color==0xe64619) count++;
        }
        return count;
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
            int fireViews=0;
            for(int angle=0;angle<16;angle++) {
                double view=INTRO_VIEW+angle;
                var img=render(m,view,CLOCK,null,null,false,false,true);
                hashes[n][angle]=fingerprint(img);
                int fire=hearthPixels(img);
                if(n<3) check(fire==0,"A higher HP band already shows fire at "+angle);
                else if(fire>=8) fireViews++;
                if(n>0) check(hashes[n][angle]!=hashes[n-1][angle],"No damage change at stage "+n+", angle "+angle);
                write(out.resolve("damage-"+n).resolve("%02d.png".formatted(angle)),img);
            }
            if(n==3) check(fireViews>=14,"Fire is unreadable from too many angles: "+fireViews+"/16");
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

    private static void film(Path out, boolean damageOnly) throws Exception {
        var m=sample();
        int i=0;
        if (!damageOnly) for(int t=-8;t<4*Mission.SECOND+8;t++) {
            if(t==0) check(m.mobilization.call(m.keep),"Real mobilization blocked");
            double view=INTRO_VIEW+t*.030;
            String name=t<0?"Застава Т1":t<4*Mission.SECOND?"Мобилизация":"Колокол стихает";
            write(out.resolve("%03d.png".formatted(i++)),render(m,view,m.tick,name,
                    "Звонница · ход игры",true,false,false));
            if(t>=0) advance(m);
        }
        for(int t=0;t<20;t++) {
            write(out.resolve("%03d.png".formatted(i++)),render(m,4.75,m.tick,STAGES[0],
                    "Застава до первого попадания",false,false,false));
            advance(m);
        }
        for(int n=1;n<=3;n++) {
            stage(m,n);
            for(int t=0;t<(n==3?44:32);t++) {
                double view=4.75; // Identical framing makes all three silhouettes directly comparable.
                write(out.resolve("%03d.png".formatted(i++)),render(m,view,m.tick,STAGES[n],
                        n==3 && t>=23?"Огонь в проломах крыши":"Та же постройка · следующее деление",false,false,false));
                advance(m);
            }
        }
        destroy(m);
        for(int t=0;t<34;t++) {
            write(out.resolve("%03d.png".formatted(i++)),render(m,4.75+t*.048,m.tick,"0% · обрушение",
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

    private static void ruinsFilm(Path out) throws Exception {
        var m=sample();
        for(int stage=1;stage<=3;stage++) {
            stage(m,stage);
            for(int t=0;t<Mission.SECOND;t++) advance(m);
        }
        int i=0;
        for(int t=0;t<16;t++) {
            write(out.resolve("%03d.png".formatted(i++)),render(m,4.75,m.tick,"Перед обвалом",
                    "Тот же вход, зал и пристройки",false,false,false));
            advance(m);
        }
        destroy(m);
        for(int t=0;t<34;t++) {
            write(out.resolve("%03d.png".formatted(i++)),render(m,4.75+t*.035,m.tick,"Обрушение",
                    "Следы помещений сохраняются",false,false,false));
            advance(m);
        }
        for(int t=0;t<160;t++) {
            double view=5.94+16*t/159.;
            write(out.resolve("%03d.png".formatted(i++)),render(m,view,m.tick,"Руины заставы Т1",
                    "Ступени, стены и основания",false,true,false));
            advance(m);
        }
        System.out.println("OK — "+i+" native simulation ticks at "+Mission.SECOND+" fps");
    }

    public static void main(String[] args) throws Exception {
        check(HallYard.ENABLED,"Set -Dtesil.experimentalHallYard=true");
        Path out=Path.of(args[0]);
        if(args.length>1 && args[1].equals("ruins")) ruinsFilm(out);
        else if(args.length>1 && (args[1].equals("film") || args[1].equals("damage")))
            film(out,args[1].equals("damage"));
        else qa(out);
    }
}
