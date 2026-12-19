package GamePackage;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

class Mission {
    static final int SECOND=20, FIRST=40*SECOND, INTERVAL=90*SECOND;
    static final int TRAIN=5*SECOND, LIMIT=16;
    static final GamePrototype[] Recruits={Worker,Guard,Archer};

    final Aftermath aftermath=new Aftermath();
    final Map GameMap;
    Scenario rules=new Scenario();
    final Skirmish layout;
    int[][] caches() { return layout==null ? Crossing.caches:layout.caches; }
    int galleryX() { return layout==null ? 40:layout.mid; }
    int galleryY() { return layout==null ? 34:layout.hall; }
    int vaultY() { return layout==null ? 30:layout.ruins; }
    Mission restart()
    {
        Mission next=recreate();
        next.playerLivery=playerLivery;
        return next;
    }

    private Mission recreate()
    {
        if(terrain()!=null && (layout==null || !layout.terraced || terrain()!=TerrainLayout.terraces()))
        {
            if(layout==null) return trial ? Trials.start(faction,rival,terrain()):new Mission(true,terrain());
            int size=layout.authored ? layout.terraced ? -113:-112:layout.size;
            return Skirmish.withTerrain(size,layout.seed,faction,rival,terrain());
        }
        if(layout!=null && layout.authored) return Skirmish.terraces(faction,rival,layout.terraced);
        if(layout!=null) return Skirmish.start(layout.size,layout.seed,faction,rival);
        return trial ? Trials.start(faction,rival):new Mission();
    }
    TerrainLayout terrain() {
        return GameMap.elevation == null ? null : GameMap.elevation.layout;
    }

    final Frontier world;
    final Sites sites;
    final Logistics logistics;
    final Technology technology=new Technology(this);
    final Mobilization mobilization=new Mobilization(this);
    // A saved match retains the size its starting settlement was built with.
    int hallSize = Keep.width;
    int faction,rival=2;
    boolean trial;
    TeamLivery playerLivery=TeamLivery.BLUE;
    String name(GamePrototype t) { return Trials.name(t,faction); }
    final Battle battle=new Battle(this);
    Map map() { return world.layer==0 ? GameMap:world.cave; }
    Player TheHuman=new Player(0,0,0), enemy=new Player(0,0,0), nature=new Player(0,0,0);
    GameEntity keep,camp,leader,inspected,ruins;
    int rallyX,rallyY;
    int supplies,nextId=1;
    LinkedList<GamePrototype> queue=new LinkedList<>();
    LinkedList<GameEntity> producers=new LinkedList<>();
    final java.util.HashMap<Integer,List<GameEntity>> groups=new java.util.HashMap<>();
    List<GameEntity> selected=new ArrayList<>();
    int tick, wave, nextWave=FIRST, training, delivered, recruited, stage;
    int cameraX,cameraY,cameraTurn;
    final Camera.Motion cameraMotion=new Camera.Motion();
    final Camera.Zoom cameraZoom=new Camera.Zoom();
    String hint="";
    int hintUntil;
    int markX,markY,markUntil;
    boolean won,lost;

    // Visuals are transient. No state transition depends on them.
    record Effect(int x, int y, int end, String text, int color, int fromX, int fromY,int layer) {}
    List<Effect> effects=new ArrayList<>();

    Mission()
    {
        this(true);
    }

    Mission(boolean populate) {
        this(populate, null);
    }

    Mission(boolean populate, TerrainLayout terrain) {
        this(populate,terrain,Keep.width);
    }

    Mission(boolean populate, TerrainLayout terrain, int hallSize) {
        this.hallSize = hallSize;
        layout=null;
        GameMap=new Map(Crossing.WIDTH,Crossing.HEIGHT);
        Crossing.river(GameMap);
        world=new Frontier(this);
        sites=new Sites(this);
        logistics=new Logistics(this);
        world.initialize(terrain);
        if(populate) { Crossing.populate(this); world.survey(); sites.step(); }
    }

    Mission(int width, int height)
    {
        layout=null;
        GameMap=new Map(width,height);
        world=new Frontier(this);
        sites=new Sites(this);
        logistics=new Logistics(this);
        world.initialize(null);
    }

    Mission(Skirmish plan)
    {
        layout=plan;
        rules=Scenario.forMap(plan.size);
        GameMap=new Map(plan.size,plan.size);
        world=new Frontier(this);
        sites=new Sites(this);
        logistics=new Logistics(this);
        world.initialize(plan.terrainData);
    }

    GameEntity add(GamePrototype type, int x, int y)
    {
        Player owner=switch(type.Alignment) {
            case Human,Divnye -> TheHuman;
            case Tagr -> enemy;
            case Nature -> nature;
        };
        return spawn(type,GameMap,owner,x,y,0);
    }

