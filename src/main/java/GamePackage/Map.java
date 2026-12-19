package GamePackage;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * @author Дима
 */
class Map {
    static final int []dx={1,1,0,-1,-1,-1,0,1};
    static final int []dy={0,-1,-1,-1,0,1,1,1};
    final int width,height;
    final GameEntity[][] GroundLevel,AirLevel;
    final boolean[][] water;
    final int[][] pathLength;
    private final int[][] previous;
    static final byte FLOOR=0,FORD=1,STEEP=2,MUD=3,NARROW=4,LOOSE=5,SOFT=6,BEDROCK=7;
    int searches,depth,stamp=1;
    Frontier world;
    Elevation elevation;
    final byte[][] floor,altitude;
    final int[][] sight;
    final byte[][] memory,objects;
    static final int SEEN_NEUTRAL = 1<<14;
    final short[] silhouettes;

    int index(int x,int y) { return x+y*width; }
    boolean visible(int side,int x,int y) { return inside(x,y) && sight[side][index(x,y)]==stamp; }
    boolean known(int side,int x,int y) { return inside(x,y) && memory[side][index(x,y)]!=0; }
    final int[] traces;
    void markWork(int x,int y)
    {
        traces[index(x,y)]=world.m.tick+20*Mission.SECOND;
    }

    boolean tracked(int side,int x,int y)
    {
        if(!visible(side,x,y) || traces[index(x,y)]<=world.m.tick) return false;
        Mission m=world.m;
        if((side==0 ? m.faction:m.rival)!=1) return false;
        for(var e:(side==0 ? m.TheHuman:m.enemy).PlayerEntity)
            if(e.origin==GamePrototype.Archer && e.location==this)
            {
                int radius=m.battle.vision(e,depth==1 ? 5:7)+(depth==0 ? altitude[e.x][e.y]:0);
                if(Math.hypot(x-e.x,y-e.y)<=radius && line(e.x,e.y,x,y)) return true;
            }
        return false;
    }

    void observe(int side,int x,int y)
    {
        int i=index(x,y);
        sight[side][i]=stamp;
        memory[side][i]=(byte)(floor[x][y]+1);
        GameEntity e=GroundLevel[x][y];
        objects[side][i]=(byte)(e==null || e.mobile() ? 0:1+java.util.Arrays.asList(GamePrototype.Types).indexOf(e.origin));
        if(side==0) silhouettes[i]=(short)(e==null || e.mobile() ? 0:
                1024 | ((x-e.x)&3) | ((y-e.y)&3)<<2 | e.rotation<<4 | (e.building>0 ? 64:0) |
                ((x-e.x)&4)<<9 | ((y-e.y)&4)<<10 |
                (e.HitPoints<e.origin.HitPointsMax/2 ? 128:0) | (world!=null && e.owner==world.m.enemy ? 256:0) |
                (e.plinth ? 512:0) | (world!=null && e.owner==world.m.nature ? SEEN_NEUTRAL:0));
    }

    boolean remembersGate(int side,int x,int y)
    {
        return inside(x,y) && (objects[side][index(x,y)]&64)!=0;
    }

    GamePrototype remembered(int i)
    {
        int type=(objects[0][i]&63)-1;
        if(type<0 || type>=GamePrototype.Types.length) return null;
        GamePrototype t=GamePrototype.Types[type];
        return t==GamePrototype.Pine || t==GamePrototype.Rock ? null:t;
    }

    boolean wall(int x,int y) { return !inside(x,y) || floor[x][y]>=SOFT; }

    boolean line(int x,int y,int u,int v)
    {
        int n=Math.max(Math.abs(x-u),Math.abs(y-v)),a=x,b=y;
        for(int i=1;i<=n;i++)
        {
            int tx=x+Math.round((u-x)*i/(float)n),ty=y+Math.round((v-y)*i/(float)n);
            if(tx!=a && ty!=b && (wall(a,ty) || wall(tx,b))) return false;
            if(i<n && wall(tx,ty)) return false;
            a=tx;b=ty;
        }
        return true;
    }


    Map(int width, int height)
    {
        this.width=width;
        this.height=height;
        GroundLevel=new GameEntity[width][height];
        AirLevel=new GameEntity[width][height];
        water=new boolean[width][height];
        floor=new byte[width][height];
        altitude=new byte[width][height];
        sight=new int[2][width*height];
        objects=new byte[2][width*height];
        silhouettes=new short[width*height];
        traces=new int[width*height];
        memory=new byte[2][width*height];
        pathLength=new int[width][height];
        previous=new int[width][height];
    }

    boolean inside(int x, int y)
    {
        return x>=0 && y>=0 && x<width && y<height;
    }

    GameEntity[][] level(boolean air) { return air ? AirLevel:GroundLevel; }

    boolean free(int x, int y) { return free(x,y,false); }

    boolean free(int x, int y, boolean air)
    {
        return inside(x,y) && (air ? depth==0:!water[x][y] && !wall(x,y)) && level(air)[x][y]==null;
    }

    boolean lampSite(int x,int y)
    {
        if(!inside(x,y) || GroundLevel[x][y]!=null) return false;
        if(depth==0) return free(x,y) && (world==null || world.gateAt(x,y)==null);
        if(floor[x][y]==BEDROCK)
        {
            for(int i=0;i<8;i+=2) if(!wall(x+dx[i],y+dy[i])) return true;
            return false;
        }
        return free(x,y) && (world==null || world.gateAt(x,y)==null);
    }

    boolean solid(int x, int y)
    {
        return wall(x,y) || water[x][y] ||
                GroundLevel[x][y]!=null && !GroundLevel[x][y].mobile();
    }

