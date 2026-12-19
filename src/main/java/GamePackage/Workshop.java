package GamePackage;

import java.awt.*;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.Landscape.TILE;

class Workshop {
    static void structure(Graphics2D g,GameEntity e,int tick) {
        structure(g,e,tick,null);
    }

    static void structure(Graphics2D g,GameEntity e,int tick,Camera camera)
    {
        structure(g,e,tick,camera,SideColors.PLAYERS);
    }

    static void structure(Graphics2D g, GameEntity e, int tick, Camera camera, SideColors colors) {
        if (e.origin == Keep && Kingdom.human(e) && e.building == 0) {
            Kingdom.house(g,e,tick,camera,colors);
            return;
        }
        int width = camera == null ? e.width()*TILE : camera.width(e);
        int height = camera == null ? e.height()*TILE : camera.height(e);
        BuildingDamage.render(g,e,e.centerX()*30,e.centerY()*30,width,height,tick,
                layer -> paintStructure(layer,e,tick,camera,colors));
    }

    private static void paintStructure(Graphics2D g, GameEntity e, int tick, Camera camera, SideColors colors) {
        int cx=e.centerX()*30,cy=e.centerY()*30;
        int w=camera==null ? e.width()*TILE:camera.width(e),h=camera==null ? e.height()*TILE:camera.height(e);
        int x=cx-w/2,y=cy-h/2,angle=camera==null ? e.rotation:camera.orientation(e);
        if(e.origin==Camp || e.origin==Keep && !Kingdom.human(e))
        {
            TeamLivery livery=colors.inWorld(e.location.world.m,e.owner);
            Landscape.building(g,e,livery);
            if(tick>0) Landscape.flag(g,cx,cy-161,livery.paint(0x567fc7),tick,livery!=TeamLivery.NEUTRAL);
            return;
        }
        int phase=(tick/12+e.id)%4;
        if(Kingdom.human(e) && e.origin!=Lamp && e.building==0)
        {
            Kingdom.house(g,e,tick,camera,colors);
            return;
        }
        oval(g,0x82151222,cx+10,cy+18,w*.56,h*.47);
        if(e.plinth) blocks(g,x,y+h-25,w,25,11,0x79594b);
        if(e.building>0)
        {
            blocks(g,x+3,y+3,w-6,h-6,18,0x5a4540);
            for(int j=10;j<w;j+=30)
            {
                line(g,0xc1894f,5,x+j,y,x+j,y+h-10);
                line(g,0x432924,2,x+j+3,y,x+j+3,y+h-10);
            }
            if(Kingdom.human(e))
            {
                int done=4*(e.origin.buildTime()-e.building)/e.origin.buildTime();
                if(done>0) blocks(g,x+8,y+h-25-done*14,w-16,16+done*14,11,0x8b6a58);
                for(int j=0;j<w-15;j+=32)
                {
                    line(g,0xe29b50,4,x+j+8,y+h-10,x+j+8,y-18-done*7);
                    line(g,Kingdom.BEAM,6,x+j+6,y-16,x+j+32,y+h-12);
                }
                line(g,Kingdom.EDGE,5,x,y-15,x+w,y-15);
                if(done>=2) {
                    line(g,Kingdom.BEAM,7,x+7,y-14,cx,y-54);
                    line(g,Kingdom.BEAM,7,cx,y-54,x+w-7,y-14);
                }
                if(done==3) Kingdom.roof(g,cx,y-13,w-8,43,0x653f33);
            }
            box(g,INK,x,y-14,w,10);
            box(g,GOLD,x+1,y-13,(w-2)*(e.origin.buildTime()-e.building)/e.origin.buildTime(),8);
        }
        else if(e.origin==Shaft)
        {
            Landscape.icon(g,e);
            line(g,0x643a28,6,cx-44,cy-40,cx+44,cy-40);
            line(g,GOLD,2,cx,cy-40,cx,cy-28+phase*10);
            box(g,BRASS,cx-8,cy-28+phase*10,16,12);
        }
        else if(e.origin.building==Building.FOOD)
        {
            int side=e.location.world.m.battle.side(e);
            if(side==1)
            {
                box(g,0x343b1e,x+6,y+6,w-12,h-12);
                for(int i=0;i<3;i++)
                {
                    int u=x+(2*i+1)*w/6;
                    line(g,0x662d20,9,u,cy+32,u,cy-15);
                    oval(g,0x193720,u,cy-16,32,31);
                    oval(g,0x558041,u-6,cy-21,24,21);
                    for(int j=0;j<phase*4;j++) diamond(g,phase==1 ? PAPER:0xef5034,
                            u-18+j*17%36,cy-32+j*13%34,4);
                }
                line(g,BRASS,6,cx-18,cy+40,cx,cy+16);line(g,BRASS,6,cx,cy+16,cx+18,cy+40);
            }
            else if(side==2)
            {
                box(g,0x703421,x+4,y+6,w-8,h-12);
                for(int i=8;i<w-8;i+=12) for(int j:new int[]{y+12,y+h-14})
                    box(g,BRASS,x+i,j-14,6,25);
                poly(g,0xae4c21,x+6,y+47,cx,y-30,x+w-6,y+47);
                for(int i=0;i<5;i++)
                {
                    int u=x+18+((i*33+phase*13)%(w-38)),v=cy+12+i%2*20;
                    oval(g,0x311e26,u,v+3,14,9);
                    oval(g,0xdd8a67,u,v,13,8);
                    oval(g,0xffac89,u+11,v,6,5);
                    box(g,INK,u+10,v-2,2,2);
                }
            }
            else {
                box(g,0x5f3226,x+6,y+6,w-12,h-12);
                for(int j=14;j<h-9;j+=12)
                {
                    line(g,0x332021,5,x+10,y+j,x+w-12,y+j);
                    for(int i=14;i<w-10;i+=8)
                    {
                        if(phase==0 || phase==3 && i<w/2) continue;
                        line(g,phase==1 ? 0x87a845:GOLD,3,x+i,y+j,x+i+2,y+j-8);
                    }
                }
                Landscape.tower(g,cx,cy+16,48,40);
                for(int i=0;i<phase;i++) box(g,0xe1a044,cx+32+10*i,cy,8,18);
            }
        }
        else if(e.origin==Lamp)
        {
            if(e.location.world.m.battle.side(e)==1)
            {
                light(g,0xafffe065,cx,cy,85);
                diamond(g,BRASS,cx,cy,15);diamond(g,GOLD,cx,cy,11);diamond(g,PAPER,cx,cy,6);
            }
            else {
                torch(g,cx,cy,tick,1);
            }
        }
        else {
            int height=e.origin==Tower ? 115:e.origin==Shrine ? 94:62;
            int side=e.location.world.m.battle.side(e);
            if(side==1)
            {
                Landscape.iconTree(g,cx,cy+41,height+65);
                for(int sign:new int[]{-1,1})
                {
                    line(g,0x5f3522,14,cx+sign*38,cy+35,cx,cy-height);
                    line(g,0x93bf64,4,cx+sign*38,cy+35,cx,cy-height);
                    diamond(g,GOLD,cx+sign*24,cy-41+phase,7);
                }
            }
            else if(side==2)
            {
                for(int d:new int[]{-1,1}) line(g,BRASS,9,cx+d*42,cy+15,cx-d*18,cy-height-21);
                poly(g,0xaa4324,x+5,cy+23,cx,cy-height,x+w-5,cy+23);
                poly(g,0xea8043,x+15,cy+13,cx,cy-height,cx-16,cy+13);
                poly(g,INK,cx-16,cy+23,cx,cy-height/2,cx+16,cy+23);
                line(g,GOLD,4,x+13,cy+5,x+w-13,cy+5);
            }
            else Landscape.tower(g,cx,cy+36,Math.min(w-22,100),height);
            if(e.origin==Shrine)
            {
                for(int s:new int[]{-1,1})
                {
                    blocks(g,cx+s*76-11,cy-62,22,121,14,0x9b7856);
                    torch(g,cx+s*76,cy-63,tick,1);
                }
                diamond(g,GOLD,cx,cy-132,13);
            }
            if(e.origin==Shop)
            {
                box(g,0x392020,cx+43,cy-10,32,28);
                line(g,0xc39761,4,cx+60,cy,cx+46,cy-20+phase*5);
                light(g,0xaff78524,cx+50,cy-5,35);
            }
        }
        if(e.origin!=Lamp)
        {
            int u=e.doorX()*TILE+30,v=e.doorY()*TILE+30;
            if(camera!=null) {
                Point door=camera.local(u,v),center=camera.local(cx,cy);
                u=cx+door.x-center.x;
                v=cy+door.y-center.y;
            }
            int dx=Map.dx[6-2*angle],dy=Map.dy[6-2*angle];
            for(int j=0;j<5;j++)
            {
                int a=u-dx*(31-j*5),b=v-dy*(31-j*5);
                line(g,shade(0xb5906b,-j*11),4,a-dy*12,b-dx*12,a+dy*12,b+dx*12);
            }
            box(g,INK,u-39*dx-13,v-39*dy-12,26,24);
            diamond(g,GOLD,u-39*dx,v-39*dy,6);
        }
    }

