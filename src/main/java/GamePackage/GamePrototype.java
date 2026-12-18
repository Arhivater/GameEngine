package GamePackage;

import java.util.ArrayList;
import java.util.Queue;
import java.util.ArrayDeque;

/**
 * @author Дима
 */
public class GamePrototype {
    public enum Race { Human, Tagr, Nature, Divnye }
    enum Building { NONE, OUTPOST, BARRACKS, TOWER, ECONOMY, MINE, FOOD, SHRINE, SHOP, LIGHT, YARD }
    enum Weapon { NONE, GROUND, AIR, BOTH }
    final Race Alignment;
    Building building=Building.NONE;
    Weapon weapon;
    boolean air;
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
        weapon=damage==0 ? Weapon.NONE:Weapon.GROUND;
        this.damage=damage;
        this.range=range;
        ticksToMove=speed;
    }

    public void addAbility(Ability a)
    {
        abilities.add(a);
    }

    enum Gesture { SWORD, BOW, TOOL, AXE, STAFF, RIDER }
    Gesture gesture = Gesture.SWORD;

    static final GamePrototype Keep=new GamePrototype(Race.Human,"Застава",480,6,6);
    static final GamePrototype Ruins = new GamePrototype(Race.Nature,"Руины",160,Keep.width,Keep.height);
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
    static final GamePrototype Flyer=new GamePrototype(Race.Divnye,"Дозорный",60,1,1,45,20,0,0,6);
    static final GamePrototype Shaft=new GamePrototype(Race.Human,"Рудник",300,2,2,0,30,0,0,0);
    static final GamePrototype Field=new GamePrototype(Race.Human,"Поле",230,4,2,30,35,0,0,0);
    static final GamePrototype Tower=new GamePrototype(Race.Human,"Башня",360,2,2,60,55,17,5,0);
    static final GamePrototype Shop=new GamePrototype(Race.Human,"Мастерская",310,3,2,40,40,0,0,0);
    static final GamePrototype Shrine=new GamePrototype(Race.Human,"Святилище",400,4,3,80,65,0,0,0);
    static final GamePrototype Lamp=new GamePrototype(Race.Human,"Светильник",45,1,1,0,10,0,0,0);
    static final GamePrototype Priest=new GamePrototype(Race.Human,"Жрица Лейф",115,1,1,50,25,14,4,7);
    static final GamePrototype Warden=new GamePrototype(Race.Human,"Хранитель",260,1,1,100,60,24,2,7);
    static final GamePrototype Sapper=new GamePrototype(Race.Human,"Сапёр",110,1,1,35,20,10,1,7);
    static final GamePrototype Rider=new GamePrototype(Race.Tagr,"Всадник",160,1,1,55,25,17,1,4);
    static final GamePrototype Barracks=new GamePrototype(Race.Human,"Казарма",420,3,2,65,55,0,0,0);
    static final GamePrototype Militia = new GamePrototype(Race.Human, "Ополченец", 65, 1, 1, 0, 0, 11, 1, 7);
    static final GamePrototype Crossbow = new GamePrototype(Race.Human, "Арбалетчик", 120, 1, 1, 60, 40, 23, 6, 8);
    static final GamePrototype Shield = new GamePrototype(Race.Human, "Щитоносец", 225, 1, 1, 75, 45, 17, 1, 10);
    static final GamePrototype Trebuchet = new GamePrototype(Race.Human, "Требушет", 245, 1, 1, 155, 145, 55, 9, 15);
    static final GamePrototype Yard = new GamePrototype(Race.Human, "Осадный двор", 550, 4, 3, 120, 115, 0, 0, 0);
    static final GamePrototype[] Types={Keep,Camp,Mine,Pine,Rock,Worker,Guard,Archer,Captain,Scout,Grunt,Chief,Flyer,Shaft,Field,Tower,Shop,Shrine,Lamp,Priest,Warden,Sapper,Rider,Barracks,Militia,Crossbow,Shield,Trebuchet,Yard,Ruins};

    static final String[] ids={"outpost","camp","ore","pine","rock","worker","guard","archer",
            "rada","iva","tagr","thorn","flyer","shaft","field","tower","shop","shrine","lamp","priest","warden","sapper","rider","barracks","militia","crossbow","shield","trebuchet","yard","hall-ruins"};

    String id() { return ids[java.util.Arrays.asList(Types).indexOf(this)]; }

    static GamePrototype type(String id) throws java.io.IOException
    {
        for(int i=0;i<ids.length;i++) if(ids[i].equals(id)) return Types[i];
        throw new java.io.IOException("Неизвестный тип");
    }

    Healing healing;

    static {
        Priest.healing = new Healing(25, 5, 70, 3, Mission.SECOND);
        for(GamePrototype type:new GamePrototype[]{Archer,Scout,Crossbow}) type.gesture=Gesture.BOW;
        for(GamePrototype type:new GamePrototype[]{Worker,Sapper}) type.gesture=Gesture.TOOL;
        for(GamePrototype type:new GamePrototype[]{Grunt,Chief}) type.gesture=Gesture.AXE;
        for(GamePrototype type:new GamePrototype[]{Priest,Warden}) type.gesture=Gesture.STAFF;
        Rider.gesture=Gesture.RIDER;
        Shaft.building=Building.MINE;
        Field.building=Building.FOOD;
        Tower.building=Building.TOWER;
        Tower.weapon=Weapon.BOTH;
        Shrine.building=Building.SHRINE;
        Shop.building=Building.SHOP;
        Lamp.building=Building.LIGHT;
        Barracks.building=Building.BARRACKS;
        Keep.building=Building.OUTPOST;
        Mine.building=Building.ECONOMY;
        Yard.building = Building.YARD;
        Crossbow.weapon=Priest.weapon=Archer.weapon=Scout.weapon=Weapon.BOTH;
        Flyer.air=true;
        Keep.addAbility(Ability.GoldStorage);
        Keep.addAbility(Ability.WoodStorage);
        Camp.addAbility(Ability.WoodStorage);
    }

    int minDamage() { return this==Crossbow ? 19:this==Shield ? 14:this==Trebuchet ? 44:Math.max(0,damage-2); }
    int maxDamage() { return this==Crossbow ? 28:this==Shield ? 21:this==Trebuchet ? 66:damage==0 ? 0:damage+2; }
    int interval() { return this==Crossbow ? 41:this==Shield ? 34:this==Trebuchet ? 84:bow() ? 24:20; }

    int trainTime() {
        return this == Trebuchet ? 36 * Mission.SECOND : this == Shield ? 20 * Mission.SECOND :
                this == Crossbow ? 17 * Mission.SECOND : Mission.TRAIN;
    }

    int buildTime() {
        if (this == Keep) return 65 * Mission.SECOND;
        return this == Yard ? 45 * Mission.SECOND : Sites.TIME;
    }

    GamePrototype advancedProducer() {
        return this == Trebuchet ? Yard : this == Crossbow || this == Shield ? Barracks : null;
    }

    boolean canHit(GamePrototype target)
    {
        return weapon==Weapon.BOTH || weapon==(target.air ? Weapon.AIR:Weapon.GROUND);
    }

    boolean bow() { return this==Crossbow || this==Archer || this==Scout; }
    boolean canHeal() { return this==Captain || this==Guard || this==Priest; }
}

