package dev.matswuuu.simulator.alien.starexpedition.tower;

/**
 * The score arithmetic for losing the tower.
 *
 * <p>Kept apart from {@link TowerService} so it carries no Bukkit, Wada or arena state: this is
 * the one part of the tower feature that can be reasoned about, and tested, without a running
 * server.
 */
public final class TowerRewards {

    private TowerRewards() {
    }

    /**
     * The score a player is left with once the tower has fallen.
     *
     * <p>A percentage rather than a fraction, because the rule the players are told is "the tower
     * fell, you keep N% of your points" and {@code 50} is unambiguous where {@code 0.5} would not
     * be. Rounds half up, and clamps to {@code [0, points]}: the lower bound so a rounding
     * artefact can never hand out a negative score, the upper so a percent above 100 — which
     * validation rejects but a hand-built config could still carry — can never award more than the
     * player had.
     *
     * @param points            the score the player held when the tower fell
     * @param lostPointsPercent the percentage of that score to keep, 0 to 100
     * @return the score to keep
     */
    public static int keptPoints(int points, int lostPointsPercent) {
        long kept = Math.round(points * (double) lostPointsPercent / 100.0D);
        return (int) Math.max(0L, Math.min(points, kept));
    }
}
