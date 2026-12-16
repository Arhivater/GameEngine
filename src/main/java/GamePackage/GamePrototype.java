package GamePackage;

import java.util.ArrayList;
import java.util.Queue;

/**
 * @author Дима
 */
public class GamePrototype {
    public enum Race { Human, Tagr, Nature, Divnye }
    final Race Alignment;
    final String name;
    final int width, height, HitPointsMax, GoldCost, WoodCost;
    final int damage, range, ticksToMove;
    ArrayList<Ability> abilities=new ArrayList<>();

    GamePrototype(Race a, String n, int hpmax, int w, int h)
    {
        this(a,n,hpmax,w,h,0,0,0,0,0);
    }

    GamePrototype(Race a, String n, int hpmax, int w, int h, int gold, int wood,
                  int damage, int range, int speed)
    {
        Alignment=a;
        name=n;
        HitPointsMax=hpmax;
        width=w;
        height=h;
        GoldCost=gold;
        WoodCost=wood;
        this.damage=damage;
        this.range=range;
        ticksToMove=speed;
    }

    public void addAbility(Ability a)
    {
        abilities.add(a);
    }

    static final GamePrototype Keep=new GamePrototype(Race.Human,"Застава",480,3,3);
    static final GamePrototype Camp=new TagrCamp();
    static final GamePrototype Mine=new GoldMine();
    static final GamePrototype Pine=new Tree();
    static final GamePrototype Rock=new GamePrototype(Race.Nature,"Скала",1,1,1);

    static final GamePrototype Worker=new GamePrototype(Race.Human,"Рабочий",65,1,1,0,0,0,0,7);
    static final GamePrototype Guard=new GamePrototype(Race.Human,"Страж",145,1,1,40,15,16,1,7);
    static final GamePrototype Archer=new GamePrototype(Race.Human,"Лучник",85,1,1,20,30,13,4,7);
    static final GamePrototype Captain=new GamePrototype(Race.Human,"Рада",200,1,1,0,0,21,1,7);
    static final GamePrototype Scout=new GamePrototype(Race.Divnye,"Ива",108,1,1,0,0,16,5,6);
    static final GamePrototype Grunt=new TagrGuard();
    static final GamePrototype Chief=new GamePrototype(Race.Tagr,"Торн",230,1,1,0,0,22,1,8);
    static final GamePrototype[] Types={Keep,Camp,Mine,Pine,Rock,Worker,Guard,Archer,Captain,Scout,Grunt,Chief};

    static {
        Keep.addAbility(Ability.GoldStorage);
        Keep.addAbility(Ability.WoodStorage);
    }

    boolean bow() { return this==Archer || this==Scout; }
    boolean canHeal() { return this==Captain || this==Guard; }
}

class GameEntity {
    enum Motion { IDLE, WALK, WORK, ATTACK, HEAL }

    GamePrototype origin;
    Map location;
    int HitPoints;
    int x,y,tx,ty;
    Player owner;
    ArrayList<Ability> abilities=new ArrayList<>();
    Queue<Integer> path;
    int cadre=0, movedir=-1, facing=2;
    GameEntity target, source, opponent;
    Motion motion=Motion.IDLE;
    int duration, cooldown, blocked, wave, walkFrame;
    static final int HEAL_TIME=20*Mission.SECOND, HEAL_AMOUNT=65;

    public GameEntity(GamePrototype basedOn, Map l, Player o, int x, int y)
    {
        origin=basedOn;
        location=l;
        this.x=x;
        this.y=y;
        tx=ty=-1;
        for(int i=0;i<basedOn.height;++i)
            for(int j=0;j<basedOn.width;++j)
            {
                if(!l.free(x+j,y+i)) throw new IllegalArgumentException("Занятая клетка");
                l.GroundLevel[x+j][y+i]=this;
            }
        HitPoints=origin.HitPointsMax;
        abilities.addAll(origin.abilities);
        if(origin==GamePrototype.Worker)
        {
            abilities.add(new GoldPicker());
            abilities.add(new WoodPicker());
        }
        owner=o;
        o.PlayerEntity.add(this);
        if(origin.Alignment==GamePrototype.Race.Tagr) facing=6;
    }

    boolean mobile() { return origin.ticksToMove>0; }
    boolean alive() { return HitPoints>0; }
    boolean worker() { return origin==GamePrototype.Worker; }
    int centerX() { return x*2+origin.width; }
    int centerY() { return y*2+origin.height; }