class GameEntity {
    enum Motion { IDLE, WALK, WORK, ATTACK, HEAL }

    GamePrototype origin;
    Map location;
    int id,HitPoints,transport,rotation,building,workTime,mineId;
    boolean plinth,auto,torch,autoRepair;
    int protectedUntil,rootUntil,slowUntil;
    int aimX=-1,aimY=-1;
    final int[] sourceIds=new int[3],strength=new int[3];
    private final int hallSide;
    int width() { return hallSide != 0 ? hallSide : rotation%2==0 ? origin.width:origin.height; }
    int height() { return hallSide != 0 ? hallSide : rotation%2==0 ? origin.height:origin.width; }
    int exitX() { return origin == GamePrototype.Keep ? x+width() : doorX(); }
    int exitY() { return origin == GamePrototype.Keep ? y+height()/2 : doorY(); }
    int doorX() { return Sites.doorX(x,width(),rotation); }
    int doorY() { return Sites.doorY(y,height(),rotation); }
    int x,y,tx,ty;
    Player owner;
    ArrayList<Ability> abilities=new ArrayList<>();
    Queue<Integer> path;
    final java.util.HashSet<Integer> blockedGates=new java.util.HashSet<>();
    int pathX=-1,pathY=-1,pathRange;
    Mission.Order order;
    final ArrayDeque<Mission.Order> orders=new ArrayDeque<>();
    int patrolX,patrolY,shownFacing=2;
    int cadre=0, movedir=-1, facing=2;
    GameEntity target, source, opponent;
    GameEntity patient;
    int mana;
    Motion motion=Motion.IDLE;
    int hurtUntil,poisonUntil;
    // The damage band survives a save through HP. Falling debris is transient.
    int collapseUntil, collapseStage;
    int destroyedAt = -1;
    int capturedTier;
    int militiaUntil,musterReady;
    int duration, cooldown, blocked, wave, walkFrame;
    int quietSince=-1;
    double wheelDistance;
    static final int HEAL_TIME=20*Mission.SECOND, HEAL_AMOUNT=65;

