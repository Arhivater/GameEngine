package GamePackage;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.WORK;
import static GamePackage.Mission.Command.REPAIR;
import static GamePackage.WorkerPose.Action;
import static GamePackage.WorkerPose.Prop;

final class WorkerRemainsTest {
    private static BufferedImage render(Mission m, Aftermath.Trace trace, int d, double fraction, SideColors colors) {
        m.cameraTurn = d;
        int x = trace.x()*60+30, y = trace.y()*60+30;
        var image = new BufferedImage(200,158,BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(100,112);
        g.scale(1,Game.PITCH);
        g.translate(0,-19);
        g.rotate(d*Math.PI/8);
        g.translate(-x,-y);
        m.aftermath.draw(g,m,0,colors,new Camera(m,fraction));
        g.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    private static void checkedFrame(BufferedImage image) {
        for (int x=0;x<image.getWidth();x++) {
            assert image.getRGB(x,0)==0 && image.getRGB(x,image.getHeight()-1)==0 : "clipped Y";
        }
        for (int y=0;y<image.getHeight();y++) {
            assert image.getRGB(0,y)==0 && image.getRGB(image.getWidth()-1,y)==0 : "clipped X";
        }
        assert Arrays.stream(pixels(image)).anyMatch(p -> (p>>>24)!=0) : "empty frame";
    }

    private static void compareTimeline(Mission m, Aftermath.Trace trace, Path evidence) throws Exception {
        int base = m.tick;
        int body = m.rules.get(Scenario.Key.BODY)*Mission.SECOND;
        int bones = m.rules.get(Scenario.Key.BONES)*Mission.SECOND;
        int phases = WorkerRemains.PHASES;
        var sheet = evidence!=null ? new BufferedImage(200*(phases+1),158*16,BufferedImage.TYPE_INT_RGB) : null;
        var sheetGraphics = sheet!=null ? Art.brush(sheet) : null;
        var settled = new int[16][];
        var skeletal = new int[16][];
        for (int phase=0;phase<phases;phase++) {
            double sample = 12*(phase+.18)/phases;
            m.tick = base+(int)sample;
            for (int d=0;d<16;d++) {
                var image = render(m,trace,d,sample-(int)sample,SideColors.PLAYERS);
                checkedFrame(image);
                if (phase==phases-1) settled[d]=pixels(image);
                if (sheetGraphics!=null) {
                    Art.box(sheetGraphics,0x263645,phase*200,d*158,200,158);
                    sheetGraphics.drawImage(image,phase*200,d*158,null);
                }
            }
        }
        m.tick = base+body-1;
        var bodyReloaded = MissionTest.resume(m);
        assert bodyReloaded.aftermath.items.getFirst().equals(trace);
        m.tick = base+body;
        var bonesReloaded = MissionTest.resume(m);
        m.tick = base+body+bones-1;
        for (int d=0;d<16;d++) {
            var bodyImage = pixels(render(bodyReloaded,trace,d,0,SideColors.PLAYERS));
            assert Arrays.equals(bodyImage,settled[d]) : "settled body drift in "+d;
            var image = render(bonesReloaded,trace,d,0,SideColors.PLAYERS);
            checkedFrame(image);
            skeletal[d] = pixels(image);
            assert !Arrays.equals(bodyImage,skeletal[d]) : "missing skeleton in "+d;
            assert Arrays.equals(skeletal[d],pixels(render(m,trace,d,0,SideColors.PLAYERS))) : "skeleton drift in "+d;
            if (sheetGraphics!=null) {
                Art.box(sheetGraphics,0x263645,phases*200,d*158,200,158);
                sheetGraphics.drawImage(image,phases*200,d*158,null);
            }
        }
        m.tick = base+body+bones;
        m.aftermath.step(m);
        assert m.aftermath.items.isEmpty() : "remains outlived old rules";
        assert Arrays.stream(pixels(render(m,trace,0,0,SideColors.PLAYERS))).allMatch(p -> p==0);
        if (sheetGraphics!=null) {
            sheetGraphics.dispose();
            Files.createDirectories(evidence.getParent());
            ImageIO.write(sheet,"png",evidence.toFile());
        }
    }

    private static Aftermath.Trace kill(Mission m, GameEntity e) {
        m.world.survey();
        assert e.alive() && m.world.seen(0,e);
        assert !e.inflictDamage(e.HitPoints);
        assert !e.owner.PlayerEntity.contains(e) && e.location.GroundLevel[e.x][e.y]==null;
        var trace = m.aftermath.items.getLast();
        assert trace.seed()==e.id && trace.type()==e.origin && WorkerRemains.isSnapshot(trace);
        return trace;
    }

    private static void repair(Path evidence) throws Exception {
        Mission m = AcceptanceTest.site();
        m.playerLivery = TeamLivery.VIOLET;
        var worker = m.add(Worker,27,40);
        m.keep.inflictDamage(9);
        m.begin(worker,new Mission.Order(REPAIR,m.keep.x,m.keep.y,m.keep));
        assert Repair.act(m,worker) && worker.motion==WORK;
        worker.cadre = worker.duration*2/3;
        var trace = kill(m,worker);
        var snapshot = WorkerRemains.decode(trace);
        assert snapshot.action()==Action.REPAIR && snapshot.prop()==Prop.HAMMER : snapshot;
        assert snapshot.owner(m)==m.TheHuman && !snapshot.cart();
        assert !Arrays.equals(pixels(render(m,trace,4,0,SideColors.PLAYERS)),
                pixels(render(m,trace,4,0,SideColors.WORLD))) : "remains ignore tactical livery";
        var release = WorkerPose.fall(snapshot.livePose(),.40);
        var on = WorkerRemains.flight(release,Prop.HAMMER,.40);
        assert on.grip().equals(release.right.hand());
        assert WorkerRemains.flight(release,Prop.HAMMER,.87)
                .equals(WorkerRemains.flight(release,Prop.HAMMER,1)) : "resting hammer moved";
        compareTimeline(m,trace,evidence);
    }

    private static void transportAndRelic() throws Exception {
        var m = new Mission();
        var e = MissionTest.find(m.TheHuman,Worker);
        e.transport = 1;
        e.wheelDistance = 70;
        var field = e.location;
        int tileX=e.x, tileY=e.y;
        m.logistics.carrier = e;
        double wheel = WorkerVisual.sample(e,new Camera(m),SideColors.PLAYERS).wheelTravel();
        var trace = kill(m,e);
        var snapshot = WorkerRemains.decode(trace);
        assert snapshot.cart() && snapshot.portable()!=Prop.CRYSTAL;
        assert snapshot.wheelTravel()==wheel : "wheel phase did not survive the real death event";
        assert m.logistics.carrier==null && m.logistics.relicX==tileX && m.logistics.relicY==tileY;
        assert m.logistics.depth==field.depth && m.logistics.freeRelic();
        assert MissionTest.resume(m).aftermath.items.getFirst().equals(trace);
    }

    private static void diagonalAndCave() {
        var m = AcceptanceTest.site();
        var e = m.active();
        m.begin(e,new Mission.Order(Mission.Command.MOVE,25,37,null));
        for (int i=0;i<5 && !Gait.moving(e);i++) m.step();
        assert Gait.moving(e) : "worker did not enter the real movement state";
        m.cameraTurn = 3;
        var camera = new Camera(m);
        int x = camera.unitX(e)-(e.x*60+30);
        int y = camera.unitY(e)-(e.y*60+30);
        assert x!=0 && y!=0 : "expected diagonal mid-stride";
        var sample = WorkerVisual.sample(e,camera,SideColors.PLAYERS);
        var trace = kill(m,e);
        var f = WorkerRemains.decode(trace);
        assert f.xOffset()==x && f.yOffset()==y : "death teleported moving actor";
        assert f.stride()==sample.stride() && f.phase()==sample.phase() : "death did not start at the live stride";
        assert new Camera(m).facing(f.direction())==sample.facing() : "camera applied twice";

        var underground = new Mission();
        var cavern = underground.world.cave;
        var miner = underground.spawn(Worker,cavern,underground.TheHuman,33,38,0);
        underground.spawn(Guard,cavern,underground.TheHuman,34,38,0);
        underground.world.switchTo(1);
        var fall = kill(underground,miner);
        assert fall.layer()==1;
        checkedFrame(render(underground,fall,0,0,SideColors.PLAYERS));
        cavern.stamp++;
        assert Arrays.stream(pixels(render(underground,fall,0,0,SideColors.PLAYERS))).allMatch(p -> p==0)
                : "corpse revealed a hidden tile";
    }

    private static void militiaAndLegacy() throws Exception {
        Mission m = AcceptanceTest.site();
        var e = m.add(Worker,27,40);
        m.begin(e,new Mission.Order(Mission.Command.MUSTER,m.keep.x,m.keep.y,m.keep));
        assert m.mobilization.act(e) && e.origin==Militia;
        var trace = kill(m,e);
        assert trace.type()==Militia && WorkerRemains.decode(trace).prop()==Prop.SPEAR;
        for (int d=0;d<16;d++) checkedFrame(render(m,trace,d,.0,SideColors.PLAYERS));
        var legacy = new Aftermath.Trace(trace.x(),trace.y(),trace.layer(),m.tick,trace.seed(),Worker,1000,0,false);
        m.aftermath.items.clear();
        m.aftermath.add(legacy);
        assert !WorkerRemains.isSnapshot(legacy);
        var loaded = MissionTest.resume(m);
        assert loaded.aftermath.items.getFirst().equals(legacy);
        checkedFrame(render(loaded,legacy,3,0,SideColors.PLAYERS));
    }

    public static void main(String[] args) throws Exception {
        repair(args.length>0 ? Path.of(args[0],"worker-remains.png") : null);
        transportAndRelic();
        diagonalAndCave();
        militiaAndLegacy();
        System.out.println("OK — Worker/Militia death, correct hammer, stable 16 remnant angles, v16 reload, cart/relic and legacy trace");
    }
}
