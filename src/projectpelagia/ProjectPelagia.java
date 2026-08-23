package projectpelagia;

import java.util.HashSet;
import java.util.Set;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

public class ProjectPelagia extends Application {

    static final double WIDTH = 1000;
    static final double HEIGHT = 700;
    static final double WORLD_WIDTH = 6000;
    static final double WORLD_HEIGHT = 1400;

    static final double PLATFORM_LEFT = StarterBase.LEFT;
    static final double PLATFORM_RIGHT = 1180;
    static final double PLATFORM_TOP = StarterBase.FLOOR_Y;
    static final double PLATFORM_HEIGHT = 28;

    static final double LADDER_LEFT = 1125;
    static final double LADDER_RIGHT = 1157;

    Canvas canvas;
    GraphicsContext gc;

    WaterEffects water;
    Terrain terrain;
    Player player;
    StarterBase starterBase;

    Set<KeyCode> keys = new HashSet<>();

    long previousFrame;

    double cameraX;
    double cameraY;

    @Override
    public void start(Stage stage) {

        canvas = new Canvas(WIDTH, HEIGHT);
        gc = canvas.getGraphicsContext2D();

        StackPane root = new StackPane(canvas);
        Scene scene = new Scene(root, WIDTH, HEIGHT);

        canvas.widthProperty().bind(
                scene.widthProperty()
        );

        canvas.heightProperty().bind(
                scene.heightProperty()
        );

        terrain = new Terrain();
        water = new WaterEffects(
                canvas,
                gc,
                WORLD_WIDTH,
                WORLD_HEIGHT
        );
        starterBase = new StarterBase();

        player = new Player(
                PLATFORM_LEFT,
                PLATFORM_RIGHT,
                PLATFORM_TOP,
                LADDER_LEFT,
                LADDER_RIGHT,
                starterBase
        );

        scene.setOnKeyPressed(e -> {

            boolean newPress
                    = keys.add(e.getCode());

            if (e.getCode() == KeyCode.SPACE) {
                player.tryJump();
            }

            if (e.getCode() == KeyCode.R) {
                player.resetToPlatform();
            }

            if (e.getCode() == KeyCode.E
                    && newPress) {
                starterBase.toggleNearestDoor(player);
            }
        });

        scene.setOnKeyReleased(e -> {
            keys.remove(e.getCode());
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                if (previousFrame == 0) {
                    previousFrame = now;
                    return;
                }

                double deltaSeconds
                        = (now - previousFrame)
                        / 1_000_000_000.0;

                deltaSeconds = Math.min(
                        deltaSeconds,
                        0.033
                );

                previousFrame = now;

                update(deltaSeconds);
                draw();
            }
        }.start();

        stage.setTitle(
                "Project Pelagia"
        );

        stage.setScene(scene);
        stage.show();

        root.requestFocus();
    }

    void update(double deltaSeconds) {

        player.update(
                deltaSeconds,
                keys,
                water,
                terrain,
                WORLD_WIDTH,
                WORLD_HEIGHT
        );

        water.update(deltaSeconds);
        starterBase.update(deltaSeconds);
        updateCamera(deltaSeconds);
    }

    void updateCamera(double deltaSeconds) {

        double wantedX
                = player.x + player.width / 2
                - canvas.getWidth() / 2;

        double wantedY
                = player.y + player.height / 2
                - canvas.getHeight() / 2;

        wantedX = clamp(
                wantedX,
                0,
                WORLD_WIDTH - canvas.getWidth()
        );

        wantedY = clamp(
                wantedY,
                0,
                WORLD_HEIGHT - canvas.getHeight()
        );

        double followAmount
                = 1 - Math.pow(0.0008, deltaSeconds);

        cameraX += (wantedX - cameraX) * followAmount;
        cameraY += (wantedY - cameraY) * followAmount;
    }

    void draw() {

        double shakeX = water.shakeX();
        double shakeY = water.shakeY();

        water.setVisibleArea(
                cameraX,
                cameraY,
                canvas.getWidth(),
                canvas.getHeight()
        );

        gc.save();
        gc.translate(
                -cameraX + shakeX,
                -cameraY + shakeY
        );

        gc.beginPath();
        gc.rect(
                cameraX - 80,
                cameraY - 80,
                canvas.getWidth() + 160,
                canvas.getHeight() + 160
        );
        gc.clip();

        water.drawBackground();

        terrain.draw(
                gc,
                WORLD_WIDTH,
                WORLD_HEIGHT
        );

        water.drawUnderwaterEffects();

        if (player.underwater) {
            player.draw(gc);
        }

        water.drawSurfaceEffects();

        drawStartingPlatform();
        starterBase.drawSupportPillars(
                gc,
                terrain,
                WORLD_WIDTH,
                WORLD_HEIGHT
        );
        starterBase.draw(gc);

        if (!player.underwater) {
            player.draw(gc);
        }

        gc.restore();

        drawInterface();
    }

    static double clamp(
            double value,
            double minimum,
            double maximum
    ) {
        return Math.max(
                minimum,
                Math.min(maximum, value)
        );
    }

