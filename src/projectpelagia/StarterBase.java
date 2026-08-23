package projectpelagia;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

public class StarterBase {

    public static final double LEFT = 35;
    public static final double RIGHT = 1100;
    public static final double TOP = 68;
    public static final double FLOOR_Y = 320;

    static final double WALL = 14;
    static final double DOOR_WIDTH = 44;
    static final double DOOR_HEIGHT = 104;

    static final double BEDROOM_END = 360;
    static final double STORAGE_END = 705;

    final Door[] doors = {
        new Door(
        BEDROOM_END - DOOR_WIDTH / 2,
        FLOOR_Y - DOOR_HEIGHT
        ),
        new Door(
        STORAGE_END - DOOR_WIDTH / 2,
        FLOOR_Y - DOOR_HEIGHT
        ),
        new Door(
        RIGHT - WALL - DOOR_WIDTH,
        FLOOR_Y - DOOR_HEIGHT
        )
    };

    public void update(double deltaSeconds) {
        for (Door door : doors) {
            double wanted = door.open ? 1 : 0;
            double difference = wanted - door.openness;

            door.openness += difference
                    * Math.min(1, deltaSeconds * 9);

            if (Math.abs(difference) < 0.01) {
                door.openness = wanted;
            }
        }
    }

    public void toggleNearestDoor(Player player) {

        double playerCenter = player.x + player.width / 2;
        double closestDistance = 92;
        Door closestDoor = null;

        for (Door door : doors) {
            double distance = Math.abs(
                    playerCenter
                    - (door.x + DOOR_WIDTH / 2)
            );

            if (distance < closestDistance) {
                closestDistance = distance;
                closestDoor = door;
            }
        }

        if (closestDoor != null) {
            closestDoor.open = !closestDoor.open;
        }
    }

    public boolean blocksPlayer(
            double nextX,
            double playerY,
            double playerWidth,
            double playerHeight
    ) {

        if (intersects(
                nextX,
                playerY,
                playerWidth,
                playerHeight,
                LEFT,
                TOP,
                WALL,
                FLOOR_Y - TOP
        )) {
            return true;
        }

        for (Door door : doors) {
            if (door.openness < 0.82
                    && intersects(
                            nextX,
                            playerY,
                            playerWidth,
                            playerHeight,
                            door.x,
                            door.y,
                            DOOR_WIDTH,
                            DOOR_HEIGHT
                    )) {
                return true;
            }
        }

        return false;
    }

    public void draw(GraphicsContext gc) {

        drawInteriorWall(
                gc,
                LEFT + WALL,
                TOP + WALL,
                BEDROOM_END - LEFT - WALL,
                Color.web("#5a4638")
        );

        drawInteriorWall(
                gc,
                BEDROOM_END,
                TOP + WALL,
                STORAGE_END - BEDROOM_END,
                Color.web("#4d4037")
        );

        drawInteriorWall(
                gc,
                STORAGE_END,
                TOP + WALL,
                RIGHT - STORAGE_END - WALL,
                Color.web("#3e4747")
        );

        drawBedroomDecorations(gc);
        drawRoomSigns(gc);
        drawWoodenFrame(gc);
        drawRoof(gc);

        for (Door door : doors) {
            drawDoor(gc, door);
        }

        drawForegroundFloor(gc);
    }

    void drawInteriorWall(
            GraphicsContext gc,
            double x,
            double y,
            double width,
            Color color
    ) {

        double height = FLOOR_Y - y;

        gc.setFill(color);
        gc.fillRect(x, y, width, height);

        gc.setStroke(Color.web("#2f2722", 0.50));
        gc.setLineWidth(2);

        for (double plankY = y + 22;
                plankY < FLOOR_Y;
                plankY += 22) {
            gc.strokeLine(x, plankY, x + width, plankY);
        }

        for (int row = 0;
                row < 10;
                row++) {
            double plankY = y + row * 22;
            double offset = row % 2 == 0 ? 76 : 25;

            for (double jointX = x + offset;
                    jointX < x + width;
                    jointX += 125) {
                gc.strokeLine(
                        jointX,
                        plankY,
                        jointX,
                        Math.min(plankY + 22, FLOOR_Y)
                );
            }
        }
    }