    GameEntity spawn(GamePrototype type,Map map,Player owner,int x,int y,int angle)
    {
        GameEntity e=new GameEntity(type,map,owner,x,y,angle);
        e.id=nextId++;
        return e;
    }

    List<GameEntity> entities()
    {
        List<GameEntity> all=new ArrayList<>(nature.PlayerEntity);
        all.addAll(TheHuman.PlayerEntity);
        all.addAll(enemy.PlayerEntity);
        return all;
    }

    void say(String text, int seconds)
    {
        hint=text;
        hintUntil=tick+seconds*SECOND;
    }

    boolean hasKeep() {
        return keep!=null && keep.alive() && keep.owner==TheHuman;
    }

    int buildingsLeft() {
        int count = 0;
        for (var e : TheHuman.PlayerEntity)
            if (e.alive() && e.origin.building != Building.NONE) count++;
        return count;
    }

    void buildingLost(GameEntity e) {
        if (inspected == e) inspected = null;
        if (e == ruins) {
            ruins = null;
            return;
        }
        for (int i=producers.size()-1; i>=0; i--)
            if (producers.get(i) == e) sites.cancel(i);
        technology.buildingLost(e);
        if (e != keep) return;
        e.HitPoints = 0;
        e.destroyedAt = tick;
        if (Kingdom.human(e)) {
            ruins = spawn(Ruins,GameMap,nature,e.x,e.y,e.rotation);
            ruins.plinth = e.plinth;
        }
        if (e.owner==TheHuman && buildingsLeft()>0) say("Застава разрушена. Защитите оставшиеся постройки!",5);
    }

    void step()
    {
        if(won || lost) return;
        ++tick;
        aftermath.step(this);
        battle.step();
        technology.step();
        effects.removeIf(e -> e.end<=tick);
        if(wave>0 && tick==nextWave-15*SECOND)
            say("Дозор  •  Ещё один отряд подойдёт через 15 секунд.",5);
        if(tick==nextWave && camp.alive()) raid();
        for(int i=producers.size()-1;i>=0;i--)
            if(!producers.get(i).alive() || queue.get(i)==Warden && producers.get(i)!=logistics.altar) sites.cancel(i);
        if(!queue.isEmpty() && !technology.upgrading(producers.peek()) && --training<=0) deploy();
        if(trial) Trials.think(this);
        List<GameEntity> active=new ArrayList<>(TheHuman.PlayerEntity);
        active.addAll(enemy.PlayerEntity);
        for(GameEntity e:active)
            if(e.alive() && e.mobile())
            {
                mobilization.expire(e);
                e.action(this);
            }

        for(int i=selected.size()-1;i>=0;i--)
            if(!selected.get(i).alive()) remove(selected.get(i));
        if(inspected!=null && !inspected.alive()) inspected=null;
        if(layout!=null || GameMap.width==Crossing.WIDTH) collectSupplies();
        world.survey();
        sites.step();
        lost = !hasKeep() && buildingsLeft() == 0;
        won=!lost && !camp.alive();
        if(!won && !lost && !trial && hasKeep())
        {
            boolean raiders=enemy.PlayerEntity.stream().anyMatch(e -> e.wave==1);
            int next=wave==0 || raiders ? 0 : delivered!=3 ? 1 : recruited==0 ? 2 : 3;
            if(next!=stage)
            {
                stage=next;
                say(switch(stage) {
                    case 1 -> "Рада  •  Натиск отбит. Рабочих к жиле и к сосне, пора пополнить запасы!";
                    case 2 -> "Рада  •  Запасов хватит на подкрепление. Выбери заставу для найма.";
                    default -> "Ива  •  Вижу шатры за рекой. Веди бойцов через мост или под землёй к лагерю.";
                },7);
            }
        }
    }

    private void collectSupplies()
    {
        for(int i=0;i<caches().length;i++)
        {
            if((supplies&(1<<i))!=0) continue;
            int[] p=caches()[i];
            for(GameEntity e:TheHuman.PlayerEntity)
                if(e.location==GameMap && e.mobile() && e.distanceFrom(p[0],p[1])<=1)
                {
                    supplies|=1<<i;
                    TheHuman.Gold+=120;
                    TheHuman.Wood+=90;
                    effect(e,"+120 зол.  +90 дер.",Art.GOLD);
                    say("Нашли припасы для заставы! +120 золота и +90 дерева.",4);
                    break;
                }
        }
    }

    // A briefing reports a district. It is independent of undiscovered entities.
    int objectiveX() { return layout==null ? 52:layout.east; }
    int objectiveY() { return layout==null ? 33:layout.row; }

