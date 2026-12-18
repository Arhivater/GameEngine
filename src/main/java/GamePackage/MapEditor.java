package GamePackage;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.undo.UndoManager;

final class MapEditor extends JPanel {
    private final int size, seed;
    private final JLabel status = new JLabel("Выберите инструмент и клетку. Проверка обновит сетку.");
    private final JComboBox<String> layer = new JComboBox<>(new String[]{"Поверхность", "Подземелье"});
    private final JComboBox<String> brush = new JComboBox<>();
    private final JTextArea source = new JTextArea(18, 30);
    private javax.swing.undo.CompoundEdit replacement;
    private final UndoManager history = new UndoManager();
    private final String header;
    private final JLabel basis = new JLabel();
    private final JButton terraces = new JButton("Террасы у золота");
    private final JList<Integer> labels = new JList<>();
    private Mission preview;
    private Mission play;
    private final Grid grid = new Grid();
    private final JTable table;

    static void open(Game game) {
        var dialog = new JDialog(game, "Редактор карт", true);
        var editor = new MapEditor(game.view.matchSize, game.view.matchSeed);
        dialog.setContentPane(editor);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.pack();
        dialog.setLocationRelativeTo(game);
        dialog.setVisible(true);
        if (editor.play != null) {
            game.startMission(editor.play);
            game.testingMap = true;
        }
    }

