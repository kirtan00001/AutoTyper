import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class AutoTyper extends JFrame {
    private JTextArea textArea;
    private JTextField charDelayMinField;
    private JTextField charDelayMaxField;
    private JTextField initialDelayField;
    private JTextField resumeDelayField;
    private JTextField repeatCountField;
    
    // MULTIPLE EVERY X CHARACTERS DELAY RULES
    private JPanel charDelayRulesPanel;
    private List<CharDelayRule> charDelayRules;
    private JButton addCharDelayButton;
    
    private JButton startButton;
    private JButton stopButton;
    private JButton saveButton;
    private JButton loadButton;
    private JButton clearButton;
    private JLabel statusLabel;
    private JCheckBox useRangeDelayCheckbox;
    private JCheckBox loopCheckbox;
    private JProgressBar progressBar;
    private JComboBox<String> delayUnitCombo;
    private JComboBox<String> initialDelayUnitCombo;
    private JComboBox<String> resumeDelayUnitCombo;
    
    private volatile boolean isRunning = false;
    private Thread typingThread;
    
    // Hotkey constants
    private static final int START_HOTKEY = KeyEvent.VK_F6;
    private static final int STOP_HOTKEY = KeyEvent.VK_F7;
    private static final int PAUSE_HOTKEY = KeyEvent.VK_F8;
    
    private volatile boolean isPaused = false;
    private JButton pauseButton;

    // Class to store character delay rules
    private static class CharDelayRule {
        int everyXChars;
        int delayMs;
        
        CharDelayRule(int everyXChars, int delayMs) {
            this.everyXChars = everyXChars;
            this.delayMs = delayMs;
        }
    }

    public AutoTyper() {
        setTitle("Auto Typer - EVERY X CHARACTERS");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setSize(800, 950);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(750, 900));

        // Initialize rules
        charDelayRules = new ArrayList<>();

        // MAIN PANEL with scrolling
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Title
        JLabel titleLabel = new JLabel("AUTO TYPER - EVERY X CHARACTERS", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setForeground(new Color(0, 102, 204));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(15));

        // TEXT PANEL
        JPanel textPanel = new JPanel(new BorderLayout());
        textPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " TEXT TO TYPE ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));
        textPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        textArea = new JTextArea(6, 50);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(700, 120));
        textPanel.add(scrollPane, BorderLayout.CENTER);
        
        mainPanel.add(textPanel);
        mainPanel.add(Box.createVerticalStrut(10));

        // CHARACTER DELAY PANEL
        JPanel delayPanel = new JPanel(new GridBagLayout());
        delayPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " CHARACTER DELAY ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)
        ));
        delayPanel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 5, 3, 5);
        gbc.weightx = 1;

        String[] timeUnits = {"ms", "sec"};
        delayUnitCombo = new JComboBox<>(timeUnits);
        delayUnitCombo.setFont(new Font("Arial", Font.PLAIN, 12));

        // Row 1: Range checkbox
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 5;
        useRangeDelayCheckbox = new JCheckBox("Use RANDOM RANGE");
        useRangeDelayCheckbox.setFont(new Font("Arial", Font.BOLD, 12));
        useRangeDelayCheckbox.setBackground(Color.WHITE);
        useRangeDelayCheckbox.addActionListener(e -> updateDelayFields());
        delayPanel.add(useRangeDelayCheckbox, gbc);

        // Row 2: Min/Max
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0.15;
        delayPanel.add(new JLabel("Min:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.25;
        charDelayMinField = new JTextField("30");
        charDelayMinField.setPreferredSize(new Dimension(60, 25));
        delayPanel.add(charDelayMinField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.15;
        delayPanel.add(new JLabel("Max:"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.25;
        charDelayMaxField = new JTextField("100");
        charDelayMaxField.setPreferredSize(new Dimension(60, 25));
        delayPanel.add(charDelayMaxField, gbc);

        gbc.gridx = 4;
        gbc.weightx = 0.2;
        delayPanel.add(delayUnitCombo, gbc);

        mainPanel.add(delayPanel);
        mainPanel.add(Box.createVerticalStrut(10));

        // INITIAL & RESUME DELAY PANEL
        JPanel initPanel = new JPanel(new GridBagLayout());
        initPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " INITIAL & RESUME DELAYS ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)
        ));
        initPanel.setBackground(Color.WHITE);

        GridBagConstraints gbc2 = new GridBagConstraints();
        gbc2.fill = GridBagConstraints.HORIZONTAL;
        gbc2.insets = new Insets(3, 5, 3, 5);
        gbc2.weightx = 1;

        initialDelayUnitCombo = new JComboBox<>(timeUnits);
        initialDelayUnitCombo.setSelectedItem("sec");
        resumeDelayUnitCombo = new JComboBox<>(timeUnits);
        resumeDelayUnitCombo.setSelectedItem("sec");

        // Start delay
        gbc2.gridx = 0;
        gbc2.gridy = 0;
        gbc2.gridwidth = 1;
        gbc2.weightx = 0.15;
        initPanel.add(new JLabel("Start:"), gbc2);

        gbc2.gridx = 1;
        gbc2.weightx = 0.25;
        initialDelayField = new JTextField("2");
        initialDelayField.setPreferredSize(new Dimension(60, 25));
        initPanel.add(initialDelayField, gbc2);

        gbc2.gridx = 2;
        gbc2.weightx = 0.2;
        initPanel.add(initialDelayUnitCombo, gbc2);

        // Resume delay
        gbc2.gridx = 3;
        gbc2.weightx = 0.15;
        initPanel.add(new JLabel("Resume:"), gbc2);

        gbc2.gridx = 4;
        gbc2.weightx = 0.25;
        resumeDelayField = new JTextField("1");
        resumeDelayField.setPreferredSize(new Dimension(60, 25));
        initPanel.add(resumeDelayField, gbc2);

        gbc2.gridx = 5;
        gbc2.weightx = 0.2;
        initPanel.add(resumeDelayUnitCombo, gbc2);

        mainPanel.add(initPanel);
        mainPanel.add(Box.createVerticalStrut(10));

        // EVERY X CHARACTERS DELAY RULES PANEL - MULTIPLE RULES
        JPanel rulesContainer = new JPanel();
        rulesContainer.setLayout(new BorderLayout());
        rulesContainer.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(0, 102, 204), 2),
            " ⏰ EVERY X CHARACTERS DELAY RULES (Add as many as you want) ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14),
            new Color(0, 102, 204)
        ));
        rulesContainer.setBackground(Color.WHITE);

        // Panel to hold dynamic rules
        charDelayRulesPanel = new JPanel();
        charDelayRulesPanel.setLayout(new BoxLayout(charDelayRulesPanel, BoxLayout.Y_AXIS));
        charDelayRulesPanel.setBackground(Color.WHITE);
        charDelayRulesPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        // Add button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 5, 0));
        
        addCharDelayButton = new JButton("+ ADD NEW RULE");
        addCharDelayButton.setFont(new Font("Arial", Font.BOLD, 12));
        addCharDelayButton.setBackground(new Color(46, 204, 113));
        addCharDelayButton.setForeground(Color.WHITE);
        addCharDelayButton.setFocusPainted(false);
        addCharDelayButton.addActionListener(e -> addCharDelayRuleRow());
        
        buttonPanel.add(addCharDelayButton);

        // Add scroll pane for rules
        JScrollPane rulesScrollPane = new JScrollPane(charDelayRulesPanel);
        rulesScrollPane.setBorder(null);
        rulesScrollPane.setPreferredSize(new Dimension(700, 120));
        rulesScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        rulesContainer.add(rulesScrollPane, BorderLayout.CENTER);
        rulesContainer.add(buttonPanel, BorderLayout.SOUTH);

        // Add first rule by default
        addCharDelayRuleRow();

        mainPanel.add(rulesContainer);
        mainPanel.add(Box.createVerticalStrut(10));

        // ADVANCED PANEL
        JPanel advancedPanel = new JPanel(new GridBagLayout());
        advancedPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " ADVANCED ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)
        ));
        advancedPanel.setBackground(Color.WHITE);

        GridBagConstraints gbc4 = new GridBagConstraints();
        gbc4.fill = GridBagConstraints.HORIZONTAL;
        gbc4.insets = new Insets(3, 5, 3, 5);
        gbc4.weightx = 1;

        // Loop
        gbc4.gridx = 0;
        gbc4.gridy = 0;
        gbc4.gridwidth = 1;
        gbc4.weightx = 0.15;
        loopCheckbox = new JCheckBox("Loop:");
        loopCheckbox.setFont(new Font("Arial", Font.PLAIN, 12));
        loopCheckbox.setBackground(Color.WHITE);
        advancedPanel.add(loopCheckbox, gbc4);

        gbc4.gridx = 1;
        gbc4.weightx = 0.2;
        repeatCountField = new JTextField("1");
        repeatCountField.setPreferredSize(new Dimension(60, 25));
        advancedPanel.add(repeatCountField, gbc4);

        // File buttons
        gbc4.gridx = 2;
        gbc4.gridwidth = 3;
        gbc4.weightx = 0.65;
        
        JPanel filePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        filePanel.setBackground(Color.WHITE);
        
        saveButton = new JButton("💾");
        saveButton.setToolTipText("Save Text");
        saveButton.setBackground(new Color(46, 204, 113));
        saveButton.setForeground(Color.WHITE);
        saveButton.setFocusPainted(false);
        saveButton.setPreferredSize(new Dimension(40, 30));
        
        loadButton = new JButton("📂");
        loadButton.setToolTipText("Load Text");
        loadButton.setBackground(new Color(52, 152, 219));
        loadButton.setForeground(Color.WHITE);
        loadButton.setFocusPainted(false);
        loadButton.setPreferredSize(new Dimension(40, 30));
        
        clearButton = new JButton("🗑️");
        clearButton.setToolTipText("Clear Text");
        clearButton.setBackground(new Color(231, 76, 60));
        clearButton.setForeground(Color.WHITE);
        clearButton.setFocusPainted(false);
        clearButton.setPreferredSize(new Dimension(40, 30));
        
        saveButton.addActionListener(e -> saveTextToFile());
        loadButton.addActionListener(e -> loadTextFromFile());
        clearButton.addActionListener(e -> textArea.setText(""));
        
        filePanel.add(saveButton);
        filePanel.add(loadButton);
        filePanel.add(clearButton);
        advancedPanel.add(filePanel, gbc4);

        mainPanel.add(advancedPanel);
        mainPanel.add(Box.createVerticalStrut(10));

        // CONTROL BUTTONS
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        controlPanel.setBackground(Color.WHITE);
        
        startButton = new JButton("▶ START");
        startButton.setFont(new Font("Arial", Font.BOLD, 16));
        startButton.setBackground(new Color(46, 204, 113));
        startButton.setForeground(Color.WHITE);
        startButton.setFocusPainted(false);
        startButton.setPreferredSize(new Dimension(120, 45));
        
        pauseButton = new JButton("⏸ PAUSE");
        pauseButton.setFont(new Font("Arial", Font.BOLD, 16));
        pauseButton.setBackground(new Color(241, 196, 15));
        pauseButton.setForeground(Color.WHITE);
        pauseButton.setFocusPainted(false);
        pauseButton.setPreferredSize(new Dimension(120, 45));
        pauseButton.setEnabled(false);
        
        stopButton = new JButton("⏹ STOP");
        stopButton.setFont(new Font("Arial", Font.BOLD, 16));
        stopButton.setBackground(new Color(231, 76, 60));
        stopButton.setForeground(Color.WHITE);
        stopButton.setFocusPainted(false);
        stopButton.setPreferredSize(new Dimension(120, 45));
        stopButton.setEnabled(false);

        startButton.addActionListener(e -> startTyping());
        pauseButton.addActionListener(e -> togglePause());
        stopButton.addActionListener(e -> stopTyping());

        controlPanel.add(startButton);
        controlPanel.add(pauseButton);
        controlPanel.add(stopButton);
        
        mainPanel.add(controlPanel);

        // HOTKEY BAR
        JPanel hotkeyPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 3));
        hotkeyPanel.setBackground(new Color(240, 240, 240));
        hotkeyPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        
        String[] hotkeys = {"F6:Start", "F7:Stop", "F8:Pause", "Ctrl+Enter:Start", "Esc:Stop"};
        for (String hotkey : hotkeys) {
            hotkeyPanel.add(new JLabel("⌨️ " + hotkey));
        }

        // STATUS BAR
        JPanel statusPanel = new JPanel(new BorderLayout(5, 0));
        statusPanel.setBackground(new Color(245, 245, 245));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        statusLabel = new JLabel("✅ Ready - Add EVERY X CHARACTERS rules");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(150, 18));
        progressBar.setForeground(new Color(46, 204, 113));

        statusPanel.add(statusLabel, BorderLayout.WEST);
        statusPanel.add(progressBar, BorderLayout.EAST);

        // Wrap in scroll pane
        JScrollPane mainScrollPane = new JScrollPane(mainPanel);
        mainScrollPane.setBorder(null);
        mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        add(mainScrollPane, BorderLayout.CENTER);
        
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(hotkeyPanel, BorderLayout.NORTH);
        bottomPanel.add(statusPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        // Initialize
        updateDelayFields();
        setupHotkeys();
        
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopTyping();
            }
        });
    }

    private void addCharDelayRuleRow() {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setBackground(Color.WHITE);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        
        JLabel everyLabel = new JLabel("Every");
        everyLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        everyLabel.setPreferredSize(new Dimension(40, 25));
        
        JTextField everyField = new JTextField(3);
        everyField.setText("100");
        everyField.setPreferredSize(new Dimension(50, 25));
        everyField.setMaximumSize(new Dimension(50, 25));
        everyField.setHorizontalAlignment(JTextField.CENTER);
        
        JLabel charsLabel = new JLabel("chars,");
        charsLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        charsLabel.setPreferredSize(new Dimension(45, 25));
        
        JLabel delayLabel = new JLabel("delay");
        delayLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        delayLabel.setPreferredSize(new Dimension(40, 25));
        
        JTextField delayField = new JTextField(3);
        delayField.setText("1");
        delayField.setPreferredSize(new Dimension(50, 25));
        delayField.setMaximumSize(new Dimension(50, 25));
        delayField.setHorizontalAlignment(JTextField.CENTER);
        
        JComboBox<String> unitCombo = new JComboBox<>(new String[]{"sec", "ms"});
        unitCombo.setPreferredSize(new Dimension(60, 25));
        unitCombo.setMaximumSize(new Dimension(60, 25));
        unitCombo.setSelectedItem("sec");
        
        JButton removeBtn = new JButton("✖");
        removeBtn.setFont(new Font("Arial", Font.BOLD, 12));
        removeBtn.setForeground(Color.RED);
        removeBtn.setBorderPainted(false);
        removeBtn.setContentAreaFilled(false);
        removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        removeBtn.setPreferredSize(new Dimension(30, 25));
        removeBtn.setMaximumSize(new Dimension(30, 25));
        
        int ruleIndex = charDelayRules.size();
        
        // Add to list when fields change
        everyField.addActionListener(e -> updateCharDelayRule(ruleIndex, everyField, delayField, unitCombo));
        delayField.addActionListener(e -> updateCharDelayRule(ruleIndex, everyField, delayField, unitCombo));
        unitCombo.addActionListener(e -> updateCharDelayRule(ruleIndex, everyField, delayField, unitCombo));
        
        // Also update on focus loss
        everyField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                updateCharDelayRule(ruleIndex, everyField, delayField, unitCombo);
            }
        });
        delayField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                updateCharDelayRule(ruleIndex, everyField, delayField, unitCombo);
            }
        });
        
        removeBtn.addActionListener(e -> {
            charDelayRulesPanel.remove(row);
            if (ruleIndex < charDelayRules.size()) {
                charDelayRules.remove(ruleIndex);
            }
            charDelayRulesPanel.revalidate();
            charDelayRulesPanel.repaint();
        });
        
        // Add components directly - NO RIGID AREAS, just add them
        row.add(everyLabel);
        row.add(Box.createRigidArea(new Dimension(3, 0)));
        row.add(everyField);
        row.add(Box.createRigidArea(new Dimension(3, 0)));
        row.add(charsLabel);
        row.add(Box.createRigidArea(new Dimension(3, 0)));
        row.add(delayLabel);
        row.add(Box.createRigidArea(new Dimension(3, 0)));
        row.add(delayField);
        row.add(Box.createRigidArea(new Dimension(3, 0)));
        row.add(unitCombo);
        row.add(Box.createRigidArea(new Dimension(5, 0)));
        row.add(removeBtn);
        row.add(Box.createHorizontalGlue());
        
        charDelayRulesPanel.add(row);
        charDelayRulesPanel.revalidate();
        charDelayRulesPanel.repaint();
        
        // Add initial rule
        updateCharDelayRule(ruleIndex, everyField, delayField, unitCombo);
    }

    private void updateCharDelayRule(int index, JTextField everyField, JTextField delayField, JComboBox<String> unitCombo) {
        try {
            int everyX = Integer.parseInt(everyField.getText());
            int delay = Integer.parseInt(delayField.getText());
            if (unitCombo.getSelectedItem().equals("sec")) {
                delay *= 1000;
            }
            
            CharDelayRule rule = new CharDelayRule(everyX, delay);
            if (index < charDelayRules.size()) {
                charDelayRules.set(index, rule);
            } else {
                charDelayRules.add(rule);
            }
        } catch (NumberFormatException e) {
            // Ignore invalid input
        }
    }

    private void updateDelayFields() {
        boolean useRange = useRangeDelayCheckbox.isSelected();
        charDelayMaxField.setEnabled(useRange);
        charDelayMaxField.setEditable(useRange);
    }

    private int convertToMs(String value, JComboBox<String> unitCombo) {
        try {
            int val = Integer.parseInt(value);
            if (unitCombo.getSelectedItem().equals("sec")) {
                return val * 1000;
            }
            return val;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void setupHotkeys() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .addKeyEventDispatcher(e -> {
                if (e.getID() == KeyEvent.KEY_PRESSED) {
                    if (e.getKeyCode() == START_HOTKEY && !isRunning) {
                        startTyping();
                        return true;
                    }
                    else if (e.getKeyCode() == STOP_HOTKEY && isRunning) {
                        stopTyping();
                        return true;
                    }
                    else if (e.getKeyCode() == PAUSE_HOTKEY && isRunning) {
                        togglePause();
                        return true;
                    }
                    else if (e.getKeyCode() == KeyEvent.VK_ENTER && 
                             e.isControlDown() && !isRunning) {
                        startTyping();
                        return true;
                    }
                    else if (e.getKeyCode() == KeyEvent.VK_ESCAPE && isRunning) {
                        stopTyping();
                        return true;
                    }
                }
                return false;
            });
    }

    private void togglePause() {
        isPaused = !isPaused;
        if (isPaused) {
            pauseButton.setText("▶ RESUME");
            pauseButton.setBackground(new Color(46, 204, 113));
            statusLabel.setText("⏸ PAUSED - Click Resume to continue");
            textArea.setEnabled(true);
        } else {
            pauseButton.setText("⏸ PAUSE");
            pauseButton.setBackground(new Color(241, 196, 15));
            
            int resumeDelay = convertToMs(resumeDelayField.getText(), resumeDelayUnitCombo);
            statusLabel.setText("▶ Resuming in " + (resumeDelay/1000.0) + "s...");
            
            textArea.setEnabled(false);
            
            int delay = resumeDelay;
            new Thread(() -> {
                try {
                    Thread.sleep(delay);
                    SwingUtilities.invokeLater(() -> {
                        if (!isPaused && isRunning) {
                            statusLabel.setText("▶ Resumed typing...");
                        }
                    });
                } catch (InterruptedException ignored) {}
            }).start();
        }
    }

    private void saveTextToFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("text_to_type.txt"));
        int result = fileChooser.showSaveDialog(this);
        
        if (result == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter writer = new PrintWriter(fileChooser.getSelectedFile())) {
                writer.print(textArea.getText());
                statusLabel.setText("✅ Text saved!");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error saving: " + ex.getMessage());
            }
        }
    }

    private void loadTextFromFile() {
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(this);
        
        if (result == JFileChooser.APPROVE_OPTION) {
            try (BufferedReader reader = new BufferedReader(new FileReader(fileChooser.getSelectedFile()))) {
                StringBuilder content = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
                textArea.setText(content.toString());
                statusLabel.setText("✅ Text loaded!");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error loading: " + ex.getMessage());
            }
        }
    }
