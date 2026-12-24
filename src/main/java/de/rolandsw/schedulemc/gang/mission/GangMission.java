package de.rolandsw.schedulemc.gang.mission;

/**
 * Eine konkrete Auftrags-Instanz fuer eine Gang.
 *
 * Wird aus einem {@link MissionTemplate} generiert mit zufaelligen Zielwerten.
 * Tracking: Fortschritt wird via trackingKey vom MissionManager aktualisiert.
 */
public class GangMission {

    private final String missionId;
    private final MissionTemplate template;
    private final String description;
    private final int targetAmount;
    private final int xpReward;
    private final int moneyReward;
    private final long createdAt;

    /** Szenario aus dem Missionseditor, sonst null. */
    private String scenarioId;

    private volatile int currentProgress;
    private volatile boolean completed;
    private volatile boolean claimed;
    /** Distinct values already counted (for "N different products" missions). */
    private final java.util.Set<String> distinctValues = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public GangMission(String missionId, MissionTemplate template,
                       String description, int targetAmount,
                       int xpReward, int moneyReward) {
        this.missionId = missionId;
        this.template = template;
        this.description = description;
        this.targetAmount = targetAmount;
        this.xpReward = xpReward;
        this.moneyReward = moneyReward;
        this.createdAt = System.currentTimeMillis();
        this.currentProgress = 0;
        this.completed = false;
        this.claimed = false;
    }

    /**
     * Deserialisierungs-Konstruktor.
     */
    public GangMission(String missionId, MissionTemplate template,
                       String description, int targetAmount,
                       int xpReward, int moneyReward, long createdAt,
                       int currentProgress, boolean completed, boolean claimed) {
        this.missionId = missionId;
        this.template = template;
        this.description = description;
        this.targetAmount = targetAmount;
        this.xpReward = xpReward;
        this.moneyReward = moneyReward;
        this.createdAt = createdAt;
        this.currentProgress = currentProgress;
        this.completed = completed;
        this.claimed = claimed;
    }

    /**
     * Addiert Fortschritt (fuer INCREMENTAL Tracking).
     * @return true wenn die Mission durch diesen Aufruf abgeschlossen wurde
     */
    public boolean addProgress(int amount) {
        synchronized (this) {
            if (completed) return false;
            currentProgress = Math.min(currentProgress + amount, targetAmount);
            if (currentProgress >= targetAmount) {
                completed = true;
                return true;
            }
            return false;
        }
    }

    /**
     * Counts a value only once per mission (e.g. a product type for "sell N different products").
     * @return true wenn die Mission durch diesen Aufruf abgeschlossen wurde
     */
    public boolean addDistinct(String value) {
        synchronized (this) {
            if (completed || value == null || !distinctValues.add(value)) return false;
            return addProgress(1);
        }
    }

    public java.util.Set<String> getDistinctValues() { return distinctValues; }

    public String getScenarioId() { return scenarioId; }

    void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }

    /** Zwischenstand eines Szenario-Auftrags; fertig wird er erst durch {@link #setProgress}. */
    void setStepProgress(int steps) {
        synchronized (this) {
            if (!completed) currentProgress = Math.max(0, Math.min(steps, targetAmount - 1));
        }
    }

    void restoreDistinctValues(java.util.Collection<String> values) {
        if (values != null) distinctValues.addAll(values);
    }

    /**
     * Setzt den Fortschritt auf einen absoluten Wert (fuer THRESHOLD Tracking).
     * @return true wenn die Mission durch diesen Aufruf abgeschlossen wurde
     */
    public boolean setProgress(int value) {
        synchronized (this) {
            if (completed) return false;
            currentProgress = Math.min(value, targetAmount);
            if (currentProgress >= targetAmount) {
                completed = true;
                return true;
            }
            return false;
        }
    }

    /**
     * Markiert die Belohnung als abgeholt.
     * @return true wenn erfolgreich (war completed und noch nicht claimed)
     */
    public boolean claim() {
        synchronized (this) {
            if (completed && !claimed) {
                claimed = true;
                return true;
            }
            return false;
        }
    }

    public double getProgressPercent() {
        return targetAmount > 0 ? (double) currentProgress / targetAmount : 0;
    }

    public boolean isClaimable() {
        return completed && !claimed;
    }

    // Getters
    public String getMissionId() { return missionId; }
    public MissionTemplate getTemplate() { return template; }
    public MissionType getType() { return template.getType(); }
    public String getTrackingKey() { return template.getTrackingKey(); }
    public MissionTemplate.TrackingMode getTrackingMode() { return template.getTrackingMode(); }
    public String getDescription() { return description; }

    /** Description in the language of {@code player}: template-based missions are re-rendered from their template. */
    public String getLocalizedDescription(java.util.UUID player) {
        if (template != null && template.getDescriptionTemplate() != null) {
            return de.rolandsw.schedulemc.util.Tx.p(player, template.getDescriptionTemplate(), targetAmount);
        }
        return de.rolandsw.schedulemc.util.Tx.p(player, description);
    }
    public int getTargetAmount() { return targetAmount; }
    public int getXpReward() { return xpReward; }
    public int getMoneyReward() { return moneyReward; }
    public long getCreatedAt() { return createdAt; }
    public int getCurrentProgress() { return currentProgress; }
    public boolean isCompleted() { return completed; }
    public boolean isClaimed() { return claimed; }
}
