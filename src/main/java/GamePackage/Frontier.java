package GamePackage;

import java.util.ArrayList;
import java.util.List;
import static GamePackage.GamePrototype.*;

// Coordinates line up vertically. Only an open gate connects the two grids.
class Frontier {
    final Mission m;
    final Map cave;
    int layer;
    int[] cameraX=new int[2],cameraY=new int[2];
    int lastX=29,lastY=41,lastLayer;
    final List<Gate> gates=new ArrayList<>();
    static class Gate {
        int x,y,busy;
        final int[] retry=new int[2];
        GameEntity mine;
        Gate(int x, int y, GameEntity mine) { this.x=x; this.y=y; this.mine=mine; }
    }

    private List<InitialMap.Position> entrances = List.of();

    Frontier(Mission m)
    {
        this.m=m;
        Map s=m.GameMap;
        cave=new Map(s.width,s.height);
        cave.depth=1;
        s.world=cave.world=this;
        if (m.layout != null) {
            entrances = m.layout.terrain(this);
            return;
        }
        if(s.width<60 || s.height<60) return;
        for(int x=0;x<s.width;x++)
            for(int y=0;y<s.height;y++)
            {
                cave.floor[x][y]=Map.BEDROCK;
                int h=0;
                for(int[] summit:new int[][]{{18,30,9},{35,21,6},{48,46,6},{59,26,8},{68,60,10},
                        {13,55,7},{29,53,5},{34,34,4},{58,39,5},{24,69,6},{82,63,9},{98,87,9}})
                {
                    int d=Math.max(Math.abs(x-summit[0]),Math.abs(y-summit[1]));
                    if(d< summit[2]) h=Math.max(h,d<summit[2]-2 ? 3:d==summit[2]-2 ? 2:1);
                    if(d<summit[2] && y<summit[1]-1 && x<summit[0]) h=3;
                }
                if(Math.abs(x-Crossing.RIVER)<=2) h=0;
                s.altitude[x][y]=(byte)h;
                if(h>=2 && x%4==0) s.floor[x][y]=Map.STEEP;
                if(y>46 && y<50 && x>30 && x<49) s.floor[x][y]=Map.MUD;
            }
        for(int x=Crossing.RIVER;x<=Crossing.RIVER+1;x++)
        {
            s.water[x][36]=false;
            s.floor[x][36]=Map.FORD;
        }
        for(int x=27;x<=31;x++) for(int y=44;y<=45;y++) s.altitude[x][y]=1;
        Crossing.forecourt(s,m.hallSize);
        tunnel(33,38,40,38);
        tunnel(40,38,40,34);
        tunnel(36,34,46,34);
        tunnel(46,34,46,31);
        tunnel(45,34,45,51);
        tunnel(45,42,40,42);
        tunnel(40,42,40,38);
        tunnel(36,38,36,34);
        tunnel(46,32,49,32);
        tunnel(40,34,40,31);
        for(int i=38;i<=42;i++) tunnel(i,33,i,35);
        tunnel(40,35,40,36);
        tunnel(39,36,41,36);
        tunnel(37,34,37,29);
        tunnel(37,29,39,29);
        tunnel(43,34,43,29);
        tunnel(43,29,41,29);
        for(int x=39;x<=41;x++) tunnel(x,28,x,31);
        for(int[] p:new int[][]{{40,32},{38,29},{42,29},{47,32},{46,33}})
            cave.floor[p[0]][p[1]]=Map.SOFT;
        cave.floor[37][31]=Map.NARROW;
        entrances = List.of(new InitialMap.Position(33, 38), new InitialMap.Position(46, 31),
                new InitialMap.Position(45, 51));
        cameraX[1]=33*60-Game.WORLD_W/2;
        cameraY[1]=38*60-Game.WORLD_H/2;
    }

    void initialize(TerrainLayout terrain) {
        InitialMap plan = terrain == null ? null : terrain.initial;
        if (plan == null) {
            if (entrances.isEmpty()) {
                return;
            }
            plan = new InitialMap(m.GameMap.width, m.GameMap.height, null, entrances, List.of(), java.util.Map.of(), null, List.of());
        }
        plan.apply(this, terrain);
    }

    void tunnel(int a,int b,int x,int y)
    {
        for(int i=Math.min(a,x);i<=Math.max(a,x);i++)
            for(int j=Math.min(b,y);j<=Math.max(b,y);j++) cave.floor[i][j]=Map.FLOOR;
    }

    Gate gate(int x,int y,GameEntity mine)
    {
        Gate gate=new Gate(x,y,mine);
        gates.add(gate);
        return gate;
    }

    Gate gateAt(int x,int y)
    {
        for(Gate gate:gates) if(gate.x==x && gate.y==y) return gate;
        return null;
    }

    void switchTo(int depth)
    {
        if(depth==layer) return;
        cameraX[layer]=m.cameraX; cameraY[layer]=m.cameraY;
        layer=depth;
        m.cameraX=cameraX[layer]; m.cameraY=cameraY[layer];
        m.markUntil=0;
    }

    boolean seen(int side,GameEntity e)
    {
        for(int x=e.x;x<e.x+e.width();x++)
            for(int y=e.y;y<e.y+e.height();y++)
                if(e.location.visible(side,x,y)) return true;
        return false;
    }

