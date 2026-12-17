package GamePackage;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

// All numbers come from the active entity, including in a mixed selection.
final class StatusPanel {
    enum Icon { POISON,DARK,SUN,LIT,EYE,FLAME,LOAD,SHIELD,ROOT,STORM }
    record Badge(Icon icon,String text,int color) {}

    static String source(Mission m,int id)
    {
        for(Player pl:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity e:pl.PlayerEntity)
                if(e.id==id && (e.owner==m.TheHuman || m.world.seen(0,e))) return Trials.name(e.origin,m.battle.side(e));
        return "источник вне обзора";
    }

    static List<Badge> badges(Mission m,GameEntity e)
    {
        var list=new ArrayList<Badge>();
        switch(m.battle.light(e)) {
            case DARK -> list.add(new Badge(Icon.DARK,"В темноте",0xa09fee));
            case SUN -> list.add(new Badge(Icon.SUN,"Под ярким солнцем",GOLD));
            case LIT -> list.add(new Badge(Icon.LIT,"Освещено",0xffffa7));
        }
        if(e.poisonUntil>m.tick) list.add(new Badge(Icon.POISON,"Яд · "+Mission.seconds(e.poisonUntil-m.tick)+" с",0x9fc66a));
        if(m.battle.side(e)==2) list.add(new Badge(Icon.EYE,"Ночное зрение",GREEN));
        if(e.torch) list.add(new Badge(Icon.FLAME,m.battle.side(e)==1 ? "Несёт солнцесвет":
                e.origin==Guard ? "Несёт факел · щит и прикрытие сняты":"Несёт факел",0xff9a47));
        if(m.logistics.carrier==e || e.cargo()!=null) list.add(new Badge(Icon.LOAD,cargo(m,e),0x8dbdff));
        for(int i=0;i<3;i++)
        {
            int end=i==0 ? e.protectedUntil:i==1 ? e.rootUntil:e.slowUntil;
            if(end<=m.tick) continue;
            String name=switch(i) {
                case 0 -> "Под защитой · приходит ⅔ урона";
                case 1 -> "Опутан · движение закрыто, атака доступна";
                default -> "Строй нарушен · шаг дольше на 5 тактов";
            };
            list.add(new Badge(i==0 ? Icon.SHIELD:i==1 ? Icon.ROOT:Icon.STORM,
                    name+" · "+source(m,e.sourceIds[i])+" · "+Mission.seconds(end-m.tick)+" с",i==0 ? GREEN:i==1 ? 0xb4dc59:0x9ac4ff));
        }
        return list;
    }

    static String cargo(Mission m,GameEntity e)
    {
        String load=e==m.logistics.carrier ? "Тесирит · 1 / 1":
                (e.cargo()==null ? "Груз 0":(e.cargo() instanceof GoldPicker ? "Золото ":"Дерево ")+e.cargo().amount)
                        +" / "+m.rules.load(e.transport);
        return Rules.transport[e.transport]+"  ·  "+load;
    }

    static String stats(Mission m,GameEntity e)
    {
        int base=m.rules.get(Scenario.Key.ACCURACY);
        int hit=m.battle.accuracy(e);
        int sight=m.battle.vision(e,e.location.depth==1 ? 5:e.origin.air ? 10:7);
        if(e.location.depth==0) sight+=e.location.altitude[e.x][e.y];
        String targets=e.origin.weapon==Weapon.BOTH ? "земля и воздух":e.origin.weapon==Weapon.NONE ? "нет атак":"земля";
        String stats=e.worker() ? cargo(m,e):"Урон "+e.origin.minDamage()+"–"+e.origin.maxDamage()+
                "  ·  броня "+m.battle.armor(e)+"  ·  "+hit+"% = "+base+"%"+(hit==base ? " баз.":" баз. − "+(base-hit)+" п. п. ("+
                (m.battle.side(e)==2 ? "солнце":"темнота")+")")+"  ·  "+targets+" до "+e.origin.range+" кл.  ·  "+e.origin.interval()/20.0+" с";
        return stats+"  ·  обзор "+sight+"  ·  "+String.format(java.util.Locale.ROOT,"%.1f",20.0/Math.max(1,
                (e.origin.ticksToMove+(e.slowUntil>m.tick ? 5:0))*m.rules.delay(e.transport)/100.))+" кл/с";
    }

