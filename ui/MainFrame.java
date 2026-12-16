package ui;

import core.BestTimeTable;
import core.ConflictMatrix;
import core.DataGenerator;
import core.Scheduler;
import core.SchedulerListener;
import core.SchedulerWorker;
import model.Course;
import model.Student;
import model.Timetable;
import utils.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public class MainFrame extends JFrame implements SchedulerListener {
    private static final String DEFAULT_DATA_DIR = "data/small";
    private static final String GENERATED_DATA_DIR = "data/generated";

    private final JTextField dataDirField = new JTextField(DEFAULT_DATA_DIR, 22);
    private final JSpinner coursesSpinner = new JSpinner(new SpinnerNumberModel(10, 1, 1000, 1));
    private final JSpinner studentsSpinner = new JSpinner(new SpinnerNumberModel(20, 1, 10000, 1));
    private final JSpinner daysSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 30, 1));
    private final JSpinner slotsSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 20, 1));
    private final JSpinner delaySpinner = new JSpinner(new SpinnerNumberModel(30, 0, 500, 10));

    private final JButton browseButton = new JButton("Browse");
    private final JButton loadButton = new JButton("Load Data");
    private final JButton generateDataButton = new JButton("Generate Data");
    private final JButton runButton = new JButton("Generate Timetable");

    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel summaryLabel = new JLabel(" ");
    private final JLabel dataInfoLabel = new JLabel(" ");
    private final JLabel bestInfoLabel = new JLabel("Run the scheduler to see the best timetable.");

    private final JPanel boardsPanel = new JPanel(new GridLayout(0, 3, 8, 8));
    private final Map<Integer, DefaultTableModel> boardModels = new HashMap<>();
    private final Map<Integer, JLabel> boardTitles = new HashMap<>();

    private DefaultTableModel matrixModel;
    private JTable matrixTable;
    private DefaultTableModel resultsModel;
    private JTable resultsTable;
    private DefaultTableModel bestModel;
    private JTable bestTable;
    private DefaultTableModel dataModel;
    private JTable dataTable;

    private List<Course> courses;
    private List<Student> students;
    private ConflictMatrix conflictMatrix;
    private boolean running;
    private int remainingWorkers;
    private long runStartTime;
    private Timetable currentBest;
    private int bestSource;

    public MainFrame() {
        super("Exam Timetable");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(buildInputPanel(), BorderLayout.NORTH);
        root.add(buildTabs(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        setContentPane(root);

        wireActions();
        setSize(1280, 820);
        setLocationRelativeTo(null);

        loadData(DEFAULT_DATA_DIR, false);
        updateControls();
    }

    private JPanel buildInputPanel() {
        JPanel root = new JPanel(new BorderLayout(0, 2));
        root.setBorder(BorderFactory.createTitledBorder("Input / Data"));

        JPanel dataRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        dataRow.add(new JLabel("Directory:"));
        dataRow.add(dataDirField);
        dataRow.add(browseButton);
        dataRow.add(loadButton);
        dataRow.add(generateDataButton);

        JPanel scheduleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        scheduleRow.add(new JLabel("Courses:"));
        scheduleRow.add(coursesSpinner);
        scheduleRow.add(new JLabel("Students:"));
        scheduleRow.add(studentsSpinner);
        scheduleRow.add(new JLabel("Days:"));
        scheduleRow.add(daysSpinner);
        scheduleRow.add(new JLabel("Slots/day:"));
        scheduleRow.add(slotsSpinner);
        scheduleRow.add(new JLabel("Delay (ms):"));
        scheduleRow.add(delaySpinner);
        scheduleRow.add(runButton);
        scheduleRow.add(new JLabel("Threads: " + Runtime.getRuntime().availableProcessors()));

        root.add(dataRow, BorderLayout.NORTH);
        root.add(scheduleRow, BorderLayout.SOUTH);
        return root;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();

        matrixModel = readOnlyModel(new Object[]{"Course"});
        matrixTable = new JTable(matrixModel);
        matrixTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        matrixTable.setRowHeight(22);
        matrixTable.setRowSelectionAllowed(false);
        matrixTable.setFillsViewportHeight(true);
        ConflictCellRenderer conflictRenderer = new ConflictCellRenderer();
        matrixTable.setDefaultRenderer(Object.class, conflictRenderer);
        matrixTable.setDefaultRenderer(Integer.class, conflictRenderer);

        JPanel matrixPanel = new JPanel(new BorderLayout(0, 4));
        matrixPanel.add(new JLabel(
                "Conflict matrix - number of students registered in both courses (0 = no conflict)."),
                BorderLayout.NORTH);
        matrixPanel.add(new JScrollPane(matrixTable), BorderLayout.CENTER);
        tabs.addTab("Conflict Matrix", matrixPanel);

        resultsModel = readOnlyModel(new Object[]{
                "Thread", "Slots Used", "Courses Without Slot", "Status"
        });
        resultsTable = new JTable(resultsModel);
        resultsTable.setRowHeight(22);
        resultsTable.setFillsViewportHeight(true);

        JPanel boardsTab = new JPanel(new BorderLayout(0, 6));
        JScrollPane boardsScroll = new JScrollPane(boardsPanel);
        boardsScroll.setBorder(null);
        boardsTab.add(boardsScroll, BorderLayout.CENTER);

        JScrollPane resultsScroll = new JScrollPane(resultsTable);
        resultsScroll.setPreferredSize(new Dimension(100, 130));
        resultsScroll.setBorder(BorderFactory.createTitledBorder("Thread results"));
        boardsTab.add(resultsScroll, BorderLayout.SOUTH);
        tabs.addTab("Thread Boards", boardsTab);

        bestModel = readOnlyModel(new Object[]{"Day"});
        bestTable = new JTable(bestModel);
        bestTable.setRowHeight(30);
        bestTable.setRowSelectionAllowed(false);
        bestTable.setFillsViewportHeight(true);
        bestInfoLabel.setFont(bestInfoLabel.getFont().deriveFont(Font.BOLD));

        JPanel bestPanel = new JPanel(new BorderLayout(0, 6));
        bestPanel.add(bestInfoLabel, BorderLayout.NORTH);
        bestPanel.add(new JScrollPane(bestTable), BorderLayout.CENTER);
        tabs.addTab("Best Timetable", bestPanel);

        dataModel = readOnlyModel(new Object[]{"Student ID", "Registered Courses"});
        dataTable = new JTable(dataModel);
        dataTable.setRowHeight(22);
        dataTable.setFillsViewportHeight(true);

        JPanel dataPanel = new JPanel(new BorderLayout(0, 6));
        dataPanel.add(dataInfoLabel, BorderLayout.NORTH);
        dataPanel.add(new JScrollPane(dataTable), BorderLayout.CENTER);
        tabs.addTab("Data", dataPanel);

        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout(10, 0));
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));
        summaryLabel.setFont(summaryLabel.getFont().deriveFont(Font.BOLD));
        statusBar.add(statusLabel, BorderLayout.CENTER);
        statusBar.add(summaryLabel, BorderLayout.EAST);
        return statusBar;
    }

    private void wireActions() {
        browseButton.addActionListener(e -> browseDataDirectory());
        loadButton.addActionListener(e -> loadData(dataDirField.getText().trim(), true));
        generateDataButton.addActionListener(e -> generateData());
        runButton.addActionListener(e -> startScheduling());
    }

    private void browseDataDirectory() {
        JFileChooser chooser = new JFileChooser();
        File current = new File(dataDirField.getText().trim());
        if (current.isDirectory()) {
            chooser.setCurrentDirectory(current);
        }
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Select a data directory containing courses.txt and students.txt");

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            dataDirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private boolean loadData(String directory, boolean showError) {
        if (directory == null || directory.isBlank()) {
            if (showError) {
                showError("Choose a data directory first.");
            }
            return false;
        }

        Path coursesPath = Path.of(directory, "courses.txt");
        Path studentsPath = Path.of(directory, "students.txt");

        if (!Files.isRegularFile(coursesPath) || !Files.isRegularFile(studentsPath)) {
            if (showError) {
                showError("Expected courses.txt and students.txt in:\n" + directory);
            }
            statusLabel.setText("No data loaded. Expected courses.txt and students.txt in " + directory);
            return false;
        }

        List<Course> loadedCourses = FileHandler.loadCourses(coursesPath.toString());
        List<Student> loadedStudents = FileHandler.loadStudents(studentsPath.toString(), loadedCourses);

        if (loadedCourses.isEmpty() || loadedStudents.isEmpty()) {
            if (showError) {
                showError("The data files are empty or could not be read:\n" + directory);
            }
            statusLabel.setText("No data loaded from " + directory);
            return false;
        }

        courses = loadedCourses;
        students = loadedStudents;
        conflictMatrix = new ConflictMatrix(courses, students);
        dataDirField.setText(directory);

        rebuildMatrixTable();
        rebuildDataTable();
        clearRunPanels();

        statusLabel.setText(String.format("Loaded %d courses and %d students from %s",
                courses.size(), students.size(), directory));
        summaryLabel.setText(String.format("Conflict matrix: %d x %d", courses.size(), courses.size()));
        updateControls();
        return true;
    }

    private void generateData() {
        int numberOfCourses = intValue(coursesSpinner);
        int numberOfStudents = intValue(studentsSpinner);

        DataGenerator generator = new DataGenerator();
        List<Course> generatedCourses = generator.generateCourses(numberOfCourses);
        List<Student> generatedStudents = generator.generateStudents(numberOfStudents, generatedCourses);

        Path directory = Path.of(GENERATED_DATA_DIR);
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            showError("Could not create " + directory + ":\n" + e.getMessage());
            return;
        }

        FileHandler.saveCourses(generatedCourses, directory.resolve("courses.txt").toString());
        FileHandler.saveStudents(generatedStudents, directory.resolve("students.txt").toString());

        if (loadData(GENERATED_DATA_DIR, true)) {
            statusLabel.setText(String.format(
                    "Generated %d courses and %d students, saved to %s, and reloaded.",
                    courses.size(), students.size(), GENERATED_DATA_DIR));
        }
    }

    private void startScheduling() {
        if (courses == null || courses.isEmpty() || students == null || students.isEmpty()) {
            showError("Load or generate data first.");
            return;
        }

        int days = intValue(daysSpinner);
        int slotsPerDay = intValue(slotsSpinner);
        int delayMs = intValue(delaySpinner);
        int threadCount = Runtime.getRuntime().availableProcessors();

        running = true;
        remainingWorkers = threadCount;
        runStartTime = System.currentTimeMillis();
        currentBest = null;
        bestSource = -1;

        updateControls();
        statusLabel.setText("Running " + threadCount + " worker threads...");
        summaryLabel.setText(" ");

        resetBoards(threadCount, days, slotsPerDay);
        resetBestBoard(days, slotsPerDay);

        BestTimeTable sharedBest = new BestTimeTable();
        Scheduler scheduler = new Scheduler();

        for (int i = 0; i < threadCount; i++) {
            List<Course> orderedCourses;

            if (i == 0) {
                orderedCourses = new ArrayList<>(courses);
            } else if (i % 2 == 0) {
                orderedCourses = scheduler.randomOrder(courses);
            } else {
                orderedCourses = scheduler.mostConflictFirst(courses, conflictMatrix);
            }

            new SchedulerWorker(
                    i + 1, orderedCourses, conflictMatrix, days, slotsPerDay,
                    sharedBest, this, delayMs).start();
        }
    }

    @Override
    public void coursePlaced(int workerId, int day, int slot, Course course) {
        SwingUtilities.invokeLater(() -> {
            DefaultTableModel model = boardModels.get(workerId);
            if (model == null) {
                return;
            }

            String current = String.valueOf(model.getValueAt(day, slot + 1));
            model.setValueAt(current.isEmpty() ? course.getID() : current + ", " + course.getID(),
                    day, slot + 1);
        });
    }

    @Override
    public void bestUpdated(int workerId, Timetable best) {
        SwingUtilities.invokeLater(() -> {
            currentBest = best;
            bestSource = workerId;
            renderBest(best);
            bestInfoLabel.setText(String.format(
                    "Best so far - slots used: %d, courses without slot: %d, produced by thread %d",
                    best.getSlotsUsed(), best.getCoursesWithoutSlots(), workerId));
        });
    }

    @Override
    public void workerFinished(int workerId, Timetable result) {
        SwingUtilities.invokeLater(() -> {
            updateWorkerFinished(workerId, result);
            remainingWorkers--;

            if (remainingWorkers == 0) {
                finishRun();
            }
        });
    }

    private void resetBoards(int workerCount, int days, int slotsPerDay) {
        boardsPanel.removeAll();
        boardModels.clear();
        boardTitles.clear();
        resultsModel.setDataVector(new Object[0][0],
                new Object[]{"Thread", "Slots Used", "Courses Without Slot", "Status"});

        for (int workerId = 1; workerId <= workerCount; workerId++) {
            DefaultTableModel model = readOnlyModel(boardColumns(slotsPerDay));

            for (int day = 0; day < days; day++) {
                Object[] row = new Object[slotsPerDay + 1];
                row[0] = "Day " + (day + 1);
                for (int slot = 0; slot < slotsPerDay; slot++) {
                    row[slot + 1] = "";
                }
                model.addRow(row);
            }

            JTable table = new JTable(model);
            table.setRowHeight(28);
            table.setFillsViewportHeight(true);
            TableColumnModel columns = table.getColumnModel();
            columns.getColumn(0).setPreferredWidth(60);
            for (int slot = 1; slot <= slotsPerDay; slot++) {
                columns.getColumn(slot).setPreferredWidth(130);
            }

            JScrollPane scroll = new JScrollPane(table);
            scroll.setPreferredSize(new Dimension(360, 195));

            JLabel title = new JLabel("Thread " + workerId + " - placing...");
            JPanel card = new JPanel(new BorderLayout(0, 4));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(190, 190, 190)),
                    BorderFactory.createEmptyBorder(4, 4, 4, 4)));
            card.add(title, BorderLayout.NORTH);
            card.add(scroll, BorderLayout.CENTER);

            boardsPanel.add(card);
            boardModels.put(workerId, model);
            boardTitles.put(workerId, title);
            resultsModel.addRow(new Object[]{workerId, "-", "-", "Waiting"});
        }

        boardsPanel.revalidate();
        boardsPanel.repaint();
    }

    private void resetBestBoard(int days, int slotsPerDay) {
        bestModel = readOnlyModel(boardColumns(slotsPerDay));

        for (int day = 0; day < days; day++) {
            Object[] row = new Object[slotsPerDay + 1];
            row[0] = "Day " + (day + 1);
            for (int slot = 0; slot < slotsPerDay; slot++) {
                row[slot + 1] = "";
            }
            bestModel.addRow(row);
        }

        bestTable.setModel(bestModel);
        TableColumnModel columns = bestTable.getColumnModel();
        columns.getColumn(0).setPreferredWidth(70);
        for (int slot = 1; slot <= slotsPerDay; slot++) {
            columns.getColumn(slot).setPreferredWidth(180);
        }
        bestTable.setRowHeight(30);
        bestInfoLabel.setText("Best timetable - waiting for workers...");
    }

    private void updateWorkerFinished(int workerId, Timetable result) {
        if (result == null) {
            return;
        }

        DefaultTableModel model = boardModels.get(workerId);
        if (model != null) {
            for (int day = 0; day < result.getDays() && day < model.getRowCount(); day++) {
                for (int slot = 0; slot < result.getSlotsPerDay()
                        && slot + 1 < model.getColumnCount(); slot++) {
                    model.setValueAt(joinCourses(result.getCoursesInSlot(day, slot)), day, slot + 1);
                }
            }
        }

        JLabel title = boardTitles.get(workerId);
        if (title != null) {
            title.setText("Thread " + workerId + " - finished");
        }

        int row = workerId - 1;
        if (row >= 0 && row < resultsModel.getRowCount()) {
            resultsModel.setValueAt(result.getSlotsUsed(), row, 1);
            resultsModel.setValueAt(result.getCoursesWithoutSlots(), row, 2);
            resultsModel.setValueAt(
                    result.getCoursesWithoutSlots() == 0 ? "All courses placed" : "Incomplete", row, 3);
        }
    }

    private void finishRun() {
        running = false;
        updateControls();

        Timetable best = currentBest;
        if (best == null) {
            statusLabel.setText("No timetable produced.");
            return;
        }

        long elapsedMillis = System.currentTimeMillis() - runStartTime;
        renderBest(best);

        String time = String.format("%.2f s", elapsedMillis / 1000.0);
        String sourceText = bestSource > 0 ? ", produced by thread " + bestSource : "";
        bestInfoLabel.setText(String.format(
                "Best timetable - slots used: %d, courses without slot: %d%s - total time: %s",
                best.getSlotsUsed(), best.getCoursesWithoutSlots(), sourceText, time));
        summaryLabel.setText(String.format("Best: %d slots used, %d without slot, %s",
                best.getSlotsUsed(), best.getCoursesWithoutSlots(), time));

        if (best.getCoursesWithoutSlots() > 0) {
            statusLabel.setText("No solution found, try more days or slots. (" + time + ")");
        } else {
            statusLabel.setText("Finished - all courses placed in " + time + ".");
        }
    }

    private void renderBest(Timetable best) {
        resetBestBoard(best.getDays(), best.getSlotsPerDay());

        for (int day = 0; day < best.getDays(); day++) {
            for (int slot = 0; slot < best.getSlotsPerDay(); slot++) {
                bestModel.setValueAt(joinCourses(best.getCoursesInSlot(day, slot)), day, slot + 1);
            }
        }
    }

    private void rebuildMatrixTable() {
        int size = courses.size();
        Object[] columns = new Object[size + 1];
        columns[0] = "Course";
        for (int i = 0; i < size; i++) {
            columns[i + 1] = courses.get(i).getID();
        }
        matrixModel.setDataVector(new Object[0][0], columns);

        int[][] matrix = conflictMatrix.getMatrix();
        for (int row = 0; row < size; row++) {
            Object[] values = new Object[size + 1];
            values[0] = courses.get(row).getID();
            for (int column = 0; column < size; column++) {
                values[column + 1] = matrix[row][column];
            }
            matrixModel.addRow(values);
        }

        TableColumnModel columnModel = matrixTable.getColumnModel();
        columnModel.getColumn(0).setPreferredWidth(70);
        for (int column = 1; column <= size; column++) {
            columnModel.getColumn(column).setPreferredWidth(44);
        }
        matrixTable.setRowHeight(22);
    }

    private void rebuildDataTable() {
        dataModel.setDataVector(new Object[0][0], new Object[]{"Student ID", "Registered Courses"});

        for (Student student : students) {
            dataModel.addRow(new Object[]{student.getID(), joinCourses(student.getCourses())});
        }

        dataInfoLabel.setText(String.format("Courses: %d   Students: %d", courses.size(), students.size()));
        TableColumnModel columns = dataTable.getColumnModel();
        columns.getColumn(0).setPreferredWidth(90);
        columns.getColumn(1).setPreferredWidth(800);
    }

    private void clearRunPanels() {
        boardsPanel.removeAll();
        boardModels.clear();
        boardTitles.clear();
        resultsModel.setDataVector(new Object[0][0],
                new Object[]{"Thread", "Slots Used", "Courses Without Slot", "Status"});
        bestModel.setDataVector(new Object[0][0], new Object[]{"Day"});
        bestInfoLabel.setText("Run the scheduler to see the best timetable.");
        currentBest = null;
        bestSource = -1;
        boardsPanel.revalidate();
        boardsPanel.repaint();
    }

    private void updateControls() {
        boolean idle = !running;
        browseButton.setEnabled(idle);
        loadButton.setEnabled(idle);
        generateDataButton.setEnabled(idle);
        dataDirField.setEnabled(idle);
        coursesSpinner.setEnabled(idle);
        studentsSpinner.setEnabled(idle);
        daysSpinner.setEnabled(idle);
        slotsSpinner.setEnabled(idle);
        delaySpinner.setEnabled(idle);
        runButton.setEnabled(idle
                && courses != null && !courses.isEmpty()
                && students != null && !students.isEmpty());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Exam Timetable", JOptionPane.ERROR_MESSAGE);
    }

    private static int intValue(JSpinner spinner) {
        return ((Number) spinner.getValue()).intValue();
    }

    private static String[] boardColumns(int slotsPerDay) {
        String[] columns = new String[slotsPerDay + 1];
        columns[0] = "Day";
        for (int slot = 0; slot < slotsPerDay; slot++) {
            columns[slot + 1] = "Slot " + (slot + 1);
        }
        return columns;
    }

    private static String joinCourses(List<Course> courses) {
        StringJoiner joiner = new StringJoiner(", ");
        for (Course course : courses) {
            joiner.add(course.getID());
        }
        return joiner.toString();
    }

    private static DefaultTableModel readOnlyModel(Object[] columns) {
        return new DefaultTableModel(new Object[0][0], columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static class ConflictCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);

            if (column == 0) {
                setBackground(table.getBackground());
                setForeground(table.getForeground());
                return component;
            }

            int count = value instanceof Number ? ((Number) value).intValue() : 0;

            if (row == column - 1) {
                setBackground(new Color(215, 215, 215));
            } else if (count == 0) {
                setBackground(Color.WHITE);
            } else if (count <= 2) {
                setBackground(new Color(255, 245, 157));
            } else if (count <= 5) {
                setBackground(new Color(255, 204, 102));
            } else if (count <= 10) {
                setBackground(new Color(255, 153, 102));
            } else {
                setBackground(new Color(255, 102, 102));
            }

            setForeground(Color.BLACK);
            return component;
        }
    }
}
