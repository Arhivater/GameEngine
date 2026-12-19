package GamePackage;

import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GameEntity.Motion.*;

final class IvaRigTest {
    private static int hash(BufferedImage image) {
        return Arrays.hashCode(image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth()));
    }

    private static void lengths(IvaRig.Limb limb,double expected) {
        assert Math.abs(limb.root().to(limb.joint()).length()-expected)<1e-8 : limb;
        assert Math.abs(limb.joint().to(limb.end()).length()-expected)<1e-8 : limb;
    }

    public static void main(String[] args) throws Exception {
        var mission=new Mission();
        var iva=mission.TheHuman.PlayerEntity.stream().filter(e->e.origin==GamePrototype.Scout).findFirst().orElseThrow();
        var sprites=new Sprites();
        var directions=new HashSet<Integer>();
        for (int facing=0;facing<16;facing++) {
            mission.cameraTurn=facing;
            var camera=new Camera(mission);
            var expected=IvaRig.draw(IDLE,IdleAct.pose(iva,mission.tick).breath(),false,0,0,camera.unitFacing(iva));
            assert hash(sprites.sprite(iva,0,camera))==hash(expected);
            directions.add(hash(expected));
            for (var clip:new GameEntity.Motion[]{IDLE,WALK,ATTACK}) {
                int frames=clip==IDLE?16:48;
                var changes=new HashSet<Integer>();
                for (int i=0;i<frames;i++) {
                    var p=IvaRig.pose(clip,i,true,0,i);
                    for (var leg:p.legs()) lengths(leg,13.3);
                    lengths(p.left(),11);
                    lengths(p.right(),11);
                    assert p.left().end().equals(p.bow());
                    if (clip==ATTACK && i>=10 && i<16) {
                        assert p.right().end().to(p.nock()).length()<1e-8;
                        assert p.nock().to(p.arrow()).length()<1e-8;
                    }
                    var sprite=IvaRig.render(p,facing,true);
                    assert !HumanAnimationTest.border(sprite) : facing+"/"+clip+"/"+i;
                    changes.add(hash(sprite));
                }
                assert changes.size()>=8 : facing+"/"+clip;
            }
        }
        assert directions.size()==16;
        var sheet=new BufferedImage(1020,660,BufferedImage.TYPE_INT_RGB);
        var g=Art.brush(sheet);
        g.setColor(new Color(0x26323b));
        g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif",Font.BOLD,22));
        g.drawString("Ива · отдельная модель",32,34);
        g.drawString("Тело без плаща, лука и колчана",32,72);
        g.drawString("Лук, колчан и хват на той же модели",32,354);
        for (int k=0;k<4;k++) {
            int facing=4+k*3;
            var bare=IvaRig.pose(IDLE,0,false,0,0);
            var equipped=IvaRig.pose(ATTACK,15,false,0,15);
            for (int row=0;row<2;row++) {
                var cell=(java.awt.Graphics2D)g.create();
                cell.translate(140+k*245,300+row*292);
                cell.scale(3,3);
                cell.drawImage(IvaRig.render(row==0?bare:equipped,facing,row!=0),-Sprites.FOOT_X,-Sprites.FOOT_Y,null);
                cell.dispose();
            }
        }
        g.dispose();
        Files.createDirectories(Path.of("build"));
        ImageIO.write(sheet,"png",Path.of("build/iva-rig.png").toFile());
        System.out.println("Iva: Crossing renderer, 16 directions, fixed limbs, bow anchors, idle/walk/shot coverage.");
    }
}
