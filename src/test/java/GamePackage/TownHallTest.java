package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Technology.Tech.*;
import static GamePackage.HumanTierTest.*;

class TownHallTest {
    private static final int MODEL_WIDTH=2*(TownHall.ART_HALF_WIDTH+2), MODEL_HEIGHT=440;
    private static BufferedImage render(Mission m, int angle) {
        m.cameraTurn = angle * Camera.QUARTER;
        var image = new BufferedImage(280, 380, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(image);
        Art.grad(g, 0x263346, 0x504434, 0, 0, 280, 380);
        g.translate(140-m.keep.centerX()*30, 265-m.keep.centerY()*30);
        Kingdom.house(g, m.keep, 31, new Camera(m));
        g.dispose();
        return image;
    }

    private static BufferedImage model(Mission m, double heading, int tick) {
        return model(m,heading,tick,-1);
    }

    private static BufferedImage model(Mission m, double heading, int tick, int phase) {
        var image = new BufferedImage(MODEL_WIDTH,MODEL_HEIGHT,BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(MODEL_WIDTH/2,290);
        if (m.keep.alive()) TownHall.draw(g,m.keep,heading,phase,tick);
        else TownHall.site(g,m,heading,tick);
        g.dispose();
        for (int x=0; x<MODEL_WIDTH; x++) assert (image.getRGB(x,0) | image.getRGB(x,MODEL_HEIGHT-1)) == 0 : heading+" x"+x+" top "+image.getRGB(x,0)+" bottom "+image.getRGB(x,MODEL_HEIGHT-1);
        for (int y=0; y<MODEL_HEIGHT; y++) assert (image.getRGB(0,y) | image.getRGB(MODEL_WIDTH-1,y)) == 0 : heading+" y"+y;
        return image;
    }

    static void anchoredCrest(Mission m) {
        var front = model(m,4,0);
        var back = model(m,12,0);
        assert color(front,0xff9a352d)>12 : "The donjon crest must appear on its front";
        assert color(back,0xff9a352d)==0 : "The donjon crest must not rotate toward the camera";
        assert color(front,0xff8c2635)>12 : "Front bastion banners";
        assert color(back,0xff8c2635)==0 : "Back view must not reveal front banners";
    }

    static void exteriorAnnexBanner(Mission m) {
        final int blueCloth=0xff18477f;
        var outside=model(m,8,0);
        var inside=model(m,0,0);
        assert color(outside,blueCloth)>30 : "The annex must show its banner from outside";
        assert color(inside,blueCloth)==0 : "The annex banner must not face the courtyard";
    }

    static void centeredDonjon(Mission m) {
        int visible=0;
        for (int step=0; step<64; step++) {
            double heading=step*.25;
            var frame=model(m,heading,0);
            int center=MODEL_WIDTH/2;
            boolean found=false;
            for (int y=32; y<=48; y++) {
                for (int x=center-19; x<=center+19; x++) {
                    int pixel=frame.getRGB(x,y);
                    if (Math.abs((pixel>>16&255)-248)<=3 && Math.abs((pixel>>8&255)-212)<=3
                            && Math.abs((pixel&255)-137)<=3 && (pixel>>>24)>160) {
                        assert Math.abs(x-center)<=2 : "The donjon axis shifted at "+heading+": "+x;
                        found=true;
                    }
                }
            }
            if (found) visible++;
        }
        assert visible>=54 : "The donjon finial should stay visible through the orbit: "+visible;
    }

    private static int color(BufferedImage image, int argb) {
        int found=0;
        for (int y=0; y<image.getHeight(); y++) {
            for (int x=0; x<image.getWidth(); x++) {
                if (image.getRGB(x,y)==argb) found++;
            }
        }
        return found;
    }

    static void belfryStructure(Mission m) {
        int visible=0, finials=0;
        boolean cottage=m.keep.hallTier()==1;
        for (int heading=0; heading<Animation.DIRECTIONS; heading++) {
            var frame=model(m,heading,0);
            if (color(frame,cottage ? 0xff291e18:0xff9c6a3d)>=3) visible++;
            if (!cottage) {
                // Check the actual rendered mast tip relative to the projected footing,
                // not just that each angle produces a different image.
                double a=Math.PI/2-heading*Math.PI/8;
                double x=MODEL_WIDTH/2-70*Math.cos(a)-67*Math.sin(a);
                double y=290-111-116+.46*(-67*Math.cos(a)+70*Math.sin(a));
                boolean found=false;
                for (int px=(int)Math.floor(x)-5; px<=(int)Math.ceil(x)+5; px++)
                    for (int py=0; py<150; py++) {
                        if (frame.getRGB(px,py)!=0xffffda73) continue;
                        assert Math.abs(py-y)<=7 : "Belfry mast moved relative to its footing at "+heading+": "+py+" vs "+y;
                        found=true;
                    }
                if (found) finials++;
            }
            // The outside face is never the only source of the visible palisade or crown.
            int rim=m.keep.hallTier()==1 ? 0xff9d5736:0xffd3be9c;
            assert color(frame,rim)>=3 : "Missing boundary on T"+m.keep.hallTier()+" heading "+heading;
        }
        assert visible>=2 : "The stage hatch is visible on T"+m.keep.hallTier()+": "+visible;
        assert cottage || finials>=8 : "The fixed belfry mast must be visible from several angles: "+finials;
    }

    static void courtyardApproach(Mission m) {
        double[] thresholds={71,85,71};
        double door=thresholds[m.keep.hallTier()-1];
        for (int i=0; i<64; i++) {
            double heading=i/4., angle=Math.PI/2-heading*Math.PI/8;
            double sin=Math.sin(angle), cos=Math.cos(angle);
            var image=new BufferedImage(600,380,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(image);
            g.translate(300,190);
            TownHall.courtyard(g,180,heading,0,0,m.keep);
            var model=(java.awt.Graphics2D)g.create();
            TownHall.placeOnCourtyard(model,180);
            var point=model.getTransform().transform(new java.awt.geom.Point2D.Double(
                    sin*door,40+.46*cos*door),null);
            model.dispose();
            g.dispose();
            assert Math.abs(point.getX()-(300+sin*door*1.48))<1e-8;
            assert Math.abs(point.getY()-(190+cos*door*1.48*Game.PITCH))<1e-8;
            // A real horizontal tread still lands on that centerline at the platform edge.
            int x=(int)Math.round(300+178.5*sin), y=(int)Math.round(190+178.5*cos*Game.PITCH);
            boolean tread=false;
            for (int dy=-2; dy<=2; dy++) for (int dx=-2; dx<=2; dx++)
                tread |= image.getRGB(x+dx,y+dy)==0xffa99a87;
            assert cos<=.3 || tread : "Detached stairs on T"+m.keep.hallTier()+" heading "+heading;
        }
    }

    static void rearRoofSurfaces(Mission m) {
        int tier=m.keep.hallTier();
        if (tier==2) {
            assert TownHall.annexClearOfHallRoof() : "The roof and annex must not intersect";
            assert TownHall.t2AnnexJoint(1,18,24) && TownHall.t2AnnexJoint(1,56,65);
            assert !TownHall.t2AnnexJoint(1,-10,19) && !TownHall.t2AnnexJoint(1,61,68);
            assert !TownHall.t2AnnexJoint(3,18,24);
        }
        for (int step=0; step<=16; step++) {
            double heading=10+step*.25;
            double a=Math.PI/2-heading*Math.PI/8;
            var frame=model(m,heading,0);
            int blue=0, copper=0;
            int center=MODEL_WIDTH/2;
            for (int y=140; y<274; y++) for (int x=center-70; x<center+70; x++) {
                int pixel=frame.getRGB(x,y);
                int r=pixel>>16&255,g=pixel>>8&255,b=pixel&255;
                if ((pixel>>>24)<180) continue;
                if (b>g+18 && g>r+15) blue++;
                if (r>g+38 && g>b+14 && y>=206 && y<265) copper++;
            }
            assert tier==1 ? copper>=100:blue>=150 : "Rear roof missing on T"+tier+" at "+heading;
        }
    }

    static void t2SingleEntrance(Mission m) {
        assert m.keep.hallTier()==2;
        for (int i=0; i<64; i++) {
            double heading=i/4.;
            var closed=model(m,heading,0,-1);
            var open=model(m,heading,0,1);
            if (i>=32 || i==0) {
                assert ContactSheet.hash(closed)==ContactSheet.hash(open)
                        : "The front gate shows from behind at "+heading;
            }
            if (i==16) {
                assert ContactSheet.hash(closed)!=ContactSheet.hash(open)
                        : "The main gate must still open";
                int roofing=0;
                for (int y=298; y<322; y++)
                    for (int x=MODEL_WIDTH/2-24; x<MODEL_WIDTH/2+24; x++)
                        if (closed.getRGB(x,y)==0xff305488) roofing++;
                assert roofing>120 : "Missing the blue roof over the front gate: "+roofing;
            }
            if (i==48) {
                for (int y=301; y<331; y++)
                    for (int x=MODEL_WIDTH/2-21; x<MODEL_WIDTH/2+21; x++)
                        assert closed.getRGB(x,y)!=0xff305488 : "Second canopy on the rear wall";
            }
        }
    }

    private static void idle(Mission m) {
        var directions = new java.util.ArrayList<HashSet<Integer>>();
        for (int i=0; i<Animation.POSES; i++) directions.add(new HashSet<>());
        for (int d=0; d<Animation.DIRECTIONS; d++) {
            var poses = new HashSet<Integer>();
            for (int i=0; i<Animation.POSES; i++) {
                int tick = i*3;
                assert TownHall.idleFrame(tick) == i;
                int hash = ContactSheet.hash(model(m,d,tick));
                assert directions.get(i).add(hash) : "angle " + d;
                assert poses.add(hash) : "idle " + d + "/" + i;
                if (i == 0) assert hash == ContactSheet.hash(model(m,d,3*Animation.POSES));
            }
        }
    }

    private static void bell(Mission m, BufferedImage sheet) throws Exception {
        belfryStructure(m);
        courtyardApproach(m);
        rearRoofSurfaces(m);
        m = SaveGame.decode(SaveGame.encode(m));
        assert TownHall.ringing(m.keep) == -1;
        destruction(SaveGame.decode(SaveGame.encode(m)));
        for (int stage=0; stage<4; stage++) {
            var sample = SaveGame.decode(SaveGame.encode(m));
            if (stage>0) {
                sample.keep.inflictDamage(sample.keep.maxHealth()*stage/4);
                assert Regalia.health(sample.keep) == stage;
                collapse(sample);
            }
            idle(sample);
            ringing(sample,stage == 0 ? sheet : null);
        }
    }

    private static void destruction(Mission m) {
        assert m.mobilization.call(m.keep);
        assert !m.keep.inflictDamage(m.keep.HitPoints);
        assert TownHall.ringing(m.keep)==-1;
        sequence(m,false);
        sequence(m,true);
    }

    private static void sequence(Mission m, boolean rebuild) {
        var poses = new java.util.ArrayList<HashSet<Integer>>();
        for (int d=0; d<Animation.DIRECTIONS; d++) poses.add(new HashSet<>());
        for (int i=0; i<Animation.POSES; i++) {
            if (rebuild) m.ruins.workTime=Math.max(1,Math.ceilDiv(i*Repair.duration(m),Animation.POSES));
            var directions = new HashSet<Integer>();
            for (int d=0; d<Animation.DIRECTIONS; d++) {
                int hash = ContactSheet.hash(model(m,d,i));
                assert directions.add(hash) : "angle " + d + "/" + i + " rebuild " + rebuild;
                assert poses.get(d).add(hash) : "phase " + d + "/" + i + " rebuild " + rebuild;
            }
        }
    }

    private static void collapse(Mission m) {
        int start = m.tick;
        for (int angle=0; angle<Animation.DIRECTIONS; angle++) {
            var poses = new HashSet<Integer>();
            for (int i=0; i<Animation.POSES; i++) {
                m.tick = start+Math.ceilDiv(i*Mission.SECOND,Animation.POSES);
                assert TownHall.collapseFrame(m.keep) == i;
                // Freeze idle and the looping damage effects to isolate the impact.
                assert poses.add(ContactSheet.hash(model(m,angle,31))) : "impact " + angle + "/" + i;
            }
        }
        m.tick = start+Mission.SECOND;
        assert TownHall.collapseFrame(m.keep) == -1;
    }

    private static void ringing(Mission m, BufferedImage sheet) throws Exception {
        assert m.mobilization.call(m.keep);
        int start = m.tick;
        var g = sheet == null ? null : sheet.createGraphics();
        var directions = new java.util.ArrayList<HashSet<Integer>>();
        for (int i=0; i<Animation.POSES; i++) directions.add(new HashSet<>());
        int animatedBearings=0;
        for (int a = 0; a < Animation.DIRECTIONS; a++) {
            var poses = new HashSet<Integer>();
            for (int index = 0; index < Animation.POSES; index++) {
                int f = Math.ceilDiv(index*Mission.SECOND, Animation.POSES);
                assert TownHall.bellFrame(f) == index;
                m.tick = start+f;
                assert TownHall.ringing(m.keep) == f;
                var frame = model(m,a,31);
                int hash = ContactSheet.hash(frame);
                assert directions.get(index).add(hash) : "bell angle " + a + "/" + index;
                poses.add(hash);
                if (g != null && a == 4)
                    g.drawImage(frame, index*MODEL_WIDTH, (m.technology.tier(m.TheHuman)-1)*MODEL_HEIGHT, null);
            }
            if (poses.size()>=8) animatedBearings++;
        }
        assert animatedBearings>=8 : "Too few bearings show the ringing bell: "+animatedBearings;
        if (g != null) g.dispose();
        m = SaveGame.decode(SaveGame.encode(m));
        assert TownHall.ringing(m.keep) == 19;
        assert !m.mobilization.call(m.keep);
        assert TownHall.ringing(m.keep) == 19;
        m.tick = start+4*Mission.SECOND;
        assert TownHall.ringing(m.keep) == -1;
    }

    private static void footprint(Mission m, int left, int top) {
        assert m.keep.x == left && m.keep.y == top;
        assert m.keep.width() == 6 && m.keep.height() == 6;
        for (int x = 0; x < m.GameMap.width; x++) {
            for (int y = 0; y < m.GameMap.height; y++) {
                boolean inside = x >= left && x < left+6 && y >= top && y < top+6;
                assert (m.GameMap.GroundLevel[x][y] == m.keep) == inside : x + "/" + y;
            }
        }
    }

    private static void transition(Mission m, Technology.Tech tech, BufferedImage sheet) throws Exception {
        int left = m.keep.x, top = m.keep.y;
        footprint(m,left,top);
        int row = m.technology.tier(m.TheHuman)-1;
        int original = ContactSheet.hash(render(m, 1));
        assert m.technology.start(m.TheHuman, m.keep, tech);
        var g = sheet.createGraphics();
        var poses = new java.util.ArrayList<HashSet<Integer>>();
        for (int d=0; d<Animation.DIRECTIONS; d++) poses.add(new HashSet<>());
        int phase = 0;
        for (int i = 0; i < tech.duration; i++) {
            // Sample from the first to the final construction tick with idle frozen.
            if (i == phase*(tech.duration-1)/(Animation.POSES-1)) {
                footprint(m,left,top);
                var directions = new HashSet<Integer>();
                for (int d=0; d<Animation.DIRECTIONS; d++) {
                    int hash = ContactSheet.hash(model(m,d,31));
                    assert directions.add(hash) : tech + " angle " + d + "/" + phase;
                    assert poses.get(d).add(hash) : tech + " progress " + d + "/" + phase;
                }
                phase++;
            }
            if (i%(tech.duration/5) == 0) g.drawImage(render(m,1), i/(tech.duration/5)*280, row*380, null);
            if (i == tech.duration/2) {
                var copy = SaveGame.decode(SaveGame.encode(m));
                footprint(copy,left,top);
                for (int a = 0; a < 4; a++)
                    assert ContactSheet.hash(render(copy,a)) == ContactSheet.hash(render(m,a));
                assert copy.technology.cancelUpgrade(copy.keep);
                footprint(copy,left,top);
                assert ContactSheet.hash(render(copy,1)) == original;
            }
            m.technology.step();
        }
        assert phase == Animation.POSES;
        footprint(m,left,top);
        assert !m.technology.upgrading(m.keep) && !m.technology.cancelUpgrade(m.keep);
        assert m.mobilization.count(m.keep,false)>0;
        g.drawImage(render(m,1), 5*280, row*380, null);
        g.dispose();
    }

    private static void lock() throws Exception {
        var m = start(80);
        m.select(m.keep);
        assert m.hire(Guard);
        m.step();
        int left = m.training, gold = m.TheHuman.Gold, wood = m.TheHuman.Wood;
        assert m.technology.start(m.TheHuman, m.keep, VOIVODESHIP);
        for (int i = 0; i < 10; i++) m.step();
        m = SaveGame.decode(SaveGame.encode(m));
        m.select(m.keep);
        assert m.training == left && !m.hire(Archer);
        assert !m.mobilization.call(m.keep) && !m.mobilization.recall(m.keep);
        assert TownHall.ringing(m.keep) == -1;
        assert !m.technology.start(m.TheHuman, m.keep, PROSPECTING);
        int x = m.rallyX, y = m.rallyY;
        m.issue(Mission.Command.RALLY,m.keep.exitX(),m.keep.exitY(),null,false);
        assert x == m.rallyX && y == m.rallyY;
        assert m.technology.cancelUpgrade(m.keep) && !m.technology.cancelUpgrade(m.keep);
        assert m.TheHuman.Gold == gold && m.TheHuman.Wood == wood;
        m.step();
        assert m.training == left-1 && m.hire(Archer);
        assert m.mobilization.call(m.keep);
    }

    public static void main(String[] args) throws Exception {
        lock();
        for (int size : new int[]{80,112,128}) {
            var match = start(size);
            int x = match.keep.x, y = match.keep.y;
            footprint(match,x,y);
            assert match.GameMap.free(match.keep.exitX(),match.keep.exitY());
            assert match.GameMap.free(match.keep.exitX()+1,match.keep.exitY());
            match.world.survey(); // The fixture just placed a field and barracks.
            var copy = MissionTest.resume(match);
            footprint(copy,x,y);
            copy.select(copy.keep);
            copy.rallyX = copy.keep.exitX();
            copy.rallyY = copy.keep.exitY();
            assert copy.hire(Guard);
            MissionTest.run(copy,copy.training);
            assert copy.queue.isEmpty();
            assert copy.GameMap.GroundLevel[copy.keep.exitX()][copy.keep.exitY()].origin == Guard;
        }
        var stages = new BufferedImage(1680,760,BufferedImage.TYPE_INT_RGB);
        var bells = new BufferedImage(Animation.POSES*MODEL_WIDTH,3*MODEL_HEIGHT,BufferedImage.TYPE_INT_RGB);
        var m = start(80);
        bell(m,bells);
        transition(m,VOIVODESHIP,stages);
        t2SingleEntrance(m);
        bell(m,bells);
        research(m,place(m,Shop),ENGINEERING);
        transition(m,FORTRESS,stages);
        anchoredCrest(m);
        exteriorAnnexBanner(m);
        centeredDonjon(m);
        bell(m,bells);
        ImageIO.write(stages,"png",new File("build/hall-upgrade.png"));
        ImageIO.write(bells,"png",new File("build/hall-bells.png"));
        System.out.println("OK • hall lock, refund, resume, construction, idle, bell, damage and destruction on T1–T3, 16 angles × 16 phases and reload");
    }
}
