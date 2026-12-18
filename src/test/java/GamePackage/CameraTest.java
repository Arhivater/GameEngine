package GamePackage;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import static GamePackage.Game.*;
import static GamePackage.GamePrototype.*;

public final class CameraTest {
    public static void main(String[] args) throws Exception {
        moving();
        check(new Mission());
        check(Skirmish.start(128, 1627, 0, 2));
        System.out.println("Camera OK: 80/128, four directions, facing, depth, fog, layers and v14 saves");
    }

    private static void moving() {
        Mission m = new Mission(20, 20);
        for (var type : Types) {
            if (type.ticksToMove == 0) continue;
            var e = new GameEntity(type, m.GameMap, m.TheHuman, 9, 9, 0, true);
            for (int d = 0; d < 8; d++) {
                e.start(GameEntity.Motion.WALK, 12);
                e.cadre = 6;
                e.movedir = d;
                e.facing = d * 2;
                e.shownFacing = (e.facing + 8) % Animation.DIRECTIONS;
                e.order = new Mission.Order(Mission.Command.MOVE, 9+Map.dx[d], 9+Map.dy[d], null);
                var order = e.order;
                for (int turn : new int[]{0, 1, 2, 3, 0, 3, 2, 1}) {
                    m.cameraTurn = turn;
                    var camera = new Camera(m, .5);
                    var feet = camera.local(camera.unitX(e), camera.unitY(e));
                    var end = camera.local(e.centerX()*30, e.centerY()*30);
                    int heading = GameEntity.direction(end.x-feet.x, end.y-feet.y);
                    assert camera.unitFacing(e) == heading : type.name + " " + d + "/" + turn;
                    assert camera.walkProgress(e) == 6.5/12 && e.cadre == 6;
                    assert e.order == order && e.movedir == d && e.facing == d*2;
                    assert e.shownFacing == (e.facing + 8) % Animation.DIRECTIONS;
                }
            }
        }
    }

    private static void check(Mission m) throws Exception {
        m.cameraX = 860;
        m.cameraY = 1190;
        var worker = MissionTest.find(m.TheHuman, Worker);
        int eastX = worker.x + 1;
        while(eastX < m.GameMap.width && !m.GameMap.free(eastX,worker.y)) eastX++;
        assert eastX < m.GameMap.width;
        var other = m.spawn(Guard, m.GameMap, m.TheHuman, eastX, worker.y, 0);
        var anchor = new Point(m.cameraX + WORLD_W / 2, m.cameraY + WORLD_H / 2);
        byte[] history = m.map().memory[0].clone();
        byte[] objects = m.map().objects[0].clone();
        int id = worker.id, facing = worker.shownFacing;
        m.select(worker);
        m.issue(Mission.Command.MOVE, worker.x + 1, worker.y, null, false);
        var order = worker.order;
        int[][] east = {{60,0},{0,60},{-60,0},{0,-60}};
        BufferedImage frame = new BufferedImage(WIDTH, BOTTOM + 5, BufferedImage.TYPE_INT_RGB);
        var base = frame.createGraphics();
        Rectangle original = new Camera(m).bounds();

        for (int turn = 0; turn < 4; turn++) {
            m.cameraTurn = turn;
            Camera camera = new Camera(m);
            Point center = camera.unproject(WORLD_W / 2, WORLD_H / 2);
            assert center.equals(anchor);
            Point p = camera.local(anchor.x + 60, anchor.y);
            assert p.x == WORLD_W / 2 + east[turn][0] && p.y == WORLD_H / 2 + east[turn][1];
            assert camera.unproject(p.x,p.y).equals(new Point(anchor.x+60,anchor.y));
            assert camera.facing(0) == 4 * turn;
            assert camera.facing(11) == ((11 + 4 * turn) & 15);
            assert m.active() == worker && id == worker.id && worker.shownFacing == facing && worker.order == order;
            Rectangle area = camera.bounds();
            assert area.width == ((turn & 1) == 0 ? WORLD_W : WORLD_H);
            assert area.height == ((turn & 1) == 0 ? WORLD_H : WORLD_W);
            if (turn == 1 || turn == 3) assert (camera.foot(worker) < camera.foot(other)) == (turn == 1);

            var map = camera.ground(base);
            var pixel = map.getTransform().transform(new Point2D.Double(anchor.x + 60,anchor.y),null);
            assert camera.world(new Point((int)Math.ceil(pixel.getX()),(int)Math.ceil(pixel.getY())))
                    .distance(anchor.x + 60,anchor.y) <= 2;
            var upright = camera.upright(map,anchor.x + 60,anchor.y);
            var rise = upright.getTransform().transform(new Point2D.Double(anchor.x+60,anchor.y-30),null);
            assert Math.abs(pixel.getX()-rise.getX()) < 0.0001 && rise.getY()<pixel.getY();
            upright.dispose();
            Survey.clipSight(map,m);
            map.dispose();

            assert java.util.Arrays.equals(history,m.map().memory[0]);
            assert java.util.Arrays.equals(objects,m.map().objects[0]);
            Mission loaded = SaveGame.decode(SaveGame.encode(m));
            assert loaded.cameraTurn == turn && loaded.cameraX == m.cameraX && loaded.cameraY == m.cameraY;
        }
        m.cameraTurn = (m.cameraTurn + 1) & 3;
        assert new Camera(m).bounds().equals(original);
        m.cameraTurn = 1;
        m.cameraX = -250;
        m.world.switchTo(1);
        assert m.cameraTurn == 1;
        m.world.switchTo(0);
        assert m.cameraX == -250 && m.cameraTurn == 1;
        assert SaveGame.decode(SaveGame.encode(m)).cameraX == -250;
        base.dispose();
    }

}
