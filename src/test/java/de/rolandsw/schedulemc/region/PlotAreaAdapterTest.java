package de.rolandsw.schedulemc.region;

import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.npc.crime.prison.PrisonCell;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlotAreaAdapterTest {

    @Test
    @DisplayName("Prison cells should stay prison cells after saving and loading")
    void shouldKeepPrisonCells() {
        List<PlotArea> areas = List.of(
            new PrisonCell("cell_1", 1, "plot_1", BlockPos.ZERO, new BlockPos(2, 2, 2), 3),
            new PlotArea("apt_1", "Flat", "plot_1", BlockPos.ZERO, new BlockPos(1, 1, 1), 5));
        TypeToken<List<PlotArea>> type = new TypeToken<>() { };

        List<PlotArea> loaded = GsonHelper.get().fromJson(GsonHelper.get().toJson(areas, type.getType()), type.getType());

        assertThat(loaded.get(0)).isInstanceOfSatisfying(PrisonCell.class, cell -> {
            assertThat(cell.getCellNumber()).isEqualTo(1);
            assertThat(cell.getSecurityLevel()).isEqualTo(3);
        });
        assertThat(loaded.get(1)).isExactlyInstanceOf(PlotArea.class);
    }
}
