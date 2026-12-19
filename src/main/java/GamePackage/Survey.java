package GamePackage;

import java.awt.*;
import static GamePackage.Art.*;
import static GamePackage.Landscape.TILE;

class Survey {
    // Clip every animated world pass to cells seen now. Neither terrain
    // animation nor a glow may repaint the frozen reconnaissance snapshot.
    static void clipSight(Graphics2D g,Mission m)
    {
        Map map=m.map();
        Rectangle clip=Camera.clip(g,map);
        int a=clip.x/TILE,b=clip.y/TILE;
        if(clip.isEmpty()) return;
        int right=Math.min(map.width,(clip.x+clip.width)/TILE+2);
        int bottom=Math.min(map.height,(clip.y+clip.height)/TILE+2);
        var path=new java.awt.geom.Path2D.Float();
        int end=right;
        for(int y=b;y<bottom;y++)
        {
            int x=a;
            while(x<end)
            {
                while(x<end && !map.visible(0,x,y)) x++;
                int start=x;
                while(x<end && map.visible(0,x,y)) x++;
                if(start<x) path.append(new Rectangle(start*TILE,y*TILE,(x-start)*TILE,TILE),false);
            }
        }
        g.clip(path);
    }

    static void ground(Graphics2D g,Mission m,SideColors colors)
    {
        Map map=m.map();
        Rectangle clip=Camera.clip(g,map);
        int a=clip.x/TILE,b=clip.y/TILE;
        if(clip.isEmpty()) return;
        int right=Math.min(map.width,(clip.x+clip.width)/TILE+2);
        int bottom=Math.min(map.height,(clip.y+clip.height)/TILE+2);
        Camera camera=new Camera(m);
        for(int x=a;x<right;x++)
            for(int y=b;y<bottom;y++)
            {
                int u=x*TILE,v=y*TILE,i=map.index(x,y);
                if(!map.known(0,x,y)) { box(g,0x080810,u,v,TILE,TILE); continue; }
                byte f=(byte)(map.memory[0][i]-1);
                if(map.depth==1)
                {
                    if(f>=Map.SOFT)
                    {
                        PixelArt.blocks(g,u,v,60,60,16,f==Map.SOFT ? 0x86513b:0x333140);
                        if(y+1<map.height && map.known(0,x,y+1) && map.memory[0][map.index(x,y+1)]<=Map.SOFT) {
                            poly(g,0x665870,u,v+15,u+12,v,u+60,v,u+49,v+15);
                            line(g,0xaa8873,2,u,v+15,u+49,v+15);
                            poly(g,0x231e31,u+49,v+15,u+60,v,u+60,v+45,u+49,v+60);
                            for(int k=0;k<4;k++) line(g,0x433849,2,u+49,v+17+11*k,u+60,v+2+11*k);
                        }
                        box(g,0x80080714,u,v+46,60,14);
                        if(f==Map.SOFT) diamond(g,BRASS,u+30,v+30,9);
                        int test=m.logistics.tested[i];
                        if(test!=0)
                        {
                            diamond(g,INK,u+30,v+24,15);
                            viewText(g,camera,test==1 ? "×":test==2 ? "?":"+",u+30,v+30,20,test==3 ? GOLD:PAPER);
                        }
                    }
                    else {
                        PixelArt.blocks(g,u,v,60,60,20,f==Map.LOOSE ? 0x513a2a:0x494353);
                        if(y>0 && map.memory[0][map.index(x,y-1)]>Map.SOFT)
                        {
                            box(g,0x79090815,u,v,60,16);
                            if(x%2==0) PixelArt.blocks(g,u+3,v-54,18,64,15,0x716054);
                        }
                        if(f==Map.LOOSE)
                            for(int j=0;j<4;j++) line(g,0xcca150,3,u+10+j*10,v+15,u+16+j*10,v+43);
                        if(f==Map.NARROW) for(int j:new int[]{0,48}) PixelArt.blocks(g,u+j,v,12,60,8,0x74605c);
                        if(y==m.galleryY() && Math.abs(x-m.galleryX())<=2)
                        {
                            box(g,0x0b253a,u,v,60,60);
                            for(int j=0;j<6;j++)
                            {
                                int offset=(j*31+x*13+(map.visible(0,x,y) ? m.tick/3:0))%46;
                                box(g,0x447fa2,u+offset,v+2+j*10,12,2);
                            }
                            for(int j=0;j<6;j++)
                            {
                                box(g,0x301f1d,u+j*10,v+6,10,49);
                                box(g,j%2==0 ? 0x795044:0x9d6750,u+j*10,v+6,9,47);
                                box(g,BRASS,u+j*10+2,v+9,3,2);
                            }
                            for(int j:new int[]{3,50})
                            {
                                box(g,0x38222a,u,v+j,60,7);
                                box(g,0xb87947,u,v+j,60,2);
                            }
                        }
                        if(x==m.galleryX() && y==m.vaultY()) viewText(g,camera,"Руины перволюдей",u+30,v,15,GOLD);
                    }
                }
                else {
                    if(f==Map.NARROW)
                    {
                        box(g,0x162638,u,v,60,60);
                        for(int j=0;j<4;j++) for(int k=0;k<10;k++)
                        {
                            int tx=u+k*6,ty=v+13+10*j+(int)(5*Math.sin(k*.62+j*2));
                            box(g,0x271724,tx,ty,7,10);
                            box(g,j%2==0 ? 0x976441:0x669045,tx,ty,7,6);
                            if(k==j*2) diamond(g,0xbecc68,tx,ty,4);
                        }
                    }
                    if(f==Map.FORD) PixelArt.blocks(g,u,v,60,60,15,0x6a7262);
                    if(map.altitude[x][y]>0) box(g,0x20dbad65,u,v,TILE,TILE);
                    if(y<map.height-1 && map.altitude[x][y]-map.altitude[x][y+1]>1)
                        PixelArt.blocks(g,u,v+32,60,28,12,0x553836);
                    if(f==Map.STEEP) for(int j=0;j<4;j++) box(g,0x956c48,u+14,v+16+j*7,32,3);
                }
                if(map.tracked(0,x,y))
                    for(int j=0;j<3;j++)
                    {
                        int tx=u+16+j*11,ty=v+31-j*6+7*(j%2);
                        box(g,INK,tx,ty,8,14);
                        box(g,0xedd882,tx+1,ty+1,6,6);
                        box(g,0xb6cb6b,tx+1,ty+9,6,4);
                    }
                if(!map.visible(0,x,y))
                {
                    GamePrototype t=map.remembered(i);
                    if(t!=null)
                    {
                        int saved=map.silhouettes[i];
                        if (t==GamePrototype.Ruins) {
                            PixelArt.blocks(g,u,v,TILE,TILE,14,0x645148);
                            BuildingDamage.rubble(g,u+30,v+37,2,.83);
                        }
                        else if(saved!=0)
                        {
                            Player owner=(saved&Map.SEEN_NEUTRAL)!=0 ? m.nature:(saved&256)!=0 ? m.enemy:m.TheHuman;
                            var copy=new GameEntity(t,map,owner,
                                    x-(saved&3)-((saved>>9)&4),y-((saved>>2)&3)-((saved>>10)&4),(saved>>4)&3,true);
                            copy.building=(saved&64)!=0 ? Sites.TIME:0;
                            copy.plinth=(saved&512)!=0;
                            if((saved&128)!=0) copy.HitPoints=1;
                            Graphics2D cell=(Graphics2D)g.create();
                            cell.clipRect(u,v,TILE,TILE);
                            Graphics2D silhouette=camera.upright(cell,copy.centerX()*30,copy.centerY()*30);
                            Workshop.structure(silhouette,copy,0,camera,colors);
                            silhouette.dispose();
                            cell.dispose();
                        }
                        else PixelArt.blocks(g,u,v,TILE,TILE,14,0x825c43);
                    }
                    box(g,0x97090b20,u,v,TILE,TILE);
                }
            }
        for(int i=a;i<right;i++)
            for(int j=b;j<bottom;j++)
        {
            if(!map.remembersGate(0,i,j)) continue;
            var gate=m.world.gateAt(i,j);
            if(map.depth==0 && map.visible(0,i,j) && gate!=null && gate.mine!=null &&
                    Kingdom.human(gate.mine) && gate.mine.building==0) continue;
            int x=i*TILE,y=j*TILE;
            box(g,INK,x+6,y+6,48,48);
            for(int k=0;k<5;k++) box(g,PixelArt.shade(0xdeac65,-k*25),x+10+k*2,y+10+k*8,40-k*4,5);
            viewText(g,camera,map.depth==0 ? "Спуск":"Выход",x+30,y+1,14,GOLD);
        }
    }

