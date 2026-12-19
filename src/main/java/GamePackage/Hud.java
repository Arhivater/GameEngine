package GamePackage;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.Game.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.Landscape.TILE;

class Hud {
    static final Rectangle mini=new Rectangle(1694,875,190,190);
    static final Rectangle SIDE_COLORS_BUTTON=new Rectangle(1680,837,218,31);
    private final View view;
    private static final int GRID=1354,ROW=846,STEP=74,CELL=66,ROW_STEP=73;
    private static final int CARD_COLUMNS=13,CARDS_PER_PAGE=CARD_COLUMNS*2;
    private static final int CARDS=435;
    private GameEntity pageLeader;
    private int page;
    private record Slot(int cell, char key, String title, String detail, String disabled,
                        Mission.Command command, GamePrototype hire, Technology.Tech tech) {
        Slot(int cell, char key, String title, String detail, String disabled,
                Mission.Command command, GamePrototype hire) {
            this(cell, key, title, detail, disabled, command, hire, null);
        }
    }

    Hud(View view) { this.view=view; }

    private List<Slot> slots(Mission m)
    {
        List<Slot> slots=new ArrayList<>();
        GameEntity e=m.active();
        if(e==null || e.owner!=m.TheHuman) return slots;
        if(!e.mobile())
        {
            if (m.technology.upgrading(e)) {
                slots.add(new Slot(0,'X',"Отменить улучшение","Возврат 100%","",BUILD,null));
                return slots;
            }
            if(e.building>0)
            {
                slots.add(new Slot(0,'X',"Отмена",e.building==e.origin.buildTime() ? "Возврат 100%":"Возврат 50%","",BUILD,null));
                return slots;
            }
            if(m.technology.humans(e.owner)) {
                for(var tech:Technology.Tech.values()) {
                    if(tech==Technology.Tech.PROSPECTING || !tech.buildings.contains(e.origin) || m.technology.has(e.owner,tech)) continue;
                    if(tech==Technology.Tech.FORTRESS && e.hallTier()<2) continue;
                    String detail=tech.gold+" зол. "+tech.wood+" дер. • "+Mission.seconds(tech.duration)+" с";
                    int left=m.technology.remaining(e.owner,tech);
                    String reason=left>0 ? "Осталось "+Mission.seconds(left)+" с":m.technology.blocked(e.owner,e,tech);
                    slots.add(new Slot(tech.slot,tech.key,tech.title,detail,reason,null,null,tech));
                }
            }
            if (m.technology.humans(e.owner)) {
                if (e.origin == Barracks) {
                    recruit(slots, m, e, Crossbow, 10, 'N');
                    recruit(slots, m, e, Shield, 11, 'P');
                }
                if (e.origin == Yard) recruit(slots, m, e, Trebuchet, 0, 'Z');
            }
            switch(e.origin.building) {
                case OUTPOST,BARRACKS -> {
                    for(int i=0;i<Mission.Recruits.length;i++)
                    {
                        GamePrototype t=Mission.Recruits[i];
                        if(e.origin==Barracks && t==Worker) continue;
                        String cost=t==Worker ? "Бесплатно  "+m.workers()+"/2":t.GoldCost+" зол.  "+t.WoodCost+" дер.";
                        String reason=t==Worker && m.workers()>=2 ? "Рабочих уже двое":
                                m.queue.size()>=4 ? "Очередь заполнена":
                                m.sites.used()+m.sites.reserved()+m.rules.cost(t)>m.sites.cap() ? "Отряд полон":
                                m.TheHuman.Gold<t.GoldCost ? "Мало золота":m.TheHuman.Wood<t.WoodCost ? "Мало дерева":"";
                        slots.add(new Slot(i,"ZCV".charAt(i),m.name(t),cost,reason,null,t));
                    }
                    GamePrototype extra=Trials.specialist(m.faction);
                    slots.add(new Slot(2+3,'E',extra.name,extra.GoldCost+" зол. "+extra.WoodCost+" дер.","",null,extra));
                    if(e.origin==Keep)
                    {
                        var tech=Technology.Tech.PROSPECTING;
                        int remaining=m.technology.remaining(m.TheHuman,tech);
                        String detail=m.technology.goldCost(tech)+" зол.  •  "+Mission.seconds(tech.duration)+" с";
                        String reason=remaining>0 ? "Осталось "+Mission.seconds(remaining)+" с":
                                m.technology.blocked(m.TheHuman,e,tech);
                        slots.add(new Slot(4,'J',"Методика",detail,reason,LEARN,null));
                    }
                    if(m.mobilization.availableAt(e))
                    {
                        int nearby=m.mobilization.count(e,false), recalled=m.mobilization.count(e,true);
                        String blocked=e.musterReady>m.tick ? "Откат "+Mission.seconds(e.musterReady-m.tick)+" с":
                                nearby==0 ? "Нет рабочих без груза и транспорта":"";
                        slots.add(new Slot(6,'M',"Мобилизация","Рабочих рядом: "+nearby,blocked,MUSTER,null));
                        slots.add(new Slot(7,'U',"К работе","Отозвать ополчение",recalled==0 ? "Нет ополчения":"",BACK_TO_WORK,null));
                    }
                    slots.add(new Slot(3,'T',"Точка сбора","ПКМ по земле или мини-карте","",RALLY,null));
                }
                case SHRINE -> {
                    slots.add(new Slot(0,'Z',m.name(Priest),"50 зол. 25 дер.","",null,Priest));
                    String reason=m.logistics.altar!=e ? "Нужен тесирит":
                            m.logistics.elite!=null || m.queue.contains(Warden) ? "Элита уже есть":"";
                    slots.add(new Slot(1,'C',m.name(Warden),"100 зол. 60 дер.",reason,null,Warden));
                }
                default -> { /* Passive functions are displayed in the info pane. */ }
            }
            return slots;
        }
        boolean workers=e.worker();
        if(workers && m.world.layer==1 && e.worker())
        {
            slots.add(new Slot(0,'M',"Идти","По штреку","",MOVE,null));
            slots.add(new Slot(1,'J',"Рыть",m.rules.get(Scenario.Key.DIG_COST)+" дер.", "",DIG,null));
            slots.add(new Slot(2,'I',"Укрепить",m.rules.get(Scenario.Key.SHORE_COST)+" дер.","",SHORE,null));
            slots.add(new Slot(3,'X',"Стоп","Сброс очереди","",STOP,null));
            slots.add(new Slot(4,'N',"Искать золото","ПКМ • авто",m.technology.allows(e.owner,SEARCH) ? "":"Нужна методика",SEARCH,null));
            slots.add(new Slot(5,'O',m.faction==1 ? "Солнцесвет":"Светильник",m.rules.get(Scenario.Key.LAMP_COST)+" дер.",m.faction==2 ? "Ночное зрение":"",LAMP,null));
            slots.add(new Slot(6,'U',"Выход",m.rules.get(Scenario.Key.EXIT_COST)+" дер.","",EXIT,null));
            slots.add(new Slot(7,'Y',"Автопоиск",e.auto ? "Включён":"Выключен",m.technology.allows(e.owner,SEARCH) ? "":"Нужна методика",AUTO,null));
            slots.add(new Slot(8,'F',"Погрузить","Тесирит",e.transport==0 ? "Нужен транспорт":"",CARRY,null));
            return slots;
        }
        if(workers && !view.game.buildingMenu) slots.add(new Slot(1,'E',Rules.transport[m.faction+1],e.transport!=0 ? "Снять":m.rules.get(Scenario.Key.EQUIP)+" дер.","",EQUIP,null));
        if(workers && view.game.buildingMenu)
        {
            GamePrototype[] types=m.technology.humans(e.owner) ? new GamePrototype[]{Shaft,Field,Tower,Shop,Shrine,Barracks,Yard}:m.faction==0 ? new GamePrototype[]{Shaft,Field,Tower,Shop,Shrine,Barracks}:new GamePrototype[]{Shaft,Field,Tower,Shop,Shrine};
            for(int i=0;i<types.length;i++)
            {
                GamePrototype t=types[i];
                slots.add(new Slot(i,"ZCVFTGY".charAt(i),m.name(t),t.GoldCost+" зол.  "+t.WoodCost+" дер.",m.technology.buildingLock(e.owner,t),BUILD,t));
            }
            return slots;
        }
        if(workers && m.faction==1)
            slots.add(new Slot(5,'O',"Светильник",m.rules.get(Scenario.Key.LAMP_COST)+" дер.","",LAMP,null));
        if (Repair.worker(e)) {
            String detail = "+5 ОЗ/с • 1 дер./с • до 6 с • ПКМ авто " + (e.autoRepair ? "вкл." : "выкл.");
            String lock = e.cooldown > 0 ? "Откат "+Mission.seconds(e.cooldown)+" с" :
                    e == m.logistics.carrier ? "Несёт тесирит" : e.owner.Wood < 1 ? "Нужно дерево" : "";
            if (m.ruins!=null && m.world.visible(m.ruins)) {
                detail = "Руины • восстановить за "+Mission.seconds(Repair.duration(m)-m.ruins.workTime)+" с";
                if (e.cooldown==0 && e!=m.logistics.carrier) lock = "";
            }
            slots.add(new Slot(9,'I',"Ремонт",detail,lock,REPAIR,null));
        }
        if(workers) slots.add(new Slot(8,'K',"Строить","Здания","",BUILD,null));
        boolean fighters=m.selected.stream().anyMatch(t -> t.origin.weapon!=GamePrototype.Weapon.NONE);
        slots.add(new Slot(0,'M',"Идти","Без боя","",MOVE,null));
        if(fighters)
        {
            slots.add(new Slot(1,'F',"Атаковать","Цель или земля","",ATTACK,null));
            slots.add(new Slot(2,'J',"С боем","По земле","",ADVANCE,null));
            slots.add(new Slot(2,'P',"Патруль","Туда и обратно","",PATROL,null));
            slots.add(new Slot(4,'H',"Держать позицию","Без погони","",HOLD,null));
        }
        slots.add(new Slot(3,'X',"Стоп","Сброс очереди","",STOP,null));
        if(workers)
        {
            slots.add(new Slot(5,'G',"Собрать","Жила или сосна","",GATHER,null));
            boolean cargo=m.selected.stream().anyMatch(u -> u.cargo()!=null);
            slots.add(new Slot(7,'R',"Сдать груз","На заставу",!m.hasKeep() ? "Нет заставы" : cargo ? "":"Нет груза",RETURN,null));
        }
        if(!workers && m.battle.mayLight(e))
            slots.add(new Slot(5,'O',e.torch ? "Погасить":"Взять свет","У заставы",!e.torch && !m.hasKeep() ? "Застава разрушена" : !e.torch && e.distanceTo(m.keep)>3 ? "Далеко от заставы":"",TORCH,null));
        if(e.origin==Warden || e.origin==Priest && m.faction==1) slots.add(new Slot(8,'Y',m.faction==0 ? "Защита":m.faction==1 ? "Корни":"Буря",m.faction==0 ? "Радиус 4":"Указать цель",e.cooldown>0 ? "Откат "+Mission.seconds(e.cooldown)+" с":"",POWER,null));
        int cd=m.selected.stream().filter(u -> u.origin==e.origin && u.origin.canHeal()).mapToInt(u -> u.cooldown).min().orElse(-1);
        Healing healing = Healing.ability(m, e);
        if (healing != null) {
            String detail = "+" + healing.amount() + " ОЗ • " + healing.cost() + " маны • дальность " + healing.range()
                    + " • ПКМ авто " + (e.auto ? "вкл." : "выкл.");
            String disabled = e.mana < healing.cost() ? "Мало маны" : "";
            slots.add(new Slot(6, 'Q', "Лечение", detail, disabled, HEAL, null));
        } else if(cd>=0 && !(e.origin==Priest && m.faction==1))
        {
            String reason=cd>0 ? "Откат "+Mission.seconds(cd)+" с":
                    m.selected.stream().anyMatch(t -> t.origin==e.origin && t.origin.canHeal() && t.cooldown==0 &&
                            t.motion!=GameEntity.Motion.WALK && t.motion!=GameEntity.Motion.HEAL) ? "":"Остановитесь";
            slots.add(new Slot(6,'Q',"Перевязка","+65  •  3 клетки",reason,HEAL,null));
        }
        return slots;
    }