    MapEditor(int size, int seed) {
        super(new BorderLayout(6, 6));
        this.size = size;
        this.seed = seed;
        Mission base = size == 80 ? new Mission(false)
                : new Mission(size < 0 ? new Skirmish(size == -113) : new Skirmish(size, seed));
        StringBuilder text = new StringBuilder(MapBase.of(base.layout).header(base.GameMap.width));
        for (var gate : base.world.gates) {
            text.append("gate ").append(gate.x).append(" ").append(gate.y).append('\n');
        }
        header = text.toString();
        source.setText(document(base.terrain()));
        source.getDocument().addUndoableEditListener(event -> {
            if (replacement == null) {
                history.addEdit(event.getEdit());
            } else {
                replacement.addEdit(event.getEdit());
            }
        });
        preview = base;
        table = new JTable(grid);
        var tools = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tools.add(basis);
        tools.add(layer);
        tools.add(brush);
        layer.addActionListener(event -> changeLayer());
        changeLayer();
        button(tools, "Отменить", this::undo);
        button(tools, "Повторить", this::redo);
        button(tools, "Открыть", () -> file(false));
        button(tools, "Сохранить копию", () -> file(true));
        terraces.addActionListener(event -> {
            replace(0, source.getDocument().getLength(), document(preview.layout.resourceTerraces()));
            check(false);
        });
        tools.add(terraces);
        add(tools, BorderLayout.NORTH);
        table.setCellSelectionEnabled(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowHeight(23);
        table.getTableHeader().setReorderingAllowed(false);
        table.setPreferredScrollableViewportSize(new Dimension(565, 415));
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int x = table.columnAtPoint(e.getPoint()), y = table.rowAtPoint(e.getPoint());
                if (x >= 0 && y >= 0) {
                    paintCell(x, y);
                }
            }
        });
        var scroll = new JScrollPane(table);
        labels.setFixedCellHeight(table.getRowHeight());
        labels.setFixedCellWidth(32);
        scroll.setRowHeaderView(labels);
        add(scroll, BorderLayout.CENTER);
        add(new JScrollPane(source), BorderLayout.EAST);
        var actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        button(actions, "Проверить", () -> check(false));
        button(actions, "Люди против Тагров", () -> check(true));
        actions.add(status);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(actions, BorderLayout.NORTH);
        footer.add(new JLabel("water закрывает проход. Для переправы нанесите bridge на все клетки до другого берега."),
                BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);
        refresh();
        check(false);
    }

    private String document(TerrainLayout terrain) {
        if (terrain == null || terrain == TerrainLayout.AUTO) {
            return header + "AUTO\n";
        }
        if (terrain.initial != null) {
            return terrain.source().strip() + "\n";
        }
        return header + terrain.source().replaceFirst("(?m)^\\h*TESIL-TERRAIN 1\\h*$", "").strip() + "\n";
    }

    private void button(JPanel panel, String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        panel.add(button);
    }

    private void changeLayer() {
        String[] tools = layer.getSelectedIndex() == 0
                ? new String[]{"Координаты", "Переход", "floor", "water", "ford", "bridge", "mud", "narrow",
                    "Высота 0", "Высота 1", "Высота 2", "Высота 3", "Высота 4", "Высота 5",
                    "Высота 6", "Высота 7", "Высота 8", "foot E", "foot N", "foot W", "foot S",
                    "cargo E", "cargo N", "cargo W", "cargo S"}
                : new String[]{"Координаты", "Переход", "floor", "soft", "bedrock", "narrow", "Тесирит"};
        brush.setModel(new DefaultComboBoxModel<>(tools));
        if (layer.getSelectedIndex() == 0) {
            for (String side : new String[]{"player", "enemy"}) {
                for (var type : Placement.units) {
                    brush.addItem(side + " " + type.id());
                }
                for (var type : Placement.buildings) {
                    brush.addItem(side + " " + type.id());
                }
            }
            for (var type : Placement.objects) {
                brush.addItem("nature " + type.id());
            }
            for (int i = 0; i < preview.sites.deposits.size(); i++) {
                brush.addItem("Залежь " + i);
            }
        }
        grid.fireTableDataChanged();
    }

    void paintCell(int x, int y) {
        status.setText("Клетка (" + x + "," + y + ")");
        if (brush.getSelectedIndex() == 0) {
            return;
        }
        String command = layer.getSelectedIndex() == 0 ? "surface" : "cave";
        String line = brush.getSelectedIndex() == 1 ? "gate " + x + " " + y
                : command + " " + x + " " + y + " " + brush.getSelectedItem();
        if (brush.getSelectedIndex() == 1) {
            var match = java.util.regex.Pattern.compile("(?m)^\\h*gate\\h+" + x + "\\h+" + y + "\\h*(?:\\R|$)")
                    .matcher(source.getText());
            if (match.find()) {
                replace(match.start(), match.end(), "");
                status.setText("Убран переход (" + x + "," + y + ")");
                return;
            }
        }
        String tool = (String)brush.getSelectedItem();
        if (tool.startsWith("player ") || tool.startsWith("enemy ") || tool.startsWith("nature ")) {
            line = "spawn " + tool + " " + x + " " + y;
        } else if (tool.startsWith("Залежь ")) {
            line = "deposit " + tool.substring(7) + " " + x + " " + y;
        } else if (tool.equals("Тесирит")) {
            line = "relic " + x + " " + y;
        } else if (tool.startsWith("Высота ")) {
            line = "area " + x + " " + y + " " + x + " " + y + " " + tool.substring(7);
            int index = source.getText().indexOf("\nAUTO\n");
            if (index >= 0) {
                replace(index + 1, index + 5, line);
                status.setText("Включены явные высоты. Задайте оба края подъёма.");
                return;
            }
        } else if (tool.startsWith("foot ") || tool.startsWith("cargo ")) {
            String[] parts = tool.split(" ");
            int width = parts[0].equals("cargo") ? 2 : 1;
            line = "ramp r" + x + "_" + y + parts[1] + " " + x + " " + y + " " + parts[1]
                    + " " + width + " " + parts[0];
        }
        source.append((source.getText().endsWith("\n") ? "" : "\n") + line + "\n");
        status.setText(line + " • Проверьте карту для обновления сетки");
    }

    private void replace(int start, int end, String text) {
        replacement = new javax.swing.undo.CompoundEdit();
        source.replaceRange(text, start, end);
        replacement.end();
        history.addEdit(replacement);
        replacement = null;
    }

    void undo() {
        if (history.canUndo()) {
            history.undo();
        }
    }

    void redo() {
        if (history.canRedo()) {
            history.redo();
        }
    }

    Mission copy() {
        return Skirmish.withTerrain(size, seed, 0, 2, TerrainLayout.parse(source.getText().strip()));
    }

    private void refresh() {
        MapBase base = MapBase.of(preview.layout);
        basis.setText("Основа " + base.id() + "   Код " + base.seed());
        terraces.setEnabled(preview.layout != null && !preview.layout.authored);
        if (table.getColumnCount() == grid.getColumnCount() && labels.getModel().getSize() == grid.getRowCount()) {
            grid.fireTableDataChanged();
            return;
        }
        grid.fireTableStructureChanged();
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(48);
        }
        Integer[] rows = new Integer[table.getRowCount()];
        for (int y = 0; y < rows.length; y++) {
            rows[y] = y;
        }
        labels.setListData(rows);
    }

    private void check(boolean start) {
        try {
            preview = copy();
            refresh();
            status.setText("Проверено • входов " + preview.world.gates.size() + " • копия без записи в слот");
            if (start) {
                play = preview;
                SwingUtilities.getWindowAncestor(this).dispose();
            }
        } catch (IllegalArgumentException ex) {
            status.setText(ex.getMessage());
        }
    }

    void save(Path path) throws IOException {
        String text = copy().terrain().source();
        if (text.getBytes(StandardCharsets.UTF_8).length > TerrainLayout.TEXT_LIMIT) {
            throw new IllegalArgumentException("Файл больше 16 КБ.");
        }
        Files.writeString(path, text, StandardOpenOption.CREATE_NEW);
    }

    void load(Path path) throws IOException {
        try (var in = Files.newInputStream(path)) {
            byte[] data = in.readNBytes(TerrainLayout.TEXT_LIMIT + 1);
            if (data.length > TerrainLayout.TEXT_LIMIT) {
                throw new IllegalArgumentException("Файл больше 16 КБ.");
            }
            String text = new String(data, StandardCharsets.UTF_8).strip();
            source.setText(document(TerrainLayout.parse(text)));
            history.discardAllEdits();
            check(false);
        }
    }

    private void file(boolean save) {
        var chooser = new JFileChooser();
        int result = save ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Path path = chooser.getSelectedFile().toPath();
            if (save) {
                save(path);
                status.setText("Копия сохранена");
            } else {
                load(path);
            }
        } catch (java.nio.file.FileAlreadyExistsException ex) {
            status.setText("Файл уже существует. Выберите новое имя.");
        } catch (IOException | IllegalArgumentException ex) {
            status.setText(ex.getMessage());
        }
    }

    private class Grid extends AbstractTableModel {
        public int getRowCount() {
            return preview == null ? 0 : preview.GameMap.height;
        }

        public int getColumnCount() {
            return preview == null ? 0 : preview.GameMap.width;
        }

        public String getColumnName(int column) {
            return String.valueOf(column);
        }

        public Object getValueAt(int y, int x) {
            Map map = layer.getSelectedIndex() == 0 ? preview.GameMap : preview.world.cave;
            if (preview.world.gateAt(x, y) != null) {
                return "↕ " + y;
            }
            if (map.depth == 1 && x == preview.logistics.relicX && y == preview.logistics.relicY) {
                return "Тесирит";
            }
            if (map.depth == 0) {
                for (int i = 0; i < preview.sites.deposits.size(); i++) {
                    var deposit = preview.sites.deposits.get(i);
                    if (deposit.x == x && deposit.y == y) {
                        return "Au " + i;
                    }
                }
            }
            if (map.water[x][y]) {
                return "≈";
            }
            if (map.GroundLevel[x][y] != null) {
                return map.GroundLevel[x][y].origin.name;
            }
            if (map.depth == 0 && preview.terrain() != null && preview.terrain().bridge(x, y)) {
                return "Мост";
            }
            return switch (map.floor[x][y]) {
                case Map.BEDROCK -> "■";
                case Map.SOFT -> "▒";
                case Map.NARROW -> "Узко";
                case Map.FORD -> "Брод";
                case Map.MUD -> "Грязь";
                default -> map.depth == 1 ? "·" : "h " + map.altitude[x][y];
            };
        }
    }
}
