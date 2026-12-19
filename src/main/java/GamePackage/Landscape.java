package GamePackage;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.GamePrototype.*;

class Landscape {
    static final int TILE=60;
    private static final int CHUNK=10*TILE, HALF=CHUNK/2;
    private final int riverX,riverCell;
    private final int[] bridges;
    private final java.util.List<InitialMap.Cell> surface;
    private final boolean[][] water;
    private final java.util.List<int[]> sconces=new java.util.ArrayList<>();
    private static final java.util.concurrent.ExecutorService painter=
            java.util.concurrent.Executors.newFixedThreadPool(2,r -> Thread.ofPlatform().daemon().name("Landscape").unstarted(r));
    private final java.util.concurrent.ConcurrentMap<Integer,BufferedImage> chunks=new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<Integer> pending=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.LinkedHashSet<Integer> recent=new java.util.LinkedHashSet<>();
    private final int columns,rows;
    private volatile boolean closed;
    void close() { closed=true;chunks.clear(); }
    private final Path2D road=new Path2D.Double();
    final BufferedImage chart;
    private final GameEntity keep,camp;
    private final java.util.List<GameEntity> scenery;

    Landscape(Mission m)
    {
        keep=m.keep; camp=m.camp;
        riverCell=m.layout==null ? Crossing.RIVER:m.layout.mid-1;
        riverX=(riverCell+1)*TILE;
        bridges=m.layout==null ? Crossing.bridges:m.layout.bridges;
        int[][] roads=m.layout==null ? Crossing.roads:m.layout.paths.toArray(int[][]::new);
        scenery=m.nature.PlayerEntity.stream().filter(e -> e.origin!=Ruins && !BuildingDamage.structure(e.origin)).toList();
        int w=m.GameMap.width,h=m.GameMap.height;
        // Snapshot the initial surface for the background painters.
        TerrainLayout plan=m.terrain();
        surface=plan==null ? java.util.List.of():plan.surfaceEdits;
        water=new boolean[surface.isEmpty() ? 0:w][];
        for(int x=0;x<water.length;x++) water[x]=m.GameMap.water[x].clone();
        columns=(w*TILE+CHUNK-1)/CHUNK;rows=(h*TILE+CHUNK-1)/CHUNK;
        chart=new BufferedImage(w*3,h*3,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=chart.createGraphics();
        box(g,0x423629,0,0,w*3,h*3);
        if(m.layout!=null || w==Crossing.WIDTH && h==Crossing.HEIGHT)
        {
            for(int[] path:roads)
            {
                road.moveTo(path[0]*TILE+30,path[1]*TILE+30);
                for(int i=2;i<path.length;i+=2)
                    road.lineTo(path[i]*TILE+30,path[i+1]*TILE+30);
            }
            Graphics2D small=(Graphics2D)g.create();
            small.scale(3./TILE,3./TILE);
            small.setColor(color(0x98633e));
            small.setStroke(new BasicStroke(120));
            small.draw(road);
            small.dispose();
            for(int bridge:bridges)
                for(int side:new int[]{-1,1})
                    for(int end:new int[]{bridge-1,bridge+2})
                        sconces.add(new int[]{riverX+side*93,end*TILE});
            for(int[] path:roads)
                for(int i=2;i<path.length;i+=2)
                {
                    int x=path[i],y=path[i+1];
                    if(Math.abs(x-riverCell)<3 || m.layout==null && x>=23 && x<=46 && y>=37 && y<=45) continue;
                    sconces.add(new int[]{x*TILE+77,y*TILE-28});
                }
            if(m.layout!=null)
            {
                Skirmish a=m.layout;
                for(int sign:new int[]{-1,1})
                    for(int offset:new int[]{-1,1})
                        sconces.add(new int[]{(a.west+sign*6)*TILE+30,(a.row+offset*4)*TILE+30});
            }
            else for(int[] p:new int[][]{{30,38},{34,44},{35,38},{25,44},{45,38},{44,44},{21,40},{48,35}})
                sconces.add(new int[]{p[0]*TILE+48,p[1]*TILE+32});
        }
        for(int x=0;x<w;x++)
            for(int y=0;y<h;y++)
                if(m.GameMap.water[x][y]) box(g,0x427896,3*x,3*y,3,3);
        for(GameEntity e:scenery)
        {
            box(g,e.origin==Pine ? 0x253c28:e.origin==Mine ? GOLD:0x685654,
                    e.x*3,e.y*3,e.origin.width*3,e.origin.height*3);
            if(e.origin==Mine) sconces.add(new int[]{e.centerX()*30+35,e.centerY()*30+23});
        }
        g.dispose();
        if (!Kingdom.human(keep))
            for(int side:new int[]{-1,1}) sconces.add(new int[]{keep.centerX()*30+side*54,keep.centerY()*30+48});
        sconces.add(new int[]{camp.centerX()*30-6,camp.centerY()*30+64});
    }

    // Painting the forest is expensive. Background jobs read the immutable
    // scenery and publish complete tiles only. The EDT owns the request set.
    void draw(Graphics2D g,Mission m)
    {
        Rectangle area=Camera.clip(g,m.GameMap);
        for(int j=area.y/CHUNK;j<rows && j*CHUNK<area.y+area.height;j++)
            for(int i=area.x/CHUNK;i<columns && i*CHUNK<area.x+area.width;i++)
            {
                int key=i+columns*j,ox=i*CHUNK,oy=j*CHUNK;
                recent.remove(key);recent.add(key);
                while(recent.size()>48) chunks.remove(recent.removeFirst());
                BufferedImage tile=chunks.get(key);
                if(tile!=null) g.drawImage(tile,ox,oy,null);
                else {
                    g.drawImage(chart,ox,oy,ox+CHUNK,oy+CHUNK,i*30,j*30,i*30+30,j*30+30,null);
                    if(pending.add(key)) painter.execute(()->{
                        try {
                            if(!closed) chunks.put(key,terrain(ox,oy));
                        } finally { pending.remove(key); }
                    });
                }
            }

    }

    boolean ready() { return pending.isEmpty(); }

    // Layer low-frequency patches with clusters of individual stones and blades.
    private static double noise(int x, int y, int scale)
    {
        int a=x/scale,b=y/scale;
        double u=x%scale/(double)scale,v=y%scale/(double)scale;
        return (hash(a,b)*(1-u)+hash(a+1,b)*u)*(1-v)
                +(hash(a,b+1)*(1-u)+hash(a+1,b+1)*u)*v;
    }

    private static double hash(int x, int y)
    {
        int n=(x*227+y*277)*49357;
        n=(n^(n>>>16))*1597334677;
        return (n&255)/255.-.5;
    }

    private BufferedImage terrain(int ox, int oy)
    {
        BufferedImage image=new BufferedImage(HALF,HALF,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=pixels(image);
        Random r=new Random(24L+oy*33L+ox);
        g.translate(-ox,-oy);
        for(int i=0;i<8;i++)
        {
            g.setStroke(new BasicStroke(143-i*15,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.setColor(new Color(29+i*30,0,0));
            g.draw(road);
        }
        for(int y=0;y<HALF;y++)
            for(int x=0;x<HALF;x++)
            {
                int u=x+ox/2,v=y+oy/2;
                double field=86*noise(u,v,52)+42*noise(u,v,16)+26*noise(u,v,4);
                double dirt=(image.getRGB(x,y)>>16&255)+field*1.6+noise(u,v,8)*53;
                int base=field>8 ? 0x524831:0x3e392c;
                if(dirt>86) base=dirt>145 ? 0x925c3e:0x66412f;
                if(Math.abs(u-riverX/2)<36) base=0x594036;
                image.setRGB(x,y,shade(base,(int)(field*.52)));
            }
        g.translate(ox,oy);
        // Only the centre of the old causeway is still paved.
        for(int y=0;y<CHUNK-10;y+=18)
            for(int x=(y/18%2)*14;x<CHUNK-16;x+=30)
            {
                if((image.getRGB(x/2+7,y/2+4)>>16&255)<115 || r.nextInt(8)==0) continue;
                slab(g,r,x,y);
            }
        for(int i=0;i<1280;i++)
        {
            int x=r.nextInt(CHUNK-8)+4,y=r.nextInt(CHUNK-8)+4;
            int c=image.getRGB(x/2,y/2);
            if((c>>16&255)>94)
            {
                int w=r.nextInt(11)+2;
                box(g,0x63211a22,x,y,w,4);
                box(g,0x42c59563,x,y-2,w-1,2);
            }
            else {
                for(int j=0;j<4;j++)
                {
                    int u=x+r.nextInt(14),v=y+r.nextInt(9);
                    line(g,0x861c2020,2,u,v,u-2,v-5);
                    line(g,r.nextBoolean() ? 0x96747727:0x86677934,2,u+2,v,u+4,v-4-r.nextInt(6));
                }
                if(i%17==0) box(g,0xd18c45,x+5,y-7,4,3);
                if(i%11==0) fern(g,r,x,y);
            }
        }
        g.translate(-ox,-oy);
        waterways(g,image,ox,oy);
        for(GameEntity e:scenery)
        {
            int x=e.centerX()*30,y=e.centerY()*30;
            if(x<ox-140 || y<oy-140 || x>ox+CHUNK+140 || y>oy+CHUNK+140) continue;
            r.setSeed(x*61L+y);
            int w=e.origin.width*28;
            oval(g,0x65130f1b,x+26,y+24,w+25,41);
            poly(g,0x55191521,x-w,y+26,x+w,y+26,x+w+48,y+98,x+33,y+82);
            if(e.origin==Mine || e.origin==Shaft) mine(g,x,y);
            if(e.origin==Rock)
            {
                rock(g,x,y+17,32);
                rock(g,x-18,y+22,15);
                rock(g,x+22,y+22,10);
                fern(g,r,x-2,y+22);
            }
        }
        for(GameEntity e:new GameEntity[]{keep,camp})
        {
            int x=e.centerX()*30,y=e.centerY()*30;
            if(x<ox-250 || y<oy-250 || x>ox+CHUNK+250 || y>oy+CHUNK+250) continue;
            if(e==keep && Kingdom.human(e)) continue;
            light(g,0x44ed7532,x,y,244);
            if(e==keep) supplies(g,x-68,y+66);
            supplies(g,x+(e==keep ? 65:95),y+(e==keep ? 66:45));
        }
        g.dispose();
        illuminate(image,ox,oy);
        return finish(image,3);
    }

    private void waterways(Graphics2D g, BufferedImage image, int ox, int oy) {
        if (ox <= riverX + 120 && ox + CHUNK >= riverX - 120) {
            // The original banks extend into the next tile and can cross a chunk edge.
            var ground = new java.util.ArrayList<java.awt.image.Raster>();
            var bounds = new Rectangle(ox, oy, CHUNK, CHUNK);
            for (var cell : surface) {
                if (cell.water() || cell.x() < riverCell || cell.x() > riverCell + 1) {
                    continue;
                }
                int bank = 20;
                int x = cell.x() * TILE - (cell.x() == riverCell ? bank : 0);
                var passage = new Rectangle(x, cell.y() * TILE, TILE + bank, TILE);
                Rectangle part = bounds.intersection(passage);
                if (!part.isEmpty()) {
                    // Preserve just the affected ground pixels. A complex Java2D clip
                    // also changes rasterisation of stones on the opposite bank.
                    ground.add(image.getData(new Rectangle((part.x - ox) / 2, (part.y - oy) / 2,
                            part.width / 2, part.height / 2)));
                }
            }
            river(g, oy);
            for (var patch : ground) {
                image.setData(patch);
            }
        }
        for (var cell : surface) {
            int x = cell.x() * TILE, y = cell.y() * TILE;
            if (!cell.bridge() && !cell.water()) {
                continue;
            }
            if (x < ox || x >= ox + CHUNK || y < oy || y >= oy + CHUNK) {
                continue;
            }
            var tile = (Graphics2D)g.create(x, y, TILE, TILE);
            var random = new Random(121L + cell.x() * 713L + cell.y() * 331L);
            if (water[cell.x()][cell.y()]) {
                pool(tile, random, cell.x(), cell.y());
            } else if (cell.bridge()) {
                deck(tile, random);
            }
            tile.dispose();
        }
    }

    private void pool(Graphics2D g, Random random, int x, int y) {
        box(g, 0x25354b, 0, 0, TILE, TILE);
        for (int i = 0; i < 36; i++) {
            box(g, i % 3 == 0 ? 0x6681a3a2 : 0x68141e38,
                    random.nextInt(TILE), random.nextInt(TILE), 6 + random.nextInt(16), 2);
        }
        // Rotate the east bank around the cell. Adjacent water shares an open edge.
        for (int d = 0; d < 8; d += 2) {
            int u = x + Map.dx[d], v = y + Map.dy[d];
            if (u >= 0 && u < water.length && v >= 0 && v < water[u].length && !water[u][v]) {
                for (int i = 0; i < TILE; i += 4) {
                    int bank = TILE - 6 - random.nextInt(4);
                    box(g, 0x566162, bank, i, 4, 4);
                    box(g, 0x231e2b, bank + 4, i, 6, 4);
                }
            }
            g.rotate(-Math.PI / 2, TILE / 2., TILE / 2.);
        }
    }

    private static void deck(Graphics2D g, Random random) {
        box(g, 0x251e20, 0, 0, TILE, TILE);
        for (int x = 0; x < TILE; x += 12) {
            box(g, shade(0x885438, random.nextInt(25) - 12), x + 1, 0, 10, TILE);
            box(g, 0xc18a52, x + 2, 0, 2, TILE);
            for (int i = 0; i < 4; i++) {
                box(g, 0x82442220, x + 4 + random.nextInt(5), random.nextInt(TILE), 2, 14);
            }
            box(g, 0x201923, x + 4, 6, 4, 4);
            box(g, 0x201923, x + 4, TILE - 10, 4, 4);
        }
    }

    private void river(Graphics2D g, int oy)
    {
        Random r=new Random(oy+121L);
        // The narrow dark banks and stepped reflections keep water distinct at dusk.
        for(int y=oy;y<oy+CHUNK;y+=2)
        {
            int w=56+(int)(Math.sin(y*.025)*3+Math.cos(y*.11)*2)+r.nextInt(5);
            for(int i=0;i<4;i++)
                box(g,new int[]{0x302331,0x171929,0x566162,0x25354b}[i],
                        riverX-w-12+5*i,y,2*w+24-10*i,2);
        }
        for(int i=0;i<1720;i++)
        {
            int x=r.nextInt(102)+riverX-51,y=oy+r.nextInt(CHUNK);
            box(g,i%3==0 ? 0x5481a3a2:0x68141e38,x,y,6+r.nextInt(20),2+r.nextInt(3));
        }
        for(int y=oy;y<oy+CHUNK;y+=15)
            for(int x:new int[]{riverX-66,riverX+66})
            {
                int u=x+r.nextInt(12);
                oval(g,0x281e27,u,y,9,7);
                oval(g,0x564744,u-2,y-3,7,5);
                box(g,0x886b57,u-6,y-7,7,2);
            }

        for(int bridge:bridges)
        {
            int y=(bridge-1)*TILE,h=TILE*3;
            if(y>oy+CHUNK+50 || y+h<oy-50) continue;
            r.setSeed(bridge);
            box(g,0xb5171220,riverX-90,y+12,184,h);
            for(int x=riverX-84;x<riverX+84;x+=12)
            {
                box(g,0x251e20,x,y,12,h);
                box(g,shade(0x774a32,r.nextInt(25)-12),x+1,y+2,10,h-4);
                line(g,0x8be4a058,2,x+3,y+1,x+3,y+h-4);
                for(int k=0;k<11;k++)
                {
                    int v=y+10+r.nextInt(h-40),u=x+3+r.nextInt(7);
                    line(g,0x82442220,1,u,v,u,v+r.nextInt(30));
                }
                for(int v:new int[]{y+16,y+h-16}) box(g,0x201923,x+4,v,4,4);
            }
            for(int v:new int[]{y,y+h})
            {
                blocks(g,riverX-97,v-8,194,16,16,0x6f5750);
                for(int x:new int[]{riverX-93,riverX+93})
                {
                    box(g,0x241924,x-20,v+10,40,9);
                    blocks(g,x-16,v-29,33,40,10,0x885d4a);
                    box(g,0x6a201524,x+8,v-25,8,36);
                    box(g,0x282028,x-19,v-27,39,9);
                    box(g,0x996c49,x-19,v-30,39,5);
                    diamond(g,0x35222a,x,v-3,9);
                    diamond(g,0xbf8841,x,v-3,5);
                }
            }
        }
    }

    private static void supplies(Graphics2D g, int x, int y)
    {
        oval(g,0x91251b23,x+4,y,26,6);
        box(g,0x2d1c21,x-20,y-25,28,25);
        box(g,0x704126,x-18,y-23,24,21);
        for(int i=1;i<=3;i++) box(g,0x422525,x-18+6*i,y-22,2,20);
        for(int v:new int[]{y-23,y-6}) box(g,0xbe7938,x-18,v,24,4);
        line(g,0xb97337,4,x-16,y-4,x+4,y-22);
        oval(g,0x2e1d1b,x+9,y-8,11,14);
        box(g,0x945333,x+1,y-17,16,19);
        for(int i=0;i<3;i++) line(g,0x583128,2,x+4+i*5,y-14,x+4+i*5,y);
        for(int v:new int[]{y-12,y-3}) box(g,0x33262b,x-1,v,20,3);
        oval(g,0x2c1f1b,x+9,y-18,10,5);
        oval(g,0xe29d4b,x+9,y-19,9,4);
        oval(g,0x835032,x+9,y-19,6,3);
    }

    private static void slab(Graphics2D g, Random r, int x, int y)
    {
        int base=shade(0x92674b,r.nextInt(27)-13);
        int a=2+r.nextInt(5),b=2+r.nextInt(5);
        poly(g,0x513028,x,y+3,x+a,y,x+28,y,x+29,y+14,x+26,y+18,x+2,y+18);
        poly(g,base,x+1,y+a,x+a,y,x+27,y,x+28,y+14,x+25,y+16,x+2,y+15);
        line(g,shade(base,23),2,x+a,y+1,x+27-b,y+1);
        line(g,shade(base,-17),2,x+26,y+4,x+26,y+12);
        for(int i=0;i<6;i++)
            box(g,shade(base,r.nextInt(32)-18),x+4+r.nextInt(18),y+2+r.nextInt(11),2+r.nextInt(6),2);
        if(r.nextInt(5)==0)
        {
            line(g,0x704128,1,x+8,y,x+12,y+7);
            line(g,0x704128,1,x+12,y+7,x+8,y+10);
        }
    }

    private static void fern(Graphics2D g, Random r, int x, int y)
    {
        oval(g,0x771b1420,x,y,13,4);
        for(int i=-2;i<=2;++i)
        {
            int u=x+i*7,v=y-15+Math.abs(i)*4-r.nextInt(6);
            int c=shade(0x75752f,r.nextInt(38)-24);
            poly(g,0x292621,x-2,y,u-6,v+3,u,v-3,u+5,v+2,x+1,y+2);
            poly(g,c,x,y,u-5,v+1,u,v-1,u+4,v+2);
            line(g,shade(c,36),2,u,v,u-(u-x)/3,v+4);
        }
    }

    // Compute the light on the materials once. An additive glow alone would
    // flatten the brickwork, so the diffuse term scales with the albedo.
    private void illuminate(BufferedImage image, int ox, int oy)
    {
        float[][] light=new float[HALF][HALF];
        for(int[] p:sconces)
        {
            int u=(p[0]-ox)/2,v=(p[1]-oy)/2-12;
            int radius=96;
            for(int y=Math.max(0,v-radius);y<Math.min(HALF,v+radius);y++)
                for(int x=Math.max(0,u-radius);x<Math.min(HALF,u+radius);x++)
                {
                    double f=Math.max(0,1-Math.hypot(x-u,y-v)/radius);
                    light[y][x]+=f*f;
                }
        }
        for(int y=0;y<HALF;y++)
            for(int x=0;x<HALF;x++)
            {
                int rgb=image.getRGB(x,y);
                double l=Math.min(1.16,light[y][x]);
                double ambient=.56+noise(x+ox/2,y+oy/2,86)*.38;
                int red=(int)((rgb>>16&255)*(ambient+1.1*l)+22*l+4);
                int green=(int)((rgb>>8&255)*(ambient*.94+.8*l)+8*l+2);
                int blue=(int)((rgb&255)*(ambient+.28*l)+10);
                image.setRGB(x,y,Math.min(255,red)<<16|Math.min(255,green)<<8|Math.min(255,blue));
            }
    }

    void firelight(Graphics2D g, Mission m)
    {
        Camera camera=new Camera(m);
        for(int[] p:sconces)
            if(m.map().visible(0,p[0]/TILE,p[1]/TILE) && g.hitClip(p[0]-130,p[1]-130,260,260)) {
                Graphics2D lamp=camera.upright(g,p[0],p[1]);
                torch(lamp,p[0],p[1]-27,m.tick,1);
                lamp.dispose();
            }
        for(int[] p:sconces)
        {
            if(!m.map().visible(0,p[0]/TILE,p[1]/TILE) || Math.abs(p[0]-riverX)!=93 || !g.hitClip(p[0]-150,p[1]-100,300,200)) continue;
            int side=p[0]<riverX ? 1:-1;
            int column=riverCell+(side>0 ? 0:1);
            for(int i=0;i<18;i++)
            {
                int v=p[1]+(m.GameMap.water[column][p[1]/TILE-1] ? -1:1)*(12+i*4);
                if(!m.GameMap.water[column][v/TILE]) continue;
                int u=riverX-side*(44-i/2)+(int)(8*Math.sin(m.tick*.18+i*7));
                int alpha=(19-i)*7;
                box(g,(alpha<<24)|0xff993a,u-9,v,Math.min(12+i*11%17,(column+1)*TILE-u+9),2);
            }
        }
        if(m.active()==m.keep && m.map().visible(0,m.rallyX,m.rallyY)) {
            int x=m.rallyX*TILE+30,y=m.rallyY*TILE+30;
            Graphics2D marker=camera.upright(g,x,y);
            flag(marker,x,y-42,GREEN,m.tick);
            marker.dispose();
        }
        for(int i=0;i<m.caches().length;i++)
        {
            if((m.supplies&(1<<i))!=0) continue;
            int[] p=m.caches()[i];
            int x=p[0]*TILE+30,y=p[1]*TILE+40;
            if(!m.map().visible(0,p[0],p[1]) || !g.hitClip(x-60,y-60,120,120)) continue;
            Graphics2D crate=camera.upright(g,x,y);
            light(crate,0xa9ffad30,x,y-18,54);
            supplies(crate,x,y);
            diamond(crate,GOLD,x,y-38+Math.sin(m.tick*.11)*3,6);
            crate.dispose();
        }
        Rectangle area=g.getClipBounds();
        if(area!=null && !area.intersects(riverX-90,0,180,m.GameMap.height*TILE)) return;
        for(int i=0;i<m.GameMap.height*3;i++)
        {
            int y=(i*163+m.tick*2)%(m.GameMap.height*TILE),x=riverX-47+i*43%84;
            if(m.GameMap.water[x/TILE][y/TILE]) {
                int width=4+i%12;
                if(!m.GameMap.water[(x+width-1)/TILE][y/TILE]) width=TILE-x%TILE;
                box(g,0x7982979e,x,y,width,2);
            }
        }
    }

    static void iconTree(Graphics2D g,int x,int y,int h) { pine(g,x,y,h); }

    private static void pine(Graphics2D g, int x, int y, int h)
    {
        Random r=new Random(x*37L+y);
        int shape=r.nextInt(5),lean=(shape-2)*3;
        line(g,0x23151b,10+shape*2,x,y,x+lean,y-50);
        line(g,0x70412b,5,x-3,y,x,y-55);
        for(int i=0;i<8;i++)
        {
            int w=33+shape*2-i*4,v=y-9-i*(h-14)/8;
            x+=Integer.signum(lean);
            if(shape==1 && i==2 || shape==3 && i==0) continue;
            int top=i==7 ? y-h:v-44;
            poly(g,0x0e1e21,x,top,x+w,v-5,x+w/2,v-5,x+w*2/3,v+1,x,v-3,x-w*.6,v+1,x-w*.5,v-6,x-w,v-2);
            for(int j=0;j<28;j++)
            {
                int u=x+r.nextInt(2*w)-w,b=v-r.nextInt(11)-Math.abs(u-x)/8;
                int c=u<x ? 0x516433:0x233d30;
                line(g,shade(c,r.nextInt(24)-14+i*2),3,x+(u-x)/2,b-16,u,b);
                box(g,u<x ? 0x919945:0x34472d,u,b-3,3,3);
            }
        }
    }
    private static void rock(Graphics2D g, int x, int y, int r)
    {
        oval(g,0x54332924,x,y,r+3,r*.31);
        poly(g,0x201d27,x-r,y-4,x-r*.6,y-r,x+r*.4,y-r*1.25,x+r,y-4,x+.4*r,y+3,x-r*.6,y);
        poly(g,0x52444a,x-r,y-5,x-r*.6,y-r,x+r*.4,y-r*1.25,x+.5*r,y-r*.4,x,y);
        poly(g,0x976f54,x-r*.9,y-7,x-r*.6,y-r,x+r*.4,y-r*1.25,x,y-r*.7);
        poly(g,0x43333a,x+r*.4,y-r*1.25,x+r*.8,y-r*.52,x+r*.45,y-r*.24,x,y-r*.47);
        line(g,0xb79066,2,x-r*.59,y-r,x+r*.31,y-r*1.23);
        line(g,0x392730,2,x-r*.2,y-r*.64,x-r*.33,y-r*.45);
        line(g,0x392730,2,x-r*.33,y-r*.45,x-r*.22,y-r*.15);
        Random random=new Random(x+y);
        for(int i=0;i<r;i++)
        {
            int u=x-r/2+random.nextInt(r),v=y-r+random.nextInt(r/2);
            box(g,i%3==0 ? 0x568b963a:0x4329191b,u,v,3+random.nextInt(4),2);
        }
    }

    private static void mine(Graphics2D g, int x, int y)
    {
        rock(g,x,y+32,58);
        rock(g,x-20,y,28);
        box(g,0x29251f,x-20,y-5,40,44);
        for(int s:new int[]{-1,1})
        {
            line(g,0x4e301e,11,x+22*s,y-9,x+22*s,y+37);
            line(g,0xc48343,6,x+22*s,y-9,x+22*s,y+37);
            line(g,0x573b29,4,x+9*s,y+28,x+16*s,y+54);
        }
        line(g,0x412b22,12,x-30,y-8,x+30,y-8);
        line(g,0xd19651,7,x-30,y-10,x+30,y-10);
        for(int i=0;i<8;i++)
        {
            int a=x+26+(i*19)%28,b=y+18+(i*23)%22;
            diamond(g,0x654927,a,b,10);
            diamond(g,0xffbf36,a,b-1,8);
            diamond(g,0xffed94,a-1,b-3,4);
        }
        light(g,0x9affbc3e,x,y+20,26);
    }

    static void flag(Graphics2D g, int x, int y, int c, int tick)
    {
        flag(g,x,y,c,tick,true);
    }

    static void flag(Graphics2D g, int x, int y, int c, int tick, boolean heraldry) {
        double dy=3*Math.sin(tick*.14);
        line(g,0x392c22,3,x,y-4,x,y+42);
        poly(g,c,x,y,x+18,y+3,x+36,y+dy,x+30,y+10+dy,x+37,y+20+dy,x+17,y+23,x,y+20);
        if (heraldry) diamond(g,GOLD,x+13,y+11,5);
        diamond(g,BRASS,x,y-4,3);
    }

    static void tower(Graphics2D g, int x, int y, int w, int h)
    {
        box(g,0x32363c,x-w/2-2,y-h,w+4,h);
        blocks(g,x-w/2,y-h,w,h-3,10,0x796160);
        box(g,0x7f27192b,x+4,y-h,w*.44,h-4);
        box(g,0x53dc8347,x-w/2,y-h,w*.18,h-4);
        for(int i=9;i<h;i+=10)
        {
            line(g,0x806c5948,1,x-w/2,y-i,x+w/2,y-i);
            for(int j=-w/2+i%20;j<w/2;j+=20) line(g,0x806c5948,1,j+x,y-i,j+x,y-i-9);
        }
        box(g,0x554634,x-w/2-4,y-h-1,w+8,9);
        box(g,0xd4bf8d,x-w/2-4,y-h-1,w+8,4);
        for(int i=-1;i<2;i+=2)
        {
            box(g,INK,x+i*w*.22-3,y-h+16,6,15);
            box(g,0xffbb42,x+i*w*.22-2,y-h+18,4,11);
            light(g,0x94ff8719,x+i*w/4,y-h+22,18);
        }
        poly(g,0x152b40,x-w*.69,y-h,x,y-h-w*.83,x+w*.69,y-h);
        poly(g,0x446287,x-w*.6,y-h-3,x,y-h-w*.8,x+w*.58,y-h-3);
        poly(g,0x17253b,x,y-h-3,x,y-h-w*.8,x+w*.58,y-h-3);
        for(int i=1;i<w*.8/6;i++)
        {
            int u=x-5*i, v=(int)(y-h-w*.8+6*i);
            line(g,0x9a10142a,2,u,v,x+5*i,v);
            line(g,0x8989b1cf,1,u,v-2,x,v-2);
            for(int j=u+3;j<x+5*i;j+=10) box(g,0x86213247,j,v-6,2,6);
        }
        diamond(g,GOLD,x,y-h-w*.8,3);
    }

    static void icon(Graphics2D g, GameEntity e)
    {
        int x=e.centerX()*30,y=e.centerY()*30;
        if(e.origin==Mine || e.origin==Shaft) mine(g,x,y);
        else if(e.origin==Pine) pine(g,x,y+55,115);
        else if(e.origin==Rock) rock(g,x,y+33,58);
        else building(g,e,TeamLivery.forOwner(e.location.world.m,e.owner));
    }

    static void building(Graphics2D g, GameEntity e, TeamLivery livery) {
        int x=e.centerX()*30,y=e.centerY()*30;
        oval(g,0x65262a20,x+3,y+37,e.width()*31,48);
        if(e.origin==Keep)
        {
            tower(g,x,y+34,80,105);

            tower(g,x-56,y+64,46,87);
            tower(g,x+56,y+64,46,87);
            box(g,0x504237,x-39,y,78,67);
            blocks(g,x-36,y+4,72,60,10,0x99684b);
            for(int i=-3;i<=3;i++) box(g,0xe1c496,x+11*i-4,y-8,8,14);
            oval(g,0x49332b,x,y+36,23,22);
            box(g,0x49332b,x-23,y+36,46,32);
            for(int i=-3;i<=3;i++) line(g,0x866043,4,x+i*6,y+23+Math.abs(i)*2,x+i*6,y+65);
            box(g,0x302a29,x-21,y+46,42,4);
            for(int a:new int[]{-56,56})
            {
                poly(g,livery.paint(0x285881),x+a-12,y+15,x+a+12,y+15,x+a+12,y+47,x+a,y+57,x+a-12,y+47);
                if (livery!=TeamLivery.NEUTRAL) diamond(g,GOLD,x+a,y+33,7);
            }
        }
        else {
            for(int i=-1;i<=1;i++)
            {
                int u=x+i*64, v=y+25+Math.abs(i)*18, w=i==0 ? 70:47;
                line(g,0x54392d,6,u-15,v-w*2,u+30,v);
                line(g,0x54392d,6,u+15,v-w*2,u-30,v);
                poly(g,0x56352c,u-w,v,u-w*.87,v-31,u,v-w*1.9,u+w*.87,v-31,u+w,v);
                poly(g,0xcd643b,u-w*.87,v-34,u,v-w*1.85,u+w*.87,v-34);
                poly(g,0xe99857,u-w*.8,v-37,u,v-w*1.85,u-w*.3,v-37);
                poly(g,0x8e3729,u+w*.8,v-37,u,v-w*1.85,u+w*.22,v-37);
                poly(g,INK,u-16,v,u,v-w*.96,u+16,v);
                for(int sign:new int[]{-1,1})
                {
                    line(g,0x874624,2,u,v-w*1.85,u+w*.42*sign,v-34);
                    line(g,0x632625,3,u+sign*7,v-w*1.51,u+sign*(w-4),v-5);
                    for(int j=0;j<4;j++) diamond(g,0xffbd63,u+sign*(14+j*7),v-28,3);
                }
                line(g,BRASS,3,u-w*.84,v-32,u+w*.84,v-32);
            }
            for(int i=-10;i<=10;i++) if(Math.abs(i)>2)
            {
                int u=x+i*11,v=y+67-Math.abs(i);
                poly(g,0x4a3023,u-6,v,u-5,v-33,u,v-44,u+5,v-33,u+6,v);
                line(g,0xa66a46,5,u-2,v-32,u-2,v-4);
            }

        }
    }
}
