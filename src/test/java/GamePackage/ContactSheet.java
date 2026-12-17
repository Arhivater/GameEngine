package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Art.*;

public class ContactSheet {
    static int hash(BufferedImage image)
    {
        int w=image.getWidth(),h=image.getHeight();
        return java.util.Arrays.hashCode(image.getRGB(0,0,w,h,null,0,w));
    }

    public static void main(String[] args) throws Exception
    {
        Sprites art=new Sprites();
        BufferedImage sheet=new BufferedImage(1480,1140,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=brush(sheet);
        box(g,INK,0,0,1480,1140);
        label(g,"ТЕСИЛИСЕТ    /    ПЕРЕПРАВА",30,42,22,GOLD);
        label(g,"16 направлений   •   22,5°   /   якорь у ног",940,42,18,PAPER);
        int row=0;
        for(GamePrototype type:new GamePrototype[]{Captain,Guard,Archer,Worker,Scout,Grunt,Chief})
        {
            int y=74+105*row++;
            box(g,row%2==0 ? 0x513328:0x714734,154,y,1300,103);
            g.drawImage(art.portrait(type,0),35,y,98,98,null);
            assert hash(art.portrait(type,0))!=hash(art.portrait(type,66));
            for(GameEntity.Motion motion:GameEntity.Motion.values())
            {
                HashSet<Integer> dirs=new HashSet<>();
                for(int d=0;d<16;d++)
                {
                    HashSet<Integer> poses=new HashSet<>();
                    for(int f=0;f<Animation.POSES;f++)
                    {
                        BufferedImage image=art.sprite(type,d,motion,f);
                        assert image==art.sprite(type,d,motion,f);
                        int w=image.getWidth(),h=image.getHeight();
                        for(int x=0;x<w;x+=2)
                            assert (image.getRGB(x,0)|image.getRGB(x,h-1))==0 : type.name+" "+motion;
                        for(int v=0;v<h;v+=2)
                            assert (image.getRGB(0,v)|image.getRGB(w-1,v))==0 : type.name+" "+motion;
                        int hash=hash(image);
                        poses.add(hash);
                        if(f==2) dirs.add(hash);
                        if(f==0 && motion==GameEntity.Motion.IDLE)
                        {
                            int x=195+81*d;
                            oval(g,0x55232921,x,y+76,21,6);
                            g.drawImage(image,x-Sprites.FOOT_X,y+76-Sprites.FOOT_Y,null);
                        }
                        if(type==Captain && motion==GameEntity.Motion.HEAL ||
                                type==Worker && motion==GameEntity.Motion.WORK ||
                                type==Archer && motion==GameEntity.Motion.WALK ||
                                type==Grunt && motion==GameEntity.Motion.ATTACK)
                            if((d==1 || d==7) && (f&1)==0)
                                g.drawImage(image,194-Sprites.FOOT_X+81*(f/2)+(d==1 ? 0:648),810+76*(motion.ordinal()-1),null);
                    }
                    assert motion==GameEntity.Motion.IDLE || poses.size()>=4 : type.name+" "+motion;
                }
                assert dirs.size()==16 : type.name+" "+motion+" "+dirs.size();
            }
        }
        for(int i=0;i<4;i++) label(g,new String[]{"Шаг","Работа","Атака","Перевязка"}[i],30,880+76*i,16,PAPER);
        g.dispose();
        ImageIO.write(art.portrait(Captain,0),"png",new File("build/icon.png"));
        ImageIO.write(sheet,"png",new File("build/frames.png"));
    }
}
