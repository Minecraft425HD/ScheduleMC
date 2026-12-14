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
}
