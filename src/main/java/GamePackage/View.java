package GamePackage;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.Game.Screen.*;
import static GamePackage.Game.*;
import static GamePackage.Landscape.TILE;

class View extends JPanel {
    final Game game;
    final Depth depth=new Depth();
    final Sprites sprites=new Sprites();
    final BufferedImage panorama=Panorama.draw();
    final BufferedImage belt=slate(Game.WIDTH,Game.HEIGHT-BOTTOM);
    final BufferedImage cap=slate(Game.WIDTH,TOP);
    final BufferedImage flame=new BufferedImage(400,344,BufferedImage.TYPE_INT_ARGB);
    Landscape ground;
    final Hud hud=new Hud(this);
    int menuTick;
    int matchSize=128,matchSeed=1627;
    TeamLivery selectedLivery=TeamLivery.BLUE;

    private void startConfigured(Mission next) {
        next.playerLivery=selectedLivery;
        game.startMission(next);
    }

    private void teamColorSelector(Graphics2D g,int x,int y) {
        label(g,"Ваш цвет: "+selectedLivery.label,x,y,15,GOLD);
        int i=0;
        for (var option:TeamLivery.CHOICES) {
            var r=new Rectangle(x+i++*43,y+8,37,27);
            buttons.add(new Button(r,()->{selectedLivery=option; repaint();}));
            boolean current=selectedLivery==option;
            bevel(g,r.x,r.y,r.width,r.height,current ? GOLD:r.contains(mouse) ? BRASS:0x826245);
            box(g,option.swatch(),r.x+4,r.y+4,r.width-8,r.height-8);
            if (current) diamond(g,PAPER,r.x+r.width/2.,r.y+r.height/2.,4);
        }
    }

    private void enterCode()
    {
        String input=JOptionPane.showInputDialog(game,"Введите целое число для повторения карты",String.valueOf(matchSeed));
        if(input==null) return;
        try { matchSeed=Integer.parseInt(input.trim());game.notice=""; }
        catch(NumberFormatException ex) { game.notice="Нужен целочисленный код от −2147483648 до 2147483647."; }
        game.keys.clear();
    }

    boolean autoTerrain;
    private TerrainLayout customTerrain;

    private void chooseTerrain() {
        var chooser = new javax.swing.JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Рельеф Тесилисета", "terrain"));
        if (chooser.showOpenDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) return;
        try (var in = java.nio.file.Files.newInputStream(chooser.getSelectedFile().toPath())) {
            byte[] data = in.readNBytes(TerrainLayout.TEXT_LIMIT + 1);
            if (data.length > TerrainLayout.TEXT_LIMIT) throw new IllegalArgumentException("Слишком большой файл рельефа.");
            customTerrain = TerrainLayout.parse(new String(data, java.nio.charset.StandardCharsets.UTF_8));
            autoTerrain = false;
            game.notice = "Свой рельеф выбран. Проверьте карту и выберите фракцию.";
        } catch (java.io.IOException | IllegalArgumentException ex) {
            game.notice = ex instanceof IllegalArgumentException ? ex.getMessage() : "Не удалось открыть файл рельефа.";
        }
    }

    private void startTrial(int player, int rival) {
        try {
            TerrainLayout terrain = customTerrain != null ? customTerrain : autoTerrain ? TerrainLayout.AUTO : null;
            Mission next = terrain != null ? Skirmish.withTerrain(matchSize, matchSeed, player, rival, terrain)
                    : matchSize == 80 ? Trials.start(player, rival)
                    : matchSize < 0 ? Skirmish.terraces(player, rival, matchSize == -113)
                    : Skirmish.start(matchSize, matchSeed, player, rival);
            startConfigured(next);
        } catch (IllegalArgumentException ex) {
            game.notice = ex.getMessage();
        }
    }