    void drawWoodenFrame(GraphicsContext gc) {

        gc.setFill(Color.web("#2d211b"));
        gc.fillRect(LEFT, TOP, WALL, FLOOR_Y - TOP);
        gc.fillRect(RIGHT - WALL, TOP, WALL, FLOOR_Y - TOP);
        gc.fillRect(LEFT, TOP, RIGHT - LEFT, 17);

        drawDividerFrame(gc, BEDROOM_END);
        drawDividerFrame(gc, STORAGE_END);

        gc.setFill(Color.web("#6e4e34"));
        gc.fillRect(LEFT + 8, TOP + 18, 7, FLOOR_Y - TOP - 30);
        gc.fillRect(RIGHT - 15, TOP + 18, 7, FLOOR_Y - TOP - 30);

        gc.setStroke(Color.web("#9a7048", 0.55));
        gc.setLineWidth(3);
        gc.strokeRect(
                LEFT,
                TOP,
                RIGHT - LEFT,
                FLOOR_Y - TOP
        );
    }

    void drawDividerFrame(
            GraphicsContext gc,
            double centerX
    ) {

        double doorX = centerX - DOOR_WIDTH / 2;

        gc.setFill(Color.web("#2d211b"));
        gc.fillRect(
                centerX - 8,
                TOP,
                16,
                FLOOR_Y - TOP - DOOR_HEIGHT
        );

        gc.fillRect(
                doorX - 6,
                FLOOR_Y - DOOR_HEIGHT - 8,
                DOOR_WIDTH + 12,
                9
        );
    }

    void drawRoof(GraphicsContext gc) {

        gc.setFill(Color.web("#261d19"));
        gc.fillPolygon(
                new double[]{
                    LEFT - 24,
                    LEFT + 125,
                    RIGHT - 110,
                    RIGHT + 30
                },
                new double[]{
                    TOP + 3,
                    TOP - 42,
                    TOP - 42,
                    TOP + 3
                },
                4
        );

        gc.setStroke(Color.web("#704b32"));
        gc.setLineWidth(7);

        for (double x = LEFT + 10;
                x < RIGHT;
                x += 62) {
            gc.strokeLine(
                    x,
                    TOP - 4,
                    Math.min(x + 105, RIGHT + 20),
                    TOP - 36
            );
        }

        gc.setStroke(Color.web("#a3784e", 0.55));
        gc.setLineWidth(2);
        gc.strokeLine(
                LEFT - 20,
                TOP,
                LEFT + 128,
                TOP - 39
        );
        gc.strokeLine(
                LEFT + 128,
                TOP - 39,
                RIGHT - 108,
                TOP - 39
        );
        gc.strokeLine(
                RIGHT - 108,
                TOP - 39,
                RIGHT + 25,
                TOP
        );
    }

    void drawBedroomDecorations(GraphicsContext gc) {

        drawWindow(gc, 92, 112);

        gc.setFill(Color.web("#34261e"));
        gc.fillRoundRect(72, 259, 240, 47, 8, 8);

        gc.setFill(Color.web("#d4c8aa"));
        gc.fillRoundRect(82, 242, 220, 45, 10, 10);

        gc.setFill(Color.web("#7896a2"));
        gc.fillRoundRect(169, 244, 133, 43, 8, 8);

        gc.setStroke(Color.web("#b5d0d6", 0.65));
        gc.setLineWidth(2);
        gc.strokeLine(182, 252, 290, 252);
        gc.strokeLine(182, 262, 290, 262);

        gc.setFill(Color.web("#ece4cf"));
        gc.fillRoundRect(89, 246, 70, 28, 13, 13);

        gc.setFill(Color.web("#6c4b32"));
        gc.fillRect(70, 235, 10, 71);
        gc.fillRect(306, 235, 10, 71);

        gc.setFill(Color.web("#8b5f48", 0.75));
        gc.fillOval(132, 296, 115, 17);
        gc.setStroke(Color.web("#d0a77c", 0.65));
        gc.setLineWidth(2);
        gc.strokeOval(132, 296, 115, 17);

        drawShelf(gc);
        drawHangingLamp(gc);
        drawPicture(gc);
    }

