package GamePackage;

import static GamePackage.GamePrototype.*;

class Battle {
    final Mission m;
    int rng=0x491d3865,rolls,speed=1;
    enum Lighting { DARK, LIT, SUN }
    Battle(Mission m) { this.m=m; }

    int phase()
    {
        int n=m.rules.time(m.tick);
        for(int i=0;i<4;i++) if((n-=m.rules.phase(i))<0) return i;
        return 0;
    }

    int left()
    {
        int n=m.rules.time(m.tick);
        for(int i=0;i<4;i++) if((n-=m.rules.phase(i))<0) return -n;
        return 0;
    }

    double daylight()
    {
        return switch(phase()) { case 0 -> 1;case 1 -> left()/(double)m.rules.phase(phase());case 2 -> 0;default -> 1-left()/(double)m.rules.phase(phase()); };
    }

    int side(GameEntity e)
    {
        if(e.owner==m.enemy) return m.rival;
        return e.origin==Scout ? 1:m.faction;
    }

    boolean lamp(GameEntity e) { return e.torch || e.origin==Lamp || e.origin==Keep; }

    boolean shade(Map map,int x,int y)
    {
        if(map.depth!=0) return true;
        for(int d=1;d<=3;d++)
        {
            int u=x-d,v=y-d;
            if(!map.inside(u,v)) break;
            if(map.altitude[u][v]>=map.altitude[x][y]+d) return true;
            GameEntity obstacle=map.GroundLevel[u][v];
            if(obstacle!=null && !obstacle.mobile() && obstacle.origin!=Lamp &&
                    obstacle.building==0 && (d==1 || obstacle.origin==Tower || obstacle.origin==Pine && d==2))
                return true;
        }
        return false;
    }

    Lighting light(GameEntity e)
    {
        if(e.location.depth==0 && phase()!=2)
        {
            if(phase()!=0 || shade(e.location,e.x,e.y)) return Lighting.LIT;
            return Lighting.SUN;
        }
        for(Player pl:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity l:pl.PlayerEntity)
                if(lamp(l) && l.location==e.location && e.distanceTo(l)<=(l.origin==Lamp ? 4:3) &&
                        e.location.line(l.x,l.y,e.x,e.y)) return Lighting.LIT;
        return Lighting.DARK;
    }

    int vision(GameEntity e,int r)
    {
        if(side(e)==2) return r;
        if(e.location.depth==1) return side(e)==0 && light(e)==Lighting.DARK ? r-1:r;
        if(phase()==2 && light(e)==Lighting.LIT) return r;
        return (int)Math.round(r*(.85+.15*daylight()));
    }

    int accuracy(GameEntity e)
    {
        Lighting light=light(e);
        int penalty=side(e)==2 && light==Lighting.SUN ? m.rules.get(Scenario.Key.SUN):
                side(e)==0 && light==Lighting.DARK ? m.rules.get(Scenario.Key.DARK):0;
        return Math.max(m.rules.get(Scenario.Key.FLOOR),m.rules.get(Scenario.Key.ACCURACY)-penalty);
    }

    String reason(GameEntity e)
    {
        int delta=m.rules.get(Scenario.Key.ACCURACY)-accuracy(e);
        if(delta>0) return (side(e)==2 ? "Солнце":"Темнота")+" −"+delta+" п. п.";
        if(e.torch) return "Несёт свет";
        if(side(e)==2) return "Ночное зрение";
        return light(e)==Lighting.SUN ? "Яркое солнце":light(e)==Lighting.DARK ? "Темнота":"Освещено";
    }

    int armor(GameEntity e)
    {
        if(e.origin==Keep && m.technology.humans(e.owner)) return 2+e.hallTier();
        int value=e.origin==Shield ? 4:e.origin==Crossbow || e.origin==Trebuchet ? 1:e.origin==Yard ? 3:e.origin==Captain ? 3:e.origin==Guard && !e.torch ? 2:e.origin==Militia ? 1:0;
        int cover = 0;
        if (e.mobile() && !e.origin.air) {
            for (GameEntity t : e.owner.PlayerEntity) {
                if (t == e || t.location != e.location || t.torch || !t.alive() || e.distanceTo(t) != 1) continue;
                if (t.origin == Shield) return value + 2;
                if (t.origin == Guard) cover = 1;
            }
        }
        return value + cover;
    }

    int roll(int n)
    {
        rolls++;
        rng^=rng<<13; rng^=rng>>>17; rng^=rng<<5;
        return Integer.remainderUnsigned(rng,n);
    }

    int strike(GameEntity e,GameEntity t)
    {
        if(roll(100)>=accuracy(e)) return 0;
        int damage=e.origin.minDamage()+roll(e.origin.maxDamage()-e.origin.minDamage()+1);
        if(side(e)==2 && e.origin==Guard && (!t.mobile() || e.location.depth==1)) damage+=m.rules.get(Scenario.Key.GUARD_BONUS);
        if (e.origin == Trebuchet && !t.mobile()) damage = damage * 8 / 5;
        int dealt=Math.max(1,damage-armor(t));
        if(t.protectedUntil>m.tick) dealt=Math.max(1,dealt*2/3);
        t.inflictDamage(dealt);
        if(t.owner==m.TheHuman)
        {
            m.world.lastX=t.x;m.world.lastY=t.y;m.world.lastLayer=t.location.depth;
        }
        return dealt;
    }

    boolean mayLight(GameEntity e)
    {
        if(e==null || !e.mobile() || e.owner!=m.TheHuman) return false;
        return side(e)==0 ? e.origin==Guard || e.origin==Captain || e.origin==Archer:
                side(e)==1 && (e.origin==Flyer || e.origin==Archer || e.origin==Scout);
    }

