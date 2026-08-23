package projectpelagia;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.BlendMode;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

public class WaterEffects {

    public static final double WATER_Y = 400;

    static final double AIR_GRAVITY = 900;
    static final double REFERENCE_ENERGY
            = 0.5 * 75 * 620 * 620;

    static final int SURFACE_POINTS = 240;
    static final double SURFACE_STEP = 1.0 / 120.0;
    static final double SURFACE_TENSION = 0.022;
    static final double SURFACE_DAMPING = 0.010;
    static final double SURFACE_SPREAD = 0.16;
    static final double MAX_SURFACE_OFFSET = 120;

    static final int MAX_DROPLETS = 1000;
    static final int MAX_MIST = 400;
    static final int MAX_BUBBLES = 260;

    static final Color DROP_CORE
            = Color.web("#f4fdff");

    static final Color DROP_TINT
            = Color.web("#69bfe6");

    static final Color DROP_EDGE
            = Color.web("#0a3a58");

    final Canvas canvas;
    final GraphicsContext gc;
    final double worldWidth;
    final double worldHeight;
    final Random random = new Random();

    final double[] surfaceOffset
            = new double[SURFACE_POINTS];

    final double[] surfaceVelocity
            = new double[SURFACE_POINTS];

    final double[] leftDelta
            = new double[SURFACE_POINTS];

    final double[] rightDelta
            = new double[SURFACE_POINTS];

    final ArrayList<Droplet> droplets
            = new ArrayList<>();

    final ArrayList<Droplet> pendingDroplets
            = new ArrayList<>();

    final ArrayList<Mist> mists
            = new ArrayList<>();

    final ArrayList<Bubble> bubbles
            = new ArrayList<>();

    final ArrayList<Ripple> ripples
            = new ArrayList<>();

    final ArrayList<Foam> foams
            = new ArrayList<>();

    final ArrayList<Cavity> cavities
            = new ArrayList<>();

    double animationTime;
    double surfaceAccumulator;
    double shake;

    double viewX;
    double viewY;
    double viewWidth = 1000;
    double viewHeight = 700;

