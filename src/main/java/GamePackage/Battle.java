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

    Lighting light(GameEntity e)
    {
        if(e.location.depth==0 && phase()!=2)
        {
            if(phase()!=0 || e.location.altitude[e.x][e.y]>=2) return Lighting.LIT;
            if(e.x>0 && e.y>0)
            {
                GameEntity t=e.location.GroundLevel[e.x-1][e.y-1];
                if(t!=null && !t.mobile()) return Lighting.LIT;
            }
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
        int value=e.origin==Captain ? 3:e.origin==Guard && !e.torch ? 2:0;
        if(e.mobile())
            for(GameEntity t:e.owner.PlayerEntity)
                if(t!=e && t.origin==Guard && !t.torch && e.distanceTo(t)==1) { ++value;break; }
        return value;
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
        int dealt=Math.max(1,damage-armor(t));
        if(t.protectedUntil>m.tick) dealt=Math.max(1,dealt*2/3);
        t.inflictDamage(dealt);
        if(t.owner==m.TheHuman)
        {
            m.world.lastX=t.x;m.world.lastY=t.y;m.world.lastLayer=t.location.depth;
        }
        return dealt;
    }

    void torch()
    {
        GameEntity e=m.active();
        if(e==null || !e.mobile() || e.owner!=m.TheHuman || side(e)==2) return;
        if(!e.torch && e.distanceTo(m.keep)>3) {m.say("Свет можно взять у заставы.",3);return;}
        e.torch=!e.torch;
        m.say(e.torch ? "Свет поднят. Щит стража убран.":"Свет погашен.",2);
    }

    void power()
    {
        GameEntity caster=m.active();
        if(caster==null || caster.owner!=m.TheHuman || caster.cooldown>0 || caster.origin!=Warden && !(caster.origin==Priest && m.faction==1)) return;
        caster.cooldown=400;
        caster.start(GameEntity.Motion.HEAL,20);
    }

    void applyPower(GameEntity caster)
    {
        for(GameEntity e:(m.faction==0 ? caster.owner:m.enemy).PlayerEntity)
            if(e.mobile() && e.distanceTo(caster)<=4 && caster.location.line(caster.x,caster.y,e.x,e.y) &&
                    (e.owner==caster.owner || caster.location.visible(0,e.x,e.y)))
            {
                if(m.faction==0) e.protectedUntil=Math.max(e.protectedUntil,m.tick+110);
                if(m.faction==1) e.rootUntil=Math.max(e.rootUntil,m.tick+(caster.origin==Priest ? 30:60));
                if(m.faction==2)
                {
                    e.slowUntil=Math.max(e.slowUntil,m.tick+110);
                    int direction=(-GameEntity.direction(e.x-caster.x,e.y-caster.y)+1 & 15)/2;
                    if(e.motion!=GameEntity.Motion.WALK && e.location.canStep(e,e.x,e.y,direction))
                    {
                        e.path=null;
                        e.step(direction);
                    }
                }
                e.effectSource=caster.id;
            }
    }

    void step()
    {
        if(m.tick%Mission.SECOND==0 && left()==15 && (phase()==1 || phase()==2))
            m.say(phase()==1 ? "До ночи 15 секунд":"До рассвета 15 секунд",3);
        for(Player player:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity tower:player.PlayerEntity)
                if(tower.origin==Tower && tower.building==0 && m.tick%25==0)
                {
                    for(GameEntity e:(player==m.TheHuman ? m.enemy:m.TheHuman).PlayerEntity)
                        if(e.mobile() && e.distanceTo(tower)<=5 && e.location.visible(player==m.TheHuman ? 0:1,e.x,e.y))
                        {
                            int damage=strike(tower,e);
                            m.effect(e,damage>0 ? "−"+damage:"Мимо",Art.GOLD);
                            break;
                        }
                }
    }
}
