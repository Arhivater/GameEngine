package GamePackage;

import java.awt.image.BufferedImage;
import java.util.Arrays;

import static GamePackage.GamePrototype.Guard;

final class GuardRemainsTest {
    private static BufferedImage render(Mission m, Aftermath.Trace t, int direction, double fraction) {
        m.cameraTurn = direction;
        var image = new BufferedImage(232,176,BufferedImage.TYPE_INT_ARGB);
        var graphics = Art.brush(image);
        graphics.translate(116,108);
        graphics.scale(1,Game.PITCH);
        graphics.translate(0,-16);
        graphics.rotate(direction*Math.PI/8);
        graphics.translate(-t.x()*60-30,-t.y()*60-30);
        m.aftermath.draw(graphics,m,0,SideColors.PLAYERS,new Camera(m,fraction));
        graphics.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    private static void nonEmpty(BufferedImage image) {
        assert Arrays.stream(pixels(image)).anyMatch(p -> (p>>>24)!=0);
        assert !HumanAnimationTest.border(image) : "Guard clipped in the remains stage";
    }

    private static void rig() {
        var planted = GuardAftermath.bladePose(GuardAftermath.CONTACT_FRAME);
        assert Math.abs(planted.tip().z())<1e-8 : "planted sword must reach soil";
        for (int n=0;n<16;n++) {
            double frame = n;
            var blade = GuardAftermath.bladePose(frame);
            if (frame>=GuardAftermath.CONTACT_FRAME) {
                assert blade.hilt().to(planted.hilt()).length()<1e-8 &&
                        blade.tip().to(planted.tip()).length()<1e-8 &&
                        blade.pommel().to(planted.pommel()).length()<1e-8 : "sword moved after contact";
            } else {
                assert blade.hilt().to(GuardAftermath.deathPose(n).right.hand()).length()<1e-8;
                assert blade.tip().z()>0 : "tip crossed the soil early";
            }
        }
        for (int d=0;d<16;d++) {
            int frame = GuardAftermath.SHIELD_CONTACT_FRAME;
            assert GuardAftermath.groundShield(d,frame-1)==null;
            var shield = GuardAftermath.groundShield(d,frame);
            assert shield!=null && Arrays.stream(pixels(shield)).anyMatch(p -> (p>>>24)!=0);
            for (int n=frame;n<16;n++) {
                assert GuardAftermath.groundShield(d,n)==shield : "shield changed after contact";
            }
        }
        int release = (int)GuardAftermath.CONTACT_FRAME;
        var start = GuardAftermath.deathPose(release);
        for (boolean left : new boolean[]{true,false}) {
            var held = left ? start.left : start.right;
            double upper = held.shoulder().to(held.elbow()).length();
            double lower = held.elbow().to(held.hand()).length();
            for (int n=release;n<16;n++) {
                var arm = GuardFallArms.at(GuardAftermath.deathPose(n),n,left);
                assert Math.abs(arm.shoulder().to(arm.elbow()).length()-upper)<1e-8;
                assert Math.abs(arm.elbow().to(arm.hand()).length()-lower)<1e-8;
                assert arm.elbow().z()>=1 && arm.hand().z()>=1;
                var pose = GuardAftermath.deathPose(n);
                var foot = GuardAftermath.fallBoot(left ? pose.leftLeg : pose.rightLeg,n);
                assert foot.front().y()>.90 && foot.at(0,4.6,0).z()>=0 : "boot reversed or buried";
            }
        }
    }

    private static Aftermath.Trace capture(Mission m, GameEntity guard) {
        m.world.survey();
        assert m.world.seen(0,guard);
        assert !guard.inflictDamage(guard.HitPoints);
        assert !guard.owner.PlayerEntity.contains(guard) && guard.location.GroundLevel[guard.x][guard.y]==null;
        var trace = m.aftermath.items.getLast();
        assert GuardAftermath.isSnapshot(trace) && trace.dy()==GuardAftermath.CARRY;
        return trace;
    }

    private static void lifecycle() throws Exception {
        var m = AcceptanceTest.site();
        var guard = m.add(Guard,26,39);
        guard.facing=guard.shownFacing=0;
        var trace = capture(m,guard);
        int start = m.tick;
        int body = m.rules.get(Scenario.Key.BODY)*Mission.SECOND;
        int ttl = body+m.rules.get(Scenario.Key.BONES)*Mission.SECOND;
        int[][] settled = new int[16][];
        int[][] skeleton = new int[16][];
        for (int age=0;age<=16;age++) {
            m.tick = start+age;
            for (int d=0;d<16;d++) {
                var image = render(m,trace,d,0);
                nonEmpty(image);
                if (age==16) {
                    settled[d] = pixels(image);
                }
            }
        }
        m.tick = start+body-1;
        var restoredBody = MissionTest.resume(m);
        assert restoredBody.aftermath.items.getFirst().equals(trace);
        m.tick = start+body;
        var restoredBones = MissionTest.resume(m);
        assert restoredBones.aftermath.items.getFirst().equals(trace);
        m.tick = start+ttl-1;
        for (int d=0;d<16;d++) {
            assert Arrays.equals(pixels(render(restoredBody,trace,d,0)),settled[d]) : "settled body drift";
            var bones = render(restoredBones,trace,d,0);
            nonEmpty(bones);
            skeleton[d] = pixels(bones);
            assert !Arrays.equals(skeleton[d],settled[d]) : "missing skeleton stage";
            assert Arrays.equals(skeleton[d],pixels(render(m,trace,d,0))) : "skeleton drift";
        }
        m.tick = start+ttl;
        m.aftermath.step(m);
        assert m.aftermath.items.isEmpty() : "death timers changed";
        assert Arrays.stream(pixels(render(m,trace,0,0))).allMatch(p -> p==0);
    }

    private static void motionAndLegacy() throws Exception {
        var m = AcceptanceTest.site();
        var guard = m.add(Guard,26,39);
        m.begin(guard,new Mission.Order(Mission.Command.MOVE,25,40,null));
        for (int i=0;i<5 && !Gait.moving(guard);i++) {
            m.step();
        }
        assert Gait.moving(guard);
        int facing = GameEntity.direction(Map.dx[guard.movedir],Map.dy[guard.movedir]);
        int gap = Math.abs(new Camera(m).unitX(guard)-(guard.x*60+30));
        assert gap!=0;
        m.cameraTurn = 5;
        var moving = capture(m,guard);
        assert GuardAftermath.worldFacing(moving)==facing && GuardAftermath.groundOffset(moving)==gap;

        var old = new Aftermath.Trace(26,39,0,m.tick,guard.id,Guard,0,1000,false);
        var review = new Aftermath.Trace(26,39,0,m.tick,guard.id,Guard,4,GuardAftermath.CARRY,false);
        assert !GuardAftermath.isSnapshot(old) && GuardAftermath.usesGuardArt(old);
        assert GuardAftermath.isSnapshot(review) && GuardAftermath.usesGuardArt(review);
        assert GuardAftermath.worldFacing(old)==GuardAftermath.worldFacing(review);
        m.aftermath.items.clear();
        m.aftermath.add(old);
        var restored = MissionTest.resume(m);
        assert restored.aftermath.items.getFirst().equals(old);
        var expected = pixels(render(restored,old,3,0));
        m.aftermath.items.clear();
        m.aftermath.add(review);
        assert Arrays.equals(expected,pixels(render(m,review,3,0))) : "legacy bearing or art differs";
    }

    public static void main(String[] args) throws Exception {
        rig();
        lifecycle();
        motionAndLegacy();
        System.out.println("OK — golden Guard fall in 16 views, fixed sword/shield, true death, old traces and v16 reload");
    }
}
