package GamePackage;

import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import java.util.ArrayList;
import GamePackage.Controls.Action;
import static GamePackage.Controls.*;

class KeyEditor extends JDialog {
    private final Controls c;
    private final DefaultListModel<String> model=new DefaultListModel<>();
    private final JList<String> list=new JList<>(model);
    private final ArrayList<Action> rows=new ArrayList<>();
    private final JTextField search=new JTextField(16);
    private final JComboBox<String> category=new JComboBox<>(categories);
    private final JLabel note=new JLabel("Выберите строку и нажмите «Основная» или «Вторая».");

    KeyEditor(Game owner)
    {
        super(owner,"Тесилисет • Управление",true);
        c=owner.controls;
        JPanel top=new JPanel(),bottom=new JPanel(new GridLayout(3,1)),keys=new JPanel(),profile=new JPanel();
        top.add(new JLabel("Поиск"));top.add(search);top.add(category);
        button(top,"Классика",()->c.reset(false));button(top,"Сетка",()->c.reset(true));
        button(keys,"Основная",()->assign(0));button(keys,"Вторая",()->assign(1));
        button(keys,"Убрать 1",()->clear(0));button(keys,"Убрать 2",()->clear(1));
        button(keys,"Сброс строки",()->reset(false));button(keys,"Сброс категории",()->reset(true));
        button(profile,"Весь профиль",()->c.reset(c.grid));
        button(profile,"Экспорт",()->file(true));button(profile,"Импорт",()->file(false));
        button(profile,"Сохранить",()->{
            try { c.write(c.profile());dispose(); }
            catch(Exception ex) { note.setText("Ошибка сохранения профиля."); }
        });
        bottom.add(note);bottom.add(keys);bottom.add(profile);
        add(top,BorderLayout.NORTH);add(new JScrollPane(list));add(bottom,BorderLayout.SOUTH);
        list.setFont(new Font(Font.MONOSPACED,Font.PLAIN,16));
        list.setFixedCellHeight(29);
        category.addActionListener(e->refresh());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { refresh(); }
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
        });
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(Math.min(970,owner.getWidth()),Math.min(665,owner.getHeight()));
        setLocationRelativeTo(owner);
        refresh();
        var before=c.snapshot();
        boolean wasGrid=c.grid;
        setVisible(true);
        // Closing via the title bar cancels edits. A saved profile is reloaded.
        c.keys.putAll(before); c.grid=wasGrid;
        if(java.nio.file.Files.exists(c.profile()))
            try { c.load(c.profile()); } catch(Exception ignored) { owner.notice="Профиль не прочитан"; }
        owner.keys.clear();
    }

    private void refresh()
    {
        int selected=list.getSelectedIndex();
        rows.clear();model.clear();
        for(Action a:c.actions.values())
        {
            if(category.getSelectedIndex()!=0 && category.getSelectedIndex()!=a.category()) continue;
            if(!a.title().toLowerCase().contains(search.getText().toLowerCase())) continue;
            rows.add(a);
            int[] k=c.keys.get(a.id());
            model.addElement(String.format(" %-26s   %-23s  %-13s  %s",a.title(),categories[a.category()],label(k[0]),label(k[1])));
        }
        if(!rows.isEmpty()) list.setSelectedIndex(Math.clamp(selected,0,rows.size()-1));
    }

    private void button(JPanel panel,String name,Runnable task)
    {
        JButton b=new JButton(name);
        panel.add(b);
        b.addActionListener(event->{
            var old=c.snapshot();
            task.run();
            String error=c.validate();
            if(!error.isEmpty()) { c.keys.putAll(old); note.setText("Конфликт • "+error); }
            refresh();
        });
    }

    private void reset(boolean all)
    {
        if(rows.isEmpty()) return;
        Action current=rows.get(list.getSelectedIndex());
        for(Action a:c.actions.values())
            if(a==current || all && a.category()==current.category()) c.keys.put(a.id(),c.defaults(a));
    }

    private void clear(int i)
    {
        if(!rows.isEmpty()) c.keys.get(rows.get(list.getSelectedIndex()).id())[i]=0;
    }

    private void assign(int i)
    {
        if(rows.isEmpty()) return;
        Action a=rows.get(list.getSelectedIndex());
        JDialog dialog=new JDialog(this,"Назначение",true);
        dialog.add(new JLabel("Нажмите клавиши. Esc — отмена",SwingConstants.CENTER));
        dialog.setSize(420,130);dialog.setLocationRelativeTo(this);
        dialog.setFocusTraversalKeysEnabled(false);
        dialog.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e)
            {
                if(e.getKeyCode()==KeyEvent.VK_ESCAPE) { dialog.dispose();return; }
                if(e.getKeyCode()==KeyEvent.VK_CONTROL || e.getKeyCode()==KeyEvent.VK_SHIFT || e.getKeyCode()==KeyEvent.VK_ALT) return;
                int key=stroke(e);
                dialog.dispose();
                if(!allowed(key)) {note.setText("Недоступная или системная клавиша.");return;}
                Action other=c.conflict(a,key);
                int[] pair=c.keys.get(a.id());
                if(other!=null)
                {
                    String msg=label(key)+" • "+a.title()+" ("+categories[a.category()]+") / "+
                            other.title()+" ("+categories[other.category()]+")";
                    int answer=JOptionPane.showOptionDialog(KeyEditor.this,msg,"Конфликт",0,2,null,
                            new String[]{"Заменить","Обменять","Отмена"},"Отмена");
                    if(answer<0 || answer>1) return;
                    int[] b=c.keys.get(other.id());
                    b[b[0]==key ? 0:1]=answer==0 ? 0:pair[i];
                }
                pair[i]=key;
                note.setText(a.title()+" • "+label(key));
            }
        });
        dialog.setVisible(true);
    }

    private void file(boolean export)
    {
        JFileChooser picker=new JFileChooser();
        if((export ? picker.showSaveDialog(this):picker.showOpenDialog(this))!=JFileChooser.APPROVE_OPTION) return;
        Path path=picker.getSelectedFile().toPath();
        try {
            if(export)
            {
                if(java.nio.file.Files.exists(path) && JOptionPane.showConfirmDialog(this,"Перезаписать файл?")!=0) return;
                c.write(path);
                note.setText("Профиль экспортирован.");
            }
            else {
                var old=c.snapshot();boolean grid=c.grid;
                c.load(path);
                StringBuilder diff=new StringBuilder();
                for(Action a:c.actions.values())
                {
                    int[] pair=c.keys.get(a.id());
                    if(!java.util.Arrays.equals(old.get(a.id()),pair))
                        diff.append(a.title()).append(" → ").append(label(pair[0])).append(" / ").append(label(pair[1])).append("\n");
                }
                JTextArea text=new JTextArea(diff.isEmpty() ? "Нет изменений":diff.toString(),12,45);
                text.setEditable(false);
                if(JOptionPane.showConfirmDialog(this,new JScrollPane(text),"Применить профиль?",0)!=0)
                { c.keys.putAll(old); c.grid=grid; }
            }
        } catch(Exception ex) {note.setText("Профиль не применён • "+ex.getMessage());}
    }
}