    private void recruit(List<Slot> slots, Mission m, GameEntity e, GamePrototype t, int cell, char key) {
        String reason = m.technology.recruitLock(e, t);
        if (reason.isEmpty()) {
            if (m.queue.size() >= 4) reason = "Очередь заполнена";
            else if (m.sites.used() + m.sites.reserved() + m.rules.cost(t) > m.sites.cap()) reason = "Отряд полон";
            else if (e.owner.Gold < t.GoldCost || e.owner.Wood < t.WoodCost) reason = "Мало припасов";
        }
        slots.add(new Slot(cell, key, t.name, t.GoldCost+" зол. "+t.WoodCost+" дер. • "+
                Mission.seconds(t.trainTime())+" с", reason, null, t));
    }

    private String id(Slot s)
    {
        if(s.tech!=null) return s.tech.id;
        if(s.command==LAMP && view.game.mission.world.layer==0) return "surfaceLamp";
        if(s.command==BUILD && s.hire!=null) return "build."+s.hire.id();
        if(s.command==BUILD && !view.game.mission.active().mobile()) return "cancel";
        if(s.command!=null) return s.command.name();
        if(s.hire.advancedProducer()!=null) return "hire."+s.hire.id();
        if(s.hire==Priest) return "hire4";
        if(s.hire==Warden) return "hire5";
        return "hire"+Math.min(3,s.cell);
    }

