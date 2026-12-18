package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

class RepairTest {
    private static void ticks(Mission m, int count) {
        for (int i=0; i<count; i++) m.step();
    }

    private static void check(int size) throws Exception {
        Mission m = HumanTierTest.start(size);
        var w = MissionTest.find(m.TheHuman,Worker);
        var hall = m.keep;
        m.select(w);
        assert !Repair.target(w,hall);
        assert !Repair.target(w,m.camp);
        hall.HitPoints -= 70;
        int wood = m.TheHuman.Wood;
        int hp = hall.HitPoints;
        m.order(hall.x,hall.y,hall);
        assert Repair.repairing(w);
        for (int i=0; i<150 && w.motion!=GameEntity.Motion.WORK; i++) m.step();
        assert w.distanceTo(hall)==1 && w.motion==GameEntity.Motion.WORK : m.hint;
        int id = w.id;
        ticks(m,4);
        m = SaveGame.decode(SaveGame.encode(m));
        w = m.TheHuman.PlayerEntity.stream().filter(e -> e.id == id).findFirst().orElseThrow();
        hall = m.keep;
        ticks(m,12);
        m.select(w);
        m.order(hall.x,hall.y,hall);
        assert w.workTime == 1 && w.cooldown == 0;
        ticks(m,104);
        assert hall.HitPoints == hp+30 && m.TheHuman.Wood == wood-6 : hall.HitPoints+" "+m.TheHuman.Wood;
        assert w.cooldown == Repair.COOLDOWN && !Repair.repairing(w);
        m.select(w);
        Repair.toggle(m);
        assert w.autoRepair && !w.auto;
        ticks(m,10);
        assert hall.HitPoints == hp+30;
        m = SaveGame.decode(SaveGame.encode(m));
        w = m.TheHuman.PlayerEntity.stream().filter(e -> e.id == id).findFirst().orElseThrow();
        assert w.autoRepair && !w.auto;
        hall = m.keep;
        m.select(w);
        ticks(m,170);
        assert Repair.repairing(w) && w.order.command()==AUTO_REPAIR;
        Repair.toggle(m);
        assert !Repair.repairing(w) && !w.autoRepair;
        ticks(m,Repair.COOLDOWN);
        m.TheHuman.Wood = 1;
        int before = hall.HitPoints;
        m.issue(REPAIR,hall.x,hall.y,hall,false);
        ticks(m,35);
        assert hall.HitPoints == before+5 && m.TheHuman.Wood == 0;
        assert !Repair.repairing(w);
        ticks(m,Repair.COOLDOWN);
        m.TheHuman.Wood = 50;
        Repair.toggle(m);
        m.issue(MOVE,hall.exitX(),hall.exitY(),null,false);
        m.issue(MOVE,hall.exitX()+1,hall.exitY(),null,true);
        m.step();
        assert !Repair.repairing(w);
        w.stop();
        Repair.toggle(m);
        m.issue(REPAIR,hall.x,hall.y,hall,false);
        var other = m.TheHuman.PlayerEntity.stream().filter(e -> e.origin==Worker && e.id!=id).findFirst().orElseThrow();
        assert !Repair.available(m,other,hall);
        w.stop();
        assert Repair.available(m,other,hall);
        hall.HitPoints = hall.maxHealth()-2;
        m.select(other);
        m.issue(REPAIR,hall.x,hall.y,hall,false);
        ticks(m,140);
        assert hall.HitPoints == hall.maxHealth() && m.TheHuman.Wood == 49;
    }

    private static void animation() throws Exception {
        var m = HumanTierTest.start(80);
        var w = MissionTest.find(m.TheHuman,Worker);
        var sprites = new Sprites();
        var sheet = new BufferedImage(16*136,16*108,BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        w.order = new Mission.Order(REPAIR,m.keep.x,m.keep.y,m.keep);
        w.start(GameEntity.Motion.WORK,Animation.POSES);
        var directions = new java.util.ArrayList<HashSet<Integer>>();
        for (int i=0; i<Animation.POSES; i++) directions.add(new HashSet<>());
        for (int d=0; d<Animation.DIRECTIONS; d++) {
            var poses = new HashSet<Integer>();
            w.shownFacing = w.facing = d;
            for (int i=0; i<Animation.POSES; i++) {
                w.cadre = Animation.POSES-i;
                var frame = sprites.sprite(w);
                int hash = ContactSheet.hash(frame);
                var repairOrder = w.order;
                w.order = null;
                assert hash != ContactSheet.hash(sprites.sprite(w)) : "ordinary work tool " + d+"/"+i;
                w.order = repairOrder;
                assert poses.add(hash) && directions.get(i).add(hash) : d+"/"+i;
                assert !HumanAnimationTest.border(frame) : d+"/"+i;
                Art.box(g,0x29343b,i*136,d*108,136,108);
                g.drawImage(frame,i*136,d*108,null);
            }
        }
        g.dispose();
        ImageIO.write(sheet,"png",new File("build/worker-repair.png"));
    }

    public static void main(String[] args) throws Exception {
        check(80);
        check(128);
        animation();
        System.out.println("OK • H-A10 manual, context, automatic, interruption, cooldown, resource limit, reload and 16 × 16");
    }
}
