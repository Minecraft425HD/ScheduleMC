package de.rolandsw.schedulemc.npc.crime;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.rolandsw.schedulemc.npc.crime.evidence.Evidence;
import de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Command: /crimerecord <player>
 *
 * Zeigt die Crime-Historie und Beweise fuer einen Spieler.
 * Nur fuer Polizei-Beamte (OP Level 2) verfuegbar.
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class CrimeRecordCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("crimerecord")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(CrimeRecordCommand::showCrimeRecord)
                    .then(Commands.literal("evidence")
                        .executes(CrimeRecordCommand::showEvidence)
                    )
                    .then(Commands.literal("clear")
                        .executes(CrimeRecordCommand::clearRecord)
                    )
                )
        );
    }

    private static int showCrimeRecord(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        CommandSourceStack source = context.getSource();

        List<CrimeRecord> records = CrimeManager.getCrimeHistory(target.getUUID());
        int wantedLevel = CrimeManager.getWantedLevel(target.getUUID());

        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.header", target.getName().getString()),
            false);
        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.wanted_level", "\u2B50".repeat(wantedLevel), wantedLevel),
            false);
        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.total", records.size()),
            false);
        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.open", CrimeManager.getUnservedCrimeCount(target.getUUID())),
            false);

        if (records.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.crimerecord.none"), false);
        } else {
            // Letzte 10 Verbrechen anzeigen
            int start = Math.max(0, records.size() - 10);
            source.sendSuccess(() -> Component.translatable("command.crimerecord.latest"), false);
            for (int i = start; i < records.size(); i++) {
                CrimeRecord record = records.get(i);
                source.sendSuccess(record::getFormattedComponent, false);
            }
        }

        return 1;
    }

    private static int showEvidence(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        CommandSourceStack source = context.getSource();

        EvidenceManager evidenceManager = EvidenceManager.getInstance();
        if (evidenceManager == null) {
            source.sendFailure(Component.translatable("command.crimerecord.evidence_unavailable"));
            return 0;
        }

        List<Evidence> evidenceList = evidenceManager.getEvidence(target.getUUID());
        float strength = evidenceManager.calculateEvidenceStrength(target.getUUID());
        float multiplier = evidenceManager.calculateSentenceMultiplier(target.getUUID());

        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.evidence_header", target.getName().getString()),
            false);
        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.evidence_strength", String.format("%.0f%%", strength * 100)),
            false);
        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.sentence_multiplier", String.format("%.1fx", multiplier)),
            false);
        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.evidence_count", evidenceList.size()),
            false);

        for (Evidence evidence : evidenceList) {
            source.sendSuccess(() ->
                Component.translatable("command.crimerecord.evidence_entry",
                    evidence.getType().name(),
                    evidence.getDescription(),
                    String.format("%.0f%%", evidence.getReliability() * 100)),
                false);
        }

        return 1;
    }

    private static int clearRecord(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        CommandSourceStack source = context.getSource();

        CrimeManager.clearWantedLevel(target.getUUID());

        EvidenceManager evidenceManager = EvidenceManager.getInstance();
        if (evidenceManager != null) {
            evidenceManager.clearEvidence(target.getUUID());
        }

        source.sendSuccess(() ->
            Component.translatable("command.crimerecord.cleared", target.getName().getString()),
            false);

        return 1;
    }
}
