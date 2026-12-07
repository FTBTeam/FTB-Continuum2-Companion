package dev.ftb.mods.ftbcontinuum2companion.timevault;

public enum TimeVaultTier {
    MK1(1, 9, false),
    MK2(2, 18, false),
    MK3(3, 5, true),
    MK4(4, 9, true),
    MK5(5, 27, true),
    MK6(6, 54, true),
    MK7(7, 108, true);

    private final int number;
    private final int capacity;
    private final boolean automation;

    TimeVaultTier(int number, int capacity, boolean automation) {
        this.number = number;
        this.capacity = capacity;
        this.automation = automation;
    }

    public int number() {
        return number;
    }

    public int capacity() {
        return capacity;
    }

    public boolean allowsAutomation() {
        return automation;
    }

    public String path() {
        return "time_vault_" + number;
    }

    public static TimeVaultTier byNumber(int number) {
        TimeVaultTier[] tiers = values();
        return tiers[Math.max(1, Math.min(number, tiers.length)) - 1];
    }
}