    static void draw(Graphics2D g,Mission m)
    {
        Logistics l=m.logistics;
        if(l.freeRelic() && m.world.layer==l.depth && m.map().visible(0,l.relicX,l.relicY))
            crystal(g,l.relicX*TILE+30,l.relicY*TILE+22);

        if(m.world.layer==0)
            for(Sites.Deposit d:m.sites.deposits)
                if((d.known&1)!=0 && d.gold>0 && m.GameMap.objects[0][m.GameMap.index(d.x,d.y)]==0)
                {
                    int x=d.x*60+60,y=d.y*60+60;
                    light(g,0x88ffb529,x,y,60);
                    for(int i=-2;i<=2;i++) diamond(g,i%2==0 ? GOLD:BRASS,x+i*13,y+i*i*3,11);
                }
    }

    static void rituals(Graphics2D g,Mission m,Camera camera)
    {
        Logistics l=m.logistics;
        if(l.altar!=null && m.world.visible(l.altar))
        {
            int x=l.altar.centerX()*30,y=l.altar.centerY()*30;
            Graphics2D upright=camera.upright(g,x,y);
            ritual(upright,l.altar,x,y,1);
            upright.dispose();
        }
        var w=l.carrier;
        if(w!=null && m.world.visible(w) && w.workTime>0 && w.order!=null &&
                w.order.command()==Mission.Command.INSTALL && w.order.target()!=null && m.world.visible(w.order.target()))
        {
            double progress=1-w.workTime/(double)m.rules.get(Scenario.Key.INSTALL);
            var altar=w.order.target();
            int x=altar.centerX()*30,y=altar.centerY()*30;
            Point center=camera.local(x,y),p=camera.local(View.x(w),View.groundY(w));
            Graphics2D upright=camera.upright(g,x,y);
            ritual(upright,altar,x+p.x-center.x-27,y+p.y-center.y-9-View.rise(w),progress);
            upright.dispose();
        }
    }

