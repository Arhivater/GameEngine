package GamePackage;

import java.util.Random;
import static GamePackage.GamePrototype.*;

// Mission coordinates are cells. Roads, bridges and landmarks are shared
// by placement, terrain generation and the tactical map.
class Crossing {
    static final int WIDTH=80,HEIGHT=80, RIVER=39, MAIN=41;
    static final int[] bridges={29,MAIN,52};
    static final int[][] caches={{33,29},{46,52},{12,19},{66,65}};
    static final int[][] roads={
            {0,41,20,41,29,41,39,41,46,41,53,33,64,33,79,26},
            {29,41,25,39},{27,41,25,44},
            {23,41,28,34,32,29,40,29,48,29,53,33},
            {26,41,31,49,35,52,47,52,54,46,55,34},
            {32,29,24,21,12,19,4,8},{12,19,16,30,20,41,13,51,9,65,21,75},
            {31,49,25,59,12,62},{25,59,32,68,31,79},
            {48,29,48,18,57,9,72,5},{64,33,67,20,57,9},
            {54,46,63,51,66,65,75,73},{47,52,52,66,66,65}
    };

    static void river(Map map)
    {
        for(int y=0;y<map.height;y++)
        {
            boolean wet=y!=36;
            for(int bridge:bridges) if(Math.abs(y-bridge)<=1) wet=false;
            map.water[RIVER][y]=map.water[RIVER+1][y]=wet;
        }
    }

    private static boolean clear(int x, int y)
    {
        if(x>=44 && x<=49 && y>=28 && y<=35) return true;
        for(int[] p:Sites.positions) if(Math.abs(x-p[0])<4 && Math.abs(y-p[1])<4) return true;
        if(Math.abs(x-RIVER)<=2 || x>=23 && x<=46 && y>=37 && y<=45 ||
                x>=48 && x<=58 && y>=28 && y<=38 || x<2 || y<2 || x>=WIDTH-2 || y>=HEIGHT-2)
            return true;
        for(int[] road:roads)
            for(int i=2;i<road.length;i+=2)
                if(java.awt.geom.Line2D.ptSegDistSq(road[i-2],road[i-1],road[i],road[i+1],x,y)<3)
                    return true;
        return false;
    }

    // Level the north lane before applying any authored terrain. The cart must
    // be able to round the foundation even with the southern plots occupied.
    static void forecourt(Map surface, int size) {
        if (size <= 3) return;
        int left = 29-(size-1)/2;
        for (int x=left; x<=left+size; x++) {
            for (int y=42-size; y<43; y++) {
                surface.altitude[x][y] = 0;
                surface.floor[x][y] = Map.FLOOR;
            }
        }
    }

    static void populate(Mission m) { populate(m,643L); }

    static void populate(Mission m,long forestSeed)
    {
        m.keep=m.add(Keep,29-(m.hallSize-1)/2,43-m.hallSize);
        int front=m.keep.exitX();
        m.camp=m.add(Camp,51,32);
        m.rallyX=front+2;
        m.rallyY=41;
        m.TheHuman.Wood=120;
        m.TheHuman.Gold=60;
        m.add(Pine,25,43);
        m.add(Pine,24,43);
        m.add(Worker,m.keep.x-1,40);
        m.add(Worker,m.keep.x-1,42);
        m.select(m.add(Captain,front+1,41));
        m.add(Guard,front+1,42);
        m.add(Scout,m.hallSize == 3 ? front : front+2,m.keep.exitY()-1);
        m.add(Chief,51,35);
        m.add(Grunt,50,34);
        m.add(Grunt,54,36);
        for(int[] p:new int[][]{{29,37},{30,37},{35,38},{34,44},{35,44},{44,38},{45,38},
                {44,44},{45,44},{48,35},{55,30},{49,31},{33,26},{37,54}})
            if (m.GameMap.free(p[0],p[1])) m.add(Rock,p[0],p[1]);
        int north = m.hallSize == 3 ? 36 : 34;
        for(int[] p:new int[][]{{22,36},{23,37},{28,north},{33,north},{36,36},{27,m.hallSize==3 ? 45 : 46},{32,45},
                {37,44},{42,36},{43,37},{46,44},{47,30},{56,35},{57,34},{53,28}})
            if(m.GameMap.free(p[0],p[1]) && m.GameMap.free(p[0],p[1]+1)) m.add(Pine,p[0],p[1]);

        Random random=new Random(forestSeed);
        for(int i=0;i<215;i++)
        {
            int u=random.nextInt(WIDTH),v=random.nextInt(HEIGHT);
            GamePrototype type=i%3==0 ? Rock:Pine;
            for(int j=0;j<10;j++)
            {
                int x=u+random.nextInt(7)-3,y=v+random.nextInt(5)-2;
                if(clear(x,y) || clear(x,y+type.height-1)) continue;
                if(m.GameMap.free(x,y) && m.GameMap.free(x,y+type.height-1)) m.add(type,x,y);
            }
        }
        m.cameraX=32*Landscape.TILE-Game.WORLD_W/2+Landscape.TILE;
        m.cameraY=m.keep.centerY()*30-Game.WORLD_H/2-(Kingdom.human(m.keep) ? TownHall.focus(m.keep) : 0);
        m.say("Ива  •  Рабочему — ПКМ по золоту для стройки. Второму — по сосне. Найм на заставе.",9);
    }
}
