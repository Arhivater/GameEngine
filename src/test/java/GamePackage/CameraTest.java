package GamePackage;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;
import static GamePackage.Game.*;
import static GamePackage.GamePrototype.*;

public final class CameraTest {
    public static void main(String[] args) throws Exception {
        check(new Mission());
        check(Skirmish.start(128, 1627, 0, 2));
        System.out.println("Camera OK: 80/128, four directions, facing, depth, fog, layers and v9/v10 saves");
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
        assert SaveGame.decode(asV9(SaveGame.encode(m))).cameraTurn == 0;
        m.cameraTurn = 1;
        m.cameraX = -250;
        m.world.switchTo(1);
        assert m.cameraTurn == 1;
        m.world.switchTo(0);
        assert m.cameraX == -250 && m.cameraTurn == 1;
        assert SaveGame.decode(SaveGame.encode(m)).cameraX == -250;
        base.dispose();
    }

    private static byte[] asV9(byte[] bytes) throws Exception {
        ByteArrayInputStream input = new ByteArrayInputStream(bytes);
        var data = new DataInputStream(input);
        data.skipNBytes(8 * 4);
        data.readUTF();
        data.skipNBytes(14 * 4);
        int angle = bytes.length - input.available();
        ByteBuffer old = ByteBuffer.allocate(bytes.length - 4);
        old.put(bytes,0,angle);
        old.put(bytes,angle+4,bytes.length-angle-12);
        old.putInt(4,9);
        CRC32 crc = new CRC32();
        crc.update(old.array(),0,old.capacity()-8);
        old.putLong(crc.getValue());
        return old.array();
    }
}