    String objective()
    {
        if (!hasKeep()) return "Защитите базу и разрушьте лагерь";
        if(layout!=null) return "Снесите лагерь на востоке  •  Натиск через "+seconds(nextWave-tick)+" с";
        if(trial) return "Испытание  •  "+FactionLabels.name(faction)+" / "+FactionLabels.name(rival);
        return switch(stage) {
            case 0 -> wave==0 ? "Удержите заставу. До натиска "+seconds(nextWave-tick)+" с"
                              : "Отбейте отряд у переправы";
            case 1 -> "Доставьте "+(delivered==0 ? "золото и дерево" : delivered==1 ? "дерево" : "золото");
            case 2 -> "На заставе наймите бойца";
            default -> "Разрушьте лагерь на северо-востоке";
        };
    }

    static int seconds(int ticks) { return (ticks+SECOND-1)/SECOND; }

    int workers()
    {
        return (int)(TheHuman.PlayerEntity.stream().filter(e -> e.origin==Worker || e.origin==Militia).count()
                +queue.stream().filter(t -> t==Worker).count());
    }

    int trainingTime() {
        return queue.isEmpty() ? 0 : queue.peek().trainTime();
    }

    boolean hire(GamePrototype type)
    {
        String lock = technology.recruitLock(active(), type);
        if (!lock.isEmpty()) {
            say(lock, 3);
            return false;
        }
        GameEntity producer=type.advancedProducer()!=null || type==Priest || type==Warden || type!=Worker && active()!=null && active().origin==Barracks ? active():keep;
        if (technology.upgrading(producer)) {
            say("До окончания улучшения найм в ратуше закрыт.", 3);
            return false;
        }
        if(producer==null || !producer.alive() || producer.owner!=TheHuman || producer.building!=0) return false;
        if((type==Priest || type==Warden) && producer.origin!=Shrine) return false;
        if(type==Warden && !logistics.canRecruit(producer)) return false;
        if(type==Worker && workers()>=2) say("На заставе уже есть два рабочих.",3);
        else if(queue.size()>=4) say("Очередь найма заполнена.",3);
        else if(sites.used()+sites.reserved()+rules.cost(type)>sites.cap()) say("Нужна продовольственная постройка.",3);
        else if(TheHuman.Gold<type.GoldCost || TheHuman.Wood<type.WoodCost)
            say("Не хватает припасов. Рабочим — ПКМ по жиле и сосне.",4);
        else {
            TheHuman.Gold-=type.GoldCost;
            TheHuman.Wood-=type.WoodCost;
            if(queue.isEmpty()) training=type.trainTime();
            queue.add(type);
            producers.add(producer);
            say(name(type)+" в очереди. Пойдёт к флажку.",3);
            return true;
        }
        return false;
    }

    // Expand the search if the closest deployment squares are occupied.
    int[] freeSpace(int x, int y, boolean[][] reserved, boolean air)
    {
        return freeSpace(GameMap,x,y,reserved,air);
    }

    int[] freeSpace(Map field,int x,int y,boolean[][] reserved,boolean air)
    {
        for(int r=0;r<Math.max(GameMap.width,GameMap.height);++r)
            for(int j=-r;j<=r;++j)
                for(int i=-r;i<=r;++i)
                    if(Math.max(Math.abs(i),Math.abs(j))==r && (reserved==null || field.visible(0,x+i,y+j)) && field.free(x+i,y+j,air)
                            && (reserved==null || !reserved[x+i][y+j]))
                        return new int[]{x+i,y+j};
        return null;
    }

    private void deploy()
    {
        GameEntity producer=producers.peek();
        int u=producer.exitX();
        int v=producer.exitY();
        if(sites.used()+rules.cost(queue.peek())>sites.cap() || !GameMap.free(u,v,queue.peek().air))
        {
            training=SECOND;
            return;
        }
        GameEntity e=spawn(queue.remove(),GameMap,TheHuman,u,v,0);
        producers.remove();
        if(e.origin==Warden) logistics.elite=e;
        if(!e.worker()) ++recruited;
        if(e.x!=rallyX || e.y!=rallyY)
        {
            int[] destination=freeSpace(rallyX,rallyY,null,false);
            if(destination!=null) begin(e,new Order(Command.MOVE,destination[0],destination[1],null));
        }
        training=trainingTime();
        effect(e,"В строю",0x91fbd2);
    }