    public boolean inflictDamage(int amount)
    {
        if(!alive()) return false;
        HitPoints-=amount;
        if(!alive())
        {
            for(int i=0;i<origin.height;++i)
                for(int j=0;j<origin.width;++j)
                    location.GroundLevel[x+j][y+i]=null;
            owner.PlayerEntity.remove(this);
            return false;
        }
        return true;
    }

    public Ability getAbility(String name)
    {
        for(Ability a:abilities)
            if(a.name.equals(name)) return a;
        return null;
    }

    Picker cargo()
    {
        for(Ability a:abilities)
            if(a instanceof Picker p && p.amount>0) return p;
        return null;
    }

    public Interaction canInteract(GameEntity other)
    {
        if(!worker()) return null;
        Picker held=cargo();
        if(held!=null)
        {
            String storage=held instanceof GoldPicker ? "GoldStorage" : "WoodStorage";
            return other.owner==owner && other.getAbility(storage)!=null ? held : null;
        }
        if(other.getAbility("GoldReserve")!=null) return (GoldPicker)getAbility("GoldPicker");
        if(other.getAbility("WoodReserve")!=null) return (WoodPicker)getAbility("WoodPicker");
        return null;
    }

    // Chebyshev adjacency, circular range beyond the eight neighbours.
    int distanceFrom(int cx, int cy)
    {
        int dx=Math.max(0,Math.max(x-cx,cx-x-origin.width+1));
        int dy=Math.max(0,Math.max(y-cy,cy-y-origin.height+1));
        if(Math.max(dx,dy)<=1) return Math.max(dx,dy);
        return (int)Math.round(Math.hypot(dx,dy));
    }

    int distanceTo(GameEntity other) { return other.distanceFrom(x,y); }

    static int direction(double dx, double dy)
    {
        return (int)Math.round(Math.atan2(dy,dx)*8/Math.PI)&15;
    }

    void face(GameEntity other)
    {
        if(other!=this) facing=direction(other.centerX()-centerX(),other.centerY()-centerY());
    }

    void stop()
    {
        tx=ty=-1;
        target=source=opponent=null;
        path=null;
        blocked=0;
        // A step already reserved on the grid must finish before the next order.
        if(motion!=Motion.WALK) start(Motion.IDLE,0);
    }

    void start(Motion state, int time)
    {
        motion=state;
        duration=cadre=time;
    }

    void step(int dir)
    {
        movedir=dir;
        location.GroundLevel[x][y]=null;
        x+=Map.dx[dir];
        y+=Map.dy[dir];
        location.GroundLevel[x][y]=this;
        facing=direction(Map.dx[dir],Map.dy[dir]);
        start(Motion.WALK,origin.ticksToMove*(dir%2==1 ? 14:10)/10);
    }

    double moveOffsetX() { return motion==Motion.WALK ? -Map.dx[movedir]*(double)cadre/duration:0; }
    double moveOffsetY() { return motion==Motion.WALK ? -Map.dy[movedir]*(double)cadre/duration:0; }

    int frame()
    {
        if(motion==Motion.IDLE) return 0;
        return motion==Motion.WALK ? walkFrame/2%8 : Math.min(7,(duration-cadre)*8/duration);
    }

    // Effects belong to the midpoint of a fixed simulation cycle, never to paint().
    void action(Mission mission)
    {
        if(cooldown>0) --cooldown;
        if(motion==Motion.WALK) ++walkFrame;
        if(cadre>0)
        {
            --cadre;
            if(cadre==duration/2) mission.impact(this);
            if(cadre>0) return;
            start(Motion.IDLE,0);
        }
        mission.chooseAction(this);
    }
}

class GoldMine extends GamePrototype {
    GoldMine()
    {
        super(Race.Nature,"Золотая жила",2000,2,2);
        addAbility(new GoldReserve());
    }
}

class Tree extends GamePrototype {
    Tree()
    {
        super(Race.Nature,"Сосна",200,1,2);
        addAbility(new WoodReserve());
    }
}

class TagrCamp extends GamePrototype {
    TagrCamp() { super(Race.Tagr,"Лагерь Торна",520,4,3); }
}

class TagrGuard extends GamePrototype {
    TagrGuard() { super(Race.Tagr,"Тагр",100,1,1,0,0,13,1,9); }
}