    void drawWindow(
            GraphicsContext gc,
            double x,
            double y
    ) {

        gc.setFill(Color.web("#182a33"));
        gc.fillRoundRect(x, y, 88, 74, 8, 8);

        gc.setFill(Color.web("#62a9bf"));
        gc.fillRoundRect(x + 7, y + 7, 74, 60, 5, 5);

        gc.setStroke(Color.web("#d4ad73"));
        gc.setLineWidth(6);
        gc.strokeRoundRect(x, y, 88, 74, 8, 8);
        gc.strokeLine(x + 44, y + 5, x + 44, y + 69);
        gc.strokeLine(x + 5, y + 37, x + 83, y + 37);

        gc.setStroke(Color.web("#eafaff", 0.55));
        gc.setLineWidth(2);
        gc.strokeLine(x + 13, y + 15, x + 29, y + 15);
        gc.strokeLine(x + 13, y + 15, x + 13, y + 28);
    }

    void drawShelf(GraphicsContext gc) {

        gc.setFill(Color.web("#2c201a"));
        gc.fillRect(220, 141, 104, 8);
        gc.fillRect(226, 149, 7, 14);
        gc.fillRect(311, 149, 7, 14);

        gc.setFill(Color.web("#b86b4e"));
        gc.fillRect(235, 121, 10, 20);
        gc.setFill(Color.web("#668ea1"));
        gc.fillRect(247, 116, 12, 25);
        gc.setFill(Color.web("#c6a765"));
        gc.fillRect(261, 124, 9, 17);

        gc.setFill(Color.web("#72a270"));
        gc.fillOval(288, 119, 18, 22);
        gc.setFill(Color.web("#8b593b"));
        gc.fillRect(291, 137, 12, 5);
    }

    void drawHangingLamp(GraphicsContext gc) {

        gc.setStroke(Color.web("#28201c"));
        gc.setLineWidth(3);
        gc.strokeLine(195, TOP + 8, 195, 118);

        gc.setFill(Color.web("#e4b85d", 0.35));
        gc.fillOval(169, 105, 52, 52);

        gc.setFill(Color.web("#e7bd63"));
        gc.fillOval(184, 119, 22, 18);

        gc.setStroke(Color.web("#55412d"));
        gc.setLineWidth(3);
        gc.strokeOval(184, 119, 22, 18);
    }

    void drawPicture(GraphicsContext gc) {
        gc.setFill(Color.web("#2c201a"));
        gc.fillRect(276, 172, 48, 39);
        gc.setFill(Color.web("#b9c7b2"));
        gc.fillRect(281, 177, 38, 29);
        gc.setFill(Color.web("#628091"));
        gc.fillPolygon(
                new double[]{283, 297, 307, 317},
                new double[]{202, 185, 201, 192},
                4
        );
    }

    void drawRoomSigns(GraphicsContext gc) {

        drawSign(gc, "BEDROOM", 197);
        drawSign(gc, "STORAGE", 532);
        drawSign(gc, "RESEARCH", 883);
    }

