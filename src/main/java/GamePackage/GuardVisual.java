package GamePackage;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import static GamePackage.FootmanPose.Clip;
import static GamePackage.GameEntity.Motion;
import static GamePackage.GamePrototype.Guard;

/** Production entry point for the approved T1 Guard, not the experimental preview scene. */
final class GuardVisual {
    static final int WIDTH=204, HEIGHT=135, ANCHOR_X=102, ANCHOR_Y=105;
    private static final double SOURCE_HEIGHT=162;

    record Frame(int angle, Clip clip, int phase, int wounds, boolean diagonal) {
        BufferedImage render() {
            double step=Gait.distance(diagonal ? 2:0)/1.5;
            var pose=new FootmanPose(clip,phase,wounds,step);
            var original=new FootmanPrototype(pose,angle,Game.PITCH*SOURCE_HEIGHT/HEIGHT)
                    .draw(FootmanPrototype.Kit.FULL);
            var image=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_ARGB);
            var g=Art.brush(image);
            g.drawImage(original,0,0,WIDTH,HEIGHT,null);
            g.dispose();
            return image;
        }
    }

    static boolean supports(GameEntity e) {
        return e.origin==Guard && (e.location.world==null || Kingdom.human(e));
    }

    static Frame sample(GameEntity e,Camera camera) { return sample(e,camera,0); }

    static Frame sample(GameEntity e,Camera camera,int finishing) {
        var world=e.location.world;
        int now=world==null ? 0:world.m.tick;
        double fraction=camera==null ? 0:camera.tickFraction();
        int angle=camera==null ? e.shownFacing:camera.unitFacing(e);
        int wounds=Regalia.health(e);
        if(Gait.moving(e)) {
            int frame=Gait.frame(Gait.progress(e,fraction));
            return new Frame(angle,Clip.RUN,frame,wounds,Gait.diagonal(e.movedir*2));
        }
        if(e.motion==Motion.ATTACK) {
            int phase=Animation.actionPose(e,fraction);
            // Follow-through is presentation only, and never changes the contact phase.
            int offset=phase>=8 ? Math.min(finishing,15-phase):0;
            return new Frame(angle,Clip.ATTACK,phase+offset,wounds,false);
        }
        if(e.hurtUntil>now) {
            int frame=Math.clamp((int)(2*(8-e.hurtUntil+now+fraction)),0,15);
            return new Frame(angle,Clip.HURT,frame,wounds,false);
        }
        if(e.motion==Motion.WALK) {
            return new Frame(angle,Clip.RUN,Math.floorMod(e.walkFrame,Animation.WALK_SAMPLES),wounds,false);
        }
        return new Frame(angle,Clip.IDLE,IdleAct.pose(e,now).breath(),wounds,false);
    }

    static Frame preview(int direction,Motion motion,int phase) {
        Clip clip=switch(motion) {
            case WALK -> Clip.RUN;
            case ATTACK -> Clip.ATTACK;
            default -> Clip.IDLE;
        };
        int frame=clip==Clip.RUN ? phase*(Animation.WALK_SAMPLES/Animation.POSES):phase;
        return new Frame(Math.floorMod(direction,16),clip,frame,0,false);
    }

    record Portrait(int phase,int wounds) {
        BufferedImage render() {
            var sprite=new Frame(3,Clip.IDLE,phase,wounds,false).render();
            var image=new BufferedImage(160,160,BufferedImage.TYPE_INT_RGB);
            var g=Art.brush(image);
            Art.grad(g,0x443545,0x161b29,0,0,160,160);
            Art.oval(g,0x3defa962,84,66,74,62);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(sprite,0,0,160,160,77,25,127,75,null);
            g.dispose();
            return image;
        }
    }
}