    private void trials(Graphics2D g)
    {
        panel(g,145,35,990,665);
        title(g,"Испытания фракций",640,101,39,PAPER);
        ornament(g,640,122,141);
        int[] sizes={80,-112,-113,112,128};
        for(int i=0;i<sizes.length;i++)
        {
            int size=sizes[i];
            String caption=switch(size) { case 80 -> "Переправа 80";case -112 -> "Две террасы 112";case -113 -> "Террасы: уклоны"; case 112 -> "Карта 112";default -> "Карта 128";};
            button(g,caption,180+i*186,148,177,48,size==matchSize,()->{matchSize=size;game.notice="";});
        }
        if(matchSize==-113)
            text(g,"Уступы  •  Пешая тропа и широкий подъём для тележек",640,248,17,MUTE,true,false);
        else if(matchSize<0)
            text(g,"Две террасы  •  Северная жила, южный тракт и три выхода из галереи",640,248,17,MUTE,true,false);
        else if(matchSize==80)
            text(g,"Знакомые мосты и руины «Переправы»  •  Старт с дополнительными припасами",640,248,17,MUTE,true,false);
        else {
            label(g,"Код карты",195,246,18,GOLD);
            button(g,String.valueOf(matchSeed),317,213,218,46,false,this::enterCode);
            button(g,"Новый код",552,213,167,46,false,()->{
                matchSeed=java.util.concurrent.ThreadLocalRandom.current().nextInt(100000,1000000);
                game.notice="";
            });
            label(g,"Щёлкните по коду для ввода",747,243,16,MUTE);
        }
        button(g,autoTerrain ? "Автопроходы: вкл." : "Автопроходы: выкл.",856,249,210,29,autoTerrain,
                ()->{autoTerrain=!autoTerrain;customTerrain=null;game.notice="";});
        button(g,customTerrain!=null ? "Сбросить рельеф" : "Рельеф из файла",190,249,210,29,customTerrain!=null,
                ()->{if(customTerrain!=null){customTerrain=null;game.notice="";}else chooseTerrain();});
        line(g,0x765435,1,190,285,1089,285);
        label(g,"Ваша сторона",192,314,17,GOLD);
        label(g,"Выберите соперника",525,314,17,GOLD);
        for(int side=0;side<3;side++)
        {
            int y=333+side*83,player=side;
            GamePrototype t=new GamePrototype[]{Captain,Scout,Chief}[side];
            g.drawImage(sprites.portrait(t,0),193,y-2,64,64,null);
            bevel(g,192,y-3,66,66,BRASS);
            label(g,FactionLabels.name(side),278,y+23,21,PAPER);
            label(g,Trials.specialist(side).name+"  •  "+Rules.transport[side+1],278,y+50,15,MUTE);
            for(int j=1;j<=2;j++)
            {
                int rival=(side+j)%3;
                button(g,"Против "+new String[]{"людей","лесных велиров","тагров"}[rival],525+290*(j-1),y+3,273,54,false,
                        ()->startTrial(player,rival));
            }
        }
        text(g,game.notice.isEmpty() ? "Защитите свои постройки и разрушьте лагерь за рекой. Тесирит даст доступ к элите.":game.notice,
                640,597,16,game.notice.isEmpty() ? MUTE:RED,true,false);
        button(g,"Люди против Людей",190,616,286,45,false,()->startTrial(0,0));
        button(g,"Назад",499,616,282,45,false,game::menu);
        teamColorSelector(g,808,627);
        TeamLivery rival=TeamLivery.opponentOf(selectedLivery);
        box(g,rival.swatch(),808,670,13,13);
        label(g,"Цвет соперника: "+rival.label,829,682,14,MUTE);
    }
    Point drag,mouse=new Point(-1,-1);
    boolean shift,ctrl,scrolling;
    int turnMouseX;
    boolean turning;
    record Button(Rectangle bounds, Runnable action) {}
    List<Button> buttons=new ArrayList<>();

    View(Game game)
    {
        this.game=game;
        setBackground(Color.BLACK);
        MouseAdapter input=new MouseAdapter() {
            public void mouseMoved(MouseEvent e)
            {
                mouse=point(e);
                if(game.screen!=PLAY) repaint();
            }

            public void mouseDragged(MouseEvent e)
            {
                mouseMoved(e);
                if(turning)
                {
                    int dx=e.getX()-turnMouseX;
                    if(Math.abs(dx)>=Math.max(30,getWidth()/16))
                    {
                        game.turnCamera(dx>0 ? 1:-1);
                        turnMouseX=e.getX();
                    }
                    return;
                }
                if(scrolling && game.screen==PLAY) hud.navigate(mouse,false,false);
            }

            public void mousePressed(MouseEvent e)
            {
                mouse=point(e);
                shift=e.isShiftDown();
                ctrl=e.isControlDown();
                boolean left=SwingUtilities.isLeftMouseButton(e),right=SwingUtilities.isRightMouseButton(e);
                if(left)
                    for(Button b:buttons) if(b.bounds.contains(mouse))
                    {
                        b.action.run();
                        shift=ctrl=false;
                        repaint();
                        return;
                    }
                shift=ctrl=false;
                int x=mouse.x,y=mouse.y;
                if(game.screen==PLAY && SwingUtilities.isMiddleMouseButton(e) && y>=TOP && y<BOTTOM)
                {
                    turning=true;
                    turnMouseX=e.getX();
                    return;
                }
                if(game.screen!=PLAY || !left && !right) return;
                if(right && hud.auto(mouse)) return;
                if(Hud.mini.contains(mouse))
                {
                    scrolling=left && game.targeting==null;
                    hud.navigate(mouse,right,e.isShiftDown());
                    return;
                }
                if(y<TOP || y>=BOTTOM || x<0 || x>=Game.WIDTH) return;
                Point p=world(mouse);
                if(!game.mission.map().inside(Math.floorDiv(p.x,TILE),Math.floorDiv(p.y,TILE))) return;
                if(game.placing!=null)
                {
                    if(right || game.mission.sites.build(game.placing,p.x/TILE,p.y/TILE,game.angle))
                    {
                        game.placing=null; game.buildingMenu=false;
                    }
                    return;
                }
                if(left && game.targeting==null) drag=p;
                else game.clickGoal(p.x,p.y,game.hit(p.x,p.y),e.isShiftDown(),right);
            }

            public void mouseReleased(MouseEvent e)
            {
                if(SwingUtilities.isMiddleMouseButton(e)) turning=false;
                scrolling=false;
                if(drag!=null && SwingUtilities.isLeftMouseButton(e) && game.screen==PLAY)
                {
                    game.select(drag,world(point(e)),e.isShiftDown());
                    drag=null;
                }
            }
        };
        addMouseWheelListener(event -> {
            if (game.screen != PLAY) return;
            Point cursor = point(event);
            int steps = event.getWheelRotation();
            if (hud.rotateHall(cursor, steps)) {
                mouse = cursor;
                event.consume();
                repaint();
            } else if (cursor.x >= 0 && cursor.x < Game.WIDTH && cursor.y >= TOP && cursor.y < BOTTOM) {
                mouse = cursor;
                game.zoomCamera(-steps);
                event.consume();
            }
        });
        addMouseListener(input);
        addMouseMotionListener(input);
    }

