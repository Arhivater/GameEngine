package GamePackage;

import java.awt.image.BufferedImage;

import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;
import static GamePackage.Mission.Command.BUILD;
import static GamePackage.Mission.Command.GATHER;
import static GamePackage.Mission.Command.HOLD;
import static GamePackage.Mission.Command.RETURN;
import static GamePackage.WorkerPose.Action;
import static GamePackage.WorkerPose.Prop;

/** Read-only adapter from live orders to the worker's spatial pose. */
final class WorkerVisual {
    private static final int WHEEL_SAMPLES = 48;

    record Frame(Action action, int frame, double phase, double stride, int grade, boolean loaded, Prop prop,
                 Prop cargo, boolean cart, double wheelTravel, boolean torch, boolean militia,
                 int identity, int damage, int facing, TeamLivery paint) {
        WorkerPose pose() {
            return new WorkerPose(action, phase, stride, loaded, damage, grade);
        }

        BufferedImage render() {
            boolean relicHandoff=action==Action.INSTALL || action==Action.LOAD;
            boolean harvesting=action==Action.CHOP || action==Action.MINE;
            // The loose or ritual crystal is painted by Workshop until the simulation hands it over.
            // Likewise, ordinary cargo is either in the hands or in the cart, not in both.
            Prop visibleProp=relicHandoff ? Prop.NONE:prop;
            Prop visibleCargo=relicHandoff || action==Action.UNLOAD || harvesting && !cart ? Prop.NONE:cargo;
            return WorkerArt.render(pose(), facing, WorkerArt.Layer.EQUIPPED, visibleProp, paint,
                    identity, damage, militia, wheelTravel, visibleCargo, cart, torch);
        }
    }

    private record Work(Action action, Prop prop) {}

    static boolean supports(GamePrototype type) {
        return type==Worker || type==Militia;
    }

    static boolean supports(GameEntity actor) {
        return supports(actor.origin) && (actor.location.world==null || Kingdom.human(actor));
    }

    static int identity(int entityId) {
        return (int)Math.floorMod(73L*entityId,9360L);
    }

    static int damage(GameEntity actor) {
        // Mobilization mutates the unit type, not the person or their wounds.
        int max=Worker.HitPointsMax;
        return Math.clamp(4-(4*actor.HitPoints+max-1)/max,0,3);
    }

    static TeamLivery paint(GameEntity actor, SideColors colors) {
        if (actor.location.world==null) return TeamLivery.BLUE;
        return colors.inWorld(actor.location.world.m,actor.owner);
    }

    private static Prop cargo(GameEntity actor, Mission m) {
        var cargo=actor.cargo();
        if (cargo instanceof GoldPicker) return Prop.GOLD;
        if (cargo instanceof WoodPicker) return Prop.WOOD;
        if (m!=null && m.logistics.carrier==actor) return Prop.CRYSTAL;
        return Prop.NONE;
    }

    private static boolean building(GameEntity actor, Mission.Order order) {
        if (order==null || order.target()==null) return false;
        GameEntity target=order.target();
        return target.location==actor.location && target.building>0 &&
                (order.command()==BUILD || order.command()==GATHER && target.origin==Shaft) &&
                actor.x==target.doorX() && actor.y==target.doorY();
    }

