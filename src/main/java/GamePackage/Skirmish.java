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

    // The twin terraces and the southern causeway are authored independently
    // of the procedural graph. The original campaign is never resized.
    final boolean authored, terraced;
    final TerrainLayout terrainData;
    Skirmish() {
        this(false);
    }

    Skirmish(boolean terraced) {
        this(terraced, terraced ? TerrainLayout.terraces() : null);
    }

    Skirmish(boolean terraced, TerrainLayout terrainData) {
        authored = true;
        this.terraced = terraced;
        this.terrainData = terrainData;
        size=112; seed=0; mid=56; row=57; west=37; east=75;
        left=44;right=68;landing=53;hall=46;ruins=39;turn=49;
        southX=62;southY=76;ford=50;
        bridges=new int[]{34,57,79};
        deposits=new int[][]{{32,54},{79,54},{8,7},{102,7},{9,98},{101,98},{61,29}};
        if (terraced) deposits[6] = new int[]{48,65};
        caches=new int[][]{{51,34},{61,79},{13,57},{99,57},{50,9},{62,103}};
        clear=new boolean[size][size];
        if (terraced) reserve(46,67,9);
        road(2,57,37,57,48,57,56,57,64,57,75,57,109,57);
        road(37,57,44,53,49,42,52,34,61,34,66,43,68,53,75,57);
        road(37,57,40,67,48,75,51,79,61,79,68,76,71,66,75,57);
        road(44,53,51,50,59,50,68,53);
        road(49,42,63,42);
        road(51,79,46,89,52,103); road(62,76,62,103,101,98);
        road(8,7,30,11,50,9,47,24,52,34);
        road(102,7,83,10,62,10,61,29,61,34);
        road(9,98,27,90,46,89);road(101,98,84,92,68,76);
        for(int[] p:new int[][]{{37,57,9},{75,57,9},{62,76,5},{72,46,3}}) reserve(p[0],p[1],p[2]);
        for(int[] p:deposits) reserve(p[0],p[1],4);
        for(int[] p:caches) reserve(p[0],p[1],2);
        for(int sign:new int[]{-1,1})
        {
            int home=mid+sign*19,edge=mid+sign*47;
            road(edge,7,edge,33,mid+sign*27,39,home,57,mid+sign*32,71,edge,98);
            road(edge,7,mid+sign*22,23,mid+sign*27,39,mid+sign*4,34);
            road(edge,7,edge,98);
        }
        ridges=new int[][]{{20,22,10},{92,22,10},{30,31,9},{82,31,9},
                {35,45,7},{77,45,7},{24,59,9},{88,59,9},{46,67,8},{66,67,8},
                {29,81,10},{83,81,10},{39,99,10},{73,99,10},{43,21,6},{69,21,6}};
    }

    static Mission terraces(int side,int opponent)
    {
        return terraces(side,opponent,false);
    }

    static Mission terraces(int side, int opponent, boolean terraced) {
        Skirmish layout = new Skirmish(terraced);
        var m=new Mission(layout);
        layout.populate(m,side,opponent);
        if(!layout.routes(m)) return Trials.start(side,opponent);
        m.world.survey();m.sites.step();
        m.say(terraced ? "Террасы  •  Короткий пеший подъём к западу от уступа. Тележкам объезд с юга.":"Две террасы  •  Ступени у заставы. У южного моста есть запасной выход.",8);
        return m;
    }

    Skirmish(int size, int seed) {
        this(size, seed, null);
    }

    Skirmish(int size, int seed, TerrainLayout terrainData) {
        authored=false;
        terraced=false;
        this.terrainData=terrainData;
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
            boolean trail=authored && y==42;
            boolean wet=y!=ford && !trail;
            for(int b:bridges) if(Math.abs(y-b)<=1) wet=false;
            for(int x=mid-1;x<=mid;x++)
            {
                s.water[x][y]=wet;
                if(y==ford) s.floor[x][y]=Map.FORD;
                if(trail) s.floor[x][y]=Map.NARROW;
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
        Elevation.attach(s,terrainData);
    }

    void populate(Mission m,int side,int opponent)
    {
        m.trial=true;m.faction=side;m.rival=opponent;
        m.TheHuman.Gold=350;m.TheHuman.Wood=420;m.enemy.Wood=360;m.enemy.Gold=150;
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
                if(clear[x][y] || clear[x][y+t.height-1] || m.GameMap.elevation!=null &&
                        (m.GameMap.elevation.slope(x,y) || m.GameMap.elevation.slope(x,y+t.height-1))) continue;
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
        s.validating=c.validating=true;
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
            s.validating=c.validating=false;
        }
    }

    static Mission withTerrain(int size, int seed, int side, int opponent, TerrainLayout terrain) {
        if (size == 80) return Trials.start(side, opponent, terrain);
        Skirmish layout = size < 0 ? new Skirmish(size == -113, terrain) : new Skirmish(size, seed, terrain);
        Mission m = new Mission(layout);
        layout.populate(m, side, opponent);
        if (!layout.routes(m)) throw new IllegalArgumentException("Рельеф перекрыл один из обязательных маршрутов.");
        m.world.survey();
        m.sites.step();
        m.say("Рельеф применён. Проверьте пеший путь и объезд для тележек.", 6);
        return m;
    }

    static Mission start(int size,int seed,int side,int opponent)
    {
        return start(size,seed,side,opponent,m->true);
    }

    static Mission start(int size,int seed,int side,int opponent,java.util.function.Predicate<Mission> extra)
    {
        for(int i=0;i<ATTEMPTS;i++)
        {
            Skirmish layout=new Skirmish(size,seed+i);
            Mission m=new Mission(layout);
            layout.populate(m,side,opponent);
            if(layout.routes(m) && extra.test(m))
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