    void torch()
    {
        GameEntity e=m.active();
        if(!mayLight(e)) { m.say("Нужен пехотинец или разведчик велиров.",3);return; }
        if (!e.torch && !m.hasKeep()) {
            m.say("Застава разрушена.",3);
            return;
        }
        if(!e.torch && e.distanceTo(m.keep)>3) {m.say("Свет можно взять у заставы.",3);return;}
        e.torch=!e.torch;
        m.say(!e.torch ? "Свет погашен.":side(e)==1 ? "Солнцесвет поднят.":
                e.origin==Guard ? "Свет поднят. Щит стража убран.":"Факел зажжён.",2);
    }

    record Roots(int x,int y,int depth,boolean vertical,int length,int end,int source,int owner) {
        boolean covers(int u,int v)
        {
            return vertical ? u==x && Math.abs(y-v)<=length:v==y && Math.abs(x-u)<=length;
        }
    }

    final java.util.List<Roots> roots=new java.util.ArrayList<>();

    void power()
    {
        GameEntity e=m.active();
        if(e!=null) prepare(e,e.x,e.y);
    }

    void prepare(GameEntity caster,int x,int y)
    {
        if(caster==null || caster.cooldown>0 || caster.origin!=Warden &&
                !(caster.origin==Priest && side(caster)==1)) return;
        int team=caster.owner==m.TheHuman ? 0:1;
        if(!caster.location.visible(team,x,y) || caster.distanceFrom(x,y)>4 ||
                !caster.location.line(caster.x,caster.y,x,y) || caster.location.wall(x,y))
        { if(team==0) m.say("Выберите видимую точку в радиусе четырёх клеток.",3);return; }
        if(caster.motion==GameEntity.Motion.WALK)
        { if(team==0) m.say("Дождитесь окончания шага.",2);return; }
        caster.stop();
        caster.aimX=x;caster.aimY=y;
        caster.cooldown=GameEntity.HEAL_TIME;
        caster.start(GameEntity.Motion.HEAL,side(caster)==2 ? 60:32);
    }

    // Only the longest remaining duration of a given strength survives.
    // A weak repeat cannot overwrite a stronger source.
    void affect(GameEntity e,int kind,int until,int id,int strength)
    {
        int now=switch(kind) {case 0 -> e.protectedUntil; case 1 -> e.rootUntil;default -> e.slowUntil;};
        if(now>m.tick && (e.strength[kind]>strength || e.strength[kind]==strength && now>=until)) return;
        e.strength[kind]=strength;
        e.sourceIds[kind]=id;
        switch(kind) { case 0 -> e.protectedUntil=until; case 1 -> e.rootUntil=until; default -> e.slowUntil=until; }
    }

    static int radius(int side) { return side==2 ? 3:4; }

    void applyPower(GameEntity caster)
    {
        int faction=side(caster),team=caster.owner==m.TheHuman ? 0:1;
        int x=caster.aimX<0 ? caster.x:caster.aimX,y=caster.aimY<0 ? caster.y:caster.aimY;
        caster.aimX=caster.aimY=-1;
        if(faction==1)
        {
            boolean elite=caster.origin==Warden;
            roots.add(new Roots(x,y,caster.location.depth,Math.abs(caster.x-x)>=Math.abs(caster.y-y),
                    elite ? 3:1,m.tick+(elite ? 100:50),caster.id,team));
            bind();
            return;
        }
        Player affected=faction==0 ? caster.owner:team==0 ? m.enemy:m.TheHuman;
        for(GameEntity e:affected.PlayerEntity)
            if(e.mobile() && e.location==caster.location && e.distanceFrom(x,y)<=radius(faction) &&
                    caster.location.line(x,y,e.x,e.y) && caster.location.line(caster.x,caster.y,e.x,e.y) &&
                    (e.owner==caster.owner || caster.location.visible(team,e.x,e.y)))
            {
                if(faction==0) affect(e,0,m.tick+110,caster.id,1);
                else {
                    affect(e,2,m.tick+110,caster.id,1);
                    int direction=(-GameEntity.direction(e.x-x,e.y-y)+1 & 15)/2;
                    if(e.motion!=GameEntity.Motion.WALK && e.rootUntil<=m.tick && e.location.canStep(e,e.x,e.y,direction))
                    {
                        e.path=null;
                        e.step(direction);
                    }
                }
            }
    }

    private void bind()
    {
        roots.removeIf(r->r.end<=m.tick);
        for(Roots r:roots)
            for(GameEntity e:(r.owner==0 ? m.enemy:m.TheHuman).PlayerEntity)
                if(e.mobile() && !e.origin.air && e.location.depth==r.depth && r.covers(e.x,e.y)
                        && e.location.line(r.x,r.y,e.x,e.y))
                    affect(e,1,r.end,r.source,r.length);
    }

    void step()
    {
        if(!roots.isEmpty()) bind();
        if(m.tick%Mission.SECOND==0 && left()==15 && (phase()==1 || phase()==2))
            m.say(phase()==1 ? "До ночи 15 секунд":"До рассвета 15 секунд",3);
        for(Player player:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity tower:player.PlayerEntity)
                if(tower.origin==Tower && tower.building==0 && m.tick%25==0)
                {
                    for(GameEntity e:(player==m.TheHuman ? m.enemy:m.TheHuman).PlayerEntity)
                        if(e.mobile() && e.distanceTo(tower)<=5 && e.location.visible(player==m.TheHuman ? 0:1,e.x,e.y) &&
                                (tower.location.elevation==null || tower.location.canFire(tower,e)))
                        {
                            int damage=strike(tower,e);
                            m.effect(e,damage>0 ? "−"+damage:"Мимо",Art.GOLD);
                            break;
                        }
                }
    }
}