    public GameEntity(GamePrototype basedOn, Map l, Player o, int x, int y)
    {
        this(basedOn,l,o,x,y,0);
    }

    GameEntity(GamePrototype basedOn,Map l,Player o,int x,int y,int angle)
    {
        this(basedOn,l,o,x,y,angle,false);
    }

    GameEntity(GamePrototype basedOn,Map l,Player o,int x,int y,int angle,boolean preview)
    {
        rotation=angle;
        origin=basedOn;
        hallSide = (origin == GamePrototype.Keep || origin == GamePrototype.Ruins) && l.world != null ? l.world.m.hallSize : 0;
        if (origin.healing != null) {
            mana = origin.healing.capacity() / 2;
            auto = true;
        }
        location=l;
        this.x=x;
        this.y=y;
        tx=ty=-1;
        if(preview) { owner=o;HitPoints=origin.HitPointsMax;return; }
        for(int i=0;i<height();++i)
            for(int j=0;j<width();++j)
            {
                if(origin==GamePrototype.Lamp ? !l.lampSite(x+j,y+i):!l.free(x+j,y+i,origin.air)) throw new IllegalArgumentException("Занятая клетка");
                l.level(origin.air)[x+j][y+i]=this;
            }
        HitPoints=origin.HitPointsMax;
        abilities.addAll(origin.abilities);
        if(origin==GamePrototype.Worker || origin==GamePrototype.Sapper || origin==GamePrototype.Militia)
        {
            abilities.add(new GoldPicker());
            abilities.add(new WoodPicker());
        }
        owner=o;
        o.PlayerEntity.add(this);
        if(origin.Alignment==GamePrototype.Race.Tagr) facing=shownFacing=6;
    }

    int hallTier() {
        return capturedTier>0 ? capturedTier : location.world.m.technology.tier(owner);
    }

    int maxHealth() {
        if (origin != GamePrototype.Keep || location.world == null) return origin.HitPointsMax;
        return switch (hallTier()) {
            case 2 -> 660;
            case 3 -> 920;
            default -> origin.HitPointsMax;
        };
    }

    boolean mobile() { return origin.ticksToMove>0; }
    boolean alive() { return HitPoints>0; }
    boolean worker() { return origin==GamePrototype.Worker || origin==GamePrototype.Sapper; }
    int centerX() { return x*2+width(); }
    int centerY() { return y*2+height(); }