    private void raid()
    {
        ++wave;
        nextWave=tick+INTERVAL;
        if(layout!=null && trial)
        {
            Expedition.attack(this);
            return;
        }
        for(int i=0;i<Math.min(3+wave,7);++i)
        {
            int[] p=layout==null ? freeSpace(Crossing.RIVER+6+i/3,Crossing.MAIN-1+i%3,null,false)
                    :freeSpace(layout.east-5-i/3,layout.row-1+i%3,null,false);
            if(p==null) break;
            GameEntity raider=spawn(trial ? i==0 ? Archer:i==1 ? Guard:Grunt:Grunt,GameMap,enemy,p[0],p[1],0);
            raider.wave=wave;
            if (hasKeep()) raider.target=keep;
            else begin(raider,new Order(Command.ADVANCE,keep.x,keep.y,null));
        }
        if(trial) { say("Противник собирает отряд. Защитите заставу.",4);return; }
        say(wave==1 ? "Торн  •  За мной! Наши стада не переживут ещё день без воды."
                    : "Ива  •  Снова пыль на дороге. К заставе!",6);
    }

    enum Command {
        MOVE("Идти"), ATTACK("Атаковать"), ADVANCE("С боем"), PATROL("Патруль"),
        STOP("Стоп"), HOLD("Держать позицию"), GATHER("Сбор"), RETURN("Доставка"),
        HEAL("Перевязка"), RALLY("Точка сбора"), BUILD("Стройка"), DIG("Рыть"),
        SEARCH("Искать золото"), LAMP("Светильник"), SHORE("Укрепить"), EXIT("Выход"),
        MUSTER("Мобилизация"), BACK_TO_WORK("К работе"),
        CARRY("Тесирит"), INSTALL("Установка"), EQUIP("Транспорт"), LEARN("Методика"), AUTO("Автопоиск"),
        TORCH("Факел"), POWER("Умение"), REPAIR("Ремонт"), AUTO_REPAIR("Авторемонт");
        final String name;
        Command(String name) { this.name=name; }
    }
    record Order(Command command, int x, int y, GameEntity target, int layer) {
        Order(Command command,int x,int y,GameEntity target) { this(command,x,y,target,0); }
    }

    GameEntity active()
    {
        if(selected.isEmpty()) return inspected;
        return selected.contains(leader) ? leader:selected.get(0);
    }

    void select(GameEntity e)
    {
        selected.clear();
        leader=inspected=null;
        if(e==null || !e.alive()) return;
        if(e.owner==TheHuman && e.mobile()) selected.add(leader=e);
        else inspected=e;
    }

    List<GameEntity> selectedByType() {
        var ordered=new ArrayList<>(selected);
        ordered.removeIf(e -> !e.alive());
        ordered.sort(java.util.Comparator.comparing((GameEntity e) -> e.origin.id()).thenComparingInt(e -> e.id));
        return ordered;
    }

    void remove(GameEntity e)
    {
        if(!selected.remove(e)) return;
        if(leader==e)
        {
            var ordered=selectedByType();
            leader=ordered.stream().filter(next -> next.origin==e.origin).findFirst()
                    .orElse(ordered.isEmpty() ? null:ordered.get(0));
        }
    }

    void cycleType() {
        cycleType(false);
    }

    void cycleType(boolean reverse) {
        GameEntity e=active();
        if(e==null || selected.size()<2) return;
        var ordered=selectedByType();
        var types=new java.util.LinkedHashMap<GamePrototype,GameEntity>();
        for(GameEntity next:ordered) types.putIfAbsent(next.origin,next);
        var leaders=new ArrayList<>(types.values());
        int index=leaders.indexOf(types.get(e.origin));
        if(index>=0 && leaders.size()>1)
            leader=leaders.get(Math.floorMod(index+(reverse ? -1:1),leaders.size()));
    }

    void focusType(GameEntity card,boolean remove) {
        if(!selected.contains(card)) return;
        if(remove)
        {
            selected.removeIf(e -> e.origin==card.origin);
            leader=selected.contains(leader) ? leader:active();
        }
        else
        {
            selected.removeIf(e -> e.origin!=card.origin);
            leader=card;
        }
    }

    void selectArmy(boolean workers)
    {
        select(null);
        for(GameEntity e:TheHuman.PlayerEntity)
            if(e.mobile() && (workers ? e.worker():!e.worker() || e.origin==Sapper)) selected.add(e);
        leader=active();
        if(selected.isEmpty()) say(workers ? "Наймите рабочего бесплатно на заставе." : "Наймите бойца на заставе.",3);
    }

    void order(int x, int y, GameEntity at)
    {
        issue(null,x,y,at,false);
    }

