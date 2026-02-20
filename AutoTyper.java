import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.io.*;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class AutoTyper extends JFrame {
    private JTextArea textArea;
    private JTextField charDelayMinField;
    private JTextField charDelayMaxField;
    private JTextField initialDelayField;
    private JTextField repeatCountField;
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
    
    private volatile boolean isRunning = false;
    private Thread typingThread;
    private Random random = new Random();
    
    // Hotkey constants
    private static final int START_HOTKEY = KeyEvent.VK_F6;
    private static final int STOP_HOTKEY = KeyEvent.VK_F7;
    private static final int PAUSE_HOTKEY = KeyEvent.VK_F8;
    
    private volatile boolean isPaused = false;
    private JButton pauseButton;

    public AutoTyper() {
        setTitle("Auto Typer - FIXED LAYOUT");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setSize(700, 800);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(650, 750));

        // MAIN PANEL with BoxLayout for proper vertical stacking
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        // Title
        JLabel titleLabel = new JLabel("AUTO TYPER", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setForeground(new Color(0, 102, 204));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(15));

        // TEXT PANEL - FIXED SIZE
        JPanel textPanel = new JPanel(new BorderLayout());
        textPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " TEXT TO TYPE ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));
        textPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        textPanel.setPreferredSize(new Dimension(650, 200));

        textArea = new JTextArea(8, 50);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 150));
        textPanel.add(scrollPane, BorderLayout.CENTER);
        
        mainPanel.add(textPanel);
        mainPanel.add(Box.createVerticalStrut(15));

        // DELAY PANEL - USING GRIDBAG BUT WITH PROPER WEIGHTS
        JPanel delayPanel = new JPanel(new GridBagLayout());
        delayPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " DELAY SETTINGS ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));
        delayPanel.setBackground(Color.WHITE);
        delayPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.weightx = 1;

        // Unit selectors
        String[] timeUnits = {"Milliseconds", "Seconds"};
        delayUnitCombo = new JComboBox<>(timeUnits);
        delayUnitCombo.setFont(new Font("Arial", Font.PLAIN, 14));
        
        initialDelayUnitCombo = new JComboBox<>(timeUnits);
        initialDelayUnitCombo.setFont(new Font("Arial", Font.PLAIN, 14));

        // Row 1: Range checkbox
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        useRangeDelayCheckbox = new JCheckBox("Use RANDOM DELAY RANGE (instead of fixed)");
        useRangeDelayCheckbox.setFont(new Font("Arial", Font.BOLD, 14));
        useRangeDelayCheckbox.setBackground(Color.WHITE);
        useRangeDelayCheckbox.addActionListener(e -> updateDelayFields());
        delayPanel.add(useRangeDelayCheckbox, gbc);

        // Row 2: Min Delay
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0.3;
        JLabel minDelayLabel = new JLabel("Min Delay:");
        minDelayLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        delayPanel.add(minDelayLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        charDelayMinField = new JTextField("30");
        charDelayMinField.setFont(new Font("Arial", Font.PLAIN, 14));
        charDelayMinField.setPreferredSize(new Dimension(80, 30));
        delayPanel.add(charDelayMinField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.3;
        delayPanel.add(delayUnitCombo, gbc);

        // Row 3: Max Delay
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.3;
        JLabel maxDelayLabel = new JLabel("Max Delay:");
        maxDelayLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        delayPanel.add(maxDelayLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        charDelayMaxField = new JTextField("100");
        charDelayMaxField.setFont(new Font("Arial", Font.PLAIN, 14));
        charDelayMaxField.setPreferredSize(new Dimension(80, 30));
        delayPanel.add(charDelayMaxField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.3;
        delayPanel.add(new JLabel("(same unit)"), gbc);

        // Row 4: Note
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 3;
        gbc.weightx = 1;
        JLabel fixedNoteLabel = new JLabel("✓ When range OFF, only Min Delay is used");
        fixedNoteLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        fixedNoteLabel.setForeground(new Color(0, 150, 0));
        delayPanel.add(fixedNoteLabel, gbc);

        // Row 5: Initial Delay
        gbc.gridy = 4;
        gbc.gridwidth = 1;
        gbc.weightx = 0.3;
        JLabel initialDelayLabel = new JLabel("Initial Delay:");
        initialDelayLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        delayPanel.add(initialDelayLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        initialDelayField = new JTextField("2");
        initialDelayField.setFont(new Font("Arial", Font.PLAIN, 14));
        initialDelayField.setPreferredSize(new Dimension(80, 30));
        delayPanel.add(initialDelayField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.3;
        initialDelayUnitCombo.setSelectedItem("Seconds"); // Default to seconds for initial delay
        delayPanel.add(initialDelayUnitCombo, gbc);

        mainPanel.add(delayPanel);
        mainPanel.add(Box.createVerticalStrut(15));

        // ADVANCED PANEL
        JPanel advancedPanel = new JPanel(new GridBagLayout());
        advancedPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.BLACK, 1),
            " ADVANCED ",
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));
        advancedPanel.setBackground(Color.WHITE);
        advancedPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        GridBagConstraints gbc2 = new GridBagConstraints();
        gbc2.fill = GridBagConstraints.HORIZONTAL;
        gbc2.insets = new Insets(8, 10, 8, 10);
        gbc2.weightx = 1;

        // Row 1: Loop
        gbc2.gridx = 0;
        gbc2.gridy = 0;
        gbc2.gridwidth = 1;
        gbc2.weightx = 0.3;
        loopCheckbox = new JCheckBox("Loop/Repeat:");
        loopCheckbox.setFont(new Font("Arial", Font.PLAIN, 14));
        loopCheckbox.setBackground(Color.WHITE);
        advancedPanel.add(loopCheckbox, gbc2);

        gbc2.gridx = 1;
        gbc2.weightx = 0.7;
        repeatCountField = new JTextField("1");
        repeatCountField.setFont(new Font("Arial", Font.PLAIN, 14));
        repeatCountField.setPreferredSize(new Dimension(80, 30));
        advancedPanel.add(repeatCountField, gbc2);

        // Row 2: File buttons
        gbc2.gridx = 0;
        gbc2.gridy = 1;
        gbc2.gridwidth = 2;
        gbc2.weightx = 1;
        
        JPanel filePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        filePanel.setBackground(Color.WHITE);
        
        saveButton = new JButton("💾 SAVE");
        saveButton.setFont(new Font("Arial", Font.BOLD, 14));
        saveButton.setBackground(new Color(46, 204, 113));
        saveButton.setForeground(Color.WHITE);
        saveButton.setFocusPainted(false);
        saveButton.setPreferredSize(new Dimension(100, 35));
        
        loadButton = new JButton("📂 LOAD");
        loadButton.setFont(new Font("Arial", Font.BOLD, 14));
        loadButton.setBackground(new Color(52, 152, 219));
        loadButton.setForeground(Color.WHITE);
        loadButton.setFocusPainted(false);
        loadButton.setPreferredSize(new Dimension(100, 35));
        
        clearButton = new JButton("🗑️ CLEAR");
        clearButton.setFont(new Font("Arial", Font.BOLD, 14));
        clearButton.setBackground(new Color(231, 76, 60));
        clearButton.setForeground(Color.WHITE);
        clearButton.setFocusPainted(false);
        clearButton.setPreferredSize(new Dimension(100, 35));
        
        saveButton.addActionListener(e -> saveTextToFile());
        loadButton.addActionListener(e -> loadTextFromFile());
        clearButton.addActionListener(e -> textArea.setText(""));
        
        filePanel.add(saveButton);
        filePanel.add(loadButton);
        filePanel.add(clearButton);
        advancedPanel.add(filePanel, gbc2);

        mainPanel.add(advancedPanel);
        mainPanel.add(Box.createVerticalStrut(15));

        // CONTROL BUTTONS - BIG
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        controlPanel.setBackground(Color.WHITE);
        controlPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        startButton = new JButton("▶ START");
        startButton.setFont(new Font("Arial", Font.BOLD, 20));
        startButton.setBackground(new Color(46, 204, 113));
        startButton.setForeground(Color.WHITE);
        startButton.setFocusPainted(false);
        startButton.setPreferredSize(new Dimension(150, 60));
        
        pauseButton = new JButton("⏸ PAUSE");
        pauseButton.setFont(new Font("Arial", Font.BOLD, 20));
        pauseButton.setBackground(new Color(241, 196, 15));
        pauseButton.setForeground(Color.WHITE);
        pauseButton.setFocusPainted(false);
        pauseButton.setPreferredSize(new Dimension(150, 60));
        pauseButton.setEnabled(false);
        
        stopButton = new JButton("⏹ STOP");
        stopButton.setFont(new Font("Arial", Font.BOLD, 20));
        stopButton.setBackground(new Color(231, 76, 60));
        stopButton.setForeground(Color.WHITE);
        stopButton.setFocusPainted(false);
        stopButton.setPreferredSize(new Dimension(150, 60));
        stopButton.setEnabled(false);

        startButton.addActionListener(e -> startTyping());
        pauseButton.addActionListener(e -> togglePause());
        stopButton.addActionListener(e -> stopTyping());

        controlPanel.add(startButton);
        controlPanel.add(pauseButton);
        controlPanel.add(stopButton);
        
        mainPanel.add(controlPanel);
        mainPanel.add(Box.createVerticalStrut(10));

        // HOTKEY BAR
        JPanel hotkeyPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        hotkeyPanel.setBackground(new Color(240, 240, 240));
        hotkeyPanel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        hotkeyPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        
        String[] hotkeys = {"F6: Start", "F7: Stop", "F8: Pause", "Ctrl+Enter: Start", "Esc: Stop"};
        for (String hotkey : hotkeys) {
            JLabel label = new JLabel("⌨️ " + hotkey);
            label.setFont(new Font("Arial", Font.PLAIN, 12));
            hotkeyPanel.add(label);
        }

        // STATUS BAR
        JPanel statusPanel = new JPanel(new BorderLayout(10, 5));
        statusPanel.setBackground(new Color(245, 245, 245));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        statusPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));

        statusLabel = new JLabel("✅ Ready - Set your delay range");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(200, 22));
        progressBar.setForeground(new Color(46, 204, 113));

        statusPanel.add(statusLabel, BorderLayout.WEST);
        statusPanel.add(progressBar, BorderLayout.EAST);

        // Add everything to frame
        add(mainPanel, BorderLayout.CENTER);
        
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

    private void updateDelayFields() {
        boolean useRange = useRangeDelayCheckbox.isSelected();
        charDelayMaxField.setEnabled(useRange);
        charDelayMaxField.setEditable(useRange);
        if (!useRange) {
            charDelayMaxField.setText(charDelayMinField.getText());
        }
    }

    private int convertToMs(String value, JComboBox<String> unitCombo) {
        int val = Integer.parseInt(value);
        if (unitCombo.getSelectedItem().equals("Seconds")) {
            return val * 1000;
        }
        return val;
    }

    private void setupHotkeys() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .addKeyEventDispatcher(new KeyEventDispatcher() {
                @Override
                public boolean dispatchKeyEvent(KeyEvent e) {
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
                }
            });
    }

    private void togglePause() {
        isPaused = !isPaused;
        if (isPaused) {
            pauseButton.setText("▶ RESUME");
            pauseButton.setBackground(new Color(46, 204, 113));
            statusLabel.setText("⏸ PAUSED - Press F8 or click Resume");
        } else {
            pauseButton.setText("⏸ PAUSE");
            pauseButton.setBackground(new Color(241, 196, 15));
            statusLabel.setText("▶ Resumed typing...");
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
            int maxDelay;
            
            if (useRangeDelayCheckbox.isSelected()) {
                maxDelay = convertToMs(charDelayMaxField.getText(), delayUnitCombo);
                if (maxDelay < minDelay) {
                    JOptionPane.showMessageDialog(this, "Max delay must be >= Min delay!");
                    return;
                }
            } else {
                maxDelay = minDelay;
            }
            
            int initialDelay = convertToMs(initialDelayField.getText(), initialDelayUnitCombo);
            int repeatCount = loopCheckbox.isSelected() ? 
                Integer.parseInt(repeatCountField.getText()) : 1;

            if (minDelay < 0 || maxDelay < 0 || initialDelay < 0 || repeatCount < 1) {
                throw new NumberFormatException();
            }

            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            pauseButton.setEnabled(true);
            textArea.setEnabled(false);
            charDelayMinField.setEnabled(false);
            charDelayMaxField.setEnabled(false);
            initialDelayField.setEnabled(false);
            repeatCountField.setEnabled(false);
            useRangeDelayCheckbox.setEnabled(false);
            delayUnitCombo.setEnabled(false);
            initialDelayUnitCombo.setEnabled(false);
            
            isRunning = true;
            isPaused = false;
            pauseButton.setText("⏸ PAUSE");
            
            String rangeText = useRangeDelayCheckbox.isSelected() ? 
                "random " + minDelay + "-" + maxDelay + "ms" : 
                "fixed " + minDelay + "ms";
            statusLabel.setText("⏳ Starting with " + rangeText + " delay...");
            
            typingThread = new Thread(new TypingRunnable(text, minDelay, maxDelay, initialDelay, repeatCount));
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
        charDelayMinField.setEnabled(true);
        charDelayMaxField.setEnabled(useRangeDelayCheckbox.isSelected());
        initialDelayField.setEnabled(true);
        repeatCountField.setEnabled(true);
        useRangeDelayCheckbox.setEnabled(true);
        delayUnitCombo.setEnabled(true);
        initialDelayUnitCombo.setEnabled(true);
        progressBar.setValue(0);
        statusLabel.setText("⏹ Stopped.");
    }

    private class TypingRunnable implements Runnable {
        private String text;
        private int minDelay;
        private int maxDelay;
        private int initialDelay;
        private int repeatCount;

        public TypingRunnable(String text, int minDelay, int maxDelay, int initialDelay, int repeatCount) {
            this.text = text;
            this.minDelay = minDelay;
            this.maxDelay = maxDelay;
            this.initialDelay = initialDelay;
            this.repeatCount = repeatCount;
        }

        @Override
        public void run() {
            try {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("⏳ Starting in " + (initialDelay / 1000.0) + "s - Click target window!");
                });
                Thread.sleep(initialDelay);

                if (!isRunning) return;

                Robot robot = new Robot();
                
                int totalChars = text.length() * repeatCount;
                int typedChars = 0;

                for (int repeat = 0; repeat < repeatCount && isRunning; repeat++) {
                    for (int i = 0; i < text.length() && isRunning; i++) {
                        while (isPaused && isRunning) {
                            Thread.sleep(100);
                        }
                        
                        if (!isRunning) break;

                        char c = text.charAt(i);
                        
                        if (Character.isUpperCase(c)) {
                            robot.keyPress(KeyEvent.VK_SHIFT);
                            robot.keyPress(Character.toUpperCase(c));
                            robot.keyRelease(Character.toUpperCase(c));
                            robot.keyRelease(KeyEvent.VK_SHIFT);
                        } else {
                            switch (c) {
                                case '\n': robot.keyPress(KeyEvent.VK_ENTER); robot.keyRelease(KeyEvent.VK_ENTER); break;
                                case '\t': robot.keyPress(KeyEvent.VK_TAB); robot.keyRelease(KeyEvent.VK_TAB); break;
                                case ' ': robot.keyPress(KeyEvent.VK_SPACE); robot.keyRelease(KeyEvent.VK_SPACE); break;
                                default:
                                    robot.keyPress(Character.toUpperCase(c));
                                    robot.keyRelease(Character.toUpperCase(c));
                            }
                        }
                        
                        typedChars++;
                        
                        int currentDelay;
                        if (maxDelay > minDelay) {
                            currentDelay = ThreadLocalRandom.current().nextInt(minDelay, maxDelay + 1);
                        } else {
                            currentDelay = minDelay;
                        }
                        
                        Thread.sleep(currentDelay);
                        
                        final int progress = (int)((double)typedChars / totalChars * 100);
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(progress);
                            statusLabel.setText("✍️ Typing... " + progress + "% (" + currentDelay + "ms)");
                        });
                    }
                    
                    if (repeat < repeatCount - 1 && isRunning) {
                        Thread.sleep(500);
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
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("❌ Error: " + e.getMessage());
                });
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new AutoTyper().setVisible(true);
        });
    }
}