    private double scale() { return Math.min(getWidth()/(double)Game.WIDTH,getHeight()/(double)Game.HEIGHT); }

    private Point point(MouseEvent e)
    {
        double s=scale(),ui=game.screen==PLAY ? 1:1.5;
        return new Point((int)Math.floor((e.getX()-(getWidth()-Game.WIDTH*s)/2)/(s*ui)),
                (int)Math.floor((e.getY()-(getHeight()-Game.HEIGHT*s)/2)/(s*ui)));
    }

    Point world(Point p)
    {
        return new Camera(game.mission).world(p);
    }

    @Override protected void paintComponent(Graphics graphics)
    {
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        smooth(g);
        double s=scale();
        g.translate((getWidth()-Game.WIDTH*s)/2,(getHeight()-Game.HEIGHT*s)/2);
        g.scale(s,s);
        g.clipRect(0,0,Game.WIDTH,Game.HEIGHT);
        buttons.clear();
        if(game.mission!=null) battlefield(g,game.mission);
        if(game.screen!=PLAY) g.scale(1.5,1.5);
        if(game.mission==null)
        {
            g.drawImage(panorama,0,0,null);
            Graphics2D f=pixels(flame);
            f.setComposite(AlphaComposite.Clear);
            f.fillRect(0,0,800,688);
            f.setComposite(AlphaComposite.SrcOver);
            f.translate(-698,0);
            Panorama.hearth(f,menuTick);
            f.dispose();
            g.drawImage(flame,698,0,800,688,null);
        }

        if(game.screen!=PLAY) menus(g);
        g.dispose();
    }

    void button(Graphics2D g, String name, int x, int y, int w, int h, boolean important, Runnable click)
    {
        Rectangle r=new Rectangle(x,y,w,h);
        buttons.add(new Button(r,click));
        boolean over=r.contains(mouse);
        int c=over ? GOLD:important ? BRASS:0x826245;
        g.drawImage(belt,x,y,x+w,y+h,40,4,40+w,4+h,null);
        grad(g,over ? 0xada35727:important ? 0x9a8f3c1e:0x43332226,
                over ? 0x96441c14:0x90100c17,x,y,w,h);
        bevel(g,x,y,w,h,c);
        if(h>=42)
        {
            frame(g,0x456b512c,x+4,y+4,w-8,h-8);
            diamond(g,c,x+1,y+h/2,4);
            diamond(g,c,x+w-1,y+h/2,4);
        }
        int size=h>=48 ? 21:h>=40 ? 17:14;
        Font font=h>=48 ? SERIF:SANS;
        while(size>11 && g.getFontMetrics(font.deriveFont((float)size)).stringWidth(name)>w-16) size--;
        text(g,name,x+w/2+1,y+h/2+size/3+2,size,0x140b11,true,h>=48);
        text(g,name,x+w/2,y+h/2+size/3,size,important || over ? GOLD:PAPER,true,h>=48);
    }

    private void ornament(Graphics2D g, int x, int y, int w)
    {
        line(g,BRASS,1,x-w,y,x-13,y);
        line(g,BRASS,1,x+13,y,x+w,y);
        for(int i:new int[]{-w,0,w}) diamond(g,BRASS,x+i,y,i==0 ? 8:3);
        diamond(g,INK,x,y,4);
    }

    private void panel(Graphics2D g, int x, int y, int w, int h)
    {
        box(g,0x99061216,0,0,Game.WIDTH,Game.HEIGHT);
        g.drawImage(belt,x,y,w,h,null);
        grad(g,0x8c332128,0xe90c0b14,x,y,w,h);
        bevel(g,x,y,w,h,BRASS);
        frame(g,0x78623f,x+6,y+6,w-12,h-12);
        for(int a:new int[]{x,x+w}) for(int b:new int[]{y,y+h}) diamond(g,BRASS,a,b,6);
    }

