package GamePackage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import static GamePackage.GamePrototype.*;

// A map code describes the strategic graph. Terrain and props use independent
// streams so neither combat nor a new sprite changes the roads or gold sites.
final class Skirmish {
    static final int GENERATION=1, ATTEMPTS=8;
    final int size,seed,mid,row,west,east,left,right,landing,hall,ruins,turn,southX,southY,ford;
    final int[] bridges;
    final int[][] caches,deposits;
    final List<int[]> paths=new ArrayList<>();
    final boolean[][] clear;
    final int[][] ridges;
    final int[] approach=new int[2];

    Skirmish(int size,int seed)
    {
        if(size!=112 && size!=128) throw new IllegalArgumentException("Размер стычки");
        this.size=size;
        this.seed=seed;
        Random r=new Random(seed*105943L+size);
        mid=size/2;
        row=mid+r.nextInt(13)-6;
        west=mid-18-r.nextInt(6);east=2*mid-west;
        left=west+6+r.nextInt(2);right=2*mid-left;
        landing=row-3-r.nextInt(2);
        hall=landing-5-r.nextInt(4);
        ruins=hall-5-r.nextInt(3);
        turn=left+3+r.nextInt(4);
        southX=mid+(r.nextBoolean() ? 5:-5);
        southY=row+13+r.nextInt(6);
        bridges=new int[]{row-14-r.nextInt(8),row,row+15+r.nextInt(7)};
        ford=row+(r.nextBoolean() ? 7:-7);
        int outer=7+r.nextInt(6),upper=6+r.nextInt(4),lower=size-10-r.nextInt(4);
        // Both expansion mines on each flank use the same haul distance.
        deposits=new int[][]{{west-5,row-3},{east+4,row-3},
                {outer,upper},{size-outer-2,upper},{outer,lower},{size-outer-2,lower},
                {mid+(r.nextBoolean() ? 5:-7),bridges[0]-5}};
        caches=new int[][]{{mid-5,bridges[0]},{mid+5,bridges[2]},
                {outer+5,row},{size-outer-5,row},{mid-4,9},{mid+4,size-9}};
        clear=new boolean[size][size];
        road(2,row,west,row,mid,row,east,row,size-3,row);
        for(int sign:new int[]{-1,1})
        {
            int home=sign<0 ? west:east,gate=sign<0 ? left:right;
            int edge=sign<0 ? outer:size-outer-2;
            reserve(home,row,9);
            road(home,row,gate,landing,mid+sign*3,bridges[0],mid,bridges[0]);
            road(home,row,mid+sign*9,row+9,mid+sign*5,bridges[2],mid,bridges[2]);
            road(edge,upper,home,bridges[0],home,row,home,bridges[2],edge,lower);
            road(edge,upper,edge,row,edge,lower);
            road(edge,upper,mid+sign*4,9,mid+sign*5,bridges[0]);
            road(edge,lower,mid+sign*4,size-9,mid+sign*5,bridges[2]);
            road(home,row,mid+sign*3,ford,mid,ford);
        }
        road(southX,southY,southX,bridges[2]);
        reserve(southX,southY,4);
        reserve(right+4,hall,3);
        for(int[] p:deposits) reserve(p[0],p[1],4);
        for(int[] p:caches) reserve(p[0],p[1],2);
        ridges=new int[size/3][3];
        for(int[] ridge:ridges)
        {
            ridge[0]=r.nextInt(size);ridge[1]=r.nextInt(size);ridge[2]=5+r.nextInt(8);
        }
    }

    private void reserve(int x,int y,int r)
    {
        for(int i=Math.max(0,x-r);i<=Math.min(size-1,x+r);i++)
            for(int j=Math.max(0,y-r);j<=Math.min(size-1,y+r);j++) clear[i][j]=true;
    }

    private void road(int... p)
    {
        paths.add(p);
        for(int i=2;i<p.length;i+=2)
        {
            int dx=p[i]-p[i-2],dy=p[i+1]-p[i-1];
            int n=Math.max(1,Math.max(Math.abs(dx),Math.abs(dy)));
            for(int j=0;j<=n;j++)
                reserve(p[i-2]+Math.round(dx*j/(float)n),p[i-1]+Math.round(dy*j/(float)n),1);
        }
    }

