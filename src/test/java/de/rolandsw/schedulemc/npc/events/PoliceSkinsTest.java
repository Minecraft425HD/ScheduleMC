package de.rolandsw.schedulemc.npc.events;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PoliceSkinsTest {

    @Test
    void validNamesAreOnlyPngFilesWithoutPaths() {
        assertThat(PoliceSkins.validName("police_swat.png")).isTrue();
        assertThat(PoliceSkins.validName("../x.png")).isFalse();
        assertThat(PoliceSkins.validName("a/b.png")).isFalse();
        assertThat(PoliceSkins.validName("skin.jpg")).isFalse();
        assertThat(PoliceSkins.validName(".png")).isFalse();
        assertThat(PoliceSkins.validName(null)).isFalse();
    }

    @Test
    void resolvePicksFirstExistingCandidateElseFallback() {
        Set<String> files = Set.of("police_officer.png");
        assertThat(PoliceSkins.resolve(files::contains, "default.png", "police_swat.png", "police_officer.png"))
            .isEqualTo("police_officer.png");
        assertThat(PoliceSkins.resolve(files::contains, "default.png", "police_swat.png")).isEqualTo("default.png");
        assertThat(PoliceSkins.resolve(Set.of("police_swat.png", "police_officer.png")::contains, "default.png",
            "police_swat.png", "police_officer.png")).isEqualTo("police_swat.png");
    }

    @Test
    void invalidConfiguredNameIsIgnored() {
        assertThat(PoliceSkins.resolve(n -> true, "default.png", "../evil.png")).isEqualTo("default.png");
    }

    @Test
    void genericSkinsMayBeReplaced() {
        assertThat(PoliceSkins.isGenericSkin("steve")).isTrue();
        assertThat(PoliceSkins.isGenericSkin("default.png")).isTrue();
        assertThat(PoliceSkins.isGenericSkin("")).isTrue();
        assertThat(PoliceSkins.isGenericSkin("my_cop.png")).isFalse();
    }
}
