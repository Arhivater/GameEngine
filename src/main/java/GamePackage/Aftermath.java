package GamePackage;

import java.awt.*;
import java.util.ArrayList;
import java.io.*;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

// A separate cosmetic timeline. No grid reservations, targets or combat RNG.
final class Aftermath {
    record Trace(int x,int y,int layer,int born,int seed,GamePrototype type,int dx,int dy,boolean strike) {}
    final ArrayList<Trace> items=new ArrayList<>();

    void add(Trace t)
    {
        if(items.size()==1024) items.removeFirst();
        items.add(t);
    }

    void fall(Mission m,GameEntity e)
    {
        if(e==m.keep || !Kingdom.human(e) || e.origin==Lamp || !m.world.seen(0,e)) return;
        // Non-strike traces already carry two unused direction components.
        int dx = 0;
        int dy = 0;
        if (e.mobile()) {
            if (WorkerRemains.applies(e.origin)) {
                var snapshot = WorkerRemains.capture(m,e);
                dx = snapshot.dx();
                dy = snapshot.dy();
            } else if (ArcherVisual.supports(e)) {
                var snapshot = ArcherRemains.capture(m,e);
                dx = snapshot.dx();
                dy = snapshot.dy();
            } else {
                int facing = Gait.moving(e) ? GameEntity.direction(Map.dx[e.movedir], Map.dy[e.movedir]) : e.shownFacing;
                dx = (int) Math.round(1000 * Math.cos(facing * Math.PI / 8));
                dy = (int) Math.round(1000 * Math.sin(facing * Math.PI / 8));
            }
        }
        var trace = new Trace(e.x,e.y,e.location.depth,m.tick,e.id,e.origin,dx,dy,false);
        add(GuardAftermath.mark(trace,m,e));
    }

    void finish(Mission m,GameEntity attacker,GameEntity victim)
    {
        if(!Kingdom.human(attacker) || !attacker.mobile() || !victim.mobile() ||
                !m.world.seen(0,attacker) || !m.world.seen(0,victim)) return;
        add(new Trace(victim.x,victim.y,victim.location.depth,m.tick,
                attacker.id*5+Math.floorMod(victim.id*17+m.tick,5),attacker.origin,
                victim.x-attacker.x,victim.y-attacker.y,true));
    }

    // Only the follow-through is animated. A new order or movement supersedes it.
    int pose(GameEntity e,int now,int mode)
    {
        if(mode==2 || e.motion!=GameEntity.Motion.ATTACK || e.cadre>e.duration/2) return 0;
        for(int i=items.size()-1;i>=0;i--)
        {
            Trace t=items.get(i);
            if(now-t.born>=(mode==0 ? 15:6)) break;
            if(t.strike && t.seed/5==e.id && t.type==e.origin && t.layer==e.location.depth)
                return 1+t.seed%5;
        }
        return 0;
    }

    void step(Mission m)
    {
        int ttl=(m.rules.get(Scenario.Key.BODY)+m.rules.get(Scenario.Key.BONES))*Mission.SECOND;
        items.removeIf(t->m.tick-t.born>=(t.strike ? 15:t.type.ticksToMove==0 ? 100:ttl));
    }

