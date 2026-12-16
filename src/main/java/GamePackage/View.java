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
    final Sprites sprites=new Sprites();
    final BufferedImage panorama=Panorama.draw();
    final BufferedImage belt=slate(1280,172);
    final BufferedImage cap=slate(1280,54);
    final BufferedImage flame=new BufferedImage(400,344,BufferedImage.TYPE_INT_ARGB);
    BufferedImage ground;
    int menuTick;
    Point drag, mouse=new Point(-1,-1);
    record Button(Rectangle bounds, Runnable action) {}
    List<Button> buttons=new ArrayList<>();
    static final int MINI=1118, MAP_Y=562, MAP_SIZE=144;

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

            public void mouseDragged(MouseEvent e) { mouseMoved(e); }

            public void mousePressed(MouseEvent e)
            {
                mouse=point(e);
                int x=mouse.x,y=mouse.y;
                if(SwingUtilities.isLeftMouseButton(e))
                {
                    for(Button b:buttons) if(b.bounds.contains(mouse))
                    {
                        b.action.run();
                        repaint();
                        return;
                    }
                }
                if(game.screen!=PLAY) return;
                Mission m=game.mission;
                if(new Rectangle(MINI,MAP_Y,MAP_SIZE,MAP_SIZE).contains(mouse))
                {
                    int u=(x-MINI)*1500/MAP_SIZE,v=(y-MAP_Y)*1500/MAP_SIZE;
                    if(SwingUtilities.isLeftMouseButton(e)) game.center(u,v);
                    else if(SwingUtilities.isRightMouseButton(e))
                        m.order(u/TILE,v/TILE,m.GameMap.GroundLevel[u/TILE][v/TILE]);
                    return;
                }
                if(y<TOP || y>=BOTTOM || x<0 || x>=Game.WIDTH) return;
                Point p=world(mouse);
                if(SwingUtilities.isLeftMouseButton(e)) drag=p;
                if(SwingUtilities.isRightMouseButton(e)) m.order(p.x/TILE,p.y/TILE,game.hit(p.x,p.y));
            }

            public void mouseReleased(MouseEvent e)
            {
                if(drag!=null && SwingUtilities.isLeftMouseButton(e) && game.screen==PLAY)
                {
                    game.select(drag,world(point(e)));
                    drag=null;
                }
            }
        };
        addMouseListener(input);
        addMouseMotionListener(input);
    }

    private double scale() { return Math.min(getWidth()/(double)Game.WIDTH,getHeight()/(double)Game.HEIGHT); }

    private Point point(MouseEvent e)
    {
        double s=scale();
        return new Point((int)((e.getX()-getWidth()*.5)/s+Game.WIDTH*.5),(int)((e.getY()-getHeight()*.5)/s+Game.HEIGHT*.5));
    }

    private Point world(Point p)
    {
        return new Point(p.x+game.mission.cameraX,p.y+game.mission.cameraY-TOP);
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
        else battlefield(g,game.mission);
        if(game.screen!=PLAY) menus(g);
        g.dispose();
    }

    private void button(Graphics2D g, String name, int x, int y, int w, int h, boolean important, Runnable click)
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
                text(g,game.notice,315,635,16,GOLD,true,false);
            }
            case BRIEFING -> briefing(g);
            case SETTINGS -> {
                panel(g,380,142,520,436);
                title(g,"Настройки экрана",640,224,34,PAPER);
                button(g,(game.full ? "":"•  ")+"Оконный режим",470,276,340,54,!game.full,()->game.setting(false));
                button(g,(game.full ? "•  ":"")+"Полный экран",470,345,340,54,game.full,()->game.setting(true));
                button(g,"Назад",470,446,340,54,false,game::menu);
                text(g,game.notice,640,538,15,GOLD,true,false);
            }
            case PAUSE -> {
                panel(g,383,101,514,518);
                title(g,"Пауза",640,182,40,PAPER);
                ornament(g,640,210,120);
                button(g,"Продолжить",470,250,340,52,true,()->game.showScreen(PLAY));
                button(g,"Сохранить",470,317,340,52,false,game::save);
                button(g,"Справка",470,384,340,52,false,()->game.showScreen(HELP));
                button(g,"В главное меню",470,451,340,52,false,game::menu);
                text(g,game.notice.isEmpty() ? "Один слот • При сохранении он обновится":game.notice,640,561,15,GOLD,true,false);
            }
            case HELP -> {
                panel(g,174,56,932,608);
                title(g,"Справка",640,126,37,PAPER);
                String[][] lines={
                        {"ЛКМ / рамка","Выберите одного или нескольких союзников."},
                        {"ПКМ","Земля — идти, противник — атаковать, жила или сосна — собирать."},
                        {"Стрелки / WASD","Двигайте камеру или щёлкните по мини-карте. Home — к заставе."},
                        {"Добыча","Дайте каждому рабочему свою цель. Груз доставляется автоматически."},
                        {"Найм","Кнопки внизу. Плата сразу, обучение 5 с. До двух рабочих бесплатно."},
                        {"1 / 2 / X","Выбрать бойцов / рабочих / остановить выбранных."},
                        {"Q","Рада или страж лечит союзников в трёх клетках на 65. Откат 20 с."},
                        {"Победа","Удержите заставу. End — к лагерю тагров. Разрушьте его бойцами."},
                        {"Esc / F1","Пауза и сохранение / справка. Пока вы здесь, время остановлено."}
                };
                for(int i=0;i<lines.length;i++)
                {
                    label(g,lines[i][0],218,189+i*43,17,GOLD);
                    label(g,lines[i][1],396,189+i*43,16,PAPER);
                }
                button(g,"Назад",500,568,280,52,true,()->game.showScreen(PAUSE));
            }
            case VICTORY,DEFEAT -> {
                boolean won=game.screen==VICTORY;
                panel(g,232,140,816,440);
                title(g,won ? "Победа":"Поражение",640,226,46,GOLD);
                ornament(g,640,260,184);
                text(g,won ? "Застава устояла. У брода больше нет лагеря тагров.":
                        "Застава пала. Торн провёл стада к воде.",640,330,21,PAPER,true,true);
                text(g,won ? "Ива вывела стада на нижний берег. Повозки снова идут через мост.":
                        "Рада отводит людей. В следующий раз встретьте отряд у моста.",640,380,17,MUTE,true,false);
                button(g,"Заново",328,464,294,54,true,()->game.startMission(new Mission()));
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
                {"Рада   /   Люди   •   командир отряда","Мы спешим на заставу. Там закрыли брод, чтобы пропустить обоз с хлебом."},
                {"Ива   /   Дивные   •   дриада","Слышишь колокольцы? За стадом идут тагры. Я прикрою мост с берега."},
                {"Торн   /   Тагры   •   вожак","Вчера вы заперли брод. Сегодня я сам открою стадам дорогу к воде."}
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
        label(g,"Отправьте рабочих за золотом и деревом. Наймите подкрепление.",300,534,17,PAPER);
        label(g,"Разрушьте лагерь Торна на северо-востоке.",300,564,17,PAPER);
        button(g,"Назад",200,595,234,50,false,game::menu);
        button(g,"Начать миссию",774,595,306,50,true,()->game.startMission(new Mission()));
    }

    static int x(GameEntity e) { return (int)Math.round(e.centerX()*30+TILE*e.moveOffsetX()); }
    static int y(GameEntity e) { return (int)Math.round(e.centerY()*30+TILE*e.moveOffsetY())+19; }

    private void bar(Graphics2D g, int x, int y, int width, GameEntity e)
    {
        box(g,INK,x-1,y-1,width+2,7);
        box(g,e.owner==game.mission.enemy ? RED:GREEN,x,y,width*e.HitPoints/e.origin.HitPointsMax,5);
    }

    private void tag(Graphics2D g, int x, int y, String name, int c)
    {
        g.setFont(SANS.deriveFont(14f));
        int w=g.getFontMetrics().stringWidth(name)+22;
        box(g,0xe2191018,x-w/2,y-17,w,23);
        text(g,name,x,y,14,c,true,false);
    }

    private void battlefield(Graphics2D g, Mission m)
    {
        Graphics2D map=(Graphics2D)g.create();
        map.clipRect(0,TOP,Game.WIDTH,BOTTOM-TOP);
        map.translate(-m.cameraX,TOP-m.cameraY);
        map.drawImage(ground,0,0,null);
        map.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        Landscape.firelight(map,m);
        for(GameEntity e:new GameEntity[]{m.keep,m.camp})
        {
            if(!e.alive()) continue;
            int x=e.centerX()*30,y=e.centerY()*30;

            tag(map,x,y+92,e.origin.name,e==m.keep ? PAPER:0xff9f78);
            bar(map,x-61,y+100,122,e);
        }
        tag(map,65,652,"Золото",GOLD);
        tag(map,84,949,"Дерево",0xbce99e);
        List<GameEntity> units=new ArrayList<>(m.TheHuman.PlayerEntity);
        units.addAll(m.enemy.PlayerEntity);
        units.sort(Comparator.comparingInt(View::y));
        for(GameEntity e:units)
        {
            if(!e.mobile()) continue;
            int x=x(e),y=y(e);
            oval(map,0x9a14101e,x,y,23,8);
            poly(map,0x55140f1c,x-11,y,x+7,y-3,x+25,y+11,x+20,y+18,x+13,y+15);
            if(e.owner==m.enemy) light(map,0x52e44926,x,y-22,38);
            boolean selected=m.selected.contains(e);
            if(selected || e.motion==GameEntity.Motion.HEAL)
            {
                map.setColor(color(GREEN));
                map.setStroke(new BasicStroke(2.5f));
                map.drawOval(x-25,y-9,50,17);
                if(e.motion==GameEntity.Motion.HEAL)
                {
                    light(map,0x704eeeab,x,y,180);
                    map.drawOval(x-180,y-180,360,360);
                }
            }
            map.drawImage(sprites.sprite(e.origin,e.facing,e.motion,e.frame()),x-Sprites.FOOT_X,y-Sprites.FOOT_Y,null);
            if(selected || e.HitPoints<e.origin.HitPointsMax || e.owner==m.enemy)
                bar(map,x-21,y-67,42,e);
            if(e.cargo()!=null) diamond(map,e.cargo() instanceof GoldPicker ? GOLD:0xc2ec84,x+18,y-38,6);
        }
        effects(map,m);
        if(game.screen==PLAY && drag==null && mouse.y>=TOP && mouse.y<BOTTOM && mouse.x>=0 && mouse.x<Game.WIDTH)
        {
            Point p=world(mouse);
            GameEntity hover=game.hit(p.x,p.y);
            if(hover!=null && hover.origin!=Rock)
            {
                int w=hover.origin.width*TILE,h=hover.origin.height*TILE;
                int cx=x(hover)-w/2,cy=y(hover)-19-h/2;
                int color=hover.owner==m.enemy ? RED:hover.owner==m.nature ? GOLD:GREEN;
                for(int a:new int[]{-1,1}) for(int b:new int[]{-1,1})
                {
                    int u=cx+(a>0 ? w:0),v=cy+(b>0 ? h:0);
                    line(map,color,2,u,v,u-a*10,v);
                    line(map,color,2,u,v,u,v-b*10);
                }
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
        map.dispose();
        if(m.tick<m.hintUntil) tag(g,640,BOTTOM-20,m.hint,GOLD);
        if(game.screen==PLAY) hud(g,m);
        else {
            box(g,INK,0,0,Game.WIDTH,TOP);
            box(g,INK,0,BOTTOM,Game.WIDTH,Game.HEIGHT-BOTTOM);
        }
    }

    private void effects(Graphics2D g, Mission m)
    {
        List<Rectangle> labels=new ArrayList<>();
        g.setFont(SANS.deriveFont(15f));
        for(Mission.Effect f:m.effects)
        {
            int x=f.x()*30,y=f.y()*30,left=f.end()-m.tick;
            if(f.fromX()!=-1 && left>7)
            {
                double length=(left-7)/5.;
                line(g,0x854a211b,4,x+(f.fromX()*30-x)*length,y-14+(f.fromY()*30-y)*length,x,y-14);
                line(g,0xffdb76,2,x+(f.fromX()*30-x)*length,y-14+(f.fromY()*30-y)*length,x,y-14);
            }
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
            Rectangle area=new Rectangle(x-w/2,y-80+left,w,18);
            // Stack simultaneous hits, even if the labels belong to neighbours.
            for(int i=0;i<labels.size();i++)
                if(area.intersects(labels.get(i)))
                {
                    area.y=labels.get(i).y-area.height;
                    i=-1;
                }
            labels.add(area);
            text(g,f.text(),x+1,area.y+16,15,INK,true,false);
            text(g,f.text(),x,area.y+14,15,f.color(),true,false);
        }
    }

    private void hud(Graphics2D g, Mission m)
    {
        g.drawImage(cap,0,0,null);
        bevel(g,0,0,Game.WIDTH-1,TOP-1,0x92653c);
        for(int i=0;i<3;i++)
        {
            int x=20+i*4,y=28-i*4;
            box(g,0x49271e,x-8,y-4,17,10);
            box(g,0xd18c2d,x-7,y,15,5);
            box(g,GOLD,x-7,y-3,15,4);
            box(g,PAPER,x-5,y-3,8,2);
        }
        label(g,"Золото  "+m.TheHuman.Gold,44,33,16,GOLD);
        for(int i=0;i<3;i++)
        {
            int x=185+i*6,y=i==1 ? 27:34;
            line(g,0x191320,10,x,y,x+7,y-15);
            line(g,0xb2662f,7,x,y,x+7,y-15);
            line(g,0x854324,3,x,y,x+7,y-15);
            oval(g,0xffcb76,x,y,4,3);
        }
        label(g,"Дерево  "+m.TheHuman.Wood,208,33,16,0xc0e99c);
        label(g,"Застава  "+Math.max(0,m.keep.HitPoints)+" / 480",376,32,16,PAPER);
        bar(g,376,39,164,m.keep);
        diamond(g,BRASS,588,26,6);
        label(g,m.objective(),610,33,17,PAPER);
        button(g,"Пауза  Esc",1146,10,116,34,false,()->game.showScreen(PAUSE));

        g.drawImage(belt,0,BOTTOM,null);
        bevel(g,0,BOTTOM,Game.WIDTH-1,Game.HEIGHT-BOTTOM-1,0xa07043);
        for(int x:new int[]{354,596,1100}) line(g,0x675e44,1,x,562,x,702);
        if(m.selected.isEmpty())
        {
            label(g,"Выберите отряд",25,598,21,GOLD);
            label(g,"ЛКМ по бойцу или рамка.",25,636,16,PAPER);
            label(g,"ПКМ — приказ по цели.",25,664,16,MUTE);
        }
        else {
            GameEntity e=m.selected.get(0);
            g.drawImage(sprites.portrait(e.origin,m.tick),16,570,124,124,null);
            bevel(g,14,568,128,128,BRASS);
            String name=e.origin.name+(m.selected.size()>1 ? "  +"+(m.selected.size()-1):"");
            label(g,name,156,592,21,GOLD);
            label(g,"Здоровье  "+e.HitPoints+" / "+e.origin.HitPointsMax,156,620,14,PAPER);
            bar(g,156,629,176,e);
            label(g,e.worker() ? e.cargo()==null ? "ПКМ по жиле / сосне":"Несёт груз к заставе" :
                    "Урон "+e.origin.damage+"   Дальность "+e.origin.range,156,659,14,PAPER);
            label(g,e.worker() ? "Сбор автоматически":"ПКМ — идти / атаковать",156,686,13,MUTE);
        }

        button(g,"1  Бойцы",371,565,98,35,false,()->m.selectArmy(false));
        button(g,"2  Рабочие",477,565,103,35,false,()->m.selectArmy(true));
        button(g,"X   Стой",371,609,209,35,false,game::stop);
        int cd=m.selected.stream().filter(e -> e.origin.canHeal()).mapToInt(e -> e.cooldown).min().orElse(-1);
        button(g,"Q   Перевязка"+(cd>0 ? "   "+Mission.seconds(cd)+" с":""),371,652,209,34,cd==0,m::heal);
        text(g,cd<0 ? "Нужен страж или Рада":"+65 здоровья  •  20 с",476,705,13,cd==0 ? GREEN:MUTE,true,false);

        label(g,"НАЙМ   /   5 с",614,582,15,GOLD);
        if(!m.queue.isEmpty())
            box(g,GREEN,798,586,276*(Mission.TRAIN-m.training)/Mission.TRAIN,3);
        String q=m.queue.isEmpty() ? "Очередь пуста" : m.queue.peek().name+"  "+Mission.seconds(m.training)+" с   •   В очереди "+m.queue.size();
        label(g,q,797,582,15,MUTE);
        for(int i=0;i<3;i++)
        {
            GamePrototype type=Mission.Recruits[i];
            int x=614+i*158;
            button(g,"     "+type.name,x,596,148,42,type!=Worker && m.TheHuman.Gold>=type.GoldCost &&
                    m.TheHuman.Wood>=type.WoodCost,()->m.hire(type));
            g.drawImage(sprites.portrait(type,0),x+9,602,30,30,null);
            frame(g,0x966437,x+9,602,30,30);
            String price=type==Worker ? "Бесплатно  "+m.workers()+"/2" : type.GoldCost+" зол.  "+type.WoodCost+" дер.";
            text(g,price,x+74,659,14,PAPER,true,false);
        }
        label(g,"WASD  Камера    •    End  Лагерь    •    F1  Справка",614,698,15,MUTE);
        minimap(g,m);
    }

    private void minimap(Graphics2D g, Mission m)
    {
        Graphics2D gg=(Graphics2D)g.create();
        gg.translate(MINI,MAP_Y);
        gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        gg.drawImage(ground,0,0,MAP_SIZE,MAP_SIZE,null);
        frame(gg,BRASS,-1,-1,MAP_SIZE+2,MAP_SIZE+2);
        for(GameEntity e:m.entities())
        {
            if(e.owner==m.nature) continue;
            int x=e.centerX()*MAP_SIZE/50,y=e.centerY()*MAP_SIZE/50;
            int c=e.owner==m.enemy ? 0xff6947:0x84e7ff;
            diamond(gg,INK,x,y,e.mobile() ? 4:11);
            diamond(gg,c,x,y,e.mobile() ? 3:9);
        }
        frame(gg,PAPER,m.cameraX*MAP_SIZE/1500,m.cameraY*MAP_SIZE/1500,Game.WIDTH*MAP_SIZE/1500,(BOTTOM-TOP)*MAP_SIZE/1500);
        gg.dispose();
    }
}
