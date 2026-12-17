package GamePackage;

import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;

// Run only with an isolated user.home. Drive the modal editor on its own event loop.
public class EditorProbe {
    static JButton find(Container parent,String label)
    {
        for(Component child:parent.getComponents())
        {
            if(child instanceof JButton b && label.equals(b.getText())) return b;
            if(child instanceof Container c)
            {
                JButton result=find(c,label);
                if(result!=null) return result;
            }
        }
        return null;
    }

    static void assign(KeyEditor editor)
    {
        EventQueue.invokeLater(()->{
            for(Window win:Window.getWindows())
                if(win instanceof JDialog d && win.isShowing() && "Назначение".equals(d.getTitle()))
                    for(var listener:d.getKeyListeners())
                        listener.keyPressed(new KeyEvent(d,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_F10,KeyEvent.CHAR_UNDEFINED));
        });
        find(editor,"Вторая").doClick();
    }

    static void check()
    {
        var g=new Game();
        g.timer.stop();
        try {
            g.startMission(Skirmish.start(128,1627,0,2));
            g.save();
            g.key(KeyEvent.VK_ESCAPE);
            EventQueue.invokeLater(()->{
                for(Window win:Window.getWindows())
                    if(win instanceof KeyEditor editor && win.isShowing())
                    {
                        try {
                            InputProbe.search(editor).setText("Сменить слой");
                            assign(editor);
                            assert g.controls.is("layer",KeyEvent.VK_F10);
                            find(editor,"Сброс строки").doClick();
                            assert !g.controls.is("layer",KeyEvent.VK_F10);
                            assign(editor);
                            find(editor,"Сохранить").doClick();
                        } finally { editor.dispose(); }
                    }
            });
            new KeyEditor(g);
            assert g.screen==Game.Screen.PAUSE && g.mission.world.layer==0;
            assert new Controls(g.saves).is("layer",KeyEvent.VK_F10);
            g.load();
            var event=new KeyEvent(g,KeyEvent.KEY_PRESSED,2,0,KeyEvent.VK_F10,KeyEvent.CHAR_UNDEFINED);
            for(var k:g.getKeyListeners()) { k.keyPressed(event);k.keyPressed(event); }
            assert g.mission.world.layer==1;
            for(var k:g.getKeyListeners()) { k.keyReleased(event);k.keyPressed(event); }
            assert g.mission.world.layer==0;
            System.out.println("OK • editor, assigned second key, row reset, saved profile, load, held and released");
        } finally { g.dispose(); }
    }

    public static void main(String[] args) throws Exception
    {
        if(!Boolean.getBoolean("tesil.testProfile")) throw new IllegalStateException("Use an isolated test profile");
        EventQueue.invokeAndWait(EditorProbe::check);
    }
}
