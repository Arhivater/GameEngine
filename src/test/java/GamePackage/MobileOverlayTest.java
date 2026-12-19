package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

// Overlays can extend beyond the normal clip, particularly on the first frame after impact.
final class MobileOverlayTest {
    private static int[] gesture(GameEntity e, int variant) {
        int[] ticks = new int[Animation.POSES];
        for (int tick = 1; tick < 100 * Mission.SECOND; tick++) {
            var pose = IdleAct.pose(e,tick);
            if (pose.gesture() == variant && pose.stage() < ticks.length) {
                ticks[pose.stage()] = tick;
            }
        }
        for (int tick : ticks) {
            assert tick > 0;
        }
        return ticks;
    }

    private static void review(GameEntity e, int gesture, int finish) throws Exception {
        Mission m = e.location.world.m;
        var art = new Sprites();
        e.start(finish > 0 ? ATTACK : IDLE, finish > 0 ? e.origin.interval() : 0);
        e.quietSince = 0;
        e.hurtUntil = gesture == 0 && finish == 0 ? 8 : 0;
        e.shownFacing = e.facing = 0;
        int[] ticks = gesture > 0 ? gesture(e,gesture) : null;
        String suffix = gesture > 0 ? "gesture-" + gesture : finish > 0 ? "finish-" + finish : "hurt";
        String name = e.origin.id() + "-" + suffix;
        int h = e.origin == Rider ? 128 : 108;
        var sheet = new BufferedImage(136*16,16*h,BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        m.aftermath.items.clear();
        if (finish > 0) {
            m.aftermath.add(new Aftermath.Trace(e.x+1,e.y,0,0,e.id*5+finish-1,e.origin,1,0,true));
        }
        for (int i = 0; i < Animation.POSES; i++) {
            m.tick = ticks == null ? i : ticks[i];
            if (finish > 0) {
                e.cadre = Math.max(1,e.duration/2-i);
            }
            for (int d = 0; d < Animation.DIRECTIONS; d++) {
                m.cameraTurn = d;
                var tile = art.sprite(e,0,new Camera(m));
                assert !HumanAnimationTest.border(tile) : name + " edge " + d + "/" + i;
                Art.box(g,(i+d)%2==0 ? 0x32424a : 0x403739,136*i,h*d,136,h);
                g.drawImage(tile,136*i,h*d,null);
            }
        }
        g.dispose();
        ImageIO.write(sheet,"png",new File("build/variants",name+".png"));
        System.out.println(name);
    }

    public static void main(String[] args) throws Exception {
        new File("build/variants").mkdirs();
        Mission m = new Mission(20,20);
        for (var t : Types) {
            if (t.ticksToMove == 0 || t == Trebuchet || t.air) continue;
            var e = new GameEntity(t,m.GameMap,m.TheHuman,8,8,0,true);
            e.id = 42;
            review(e,1,0);
            review(e,2,0);
            if (Kingdom.human(e)) {
                review(e,0,0);
                if (t.damage > 0) {
                    for (int finish = 1; finish <= 5; finish++) review(e,0,finish);
                }
            }
        }
    }
}