    private record Fall(GamePrototype type, int direction, double progress, boolean bones) {}
    private final java.util.LinkedHashMap<Fall, java.awt.image.BufferedImage> fallen =
            new java.util.LinkedHashMap<>(128, .75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<Fall, java.awt.image.BufferedImage> e) {
                    return size() > 256;
                }
            };

    private final WorkerRemains workers = new WorkerRemains();
    private final ArcherRemains archers = new ArcherRemains();

    void draw(Graphics2D g,Mission m,int mode)
    {
        draw(g,m,mode,SideColors.PLAYERS,new Camera(m));
    }

    void draw(Graphics2D g, Mission m, int mode, SideColors colors, Camera camera) {
        for(var t:items)
        {
            if(t.layer!=m.world.layer || !m.map().visible(0,t.x,t.y)) continue;
            int age=m.tick-t.born;
            if(t.strike && (mode==2 || mode==1 && age>=6)) continue;
            if (WorkerRemains.isSnapshot(t)) {
                workers.draw(g,m,t,age,mode,colors,camera);
                continue;
            }
            if (GuardAftermath.usesGuardArt(t)) {
                GuardAftermath.drawGround(g,t,age,mode,camera,m);
                continue;
            }
            if (ArcherRemains.applies(t)) {
                archers.draw(g,m,t,age,mode,colors,camera);
                continue;
            }
            int x=t.x*60+30,y=t.y*60+46;
            Graphics2D f=camera.upright(g,x,y-16);
            if(t.type.ticksToMove==0)
            {
                x+=30*(t.type.width-1); y+=30*(t.type.height-1);
                f.translate(x,y);
                for(int i=0;i<32;i++)
                {
                    double a=i*2.4+t.seed;
                    double k=Math.min(1,age/19.);
                    int u=(int)(Math.cos(a)*(12+i*2)*k),v=(int)(Math.sin(a)*31*k-56*(1-k)-Math.sin(k*Math.PI)*(25+i));
                    box(f,i%2==0 ? 0x7f5443:0x534451,u,v,10+i%6,7);
                    box(f,0xb88c65,u,v,10,2);
                    if(age<32 && i%4==0) oval(f,0x59635560,u,v-age,8+age*.5,12+age*.4);
                }
            }
            else {
                f.translate(x,y);
                f.scale(1,1/Game.PITCH);
                if(t.strike) flourish(f,t,age,mode,camera.heading());
                else {
                    int facing = camera.facing(GameEntity.direction(t.dx, t.dy));
                    int rise = m.map().elevation != null && m.map().elevation.levelGround(t.x,t.y)
                            ? 8 * m.map().altitude[t.x][t.y] : 0;
                    f.translate(0, (3 - rise)*Game.PITCH);
                    if (t.type == Trebuchet) {
                        int pose = Math.floorMod(t.born / 5 + t.seed * 713 + 331, Animation.POSES);
                        TrebuchetArt.wreck(f, facing, age, pose);
                    } else {
                        boolean bones = age >= m.rules.get(Scenario.Key.BODY)*Mission.SECOND;
                        double progress = bones ? 1 : Math.min(1, age/(mode == 0 ? 12. : 5.));
                        var key = new Fall(t.type, facing, progress, bones);
                        var image = fallen.computeIfAbsent(key, k -> FallArt.render(k.type,k.direction,k.progress,k.bones));
                        f.drawImage(image, -Sprites.FOOT_X, -Sprites.FOOT_Y, null);
                    }
                }
            }
            f.dispose();
        }
    }

    private static void flourish(Graphics2D f,Trace t,int age,int mode,double turn)
    {
        int variant=t.seed%5;
        double k=age/(mode==0 ? 15.:6.);
        f.translate(0,-26);
        f.rotate(Math.atan2(Camera.dy(turn,t.dx,t.dy)*Game.PITCH,Camera.dx(turn,t.dx,t.dy)));
        f.setComposite(AlphaComposite.SrcOver.derive((float)(1-k)));
        int c=t.type==Priest || t.type==Warden ? 0x8de4ff:GOLD;
        if(t.type==Archer || t.type==Crossbow)
        {
            // The projectile has reached the target. Leave only the impact flash and sparks.
            diamond(f,c,0,0,5);
            for(int j=0;j<3+variant;j++) line(f,c,2,4,0,15+k*24,(j-1-variant*.5)*(5+variant*3)*k);
        }
        else if(t.type==Warden || t.type==Priest)
        {
            for(int j=0;j<5+variant;j++) {
                double a=j*2*Math.PI/(5+variant)+k*variant;
                diamond(f,c,Math.cos(a)*k*34,Math.sin(a)*k*34,4);
            }
            light(f,0x936accff,0,0,33);
        }
        else if(t.type==Sapper || t.type==Worker || t.type==Trebuchet)
        {
            for(int i=0;i<7;i++) box(f,i%2==0 ? c:0xa27854,k*(i-3)*10,-k*(1-k)*(65+variant*26)+i*2,4,5);
        }
        else {
            if(variant==3) {
                f.setStroke(new BasicStroke(3));
                f.setColor(color(c));
                int radius=(int)(6+26*k);
                f.drawOval(-radius,-radius,2*radius,2*radius);
                return;
            }
            if(variant==4) f.scale(1,-1);
            f.rotate(variant==0 ? -.7:variant==1 ? .9:0);
            if(variant==2) line(f,PAPER,4,-38+34*k,0,12+30*k,0);
            else for(int i=0;i<9;i++)
            {
                f.setColor(color(i==0 ? PAPER:c));
                f.setStroke(new BasicStroke(3));
                f.drawArc(-36,-32+i,60,55,(int)(65-100*k),-82+i*8);
            }
            if(t.type==Captain) diamond(f,PAPER,12,0,9);
            else if(t.type==Guard) diamond(f,0x8dc2fc,-15,1,7);
        }
    }

    void write(DataOutputStream out) throws IOException
    {
        out.writeInt(items.size());
        for(var t:items)
        {
            for(int v:new int[]{t.x,t.y,t.layer,t.born,t.seed,t.dx,t.dy}) out.writeInt(v);
            out.writeUTF(t.type.id());out.writeBoolean(t.strike);
        }
    }

    void read(DataInputStream in,Mission m) throws IOException
    {
        int n=in.readInt();
        if(n<0 || n>1024) throw new IOException();
        while(n-->0)
        {
            int x=in.readInt(),y=in.readInt(),d=in.readInt(),born=in.readInt(),id=in.readInt(),dx=in.readInt(),dy=in.readInt();
            if(!m.GameMap.inside(x,y) || d<0 || d>1 || born<0 || born>m.tick || id<0) throw new IOException();
            add(new Trace(x,y,d,born,id,GamePrototype.type(in.readUTF()),dx,dy,in.readBoolean()));
        }
    }
}