    static String draw(Graphics2D g,Mission m,GameEntity e,Point mouse)
    {
        if(e==null || !e.mobile()) return "";
        String hint=mouse.x>=0 && mouse.x<400 && mouse.y>Game.BOTTOM ? stats(m,e):"";
        int x=24;
        for(var b:badges(m,e))
        {
            box(g,0xec17101c,x,980,26,27);
            frame(g,BRASS,x,980,26,27);
            int u=x+13,v=993,c=b.color;
            switch(b.icon) {
                case POISON -> { diamond(g,c,u,v,8);oval(g,INK,u,v,4,4);box(g,c,u-3,v+4,6,5); }
                case DARK -> { oval(g,c,u,v,8,8);oval(g,INK,u+4,v-4,7,7); }
                case SUN -> {
                    oval(g,c,u,v,5,5);
                    for(int i=0;i<8;i++) diamond(g,c,u+9*Map.dx[i],v+9*Map.dy[i],1.6);
                }
                case LIT -> { diamond(g,c,u,v,9);diamond(g,PAPER,u,v,4); }
                case EYE -> { oval(g,c,u,v,10,5);oval(g,INK,u,v,3,5); }
                case FLAME -> { line(g,BRASS,3,u,v+9,u+1,v);poly(g,c,u-6,v-2,u+2,v-10,u+6,v-2,u,v+3); }
                case LOAD -> { box(g,c,u-8,v-5,16,12);line(g,INK,2,u-8,v,u+8,v); }
                case SHIELD -> { poly(g,c,u-8,v-7,u+8,v-7,u+7,v+4,u,v+10,u-7,v+4);line(g,INK,2,u,v-5,u,v+5); }
                case ROOT -> {
                    for(int i=-1;i<=1;i++) {line(g,c,2,u,v+9,u+i*7,v);line(g,c,2,u+i*7,v,u+i*8,v-8);}
                }
                case STORM -> poly(g,c,u+2,v-10,u-7,v+1,u,v+1,u-2,v+10,u+8,v-2,u+2,v-2);
            }
            if(mouse.x>=x && mouse.x<x+27 && mouse.y>=980 && mouse.y<=1007) hint=b.text;
            x+=29;
        }
        return hint;
    }

    static void warning(Graphics2D g,Mission m)
    {
        for(var r:m.battle.roots) if(r.depth()==m.world.layer)
            for(int i=-r.length();i<=r.length();i++)
            {
                int x=r.x()+(r.vertical()?0:i),y=r.y()+(r.vertical()?i:0);
                if(!m.map().visible(0,x,y) || m.map().wall(x,y) || !m.map().line(r.x(),r.y(),x,y)) continue;
                for(int j=0;j<6;j++)
                {
                    int u=x*60+5+j*10,v=y*60+36+(j%2)*6;
                    line(g,0x513a20,6,u,v,u+4,v-26);
                    diamond(g,0x9db547,u+4,v-26,6);
                }
            }
        for(var pl:new Player[]{m.TheHuman,m.enemy}) for(var e:pl.PlayerEntity)
            if(e.aimX>=0 && m.world.visible(e) && m.map().visible(0,e.aimX,e.aimY))
            {
                int x=e.aimX*60+30,y=e.aimY*60+30;
                int side=m.battle.side(e);
                int tint=side==2 ? 0xff8458:side==1 ? GREEN:0x84cdff;
                int range=side==1 ? (e.origin==Warden ? 3:1):Battle.radius(side);
                boolean vertical=Math.abs(e.x-e.aimX)>=Math.abs(e.y-e.aimY);
                for(int dx=-range;dx<=range;dx++) for(int dy=-range;dy<=range;dy++)
                {
                    if(side==1 ? (vertical ? dx:dy)!=0:Math.round(Math.hypot(dx,dy))>range) continue;
                    int u=e.aimX+dx,v=e.aimY+dy;
                    if(!m.map().visible(0,u,v) || m.map().wall(u,v) ||
                            !m.map().line(e.aimX,e.aimY,u,v) || side!=1 && !m.map().line(e.x,e.y,u,v)) continue;
                    box(g,0x36000000|tint,u*60+2,v*60+2,56,56);
                    frame(g,0x99000000|tint,u*60+2,v*60+2,56,56);
                }
                g.setStroke(new BasicStroke(3));
                g.setColor(color(tint));
                g.drawArc(x-24,y-24,48,48,90,720*(e.duration-e.cadre)/e.duration);
                String name=side==2 ? "Буря":side==1 ? "Корни":"Защита";
                Graphics2D label=new Camera(m).upright(g,x,y);
                text(label,name+" • "+((e.cadre-e.duration/2+1)/2)/10.0+" с",x,y-32,16,PAPER,true,true);
                label.dispose();
            }
    }
}
