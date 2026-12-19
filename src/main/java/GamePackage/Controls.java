package GamePackage;

import java.awt.event.KeyEvent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static java.awt.event.KeyEvent.*;

class Controls {
    static final int CTRL=1<<18,SHIFT=1<<19,ALT=1<<20;
    static final int UNIT=1,MINE=2,BUILD=4,BASE=8,ALTAR=16,PLACE=32,PROJECT=64,ACADEMY=512,FORGE=1024,INFANTRY=2048,ALL=4095;
    static final String[] categories={"Все","Камера и слои","Выбор и группы","Бой","Рабочие и стройка",
            "Найм и исследования","Способности","Общие"};
    record Action(String id,String title,int category,int context,int slot,int key,int second) {}
    final LinkedHashMap<String,Action> actions=new LinkedHashMap<>();
    final HashMap<String,int[]> keys=new HashMap<>();
    boolean grid;
    final SaveGame saves;
    String warning="";

    Controls(SaveGame saves)
    {
        this.saves=saves;
        add("left","Камера влево",1,ALL,-1,'A',VK_LEFT);
        add("right","Камера вправо",1,ALL,-1,'D',VK_RIGHT);
        add("up","Камера вверх",1,ALL,-1,'W',VK_UP);
        add("down","Камера вниз",1,ALL,-1,'S',VK_DOWN);
        add("cameraLeft","Повернуть вид влево",1,ALL,-1,ALT|VK_LEFT);
        add("cameraRight","Повернуть вид вправо",1,ALL,-1,ALT|VK_RIGHT);
        add("cameraReset","Вернуть исходный ракурс",1,ALL,-1,ALT|VK_UP);
        add("layer","Сменить слой",1,ALL,-1,'L');
        add("sideColors","Цвета сторон",1,ALL,-1,ALT|VK_A);
        add("home","К заставе",1,ALL,-1,VK_HOME);
        add("end","Район лагеря",1,ALL,-1,VK_END);
        add("alert","Последняя тревога",1,ALL,-1,VK_BACK_SPACE);
        add("army","Все бойцы",2,ALL,-1,VK_F3);
        add("workers","Все рабочие",2,ALL,-1,VK_F4);
        add("idle","Свободный рабочий",2,ALL,-1,VK_F5);
        add("type","Следующая подгруппа",2,ALL,-1,VK_TAB);
        add("typeBack","Предыдущая подгруппа",2,ALL,-1,SHIFT|VK_TAB);
        add("base","Выбрать заставу",2,ALL,-1,'B');
        for(int i=0;i<10;i++)
        {
            add("group"+i,"Выбрать группу "+i,2,ALL,-1,'0'+i);
            add("save"+i,"Запомнить группу "+i,2,ALL,-1,CTRL+'0'+i);
        }
        add("help","Справка",7,ALL,-1,VK_F1);
        add("speed","Скорость",7,ALL,-1,VK_F2);
        add("pause","Пауза",7,ALL,-1,VK_SPACE);
        add("rotate","Повернуть вправо",4,PLACE,-1,'R');
        add("reverse","Повернуть влево",4,PLACE,-1,SHIFT+'R');
        unit("MOVE",0,'M',UNIT|MINE);
        unit("ATTACK",1,'F',UNIT);
        unit("ADVANCE",2,'J',UNIT);
        unit("PATROL",3,'P',UNIT);
        unit("STOP",4,'X',UNIT|MINE);
        unit("HOLD",5,'H',UNIT);
        unit("GATHER",6,'G',UNIT);
        unit("RETURN",7,'R',UNIT);
        unit("HEAL",8,'Q',UNIT);
        unit("TORCH",9,'O',INFANTRY);
        unit("REPAIR",9,'I',UNIT);
        unit("BUILD",10,'K',UNIT);
        unit("EQUIP",11,'E',UNIT);
        unit("POWER",11,'Y',128);
        unit("DIG",1,'J',MINE);
        unit("SHORE",2,'I',MINE);
        unit("SEARCH",3,'N',MINE);
        unit("LAMP",5,'O',MINE);
        add("surfaceLamp","Светильник на поверхности",4,256,5,'O');
        unit("EXIT",6,'U',MINE);
        unit("AUTO",7,'Y',MINE);
        unit("CARRY",8,'F',MINE);
        unit("RALLY",4,'T',BASE);
        unit("LEARN",5,'J',BASE);
        unit("MUSTER",6,'M',BASE);
        unit("BACK_TO_WORK",7,'U',BASE);
        add("cancel","Отменить стройку",4,PROJECT,0,'X');
        int i=0;
        for(GamePrototype type:new GamePrototype[]{GamePrototype.Shaft,GamePrototype.Field,GamePrototype.Tower,
                GamePrototype.Shop,GamePrototype.Shrine,GamePrototype.Barracks,GamePrototype.Yard})
        {
            add("build."+type.id(),"Строить • "+type.name,4,BUILD,i,"ZCVFTGY".charAt(i));i++;
        }
        String[] names={"Рабочий","Страж","Лучник","Специалист","Служитель","Элита"};
        for(i=0;i<6;i++) add("hire"+i,"Найм • "+names[i],5,i<4 ? BASE:ALTAR,i<4 ? i:i-4,"ZCVEZC".charAt(i));
        add("hire.crossbow","Найм • Арбалетчик",5,BASE,10,'N');
        add("hire.shield","Найм • Щитоносец",5,BASE,11,'P');
        add("hire.trebuchet","Найм • Требушет",5,FORGE,0,'Z');
        for(var tech:Technology.Tech.values()) {
            if(tech!=Technology.Tech.PROSPECTING) add(tech.id,tech.title,5,tech.buildings.contains(GamePrototype.Shop) ? FORGE:tech.buildings.contains(GamePrototype.Barracks) ? ACADEMY:BASE,tech.slot,tech.key);
        }
        reset(false);
        Path path=profile();
        if(Files.exists(path))
            try { load(path); } catch(Exception ex) { reset(false);warning="Ошибка профиля клавиш. Включена классика."; }
    }

