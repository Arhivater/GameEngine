package GamePackage;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import static GamePackage.Game.*;
import static GamePackage.GamePrototype.*;

public final class CameraTest {
    private static void smoothPan() {
        var mission = new Mission(50,50);
        mission.cameraX=1000;
        mission.cameraY=1000;
        var pan = new Camera.Pan();
        for (int i=0;i<10;i++) pan.advance(mission,1,0,10_000_000L);
        assert mission.cameraX==1060 && mission.cameraY==1000;
        pan.advance(mission,1,0,250_000_000L);
        assert mission.cameraX==1084 : "long repaint becomes a camera jump";
        mission.cameraTurn=1;
        mission.cameraX=1000;
        mission.cameraY=1000;
        pan.reset();
        for (int i=0;i<100;i++) pan.advance(mission,1,0,1_000_000L);
        int x=mission.cameraX,y=mission.cameraY;
        mission.cameraX=1000;
        mission.cameraY=1000;
        pan.reset();
        for (int i=0;i<10;i++) pan.advance(mission,1,0,10_000_000L);
        assert mission.cameraX==x && mission.cameraY==y : "camera speed changes with repaint rate";
        assert x>1000 && y<1000 : "rotated camera pan changed direction";
        mission.cameraTurn=0;
        mission.cameraX=-WORLD_W/2;
        pan.reset();
        for (int i=0;i<10;i++) pan.advance(mission,-1,0,20_000_000L);
        int edge=mission.cameraX;
        pan.advance(mission,1,0,20_000_000L);
        assert mission.cameraX-edge==12 : "pan stalled after the edge";
        mission.cameraX=1000;
        pan.reset();
        mission.cameraZoom.step(2,0);
        mission.cameraZoom.advance(Camera.Zoom.NANOS);
        for (int i=0;i<10;i++) pan.advance(mission,1,0,10_000_000L);
        assert mission.cameraX==1048 : "zoom changes keyboard pan screen speed";
    }

    public static void main(String[] args) throws Exception {
        smoothPan();
        smooth();
        intersectingHallFaces();
        moving();
        zoom(new Mission());
        zoom(Skirmish.start(128, 1627, 0, 2));
        check(new Mission());
        check(Skirmish.start(128, 1627, 0, 2));
        System.out.println("Camera OK: 80/128, 16 directions, zoom/edges, interpolation, projection, depth, fog, layers and v14/v15 saves");
    }

    private static void smooth() {
        var m = new Mission();
        long t = 10_000_000L;
        m.cameraTurn = 15;
        m.cameraMotion.start(15,0,t);
        m.cameraTurn = 0;
        assert new Camera(m).heading() == 15;
        m.cameraMotion.advance(t+Camera.TURN_NANOS/2);
        var middle = new Camera(m);
        assert middle.heading() == 15.5;
        int cx=m.cameraX+WORLD_W/2, cy=m.cameraY+WORLD_H/2;
        assert middle.unproject(WORLD_W/2,WORLD_H/2).equals(new Point(cx,cy));
        var target = middle.local(cx+340,cy+100);
        assert middle.unproject(target.x,target.y).distance(cx+340,cy+100) <= 1;
        m.cameraMotion.start(0,15,t+Camera.TURN_NANOS/2);
        m.cameraTurn = 15;
        assert new Camera(m).heading() == 15.5 : "reversing a turn must not jump";
        m.cameraMotion.advance(t+2*Camera.TURN_NANOS);
        assert new Camera(m).heading() == 15;
        m.cameraMotion.start(15,0,t+3*Camera.TURN_NANOS);
        m.cameraTurn = 0;
        m.cameraMotion.advance(t+4*Camera.TURN_NANOS);
        assert new Camera(m).heading() == 0;
    }

    private static void zoom(Mission m) throws Exception {
        m.cameraX = 860;
        m.cameraY = 1190;
        var normal = new Camera(m);
        var center = new Point(normal.centerX(), normal.centerY());
        var base = new BufferedImage(WIDTH,BOTTOM+2,BufferedImage.TYPE_INT_RGB).createGraphics();
        long now = 1_000_000_000L;
        m.cameraZoom.step(999,now);
        assert new Camera(m).zoom() == 1;
        m.cameraZoom.advance(now+Camera.Zoom.NANOS/2);
        var middle = new Camera(m);
        assert middle.zoom() > 1 && middle.zoom() < Camera.Zoom.MAX;
        long reversal = now+Camera.Zoom.NANOS/2;
        m.cameraZoom.step(-999,reversal);
        assert new Camera(m).zoom() == middle.zoom() : "Zoom reversal must not jump";
        m.cameraZoom.advance(reversal+Camera.Zoom.NANOS);
        var far = new Camera(m);
        assert far.zoom() == .8 && far.spanX() > normal.spanX() && far.spanY() > normal.spanY();

        int width = m.map().width*Landscape.TILE, height = m.map().height*Landscape.TILE;
        for (int steps : new int[]{-999,999}) {
            now += 4*Camera.Zoom.NANOS;
            m.cameraZoom.step(steps,now);
            m.cameraZoom.advance(now+Camera.Zoom.NANOS);
            for (int turn=0; turn<Camera.STEPS; turn++) {
                m.cameraTurn = turn;
                m.cameraX = center.x-WORLD_W/2;
                m.cameraY = center.y-WORLD_H/2;
                var camera = new Camera(m);
                assert camera.centerX() == center.x && camera.centerY() == center.y;
                var g = camera.ground(base);
                var p = g.getTransform().transform(new Point2D.Double(center.x+101,center.y+77),null);
                var pick = camera.world(new Point((int)Math.round(p.getX()),(int)Math.round(p.getY())));
                assert pick.distance(center.x+101,center.y+77) <= 2 : "Pick at zoom/heading "+camera.zoom()+"/"+turn;
                var local = camera.local(center.x+101,center.y+77);
                assert p.distance(camera.screenX(local.x),camera.screenY(local.y)) < 2;
                g.dispose();

                for (int x : new int[]{0,width}) for (int y : new int[]{0,height}) {
                    m.cameraX = x==0 ? -100_000 : 100_000;
                    m.cameraY = y==0 ? -100_000 : 100_000;
                    var edge = new Camera(m);
                    assert edge.centerX()>0 && edge.centerX()<width;
                    assert edge.centerY()>0 && edge.centerY()<height;
                    var corner = edge.local(x,y);
                    assert edge.screenX(corner.x)>=0 && edge.screenX(corner.x)<=WIDTH;
                    assert edge.screenY(corner.y)>=TOP && edge.screenY(corner.y)<=BOTTOM
                            : "Map corner out of reach at "+turn+"/"+edge.zoom();
                }
            }
        }
        m.cameraX = center.x-WORLD_W/2;
        m.cameraY = center.y-WORLD_H/2;
        var saved = SaveGame.decode(SaveGame.encode(m));
        assert new Camera(saved).zoom() == 1 && saved.cameraX == m.cameraX && saved.cameraY == m.cameraY;
        base.dispose();
    }

