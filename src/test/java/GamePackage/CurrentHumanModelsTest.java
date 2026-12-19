package GamePackage;

import java.util.Arrays;
import java.util.HashSet;

import static GamePackage.GamePrototype.*;

/** Exercises actual entity routing, not just the standalone art demonstrations. */
final class CurrentHumanModelsTest {
    private static int[] pixels(java.awt.image.BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    private static void match(Mission m) throws Exception {
        var guard=m.TheHuman.PlayerEntity.stream().filter(e->e.origin==Guard).findFirst().orElseThrow();
        var archer=m.TheHuman.PlayerEntity.stream().filter(e->e.origin==Archer).findFirst().orElseThrow();
        var worker=m.TheHuman.PlayerEntity.stream().filter(e->e.origin==Worker).findFirst().orElseThrow();
        var sprites=new Sprites();
        assert GuardVisual.supports(guard) && ArcherVisual.supports(archer) && WorkerVisual.supports(worker);
        var guardBearings=new HashSet<Integer>();
        var archerBearings=new HashSet<Integer>();
        for(int d=0;d<Animation.DIRECTIONS;d++) {
            m.cameraTurn=d;
            var camera=new Camera(m);
            var active=sprites.sprite(guard,0,camera);
            assert active.getWidth()==GuardVisual.WIDTH;
            assert Sprites.anchorX(guard)==GuardVisual.ANCHOR_X;
            assert Sprites.anchorY(guard)==GuardVisual.ANCHOR_Y;
            assert Arrays.equals(pixels(active),pixels(GuardVisual.sample(guard,camera).render()));
            assert guardBearings.add(Arrays.hashCode(pixels(active)));
            var live=sprites.sprite(archer,0,camera);
            assert Arrays.equals(pixels(live),pixels(ArcherVisual.sample(archer,camera,SideColors.PLAYERS).render()));
            assert archerBearings.add(Arrays.hashCode(pixels(live)));
            var oldWorker=WorkerVisual.sample(worker,camera,SideColors.PLAYERS).render();
            assert Arrays.equals(pixels(oldWorker),pixels(sprites.sprite(worker,0,camera)));
        }
        byte[] before=SaveGame.encode(m);
        sprites.portrait(guard,m.tick);
        sprites.portrait(archer,m.tick);
        assert Arrays.equals(before,SaveGame.encode(m));

        var target=m.enemy.PlayerEntity.stream().filter(GameEntity::mobile).findFirst().orElseThrow();
        archer.opponent=target;
        archer.start(GameEntity.Motion.ATTACK,archer.origin.interval());
        for(int d=0;d<16;d++) {
            m.cameraTurn=d;
            var camera=new Camera(m);
            var hand=ArcherVisual.launch(archer,camera);
            var fired=ArrowArt.flight(archer,camera,BowArt.RELEASE);
            assert fired!=null : "missing arrow at release";
            assert Math.hypot(fired.x()-hand.base().getX(),fired.y()-hand.base().getY())<.01;
            assert Math.hypot(fired.tipX()-hand.tip().getX(),fired.tipY()-hand.tip().getY())<.01;
            assert fired.behind()==hand.behind();
        }
    }

    public static void main(String[] args) throws Exception {
        match(Trials.start(0,2));
        match(Skirmish.start(128,1627,0,2));
        var others=Trials.start(1,2);
        for(var e:others.TheHuman.PlayerEntity) {
            assert !ArcherVisual.supports(e) && !GuardVisual.supports(e);
        }
        System.out.println("OK • current Guard and Archer render in-game on two maps, in 16 views; Worker and saves preserved; arrow shares launch pose");
    }
}
