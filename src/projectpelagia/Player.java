package projectpelagia;

import java.util.Set;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;

public class Player {

    public double x = 145;
    public double y = 236;

    public final double width = 26;
    public final double height = 46;

    double velocityX;
    double velocityY;

    public double oxygen = 100;
    public final double maximumOxygen = 100;

    public boolean underwater;
    public boolean headUnderwater;
    boolean onGround = true;
    boolean climbing;

    final double platformLeft;
    final double platformRight;
    final double platformTop;

    final double ladderLeft;
    final double ladderRight;
    final StarterBase starterBase;

    public Player(
            double platformLeft,
            double platformRight,
            double platformTop,
            double ladderLeft,
            double ladderRight,
            StarterBase starterBase
    ) {
        this.platformLeft = platformLeft;
        this.platformRight = platformRight;
        this.platformTop = platformTop;
        this.ladderLeft = ladderLeft;
        this.ladderRight = ladderRight;
        this.starterBase = starterBase;

        y = platformTop - height;
    }

    public void tryJump() {
        if (onGround && !underwater) {
            velocityY = -390;
            onGround = false;
        }
    }

    public void update(
            double deltaSeconds,
            Set<KeyCode> keys,
            WaterEffects water,
            Terrain terrain,
            double worldWidth,
            double worldHeight
    ) {

        double previousY = y;
        double previousBottom = y + height;

        boolean nearLadder
                = x + width > ladderLeft
                && x < ladderRight
                && y + height > platformTop
                && y < water.surfaceHeightAt(x + width / 2) + 70;

        if (nearLadder
                && (keys.contains(KeyCode.W)
                || keys.contains(KeyCode.UP))) {

            climbing = true;
            underwater = false;
            velocityY = -145;
            velocityX *= 0.75;

            double ladderCenter
                    = (ladderLeft + ladderRight) / 2;

            x += (ladderCenter - (x + width / 2))
                    * Math.min(1, deltaSeconds * 8);

            y += velocityY * deltaSeconds;

            if (y + height <= platformTop + 3) {
                y = platformTop - height;
                velocityY = 0;
                climbing = false;
                onGround = true;
            }

            oxygen = Math.min(
                    maximumOxygen,
                    oxygen + 24 * deltaSeconds
            );

            return;
        }

        climbing = false;

        double centerX = x + width / 2;
        double surface = water.surfaceHeightAt(centerX);

        boolean currentlyUnderwater;

        if (underwater) {
            currentlyUnderwater
                    = y + height >= surface - 6;
        } else {
            currentlyUnderwater
                    = y + height * 0.55 >= surface;
        }

        if (!underwater && currentlyUnderwater) {
            double impactSpeed = Math.max(0, velocityY);

            water.createPlayerSplash(
                    centerX,
                    surface,
                    impactSpeed,
                    75,
                    width * 0.7
            );

            velocityY *= 0.48;
        }

        if (underwater && !currentlyUnderwater) {
            water.createExitSplash(
                    centerX,
                    surface,
                    Math.abs(velocityY),
                    width * 0.6
            );
        }

        underwater = currentlyUnderwater;

        headUnderwater
                = y + height * 0.20 >= surface;

        if (underwater) {
            updateSwimming(
                    deltaSeconds,
                    keys,
                    water,
                    terrain,
                    worldWidth,
                    worldHeight
            );

            if (headUnderwater) {
                oxygen = Math.max(
                        0,
                        oxygen - 4.5 * deltaSeconds
                );
            } else {
                oxygen = Math.min(
                        maximumOxygen,
                        oxygen + 22 * deltaSeconds
                );
            }

        } else {
            updateWalking(
                    deltaSeconds,
                    keys,
                    previousY,
                    previousBottom,
                    worldWidth
            );

            oxygen = Math.min(
                    maximumOxygen,
                    oxygen + 22 * deltaSeconds
            );
        }

        if (oxygen <= 0) {
            resetToPlatform();
        }
    }

    void updateWalking(
            double deltaSeconds,
            Set<KeyCode> keys,
            double previousY,
            double previousBottom,
            double worldWidth
    ) {

        double direction = 0;

        if (keys.contains(KeyCode.A)
                || keys.contains(KeyCode.LEFT)) {
            direction--;
        }

        if (keys.contains(KeyCode.D)
                || keys.contains(KeyCode.RIGHT)) {
            direction++;
        }

        velocityX
                += direction * 900 * deltaSeconds;

        if (direction == 0) {
            velocityX
                    *= Math.pow(0.002, deltaSeconds);
        }

        velocityX = clamp(velocityX, -230, 230);
        velocityY += 980 * deltaSeconds;

        double nextX = x + velocityX * deltaSeconds;

        if (!starterBase.blocksPlayer(
                nextX,
                y,
                width,
                height
        )) {
            x = nextX;
        } else {
            velocityX = 0;
        }

        y += velocityY * deltaSeconds;

        boolean overlapsPlatform
                = x + width > platformLeft
                && x < platformRight;

        boolean crossedPlatformTop
                = previousBottom <= platformTop
                && y + height >= platformTop;

        if (velocityY >= 0
                && overlapsPlatform
                && crossedPlatformTop) {

            y = platformTop - height;
            velocityY = 0;
            onGround = true;
        } else {
            onGround = false;
        }

        x = clamp(x, 0, worldWidth - width);
    }