    static void ritual(Graphics2D g,GameEntity altar,int startX,int startY,double progress)
    {
        int cx=altar.centerX()*30,cy=altar.centerY()*30;
        int side=altar.location.world.m.battle.side(altar);
        double lift=Math.min(1,progress/.78);
        lift*=lift*(3-2*lift);
        int x=(int)Math.round(startX+(cx-startX)*lift);
        int y=(int)Math.round(startY+(cy-143-startY)*lift);
        for(int s:new int[]{-1,1})
        {
            if(side==0)
            {
                if(progress<1)
                {
                    int arm=cx+s*56;
                    line(g,INK,7,arm,cy-45,arm,cy-165);
                    line(g,BRASS,4,arm,cy-165,x+s*10,y+6);
                    line(g,GOLD,2,arm,cy-165,arm,cy-50);
                    diamond(g,GOLD,arm,cy-165,6);
                    int wheel=cy-55;
                    for(int i=0;i<4;i++)
                    {
                        double a=progress*15+i*Math.PI/2;
                        line(g,BRASS,4,arm,wheel,arm+(int)(11*Math.cos(a)),wheel+(int)(11*Math.sin(a)));
                    }
                }
                if(progress>.78)
                {
                    int lit=(int)((progress-.78)*7*5);
                    for(int i=0;i<Math.min(7,lit);i++)
                        diamond(g,i==lit-1 ? PAPER:GOLD,cx+s*(10+i*11),cy-128+i*13,5);
                }
            }
            else if(side==1)
            {
                int px=cx+s*52,py=cy+30;
                for(int i=1;i<=12;i++)
                {
                    double a=i/12.;
                    int u=(int)((1-a)*(cx+s*52)+a*(x+s*11)+s*8*Math.sin(a*10+lift*6));
                    int v=(int)((1-a)*(cy+30)+a*(y+7));
                    line(g,0x493423,9,px,py,u,v);
                    line(g,0x8fad47,4,px,py,u,v);
                    if(i%3==0) diamond(g,progress>.8 ? GOLD:GREEN,u+s*5,v,5);
                    px=u;py=v;
                }
            }
            else {
                line(g,INK,11,cx+s*31,cy-45,cx+s*23,cy-170);
                line(g,BRASS,5,cx+s*31,cy-45,cx+s*23,cy-170);
                if(progress<.78) line(g,0xffac63,3,cx+s*23,cy-170,x+s*9,y);
                else {
                    int stretch=(int)(Math.min(1,(progress-.78)*8)*18);
                    line(g,0xbd5f33,6,cx+s*23,cy-155,x+s*(23-stretch),y+9);
                    for(int i=0;i<3;i++)
                        diamond(g,progress>.86+i*.04 ? GOLD:INK,cx+s*29,cy-115+i*19,5);
                }
            }
        }
        if(progress>.78) light(g,0x70ffca60,cx,cy-143,56);
        crystal(g,x,y);
        if(progress<1)
        {
            int left=cx-60,top=cy-185;
            box(g,INK,left-3,top-3,126,14);
            box(g,0x44333b,left,top,120,8);
            box(g,GOLD,left,top,(int)(120*progress),8);
            text(g,"Подъём тесирита",cx,top-8,15,PAPER,true,true);
        }
    }