    private static Work work(GameEntity actor, Mission.Order order, boolean building, Prop cargo) {
        if (building) return new Work(Action.BUILD, Prop.HAMMER);
        if (actor.motion==WORK && Repair.repairing(actor)) {
            return new Work(Repair.restoring(actor) ? Action.RESTORE:Action.REPAIR, Prop.HAMMER);
        }
        if (actor.workTime>0 && order!=null) {
            switch (order.command()) {
                case DIG, EXIT: return new Work(Action.DIG, Prop.PICK);
                case SHORE: return new Work(Action.SHORE, Prop.HAMMER);
                case SEARCH: return new Work(Action.SEARCH, Prop.PICK);
                case LAMP: return new Work(Action.LAMP, Prop.LANTERN);
                case CARRY: return new Work(Action.LOAD, Prop.CRYSTAL);
                case INSTALL: return new Work(Action.INSTALL, Prop.CRYSTAL);
                default: break;
            }
        }
        if (actor.motion!=WORK) return null;
        GameEntity goal=actor.opponent!=null ? actor.opponent:actor.target;
        if (goal==null && order!=null) goal=order.target();
        if (goal!=null) {
            if (goal.origin==Pine) return new Work(Action.CHOP, Prop.AXE);
            if (goal.origin==Mine || goal.origin==Shaft) return new Work(Action.MINE, Prop.PICK);
            if (goal.origin==Keep || goal.origin==Camp) return new Work(Action.UNLOAD, cargo);
        }
        if (order!=null && order.command()==RETURN) return new Work(Action.UNLOAD, cargo);
        // A manual render fixture may have WORK without a world target.
        return new Work(Action.MINE, Prop.PICK);
    }

    private static int workFrame(GameEntity actor, Mission m, Mission.Order order,
                                 boolean building, double fraction) {
        if (building) {
            GameEntity target=order.target();
            int progress=Math.max(0,target.origin.buildTime()-target.building);
            return (int)((Math.floorMod(progress,Mission.SECOND)+fraction)*Animation.POSES/Mission.SECOND);
        }
        if (actor.motion==WORK) return Animation.actionPose(actor,fraction);
        int duration=switch(order.command()) {
            case INSTALL -> m.rules.get(Scenario.Key.INSTALL);
            case DIG -> m.rules.get(Scenario.Key.DIG);
            case SHORE -> m.rules.get(Scenario.Key.SHORE);
            default -> m.rules.get(Scenario.Key.WORK);
        };
        return Math.clamp((int)((duration-actor.workTime+fraction)*Animation.POSES/duration),0,Animation.POSES-1);
    }

    private static int movementFacing(GameEntity actor) {
        return GameEntity.direction(Map.dx[actor.movedir],Map.dy[actor.movedir]);
    }

    private static int facing(GameEntity actor, Camera camera, Mission.Order order,
                              boolean building) {
        if (building) {
            var target=order.target();
            int angle=GameEntity.direction(target.centerX()-actor.centerX(),target.centerY()-actor.centerY());
            return camera==null ? angle:camera.facing(angle);
        }
        // Fixtures without a camera deliberately specify the model angle.
        return camera==null ? actor.shownFacing:camera.unitFacing(actor);
    }

    static int healingFrame(GameEntity actor, Mission m, double fraction) {
        if (m==null) return -1;
        for (var healer : actor.owner.PlayerEntity) {
            if (healer==actor || healer.motion!=HEAL || healer.location!=actor.location) continue;
            var ability=Healing.ability(m,healer);
            boolean direct=ability!=null && healer.patient==actor
                    && healer.distanceTo(actor)<=ability.range() && healer.location.line(healer.x,healer.y,actor.x,actor.y);
            boolean field=ability==null && healer.owner==m.TheHuman && healer.origin.canHeal()
                    && m.battle.side(healer)!=1 && healer.distanceTo(actor)<=3
                    && healer.location.line(healer.x,healer.y,actor.x,actor.y);
            if (direct || field) return Animation.actionPose(healer,fraction);
        }
        return -1;
    }

    private static double wheel(GameEntity actor, boolean moving, double progress) {
        double travel=actor.wheelDistance;
        if (moving) {
            travel+=(progress-Gait.progress(actor,0))*Gait.distance(movementFacing(actor));
        }
        // The small cached wheel texture needs angular phase, not lifetime distance.
        double sample=WorkerArt.WHEEL_CIRCUMFERENCE/WHEEL_SAMPLES;
        return Math.floorMod(Math.round(travel/sample),WHEEL_SAMPLES)*sample;
    }

    static Frame sample(GameEntity actor, Camera camera, SideColors colors) {
        return sample(actor,camera,colors,false);
    }