    private boolean accepts(GameEntity e, Command command, GameEntity at)
    {
        if(!e.mobile() || !e.alive() || e.owner!=TheHuman) return false;
        return switch(command) {
            case REPAIR -> Repair.available(this,e,at);
            case GATHER -> e.worker() && e!=logistics.carrier && at!=null && (at.origin==Mine || at.origin==Pine);
            case RETURN -> hasKeep() && e.worker() && e.cargo()!=null;
            case ATTACK -> at!=null && (at.owner==enemy || at==ruins) && e.origin.canHit(at.origin);
            case ADVANCE,PATROL,HOLD -> e.origin.weapon!=GamePrototype.Weapon.NONE;
            case HEAL -> e == active() && Healing.ability(this, e) != null && e.origin.healing.wounded(e, at);
            case STOP,MOVE -> true;
            default -> false;
        };
    }

    void issue(Command command, int x, int y, GameEntity at, boolean append)
    {
        if(!GameMap.inside(x,y)) return;
        if (technology.upgrading(active())) return;
        Map field=map();
        boolean seen=field.visible(0,x,y);
        if(at!=null && (at.location!=field || at.owner!=TheHuman && !world.visible(at))) at=null;
        if (command == Command.HEAL && (Healing.ability(this, active()) == null
                || !active().origin.healing.wounded(active(), at))) {
            say("Выберите раненую жрицу или союзника на том же слое.", 2);
            return;
        }
        if(command==Command.POWER)
        {
            if(active()!=null && active().owner==TheHuman && active().location==map()) battle.prepare(active(),x,y);
            return;
        }
        if (command == null && Repair.target(active(),at) && (at == ruins || active().cargo() == null)
                && active() != logistics.carrier) command = Command.REPAIR;
        if(logistics.task(command,x,y,at,append)) return;
        if((command==null || command==Command.GATHER) && seen && sites.context(x,y,at,append)) return;
        if(command==Command.RALLY && active()!=null && active().owner==TheHuman && (active()==keep || active().origin==Barracks))
        {
            if(field!=GameMap || !seen || GameMap.solid(x,y)) { say("Здесь нет прохода.",2); return; }
            rallyX=x; rallyY=y;
            mark(x,y);
            say("Здесь соберётся подкрепление.",3);
            return;
        }
        if(selected.isEmpty()) { say("Сначала выберите бойца или рабочего.",3); return; }
        Frontier.Gate stairs=command==null && field.remembersGate(0,x,y) ? world.gateAt(x,y):null;
        if(command==null)
        {
            if(at!=null && (at.origin==Mine || at.origin==Pine)) command=Command.GATHER;
            else if(at!=null && (at.owner==enemy || at==ruins)) command=Command.ATTACK;
            else if(at==keep && selected.stream().anyMatch(e -> e.cargo()!=null)) command=Command.RETURN;
            else command=Command.MOVE;
        }
        if(command==Command.ATTACK && (at==null || at.owner!=enemy && at!=ruins)) command=Command.ADVANCE;
        boolean travel=command==Command.MOVE || command==Command.ADVANCE || command==Command.PATROL;
        boolean[][] reserved=new boolean[GameMap.width][GameMap.height];
        int accepted=0;
        for(GameEntity e:selected)
        {
            if(!accepts(e,command,at)) continue;
            if(command==Command.STOP) { e.stop(); ++accepted; continue; }
            int u=x,v=y;
            if(travel)
            {
                if(!e.origin.air && seen && field.solid(x,y) && at!=keep) continue;
                if(e.origin.air && field.depth==1) continue;
                if(seen && stairs==null)
                {
                    int[] p=freeSpace(field,x,y,reserved,e.origin.air);
                    if(p==null) continue;
                    u=p[0]; v=p[1];
                }
                reserved[u][v]=true;
            }
            if (!append && command == Command.REPAIR && Repair.repairing(e) && e.order.target() == at) {
                e.orders.clear();
                e.order = new Order(command,u,v,at,field.depth);
                ++accepted;
                break;
            }
            if(!append) e.stop();
            if(e.orders.size()>=64) continue;
            GameEntity target=switch(command) {
                case GATHER,ATTACK,HEAL,REPAIR -> at;
                case RETURN -> keep;
                default -> null;
            };
            Order next=new Order(command,u,v,target,command==Command.RETURN ? 0:command==Command.HOLD ? e.location.depth:stairs!=null ? 1-field.depth:field.depth);
            if(e.order==null && e.orders.isEmpty() && (!append || e.motion==IDLE))
                begin(e,next);
            else e.orders.add(next);
            ++accepted;
            if (command == Command.REPAIR) break;
        }
        if(accepted==0)
        {
            if (command == Command.REPAIR) say(TheHuman.Wood == 0 ? "Для ремонта нужно дерево." :
                    "Выберите свою повреждённую постройку без ремонтника.",3);
            else if(command==Command.ATTACK && at.origin.air) say("По воздуху могут бить только стрелки.",3);
            else if(command==Command.GATHER) say("Рабочему нужна сосна или золотая жила.",3);
            else if(command==Command.RETURN) say("У рабочих нет груза.",3);
            else if(travel && seen && field.solid(x,y)) say("Здесь нет прохода.",2);
            else say("Нет подходящего бойца или очередь заполнена.",3);
            return;
        }
        if(travel || command==Command.ATTACK || command==Command.GATHER) mark(x,y);
        say((append && command!=Command.STOP ? "В очередь  •  ":"")+command.name+"  •  "+accepted,2);
    }

