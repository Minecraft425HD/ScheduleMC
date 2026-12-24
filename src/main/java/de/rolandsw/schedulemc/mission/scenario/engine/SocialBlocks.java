package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Map;

/** Wirtschaft, Mafia und Umgang mit Menschen. */
final class SocialBlocks {

    private SocialBlocks() {
    }

    static void register(Map<ObjectiveType, BlockHandler> map) {
        registerEconomy(map);
        registerMafia(map);
        registerSocial(map);
    }

    private static void registerEconomy(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.EARN_MONEY, Step
                .of(c -> Tx.c("Earn %s (sales, loot, jobs).", de.rolandsw.schedulemc.util.MoneyText.of(c.num("amount", 1000), 0)))
                .onEvent((c, p, key, amount, detail) -> {
                    if (!key.equals("money_earned")) return;
                    c.state.progress += amount;
                    c.actionBar(p, "Earned: %s / %s", de.rolandsw.schedulemc.util.MoneyText.of(c.state.progress, 0), de.rolandsw.schedulemc.util.MoneyText.of(c.num("amount", 1000), 0));
                    if (c.state.progress >= c.num("amount", 1000)) c.done();
                }));

        // Verkauf an Haendler zaehlt; wer die Ware einem Haendler per Rechtsklick gibt, ebenfalls
        map.put(ObjectiveType.SELL_ITEMS, Step
                .of(c -> Tx.c("Sell %s x %s (to a dealer, or right-click a merchant).", c.num("amount", 10),
                        InteractionBlocks.itemName(c.str("item_id"))))
                .onStart(c -> InteractionBlocks.requireItem(c, "item_id"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("sale") && detail.startsWith(c.str("item_id") + "|")) sold(c, p, amount);
                })
                .onNpc((c, p, npc) -> {
                    Item item = BlockContext.item(c.str("item_id"));
                    int have = Math.min(BlockContext.count(p, item), c.num("amount", 10) - c.state.progress);
                    if (have <= 0 || npc.getNpcType() != de.rolandsw.schedulemc.npc.data.NPCType.MERCHANT) return false;
                    BlockContext.take(p, item, have);
                    sold(c, p, have);
                    return true;
                }));

        map.put(ObjectiveType.LAUNDER_MONEY, moneyAtPlot("Sneak at %s to launder %s.", (c, p) -> {
            int amount = c.num("amount", 5000);
            if (!c.pay(p, amount)) return false;
            c.receive(p, amount - amount * Math.max(0, Math.min(100, c.num("fee_percent", 10))) / 100);
            return true;
        }, "amount", 5000));

        map.put(ObjectiveType.INVEST_MONEY, moneyAtPlot("Sneak at %s to invest %s.",
                (c, p) -> c.pay(p, c.num("amount", 5000)), "amount", 5000));

        map.put(ObjectiveType.COLLECT_RENT, moneyAtPlot("Sneak at %s to collect the rent (%s).", (c, p) -> {
            c.receive(p, c.num("expected_amount", 1000));
            return true;
        }, "expected_amount", 1000));

        map.put(ObjectiveType.EXTORT_BUSINESS, moneyAtPlot("Sneak at %s to extort protection money (%s).", (c, p) -> {
            c.receive(p, c.num("demand_amount", 3000));
            CrimeBlocks.wanted(c, p, 1);
            return true;
        }, "demand_amount", 3000));

        map.put(ObjectiveType.COLLECT_DEBT, npcMoney("Collect %2$s from %1$s (right-click).", "amount", 2000,
                (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fAll right, here is your money.", npc.getNpcName()));
                    c.receive(p, c.num("amount", 2000));
                    return true;
                }));

        map.put(ObjectiveType.PAY_NPC, npcMoney("Pay %2$s to %1$s (right-click).", "amount", 500,
                (c, p, npc) -> c.pay(p, c.num("amount", 500))));

        map.put(ObjectiveType.BRIBE_NPC, npcMoney("Bribe %1$s with %2$s (right-click).", "bribe_amount", 2000,
                (c, p, npc) -> {
                    if (!c.pay(p, c.num("bribe_amount", 2000))) return false;
                    p.sendSystemMessage(Tx.c("§e%s: §fI didn't see anything.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.BUY_PROPERTY, Step
                .of(c -> Tx.c("Buy %s.", c.hasPlot("plot_id") ? c.plotName("plot_id") : Tx.c("any plot")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .until((c, p) -> {
                    PlotRegion plot = c.plot("plot_id");
                    return plot != null ? plot.isOwnedBy(p.getUUID())
                            : !c.hasPlot("plot_id") && !PlotManager.getPlotsByOwner(p.getUUID()).isEmpty();
                }));

        // Angebote zu 60/80/100 % des Zielpreises; wie hart der Partner ist, bestimmt die Schwierigkeit
        map.put(ObjectiveType.NEGOTIATE, Step
                .of(c -> Tx.c("Negotiate with %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    int target = c.num("target_price", 5000);
                    c.offerChoices(Tx.c("§e%s: §fWhat is your offer?", npc.getNpcName()), List.of(
                            Tx.c("Offer %s", de.rolandsw.schedulemc.util.MoneyText.of(target * 60 / 100, 0)),
                            Tx.c("Offer %s", de.rolandsw.schedulemc.util.MoneyText.of(target * 80 / 100, 0)),
                            Tx.c("Offer %s", de.rolandsw.schedulemc.util.MoneyText.of(target, 0))));
                    return false;
                })
                .onChoose((c, option) -> {
                    int target = c.num("target_price", 5000);
                    int offer = target * (60 + option * 20) / 100;
                    ServerPlayer p = c.leader();
                    if (offer < target * (60 + 8 * c.difficulty()) / 100) {
                        c.tell("§cThat is not enough. Talk again.");
                    } else if (p != null && c.pay(p, offer)) {
                        c.tell("§aDeal for %s.", de.rolandsw.schedulemc.util.MoneyText.of(offer, 0));
                        c.done();
                    }
                }));
    }

    private static void registerMafia(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.CONTACT_BOSS, Step
                .of(c -> Tx.c("Report to %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fListen closely, here are your orders.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.GANG_MEETING, Step
                .of(c -> Tx.c("Meet at %s (%s members).", c.plotName("plot_id"), c.num("attendees", 3)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    long there = c.players.stream().filter(p -> c.onPlot(p, "plot_id", 8)).count();
                    // Mehr als gerade online sind, kann niemand erscheinen
                    int needed = Math.min(c.num("attendees", 3), c.players.size());
                    if (there >= needed) c.done();
                }));

        map.put(ObjectiveType.TERRITORY_CLAIM, Step
                .of(c -> Tx.c("Hold %s for %s seconds.", c.plotName("plot_id"), c.num("hold_time", 300)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .hold(c -> c.ticks("hold_time", 300), (c, p) -> c.onPlot(p, "plot_id", 8), true));

        map.put(ObjectiveType.SEND_SOLDIER, Step
                .of(c -> Tx.c("Order %s to %s (right-click).", c.npcName("npc_name"), c.plotName("target_plot")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    c.state.data.put("npc", npc.getUUID().toString());
                    p.sendSystemMessage(Tx.c("§e%s: §fOn my way. Task: %s", npc.getNpcName(), Tx.c(c.str("task", "Guard"))));
                    return false;
                })
                .onTick(c -> {
                    CustomNPCEntity npc = CrimeBlocks.stored(c, "npc");
                    if (npc == null) return;
                    PlotRegion plot = c.plot("target_plot");
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    if (plot != null) {
                        var center = plot.getCenter();
                        npc.getNavigation().moveTo(center.getX(), center.getY(), center.getZ(), 1.1D);
                        // Findet er den Weg nicht, ist er nach einer Minute trotzdem da
                        if (BlockContext.horizontalDistanceSqr(npc.blockPosition(), center) > 36
                                && c.state.progress < 1200) {
                            return;
                        }
                        if (c.state.progress >= 1200) npc.teleportTo(center.getX(), center.getY() + 1, center.getZ());
                    }
                    c.tell("§a%s has arrived.", npc.getNpcName());
                    c.done();
                }));

        map.put(ObjectiveType.BRIBE_OFFICIAL, npcMoney("Bribe the official %1$s with %2$s (right-click).",
                "bribe_amount", 5000, (c, p, npc) -> {
                    if (!c.pay(p, c.num("bribe_amount", 5000))) return false;
                    if ("wanted_reduce".equals(c.str("favor", "wanted_reduce"))) {
                        CrimeManager.clearWantedLevel(p.getUUID());
                    }
                    p.sendSystemMessage(Tx.c("§e%s: §fConsider it taken care of.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.COLLECT_TRIBUTE, npcMoney("Collect %2$s tribute from %1$s (right-click).", "amount",
                3000, (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fHere is this week's share.", npc.getNpcName()));
                    c.receive(p, c.num("amount", 3000));
                    return true;
                }));

        map.put(ObjectiveType.MAFIA_TRIAL, Step
                .of(c -> Tx.c("Hold the tribunal at %s.", c.plotName("plot_id")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    if (c.state.data.containsKey("choices")) return;
                    for (ServerPlayer p : c.players) {
                        if (c.onPlot(p, "plot_id", 8)) {
                            c.offerChoices(Tx.c("§6The tribunal: what is the verdict?"),
                                    List.of(Tx.c("Acquittal"), Tx.c("Penalty"), Tx.c("Death")));
                            return;
                        }
                    }
                })
                .onChoose((c, option) -> {
                    c.run.flags.put("verdict", List.of("acquittal", "penalty", "death").get(option));
                    c.tell("§7The verdict has been spoken.");
                    c.done();
                }));
    }

    private static void registerSocial(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.INTIMIDATE_NPC, Step
                .of(c -> Tx.c("Intimidate %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fAll right, all right! I'll do what you want.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.BEFRIEND_NPC, repeatedTalk("Talk to %s %s times (with short breaks).",
                "interactions", 5));
        map.put(ObjectiveType.WIN_TRUST, repeatedTalk("Gain the trust of %s: help out %s times (with short breaks).",
                "tasks_needed", 3));

        map.put(ObjectiveType.SPREAD_RUMOR, Step
                .of(c -> Tx.c("Spread a rumor about %s: tell %s different people.",
                        c.str("target_npc", "?"), c.num("spread_count", 3)))
                .onNpc((c, p, npc) -> {
                    if (npc.getNpcName().equalsIgnoreCase(c.str("target_npc"))) return false;
                    if (c.state.data.putIfAbsent("told_" + npc.getNpcName(), "1") != null) return false;
                    c.state.progress++;
                    p.sendSystemMessage(Tx.c("§e%s: §fReally? I had no idea!", npc.getNpcName()));
                    if (c.state.progress >= c.num("spread_count", 3)) c.done();
                    return true;
                }));

        map.put(ObjectiveType.BUILD_REPUTATION, Step
                .of(c -> Tx.c("Build a reputation at %s: talk to people there (%s points).",
                        c.plotName("plot_id"), c.num("target_points", 100)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onNpc((c, p, npc) -> {
                    if (!c.onPlot(npc, "plot_id", 16)) return false;
                    if (c.state.data.putIfAbsent("met_" + npc.getNpcName(), "1") != null) return false;
                    c.state.progress += 25;
                    p.sendSystemMessage(Tx.c("§aReputation: %s / %s", c.state.progress, c.num("target_points", 100)));
                    if (c.state.progress >= c.num("target_points", 100)) c.done();
                    return true;
                }));

        map.put(ObjectiveType.BLACKMAIL_NPC, Step
                .of(c -> Tx.c("Blackmail %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fPlease... keep it to yourself. I'll pay.", npc.getNpcName()));
                    c.receive(p, c.num("demand", 0));
                    CrimeBlocks.wanted(c, p, 1);
                    return true;
                }));

        map.put(ObjectiveType.RECRUIT_NPC, Step
                .of(c -> Tx.c("Recruit %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fCount me in.", npc.getNpcName()));
                    return true;
                }));

        // Drei Argumente, eines ueberzeugt
        map.put(ObjectiveType.CONVINCE_NPC, Step
                .of(c -> Tx.c("Persuade %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    int right = Math.floorMod(c.block.getId().hashCode(), 3);
                    c.state.data.put("right", String.valueOf(right));
                    var options = new java.util.ArrayList<>(List.of(Tx.c("You'll regret it otherwise."),
                            Tx.c("Everyone else is doing it too.")));
                    options.add(right, Tx.c(c.str("argument", "Cooperation pays off.")));
                    c.offerChoices(Tx.c("§e%s: §fWhy should I?", npc.getNpcName()), options);
                    return false;
                })
                .onChoose((c, option) -> {
                    if (String.valueOf(option).equals(c.state.data.get("right"))) {
                        c.tell("§aThat convinced them.");
                        c.done();
                    } else {
                        c.tell("§cThat didn't work. Try again.");
                    }
                }));
    }

    // ═══════════════════════════════════════════════════════════
    // HILFEN
    // ═══════════════════════════════════════════════════════════

    private static void sold(BlockContext c, ServerPlayer player, int amount) {
        c.state.progress += amount;
        c.actionBar(player, "Sold: %s / %s", c.state.progress, c.num("amount", 10));
        if (c.state.progress >= c.num("amount", 10)) c.done();
    }

    private interface Deal {
        boolean run(BlockContext c, ServerPlayer player);
    }

    private static Step moneyAtPlot(String hint, Deal deal, String amountKey, int fallback) {
        return Step
                .of(c -> Tx.c(hint, c.plotName("plot_id"), de.rolandsw.schedulemc.util.MoneyText.of(c.num(amountKey, fallback), 0)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    for (ServerPlayer p : c.players) {
                        if (p.isShiftKeyDown() && c.onPlot(p, "plot_id", 4)) {
                            c.state.progress += ScenarioEngine.STEP_TICKS;
                            c.progressBar(p, c.state.progress, 60);
                            if (c.state.progress >= 60) {
                                if (deal.run(c, p)) c.done();
                                else c.state.progress = 0;
                            }
                            return;
                        }
                    }
                });
    }

    private static Step npcMoney(String hint, String amountKey, int fallback, Step.NpcClick deal) {
        return Step
                .of(c -> Tx.c(hint, c.npcName("npc_name"), de.rolandsw.schedulemc.util.MoneyText.of(c.num(amountKey, fallback), 0)))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", deal);
    }

    private static Step repeatedTalk(String hint, String countKey, int fallback) {
        return Step
                .of(c -> Tx.c(hint, c.npcName("npc_name"), c.num(countKey, fallback)))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    long now = p.level().getGameTime();
                    long last = Long.parseLong(c.state.data.getOrDefault("last", "-1000"));
                    if (now - last < 100) {
                        p.sendSystemMessage(Tx.c("§7%s is busy. Come back in a moment.", npc.getNpcName()));
                        return false;
                    }
                    c.state.data.put("last", String.valueOf(now));
                    c.state.progress++;
                    p.sendSystemMessage(Tx.c("§e%s: §fNice talking to you. §7(%s/%s)", npc.getNpcName(),
                            c.state.progress, c.num(countKey, fallback)));
                    return c.state.progress >= c.num(countKey, fallback);
                });
    }
}
