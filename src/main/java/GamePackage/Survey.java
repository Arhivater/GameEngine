package GamePackage;

import java.awt.*;
import static GamePackage.Art.*;
import static GamePackage.Landscape.TILE;

class Survey {
    static void ground(Graphics2D g,Mission m)
    {
        Map map=m.map();
        int a=m.cameraX/TILE,b=m.cameraY/TILE;
        for(int x=a;x<Math.min(map.width,a+29);x++)
            for(int y=b;y<Math.min(map.height,b+13);y++)
            {
                int u=x*TILE,v=y*TILE,i=map.index(x,y);
                if(!map.known(0,x,y)) { box(g,0x080810,u,v,TILE,TILE); continue; }
                byte f=(byte)(map.memory[0][i]-1);
                if(map.depth==1)
                {
                    if(f>=Map.SOFT)
                    {
                        PixelArt.blocks(g,u,v,60,60,16,f==Map.SOFT ? 0x86513b:0x333140);
                        box(g,0x80080714,u,v+46,60,14);
                        if(f==Map.SOFT) diamond(g,BRASS,u+30,v+30,9);
                    }
                    else {
                        PixelArt.blocks(g,u,v,60,60,20,f==Map.LOOSE ? 0x513a2a:0x494353);
                        if(y>0 && map.memory[0][map.index(x,y-1)]>Map.SOFT)
                        {
                            box(g,0x79090815,u,v,60,16);
                            if(x%2==0) PixelArt.blocks(g,u+3,v-54,18,64,15,0x716054);
                        }
                        if(x==40 && y==30) title(g,"Руины перволюдей",u+30,v,15,GOLD);
                    }
                }
                else {
                    if(f==Map.FORD) PixelArt.blocks(g,u,v,60,60,15,0x6a7262);
                    if(map.altitude[x][y]>0) box(g,0x20dbad65,u,v,TILE,TILE);
                    if(y<map.height-1 && map.altitude[x][y]-map.altitude[x][y+1]>1)
                        PixelArt.blocks(g,u,v+32,60,28,12,0x553836);
                    if(f==Map.STEEP) for(int j=0;j<4;j++) box(g,0x956c48,u+14,v+16+j*7,32,3);
                }
                if(!map.visible(0,x,y)) box(g,0x97090b20,u,v,TILE,TILE);
            }
        for(Frontier.Gate gate:m.world.gates)
        {
            if(!map.known(0,gate.x,gate.y)) continue;
            int x=gate.x*TILE,y=gate.y*TILE;
            box(g,INK,x+6,y+6,48,48);
            for(int i=0;i<5;i++) box(g,PixelArt.shade(0xdeac65,-i*25),x+10+i*2,y+10+i*8,40-i*4,5);
            text(g,map.depth==0 ? "Спуск":"Выход",x+30,y+1,14,GOLD,true,false);
        }
    }

    static void chart(Graphics2D g,Mission m,int width,int height)
    {
        Map map=m.map();
        double sx=width/(double)map.width,sy=height/(double)map.height;
        for(int y=0;y<map.height;y++)
            for(int x=0;x<map.width;x++)
            {
                int i=map.index(x,y);
                boolean known=map.known(0,x,y);
                int u=(int)(x*sx),v=(int)(y*sy),w=(int)((x+1)*sx)-u,h=(int)((y+1)*sy)-v;
                if(!known) box(g,0x080810,u,v,w,h);
                else {
                    if(map.depth==1) box(g,map.memory[0][i]>Map.SOFT ? 0x332732:0x766472,u,v,w,h);
                    if(!map.visible(0,x,y)) box(g,0x990c091a,u,v,w,h);
                }
            }
        for(Frontier.Gate gate:m.world.gates)
            if(map.known(0,gate.x,gate.y)) diamond(g,0xe7cbfa,(gate.x+.5)*sx,(gate.y+.5)*sy,4);
    }
}
