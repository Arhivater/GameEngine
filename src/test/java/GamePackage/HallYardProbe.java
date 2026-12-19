package GamePackage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Repeatable orbit of the same hall, with or without the preview flag. */
class HallYardProbe {
    private static BufferedImage render(Mission m, double heading, int clock, boolean caption, boolean gameScale) {
        var image = new BufferedImage(960, 640, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(image);
        Art.grad(g, 0x243039, 0x192129, 0, 0, 960, 640);
        double scale = gameScale ? .65 : .77;
        var scene = (Graphics2D)g.create();
        scene.translate(480, gameScale ? 430 : 474);
        scene.scale(scale, scale);
        var shadow = (Graphics2D)scene.create();
        Art.oval(shadow, 0x3c14151b, 6, 32, 192, 90);
        shadow.dispose();
        int half = new Camera(m).width(m.keep) / 2;
        TownHall.courtyard(scene, half, heading, clock, Regalia.health(m.keep), m.keep);
        TownHall.placeOnCourtyard(scene, half);
        TownHall.draw(scene, m.keep, heading, -1, clock, SideColors.PLAYERS);
        scene.dispose();
        if (caption) {
            g.setColor(new Color(0x2b353d));
            g.fillRoundRect(27, 24, 242, 98, 12, 12);
            Art.title(g, "Застава Т1", 148, 57, 25, Art.PAPER);
            Art.text(g, HallYard.ENABLED ? "Вариант 2 · Г-образный зал" : "Действующая модель",
                    148, 83, 15, Art.MUTE, true, false);
            Art.text(g, gameScale ? "Уменьшенный вид" : "Оборот в рендерере игры",
                    148, 105, 13, Art.MUTE, true, false);
        }
        g.dispose();
        return image;
    }

    private static void route(Graphics2D g, int color, int... path) {
        for (int i=0;i<path.length-2;i+=2)
            Art.line(g,color,1.8,path[i],path[i+1],path[i+2],path[i+3]);
        Art.oval(g,color,path[path.length-2],path[path.length-1],2.2,2.2);
    }

    private static java.awt.geom.Rectangle2D planRect(HallRooms.Room r) {
        return new java.awt.geom.Rectangle2D.Double(r.minU(),r.minV(),r.maxU()-r.minU(),r.maxV()-r.minV());
    }

    private static void auditWindows() {
        var rooms=new HallRooms.Room[]{HallRooms.HALL,HallRooms.COUNCIL,HallRooms.PANTRY,
                HallRooms.STAIRS,HallRooms.GRAIN,HallRooms.WORK,HallRooms.VESTIBULE,HallRooms.TOOL_BAY};
        int total=0;
        var basis=new TownHall.Projection(1,0);
        for (var face : HallRooms.Facade.values()) {
            assert basis.sin()==face.du && basis.cos()==face.dv : face;
            basis=basis.next();
        }
        for (var room:rooms) for (var face:HallRooms.Facade.values()) {
            int half=face.du!=0 ? room.halfV():room.halfU();
            int normal=face.du!=0 ? room.halfU():room.halfV();
            for (int center:HallRooms.windows(room,face)) {
                total++;
                // Include sill and shutters when checking the exterior strip.
                assert Math.abs(center)+10 < half : room.name()+" "+face;
                for (int x=center-10;x<=center+10;x++)
                    for (int clearance=0;clearance<=4;clearance++) {
                        int u=room.u()+face.du*(normal+clearance)+face.dv*x;
                        int v=room.v()+face.dv*(normal+clearance)-face.du*x;
                        for(var other:rooms)
                            assert room==other || u<other.minU() || u>other.maxU()
                                    || v<other.minV() || v>other.maxV()
                                    : room.name()+" "+face+" overlaps "+other.name();
                    }
            }
        }
        assert total==4 : "Four architecturally exposed glazed openings";
    }

    private static BufferedImage plan() {
        var image=new BufferedImage(960,640,BufferedImage.TYPE_INT_RGB);
        var g=Art.brush(image);
        Art.grad(g,0x243039,0x192129,0,0,960,640);
        Art.title(g,"Застава Т1 · Г-образный зал и двор",480,61,29,Art.PAPER);
        Art.text(g,"Схема архитектуры, не игровая карта",480,89,16,Art.MUTE,true,false);
        var map=(Graphics2D)g.create();
        map.translate(274,323);
        map.scale(1.76,1.76);
        Art.box(map,0x39464a,-117,-117,234,234);
        Art.frame(map,0x687974,-117,-117,234,234);
        int rim=HallRooms.PALISADE;
        Art.box(map,0x525545,-rim,-rim,2*rim,2*rim);
        Art.frame(map,0x987b60,-rim,-rim,2*rim,2*rim);
        Art.line(map,0x525545,1.6,-HallRooms.GATE_HALF,rim,HallRooms.GATE_HALF,rim);
        var rooms=new HallRooms.Room[]{HallRooms.HALL,HallRooms.VESTIBULE,HallRooms.PANTRY,HallRooms.STAIRS,
                 HallRooms.WORK,HallRooms.RECEIVING,HallRooms.WATER,HallRooms.GRAIN,HallRooms.TIMBER,HallRooms.TURN,HallRooms.PREP,HallRooms.TOOL_BAY};
        int[] fills={0x916353,0x9b775e,0x715b4b,0x635653,0x496b63,0x646e6b,0x4d666d,0x655b49,0x80734f,0x726857,0x85774d,0x8c694d};
        var hall=new java.awt.geom.Area(planRect(HallRooms.HALL));
        hall.add(new java.awt.geom.Area(planRect(HallRooms.COUNCIL)));
        map.setColor(Art.color(fills[0]));
        map.fill(hall);
        map.setColor(Art.color(0xcfac87));
        map.setStroke(new java.awt.BasicStroke(1));
        map.draw(hall);
        for(int i=1;i<rooms.length;i++) {
            var r=rooms[i];
            Art.box(map,fills[i],r.minU(),r.minV(),r.maxU()-r.minU(),r.maxV()-r.minV());
            Art.frame(map,0xcfac87,r.minU(),r.minV(),r.maxU()-r.minU(),r.maxV()-r.minV());
        }
        route(map,0xffcf81,0,112,0,67,0,38,-3,-47,53,-47);
        route(map,0xd1a66e,0,92,55,92,55,57,55,29);
        route(map,0xacb9a2,0,81,-43,81,-44,35,-76,35,-76,5);
        route(map,0xc0ad8f,-23,-39,-49,-39);
        var apron=HallRooms.GRAIN_APRON;
        Art.box(map,0xa89073,apron.minU(),apron.minV(),apron.maxU()-apron.minU(),apron.maxV()-apron.minV());
        route(map,0xd1a66e,36,HallRooms.GRAIN.v(),7,HallRooms.GRAIN.v(),HallRooms.GRAIN.maxU(),HallRooms.GRAIN.v());
        var step=HallRooms.TOOL_STEPS;
        Art.box(map,0xa89073,step.minU(),step.minV(),step.maxU()-step.minU(),step.maxV()-step.minV());
        for(int v=step.minV()+4;v<step.maxV();v+=4)
            Art.line(map,0x615044,.9,step.minU(),v,step.maxU(),v);
        for(int i=0;i<rooms.length;i++) {
            var r=rooms[i];
            int x=r.u()+(i==2 ? -7:8),v=r.v()+(i==1 ? -1:-3);
            Art.oval(map,0x2b3136,x,v,5,5);
            Art.text(map,Integer.toString(i+1),x,v+3,8,Art.PAPER,true,false);
        }
        Art.oval(map,0x2b3136,61,-56,5,5);
        Art.text(map,"1",61,-53,8,Art.PAPER,true,false);
        map.dispose();
        String[] meaning={"Общий зал с нишей совета","Сени и главная дверь","Кладовая с боковой дверью",
                "Лестничная башня","Рабочий навес","Разгрузка","Водосборный угол",
                "Крытый задний склад","Помост для леса","Разворот телеги","Подготовка леса","Каморка инструментов"};
        for(int i=0;i<meaning.length;i++) {
            int y=126+i*37;
            Art.oval(g,fills[i],565,y-6,13,13);
            Art.text(g,Integer.toString(i+1),565,y,14,Art.PAPER,true,false);
            Art.text(g,meaning[i],590,y,16,Art.PAPER,false,false);
        }
        Art.text(g,"Площадка 6×6 • проход к главной двери открыт",480,587,17,Art.MUTE,true,false);
        g.dispose();
        return image;
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        int count = Integer.parseInt(args[1]);
        boolean caption = Arrays.asList(args).contains("caption");
        boolean gameScale = Arrays.asList(args).contains("small");
        if (Arrays.asList(args).contains("plan")) {
            Files.createDirectories(out);
            ImageIO.write(plan(),"png",out.resolve("plan.png").toFile());
            return;
        }
        Mission m = Trials.start(0, 2);
        if (Arrays.asList(args).contains("red")) m.playerLivery = TeamLivery.RED;
        if (Arrays.asList(args).contains("damage")) m.keep.inflictDamage(m.keep.maxHealth() * 3 / 4);
        int x = m.keep.exitX(), y = m.keep.exitY();
        assert m.keep.width() == 6 && m.keep.height() == 6 && m.GameMap.free(x, y);
        if (HallYard.ENABLED) {
            auditWindows();
            var bay=HallRooms.TOOL_BAY;
            assert bay.maxV()<HallRooms.VESTIBULE.maxV() && bay.maxU()<0;
            assert bay.minV()<HallRooms.WORK.maxV() && bay.maxU()>HallRooms.VESTIBULE.minU();
            var stairs=HallRooms.TOOL_STEPS;
            assert stairs.minV()==bay.maxV() && stairs.u()==bay.u();
            assert stairs.maxU()<=-25 && stairs.minU()>HallRooms.TIMBER.maxU();
            assert stairs.maxV()<HallRooms.TURN.minV();
            assert TownHall.toolRoofHeight(bay.maxU())<TownHall.toolRoofHeight(bay.minU());
            assert HallRooms.VESTIBULE.minV()==HallRooms.HALL.maxV();
            assert HallRooms.VESTIBULE.u()==0 && HallRooms.VESTIBULE.maxV()==46;
            assert HallRooms.PANTRY.minU()<=HallRooms.HALL.maxU();
            assert HallRooms.STAIRS.maxU()>HallRooms.HALL.minU();
            assert HallRooms.PANTRY.maxV()<HallRooms.RECEIVING.minV();
            assert HallRooms.RECEIVING.minU()>30 && HallRooms.WORK.maxU()<-30;
            assert HallRooms.COUNCIL.minU()<HallRooms.HALL.maxU();
            assert HallRooms.COUNCIL.maxV()<HallRooms.HALL.maxV();
            assert HallRooms.COUNCIL.maxU()>HallRooms.HALL.maxU();
            assert HallRooms.COUNCIL.minV()<HallRooms.HALL.minV();
            var ramp=HallRooms.GRAIN_APRON;
            assert ramp.minU()==HallRooms.GRAIN.maxU() && ramp.v()==HallRooms.GRAIN.v();
            assert ramp.minV()>HallRooms.GRAIN.minV() && ramp.maxV()<HallRooms.GRAIN.maxV();
            assert ramp.maxU()<HallRooms.WATER.minU();
            assert ramp.maxV()<HallRooms.COUNCIL.minV();
            assert HallRooms.GRAIN.minV()>-HallRooms.PALISADE;
            assert HallRooms.RECEIVING.maxU()<HallRooms.PALISADE;
            assert HallRooms.TURN.maxV()<HallRooms.PALISADE && HallRooms.TURN.minV()>HallRooms.VESTIBULE.maxV();
        }
        byte[] before = SaveGame.encode(m);
        Files.createDirectories(out);
        for (int i = 0; i < count; i++) {
            double heading = 2.5 + 16 * i / (double)count;
            int clock = i * 4 / 5;
            ImageIO.write(render(m, heading, clock, caption, gameScale), "png", out.resolve("%03d.png".formatted(i)).toFile());
        }
        assert m.keep.exitX() == x && m.keep.exitY() == y && m.GameMap.free(x, y);
        assert Arrays.equals(before, SaveGame.encode(m)) : "Preview mutated the match";
        System.out.println("OK — " + count + " actual projected frames, 6×6 and exit unchanged, drawing preserved the save bytes");
    }
}
