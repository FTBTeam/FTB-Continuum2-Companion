package dev.ftb.mods.ftbcontinuum2companion.drone.machine;

public final class ProgressScale {
    private ProgressScale() {}

    public static long next(long used, long added, long recipeEnergy, double speed, double[] carry) {
        if (speed == 1.0 || added <= 0) {
            carry[0] = 0.0;
            return used + added;
        }
        double exact = added * speed + carry[0];
        long whole = (long) Math.floor(exact);
        carry[0] = exact - whole;
        long next = Math.min(recipeEnergy, used + whole);
        return next <= 0 ? 1 : next;
    }
}