    private static void legacy(Mission m) throws Exception {
        byte[] current = SaveGame.encode(m);
        // v14 did not have the four-byte livery suffix added in v16.
        byte[] bytes=java.util.Arrays.copyOf(current,current.length-Integer.BYTES);
        try (var in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes))) {
            in.skipNBytes(9L*Integer.BYTES);
            in.readUTF();
            in.skipNBytes(14L*Integer.BYTES);
            int cameraField=bytes.length-in.available();
            var buffer=java.nio.ByteBuffer.wrap(bytes);
            buffer.putInt(4,14);
            buffer.putInt(cameraField,3);
            var crc=new java.util.zip.CRC32();
            crc.update(bytes,0,bytes.length-Long.BYTES);
            buffer.putLong(bytes.length-Long.BYTES,crc.getValue());
        }
        var migrated=SaveGame.decode(bytes);
        assert migrated.cameraTurn == 12 && migrated.cameraX == m.cameraX;
        assert SaveGame.decode(SaveGame.encode(migrated)).cameraTurn == 12;
    }

    private static void intersectingHallFaces() {
        double diagonal=Math.sqrt(.5);
        assert Math.abs(TownHall.boxFront(diagonal,diagonal,0,0,30,30,0)-30/diagonal)<1e-8;
        assert Math.abs(TownHall.boxFront(diagonal,diagonal,0,0,30,30,30/diagonal))<1e-8;
        assert TownHall.boxFront(1,0,12,40,18,24,17)==64;
        double wall=71, towerCenter=65, radius=33;
        assert TownHall.roundFront(0,towerCenter,radius,0)>wall;
        assert TownHall.roundFront(0,towerCenter,radius,33)<wall;
        // A wall that cuts into a tower occludes its edge, not its near bulge.
        double crossing=Math.sqrt(radius*radius-Math.pow(wall-towerCenter,2));
        assert Math.abs(TownHall.roundFront(0,towerCenter,radius,crossing)-wall)<1e-8;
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
                for (int turn=0; turn<Camera.STEPS; turn++) {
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

        for (int turn = 0; turn < Camera.STEPS; turn++) {
            m.cameraTurn = turn;
            Camera camera = new Camera(m);
            Point center = camera.unproject(WORLD_W / 2, WORLD_H / 2);
            assert center.equals(anchor);
            Point p = camera.local(anchor.x + 60, anchor.y);
            if (turn % Camera.QUARTER == 0) {
                int q = turn/Camera.QUARTER;
                assert p.x == WORLD_W / 2 + east[q][0] && p.y == WORLD_H / 2 + east[q][1];
            } else assert p.distance(WORLD_W / 2,WORLD_H / 2) > 59;
            assert camera.unproject(p.x,p.y).distance(anchor.x+60,anchor.y) <= 1;
            assert camera.facing(0) == turn;
            assert camera.facing(11) == ((11 + turn) & 15);
            assert m.active() == worker && id == worker.id && worker.shownFacing == facing && worker.order == order;
            Rectangle area = camera.bounds();
            assert Math.abs(area.width-camera.spanX()) <= 3 && Math.abs(area.height-camera.spanY()) <= 3;
            for (Point vertex : camera.corners())
                assert vertex.x>=area.x && vertex.x<=area.x+area.width && vertex.y>=area.y && vertex.y<=area.y+area.height;
            if (turn == 4 || turn == 12) assert (camera.foot(worker) < camera.foot(other)) == (turn == 4);

            var map = camera.ground(base);
            var pixel = map.getTransform().transform(new Point2D.Double(anchor.x + 60,anchor.y),null);
            assert camera.world(new Point((int)Math.round(pixel.getX()),(int)Math.round(pixel.getY())))
                    .distance(anchor.x + 60,anchor.y) <= 2 : "cursor inverse at "+turn;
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
        m.cameraTurn = (m.cameraTurn + 1) & (Camera.STEPS-1);
        assert new Camera(m).bounds().equals(original);
        m.cameraTurn = 1;
        m.cameraX = -250;
        m.world.switchTo(1);
        assert m.cameraTurn == 1;
        m.world.switchTo(0);
        assert m.cameraX == -250 && m.cameraTurn == 1;
        assert SaveGame.decode(SaveGame.encode(m)).cameraX == -250;
        legacy(m);
        base.dispose();
    }

}
