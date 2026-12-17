package laundry;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** Modern Swing dashboard for the Smart Laundry simulation. */
public class LaundryDashboard extends JFrame {
    private static final Color NAVY = new Color(20, 34, 58);
    private static final Color BLUE = new Color(48, 119, 214);
    private static final Color BACKGROUND = new Color(242, 246, 251);
    private static final Color TEXT = new Color(39, 52, 72);
    private static final Color MUTED = new Color(112, 127, 148);

    private final JLabel statusLabel = new JLabel("READY");
    private final JLabel servedValue = new JLabel("0 / 50");
    private final JLabel averageValue = new JLabel("0.00 s");
    private final JLabel maxWasherValue = new JLabel("0 / 6");
    private final JLabel maxDryerValue = new JLabel("0 / 4");
    private final JLabel queueValue = new JLabel("0");
    private final JLabel activeValue = new JLabel("Washers 0  |  Dryers 0");
    private final JLabel elapsedValue = new JLabel("Elapsed 0.0 s");
    private final JProgressBar progressBar = new JProgressBar(0, LaundrySimulation.CUSTOMER_COUNT);
    private final JTextArea logArea = new JTextArea();
    private final JButton normalButton = new JButton("▶  Run normal simulation");
    private final JButton congestionButton = new JButton("⚠  Run congestion test");
    private final JButton clearButton = new JButton("Clear log");
    private final Map<String, JLabel> resourceLabels = new HashMap<>();