    boolean shortcut(int code)
    {
        for(Slot slot:slots(view.game.mission))
            if(view.game.controls.is(id(slot),code)) { invoke(slot);return true; }
        return false;
    }

    void click(String action)
    {
        for(Slot slot:slots(view.game.mission))
            if(id(slot).equals(action)) { invoke(slot);return; }
    }

    boolean auto(Point p)
    {
        Mission m = view.game.mission;
        if (Repair.worker(m.active()) && m.active().owner == m.TheHuman && !view.game.buildingMenu
                && m.world.layer == 0 && area("REPAIR").contains(p)) {
            Repair.toggle(m);
            return true;
        }
        for(Slot slot:slots(view.game.mission))
            if (area(id(slot)).contains(p) && (slot.command == SEARCH && slot.disabled.isEmpty()
                    || slot.command == HEAL && Healing.ability(view.game.mission, view.game.mission.active()) != null))
            {
                view.game.command(AUTO);
                return true;
            }
        return false;
    }

    private Rectangle area(String id)
    {
        return commandCell(view.game.controls.actions.get(id).slot());
    }

    static Rectangle commandCell(int i) {
        return new Rectangle(GRID+i%4*STEP,ROW+i/4*ROW_STEP,CELL,CELL);
    }

    static Rectangle cardCell(int i) {
        return new Rectangle(CARDS+i%CARD_COLUMNS*64,905+i/CARD_COLUMNS*66,55,58);
    }

    private void invoke(Slot slot)
    {
        if(!slot.disabled.isEmpty()) view.game.mission.say(slot.disabled,2);
        else if(slot.tech!=null) {
            Mission m=view.game.mission;
            m.technology.start(m.TheHuman,m.active(),slot.tech);
        }
        else if(slot.command==BUILD)
        {
            Mission m=view.game.mission;
            if (m.technology.cancelUpgrade(m.active())) return;
            if(m.active().building>0) m.sites.cancel(m.active());
            else {
                view.game.targeting=null;
                view.game.buildingMenu=true;
                view.game.placing=slot.hire;
                view.game.angle=0;
            }
        }
        else if(slot.hire!=null) view.game.mission.hire(slot.hire);
        else view.game.command(slot.command);
    }

    String commandHint(Point point) {
        for(Slot slot:slots(view.game.mission))
        {
            String id=id(slot);
            if(!area(id).contains(point)) continue;
            String detail=slot.detail;
            if(!slot.disabled.isEmpty()) detail+=" • "+slot.disabled;
            else if(slot.command==MOVE || slot.command==ATTACK || slot.command==PATROL
                    || slot.command==ADVANCE || slot.command==GATHER)
                detail+=" • Shift: добавить в очередь";
            return slot.title+" ["+view.game.controls.key(id)+"]"+(detail.isEmpty() ? "":"  •  "+detail);
        }
        return "";
    }

    private void commandGrid(Graphics2D g, Mission m)
    {
        GameEntity e=m.active();
        if(e==null || e.owner!=m.TheHuman) return;
        for(int i=0;i<12;i++)
        {
            Rectangle cell=commandCell(i);
            box(g,0x640c0912,cell.x,cell.y,cell.width,cell.height);
            frame(g,0x503839,cell.x,cell.y,cell.width,cell.height);
        }
        for(Slot slot:slots(m))
        {
            String id=id(slot);
            Rectangle area=area(id);
            int x=area.x,y=area.y;
            boolean over=area.contains(view.mouse),enabled=slot.disabled.isEmpty();
            boolean hot=enabled && (over || slot.command!=null && view.game.targeting==slot.command ||
                    (slot.command==SEARCH || slot.command==HEAL) && e.auto || e.order!=null && slot.command==e.order.command());
            int trim=!enabled ? 0x594440:hot ? GOLD:0x9a7046;
            grad(g,hot ? 0x98502a:enabled ? 0x48322a:0x2a2022,0x160f19,x,y,CELL,CELL);
            if(slot.hire!=null && slot.command==null)
            {
                g.drawImage(view.sprites.recruitPortrait(slot.hire,m,view.game.sideColors),x+3,y+3,CELL-6,CELL-6,null);
                if(!enabled) box(g,0x94161018,x+3,y+3,CELL-6,CELL-6);
            }
            else if(slot.tech!=null) {
                HudGlyph.draw(g,"LEARN",x+CELL/2,y+CELL/2-5,enabled);
                text(g,slot.tech==Technology.Tech.VOIVODESHIP ? "Т2":slot.tech==Technology.Tech.FORTRESS ? "Т3":slot.tech.id,
                        x+CELL/2,y+16,13,enabled ? GOLD:MUTE,true,false);
                int left=m.technology.remaining(e.owner,slot.tech);
                if(left>0) box(g,GREEN,x+3,y+CELL-6,(CELL-6)*(slot.tech.duration-left)/slot.tech.duration,4);
            }
            else HudGlyph.draw(g,id,x+CELL/2,y+CELL/2-3,enabled);
            if (id.equals("cancel") && m.technology.upgrading(e)) {
                line(g, RED, 5, x+18, y+15, x+46, y+43);
                line(g, RED, 5, x+46, y+15, x+18, y+43);
            }
            if(!enabled)
            {
                g.setColor(color(MUTE));
                g.drawArc(x+7,y+44,10,12,0,180);
                box(g,MUTE,x+6,y+50,12,8);
                box(g,INK,x+11,y+52,2,4);
            }
            if(hot && !over)
            {
                frame(g,GOLD,x+3,y+3,CELL-6,CELL-6);
                diamond(g,GOLD,x+8,y+9,3);
            }
            if (slot.command == HEAL && Healing.ability(m, e) != null) {
                box(g, INK, x + 3, y + 3, CELL - 6, 6);
                box(g, 0x61ceff, x + 3, y + 3, (CELL - 6) * e.mana / e.origin.healing.capacity(), 5);
                text(g, String.valueOf(e.mana), x + 15, y + CELL - 5, 12, PAPER, true, false);
            }
            String key=view.game.controls.key(id);
            int keyWidth=Math.min(CELL-7,10+g.getFontMetrics(SANS.deriveFont(11f)).stringWidth(key));
            box(g,0xd018141e,x+CELL-keyWidth-3,y+CELL-17,keyWidth,14);
            text(g,key,x+CELL-keyWidth/2-3,y+CELL-5,11,enabled ? PAPER:MUTE,true,false);
            bevel(g,x,y,CELL,CELL,trim);
            if (slot.command == REPAIR && e.autoRepair) {
                frame(g,GOLD,x+2,y+2,CELL-4,CELL-4);
                diamond(g,GOLD,x+10,y+10,5);
                diamond(g,INK,x+10,y+10,2);
            }
            view.buttons.add(new View.Button(area,()->click(id)));
        }
    }

