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
        double scale = gameScale ? .65 : .82;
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
            Art.text(g, HallYard.ENABLED ? "Вариант 2 · планировка" : "Действующая модель",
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

    private static BufferedImage plan() {
        var image=new BufferedImage(960,640,BufferedImage.TYPE_INT_RGB);
        var g=Art.brush(image);
        Art.grad(g,0x243039,0x192129,0,0,960,640);
        Art.title(g,"Застава Т1 · план помещений",480,61,31,Art.PAPER);
        Art.text(g,"Схема архитектуры, не игровая карта",480,90,16,Art.MUTE,true,false);
        var map=(Graphics2D)g.create();
        map.translate(274,322);
        map.scale(1.76,1.76);
        Art.box(map,0x3c4748,-117,-117,234,234);
        Art.frame(map,0x687974,-117,-117,234,234);
        Art.box(map,0x4e5243,-70,-70,140,140);
        Art.frame(map,0x8b6a51,-71,-71,142,142);
        var rooms=new HallRooms.Room[]{HallRooms.HALL,HallRooms.VESTIBULE,HallRooms.PANTRY,HallRooms.STAIRS,
                HallRooms.WORK,HallRooms.RECEIVING,HallRooms.WATER};
        int[] fills={0x8d6351,0x9b775e,0x715b4b,0x635653,0x4e6d65,0x596668,0x4d666d};
        for(int i=0;i<rooms.length;i++) {
            var r=rooms[i];
            Art.box(map,fills[i],r.minU(),r.minV(),r.maxU()-r.minU(),r.maxV()-r.minV());
            Art.frame(map,0xcfac87,r.minU(),r.minV(),r.maxU()-r.minU(),r.maxV()-r.minV());
        }
        route(map,0xffcf81,0,112,0,67,0,37,0,-12);
        route(map,0xd1a66e,0,58,54,58,54,36,54,19);
        route(map,0xacb9a2,0,66,-49,66,-49,1,-77,1);
        route(map,0xc0ad8f,-23,-39,-49,-39);
        for(int i=0;i<rooms.length;i++) {
            var r=rooms[i];
            int x=r.u()+(i==2 ? -7:8),v=r.v()+(i==1 ? -1:-3);
            Art.oval(map,0x2b3136,x,v,5,5);
            Art.text(map,Integer.toString(i+1),x,v+3,8,Art.PAPER,true,false);
        }
        map.dispose();
        String[] meaning={"Общий зал", "Сени и главная дверь", "Кладовая с боковой дверью",
                "Лестничная башня от земли", "Рабочий навес с верстаком",
                "Площадка разгрузки", "Водосборный угол"};
        for(int i=0;i<meaning.length;i++) {
            int y=167+i*43;
            Art.oval(g,fills[i],565,y-6,13,13);
            Art.text(g,Integer.toString(i+1),565,y,14,Art.PAPER,true,false);
            Art.text(g,meaning[i],590,y,18,Art.PAPER,false,false);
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
            assert HallRooms.VESTIBULE.minV()==HallRooms.HALL.maxV();
            assert HallRooms.VESTIBULE.u()==0 && HallRooms.VESTIBULE.maxV()==46;
            assert HallRooms.PANTRY.minU()<=HallRooms.HALL.maxU();
            assert HallRooms.STAIRS.maxU()>HallRooms.HALL.minU();
            assert HallRooms.PANTRY.maxV()<HallRooms.RECEIVING.minV();
            assert HallRooms.RECEIVING.minU()>30 && HallRooms.WORK.maxU()<-30;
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