    public LaundryDashboard() {
        super("Smart Laundry Facility | Live Operations Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1050, 760));
        setSize(1220, 850);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BACKGROUND);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildMainContent(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        styleButtons();
        appendLog("Dashboard ready. Select a simulation mode to begin.");
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 8)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, new Color(22, 42, 73), getWidth(), getHeight(), new Color(35, 91, 145)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        header.setBorder(new EmptyBorder(24, 30, 22, 30));
        header.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout(0, 5));
        titlePanel.setOpaque(false);
        JLabel eyebrow = new JLabel("FACILITY CONTROL CENTER");
        eyebrow.setForeground(new Color(177, 210, 245));
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 11));
        JLabel title = new JLabel("Smart Laundry Facility");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        JLabel subtitle = new JLabel("Real-time resource monitoring and customer-flow simulation");
        subtitle.setForeground(new Color(218, 230, 243));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JPanel heading = new JPanel(new BorderLayout(0, 4));
        heading.setOpaque(false);
        heading.add(eyebrow, BorderLayout.NORTH);
        heading.add(title, BorderLayout.CENTER);
        heading.add(subtitle, BorderLayout.SOUTH);
        titlePanel.add(heading, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        right.setOpaque(false);
        statusLabel.setForeground(new Color(214, 239, 255));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(133, 184, 226), 1),
                new EmptyBorder(8, 15, 8, 15)));
        right.add(statusLabel);
        header.add(titlePanel, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildMainContent() {
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(BACKGROUND);
        content.setBorder(new EmptyBorder(22, 26, 18, 26));
        content.add(buildStatsPanel(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(18, 0));
        center.setOpaque(false);
        center.add(buildResourcesPanel(), BorderLayout.CENTER);
        center.add(buildLogPanel(), BorderLayout.EAST);
        content.add(center, BorderLayout.CENTER);
        return content;
    }

    private JPanel buildStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 5, 13, 0));
        panel.setOpaque(false);
        panel.add(statCard("CUSTOMERS SERVED", servedValue, "Completed customer journeys", new Color(48, 119, 214)));
        panel.add(statCard("AVG. CUSTOMER TIME", averageValue, "Arrival to payment", new Color(24, 153, 133)));
        panel.add(statCard("MAX. WASHERS", maxWasherValue, "Concurrent usage", new Color(123, 91, 191)));
        panel.add(statCard("MAX. DRYERS", maxDryerValue, "Concurrent usage", new Color(218, 139, 54)));
        panel.add(statCard("PAYMENT QUEUE", queueValue, "Customers waiting", new Color(207, 91, 102)));
        return panel;
    }

    private JPanel statCard(String caption, JLabel value, String detail, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, accent),
                new EmptyBorder(13, 15, 13, 15)));
        JLabel name = new JLabel(caption);
        name.setFont(new Font("SansSerif", Font.BOLD, 10));
        name.setForeground(MUTED);
        value.setFont(new Font("SansSerif", Font.BOLD, 25));
        value.setForeground(TEXT);
        JLabel foot = new JLabel(detail);
        foot.setFont(new Font("SansSerif", Font.PLAIN, 11));
        foot.setForeground(MUTED);
        card.add(name, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(foot, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildResourcesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setOpaque(false);
        JPanel heading = sectionHeading("Facility resources", "Live status of each shared resource");
        panel.add(heading, BorderLayout.NORTH);

        JPanel groups = new JPanel(new GridLayout(3, 1, 0, 13));
        groups.setOpaque(false);
        groups.add(resourceGroup("WASHING MACHINES", "6 units", "WASHER", LaundrySimulation.WASHER_COUNT));
        groups.add(resourceGroup("DRYERS", "4 units", "DRYER", LaundrySimulation.DRYER_COUNT));
        groups.add(resourceGroup("PAYMENT KIOSKS", "2 units", "KIOSK", LaundrySimulation.KIOSK_COUNT));
        panel.add(groups, BorderLayout.CENTER);
        return panel;
    }

    private JPanel resourceGroup(String title, String count, String type, int total) {
        JPanel group = new JPanel(new BorderLayout(0, 9));
        group.setBackground(Color.WHITE);
        group.setBorder(new EmptyBorder(13, 15, 13, 15));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel name = new JLabel(title);
        name.setFont(new Font("SansSerif", Font.BOLD, 12));
        name.setForeground(TEXT);
        JLabel quantity = new JLabel(count);
        quantity.setFont(new Font("SansSerif", Font.PLAIN, 11));
        quantity.setForeground(MUTED);
        top.add(name, BorderLayout.WEST);
        top.add(quantity, BorderLayout.EAST);
        group.add(top, BorderLayout.NORTH);

        JPanel tiles = new JPanel(new GridLayout(1, total, 9, 0));
        tiles.setOpaque(false);
        for (int i = 1; i <= total; i++) {
            JPanel tile = new JPanel(new BorderLayout(0, 5));
            tile.setBackground(new Color(239, 247, 244));
            tile.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(216, 232, 225)),
                    new EmptyBorder(9, 4, 8, 4)));
            JLabel id = new JLabel(type.substring(0, 1) + String.format("%02d", i), SwingConstants.CENTER);
            id.setFont(new Font("SansSerif", Font.BOLD, 14));
            id.setForeground(TEXT);
            JLabel state = new JLabel("AVAILABLE", SwingConstants.CENTER);
            state.setFont(new Font("SansSerif", Font.BOLD, 9));
            state.setForeground(new Color(28, 135, 95));
            tile.add(id, BorderLayout.CENTER);
            tile.add(state, BorderLayout.SOUTH);
            tiles.add(tile);
            resourceLabels.put(type + "-" + i, state);
        }
        group.add(tiles, BorderLayout.CENTER);
        return group;
    }

    private JPanel buildLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(365, 0));
        panel.add(sectionHeading("Activity log", "Timestamped simulation events"), BorderLayout.NORTH);
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        logArea.setForeground(new Color(220, 231, 242));
        logArea.setBackground(new Color(25, 38, 57));
        logArea.setMargin(new Insets(12, 12, 12, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(210, 220, 232)));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel sectionHeading(String title, String subtitle) {
        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        JLabel name = new JLabel(title);
        name.setFont(new Font("SansSerif", Font.BOLD, 17));
        name.setForeground(TEXT);
        JLabel detail = new JLabel(subtitle);
        detail.setFont(new Font("SansSerif", Font.PLAIN, 11));
        detail.setForeground(MUTED);
        panel.add(name, BorderLayout.NORTH);
        panel.add(detail, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(15, 10));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(13, 26, 14, 26));
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        progressBar.setStringPainted(true);
        progressBar.setString("0 of 50 customers completed");
        progressBar.setForeground(new Color(42, 153, 124));
        progressBar.setBackground(new Color(231, 238, 245));
        progressBar.setBorderPainted(false);
        top.add(progressBar, BorderLayout.CENTER);
        JPanel timing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        timing.setOpaque(false);
        elapsedValue.setFont(new Font("SansSerif", Font.BOLD, 11));
        elapsedValue.setForeground(MUTED);
        timing.add(elapsedValue);
        top.add(timing, BorderLayout.EAST);
        footer.add(top, BorderLayout.NORTH);

        JPanel controls = new JPanel(new BorderLayout());
        controls.setOpaque(false);
        activeValue.setFont(new Font("SansSerif", Font.BOLD, 11));
        activeValue.setForeground(MUTED);
        controls.add(activeValue, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        buttons.setOpaque(false);
        buttons.add(clearButton);
        buttons.add(normalButton);
        buttons.add(congestionButton);
        controls.add(buttons, BorderLayout.EAST);
        footer.add(controls, BorderLayout.SOUTH);

        normalButton.addActionListener(e -> startSimulation(false));
        congestionButton.addActionListener(e -> startSimulation(true));
        clearButton.addActionListener(e -> logArea.setText(""));
        return footer;
    }

    
private void styleButtons() {

    styleActionButton(
        normalButton,
        new Color(41, 98, 180),
        new Color(30, 75, 145),
        Color.WHITE
    );

    styleActionButton(
        congestionButton,
        new Color(222, 145, 57),
        new Color(185, 110, 30),
        Color.WHITE
    );

    styleActionButton(
        clearButton,
        new Color(236, 241, 247),
        new Color(215, 225, 238),
        new Color(45, 55, 72)
    );
}