    void updateSwimming(
            double deltaSeconds,
            Set<KeyCode> keys,
            WaterEffects water,
            Terrain terrain,
            double worldWidth,
            double worldHeight
    ) {

        double directionX = 0;
        double directionY = 0;

        if (keys.contains(KeyCode.A)
                || keys.contains(KeyCode.LEFT)) {
            directionX--;
        }

        if (keys.contains(KeyCode.D)
                || keys.contains(KeyCode.RIGHT)) {
            directionX++;
        }

        if (keys.contains(KeyCode.W)
                || keys.contains(KeyCode.UP)) {
            directionY--;
        }

        boolean swimmingUpFast
                = keys.contains(KeyCode.SPACE);

        if (swimmingUpFast) {
            directionY--;
        }

        if (keys.contains(KeyCode.S)
                || keys.contains(KeyCode.DOWN)) {
            directionY++;
        }

        if (directionX != 0 || directionY != 0) {
            double length = Math.sqrt(
                    directionX * directionX
                    + directionY * directionY
            );

            directionX /= length;
            directionY /= length;
        }

        double swimmingAcceleration
                = swimmingUpFast ? 540 : 360;

        velocityX
                += directionX
                * swimmingAcceleration
                * deltaSeconds;

        velocityY
                += directionY
                * swimmingAcceleration
                * deltaSeconds;

        velocityY += 25 * deltaSeconds;

        double drag = Math.pow(0.045, deltaSeconds);
        velocityX *= drag;
        velocityY *= drag;

        double speed = Math.sqrt(
                velocityX * velocityX
                + velocityY * velocityY
        );

        double maximumSpeed = 185;

        if (speed > maximumSpeed) {
            velocityX
                    = velocityX / speed * maximumSpeed;

            velocityY
                    = velocityY / speed * maximumSpeed;
        }

        double nextSwimX
                = x + velocityX * deltaSeconds;

        double caveCeilingAtNextX
                = terrain.ceilingHeightAt(
                        nextSwimX + width / 2
                );

        if (caveCeilingAtNextX
                != Double.NEGATIVE_INFINITY
                && y < caveCeilingAtNextX) {
            velocityX = 0;
        } else {
            x = nextSwimX;
        }

        y += velocityY * deltaSeconds;

        x = clamp(x, 0, worldWidth - width);

        double currentSurface
                = water.surfaceHeightAt(
                        x + width / 2
                );

        boolean besideLadder
                = x + width > ladderLeft
                && x < ladderRight;

        double surfaceSwimmingY
                = currentSurface - height * 0.55;

        if (!besideLadder
                && y < surfaceSwimmingY) {

            y = surfaceSwimmingY;

            if (velocityY < 0) {
                velocityY = 0;
            }
        }

        double floorY = terrain.floorHeightAt(
                x + width / 2,
                worldWidth,
                worldHeight
        );

        if (y + height > floorY) {
            y = floorY - height;

            if (velocityY > 0) {
                velocityY = 0;
            }
        }

        double ceilingY = terrain.ceilingHeightAt(
                x + width / 2
        );

        if (ceilingY != Double.NEGATIVE_INFINITY
                && y < ceilingY) {
            y = ceilingY;

            if (velocityY < 0) {
                velocityY = 0;
            }
        }
    }

    public void resetToPlatform() {
        x = 145;
        y = platformTop - height;
        velocityX = 0;
        velocityY = 0;
        oxygen = maximumOxygen;
        underwater = false;
        headUnderwater = false;
        onGround = true;
    }

    public void draw(GraphicsContext gc) {

        gc.setFill(
                underwater
                        ? Color.web("#f28f6b")
                        : Color.web("#ffad7a")
        );

        gc.fillRoundRect(
                x,
                y,
                width,
                height,
                12,
                12
        );

        gc.setStroke(Color.web("#5b2a22"));
        gc.setLineWidth(2);
        gc.strokeRoundRect(
                x,
                y,
                width,
                height,
                12,
                12
        );

        gc.setFill(Color.web("#d9fbff"));
        gc.fillOval(
                x + width * 0.19,
                y + height * 0.16,
                width * 0.62,
                height * 0.30
        );

        gc.setStroke(Color.web("#246078"));
        gc.setLineWidth(2);
        gc.strokeOval(
                x + width * 0.19,
                y + height * 0.16,
                width * 0.62,
                height * 0.30
        );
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
}