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
import static GamePackage.Mission.Command.*;

public class Game extends JFrame {
    enum Screen { MENU, BRIEFING, SETTINGS, TRIAL, PLAY, PAUSE, HELP, VICTORY, DEFEAT }
    static final int WIDTH=1920, HEIGHT=1080, TOP=72, BOTTOM=828;
    static final double ZOOM=1.2;
    static final int WORLD_W=(int)(WIDTH/ZOOM),WORLD_H=(int)((BOTTOM-TOP)/ZOOM);
    Mission.Command targeting;
    boolean append,buildingMenu;
    int angle;
    GamePrototype placing;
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
        setFocusTraversalKeysEnabled(false);
        view.setFocusTraversalKeysEnabled(false);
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
            Insets insets=Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
            double ratio=Math.min(1,Math.min((area.width-insets.left-insets.right-24.0)/WIDTH,
                    (area.height-insets.top-insets.bottom-64.0)/HEIGHT));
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
        targeting=null;
        placing=null; buildingMenu=false;
        view.drag=null;
        view.scrolling=false;
        view.buttons.clear();
        keys.clear();
        clock=System.nanoTime();
        elapsed=0;
        view.repaint();
    }

    void startMission(Mission m)
    {
        mission=m;
        view.ground=new Landscape(m);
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
            if(saves.legacyOnly())
            {
                notice="Слот 25×25 сохранён. Для 80×80 начните кампанию.";
                return;
            }
            startMission(saves.load());
            mission.say("Миссия загружена. "+mission.objective(),4);
        } catch(NoSuchFileException ex) { notice="Сохранённой миссии пока нет."; }
        catch(IOException ex) { notice="Файл повреждён или имеет другую версию."; }
    }

    void key(int code)
    {
        if(code==KeyEvent.VK_ESCAPE)
        {
            if(screen==PLAY && (targeting!=null || placing!=null || buildingMenu))
            {
                targeting=null;
                placing=null; buildingMenu=false;
                mission.say("Выбор цели отменён.",2);
                return;
            }
            switch(screen) {
                case PLAY,HELP -> showScreen(PAUSE);
                case PAUSE -> showScreen(PLAY);
                default -> menu();
            }
            return;
        }
        if(code==KeyEvent.VK_F1 && (screen==PLAY || screen==PAUSE)) showScreen(HELP);
        if(screen!=PLAY) return;
        if(placing!=null && code==KeyEvent.VK_R)
        {
            angle=(angle+(keys.contains(KeyEvent.VK_SHIFT) ? 3:1))%4;
            return;
        }
        switch(code) {
            case KeyEvent.VK_F2 -> mission.battle.speed=mission.battle.speed==1 ? 2:1;
            case KeyEvent.VK_SPACE -> showScreen(PAUSE);
            case KeyEvent.VK_1 -> chooseArmy(false);
            case KeyEvent.VK_2 -> chooseArmy(true);
            case KeyEvent.VK_B -> chooseKeep();
            case KeyEvent.VK_TAB -> mission.cycleType();
            case KeyEvent.VK_HOME -> center(mission.keep);
            case KeyEvent.VK_L -> layer();
            case KeyEvent.VK_END -> { mission.world.switchTo(0); center(52*TILE,33*TILE); }
            default -> view.hud.shortcut(code);
        }
    }

    void layer()
    {
        mission.world.switchTo(1-mission.world.layer);
        targeting=null;
        placing=null; buildingMenu=false;
        view.drag=null;
        pan(0,0);
    }

    void chooseKeep()
    {
        targeting=null;
        placing=null; buildingMenu=false;
        mission.select(mission.keep);
    }

    void chooseArmy(boolean workers)
    {
        targeting=null;
        placing=null; buildingMenu=false;
        mission.selectArmy(workers);
    }

    void command(Mission.Command command)
    {
        targeting=null;
        append=keys.contains(KeyEvent.VK_SHIFT) || view.shift;
        switch(command) {
            case HEAL -> mission.heal();
            case TORCH -> mission.battle.torch();
            case POWER -> mission.battle.power();
            case EQUIP -> mission.logistics.equip(mission.sites.worker());
            case LEARN -> mission.logistics.learn();
            case AUTO -> { GameEntity e=mission.sites.worker(); if(e!=null) e.auto=!e.auto; }
            case STOP,HOLD,RETURN -> mission.issue(command,mission.keep.x,mission.keep.y,mission.keep,append);
            default -> targeting=command;
        }
    }

    void clickGoal(int x, int y, GameEntity at, boolean shift, boolean context)
    {
        Mission.Command command=context ? null:targeting;
        if(context && mission.active()==mission.keep) command=RALLY;
        mission.issue(command,x/TILE,y/TILE,at,shift || !context && append);
        targeting=null;
    }

    private int down(int a, int b) { return keys.contains(a) || keys.contains(b) ? 1:0; }

    private void updateClock()
    {
        long now=System.nanoTime();
        elapsed+=Math.min(now-clock,250000000L)*(screen==PLAY ? mission.battle.speed:1);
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
        if(mission.active()==null) targeting=null;
        if(mission.won || mission.lost) showScreen(mission.won ? VICTORY:DEFEAT);
    }

    void pan(int dx, int dy)
    {
        mission.cameraX=Math.clamp(mission.cameraX+dx,0,Math.max(0,mission.GameMap.width*TILE-WORLD_W));
        mission.cameraY=Math.clamp(mission.cameraY+dy,0,Math.max(0,mission.GameMap.height*TILE-WORLD_H));
    }

    void center(GameEntity e)
    {
        mission.world.switchTo(e.location.depth);
        center(e.centerX()*30,e.centerY()*30);
    }

    void center(int x, int y)
    {
        mission.cameraX=x-WORLD_W/2;
        mission.cameraY=y-WORLD_H/2;
        pan(0,0);
    }

    GameEntity hit(int x, int y)
    {
        GameEntity best=null;
        for(Player player:new Player[]{mission.TheHuman,mission.enemy})
            for(GameEntity e:player.PlayerEntity)
            {
                if(!e.mobile() || !mission.world.visible(e)) continue;
                int u=x-View.x(e)+Sprites.FOOT_X,v=y-View.y(e)+Sprites.FOOT_Y;
                java.awt.image.BufferedImage image=view.sprites.sprite(e.origin,e.shownFacing,e.motion,e.frame());
                if(u<0 || v<0 || u>=image.getWidth() || v>=image.getHeight()) continue;
                if((image.getRGB(u,v)>>>24)<100 && (e.origin.air || Math.abs(x-View.x(e))>14 ||
                        y<View.y(e)-45 || y>View.y(e))) continue;
                if(best==null || e.origin.air && !best.origin.air ||
                        e.origin.air==best.origin.air && View.y(e)>=View.y(best)) best=e;
            }
        if(best!=null) return best;
        if(!mission.GameMap.inside(x/TILE,y/TILE)) return null;
        if(!mission.map().visible(0,x/TILE,y/TILE)) return null;
        GameEntity tile=mission.map().GroundLevel[x/TILE][y/TILE];
        return tile!=null && !tile.mobile() ? tile:null;
    }

    void select(Point a, Point b, boolean shift)
    {
        Rectangle rect=new Rectangle(a);
        rect.add(worldLimit(b));
        if(rect.width<6 && rect.height<6)
        {
            GameEntity e=hit(a.x,a.y);
            if(shift && e!=null && e.owner==mission.TheHuman && e.mobile())
            {
                if(mission.selected.contains(e)) mission.remove(e);
                else { mission.inspected=null; mission.selected.add(e); }
            }
            else mission.select(e);
            return;
        }
        if(!shift) mission.select(null);
        for(GameEntity e:mission.TheHuman.PlayerEntity)
            if(e.location==mission.map() && e.mobile() && rect.intersects(View.x(e)-12,View.y(e)-42,24,40) && !mission.selected.contains(e))
            {
                mission.inspected=null;
                mission.selected.add(e);
            }
    }

    private Point worldLimit(Point b)
    {
        return new Point(Math.clamp(b.x,mission.cameraX,mission.cameraX+WORLD_W-1),
                Math.clamp(b.y,mission.cameraY,mission.cameraY+WORLD_H-1));
    }

    public static void main(String[] args)
    {
        EventQueue.invokeLater(Game::new);
    }
}