    private void menus(Graphics2D g)
    {
        switch(game.screen)
        {
            case MENU -> {
                ornament(g,315,116,169);
                for(int i=6;i>=0;i--)
                    title(g,"ТЕСИЛИСЕТ",315+i/2,206+i,64,i==0 ? PAPER:i<3 ? 0x995024:0x201421);
                text(g,"П  Е  Р  Е  П  Р  А  В  А",315,249,18,GOLD,true,false);
                ornament(g,315,276,169);
                button(g,"Кампания",145,330,340,54,true,()->game.showScreen(BRIEFING));
                button(g,"Загрузка миссии",145,398,340,54,false,game::load);
                button(g,"Настройки",145,466,340,54,false,()->game.showScreen(SETTINGS));
                button(g,"Выход",145,534,340,54,false,()->game.dispatchEvent(new WindowEvent(game,WindowEvent.WINDOW_CLOSING)));
                button(g,"Испытания фракций",886,622,316,49,false,()->game.showScreen(TRIAL));
                if(game.saves.legacyOnly())
                {
                    text(g,"Старое сохранение осталось на диске.",315,619,15,GOLD,true,false);
                    text(g,"Карта изменилась. Начните новую кампанию.",315,646,14,PAPER,true,false);
                }
                if(!game.notice.isEmpty()) text(g,game.notice,315,682,15,GOLD,true,false);
            }
            case TRIAL -> trials(g);
            case BRIEFING -> briefing(g);
            case SETTINGS -> {
                panel(g,380,142,520,436);
                title(g,"Настройки",640,208,34,PAPER);
                button(g,(game.full ? "":"•  ")+"Оконный режим",470,239,340,54,!game.full,()->game.setting(false));
                button(g,(game.full ? "•  ":"")+"Полный экран",470,305,340,54,game.full,()->game.setting(true));
                button(g,"Управление",470,371,340,54,false,()->new KeyEditor(game));
                button(g,"Назад",470,446,340,54,false,game::menu);
                button(g,"Добивания • "+new String[]{"полные","краткие","выкл."}[game.finishing],470,506,340,43,false,game::changeFinish);
                text(g,game.notice,640,566,14,GOLD,true,false);
            }
            case PAUSE -> {
                panel(g,383,101,514,518);
                title(g,"Пауза",640,182,40,PAPER);
                Skirmish plan=game.mission.layout;
                if(plan==null) ornament(g,640,210,120);
                else text(g,"Стычка "+plan.size+"×"+plan.size+"    •    Код карты "+plan.seed,640,218,16,GOLD,true,false);
                button(g,"Продолжить",470,250,340,52,true,()->game.showScreen(PLAY));
                button(g,"Сохранить",470,317,340,52,false,game::save);
                button(g,"Справка",470,384,340,52,false,()->game.showScreen(HELP));
                button(g,"В главное меню",470,451,340,52,false,game::menu);
                button(g,"Загрузить",433,513,194,36,false,game::load);
                button(g,"Управление",646,513,194,36,false,()->new KeyEditor(game));
                text(g,game.notice.isEmpty() ? "Один слот • При сохранении он обновится":game.notice,640,589,14,GOLD,true,false);
            }
            case HELP -> {
                panel(g,174,56,932,608);
                title(g,"Справка",640,126,37,PAPER);
                Controls c=game.controls;
                String[][] lines={
                        {c.key("army")+" / "+c.key("workers"),"Бойцы / рабочие. Ctrl + цифра запоминает группу, цифра выбирает."},
                        {c.key("type")+" / Shift","Смена типа / очередь приказов. Shift+клик убирает карточку."},
                        {c.key("MOVE")+" / "+c.key("ATTACK")+" / "+c.key("ADVANCE"),"Идти / атаковать врага / идти с боем. ПКМ — приказ по цели."},
                        {c.key("PATROL")+" / "+c.key("HOLD")+" / "+c.key("STOP"),"Патруль / держать позицию / стоп. Esc отменяет выбор цели."},
                        {c.key("BUILD")+" / "+c.key("rotate"),"Стройка / поворот. ПКМ рабочего по золоту строит рудник."},
                        {c.key("base")+" / "+c.key("RALLY"),"Застава / сбор. Ресурсы нужны для найма. Поле даёт 8 мест."},
                        {c.key("home")+" / "+c.key("end"),"К заставе / к району цели. Удержите заставу и снесите лагерь."},
                        {c.key("layer")+" / "+c.key("DIG"),"Обзор слоя / рыть. ПКМ по ступеням отправляет отряд вниз."},
                        {c.key("EQUIP")+" / "+c.key("SHORE"),"Транспорт у базы / крепление хода. Тесирит везите в святилище."},
                        {c.key("TORCH")+" / "+c.key("LAMP"),"Взять свет / поставить. Ночью в темноте люди теряют точность."},
                        {c.key("HEAL")+" / "+c.key("speed"),"Перевязка / скорость. Камера — стрелки или ЛКМ на мини-карте."},
                        {c.key("sideColors"),"Цвета сторон — только ваш экран. Три режима у мини-карты."}
                };
                for(int i=0;i<lines.length;i++)
                {
                    label(g,lines[i][0],209,175+i*35,15,GOLD);
                    label(g,lines[i][1],384,175+i*35,16,PAPER);
                }
                button(g,"Назад",500,568,280,52,true,()->game.showScreen(PAUSE));
            }
            case VICTORY,DEFEAT -> {
                boolean won=game.screen==VICTORY;
                var m = game.mission;
                boolean fallen = !won && m.keep.destroyedAt>=0 && m.tick-m.keep.destroyedAt<=1 && Kingdom.human(m.keep);
                if (fallen) {
                    panel(g,232,40,816,540);
                    title(g,"Поражение",640,105,46,GOLD);
                    var scene = (Graphics2D)g.create();
                    scene.translate(640,291);
                    scene.scale(.62,.62);
                    int heading = new Camera(m).orientation(m.keep)*(Animation.DIRECTIONS/4);
                    TownHall.destruction(scene,m.keep,heading,game.ruinFrame(),game.sideColors);
                    scene.dispose();
                } else {
                    panel(g,232,140,816,440);
                    title(g,won ? "Победа":"Поражение",640,226,46,GOLD);
                    ornament(g,640,260,184);
                }
                int message = fallen ? 391 : 330;
                int detail = fallen ? 427 : 380;
                if(game.mission.trial)
                {
                    var match=game.mission;
                    text(g,won ? "Лагерь противника разрушен. Переправа за вами.":"Все ваши постройки разрушены.",640,message,21,PAPER,true,true);
                    text(g,FactionLabels.name(match.faction)+" / "+FactionLabels.name(match.rival)+"   •   "+match.tick/Mission.SECOND+" с"+
                            (match.layout!=null && !match.layout.authored ? "   •   Код "+match.layout.seed:""),640,detail,17,MUTE,true,false);
                }
                else {
                text(g,won ? "У брода больше нет лагеря тагров.":
                        "Все постройки пали. Торн провёл стада к воде.",640,message,21,PAPER,true,true);
                text(g,won ? "Ива вывела стада на нижний берег. Повозки снова идут через мост.":
                        "Рада отводит людей. В следующий раз встретьте отряд у моста.",640,detail,17,MUTE,true,false);
                }
                button(g,"Заново",328,464,294,54,true,()->game.startMission(game.mission.restart()));
                button(g,"В главное меню",658,464,294,54,false,game::menu);
            }
        }
    }