    private void unit(String name,int slot,int key,int context)
    {
        Mission.Command command=Mission.Command.valueOf(name);
        int category=switch(command) {
            case HEAL,TORCH,POWER -> 6;
            case MOVE,ATTACK,ADVANCE,PATROL,STOP,HOLD -> 3;
            case LEARN,RALLY -> 5;
            default -> 4;
        };
        if ((context & UNIT) != 0 && command != Mission.Command.REPAIR) context |= INFANTRY;
        add(name,command.name,category,context,slot,key);
    }

    private void add(String id,String name,int cat,int context,int slot,int key)
    {
        add(id,name,cat,context,slot,key,0);
    }

    private void add(String id,String name,int cat,int context,int slot,int key,int second)
    {
        actions.put(id,new Action(id,name,cat,context,slot,key,second));
    }

    Path profile() { return saves.directory.resolve("keys-v1.txt"); }
    int[] defaults(Action a)
    {
        if(grid && a.slot>=0) return new int[]{ "QWERASDFZXCV".charAt(a.slot),0 };
        if(grid && a.second!=0) return new int[]{a.second,0};
        return new int[]{a.key,a.second};
    }

    void reset(boolean grid)
    {
        this.grid=grid;
        for(Action a:actions.values()) keys.put(a.id,defaults(a));
    }

    static String label(int key)
    {
        if(key==0) return "—";
        return ((key&CTRL)!=0 ? "Ctrl+":"")+((key&ALT)!=0 ? "Alt+":"")+((key&SHIFT)!=0 ? "Shift+":"")+
                KeyEvent.getKeyText(key&65535);
    }
    String key(String id)
    {
        int[] pair=keys.get(id);
        return label(pair[0]!=0 ? pair[0]:pair[1]);
    }
    boolean is(String id,int key)
    {
        int[] pair=keys.get(id);
        return key!=0 && (pair[0]==key || pair[1]==key);
    }

    static int stroke(KeyEvent e)
    {
        int k=e.getKeyCode();
        if(k==VK_UNDEFINED) k=e.getExtendedKeyCode();
        String ru="ЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ";
        int pos=ru.indexOf(Character.toUpperCase((char)(k&65535)));
        if(k>255 && pos>=0) k="QWERTYUIOP[]ASDFGHJKL;'ZXCVBNM,.".charAt(pos);
        return k|(e.isControlDown() ? CTRL:0)|(e.isAltDown() ? ALT:0)|(e.isShiftDown() ? SHIFT:0);
    }