    public WaterEffects(
            Canvas canvas,
            GraphicsContext gc,
            double worldWidth,
            double worldHeight
    ) {
        this.canvas = canvas;
        this.gc = gc;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    public void update(double deltaSeconds) {

        animationTime += deltaSeconds;
        shake *= Math.pow(0.008, deltaSeconds);

        updateSurface(deltaSeconds);
        updateDroplets(deltaSeconds);
        updateMist(deltaSeconds);
        updateBubbles(deltaSeconds);
        updateRipples(deltaSeconds);
        updateFoam(deltaSeconds);
        updateCavities(deltaSeconds);

        if (!pendingDroplets.isEmpty()) {
            droplets.addAll(pendingDroplets);
            pendingDroplets.clear();
        }
    }

    public void setVisibleArea(
            double x,
            double y,
            double width,
            double height
    ) {
        viewX = x;
        viewY = y;
        viewWidth = width;
        viewHeight = height;
    }

    void updateSurface(double deltaSeconds) {

        surfaceAccumulator += deltaSeconds;
        int steps = 0;

        while (surfaceAccumulator >= SURFACE_STEP
                && steps < 8) {

            surfaceAccumulator -= SURFACE_STEP;
            stepSurface();
            steps++;
        }

        if (steps >= 8) {
            surfaceAccumulator = 0;
        }
    }

    void stepSurface() {

        for (int i = 0; i < SURFACE_POINTS; i++) {

            double acceleration
                    = -SURFACE_TENSION
                    * surfaceOffset[i];

            surfaceVelocity[i] += acceleration;
            surfaceVelocity[i]
                    *= 1 - SURFACE_DAMPING;

            surfaceOffset[i]
                    += surfaceVelocity[i];

            surfaceOffset[i] = clamp(
                    surfaceOffset[i],
                    -MAX_SURFACE_OFFSET,
                    MAX_SURFACE_OFFSET
            );
        }

        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < SURFACE_POINTS; i++) {

                if (i > 0) {
                    leftDelta[i]
                            = SURFACE_SPREAD
                            * (surfaceOffset[i]
                            - surfaceOffset[i - 1]);

                    surfaceVelocity[i - 1]
                            += leftDelta[i];
                }

                if (i < SURFACE_POINTS - 1) {
                    rightDelta[i]
                            = SURFACE_SPREAD
                            * (surfaceOffset[i]
                            - surfaceOffset[i + 1]);

                    surfaceVelocity[i + 1]
                            += rightDelta[i];
                }
            }

            for (int i = 0; i < SURFACE_POINTS; i++) {
                if (i > 0) {
                    surfaceOffset[i - 1]
                            += leftDelta[i];
                }

                if (i < SURFACE_POINTS - 1) {
                    surfaceOffset[i + 1]
                            += rightDelta[i];
                }
            }
        }
    }

    public void createPlayerSplash(
            double x,
            double surfaceLevel,
            double impactSpeed,
            double mass,
            double radius
    ) {

        double energy
                = 0.5 * mass
                * impactSpeed * impactSpeed;

        double strength = clamp(
                Math.sqrt(
                        energy / REFERENCE_ENERGY
                ),
                0.04,
                3.2
        );

        createSplash(
                x,
                surfaceLevel,
                impactSpeed,
                radius,
                strength
        );
    }

    public void createExitSplash(
            double x,
            double surfaceLevel,
            double speed,
            double radius
    ) {

        double strength = clamp(
                speed / 360.0,
                0.05,
                0.9
        );

        createSplash(
                x,
                surfaceLevel,
                speed,
                radius,
                strength
        );
    }

    void createSplash(
            double x,
            double y,
            double impactSpeed,
            double radius,
            double strength
    ) {

        double throwScale
                = Math.min(
                        2.2,
                        0.35 + Math.sqrt(strength)
                );

        splashSurface(
                x,
                0.2 + strength * 4.6,
                radius * 2 + strength * 22
        );

        int rimDrops
                = 2 + (int) (strength * 18);

        for (int i = 0; i < rimDrops; i++) {

            double side
                    = random.nextBoolean() ? 1 : -1;

            double angle
                    = (0.55
                    + random.nextDouble() * 0.38)
                    * Math.PI / 2;

            double dropSpeed
                    = (70 + random.nextDouble() * 220)
                    * throwScale;

            addDroplet(
                    x + side
                    * (radius * 0.8
                    + random.nextDouble()
                    * strength * 10),
                    y - 2,
                    Math.sin(angle) * dropSpeed * side,
                    -Math.cos(angle) * dropSpeed,
                    1.6 + random.nextDouble() * 2.6,
                    0.3 + random.nextDouble() * 0.5,
                    random.nextDouble() * 0.6,
                    0
            );
        }

        int columnDrops
                = 1 + (int) (strength * 20);

        for (int i = 0; i < columnDrops; i++) {

            double side
                    = random.nextBoolean() ? 1 : -1;

            double angle
                    = random.nextDouble()
                    * 0.16 * Math.PI / 2;

            double dropSpeed
                    = (240 + random.nextDouble() * 390)
                    * throwScale;

            addDroplet(
                    x + side * random.nextDouble()
                    * radius * 0.45,
                    y - 4,
                    Math.sin(angle) * dropSpeed * side,
                    -Math.cos(angle) * dropSpeed,
                    2 + random.nextDouble()
                    * (2 + Math.min(4, strength * 2.4)),
                    0.5 + random.nextDouble() * 0.7,
                    random.nextDouble() * 0.5,
                    0
            );
        }

        int dropletCount
                = 3 + (int) (strength * 60);

        for (int i = 0; i < dropletCount; i++) {

            double side
                    = random.nextBoolean() ? 1 : -1;

            double angle
                    = (0.10
                    + Math.pow(
                            random.nextDouble(),
                            1.5
                    ) * 0.62)
                    * Math.PI / 2;

            double dropSpeed
                    = (110 + random.nextDouble() * 440)
                    * throwScale;

            addDroplet(
                    x + side * radius
                    * random.nextDouble(),
                    y - 3,
                    Math.sin(angle) * dropSpeed * side,
                    -Math.cos(angle) * dropSpeed,
                    1.4 + random.nextDouble()
                    * (2.4
                    + Math.min(5, strength * 3.2)),
                    0.35 + random.nextDouble() * 0.75,
                    random.nextDouble() * 0.75,
                    0
            );
        }

        int mistCount
                = 1 + (int) (strength * 24);

        for (int i = 0;
                i < mistCount
                && mists.size() < MAX_MIST;
                i++) {

            mists.add(new Mist(
                    x + (random.nextDouble() - 0.5)
                    * radius * 5,
                    y - random.nextDouble() * 24,
                    (random.nextDouble() - 0.5)
                    * 180 * throwScale,
                    -(20 + random.nextDouble() * 165)
                    * throwScale,
                    5 + random.nextDouble()
                    * (9 + Math.min(18, strength * 11)),
                    0.35 + random.nextDouble() * 0.6,
                    22 + random.nextDouble() * 38
            ));
        }

        int foamCount
                = 1 + (int) (strength * 4);

        for (int i = 0; i < foamCount; i++) {
            foams.add(new Foam(
                    x + (random.nextDouble() - 0.5)
                    * (radius * 4 + strength * 35),
                    radius * (0.7
                    + random.nextDouble() * 1.3)
                    + strength * 8,
                    0.5 + random.nextDouble() * 0.7,
                    (random.nextDouble() - 0.5) * 35
            ));
        }

        int rings
                = Math.min(
                        4,
                        1 + (int) (strength * 2.2)
                );

        for (int i = 0; i < rings; i++) {
            ripples.add(new Ripple(
                    x,
                    radius * 2 + i * 12,
                    80 + Math.min(500, strength * 300),
                    0.5 + Math.min(1.3, strength * 0.55)
                    + i * 0.12,
                    i * 0.10
            ));
        }

        cavities.add(new Cavity(
                x,
                y + radius * 0.9,
                radius * 1.1 + strength * 10,
                0.3 + strength * 0.32,
                impactSpeed * 0.30
        ));

        int bubbleCount
                = (int) (strength * 8);

        for (int i = 0; i < bubbleCount; i++) {
            spawnBubble(
                    x + (random.nextDouble() - 0.5)
                    * radius * 3,
                    y + radius * 2
                    + random.nextDouble() * radius * 4,
                    0.9 + random.nextDouble() * 2.6
            );
        }

        shake = Math.min(
                8,
                shake + strength * 4.5
        );
    }

    void updateDroplets(double deltaSeconds) {

        Iterator<Droplet> iterator
                = droplets.iterator();

        while (iterator.hasNext()) {

            Droplet droplet = iterator.next();

            droplet.velocityY
                    += AIR_GRAVITY * 0.72
                    * deltaSeconds;

            droplet.velocityX
                    *= Math.pow(0.45, deltaSeconds);

            droplet.x
                    += droplet.velocityX * deltaSeconds;

            droplet.y
                    += droplet.velocityY * deltaSeconds;

            droplet.life -= deltaSeconds;

            double surface
                    = surfaceHeightAt(droplet.x);

            boolean offScreen
                    = droplet.x < -60
                    || droplet.x > worldWidth + 60;

            if (droplet.velocityY > 0
                    && droplet.y >= surface) {

                if (droplet.generation == 0
                        && droplet.size > 2.6
                        && droplet.velocityY > 170) {

                    splashSurface(
                            droplet.x,
                            0.25 + droplet.size * 0.06,
                            9 + droplet.size * 2.5
                    );

                    ripples.add(new Ripple(
                            droplet.x,
                            4 + droplet.size,
                            60 + droplet.size * 14,
                            0.35 + droplet.size * 0.05,
                            0
                    ));

                    int splashBack
                            = 1 + random.nextInt(3);

                    for (int i = 0;
                            i < splashBack;
                            i++) {

                        addDroplet(
                                droplet.x,
                                surface - 2,
                                (random.nextDouble() - 0.5)
                                * 130,
                                -60 - random.nextDouble() * 150,
                                1.2 + random.nextDouble() * 1.8,
                                0.2 + random.nextDouble() * 0.3,
                                random.nextDouble(),
                                1
                        );
                    }
                }

                iterator.remove();

            } else if (droplet.life <= 0
                    || offScreen) {
                iterator.remove();
            }
        }
    }

    void updateMist(double deltaSeconds) {

        Iterator<Mist> iterator
                = mists.iterator();

        while (iterator.hasNext()) {

            Mist mist = iterator.next();

            mist.velocityY
                    += AIR_GRAVITY * 0.12
                    * deltaSeconds;

            mist.velocityX
                    *= Math.pow(0.25, deltaSeconds);

            mist.velocityY
                    *= Math.pow(0.5, deltaSeconds);

            mist.x += mist.velocityX * deltaSeconds;
            mist.y += mist.velocityY * deltaSeconds;
            mist.size += mist.growth * deltaSeconds;
            mist.life -= deltaSeconds;

            if (mist.life <= 0) {
                iterator.remove();
            }
        }
    }

    void updateBubbles(double deltaSeconds) {

        Iterator<Bubble> iterator
                = bubbles.iterator();

        while (iterator.hasNext()) {

            Bubble bubble = iterator.next();

            bubble.phase
                    += bubble.wobbleSpeed
                    * deltaSeconds;

            bubble.baseX
                    += bubble.driftX * deltaSeconds;

            bubble.velocityY
                    -= 26 * deltaSeconds;

            bubble.velocityY
                    = Math.max(
                            bubble.velocityY,
                            -130
                    );

            bubble.y
                    += bubble.velocityY * deltaSeconds;

            bubble.x
                    = bubble.baseX
                    + Math.sin(bubble.phase)
                    * bubble.wobble;

            bubble.life -= deltaSeconds;

            double surface
                    = surfaceHeightAt(bubble.x);

            if (bubble.y - bubble.radius <= surface) {

                splashSurface(
                        bubble.x,
                        0.06 * bubble.radius,
                        6 + bubble.radius * 2
                );

                foams.add(new Foam(
                        bubble.x,
                        bubble.radius * 2.2,
                        0.35 + random.nextDouble() * 0.3,
                        (random.nextDouble() - 0.5) * 14
                ));

                iterator.remove();

            } else if (bubble.life <= 0) {
                iterator.remove();
            }
        }
    }

    void updateRipples(double deltaSeconds) {

        Iterator<Ripple> iterator
                = ripples.iterator();

        while (iterator.hasNext()) {

            Ripple ripple = iterator.next();

            if (ripple.delay > 0) {
                ripple.delay -= deltaSeconds;
                continue;
            }

            ripple.width
                    += ripple.growSpeed * deltaSeconds;

            ripple.growSpeed
                    *= Math.pow(0.35, deltaSeconds);

            ripple.life -= deltaSeconds;

            if (ripple.life <= 0) {
                iterator.remove();
            }
        }
    }

    void updateFoam(double deltaSeconds) {

        Iterator<Foam> iterator
                = foams.iterator();

        while (iterator.hasNext()) {

            Foam foam = iterator.next();

            foam.x += foam.drift * deltaSeconds;
            foam.radius += 16 * deltaSeconds;
            foam.life -= deltaSeconds;

            if (foam.life <= 0) {
                iterator.remove();
            }
        }
    }

    void updateCavities(double deltaSeconds) {

        Iterator<Cavity> iterator
                = cavities.iterator();

        while (iterator.hasNext()) {

            Cavity cavity = iterator.next();

            cavity.y
                    += cavity.sinkSpeed * deltaSeconds;

            cavity.sinkSpeed
                    *= Math.pow(0.2, deltaSeconds);

            cavity.life -= deltaSeconds;

            if (cavity.life <= 0) {
                iterator.remove();
            }
        }
    }

    void splashSurface(
            double x,
            double impulse,
            double radiusPixels
    ) {

        double spacing = surfaceSpacing();
        int center
                = (int) Math.round(x / spacing);

        int span = Math.max(
                1,
                (int) Math.round(
                        radiusPixels / spacing
                )
        );

        for (int i = center - span;
                i <= center + span;
                i++) {

            if (i < 0
                    || i >= SURFACE_POINTS) {
                continue;
            }

            double distance
                    = (i - center)
                    / (double) span;

            double falloff
                    = Math.cos(
                            distance * Math.PI / 2
                    );

            surfaceVelocity[i]
                    += impulse
                    * falloff * falloff;
        }
    }

    void addDroplet(
            double x,
            double y,
            double velocityX,
            double velocityY,
            double size,
            double life,
            double tone,
            int generation
    ) {

        if (droplets.size()
                + pendingDroplets.size()
                >= MAX_DROPLETS) {
            return;
        }

        pendingDroplets.add(new Droplet(
                x,
                y,
                velocityX,
                velocityY,
                size,
                life,
                tone,
                generation
        ));
    }

    void spawnBubble(
            double x,
            double y,
            double radius
    ) {

        if (bubbles.size() >= MAX_BUBBLES) {
            return;
        }

        Bubble bubble = new Bubble();
        bubble.baseX = x;
        bubble.x = x;
        bubble.y = y;
        bubble.radius = radius;
        bubble.velocityY
                = -20 - random.nextDouble() * 45;

        bubble.wobble
                = 2 + random.nextDouble() * 7;

        bubble.wobbleSpeed
                = 2 + random.nextDouble() * 5;

        bubble.driftX
                = (random.nextDouble() - 0.5) * 24;

        bubble.phase
                = random.nextDouble() * Math.PI * 2;

        bubble.life
                = 3 + random.nextDouble() * 3;

        bubbles.add(bubble);
    }

    double surfaceSpacing() {
        return worldWidth
                / (SURFACE_POINTS - 1);
    }

    double ambientWave(double x) {
        return Math.sin(
                x * 0.021
                + animationTime * 1.9
        ) * 2.4
                + Math.sin(
                        x * 0.0085
                        - animationTime * 1.15
                ) * 1.6;
    }

    public double surfaceHeightAt(double x) {

        double spacing = surfaceSpacing();

        double index = clamp(
                x / spacing,
                0,
                SURFACE_POINTS - 1
        );

        int low = (int) Math.floor(index);
        int high = Math.min(
                low + 1,
                SURFACE_POINTS - 1
        );

        double fraction = index - low;

        double offset
                = surfaceOffset[low]
                * (1 - fraction)
                + surfaceOffset[high]
                * fraction;

        return WATER_Y
                + offset
                + ambientWave(x);
    }

    public double shakeX() {
        if (shake <= 0.15) {
            return 0;
        }

        return (random.nextDouble() * 2 - 1)
                * shake;
    }

    public double shakeY() {
        if (shake <= 0.15) {
            return 0;
        }

        return (random.nextDouble() * 2 - 1)
                * shake * 0.6;
    }

    public void drawBackground() {
        drawSky();
        drawWaterBody();
        drawGodRays();
    }

    public void drawUnderwaterEffects() {
        drawCavities();
        drawBubbles();
        drawDepthHaze();
        drawCaustics();
    }

    public void drawSurfaceEffects() {
        drawRipples();
        drawFoam();
        drawSurfaceLine();
        drawGlitter();
        drawDroplets();
        drawMist();
    }

    void drawSky() {

        double width = worldWidth;

        LinearGradient sky = new LinearGradient(
                0, 0, 0, 1,
                true,
                CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#2b7fb8")),
                new Stop(0.6, Color.web("#69b7e0")),
                new Stop(1, Color.web("#a7d8ef"))
        );

        gc.setFill(sky);

        gc.fillRect(
                -60,
                -60,
                width + 120,
                WATER_Y + 60
        );

        RadialGradient sun = new RadialGradient(
                0,
                0,
                width * 0.76,
                60,
                210,
                false,
                CycleMethod.NO_CYCLE,
                new Stop(
                        0,
                        Color.web("#fffdf0", 0.95)
                ),
                new Stop(
                        0.18,
                        Color.web("#fff2b8", 0.55)
                ),
                new Stop(
                        1,
                        Color.web("#fff2b8", 0)
                )
        );

        gc.setFill(sun);
        gc.fillRect(
                width * 0.76 - 220,
                -160,
                440,
                440
        );
    }

    void drawWaterBody() {

        double width = worldWidth;
        double height = worldHeight;

        double[] pointsX
                = new double[SURFACE_POINTS + 2];

        double[] pointsY
                = new double[SURFACE_POINTS + 2];

        double step
                = (width + 80)
                / (SURFACE_POINTS - 1);

        for (int i = 0; i < SURFACE_POINTS; i++) {
            double x = -40 + i * step;
            pointsX[i] = x;
            pointsY[i] = surfaceHeightAt(x);
        }

        pointsX[SURFACE_POINTS] = width + 40;
        pointsY[SURFACE_POINTS] = height + 40;

        pointsX[SURFACE_POINTS + 1] = -40;
        pointsY[SURFACE_POINTS + 1] = height + 40;

        LinearGradient water = new LinearGradient(
                0,
                WATER_Y,
                0,
                height,
                false,
                CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#3fb5dd")),
                new Stop(0.25, Color.web("#1d84b5")),
                new Stop(0.65, Color.web("#075985")),
                new Stop(1, Color.web("#032f46"))
        );

        gc.setFill(water);

        gc.fillPolygon(
                pointsX,
                pointsY,
                SURFACE_POINTS + 2
        );
    }

    void drawGodRays() {

        double width = worldWidth;
        double height = worldHeight;

        gc.save();
        gc.setGlobalBlendMode(BlendMode.SCREEN);

        for (int i = 0; i < 6; i++) {

            double baseX
                    = width * (0.12 + i * 0.15)
                    + Math.sin(
                            animationTime * 0.22
                            + i * 1.7
                    ) * 34;

            double topWidth = 22 + i * 5;
            double bottomWidth = 90 + i * 16;
            double lean = 70;

            gc.setFill(
                    Color.web("#a8ecff", 0.055)
            );

            gc.fillPolygon(
                    new double[]{
                        baseX - topWidth / 2,
                        baseX + topWidth / 2,
                        baseX + bottomWidth / 2 + lean,
                        baseX - bottomWidth / 2 + lean
                    },
                    new double[]{
                        WATER_Y - 10,
                        WATER_Y - 10,
                        height,
                        height
                    },
                    4
            );
        }

        gc.restore();
    }

    void drawDepthHaze() {

        double width = worldWidth;
        double height = worldHeight;

        LinearGradient haze = new LinearGradient(
                0,
                WATER_Y,
                0,
                height,
                false,
                CycleMethod.NO_CYCLE,
                new Stop(
                        0,
                        Color.rgb(3, 34, 56, 0)
                ),
                new Stop(
                        1,
                        Color.rgb(2, 22, 38, 0.65)
                )
        );

        gc.setFill(haze);

        gc.fillRect(
                viewX - 60,
                Math.max(WATER_Y, viewY - 60),
                viewWidth + 120,
                viewHeight + 120
        );
    }

    void drawCaustics() {

        double spacing = surfaceSpacing();

        gc.save();
        gc.setGlobalBlendMode(BlendMode.SCREEN);

        int firstPoint = Math.max(
                1,
                (int) (viewX / spacing) - 2
        );

        int lastPoint = Math.min(
                SURFACE_POINTS - 2,
                (int) ((viewX + viewWidth)
                / spacing) + 2
        );

        for (int i = firstPoint;
                i <= lastPoint;
                i++) {

            double x = i * spacing;

            double curvature
                    = surfaceHeightAt(x - spacing)
                    - 2 * surfaceHeightAt(x)
                    + surfaceHeightAt(x + spacing);

            double intensity = clamp(
                    Math.abs(curvature) * 0.10,
                    0,
                    0.34
            );

            if (intensity < 0.015) {
                continue;
            }

            LinearGradient beam = new LinearGradient(
                    0,
                    WATER_Y,
                    0,
                    WATER_Y + 150,
                    false,
                    CycleMethod.NO_CYCLE,
                    new Stop(
                            0,
                            Color.web(
                                    "#d8f7ff",
                                    intensity
                            )
                    ),
                    new Stop(
                            1,
                            Color.web("#d8f7ff", 0)
                    )
            );

            gc.setFill(beam);
            gc.fillRect(
                    x - spacing,
                    WATER_Y,
                    spacing * 2.6,
                    150
            );
        }

        gc.restore();
    }

    void drawCavities() {

        for (Cavity cavity : cavities) {

            double fade = clamp(
                    cavity.life / cavity.maxLife,
                    0,
                    1
            );

            double radius
                    = cavity.radius
                    * (0.55 + fade * 0.75);

            RadialGradient pocket = new RadialGradient(
                    0,
                    0,
                    cavity.x,
                    cavity.y,
                    radius,
                    false,
                    CycleMethod.NO_CYCLE,
                    new Stop(
                            0,
                            Color.web(
                                    "#e8fbff",
                                    0.55 * fade
                            )
                    ),
                    new Stop(
                            0.7,
                            Color.web(
                                    "#9fdcf5",
                                    0.28 * fade
                            )
                    ),
                    new Stop(
                            1,
                            Color.web("#9fdcf5", 0)
                    )
            );

            gc.setFill(pocket);

            gc.fillOval(
                    cavity.x - radius,
                    cavity.y - radius * 1.25,
                    radius * 2,
                    radius * 2.5
            );
        }
    }

    void drawBubbles() {

        for (Bubble bubble : bubbles) {

            double alpha = clamp(
                    bubble.life / 1.2,
                    0,
                    1
            ) * 0.55;

            gc.setStroke(
                    Color.web("#dffaff", alpha)
            );

            gc.setLineWidth(1);

            gc.strokeOval(
                    bubble.x - bubble.radius,
                    bubble.y - bubble.radius,
                    bubble.radius * 2,
                    bubble.radius * 2
            );
        }
    }

    void drawRipples() {

        for (Ripple ripple : ripples) {

            if (ripple.delay > 0) {
                continue;
            }

            double fade = clamp(
                    ripple.life / ripple.maxLife,
                    0,
                    1
            );

            double y = surfaceHeightAt(ripple.x);
            double ringHeight
                    = 5 + ripple.width * 0.045;

            gc.setStroke(
                    Color.web("#04425f", 0.35 * fade)
            );

            gc.setLineWidth(1.4 + 2.2 * fade);
            gc.strokeOval(
                    ripple.x - ripple.width / 2,
                    y - ringHeight / 2 + 3,
                    ripple.width,
                    ringHeight
            );

            gc.setStroke(
                    Color.web("#e6fdff", 0.8 * fade)
            );

            gc.setLineWidth(1.2 + 2 * fade);
            gc.strokeOval(
                    ripple.x - ripple.width / 2,
                    y - ringHeight / 2,
                    ripple.width,
                    ringHeight
            );
        }
    }

    void drawFoam() {

        for (Foam foam : foams) {

            double fade = clamp(
                    foam.life / foam.maxLife,
                    0,
                    1
            );

            double y = surfaceHeightAt(foam.x);

            gc.setFill(
                    Color.web("#f4feff", 0.42 * fade)
            );

            gc.fillOval(
                    foam.x - foam.radius,
                    y - foam.radius * 0.28,
                    foam.radius * 2,
                    foam.radius * 0.56
            );
        }
    }

    void drawSurfaceLine() {

        double width = worldWidth;
        double step
                = (width + 80)
                / (SURFACE_POINTS - 1);

        gc.setStroke(
                Color.web("#cdf4ff", 0.85)
        );

        gc.setLineWidth(2.6);
        gc.beginPath();

        int firstPoint = Math.max(
                0,
                (int) ((viewX + 40) / step) - 2
        );

        int lastPoint = Math.min(
                SURFACE_POINTS - 1,
                (int) ((viewX + viewWidth + 40)
                / step) + 2
        );

        for (int i = firstPoint;
                i <= lastPoint;
                i++) {

            double x = -40 + i * step;
            double y = surfaceHeightAt(x);

            if (i == firstPoint) {
                gc.moveTo(x, y);
            } else {
                gc.lineTo(x, y);
            }
        }

        gc.stroke();
    }

    void drawGlitter() {

        double width = worldWidth;
        double sunX = width * 0.76;

        gc.save();
        gc.setGlobalBlendMode(BlendMode.SCREEN);

        double firstX = Math.max(
                0,
                Math.floor(viewX / 11) * 11
        );

        double lastX = Math.min(
                width,
                viewX + viewWidth + 22
        );

        for (double x = firstX;
                x < lastX;
                x += 11) {

            double falloff = Math.exp(
                    -Math.abs(x - sunX)
                    / (width * 0.3)
            );

            double shimmer
                    = 0.25
                    + 0.4 * Math.abs(
                            Math.sin(
                                    x * 0.07
                                    + animationTime * 2.4
                            )
                    );

            double alpha
                    = falloff * shimmer * 0.55;

            if (alpha < 0.02) {
                continue;
            }

            double y = surfaceHeightAt(x);

            gc.setFill(
                    Color.web("#fffbe6", alpha)
            );

            gc.fillOval(
                    x - 3,
                    y - 1.6,
                    6 + falloff * 5,
                    3.2
            );
        }

        gc.restore();
    }

    void drawDroplets() {

        for (Droplet droplet : droplets) {

            double fade = clamp(
                    droplet.life / droplet.maxLife,
                    0,
                    1
            );

            double alpha = Math.min(1, fade * 1.7);

            Color color = DROP_CORE
                    .interpolate(
                            DROP_TINT,
                            droplet.tone * 0.8
                    )
                    .deriveColor(0, 1, 1, alpha);

            double speed = Math.hypot(
                    droplet.velocityX,
                    droplet.velocityY
            );

            double stretch
                    = 1 + Math.min(2.6, speed / 430);

            double width = droplet.size * stretch;
            double height = droplet.size;

            gc.save();
            gc.translate(droplet.x, droplet.y);
            gc.rotate(Math.toDegrees(
                    Math.atan2(
                            droplet.velocityY,
                            droplet.velocityX
                    )
            ));

            gc.setFill(color);
            gc.fillOval(
                    -width * 0.5,
                    -height * 0.5,
                    width,
                    height
            );

            gc.setStroke(
                    DROP_EDGE.deriveColor(
                            0,
                            1,
                            1,
                            alpha * 0.8
                    )
            );

            gc.setLineWidth(clamp(
                    droplet.size * 0.42,
                    0.6,
                    1.3
            ));

            gc.strokeOval(
                    -width * 0.5,
                    -height * 0.5,
                    width,
                    height
            );

            gc.restore();
        }
    }

    void drawMist() {

        for (Mist mist : mists) {

            double fade = clamp(
                    mist.life / mist.maxLife,
                    0,
                    1
            );

            RadialGradient puff = new RadialGradient(
                    0,
                    0,
                    mist.x,
                    mist.y,
                    mist.size,
                    false,
                    CycleMethod.NO_CYCLE,
                    new Stop(
                            0,
                            Color.web(
                                    "#e8f8ff",
                                    0.42 * fade
                            )
                    ),
                    new Stop(
                            0.55,
                            Color.web(
                                    "#a5cfe6",
                                    0.24 * fade
                            )
                    ),
                    new Stop(
                            1,
                            Color.web("#8fbdd6", 0)
                    )
            );

            gc.setFill(puff);
            gc.fillOval(
                    mist.x - mist.size,
                    mist.y - mist.size,
                    mist.size * 2,
                    mist.size * 2
            );
        }
    }

    static double clamp(
            double value,
            double low,
            double high
    ) {
        return Math.max(
                low,
                Math.min(high, value)
        );
    }

    static class Droplet {

        double x;
        double y;
        double velocityX;
        double velocityY;
        double size;
        double life;
        double maxLife;
        double tone;
        int generation;

        Droplet(
                double x,
                double y,
                double velocityX,
                double velocityY,
                double size,
                double life,
                double tone,
                int generation
        ) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.size = size;
            this.life = life;
            this.maxLife = life;
            this.tone = tone;
            this.generation = generation;
        }
    }

    static class Mist {

        double x;
        double y;
        double velocityX;
        double velocityY;
        double size;
        double life;
        double maxLife;
        double growth;

        Mist(
                double x,
                double y,
                double velocityX,
                double velocityY,
                double size,
                double life,
                double growth
        ) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.size = size;
            this.life = life;
            this.maxLife = life;
            this.growth = growth;
        }
    }

    static class Bubble {

        double x;
        double baseX;
        double y;
        double radius;
        double velocityY;
        double wobble;
        double wobbleSpeed;
        double driftX;
        double phase;
        double life;
    }

    static class Ripple {

        double x;
        double width;
        double growSpeed;
        double life;
        double maxLife;
        double delay;

        Ripple(
                double x,
                double width,
                double growSpeed,
                double life,
                double delay
        ) {
            this.x = x;
            this.width = width;
            this.growSpeed = growSpeed;
            this.life = life;
            this.maxLife = life;
            this.delay = delay;
        }
    }

    static class Foam {

        double x;
        double radius;
        double life;
        double maxLife;
        double drift;

        Foam(
                double x,
                double radius,
                double life,
                double drift
        ) {
            this.x = x;
            this.radius = radius;
            this.life = life;
            this.maxLife = life;
            this.drift = drift;
        }
    }

    static class Cavity {

        double x;
        double y;
        double radius;
        double life;
        double maxLife;
        double sinkSpeed;

        Cavity(
                double x,
                double y,
                double radius,
                double life,
                double sinkSpeed
        ) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.life = life;
            this.maxLife = life;
            this.sinkSpeed = sinkSpeed;
        }
    }
}