    private void briefing(Graphics2D g)
    {
        panel(g,130,38,1020,644);
        text(g,"ФАРЕС     /     КОРОЛЕВСТВО ПЕРВЫХ ЛЮДЕЙ",640,93,15,GOLD,true,false);
        title(g,"I. Переправа",640,150,44,PAPER);
        GamePrototype[] speakers={Captain,Scout,Chief};
        String[][] lines={
                {"Рада   /   "+FactionLabels.unitTag(Captain,0)+"   •   командир отряда","Мы спешим на заставу. Там закрыли брод, чтобы пропустить обоз с хлебом."},
                {"Ива   /   "+FactionLabels.unitTag(Scout,1)+"   •   дриада","Слышишь колокольцы? За стадом идут тагры. Я прикрою мост с берега."},
                {"Торн   /   "+FactionLabels.unitTag(Chief,2)+"   •   вожак","Вчера вы заперли брод. Сегодня я сам открою стадам дорогу к воде."}
        };
        for(int i=0;i<3;i++)
        {
            int y=176+i*92;
            g.drawImage(sprites.portrait(speakers[i],0),200,y,76,76,null);
            frame(g,BRASS,200,y,76,76);
            label(g,lines[i][0],300,y+25,17,GOLD);
            label(g,lines[i][1],300,y+56,17,PAPER);
        }
        line(g,0x746543,1,200,464,1080,464);
        label(g,"ЦЕЛИ",202,504,16,GOLD);
        label(g,"Удержите заставу. Если она падёт, переправа потеряна.",300,504,17,PAPER);
        label(g,"Соберите золото и дерево. Наймите бойцов на заставе.",300,534,17,PAPER);
        label(g,"Разрушьте лагерь на северо-востоке. У обходных мостов есть запасы.",300,564,17,PAPER);
        button(g,"Назад",200,595,234,50,false,game::menu);
        teamColorSelector(g,460,606);
        button(g,"Начать миссию",774,595,306,50,true,()->startConfigured(new Mission()));
    }

    static int x(GameEntity e) { return (int)Math.round(e.centerX()*30+TILE*e.moveOffsetX()); }
    static int y(GameEntity e) {
        return groundY(e)+19-(e.origin.air ? 54:0)-rise(e);
    }

    static int rise(GameEntity e) {
        return e.location.elevation == null ? 0 : e.location.elevation.rise(e);
    }

    static int groundY(GameEntity e) {
        return (int)Math.round(e.centerY()*30+TILE*e.moveOffsetY());
    }

    void bar(Graphics2D g, int x, int y, int width, GameEntity e)
    {
        box(g,INK,x-1,y-1,width+2,7);
        box(g,e.owner==game.mission.enemy ? RED:GREEN,x,y,width*e.HitPoints/e.maxHealth(),5);
    }

    private void tag(Graphics2D g, int x, int y, String name, int c)
    {
        g.setFont(SANS.deriveFont(14f));
        int w=g.getFontMetrics().stringWidth(name)+22;
        box(g,0xe2191018,x-w/2,y-17,w,23);
        text(g,name,x,y,14,c,true,false);
    }

