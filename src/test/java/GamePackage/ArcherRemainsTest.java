package GamePackage;

import java.awt.image.BufferedImage;
import java.util.Arrays;

import static GamePackage.ArcherPose.Action;
import static GamePackage.GamePrototype.Archer;

/** Tests the spatial archer through the real damage, save/load, and fog paths. */
final class ArcherRemainsTest {
    private static BufferedImage render(Mission m, Aftermath.Trace t, int direction, double fraction, SideColors colors) {
        m.cameraTurn = direction;
        var image = new BufferedImage(226,182,BufferedImage.TYPE_INT_ARGB);
        var graphics = Art.brush(image);
        graphics.translate(113,119);
        graphics.scale(1,Game.PITCH);
        graphics.translate(0,-19);
        graphics.rotate(direction*Math.PI/8);
        graphics.translate(-t.x()*60-30,-t.y()*60-30);
        m.aftermath.draw(graphics,m,0,colors,new Camera(m,fraction));
        graphics.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    private static void nonEmpty(BufferedImage image) {
        assert Arrays.stream(pixels(image)).anyMatch(p -> (p>>>24)!=0);
        assert !HumanAnimationTest.border(image) : "Archer clipped after falling";
    }

    private static double[] lengths(ArcherPose pose) {
        return new double[]{
                pose.left.shoulder().sub(pose.left.elbow()).length(),
                pose.left.elbow().sub(pose.left.hand()).length(),
                pose.right.shoulder().sub(pose.right.elbow()).length(),
                pose.right.elbow().sub(pose.right.hand()).length(),
                pose.leftLeg.hip().sub(pose.leftLeg.knee()).length(),
                pose.leftLeg.knee().sub(pose.leftLeg.ankle()).length(),
                pose.rightLeg.hip().sub(pose.rightLeg.knee()).length(),
                pose.rightLeg.knee().sub(pose.rightLeg.ankle()).length()
        };
    }

    private static void rig(ArcherPose live) {
        var baseline = lengths(live);
        for (int n=0;n<16;n++) {
            var fall = ArcherPose.fall(live,n/15.);
            var current = lengths(fall);
            for (int i=0;i<current.length;i++) {
                assert Math.abs(current[i]-baseline[i])<1e-8 : "limb grew or shrank in "+n;
            }
            if (n>0) {
                for (var point : new ArcherPose.Point[]{fall.left.hand(),fall.right.hand(),fall.left.elbow(),
                        fall.right.elbow(),fall.leftLeg.knee(),fall.rightLeg.knee(),fall.head}) {
                    assert point.up()>=-1e-8 : "arched into ground in "+n;
                }
            }
        }
        var released = ArcherPose.fall(live,ArcherRemains.RELEASE);
        var first = ArcherRemains.flight(released,ArcherRemains.RELEASE);
        assert first.grip().equals(released.left.hand()) && first.axis().equals(released.bowAxis);
        for (int phase=1;phase<32;phase++) {
            double progress = ArcherRemains.RELEASE+(1-ArcherRemains.RELEASE)*phase/31;
            var bow = ArcherRemains.flight(released,progress);
            assert Math.abs(bow.axis().length()-1)<1e-8 && Math.abs(bow.front().length()-1)<1e-8;
            assert Math.abs(bow.axis().dot(bow.front()))<1e-8 : "bow plane sheared";
        }
        assert ArcherRemains.flight(released,ArcherRemains.REST).equals(ArcherRemains.flight(released,1));
    }

    private static void bowStaysAboveGround() {
        for (Action action : Action.values()) {
            int samples = action==Action.SHOOT || action==Action.WALK ? 48 : 16;
            for (int i=0;i<samples;i++) {
                int paths = action==Action.WALK ? 2 : 1;
                for (int path=0;path<paths;path++) {
                    var live = new ArcherPose(action,i/(double)samples,action==Action.WALK ? Gait.distance(path*2):0,0,i);
                    var released = ArcherPose.fall(live,ArcherRemains.RELEASE);
                    for (int n=0;n<16;n++) {
                        double phase = n/15.;
                        if (phase<=ArcherRemains.RELEASE) {
                            var pose = ArcherPose.fall(live,phase);
                            double tip = pose.left.hand().up()-Math.abs(pose.bowAxis.up())*(24-.9*pose.tension)
                                    -pose.bowFront.up()*(6.7+1.75*pose.tension);
                            assert tip>=0 : "held bow went under ground";
                        } else {
                            var bow = ArcherRemains.flight(released,phase);
                            double tip = bow.grip().up()-Math.abs(bow.axis().up())*24-bow.front().up()*6.7;
                            assert tip>=0 : "released bow went under ground";
                        }
                    }
                }
            }
        }
    }

    private static void cycle() throws Exception {
        var m = AcceptanceTest.site();
        m.playerLivery=TeamLivery.VIOLET;
        var archer = m.add(Archer,26,39);
        archer.shownFacing=7;
        archer.start(GameEntity.Motion.ATTACK,30);
        archer.cadre=23;
        m.world.survey();
        assert m.world.seen(0,archer);
        var live = ArcherVisual.sample(archer,new Camera(m),SideColors.PLAYERS);
        assert live.action()==Action.SHOOT;
        assert !archer.inflictDamage(archer.HitPoints);
        assert archer.location.GroundLevel[archer.x][archer.y]==null;
        var trace = m.aftermath.items.getLast();
        assert ArcherRemains.isSnapshot(trace);
        var snapshot = ArcherRemains.decode(trace,m);
        assert snapshot.action()==Action.SHOOT && snapshot.sample()==live.frame();
        assert snapshot.heading()==archer.shownFacing;
        assert !Arrays.equals(pixels(render(m,trace,4,0,SideColors.PLAYERS)),
                pixels(render(m,trace,4,0,SideColors.WORLD))) : "remains ignore local livery";
        rig(snapshot.standing());
        int begin = m.tick;
        int body = m.rules.get(Scenario.Key.BODY)*Mission.SECOND;
        int ttl = body+m.rules.get(Scenario.Key.BONES)*Mission.SECOND;
        int[][] settled = new int[16][];
        for (int p=0;p<16;p++) {
            double sample = 12*(p+.15)/16;
            int age = (int)sample;
            m.tick=begin+age;
            for (int direction=0;direction<16;direction++) {
                var image = render(m,trace,direction,sample-age,SideColors.PLAYERS);
                nonEmpty(image);
                if (p==15) {
                    settled[direction]=pixels(image);
                }
            }
        }
        m.tick = begin+body-1;
        var bodyLoaded = MissionTest.resume(m);
        assert bodyLoaded.aftermath.items.getFirst().equals(trace);
        m.tick = begin+body;
        var bonesLoaded = MissionTest.resume(m);
        m.tick = begin+ttl-1;
        for (int d=0;d<16;d++) {
            var lateBody = pixels(render(bodyLoaded,trace,d,0,SideColors.PLAYERS));
            assert Arrays.equals(lateBody,settled[d]) : "Archer body drifted";
            var bones = render(bonesLoaded,trace,d,0,SideColors.PLAYERS);
            nonEmpty(bones);
            var bonePixels = pixels(bones);
            assert !Arrays.equals(bonePixels,lateBody) : "missing archer skeleton";
            assert Arrays.equals(bonePixels,pixels(render(m,trace,d,0,SideColors.PLAYERS))) : "Archer bones drifted";
        }
        m.tick = begin+ttl;
        m.aftermath.step(m);
        assert m.aftermath.items.isEmpty();
        assert Arrays.stream(pixels(render(m,trace,0,0,SideColors.PLAYERS))).allMatch(p -> p==0);
    }

    private static void legacy() throws Exception {
        var m = AcceptanceTest.site();
        var trace = new Aftermath.Trace(26,39,0,m.tick,77,Archer,0,1000,false);
        m.aftermath.add(trace);
        assert !ArcherRemains.isSnapshot(trace) && ArcherRemains.applies(trace);
        assert ArcherRemains.decode(trace,m).heading()==4;
        var loaded = MissionTest.resume(m);
        assert loaded.aftermath.items.getLast().equals(trace);
        nonEmpty(render(loaded,trace,0,0,SideColors.PLAYERS));
    }

    public static void main(String[] args) throws Exception {
        bowStaysAboveGround();
        cycle();
        legacy();
        System.out.println("OK — spatial Archer fall, detached bow, unchanged limb lengths, stable body/bones, legacy and v16 reload");
    }
}