private void styleActionButton(
        JButton button,
        Color background,
        Color hoverBackground,
        Color foreground) {

    button.setUI(new BasicButtonUI());

    button.setOpaque(true);
    button.setContentAreaFilled(true);
    button.setBorderPainted(false);
    button.setFocusPainted(false);
    button.setRolloverEnabled(true);

    button.setBackground(background);
    button.setForeground(foreground);

    button.setFont(
        new Font("SansSerif", Font.BOLD, 12)
    );

    button.setBorder(
        new EmptyBorder(12, 18, 12, 18)
    );

    button.setHorizontalAlignment(
        SwingConstants.CENTER
    );

    button.setVerticalAlignment(
        SwingConstants.CENTER
    );

    button.setCursor(
        new java.awt.Cursor(
            java.awt.Cursor.HAND_CURSOR
        )
    );

    // Change background when hovering
    button.addChangeListener(event -> {

        if (button.getModel().isRollover()
                && button.isEnabled()) {

            button.setBackground(hoverBackground);

        } else {

            button.setBackground(background);
        }
    });
}

    
private void startSimulation(boolean congestion) {
        normalButton.setEnabled(false);
        congestionButton.setEnabled(false);
        statusLabel.setText(congestion ? "CONGESTION TEST RUNNING" : "NORMAL SIMULATION RUNNING");
        resetDashboard(congestion);
        appendLog("Starting " + (congestion ? "congestion" : "normal") + " simulation...");

        LaundrySimulation.Listener listener = new LaundrySimulation.Listener() {
            @Override public void onLog(String message) {
                SwingUtilities.invokeLater(() -> appendLog(message));
            }
            @Override public void onResourceChanged(String type, int id, String state) {
                SwingUtilities.invokeLater(() -> updateResource(type, id, state));
            }
            @Override public void onStatsChanged(LaundrySimulation.Stats stats) {
                SwingUtilities.invokeLater(() -> updateStats(stats));
            }
            @Override public void onCompleted(LaundrySimulation.Stats stats) {
                SwingUtilities.invokeLater(() -> {
                    updateStats(stats);
                    statusLabel.setText("COMPLETED");
                    normalButton.setEnabled(true);
                    congestionButton.setEnabled(true);
                    appendLog("Dashboard: simulation run completed.");
                });
            }
        };

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new LaundrySimulation(congestion, listener).runSimulation();
                return null;
            }
            @Override protected void done() {
                normalButton.setEnabled(true);
                congestionButton.setEnabled(true);
            }
        }.execute();
    }

    private void resetDashboard(boolean congestion) {
        servedValue.setText("0 / 50");
        averageValue.setText("0.00 s");
        maxWasherValue.setText("0 / 6");
        maxDryerValue.setText("0 / 4");
        queueValue.setText("0");
        activeValue.setText("Washers 0  |  Dryers 0");
        elapsedValue.setText("Elapsed 0.0 s");
        progressBar.setValue(0);
        progressBar.setString("0 of 50 customers completed");
        for (Map.Entry<String, JLabel> entry : resourceLabels.entrySet()) {
            String key = entry.getKey();
            String state = congestion && key.startsWith("KIOSK-") ? "UNAVAILABLE" : "AVAILABLE";
            updateResourceLabel(entry.getValue(), state);
        }
    }

    private void updateStats(LaundrySimulation.Stats stats) {
        servedValue.setText(stats.customersServed + " / " + stats.totalCustomers);
        averageValue.setText(String.format("%.2f s", stats.averageCustomerTimeSeconds));
        maxWasherValue.setText(stats.maxConcurrentWashers + " / " + LaundrySimulation.WASHER_COUNT);
        maxDryerValue.setText(stats.maxConcurrentDryers + " / " + LaundrySimulation.DRYER_COUNT);
        queueValue.setText(String.valueOf(stats.paymentQueue));
        activeValue.setText("Washers " + stats.activeWashers + "  |  Dryers " + stats.activeDryers);
        elapsedValue.setText(String.format("Elapsed %.1f s", stats.elapsedSeconds));
        progressBar.setValue(stats.customersServed);
        progressBar.setString(stats.customersServed + " of " + stats.totalCustomers + " customers completed");
    }

    private void updateResource(String type, int id, String state) {
        JLabel label = resourceLabels.get(type + "-" + id);
        if (label != null) updateResourceLabel(label, state);
    }

    private void updateResourceLabel(JLabel label, String state) {
        label.setText(state);
        Color foreground;
        Color background;
        switch (state) {
            case "IN USE":
                foreground = new Color(36, 105, 184);
                background = new Color(231, 241, 253);
                break;
            case "FAILED":
                foreground = new Color(183, 55, 64);
                background = new Color(253, 235, 236);
                break;
            case "UNAVAILABLE":
                foreground = new Color(145, 103, 37);
                background = new Color(250, 243, 226);
                break;
            default:
                foreground = new Color(28, 135, 95);
                background = new Color(239, 247, 244);
                state = "AVAILABLE";
                label.setText(state);
        }
        label.setForeground(foreground);
        Component parent = label.getParent();
        if (parent != null) parent.setBackground(background);
    }

    private void appendLog(String message) {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new LaundryDashboard().setVisible(true));
    }
}
