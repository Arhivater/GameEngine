package GamePackage;

import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

class Sprites {
    static final int FOOT_X=68, FOOT_Y=84;
    private record Pose(GamePrototype type, int dir, GameEntity.Motion motion, int frame, int look, int finish,
                        int grade, int gesture, int stage, boolean burdened, int face, boolean selfHeal, boolean repair, boolean diagonal, int shot) {}
    private final java.util.LinkedHashMap<Pose,BufferedImage> cache=new java.util.LinkedHashMap<>(256,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<Pose,BufferedImage> e) { return size()>720; }
    };
    private final HashMap<Integer,BufferedImage[]> faces=new HashMap<>();
    private final java.util.LinkedHashMap<WorkerVisual.Frame,BufferedImage> workers=new java.util.LinkedHashMap<>(128,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<WorkerVisual.Frame,BufferedImage> entry) {
            return size()>180;
        }
    };
    private record WorkerPortrait(int identity, int damage, boolean militia, TeamLivery paint, int frame) {
        BufferedImage render() {
            return WorkerArt.portrait(identity,damage,militia,paint,frame);
        }
    }
    private final java.util.LinkedHashMap<WorkerPortrait,BufferedImage> workerFaces=new java.util.LinkedHashMap<>(32,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<WorkerPortrait,BufferedImage> entry) {
            return size()>60;
        }
    };

    private final java.util.LinkedHashMap<GuardVisual.Frame,BufferedImage> guards=new java.util.LinkedHashMap<>(128,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<GuardVisual.Frame,BufferedImage> entry) {
            return size()>224;
        }
    };
    private final java.util.LinkedHashMap<ArcherVisual.Frame,BufferedImage> archers=new java.util.LinkedHashMap<>(128,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<ArcherVisual.Frame,BufferedImage> entry) {
            return size()>224;
        }
    };
    private final HashMap<GuardVisual.Portrait,BufferedImage> guardFaces=new HashMap<>();

    static int anchorX(GameEntity actor) {
        return GuardVisual.supports(actor) ? GuardVisual.ANCHOR_X:WorkerVisual.supports(actor) ? WorkerArt.ANCHOR_X:FOOT_X;
    }

    static int anchorY(GameEntity actor) {
        return GuardVisual.supports(actor) ? GuardVisual.ANCHOR_Y:WorkerVisual.supports(actor) ? WorkerArt.ANCHOR_Y:FOOT_Y;
    }

    BufferedImage sprite(GamePrototype type, int direction, GameEntity.Motion motion, int frame)
    {
        if (type==Guard) {
            return guards.computeIfAbsent(GuardVisual.preview(direction,motion,frame),GuardVisual.Frame::render);
        }
        if (type==Archer) {
            return archers.computeIfAbsent(ArcherVisual.preview(direction,motion,frame),ArcherVisual.Frame::render);
        }
        if (WorkerVisual.supports(type)) {
            var key=WorkerVisual.preview(type,direction,motion,frame);
            return workers.computeIfAbsent(key,WorkerVisual.Frame::render);
        }
        return cache.computeIfAbsent(new Pose(type,direction,motion,motion==WALK && !type.air ? frame*(Animation.WALK_SAMPLES/Animation.POSES):frame,0,0,0,0,0,false,-1,false,false,Gait.diagonal(direction),frame * 3),Sprites::draw);
    }

    static int look(GameEntity e)
    {
        if(e.origin==Captain || e.origin==Scout || e.origin==Chief) return 0;
        int side=e.location.world==null ? 0:e.location.world.m.battle.side(e);
        return (side*2+(e.location.world!=null && e.owner==e.location.world.m.enemy ? 1:0))*5+e.id%5;
    }

    BufferedImage sprite(GameEntity e) {return sprite(e,0);}

    BufferedImage sprite(GameEntity e,int mode) {
        Camera camera=e.location.world==null ? null:new Camera(e.location.world.m);
        return sprite(e,mode,camera);
    }

    BufferedImage sprite(GameEntity e,int mode,Camera camera) {
        return sprite(e,mode,camera,SideColors.PLAYERS);
    }

    BufferedImage sprite(GameEntity e,int mode,Camera camera,SideColors colors) {
        if (GuardVisual.supports(e)) {
            return guards.computeIfAbsent(GuardVisual.sample(e,camera,finishing(e,mode)),GuardVisual.Frame::render);
        }
        if (ArcherVisual.supports(e)) {
            var frame=ArcherVisual.sample(e,camera,colors);
            int variant=finishing(e,mode);
            if (frame.action()==ArcherPose.Action.SHOOT && frame.frame()>=BowArt.IMPACT && variant>0) {
                int phase=Math.min(BowArt.SAMPLES-1,frame.frame()+variant);
                frame=new ArcherVisual.Frame(frame.action(),phase,phase/(double)BowArt.SAMPLES,
                        frame.stride(),frame.grade(),frame.damage(),frame.facing(),frame.fabric());
            }
            return archers.computeIfAbsent(frame,ArcherVisual.Frame::render);
        }
        if (WorkerVisual.supports(e)) {
            var key=WorkerVisual.sample(e,camera,colors);
            return workers.computeIfAbsent(key,WorkerVisual.Frame::render);
        }
        int look=look(e),frame=0,finish=0,grade=0,gesture=0,stage=0;
        int direction=camera==null ? e.shownFacing:camera.unitFacing(e);
        int now=e.location.world==null ? 0:e.location.world.m.tick;
        var motion=e.motion;
        if(Gait.moving(e) && !e.origin.air) {
            frame=Gait.frame(camera==null ? Gait.progress(e,0):camera.walkProgress(e));
            grade=Gait.riseDelta(e);
        } else if(motion==IDLE) {
            if(e.workTime>0) {
                motion=WORK;
                frame=(now/2+e.id)%Animation.POSES;
            } else if(!e.origin.air) {
                var idle=IdleAct.pose(e,now);
                frame=idle.breath();
                gesture=idle.gesture();
                stage=idle.stage();
            } else frame=Math.floorMod(now/4+e.id,Animation.POSES);
        } else if(motion==WALK) {
            frame=Math.floorMod(e.walkFrame,Animation.POSES);
        } else {
            frame=camera==null ? Animation.actionPose(e,0):camera.actionPose(e);
        }
        if(Kingdom.human(e)) {
            look+=100;
            finish=e.location.world.m.aftermath.pose(e,now,mode);
            if(now<e.hurtUntil) look+=20;
            if(e.torch) look+=40;
        }
        boolean burdened=motion==WALK && e.transport!=0;
        boolean diagonal = Gait.moving(e) && Gait.diagonal(e.movedir * 2);
        int shot = motion == ATTACK && e.origin.bow()
                ? (int) BowArt.time(e, camera == null ? 0 : camera.tickFraction()) : 0;
        return cache.computeIfAbsent(new Pose(e.origin,direction,motion,frame,look,finish,grade,gesture,stage,burdened,facePreset(e),e.patient==e, motion==WORK && Repair.repairing(e),diagonal,shot),Sprites::draw);
    }

    private static int finishing(GameEntity actor,int mode) {
        var world=actor.location.world;
        return world==null ? 0:world.m.aftermath.pose(actor,world.m.tick,mode);
    }

    private static boolean healing(Pose p) {
        return p.motion == HEAL && p.type == Priest && p.look / 10 != 1;
    }

    private static int cloth(GamePrototype t,int look)
    {
        if(t==Priest) return 0x7d3b80;
        if(look>=100) return PixelArt.shade(0x285eaa,new int[]{0,-12,12,22,-6}[look%5]);
        int base=look/5%2==1 ? 0xc13e25:look/10==1 ? 0x318668:look/10==2 ? 0x7d58bc:cloth(t);
        return PixelArt.shade(base,new int[]{0,-17,13,22,-9}[look%5]);
    }

    static int cloth(GamePrototype t)
    {
        if(t==Priest) return 0x7d3b80;
        if(t==Worker) return 0xc07d3b;
        if(t==Militia) return 0x9d7046;
        if(t==Scout) return 0x40934a;
        if(t==Archer) return 0x2a8997;
        if(t.Alignment==Race.Tagr) return 0xc5351f;
        return 0x366abb;
    }

    static int hair(GamePrototype t)
    {
        if(t==Scout) return 0x184b42;
        if(t==Captain) return 0x813725;
        if(t==Worker) return 0x7e452b;
        if(t==Archer) return 0x493022;
        return 0x30292b;
    }

    // Local right/forward offsets projected onto the map. The two sides
    // change depth order independently of the face and the back equipment.
    private static BufferedImage draw(Pose p)
    {
        BufferedImage image=new BufferedImage(FOOT_X,p.type == Rider ? 64 : 54,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=PixelArt.pixels(image);
        g.translate(FOOT_X,FOOT_Y);
        g.scale(1.13,1);
        GamePrototype t=p.type;
        boolean tagr=t.Alignment==Race.Tagr || p.look/10==2;
        boolean captain=t==Captain, guard=t==Shield || t==Guard || t==Militia || captain;
        boolean workBody=t==Worker || t==Militia;
        double angle=p.dir*2*Math.PI/Animation.DIRECTIONS, fx=Math.cos(angle), fy=Math.sin(angle);
        boolean walking=p.motion==WALK && !t.air;
        double gait=walking ? Gait.phase(p.frame):0;
        double cycle=walking ? gait*2*Math.PI:p.frame*2*Math.PI/Animation.POSES;
        double stride=walking ? Math.cos(cycle):0;
        double u=Animation.actionPhase(p.frame);
        double phase=1-2*Math.abs(u-.5);
        double swing=p.motion==ATTACK ? phase*phase:p.motion==WORK ? phase:0;
        if (t == Trebuchet) {
            g.scale(1 / 1.13, 1);
            // Paired marks close the cycle after one turn or three half-turns.
            double roll = walking ? (p.diagonal ? 3 : 2) * Math.PI * p.frame / Gait.FRAMES : 0;
            TrebuchetArt.draw(g, fx, fy, cycle, swing, roll, p.motion != ATTACK || p.frame < 8);
            g.dispose();
            return outline(image);
        }
        double cast=p.motion==HEAL ? Math.sin(phase*Math.PI/2):0;
        if (t.air) {
            FlyerArt.draw(g, fx, fy, cycle, p.motion == IDLE);
            g.dispose();
            return PixelArt.finish(image,2);
        }
        boolean human=p.look>=100;
        int coat=cloth(t,p.look), trim=captain || t==Chief ? GOLD:0xc2d5d5;

        if(t==Warden)
        {
            for(int sign:new int[]{-1,1})
                for(int j=0;j<3;j++)
                {
                    int glow=p.look/10==1 ? GREEN:p.look/10==2 ? 0x9ca5fc:GOLD;
                    poly(g,INK,sign*10,-24,sign*(17+j*2),-46+j*7,sign*19,-18);
                    line(g,glow,2,sign*11,-24,sign*(16+j*2),-44+j*7);
                }
        }
        double widthScale=1.13, heightScale=1;
        if(human) {
            widthScale*=t==Shield ? 1.17:t==Guard || t==Warden ? 1.13:1.04;
            heightScale*=1.10;
        }
        if(tagr) {
            widthScale*=1.08;
            heightScale*=1.01;
        }
        if(workBody) {
            widthScale*=.96;
            heightScale*=.96;
        }
        double distance = Gait.distance(p.diagonal ? 2 : 0);
        RideArt mount = null;
        Graphics2D foreground = null;
        if (t.gesture == GamePrototype.Gesture.RIDER) {
            double bounce = walking ? -1.6 * Math.cos(cycle * 2) : 0;
            g.scale(1 / 1.13, 1);
            mount = new RideArt(fx, fy, bounce, Game.PITCH);
            mount.draw(g, gait, cycle, distance, p.grade, walking);
            foreground = (Graphics2D) g.create();
            widthScale *= .90;
            heightScale *= .94;
            g.scale(1.13, 1);
            g.translate(0, -16 - bounce);
        }
        g.scale(widthScale/1.13,heightScale);
        double gesture=p.gesture==0 ? 0:IdleAct.envelope(p.stage);
        boolean resting=p.motion==IDLE;
        double breath=resting ? Math.sin(cycle)*1.65:0;
        double idleShift=resting ? Math.cos(cycle-.25)*1.65:0;
        double lift=walking ? -Math.cos(cycle*2)*(p.burdened ? 1.1:2.2):0;
        double sway=walking ? Math.sin(cycle-.35)*2.1:gesture*Math.sin(p.stage*Math.PI/6)*1.2;
        double lean=walking ? (p.burdened ? 4.5:2)*fx:gesture*fx;
        if (t.gesture == GamePrototype.Gesture.RIDER) {
            lift = 0;
        }
        int farLeg=fx<0 ? -1:1;
        for(int side:new int[]{farLeg,-farLeg})
        {
            double footPhase=gait+(side==1 ? .5:0);
            Gait.Foot foot=walking ? Gait.foot(footPhase,distance,Gait.clearance(t.gesture,p.burdened))
                    :new Gait.Foot(0,0,true);
            if(t.gesture==GamePrototype.Gesture.RIDER) {
                line(g,INK,6,side*fy*4,-20,side*fy*7,-9-side*fx*2);
                line(g,0x76513a,3,side*fy*4,-20,side*fy*7,-9-side*fx*2);
                continue;
            }
            double x=side*fy*6+fx*foot.along()/widthScale;
            double y=-side*fx*3+(Game.PITCH*(fy-p.grade/distance)*foot.along()-foot.lift())/heightScale;
            double hipX=side*fy*4+lean+fy*sway+idleShift,hipY=-20-lift+breath-sway*.32;
            double roll=walking ? Gait.ankleRoll(footPhase):0;
            leg(g,hipX,hipY,x,y,fx,fy,roll,foot.lift(),side,guard,side==farLeg);
        }
        boolean shooting = t.bow() && p.motion == ATTACK;
        if (shooting) {
            var aim = g.getTransform();
            BowArt.aim(aim, fx, fy, p.shot);
            g.setTransform(aim);
        } else {
            g.translate(lean+fy*sway+fx*swing*3+idleShift,-lift+breath+sway*.34+swing*(p.motion==WORK ? 6:2));
        }
        if(resting) {
            g.translate(0,-18);
            g.rotate(Math.cos(cycle+.55)*.046+gesture*fy*.045);
            g.scale(1+Math.sin(cycle)*.036,1);
            g.translate(0,18);
        }
        if (healing(p)) {
            var spell = Leif.pose(p.frame, fx, fy, p.selfHeal);
            g.translate(spell.lean(), spell.lift());
        }
        if(p.motion==ATTACK && !t.air && !shooting) {
            double preparation=Math.max(0,1-4*Math.abs(u-.25));
            double followThrough=Math.max(0,1-4*Math.abs(u-.75));
            g.translate(fy*(2.5*preparation-3.5*followThrough),-2*preparation+2*followThrough);
            g.rotate(fy*(.10*preparation-.13*followThrough),0,-18);
        }
        if(human)
        {
            double capeSway=Math.sin(cycle-.9);
            if(p.finish!=0) {
                double recoil=switch(p.finish) {
                    case 1 -> .21;
                    case 2 -> -.22;
                    case 3 -> .32;
                    case 4 -> .12;
                    default -> -.13;
                };
                g.translate(0,-14 + (shooting ? fy*recoil*swing*18 : 0));
                g.rotate(recoil*swing*fx);
                g.translate(0,14);
            }
            g.translate(!healing(p) && !shooting && p.look/20%2==0 ? -fx*4:0,0);
            if(fy>=0 && !workBody && t!=Priest) cape(g,p,fx,fy,capeSway,coat);
        }
        if(!human && fy>=0 && !workBody)
            poly(g,INK,-7,-34,8,-33,12-fx*10,-8+stride*2,-fx*12,-12,-12-fx*9,-7-stride*2);
        if(!human && fy>=0 && !workBody)
            poly(g,coat,-6,-33,7,-32,10-fx*10,-10+stride*2,-fx*11,-14,-10-fx*9,-9-stride*2);
        BowArt kit = t.bow() ? new BowArt(fx, fy, p.shot, t == Crossbow, coat) : null;
        if (kit != null && !shooting) {
            kit.quiver(g, false);
        }
        if (fy >= 0 && !shooting) {
            backGear(g, t, fx);
        }
        int far=(hasShield(p) ? fx-fy*.65:fx)>=0 ? 1:-1;
        BowArt shot = shooting ? kit : null;
        if (shot != null) {
            shot.layer(g, false);
        } else {
            arm(g,p,far,fx,fy,stride,swing,cast);
        }
        if(t==Priest) priestGown(g,fx,fy,stride,resting ? -Math.sin(cycle-.25):0);
        else {
            poly(g,INK,-11,-32,0,-36,11,-32,8,-24,11,-12,0,-9,-11,-12,-8,-24);
            poly(g,coat,-9,-31,0,-34,9,-31,7,-22,9,-14,0,-11,-9,-14,-7,-22);
            poly(g,0x550b1824,0,-34,9,-31,7,-22,9,-14,0,-11);
            if(guard)
            {
                poly(g,0x738a99,-8,-31,0,-33,8,-31,6,-23,fx*4,-19,-6,-23);
                poly(g,0xc0d7dc,-7,-30,fx*4,-31,fx*4,-21,-6,-24);
                diamond(g,GOLD,fx*4,-26,2.4);
            }
            for(int i=-2;i<=2;i++)
            {
                line(g,0x801c1621,1.7,i*3,-18,i*4,-13);
                box(g,0xefa35c,i*3,-21,1.8,1.4);
            }
            line(g,0x422924,4,-8,-19,8,-19);
            diamond(g,BRASS,fx*6,-19,2.2);
            if(tagr)
            {
                line(g,0x462e25,4,-8,-30,7,-19);
                for(int i=-2;i<=2;++i) oval(g,0xd5b88a,4*i,-31+Math.abs(i),3,3);
            }
            if(!human && fy<0 && !workBody)
            {
                poly(g,INK,-9,-32,9,-32,12-fx*5,-8,-fx*6,-11,-11-fx*6,-7);
                poly(g,coat,-8,-32,8,-32,10-fx*5,-11,-fx*6,-13,-9-fx*6,-10);
                poly(g,0x520b1920,-3,-30,-7-fx*5,-12,0,-15,2,-30);
                diamond(g,trim,-fx*5,-24,3);
            }
            if(!human && fy<0 && !workBody)
            {
                for(int i=-2;i<3;i++) line(g,0x64121722,2,i*2.5,-26,i*4-fx*5,-13);
                line(g,0xf7b65a,1.5,-9-fx*6,-10,-fx*6,-13);
            }
            if(human)
            {
                if(fy<0 && !workBody && t!=Priest) cape(g,p,fx,fy,Math.sin(cycle-.9),coat);
                else {
                    poly(g,coat,-6,-26,6,-26,6,-10,0,-6,-6,-10);
                    line(g,GOLD,2,-5,-11,0,-8);line(g,GOLD,2,0,-8,5,-11);
                    diamond(g,0xffdb79,fx*3,-23,3);
                    if(p.look%5>=2) line(g,0x8bc4e6,2,-4,-19,-4,-13);
                }
                diamond(g,p.look/5%2==1 ? RED:GOLD,fx*5,-31,3);
            }
        }
        if (kit != null && !shooting) {
            kit.quiver(g, true);
        }
        if (fy < 0 && !shooting) {
            backGear(g, t, fx);
        }
        Graphics2D h=(Graphics2D)g.create();
        if(t!=Priest) line(g,0x332332,8,0,-31,fx,-37);
        double glance=resting ? Math.sin(cycle-1.1)*1.35:0;
        double headX=fx*(1+3*swing+gesture*1.5)+glance,headY=-39+fy*1.6+gesture*2.7;
        if(t==Priest && fy>=0) Regalia.priestNeck(g,headX+fx,headY+6,-29);
        h.translate(headX,headY);
        if(resting) h.rotate(Math.cos(cycle-.45)*.065);
        h.scale(1.07,1.04);
        if(human) h.rotate(Math.sin(cycle-.3)*.035+(p.look/20%2==0 ? -.16:0));
        head(h,t,fx,fy,human && p.motion==IDLE && p.frame==6 ? .68:0,p.look,p.face);
        h.dispose();
        if (mount != null) {
            mount.foreground(foreground, cycle);
            foreground.dispose();
        }
        if (shot != null) {
            shot.layer(g, true);
        } else {
            arm(g,p,-far,fx,fy,stride,swing,cast);
        }
        if(cast>0 && !healing(p) && t!=Warden)
        {
            light(g,0xb374ffb0,0,-42,27);
            line(g,0xb8ffce,3,0,-53,0,-41);
            line(g,0xb8ffce,3,-6,-47,6,-47);
            for(int i=-2;i<=2;i++) diamond(g,0xc1ffbd,i*7,-26-16*cast+i*2,1.8);
        }
        g.dispose();
        return outline(image);
    }

    static BufferedImage outline(BufferedImage image) {
        // One pixel of dark silhouette keeps equipment visible on lit ground.
        for(int y=1;y<image.getHeight()-1;y++)
            for(int x=1;x<image.getWidth()-1;x++)
                if(image.getRGB(x,y)==0 && (opaque(image,x-1,y) || opaque(image,x+1,y)
                        || opaque(image,x,y+1) || opaque(image,x,y-1)))
                    image.setRGB(x,y,0xe5120c15);
        return PixelArt.finish(image,2);
    }

    private static void cape(Graphics2D g,Pose p,double fx,double fy,double wave,int coat) {
        if(p.type!=Guard) {
            Regalia.cape(g,fx,fy,wave,coat);
            return;
        }
        // The guard's short marching mantle leaves the knees and boots visible.
        double hem=-fx*6+wave*1.6;
        poly(g,INK,-10,-34,10,-34,hem+11,-18+wave,hem,-15,hem-11,-18-wave);
        poly(g,coat,-9,-32,9,-32,hem+9,-19+wave,hem,-17,hem-9,-19-wave);
        line(g,0x577fbb,1.4,-5,-31,hem-4,-20);
        line(g,0x18386a,1.7,4,-31,hem+4,-19);
        if(fy<0) diamond(g,GOLD,hem*.35,-24,2.4);
    }

    private static void backGear(Graphics2D g, GamePrototype t, double fx) {
        if(t==Worker || t==Sapper)
        {
            double x=-fx*9;
            oval(g,0x3e3024,x,-24,8,9);
            box(g,0x996439,x-6,-30,12,12);
            box(g,0xe6b057,x-6,-30,12,4);
            box(g,0x523426,x-1,-30,2,12);
        }
    }

    private static void priestGown(Graphics2D g,double fx,double fy,double stride,double inhale) {
        double tail=-fx*6+stride*3;
        poly(g,INK,-12,-32,-6,-37,6,-37,12,-32,7,-24,5,-18,11+tail,-7,7+tail,0,
                2,-11,-4,-12,-9+tail,-2,-12+tail,-7,-5,-19,-7,-24);
        poly(g,0x55274f,-10,-31,-4,-35,7,-34,10,-31,6,-24,4,-18,9+tail,-8,6+tail,-2,0,-12,-5,-12,-10+tail,-6,-4,-19);
        poly(g,0xead8c7,-9,-32,-5,-34,-2,-30,-5,-25,-10,-28);
        poly(g,0xead8c7,9,-32,5,-34,2,-30,5,-25,10,-28);
        var bodice=(Graphics2D)g.create();
        bodice.translate(fx*2.7,-25);
        bodice.scale(.66+.26*Math.abs(fy),.78);
        Regalia.priestBodice(bodice,fy,inhale);
        bodice.dispose();
        poly(g,0x8d5083,-4,-20,4,-20,5+tail,-8,2+tail,-6,0,-14,-5+tail,-6,-6+tail,-9);
        line(g,GOLD,1.3,-5,-20,5,-20);
        line(g,0xfad3a0,1.2,0,-19,tail+3,-8);
    }

    private static void leg(Graphics2D g,double hx,double hy,double x,double y,double fx,double fy,
                            double roll,double lift,int side,boolean armored,boolean far) {
        double sign=Math.abs(fx)<.2 ? side*.35:fx;
        double heel=Math.max(0,roll);
        double toe=Math.max(0,-roll);
        double ankleY=y-4-heel*.65;
        var knee=Gait.knee(hx,hy,x,ankleY,sign,lift);
        int leather=far ? 0x645454:0x967965;
        int greave=armored ? (far ? 0x70849a:0xb6b8bf):leather;
        line(g,INK,8,hx,hy,knee.x(),knee.y());
        line(g,leather,5,hx,hy,knee.x(),knee.y());
        line(g,INK,7,knee.x(),knee.y(),x,ankleY);
        line(g,greave,4,knee.x(),knee.y(),x,ankleY);
        if(armored) {
            oval(g,INK,knee.x(),knee.y(),3.7,3.3);
            oval(g,greave,knee.x(),knee.y()-.4,2.4,2.2);
        }
        double tx=5.5*fx,ty=2.4*fy-toe;
        poly(g,INK,x-3,y-4-heel,x+tx-2,y+ty-5,x+tx+3,y+ty-3,x+tx+3,y+ty,
                x-3,y-Math.min(heel,3));
        poly(g,far ? 0x5d6576:0x9b8270,x-2,y-3-heel,x+tx+2,y+ty-3,
                x+tx+2,y+ty-1,x-2,y-1-Math.min(heel,3));
    }

    private static boolean opaque(BufferedImage image, int x, int y)
    {
        return image.getRGB(x,y)>>>24==255;
    }

    private static void arm(Graphics2D g, Pose p, int side, double fx, double fy,
                            double stride, double swing, double cast)
    {
        GamePrototype t=p.type;
        boolean tagr=t.Alignment==Race.Tagr, bow=t.bow(), main=side==-1;
        double reach=3-stride*side*5+(main ? 12:5)*swing;
        if(bow && !main) reach=10+swing*7;
        if(bow && main) reach=4-swing*7;
        double x=side*fy*12+fx*reach, y=-21+fy*reach*.52-side*fx*5-17*cast-6*swing;
        if(p.finish!=0)
        {
            // Recover from a high cut, backhand, thrust, shield bash or rising cut.
            double forward,lift;
            if(t==Priest || t==Warden)
            {
                double a=(p.finish-1)*Math.PI*.4+side*swing;
                forward=10*Math.cos(a);
                lift=12*Math.sin(a)-5;
            }
            else
            {
                forward=switch(p.finish) {
                    case 2, 3 -> -6;
                    case 4 -> main ? -14:14;
                    default -> 2;
                };
                lift=switch(p.finish) {
                    case 1 -> 12;
                    case 2 -> -6;
                    case 4 -> main ? 9:-5;
                    case 5 -> -13;
                    default -> 3;
                };
            }
            // The follow-through starts with the arm already extended at impact.
            double follow = swing * .38;
            x+=fx*forward*follow;
            y+=(lift+fy*forward*.52)*follow;
        }
        double inspect=p.gesture==0 ? 0:IdleAct.envelope(p.stage);
        double rub=inspect*Math.sin(p.stage*Math.PI/2);
        double facing=fx<0 ? -1:1;
        if(inspect>0) {
            switch(t.gesture) {
                case SWORD, AXE -> {
                    x+=facing*(main ? 5:9)*inspect;
                    y-=main ? 4*inspect:9*inspect+rub*4;
                }
                case BOW -> {
                    x+=facing*(main ? -6:5)*inspect;
                    y-=(main ? 4:8)*inspect;
                    if(p.gesture==2 && main) y-=rub*3;
                }
                case TOOL -> {
                    x+=facing*(main ? 4:-5)*inspect;
                    y-=(p.gesture==1 ? 8:5)*inspect+rub*2;
                }
                case STAFF -> {
                    x+=facing*(main ? 3:7)*inspect;
                    y-=main ? 3*inspect:8*inspect+rub*2;
                }
                case RIDER -> { x+=facing*6*inspect; y-=3*inspect+rub; }
            }
        }
        Leif.Pose spell = healing(p) ? Leif.pose(p.frame, fx, fy, p.selfHeal) : null;
        if (spell != null) {
            x = main ? spell.gripX() : spell.palmX();
            y = main ? spell.gripY() : spell.palmY();
        }
        double sx=side*fy*9, sy=-30-side*fx*4;
        boolean shield=!main && hasShield(p);
        double ex=(sx+x)*.5+fy*side*3.4-fx*3,ey=(sy+y)*.5+6;
        if (spell != null) {
            line(g, INK, 8, sx, sy, ex, ey);
            line(g, 0x955998, 5, sx, sy, ex, ey);
            line(g, INK, 7, ex, ey, x, y);
            line(g, 0xe7d2c2, 4, ex, ey, x, y);
            diamond(g, GOLD, ex, ey, 2.7);
        } else if(shield) {
            // The elbow stays bent beside the ribs, with the shield covering
            // the left flank and the wrist slightly ahead of the chest.
            double carry=6+stride*.65+swing*(p.finish==4 ? 9:2.5);
            ex=fy*9.5+fx*.5;
            ey=sy+10;
            x=fy*11+fx*carry;
            y=sy+4+fy*carry*.35-inspect*1.7;
            line(g,INK,8,sx,sy,ex,ey);
            line(g,cloth(t,p.look),5,sx,sy,ex,ey);
            line(g,INK,7,ex,ey,x,y);
            line(g,0x99a3a6,4,ex,ey,x,y);
        } else {
            line(g,INK,8,sx,sy,x,y);
            line(g,t==Priest ? 0xe7d2c2:cloth(t,p.look),5,sx,sy,x,y);
        }
        oval(g,INK,sx,sy,5.5,4.7);
        oval(g,tagr ? 0x855338:t==Worker ? 0xf1bc6e:0x91aab3,sx,sy-1,4.4,3.4);
        line(g,tagr ? BRASS:PAPER,1.4,sx-3,sy-2,sx+2,sy-3);
        if(p.look>=100 && !main && p.look>=140) {
            line(g,0xab683c,4,x,y,x+fy*6,y-19);
            diamond(g,0xff9a32,x+fy*6,y-21,6);
        }
        else if (t == Warden && !main) {
            // The off hand grips the crystal staff, including when it rises to cast.
            double tilt = .16 + .26 * swing + inspect * (p.gesture == 1 ? -.23 : .21);
            double dx = fx * Math.sin(tilt);
            double dy = .52 * fy * Math.sin(tilt) - Math.cos(tilt);
            double tip = x + 20*dx;
            double top = y + 20*dy;
            line(g, INK, 5, x-16*dx,y-16*dy,tip,top);
            line(g, 0x996139, 2.5, x-16*dx,y-16*dy,tip,top);
            diamond(g, GOLD, tip,top,6);
            diamond(g, 0x769fff, tip,top,4);
            if (cast > 0) {
                int alpha = (int) (160 * cast);
                light(g, alpha << 24 | 0x74ffb0, (int) tip, (int) top, 8);
                diamond(g, PAPER, tip,top,2*cast);
            }
        }
        else if(!p.repair && p.look>=100 && main && (t==Worker || t==Sapper))
        {
            var tool=(Graphics2D)g.create();
            tool.translate(x,y);
            double a=fx>=0 ? 1:-1;
            tool.rotate(a*(switch(p.finish){case 1 -> .6;case 2 -> -1.7;case 3 -> -.9;case 4 -> 1.1;case 5 -> -2.3;default -> 0;})*swing);
            double time=Animation.actionPhase(p.frame);
            double windup=Math.max(0,1-4*Math.abs(time-.25));
            tool.rotate(a*(.45+stride*.16+inspect*(p.gesture==1 ? -.78:.38)
                    +(p.motion==WORK || p.motion==ATTACK ? 2*swing-1.3*windup:0)));
            line(tool,INK,5,0,6,0,-24);
            line(tool,0xec9855,2,0,5,0,-24);
            poly(tool,INK,-14,-18,-9,-25,0,-28,10,-25,15,-18,3,-22,-5,-22);
            poly(tool,0x9bb7c8,-13,-19,-7,-24,0,-26,9,-24,13,-19,4,-23,-5,-23);
            line(tool,PAPER,2,-7,-24,1,-26);
            if(t==Sapper) box(tool,0x9ca5b0,-11,-30,18,11);
            tool.dispose();
        }
        else if(main && t==Priest) {
            double tip=x+fx*(2+3*inspect)+inspect*2;
            double top=y-24+inspect*(p.gesture==1 ? 2:-4);
            if (spell != null) {
                tip = spell.tipX();
                top = spell.tipY();
            }
            double buttX = spell == null ? x - fx * 1.5 : x - (tip - x) * .75;
            double buttY = spell == null ? y + 18 : y + (y - top) * .75;
            line(g,INK,4.4,buttX,buttY,tip,top);
            line(g,0x956647,2.2,buttX,buttY,tip,top);
            g.setColor(color(GOLD));
            g.setStroke(new BasicStroke(2.4f));
            g.drawArc((int)tip-6,(int)top-6,12,12,38,280);
            if (spell != null && spell.charge() > 0) {
                int alpha = (int)(125 * spell.charge());
                light(g, alpha << 24 | 0x72ffd6, (int)Math.round(tip), (int)Math.round(top), 9);
            }
            diamond(g,0xffcf9a,tip,top,3.8);
            diamond(g, spell == null ? PAPER : 0xdcfff0, tip, top, 1.5);
        }
        else if(main && !bow)
        {
            double angle=-1.05+stride*.18;
            if(inspect>0) angle+=(p.gesture==1 ? .81:-.57)*inspect;
            if(p.motion==ATTACK || p.motion==WORK)
            {
                double time=Animation.actionPhase(p.frame);
                double windup=Math.max(0,1-4*Math.abs(time-.25));
                // Attack recovery follows through before returning to guard.
                double recovery=p.motion==ATTACK && time>.5 ? .27*Math.sin((time-.5)*Math.PI*2):0;
                angle+=swing*(p.motion==WORK ? 1.72:1.28)-windup*(p.motion==WORK ? 1.52:1.08)+recovery;
            }
            if(p.finish!=0) angle+=swing*.52*switch(p.finish) {
                case 1 -> .68;
                case 2 -> -2.6;
                case 3 -> -.23;
                case 4 -> 1.7;
                default -> -1.4;
            };
            // The hand turns a rigid weapon. Only projection shortens its silhouette.
            double length = t == Worker ? 17 : tagr ? 25 : 26;
            angle += (tagr ? .33 : .16) * (1-swing);
            double forward = Math.cos(angle);
            double down = Math.sin(angle);
            double ax = fx*forward, ay = .52*fy*forward + down;
            double nx = -fx*down, ny = forward - .52*fy*down;
            double u = x + length*ax + side*fy*3;
            double v = y + length*ay - side*fx*3*.52;
            line(g,INK,5,x,y,u,v);
            line(g,tagr || t==Worker ? 0xc68a54:0xe1f2eb,2.7,x,y,u,v);
            if (p.repair) {
                var hammer = (Graphics2D)g.create();
                hammer.translate(u,v);
                hammer.rotate(Math.atan2(v-y,u-x));
                box(hammer,INK,-5,-9,10,18);
                box(hammer,0x596378,-3,-7,6,14);
                box(hammer,0xd1e4ed,-3,-7,6,3);
                box(hammer,BRASS,-4,-2,8,4);
                hammer.dispose();
                if (swing > .65) {
                    for (int i = -1; i<=1; i++)
                        line(g,GOLD,1.8,u+i*5,v-5,u+i*10,v-8-swing*4);
                }
            }
            else if(tagr || t==Worker)
            {
                // Project the edge and poll in the same swinging plane as the haft.
                // Keep the steel spine visible when that plane is edge-on.
                line(g,INK,5,u-4*ax,v-4*ay,u+3*ax,v+3*ay);
                line(g,0x82919c,3,u-4*ax,v-4*ay,u+3*ax,v+3*ay);
                poly(g,INK,u-4*nx-3*ax,v-4*ny-3*ay,u+7*nx-7*ax,v+7*ny-7*ay,
                        u+8*nx+6*ax,v+8*ny+6*ay,u-4*nx+3*ax,v-4*ny+3*ay);
                poly(g,0x9daeb4,u-3*nx-2*ax,v-3*ny-2*ay,u+6*nx-5*ax,v+6*ny-5*ay,
                        u+7*nx+4*ax,v+7*ny+4*ay,u-3*nx+2*ax,v-3*ny+2*ay);
                line(g,PAPER,2,u+6*nx-5*ax,v+6*ny-5*ay,u+7*nx+4*ax,v+7*ny+4*ay);
            }
            else line(g,GOLD,2.6,x+3*ax-5*nx,y+3*ay-5*ny,x+3*ax+5*nx,y+3*ay+5*ny);
            if(inspect>.55 && p.gesture==1) {
                double d=.54+.22*Math.sin(p.stage*Math.PI/2);
                double a=x+(u-x)*d,b=y+(v-y)*d;
                line(g,INK,4,a-3,b+2,a+3,b-3);
                line(g,0xb39c89,2,a-2,b+1,a+3,b-2);
            }
        }
        if(inspect>0 && main && t.gesture==GamePrototype.Gesture.RIDER)
            line(g,0xe3aa68,1.8,x,y,fx*(p.gesture==1 ? 19:25),-20+7*fy);
        if(shield) {
            shield(g,ex,ey,x,y,fx,fy,inspect,t==Shield);
            return;
        }
        if (!main && t == Crossbow) {
            double u = x+fx*9, v = y+fy*4;
            double stringX = u-fx*4, stringY = v-fy*2;
            line(g,INK,6,x-fx*13,y-fy*6,u+fx*4,v+fy*2);
            line(g,0xb46436,3,x-fx*13,y-fy*6,u+fx*4,v+fy*2);
            for (int sign : new int[]{-1,1}) {
                double tipX = u-sign*fy*14-fx*4, tipY = v+sign*fx*7-fy*2;
                line(g,INK,5,u,v,tipX,tipY);
                line(g,0xbbc5d6,2,u,v,tipX,tipY);
                line(g,PAPER,1,tipX,tipY,stringX,stringY);
            }
        }
        else if(!main && bow)
        {
            double u=x-6*fx, w=11*fy;
            double tension=x-12*fx*swing-facing*(p.gesture==1 ? 9:4)*inspect;
            line(g,PAPER,1,u-w,y-15,tension,y);
            line(g,PAPER,1,u+w,y+15,tension,y);
            QuadCurve2D arc=new QuadCurve2D.Double(u-w,y-15,2*x-u,y,u+w,y+15);
            g.setStroke(new BasicStroke(4));
            g.setColor(color(INK)); g.draw(arc);
            g.setStroke(new BasicStroke(2));
            g.setColor(color(GOLD)); g.draw(arc);
            if(swing>0) line(g,PAPER,1.6,x-10*fx,y-5*fy,x+fx*12,y+6*fy);
            else if(inspect>.4 && p.gesture==2)
                line(g,0xefcf9e,1.6,tension-facing*7,y+6,x+facing*10,y-2);
        }
        oval(g,INK,x,y,3.7,3.7);
        oval(g,tagr ? 0x996445:0xeaac72,x,y,2.7,2.7);
    }

    private static boolean hasShield(Pose p) {
        return p.look<140 && (p.type==Shield || p.type==Captain || p.type==Guard);
    }

    static void shield(Graphics2D g,double elbowX,double elbowY,double wristX,double wristY,
                               double fx,double fy,double inspect,boolean heavy) {
        double x=elbowX*.32+wristX*.68+fy*1.9+fx*.6;
        double y=elbowY*.32+wristY*.68-.9;
        // The shield tilts slightly outward. Turn its face with the forearm;
        // from the side the rim remains, not a second full face on the back.
        double facing=fy*.94-fx*.34;
        double w=1.6+Math.abs(facing)*5.5;
        Graphics2D plate=(Graphics2D)g.create();
        plate.translate(x,y);
        if (heavy) plate.scale(1.48,1.66);
        plate.rotate(-fx*.13+fy*.08+inspect*.08);
        boolean front=facing>=0;
        poly(plate,INK,-w-1.6,-7.5,0,-10,w+1.6,-7.5,w+1,4,0,11,-w-1,4);
        poly(plate,front ? BRASS:0x776259,-w,-7,0,-8.5,w,-7,w,4,0,9,-w,4);
        poly(plate,front ? 0x264574:0x45323a,-w+1.3,-5.7,0,-7,w-1.3,-5.7,w-1.3,3.5,0,7.2,-w+1.3,3.5);
        if(front && w>4.5) {
            line(plate,0xffda73,1.3,0,-5,0,5);
            line(plate,0xffca73,1.3,-2.8,-1.7,2.8,-1.7);
            diamond(plate,GOLD,0,-.8,1.8);
        } else if(!front && w>4.5) {
            line(plate,0x9e795c,1.4,-w+.8,-3.6,w-.8,-2.1);
            line(plate,0x9e795c,1.4,-w+.8,1.4,w-.8,3.2);
        }
        plate.dispose();
    }

    private static void priestFace(Graphics2D g,double fx,double fy,double blink,int look) {
        double a=fx*3.2;
        int hair=new int[]{0x7d3e2e,0x8a4329,0xb46841,0x5e3531,0x86503b}[Math.floorMod(look,5)];
        int silk=PixelArt.shade(hair,32);
        if(fy<-.52) {
            poly(g,INK,-10,-8,-4,-13,4,-13,10,-9,11,0,11-fx*3,8,13-fx*4,17,7,20,
                    3,16,-4,18,-10,18,-8,13,-12,9,-10,1);
            poly(g,hair,-9,-7,-4,-12,4,-12,9,-8,10,0,10-fx*2,8,11-fx*4,16,7,18,
                    3,14,-4,17,-9,16,-7,13,-11,8,-9,1);
            for(int i=-2;i<=2;i++)
                line(g,i<0 ? silk:0x4c2639,.9,i*2.4,-8,i*3-fx*2,12-Math.abs(i));
            return;
        }
        poly(g,INK,-10,-8,-4,-13,4,-13,10,-9,11,0,13-fx*3,15,9-fx*2,18,
                6-fx*2,11,4,6,-4,6,-7,12,-9,17,-13,16,-10,7);
        poly(g,hair,-9,-7,-4,-12,4,-12,9,-8,10,0,12-fx*3,15,9-fx*2,17,
                7-fx*2,11,4,5,-4,5,-8,12,-9,16,-12,15,-9,7);
        double w=6.6-Math.abs(fx)*1.45;
        poly(g,0x8d4e4b,a-w,-4,a+w,-4,a+w,2,a+4.3,6,a+2.7,8,a-.2,9,a-3.1,7.6,a-w,2);
        poly(g,0xe4a37c,a-w+.7,-3.4,a+4.9,-4,a+4.7,2.3,a+2.7,6.4,a-.3,7.8,a-3.1,6.8,a-w+.7,2);
        poly(g,0xf5c49e,a-w+.5,-3.6,a+2.6,-3.8,a+.2,-1,a-2.1,-.1,a-w+.8,2.1);
        for(int side:new int[]{-1,1}) {
            if(side*fx>.85) continue;
            double x=a+side*2.8;
            line(g,0x512d40,.66,x-1.6,-1.35,x+1.6,-1.7);
            if(blink<.6) {
                line(g,0x442d46,1.05,x-1.7,.1,x+1.67,-.38);
                poly(g,0xf0cdac,x-1.8,.72,x-.5,.2,x+1.42,.51,x+.9,1.32,x-.8,1.5);
                box(g,0x625e48,x-.2,.47,.86,1.04);
            } else line(g,0x542a3c,.7,x-1.56,.81,x+1.61,.62);
        }
        line(g,0xb76f58,.57,a+fx*.8,1.5,a+fx*1.6,3.5);
        line(g,0x834354,.73,a-1.7,5.55,a+1.62,5.32);
        line(g,0xf5ae8a,.55,a-.8,6.08,a+.74,6.03);
        for(int side:new int[]{-1,1}) {
            poly(g,hair,side*3,-10,side*8.6,-9,side*9.4,-3,side*7.9,5,side*10-fx*2,14,
                    side*8.15-fx*2,15.4,side*6.8,4.5,side*5.25,-3.4);
            line(g,silk,.76,side*6.7,-8.4,side*8.1,-1.6);
            line(g,silk,.72,side*8.1,-1.6,side*7.55,6.5);
            line(g,0xbe7860,.65,side*7.55,6.5,side*9.15-fx*2,13.6);
            diamond(g,0xf3cb93,side*6.45+a*.3,4.2,1.15);
        }
        line(g,0xdec594,.77,-7,-5.7,a,-4.7);
        line(g,0xdec594,.77,a,-4.7,7,-5.7);
        diamond(g,0xf1ba87,a,-4.55,1.5);
    }

    static GamePrototype faceType(GamePrototype type) {
        return type==Militia ? Worker:type;
    }

    static int facePreset(GameEntity e) {
        if(e.origin.Alignment!=Race.Human || e.origin==Captain || e.origin==Priest) return -1;
        return (int)Math.floorMod(73L*e.id,9360L);
    }

    // The small sprite and the close-up share a face. Militia wear an open
    // helmet over the same features, without replacing the worker's face.
    static void head(Graphics2D g, GamePrototype t, double fx, double fy, double blink,int look)
    {
        head(g,t,fx,fy,blink,look,-1);
    }

    static void head(Graphics2D g,GamePrototype t,double fx,double fy,double blink,int look,int preset) {
        if(t==Priest) {
            priestFace(g,fx,fy,blink,look);
            return;
        }
        boolean militia=t==Militia;
        t=faceType(t);
        boolean tagr=t.Alignment==Race.Tagr || look/10==2, hood=t.bow() || t==Priest,
                helm=t==Shield || t==Guard || t==Captain || t==Sapper || t==Warden;
        boolean scout=t==Scout;
        int variant=look%5;
        int beard=preset<0 ? -1:preset%13;
        int features=preset/13;
        int eyes=preset<0 ? 0:features%5;
        double noseShape=preset<0 ? 0:(features/5%4-1.5)*.8;
        double chin=preset<0 ? 0:features/20%3-.9;
        double brow=preset<0 ? 0:(features/60%3-1)*.52;
        int hairline=preset<0 ? -1:features/180%4;
        boolean bald=hairline==3;
        int hair=new int[]{hair(t),0x652e1d,0xc17c37,0x38212a,0x958173}[variant], mid=tagr ? 0x915e3c:scout ? 0xb18555:0xd08b5f;
        int lit=tagr ? 0xd89051:scout ? 0xe9b86c:0xffbc7b;
        int dark=tagr ? 0x553139:0x86453a, deep=0x341e28;
        if(look>=100)
        {
            mid=PixelArt.shade(mid,new int[]{0,-25,10,-9,16}[variant]);
            lit=PixelArt.shade(lit,new int[]{0,-18,8,-10,13}[variant]);
        }
        if(tagr) g.scale(1.13,1.04);
        double a=fx*3.4;
        if(hood || t==Captain)
        {
            poly(g,INK,-10,-4,-7,-9,6,-9,10,-3,10,12,4,9,-4,9,-11,13,-9,4);
            poly(g,hair,-9,-3,7,-4,9,10,3,7,-3,8,-9,11);
        }
        poly(g,INK,-9,-3,-7,-8,-2,-10,5,-9,9,-5,9,3,6,8,2,11,-4,10,-8,6);
        poly(g,bald ? mid:hair,-8,-4,-5,-9,4,-9,8,-5,8,3,5,8,0,10,-6,8,-8,5);
        if(bald)
        {
            poly(g,lit,-8,-4,-5,-8,2,-8,3,-6,-2,-5);
            poly(g,dark,4,-8,8,-5,8,3,4,8,2,7,5,1);
        }
        if(fy>-.5)
        {
            double w=7-1.6*Math.abs(fx);
            double j=tagr ? 6.4:4.7+chin;
            for(int s:new int[]{-1,1})
            {
                if(s*fx>.85) continue;
                poly(g,dark,a+s*(w-1),0,a+s*(w+1.6),-.5,a+s*w,4.7,a+s*(w-1),4.5);
            }
            poly(g,dark,a-w,-4,a+w,-4,a+w,2,a+j,7,a+2,9.5,a-2,9,a-j,7,a-w,3);
            poly(g,mid,a-w,-4,a+4,-3,a+3,.5,a+1,3,a+3,6,a+2+chin*.4,8.5,a-2-chin*.4,8.5,a-j,6,a-w,2);
            poly(g,lit,a-w,-4,a+1,-2,a-2,-.8,a-w+1,-.4);
            poly(g,lit,a-w,1.5,a-1.6,2.4,a-3.5,4.5,a-w+1,4);
            poly(g,0x603326,a-j,4.5,a-1.2,4.4,a-3.6,5.1,a-4.1,7);
            poly(g,0x562831,a+2,4.5,a+w,2,a+4.5,6,a+3,6.8);
            for(int s:new int[]{-1,1})
            {
                if(s*fx>.85) continue;
                double x=a+s*(3.25-Math.abs(fx)*.9);
                poly(g,deep,x-s*2,-.2,x+s*2.9,-1.7,x+s*1.6,1.4,x-s*1.6,1.7);
                line(g,hair,tagr ? 1.8:1,x-s*1.6,-.65+brow,x+s*2,-1.6-brow);
                if(blink<1)
                {
                    poly(g,0xffddb4,x-s*1.4,1.15,x+s*1.5,.1,x+s,1.3,x,1.65);
                    int iris=scout ? 0x2fc470:tagr ? 0xf18622:switch(eyes) {
                        case 1 -> 0x537993; // blue
                        case 2 -> 0x526d42; // green
                        case 3 -> 0x727d86; // grey
                        case 4 -> 0x806039; // hazel
                        default -> 0x50302a; // brown
                    };
                    if(preset<0 && !scout && !tagr) iris=0x281f26;
                    box(g,iris,x-.55+.4*fx,.45,1.2,1.1);
                    box(g,PAPER,x+.25,.47,.45,.45);
                    if(blink>0)
                    {
                        box(g,dark,x-1.6,-.6,3.3,blink*2.35);
                        line(g,deep,.42,x-1.6,blink*1.5,x+1.6,blink*1.5-.3);
                    }
                }
                else line(g,dark,.8,x-1.7,1,x+1.7,1);
                line(g,0x8e4731,.4,x-s*.65,2,x+s*1.8,1.55);
            }
            double nose=a+(1.9+noseShape*.65)*fx;
            poly(g,dark,a,-.7,nose+1.6,3.8+noseShape,nose-.4,4.3+noseShape,nose-1.5,3.4);
            poly(g,lit,a-1,-1,nose,2.2,nose+.4,3.4+noseShape,nose-1.3,3.3);
            if(hairline==1) {
                poly(g,hair,a-w,-4.7,a+.6,-4.5,a-1.7,-2.5,a-4.9,-2.2,a-w,-.95);
            }
            else if(hairline==2) {
                poly(g,hair,a+w,-4.5,a-1.5,-4.3,a+1.6,-2.2,a+3.4,-3,a+w,-1.1);
                line(g,hair,.9,a+w-1,-2,a+w-1,2.3);
            }
            if(beard>0)
                facialHair(g,beard,a,j,hair,dark,bald);
            else if(beard<0 && (t==Guard || t==Worker || t==Chief) && (look<100 || variant!=3))
            {
                poly(g,hair,a-w,1,a-4,5,a,4,a+4,5,a+w,1,a+5,9,a+1,11.5,a-5,9);
                for(int i=-4;i<2;++i)
                    line(g,t==Worker ? 0xbd6732:0x5d4034,.5,a+i,6,a+i+.6,8+(i&1));
            }
            line(g,deep,.8,a-2,6,a+2.6,5.6);
            if(t==Captain || scout)
            {
                line(g,0xa44736,.65,a-1.9,5.7,a+1.5,5.35);
                line(g,0xf6a166,.55,a-.9,6.6,a+1,6.5);
            }
            if(tagr) for(int s:new int[]{-1,1})
                poly(g,0xffdb94,a+s*3,6.5,a+s*3.8,3.6,a+s*4.4,6);
            if(t==Captain)
            {
                line(g,0x90352c,.5,a-5.3,-1.8,a-4,4);
                for(int i=0;i<5;i++)
                {
                    oval(g,0x652821,a-8+i*.35,5+i*1.72,1.5,1.4);
                    line(g,0xda6432,.69,a-9.3+i*.35,4+i*1.72,a-8+i*.35,5+i*1.72);
                }
            }
            if(scout) for(int i=0;i<3;i++) diamond(g,0x94d461,a-6+i,2+i*.55,.6);
        }
        if(helm)
        {
            poly(g,INK,-10,0,-9,-7,-4,-11,3,-11,9,-7,10,-1,a,-2);
            poly(g,0x445470,-9,-1,-8,-7,-3,-10,3,-10,8,-6,9,-1,a,-3);
            poly(g,0x8ba1ac,-8,-1,-8,-6,-3,-10,0,-10,a,-3.3);
            poly(g,0xffd18a,-8,-2,-8,-6,-3,-10,-6,-5,-6,-3);
            poly(g,0x232e4a,a,-4,3,-10,8,-6,9,-1);
            line(g,0xc17b35,1.6,-9,-1.2,a,-3.6);
            line(g,0xffe895,.6,-9,-1.9,a,-4.2);
            line(g,0xab6534,1.4,a,-3.6,9,-2);
            for(int s:new int[]{-1,1})
            {
                int c=s<0 ? 0x82786c:0x293249;
                poly(g,c,s*9,-3,s*7,-2,s*6,7,s*9,4);
                diamond(g,0xe9ba64,s*7.7,.1,.91);
            }
            if(t==Captain)
            {
                poly(g,0x572723,0,-9,-4-fx*9,-16,-11-fx*6,-12,-7-fx*7,-19,0,-18,3,-13);
                poly(g,0xc65a21,0,-9,-4-fx*9,-16,-9-fx*6,-14,-6-fx*7,-18,0,-17,2,-13);
                line(g,GOLD,1.3,0,-12,-5-fx*6,-16);
                line(g,0xf89a2e,1,-1,-17,-8-fx*5,-17);
            }
            if(t==Warden)
            {
                for(int i=-1;i<=1;i++)
                    poly(g,GOLD,i*5-3,-8,i*7,-15-Math.abs(i),i*5+3,-8);
                diamond(g,0x729eeb,0,-9,2);
            }
            if(variant%2==1)
            {
                poly(g,INK,-3,-9,1,-16,8,-14,2,-11,2,-9);
                poly(g,variant==1 ? BRASS:0x74afbc,-2,-10,1,-15,6,-14,0,-12);
            }
            if(variant>=2) line(g,variant==4 ? 0x885735:GOLD,1.3,0,-10,a,-2);
            diamond(g,GOLD,a,-4,2);
            diamond(g,0x703125,a,-4,1);
        }
        else if(t==Worker)
        {
            if(variant>0 && !bald) line(g,hair,2,-7,4,-5,7+variant);
            if(militia) {
                militiaHelmet(g,fx,fy);
                return;
            }
            if(bald) return;
            oval(g,INK,-fx,-5,12,3);
            oval(g,0xdb973d,-fx,-6,12,2.8);
            poly(g,0xba7135,-8,-6,-6,-12,0,-14,6,-12,8,-5);
            poly(g,0x784327,0,-14,6,-12,8,-5,0,-6);
            if(variant!=0) line(g,cloth(t,look),2,-7,-7,7,-7);
            if(variant%2==0) poly(g,0xead46b,4,-8,7,-15,9,-15,7,-9);
            line(g,0xffdd85,1.25,-6,-11,1,-13);
            line(g,0x533023,1.7,-8,-7,7,-7);
            line(g,0xffd373,.65,-11,-6,-4,-5);
        }
        else if(hood)
        {
            poly(g,INK,-11,11,-11,-4,-7,-11,1,-14,9,-9,11,0,10,12,a+6,-2,a,-4,a-6,-2);
            poly(g,cloth(t,look),-10,9,-10,-4,-6,-10,1,-13,8,-8,10,0,9,10,a+6,-3,a,-5,a-6,-3);
            poly(g,0x9b13232c,1,-13,8,-8,10,0,9,10,a+6,-3,a,-5);
            line(g,scout ? 0xbce578:0x81d0c3,1,-9,0,a,-5);
            if(scout)
            {
                for(int s:new int[]{-1,1})
                {
                    poly(g,0x79932c,s*6,-6,s*14,-15,s*11,-6,s*8,-3);
                    line(g,0xf1e691,.7,s*6,-5,s*12,-12);
                    poly(g,0x396037,s*6,-7,s*8,-15,s*4,-10,s*5,-5);
                }
                diamond(g,0xffd686,a,-5,2);
            }
        }
        else {
            poly(g,0x302629,-8,-3,-6,-10,-3,-9,0,-15,4,-12,8,-5);
            line(g,0xa22d28,2.5,-8,-3,8,-4);
            line(g,0xe25b29,.75,-8,-4,3,-5);
            if(t==Chief)
            {
                poly(g,0xce5434,-5,-7,-10,-16,-4,-13,0,-19,5,-11,4,-6);
                poly(g,0x822320,-5,-7,-6,-13,-2,-10,0,-17,1,-7);
                diamond(g,GOLD,a,-4,2);
            }
            line(g,BRASS,1.4,-8,2,-8,4);
        }
    }

    private static void facialHair(Graphics2D g,int style,double a,double jaw,int hair,int shadow,boolean bald) {
        double left=a-jaw,right=a+jaw;
        switch(style) {
            case 1 -> line(g,hair,1.05,a-2.2,5,a+2.2,5); // pencil moustache
            case 2 -> poly(g,hair,a-4,6.1,a-2,4.2,a+2,4.2,a+4,6.1,a,5.3); // chevron
            case 3 -> {
                line(g,hair,1.3,a-2.8,5,a+2.8,5);
                line(g,hair,1.15,a-2.8,5,a-3.9,3.8);
                line(g,hair,1.15,a+2.8,5,a+3.9,3.8);
            }
            case 4 -> poly(g,hair,a-1.3,7,a+1.3,7,a+.3,11.4,a-1,10.3); // goatee
            case 5 -> {
                poly(g,hair,a-2,4.5,a+2,4.5,a+3,7.4,a+1.6,10.1,a-1.6,10.1,a-3,7.4,
                        a-1.5,6.5,a+1.5,6.5,a+1.7,5.7,a-1.7,5.7);
            }
            case 6 -> {
                line(g,hair,1.15,left,4.9,left+.9,7.3);
                line(g,hair,1.15,left+.9,7.3,a,9.3);
                line(g,hair,1.15,a,9.3,right-.9,7.3);
                line(g,hair,1.15,right-.9,7.3,right,4.9);
            }
            case 7 -> {
                for(int sign:new int[]{-1,1})
                {
                    double y=bald ? 4:3;
                    double x=a+sign*(jaw-.45);
                    poly(g,hair,x-sign*.6,y,x+sign*.8,y-.5,x+sign*.6,7.4,x-sign*1.9,7.6);
                }
            }
            case 8 -> {
                for(int x=-4;x<=4;x++)
                    for(int y=6;y<=9;y++)
                        if((x+y)%2==0 && Math.abs(x)+y<=11)
                            box(g,shadow,a+x+.2,y,.6,.65);
            }
            default -> {
                double tip=style==9 ? 9.5:style==10 ? 11.6:14.5;
                poly(g,hair,left-.1,4.2,a-2,6.9,a,7.3,a+2,6.9,right+.1,4.2,right,9,
                        a+2.6,tip,a,style==12 ? tip-3:tip+.8,a-2.6,tip,left,9);
                line(g,PixelArt.shade(hair,22),.55,a-2.2,8.2,a-1.1,tip-.5);
                if(style==11) line(g,BRASS,.8,a-2.2,tip-2,a+2.2,tip-2);
                if(style==12) {
                    line(g,BRASS,.65,a-3.1,tip-1.5,a-1.5,tip-1.5);
                    line(g,BRASS,.65,a+1.5,tip-1.5,a+3.1,tip-1.5);
                }
            }
        }
    }

    private static void militiaHelmet(Graphics2D g,double fx,double fy) {
        double a=fx*2;
        poly(g,INK,-11,-5,-9,-10,-5,-14,3,-15,8,-12,11,-5,a,-4);
        poly(g,0x596573,-10,-6,-8,-10,-5,-13,3,-14,8,-11,10,-6,a,-5);
        poly(g,0x9ca8a7,-9,-7,-7,-10,-4,-13,2,-13,a,-7);
        poly(g,0x353c47,2,-13,8,-11,10,-6,a,-5,a,-7);
        int rim=fy>=0 ? 0xb38b58:0x796853;
        line(g,rim,1.3,-10,-5.4,a,-5.2);
        line(g,rim,1.3,a,-5.2,10,-5.8);
        if(fy>=0) {
            line(g,0xd1ae76,.75,-8,-6.2,a,-6);
        }
    }

    BufferedImage portrait(GamePrototype type, int tick)
    {
        return portrait(type,tick,0);
    }

    BufferedImage portrait(GameEntity e,int tick)
    {
        return portrait(e,tick,SideColors.PLAYERS);
    }

    BufferedImage portrait(GameEntity e, int tick, SideColors colors) {
        if (GuardVisual.supports(e)) {
            var key=new GuardVisual.Portrait(Math.floorMod(tick/5,Animation.POSES),Regalia.health(e));
            return guardFaces.computeIfAbsent(key,GuardVisual.Portrait::render);
        }
        if (ArcherVisual.supports(e)) return ArcherVisual.portrait(e,tick,colors);
        if (WorkerVisual.supports(e)) {
            var key=new WorkerPortrait(WorkerVisual.identity(e.id),WorkerVisual.damage(e),e.origin==Militia,
                    WorkerVisual.paint(e,colors),Math.floorMod(tick,84));
            return workerFaces.computeIfAbsent(key,WorkerPortrait::render);
        }
        return e.origin != Trebuchet && Kingdom.human(e) ? Regalia.face(e,tick):portrait(e.origin,tick,look(e));
    }

    BufferedImage recruitPortrait(GamePrototype type, Mission m, SideColors colors) {
        if (type==Guard && m.faction==0) {
            return guardFaces.computeIfAbsent(new GuardVisual.Portrait(0,0),GuardVisual.Portrait::render);
        }
        if (type==Archer && m.faction==0) return ArcherVisual.recruitPortrait(colors.inWorld(m,m.TheHuman),0);
        // The Worker type is shared by the factions; only the human recruit uses the new rig.
        if (WorkerVisual.supports(type) && m.faction==0) {
            var key=new WorkerPortrait(0,0,type==Militia,colors.inWorld(m,m.TheHuman),0);
            return workerFaces.computeIfAbsent(key,WorkerPortrait::render);
        }
        return portrait(type,0);
    }

    private BufferedImage portrait(GamePrototype type,int tick,int look)
    {
        int frame=tick%84;
        BufferedImage[] frames=faces.computeIfAbsent(java.util.Arrays.asList(Types).indexOf(type)*32+look,t -> new BufferedImage[84]);
        if(frames[frame]!=null) return frames[frame];
        if(type==Priest) return frames[frame]=LeifPortrait.draw(null,frame,look,0);
        BufferedImage image=new BufferedImage(72,72,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=PixelArt.pixels(image);
        grad(g,0x1d1922,0x272238,0,0,144,144);
        light(g,0xe3e46b23,15,54,102);
        light(g,0x696978a5,130,100,78);
        if (type == Trebuchet) {
            g.translate(72,126);
            g.scale(1.9,1.9);
            Siege.draw(g,.8,.6,frame*Math.PI/42,0,false);
            g.dispose();
            return frames[frame]=PixelArt.finish(image,2);
        }
        double nod=Math.sin(frame*Math.PI/42);
        g.translate(72,73+nod*1.45);
        double size=4.05;
        g.scale(size,size);
        int coat=cloth(type,look);
        poly(g,INK,-23,18,-15,11,-6,9,7,9,17,12,22,18,0,21);
        poly(g,coat,-23,19,-15,12,-7,9,6,9,17,12,22,19,0,21);
        for(int s:new int[]{-1,1})
        {
            poly(g,0x161b29,s*4,11,s*14,9,s*19,13,s*14,14,s*12,18,s*8,18);
            poly(g,s<0 ? 0x847267:0x414763,s*5,11,s*14,9.6,s*18,12,s*11,14);
            line(g,s<0 ? GOLD:0x817462,.7,s*7,11,s*14,9.6);
            line(g,BRASS,.8,s*4,15,s*11,12);
            diamond(g,GOLD,s*10,13,1.25);
        }
        poly(g,INK,-9,5,8,6,10,12,0,17,-10,11);
        poly(g,0x64362c,-5,5,5,5,5,11,0,13,-5,9);
        poly(g,coat,-10,10,-2,13,8,10,3,14,0,15);
        diamond(g,GOLD,0,15,2.2);
        diamond(g,0x854230,0,15,1);
        g.rotate(nod*.018);
        double blink=Math.max(0,1-Math.abs(frame-66)/3.);
        head(g,type,.28+nod*.045,.95,blink,look);
        g.dispose();
        return frames[frame]=PixelArt.finish(image,6);
    }
}
