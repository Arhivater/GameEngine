package GamePackage;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;
import static GamePackage.GamePrototype.*;

class SaveGame {
    static final int MAGIC=0x54455349, VERSION=1;
    final Path directory, slot;

    SaveGame(Path directory)
    {
        this.directory=directory;
        slot=directory.resolve("mission.sav");
    }

    private void replace(Path file, byte[] data) throws IOException
    {
        Files.createDirectories(directory);
        Path temp=Files.createTempFile(directory,"tesil-",".tmp");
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
            for(int n:new int[]{MAGIC,VERSION,m.tick,m.wave,m.nextWave,m.training,m.delivered,
                    m.recruited,m.stage,m.cameraX,m.cameraY,m.TheHuman.Gold,m.TheHuman.Wood})
                out.writeInt(n);
            out.writeInt(m.queue.size());
            for(GamePrototype type:m.queue) out.writeInt(Arrays.asList(Types).indexOf(type));
            List<GameEntity> all=m.entities();
            out.writeInt(all.size());
            for(GameEntity e:all)
            {
                Picker cargo=e.cargo();
                for(int n:new int[]{Arrays.asList(Types).indexOf(e.origin),e.x,e.y,e.HitPoints,
                        e.tx,e.ty,e.cadre,e.movedir,e.facing,e.motion.ordinal(),e.duration,
                        e.cooldown,e.blocked,e.wave,e.walkFrame,all.indexOf(e.target),all.indexOf(e.source),
                        all.indexOf(e.opponent),cargo==null ? 0:cargo instanceof GoldPicker ? 1:2})
                    out.writeInt(n);
            }
            out.writeInt(m.selected.size());
            for(GameEntity e:m.selected) out.writeInt(all.indexOf(e));
            out.writeLong(checksum(data.toByteArray(),data.size()));
        }
        return data.toByteArray();
    }

    Mission load() throws IOException
    {
        if(Files.size(slot)>100000) throw new IOException();
        return decode(Files.readAllBytes(slot));
    }

    private static int read(DataInputStream in, int min, int max) throws IOException
    {
        int value=in.readInt();
        if(value<min || value>max) throw new IOException();
        return value;
    }

    static Mission decode(byte[] bytes) throws IOException
    {
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes)))
        {
            if(bytes.length<16 || in.readInt()!=MAGIC || in.readInt()!=VERSION) throw new IOException();
            Mission m=new Mission(false);
            m.tick=read(in,0,Integer.MAX_VALUE-Mission.INTERVAL);
            m.wave=read(in,0,m.tick);
            m.nextWave=read(in,m.tick+1,m.tick+Mission.INTERVAL);
            m.training=read(in,0,Mission.TRAIN);
            m.delivered=read(in,0,3);
            m.recruited=read(in,0,m.tick);
            m.stage=read(in,0,3);
            m.cameraX=read(in,0,1500);
            m.cameraY=read(in,0,1500);
            m.TheHuman.Gold=read(in,0,Integer.MAX_VALUE);
            m.TheHuman.Wood=read(in,0,Integer.MAX_VALUE);
            int queued=read(in,0,4);
            for(int i=0;i<queued;++i)
            {
                GamePrototype type=Types[read(in,0,Types.length-1)];
                if(!Arrays.asList(Mission.Recruits).contains(type)) throw new IOException();
                m.queue.add(type);
            }
            int count=read(in,2,Map.SIZE*Map.SIZE);
            int[][] links=new int[count][3];
            List<GameEntity> all=new ArrayList<>();
            for(int i=0;i<count;++i)
            {
                GamePrototype type=Types[read(in,0,Types.length-1)];
                GameEntity e=m.add(type,read(in,0,24),read(in,0,24));
                all.add(e);
                if(type==Keep) m.keep=e;
                if(type==Camp) m.camp=e;
                e.HitPoints=read(in,1,type.HitPointsMax);
                e.tx=read(in,-1,24);
                e.ty=read(in,-1,24);
                e.cadre=read(in,0,36);
                e.movedir=read(in,-1,7);
                e.facing=read(in,0,15);
                e.motion=GameEntity.Motion.values()[read(in,0,GameEntity.Motion.values().length-1)];
                e.duration=read(in,e.cadre,36);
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
                    p.amount=p.maxamount;
                }
            }
            if(m.keep==null || m.camp==null) throw new IOException();
            for(int i=0;i<count;i++)
            {
                GameEntity e=all.get(i);
                if(links[i][0]>=0) e.target=all.get(links[i][0]);
                if(links[i][1]>=0) e.source=all.get(links[i][1]);
                if(links[i][2]>=0) e.opponent=all.get(links[i][2]);
            }
            int selected=read(in,0,count);
            for(int i=0;i<selected;i++) m.selected.add(all.get(read(in,0,count-1)));
            if(in.available()!=8 || in.readLong()!=checksum(bytes,bytes.length-8)) throw new IOException();
            return m;
        } catch(IllegalArgumentException ex) { throw new IOException(ex); }
    }
}
