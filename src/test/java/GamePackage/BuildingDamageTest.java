package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.HumanTierTest.*;
import static GamePackage.Technology.Tech.*;

class BuildingDamageTest {
    private static BufferedImage render(GameEntity e, int tick) {
        var image = new BufferedImage(330,430,BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(165-e.centerX()*30,287-e.centerY()*30);
        Workshop.structure(g,e,tick,new Camera(e.location.world.m));
        g.dispose();
        return image;
    }

    private static void check(GameEntity e, BufferedImage sheet, int row) {
        var poses = new HashSet<Integer>();
        int full = e.maxHealth();
        e.HitPoints = full;
        var original = render(e,32);
        for (int i=0; i<4; i++) {
            e.HitPoints = full*(4-i)/4;
            assert Regalia.health(e) == i;
            var frame = render(e,32);
            assert poses.add(ContactSheet.hash(frame)) : e.origin.name;
            if (i>=2) assert ContactSheet.hash(frame) != ContactSheet.hash(render(e,38));
            if (i == 3) {
                int missing = 0;
                for (int y=0; y<330; y++) for (int x=0; x<330; x++)
                    if ((original.getRGB(x,y)>>>24)>225 && (frame.getRGB(x,y)>>>24)<180) missing++;
                assert missing > 0 : e.origin.name + " " + e.location.world.m.cameraTurn;
            }
            if (sheet != null) {
                var g = sheet.createGraphics();
                Art.grad(g,0x263346,0x504434,i*330,row*430,330,430);
                g.drawImage(frame,i*330,row*430,null);
                g.dispose();
            }
        }
        e.HitPoints = full;
        assert ContactSheet.hash(original) == ContactSheet.hash(render(e,32));
    }

    public static void main(String[] args) throws Exception {
        for (int stage=2; stage<=3; stage++) {
            var poses = new HashSet<Integer>();
            for (int i=0; i<Animation.POSES; i++) {
                var image = new BufferedImage(112,112,BufferedImage.TYPE_INT_ARGB);
                var g = Art.brush(image);
                BuildingDamage.hearth(g,48,82,i,stage,1);
                g.dispose();
                assert poses.add(ContactSheet.hash(image)) : stage + "/" + i;
            }
        }
        Mission m = start(80);
        var sheet = new BufferedImage(1320,1290,BufferedImage.TYPE_INT_RGB);
        check(m.keep,sheet,0);
        research(m,m.keep,VOIVODESHIP);
        check(m.keep,sheet,1);
        research(m,place(m,Shop),ENGINEERING);
        research(m,m.keep,FORTRESS);
        check(m.keep,sheet,2);
        for (int faction=0; faction<3; faction++) {
            Mission match = Trials.start(faction,(faction+1)%3);
            for (var type : new GamePrototype[]{Keep,Camp,Field,Barracks,Shop,Shaft,Shrine,Lamp,Tower,Yard}) {
                var e = new GameEntity(type,match.GameMap,match.TheHuman,8,8,0,true);
                for (int a=0; a<4; a++) {
                    match.cameraTurn = a * Camera.QUARTER;
                    check(e,null,0);
                }
            }
        }
        ImageIO.write(sheet,"png",new File("build/hall-damage.png"));
        System.out.println("OK • four building health bands, three factions, all camera turns and T1–T3");
    }
}
