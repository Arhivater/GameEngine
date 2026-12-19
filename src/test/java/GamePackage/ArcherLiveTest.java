package GamePackage;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.ArcherPose.Action;
import static GamePackage.ArcherPose.ARM;
import static GamePackage.ArcherPose.LEG;
import static GamePackage.GamePrototype.*;

final class ArcherLiveTest {
    private static void length(ArcherPose.Point a,ArcherPose.Point b,double expected) {
        assert Math.abs(a.sub(b).length()-expected)<1e-8 : a+" "+b;
    }

    private static void anatomy(ArcherPose pose) {
        for(var leg:new ArcherPose.Leg[]{pose.leftLeg,pose.rightLeg}) {
            length(leg.hip(),leg.knee(),LEG);
            length(leg.knee(),leg.ankle(),LEG);
        }
        for(var arm:new ArcherPose.Arm[]{pose.left,pose.right}) {
            length(arm.shoulder(),arm.elbow(),ARM);
            length(arm.elbow(),arm.hand(),ARM);
        }
        if(pose.stringNock!=null) {
            assert pose.stringNock.equals(pose.right.hand());
            assert pose.arrow.equals(pose.stringNock);
        }
    }

    private static void matrix() throws Exception {
        Path output=Path.of("build/archer-live");
        Files.createDirectories(output);
        for(Action action:Action.values()) {
            int samples=action==Action.WALK ? Animation.WALK_SAMPLES:action==Action.SHOOT ? BowArt.SAMPLES:Animation.POSES;
            var sheet=new BufferedImage(Animation.POSES*136,Animation.DIRECTIONS*108,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(sheet);
            for(int d=0;d<Animation.DIRECTIONS;d++) {
                var poses=new HashSet<Integer>();
                for(int f=0;f<samples;f++) {
                    var pose=new ArcherPose(action,f/(double)samples,60,0,f);
                    anatomy(pose);
                    var frame=new ArcherArt(d,pose,TeamLivery.BLUE).render(ArcherArt.Stage.EQUIPPED);
                    assert !HumanAnimationTest.border(frame) : action+" "+d+"/"+f;
                    poses.add(ContactSheet.hash(frame));
                    if(f%(samples/Animation.POSES)==0) g.drawImage(frame,(f*Animation.POSES/samples)*136,d*108,null);
                }
                assert poses.size()>=Animation.POSES-1 : action+" "+d+" only "+poses.size();
            }
            g.dispose();
            ImageIO.write(sheet,"png",output.resolve(action+".png").toFile());
        }
    }

    private static void projectile() {
        Mission m=AcceptanceTest.site();
        var archer=m.add(Archer,22,39);
        var target=m.spawn(Grunt,m.GameMap,m.enemy,26,39,0);
        archer.opponent=target;
        archer.start(GameEntity.Motion.ATTACK,archer.origin.interval());
        for(int d=0;d<Animation.DIRECTIONS;d++) {
            archer.shownFacing=d;
            var camera=new Camera(m);
            var source=ArcherVisual.launch(archer,camera);
            var flight=ArrowArt.flight(archer,camera,BowArt.RELEASE);
            assert flight!=null;
            assert Math.hypot(source.base().getX()-flight.x(),source.base().getY()-flight.y())<1.e-7 : d;
            assert Math.hypot(source.tip().getX()-flight.tipX(),source.tip().getY()-flight.tipY())<1.e-7 : d;
            assert flight.behind()==source.behind();
        }
    }

    public static void main(String[] args) throws Exception {
        matrix();
        projectile();
        System.out.println("OK • human Archer live rig: 16 headings, anatomy, clips, nocking and exact projectile handoff");
    }
}
