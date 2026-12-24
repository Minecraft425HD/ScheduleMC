package de.rolandsw.schedulemc.gang.mission;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every mission template must be reachable by a game event: for each INCREMENTAL tracking
 * key there has to be an event path that advances the mission.
 */
class GangMissionEventsTest {

    @TempDir Path dir;
    private GangMissionManager mm;
    private final UUID gang = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        GangMissionManager.resetInstance();
        mm = GangMissionManager.initialize(dir);
        mm.generateInitialMissions(gang);
    }

    @AfterEach
    void tearDown() {
        GangMissionManager.resetInstance();
    }

    /** Event path per tracking key (the same manager entry points the game hooks use). */
    private static final Map<String, BiConsumer<GangMissionManager, UUID>> EVENTS = Map.ofEntries(
            Map.entry("SELL", (m, g) -> m.trackProgress(g, "SELL", 1000)),
            Map.entry("SELL_VARIETY", (m, g) -> { for (int i = 0; i < 20; i++) m.trackDistinct(g, "SELL_VARIETY", "p" + i); }),
            Map.entry("PRODUCE", (m, g) -> m.trackProgress(g, "PRODUCE", 1000)),
            Map.entry("PRODUCE_QUALITY", (m, g) -> m.trackProgress(g, "PRODUCE_QUALITY", 1000)),
            Map.entry("HARVEST", (m, g) -> m.trackProgress(g, "HARVEST", 1000)),
            Map.entry("DELIVER", (m, g) -> m.trackProgress(g, "DELIVER", 1000)),
            Map.entry("EARN", (m, g) -> m.onMoneyEarned(g, 1_000_000)),
            Map.entry("TIPS", (m, g) -> m.trackProgress(g, "TIPS", 100_000)),
            Map.entry("TRADE", (m, g) -> m.trackProgress(g, "TRADE", 1000)),
            Map.entry("TRADE_VOLUME", (m, g) -> m.trackProgress(g, "TRADE_VOLUME", 1_000_000)),
            Map.entry("COLLECT", (m, g) -> m.trackProgress(g, "COLLECT", 1000)),
            Map.entry("UNLOCK_PERK", (m, g) -> m.onPerkUnlocked(g)),
            Map.entry("GANG_XP", (m, g) -> m.onGangXPAwarded(g, 100_000)),
            Map.entry("DEPOSIT", (m, g) -> m.onGangDeposit(g, 1_000_000)),
            Map.entry("PROMOTE", (m, g) -> m.onMemberPromoted(g)),
            Map.entry("RECRUIT", (m, g) -> m.onMemberRecruited(g)),
            Map.entry("COMPLETE_MISSION", (m, g) -> m.trackProgress(g, "COMPLETE_MISSION", 1000)));

    @Test
    void everyIncrementalTemplateIsReachableByAnEvent() {
        for (MissionTemplate t : MissionTemplate.values()) {
            // Szenario-Auftraege schliesst die ScenarioEngine ab, nicht ein Spielereignis
            if (t.getTrackingMode() != MissionTemplate.TrackingMode.INCREMENTAL || t.isScenario()) continue;
            var event = EVENTS.get(t.getTrackingKey());
            assertThat(event).as("event path for %s (%s)", t, t.getTrackingKey()).isNotNull();

            GangMission mission = t.generate("t_" + t.name());
            mm.getMissions(gang).add(mission);
            event.accept(mm, gang);
            assertThat(mission.isCompleted()).as("%s completes through its event", t).isTrue();
        }
    }

    @Test
    void distinctValuesCountOnlyOncePerMission() {
        GangMission m = new GangMission("v", MissionTemplate.H_SELL_VARIETY, "d", 3, 1, 1);
        mm.getMissions(gang).add(m);
        mm.trackDistinct(gang, "SELL_VARIETY", "a");
        mm.trackDistinct(gang, "SELL_VARIETY", "a");
        mm.trackDistinct(gang, "SELL_VARIETY", "b");
        assertThat(m.getCurrentProgress()).isEqualTo(2);
        mm.trackDistinct(gang, "SELL_VARIETY", "c");
        assertThat(m.isCompleted()).isTrue();
    }

    @Test
    void distinctValuesSurviveSaveAndLoad() {
        GangMission m = new GangMission("persist_v", MissionTemplate.H_SELL_VARIETY, "d", 4, 1, 1);
        mm.getMissions(gang).add(m);
        mm.trackDistinct(gang, "SELL_VARIETY", "a");
        mm.trackDistinct(gang, "SELL_VARIETY", "b");
        mm.save();
        GangMissionManager.resetInstance();

        GangMissionManager reloaded = GangMissionManager.initialize(dir);
        GangMission back = reloaded.getMissions(gang).stream()
                .filter(x -> x.getMissionId().equals("persist_v")).findFirst().orElseThrow();
        assertThat(back.getCurrentProgress()).isEqualTo(2);
        reloaded.trackDistinct(gang, "SELL_VARIETY", "a"); // already counted
        assertThat(back.getCurrentProgress()).isEqualTo(2);
        reloaded.trackDistinct(gang, "SELL_VARIETY", "c");
        assertThat(back.getCurrentProgress()).isEqualTo(3);
    }

    @Test
    void moneyEarnedFeedsWeeklyStatsAndWeeklyResetClearsThem() {
        mm.onMoneyEarned(gang, 700);
        mm.onGangXPAwarded(gang, 40);
        assertThat(mm.getWeeklyStats(gang).moneyEarned).isEqualTo(700);
        assertThat(mm.getWeeklyStats(gang).xpGained).isEqualTo(40);

        mm.resetWeeklyStats(gang);
        assertThat(mm.getWeeklyStats(gang).moneyEarned).isZero();
        assertThat(mm.getWeeklyStats(gang).xpGained).isZero();
    }

    @Test
    void nonPositiveMoneyIsIgnored() {
        mm.onMoneyEarned(gang, 0);
        mm.onMoneyEarned(gang, -50);
        assertThat(mm.getWeeklyStats(gang).moneyEarned).isZero();
    }
}
