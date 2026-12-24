package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.items.ModItems;
import de.rolandsw.schedulemc.items.PlotSelectionTool;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.region.PlotType;
import de.rolandsw.schedulemc.commands.CommandExecutor;
import de.rolandsw.schedulemc.util.InputValidation;
import de.rolandsw.schedulemc.util.RateLimiter;
import de.rolandsw.schedulemc.warehouse.WarehouseBlockEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * ScheduleMC 3.0 Commands - Vollständig implementiert
 * Refactored mit CommandExecutor
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class PlotCommand {

    // RATE LIMITING: DoS Protection
    private static final RateLimiter plotCreateLimiter = new RateLimiter("plot_create", 5, 1000L); // 5 per second
    private static final RateLimiter plotDeleteLimiter = new RateLimiter("plot_delete", 3, 1000L); // 3 per second

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("plot")

                // ✅ /plot wand - ENTFERNT (wird nicht mehr benötigt)

                // /plot create <type> <name> [price]
                .then(Commands.literal("create")
                        .requires(source -> source.hasPermission(2))

                        // /plot create residential <name> <price>
                        .then(Commands.literal("residential")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                .executes(ctx -> createPlotWithType(ctx, PlotType.RESIDENTIAL)))))

                        // /plot create commercial <name> <price>
                        .then(Commands.literal("commercial")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                .executes(ctx -> createPlotWithType(ctx, PlotType.COMMERCIAL)))))

                        // /plot create industrial <name> <price>
                        .then(Commands.literal("industrial")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                .executes(ctx -> createPlotWithType(ctx, PlotType.INDUSTRIAL)))))

                        // /plot create shop <name>
                        .then(Commands.literal("shop")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> createPlotWithType(ctx, PlotType.SHOP))))

                        // /plot create public <name>
                        .then(Commands.literal("public")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> createPlotWithType(ctx, PlotType.PUBLIC))))

                        // /plot create government <name>
                        .then(Commands.literal("government")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> createPlotWithType(ctx, PlotType.GOVERNMENT))))

                        // /plot create prison <name>
                        .then(Commands.literal("prison")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> createPlotWithType(ctx, PlotType.PRISON))))

                        // /plot create towing_yard <name> <price>
                        .then(Commands.literal("towing_yard")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                .executes(ctx -> createPlotWithType(ctx, PlotType.TOWING_YARD))))))
                
                // /plot setowner <player>
                .then(Commands.literal("setowner")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(PlotCommand::setPlotOwner)))

                // ✅ /plot buy - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot list - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot info - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot name - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot description - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot trust - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot untrust - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot trustlist - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot sell - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot unsell - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot transfer - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot abandon - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot rent - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot rentcancel - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot rentplot - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot rentextend - ENTFERNT (ersetzt durch Settings App UI)
                // ✅ /plot rate - ENTFERNT (ersetzt durch PlotInfoScreen Rating-Buttons)
                // ✅ /plot topplots - ENTFERNT (ersetzt durch PlotInfoScreen Rating-Anzeige)

                // /plot remove
                .then(Commands.literal("remove")
                        .requires(source -> source.hasPermission(2))
                        .executes(PlotCommand::removePlot))

                // /plot reindex (Admin-Debug-Befehl)
                .then(Commands.literal("reindex")
                        .requires(source -> source.hasPermission(2))
                        .executes(PlotCommand::reindexPlots))

                // /plot debug (Admin-Debug-Befehl)
                .then(Commands.literal("debug")
                        .requires(source -> source.hasPermission(2))
                        .executes(PlotCommand::debugPosition))

                // /plot apartment - Apartment-Verwaltung
                .then(Commands.literal("apartment")

                        // /plot apartment wand
                        .then(Commands.literal("wand")
                                .executes(PlotCommand::apartmentWand))

                        // /plot apartment create <name> <miete>
                        .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("monthlyRent", DoubleArgumentType.doubleArg(0))
                                                .executes(PlotCommand::createApartment))))

                        // /plot apartment delete <id>
                        .then(Commands.literal("delete")
                                .then(Commands.argument("apartmentId", StringArgumentType.string())
                                        .executes(PlotCommand::deleteApartment)))

                        // /plot apartment list
                        .then(Commands.literal("list")
                                .executes(PlotCommand::listApartments))

                        // /plot apartment info <id>
                        .then(Commands.literal("info")
                                .then(Commands.argument("apartmentId", StringArgumentType.string())
                                        .executes(PlotCommand::apartmentInfo)))

                        // /plot apartment rent <id> [tage]
                        .then(Commands.literal("rent")
                                .then(Commands.argument("apartmentId", StringArgumentType.string())
                                        .executes(PlotCommand::rentApartment)
                                        .then(Commands.argument("days", IntegerArgumentType.integer(1))
                                                .executes(PlotCommand::rentApartmentDays))))

                        // /plot apartment leave
                        .then(Commands.literal("leave")
                                .executes(PlotCommand::leaveApartment))

                        // /plot apartment setrent <id> <miete>
                        .then(Commands.literal("setrent")
                                .then(Commands.argument("apartmentId", StringArgumentType.string())
                                        .then(Commands.argument("monthlyRent", DoubleArgumentType.doubleArg(0))
                                                .executes(PlotCommand::setApartmentRent))))

                        // /plot apartment evict <id>
                        .then(Commands.literal("evict")
                                .then(Commands.argument("apartmentId", StringArgumentType.string())
                                        .executes(PlotCommand::evictTenant)))
                )

                // /plot settype <type>
                .then(Commands.literal("settype")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("type", StringArgumentType.string())
                                .executes(PlotCommand::setPlotType)))

                // /plot warehouse set
                .then(Commands.literal("warehouse")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set")
                                .executes(PlotCommand::setWarehouseLocation))
                        .then(Commands.literal("clear")
                                .executes(PlotCommand::clearWarehouseLocation))
                        .then(Commands.literal("info")
                                .executes(PlotCommand::warehouseInfo)))

                // /plot rental offer <pricePerDay> | rent <days> | extend <days> | cancel | list | income
                .then(Commands.literal("rental")
                        .then(Commands.literal("offer")
                                .then(Commands.argument("pricePerDay", DoubleArgumentType.doubleArg(0.01))
                                        .executes(PlotCommand::setForRent)))
                        .then(Commands.literal("rent")
                                .then(Commands.argument("days", IntegerArgumentType.integer(1, 365))
                                        .executes(ctx -> rentalAction(ctx, false))))
                        .then(Commands.literal("extend")
                                .then(Commands.argument("days", IntegerArgumentType.integer(1, 365))
                                        .executes(ctx -> rentalAction(ctx, true))))
                        .then(Commands.literal("cancel").executes(PlotCommand::rentalCancel))
                        .then(Commands.literal("list").executes(PlotCommand::rentalList))
                        .then(Commands.literal("income").executes(PlotCommand::rentalIncome)))

                // /plot setpurchasable <true|false>
                .then(Commands.literal("setpurchasable")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("purchasable", BoolArgumentType.bool())
                                .executes(PlotCommand::setPlotPurchasable)))
        );
    }

    /**
     * Erstellt einen Plot mit spezifischem Typ
     */
    private static int createPlotWithType(CommandContext<CommandSourceStack> ctx, PlotType type) {
        return CommandExecutor.executePlayerCommand(ctx, Component.translatable("command.plot.create.error").getString(),
            player -> {
                // RATE LIMITING: DoS Protection für Plot-Erstellung
                if (!plotCreateLimiter.allowOperation(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        Component.translatable("error.rate_limit.plot_create").getString()
                    );
                    return;
                }

                String name = StringArgumentType.getString(ctx, "name");

                // ✅ INPUT VALIDATION: Name validieren
                InputValidation.ValidationResult nameValidation = InputValidation.validateName(name);
                if (nameValidation.isFailure()) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        Component.translatable("command.plot.invalid_name", nameValidation.getErrorMessage()).getString()
                    );
                    return;
                }

                // Preis nur für kaufbare Typen erforderlich
                double price = 0.0;
                if (type.canBePurchased()) {
                    try {
                        price = DoubleArgumentType.getDouble(ctx, "price");

                        // ✅ INPUT VALIDATION: Preis validieren
                        InputValidation.ValidationResult priceValidation = InputValidation.validatePrice(price);
                        if (priceValidation.isFailure()) {
                            CommandExecutor.sendFailure(ctx.getSource(),
                                Component.translatable("command.plot.invalid_price", priceValidation.getErrorMessage()).getString()
                            );
                            return;
                        }
                    } catch (IllegalArgumentException e) {
                        CommandExecutor.sendFailure(ctx.getSource(),
                            Component.translatable("command.plot.create.price_required").getString()
                        );
                        return;
                    }
                }

                BlockPos pos1 = PlotSelectionTool.getPosition1(player.getUUID());
                BlockPos pos2 = PlotSelectionTool.getPosition2(player.getUUID());

                if (pos1 == null || pos2 == null) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        Component.translatable("command.plot.no_selection").getString()
                    );
                    return;
                }

                // Erstelle Plot mit Namen und Typ
                PlotRegion plot = PlotManager.createPlot(pos1, pos2, name, type, price);
                PlotSelectionTool.clearSelection(player.getUUID());

                // Erfolgs-Nachricht basierend auf Typ
                Component priceInfo = type.canBePurchased() ?
                    Component.translatable("command.plot.create.price_label", de.rolandsw.schedulemc.util.MoneyText.number(price, 2)) :
                    Component.translatable("command.plot.create.government_owned");

                String plotDisplayName = plot.getPlotName().isEmpty() ? plot.getPlotId() : plot.getPlotName();
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.create.success",
                    plotDisplayName, plot.getPlotId(), type.getDisplayName()).append("\n").append(priceInfo).append("\n")
                    .append(Component.translatable("command.plot.create.size", plot.getVolume())),
                    true);
            });
    }

    private static int setPlotOwner(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.setowner.error",
            player -> {
                ServerPlayer newOwner = EntityArgument.getPlayer(ctx, "player");
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                de.rolandsw.schedulemc.utility.PlotUtilityManager.settleOnOwnerChange(plot.getPlotId(), plot.getOwnerUUIDAsUUID());
                plot.setOwner(newOwner.getUUID(), newOwner.getName().getString());
                PlotManager.markDirty();

                String plotName = plot.getPlotName();
                if (plotName == null || plotName.isEmpty()) {
                    plotName = Component.translatable("plot.unnamed").getString();
                }
                final String finalPlotName = plotName;
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.setowner.success",
                    finalPlotName, newOwner.getName().getString()
                ), true);
            });
    }
    
    private static int plotInfo(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.info.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                String ownerName = plot.hasOwner() && plot.getOwnerName() != null ? plot.getOwnerName() : Component.translatable("plot.no_owner").getString();
                Component ownerInfo = plot.hasOwner() ?
                    Component.translatable("command.plot.info.owner", ownerName) :
                    Component.translatable("command.plot.info.for_sale");

                Component priceInfo = plot.hasOwner() ?
                    (plot.isForSale() ? Component.translatable("command.plot.info.sale_price", de.rolandsw.schedulemc.util.MoneyText.number(plot.getSalePrice(), 2)) : Component.literal("")) :
                    Component.translatable("command.plot.info.price", de.rolandsw.schedulemc.util.MoneyText.number(plot.getPrice(), 2));

                Component ratingInfo = plot.getRatingCount() > 0 ?
                    Component.translatable("command.plot.info.rating", plot.getRatingStars(), plot.getRatingCount()) : Component.literal("");

                Component description = plot.getDescription() != null && !plot.getDescription().isEmpty() ?
                    Component.literal("\n").append(Component.translatable("command.plot.info.description", plot.getDescription())) : Component.literal("");

                String plotName = plot.getPlotName();
                if (plotName == null || plotName.isEmpty()) {
                    plotName = Component.translatable("plot.unnamed").getString();
                }
                final String finalPlotName = plotName;

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.info.header")
                    .append("\n").append(Component.translatable("command.plot.info.name", finalPlotName))
                    .append("\n").append(Component.translatable("command.plot.info.id", plot.getPlotId()))
                    .append("\n").append(ownerInfo)
                    .append("\n").append(priceInfo)
                    .append("\n").append(ratingInfo)
                    .append(description)
                    .append("\n").append(Component.translatable("command.plot.info.size", plot.getVolume()))
                , false);
            });
    }

    private static int setPlotName(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.name.error",
            player -> {
                String name = StringArgumentType.getString(ctx, "name");
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                if (!plot.isOwnedBy(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                if (InputValidation.validateName(name).isFailure()) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.invalid_name",
                        InputValidation.validateName(name).getErrorMessage()).getString());
                    return;
                }

                plot.setPlotName(name);
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.name.success", name), false);
            });
    }

    private static int trustPlayer(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.trust.error",
            player -> {
                ServerPlayer trustPlayer = EntityArgument.getPlayer(ctx, "player");
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                if (!plot.isOwnedBy(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                if (plot.isTrusted(trustPlayer.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.trust.already_trusted").getString());
                    return;
                }

                plot.addTrustedPlayer(trustPlayer.getUUID());
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.trust.success",
                    trustPlayer.getName().getString()
                ), false);
            });
    }

    private static int untrustPlayer(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.untrust.error",
            player -> {
                ServerPlayer untrustPlayer = EntityArgument.getPlayer(ctx, "player");
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                if (!plot.isOwnedBy(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                if (!plot.isTrusted(untrustPlayer.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.untrust.not_trusted").getString());
                    return;
                }

                plot.removeTrustedPlayer(untrustPlayer.getUUID());
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.untrust.success",
                    untrustPlayer.getName().getString()
                ), false);
            });
    }

    private static int setForRent(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.rent.error",
            player -> {
                double pricePerDay = DoubleArgumentType.getDouble(ctx, "pricePerDay");
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                if (!plot.isOwnedBy(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                double minRent = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.MIN_RENT_PRICE.get();
                if (pricePerDay < minRent) {
                    CommandExecutor.sendFailure(ctx.getSource(), de.rolandsw.schedulemc.util.Tx.c(
                        "The daily rent must be at least $%s.",
                        de.rolandsw.schedulemc.util.MoneyText.number(minRent, 2)).getString());
                    return;
                }

                plot.setForRent(true);
                plot.setRentPricePerDay(pricePerDay);
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.rent.success",
                    de.rolandsw.schedulemc.util.MoneyText.number(pricePerDay, 2)
                ), false);
            });
    }

    private static int rentalAction(CommandContext<CommandSourceStack> ctx, boolean extend) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.rent.error",
            player -> {
                int days = IntegerArgumentType.getInteger(ctx, "days");
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }
                de.rolandsw.schedulemc.managers.RentManager.RentResult result = extend
                    ? de.rolandsw.schedulemc.managers.RentManager.extendRent(plot, player.getUUID(), days)
                    : de.rolandsw.schedulemc.managers.RentManager.rentPlot(plot, player.getUUID(), days);
                if (result != de.rolandsw.schedulemc.managers.RentManager.RentResult.OK) {
                    CommandExecutor.sendFailure(ctx.getSource(), result.message().getString());
                    return;
                }
                if (extend) {
                    ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                        "§aRent extended by %s day(s) for plot %s.", days, plot.getPlotName()), false);
                } else {
                    ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                        "§aPlot %s rented for %s day(s).", plot.getPlotName(), days), false);
                }
            });
    }

    private static int rentalCancel(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.rent.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }
                if (!plot.isRented()) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        de.rolandsw.schedulemc.managers.RentManager.RentResult.NOT_RENTED.message().getString());
                    return;
                }
                // Besitzer oder Admin beenden die Miete (keine Rueckerstattung)
                if (!plot.isOwnedBy(player.getUUID()) && !player.hasPermissions(2)) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }
                de.rolandsw.schedulemc.managers.RentManager.cancelRent(plot);
                ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                    "§eThe rental of plot %s has ended.", plot.getPlotName()), false);
            });
    }

    private static int rentalList(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.rent.error",
            player -> {
                var mine = de.rolandsw.schedulemc.managers.RentManager.getPlayerRentedPlots(player.getUUID());
                var available = de.rolandsw.schedulemc.managers.RentManager.getAvailableRentPlots();
                ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                    "§6Rented by you: %s | Available for rent: %s", mine.size(), available.size()), false);
                for (PlotRegion p : mine) {
                    ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                        "§7- §e%s §7(%s h left)", p.getPlotName(), p.getRentHoursLeft()), false);
                }
                for (PlotRegion p : available) {
                    ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                        "§7- §a%s §7($%s/day)", p.getPlotName(),
                        de.rolandsw.schedulemc.util.MoneyText.number(p.getRentPricePerDay(), 2)), false);
                }
            });
    }

    private static int rentalIncome(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.rent.error",
            player -> {
                double income = de.rolandsw.schedulemc.managers.RentManager.calculateRentIncome(player.getUUID());
                ctx.getSource().sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c(
                    "§6Outstanding rent income from your plots: $%s",
                    de.rolandsw.schedulemc.util.MoneyText.number(income, 2)), false);
            });
    }

    // ✅ REMOVED: ratePlot() - Ersetzt durch PlotInfoScreen Rating-Buttons + PlotRatingPacket
    // ✅ REMOVED: topPlots() - Ersetzt durch PlotInfoScreen Rating-Anzeige

    private static int removePlot(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.remove.error",
            admin -> {
                // RATE LIMITING: DoS Protection für Plot-Löschung
                if (!plotDeleteLimiter.allowOperation(admin.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        Component.translatable("error.rate_limit.plot_delete").getString()
                    );
                    return;
                }

                PlotRegion plot = PlotManager.getPlotAt(admin.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }

                String plotName = plot.getPlotName();
                if (plotName == null || plotName.isEmpty()) {
                    plotName = Component.translatable("plot.unnamed").getString();
                }
                final String finalPlotName = plotName;
                String plotId = plot.getPlotId();

                PlotManager.removePlot(plotId);

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.remove.success",
                    plotId, finalPlotName
                ), true);
            });
    }

    private static int reindexPlots(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executeSourceCommand(ctx, "command.plot.reindex.error",
            source -> {
                PlotManager.rebuildSpatialIndex();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.reindex.success"), true);
            });
    }

    private static int debugPosition(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.debug.error",
            player -> {
                BlockPos pos = player.blockPosition();
                PlotRegion plot = PlotManager.getPlotAt(pos);

                Component plotInfo;
                if (plot != null) {
                    String plotName = plot.getPlotName();
                    if (plotName == null || plotName.isEmpty()) {
                        plotName = Component.translatable("plot.unnamed").getString();
                    }
                    plotInfo = Component.translatable("command.plot.debug.plot_found", plot.getPlotId(), plotName);
                } else {
                    plotInfo = Component.translatable("command.plot.debug.no_plot");
                }

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.debug.header")
                    .append("\n").append(Component.translatable("command.plot.debug.position", pos.getX(), pos.getY(), pos.getZ()))
                    .append("\n").append(plotInfo)
                    .append("\n").append(Component.translatable("command.plot.debug.total_plots", PlotManager.getPlotCount()))
                , false);
            });
    }

    // ═══════════════════════════════════════════════════════════
    // APARTMENT COMMANDS
    // ═══════════════════════════════════════════════════════════

    private static int apartmentWand(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.wand.error",
            player -> {
                ItemStack wand = new ItemStack(ModItems.PLOT_SELECTION_TOOL.get());

                if (player.getInventory().add(wand)) {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.wand.success"), false);
                } else {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.inventory_full").getString());
                }
            });
    }

    private static int createApartment(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.create.error",
            player -> {
                String name = StringArgumentType.getString(ctx, "name");
                double monthlyRent = DoubleArgumentType.getDouble(ctx, "monthlyRent");

                // Hole Selection
                BlockPos pos1 = de.rolandsw.schedulemc.items.PlotSelectionTool.getPosition1(player.getUUID());
                BlockPos pos2 = de.rolandsw.schedulemc.items.PlotSelectionTool.getPosition2(player.getUUID());

                if (pos1 == null || pos2 == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.create.no_selection"));
                    return;
                }

                // Prüfe ob Spieler auf einem Plot steht
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                // Prüfe ob Spieler der Besitzer ist
                if (!plot.canManage(player.getUUID())) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.create.not_owner"));
                    return;
                }

                // Normalisiere Min/Max
                BlockPos min = new BlockPos(
                    Math.min(pos1.getX(), pos2.getX()),
                    Math.min(pos1.getY(), pos2.getY()),
                    Math.min(pos1.getZ(), pos2.getZ())
                );
                BlockPos max = new BlockPos(
                    Math.max(pos1.getX(), pos2.getX()),
                    Math.max(pos1.getY(), pos2.getY()),
                    Math.max(pos1.getZ(), pos2.getZ())
                );

                // Prüfe ob Positionen innerhalb des Plots sind
                if (!plot.contains(min) || !plot.contains(max)) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.apartment.create.outside_plot").getString());
                    return;
                }

                // Prüfe Überlappung mit anderen Apartments
                for (de.rolandsw.schedulemc.region.PlotArea existing : plot.getSubAreas()) {
                    if (existing.overlaps(min, max)) {
                        ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.create.overlap", existing.getName()));
                        return;
                    }
                }

                // Erstelle Apartment
                String apartmentId = "apt_" + (plot.getSubAreaCount() + 1);
                de.rolandsw.schedulemc.region.PlotArea apartment = new de.rolandsw.schedulemc.region.PlotArea(
                    apartmentId,
                    name,
                    plot.getPlotId(),
                    min,
                    max,
                    monthlyRent
                );

                plot.addSubArea(apartment);
                PlotManager.markDirty();

                // Cleanup Selection
                de.rolandsw.schedulemc.items.PlotSelectionTool.clearSelection(player.getUUID());

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.create.success",
                    apartmentId, name, de.rolandsw.schedulemc.util.MoneyText.number(monthlyRent, 2), apartment.getVolume()
                ), false);
            });
    }

    private static int deleteApartment(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.delete.error",
            player -> {
                String apartmentId = StringArgumentType.getString(ctx, "apartmentId");

                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                if (!plot.canManage(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                de.rolandsw.schedulemc.region.PlotArea apartment = findApartment(plot, apartmentId);

                if (apartment == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.not_found"));
                    return;
                }

                if (apartment.isRented()) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.delete.is_rented"));
                    return;
                }

                refundDeposit(apartment);
                String apartmentName = apartment.getName();
                plot.removeSubArea(apartmentId);
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.delete.success", apartmentName), false);
            });
    }

    private static int listApartments(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.list.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                List<de.rolandsw.schedulemc.region.PlotArea> apartments = plot.getSubAreas();

                if (apartments.isEmpty()) {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.none"), false);
                    return;
                }

                String plotName = plot.getPlotName();
                if (plotName == null || plotName.isEmpty()) {
                    plotName = Component.translatable("plot.unnamed").getString();
                }
                final String finalPlotName = plotName;

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.header", finalPlotName), false);

                for (de.rolandsw.schedulemc.region.PlotArea apt : apartments) {
                    ctx.getSource().sendSuccess(() -> Component.literal("\n§e" + apt.getName() + " §7(§e" + apt.getId() + "§7)"), false);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.rent", apt.getMonthlyRent()), false);

                    if (apt.isRented()) {
                        long daysLeft = apt.getRentDaysLeft();
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.rented", daysLeft), false);
                    } else if (apt.isForRent()) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.available", apt.getId()), false);
                    } else {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.not_for_rent"), false);
                    }

                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.list.size", apt.getVolume()), false);
                }
            });
    }

    private static int apartmentInfo(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.info.error",
            player -> {
                String apartmentId = StringArgumentType.getString(ctx, "apartmentId");

                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                de.rolandsw.schedulemc.region.PlotArea apartment = findApartment(plot, apartmentId);

                if (apartment == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.not_found"));
                    return;
                }

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.header"), false);
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.id", apartment.getId()), false);
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.rent", apartment.getMonthlyRent()), false);
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.size", apartment.getVolume()), false);

                if (apartment.isRented()) {
                    long days = apartment.getRentDaysLeft();
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.rented"), false);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.time_left", days), false);
                } else if (apartment.isForRent()) {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.for_rent"), false);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.rent_command", apartment.getId()), false);
                } else {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.info.not_for_rent"), false);
                }
            });
    }

    private static int rentApartment(CommandContext<CommandSourceStack> ctx) {
        return rentApartmentDays(ctx, 30); // Default: 30 Tage
    }

    private static int rentApartmentDays(CommandContext<CommandSourceStack> ctx) {
        int days = IntegerArgumentType.getInteger(ctx, "days");
        return rentApartmentDays(ctx, days);
    }

    private static int rentApartmentDays(CommandContext<CommandSourceStack> ctx, int days) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.rent.error",
            player -> {
                String apartmentId = StringArgumentType.getString(ctx, "apartmentId");

                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                de.rolandsw.schedulemc.region.PlotArea apartment = findApartment(plot, apartmentId);

                if (apartment == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.not_found"));
                    return;
                }

                // Prüfe ob Spieler der Plot-Besitzer ist
                if (plot.canManage(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.apartment.rent.cannot_rent_own").getString());
                    return;
                }

                if (!apartment.isForRent()) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.apartment.rent.not_for_rent").getString());
                    return;
                }

                if (apartment.isRented()) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.apartment.rent.already_rented").getString());
                    return;
                }

                // Berechne Kosten: Monatliche Miete * (Tage / 30) + Kaution (3x Monatsmiete)
                double monthlyCost = apartment.getMonthlyRent();
                double rentCost = (monthlyCost / 30.0) * days;
                double deposit = monthlyCost * 3.0;  // 3x Monatsmiete als Kaution
                double totalCost = rentCost + deposit;

                if (!EconomyManager.canCover(player.getUUID(), totalCost) || !EconomyManager.withdraw(player.getUUID(), totalCost)) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.rent.not_enough_money",
                        de.rolandsw.schedulemc.util.MoneyText.number(totalCost, 2), de.rolandsw.schedulemc.util.MoneyText.number(rentCost, 2), de.rolandsw.schedulemc.util.MoneyText.number(deposit, 2)
                    ));
                    return;
                }

                // Zahle an Plot-Besitzer (nur Miete, Kaution bekommt Mieter später zurück)
                UUID landlordUUID = plot.getOwnerUUIDAsUUID();
                if (landlordUUID != null) {
                    EconomyManager.deposit(landlordUUID, rentCost);
                    de.rolandsw.schedulemc.achievement.AchievementTracker.trackRentIncome(landlordUUID, rentCost);
                }

                // Starte Miete
                String apartmentName = apartment.getName();
                refundDeposit(apartment); // Vormieter mit abgelaufenem Vertrag
                apartment.startRent(player.getUUID(), days, deposit);
                PlotManager.markDirty();

                final int finalDays = days;
                final double finalTotalCost = totalCost;
                final double finalDeposit = deposit;
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.rent.success",
                    apartmentName, finalDays, de.rolandsw.schedulemc.util.MoneyText.number(finalTotalCost, 2), de.rolandsw.schedulemc.util.MoneyText.number(finalDeposit, 2)
                ), false);
            });
    }

    private static int leaveApartment(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.leave.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                // Finde Apartment wo Spieler Mieter ist
                de.rolandsw.schedulemc.region.PlotArea apartment = null;
                for (de.rolandsw.schedulemc.region.PlotArea apt : plot.getSubAreas()) {
                    if (apt.canManage(player.getUUID())
                            || apt.isRentExpired() && apt.getRenterUUID().equals(player.getUUID().toString())) {
                        apartment = apt;
                        break;
                    }
                }

                if (apartment == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.apartment.leave.no_rental").getString());
                    return;
                }

                // Gebe Kaution zurück (3x Monatsmiete)
                // genau die hinterlegte Kaution, nicht die aktuelle Miete
                double deposit = apartment.takeDeposit();
                EconomyManager.deposit(player.getUUID(), deposit);

                // Beende Miete
                String apartmentName = apartment.getName();
                apartment.endRent();
                PlotManager.markDirty();

                final double finalDeposit = deposit;
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.leave.success",
                    apartmentName, de.rolandsw.schedulemc.util.MoneyText.number(finalDeposit, 2)
                ), false);
            });
    }

    private static int setApartmentRent(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.setrent.error",
            player -> {
                String apartmentId = StringArgumentType.getString(ctx, "apartmentId");
                double monthlyRent = DoubleArgumentType.getDouble(ctx, "monthlyRent");

                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                if (!plot.canManage(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                de.rolandsw.schedulemc.region.PlotArea apartment = findApartment(plot, apartmentId);

                if (apartment == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.not_found"));
                    return;
                }

                String apartmentName = apartment.getName();
                apartment.setMonthlyRent(monthlyRent);
                PlotManager.markDirty();

                final double finalMonthlyRent = monthlyRent;
                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.setrent.success",
                    apartmentName, de.rolandsw.schedulemc.util.MoneyText.number(finalMonthlyRent, 2)
                ), false);
            });
    }

    private static int evictTenant(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.apartment.evict.error",
            player -> {
                String apartmentId = StringArgumentType.getString(ctx, "apartmentId");

                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());

                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_on_plot").getString());
                    return;
                }

                if (!plot.canManage(player.getUUID())) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_your_plot").getString());
                    return;
                }

                de.rolandsw.schedulemc.region.PlotArea apartment = findApartment(plot, apartmentId);

                if (apartment == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.apartment.not_found"));
                    return;
                }

                if (!apartment.isRented()) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.apartment.evict.not_rented").getString());
                    return;
                }

                // KEINE Kaution zurück bei Rauswurf
                refundDeposit(apartment);
                String apartmentName = apartment.getName();
                apartment.endRent();
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.apartment.evict.success",
                    apartmentName
                ), false);
            });
    }

    /**
     * Findet ein Apartment nach ID oder Name
     */
    /** Zahlt die Kaution an den (bisherigen) Mieter zurueck. */
    private static void refundDeposit(de.rolandsw.schedulemc.region.PlotArea apartment) {
        String renter = apartment.getRenterUUID();
        double deposit = apartment.takeDeposit();
        if (!renter.isEmpty() && deposit > 0) {
            EconomyManager.deposit(UUID.fromString(renter), deposit);
        }
    }

    private static de.rolandsw.schedulemc.region.PlotArea findApartment(PlotRegion plot, String idOrName) {
        // Suche zuerst nach ID
        de.rolandsw.schedulemc.region.PlotArea apartment = plot.getSubArea(idOrName);

        if (apartment == null) {
            // Versuche nach Name zu suchen
            for (de.rolandsw.schedulemc.region.PlotArea apt : plot.getSubAreas()) {
                if (apt.getName() != null && apt.getName().equalsIgnoreCase(idOrName)) {
                    return apt;
                }
            }
        }

        return apartment;
    }

    // ═══════════════════════════════════════════════════════════
    // WAREHOUSE & PLOT TYPE COMMANDS
    // ═══════════════════════════════════════════════════════════

    private static int setPlotType(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.settype.error",
            player -> {
                String typeStr = StringArgumentType.getString(ctx, "type").toUpperCase();

                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot_admin").getString());
                    return;
                }

                try {
                    de.rolandsw.schedulemc.region.PlotType type = de.rolandsw.schedulemc.region.PlotType.valueOf(typeStr);
                    plot.setType(type);
                    PlotManager.markDirty();

                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.settype.success"), false);
                } catch (IllegalArgumentException e) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.settype.invalid"));
                }
            });
    }

    private static int setPlotPurchasable(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.setpurchasable.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot").getString());
                    return;
                }
                boolean purchasable = BoolArgumentType.getBool(ctx, "purchasable");
                plot.setPurchasable(purchasable);
                PlotManager.markDirty();
                ctx.getSource().sendSuccess(() -> Component.translatable(
                    purchasable ? "command.plot.setpurchasable.enabled" : "command.plot.setpurchasable.disabled",
                    plot.getPlotName().isEmpty() ? plot.getPlotId() : plot.getPlotName()
                ), true);
            });
    }

    /**
     * Findet die Position des Warehouse-Blocks, auf den der Spieler schaut
     */
    private static BlockPos findWarehouseBlockPos(ServerPlayer player) {
        // Zuerst: Prüfe Block, auf den der Spieler schaut (Raycast)
        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookVec = player.getLookAngle();
        Vec3 endPos = eyePos.add(lookVec.scale(5.0)); // 5 Blöcke Reichweite

        BlockHitResult hitResult = player.level().clip(new ClipContext(
            eyePos, endPos,
            ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE,
            player
        ));

        if (hitResult.getType() == HitResult.Type.BLOCK) {
            BlockEntity be = player.level().getBlockEntity(hitResult.getBlockPos());
            if (be instanceof WarehouseBlockEntity) {
                return hitResult.getBlockPos();
            }
        }

        // Fallback: Prüfe Position unter dem Spieler
        BlockPos playerPos = player.blockPosition();
        BlockEntity be = player.level().getBlockEntity(playerPos.below());
        if (be instanceof WarehouseBlockEntity) {
            return playerPos.below();
        }

        // Prüfe Position des Spielers selbst
        be = player.level().getBlockEntity(playerPos);
        if (be instanceof WarehouseBlockEntity) {
            return playerPos;
        }

        return null;
    }

    private static int setWarehouseLocation(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.warehouse.set.error",
            player -> {
                BlockPos warehousePos = findWarehouseBlockPos(player);
                if (warehousePos == null) {
                    ctx.getSource().sendFailure(Component.translatable("command.plot.warehouse.set.not_found"));
                    return;
                }

                PlotRegion plot = PlotManager.getPlotAt(warehousePos);
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.warehouse.set.not_in_plot").getString());
                    return;
                }

                plot.setWarehouseLocation(warehousePos);
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.warehouse.set.success"), false);
            });
    }

    private static int clearWarehouseLocation(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.warehouse.clear.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot_admin").getString());
                    return;
                }

                plot.setWarehouseLocation(null);
                PlotManager.markDirty();

                ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.warehouse.clear.success"), false);
            });
    }

    private static int warehouseInfo(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, "command.plot.warehouse.info.error",
            player -> {
                PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
                if (plot == null) {
                    CommandExecutor.sendFailure(ctx.getSource(), Component.translatable("command.plot.not_in_plot_admin").getString());
                    return;
                }

                BlockPos warehousePos = plot.getWarehouseLocation();
                if (warehousePos == null) {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.warehouse.info.no_warehouse"), false);
                } else {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.plot.warehouse.info.success",
                        plot.getPlotId(), warehousePos.getX(), warehousePos.getY(), warehousePos.getZ()
                    ), false);
                }
            });
    }
}