private void startTyping() {
    String text = textArea.getText();
    if (text.isEmpty()) {
        JOptionPane.showMessageDialog(this, "Enter some text first!");
        return;
    }

    try {
        int minDelay = convertToMs(charDelayMinField.getText(), delayUnitCombo);
        int maxDelay = useRangeDelayCheckbox.isSelected() ? 
            convertToMs(charDelayMaxField.getText(), delayUnitCombo) : minDelay;
        
        int initialDelay = convertToMs(initialDelayField.getText(), initialDelayUnitCombo);
        int repeatCount = loopCheckbox.isSelected() ? 
            Integer.parseInt(repeatCountField.getText()) : 1;

        // Clear and rebuild rules from the UI
        charDelayRules.clear();
        
        // Loop through each row in the rules panel
        for (int i = 0; i < charDelayRulesPanel.getComponentCount(); i++) {
            Component comp = charDelayRulesPanel.getComponent(i);
            if (comp instanceof JPanel) {
                JPanel row = (JPanel) comp;
                
                // Get all components from the row
                Component[] components = row.getComponents();
                
                // Find the text fields and combo box
                JTextField everyField = null;
                JTextField delayField = null;
                JComboBox<?> unitCombo = null;
                
                for (Component c : components) {
                    if (c instanceof JTextField) {
                        if (everyField == null) {
                            everyField = (JTextField) c;
                        } else if (delayField == null) {
                            delayField = (JTextField) c;
                        }
                    } else if (c instanceof JComboBox) {
                        unitCombo = (JComboBox<?>) c;
                    }
                }
                
                // If we found all components, add the rule
                if (everyField != null && delayField != null && unitCombo != null) {
                    try {
                        int everyX = Integer.parseInt(everyField.getText().trim());
                        int delay = Integer.parseInt(delayField.getText().trim());
                        if (unitCombo.getSelectedItem().equals("sec")) {
                            delay *= 1000;
                        }
                        charDelayRules.add(new CharDelayRule(everyX, delay));
                    } catch (NumberFormatException ex) {
                        // Skip invalid rules
                    }
                }
            }
        }

        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        pauseButton.setEnabled(true);
        textArea.setEnabled(false);
        
        isRunning = true;
        isPaused = false;
        pauseButton.setText("⏸ PAUSE");
        
        // Create a copy of rules for the thread
        List<CharDelayRule> rulesCopy = new ArrayList<>(charDelayRules);
        
        typingThread = new Thread(new TypingRunnable(
            text, minDelay, maxDelay, initialDelay, repeatCount, rulesCopy));
        typingThread.start();

    } catch (NumberFormatException ex) {
        JOptionPane.showMessageDialog(this, "Enter valid positive numbers!");
    }
}

    private void stopTyping() {
        isRunning = false;
        isPaused = false;
        if (typingThread != null) {
            typingThread.interrupt();
        }
        
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        pauseButton.setEnabled(false);
        textArea.setEnabled(true);
        progressBar.setValue(0);
        statusLabel.setText("⏹ Stopped.");
    }

    private class TypingRunnable implements Runnable {
        private String text;
        private int minDelay;
        private int maxDelay;
        private int initialDelay;
        private int repeatCount;
        private List<CharDelayRule> rules;

        public TypingRunnable(String text, int minDelay, int maxDelay, int initialDelay, 
                             int repeatCount, List<CharDelayRule> rules) {
            this.text = text;
            this.minDelay = minDelay;
            this.maxDelay = maxDelay;
            this.initialDelay = initialDelay;
            this.repeatCount = repeatCount;
            this.rules = rules;
        }

        @Override
        public void run() {
            try {
                SwingUtilities.invokeLater(() -> 
                    statusLabel.setText("⏳ Starting in " + (initialDelay / 1000.0) + "s - Click target window!"));
                Thread.sleep(initialDelay);

                if (!isRunning) return;

                Robot robot = new Robot();
                
                int totalChars = text.length() * repeatCount;
                int typedChars = 0;
                int charCount = 0;

                for (int repeat = 0; repeat < repeatCount && isRunning; repeat++) {
                    for (int i = 0; i < text.length() && isRunning; i++) {
                        while (isPaused && isRunning) {
                            Thread.sleep(100);
                        }
                        
                        if (!isRunning) break;

                        char c = text.charAt(i);
                        
                        // Type the character
                        typeCharacter(robot, c);
                        
                        typedChars++;
                        charCount++;
                        
                        // Check all EVERY X CHARACTERS rules
                        for (CharDelayRule rule : rules) {
                            if (rule.everyXChars > 0 && rule.delayMs > 0 && 
                                charCount % rule.everyXChars == 0 && isRunning && !isPaused) {
                                
                                int currentRuleDelay = rule.delayMs;
                                int currentCharCount = charCount;
                                SwingUtilities.invokeLater(() -> 
                                    statusLabel.setText("⏸ Every " + rule.everyXChars + 
                                        " chars delay at char " + currentCharCount));
                                Thread.sleep(currentRuleDelay);
                            }
                        }
                        
                        // Character delay
                        int currentDelay = (maxDelay > minDelay) ? 
                            ThreadLocalRandom.current().nextInt(minDelay, maxDelay + 1) : minDelay;
                        Thread.sleep(currentDelay);
                        
                        // Update progress
                        int progress = (int)((double)typedChars / totalChars * 100);
                        int currentCharCount = charCount;
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(progress);
                            statusLabel.setText("✍️ Typing char " + currentCharCount + " (" + progress + "%)");
                        });
                    }
                }

                if (isRunning) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("✅ Done!");
                        progressBar.setValue(100);
                        stopTyping();
                    });
                }

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> 
                    statusLabel.setText("❌ Error: " + e.getMessage()));
            }
        }

        private void typeCharacter(Robot robot, char c) {
            try {
                if (Character.isLetter(c)) {
                    boolean isUpper = Character.isUpperCase(c);
                    int keyCode = KeyEvent.getExtendedKeyCodeForChar(c);
                    
                    if (keyCode != KeyEvent.VK_UNDEFINED) {
                        if (isUpper) robot.keyPress(KeyEvent.VK_SHIFT);
                        robot.keyPress(keyCode);
                        robot.keyRelease(keyCode);
                        if (isUpper) robot.keyRelease(KeyEvent.VK_SHIFT);
                    }
                } else {
                    // Handle special characters
                    switch (c) {
                        case '\n': robot.keyPress(KeyEvent.VK_ENTER); robot.keyRelease(KeyEvent.VK_ENTER); break;
                        case '\t': robot.keyPress(KeyEvent.VK_TAB); robot.keyRelease(KeyEvent.VK_TAB); break;
                        case ' ': robot.keyPress(KeyEvent.VK_SPACE); robot.keyRelease(KeyEvent.VK_SPACE); break;
                        case '!': shiftKey(robot, KeyEvent.VK_1); break;
                        case '@': shiftKey(robot, KeyEvent.VK_2); break;
                        case '#': shiftKey(robot, KeyEvent.VK_3); break;
                        case '$': shiftKey(robot, KeyEvent.VK_4); break;
                        case '%': shiftKey(robot, KeyEvent.VK_5); break;
                        case '^': shiftKey(robot, KeyEvent.VK_6); break;
                        case '&': shiftKey(robot, KeyEvent.VK_7); break;
                        case '*': shiftKey(robot, KeyEvent.VK_8); break;
                        case '(': shiftKey(robot, KeyEvent.VK_9); break;
                        case ')': shiftKey(robot, KeyEvent.VK_0); break;
                        case '-': robot.keyPress(KeyEvent.VK_MINUS); robot.keyRelease(KeyEvent.VK_MINUS); break;
                        case '_': shiftKey(robot, KeyEvent.VK_MINUS); break;
                        case '=': robot.keyPress(KeyEvent.VK_EQUALS); robot.keyRelease(KeyEvent.VK_EQUALS); break;
                        case '+': shiftKey(robot, KeyEvent.VK_EQUALS); break;
                        case '[': robot.keyPress(KeyEvent.VK_OPEN_BRACKET); robot.keyRelease(KeyEvent.VK_OPEN_BRACKET); break;
                        case ']': robot.keyPress(KeyEvent.VK_CLOSE_BRACKET); robot.keyRelease(KeyEvent.VK_CLOSE_BRACKET); break;
                        case '{': shiftKey(robot, KeyEvent.VK_OPEN_BRACKET); break;
                        case '}': shiftKey(robot, KeyEvent.VK_CLOSE_BRACKET); break;
                        case '\\': robot.keyPress(KeyEvent.VK_BACK_SLASH); robot.keyRelease(KeyEvent.VK_BACK_SLASH); break;
                        case '|': shiftKey(robot, KeyEvent.VK_BACK_SLASH); break;
                        case ';': robot.keyPress(KeyEvent.VK_SEMICOLON); robot.keyRelease(KeyEvent.VK_SEMICOLON); break;
                        case ':': shiftKey(robot, KeyEvent.VK_SEMICOLON); break;
                        case '\'': robot.keyPress(KeyEvent.VK_QUOTE); robot.keyRelease(KeyEvent.VK_QUOTE); break;
                        case '"': shiftKey(robot, KeyEvent.VK_QUOTE); break;
                        case ',': robot.keyPress(KeyEvent.VK_COMMA); robot.keyRelease(KeyEvent.VK_COMMA); break;
                        case '<': shiftKey(robot, KeyEvent.VK_COMMA); break;
                        case '.': robot.keyPress(KeyEvent.VK_PERIOD); robot.keyRelease(KeyEvent.VK_PERIOD); break;
                        case '>': shiftKey(robot, KeyEvent.VK_PERIOD); break;
                        case '/': robot.keyPress(KeyEvent.VK_SLASH); robot.keyRelease(KeyEvent.VK_SLASH); break;
                        case '?': shiftKey(robot, KeyEvent.VK_SLASH); break;
                        case '`': robot.keyPress(KeyEvent.VK_BACK_QUOTE); robot.keyRelease(KeyEvent.VK_BACK_QUOTE); break;
                        case '~': shiftKey(robot, KeyEvent.VK_BACK_QUOTE); break;
                        default:
                            if (Character.isDigit(c)) {
                                int digit = Character.getNumericValue(c);
                                int[] keys = {KeyEvent.VK_0, KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, 
                                            KeyEvent.VK_4, KeyEvent.VK_5, KeyEvent.VK_6, KeyEvent.VK_7, 
                                            KeyEvent.VK_8, KeyEvent.VK_9};
                                robot.keyPress(keys[digit]);
                                robot.keyRelease(keys[digit]);
                            }
                    }
                }
            } catch (Exception ex) {
                // Skip character
            }
        }

        private void shiftKey(Robot robot, int keyCode) {
            robot.keyPress(KeyEvent.VK_SHIFT);
            robot.keyPress(keyCode);
            robot.keyRelease(keyCode);
            robot.keyRelease(KeyEvent.VK_SHIFT);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AutoTyper().setVisible(true));
    }
}