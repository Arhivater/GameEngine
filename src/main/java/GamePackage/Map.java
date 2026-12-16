package GamePackage;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * @author Дима
 */
class Map {
    static final int SIZE=25;
    static final int []dx={1,1,0,-1,-1,-1,0,1};
    static final int []dy={0,-1,-1,-1,0,1,1,1};

    public GameEntity[][] GroundLevel=new GameEntity[SIZE][SIZE];
    boolean[][] water=new boolean[SIZE][SIZE];
    int[][] pathLength=new int[SIZE][SIZE];
    private final int[][] previous=new int[SIZE][SIZE];

    static boolean inside(int x, int y)
    {
        return x>=0 && y>=0 && x<SIZE && y<SIZE;
    }

    boolean free(int x, int y)
    {
        return inside(x,y) && !water[x][y] && GroundLevel[x][y]==null;
    }

    boolean solid(int x, int y)
    {
        return !inside(x,y) || water[x][y] ||
                GroundLevel[x][y]!=null && !GroundLevel[x][y].mobile();
    }

    boolean diagonalBlocked(int x, int y, int i)
    {
        return i%2==1 && (solid(x+dx[i],y) || solid(x,y+dy[i]));
    }

    // Same eight neighbours and 10/14 costs. Search up to the edge of a
    // building or the attack radius, never into the target's occupied square.
    public Queue<Integer> setPath(GameEntity who, int cx, int cy, GameEntity target, int range)
    {
        for(int[] row:pathLength)
            Arrays.fill(row,-1);
        PriorityQueue<PathCell> Q=new PriorityQueue<>();
        Q.add(new PathCell(who.x,who.y,0));
        pathLength[who.x][who.y]=0;
        while(!Q.isEmpty())
        {
            PathCell cur=Q.poll();
            int x=cur.x, y=cur.y;
            if(pathLength[x][y]!=cur.cost) continue;
            if(target==null ? x==cx && y==cy : target.distanceFrom(x,y)<=range)
                return createPath(x,y);
            for(int i=0;i<8;++i)
            {
                int nx=x+dx[i], ny=y+dy[i];
                if(!free(nx,ny) || diagonalBlocked(x,y,i)) continue;
                int cost=cur.cost+10+(i%2)*4;
                if(pathLength[nx][ny]==-1 || cost<pathLength[nx][ny])
                {
                    pathLength[nx][ny]=cost;
                    previous[nx][ny]=i;
                    Q.add(new PathCell(nx,ny,cost));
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