    boolean visible(GameEntity e)
    {
        return e.location==m.map() && (e.owner==m.TheHuman || seen(0,e));
    }

    int sightRadius(GameEntity e) {
        Map map = e.location;
        int radius = map.depth == 1 ? 5 : e == m.keep || e == m.camp || e.origin.air ? 10 : 7;
        return m.battle.vision(e, radius) + (map.depth == 0 ? map.altitude[e.x][e.y] : 0);
    }

    boolean observes(GameEntity e, int radius, int x, int y) {
        Map map = e.location;
        int cx = e.centerX() / 2, cy = e.centerY() / 2;
        int dx = x - cx, dy = y - cy;
        return dx * dx + dy * dy <= radius * radius
                && (map.depth == 0 || map.line(cx, cy, x, y))
                && (map.elevation == null || map.elevation.observes(e, cx, cy, x, y));
    }

    void survey()
    {
        for(Map map:new Map[]{m.GameMap,cave}) ++map.stamp;
        for(Player player:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity e:player.PlayerEntity)
            {
                if(e.origin==Lamp || e.building!=0) continue;
                Map map=e.location;
                int side=e.owner==m.TheHuman ? 0:1;
                int r = sightRadius(e);
                int cx=e.centerX()/2,cy=e.centerY()/2;
                for(int x=Math.max(0,cx-r);x<=Math.min(map.width-1,cx+r);x++)
                    for(int y=Math.max(0,cy-r);y<=Math.min(map.height-1,cy+r);y++)
                    {
                        if (map.visible(side, x, y) || !observes(e, r, x, y)) continue;
                        map.observe(side,x,y);
                    }
            }
        for(Gate gate:gates)
            for(Map map:new Map[]{m.GameMap,cave})
                for(int side=0;side<=1;side++)
                    if(map.visible(side,gate.x,gate.y)) map.objects[side][map.index(gate.x,gate.y)]|=64;
        if(m.inspected!=null && m.inspected.owner!=m.TheHuman && !visible(m.inspected)) m.inspected=null;
    }

    // One traveller per entrance at a time. Leave the receiving mouth free
    // for traffic heading the other way.
    boolean cross(GameEntity e, Gate gate)
    {
        if(e.origin.air || gate.busy>m.tick || !gates.contains(gate)) return false;
        Map next=e.location==cave ? m.GameMap:cave;
        for(int i=0;i<9;i++)
        {
            int x=gate.x+(i==8 ? 0:Map.dx[i]),y=gate.y+(i==8 ? 0:Map.dy[i]);
            if(!next.passable(e,x,y) || i<8 && !next.canStep(e,gate.x,gate.y,i)) continue;
            e.location.GroundLevel[e.x][e.y]=null;
            e.location=next;
            e.mineId=gate.mine==null ? 0:gate.mine.id;
            e.x=x; e.y=y;
            next.GroundLevel[x][y]=e;
            e.path=null;
            e.start(GameEntity.Motion.IDLE,5);
            gate.busy=m.tick+7;
            e.blockedGates.clear();
            return true;
        }
        return false;
    }

    boolean travel(GameEntity e,int layer,int x,int y,Gate required)
    {
        if(e.location.depth==layer) return false;
        if(e.origin.air) { e.clearAction(); return true; }
        Gate chosen=null;
        int side=e.owner==m.TheHuman ? 0:1;
        boolean waiting=false;
        if(required!=null && required.mine==null &&
                (required.retry[side]>m.tick || e.blockedGates.contains(e.location.index(required.x,required.y)))) required=null;
        int best=Integer.MAX_VALUE;
        for(Gate gate:gates)
        {
            if(required!=null && gate!=required) continue;
            if(!e.location.remembersGate(side,gate.x,gate.y)) continue;
            if(gate.retry[side]>m.tick || e.blockedGates.contains(e.location.index(gate.x,gate.y)))
            { waiting=true;continue; }
            if(required==null && gate.mine!=null) continue;
            if(required==null && e.distanceFrom(gate.x,gate.y)>1 && (e.path==null || e.pathX!=gate.x || e.pathY!=gate.y))
            {
                if(e.location.setPath(e,gate.x,gate.y,null,0)==null ||
                        e.location.pathLength[gate.x][gate.y]<0) continue;
            }
            int d=e.distanceFrom(gate.x,gate.y)+Math.abs(gate.x-x)+Math.abs(gate.y-y);
            if(d<best) { best=d; chosen=gate; }
        }
        if(chosen==null)
        {
            if(waiting)
            {
                e.blockedGates.clear();
                if(side==0 && m.selected.contains(e)) m.say("Проход занят. Жду освобождения выхода.",2);
                e.start(GameEntity.Motion.IDLE,5);
            }
            else {
                if(side==0) m.say("Нет доступного разведанного перехода. Проверьте лестницу.",3);
                e.clearAction();
            }
        }
        else if(e.distanceFrom(chosen.x,chosen.y)<=1 && e.location.line(e.x,e.y,chosen.x,chosen.y))
        {
            if(!cross(e,chosen))
            {
                if(chosen.busy<=m.tick)
                {
                    chosen.retry[side]=m.tick+40;
                    e.blockedGates.add(e.location.index(chosen.x,chosen.y));
                }
                e.start(GameEntity.Motion.IDLE,5);
            }
        }
        else m.advance(e,chosen.x,chosen.y,null,0);
        return true;
    }
}
