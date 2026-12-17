package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.MissionTest.*;

// Isolated travel times. The opponent does not give orders while measuring a
// route. Workers still move, explore, pay, dig, shore and deliver normally.
class RouteMetricsTest {
    static Mission start(boolean large,int side)
    {
        Mission m=large ? Skirmish.terraces(side,(side+1)%3):Trials.start(side,(side+1)%3);
        assert !large || m.layout!=null && m.layout.authored;
        m.trial=false;
        return m;
    }

    static void travel(Mission m,int x,int y)
    {
        var e=m.active();
        m.order(x,y,null);
        for(int i=0;i<800 && (e.order!=null || e.cadre>0);i++) m.step();
        assert e.distanceFrom(x,y)<=1 : e.x+","+e.y+" to "+x+","+y+" "+m.hint;
    }

    static int haul(Mission m) throws Exception
    {
        Skirmish p=m.layout;
        var worker=find(m.TheHuman,Worker);
        m.select(worker);
        m.logistics.equip(worker);
        int x=p==null ? 33:p.left,y=p==null ? 38:p.landing;
        travel(m,x,y);
        m.world.switchTo(1);
        assert worker.location.depth==1;
        if(p==null) travel(m,40,38);
        else {
            travel(m,p.turn,y);
            travel(m,p.turn,p.hall);
            travel(m,p.mid,p.hall);
        }
        int u=m.galleryX(),v=m.vaultY();
        travel(m,u,v+3);
        m.issue(DIG,u,v+2,null,false);run(m,45);
        m.issue(SHORE,u,v+2,null,false);run(m,20);
        travel(m,u,v);
        assert m.logistics.carrier==worker;
        int load=m.tick;
        m=resume(m);
        travel(m,x,y);
        assert m.active()==m.logistics.carrier && m.active().location.depth==0;
        m.world.switchTo(0);
        travel(m,p==null ? 31:p.west+2,p==null ? 41:p.row);
        return m.tick-load;
    }

    static void metrics(boolean large) throws Exception
    {
        Mission m=start(large,0);
        var p=m.layout;
        int count=0;
        var w=find(m.TheHuman,Worker);
        for(int i=w.x-9;i<=w.x+9;i++) for(int j=w.y-9;j<=w.y+9;j++)
            if(m.sites.plan(w,Field,i,j,0).error().isEmpty()) count++;
        int initial=m.TheHuman.Gold;
        m.select(w);
        var d=m.sites.deposits.get(0);
        m.order(d.x,d.y,null);
        while(m.TheHuman.Gold==initial && m.tick<300) m.step();
        assert m.TheHuman.Gold>initial;
        int gold=m.tick;
        m=start(large,0);
        m.select(find(m.TheHuman,Guard));
        travel(m,large ? p.mid-3:37,large ? p.bridges[0]:29);
        travel(m,large ? p.mid+3:43,large ? p.bridges[0]:29);
        int bypass=m.tick;
        m=start(large,0);
        int first=-1;
        for(int i=0;i<1500 && first<0;i++)
        {
            m.step();
            for(var e:m.enemy.PlayerEntity) if(e.wave==1 && e.distanceTo(m.keep)<=6) first=m.tick;
        }
        assert first>0;
        int[] hauls=new int[3];
        for(int i=0;i<3;i++) hauls[i]=haul(start(large,i));
        System.out.println("Authored "+m.GameMap.width+" • fields "+count+" • ticks to gold "+gold+
                ", north bypass "+bypass+", first raid within 6 "+first+", hauls "+java.util.Arrays.toString(hauls));
    }
    static void send(Mission m,GameEntity w,Mission.Command action,int x,int y,int layer)
    {
        w.stop();
        w.order=new Mission.Order(action,x,y,null,layer);
        if(action==MOVE) { w.tx=x;w.ty=y; }
        for(int i=0;i<800 && (w.order!=null || w.cadre>0);i++) m.step();
        assert w.location.depth==layer && w.distanceFrom(x,y)<=1 :
                m.layout.seed+" / "+w.transport+" / "+w.x+","+w.y+" to "+x+","+y+" "+action;
    }

    static int haulGenerated(int size,int seed,int side,boolean east)
    {
        Mission m=Skirmish.start(size,seed,east ? (side+1)%3:side,east ? side:(side+1)%3);
        m.trial=false;
        var p=m.layout;
        var w=find(east ? m.enemy:m.TheHuman,Worker);
        assert p!=null && p.seed==seed;
        if(!east) m.logistics.equip(w);
        assert w.transport==side+1;
        int gate=east ? p.right:p.left,turn=east ? 2*p.mid-p.turn:p.turn;
        assert !m.world.cave.known(east ? 1:0,p.mid,p.ruins);
        send(m,w,MOVE,gate,p.landing,1);
        send(m,w,MOVE,turn,p.landing,1);
        send(m,w,MOVE,turn,p.hall,1);
        send(m,w,MOVE,p.mid,p.hall,1);
        send(m,w,MOVE,p.mid,p.ruins+3,1);
        send(m,w,DIG,p.mid,p.ruins+2,1);
        send(m,w,SHORE,p.mid,p.ruins+2,1);
        send(m,w,CARRY,p.mid,p.ruins,1);
        assert m.logistics.carrier==w;
        send(m,w,MOVE,gate,p.landing,0);
        send(m,w,MOVE,east ? p.east+2:p.west+2,p.row,0);
        assert w==m.logistics.carrier;
        return m.tick;
    }

    static void series(int cases)
    {
        int max=0,worst=0,total=0;
        for(int size:new int[]{112,128}) for(int seed=1627;seed<1627+cases;seed++) for(int t=0;t<3;t++)
        {
            int a=haulGenerated(size,seed,t,false);
            int b=haulGenerated(size,seed,t,true);
            total+=2;
            worst=Math.max(worst,Math.abs(a-b));
            max=Math.max(max,Math.max(a,b));
        }
        System.out.println("OK • generated two-way hauls "+total+" • slowest "+max+" ticks, worst paired difference "+worst);
    }

    static void check() throws Exception
    {
        metrics(false);metrics(true);series(16);
        int[] rejected={0};
        var backup=Skirmish.start(112,1627,0,2,m->{ rejected[0]++;return false; });
        assert rejected[0]==8 && backup.layout==null && backup.trial && backup.GameMap.width==80;
        System.out.println("OK • rejected all eight candidates, fallback to authored 80");
    }
    public static void main(String[] args) throws Exception {check();}
}
