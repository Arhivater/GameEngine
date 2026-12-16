package GamePackage;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.HashSet;
import static GamePackage.GamePrototype.*;
import static GamePackage.Game.Screen.*;
import static GamePackage.Landscape.TILE;

public class Game extends JFrame {
    enum Screen { MENU, BRIEFING, SETTINGS, PLAY, PAUSE, HELP, VICTORY, DEFEAT }
    static final int WIDTH=1280, HEIGHT=720, TOP=54, BOTTOM=548;
    final SaveGame saves=new SaveGame(Path.of(System.getProperty("user.home"),".tesiliset"));
    final View view=new View(this);
    final HashSet<Integer> keys=new HashSet<>();
    final Timer timer;
    Screen screen=MENU;
    Mission mission;
    boolean full;
    String notice="";
    private long clock, elapsed;

    public Game()
    {
        super("Тесилисет • Переправа");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(view.sprites.portrait(Captain,0));
        setContentPane(view);
        addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent event)
            {
                if(keys.add(event.getKeyCode())) key(event.getKeyCode());
            }
            public void keyReleased(KeyEvent event) { keys.remove(event.getKeyCode()); }
        });
        addWindowFocusListener(new WindowAdapter() {
            public void windowLostFocus(WindowEvent event)
            {
                keys.clear();
                if(screen==PLAY) showScreen(PAUSE);
            }
        });
        display(saves.fullScreen());
        clock=System.nanoTime();
        timer=new Timer(25,event -> updateClock());
        timer.start();
    }

    void display(boolean fullscreen)
    {
        Rectangle area=getGraphicsConfiguration().getBounds();
        dispose();
        full=fullscreen;
        setUndecorated(full);
        if(full) setBounds(area);
        else {
            double ratio=Math.min(1,Math.min((area.width-48.0)/WIDTH,(area.height-100.0)/HEIGHT));
            view.setPreferredSize(new Dimension((int)(WIDTH*ratio),(int)(HEIGHT*ratio)));
            pack();
            setLocationRelativeTo(null);
        }
        setVisible(true);
        requestFocus();
    }

    void setting(boolean value)
    {
        try {
            saves.fullScreen(value);
            display(value);
            notice="Настройка сохранена";
        } catch(IOException ex) { notice="Не удалось записать настройку экрана."; }
    }

    void showScreen(Screen next)
    {
        screen=next;
        notice="";
        view.drag=null;
        view.buttons.clear();
        keys.clear();
        clock=System.nanoTime();
        elapsed=0;
        view.repaint();
    }

    void startMission(Mission m)
    {
        mission=m;
        view.ground=Landscape.terrain(m);
        pan(0,0);
        showScreen(PLAY);
    }

    void menu()
    {
        mission=null;
        view.ground=null;
        showScreen(MENU);
    }

    void save()
    {
        try {
            saves.save(mission);
            notice="Миссия сохранена";
        } catch(IOException ex) { notice="Ошибка записи. Проверьте доступ к папке профиля."; }
    }

    void load()
    {
        try {
            startMission(saves.load());
            mission.say("Миссия загружена. "+mission.objective(),4);
        } catch(NoSuchFileException ex) { notice="Сохранённой миссии пока нет."; }
        catch(IOException ex) { notice="Файл повреждён или имеет другую версию."; }
    }

    void key(int code)
    {
        if(code==KeyEvent.VK_ESCAPE)
        {
            switch(screen) {
                case PLAY,HELP -> showScreen(PAUSE);
                case PAUSE -> showScreen(PLAY);
                default -> menu();
            }
            return;
        }
        if(code==KeyEvent.VK_F1 && (screen==PLAY || screen==PAUSE)) showScreen(HELP);
        if(screen!=PLAY) return;
        switch(code) {
            case KeyEvent.VK_SPACE -> showScreen(PAUSE);
            case KeyEvent.VK_Q -> mission.heal();
            case KeyEvent.VK_1 -> mission.selectArmy(false);
            case KeyEvent.VK_2 -> mission.selectArmy(true);
            case KeyEvent.VK_X -> stop();
            case KeyEvent.VK_HOME -> center(mission.keep);
            case KeyEvent.VK_END -> center(mission.camp);
        }
    }

    void stop()
    {
        for(GameEntity e:mission.selected) e.stop();
        mission.say("Стой. Бойцы защищают позицию.",2);
    }

    private int down(int a, int b) { return keys.contains(a) || keys.contains(b) ? 1:0; }

    private void updateClock()
    {
        long now=System.nanoTime();
        elapsed+=now-clock;
        clock=now;
        if(screen==MENU && elapsed>=50000000L)
        {
            elapsed=0;
            view.menuTick++;
            view.repaint();
        }
        if(screen!=PLAY) return;
        while(elapsed>=1000000000L/Mission.SECOND && screen==PLAY)
        {
            elapsed-=1000000000L/Mission.SECOND;
            tick();
        }
        view.repaint();
    }

    void tick()
    {
        if(screen!=PLAY) return;
        pan(22*(down(KeyEvent.VK_RIGHT,KeyEvent.VK_D)-down(KeyEvent.VK_LEFT,KeyEvent.VK_A)),
                22*(down(KeyEvent.VK_DOWN,KeyEvent.VK_S)-down(KeyEvent.VK_UP,KeyEvent.VK_W)));
        mission.step();
        if(mission.won || mission.lost) showScreen(mission.won ? VICTORY:DEFEAT);
    }

    void pan(int dx, int dy)
    {
        mission.cameraX=Math.clamp(mission.cameraX+dx,0,Map.SIZE*TILE-WIDTH);
        mission.cameraY=Math.clamp(mission.cameraY+dy,0,Map.SIZE*TILE-(BOTTOM-TOP));
    }

    void center(GameEntity e)
    {
        center(e.centerX()*30,e.centerY()*30);
    }

    void center(int x, int y)
    {
        mission.cameraX=x-WIDTH/2;
        mission.cameraY=y-(BOTTOM-TOP)/2;
        pan(0,0);
    }

    GameEntity hit(int x, int y)
    {
        for(GameEntity e:mission.entities())
            if(e.mobile() && Math.abs(View.x(e)-x)<=22 && y>=View.y(e)-53 && y<=View.y(e)+6)
                return e;
        return Map.inside(x/TILE,y/TILE) ? mission.GameMap.GroundLevel[x/TILE][y/TILE]:null;
    }

    void select(Point a, Point b)
    {
        mission.selected.clear();
        Rectangle rect=new Rectangle(a);
        rect.add(b);
        if(rect.width<6 && rect.height<6)
        {
            GameEntity e=hit(a.x,a.y);
            if(e!=null && e.owner==mission.TheHuman && e.mobile()) mission.selected.add(e);
            else if(e!=null)
            {
                if(e==mission.camp || e==mission.keep) mission.say(e.origin.name+"  •  "+e.HitPoints+" здоровья",3);
                else mission.say(e.origin.name+(e.owner==mission.enemy ? "  •  Выберите бойцов и нажмите ПКМ для атаки."
                        : "  •  Выберите рабочего и нажмите ПКМ для сбора."),3);
            }
        }
        else for(GameEntity e:mission.TheHuman.PlayerEntity)
            if(e.mobile() && rect.intersects(View.x(e)-12,View.y(e)-42,24,40))
                mission.selected.add(e);
    }

    public static void main(String[] args)
    {
        EventQueue.invokeLater(Game::new);
    }
}