    static Frame sample(GameEntity actor, Camera camera, SideColors colors, boolean ignoreNewHurt) {
        var m=actor.location.world==null ? null:actor.location.world.m;
        int now=m==null ? 0:m.tick;
        double fraction=camera==null ? 0:camera.tickFraction();
        var order=actor.order;
        boolean moving=Gait.moving(actor), militia=actor.origin==Militia, cart=!militia && actor.transport==1;
        boolean building=!moving && !militia && building(actor,order);
        var cargo=cargo(actor,m);
        boolean loaded=cargo!=Prop.NONE;
        var prop=militia ? Prop.SPEAR:actor.torch ? Prop.TORCH:Prop.NONE;
        int frame=0, count=Animation.POSES;
        double stride=0, travel=0;
        Action action=Action.IDLE;

        if (moving || actor.motion==WALK) {
            action=cart ? Action.CART:loaded ? Action.CARRY:Action.WALK;
            double progress=moving ? Gait.progress(actor,fraction):actor.walkFrame/(double)Animation.WALK_SAMPLES;
            count=Animation.WALK_SAMPLES;
            frame=Gait.frame(progress);
            stride=moving ? Gait.distance(movementFacing(actor)):Landscape.TILE;
            if (cart) travel=wheel(actor,moving,progress);
        } else {
            Work work=militia ? null:work(actor,order,building,cargo);
            int heal=healingFrame(actor,m,fraction);
            if (work!=null) {
                action=work.action();
                prop=work.prop();
                frame=workFrame(actor,m,order,building,fraction);
            } else if (actor.motion==ATTACK && militia) {
                action=Action.ATTACK;
                frame=Animation.actionPose(actor,fraction);
            } else if (!ignoreNewHurt && actor.hurtUntil>now) {
                action=Action.HURT;
                frame=Math.clamp((int)((8-actor.hurtUntil+now+fraction)*Animation.POSES/8.),0,Animation.POSES-1);
            } else if (actor.motion==HEAL || heal>=0) {
                action=Action.HEAL;
                frame=actor.motion==HEAL ? Animation.actionPose(actor,fraction):heal;
            } else {
                var idle=IdleAct.pose(actor,now);
                frame=idle.breath();
                if (cart) action=Action.CART;
                else if (actor.torch) action=Action.TORCH;
                else if (order!=null && order.command()==HOLD && militia) action=Action.HOLD;
                else if (!loaded && !militia && idle.gesture()!=0) {
                    action=idle.gesture()==1 ? Action.STRETCH:Action.WIPE;
                    frame=idle.stage();
                }
            }
            if (cart) travel=wheel(actor,false,0);
        }

        return new Frame(action, frame, frame/(double)count, stride,moving ? Gait.riseDelta(actor):0, loaded, prop, cargo, cart, travel,
                actor.torch, militia, identity(actor.id), damage(actor),
                facing(actor,camera,order,building), paint(actor,colors));
    }

    static Frame preview(GamePrototype type, int angle, GameEntity.Motion motion, int frame) {
        boolean militia=type==Militia;
        Action action=switch(motion) {
            case WALK -> Action.WALK;
            case WORK -> Action.MINE;
            case ATTACK -> militia ? Action.ATTACK:Action.IDLE;
            case HEAL -> Action.HEAL;
            default -> Action.IDLE;
        };
        int samples=action==Action.WALK ? Animation.WALK_SAMPLES:Animation.POSES;
        int sample=action==Action.WALK ? frame*(Animation.WALK_SAMPLES/Animation.POSES):frame;
        var prop=militia ? Prop.SPEAR:action==Action.MINE ? Prop.PICK:Prop.NONE;
        return new Frame(action, sample, sample/(double)samples, action==Action.WALK ? Gait.distance(angle):0, 0,
                false, prop, Prop.NONE, false, 0, false, militia, 0, 0, angle, TeamLivery.BLUE);
    }
}
