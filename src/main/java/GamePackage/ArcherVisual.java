package GamePackage;

import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import static GamePackage.ArcherPose.Action;
import static GamePackage.GameEntity.Motion.*;
import static GamePackage.GamePrototype.Archer;

/** Presentation adapter: one rig owns a live clip and the projectile's launch projection. */
final class ArcherVisual {
    record Frame(Action action, int frame, double phase, double stride, double grade,
                 int damage, int facing, TeamLivery fabric) {
        ArcherPose pose() {
            return new ArcherPose(action,phase,stride,grade,action==Action.SHOOT ? frame:0);
        }

        BufferedImage render() {
            return new ArcherArt(facing,pose(),fabric,damage).render(ArcherArt.Stage.EQUIPPED);
        }
    }

    record Launch(Point2D base, Point2D tip, boolean behind) {}

    private record Portrait(TeamLivery fabric, int damage, int frame) {
        BufferedImage render() {
            return ArcherArt.portrait(new ArcherPose(Action.IDLE,frame/(double)Animation.POSES,0,0,0),fabric,damage);
        }
    }

    private static final java.util.LinkedHashMap<Portrait,BufferedImage> portraits=
            new java.util.LinkedHashMap<>(24,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<Portrait,BufferedImage> entry) {
            return size()>56;
        }
    };

    static boolean supports(GameEntity actor) {
        return actor.origin==Archer && (actor.location.world==null || Kingdom.human(actor));
    }

    private static TeamLivery fabric(GameEntity actor, SideColors colors) {
        var world=actor.location.world;
        return world==null ? TeamLivery.BLUE:colors.inWorld(world.m,actor.owner);
    }

    static Frame sample(GameEntity actor, Camera camera, SideColors colors) {
        return sample(actor,camera,colors,false);
    }

    static Frame sample(GameEntity actor, Camera camera, SideColors colors, boolean ignoreNewHurt) {
        var m=actor.location.world==null ? null:actor.location.world.m;
        int now=m==null ? 0:m.tick;
        double fraction=camera==null ? 0:camera.tickFraction();
        int facing=camera==null ? actor.shownFacing:camera.unitFacing(actor);
        TeamLivery paint=fabric(actor,colors);
        int damage=Regalia.health(actor);
        if(Gait.moving(actor)) {
            int frame=Gait.frame(Gait.progress(actor,fraction));
            int world=GameEntity.direction(Map.dx[actor.movedir],Map.dy[actor.movedir]);
            return new Frame(Action.WALK,frame,frame/(double)Animation.WALK_SAMPLES,
                    Gait.distance(world),Gait.riseDelta(actor),damage,facing,paint);
        }
        if(actor.motion==ATTACK) {
            int shot=Math.clamp((int)BowArt.time(actor,fraction),0,BowArt.SAMPLES-1);
            return new Frame(Action.SHOOT,shot,shot/(double)BowArt.SAMPLES,0,0,damage,facing,paint);
        }
        int frame=0;
        Action action=Action.IDLE;
        if(!ignoreNewHurt && actor.hurtUntil>now) {
            action=Action.HURT;
            frame=Math.clamp((int)((8-actor.hurtUntil+now+fraction)*Animation.POSES/8.),0,Animation.POSES-1);
        } else {
            int healed=WorkerVisual.healingFrame(actor,m,fraction);
            if(actor.motion==HEAL || healed>=0) {
                action=Action.HEAL;
                frame=actor.motion==HEAL ? Animation.actionPose(actor,fraction):healed;
            } else {
                var idle=IdleAct.pose(actor,now);
                frame=idle.breath();
                if(idle.gesture()!=0) {
                    action=idle.gesture()==1 ? Action.STRETCH:Action.WIPE;
                    frame=idle.stage();
                }
            }
        }
        return new Frame(action,frame,frame/(double)Animation.POSES,0,0,damage,facing,paint);
    }

    static Frame preview(int direction, GameEntity.Motion motion, int frame) {
        Action action=switch(motion) {
            case WALK -> Action.WALK;
            case ATTACK -> Action.SHOOT;
            case HEAL -> Action.HEAL;
            default -> Action.IDLE;
        };
        int n=action==Action.WALK ? Animation.WALK_SAMPLES:action==Action.SHOOT ? BowArt.SAMPLES:Animation.POSES;
        int sample=Math.clamp(frame*(n/Animation.POSES),0,n-1);
        double stride=action==Action.WALK ? Gait.distance(direction):0;
        return new Frame(action,sample,sample/(double)n,stride,0,0,direction,TeamLivery.BLUE);
    }

    static BufferedImage portrait(GameEntity actor, int tick, SideColors colors) {
        int f=Math.floorMod(tick/5+actor.id,Animation.POSES);
        return portrait(new Portrait(fabric(actor,colors),Regalia.health(actor),f));
    }

    static BufferedImage recruitPortrait(TeamLivery fabric, int tick) {
        int f=Math.floorMod(tick/5,Animation.POSES);
        return portrait(new Portrait(fabric,0,f));
    }

    private static synchronized BufferedImage portrait(Portrait key) {
        return portraits.computeIfAbsent(key,Portrait::render);
    }

    static Launch launch(GameEntity actor, Camera camera) {
        int shot=BowArt.RELEASE-1;
        ArcherPose pose=new ArcherPose(Action.SHOOT,shot/(double)BowArt.SAMPLES,0,0,shot);
        var art=new ArcherArt(camera.unitFacing(actor),pose,TeamLivery.BLUE);
        return new Launch(art.project(pose.arrow),art.project(pose.tip),art.behind(pose.arrow.to(pose.tip,.35)));
    }
}
