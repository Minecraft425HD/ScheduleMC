package de.rolandsw.schedulemc.npc.life.behavior;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.test.MinecraftTestBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BehaviorEngineRulesTest {

    @BeforeAll
    static void initMinecraft() {
        MinecraftTestBootstrap.init();
    }

    private static CustomNPCEntity npc(NPCType type, boolean driving) {
        CustomNPCEntity npc = mock(CustomNPCEntity.class);
        when(npc.getNpcType()).thenReturn(type);
        when(npc.isDriving()).thenReturn(driving);
        when(npc.getPersistentData()).thenReturn(new CompoundTag());
        return npc;
    }

    @Test
    void policeAndDriversAreNotDrawnIntoConversationByTheEngine() {
        for (CustomNPCEntity npc : new CustomNPCEntity[]{npc(NPCType.POLICE, false), npc(NPCType.CITIZEN, true)}) {
            NPCBehaviorEngine engine = new NPCBehaviorEngine(npc);
            engine.beginInteraction(mock(Player.class), BehaviorState.CONVERSING);
            assertEquals(BehaviorState.IDLE, engine.getCurrentState());
        }
    }

    @Test
    void aResidentStandsStillWhileTalkedTo() {
        CustomNPCEntity npc = npc(NPCType.CITIZEN, false);
        when(npc.getNavigation()).thenReturn(mock(net.minecraft.world.entity.ai.navigation.PathNavigation.class));
        NPCBehaviorEngine engine = new NPCBehaviorEngine(npc);
        engine.beginInteraction(mock(Player.class), BehaviorState.TRADING);
        assertEquals(BehaviorState.TRADING, engine.getCurrentState());
    }
}
