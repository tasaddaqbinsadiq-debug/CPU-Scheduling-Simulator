package cpu;

import java.awt.*;
import java.util.ArrayList;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.*;
import cpu.Scheduler.*;

public class Main extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(0x12253e);
    private static final Color TEAL = new Color(0x08796e);
    private static final Color PAPER = new Color(0xeff4f9);
    private static final Color[] COLORS = {
        new Color(0x2461b6), TEAL, new Color(0x7755b6), new Color(0xbc5324),
        new Color(0x986023), new Color(0xb3386c)
    };

    private final JTable input = table("Process", "Arrival", "Burst", "Priority");
    private final JTable comparison = table("Policy", "Avg wait", "Avg turn", "Avg response");
    private final JTable details = table("Process", "Finish", "Turnaround", "Waiting", "Response");
    private final JTextField quantum = new JTextField("2", 4);
    private final JLabel status = new JLabel();
    private final JPanel chart = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 5));
    private final JScrollPane scroll = new JScrollPane(chart);
    private final Result[] results = new Result[Policy.values().length];
    private boolean validResults;

    private JTable table(String... columns) {
        JTable t = new JTable(new DefaultTableModel(columns, 0));
        t.setRowHeight(29);
        t.setFont(new Font("SansSerif", Font.PLAIN, 14));
        t.setForeground(NAVY);
        t.setGridColor(PAPER);
        t.setSelectionBackground(TEAL);
        t.setSelectionForeground(Color.WHITE);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(0, 30));
        t.getTableHeader().setBackground(new Color(0xdce7f2));
        t.setDefaultEditor(Object.class, null);
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(JLabel.CENTER);
        t.setDefaultRenderer(Object.class, center);
        t.setFillsViewportHeight(true);
        return t;
    }

    private DefaultTableModel model(JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    private JPanel section(String title, Component content) {
        JPanel box = new JPanel(new BorderLayout(0, 9));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel label = new JLabel(title);
        label.setForeground(NAVY);
        label.setFont(new Font("SansSerif", Font.BOLD, 16));
        box.add(label, BorderLayout.NORTH);
        box.add(content);
        return box;
    }

    private JButton button(String name, Runnable action) {
        JButton b = new JButton(name);
        b.setBackground(name.equals("Run all") ? TEAL : NAVY);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(9, 15, 9, 15));
        b.addActionListener(e -> {
            if (input.isEditing()) {
                input.getCellEditor().stopCellEditing();
            }
            action.run();
        });
        return b;
    }

    public Main() {
        setLayout(new BorderLayout(12, 12));
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel heading = new JLabel("   CPU Scheduling Simulator");
        heading.setOpaque(true);
        heading.setBackground(NAVY);
        heading.setForeground(Color.WHITE);
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setPreferredSize(new Dimension(0, 58));
        add(heading, BorderLayout.NORTH);

        for (int i = 1; i <= 3; i++) {
            input.getColumnModel().getColumn(i).setCellEditor(new DefaultCellEditor(new JTextField()));
        }
        input.putClientProperty("terminateEditOnFocusLost", true);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
        controls.setOpaque(false);
        controls.add(button("+ Add", this::addJob));
        controls.add(button("Remove", this::removeJob));
        controls.add(button("Example", this::example));
        controls.add(new JLabel("   RR quantum"));
        controls.add(quantum);
        controls.add(button("Run all", this::runAll));

        JPanel top = new JPanel(new GridLayout(1, 2, 12, 0));
        top.setOpaque(false);
        top.add(section("01    Processes   /   lower number = higher priority", new JScrollPane(input)));
        top.add(section("02    Compare averages   /   select a policy", new JScrollPane(comparison)));
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(controls, BorderLayout.NORTH);
        center.add(top);
        chart.setBackground(Color.WHITE);
        scroll.setPreferredSize(new Dimension(0, 108));
        scroll.getHorizontalScrollBar().setUnitIncrement(50);
        center.add(section("03    Gantt chart   /   start – end", scroll), BorderLayout.SOUTH);
        add(center);
        JPanel bottom = section("04    Process metrics", new JScrollPane(details));
        bottom.setPreferredSize(new Dimension(0, 245));
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        comparison.getSelectionModel().addListSelectionListener(e -> display());
        input.getModel().addTableModelListener(e -> clearResults());
        quantum.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { clearResults(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { clearResults(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { clearResults(); }
        });
        example();
    }

    private void clearResults() {
        validResults = false;
        model(comparison).setRowCount(0);
        model(details).setRowCount(0);
        chart.removeAll();
        chart.revalidate();
        chart.repaint();
        status.setForeground(NAVY);
        status.setText("Click Run all to refresh the results.");
    }

    private void addJob() {
        int n = input.getRowCount();
        if (n == 20) {
            status.setText("Maximum 20 processes.");
            return;
        }
        model(input).addRow(new Object[]{"P" + (n + 1), 0, 1, 1});
        input.setRowSelectionInterval(n, n);
        input.scrollRectToVisible(input.getCellRect(n, 0, true));
    }

    private void removeJob() {
        int row = input.getSelectedRow();
        if (row < 0) {
            status.setText("Select a process to remove.");
            return;
        }
        model(input).removeRow(row);
        for (int i = row; i < input.getRowCount(); i++) {
            input.setValueAt("P" + (i + 1), i, 0);
        }
    }

    private void example() {
        model(input).setRowCount(0);
        model(input).addRow(new Object[]{"P1", 0, 7, 2});
        model(input).addRow(new Object[]{"P2", 2, 4, 1});
        model(input).addRow(new Object[]{"P3", 4, 1, 3});
        model(input).addRow(new Object[]{"P4", 5, 4, 2});
        quantum.setText("2");
        runAll();
    }

    private int number(int row, int column) {
        return Integer.parseInt(input.getValueAt(row, column).toString().trim());
    }

    private String mean(Result r, int[] data) {
        return String.format(Locale.ROOT, "%.2f", r.average(data));
    }

    private void runAll() {
        int selected = comparison.getSelectedRow();
        clearResults();
        try {
            int q = Integer.parseInt(quantum.getText().trim());
            ArrayList<Job> jobs = new ArrayList<>();
            for (int i = 0; i < input.getRowCount(); i++) {
                jobs.add(new Job(number(i, 1), number(i, 2), number(i, 3)));
            }
            for (Policy p : Policy.values()) {
                results[p.ordinal()] = Scheduler.run(jobs, p, q);
            }
            for (Policy p : Policy.values()) {
                Result r = results[p.ordinal()];
                model(comparison).addRow(new Object[]{p, mean(r, r.waiting),
                        mean(r, r.turnaround), mean(r, r.response)});
            }
            validResults = true;
            if (selected < 0) {
                selected = Policy.SRTF.ordinal();
            }
            comparison.setRowSelectionInterval(selected, selected);
        } catch (IllegalArgumentException ex) {
            status.setForeground(new Color(0xab2637));
            status.setText(ex instanceof NumberFormatException ?
                    "Enter whole numbers in all fields." : ex.getMessage());
        }
    }

    private void display() {
        int row = comparison.getSelectedRow();
        if (!validResults || row < 0) {
            return;
        }
        Result r = results[row];
        model(details).setRowCount(0);
        for (int i = 0; i < r.finish.length; i++) {
            model(details).addRow(new Object[]{"P" + (i + 1), r.finish[i],
                    r.turnaround[i], r.waiting[i], r.response[i]});
        }
        chart.removeAll();
        int busy = 0;
        for (Slice s : r.timeline) {
            int length = s.end - s.start;
            JPanel block = new JPanel(new GridLayout(2, 1));
            block.setBackground(s.id < 0 ? Color.GRAY : COLORS[s.id % COLORS.length]);
            block.setPreferredSize(new Dimension(Math.max(86, Math.min(300, length * 44)), 70));
            JLabel name = new JLabel(s.label(), JLabel.CENTER);
            name.setForeground(Color.WHITE);
            name.setFont(new Font("SansSerif", Font.BOLD, 16));
            block.add(name);
            JLabel times = new JLabel(s.start + " – " + s.end, JLabel.CENTER);
            times.setForeground(Color.WHITE);
            block.add(times);
            chart.add(block);
            if (s.id >= 0) {
                busy += length;
            }
        }
        chart.revalidate();
        chart.repaint();
        scroll.getHorizontalScrollBar().setValue(0);
        int end = r.timeline.get(r.timeline.size() - 1).end;
        status.setForeground(TEAL);
        status.setText(String.format(Locale.ROOT,
                "%s     /     Finish time  %d     /     CPU utilization  %.1f%%     /     Block widths adjusted for readability",
                Policy.values()[row], end, 100.0 * busy / end));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("CPU Scheduling Simulator");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            Main app = new Main();
            app.setPreferredSize(new Dimension(980, 800));
            window.setContentPane(new JScrollPane(app));
            Dimension screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
            window.setSize(Math.min(1100, screen.width), Math.min(860, screen.height));
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
