package projectpelagia;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Terrain {

    public static final double SHALLOWS_END = 1750;
    public static final double CAVE_START = 4450;

    final double[] floorX = {
        0, 350, 720, 1100, 1450, 1750,
        2100, 2500, 2900, 3300, 3700,
        4100, 4450, 4750, 5100, 5450,
        5750, 6000
    };

    final double[] floorY = {
        650, 635, 670, 710, 690, 810,
        930, 1070, 1015, 1135, 1080,
        1200, 1140, 1230, 1170, 1260,
        1195, 1235
    };

    final double[] ceilingX = {
        4450, 4680, 4950, 5250,
        5550, 5800, 6000
    };

    final double[] ceilingY = {
        690, 735, 675, 760,
        705, 790, 730
    };

    public double floorHeightAt(
            double x,
            double width,
            double height
    ) {
        return smoothValueAt(x, floorX, floorY);
    }

    public double ceilingHeightAt(double x) {
        if (x < CAVE_START) {
            return Double.NEGATIVE_INFINITY;
        }

        return smoothValueAt(x, ceilingX, ceilingY);
    }

    public String zoneAt(double x) {
        if (x >= CAVE_START) {
            return "CAVES";
        }
        if (x >= SHALLOWS_END) {
            return "MIDNIGHT ZONE";
        }
        return "SHALLOWS";
    }

    public void draw(
            GraphicsContext gc,
            double width,
            double height
    ) {

        drawFloorSection(
                gc, 0, SHALLOWS_END, height,
                Color.web("#c7ae72"),
                Color.web("#ead49b")
        );

        drawFloorSection(
                gc, SHALLOWS_END, CAVE_START, height,
                Color.web("#9a855e"),
                Color.web("#c0aa78")
        );

        drawFloorSection(
                gc, CAVE_START, width, height,
                Color.web("#343b42"),
                Color.web("#606a70")
        );

        drawCaveCeiling(gc, width);
        drawSandDetails(gc, width, height);
        drawPlants(gc, width, height);
    }

    void drawFloorSection(
            GraphicsContext gc,
            double startX,
            double endX,
            double worldHeight,
            Color fill,
            Color edge
    ) {

        gc.beginPath();
        gc.moveTo(startX, worldHeight + 100);
        gc.lineTo(
                startX,
                floorHeightAt(startX, endX, worldHeight)
        );

        for (double x = startX;
                x <= endX;
                x += 20) {
            gc.lineTo(
                    x,
                    floorHeightAt(x, endX, worldHeight)
            );
        }

        gc.lineTo(endX, worldHeight + 100);
        gc.closePath();
        gc.setFill(fill);
        gc.fill();

        gc.beginPath();
        gc.moveTo(
                startX,
                floorHeightAt(startX, endX, worldHeight)
        );

        for (double x = startX + 20;
                x <= endX;
                x += 20) {
            gc.lineTo(
                    x,
                    floorHeightAt(x, endX, worldHeight)
            );
        }

        gc.setStroke(edge);
        gc.setLineWidth(7);
        gc.stroke();
    }

    void drawCaveCeiling(
            GraphicsContext gc,
            double worldWidth
    ) {

        gc.beginPath();
        gc.moveTo(CAVE_START, -100);
        gc.lineTo(worldWidth, -100);
        gc.lineTo(
                worldWidth,
                ceilingHeightAt(worldWidth)
        );

        for (double x = worldWidth;
                x >= CAVE_START;
                x -= 18) {
            gc.lineTo(x, ceilingHeightAt(x));
        }

        gc.closePath();
        gc.setFill(Color.web("#2b3238"));
        gc.fill();

        gc.beginPath();
        gc.moveTo(
                CAVE_START,
                ceilingHeightAt(CAVE_START)
        );

        for (double x = CAVE_START + 18;
                x <= worldWidth;
                x += 18) {
            gc.lineTo(x, ceilingHeightAt(x));
        }

        gc.setStroke(Color.web("#59636a"));
        gc.setLineWidth(8);
        gc.stroke();
    }

    void drawSandDetails(
            GraphicsContext gc,
            double width,
            double height
    ) {

        for (int i = 0; i < 150; i++) {
            double x = 35 + i * 41 % width;

            if (x >= CAVE_START) {
                continue;
            }

            double floor = floorHeightAt(x, width, height);
            double size = 2 + i % 4;

            gc.setFill(
                    i % 3 == 0
                            ? Color.web("#f0d9a1", 0.55)
                            : Color.web("#806f50", 0.42)
            );

            gc.fillOval(
                    x,
                    floor + 12 + i % 22,
                    size * 1.8,
                    size
            );
        }
    }

    void drawPlants(
            GraphicsContext gc,
            double width,
            double height
    ) {

        for (int i = 1; i < 48; i++) {
            double x = 120 + i * 83;

            if (x >= CAVE_START) {
                break;
            }

            double floor = floorHeightAt(x, width, height);
            double plantHeight = 16 + (i * 19 % 46);

            gc.setStroke(
                    i % 2 == 0
                            ? Color.web("#4f9a74")
                            : Color.web("#397d69")
            );

            gc.setLineWidth(5);
            gc.beginPath();
            gc.moveTo(x, floor);
            gc.quadraticCurveTo(
                    x + (i % 2 == 0 ? 13 : -13),
                    floor - plantHeight * 0.55,
                    x + (i % 3 - 1) * 8,
                    floor - plantHeight
            );
            gc.stroke();
        }
    }

    double smoothValueAt(
            double x,
            double[] xs,
            double[] ys
    ) {

        if (x <= xs[0]) {
            return ys[0];
        }

        for (int i = 0; i < xs.length - 1; i++) {
            if (x <= xs[i + 1]) {
                double progress
                        = (x - xs[i])
                        / (xs[i + 1] - xs[i]);

                double smoothProgress
                        = (1 - Math.cos(
                                progress * Math.PI
                        )) / 2;

                return ys[i]
                        + (ys[i + 1] - ys[i])
                        * smoothProgress;
            }
        }

        return ys[ys.length - 1];
    }
}
