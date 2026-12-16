package GamePackage;

import java.awt.*;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.Landscape.TILE;

class Workshop {
    static void structure(Graphics2D g,GameEntity e,int tick)
    {
        int x=e.x*TILE,y=e.y*TILE,w=e.width()*TILE,h=e.height()*TILE;
        int cx=x+w/2,cy=y+h/2;
        int phase=(tick/12+e.id)%4;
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
            box(g,INK,x,y-14,w,10);
            box(g,GOLD,x+1,y-13,(w-2)*(Sites.TIME-e.building)/Sites.TIME,8);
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
        else if(e.origin==Lamp) PixelArt.torch(g,cx,cy,tick,1);
        else {
            int height=e.origin==Tower ? 115:e.origin==Shrine ? 94:62;
            Landscape.tower(g,cx,cy+36,Math.min(w-22,100),height);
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
            int dx=Map.dx[6-2*e.rotation],dy=Map.dy[6-2*e.rotation];
            box(g,INK,u-39*dx-13,v-39*dy-12,26,24);
            diamond(g,GOLD,u-39*dx,v-39*dy,6);
        }
        if(e.HitPoints<e.origin.HitPointsMax/2) torch(g,cx-20,cy,tick,1.3);
    }

    static void draw(Graphics2D g,Mission m)
    {
        Logistics l=m.logistics;
        if(l.freeRelic() && m.world.layer==l.depth && m.map().visible(0,l.relicX,l.relicY))
            crystal(g,l.relicX*TILE+30,l.relicY*TILE+22);
        if(l.altar!=null && m.world.visible(l.altar)) crystal(g,l.altar.centerX()*30,l.altar.centerY()*30-143);
        if(m.world.layer==0)
            for(Sites.Deposit d:m.sites.deposits)
                if((d.known&1)!=0 && d.gold>0 && m.GameMap.objects[0][m.GameMap.index(d.x,d.y)]==0)
                {
                    int x=d.x*60+60,y=d.y*60+60;
                    light(g,0x88ffb529,x,y,60);
                    for(int i=-2;i<=2;i++) diamond(g,i%2==0 ? GOLD:BRASS,x+i*13,y+i*i*3,11);
                }
        for(Player pl:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity e:pl.PlayerEntity)
                if(!e.mobile() && e!=m.keep && e!=m.camp && m.world.visible(e) &&
                        g.hitClip(e.x*TILE-50,e.y*TILE-150,400,400))
                    structure(g,e,m.tick);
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
        int x=p.x/TILE,y=p.y/TILE;
        Sites.Plan plan=m.sites.plan(m.sites.worker(),game.placing,x,y,game.angle);
        for(int i=-5;i<=6;i++)
        {
            line(g,0x66ffdfa2,1,(x+i)*TILE,(y-5)*TILE,(x+i)*TILE,(y+6)*TILE);
            line(g,0x66ffdfa2,1,(x-5)*TILE,(y+i)*TILE,(x+6)*TILE,(y+i)*TILE);
        }
        int u=plan.x()*TILE,v=plan.y()*TILE,w=plan.w()*TILE,h=plan.h()*TILE;
        boolean ok=plan.error().isEmpty();
        box(g,ok ? 0x772ec771:0x88d43d33,u,v,w,h);
        frame(g,ok ? GREEN:RED,u,v,w,h);
        int a=plan.u()*TILE+30,b=plan.v()*TILE+30;
        int dx=Map.dx[6-plan.angle()*2],dy=Map.dy[6-plan.angle()*2];
        diamond(g,GOLD,a,b,13);
        line(g,GOLD,3,a,b,a+dx*60,b+dy*60);
        text(g,ok ? plan.slope() ? "Цоколь на склоне":"Свободно":plan.error(),u+w/2,v-12,18,PAPER,true,false);
    }
}
