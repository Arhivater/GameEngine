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

    Map GameMap=new Map();
    Player TheHuman=new Player(0,0,0), enemy=new Player(0,0,0), nature=new Player(0,0,0);
    GameEntity keep,camp;
    LinkedList<GamePrototype> queue=new LinkedList<>();
    List<GameEntity> selected=new ArrayList<>();
    int tick, wave, nextWave=FIRST, training, delivered, recruited, stage;
    int cameraX=0, cameraY=480;
    String hint="";
    int hintUntil;
    int markX,markY,markUntil;
    boolean won,lost;

    // Visuals are transient. No state transition depends on them.
    record Effect(int x, int y, int end, String text, int color, int fromX, int fromY) {}
    List<Effect> effects=new ArrayList<>();

    Mission()
    {
        this(true);
    }

    Mission(boolean populate)
    {
        for(int y=0;y<Map.SIZE;y++)
            if((y<5 || y>6) && (y<11 || y>13) && (y<19 || y>20))
                GameMap.water[12][y]=GameMap.water[13][y]=true;
        if(!populate) return;

        keep=add(Keep,4,11);
        camp=add(Camp,19,4);
        add(Mine,0,9);
        add(Pine,1,16);
        add(Pine,1,14);
        add(Worker,3,11);
        add(Worker,3,13);
        selected.add(add(Captain,8,12));
        add(Guard,8,13);
        add(Scout,7,11);
        add(Chief,19,7);
        add(Grunt,18,6);
        add(Grunt,22,8);
        for(int[] p:new int[][]{{0,2},{1,2},{2,3},{3,2},{4,3},{5,2},{8,6},{9,6},
                {10,7},{0,7},{0,14},{3,16},{4,16},{4,18},{6,20},{7,20},{8,21},
                {9,20},{10,19},{11,16},{15,2},{16,2},{17,1},{18,1},{22,1},{23,2},
                {24,3},{24,6},{23,10},{21,13},{22,13},{23,14},{15,16},{16,17},
                {19,20},{18,21},{21,21},{20,22},{0,21},{1,21},{2,20}})
            add(Pine,p[0],p[1]);
        for(int[] p:new int[][]{{5,8},{6,8},{9,8},{10,9},{9,15},{10,15},{10,16},
                {16,9},{17,9},{17,10},{21,11},{7,3},{8,3},{16,14},{17,14},{5,19}})
            add(Rock,p[0],p[1]);
        say("Ива  •  Выбери рабочего в шляпе. ПКМ по жиле, второго отправь к сосне.",8);
    }

    GameEntity add(GamePrototype type, int x, int y)
    {
        Player owner=switch(type.Alignment) {
            case Human,Divnye -> TheHuman;
            case Tagr -> enemy;
            case Nature -> nature;
        };
        return new GameEntity(type,GameMap,owner,x,y);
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

    void step()
    {
        if(won || lost) return;
        ++tick;
        effects.removeIf(e -> e.end<=tick);
        if(wave>0 && tick==nextWave-15*SECOND)
            say("Дозор  •  Ещё один отряд подойдёт через 15 секунд.",5);
        if(tick==nextWave && camp.alive()) raid();
        if(!queue.isEmpty() && --training<=0) deploy();
        List<GameEntity> active=new ArrayList<>(TheHuman.PlayerEntity);
        active.addAll(enemy.PlayerEntity);
        for(GameEntity e:active)
            if(e.alive() && e.mobile()) e.action(this);

        selected.removeIf(e -> !e.alive());
        lost=!keep.alive();
        won=!lost && !camp.alive();
        if(!won && !lost)
        {
            boolean raiders=enemy.PlayerEntity.stream().anyMatch(e -> e.wave==1);
            int next=wave==0 || raiders ? 0 : delivered!=3 ? 1 : recruited==0 ? 2 : 3;
            if(next!=stage)
            {
                stage=next;
                say(switch(stage) {
                    case 1 -> "Рада  •  Натиск отбит. Рабочих к жиле и к сосне, пора пополнить запасы!";
                    case 2 -> "Рада  •  Запасов хватит на подкрепление. Выбери бойца в панели найма.";
                    default -> "Ива  •  Вижу шатры за рекой. Выбери бойцов (1), нажми End и ПКМ по лагерю.";
                },7);
            }
        }
    }

    String objective()
    {
        return switch(stage) {
            case 0 -> wave==0 ? "Удержите заставу. До натиска "+seconds(nextWave-tick)+" с"
                              : "Отбейте отряд у переправы";
            case 1 -> "Доставьте "+(delivered==0 ? "золото и дерево" : delivered==1 ? "дерево" : "золото");
            case 2 -> "Наймите стража или лучника";
            default -> "Разрушьте лагерь на северо-востоке";
        };
    }

    static int seconds(int ticks) { return (ticks+SECOND-1)/SECOND; }

    int workers()
    {
        return (int)(TheHuman.PlayerEntity.stream().filter(GameEntity::worker).count()
                +queue.stream().filter(t -> t==Worker).count());
    }

    boolean hire(GamePrototype type)
    {
        if(type==Worker && workers()>=2) say("На заставе уже есть два рабочих.",3);
        else if(queue.size()>=4) say("Очередь найма заполнена.",3);
        else if(TheHuman.PlayerEntity.size()-1+queue.size()>=LIMIT) say("В отряде уже 16 человек.",3);
        else if(TheHuman.Gold<type.GoldCost || TheHuman.Wood<type.WoodCost)
            say("Не хватает припасов. Рабочим — ПКМ по жиле и сосне.",4);
        else {
            TheHuman.Gold-=type.GoldCost;
            TheHuman.Wood-=type.WoodCost;
            if(queue.isEmpty()) training=TRAIN;
            queue.add(type);
            say(type.name+" в очереди. Сбор у заставы.",3);
            return true;
        }
        return false;
    }

    // Expand the search if the closest deployment squares are occupied.
    private int[] freeSpace(int x, int y, boolean[][] reserved)
    {
        for(int r=0;r<Map.SIZE;++r)
            for(int j=-r;j<=r;++j)
                for(int i=-r;i<=r;++i)
                    if(Math.max(Math.abs(i),Math.abs(j))==r && GameMap.free(x+i,y+j)
                            && (reserved==null || !reserved[x+i][y+j]))
                        return new int[]{x+i,y+j};
        return null;
    }

    private void deploy()
    {
        int[] p=freeSpace(7,12,null);
        if(p==null) { training=SECOND; return; }
        GameEntity e=add(queue.remove(),p[0],p[1]);
        if(!e.worker()) ++recruited;
        training=queue.isEmpty() ? 0:TRAIN;
        effect(e,"В строю",0x91fbd2);
    }

    private void raid()
    {
        ++wave;
        nextWave=tick+INTERVAL;
        for(int i=0;i<Math.min(3+wave,7);++i)
        {
            int[] p=freeSpace(17+i/3,11+i%3,null);
            if(p==null) break;
            GameEntity raider=add(Grunt,p[0],p[1]);
            raider.wave=wave;
            raider.target=keep;
        }
        say(wave==1 ? "Торн  •  За мной! Наши стада не переживут ещё день без воды."
                    : "Ива  •  Снова пыль на дороге. К заставе!",6);
    }

    void selectArmy(boolean workers)
    {
        selected.clear();
        for(GameEntity e:TheHuman.PlayerEntity)
            if(e.mobile() && e.worker()==workers) selected.add(e);
        if(selected.isEmpty()) say(workers ? "Наймите рабочего бесплатно." : "Наймите бойца на заставе.",3);
    }

    void order(int x, int y, GameEntity at)
    {
        if(!Map.inside(x,y)) return;
        if(selected.isEmpty()) { say("Сначала выберите бойца или рабочего.",3); return; }
        boolean gather=at!=null && (at.origin==Mine || at.origin==Pine);
        boolean attack=at!=null && at.owner==enemy;
        if(!gather && !attack && at!=keep && GameMap.solid(x,y))
        {
            say("Здесь нет прохода.",2);
            return;
        }
        boolean[][] reserved=new boolean[Map.SIZE][Map.SIZE];
        int accepted=0;
        for(GameEntity e:selected)
        {
            if(!e.mobile() || !e.alive() || e.owner!=TheHuman) continue;
            if(gather && !e.worker() || attack && e.worker()) continue;
            e.stop();
            if(gather)
            {
                e.source=at;
                e.target=e.cargo()==null ? at:keep;
            }
            else if(attack || at==keep && e.cargo()!=null) e.target=at;
            else {
                int[] p=freeSpace(x,y,reserved);
                if(p==null) continue;
                e.tx=p[0]; e.ty=p[1];
                reserved[e.tx][e.ty]=true;
            }
            ++accepted;
        }
        if(accepted==0)
        {
            say(gather ? "Выберите рабочего с рюкзаком." : "Для этого приказа нужны бойцы.",3);
            return;
        }
        markX=x; markY=y; markUntil=tick+SECOND;
        say(gather ? "Добыча и доставка  •  "+at.origin.name : attack ?
                "Атака  •  "+at.origin.name : "Приказ принят  •  "+accepted,2);
    }

    private GameEntity nearest(GameEntity e, int radius)
    {
        Player other=e.owner==enemy ? TheHuman:enemy;
        GameEntity best=null;
        for(GameEntity t:other.PlayerEntity)
        {
            if(!t.mobile() || t.worker() && e.wave>0) continue;
            int d=e.distanceTo(t);
            if(d<=radius && (best==null || d<radius))
            {
                best=t;
                radius=d;
            }
        }
        return best;
    }

    void chooseAction(GameEntity e)
    {
        if(e.target!=null && !e.target.alive()) e.stop();
        if(e.wave>0 && keep.alive()) e.target=keep;
        if(e.tx!=-1 && e.x==e.tx && e.y==e.ty) e.stop();
        if(e.tx!=-1)
        {
            if(!GameMap.free(e.tx,e.ty) && e.blocked>0)
            {
                int[] p=freeSpace(e.tx,e.ty,null);
                if(p!=null) { e.tx=p[0]; e.ty=p[1]; }
            }
            advance(e,null,0);
            return;
        }

        GameEntity goal=e.target;
        int range=e.origin.range;
        if(!e.worker())
        {
            // Engage nearby defenders en route to a building, then resume the order.
            if(goal==null || !goal.mobile())
            {
                GameEntity threat=nearest(e,goal==null ? Math.max(range,3):Math.max(range,2));
                if(threat!=null) goal=threat;
            }
            if(goal==null && e.owner==TheHuman && camp.alive() && e.distanceTo(camp)<=range)
                goal=camp;
        }
        else if(goal!=null)
        {
            Interaction interaction=e.canInteract(goal);
            if(interaction==null) { e.stop(); return; }
            range=interaction.getDistance();
        }
        if(goal==null) return;
        if(e.distanceTo(goal)>range)
        {
            advance(e,goal,range);
            return;
        }
        e.blocked=0;
        e.face(goal);
        e.opponent=goal;
        if(e.worker()) e.start(WORK,goal==keep ? 12:36);
        else e.start(ATTACK,e.origin.bow() ? 24:20);
    }

    private void advance(GameEntity e, GameEntity goal, int range)
    {
        e.path=GameMap.setPath(e,e.tx,e.ty,goal,range);
        if(e.path!=null && !e.path.isEmpty())
        {
            e.blocked=0;
            e.step(e.path.poll());
            return;
        }
        // Give a moving neighbour time to clear a bridge. A permanently
        // unreachable order is cancelled and stays interruptible while waiting.
        if(++e.blocked>=6)
        {
            e.stop();
            if(e.owner==TheHuman && selected.contains(e)) say("Путь закрыт. Выберите другую точку.",3);
        }
        else e.start(IDLE,5);
    }

    void heal()
    {
        for(GameEntity e:selected)
            if(e.origin.canHeal() && e.cooldown==0 && e.motion!=WALK && e.motion!=HEAL)
            {
                GameEntity patient=e;
                for(GameEntity t:TheHuman.PlayerEntity)
                    if(t.mobile() && e.distanceTo(t)<=3 &&
                            t.origin.HitPointsMax-t.HitPoints>patient.origin.HitPointsMax-patient.HitPoints)
                        patient=t;
                e.face(patient);
                e.start(HEAL,16);
                e.cooldown=GameEntity.HEAL_TIME;
                say("Перевязка  •  +65 здоровья союзникам в радиусе 3 клеток.",3);
                return;
            }
        say("Выберите Раду или стража без перезарядки. Остановитесь для перевязки.",3);
    }

    void impact(GameEntity e)
    {
        GameEntity t=e.opponent;
        if(e.motion==HEAL)
        {
            for(GameEntity ally:TheHuman.PlayerEntity)
                if(ally.mobile() && e.distanceTo(ally)<=3)
                {
                    int gain=Math.min(GameEntity.HEAL_AMOUNT,ally.origin.HitPointsMax-ally.HitPoints);
                    ally.HitPoints+=gain;
                    if(gain>0) effect(ally,"+"+gain,0x88ffb8);
                }
        }
        if(t==null || !t.alive()) return;
        if(e.motion==ATTACK && e.distanceTo(t)<=e.origin.range)
        {
            if(t==keep && (t.HitPoints==Keep.HitPointsMax || t.HitPoints%100<e.origin.damage))
                say("Застава под ударом! Нажмите Home, чтобы вернуться к ней.",4);
            e.face(t);
            t.inflictDamage(e.origin.damage);
            effects.add(new Effect(t.centerX(),t.centerY(),tick+12,"−"+e.origin.damage,0xffdb9a,
                    e.origin.bow() ? e.centerX():-1,e.centerY()));
        }
        if(e.motion==WORK)
        {
            Picker picker=(Picker)e.canInteract(t);
            if(picker==null) return;
            boolean drop=t==keep;
            boolean gold=picker instanceof GoldPicker;
            picker.perform(e);
            if(drop) delivered|=gold ? 1:2;
            effect(drop ? keep:e,(drop ? "+":"")+picker.maxamount+(gold ? " зол.":" дер."),
                    gold ? 0xffda73:0xd6f297);
            e.target=drop ? e.source:keep;
        }
    }

    private void effect(GameEntity e, String text, int color)
    {
        effects.add(new Effect(e.centerX(),e.centerY(),tick+22,text,color,-1,-1));
    }
}