    void draw(Graphics2D g, Mission m)
    {
        g.drawImage(view.cap,0,0,null);
        bevel(g,0,0,Game.WIDTH-1,TOP-1,0x92653c);
        for(int i=0;i<3;i++)
        {
            int x=27+i*5,y=42-i*5;
            box(g,0x49271e,x-10,y-5,21,13);
            box(g,0xd18c2d,x-9,y,19,6);
            box(g,GOLD,x-9,y-4,19,5);
            box(g,PAPER,x-7,y-4,11,2);
            x=206+i*8; y=i==1 ? 36:45;
            line(g,0x191320,13,x,y,x+10,y-19);
            line(g,0xb2662f,9,x,y,x+10,y-19);
            line(g,0x854324,4,x,y,x+10,y-19);
            oval(g,0xffcb76,x,y,5,4);
        }
        label(g,"Золото",64,28,16,GOLD);
        label(g,String.valueOf(m.TheHuman.Gold),64,55,23,PAPER);
        label(g,"Дерево",240,28,16,0xc0e99c);
        label(g,String.valueOf(m.TheHuman.Wood),240,55,23,PAPER);
        if (m.hasKeep()) {
            label(g,(m.technology.humans(m.TheHuman) ? "Т"+m.keep.hallTier()+"  ":"Застава   ")+m.keep.HitPoints+" / "+m.keep.maxHealth(),382,35,20,PAPER);
            view.bar(g,382,48,214,m.keep);
        } else label(g,"Построек   "+m.buildingsLeft(),382,39,20,GOLD);
        diamond(g,BRASS,644,36,8);
        String goal=m.objective();
        int font=20;
        while(font>13 && g.getFontMetrics(SANS.deriveFont((float)font)).stringWidth(goal)>400) font--;
        label(g,goal,670,32,font,PAPER);
        label(g,"Места  "+m.sites.used()+" + "+m.sites.reserved()+" / "+m.sites.cap()+
                "      •      Волна  "+m.wave+"      •      ×"+m.battle.speed,670,56,16,MUTE);
        int phase=m.battle.phase();
        boolean night=phase==2;
        oval(g,night ? 0x9bceff:GOLD,1101,35,13,13);
        if(night) oval(g,0x231824,1107,29,11,11);
        else for(int i=0;i<8;i++) diamond(g,GOLD,1101+20*Math.sin(i*Math.PI/4),35+20*Math.cos(i*Math.PI/4),2);
        g.setColor(color(BRASS));g.setStroke(new BasicStroke(2));
        g.drawArc(1075,9,52,52,90,-360*m.rules.time(m.tick)/m.rules.cycle());
        label(g,Rules.phaseName[phase],1135,33,18,PAPER);
        label(g,m.battle.left()+" с",1135,55,16,GOLD);
        Controls keys=view.game.controls;
        view.button(g,keys.key("army")+"  Бойцы",1260,14,138,43,false,()->view.game.chooseArmy(false));
        view.button(g,keys.key("workers")+"  Рабочие",1410,14,145,43,false,()->view.game.chooseArmy(true));
        view.button(g,keys.key("base")+(m.hasKeep() ? "  Застава" : "  База"),1567,14,151,43,m.active()==m.keep,view.game::chooseKeep);
        view.button(g,"Esc  Пауза",1733,14,166,43,false,()->view.game.showScreen(Game.Screen.PAUSE));

        g.drawImage(view.belt,0,BOTTOM,null);
        bevel(g,0,BOTTOM,Game.WIDTH-1,Game.HEIGHT-BOTTOM-1,0xa07043);
        for(int x:new int[]{410,1335,1660}) line(g,0x75513b,2,x,848,x,1060);
        portrait(g,m);
        group(g,m);
        commandGrid(g,m);
        minimap(g,m);
        sideColorsButton(g);
        view.button(g,keys.key("layer")+(m.world.layer==0 ? "  Поверхность":"  Подземелье"),1680,TOP+12,218,40,false,view.game::layer);
        Rectangle compass=new Rectangle(1619,TOP+12,47,40);
        view.button(g,(m.cameraTurn==0 ? "С":(m.cameraTurn+1)+"/16"),compass.x,compass.y,compass.width,compass.height,
                m.cameraTurn!=0,()->view.game.turnCamera(0));
        String hint=m.tick<m.hintUntil ? m.hint:"";
        if(view.game.buildingMenu && view.game.placing==null) hint="Выберите здание   •   Esc  Отмена";
        if(view.game.targeting!=null)
            hint=view.game.targeting.name+"   •   ЛКМ по цели   /   Shift в очередь   /   Esc отмена";
        if (view.game.targeting == REPAIR)
            hint = "Ремонт • выберите повреждённую постройку или руины своей ратуши";
        if (view.game.targeting == HEAL) {
            hint = "Лечение  •  Выберите себя или раненого союзника  /  Esc отмена";
        }
        if(view.game.targeting==DIG && m.sites.worker()!=null)
        {
            int n=view.game.branch.size();
            int dur=m.rules.get(m.faction==2 ? Scenario.Key.BURROW:Scenario.Key.DIG);
            hint="Shift+ЛКМ  Ветка   •   "+n+" кл.   "+n*m.rules.get(Scenario.Key.DIG_COST)+" дер.   "+
                    String.format(java.util.Locale.ROOT,"%.1f",n*dur/20.)+" с работы   •   ЛКМ  Начать   /   Esc  Отменить";
        }
        if(view.game.placing!=null) hint=view.game.placing.name+"   •   "+keys.key("rotate")+" / "+keys.key("reverse")+"  Поворот     ЛКМ  Стройка     Esc  Отмена";
        GameEntity current=m.active();
        String detail=StatusPanel.draw(g,m,current,view.mouse);
        if(!detail.isEmpty()) hint=detail;
        String tooltip=commandHint(view.mouse);
        if(!tooltip.isEmpty()) hint=tooltip;
        if (SIDE_COLORS_BUTTON.contains(view.mouse))
        {
            String key=keys.key("sideColors");
            hint="Цвета сторон: "+view.game.sideColors.label+"  •  Только ваш экран  •  ЛКМ"+
                    (key.equals("—") ? "":" / "+key);
        }
        if(view.mouse.x>=1060 && view.mouse.x<=1250 && view.mouse.y>=0 && view.mouse.y<TOP)
            hint="Далее  •  "+Rules.phaseName[(m.battle.phase()+1)%4]+" через "+m.battle.left()+" с";
        if(compass.contains(view.mouse))
            hint="Ракурс: "+keys.key("cameraLeft")+" / "+keys.key("cameraRight")+" или СКМ с перетаскиванием   •   ЛКМ: сброс";
        if(!hint.isEmpty())
        {
            g.setFont(SANS.deriveFont(20f));
            int w=g.getFontMetrics().stringWidth(hint)+44;
            box(g,0xe7191018,960-w/2,BOTTOM-49,w,39);
            frame(g,0x896038,960-w/2,BOTTOM-49,w,39);
            text(g,hint,960,BOTTOM-23,20,GOLD,true,false);
        }
    }

