package GamePackage;

import java.util.Arrays;
import java.util.EnumMap;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.WorkerPose.Action;
import static GamePackage.WorkerPose.Prop;

final class WorkerVisualTest {
    private static WorkerVisual.Frame sample(GameEntity worker) {
        return WorkerVisual.sample(worker,new Camera(worker.location.world.m),SideColors.PLAYERS);
    }

    private static void buildRepairWorker(int size) throws Exception {
        Mission m=HumanTierTest.start(size);
        var worker=MissionTest.find(m.TheHuman,Worker);
        m.select(worker);

        boolean built=false;
        for (int dx=-8; dx<8 && !built; dx++) for (int dy=-8; dy<8 && !built; dy++) {
            var proposal=m.sites.plan(worker,Field,m.keep.x+dx,m.keep.y+dy,0);
            if (proposal.error().isEmpty() && worker.location.visible(0,proposal.x(),proposal.y())) {
                built=m.sites.build(Field,proposal.x(),proposal.y(),0);
            }
        }
        assert built : "no nearby test field in "+size;
        var seen=new java.util.HashSet<Action>();
        int frames=0;
        for (int tick=0; tick<300 && worker.order!=null; tick++) {
            m.step();
            var pose=sample(worker);
            seen.add(pose.action());
            if (pose.action()==Action.BUILD) {
                assert pose.prop()==Prop.HAMMER;
                frames|=1<<pose.frame();
            }
        }
        assert seen.contains(Action.WALK) && seen.contains(Action.BUILD) && Integer.bitCount(frames)==16
                : seen+" frames="+Integer.bitCount(frames)+" "+size;
        worker.stop();
        m.keep.HitPoints-=60;
        m.select(worker);
        m.order(m.keep.x,m.keep.y,m.keep);
        for (int t=0; t<180 && sample(worker).action()!=Action.REPAIR; t++) m.step();
        assert sample(worker).action()==Action.REPAIR && sample(worker).prop()==Prop.HAMMER : size;
        byte[] before=SaveGame.encode(m);
        int rx=Sprites.anchorX(worker),ry=Sprites.anchorY(worker);
        var art=new Sprites();
        m.playerLivery=TeamLivery.VIOLET;
        var camera=new Camera(m);
        var chosen=art.sprite(worker,0,camera,SideColors.PLAYERS);
        var tactical=art.sprite(worker,0,camera,SideColors.WORLD);
        assert WorkerVisual.supports(worker) && rx==WorkerArt.ANCHOR_X && ry==WorkerArt.ANCHOR_Y;
        assert chosen.getWidth()==WorkerArt.WIDTH && chosen.getHeight()==WorkerArt.HEIGHT;
        assert ContactSheet.hash(chosen)!=ContactSheet.hash(tactical) : "owner swatch does not reach sprite";
        assert ContactSheet.hash(art.portrait(worker,0,SideColors.PLAYERS))
                !=ContactSheet.hash(art.portrait(worker,0,SideColors.WORLD)) : "owner swatch does not reach portrait";
        m.playerLivery=TeamLivery.BLUE;
        assert Arrays.equals(before,SaveGame.encode(m)) : "rendering mutated the save";
    }

    private static void logistics() {
        Mission m=new Mission();
        var worker=MissionTest.find(m.TheHuman,Worker);
        m.select(worker);
        m.order(25,39,null); // Existing starting mine job, including the underground trip.
        var seen=new java.util.HashSet<Action>();
        var payload=new java.util.HashSet<Prop>();
        for (int tick=0; tick<210; tick++) {
            m.step();
            var pose=sample(worker);
            seen.add(pose.action());
            payload.add(pose.cargo());
            if (pose.action()==Action.MINE) assert pose.prop()==Prop.PICK;
        }
        assert seen.containsAll(java.util.Set.of(Action.BUILD,Action.MINE,Action.CARRY,Action.UNLOAD)) : seen;
        assert payload.contains(Prop.GOLD);

        // Route each existing underground work counter without fake simulation flags.
        worker.stop();
        worker.start(GameEntity.Motion.IDLE,0);
        var actions=new EnumMap<Mission.Command,Action>(Mission.Command.class);
        actions.put(DIG,Action.DIG);
        actions.put(SEARCH,Action.SEARCH);
        actions.put(SHORE,Action.SHORE);
        actions.put(EXIT,Action.DIG);
        actions.put(LAMP,Action.LAMP);
        actions.put(CARRY,Action.LOAD);
        actions.put(INSTALL,Action.INSTALL);
        for (var entry : actions.entrySet()) {
            worker.order=new Mission.Order(entry.getKey(),worker.x,worker.y,null,1);
            worker.workTime=8;
            assert sample(worker).action()==entry.getValue() : entry;
        }

        worker.stop();
        worker.workTime=0;
        worker.transport=1;
        worker.movedir=1;
        worker.facing=GameEntity.direction(Map.dx[1],Map.dy[1]);
        worker.start(GameEntity.Motion.WALK,Animation.POSES);
        worker.cadre-=7;
        worker.wheelDistance=17.33;
        var cart=sample(worker);
        m.cameraTurn=3;
        var turned=sample(worker);
        assert cart.action()==Action.CART && turned.action()==Action.CART;
        assert cart.facing()!=turned.facing() && cart.frame()==turned.frame() &&
                cart.stride()==turned.stride() && cart.wheelTravel()==turned.wheelTravel();
        worker.start(GameEntity.Motion.IDLE,0);
        var parked=sample(worker);
        assert parked.cart() && parked.stride()==0 && parked.action()==Action.CART;
        worker.transport=0;
        int identity=parked.identity(), damage=parked.damage();
        worker.origin=Militia;
        var militia=sample(worker);
        assert militia.militia() && militia.identity()==identity && militia.damage()==damage;
        worker.start(GameEntity.Motion.ATTACK,Animation.POSES);
        assert sample(worker).action()==Action.ATTACK && sample(worker).prop()==Prop.SPEAR;
    }

    public static void main(String[] args) throws Exception {
        buildRepairWorker(80);
        buildRepairWorker(128);
        logistics();
        System.out.println("OK • worker routing: live build, manual repair, mine, delivery, underground work, cart, color and mobilized identity");
    }
}
