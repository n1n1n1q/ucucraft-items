package net.ucucraft.fishing.model;

import java.util.random.RandomGenerator;

/**
 * The tension bar. Positions run from 0 (slack end, left) to 1 (reel end, right). Holding the
 * reel accelerates the hook zone toward the reel end; letting go lets it fall back. The fish
 * moves by its {@link Behaviour}. While the fish is inside the zone the catch meter fills,
 * outside it drains: full lands the fish, empty loses it.
 */
public final class TensionGame {

    public enum State { PLAYING, WON, LOST }

    /** Share of the zone's speed lost per second, so it settles instead of sliding. */
    private static final double DRAG = 2.5;
    private static final double MAX_SPEED = 0.9;

    /**
     * @param zone      hook zone width, 0..1
     * @param lift      zone acceleration while holding, bar widths per second²
     * @param gravity   zone acceleration back toward the slack end
     * @param fishSpeed fish speed in bar widths per second
     * @param jump      chance per second that the fish picks a new target
     * @param gain      meter filled per second inside the zone
     * @param loss      meter drained per second outside it
     * @param start     meter at the start
     */
    public record Params(double zone, double lift, double gravity, double fishSpeed, double jump,
                         double gain, double loss, double start) {

        /**
         * Scales the base parameters for a fish of {@code difficulty} 1..10 on a rod whose line is
         * {@code overmatch} points weaker than the fish (0 when the rod is strong enough).
         */
        public Params forFish(int difficulty, int overmatch, double reel, double zoneFactor, double lossFactor) {
            double d = Math.clamp(difficulty, 1, 10);
            int over = Math.max(0, overmatch);
            return new Params(
                    Math.clamp(zone * Math.pow(zoneFactor, over), 0.06, 0.9),
                    lift * reel,
                    gravity,
                    fishSpeed * (0.4 + d * 0.17),
                    jump * (0.4 + d * 0.2),
                    gain,
                    loss * (0.7 + d * 0.07) * (1 + over * lossFactor),
                    start);
        }
    }

    private final Params p;
    private final Behaviour behaviour;
    private final RandomGenerator random;
    private double center;
    private double velocity;
    private double fish;
    private double target;
    private double progress;
    private State state = State.PLAYING;

    public TensionGame(Params params, Behaviour behaviour, RandomGenerator random) {
        this.p = params;
        this.behaviour = behaviour;
        this.random = random;
        this.center = params.zone() / 2;
        this.fish = 0.35 + random.nextDouble() * 0.3;
        this.target = fish;
        this.progress = params.start();
    }

    public State step(double dt, boolean holding) {
        if (state != State.PLAYING) return state;
        moveZone(dt, holding);
        moveFish(dt);
        progress += (inside() ? p.gain() : -p.loss()) * dt;
        if (progress >= 1) {
            progress = 1;
            state = State.WON;
        } else if (progress <= 0) {
            progress = 0;
            state = State.LOST;
        }
        return state;
    }

    private void moveZone(double dt, boolean holding) {
        double half = p.zone() / 2;
        velocity += (holding ? p.lift() : -p.gravity()) * dt;
        velocity -= velocity * Math.min(1, DRAG * dt);
        velocity = Math.clamp(velocity, -MAX_SPEED, MAX_SPEED);
        center += velocity * dt;
        if (center < half) {
            center = half;
            velocity = -velocity * 0.25;
        } else if (center > 1 - half) {
            center = 1 - half;
            velocity = -velocity * 0.25;
        }
    }

    private void moveFish(double dt) {
        double speed = p.fishSpeed();
        double chance = p.jump() * dt;
        switch (behaviour) {
            case STEADY -> {
                if (random.nextDouble() < chance) target = fish + (random.nextDouble() - 0.5) * 0.5;
            }
            case DARTER -> {
                speed *= 2.2;
                if (random.nextDouble() < chance * 0.8) target = random.nextDouble();
            }
            case SINKER -> {
                if (random.nextDouble() < chance) target = random.nextDouble() * 0.55;
            }
            case FLOATER -> {
                if (random.nextDouble() < chance) target = 0.45 + random.nextDouble() * 0.55;
            }
            case THRASHER -> {
                speed *= 1.4;
                if (random.nextDouble() < chance * 2.0) target = fish + (random.nextDouble() - 0.5) * 0.8;
            }
        }
        target = Math.clamp(target, 0.02, 0.98);
        double diff = target - fish;
        fish += Math.signum(diff) * Math.min(Math.abs(diff), speed * dt);
    }

    public boolean inside() {
        return Math.abs(fish - center) <= p.zone() / 2;
    }

    public State state() {
        return state;
    }

    public double zoneCenter() {
        return center;
    }

    public double zoneWidth() {
        return p.zone();
    }

    public double fish() {
        return fish;
    }

    public double progress() {
        return progress;
    }
}