    private static void viewText(Graphics2D g,Camera camera,String title,int x,int y,int size,int color) {
        Graphics2D label=camera.upright(g,x,y+14);
        text(label,title,x,y,size,color,true,false);
        label.dispose();
    }

    private static java.awt.image.BufferedImage fog;
    static void chart(Graphics2D g,Mission m,int width,int height)
    {
        Map map=m.map();
        if(fog==null || fog.getWidth()!=map.width || fog.getHeight()!=map.height)
            fog=new java.awt.image.BufferedImage(map.width,map.height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        double sx=width/(double)map.width,sy=height/(double)map.height;
        for(int y=0;y<map.height;y++)
            for(int x=0;x<map.width;x++)
            {
                int i=map.index(x,y),c=0xff080810;
                if(map.known(0,x,y))
                {
                    boolean live=map.visible(0,x,y);
                    if(map.depth==0) c=live ? 0:0x990c091a;
                    else c=map.memory[0][i]>Map.SOFT ? (live ? 0xff493940:0xff201a28):(live ? 0xff897987:0xff433849);
                    if(!live && map.remembered(i)!=null) c=0xff957760;
                }
                fog.setRGB(x,y,c);
            }
        g.drawImage(fog,0,0,width,height,null);
        for(int i=0;i<map.objects[0].length;i++)
            if((map.objects[0][i]&64)!=0) diamond(g,0xe7cbfa,(i%map.width+.5)*sx,(i/map.width+.5)*sy,4);
    }
}
