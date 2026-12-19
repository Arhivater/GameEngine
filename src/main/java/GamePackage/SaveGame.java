package GamePackage;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;
import static GamePackage.GamePrototype.*;

class SaveGame {
    static final int MAGIC=0x54455349, VERSION=16;
    final Path directory,slot,legacy,previous,v3,v5,v6,v7,v8,v9,v10,v11,v12,v13,v14,v15;

    SaveGame(Path directory)
    {
        this.directory=directory;
        v3=directory.resolve("crossing-v3.sav");
        previous=directory.resolve("crossing-v4.sav");
        v5=directory.resolve("crossing-v5.sav");
        v6=directory.resolve("crossing-v6.sav");
        v7=directory.resolve("crossing-v7.sav");
        v8=directory.resolve("crossing-v8.sav");
        v9=directory.resolve("crossing-v9.sav");
        v10=directory.resolve("crossing-v10.sav");
        v11=directory.resolve("crossing-v11.sav");
        v12=directory.resolve("crossing-v12.sav");
        v13=directory.resolve("crossing-v13.sav");
        v14=directory.resolve("crossing-v14.sav");
        v15=directory.resolve("crossing-v15.sav");
        slot=directory.resolve("crossing-v16.sav");
        legacy=directory.resolve("mission.sav");
    }