    private static final Rectangle PORTRAIT = new Rectangle(22,853,158,158);
    private GameEntity inspectedHall;
    private int hallOffset;

    boolean rotateHall(Point point, int steps) {
        Mission m = view.game.mission;
        if (m == null || m.keep == null || m.active() == null || m.active()!=m.keep && m.active()!=m.ruins || !Kingdom.human(m.keep)
                || !PORTRAIT.contains(point)) return false;
        if (inspectedHall != m.active()) hallOffset = 0;
        inspectedHall = m.active();
        hallOffset = Math.floorMod(hallOffset+steps,Animation.DIRECTIONS);
        return true;
    }

    int hallDirection(Mission m) {
        int base = new Camera(m).orientation(m.keep)*(Animation.DIRECTIONS/4);
        return (base + (inspectedHall == m.active() ? hallOffset : 0)) % Animation.DIRECTIONS;
    }

    private void inspectHall(Graphics2D g, Mission m) {
        int heading = hallDirection(m);
        var stage = (Graphics2D)g.create(18,BOTTOM-466,344,456);
        grad(stage,0x243145,0x302226,0,0,344,456);
        bevel(stage,0,0,344,456,BRASS);
        text(stage,(m.keep.alive() ? "Ратуша" : "Руины")+"   •   Т"+m.keep.hallTier()+"   •   "+m.keep.width()+"×"+m.keep.height(),172,30,19,GOLD,true,false);
        stage.translate(172,302);
        if (m.ruins!=null) TownHall.site(stage,m,heading,TownHall.ruinFrame(m),view.game.sideColors);
        else TownHall.draw(stage,m.keep,heading,Kingdom.cycle(m.keep,m.tick),m.tick,view.game.sideColors);
        stage.translate(-172,-302);
        text(stage,"Колесо мыши   •   Ракурс "+(heading+1)+" / "+Animation.DIRECTIONS,
                172,438,16,PAPER,true,false);
        stage.dispose();
    }