    void terrain(Frontier world)
    {
        Map s=world.m.GameMap,c=world.cave;
        for(byte[] cells:c.floor) Arrays.fill(cells,Map.BEDROCK);
        for(int[] p:ridges)
        {
            int r=p[2];
            for(int x=Math.max(0,p[0]-r);x<=Math.min(size-1,p[0]+r);x++)
                for(int y=Math.max(0,p[1]-r);y<=Math.min(size-1,p[1]+r);y++)
                {
                    if(clear[x][y] || Math.abs(x-mid)<3) continue;
                    int d=r-(int)Math.hypot(x-p[0],y-p[1]);
                    if(d<=0) continue;
                    int h=d==1 ? 1:d<4 ? 2:3;
                    if(y<p[1] && x<p[0]) h=3;
                    s.altitude[x][y]=(byte)Math.max(h,s.altitude[x][y]);
                    if(h>=2 && (x+y)%5==0) s.floor[x][y]=Map.STEEP;
                }
        }
        for(int y=0;y<size;y++)
        {
            boolean wet=y!=ford;
            for(int b:bridges) if(Math.abs(y-b)<=1) wet=false;
            for(int x=mid-1;x<=mid;x++)
            {
                s.water[x][y]=wet;
                if(y==ford) s.floor[x][y]=Map.FORD;
            }
        }
        for(int x=mid-12;x<=mid+12;x++)
            if(Math.abs(x-mid)>2) for(int j=7;j<11;j++) s.floor[x][row+j]=Map.MUD;
        for(int b:new int[]{west,east}) for(int x=b-3;x<=b+3;x++)
            for(int y=row+3;y<=row+4;y++) s.altitude[x][y]=1;
        for(int sign:new int[]{-1,1})
        {
            int x=sign<0 ? left:right,k=sign<0 ? turn:2*mid-turn;
            world.gate(x,landing,null);
            world.tunnel(x,landing,k,landing);
            world.tunnel(k,landing,k,hall);
            world.tunnel(x,hall,mid,hall);
            world.tunnel(x,landing,x,hall);
            c.floor[x][hall+2]=Map.SOFT;
            // A narrow gallery is a second way into the vault for stretchers.
            int shortcut=mid+sign*4;
            world.tunnel(shortcut,hall,shortcut,ruins);
            world.tunnel(shortcut,ruins,mid,ruins);
            c.floor[shortcut][hall-2]=Map.NARROW;
            c.floor[shortcut][ruins+1]=Map.SOFT;
        }
        for(int i=mid-2;i<=mid+2;i++) world.tunnel(i,ruins-1,i,ruins+1);
        for(int i=mid-3;i<=mid+3;i++) world.tunnel(i,hall-1,i,hall+1);
        world.tunnel(mid,ruins,mid,southY);
        c.floor[mid][ruins+2]=Map.SOFT;
        world.tunnel(left,landing,right,landing);
        world.tunnel(southX,southY,mid,southY);
        world.tunnel(southX,southY,southX,landing);
        world.gate(southX,southY,null);
        world.tunnel(right,hall,right+4,hall);
        c.floor[right+2][hall]=Map.SOFT;
        world.cameraX[1]=left*60+30-Game.WORLD_W/2;
        world.cameraY[1]=landing*60+30-Game.WORLD_H/2;
        world.lastX=west;world.lastY=row;
    }