    private void drawActors(Graphics2D map,Mission m,Camera camera)
    {
        List<GameEntity> units=new ArrayList<>(m.TheHuman.PlayerEntity);
        units.addAll(m.enemy.PlayerEntity);
        units.removeIf(e->!m.world.visible(e));
        if(m.world.layer==0)
            for(var e:m.nature.PlayerEntity)
                if(e.origin==Pine && map.hitClip(e.x*60-210,e.y*60-210,420,420) && m.world.visible(e))
                    units.add(e);
        for (var e:m.nature.PlayerEntity)
            if (e.origin!=Ruins && !e.mobile() && BuildingDamage.structure(e.origin) && m.world.visible(e))
                units.add(e);
        units.sort(Comparator.comparingInt(camera::foot).thenComparingInt(e->e.id));
        var foregroundShots = new java.util.LinkedHashMap<GameEntity, ArrowArt.Flight>();
        for(GameEntity e:units)
        {
            if(!e.mobile()) {
                int reach = e == m.keep ? 760 : 300;
                if(map.hitClip(e.centerX()*30-reach,e.centerY()*30-reach,2*reach,2*reach)) depth.object(map,m,e,units,camera,game.sideColors);
                continue;
            }
            var shot = ArrowArt.visible(m,camera,e);
            if (shot != null) {
                if (shot.behind()) {
                    ArrowArt.draw(map,camera,e,shot);
                } else {
                    foregroundShots.put(e,shot);
                }
            }
            int x=camera.unitX(e),anchor=camera.unitY(e),y=anchor+19-(e.origin.air ? 54:0)-camera.unitRise(e);
            if(!map.hitClip(x-130,anchor-130,260,260)) continue;
            Graphics2D actor=camera.upright(map,x,anchor);
            if(!e.origin.air) Depth.contact(actor,x,y,12);
            oval(actor,0x9a14101e,x,y+(e.origin.air ? 54:0),23,8);
            if(!e.origin.air && m.world.layer==0)
            {
                double d=m.battle.phase()%2==1 ? 1.7:m.battle.daylight();
                poly(actor,0x55140f1c,x-11,y,x+7,y-3,x+25*d,y+11*d,x+20*d,y+18*d,x+13*d,y+15*d);
            }
            if(e.owner==m.enemy) light(actor,0x52e44926,x,y-22,38);
            boolean selected=m.selected.contains(e) || m.inspected==e;
            if(selected || e.motion==GameEntity.Motion.HEAL && Healing.ability(m,e)==null)
            {
                actor.setColor(color(e.owner==m.enemy ? RED:m.active()==e && m.selected.size()>1 ? GOLD:GREEN));
                actor.setStroke(new BasicStroke(2.5f));
                actor.drawOval(x-25,y-9,50,17);
                if(e.motion==GameEntity.Motion.HEAL && Healing.ability(m,e)==null)
                {
                    light(actor,0x704eeeab,x,y,180);
                    actor.drawOval(x-180,y-180,360,360);
                }
            }
            Graphics2D standing=(Graphics2D)actor.create();
            standing.translate(x,y);
            standing.scale(1,1/PITCH);
            boolean workerModel=WorkerVisual.supports(e);
            standing.drawImage(sprites.sprite(e,game.finishing,camera,game.sideColors),
                    -Sprites.anchorX(e),-Sprites.anchorY(e),null);
            standing.dispose();
            if(selected || e.HitPoints<e.maxHealth() || e.owner==m.enemy) {
                int barHeight=GuardVisual.supports(e) ? 80:72;
                bar(actor,x-21,y-(int)(barHeight/PITCH),42,e);
            }
            if(e.torch)
            {
                Graphics2D lightWorld=(Graphics2D)map.create();
                Kingdom.clipLight(lightWorld,e,3);
                Graphics2D lamp=camera.upright(lightWorld,x,anchor);
                if(m.battle.side(e)==1)
                {
                    light(lamp,0xb5ffd95a,x+19,y-38,50);
                    diamond(lamp,GOLD,x+19,y-38,9);
                    diamond(lamp,PAPER,x+19,y-38,5);
                }
                else if (workerModel) light(lamp,0x70ff9e50,x,y-28,62);
                else torch(lamp,x+17,y-31,m.tick,.8);
                lamp.dispose();
                lightWorld.dispose();
            }
            if(e.slowUntil>m.tick || e.rootUntil>m.tick)
                for(int d=-2;d<=2;d++) line(actor,e.rootUntil>m.tick ? GREEN:0x97cef3,3,x+d*10,y+3,x+d*7+6,y-19);
            if(e.protectedUntil>m.tick) light(actor,0x95ffe194,x,y-29,34);
            if(!workerModel && e.transport==1 && Kingdom.human(e)) Kingdom.cart(actor,e,x,y,camera.unitFacing(e),camera.walkProgress(e));
            else if(!workerModel && e.transport!=0)
            {
                box(actor,0x43241a,x-38,y-17,25,14);
                box(actor,BRASS,x-37,y-15,23,5);
                if(e.transport==1)
                {
                    oval(actor,INK,x-27,y-4,7,7);
                    diamond(actor,BRASS,x-27,y-4,3);
                }
                if(e.transport==2)
                {
                    line(actor,0xa68345,3,x-45,y-12,x-8,y-15);
                    for(int i=0;i<4;i++) diamond(actor,0x99b844,x-36+i*6,y-15,4);
                }
                if(e.transport==3)
                {
                    line(actor,0x9d5732,4,x-43,y-3,x-14,y-3);
                    line(actor,GOLD,2,x-14,y-3,x-5,y-20);
                }
                if(e==m.logistics.carrier && e.workTime==0) Workshop.crystal(actor,x-27,y-28);
            }
            if(e.workTime>0 && e.order!=null) tag(actor,x,y-81,e.order.command().name,GOLD);
            if(!workerModel && e.cargo()!=null) diamond(actor,e.cargo() instanceof GoldPicker ? GOLD:0xc2ec84,x+18,y-38,6);
            if (workerModel) {
                int heal=WorkerVisual.healingFrame(e,m,camera.tickFraction());
                if (heal>=0) {
                    int pulse=(int)(105*Math.sin(Math.PI*(heal+.5)/Animation.POSES));
                    light(actor,(pulse<<24)|0x8feabd,x,y-23,42);
                } else if (e.hurtUntil>m.tick) {
                    int fade=Math.clamp((e.hurtUntil-m.tick)*8,1,64);
                    light(actor,(fade<<24)|0xe27d55,x,y-22,28);
                }
            }
            actor.dispose();
        }
        foregroundShots.forEach((unit, shot) -> ArrowArt.draw(map,camera,unit,shot));
        for (GameEntity caster : units) {
            if (caster.patient != null) {
                Leif.draw(map, m, camera, caster);
            }
        }
    }

