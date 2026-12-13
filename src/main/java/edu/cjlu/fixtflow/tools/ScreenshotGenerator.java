package edu.cjlu.fixtflow.tools;

import edu.cjlu.fixtflow.database.DatabaseManager;
import edu.cjlu.fixtflow.repository.DerbyRepairRepository;
import edu.cjlu.fixtflow.service.RepairService;
import edu.cjlu.fixtflow.service.SkillBasedRepairerMatcher;
import edu.cjlu.fixtflow.ui.ApplicationEventBus;
import edu.cjlu.fixtflow.ui.MainFrame;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Renders key application screens to PNG files for the project report.
 */
public final class ScreenshotGenerator {

    private ScreenshotGenerator() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Screenshot generator starting");
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("A graphical desktop is required to render screenshots");
        }

        Path output = Path.of("docs", "screenshots").toAbsolutePath();
        Files.createDirectories(output);
        String databaseName = "fixflow_shot_" + System.nanoTime();
        DatabaseManager database = new DatabaseManager(
                "jdbc:derby:memory:" + databaseName + ";create=true"
        );
        RepairService service = new RepairService(
                new DerbyRepairRepository(database),
                new SkillBasedRepairerMatcher()
        );
        System.out.println("Database initialized");
        DemoData.populate(service);
        System.out.println("Demo data populated");

        AtomicReference<MainFrame> frameReference = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                MainFrame frame = new MainFrame(service, new ApplicationEventBus());
                frame.setVisible(true);
                frame.setLocation(20, 20);
                frameReference.set(frame);
                System.out.println("Main frame visible");
            } catch (Exception error) {
                failure.set(error);
            }
        });
        if (failure.get() != null) {
            database.shutdown();
            throw failure.get();
        }

        MainFrame frame = frameReference.get();
        Thread.sleep(500);
        try {
            Map<String, String> screens = new LinkedHashMap<>();
            screens.put("home", "00-home.png");
            screens.put("dashboard", "01-dashboard.png");
            screens.put("visitors", "02-visitors.png");
            screens.put("repairers", "03-repairers.png");
            screens.put("sessions", "04-sessions.png");
            screens.put("jobs", "05-jobs.png");
            for (Map.Entry<String, String> screen : screens.entrySet()) {
                System.out.println("Rendering " + screen.getKey());
                SwingUtilities.invokeAndWait(() -> {
                    frame.showScreen(screen.getKey());
                    frame.repaint();
                });
                Thread.sleep(250);
                final java.io.File target = output.resolve(screen.getValue()).toFile();
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        capture(frame.getContentPane(), target);
                    } catch (Exception error) {
                        failure.set(error);
                    }
                });
                if (failure.get() != null) {
                    throw failure.get();
                }
            }
            System.out.println("Screenshots written to " + output);
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                for (java.awt.Window window : java.awt.Window.getWindows()) {
                    window.dispose();
                }
            });
            database.shutdown();
        }
        System.exit(0);
    }

    private static void capture(Component component, File file) throws Exception {
        BufferedImage image = new BufferedImage(
                component.getWidth(),
                component.getHeight(),
                BufferedImage.TYPE_INT_ARGB
        );
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            component.paintAll(graphics);
        } finally {
            graphics.dispose();
        }
        ImageIO.write(image, "png", file);
    }
}
