package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

public class KingdomSheet {
    public static void main(String[] args) throws Exception
    {
        Mission m=AcceptanceTest.site();
        Sprites sprites=new Sprites();
        BufferedImage im=new BufferedImage(1584,1150,BufferedImage.TYPE_INT_RGB);
        var g=im.createGraphics();
        grad(g,0x211c2c,0x0d1523,0,0,1584,1150);
        label(g,"ПЕРВОЕ КОРОЛЕВСТВО",42,57,32,GOLD);
        label(g,"16 направлений",44,94,20,PAPER);
        for(int i=0;i<16;i++)
            text(g,""+(i+1),365+i*76,95,16,MUTE,true,false);
        int n=0;
        for(var t:new GamePrototype[]{Worker,Guard,Archer,Sapper,Captain,Priest,Warden})
        {
            var e=m.add(t,20+n,36);
            int y=124+n*104;
            box(g,n%2==0 ? 0x312c37:0x242532,30,y,1524,98);
            g.drawImage(sprites.portrait(e,0),40,y+5,88,88,null);
            label(g,Trials.name(t,0),148,y+56,19,PAPER);
            for(int i=0;i<16;i++)
            {
                e.shownFacing=i;
                int x=365+i*76;
                oval(g,0x910e0b15,x,y+80,26,6);
                g.drawImage(sprites.sprite(e),x-Sprites.FOOT_X,y+80-Sprites.FOOT_Y,null);
            }
            n++;
        }
        var guard=MissionTest.find(m.TheHuman,Guard);
        for(int i=0;i<6;i++)
        {
            guard.HitPoints=new int[]{145,105,66,21,66,145}[i];
            guard.poisonUntil=i==4 ? 100:0;guard.rootUntil=i==4 ? 100:0;
            int x=54+i*253;
            g.drawImage(sprites.portrait(guard,0),x,894,204,204,null);
            text(g,new String[]{"Здоров","Лёгкая рана","Тяжёлая рана","Критическое","Яд и корни","После лечения"}[i],x+102,1128,18,GOLD,true,false);
        }
        g.dispose();
        ImageIO.write(im,"png",new File("build/roster.png"));
    }
}