    boolean passable(GameEntity e,int x,int y)
    {
        if(!free(x,y,e.origin.air)) return false;
        return allows(e,floor[x][y]);
    }

    boolean allowsCargo(int transport,int x,int y)
    {
        if(solid(x,y)) return false;
        int f=floor[x][y];
        return f!=FORD && f!=STEEP && f!=LOOSE && (f!=NARROW || transport==2);
    }

    private boolean allows(GameEntity e,int f)
    {
        if(e.transport==0) return true;
        return f!=FORD && f!=STEEP && f!=LOOSE && (f!=NARROW || e.transport==2);
    }

    boolean climb(int transport, int x, int y, int u, int v) {
        if (!inside(x, y) || !inside(u, v)) return false;
        return elevation == null ? Math.abs(altitude[x][y] - altitude[u][v]) <= 1
                : elevation.allows(transport, x, y, u, v);
    }

    boolean canFire(GameEntity e, GameEntity target) {
        return line(e.x, e.y, target.x, target.y)
                && (elevation == null || elevation.fireLine(e, target));
    }

    private boolean diagonal(GameEntity e, int x, int y, int u, int v) {
        if (elevation == null) return true;
        return climb(e.transport, x, y, u, y) && climb(e.transport, x, y, x, v)
                && climb(e.transport, u, y, u, v) && climb(e.transport, x, v, u, v);
    }

    boolean canStep(GameEntity e, int x, int y, int i)
    {
        int u=x+dx[i],v=y+dy[i];
        if(!passable(e,u,v)) return false;
        if(!e.origin.air && !climb(e.transport,x,y,u,v)) return false;
        return e.origin.air || i%2==0 || !solid(u,y) && !solid(x,v) && diagonal(e,x,y,u,v);
    }

    // Planning may read immutable geometry of explored cells and the last
    // observed floor and structures. Only the next real step consults live occupancy.
    boolean validating;
    private boolean rememberedBlock(int side,int x,int y)
    {
        if(!known(side,x,y)) return true;
        if(visible(side,x,y)) return solid(x,y);
        int k=index(x,y);
        return water[x][y] || memory[side][k]-1>=SOFT || (objects[side][k]&63)!=0;
    }

    private boolean plannedStep(GameEntity e,int side,int x,int y,int i)
    {
        int u=x+dx[i],v=y+dy[i];
        if(!known(side,u,v)) return false;
        if(e.origin.air) return depth==0 && (!visible(side,u,v) || AirLevel[u][v]==null);
        if(rememberedBlock(side,u,v) || !climb(e.transport,x,y,u,v) ||
                visible(side,u,v) && GroundLevel[u][v]!=null) return false;
        if(!allows(e,memory[side][index(u,v)]-1)) return false;
        return i%2==0 || !rememberedBlock(side,u,y) && !rememberedBlock(side,x,v) && diagonal(e,x,y,u,v);
    }

    // Octile lower bound to the goal rectangle. The eight costs are still 10/14.
    private int estimate(int x, int y, int cx, int cy, GameEntity target, int range)
    {
        int w=target==null ? 1:target.width(),h=target==null ? 1:target.height();
        int a=Math.max(0,Math.max(cx-x,x-cx-w+1)-range);
        int b=Math.max(0,Math.max(cy-y,y-cy-h+1)-range);
        return 10*Math.max(a,b)+4*Math.min(a,b);
    }

    public Queue<Integer> setPath(GameEntity who, int cx, int cy, GameEntity target, int range)
    {
        ++searches;
        if(target!=null) { cx=target.x; cy=target.y; }
        if(!inside(cx,cy)) return null;
        for(int[] row:pathLength) Arrays.fill(row,-1);
        PriorityQueue<PathCell> Q=new PriorityQueue<>();
        Q.add(new PathCell(who.x,who.y,0,0));
        pathLength[who.x][who.y]=0;
        int side=world!=null && who.owner==world.m.TheHuman ? 0:1;
        boolean limited=!validating && world!=null && world.m.keep!=null;
        boolean explore=limited && (target==null || !visible(side,cx,cy));
        int nearest=estimate(who.x,who.y,cx,cy,null,0),a=-1,b=-1;
        while(!Q.isEmpty())
        {
            PathCell cur=Q.poll();
            int x=cur.x,y=cur.y;
            if(pathLength[x][y]!=cur.cost) continue;
            if(explore)
            {
                int d=estimate(x,y,cx,cy,null,0);
                if(d<nearest) { nearest=d;a=x;b=y; }
            }
            if(target==null ? x==cx && y==cy : target.distanceFrom(x,y)<=range)
                return createPath(x,y);
            for(int i=0;i<8;++i)
            {
                if(limited ? !plannedStep(who,side,x,y,i):!canStep(who,x,y,i)) continue;
                int nx=x+dx[i],ny=y+dy[i];
                int cost=cur.cost+10+(i%2)*4;
                if(who.transport==3 && ((limited ? memory[side][index(nx,ny)]-1:floor[nx][ny])==MUD || altitude[nx][ny]>altitude[x][y])) cost+=6;
                if(pathLength[nx][ny]==-1 || cost<pathLength[nx][ny])
                {
                    pathLength[nx][ny]=cost;
                    previous[nx][ny]=i;
                    Q.add(new PathCell(nx,ny,cost,estimate(nx,ny,cx,cy,target,range)));
                }
            }
        }
        return a<0 ? null:createPath(a,b);
    }

    public Queue<Integer> createPath(int x, int y)
    {
        LinkedList<Integer> Q=new LinkedList<>();
        while(pathLength[x][y]>0)
        {
            int dir=previous[x][y];
            Q.offerFirst(dir);
            x-=dx[dir];
            y-=dy[dir];
        }
        return Q;
    }
}
