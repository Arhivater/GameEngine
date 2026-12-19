package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;

final class BowArtTest {
    private static void grips(boolean stock) {
        for (int d = 0; d < Animation.DIRECTIONS; d++) {
            double angle = d * Math.PI / 8;
            for (int frame = 0; frame < BowArt.SAMPLES; frame++) {
                var shot = new BowArt(Math.cos(angle), Math.sin(angle), frame, stock, Art.BLUE);
                assert shot.loaded == (frame >= (stock ? 11 : 10) && frame < BowArt.RELEASE);
                assert (shot.arrow != null) == (frame >= (stock ? 7 : 3) && frame < BowArt.RELEASE);
                if (shot.arrow != null) {
                    assert shot.arrow.equals(shot.loaded ? shot.nock : shot.fingers);
                    double length = stock ? BowArt.BOLT_LENGTH : BowArt.ARROW_LENGTH;
                    assert Math.abs(shot.arrow.distance(shot.tip)-length) < 1e-8;
                }
                if (shot.loaded && !stock || stock && frame <= 5) {
                    assert shot.fingers.equals(shot.nock);
                }
                if (stock && frame > 11 && frame <= 39) {
                    assert shot.grip.forward() - shot.fingers.forward() == 8;
                }
                for (int sign : new int[]{-1, 1}) {
                    var shoulder = new BowArt.Point(0, sign * 9, 30);
                    var hand = sign < 0 ? shot.grip : shot.fingers;
                    var elbow = BowArt.elbow(shoulder, hand, sign);
                    assert Math.abs(shoulder.distance(elbow) - 11) < 1e-8 : frame;
                    assert Math.abs(hand.distance(elbow) - 11) < 1e-8 : frame;
                }
            }
        }
    }

    // Use the same upright projection as the map pass, keeping the shooter at the origin.
    private static void projectile(java.awt.Graphics2D strip, Mission m, Camera camera, GameEntity actor,
                                   ArrowArt.Flight flight, int d, int f) {
        var image = new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(24-(flight.tipX()+flight.x())/2,24-(flight.tipY()+flight.y())/2);
        g.scale(1,Game.PITCH);
        g.translate(0,camera.unitRise(actor)-19);
        g.rotate(d*Math.PI/8);
        g.translate(-camera.unitX(actor),-camera.unitY(actor));
        var visible = ArrowArt.visible(m,camera,actor);
        assert visible != null && visible.behind() == flight.behind();
        ArrowArt.draw(g,camera,actor,visible);
        g.dispose();
        assert !HumanAnimationTest.border(image);
        boolean painted = false;
        for (int i = 20; i < 28; i++) {
            for (int j = 20; j < 28; j++) {
                painted |= image.getRGB(i,j) != 0;
            }
        }
        assert painted : actor.origin.id() + " projectile missing at " + d + "/" + f;
        int x = 48*(f-BowArt.RELEASE);
        Art.box(strip, (d+f)%2 == 0 ? 0x32424a : 0x403739, x,48*d,48,48);
        strip.drawImage(image,x,48*d,null);
    }