    private void battlefield(Graphics2D g, Mission m)
    {
        Camera camera=new Camera(m,game.frameFraction());
        Graphics2D map=camera.ground(g);
        Rectangle bounds=Camera.clip(map,m.map());
        if(m.world.layer==0) ground.draw(map,m);
        if(m.world.layer==0)
        {
            double day=m.battle.daylight();
            if(day>.05) box(map,((int)(day*35)<<24)|0xffcf78,bounds.x,bounds.y,bounds.width,bounds.height);
            if(day<.95) box(map,((int)((1-day)*72)<<24)|0x0b1546,bounds.x,bounds.y,bounds.width,bounds.height);
        }
        if(m.map().elevation!=null) m.map().elevation.draw(map);
        Survey.ground(map,m,game.sideColors);
        Shape originalClip=map.getClip();
        Survey.clipSight(map,m);
        if(m.world.layer==0) ground.firelight(map,m);
        Kingdom.ground(map,m);
        if (m.ruins!=null && m.world.visible(m.ruins)) depth.ruins(map,m,camera,game.sideColors);
        m.aftermath.draw(map,m,game.finishing,game.sideColors,camera);
        Workshop.draw(map,m);
        StatusPanel.warning(map,m);
        map.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);

        drawActors(map,m,camera);
        Workshop.rituals(map,m,camera);
        if (m.ruins!=null && m.world.visible(m.ruins)) {
            var site = m.ruins;
            int x = site.centerX()*30, y = site.centerY()*30;
            var label = camera.upright(map,x,y);
            boolean working = site.workTime>0;
            String name = working ? "Восстановление  "+site.workTime*100/Repair.duration(m)+"%" :
                    "Руины • Т"+m.keep.hallTier();
            tag(label,x,y+camera.depth(site)/2+33,name,GOLD);
            bar(label,x-61,y+camera.depth(site)/2+41,122,site);
            label.dispose();
        }
        for(GameEntity e:new GameEntity[]{m.keep,m.camp})
        {
            if(!e.alive() || !m.world.visible(e)) continue;
            int x=e.centerX()*30,y=e.centerY()*30;

            boolean hall = e==m.keep && Kingdom.human(e);
            int labelY = hall ? y+camera.depth(e)/2+33 : y+92;
            if(e.owner==m.enemy || e!=m.keep || !Kingdom.human(e) || m.active()==e || e.HitPoints<e.maxHealth()) {
                Graphics2D name=camera.upright(map,x,y);
                tag(name,x,labelY,hall ? "Ратуша • Т"+e.hallTier() : e.origin.name,e.owner==m.TheHuman ? PAPER:0xff9f78);
                bar(name,x-61,labelY+8,122,e);
                name.dispose();
            }
        }
        if(m.world.layer==0)
        {
            Sites.Deposit start=m.sites.deposits.get(0);
            if((start.known&1)!=0 && start.gold>0 && m.GameMap.remembered(m.GameMap.index(start.x,start.y))==null)
                worldTag(map,camera,(start.x+1)*TILE,(start.y+2)*TILE-9,"Золото",GOLD);
            int treeX=m.layout==null ? 25:m.layout.west-4,treeY=m.layout==null ? 45:m.layout.row+4;
            if(m.GameMap.known(0,treeX,treeY-1)) worldTag(map,camera,treeX*TILE,treeY*TILE-10,"Дерево",0xbce99e);
        }
        for(int i=0;i<m.caches().length;i++)
            if(m.world.layer==0 && (m.supplies&(1<<i))==0 && m.map().visible(0,m.caches()[i][0],m.caches()[i][1]))
            {
                int[] p=m.caches()[i];
                worldTag(map,camera,p[0]*TILE+30,p[1]*TILE+62,"Припасы",GOLD);
            }
        effects(map,m,camera);
        map.setClip(originalClip);
        Workshop.memory(map,m);
        if(game.screen==PLAY && drag==null && mouse.y>=TOP && mouse.y<BOTTOM && mouse.x>=0 && mouse.x<Game.WIDTH)
        {
            Point p=world(mouse);
            GameEntity hover=game.hit(p.x,p.y);
            int tx=Math.floorDiv(p.x,TILE),ty=Math.floorDiv(p.y,TILE);
            if(m.map().inside(tx,ty) && m.map().visible(0,tx,ty))
            {
                if(m.map().tracked(0,tx,ty)) worldTag(map,camera,p.x,p.y-32,"Следы недавних работ",GOLD);
                else if(m.map().depth==0 && m.map().floor[tx][ty]==Map.NARROW)
                    worldTag(map,camera,p.x,p.y-32,"Корневая тропа • пешие и носилки",GREEN);
            }
            if(hover!=null && hover.origin!=Rock)
            {
                int w=hover.width()*TILE,h=hover.height()*TILE;
                int cx=hover.x*TILE,cy=hover.y*TILE;
                Graphics2D outline=(Graphics2D)map.create();
                if(hover.mobile())
                {
                    int x=camera.unitX(hover),anchor=camera.unitY(hover);
                    outline.dispose();
                    outline=camera.upright(map,x,anchor);
                    cx=x-w/2;
                    cy=anchor-camera.unitRise(hover)-(hover.origin.air ? 54:0)-h/2;
                }
                int color=hover.owner==m.enemy ? RED:hover.owner==m.nature ? GOLD:GREEN;
                for(int a:new int[]{-1,1}) for(int b:new int[]{-1,1})
                {
                    int u=cx+(a>0 ? w:0),v=cy+(b>0 ? h:0);
                    line(outline,color,2,u,v,u-a*10,v);
                    line(outline,color,2,u,v,u,v-b*10);
                }
                outline.dispose();
            }
        }
        GameEntity active=m.active();
        if(active!=null && active.owner==m.TheHuman && active.mobile() && active.location==m.map())
        {
            int number=0;
            for(Mission.Order next:active.orders)
                if(next.layer()==m.world.layer && m.map().known(0,next.x(),next.y()))
                {
                    int u=next.x()*TILE+30,v=next.y()*TILE+30;
                    diamond(map,INK,u,v,13);
                    Graphics2D numberLayer=camera.upright(map,u,v);
                    text(numberLayer,String.valueOf(++number),u,v+5,13,GOLD,true,false);
                    numberLayer.dispose();
                }
        }
        if(m.markUntil>m.tick)
        {
            int r=12+m.markUntil-m.tick;
            map.setColor(color(GOLD));
            map.setStroke(new BasicStroke(2.5f));
            map.drawOval(m.markX*TILE+30-r,m.markY*TILE+30-r,2*r,2*r);
        }
        if(drag!=null)
        {
            Rectangle rect=new Rectangle(drag);
            rect.add(world(mouse));
            box(map,0x3c90ffdb,rect.x,rect.y,rect.width,rect.height);
            frame(map,GREEN,rect.x,rect.y,rect.width,rect.height);
        }
        if(game.targeting==Mission.Command.DIG)
        {
            int i=0;
            for(Point p:game.branch) if(m.map().visible(0,p.x,p.y))
            {
                frame(map,GOLD,p.x*TILE+3,p.y*TILE+3,TILE-6,TILE-6);
                int x=p.x*TILE+30,y=p.y*TILE+26;
                Graphics2D numberLayer=camera.upright(map,x,y);
                text(numberLayer,""+(++i),x,y,16,PAPER,true,true);
                numberLayer.dispose();
            }
        }
        if(game.placing!=null && mouse.x>=0 && mouse.x<Game.WIDTH && mouse.y>=TOP && mouse.y<BOTTOM)
            Workshop.preview(map,game,world(mouse));
        map.dispose();
        if(game.screen==PLAY) hud.draw(g,m);
        else {
            box(g,INK,0,0,Game.WIDTH,TOP);
            box(g,INK,0,BOTTOM,Game.WIDTH,Game.HEIGHT-BOTTOM);
        }
    }

    private void worldTag(Graphics2D map,Camera camera,int x,int y,String name,int color) {
        Graphics2D label=camera.upright(map,x,y+12);
        Mission m = game.mission;
        label.setFont(SANS.deriveFont(14f));
        int width=label.getFontMetrics().stringWidth(name)+22;
        int offset=0;
        if (m.world.layer == 0 && m.hasKeep() && Kingdom.human(m.keep)) {
            Point anchor=camera.local(x,y+12);
            anchor.translate(0,-12);
            var area=new Rectangle(anchor.x-width/2,anchor.y-17,width,23);
            if (depth.overlaps(m.keep,camera,area)) {
                Point hall=camera.local(m.keep.centerX()*30,m.keep.centerY()*30);
                int side=anchor.x<hall.x ? -1:1;
                // Leave the entire label outside the oversized hall, not just its anchor.
                int padding=Math.max(camera.depth(m.keep)/2,250)+width/2+14;
                int left=(int)Math.ceil(camera.localLeft())+width/2+6;
                int right=(int)Math.floor(camera.localRight())-width/2-6;
                int target=hall.x+side*padding;
                if (target<left || target>right) {
                    side=-side;
                    target=hall.x+side*padding;
                }
                offset=(left<=right ? Math.clamp(target,left,right):(left+right)/2)-anchor.x;
                line(label,0xacc7a375,1.5,x,y,x+offset-side*(width/2),y);
            }
        }
        // Ground markers must stay readable above the stonework and foliage.
        box(label,0xff211922,x+offset-width/2,y-17,width,23);
        text(label,name,x+offset,y,14,color,true,false);
        label.dispose();
    }

    private void effects(Graphics2D g, Mission m, Camera camera)
    {
        List<Rectangle> labels=new ArrayList<>();
        g.setFont(SANS.deriveFont(15f));
        for(Mission.Effect f:m.effects)
        {
            if(f.layer()!=m.world.layer || !m.map().visible(0,f.x()/2,f.y()/2)) continue;
            int x=f.x()*30,y=f.y()*30,left=f.end()-m.tick;
            if(f.fromY()!=-1 && left>6)
            {
                int radius=18-left;
                light(g,0xaffda638,x,y-9,24);
                for(int i=0;i<7;i++)
                {
                    double a=i*Math.PI*2/7+left*.12;
                    double dx=Math.cos(a),dy=Math.sin(a);
                    line(g,i%2==0 ? PAPER:GOLD,2,x+dx*radius,y-9+dy*radius,
                            x+dx*(radius+left-6),y-9+dy*(radius+left-6));
                }
            }
            int w=g.getFontMetrics().stringWidth(f.text())+6;
            Point point=camera.local(x,y);
            Rectangle area=new Rectangle(point.x-w/2,point.y-80+left,w,18);
            // Stack simultaneous hits, even if the labels belong to neighbours.
            for(int i=0;i<labels.size();i++)
                if(area.intersects(labels.get(i)))
                {
                    area.y=labels.get(i).y-area.height;
                    i=-1;
                }
            labels.add(area);
            Graphics2D label=camera.upright(g,x,y);
            text(label,f.text(),x+1,y+area.y-point.y+16,15,INK,true,false);
            text(label,f.text(),x,y+area.y-point.y+14,15,f.color(),true,false);
            label.dispose();
        }
    }

}