    static boolean allowed(int key)
    {
        if(key==0) return true;
        int k=key&65535;
        if((key&~(65535|CTRL|SHIFT|ALT))!=0 || k==VK_ESCAPE || k==VK_WINDOWS ||
                (key&ALT)!=0 && (k==VK_F4 || k==VK_TAB || k==VK_SPACE) || (key&CTRL)!=0 && k==VK_DELETE) return false;
        return k>=VK_A && k<=VK_Z || k>=VK_0 && k<=VK_9 || k>=VK_F1 && k<=VK_F12 ||
                k>=VK_LEFT && k<=VK_DOWN || k==VK_TAB || k==VK_BACK_SPACE || k==VK_SPACE || k==VK_HOME || k==VK_END;
    }

    boolean overlaps(Action a,Action b)
    {
        if((a.context&b.context)!=0) return true;
        if(a.id.equals("surfaceLamp") || b.id.equals("surfaceLamp"))
        {
            Action other=a.id.equals("surfaceLamp") ? b:a;
            return (other.context&UNIT)!=0 && !Set.of("ATTACK","ADVANCE","PATROL","HOLD","TORCH","HEAL").contains(other.id);
        }
        if(a.id.equals("POWER") || b.id.equals("POWER"))
        {
            Action other=a.id.equals("POWER") ? b:a;
            return (other.context&UNIT)!=0 && !other.id.equals("EQUIP");
        }
        return false;
    }

    Action conflict(Action a,int key)
    {
        if(key==0) return null;
        for(Action b:actions.values())
            if(a!=b && overlaps(a,b) && is(b.id,key)) return b;
        return null;
    }

    String validate()
    {
        for(Action a:actions.values())
        {
            int[] pair=keys.get(a.id);
            if(pair[0]!=0 && pair[0]==pair[1]) return "Повтор • "+a.title;
            for(int key:pair)
            {
                if(!allowed(key)) return "Недопустимая клавиша • "+a.title;
                Action b=conflict(a,key);
                if(b!=null) return label(key)+" • "+a.title+" / "+b.title;
            }
        }
        return "";
    }

    HashMap<String,int[]> snapshot()
    {
        HashMap<String,int[]> copy=new HashMap<>();
        keys.forEach((id,pair)->copy.put(id,pair.clone()));
        return copy;
    }

    void write(Path path) throws IOException
    {
        StringBuilder text=new StringBuilder("TESIL-KEYS-1 "+(grid ? "grid":"classic")+"\n");
        for(String id:actions.keySet())
        {
            int[] pair=keys.get(id);
            text.append(id).append(" ").append(pair[0]).append(" ").append(pair[1]).append("\n");
        }
        saves.replace(path,text.toString().getBytes(StandardCharsets.UTF_8));
    }

    void load(Path path) throws IOException
    {
        if(Files.size(path)>64000) throw new IOException("Слишком большой файл");
        List<String> lines=Files.readAllLines(path,StandardCharsets.UTF_8);
        if(lines.isEmpty() || !lines.get(0).matches("TESIL-KEYS-1 (grid|classic)")) throw new IOException("Неизвестный формат");
        boolean next=lines.get(0).endsWith("grid");
        HashMap<String,int[]> changes=new HashMap<>();
        for(String line:lines.subList(1,lines.size()))
        {
            String[] p=line.split(" ");
            if(p.length!=3 || !actions.containsKey(p[0]) || changes.containsKey(p[0])) throw new IOException("Ошибка строки");
            changes.put(p[0],new int[]{Integer.parseInt(p[1]),Integer.parseInt(p[2])});
        }
        var previous=snapshot();
        boolean old=grid;
        reset(next);
        keys.putAll(changes);
        for(Action a:actions.values()) if(!changes.containsKey(a.id))
            for(int i=0;i<2;i++) if(conflict(a,keys.get(a.id)[i])!=null) keys.get(a.id)[i]=0;
        String error=validate();
        if(!error.isEmpty()) { grid=old;keys.putAll(previous);throw new IOException(error); }
    }
}