    private static void attack(GamePrototype type, GamePrototype victim) throws Exception {
        Mission m = AcceptanceTest.site();
        var actor = m.add(type,22,39);
        var target = m.spawn(victim,m.GameMap,m.enemy,26,39,0);
        m.world.survey();
        actor.opponent = target;
        actor.facing = actor.shownFacing = 0;
        actor.start(GameEntity.Motion.ATTACK, type.interval());
        var art = new Sprites();
        var sheet = new BufferedImage(136*48,108*16,BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        var arrows = new BufferedImage(48*(BowArt.IMPACT-BowArt.RELEASE),48*16,BufferedImage.TYPE_INT_RGB);
        var strip = Art.brush(arrows);
        int impact = actor.duration - actor.duration/2;
        int launch = type == Crossbow ? impact-5 : 8;
        for (int f = 0; f < 48; f++) {
            double tick = f < 16 ? f*launch/16. : f < 24 ? launch + (f-16)*(impact-launch)/8.
                    : impact + (f-24)*(actor.duration-impact)/24.;
            actor.cadre = actor.duration - (int)tick;
            double fraction = tick - (int)tick;
            double time = BowArt.time(actor,fraction);
            assert Math.abs(time-f) < 1e-8;
            for (int d = 0; d < 16; d++) {
                m.cameraTurn = d;
                var camera = new Camera(m,fraction);
                BufferedImage image = art.sprite(actor,0,camera);
                assert !HumanAnimationTest.border(image) : type.id() + " edge " + d + "/" + f;
                Art.box(g, (d+f)%2 == 0 ? 0x32424a : 0x403739, f*136,d*108,136,108);
                g.drawImage(image,f*136,d*108,null);
                var flight = ArrowArt.flight(actor,camera,time);
                assert (flight != null) == (f >= 16 && f < 24);
                if (flight != null) {
                    projectile(strip,m,camera,actor,flight,d,f);
                    assert Math.hypot(flight.tipX()-flight.x(),flight.tipY()-flight.y()) < 36;
                    var last = ArrowArt.flight(actor,camera,23.99999);
                    var a = camera.local(camera.unitX(actor),camera.unitY(actor));
                    var b = camera.local(camera.unitX(target),camera.unitY(target));
                    assert Math.abs(last.tipX() - (b.x-a.x)) < .01;
                    assert Math.abs(last.tipY() - ((b.y-a.y-(target.origin.air ? 54 : 0))*Game.PITCH-26)) < .01;
                }
            }
        }
        g.dispose();
        File dir = new File("build/mobile");
        dir.mkdirs();
        strip.dispose();
        ImageIO.write(arrows,"png",new File(dir,type.id()+"-"+victim.id()+"-FLIGHT.png"));
        ImageIO.write(sheet,"png",new File(dir,type.id()+"-SHOT.png"));
        actor.cadre = actor.duration;
        m.effects.clear();
        for (int tick = 1; tick <= impact; tick++) {
            actor.action(m);
            if (tick < impact) {
                assert target.HitPoints == target.maxHealth() && m.effects.isEmpty();
            }
        }
        assert !m.effects.isEmpty();
        assert ArrowArt.flight(actor,new Camera(m),BowArt.time(actor,0)) == null;
        System.out.println(type.id() + " vs " + victim.id() + " launch " + launch + " impact " + impact);
    }

    private static void lethalShot(GamePrototype type) {
        Mission m = AcceptanceTest.site();
        var actor = m.add(type,22,39);
        var target = m.spawn(Grunt,m.GameMap,m.enemy,26,39,0);
        target.HitPoints = 1;
        m.world.survey();
        // Keep the normal hit roll, including any misses.
        for (int attempt = 0; target.alive() && attempt < 8; attempt++) {
            actor.opponent = target;
            actor.start(GameEntity.Motion.ATTACK,type.interval());
            while (actor.cadre > actor.duration/2) actor.action(m);
        }
        assert !target.alive();
        assert m.aftermath.items.stream().anyMatch(Aftermath.Trace::strike);
        for (int d = 0; d < 16; d++) {
            m.cameraTurn = d;
            assert ArrowArt.visible(m,new Camera(m),actor) == null;
            var image = new BufferedImage(100,100,BufferedImage.TYPE_INT_ARGB);
            var g = Art.brush(image);
            g.translate(50,76);
            g.scale(1,Game.PITCH);
            g.translate(0,-16);
            g.rotate(d*Math.PI/8);
            g.translate(-target.centerX()*30,-target.centerY()*30);
            m.aftermath.draw(g,m,0);
            g.dispose();
            assert image.getRGB(50,50) != 0;
            // A second shaft used to extend 32 pixels back from the hit.
            for (int y = 0; y < 100; y++) {
                for (int x = 0; x < 100; x++) {
                    if (image.getRGB(x,y) != 0) assert Math.hypot(x-50,y-50) < 20;
                }
            }
        }
        System.out.println(type.id() + " lethal impact without duplicate shaft");
    }

    public static void main(String[] args) throws Exception {
        lethalShot(Archer);
        lethalShot(Crossbow);
        grips(true);
        grips(false);
        for (var type : new GamePrototype[]{Archer, Scout, Crossbow}) {
            attack(type, Grunt);
            attack(type, Flyer);
        }
    }
}