    void drawStartingPlatform() {

        gc.setFill(Color.web("#243644"));

        gc.fillRoundRect(
                PLATFORM_LEFT,
                PLATFORM_TOP,
                PLATFORM_RIGHT - PLATFORM_LEFT,
                PLATFORM_HEIGHT,
                8,
                8
        );

        gc.setFill(Color.web("#40596b"));

        gc.fillRect(
                PLATFORM_LEFT + 8,
                PLATFORM_TOP + 5,
                PLATFORM_RIGHT - PLATFORM_LEFT - 16,
                7
        );

        gc.setStroke(Color.web("#7895a6"));
        gc.setLineWidth(2);

        gc.strokeRoundRect(
                PLATFORM_LEFT,
                PLATFORM_TOP,
                PLATFORM_RIGHT - PLATFORM_LEFT,
                PLATFORM_HEIGHT,
                8,
                8
        );

        drawLadder();
    }

    void drawBaseRoom() {

        double roomX = 78;
        double roomY = 195;
        double roomWidth = 150;
        double roomHeight = 105;

        gc.setFill(Color.web("#d8e2e8"));

        gc.fillRoundRect(
                roomX,
                roomY,
                roomWidth,
                roomHeight,
                24,
                24
        );

        gc.setStroke(Color.web("#496575"));
        gc.setLineWidth(5);

        gc.strokeRoundRect(
                roomX,
                roomY,
                roomWidth,
                roomHeight,
                24,
                24
        );

        gc.setFill(Color.web("#1f6f91"));

        gc.fillOval(
                roomX + 28,
                roomY + 24,
                52,
                52
        );

        gc.setStroke(Color.web("#bdeeff"));
        gc.setLineWidth(4);

        gc.strokeOval(
                roomX + 28,
                roomY + 24,
                52,
                52
        );

        gc.setFill(Color.web("#314c5a"));

        gc.fillRoundRect(
                roomX + 102,
                roomY + 28,
                34,
                72,
                12,
                12
        );

        gc.setFill(Color.web("#7de2a8"));

        gc.fillOval(
                roomX + 112,
                roomY + 45,
                8,
                8
        );
    }

    void drawLadder() {

        double ladderBottom
                = WaterEffects.WATER_Y + 82;

        gc.setStroke(Color.web("#d5b46d"));
        gc.setLineWidth(5);

        gc.strokeLine(
                LADDER_LEFT,
                PLATFORM_TOP + 8,
                LADDER_LEFT,
                ladderBottom
        );

        gc.strokeLine(
                LADDER_RIGHT,
                PLATFORM_TOP + 8,
                LADDER_RIGHT,
                ladderBottom
        );

        gc.setLineWidth(3);

        for (double y = PLATFORM_TOP + 18;
                y <= ladderBottom;
                y += 18) {

            gc.strokeLine(
                    LADDER_LEFT,
                    y,
                    LADDER_RIGHT,
                    y
            );
        }
    }

    void drawInterface() {

        gc.setFill(Color.web("#102c3c", 0.90));

        gc.fillRoundRect(
                20,
                18,
                440,
                93,
                18,
                18
        );

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font(
                "Arial",
                FontWeight.BOLD,
                18
        ));

        gc.fillText(
                "A D walk   SPACE jump/swim up   E doors",
                39,
                45
        );

        gc.setFont(Font.font("Arial", 14));
        gc.setFill(Color.web("#bdeeff"));

        gc.fillText(
                "Swim to the ladder and hold W to climb out",
                39,
                68
        );

        gc.fillText(
                "R resets the player",
                39,
                91
        );

        drawOxygenBar();

        String zone = terrain.zoneAt(
                player.x + player.width / 2
        );

        gc.setFill(Color.web("#102c3c", 0.90));
        gc.fillRoundRect(
                canvas.getWidth() / 2 - 90,
                18,
                180,
                38,
                14,
                14
        );

        gc.setFill(Color.web("#d7f7ff"));
        gc.setFont(Font.font(
                "Arial",
                FontWeight.BOLD,
                15
        ));

        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(
                zone,
                canvas.getWidth() / 2,
                43
        );
        gc.setTextAlign(TextAlignment.LEFT);
    }

    void drawOxygenBar() {

        double barWidth = 220;
        double barHeight = 24;
        double barX
                = canvas.getWidth() - barWidth - 28;

        double barY = 24;

        gc.setFill(Color.web("#102c3c", 0.90));

        gc.fillRoundRect(
                barX - 12,
                barY - 8,
                barWidth + 24,
                58,
                16,
                16
        );

        gc.setFill(Color.web("#14232c"));

        gc.fillRoundRect(
                barX,
                barY + 18,
                barWidth,
                barHeight,
                10,
                10
        );

        double oxygenWidth
                = barWidth
                * player.oxygen
                / player.maximumOxygen;

        gc.setFill(
                player.oxygen > 25
                        ? Color.web("#53d8f2")
                        : Color.web("#ff6b6b")
        );

        gc.fillRoundRect(
                barX,
                barY + 18,
                oxygenWidth,
                barHeight,
                10,
                10
        );

        gc.setStroke(Color.web("#d7f7ff"));
        gc.setLineWidth(2);

        gc.strokeRoundRect(
                barX,
                barY + 18,
                barWidth,
                barHeight,
                10,
                10
        );

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font(
                "Arial",
                FontWeight.BOLD,
                14
        ));

        gc.fillText(
                "OXYGEN  "
                + (int) Math.ceil(player.oxygen),
                barX,
                barY + 10
        );
    }

    public static void main(String[] args) {
        launch(args);
    }
}
