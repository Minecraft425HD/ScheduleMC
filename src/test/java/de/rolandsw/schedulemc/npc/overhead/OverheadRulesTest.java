package de.rolandsw.schedulemc.npc.overhead;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OverheadRulesTest {

    private static OverheadRules.Entry entry(String key, boolean status, long start, long end) {
        return new OverheadRules.Entry(key, List.of(), 0, status, start, end);
    }

    @Test
    void speechDurationGrowsWithLengthButIsClamped() {
        assertThat(OverheadRules.speechTicks(0)).isEqualTo(OverheadRules.MIN_TICKS);
        assertThat(OverheadRules.speechTicks(20)).isEqualTo(80);
        assertThat(OverheadRules.speechTicks(10_000)).isEqualTo(OverheadRules.MAX_TICKS);
    }

    @Test
    void alphaFadesInAndOutAndIsZeroOutsideTheWindow() {
        assertThat(OverheadRules.alpha(5, 10, 100)).isZero();
        assertThat(OverheadRules.alpha(100, 10, 100)).isZero();
        assertThat(OverheadRules.alpha(10, 10, 100)).isLessThan(0.5f);
        assertThat(OverheadRules.alpha(50, 10, 100)).isEqualTo(1f);
        assertThat(OverheadRules.alpha(99, 10, 100)).isLessThan(0.5f);
    }

    @Test
    void sameKeyRefreshesInsteadOfStacking() {
        var s = new OverheadRules.Stack();
        s.add(entry("a", true, 0, 50), 0);
        s.add(entry("a", true, 40, 90), 40);
        assertThat(s.active(45)).hasSize(1);
        assertThat(s.active(45).get(0).endTick()).isEqualTo(90);
    }

    @Test
    void statusWithChangingArgsReplacesTheOldOne() {
        var s = new OverheadRules.Stack();
        s.add(new OverheadRules.Entry("arrest", List.of("3"), 0, true, 0, 50), 0);
        s.add(new OverheadRules.Entry("arrest", List.of("2"), 0, true, 20, 70), 20);
        assertThat(s.active(25)).hasSize(1);
        assertThat(s.active(25).get(0).args()).containsExactly("2");
        // Sprechblasen mit anderem Text stapeln sich dagegen
        s.add(new OverheadRules.Entry("say", List.of("a"), 0, false, 20, 70), 20);
        s.add(new OverheadRules.Entry("say", List.of("b"), 0, false, 20, 70), 20);
        assertThat(s.active(25)).hasSize(3);
    }

    @Test
    void expiredEntriesDisappear() {
        var s = new OverheadRules.Stack();
        s.add(entry("a", false, 0, 50), 0);
        assertThat(s.isEmpty(49)).isFalse();
        assertThat(s.isEmpty(50)).isTrue();
    }

    @Test
    void stackIsCappedAndKeepsStatusOverSpeech() {
        var s = new OverheadRules.Stack();
        s.add(entry("status", true, 0, 500), 0);
        s.add(entry("s1", false, 0, 500), 0);
        s.add(entry("s2", false, 0, 500), 0);
        s.add(entry("s3", false, 0, 500), 0);
        List<OverheadRules.Entry> active = s.active(1);
        assertThat(active).hasSize(OverheadRules.MAX_STACK);
        assertThat(active.get(0).key()).isEqualTo("status");   // Status unten
        assertThat(active).extracting(OverheadRules.Entry::key).doesNotContain("s1"); // aelteste Blase geopfert
    }

    @Test
    void removeDropsEntryByKey() {
        var s = new OverheadRules.Stack();
        s.add(entry("a", true, 0, 500), 0);
        s.remove("a");
        assertThat(s.isEmpty(1)).isTrue();
    }

    @Test
    void statusIsResentOnlyOnChangeOrBeforeExpiry() {
        assertThat(OverheadRules.shouldResend(1, 100, 110, 1)).isFalse();
        assertThat(OverheadRules.shouldResend(1, 100, 110, 2)).isTrue();
        assertThat(OverheadRules.shouldResend(1, 100, 100 + OverheadRules.STATUS_REFRESH_TICKS, 1)).isTrue();
        assertThat(OverheadRules.STATUS_REFRESH_TICKS).isLessThan(50); // vor Ablauf der Anzeige (50 Ticks)
    }

    @Test
    void rateLimitAllowsBurstsUpToTheCapPerWindow() {
        var limit = new OverheadRules.RateLimit(3, 20);
        assertThat(limit.tryAcquire(0)).isTrue();
        assertThat(limit.tryAcquire(1)).isTrue();
        assertThat(limit.tryAcquire(2)).isTrue();
        assertThat(limit.tryAcquire(3)).isFalse();
        assertThat(limit.tryAcquire(19)).isFalse();
        assertThat(limit.tryAcquire(20)).isTrue(); // neues Fenster
    }
}