    private void portrait(Graphics2D g, Mission m)
    {
        GameEntity e=m.active();
        if (e!=null && e.owner!=m.TheHuman && !m.world.visible(e)) e=null;
        if (inspectedHall != e) {
            inspectedHall = null;
            hallOffset = 0;
        }
        if(e==null)
        {
            label(g,"Переправа",32,911,29,GOLD);
            label(g,view.game.controls.key("army")+"   Бойцы      "+view.game.controls.key("workers")+"   Рабочие",32,963,21,PAPER);
            label(g,view.game.controls.key("base")+"   Застава и найм",32,1001,21,PAPER);
            return;
        }
        if(e.mobile()) g.drawImage(view.sprites.portrait(e,m.tick,view.game.sideColors),22,853,158,158,null);
        else {
            int x=e.centerX()*30,y=e.centerY()*30;
            Graphics2D icon=(Graphics2D)g.create(22,853,158,158);
            grad(icon,0x723623,0x14111c,0,0,158,158);
            double scale=e.origin==Camp ? .63:e.origin==Keep ? .39:e.origin==Yard ? .52:1;
            icon.translate(79,e==m.keep ? 109:e==m.camp || e.origin==Yard ? 102:79);
            icon.scale(scale,scale);
            if (e == m.ruins) {
                icon.translate(0,20);
                icon.scale(.47,.47);
                TownHall.site(icon,m,hallDirection(m),TownHall.ruinFrame(m),view.game.sideColors);
                if (PORTRAIT.contains(view.mouse)) inspectHall(g,m);
            } else if (e == m.keep && Kingdom.human(e)) {
                TownHall.draw(icon,e,hallDirection(m),Kingdom.cycle(e,m.tick),m.tick,view.game.sideColors);
                if (PORTRAIT.contains(view.mouse)) inspectHall(g,m);
            } else {
                icon.translate(-x,-y);
                if(!BuildingDamage.structure(e.origin)) Landscape.icon(icon,e);
                else Workshop.structure(icon,e,m.tick,null,view.game.sideColors);
            }
            icon.dispose();
        }
        bevel(g,20,851,162,162,BRASS);
        if (!e.mobile() && (e==m.ruins || BuildingDamage.structure(e.origin))) ownership(g,m,e);
        String name=Trials.name(e.origin,m.battle.side(e));
        if (e == m.keep && m.technology.humans(e.owner)) name = "Ратуша • Т"+e.hallTier();
        label(g,name,198,885,name.length()>13 ? 16:name.length()>10 ? 19:23,GOLD);
        label(g,e.owner==m.nature ? "Местность":e.origin==Scout ? "Дивные":Rules.factions[m.battle.side(e)],198,916,18,MUTE);
        if(e.owner!=m.nature || e==m.ruins)
        {
            label(g,e.HitPoints+" / "+e.maxHealth(),198,955,21,PAPER);
            view.bar(g,198,971,187,e);
        }
        else label(g,e.origin==Rock ? "Преграда":"Источник",198,963,20,PAPER);
        String status=e.order==null ? e.motion==GameEntity.Motion.ATTACK ? "В бою":"На месте":e.order.command().name;
        if(e.origin==Militia) status="Ополчение • "+Mission.seconds(e.militiaUntil-m.tick)+" с";
        if(e.orders.size()>0) status+="   +"+e.orders.size();
        if(e.mobile())
        {
            String state=e.rootUntil>m.tick ? "Корни "+Mission.seconds(e.rootUntil-m.tick)+" с":
                    e.poisonUntil>m.tick ? "Яд "+Mission.seconds(e.poisonUntil-m.tick)+" с":
                    e.protectedUntil>m.tick ? "Защита "+Mission.seconds(e.protectedUntil-m.tick)+" с":
                    e.slowUntil>m.tick ? "Замедление "+Mission.seconds(e.slowUntil-m.tick)+" с":m.battle.reason(e);
            label(g,state,198,1030,15,GOLD);
            label(g,e.location.depth==0 ? "Поверхность":"Штрек",268,1048,15,MUTE);
        }
        if(e.mobile() && m.selected.size()>1)
            label(g,e.worker() ? StatusPanel.cargo(m,e):"Урон "+e.origin.minDamage()+"–"+e.origin.maxDamage()+
                    "    Броня "+m.battle.armor(e)+"    Точность "+m.battle.accuracy(e)+"%",22,1070,15,GOLD);
        label(g,e.mobile() ? status:e.building>0 ? "Строится":"",22,1048,19,PAPER);
    }

    private String composition(List<GameEntity> units)
    {
        StringBuilder s=new StringBuilder();
        GamePrototype[] types={Captain,Scout,Worker,Guard,Archer};
        String[][] names={{"Рада"},{"Ива"},{"рабочий","рабочих","рабочих"},
                {"страж","стража","стражей"},{"лучник","лучника","лучников"}};
        for(int i=0;i<types.length;i++)
        {
            int n=0;
            for(GameEntity e:units) if(e.origin==types[i]) ++n;
            if(n==0) continue;
            if(!s.isEmpty()) s.append(" · ");
            s.append(i<2 ? names[i][0]:n+" "+names[i][n==1 ? 0:n<=4 ? 1:2]);
        }
        for(GamePrototype type:new GamePrototype[]{Sapper,Rider,Flyer,Priest,Warden})
        {
            int n=0;
            for(GameEntity e:units) if(e.origin==type) n++;
            if(n!=0) { if(!s.isEmpty()) s.append(" · "); s.append(view.game.mission.name(type)).append(" ×").append(n); }
        }
        return s.toString();
    }

