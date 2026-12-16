package GamePackage;

/**
 * Created by Владимир on 28.11.2019.
 */
public class PathCell implements Comparable<PathCell>
{
    public int x;
    public int y;
    public int cost,priority;

    public PathCell(int x, int y, int cost, int estimate)
    {
        this.x = x;
        this.y = y;
        this.cost = cost;
        priority=cost+estimate;
    }


    @Override
    public int compareTo(PathCell o)
    {
        return priority==o.priority ? o.cost-cost:priority-o.priority;
    }
}