    static void memory(Graphics2D g,Mission m)
    {
        if(m.world.layer!=0) return;
        for(var d:m.sites.deposits)
            if((d.known&1)!=0 && !m.map().visible(0,d.x,d.y) && m.map().remembered(m.map().index(d.x,d.y))==null)
                diamond(g,0xb0924e,d.x*60+60,d.y*60+60,11);
    }

    static void crystal(Graphics2D g,int x,int y)
    {
        light(g,0xb25591ff,x,y,65);
        diamond(g,0x151433,x,y,22);
        diamond(g,0x5479fa,x,y,19);
        poly(g,0xbdeeff,x-16,y,x,y-18,x+2,y-2,x,y+12);
        diamond(g,PAPER,x-5,y-6,5);
    }

    static void preview(Graphics2D g,Game game,Point p)
    {
        Mission m=game.mission;
        int x=Math.floorDiv(p.x,TILE),y=Math.floorDiv(p.y,TILE);
        if(!m.GameMap.inside(x,y)) return;
        Sites.Plan plan=m.sites.plan(m.sites.worker(),game.placing,x,y,game.angle);
        for(int i=-5;i<=6;i++)
        {
            line(g,0x66ffdfa2,1,(x+i)*TILE,(y-5)*TILE,(x+i)*TILE,(y+6)*TILE);
            line(g,0x66ffdfa2,1,(x-5)*TILE,(y+i)*TILE,(x+6)*TILE,(y+i)*TILE);
        }
        int u=plan.x()*TILE,v=plan.y()*TILE,w=plan.w()*TILE,h=plan.h()*TILE;
        boolean ok=plan.error().isEmpty();
        box(g,ok ? 0x772ec771:0x88d43d33,u,v,w,h);
        GameEntity shape=new GameEntity(game.placing,m.GameMap,m.TheHuman,plan.x(),plan.y(),game.angle,true);
        Camera camera=new Camera(m);
        Graphics2D ghost=camera.upright(g,shape.centerX()*30,shape.centerY()*30);
        ghost.setComposite(AlphaComposite.SrcOver.derive(.56f));
        shape.plinth=plan.slope();
        structure(ghost,shape,m.tick,camera,game.sideColors);
        ghost.dispose();
        for(int i=plan.x();i<plan.x()+plan.w();i++) for(int j=plan.y();j<plan.y()+plan.h();j++)
        {
            boolean known=m.GameMap.visible(0,i,j);
            boolean busy=known && (!m.GameMap.free(i,j) || m.world.gateAt(i,j)!=null ||
                    m.GameMap.floor[i][j]==Map.STEEP || m.GameMap.floor[i][j]==Map.FORD ||
                    game.placing!=Shaft && m.sites.deposit(i,j,0)!=null);
            if(busy || !known)
            {
                box(g,busy ? 0xaab52625:0x88080810,i*TILE,j*TILE,TILE,TILE);
                line(g,busy ? RED:MUTE,3,i*TILE+9,j*TILE+9,i*TILE+51,j*TILE+51);
                line(g,busy ? RED:MUTE,3,i*TILE+51,j*TILE+9,i*TILE+9,j*TILE+51);
            }
        }
        frame(g,ok ? GREEN:RED,u,v,w,h);
        int a=plan.u()*TILE+30,b=plan.v()*TILE+30;
        int dx=Map.dx[6-plan.angle()*2],dy=Map.dy[6-plan.angle()*2];
        diamond(g,GOLD,a,b,13);
        line(g,GOLD,3,a,b,a+dx*60,b+dy*60);
        for(int sign:new int[]{1,-1})
            line(g,GOLD,4,a+dx*60,b+dy*60,a+dx*43+dy*12*sign,b+dy*43+dx*12*sign);
        frame(g,GOLD,a-27,b-27,54,54);
        text(g,ok ? plan.slope() ? "Цоколь на склоне":"Свободно":plan.error(),u+w/2,v-12,18,PAPER,true,false);
    }
}