    public boolean inflictDamage(int amount)
    {
        if(!alive()) return false;
        if(amount>0 && aimX>=0 && motion==Motion.HEAL && cadre>duration/2)
        {
            aimX=aimY=-1;
            start(Motion.IDLE,0);
            cooldown=Mission.SECOND*3;
            if(location.world!=null) location.world.m.effect(this,"Прервано",Art.RED);
        }
        if(amount>0 && location.world!=null && Kingdom.human(this)) hurtUntil=location.world.m.tick+8;
        boolean hall = origin==GamePrototype.Keep && amount>0 && Kingdom.human(this);
        int before = hall ? Regalia.health(this) : 0;
        HitPoints-=amount;
        if (hall && alive() && Regalia.health(this)>before) {
            collapseStage = Regalia.health(this);
            collapseUntil = location.world.m.tick+Mission.SECOND;
        }
        if(!alive())
        {
            for(int i=0;i<height();++i)
                for(int j=0;j<width();++j)
                    location.level(origin.air)[x+j][y+i]=null;
            if(location.world!=null) location.world.m.aftermath.fall(location.world.m,this);
            owner.PlayerEntity.remove(this);
            if (location.world != null && (origin.building != GamePrototype.Building.NONE || origin == GamePrototype.Ruins))
                location.world.m.buildingLost(this);
            if(location.world!=null && origin==GamePrototype.Shaft)
                location.world.gates.removeIf(g -> g.mine==this);
            if(location.world!=null) location.world.m.logistics.drop(this);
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
        int dx=Math.max(0,Math.max(x-cx,cx-x-width()+1));
        int dy=Math.max(0,Math.max(y-cy,cy-y-height()+1));
        if(Math.max(dx,dy)<=1) return Math.max(dx,dy);
        return (int)Math.round(Math.hypot(dx,dy));
    }

    int distanceTo(GameEntity other) { return location==other.location ? other.distanceFrom(x,y):10000; }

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
        orders.clear();
        clearAction();
    }

    void clearAction()
    {
        if (Repair.repairing(this) && workTime > 0) cooldown = Repair.COOLDOWN;
        order=null;
        aimX=aimY=-1;
        blockedGates.clear();
        workTime=0;
        tx=ty=-1;
        target=source=opponent=null;
        path=null;
        blocked=0;
        // A step already reserved on the grid must finish before the next order.
        if(motion!=Motion.WALK) start(Motion.IDLE,0);
    }

    void start(Motion state, int time)
    {
        if (state != Motion.HEAL) {
            patient = null;
        }
        motion=state;
        duration=cadre=time;
        if(state!=Motion.IDLE) quietSince=-1;
    }

    void step(int dir)
    {
        movedir=dir;
        location.level(origin.air)[x][y]=null;
        x+=Map.dx[dir];
        y+=Map.dy[dir];
        location.level(origin.air)[x][y]=this;
        facing=direction(Map.dx[dir],Map.dy[dir]);
        int time=origin.ticksToMove*(dir%2==1 ? 14:10)/10;
        if(location.world!=null && slowUntil>location.world.m.tick) time+=5;
        if(transport==3 && (location.floor[x][y]==Map.MUD ||
                location.altitude[x][y]>location.altitude[x-Map.dx[dir]][y-Map.dy[dir]])) time+=location.world.m.rules.get(Scenario.Key.MUD);
        start(Motion.WALK,(time*location.world.m.rules.delay(transport)+50)/100);
    }

    double moveOffsetX() { return motion==Motion.WALK ? -Map.dx[movedir]*(double)cadre/duration:0; }
    double moveOffsetY() { return motion==Motion.WALK ? -Map.dy[movedir]*(double)cadre/duration:0; }

    int frame()
    {
        if(motion==Motion.IDLE) return 0;
        return motion==Motion.WALK ? walkFrame/2%8 : Math.min(7,(duration-cadre)*8/duration);
    }

    // Effects belong to the midpoint of a fixed simulation cycle, never to paint().
    void turn()
    {
        int delta=(facing-shownFacing)&15;
        if(delta!=0) shownFacing=(shownFacing+(delta<=8 ? 1:15))&15;
    }

    void action(Mission mission)
    {
        if (origin.healing != null && mission.tick % Mission.SECOND == 0 && mana < origin.healing.capacity()) {
            mana++;
        }
        if (patient != null && patient.alive() && patient.location == location && cadre > duration / 2) {
            face(patient);
        }
        turn();
        if(cooldown>0) --cooldown;
        if(motion==Motion.WALK)
        {
            ++walkFrame;
            if(transport==1 && cadre>0 && duration>0) wheelDistance+=Gait.distance(facing)/duration;
        }
        if (motion==Motion.WORK && Repair.restoring(this)) {
            Repair.restore(mission,this);
            return;
        }
        if(cadre>0)
        {
            --cadre;
            if(cadre==duration/2 && motion!=Motion.WALK && motion!=Motion.IDLE) mission.impact(this);
            if(cadre>0) return;
            start(Motion.IDLE,0);
        }
        mission.chooseAction(this);
        if(IdleAct.free(this)) {
            if(quietSince<0) quietSince=mission.tick;
        } else quietSince=-1;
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