    private void group(Graphics2D g, Mission m)
    {
        GameEntity e=m.active();
        if (e!=null && e==m.ruins) {
            label(g,"Руины ратуши • Т"+m.keep.hallTier(),440,894,23,GOLD);
            label(g,"ПКМ рабочим • восстановить за "+Mission.seconds(Repair.duration(m)-e.workTime)+" с",440,944,19,PAPER);
            label(g,"ПКМ бойцами • разрушить остатки и открыть проход",440,989,19,PAPER);
            return;
        }
        if(e!=null && e.owner==m.TheHuman && (e==m.keep || e.origin==Yard || e.origin==Shrine || e.origin.building==Building.BARRACKS))
        {
            if (e == m.keep && m.technology.humans(e.owner)) {
                int tier = e.hallTier();
                var next = tier == 1 ? Technology.Tech.VOIVODESHIP : Technology.Tech.FORTRESS;
                String heading = tier == 3 ? "Ратуша Т3 • Крепость" :
                        "Улучшить ратушу   Т"+tier+" → Т"+(tier+1)+"  ["+view.game.controls.key(next.id)+"]";
                if (m.technology.upgrading(e)) {
                    heading = "Ратуша   Т"+tier+" → Т"+(tier+1)+"   ["+view.game.controls.key("cancel")+"] Отмена";
                    int left = m.technology.remaining(e.owner, next);
                    box(g, INK, 806, 1005, 335, 7);
                    box(g, GREEN, 806, 1005, 335*(next.duration-left)/next.duration, 7);
                }
                label(g, heading, 806, 997, 19, GOLD);
                if (tier < 3) {
                    int left = m.technology.remaining(e.owner, next);
                    String reason = m.technology.blocked(e.owner, e, next);
                    String status = left > 0 ? "Улучшение • "+Mission.seconds(left)+" с" :
                            reason.isEmpty() ? next.gold+" зол.  "+next.wood+" дер.  •  "+Mission.seconds(next.duration)+" с" : reason;
                    label(g, status, 806, 1044, 17, left > 0 ? GREEN : PAPER);
                }
            }
            label(g,"Найм   "+m.queue.size()+" / 4",CARDS,877,24,GOLD);
            if(!m.queue.isEmpty()) label(g,"ЛКМ  Отменить",938,876,18,GREEN);
            if(!m.queue.isEmpty())
                for(int j=0;j<4;j++) frame(g,0x98633e,CARDS+j*92,897,72,72);
            int i=0;
            for(GamePrototype type:m.queue)
            {
                int x=CARDS+92*i++;
                g.drawImage(view.sprites.recruitPortrait(type,m,view.game.sideColors),x,897,72,72,null);
                int index=i-1;
                view.buttons.add(new View.Button(new Rectangle(x,897,72,72),()->m.sites.cancel(index)));
                bevel(g,x,897,72,72,i==1 ? GOLD:BRASS);
            }
            if(m.queue.isEmpty()) label(g,"Очередь пуста",CARDS,945,21,MUTE);
            else
            {
                label(g,m.technology.upgrading(m.producers.peek()) ? "Пауза" : Mission.seconds(m.training)+" с",835,946,23,PAPER);
                box(g,INK,CARDS,990,348,11);
                box(g,GREEN,CARDS,990,348*(m.trainingTime()-m.training)/m.trainingTime(),10);
            }
            label(g,"Рабочих  "+m.workers()+" / 2      Мест  "+m.sites.used()+" + "+m.sites.reserved()+" / "+m.sites.cap(),
                    CARDS,1044,18,PAPER);
            return;
        }
        if(m.selected.size()<2)
        {
            label(g,e==null ? "Управление":e.mobile() ? e.worker() ? "Груз и передвижение":"Боевые характеристики":"Сведения",CARDS,878,24,GOLD);
            String first="Зажмите ЛКМ и обведите союзников.",second="Shift+клик меняет состав группы.";
            if(e!=null && e.worker())
            {
                first=Rules.transport[e.transport]+"  •  "+(e==m.logistics.carrier ? "Тесирит":e.cargo()==null ?
                        "Груз 0 / "+m.rules.load(e.transport):e.cargo().amount+(e.cargo() instanceof GoldPicker ? " золота":" дерева"));
                second=e==m.logistics.carrier ? "ПКМ по своему святилищу для установки.":
                        e.location.depth==1 ? "Крепите рыхлую породу для провоза груза.":"ПКМ по жиле или сосне. Доставка автоматическая.";
            }
            else if(e!=null && (e.mobile() || e.origin.building==Building.TOWER))
            {
                first="Урон "+e.origin.minDamage()+"–"+e.origin.maxDamage()+"    Броня "+m.battle.armor(e)+"    Точность "+m.battle.accuracy(e)+"%";
                second=m.battle.reason(e)+"    •    Дальность "+(e.origin==Trebuchet ? "3–9" : e.origin.range)+
                        (e.origin.weapon==GamePrototype.Weapon.BOTH ? "    Земля и воздух":"    Земля");
            }
            else if(e!=null)
            {
                if(e.owner==m.TheHuman)
                {
                    first=e.building>0 ? "Стройка  "+(100-e.building*100/e.origin.buildTime())+"%":
                            e.origin==Shaft ? "Рудник • рабочему ПКМ по входу":
                            e.origin==Field ? "+8 мест":e.origin==Lamp ? "Освещает штрек":"Транспорт • 25 дерева";
                    second=e.plinth ? "Цоколь на склоне":"";
                }
                else {
                first=e==m.camp ? "Лагерь Торна":e.origin==Rock ? "Не пройти по земле":"Запасы не иссякают";
                second=e==m.camp ? "Разрушьте лагерь, сохранив заставу.":e.origin==Mine ? "20 золота за рейс":
                        e.origin==Pine ? "15 дерева за рейс":"Ищите обход.";
                }
            }
            if(e!=null && e.mobile())
            {
                int sight=m.battle.vision(e,e.location.depth==1 ? 5:e.origin.air ? 10:7);
                if(e.location.depth==0) sight+=e.location.altitude[e.x][e.y];
                int ticks=(e.origin.ticksToMove*m.rules.delay(e.transport)+50)/100;
                if(e.slowUntil>m.tick) ticks+=5;
                String speed=String.format(java.util.Locale.ROOT,"%.1f",20.0/ticks);
                label(g,"Обзор "+sight+"    Ход "+speed+" кл/с"+(e.origin.damage==0 ? "":
                        "    Удар "+(e.origin.interval()/20.)+" с"),CARDS,1001,16,PAPER);
            }
            label(g,first,CARDS,926,21,PAPER);
            label(g,second,CARDS,963,17,MUTE);
            label(g,"Камера   "+view.game.controls.key("up")+"      Лагерь   "+view.game.controls.key("end")+"      Справка   "+view.game.controls.key("help"),CARDS,1044,16,GOLD);
            return;
        }
        var cards=m.selectedByType();
        label(g,"Выбрано: "+cards.size(),CARDS,865,23,GOLD);
        label(g,view.game.controls.key("type")+"   Сменить тип",747,864,17,PAPER);
        String description=composition(cards);
        int size=18;
        while(size>13 && g.getFontMetrics(SANS.deriveFont((float)size)).stringWidth(description)>875) --size;
        label(g,description,CARDS,892,size,PAPER);
        if(pageLeader!=e)
        {
            pageLeader=e;
            page=Math.max(0,cards.indexOf(e))/CARDS_PER_PAGE;
        }
        int count=Math.max(1,(cards.size()+CARDS_PER_PAGE-1)/CARDS_PER_PAGE);
        page=Math.min(page,count-1);
        if(count>1)
            view.button(g,"Стр. "+(page+1)+"/"+count+"  ›",1105,840,185,30,false,()->{
                page=(page+1)%count;
            });
        for(int i=0;i<CARDS_PER_PAGE && page*CARDS_PER_PAGE+i<cards.size();i++)
        {
            GameEntity unit=cards.get(page*CARDS_PER_PAGE+i);
            Rectangle area=cardCell(i);
            int x=area.x,y=area.y;
            g.drawImage(view.sprites.portrait(unit,0,view.game.sideColors),x,y,55,52,null);
            view.bar(g,x,y+52,55,unit);
            if(unit.location.depth==1) { box(g,INK,x,y,20,20);label(g,"↓",x+3,y+16,16,GOLD); }
            bevel(g,x-1,y-1,57,60,unit==e ? GOLD:unit.origin==e.origin ? 0x6da6bd:
                    area.contains(view.mouse) ? PAPER:0x785337);
            if(unit==e) { frame(g,GOLD,x-2,y-2,59,62); diamond(g,GOLD,x+27,y-1,5); }
            view.buttons.add(new View.Button(area,()->{
                if(!m.selected.contains(unit) || !unit.alive()) return;
                view.game.targeting=null;
                if(view.ctrl) m.focusType(unit,view.shift);
                else if(view.shift) m.remove(unit);
                else m.leader=unit;
            }));
        }
        label(g,"ЛКМ: активный  •  Shift: убрать бойца  •  Ctrl: оставить тип  •  Ctrl+Shift: убрать тип",
                CARDS,1057,15,MUTE);
    }

