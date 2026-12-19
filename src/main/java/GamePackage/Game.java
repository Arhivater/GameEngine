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
    // Orthographic ground plane. Sprites rise vertically from their contact point.
    static final double PITCH=Math.clamp(Double.parseDouble(System.getProperty("tesil.pitch",".66")),.62,1.);
    static final double GROUND_Y=ZOOM*PITCH;
    static final int WORLD_W=(int)(WIDTH/ZOOM),WORLD_H=(int)((BOTTOM-TOP)/GROUND_Y);
    Mission.Command targeting;
    final java.util.List<Point> branch=new java.util.ArrayList<>();

    private void planDig(int x,int y,boolean extend)
    {
        Mission m=mission;
        GameEntity w=m.sites.worker();
        Point end=new Point(x,y);
        if(w==null || w.location!=m.world.cave || m.map()!=w.location ||
                !m.map().visible(0,x,y) || m.map().floor[x][y]!=Map.SOFT)
        {
            m.say("Нужен разведанный забой и рабочий внизу.",3);
            return;
        }
        if(!branch.contains(end))
        {
            if(branch.size()+m.logistics.dug>=m.rules.get(Scenario.Key.DIG_LIMIT))
            { m.say("Достигнут предел выработки",3);return; }
            if(!branch.isEmpty() && branch.getLast().distance(end)>1)
            { m.say("Продолжите от соседней клетки",3);return; }
            branch.add(end);
        }
        if(extend) return;
        for(Point p:branch)
            if(!m.map().visible(0,p.x,p.y) || m.map().floor[p.x][p.y]!=Map.SOFT)
            { m.say("Проверьте забой заново.",2);branch.clear();return; }
        w.stop();
        for(Point p:branch) w.orders.add(new Mission.Order(DIG,p.x,p.y,null,1));
        branch.clear();
        targeting=null;
    }
    boolean append,buildingMenu;
    int angle;
    int finishing;
    void changeFinish()
    {
        finishing=(finishing+1)%3;
        try { saves.replace(saves.directory.resolve("finish.dat"),new byte[]{(byte)finishing}); }
        catch(IOException ex) { notice="Не удалось сохранить выбор анимации"; }
    }
    GamePrototype placing;
    final SaveGame saves=new SaveGame(Path.of(System.getProperty("user.home"),".tesiliset"));
    final Controls controls=new Controls(saves);
    SideColors sideColors=SideColors.read(saves);

    void cycleSideColors() {
        sideColors = sideColors.next();
        try {
            sideColors.write(saves);
        } catch (IOException ex) {
            notice = "Не удалось запомнить режим цветов";
        }
        view.repaint();
    }
    final View view=new View(this);
    final HashSet<Integer> keys=new HashSet<>();
    final Timer timer;
    Screen screen=MENU;
    Mission mission;
    boolean testingMap;
    boolean full;
    String notice="";
    private long clock, elapsed;
    private final Camera.Pan keyboardPan=new Camera.Pan();

    public Game()
    {
        super("Тесилисет • Переправа");
        notice=controls.warning;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(view.sprites.portrait(Captain,0));
        setContentPane(view);
        setFocusTraversalKeysEnabled(false);
        view.setFocusTraversalKeysEnabled(false);
        addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent event)
            {
                int stroke=Controls.stroke(event);
                if(keys.add(event.getKeyCode())) handle(event.getKeyCode(),stroke);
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
        try {
            byte[] mode=java.nio.file.Files.readAllBytes(saves.directory.resolve("finish.dat"));
            if(mode.length==1 && mode[0]>=0 && mode[0]<=2) finishing=mode[0];
        } catch(IOException ignored) { }
        display(saves.fullScreen());
        clock=System.nanoTime();
        timer=new Timer(16,event -> updateClock());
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
        screen=next;branch.clear();
        notice="";
        targeting=null;
        placing=null; buildingMenu=false;
        view.drag=null;
        view.scrolling=false;
        view.turning=false;
        view.buttons.clear();
        keys.clear();
        keyboardPan.reset();
        clock=System.nanoTime();
        elapsed=0;
        view.repaint();
    }

    void startMission(Mission m)
    {
        testingMap = testingMap && mission != null && m.terrain() == mission.terrain();
        mission=m;
        if(view.ground!=null) view.ground.close();
        view.ground=new Landscape(m);
        pan(0,0);
        showScreen(PLAY);
    }

    void menu()
    {
        testingMap = false;
        mission=null;
        if(view.ground!=null) view.ground.close();
        view.ground=null;
        showScreen(MENU);
    }

    void save()
    {
        if (testingMap) {
            notice = "Тест редактора. Обычный слот не изменён.";
            return;
        }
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
                notice="Сохранение старой версии оставлено отдельно. Начните кампанию.";
                return;
            }
            startMission(saves.load());
            mission.say("Миссия загружена. "+mission.objective(),4);
        } catch(NoSuchFileException ex) { notice="Сохранённой миссии пока нет."; }
        catch(IOException ex) { notice="Файл повреждён или имеет другую версию."; }
    }

    void key(int code)
    {
        int stroke=code;
        if(keys.contains(KeyEvent.VK_CONTROL)) stroke|=Controls.CTRL;
        if(keys.contains(KeyEvent.VK_ALT)) stroke|=Controls.ALT;
        if(keys.contains(KeyEvent.VK_SHIFT)) stroke|=Controls.SHIFT;
        handle(code,stroke);
    }

    void handle(int code,int stroke)
    {
        if (screen == TRIAL && stroke == KeyEvent.VK_F4) {
            MapEditor.open(this);
            return;
        }
        if(screen==PAUSE && controls.is("pause",stroke)) { showScreen(PLAY);return; }
        if(code==KeyEvent.VK_ESCAPE)
        {
            branch.clear();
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
        if(controls.is("help",stroke) && (screen==PLAY || screen==PAUSE)) showScreen(HELP);
        if(screen!=PLAY) return;
        if(controls.is("sideColors",stroke))
        {
            cycleSideColors();
            return;
        }
        if(controls.is("cameraLeft",stroke) || controls.is("cameraRight",stroke) || controls.is("cameraReset",stroke))
        {
            turnCamera(controls.is("cameraLeft",stroke) ? -1:controls.is("cameraRight",stroke) ? 1:0);
            return;
        }
        if(placing!=null && (controls.is("rotate",stroke) || controls.is("reverse",stroke)))
        {
            angle=(angle+(controls.is("reverse",stroke) ? 3:1))%4;
            return;
        }
        for(int i=0;i<10;i++)
        {
            if(controls.is("save"+i,stroke))
            {
                mission.groups.put(i,new java.util.ArrayList<>(mission.selected));
                mission.say("Группа "+i+"  •  "+mission.selected.size(),2);
                return;
            }
            if(controls.is("group"+i,stroke))
            {
                if(!mission.groups.containsKey(i))
                {
                    if(i==1 || i==2) chooseArmy(i==2);
                    return;
                }
                var group=mission.groups.get(i);
                group.removeIf(e->!e.alive());
                boolean repeat=mission.selected.equals(group);
                mission.select(null); mission.selected.addAll(group);
                targeting=null;placing=null;buildingMenu=false;
                if(!group.isEmpty() && (repeat || group.get(0).location!=mission.map())) center(group.get(0));
                return;
            }
        }
        if(controls.is("speed",stroke)) mission.battle.speed=mission.battle.speed==1 ? 2:1;
        else if(controls.is("pause",stroke)) showScreen(PAUSE);
        else if(controls.is("army",stroke)) chooseArmy(false);
        else if(controls.is("workers",stroke)) chooseArmy(true);
        else if(controls.is("base",stroke)) chooseKeep();
        else if(controls.is("type",stroke)) mission.cycleType();
        else if(controls.is("typeBack",stroke)) mission.cycleType(true);
        else if(controls.is("home",stroke)) center(mission.keep);
        else if(controls.is("layer",stroke)) layer();
        else if(controls.is("end",stroke)) { mission.world.switchTo(0); center(mission.objectiveX()*TILE,mission.objectiveY()*TILE); }
        else if(controls.is("alert",stroke))
        {
            mission.world.switchTo(mission.world.lastLayer);
            center(mission.world.lastX*TILE,mission.world.lastY*TILE);
        }
        else if(controls.is("idle",stroke))
        {
            for(GameEntity e:mission.TheHuman.PlayerEntity)
                if(e.worker() && e.order==null && e.motion==GameEntity.Motion.IDLE)
                { mission.select(e);center(e);return; }
            mission.say("Свободных рабочих нет.",2);
        }
        else if(placing==null && !view.hud.shortcut(stroke) && (stroke&Controls.SHIFT)!=0)
            view.hud.shortcut(stroke&~Controls.SHIFT);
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
        if (!mission.hasKeep()) {
            center(mission.keep);
            if (mission.ruins != null && mission.world.visible(mission.ruins)) mission.select(mission.ruins);
            mission.say(mission.ruins == null || !mission.world.visible(mission.ruins) ? "У вас нет заставы." : "ПКМ по руинам • рабочий восстановит ратушу, бойцы расчистят путь.",4);
            return;
        }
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
        targeting=null;branch.clear();
        append=keys.contains(KeyEvent.VK_SHIFT) || view.shift;
        switch(command) {
            case HEAL -> {
                if (Healing.ability(mission, mission.active()) != null) {
                    targeting = HEAL;
                } else {
                    mission.heal();
                }
            }
            case TORCH -> mission.battle.torch();
            case POWER -> { if(mission.faction==0) mission.battle.power(); else targeting=command; }
            case EQUIP -> mission.logistics.equip(mission.sites.worker());
            case MUSTER -> { if (mission.hasKeep() && mission.active()==mission.keep) mission.mobilization.call(mission.keep); }
            case BACK_TO_WORK -> { if (mission.hasKeep() && mission.active()==mission.keep) mission.mobilization.recall(mission.keep); }
            case LEARN -> mission.technology.start(mission.TheHuman,mission.active(),Technology.Tech.PROSPECTING);
            case AUTO -> {
                if (Healing.ability(mission, mission.active()) != null) {
                    boolean enabled = !mission.active().auto;
                    for (GameEntity unit : mission.selected) {
                        if (Healing.ability(mission, unit) != null) {
                            unit.auto = enabled;
                        }
                    }
                    mission.say(enabled ? "Автолечение включено" : "Автолечение выключено", 2);
                    break;
                }
                GameEntity e=mission.sites.worker();
                if(e!=null && mission.technology.allows(e.owner,SEARCH)) e.auto=!e.auto;
            }
            case STOP,HOLD,RETURN -> mission.issue(command,mission.keep.x,mission.keep.y,mission.keep,append);
            default -> targeting=command;
        }
    }

    void clickGoal(int x, int y, GameEntity at, boolean shift, boolean context)
    {
        if(targeting==DIG && !context && (shift || !branch.isEmpty()))
        {
            planDig(x/TILE,y/TILE,shift);
            return;
        }
        branch.clear();
        Mission.Command command=context ? null:targeting;
        if(context && mission.active()!=null && mission.active().owner==mission.TheHuman && (mission.active()==mission.keep || mission.active().origin==Barracks)) command=RALLY;
        mission.issue(command,x/TILE,y/TILE,at,shift || !context && append);
        targeting=null;
    }

    private int down(String name)
    {
        for(int k:keys)
        {
            int stroke=k|(keys.contains(KeyEvent.VK_CONTROL) ? Controls.CTRL:0)|
                    (keys.contains(KeyEvent.VK_ALT) ? Controls.ALT:0)|(keys.contains(KeyEvent.VK_SHIFT) ? Controls.SHIFT:0);
            if(controls.is(name,stroke)) return 1;
        }
        return 0;
    }

    double frameFraction() {
        return screen==PLAY ? Math.clamp(elapsed/(double)(1000000000L/Mission.SECOND),0,.999):0;
    }

    int ruinFrame() {
        return (int)Math.min(Animation.POSES-1,elapsed/100000000L);
    }

    private void updateClock()
    {
        long now=System.nanoTime();
        int previous = ruinFrame();
        long frameNanos=Math.max(0,now-clock);
        elapsed+=Math.min(frameNanos,250000000L)*(screen==PLAY ? mission.battle.speed:1);
        clock=now;
        if (screen==DEFEAT && previous!=ruinFrame()) view.repaint();
        if(screen==MENU && elapsed>=50000000L)
        {
            elapsed=0;
            view.menuTick++;
            view.repaint();
        }
        if(screen!=PLAY) return;
        mission.cameraMotion.advance(now);
        mission.cameraZoom.advance(now);
        keyboardPan.advance(mission,down("right")-down("left"),
                down("down")-down("up"),frameNanos);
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
        mission.step();
        if(mission.active()==null)
        {
            targeting=null;placing=null;buildingMenu=false;
        }
        if(mission.won || mission.lost) showScreen(mission.won ? VICTORY:DEFEAT);
    }

    void pan(int dx, int dy)
    {
        Camera camera=new Camera(mission);
        double turn=camera.heading();
        int horizontal=(int)Math.round(dx/camera.zoom()), vertical=(int)Math.round(dy/camera.zoom());
        center(camera.centerX()+Camera.dx(-turn,horizontal,vertical),
                camera.centerY()+Camera.dy(-turn,horizontal,vertical));
    }

    void zoomCamera(int steps) {
        if (screen != PLAY || mission == null || steps == 0) return;
        mission.cameraZoom.step(steps,System.nanoTime());
        view.drag = null;
        view.repaint();
    }

    void turnCamera(int step) {
        if (screen != PLAY || mission == null) return;
        int next = step == 0 ? 0 : Math.floorMod(mission.cameraTurn + step, Camera.STEPS);
        if (next != mission.cameraTurn) {
            mission.cameraMotion.start(mission.cameraTurn,next,System.nanoTime());
            mission.cameraTurn=next;
        }
        view.drag = null;
        view.repaint();
    }

    void center(GameEntity e)
    {
        mission.world.switchTo(e.location.depth);
        int offset = e == mission.keep && Kingdom.human(e) ? TownHall.focus(e) : 0;
        double heading = new Camera(mission).heading();
        center(e.centerX()*30+Camera.dx(-heading,0,-offset),
                e.centerY()*30+Camera.dy(-heading,0,-offset));
    }

    void center(int x, int y)
    {
        keyboardPan.reset();
        mission.cameraX=Camera.clampCenter(x,mission.map().width*TILE)-WORLD_W/2;
        mission.cameraY=Camera.clampCenter(y,mission.map().height*TILE)-WORLD_H/2;
    }

    GameEntity hit(int x, int y)
    {
        Camera camera=new Camera(mission,frameFraction());
        Point cursor=camera.local(x,y);
        GameEntity best=null;
        for(Player player:new Player[]{mission.TheHuman,mission.enemy})
            for(GameEntity e:player.PlayerEntity)
            {
                if(!e.mobile() || !mission.world.visible(e)) continue;
                Point feet=camera.local(camera.unitX(e),camera.unitY(e));
                int height=19-camera.unitRise(e)-(e.origin.air ? 54:0);
                int anchor=Sprites.anchorX(e);
                int u=cursor.x-feet.x+anchor, offset=cursor.y-feet.y-height;
                int v=(int)Math.round(offset*PITCH)+Sprites.anchorY(e);
                java.awt.image.BufferedImage image=view.sprites.sprite(e,finishing,camera,sideColors);
                if(u<0 || v<0 || u>=image.getWidth() || v>=image.getHeight()) continue;
                if((image.getRGB(u,v)>>>24)<100 && (e.origin.air || Math.abs(u-anchor)>14 ||
                        offset<-45/PITCH || offset>0)) continue;
                if(best==null || camera.foot(e)>=camera.foot(best)) best=e;
            }
        if(best!=null) return best;
        int tx=Math.floorDiv(x,TILE),ty=Math.floorDiv(y,TILE);
        if(!mission.map().inside(tx,ty) || !mission.map().visible(0,tx,ty)) return null;
        GameEntity tile=mission.map().GroundLevel[tx][ty];
        return tile!=null && !tile.mobile() ? tile:null;
    }

    void select(Point a, Point b, boolean shift)
    {
        Camera camera=new Camera(mission,frameFraction());
        Point start=camera.local(a.x,a.y),end=camera.local(b.x,b.y);
        Rectangle rect=new Rectangle(start);
        rect.add(Math.clamp(end.x,(int)Math.ceil(camera.localLeft()),(int)Math.floor(camera.localRight())),
                Math.clamp(end.y,(int)Math.ceil(camera.localTop()),(int)Math.floor(camera.localBottom())));
        if(rect.width*camera.zoom()<6 && rect.height*camera.zoom()<6)
        {
            GameEntity e=hit(a.x,a.y);
            var hall = mission.keep;
            if (e == null && hall != null && hall.alive() && mission.world.visible(hall)
                    && view.depth.covers(hall,camera,start)) e = hall;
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
        {
            if(e.location!=mission.map() || !e.mobile() || mission.selected.contains(e)) continue;
            Point feet=camera.local(camera.unitX(e),camera.unitY(e));
            int y=feet.y+19-camera.unitRise(e)-(e.origin.air ? 54:0);
            if(!rect.intersects(feet.x-12,y-42/PITCH,24,40/PITCH)) continue;
            mission.inspected=null;
            mission.selected.add(e);
        }
    }

    public static void main(String[] args)
    {
        EventQueue.invokeLater(Game::new);
    }
}
