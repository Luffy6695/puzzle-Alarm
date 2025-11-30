import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import javax.sound.sampled.*;

public class PuzzleAlarmClock extends JFrame {
    private JTabbedPane tabbedPane;
    private JLabel timeLabel;
    private JLabel dateLabel;
    private DefaultTableModel alarmTableModel;
    private JTable alarmTable;
    private List<AlarmData> alarms = new ArrayList<>();
    
    private javax.swing.Timer clockTimer;
    private javax.swing.Timer alarmCheckTimer;
    private javax.swing.Timer stopwatchTimer;
    private javax.swing.Timer countdownTimer;
    
    private long stopwatchStart = 0;
    private long stopwatchElapsed = 0;
    private boolean stopwatchRunning = false;
    
    private int timerSeconds = 0;
    private int timerRemaining = 0;
    private boolean timerRunning = false;
    
    private JLabel stopwatchLabel;
    private JLabel timerLabel;
    
    private volatile boolean alarmRinging = false;
    private Thread soundThread;
    
    public PuzzleAlarmClock() {
        setTitle("Advanced Puzzle Alarm Clock");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(30, 30, 40));
        
        createUI();
        startClock();
        startAlarmChecker();
        
        setSize(1000, 750);
        setMinimumSize(new Dimension(900, 650));
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void createUI() {
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 16));
        tabbedPane.setBackground(new Color(40, 40, 50));
        tabbedPane.setForeground(Color.WHITE);
        
        tabbedPane.addTab("⏰ Alarms", createAlarmsPanel());
        tabbedPane.addTab("🕐 Clock", createClockPanel());
        tabbedPane.addTab("⏱️ Stopwatch", createStopwatchPanel());
        tabbedPane.addTab("⏲️ Timer", createTimerPanel());
        
        add(tabbedPane, BorderLayout.CENTER);
    }
    
    private JPanel createAlarmsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(30, 30, 40));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // Alarm table
        String[] columns = {"Time", "Puzzle", "Ringtone", "Repeat", "Enabled"};
        alarmTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4; // Only enabled checkbox is editable
            }
            
            @Override
            public Class<?> getColumnClass(int column) {
                return column == 4 ? Boolean.class : String.class;
            }
        };
        
        alarmTable = new JTable(alarmTableModel);
        alarmTable.setFont(new Font("Arial", Font.PLAIN, 16));
        alarmTable.setRowHeight(40);
        alarmTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 16));
        alarmTable.getTableHeader().setBackground(new Color(0, 150, 100));
        alarmTable.getTableHeader().setForeground(Color.WHITE);
        alarmTable.setSelectionBackground(new Color(0, 200, 150));
        
        JScrollPane scrollPane = new JScrollPane(alarmTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(0, 255, 150), 2));
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(new Color(30, 30, 40));
        
        JButton addButton = createStyledButton("Add Alarm", new Color(0, 200, 100));
        addButton.addActionListener(e -> showAddAlarmDialog());
        
        JButton editButton = createStyledButton("Edit", new Color(0, 150, 200));
        editButton.addActionListener(e -> editSelectedAlarm());
        
        JButton deleteButton = createStyledButton("Delete", new Color(200, 50, 50));
        deleteButton.addActionListener(e -> deleteSelectedAlarm());
        
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createClockPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(30, 30, 40));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(20, 0, 20, 0);
        
        timeLabel = new JLabel("00:00:00", SwingConstants.CENTER);
        timeLabel.setFont(new Font("Arial", Font.BOLD, 120));
        timeLabel.setForeground(new Color(0, 255, 150));
        panel.add(timeLabel, gbc);
        
        gbc.gridy = 1;
        dateLabel = new JLabel("", SwingConstants.CENTER);
        dateLabel.setFont(new Font("Arial", Font.PLAIN, 28));
        dateLabel.setForeground(Color.LIGHT_GRAY);
        panel.add(dateLabel, gbc);
        
        return panel;
    }
    
    private JPanel createStopwatchPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(30, 30, 40));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(30, 0, 30, 0);
        
        stopwatchLabel = new JLabel("00:00:00.0", SwingConstants.CENTER);
        stopwatchLabel.setFont(new Font("Arial", Font.BOLD, 100));
        stopwatchLabel.setForeground(new Color(0, 200, 255));
        panel.add(stopwatchLabel, gbc);
        
        gbc.gridy = 1;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(new Color(30, 30, 40));
        
        JButton startStopButton = createStyledButton("Start", new Color(0, 200, 100));
        JButton resetButton = createStyledButton("Reset", new Color(200, 100, 0));
        
        startStopButton.addActionListener(e -> {
            if (!stopwatchRunning) {
                startStopwatch();
                startStopButton.setText("Stop");
                startStopButton.setBackground(new Color(200, 50, 50));
            } else {
                stopStopwatch();
                startStopButton.setText("Start");
                startStopButton.setBackground(new Color(0, 200, 100));
            }
        });
        
        resetButton.addActionListener(e -> {
            resetStopwatch();
            startStopButton.setText("Start");
            startStopButton.setBackground(new Color(0, 200, 100));
        });
        
        buttonPanel.add(startStopButton);
        buttonPanel.add(resetButton);
        panel.add(buttonPanel, gbc);
        
        return panel;
    }
    
    private JPanel createTimerPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(30, 30, 40));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(30, 0, 30, 0);
        
        timerLabel = new JLabel("00:00:00", SwingConstants.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 100));
        timerLabel.setForeground(new Color(255, 150, 0));
        panel.add(timerLabel, gbc);
        
        // Time input panel
        gbc.gridy = 1;
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        inputPanel.setBackground(new Color(30, 30, 40));
        
        JLabel hoursLabel = createLabel("Hours:");
        SpinnerModel hoursModel = new SpinnerNumberModel(0, 0, 23, 1);
        JSpinner hoursSpinner = createSpinner(hoursModel);
        
        JLabel minutesLabel = createLabel("Minutes:");
        SpinnerModel minutesModel = new SpinnerNumberModel(0, 0, 59, 1);
        JSpinner minutesSpinner = createSpinner(minutesModel);
        
        JLabel secondsLabel = createLabel("Seconds:");
        SpinnerModel secondsModel = new SpinnerNumberModel(0, 0, 59, 1);
        JSpinner secondsSpinner = createSpinner(secondsModel);
        
        inputPanel.add(hoursLabel);
        inputPanel.add(hoursSpinner);
        inputPanel.add(minutesLabel);
        inputPanel.add(minutesSpinner);
        inputPanel.add(secondsLabel);
        inputPanel.add(secondsSpinner);
        panel.add(inputPanel, gbc);
        
        // Button panel
        gbc.gridy = 2;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(new Color(30, 30, 40));
        
        JButton startStopButton = createStyledButton("Start", new Color(0, 200, 100));
        JButton resetButton = createStyledButton("Reset", new Color(200, 100, 0));
        
        startStopButton.addActionListener(e -> {
            if (!timerRunning) {
                int h = (Integer) hoursSpinner.getValue();
                int m = (Integer) minutesSpinner.getValue();
                int s = (Integer) secondsSpinner.getValue();
                timerSeconds = h * 3600 + m * 60 + s;
                
                if (timerSeconds > 0) {
                    startTimer();
                    startStopButton.setText("Stop");
                    startStopButton.setBackground(new Color(200, 50, 50));
                }
            } else {
                stopTimer();
                startStopButton.setText("Start");
                startStopButton.setBackground(new Color(0, 200, 100));
            }
        });
        
        resetButton.addActionListener(e -> {
            resetTimer();
            startStopButton.setText("Start");
            startStopButton.setBackground(new Color(0, 200, 100));
        });
        
        buttonPanel.add(startStopButton);
        buttonPanel.add(resetButton);
        panel.add(buttonPanel, gbc);
        
        return panel;
    }
    
    private void showAddAlarmDialog() {
        JDialog dialog = new JDialog(this, "Add New Alarm", true);
        dialog.setLayout(new GridBagLayout());
        dialog.setSize(500, 450);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(new Color(40, 40, 50));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Time
        gbc.gridx = 0; gbc.gridy = 0;
        dialog.add(createLabel("Time:"), gbc);
        
        JPanel timePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        timePanel.setBackground(new Color(40, 40, 50));
        SpinnerModel hourModel = new SpinnerNumberModel(7, 0, 23, 1);
        JSpinner hourSpinner = createSpinner(hourModel);
        SpinnerModel minuteModel = new SpinnerNumberModel(0, 0, 59, 1);
        JSpinner minuteSpinner = createSpinner(minuteModel);
        timePanel.add(hourSpinner);
        timePanel.add(new JLabel(":"));
        timePanel.add(minuteSpinner);
        gbc.gridx = 1;
        dialog.add(timePanel, gbc);
        
        // Puzzle Type
        gbc.gridx = 0; gbc.gridy = 1;
        dialog.add(createLabel("Puzzle:"), gbc);
        String[] puzzles = {"Math Problem", "Pattern Recognition", "Type This Text", "Memory Challenge", "Sequence Puzzle"};
        JComboBox<String> puzzleCombo = new JComboBox<>(puzzles);
        puzzleCombo.setFont(new Font("Arial", Font.PLAIN, 16));
        gbc.gridx = 1;
        dialog.add(puzzleCombo, gbc);
        
        // Ringtone
        gbc.gridx = 0; gbc.gridy = 2;
        dialog.add(createLabel("Ringtone:"), gbc);
        String[] ringtones = {"Beep-Beep", "Two-Tone", "Rising Alarm", "Classic Bell"};
        JComboBox<String> ringtoneCombo = new JComboBox<>(ringtones);
        ringtoneCombo.setFont(new Font("Arial", Font.PLAIN, 16));
        gbc.gridx = 1;
        dialog.add(ringtoneCombo, gbc);
        
        // Repeat days
        gbc.gridx = 0; gbc.gridy = 3;
        dialog.add(createLabel("Repeat:"), gbc);
        
        JPanel daysPanel = new JPanel(new GridLayout(2, 4, 5, 5));
        daysPanel.setBackground(new Color(40, 40, 50));
        String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun", "Daily"};
        JCheckBox[] dayBoxes = new JCheckBox[8];
        for (int i = 0; i < days.length; i++) {
            dayBoxes[i] = new JCheckBox(days[i]);
            dayBoxes[i].setFont(new Font("Arial", Font.PLAIN, 14));
            dayBoxes[i].setForeground(Color.WHITE);
            dayBoxes[i].setBackground(new Color(40, 40, 50));
            daysPanel.add(dayBoxes[i]);
        }
        
        // Daily checkbox selects all
        dayBoxes[7].addActionListener(e -> {
            boolean selected = dayBoxes[7].isSelected();
            for (int i = 0; i < 7; i++) {
                dayBoxes[i].setSelected(selected);
            }
        });
        
        gbc.gridx = 1;
        dialog.add(daysPanel, gbc);
        
        // Buttons
        gbc.gridx = 0; gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(new Color(40, 40, 50));
        
        JButton saveButton = createStyledButton("Save", new Color(0, 200, 100));
        JButton cancelButton = createStyledButton("Cancel", new Color(200, 50, 50));
        
        saveButton.addActionListener(e -> {
            int hour = (Integer) hourSpinner.getValue();
            int minute = (Integer) minuteSpinner.getValue();
            String puzzle = (String) puzzleCombo.getSelectedItem();
            String ringtone = (String) ringtoneCombo.getSelectedItem();
            
            List<String> repeatDays = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                if (dayBoxes[i].isSelected()) {
                    repeatDays.add(days[i]);
                }
            }
            
            AlarmData alarm = new AlarmData(hour, minute, puzzle, ringtone, repeatDays);
            alarms.add(alarm);
            updateAlarmTable();
            dialog.dispose();
        });
        
        cancelButton.addActionListener(e -> dialog.dispose());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);
        dialog.add(buttonPanel, gbc);
        
        dialog.setVisible(true);
    }
    
    private void editSelectedAlarm() {
        int selected = alarmTable.getSelectedRow();
        if (selected == -1) {
            JOptionPane.showMessageDialog(this, "Please select an alarm to edit", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        AlarmData alarm = alarms.get(selected);
        JOptionPane.showMessageDialog(this, "Edit functionality: Select and click Add Alarm to create new one", "Info", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void deleteSelectedAlarm() {
        int selected = alarmTable.getSelectedRow();
        if (selected == -1) {
            JOptionPane.showMessageDialog(this, "Please select an alarm to delete", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete this alarm?", 
            "Confirm Delete", 
            JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            alarms.remove(selected);
            updateAlarmTable();
        }
    }
    
    private void updateAlarmTable() {
        alarmTableModel.setRowCount(0);
        for (AlarmData alarm : alarms) {
            alarmTableModel.addRow(new Object[]{
                String.format("%02d:%02d", alarm.hour, alarm.minute),
                alarm.puzzle,
                alarm.ringtone,
                alarm.getRepeatString(),
                alarm.enabled
            });
        }
    }
    
    private void startClock() {
        clockTimer = new javax.swing.Timer(1000, e -> updateTime());
        clockTimer.start();
        updateTime();
    }
    
    private void updateTime() {
        LocalTime now = LocalTime.now();
        LocalDate today = LocalDate.now();
        
        if (timeLabel != null) {
            timeLabel.setText(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            dateLabel.setText(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy")));
        }
    }
    
    private void startAlarmChecker() {
        alarmCheckTimer = new javax.swing.Timer(1000, e -> checkAlarms());
        alarmCheckTimer.start();
    }
    
    private void checkAlarms() {
        if (alarmRinging) return;
        
        LocalTime now = LocalTime.now();
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        
        for (int i = 0; i < alarms.size(); i++) {
            AlarmData alarm = alarms.get(i);
            if (!alarm.enabled) continue;
            
            if (now.getHour() == alarm.hour && now.getMinute() == alarm.minute && now.getSecond() == 0) {
                if (alarm.shouldRingToday(today)) {
                    triggerAlarm(alarm);
                    break;
                }
            }
        }
    }
    
    private void triggerAlarm(AlarmData alarm) {
        alarmRinging = true;
        playAlarmSound(alarm.ringtone);
        showPuzzleDialog(alarm.puzzle);
    }
    
    private void playAlarmSound(String ringtone) {
        soundThread = new Thread(() -> {
            try {
                AudioFormat af = new AudioFormat(44100, 16, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(af);
                line.open(af);
                line.start();
                
                while (alarmRinging) {
                    switch (ringtone) {
                        case "Beep-Beep":
                            line.write(generateTone(880, 300, af), 0, generateTone(880, 300, af).length);
                            Thread.sleep(200);
                            line.write(generateTone(880, 300, af), 0, generateTone(880, 300, af).length);
                            Thread.sleep(800);
                            break;
                        case "Two-Tone":
                            line.write(generateTone(880, 500, af), 0, generateTone(880, 500, af).length);
                            line.write(generateTone(1046, 500, af), 0, generateTone(1046, 500, af).length);
                            Thread.sleep(100);
                            break;
                        case "Rising Alarm":
                            for (int freq = 400; freq <= 1000 && alarmRinging; freq += 100) {
                                line.write(generateTone(freq, 200, af), 0, generateTone(freq, 200, af).length);
                            }
                            break;
                        case "Classic Bell":
                            line.write(generateTone(1200, 600, af), 0, generateTone(1200, 600, af).length);
                            Thread.sleep(400);
                            break;
                    }
                }
                
                line.drain();
                line.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        soundThread.start();
    }
    
    private byte[] generateTone(double frequency, int duration, AudioFormat af) {
        int sampleRate = (int) af.getSampleRate();
        int numSamples = (duration * sampleRate) / 1000;
        byte[] buf = new byte[numSamples * 2];
        
        for (int i = 0; i < numSamples; i++) {
            double angle = 2.0 * Math.PI * i / (sampleRate / frequency);
            short sample = (short) (Math.sin(angle) * 32767 * 0.5);
            
            buf[i * 2] = (byte) (sample & 0xFF);
            buf[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        
        return buf;
    }
    
    private void showPuzzleDialog(String puzzleType) {
        SwingUtilities.invokeLater(() -> {
            switch (puzzleType) {
                case "Math Problem":
                    showMathPuzzle();
                    break;
                case "Pattern Recognition":
                    showPatternPuzzle();
                    break;
                case "Type This Text":
                    showTypingPuzzle();
                    break;
                case "Memory Challenge":
                    showMemoryPuzzle();
                    break;
                case "Sequence Puzzle":
                    showSequencePuzzle();
                    break;
            }
        });
    }
    
    private void showMathPuzzle() {
        Random rand = new Random();
        int a = rand.nextInt(50) + 10;
        int b = rand.nextInt(50) + 10;
        int c = rand.nextInt(20) + 1;
        int multiplier = rand.nextInt(10) + 2;
        
        String problem = String.format("%d × %d + %d = ?", multiplier, c, b);
        int answer = multiplier * c + b;
        
        solvePuzzle("Math Problem", problem, String.valueOf(answer));
    }
    
    private void showPatternPuzzle() {
        String[] patterns = {"2, 4, 6, 8, ?|10", "1, 4, 9, 16, ?|25", "5, 10, 15, 20, ?|25"};
        String selected = patterns[new Random().nextInt(patterns.length)];
        String[] parts = selected.split("\\|");
        solvePuzzle("Pattern Recognition", "Complete the sequence:\n" + parts[0], parts[1]);
    }
    
    private void showTypingPuzzle() {
        String[] texts = {"Wake up and seize the day", "Early bird catches the worm"};
        String text = texts[new Random().nextInt(texts.length)];
        solvePuzzle("Type This Text", "Type exactly:\n" + text, text);
    }
    
    private void showMemoryPuzzle() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(new Random().nextInt(10));
        }
        
        JDialog dialog = new JDialog(this, "Memory Challenge", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(400, 250);
        dialog.setLocationRelativeTo(this);
        
        JLabel codeLabel = new JLabel(code.toString(), SwingConstants.CENTER);
        codeLabel.setFont(new Font("Arial", Font.BOLD, 64));
        codeLabel.setForeground(new Color(0, 150, 255));
        
        JLabel timerLabel = new JLabel("5", SwingConstants.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 32));
        
        dialog.add(codeLabel, BorderLayout.CENTER);
        dialog.add(timerLabel, BorderLayout.SOUTH);
        
        javax.swing.Timer countdown = new javax.swing.Timer(1000, null);
        final int[] count = {5};
        countdown.addActionListener(e -> {
            count[0]--;
            timerLabel.setText(String.valueOf(count[0]));
            if (count[0] <= 0) {
                countdown.stop();
                dialog.dispose();
                solvePuzzle("Memory Challenge", "Enter the code:", code.toString());
            }
        });
        countdown.start();
        dialog.setVisible(true);
    }
    
    private void showSequencePuzzle() {
        List<String> symbols = Arrays.asList("●", "■", "▲");
        String s1 = symbols.get(new Random().nextInt(symbols.size()));
        String s2 = symbols.get(new Random().nextInt(symbols.size()));
        String pattern = s1 + s2;
        String display = pattern + " " + pattern + " " + pattern + " ?";
        solvePuzzle("Sequence Puzzle", "What comes next?\n" + display, s1);
    }
    
    private void solvePuzzle(String title, String question, String correctAnswer) {
        for (int attempts = 0; attempts < 5; attempts++) {
            String userAnswer = JOptionPane.showInputDialog(this, 
                "⏰ ALARM! ⏰\n\n" + question + "\n\nAttempt " + (attempts + 1) + " of 5",
                title, JOptionPane.QUESTION_MESSAGE);
            
            if (userAnswer == null) continue;
            
            if (userAnswer.trim().equalsIgnoreCase(correctAnswer.trim())) {
                stopAlarm();
                JOptionPane.showMessageDialog(this, "✓ Correct! Alarm stopped.", "Success", JOptionPane.INFORMATION_MESSAGE);
                return;
            } else if (attempts < 4) {
                JOptionPane.showMessageDialog(this, "✗ Wrong! Try again.\nRemaining: " + (4 - attempts), "Incorrect", JOptionPane.ERROR_MESSAGE);
            }
        }
        stopAlarm();
        JOptionPane.showMessageDialog(this, "Out of attempts!\nAnswer: " + correctAnswer, "Stopped", JOptionPane.WARNING_MESSAGE);
    }
    
    private void stopAlarm() {
        alarmRinging = false;
        if (soundThread != null) soundThread.interrupt();
    }
    
    private void startStopwatch() {
        stopwatchStart = System.currentTimeMillis() - stopwatchElapsed;
        stopwatchRunning = true;
        stopwatchTimer = new javax.swing.Timer(100, e -> updateStopwatch());
        stopwatchTimer.start();
    }
    
    
    private void stopTimer() {
        timerRunning = false;
        if (countdownTimer != null) countdownTimer.stop();
    }
    
    private void resetTimer() {
        stopTimer();
        timerRemaining = 0;
        timerLabel.setText("00:00:00");
    }
    
    private void updateTimer() {
        if (timerRemaining > 0) {
            timerRemaining--;
            int hours = timerRemaining / 3600;
            int minutes = (timerRemaining % 3600) / 60;
            int seconds = timerRemaining % 60;
            timerLabel.setText(String.format("%02d:%02d:%02d", hours, minutes, seconds));
        } else {
            stopTimer();
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this, "Timer finished!", "Time's Up!", JOptionPane.INFORMATION_MESSAGE);
        }
    }
        private void stopStopwatch() {
        stopwatchRunning = false;
        if (stopwatchTimer != null) stopwatchTimer.stop();
        stopwatchElapsed = System.currentTimeMillis() - stopwatchStart;
    }

    private void resetStopwatch() {
        stopwatchRunning = false;
        stopwatchElapsed = 0;
        if (stopwatchTimer != null) stopwatchTimer.stop();
        stopwatchLabel.setText("00:00:00.0");
    }

    private void updateStopwatch() {
        long elapsed = System.currentTimeMillis() - stopwatchStart;
        long total = elapsed;

        long hours = total / 3600000;
        long minutes = (total / 60000) % 60;
        long seconds = (total / 1000) % 60;
        long millis = (total % 1000) / 100;

        stopwatchLabel.setText(String.format("%02d:%02d:%02d.%d", hours, minutes, seconds, millis));
    }

    private void startTimer() {
        timerRemaining = timerSeconds;
        timerRunning = true;

        countdownTimer = new javax.swing.Timer(1000, e -> {
            timerRemaining--;
            updateTimerLabel();

            if (timerRemaining <= 0) {
                countdownTimer.stop();
                timerRunning = false;
                triggerAlarm(new AlarmData(0,0,"Math Problem","Beep-Beep", List.of("Daily"))); 
            }
        });

        countdownTimer.start();
    }

    private void updateTimerLabel() {
        int total = timerRemaining;
        int h = total / 3600;
        int m = (total % 3600) / 60;
        int s = total % 60;

        timerLabel.setText(String.format("%02d:%02d:%02d", h, m, s));
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 16));
        label.setForeground(Color.WHITE);
        return label;
    }

    private JSpinner createSpinner(SpinnerModel model) {
        JSpinner spinner = new JSpinner(model);
        spinner.setFont(new Font("Arial", Font.PLAIN, 16));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setColumns(2);
        return spinner;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(140, 40));
        return btn;
    }

    // ==========================
    // Alarm DATA CLASS
    // ==========================
    class AlarmData {
        int hour, minute;
        String puzzle;
        String ringtone;
        List<String> repeatDays;
        boolean enabled = true;

        AlarmData(int h, int m, String p, String r, List<String> days) {
            this.hour = h;
            this.minute = m;
            this.puzzle = p;
            this.ringtone = r;
            this.repeatDays = days;
        }

        boolean shouldRingToday(DayOfWeek today) {
            if (repeatDays.contains("Daily")) return true;

            String day = today.name().substring(0,3).toLowerCase();
            for (String d : repeatDays) {
                if (d.substring(0,3).toLowerCase().equals(day)) return true;
            }
            return false;
        }

        String getRepeatString() {
            return repeatDays.isEmpty() ? "None" : String.join(", ", repeatDays);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PuzzleAlarmClock());
    }
}
