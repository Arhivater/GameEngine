package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import static GamePackage.GamePrototype.*;
import static GamePackage.MissionTest.*;

class KingdomTest {
    static int[] pixels(BufferedImage image)
    {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    static void lives() throws Exception
    {
        Mission m=AcceptanceTest.site();
        var e=m.add(Guard,26,39);
        var sprites=new Sprites();
        m.world.survey();
        int[] healthy=pixels(sprites.portrait(e,0));
        for(int i=1;i<=3;i++)
        {
            e.inflictDamage(37);
            assert Regalia.health(e)==i;
            assert !Arrays.equals(healthy,pixels(sprites.portrait(e,0)));
        }
        e.poisonUntil=50;e.rootUntil=70;
        var loaded=resume(m);
        assert Arrays.equals(pixels(sprites.portrait(e,0)),pixels(sprites.portrait(find(loaded.TheHuman,Guard),0)));
        e.HitPoints=Guard.HitPointsMax;e.poisonUntil=e.rootUntil=e.hurtUntil=0;
        assert Arrays.equals(healthy,pixels(sprites.portrait(e,0)));
        e.inflictDamage(999);m.world.survey();
        assert m.GameMap.free(26,39) && m.aftermath.items.size()==1;
        run(m,499);m=resume(m);
        var c=m.aftermath.items.getFirst();
        assert c.born()==0;
        run(m,1);m=resume(m);assert m.aftermath.items.getFirst().equals(c);
        run(m,299);assert !m.aftermath.items.isEmpty();
        run(m,1);assert m.aftermath.items.isEmpty();
        System.out.println("OK • human face, four health stages and healing, poison and roots, free cell and 25+15s decay across loads");
    }

    static void buildings() throws Exception
    {
        for(int i=0;i<4;i++)
        {
            Mission m=AcceptanceTest.site();
            var plan=m.sites.plan(m.active(),Barracks,22,41,i);
            assert plan.error().isEmpty() : i+" "+plan;
            assert m.sites.build(Barracks,22,41,i);
            run(m,190);
            var b=find(m.TheHuman,Barracks);
            assert b.building==0 && b.doorX()==plan.u() && b.doorY()==plan.v();
            m.order(25,38,null);run(m,90);m.select(b);
            assert m.hire(Archer) && m.producers.peek()==b;
            m=resume(m);run(m,100);
            var archer=find(m.TheHuman,Archer);
            assert archer.distanceFrom(plan.u(),plan.v())<=1;
        }
        System.out.println("OK • four barracks orientations, reserved training, reload and deployment at actual doors");
    }

    static void projection(Game g)
    {
        for(int size:new int[]{80,128})
        {
            Mission m=size==80 ? new Mission():Skirmish.start(128,1627,0,2);
            g.startMission(m);
            for(int layer=0;layer<=1;layer++)
            {
                m.world.switchTo(layer);
                g.center(m.galleryX()*60,m.galleryY()*60);
                for(int dx=30;dx<Game.WORLD_W;dx+=60)
                    for(int dy=30;dy<Game.WORLD_H;dy+=60)
                    {
                        Point p=g.view.world(new Point((int)Math.round(dx*Game.ZOOM),Game.TOP+(int)Math.round(dy*Game.GROUND_Y)));
                        assert Math.abs(p.x-m.cameraX-dx)<=1 && Math.abs(p.y-m.cameraY-dy)<=1;
                    }
                var mini=Hud.mini;
                g.view.hud.navigate(new Point(mini.x+mini.width/2,mini.y+mini.height/2),false,false);
                assert m.cameraX+Game.WORLD_W/2==size*30 && m.cameraY+Game.WORLD_H/2==size*30;
            }
        }
        System.out.println("OK • screen/world inversion and centred minimap on both layers, sizes 80 and 128");
    }

    static void finishes()
    {
        Mission m=AcceptanceTest.site();
        Sprites sprites=new Sprites();
        int col=20;
        for(var type:new GamePrototype[]{Guard,Archer,Sapper,Captain,Priest,Warden})
        {
            var e=m.add(type,col++,36);
            e.start(GameEntity.Motion.ATTACK,20);
            e.cadre=10;
            e.shownFacing=1;
            var samples=new java.util.HashSet<Integer>();
            int[] plain=pixels(sprites.sprite(e,2));
            for(int i=0;i<5;i++)
            {
                m.aftermath.add(new Aftermath.Trace(e.x+1,e.y,0,m.tick,e.id*5+i,type,1,0,true));
                samples.add(Arrays.hashCode(pixels(sprites.sprite(e))));
                assert Arrays.equals(plain,pixels(sprites.sprite(e,2)));
                assert m.aftermath.pose(e,m.tick+6,1)==0;
            }
            assert samples.size()==5 : type.name;
            e.start(GameEntity.Motion.WALK,10);
            assert m.aftermath.pose(e,m.tick,0)==0;
        }
        System.out.println("OK • five distinct follow-through frames per fighter, short and disabled modes, movement cancels pose");
    }

    static void depthOrder()
    {
        Mission m=new Mission();
        var rear=m.add(Worker,29,m.keep.y-1);
        var front=m.add(Guard,29,43);
        Camera camera=new Camera(m);
        assert camera.foot(rear)<camera.foot(m.keep) && camera.foot(m.keep)<camera.foot(front);
        var depth=new Depth();
        var img=new BufferedImage(480,520,BufferedImage.TYPE_INT_ARGB);
        int[] covered=new int[2];
        for(int i=0;i<2;i++) {
            var g=img.createGraphics();
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0,0,480,520);
            g.setComposite(AlphaComposite.SrcOver);
            g.translate(240-m.keep.centerX()*30,330-m.keep.centerY()*30);
            depth.object(g,m,m.keep,java.util.List.of(i==0 ? front:rear),camera);
            g.dispose();
            for(int y=100;y<145;y++)
                for(int x=225;x<255;x++) covered[i]+=img.getRGB(x,y)>>>24;
        }
        assert covered[0]>covered[1] && covered[1]>0 : Arrays.toString(covered);
        System.out.println("OK • foreground keeps its silhouette, local roof transparency for a rear unit");
    }

    static void check() throws Exception { lives();buildings();finishes();depthOrder(); }
    public static void main(String[] args) throws Exception {check();}
}