    void drawSign(
            GraphicsContext gc,
            String text,
            double centerX
    ) {

        gc.setFill(Color.web("#2f231d", 0.92));
        gc.fillRoundRect(
                centerX - 57,
                TOP + 17,
                114,
                29,
                8,
                8
        );

        gc.setStroke(Color.web("#9b7149"));
        gc.setLineWidth(2);
        gc.strokeRoundRect(
                centerX - 57,
                TOP + 17,
                114,
                29,
                8,
                8
        );

        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font(
                "Arial",
                FontWeight.BOLD,
                12
        ));
        gc.setFill(Color.web("#e0c99f"));
        gc.fillText(text, centerX, TOP + 37);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    void drawDoor(GraphicsContext gc, Door door) {

        gc.setFill(Color.web("#171c1e"));
        gc.fillRect(
                door.x,
                door.y,
                DOOR_WIDTH,
                DOOR_HEIGHT
        );

        gc.setStroke(Color.web("#8f6844"));
        gc.setLineWidth(6);
        gc.strokeRect(
                door.x - 3,
                door.y - 4,
                DOOR_WIDTH + 6,
                DOOR_HEIGHT + 5
        );

        double visibleWidth
                = Math.max(
                        5,
                        DOOR_WIDTH
                        * (1 - door.openness)
                );

        double panelX
                = door.x
                + DOOR_WIDTH
                - visibleWidth;

        gc.setFill(Color.web("#6b4931"));
        gc.fillRect(
                panelX,
                door.y,
                visibleWidth,
                DOOR_HEIGHT
        );

        gc.setStroke(Color.web("#b07b4c"));
        gc.setLineWidth(2);
        gc.strokeRect(
                panelX,
                door.y,
                visibleWidth,
                DOOR_HEIGHT
        );

        if (visibleWidth > 17) {
            gc.setStroke(Color.web("#3b291f", 0.75));
            gc.setLineWidth(2);

            for (double plankY = door.y + 17;
                    plankY < door.y + DOOR_HEIGHT;
                    plankY += 17) {
                gc.strokeLine(
                        panelX,
                        plankY,
                        panelX + visibleWidth,
                        plankY
                );
            }

            gc.strokeLine(
                    panelX + 4,
                    door.y + 8,
                    panelX + visibleWidth - 4,
                    door.y + DOOR_HEIGHT - 8
            );

            gc.setFill(Color.web("#dbc16c"));
            gc.fillOval(
                    panelX + 6,
                    door.y + DOOR_HEIGHT / 2,
                    6,
                    6
            );
        }
    }

    void drawForegroundFloor(GraphicsContext gc) {

        gc.setFill(Color.web("#2b211c"));
        gc.fillRect(
                LEFT,
                FLOOR_Y - 13,
                RIGHT - LEFT,
                20
        );

        gc.setFill(Color.web("#765337"));
        gc.fillRect(
                LEFT,
                FLOOR_Y - 12,
                RIGHT - LEFT,
                8
        );

        gc.setStroke(Color.web("#a87b51", 0.45));
        gc.setLineWidth(2);

        for (double x = LEFT + 38;
                x < RIGHT;
                x += 68) {
            gc.strokeLine(
                    x,
                    FLOOR_Y - 12,
                    x,
                    FLOOR_Y - 4
            );
        }
    }

    public void drawSupportPillars(
            GraphicsContext gc,
            Terrain terrain,
            double worldWidth,
            double worldHeight
    ) {

        double[] pillarX = {
            72, 235, 405, 575,
            745, 915, 1068
        };

        gc.setLineWidth(14);
        gc.setStroke(Color.web("#563b29"));

        for (double x : pillarX) {
            double seabed = terrain.floorHeightAt(
                    x,
                    worldWidth,
                    worldHeight
            );

            gc.strokeLine(x, FLOOR_Y, x, seabed);

            gc.setStroke(Color.web("#805b39"));
            gc.setLineWidth(5);
            gc.strokeLine(x - 3, FLOOR_Y, x - 3, seabed);
            gc.setStroke(Color.web("#563b29"));
            gc.setLineWidth(14);
        }

        gc.setLineWidth(7);
        gc.setStroke(Color.web("#765234"));

        for (int i = 0;
                i < pillarX.length - 1;
                i++) {

            double leftX = pillarX[i];
            double rightX = pillarX[i + 1];

            double leftFloor = terrain.floorHeightAt(
                    leftX,
                    worldWidth,
                    worldHeight
            );

            double rightFloor = terrain.floorHeightAt(
                    rightX,
                    worldWidth,
                    worldHeight
            );

            double braceBottom
                    = Math.min(leftFloor, rightFloor) - 30;

            gc.strokeLine(
                    leftX,
                    FLOOR_Y + 40,
                    rightX,
                    braceBottom
            );

            gc.strokeLine(
                    rightX,
                    FLOOR_Y + 40,
                    leftX,
                    braceBottom
            );
        }
    }

    static boolean intersects(
            double ax,
            double ay,
            double aw,
            double ah,
            double bx,
            double by,
            double bw,
            double bh
    ) {
        return ax + aw > bx
                && ax < bx + bw
                && ay + ah > by
                && ay < by + bh;
    }

    static class Door {

        double x;
        double y;
        boolean open;
        double openness;

        Door(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }
}