    private void mark(int x, int y)
    {
        markX=x; markY=y; markUntil=tick+SECOND;
    }

    void begin(GameEntity e, Order next)
    {
        e.clearAction();
        e.order=next;
        switch(next.command) {
            case MOVE,ADVANCE,PATROL -> {
                e.tx=next.x; e.ty=next.y;
                e.patrolX=e.x; e.patrolY=e.y;
            }
            case ATTACK,RETURN -> e.target=next.target;
            case GATHER -> {
                e.source=next.target;
                e.target=e.cargo()==null ? e.source:e.owner==enemy ? camp:hasKeep() ? keep:null;
            }
            default -> {}
        }
    }

    private GameEntity nearest(GameEntity e, int radius)
    {
        Player other=e.owner==enemy ? TheHuman:enemy;
        GameEntity best=null;
        for(GameEntity t:other.PlayerEntity)
        {
            if(t.location!=e.location || !e.location.visible(e.owner==TheHuman ? 0:1,t.x,t.y) ||
                    !e.location.canFire(e,t) || (!t.mobile() && t.origin!=Lamp) || !e.origin.canHit(t.origin) || t.worker() && e.wave>0) continue;
            int d=e.distanceTo(t);
            if(e.origin==Trebuchet && d<3) continue;
            if(d<=radius && (best==null || d<radius))
            {
                best=t;
                radius=d;
                if(t==logistics.carrier) return t;
            }
        }
        return best;
    }

    // A wave can switch to a visible building without learning hidden positions.
    private GameEntity raidTarget(GameEntity unit) {
        GameEntity best = null;
        for (var e : TheHuman.PlayerEntity) {
            if (e.location != unit.location || e.origin.building == Building.NONE
                    || !unit.origin.canHit(e.origin) || !world.seen(1,e)) continue;
            if (best == null || unit.distanceTo(e) < unit.distanceTo(best)) best = e;
        }
        return best;
    }