    void populate(Mission m,int side,int opponent)
    {
        m.trial=true;m.faction=side;m.rival=opponent;
        m.TheHuman.Gold=350;m.TheHuman.Wood=420;m.enemy.Wood=360;
        m.keep=m.add(Keep,west-1,row-1);m.camp=m.add(Camp,east-2,row-1);
        m.rallyX=west+5;m.rallyY=row;
        m.cameraX=(west+3)*60+30-Game.WORLD_W/2;
        m.cameraY=row*60+30-Game.WORLD_H/2;
        m.add(Pine,west-4,row+2);m.add(Pine,west-5,row+2);
        m.add(Pine,east+4,row+2);m.add(Pine,east+5,row+2);
        m.add(Worker,west-2,row-1);m.add(Worker,west-2,row+1);
        m.select(m.add(Guard,west+3,row));
        m.add(Guard,west+3,row+1);
        m.add(Archer,west+2,row-1);
        m.spawn(Trials.specialist(side),m.GameMap,m.TheHuman,west+3,row-2,0);
        m.spawn(Shrine,m.GameMap,m.enemy,east-2,row+3,0);
        m.spawn(Guard,m.GameMap,m.enemy,east-4,row,0);
        m.spawn(Archer,m.GameMap,m.enemy,east-3,row-1,0);
        m.spawn(Trials.specialist(opponent),m.GameMap,m.enemy,east-4,row+1,0);
        var scout=m.spawn(Worker,m.GameMap,m.enemy,east+2,row-1,0);
        scout.transport=opponent+1;
        Random r=new Random(99173L*seed+size);
        for(int i=0;i<size*size/22;i++)
        {
            int a=r.nextInt(size),b=r.nextInt(size);
            GamePrototype t=i%4==0 ? Rock:Pine;
            for(int j=0;j<10;j++)
            {
                int x=a+r.nextInt(9)-4,y=b+r.nextInt(9)-4;
                if(Math.abs(x-mid)<=2 || x<2 || x>=size-2 || y<2 || y>=size-3) continue;
                if(clear[x][y] || clear[x][y+t.height-1]) continue;
                if(m.GameMap.free(x,y) && m.GameMap.free(x,y+t.height-1)) m.add(t,x,y);
            }
        }
    }

    // Validate before the first observation. Restore the unopened rock and
    // erase the temporary pathfinder knowledge even for rejected layouts.
    boolean routes(Mission m)
    {
        Map s=m.GameMap,c=m.world.cave;
        byte[][] rock=new byte[size][];
        for(int x=0;x<size;x++) rock[x]=c.floor[x].clone();
        for(Map map:new Map[]{s,c}) Arrays.fill(map.memory[0],(byte)1);
        try {
            for(int x=0;x<size;x++) for(int y=0;y<size;y++)
                if(c.floor[x][y]==Map.SOFT && (s.GroundLevel[x][y]==null || s.GroundLevel[x][y].owner==m.nature)) c.floor[x][y]=Map.FLOOR;
            for(int t=0;t<=3;t++)
            {
                GameEntity courier=new GameEntity(Worker,c,m.TheHuman,mid,ruins,0,true);
                courier.transport=t;
                for(var gate:m.world.gates)
                    if(c.setPath(courier,gate.x,gate.y,null,0)==null) return false;
                for(int i=0;i<2;i++)
                {
                    int x=i==0 ? west:east,g=i==0 ? left:right;
                    var e=new GameEntity(Worker,s,m.TheHuman,x+(i==0 ? 2:-3),row,0,true);
                    e.transport=t;
                    int[] gold=deposits[i];
                    for(int[] p:new int[][]{{gold[0]+1,gold[1]+2},{x+(i==0 ? -3:3),row+2},
                            {deposits[i+2][0]+1,deposits[i+2][1]+2},{i==0 ? east-3:west+2,row},
                            {southX,southY},{g,landing}})
                        if(s.setPath(e,p[0],p[1],null,0)==null) return false;
                    approach[i]=s.pathLength[g][landing];
                }
                if(Math.abs(approach[0]-approach[1])>35) return false;
            }
            return true;
        } finally {
            for(int x=0;x<size;x++) c.floor[x]=rock[x];
            for(Map map:new Map[]{s,c}) Arrays.fill(map.memory[0],(byte)0);
        }
    }

    static Mission start(int size,int seed,int side,int opponent)
    {
        for(int i=0;i<ATTEMPTS;i++)
        {
            Skirmish layout=new Skirmish(size,seed+i);
            Mission m=new Mission(layout);
            layout.populate(m,side,opponent);
            if(layout.routes(m))
            {
                m.world.survey();m.sites.step();
                m.say("Стычка "+size+"×"+size+"  •  Код "+layout.seed+"    Спуск к северо-востоку от заставы.",8);
                return m;
            }
            System.err.println("Отклонена карта "+size+" / "+layout.seed);
        }
        Mission m=Trials.start(side,opponent);
        m.say("Пути перекрыты. Загружена авторская карта 80×80.",8);
        return m;
    }
}