    void navigate(Point point, boolean context, boolean shift)
    {
        Mission m=view.game.mission;
        Map map=m.map();
        int x=Math.clamp(point.x-mini.x,0,mini.width-1)*map.width*TILE/mini.width;
        int y=Math.clamp(point.y-mini.y,0,mini.height-1)*map.height*TILE/mini.height;
        if(context || view.game.targeting!=null)
            view.game.clickGoal(x,y,map.GroundLevel[x/TILE][y/TILE],shift,context);
        else view.game.center(x,y);
    }

    private void sideColorsButton(Graphics2D g) {
        var mode = view.game.sideColors;
        var area = SIDE_COLORS_BUTTON;
        int trim = area.contains(view.mouse) ? PAPER : BRASS;
        box(g,0x231823,area.x,area.y,area.width,area.height);
        bevel(g,area.x,area.y,area.width,area.height,trim);
        for (int i=0; i<3; i++)
            box(g,i==mode.ordinal() ? GOLD : 0x806950,area.x+10+6*i,area.y+10,4,11);
        int size = 15;
        while (size>11 && g.getFontMetrics(SANS.deriveFont((float)size)).stringWidth(mode.label)>area.width-46)
            size--;
        text(g,mode.label,area.x+122,area.y+21,size,PAPER,true,false);
        view.buttons.add(new View.Button(area,view.game::cycleSideColors));
    }

    private void ownership(Graphics2D g, Mission m, GameEntity e) {
        var side = SideColors.side(m,e.owner);
        var livery = view.game.sideColors.inWorld(m,e.owner);
        String label = side==SideColors.Side.NEUTRAL ? "Нейтральное" : side.label+" · "+livery.label;
        box(g,0xeb191018,25,984,152,23);
        diamond(g,livery.swatch(),38,995,5);
        text(g,label,109,1000,13,PAPER,true,false);
    }

    static boolean mapMarker(Mission m, GameEntity e) {
        if (!m.world.visible(e)) return false;
        return SideColors.side(m,e.owner)!=SideColors.Side.NEUTRAL ||
                e==m.ruins || !e.mobile() && BuildingDamage.structure(e.origin);
    }

    private void minimap(Graphics2D g, Mission m)
    {
        Graphics2D gg=(Graphics2D)g.create(mini.x,mini.y,mini.width,mini.height);
        gg.drawImage(view.ground.chart,0,0,mini.width,mini.height,null);
        Survey.chart(gg,m,mini.width,mini.height);
        double sx=mini.width/(double)m.map().width,sy=mini.height/(double)m.map().height;
        for(int i=0;i<m.caches().length;i++)
        {
            if((m.supplies&(1<<i))!=0) continue;
            int[] p=m.caches()[i];
            if(m.world.layer==0 && m.map().known(0,p[0],p[1])) diamond(gg,GOLD,(p[0]+.5)*sx,(p[1]+.5)*sy,4);
        }
        GameEntity objective=m.stage==3 || !m.hasKeep() ? m.camp:m.keep;
        for(Player player:new Player[]{m.TheHuman,m.enemy,m.nature})
            for(GameEntity e:player.PlayerEntity)
            {
                if(!mapMarker(m,e)) continue;
                double x=e.centerX()*sx/2,y=e.centerY()*sy/2;
                int c=view.game.sideColors.onMap(m,e.owner);
                if (SideColors.side(m,e.owner)==SideColors.Side.NEUTRAL)
                {
                    oval(gg,INK,x,y,6,6);
                    oval(gg,c,x,y,4.5,4.5);
                    oval(gg,INK,x,y,1.9,1.9);
                    continue;
                }
                if(e==objective)
                {
                    gg.setStroke(new BasicStroke(2));
                    gg.setColor(color(GOLD));
                    int r=12+(int)(2*Math.sin(m.tick*.18));
                    gg.drawOval((int)x-r,(int)y-r,2*r,2*r);
                }
                if (e == m.keep && Kingdom.human(e)) {
                    double w=e.width()*sx, h=e.height()*sy;
                    box(gg,INK,x-w/2-1,y-h/2-1,w+2,h+2);
                    box(gg,c,x-w/2,y-h/2,w,h);
                    continue;
                }
                diamond(gg,INK,x,y,e.mobile() ? 3.5:8);
                diamond(gg,c,x,y,e.mobile() ? 2.5:6);
            }
        if(m.world.layer==0)
        {
            if(!m.world.visible(m.camp)) { frame(gg,GOLD,(int)((m.objectiveX()-3)*sx),(int)((m.objectiveY()-3)*sy),(int)(7*sx),(int)(7*sy)); }
            for(Sites.Deposit d:m.sites.deposits) if((d.known&1)!=0) diamond(gg,GOLD,(d.x+1)*sx,(d.y+1)*sy,4);
        }
        if(m.hasKeep() && m.active()==m.keep && m.world.layer==0) diamond(gg,GREEN,(m.rallyX+.5)*sx,(m.rallyY+.5)*sy,4);
        Camera camera=new Camera(m);
        Point[] corner=camera.corners();
        for (int i=0;i<corner.length;i++) {
            Point a=corner[i], b=corner[(i+1)%corner.length];
            line(gg,PAPER,1,a.x*sx/TILE,a.y*sy/TILE,b.x*sx/TILE,b.y*sy/TILE);
        }
        Point front=camera.unproject(WORLD_W/2,camera.localTop());
        diamond(gg,PAPER,front.x*sx/TILE,front.y*sy/TILE,5);
        gg.dispose();
        bevel(g,mini.x-2,mini.y-2,mini.width+3,mini.height+3,BRASS);
    }
}