    void replace(Path file, byte[] data) throws IOException
    {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp=Files.createTempFile(file.toAbsolutePath().getParent(),"tesil-",".tmp");
        try {
            try(FileOutputStream stream=new FileOutputStream(temp.toFile()))
            {
                stream.write(data);
                stream.getFD().sync();
            }
            // Never truncate the old slot, even on a file system without atomic moves.
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    boolean legacyOnly()
    {
        return !Files.exists(slot) && !Files.exists(v15) && !Files.exists(v14) && !Files.exists(v13) && !Files.exists(v12) && !Files.exists(v11) && !Files.exists(v10) && !Files.exists(v9) && !Files.exists(v8) && !Files.exists(v7) && !Files.exists(v6) && !Files.exists(v5) && !Files.exists(previous) && !Files.exists(v3) && (Files.exists(legacy) || Files.exists(directory.resolve("crossing-v2.sav")));
    }

    boolean fullScreen()
    {
        try {
            return Files.readString(directory.resolve("screen.txt")).equals("full");
        } catch(IOException ex) { return false; }
    }

    void fullScreen(boolean full) throws IOException
    {
        replace(directory.resolve("screen.txt"),(full ? "full":"window").getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    void save(Mission m) throws IOException
    {
        if(m.won || m.lost) throw new IOException("Миссия завершена");
        byte[] bytes=encode(m);
        decode(bytes);
        replace(slot,bytes);
    }

    private static long checksum(byte[] bytes, int length)
    {
        CRC32 crc=new CRC32();
        crc.update(bytes,0,length);
        return crc.getValue();
    }

    static byte[] encode(Mission m) throws IOException
    {
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(data))
        {
            for(int n:new int[]{MAGIC,VERSION,Rules.GEOMETRY,
                    m.layout==null ? 0:m.layout.authored ? m.layout.terraced ? 3:2:Skirmish.GENERATION,m.layout==null ? 0:m.layout.seed,m.nextId,m.GameMap.width,m.GameMap.height})
                out.writeInt(n);
            out.writeInt(m.keep.width());
            out.writeUTF(m.terrain()==null ? "":m.terrain().source());
            for(int n:new int[]{m.rallyX,m.rallyY,m.supplies,m.tick,m.wave,m.nextWave,m.training,m.delivered,
                    m.recruited,m.stage,m.cameraX,m.cameraY,m.TheHuman.Gold,m.TheHuman.Wood})
                out.writeInt(n);
            out.writeInt(m.cameraTurn);
            Frontier f=m.world;
            out.writeInt(m.battle.rng);out.writeInt(m.battle.rolls);out.writeInt(m.battle.speed);
            out.writeInt(m.enemy.Gold);out.writeInt(m.enemy.Wood);out.writeInt(f.lastX);out.writeInt(f.lastY);out.writeInt(f.lastLayer);
            out.writeInt(f.layer);
            for(Map map:new Map[]{m.GameMap,f.cave})
            {
                out.writeInt(f.cameraX[map.depth]); out.writeInt(f.cameraY[map.depth]);
                for(byte[] row:map.floor) out.write(row);
                for(int side=0;side<2;side++) { out.write(map.memory[side]);out.write(map.objects[side]); }
            }
            for(Sites.Deposit d:m.sites.deposits) { out.writeInt(d.gold); out.writeInt(d.known); }
            out.writeInt(m.queue.size());
            for(GamePrototype type:m.queue) out.writeUTF(type.id());
            List<GameEntity> all=m.entities();
            // The ruined hall keeps its ID for pending orders, but owns no map cells.
            if (!m.keep.alive()) all.add(m.keep);
            java.util.IdentityHashMap<GameEntity,Integer> ids=new java.util.IdentityHashMap<>();
            for(int i=0;i<all.size();i++) ids.put(all.get(i),i);
            out.writeInt(all.size());
            for(GameEntity e:all)
            {
                out.writeUTF(e.origin.id()); out.writeInt(e.id);
                out.writeInt(e.owner==m.TheHuman ? 0:e.owner==m.enemy ? 1:2);
                out.writeInt(e.location.depth);out.writeInt(e.rotation);out.writeInt(e.building);
                out.writeBoolean(e.plinth);out.writeBoolean(e.auto);
                out.writeInt(e.x); out.writeInt(e.y); out.writeInt(e.HitPoints);
                out.writeInt(e.militiaUntil);out.writeInt(e.musterReady);
                if (e == m.keep && e.owner==m.enemy) out.writeInt(e.capturedTier);
                if (e == m.keep && !e.alive()) out.writeInt(e.destroyedAt);
                if (e.origin == Ruins) out.writeInt(e.workTime);
                if(!e.mobile()) continue;
                out.writeInt(e.hurtUntil);out.writeInt(e.poisonUntil);
                out.writeBoolean(e.torch);out.writeInt(e.transport);
                out.writeInt(e.protectedUntil);out.writeInt(e.rootUntil);out.writeInt(e.slowUntil);out.writeInt(e.aimX);out.writeInt(e.aimY);
                for(int n:e.sourceIds) out.writeInt(n);
                for(int n:e.strength) out.writeInt(n);
                Picker cargo=e.cargo();
                for(int n:new int[]{e.shownFacing,e.patrolX,e.patrolY,
                        e.tx,e.ty,e.cadre,e.movedir,e.facing,e.motion.ordinal(),e.duration,
                        e.cooldown,e.blocked,e.wave,e.walkFrame,ids.getOrDefault(e.target,-1),ids.getOrDefault(e.source,-1),
                        ids.getOrDefault(e.opponent,-1),cargo==null ? 0:cargo instanceof GoldPicker ? 1:2})
                    out.writeInt(n);
                if(cargo!=null) out.writeInt(cargo.amount);
                out.writeInt(e.workTime);out.writeInt(e.mineId);
                out.writeInt(e.blockedGates.size());
                for(int gate:new java.util.TreeSet<>(e.blockedGates)) out.writeInt(gate);
                out.writeInt(e.pathX); out.writeInt(e.pathY); out.writeInt(e.pathRange);
                out.writeInt(e.path==null ? 0:e.path.size());
                if(e.path!=null) for(int step:e.path) out.writeByte(step);
                writeOrder(out,e.order,ids);
                out.writeInt(e.orders.size());
                for(Mission.Order order:e.orders) writeOrder(out,order,ids);
            }
            for(GameEntity producer:m.producers) out.writeInt(all.indexOf(producer));
            m.logistics.write(out,all);
            out.writeInt(f.gates.size());
            for(Frontier.Gate gate:f.gates)
            {
                out.writeInt(gate.x);out.writeInt(gate.y);out.writeInt(gate.busy);
                out.writeInt(ids.getOrDefault(gate.mine,-1));
                out.writeInt(gate.retry[0]);out.writeInt(gate.retry[1]);
            }
            out.writeInt(ids.getOrDefault(m.leader,-1));
            out.writeInt(ids.getOrDefault(m.inspected,-1));
            out.writeInt(m.selected.size());
            for(GameEntity e:m.selected) out.writeInt(all.indexOf(e));
            for(int i=0;i<10;i++)
            {
                List<GameEntity> group=m.groups.get(i);
                if(group==null) { out.writeInt(-1);continue; }
                out.writeInt((int)group.stream().filter(GameEntity::alive).count());
                for(GameEntity e:group) if(e.alive()) out.writeInt(ids.get(e));
            }
            out.writeInt(m.battle.roots.size());
            for(var r:m.battle.roots)
            {
                out.writeInt(r.x());out.writeInt(r.y());out.writeInt(r.depth());out.writeBoolean(r.vertical());
                out.writeInt(r.length());out.writeInt(r.end());out.writeInt(r.source());out.writeInt(r.owner());
            }
            m.rules.write(out);
            for(Map map:new Map[]{m.GameMap,f.cave}) for(short cell:map.silhouettes) out.writeShort(cell);
            for(Map map:new Map[]{m.GameMap,f.cave}) for(int until:map.traces) out.writeInt(until);
            m.aftermath.write(out);
            m.technology.write(out,all);
            for (GameEntity e : all) {
                if (e.origin.healing != null) {
                    out.writeInt(e.mana);
                    out.writeInt(ids.getOrDefault(e.patient, -1));
                }
            }
            for (GameEntity e : all)
                if (e.origin == Worker || e.origin == Militia) out.writeBoolean(e.autoRepair);
            out.writeInt(m.playerLivery.saveId);
            out.writeLong(checksum(data.toByteArray(),data.size()));
        }
        return data.toByteArray();
    }

    private static void writeOrder(DataOutputStream out, Mission.Order order,
                                   java.util.IdentityHashMap<GameEntity,Integer> ids) throws IOException
    {
        if(order==null || order.target()!=null && !ids.containsKey(order.target()))
        {
            out.writeUTF("");
            return;
        }
        out.writeUTF(order.command().name());
        out.writeInt(order.layer());
        out.writeInt(order.x()); out.writeInt(order.y());
        out.writeInt(ids.getOrDefault(order.target(),-1));
    }

    private record Pending(GameEntity unit, boolean current, int kind,int layer, int x, int y, int id) {}

    private static void readOrder(DataInputStream in, GameEntity e, boolean current, int count,
                                  List<Pending> pending) throws IOException
    {
        String name=in.readUTF();
        if(name.isEmpty()) return;
        int kind=Mission.Command.valueOf(name).ordinal();
        pending.add(new Pending(e,current,kind,read(in,0,1),read(in,0,e.location.width-1),
                read(in,0,e.location.height-1),read(in,-1,count-1)));
    }

    Mission load() throws IOException
    {
        Path source=Files.exists(slot) ? slot:Files.exists(v15) ? v15:Files.exists(v14) ? v14:Files.exists(v13) ? v13:Files.exists(v12) ? v12:Files.exists(v11) ? v11:Files.exists(v10) ? v10:Files.exists(v9) ? v9:Files.exists(v8) ? v8:Files.exists(v7) ? v7:Files.exists(v6) ? v6:Files.exists(v5) ? v5:Files.exists(previous) ? previous:v3;
        if(Files.size(source)>2000000) throw new IOException();
        byte[] bytes=Files.readAllBytes(source);
        return decode(bytes,source.equals(v10));
    }

    private static int read(DataInputStream in, int min, int max) throws IOException
    {
        int value=in.readInt();
        if(value<min || value>max) throw new IOException();
        return value;
    }

    static Mission decode(byte[] bytes) throws IOException {
        return decode(bytes,false);
    }

    private static Mission decode(byte[] bytes,boolean preferMilitia) throws IOException {
        try {
            return decodeFormat(bytes,preferMilitia);
        } catch(IOException first) {
            // The two feature branches each used a different development v10.
            if(bytes.length<16 || java.nio.ByteBuffer.wrap(bytes).getInt(4)!=10) throw first;
            return decodeFormat(bytes,!preferMilitia);
        }
    }

    private static Mission decodeFormat(byte[] bytes,boolean militiaV10) throws IOException
    {
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes)))
        {
            if(bytes.length<16 || java.nio.ByteBuffer.wrap(bytes).getLong(bytes.length-8)!=checksum(bytes,bytes.length-8)
                    || in.readInt()!=MAGIC) throw new IOException();
            int version=read(in,3,VERSION);
            boolean camera=version>=11 || version==10 && !militiaV10;
            boolean muster=version>=11 || version==10 && militiaV10;
            if(in.readInt()!=(version==3 ? 3:Rules.GEOMETRY)) throw new IOException();
            int generator=version==3 ? 0:read(in,0,version>=8 ? 3:version>=5 ? 2:Skirmish.GENERATION);
            int seed=version==3 ? 0:in.readInt();
            int nextId=in.readInt(),width=in.readInt(),height=in.readInt();
            if(width!=height || generator>=2 && width!=112 || generator==0 && width!=Crossing.WIDTH) throw new IOException();
            int hallSize = version >= 14 ? in.readInt() : 3;
            if (hallSize != 3 && hallSize != Keep.width) throw new IOException("Размер ратуши");
            String source=version>=9 ? in.readUTF():"";
            TerrainLayout terrain=source.isEmpty() ? generator==3 ? TerrainLayout.terraces():null:TerrainLayout.parse(source);
            Mission m=generator==0 ? new Mission(false,terrain,hallSize):
                    new Mission(generator>=2 ? new Skirmish(generator==3,terrain):new Skirmish(width,seed,terrain));
            m.hallSize = hallSize;
            m.rallyX=read(in,0,width-1);
            m.rallyY=read(in,0,height-1);
            m.supplies=read(in,0,(1<<m.caches().length)-1);
            m.tick=read(in,0,Integer.MAX_VALUE-Mission.INTERVAL);
            m.wave=read(in,0,m.tick);
            m.nextWave=read(in,m.tick+1,m.tick+Mission.INTERVAL);
            m.training=read(in,0,Trebuchet.trainTime());
            m.delivered=read(in,0,3);
            m.recruited=read(in,0,m.tick);
            m.stage=read(in,0,3);
            m.cameraX=read(in,camera ? -Game.WORLD_W:0,width*Landscape.TILE);
            m.cameraY=read(in,camera ? -Game.WORLD_H:0,height*Landscape.TILE);
            m.TheHuman.Gold=read(in,0,Integer.MAX_VALUE);
            m.TheHuman.Wood=read(in,0,Integer.MAX_VALUE);
            m.cameraTurn=!camera ? 0:version>=15 ? read(in,0,Camera.STEPS-1):read(in,0,3)*Camera.QUARTER;
            Frontier f=m.world;
            m.battle.rng=in.readInt();m.battle.rolls=in.readInt();m.battle.speed=read(in,1,2);
            if(version>=4) m.enemy.Gold=read(in,0,Integer.MAX_VALUE);
            m.enemy.Wood=read(in,0,Integer.MAX_VALUE);f.lastX=in.readInt();f.lastY=in.readInt();f.lastLayer=read(in,0,1);
            f.layer=read(in,0,1);
            for(Map map:new Map[]{m.GameMap,f.cave})
            {
                f.cameraX[map.depth]=read(in,camera ? -Game.WORLD_W:0,width*60);
                f.cameraY[map.depth]=read(in,camera ? -Game.WORLD_H:0,height*60);
                for(byte[] row:map.floor) in.readFully(row);
                for(int side=0;side<2;side++) { in.readFully(map.memory[side]);in.readFully(map.objects[side]); }
            }
            for(Sites.Deposit d:m.sites.deposits) { d.gold=read(in,0,10000); d.known=read(in,0,3); }
            int queued=read(in,0,4);
            for(int i=0;i<queued;++i)
            {
                GamePrototype type=GamePrototype.type(in.readUTF());
                if(!Arrays.asList(Mission.Recruits).contains(type) && type!=Priest && type!=Warden && type!=Sapper && type!=Rider && type!=Flyer && type.advancedProducer()==null) throw new IOException();
                m.queue.add(type);
            }
            if (m.training > m.trainingTime()) throw new IOException();
            int count=read(in,2,width*height*2);
            List<Pending> pending=new ArrayList<>();
            int[][] links=new int[count][3];
            List<GameEntity> all=new ArrayList<>();
            for(int i=0;i<count;++i)
            {
                GamePrototype type=GamePrototype.type(in.readUTF());
                int id=read(in,1,nextId-1);
                Player player=new Player[]{m.TheHuman,m.enemy,m.nature}[read(in,0,2)];
                Map map=read(in,0,1)==0 ? m.GameMap:f.cave;
                int angle=read(in,0,3),building=read(in,0,type.buildTime());
                boolean plinth=in.readBoolean(),automatic=in.readBoolean();
                int x = read(in,0,width-1), y = read(in,0,height-1);
                int hp = read(in,version>=14 && type==Keep ? 0 : 1,type==Keep ? 920:type.HitPointsMax);
                if (type==Keep && (m.keep!=null || player==m.nature || map!=m.GameMap
                        || x+m.hallSize>width || y+m.hallSize>height)) throw new IOException("Неверная застава");
                GameEntity e = hp==0 ? new GameEntity(type,map,player,x,y,angle,true)
                        : m.spawn(type,map,player,x,y,angle);
                e.building=building;e.plinth=plinth;e.auto=automatic;
                e.id=id;
                all.add(e);
                if(type==Keep) m.keep=e;
                if(type==Camp) m.camp=e;
                e.HitPoints=hp;
                if(muster)
                {
                    e.militiaUntil=read(in,type==Militia ? m.tick+1:0,type==Militia ? m.tick+Mobilization.DURATION:0);
                    e.musterReady=read(in,0,type==Keep || type==Camp ? m.tick+Mobilization.COOLDOWN:0);
                }
                else if(type==Militia) throw new IOException();
                if (type==Keep && player==m.enemy) {
                    if (version<14) throw new IOException();
                    e.capturedTier=read(in,1,3);
                }
                if (hp==0) e.destroyedAt=read(in,0,m.tick);
                if (type==Ruins) {
                    if (version<14 || m.ruins!=null || player!=m.nature || map!=m.GameMap) throw new IOException();
                    m.ruins=e;
                    e.workTime=read(in,0,Integer.MAX_VALUE);
                }
                if(!e.mobile()) continue;
                if(version>=6) { e.hurtUntil=in.readInt();e.poisonUntil=in.readInt(); }
                e.torch=in.readBoolean();e.transport=read(in,0,e.worker() ? 3:0);
                e.protectedUntil=in.readInt();e.rootUntil=in.readInt();e.slowUntil=in.readInt();
                if(version>=5)
                {
                    e.aimX=read(in,-1,width-1);e.aimY=read(in,-1,height-1);
                    for(int j=0;j<3;j++) e.sourceIds[j]=read(in,0,nextId-1);
                    for(int j=0;j<3;j++) e.strength[j]=read(in,0,100);
                }
                else java.util.Arrays.fill(e.sourceIds,in.readInt());
                e.shownFacing=read(in,0,15);
                e.patrolX=read(in,0,width-1);
                e.patrolY=read(in,0,height-1);
                e.tx=read(in,-1,width-1);
                e.ty=read(in,-1,height-1);
                e.cadre=read(in,0,3600);
                e.movedir=read(in,-1,7);
                e.facing=read(in,0,15);
                e.motion=GameEntity.Motion.values()[read(in,0,GameEntity.Motion.values().length-1)];
                e.duration=read(in,e.cadre,3600);
                if(e.motion==GameEntity.Motion.WALK && (e.movedir<0 || e.duration==0)) throw new IOException();
                e.cooldown=read(in,0,GameEntity.HEAL_TIME);
                e.blocked=read(in,0,5);
                e.wave=read(in,0,m.wave);
                e.walkFrame=read(in,0,m.tick);
                for(int j=0;j<3;j++) links[i][j]=read(in,-1,count-1);
                int cargo=read(in,0,e.worker() ? 2:0);
                if(cargo!=0)
                {
                    Picker p=(Picker)e.getAbility(cargo==1 ? "GoldPicker":"WoodPicker");
                    p.amount=read(in,1,100);
                }
                e.workTime=read(in,0,10000);
                if(version>=5) e.mineId=read(in,0,nextId-1);
                if(version>=5)
                    for(int j=read(in,0,100);j>0;j--) e.blockedGates.add(read(in,0,width*height-1));
                e.pathX=read(in,-1,width-1);
                e.pathY=read(in,-1,height-1);
                e.pathRange=read(in,0,width);
                int steps=read(in,0,width*height);
                if(steps>0) e.path=new java.util.ArrayDeque<>();
                while(steps-->0)
                {
                    int dir=in.readUnsignedByte();
                    if(dir>7) throw new IOException();
                    e.path.add(dir);
                }
                readOrder(in,e,true,count,pending);
                int orders=read(in,0,64);
                while(orders-->0) readOrder(in,e,false,count,pending);
            }
            m.nextId=nextId;
            if(m.keep==null || m.camp==null || m.buildingsLeft()==0) throw new IOException();
            for(int i=0;i<count;i++)
            {
                GameEntity e=all.get(i);
                if(!e.mobile()) continue;
                if(links[i][0]>=0) e.target=all.get(links[i][0]);
                if(links[i][1]>=0) e.source=all.get(links[i][1]);
                if(links[i][2]>=0) e.opponent=all.get(links[i][2]);
            }
            for(Pending p:pending)
            {
                Mission.Order order=new Mission.Order(Mission.Command.values()[p.kind],p.x,p.y,
                        p.id<0 ? null:all.get(p.id),p.layer);
                if(p.current) p.unit.order=order;
                else p.unit.orders.add(order);
            }
            for(int i=0;i<queued;i++) m.producers.add(all.get(read(in,0,count-1)));
            m.logistics.read(in,all,version);
            f.gates.clear();
            int gates=read(in,0,100);
            while(gates-->0)
            {
                int x=read(in,0,width-1),y=read(in,0,height-1),busy=in.readInt(),i=read(in,-1,count-1);
                var gate=f.gate(x,y,i<0 ? null:all.get(i));
                gate.busy=busy;
                if(version>=5) { gate.retry[0]=in.readInt();gate.retry[1]=in.readInt(); }
            }
            int leader=read(in,-1,count-1),inspected=read(in,-1,count-1);
            if(leader>=0) m.leader=all.get(leader);
            if(inspected>=0) m.inspected=all.get(inspected);
            int selected=read(in,0,128);
            for(int i=0;i<selected;i++) m.selected.add(all.get(read(in,0,count-1)));
            for(int i=0;i<10;i++)
            {
                int n=read(in,-1,128);
                if(n<0) continue;
                List<GameEntity> group=new ArrayList<>();
                while(n-->0) group.add(all.get(read(in,0,count-1)));
                m.groups.put(i,group);
            }
            if(version>=5)
            {
                for(int j=read(in,0,256);j>0;j--)
                    m.battle.roots.add(new Battle.Roots(read(in,0,width-1),read(in,0,height-1),read(in,0,1),
                            in.readBoolean(),read(in,1,3),in.readInt(),read(in,1,nextId-1),read(in,0,1)));
                m.rules.read(in);
                for(Map map:new Map[]{m.GameMap,f.cave})
                    for(int i=0;i<map.silhouettes.length;i++) map.silhouettes[i]=in.readShort();
                for(Map map:new Map[]{m.GameMap,f.cave})
                    for(int i=0;i<map.traces.length;i++) map.traces[i]=in.readInt();
            }
            else m.rules=new Scenario();
            if(version>=6) m.aftermath.read(in,m);
            if(version>=7) m.technology.read(in,all);
            if (m.keep.owner==m.enemy && (!m.trial || m.rival!=m.faction || !Kingdom.human(m.keep)))
                throw new IOException("Неверная сторона ратуши");
            if (m.ruins!=null && (m.keep.alive() || !Kingdom.human(m.keep) || m.keep.x!=m.ruins.x
                    || m.keep.y!=m.ruins.y || m.keep.rotation!=m.ruins.rotation
                    || m.ruins.workTime>=Repair.duration(m))) throw new IOException("Неверные руины ратуши");
            if(m.keep.HitPoints>m.keep.maxHealth()) throw new IOException("Неверное здоровье заставы");
            for (GameEntity e : all) {
                if (e.origin.healing == null) {
                    continue;
                }
                if (version < 12) {
                    e.auto = true;
                    continue;
                }
                e.mana = read(in, 0, e.origin.healing.capacity());
                int patient = read(in, -1, count - 1);
                if (patient >= 0) {
                    e.patient = all.get(patient);
                    if (e.motion != GameEntity.Motion.HEAL || e.patient.owner != e.owner || !e.patient.mobile()) {
                        throw new IOException("Недопустимая цель лечения");
                    }
                }
            }
            if (version >= 13) {
                for (GameEntity e : all)
                    if (e.origin == Worker || e.origin == Militia) e.autoRepair = in.readBoolean();
            }
            if(version>=16) m.playerLivery=TeamLivery.fromSave(in.readInt());
            if(in.available()!=8 || in.readLong()!=checksum(bytes,bytes.length-8)) throw new IOException();
            f.survey();
            return m;
        } catch(IllegalArgumentException | IndexOutOfBoundsException ex) { throw new IOException(ex); }
    }
}