    void chooseAction(GameEntity e)
    {
        if(e.target!=null && !e.target.alive()) e.clearAction();
        if(layout!=null && trial && e.origin==Warden && Expedition.cast(this,e)) return;
        if(mobilization.act(e) || logistics.act(e) || sites.act(e)) return;
        if (e.wave>0 && !hasKeep() && (e.order==null || e.order.command==Command.ADVANCE)) {
            GameEntity target = raidTarget(e);
            if (target != null && e.order != null) e.clearAction();
            e.target = target;
        }
        if(e.wave>0 && hasKeep())
        {
            if(layout!=null && trial && world.seen(1,keep) && e.order!=null && e.order.command==Command.ADVANCE)
                e.clearAction();
            if(e.order==null)
            {
                if(layout!=null && trial && !world.seen(1,keep))
                    begin(e,new Order(Command.ADVANCE,layout.west,layout.row,null));
                else e.target=keep;
            }
        }
        if(e.tx!=-1 && e.x==e.tx && e.y==e.ty && (e.order==null || e.order.layer==e.location.depth))
        {
            if(e.order!=null && e.order.command==Command.PATROL && e.orders.isEmpty())
            {
                e.tx=e.patrolX; e.ty=e.patrolY;
                e.patrolX=e.x; e.patrolY=e.y;
                e.path=null;
            }
            else e.clearAction();
        }
        while(e.order==null && !e.orders.isEmpty())
        {
            Order order=e.orders.remove();
            if(order.target==null || order.target.alive()) begin(e,order);
            if(mobilization.act(e) || logistics.act(e) || sites.act(e)) return;
        }
        if (Repair.act(this,e)) return;
        Healing healing = Healing.ability(this, e);
        if (healing != null && healing.act(this, e)) {
            return;
        }
        Command command=e.order==null ? null:e.order.command;
        if(e.order!=null && e.order.layer!=e.location.depth)
        {
            Frontier.Gate stairs=e.location.remembersGate(e.owner==TheHuman ? 0:1,e.order.x,e.order.y) ?
                    world.gateAt(e.order.x,e.order.y):null;
            int depth=e.order.layer;
            if(world.travel(e,depth,e.order.x,e.order.y,stairs))
            {
                if(stairs!=null && e.location.depth==depth && command==Command.MOVE) e.clearAction();
                return;
            }
        }
        if(e.order!=null && e.order.target()!=null && e.order.target().location!=e.location)
        {
            e.clearAction();
            return;
        }
        if(command==Command.ATTACK && e.target!=null && (e.location!=e.target.location || !world.seen(e.owner==TheHuman ? 0:1,e.target)))
        {
            e.clearAction();
            return;
        }
        GameEntity goal=e.target;
        int range=e.origin.range;
        if(e.tx!=-1)
        {
            if(command==Command.ADVANCE || command==Command.PATROL)
                goal=nearest(e,Math.max(3,range));
            if(e.owner==TheHuman && goal==null && command==Command.ADVANCE && camp.distanceFrom(e.tx,e.ty)<=2 && world.seen(0,camp) && e.origin.canHit(Camp) && e.distanceTo(camp)<=range)
                goal=camp;
            if(goal==null)
            {
                if(e.location.visible(e.owner==TheHuman ? 0:1,e.tx,e.ty) && !e.location.free(e.tx,e.ty,e.origin.air) && e.blocked>0)
                {
                    int[] p=freeSpace(e.location,e.tx,e.ty,null,e.origin.air);
                    if(p!=null) { e.tx=p[0]; e.ty=p[1]; }
                }
                advance(e,null,0);
                return;
            }
        }
        if(!e.worker() || e.origin==Sapper && command!=Command.GATHER && command!=Command.RETURN)
        {
            if(goal==null || !goal.mobile() && command!=Command.ATTACK)
            {
                int radius=command==Command.HOLD ? range:Math.max(range,goal==null ? 3:2);
                GameEntity threat=nearest(e,radius);
                if(threat!=null) goal=threat;
            }
            if(goal==null && e.owner==TheHuman && command==Command.ADVANCE && camp.distanceFrom(e.tx,e.ty)<=2 && camp.alive() && world.seen(0,camp) && e.origin.canHit(Camp) && e.distanceTo(camp)<=range)
                goal=camp;
            if(e.owner==enemy && logistics.carrier!=null && logistics.carrier.owner==TheHuman &&
                    e.distanceTo(logistics.carrier)<=6 && e.location.visible(1,logistics.carrier.x,logistics.carrier.y))
                goal=logistics.carrier;
            if(goal!=null && !e.origin.canHit(goal.origin)) return;
        }
        else if(goal!=null)
        {
            Interaction interaction=e.canInteract(goal);
            if(interaction==null) { e.clearAction(); return; }
            range=interaction.getDistance();
        }
        if(goal==null) return;
        if(e.distanceTo(goal)>range)
        {
            if(command!=Command.HOLD) advance(e,goal,range);
            return;
        }
        if(e.location.elevation!=null && command!=null && !e.location.canFire(e,goal) && !e.worker())
        {
            if(command!=Command.HOLD) advance(e,goal,1);
            return;
        }
        e.blocked=0;
        if (e.origin == Trebuchet) {
            if (e.distanceTo(goal) < 3) return;
            e.aimX = goal.x;
            e.aimY = goal.y;
        }
        e.face(goal);
        e.opponent=goal;
        if(e.worker() && (goal.owner==e.owner || goal.owner==nature)) e.start(WORK,goal==keep ? 12:36);
        else e.start(ATTACK,e.origin.interval());
    }

    private void advance(GameEntity e, GameEntity goal, int range)
    {
        advance(e,goal==null ? e.tx:goal.x,goal==null ? e.ty:goal.y,goal,range);
    }

    void advance(GameEntity e,int x,int y,GameEntity goal,int range)
    {
        if(e.rootUntil>tick) return;
        Map GameMap=e.location;
        if(e.path==null || e.path.isEmpty() || x!=e.pathX || y!=e.pathY || range!=e.pathRange ||
                !GameMap.canStep(e,e.x,e.y,e.path.peek()))
        {
            e.path=GameMap.setPath(e,x,y,goal,range);
            e.pathX=x; e.pathY=y; e.pathRange=range;
        }
        if(e.path!=null && !e.path.isEmpty() && GameMap.canStep(e,e.x,e.y,e.path.peek()))
        {
            e.blocked=0;
            e.step(e.path.poll());
            return;
        }
        if(++e.blocked>=6)
        {
            if(goal!=null && e.tx!=-1)
            {
                e.blocked=0;
                advance(e,null,0);
                return;
            }
            if(e.cargo()!=null || e==logistics.carrier)
            {
                e.blocked=0;
                e.start(IDLE,15);
                if(e.owner==TheHuman && selected.contains(e)) say("Путь занят. Груз сохранён, жду прохода.",2);
                return;
            }
            e.clearAction();
            if(e.owner==TheHuman && selected.contains(e)) say("Путь закрыт. Выберите другую точку.",3);
        }
        else e.start(IDLE,5);
    }

