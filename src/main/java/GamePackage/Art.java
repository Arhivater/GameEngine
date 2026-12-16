package GamePackage;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

class Art {
    static final int INK=0x15131f, BRASS=0xcb9152, GOLD=0xffcc79, PAPER=0xffefd0, MUTE=0xcabda6;
    static final int BLUE=0x407ca0, GREEN=0x69dbb2, RED=0xe36648;
    static Graphics2D brush(BufferedImage image)
    {
        Graphics2D g=image.createGraphics();
        smooth(g);
        return g;
    }

    static void smooth(Graphics2D g)
    {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    static Color color(int rgb) { return new Color(rgb,(rgb>>>24)!=0); }
    static void box(Graphics2D g, int c, double x, double y, double w, double h)
    {
        g.setColor(color(c));
        g.fill(new Rectangle2D.Double(x,y,w,h));
    }

    static void grad(Graphics2D g, int a, int b, int x, int y, int w, int h)
    {
        g.setPaint(new GradientPaint(x,y,color(a),x,y+h,color(b)));
        g.fillRect(x,y,w,h);
    }

    static void oval(Graphics2D g, int c, double x, double y, double rx, double ry)
    {
        g.setColor(color(c));
        g.fill(new Ellipse2D.Double(x-rx,y-ry,rx*2,ry*2));
    }

    static void line(Graphics2D g, int c, double width, double x, double y, double u, double v)
    {
        g.setColor(color(c));
        g.setStroke(new BasicStroke((float)width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x,y,u,v));
    }

    static void poly(Graphics2D g, int c, double... points)
    {
        Path2D p=new Path2D.Double();
        p.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2) p.lineTo(points[i],points[i+1]);
        p.closePath();
        g.setColor(color(c));
        g.fill(p);
    }

    static void diamond(Graphics2D g, int c, double x, double y, double r)
    {
        poly(g,c,x,y-r,x+r,y,x,y+r,x-r,y);
    }

    static void light(Graphics2D g, int c, int x, int y, int r)
    {
        g.setPaint(new RadialGradientPaint(x,y,r,new float[]{0,1},
                new Color[]{color(c),new Color(c&0xffffff,true)}));
        g.fillOval(x-r,y-r,2*r,2*r);
    }

    static void frame(Graphics2D g, int c, int x, int y, int w, int h)
    {
        g.setColor(color(c));
        g.setStroke(new BasicStroke(1));
        g.drawRect(x,y,w,h);
    }

    static final Font SANS=findFont("Segoe UI","DejaVu Sans","Liberation Sans","Arial");
    static final Font SERIF=findFont("Georgia","DejaVu Serif","Liberation Serif","Times New Roman");

    private static Font findFont(String... names)
    {
        for(String name:names)
        {
            Font f=new Font(name,Font.BOLD,16);
            if(f.getFamily().equalsIgnoreCase(name) && f.canDisplayUpTo("Тесилисет")==-1)
                return f;
        }
        return new Font(Font.SANS_SERIF,Font.BOLD,16);
    }

    static void text(Graphics2D g, String s, int x, int y, int size, int c, boolean center, boolean serif)
    {
        g.setFont((serif ? SERIF:SANS).deriveFont((float)size));
        if(center) x-=g.getFontMetrics().stringWidth(s)/2;
        g.setColor(color(c));
        g.drawString(s,x,y);
    }

    static void label(Graphics2D g, String s, int x, int y, int size, int c)
    {
        text(g,s,x,y,size,c,false,false);
    }

    static void title(Graphics2D g, String s, int x, int y, int size, int c)
    {
        text(g,s,x,y,size,c,true,true);
    }
}
