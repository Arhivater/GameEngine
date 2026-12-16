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
    int searches;

    Map(int width, int height)
    {
        this.width=width;
        this.height=height;
        GroundLevel=new GameEntity[width][height];
        AirLevel=new GameEntity[width][height];
        water=new boolean[width][height];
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
        return inside(x,y) && (air || !water[x][y]) && level(air)[x][y]==null;
    }

    boolean solid(int x, int y)
    {
        return !inside(x,y) || water[x][y] ||
                GroundLevel[x][y]!=null && !GroundLevel[x][y].mobile();
    }

    boolean canStep(GameEntity e, int x, int y, int i)
    {
        if(!free(x+dx[i],y+dy[i],e.origin.air)) return false;
        return e.origin.air || i%2==0 || !solid(x+dx[i],y) && !solid(x,y+dy[i]);
    }

    // Octile lower bound to the goal rectangle. The eight costs are still 10/14.
    private int estimate(int x, int y, int cx, int cy, GameEntity target, int range)
    {
        int w=target==null ? 1:target.origin.width,h=target==null ? 1:target.origin.height;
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
        while(!Q.isEmpty())
        {
            PathCell cur=Q.poll();
            int x=cur.x,y=cur.y;
            if(pathLength[x][y]!=cur.cost) continue;
            if(target==null ? x==cx && y==cy : target.distanceFrom(x,y)<=range)
                return createPath(x,y);
            for(int i=0;i<8;++i)
            {
                if(!canStep(who,x,y,i)) continue;
                int nx=x+dx[i],ny=y+dy[i];
                int cost=cur.cost+10+(i%2)*4;
                if(pathLength[nx][ny]==-1 || cost<pathLength[nx][ny])
                {
                    pathLength[nx][ny]=cost;
                    previous[nx][ny]=i;
                    Q.add(new PathCell(nx,ny,cost,estimate(nx,ny,cx,cy,target,range)));
                }
            }
        }
        return null;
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