    void heal()
    {
        List<GameEntity> healers=new ArrayList<>(selected);
        GameEntity primary=active();
        Healing healing = Healing.ability(this, primary);
        if (healing != null) {
            if (primary.motion != WALK && primary.motion != HEAL) {
                healing.act(this, primary);
            }
            return;
        }
        if(healers.remove(primary)) healers.add(0,primary);
        for(GameEntity e:healers)
            if(primary!=null && e.origin==primary.origin && e.origin.canHeal() && !(e.origin==Priest && battle.side(e)==1) && e.cooldown==0 && e.motion!=WALK && e.motion!=HEAL)
            {
                GameEntity patient=e;
                for(GameEntity t:TheHuman.PlayerEntity)
                    if(t.mobile() && e.distanceTo(t)<=3 && e.location.line(e.x,e.y,t.x,t.y) &&
                            t.origin.HitPointsMax-t.HitPoints>patient.origin.HitPointsMax-patient.HitPoints)
                        patient=t;
                e.face(patient);
                e.start(HEAL,16);
                e.cooldown=GameEntity.HEAL_TIME;
                say("Перевязка  •  +65 здоровья союзникам в радиусе 3 клеток.",3);
                return;
            }
        say("Выберите лекаря, Раду или стража без перезарядки. Остановитесь для перевязки.",3);
    }

    void impact(GameEntity e)
    {
        GameEntity t=e.opponent;
        if (e.motion == WORK && Repair.repairing(e)) {
            Repair.impact(this,e);
            return;
        }
        if(e.motion==HEAL && (e.origin==Warden || e.origin==Priest && battle.side(e)==1)) { battle.applyPower(e);return; }
        if (e.motion == HEAL && Healing.ability(this, e) != null) {
            e.origin.healing.impact(e);
            return;
        }
        if(e.motion==HEAL)
        {
            for(GameEntity ally:TheHuman.PlayerEntity)
                if(ally.mobile() && e.distanceTo(ally)<=3 && e.location.line(e.x,e.y,ally.x,ally.y))
                {
                    int gain=Math.min(GameEntity.HEAL_AMOUNT,ally.origin.HitPointsMax-ally.HitPoints);
                    ally.HitPoints+=gain;
                    if(gain>0) effect(ally,"+"+gain,0x88ffb8);
                }
        }
        if(t==null || !t.alive()) return;
        if(e.motion==ATTACK && e.location==t.location &&
                (e.location.elevation==null || world.seen(e.owner==TheHuman ? 0:1,t)) && e.location.canFire(e,t) && e.origin.canHit(t.origin) && e.distanceTo(t)<=e.origin.range
                && (e.origin != Trebuchet || e.distanceTo(t) >= 3 && t.x == e.aimX && t.y == e.aimY))
        {
            if(t==keep && hasKeep() && (t.HitPoints==t.maxHealth() || t.HitPoints%100<e.origin.damage))
                say("Застава под ударом! Вернитесь на защиту!",4);
            e.face(t);
            int damage=battle.strike(e,t);
            if(damage>0 && !t.alive()) aftermath.finish(this,e,t);
            effects.add(new Effect(t.centerX(),t.centerY(),tick+12,damage==0 ? "Мимо":"−"+damage,0xffdb9a,
                    e.origin.bow() ? e.centerX():-1,e.centerY(),t.location.depth));
        }
        if(e.motion==WORK)
        {
            if(sites.impact(e)) return;
            Picker picker=(Picker)e.canInteract(t);
            if(picker==null) return;
            boolean drop=t==keep || t==camp;
            boolean gold=picker instanceof GoldPicker;
            picker.perform(e);
            if(drop && e.owner==TheHuman) delivered|=gold ? 1:2;
            effect(drop ? t:e,(drop ? "+":"")+picker.maxamount+(gold ? " зол.":" дер."),
                    gold ? 0xffda73:0xd6f297);
            e.target=drop ? e.source:e.owner==enemy ? camp:hasKeep() ? keep:null;
            if(drop && (e.source==null || !e.orders.isEmpty()))
            {
                e.order=null;
                e.source=e.target=null;
            }
        }
    }

    void effect(GameEntity e, String text, int color)
    {
        effects.add(new Effect(e.centerX(),e.centerY(),tick+22,text,color,-1,-1,e.location.depth));
    }
}
