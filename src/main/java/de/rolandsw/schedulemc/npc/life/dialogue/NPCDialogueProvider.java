package de.rolandsw.schedulemc.npc.life.dialogue;

import de.rolandsw.schedulemc.npc.life.NPCLifeConstants;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import net.minecraft.server.level.ServerLevel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NPCDialogueProvider - Stellt vorgefertigte Dialogbäume für verschiedene NPC-Typen bereit
 *
 * Enthält:
 * - Standard-Dialoge für jeden NPC-Typ
 * - Spezial-Dialoge für bestimmte Situationen
 * - Dynamische Dialog-Generierung
 */
public class NPCDialogueProvider {

    // ═══════════════════════════════════════════════════════════
    // STATIC INITIALIZATION
    // ═══════════════════════════════════════════════════════════

    private static final Map<NPCType, DialogueTree> TYPE_DIALOGUES = new ConcurrentHashMap<>();
    private static volatile boolean initialized = false;

    /**
     * Initialisiert alle Standard-Dialogbäume
     */
    public static void initialize() {
        if (initialized) return;

        // Händler-Dialoge
        registerMerchantDialogues();

        // Polizei-Dialoge
        registerPoliceDialogues();

        // Bürger-Dialoge
        registerCitizenDialogues();

        // Untergrund-Dialoge
        registerUnderworldDialogues();

        initialized = true;
    }

    /**
     * Registriert alle Dialogbäume bei einem DialogueManager
     */
    public static void registerAllTrees(DialogueManager manager) {
        initialize();
        for (DialogueTree tree : TYPE_DIALOGUES.values()) {
            manager.registerTree(tree);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // MERCHANT DIALOGUES
    // ═══════════════════════════════════════════════════════════

    /** "Make amends" option: only visible while a redemption quest can be started or continued with this NPC's faction. */
    private static DialogueOption redemptionOption() {
        return DialogueOption.builder("redemption")
            .setText("I want to make amends for my reputation.")
            .setTargetNode("redemption")
            .addCondition(DialogueCondition.redemptionAvailable())
            .build();
    }

    private static DialogueNode redemptionNode() {
        return DialogueNode.builder("redemption")
            .addText("Hm. Actions speak louder than words. Let us see what you can do.")
            .addEntryAction(DialogueAction.redemptionStep())
            .addOption(DialogueOption.simple("back", "Understood.", "start"))
            .build();
    }

    /** Bribery offer option: only shown while there is a crime this NPC could look away from. */
    private static DialogueOption questOfferOption() {
        return DialogueOption.builder("quest_offer")
            .setText("Do you have any work for me?")
            .setTargetNode("quest_offer")
            .addCondition(DialogueCondition.not(DialogueCondition.hasActiveQuestFromNpc()))
            .addAction(DialogueAction.checkForQuest())
            .addAction(DialogueAction.conditional(DialogueCondition.contextFlagSet("quest_none_available"),
                DialogueAction.jumpToNode("quest_none"), null))
            .build();
    }

    private static DialogueOption questStatusOption() {
        return DialogueOption.builder("quest_status")
            .setText("What was my task again?")
            .setTargetNode("quest_status")
            .addCondition(DialogueCondition.hasActiveQuestFromNpc())
            .build();
    }

    private static DialogueOption questTurnInOption() {
        return DialogueOption.builder("quest_turn_in")
            .setText("I have finished the task.")
            .setTargetNode("quest_turn_in")
            .addCondition(DialogueCondition.questReadyToTurnIn())
            .build();
    }

    private static DialogueNode questOfferNode() {
        return DialogueNode.builder("quest_offer")
            .addText("Let me see if there is something...")
            .addEntryAction(DialogueAction.offerQuest())
            .addOption(DialogueOption.simple("back", "Alright.", "start"))
            .build();
    }

    private static DialogueNode questNoneNode() {
        return DialogueNode.builder("quest_none")
            .addText("Sorry, I have nothing for you right now. Come back later.")
            .addOption(DialogueOption.simple("back", "Maybe later.", "start"))
            .build();
    }

    private static DialogueNode questStatusNode() {
        return DialogueNode.builder("quest_status")
            .addText("Here is what I asked of you:")
            .addEntryAction(DialogueAction.questStatus())
            .addOption(DialogueOption.simple("back", "Thanks.", "start"))
            .build();
    }

    private static DialogueNode questTurnInNode() {
        return DialogueNode.builder("quest_turn_in")
            .addText("Well done! Here is your reward.")
            .addEntryAction(DialogueAction.turnInQuests())
            .addOption(DialogueOption.simple("back", "Thank you.", "start"))
            .build();
    }

    private static void addQuestNodes(DialogueTree tree) {
        tree.addNode(questOfferNode());
        tree.addNode(questNoneNode());
        tree.addNode(questStatusNode());
        tree.addNode(questTurnInNode());
    }

    private static DialogueOption giftOption() {
        return DialogueOption.builder("gift")
            .setText("I brought you a gift.")
            .setTargetNode("give_gift")
            .build();
    }

    private static DialogueOption socialOption(String id, String text, DialogueCondition condition) {
        return DialogueOption.builder("social_" + id)
            .setText(text)
            .setTargetNode("social_" + id)
            .addCondition(condition)
            .build();
    }

    private static void addSocialNodes(DialogueTree tree) {
        tree.addNode(DialogueNode.builder("give_gift")
            .addText("A gift? For me?")
            .addConditionalText(DialogueCondition.contextFlagSet("gift_failed"), "You have nothing in your hand.")
            .addEntryAction(DialogueAction.giveGift())
            .addOption(DialogueOption.simple("back", "You are welcome.", "start"))
            .build());
        tree.addNode(DialogueNode.builder("social_compliment")
            .addText("Oh, thank you! That is kind of you.")
            .addEntryAction(DialogueAction.makeHappy(25))
            .addOption(DialogueOption.simple("back", "Anytime.", "start"))
            .build());
        tree.addNode(DialogueNode.builder("social_intimidate")
            .addText("P-please... I do not want any trouble.")
            .addConditionalText(DialogueCondition.npcCourageAtLeast(60), "Do not think you scare me!")
            .addEntryAction(DialogueAction.conditional(DialogueCondition.npcCourageAtLeast(60),
                DialogueAction.makeAngry(40), DialogueAction.makeFearful(40)))
            .addOption(DialogueOption.simple("back", "Hm.", "start"))
            .build());
        tree.addNode(DialogueNode.builder("social_probe")
            .addText("Why do you ask? That is none of your business...")
            .addConditionalText(DialogueCondition.npcHonestyAtLeast(60), "I have nothing to hide.")
            .addEntryAction(DialogueAction.makeSuspicious(30))
            .addOption(DialogueOption.simple("back", "Just curious.", "start"))
            .build());
    }

    private static DialogueOption bribeOption(int amount) {
        return DialogueOption.builder("bribe_" + amount)
            .setText(switch (amount) {
                case 100 -> "[Offer 100]";
                case 250 -> "[Offer 250]";
                case 500 -> "[Offer 500]";
                case 1000 -> "[Offer 1000]";
                default -> "[Offer]";
            })
            .setTargetNode("bribe_offer")
            .addCondition(DialogueCondition.and(
                DialogueCondition.not(DialogueCondition.contextFlagSet("bribery_accepted")),
                DialogueCondition.not(DialogueCondition.contextFlagSet("bribery_nothing_to_hide"))))
            .addAction(DialogueAction.attemptBribe(amount))
            .build();
    }

    // HINWEIS (bewusst so gelassen, 2026-12-12): Nur MERCHANT, POLICE, CITIZEN und DRUG_DEALER haben einen
    // Dialogbaum. BANK-NPCs haben keinen und koennen deshalb keine Quests vergeben, obwohl
    // QuestType.canBeGivenBy() sie fuer NEGOTIATION vorsieht. Nicht ergaenzen, ohne es zu entscheiden.
    private static void registerMerchantDialogues() {
        // Allgemeiner Händler-Dialog
        DialogueTree merchantGeneral = new DialogueTree("merchant_general", "Merchant dialog")
            .setPriority(10)
            .addTag("merchant")

            // Start-Node
            .addNode(redemptionNode())
            .addNode(DialogueNode.builder("start")
                .addText("Welcome to my shop, {player}! What can I do for you?")
                .addConditionalText(
                    DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.REGULAR_CUSTOMER),
                    "Ah, {player}! My loyal regular! What will it be today?"
                )
                .addConditionalText(
                    DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.THIEF),
                    "You again... I am keeping an eye on you."
                )
                .addConditionalText(
                    DialogueCondition.playerDoesNotHaveTag(NPCLifeConstants.PlayerTags.REGULAR_CUSTOMER),
                    "A new face! Welcome, welcome."
                )
                .addConditionalText(
                    DialogueCondition.npcGreedAtLeast(70),
                    "Everything has its price, my friend."
                )
                .addConditionalText(
                    DialogueCondition.playerHasItem("emerald"),
                    "I see you carry emeralds... I like that."
                )
                .addOption(DialogueOption.simple("browse", "I want to see your offer.", "show_wares"))
                .addOption(DialogueOption.simple("sell", "I have something to sell.", "buy_from_player"))
                .addOption(DialogueOption.simple("info", "Tell me something about yourself.", "merchant_info"))
                .addOption(DialogueOption.builder("negotiate")
                    .setText("Can we negotiate the prices?")
                    .setTargetNode("negotiate_start")
                    .addCondition(DialogueCondition.factionStanding(Faction.TRADERS, 20))
                    .build())
                .addOption(questOfferOption())
                .addOption(giftOption())
                .addOption(socialOption("compliment", "[Compliment them]", DialogueCondition.not(DialogueCondition.npcIsHappy())))
                .addOption(socialOption("intimidate", "[Intimidate them]", DialogueCondition.not(DialogueCondition.npcIsFearful())))
                .addOption(socialOption("probe", "What are you hiding?", DialogueCondition.not(DialogueCondition.npcIsSuspicious())))
                .addOption(questStatusOption())
                .addOption(questTurnInOption())
                .addOption(redemptionOption())
                .addOption(DialogueOption.exit("Goodbye."))
                .build())

            // Waren zeigen
            .addNode(DialogueNode.builder("show_wares")
                .addText("Of course! Here is my current assortment.")
                .addEntryAction(DialogueAction.openTrade())
                .setEndNode(true)
                .build())

            // Vom Spieler kaufen
            .addNode(DialogueNode.builder("buy_from_player")
                .addText("Let's see what you have... Yes, I could use that.")
                .addOption(DialogueOption.simple("back", "Maybe later.", "start"))
                .addOption(DialogueOption.trade("Show me your prices."))
                .build())

            // Info über Händler
            .addNode(DialogueNode.builder("merchant_info")
                .addText("I've been in business for years. My family has traded here for generations.")
                .addOption(DialogueOption.simple("rumors", "Have you heard any interesting news?", "share_rumors"))
                .addOption(DialogueOption.simple("back", "Interesting. Back to business.", "start"))
                .build())

            // Gerüchte teilen
            .addNode(DialogueNode.builder("share_rumors")
                .addText("Well, you hear things... But that stays between us, understood?")
                .addEntryAction(DialogueAction.shareRumors())
                .addOption(DialogueOption.simple("back", "Of course. Thank you for the information.", "start"))
                .build())

            // Verhandlung starten
            .addNode(DialogueNode.builder("negotiate_start")
                .addText("Negotiate? Well, for a good customer like you... what do you have in mind?")
                .addEntryAction(DialogueAction.startNegotiation())
                .addOption(DialogueOption.builder("negotiate_friendly")
                    .setText("We have known each other for a long time. A small discount?")
                    .setTargetNode("negotiate_round")
                    .addCondition(DialogueCondition.not(DialogueCondition.contextFlagSet("negotiation_refused")))
                    .addAction(DialogueAction.negotiate(NegotiationSystem.NegotiationTactic.SYMPATHY))
                    .build())
                .addOption(DialogueOption.builder("negotiate_flattery")
                    .setText("Everyone says your wares are the best in town.")
                    .setTargetNode("negotiate_round")
                    .addCondition(DialogueCondition.not(DialogueCondition.contextFlagSet("negotiation_refused")))
                    .addAction(DialogueAction.negotiate(NegotiationSystem.NegotiationTactic.FLATTERY))
                    .build())
                .addOption(DialogueOption.builder("negotiate_logic")
                    .setText("Buying more often should be worth something, don't you think?")
                    .setTargetNode("negotiate_round")
                    .addCondition(DialogueCondition.not(DialogueCondition.contextFlagSet("negotiation_refused")))
                    .addAction(DialogueAction.negotiate(NegotiationSystem.NegotiationTactic.LOGICAL))
                    .build())
                .addOption(DialogueOption.builder("negotiate_pressure")
                    .setText("I could also shop elsewhere...")
                    .setTargetNode("negotiate_round")
                    .addCondition(DialogueCondition.not(DialogueCondition.contextFlagSet("negotiation_refused")))
                    .addAction(DialogueAction.negotiate(NegotiationSystem.NegotiationTactic.AGGRESSIVE))
                    .build())
                .addOption(DialogueOption.builder("negotiate_cancel")
                    .setText("Forget it.")
                    .setTargetNode("start")
                    .addAction(DialogueAction.cancelNegotiation())
                    .build())
                .build())

            // Verhandlungsrunde (Ergebnis wird per Systemnachricht gemeldet)
            .addNode(DialogueNode.builder("negotiate_round")
                .addText("Hmm... Let me think about it.")
                .addConditionalText(DialogueCondition.contextFlagSet("negotiation_finished"),
                    "That is my final offer. Take it or leave it.")
                .addOption(DialogueOption.builder("negotiate_again")
                    .setText("Let me try something else.")
                    .setTargetNode("negotiate_start")
                    .addCondition(DialogueCondition.not(DialogueCondition.contextFlagSet("negotiation_finished")))
                    .build())
                .addOption(DialogueOption.builder("negotiate_accept")
                    .setText("Deal. I will take it at that price.")
                    .setTargetNode("start")
                    .addAction(DialogueAction.acceptNegotiatedPrice())
                    .build())
                .addOption(DialogueOption.builder("negotiate_leave")
                    .setText("Not good enough.")
                    .setTargetNode("start")
                    .addAction(DialogueAction.cancelNegotiation())
                    .build())
                .build());

        addQuestNodes(merchantGeneral);
        addSocialNodes(merchantGeneral);
        TYPE_DIALOGUES.put(NPCType.MERCHANT, merchantGeneral);
    }

    // ═══════════════════════════════════════════════════════════
    // POLICE DIALOGUES
    // ═══════════════════════════════════════════════════════════

    private static void registerPoliceDialogues() {
        DialogueTree policeGeneral = new DialogueTree("police_general", "Polizei-Dialog")
            .setPriority(10)
            .addTag("police")

            // Start - Normal
            .addNode(redemptionNode())
            .addNode(DialogueNode.builder("start")
                .addText("Good day, citizen. Can I help you?")
                .addConditionalText(
                    DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.WANTED),
                    "Halt! You are wanted! Do not move!"
                )
                .addConditionalText(
                    DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.CRIMINAL),
                    "You... I have my eye on you. Do not try anything stupid."
                )
                .addConditionalText(
                    DialogueCondition.factionStandingAtLeast(Faction.LAW,
                        de.rolandsw.schedulemc.npc.life.social.FactionRelation.FactionStanding.FRIENDLY),
                    "Good to see a friend of the law, citizen."
                )
                .addConditionalText(
                    DialogueCondition.npcIsSuspicious(),
                    "Something about you makes me uneasy..."
                )
                .addOption(DialogueOption.builder("wanted_response")
                    .setText("Wait, I can explain!")
                    .setTargetNode("wanted_explain")
                    .addCondition(DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.WANTED))
                    .build())
                .addOption(DialogueOption.builder("wanted_flee")
                    .setText("[Flee]")
                    .setTargetNode("wanted_flee")
                    .addCondition(DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.WANTED))
                    .build())
                .addOption(DialogueOption.simple("report", "I want to report a crime.", "report_crime"))
                .addOption(DialogueOption.simple("info", "What is new in the city?", "police_info"))
                .addOption(DialogueOption.simple("bribe", "Maybe I can... help you?", "bribe_attempt"))
                .addOption(questOfferOption())
                .addOption(giftOption())
                .addOption(socialOption("compliment", "[Compliment them]", DialogueCondition.not(DialogueCondition.npcIsHappy())))
                .addOption(socialOption("intimidate", "[Intimidate them]", DialogueCondition.not(DialogueCondition.npcIsFearful())))
                .addOption(socialOption("probe", "What are you hiding?", DialogueCondition.not(DialogueCondition.npcIsSuspicious())))
                .addOption(questStatusOption())
                .addOption(questTurnInOption())
                .addOption(redemptionOption())
                .addOption(DialogueOption.exit("Goodbye, officer."))
                .build())

            // Gesucht - Erklären
            .addNode(DialogueNode.builder("wanted_explain")
                .addText("Explain? You can do that in court. Hands up!")
                .addOption(DialogueOption.builder("surrender")
                    .setText("[Surrender]")
                    .addAction(DialogueAction.triggerEmotion(EmotionState.FEARFUL, 40))
                    .addAction(DialogueAction.modifyFaction(Faction.LAW, 5))
                    .addAction(DialogueAction.removePlayerTag(NPCLifeConstants.PlayerTags.WANTED))
                    .setEndNode(true)
                    .build())
                .addOption(DialogueOption.builder("resist")
                    .setText("[Resist]")
                    .setTargetNode("resist_arrest")
                    .build())
                .build())

            // Flucht
            .addNode(DialogueNode.builder("wanted_flee")
                .addText("Halt! Stop right there!")
                .addEntryAction(DialogueAction.alertNearbyNPCs("criminal"))
                .setEndNode(true)
                .build())

            // Widerstand
            .addNode(DialogueNode.builder("resist_arrest")
                .addText("Resisting law enforcement? That will cost you dearly!")
                .addEntryAction(DialogueAction.alertNearbyNPCs("dangerous"))
                .addEntryAction(DialogueAction.modifyFaction(Faction.LAW, -20))
                .setEndNode(true)
                .build())

            // Verbrechen melden
            .addNode(DialogueNode.builder("report_crime")
                .addText("A crime? Tell me what happened.")
                .addOption(DialogueOption.simple("report_theft", "I was robbed.", "crime_reported"))
                .addOption(DialogueOption.simple("report_assault", "I was attacked.", "crime_reported"))
                .addOption(DialogueOption.simple("report_suspicious", "I observed suspicious activities.", "crime_reported"))
                .addOption(DialogueOption.simple("back", "Actually... forget it.", "start"))
                .build())

            // Verbrechen gemeldet
            .addNode(DialogueNode.builder("crime_reported")
                .addText("Thank you for the report. We will look into the matter.")
                .addEntryAction(DialogueAction.modifyFaction(Faction.LAW, 5))
                .addEntryAction(DialogueAction.addPlayerTag(NPCLifeConstants.PlayerTags.HELPFUL))
                .addOption(DialogueOption.exit("Thank you, officer."))
                .build())

            // Polizei-Info
            .addNode(DialogueNode.builder("police_info")
                .addText("Things are quiet... mostly. Stay out of trouble.")
                .addEntryAction(DialogueAction.shareRumors())
                .addOption(DialogueOption.simple("back", "Understood.", "start"))
                .build())

            // Bestechungsversuch
            .addNode(DialogueNode.builder("bribe_attempt")
                .addText("What is that supposed to mean? Are you trying to bribe me?")
                .addConditionalText(
                    DialogueCondition.npcTraitAbove("greed", 30),
                    "Hmm... what exactly do you have in mind?"
                )
                .addOption(DialogueOption.builder("bribe_yes")
                    .setText("Just a small token of appreciation...")
                    .setTargetNode("bribe_offer")
                    .addCondition(DialogueCondition.npcTraitAbove("greed", 30))
                    .build())
                .addOption(DialogueOption.builder("bribe_caught")
                    .setText("Just a small token of appreciation...")
                    .setTargetNode("bribe_rejected")
                    .addCondition(DialogueCondition.npcTraitBelow("greed", 30))
                    .build())
                .addOption(DialogueOption.simple("bribe_no", "No, no! I only meant... coffee!", "start"))
                .build())

            // Bestechung anbieten
            .addNode(DialogueNode.builder("bribe_offer")
                .addText("Keep your voice down... How much?")
                .addEntryAction(DialogueAction.startBribery())
                .addConditionalText(DialogueCondition.contextFlagSet("bribery_nothing_to_hide"),
                    "Bribe me for what? I have nothing on you. Now get lost.")
                .addConditionalText(DialogueCondition.contextFlagSet("bribery_wants_more"),
                    "That is not enough. Try again.")
                .addConditionalText(DialogueCondition.contextFlagSet("bribery_accepted"),
                    "Hm. I did not see anything. Now disappear.")
                .addConditionalText(DialogueCondition.contextFlagSet("bribery_refused"),
                    "I do not take bribes!")
                .addOption(bribeOption(100))
                .addOption(bribeOption(250))
                .addOption(bribeOption(500))
                .addOption(bribeOption(1000))
                .addOption(DialogueOption.simple("back", "Forget it.", "start"))
                .build())

            // Bestechung abgelehnt
            .addNode(DialogueNode.builder("bribe_rejected")
                .addText("Bribing an official! That is a serious crime!")
                .addEntryAction(DialogueAction.modifyFaction(Faction.LAW, -15))
                .addEntryAction(DialogueAction.addPlayerTag("Briber"))
                .addOption(DialogueOption.exit("[Leave quickly]"))
                .build());

        addQuestNodes(policeGeneral);
        addSocialNodes(policeGeneral);
        TYPE_DIALOGUES.put(NPCType.POLICE, policeGeneral);
    }

    // ═══════════════════════════════════════════════════════════
    // CITIZEN DIALOGUES
    // ═══════════════════════════════════════════════════════════

    private static void registerCitizenDialogues() {
        DialogueTree citizenGeneral = new DialogueTree("citizen_general", "Citizen dialog")
            .setPriority(5)
            .addTag("citizen")
            .addTag("global")

            // Start
            .addNode(redemptionNode())
            .addNode(DialogueNode.builder("start")
                .addText("Oh, hello! Can I help you in any way?")
                .addConditionalText(
                    DialogueCondition.npcEmotion(EmotionState.FEARFUL, 30),
                    "P-please do not hurt me..."
                )
                .addConditionalText(
                    DialogueCondition.npcEmotion(EmotionState.HAPPY, 50),
                    "What a beautiful day! How are you?"
                )
                .addConditionalText(
                    DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.FRIEND),
                    "My friend! Good to see you!"
                )
                .addConditionalText(
                    DialogueCondition.npcIsAngry(),
                    "Not now. I am in a bad mood."
                )
                .addConditionalText(
                    DialogueCondition.npcIsHappy(),
                    "I am in a great mood today!"
                )
                .addConditionalText(
                    DialogueCondition.npcIsFearful(),
                    "Oh... it's you. Please keep your distance."
                )
                .addConditionalText(
                    DialogueCondition.npcHonestyAtLeast(80),
                    "I always speak my mind."
                )
                .addOption(DialogueOption.simple("chat", "Just a friendly chat.", "friendly_chat"))
                .addOption(DialogueOption.simple("info", "Do you know your way around here?", "local_info"))
                .addOption(DialogueOption.simple("rumors", "Is there any interesting news?", "share_rumors"))
                .addOption(DialogueOption.builder("help")
                    .setText("Do you perhaps need help?")
                    .setTargetNode("offer_help")
                    .addAction(DialogueAction.triggerEmotion(EmotionState.HAPPY, 15))
                    .build())
                .addOption(giftOption())
                .addOption(socialOption("compliment", "[Compliment them]", DialogueCondition.not(DialogueCondition.npcIsHappy())))
                .addOption(socialOption("intimidate", "[Intimidate them]", DialogueCondition.not(DialogueCondition.npcIsFearful())))
                .addOption(socialOption("probe", "What are you hiding?", DialogueCondition.not(DialogueCondition.npcIsSuspicious())))
                .addOption(questStatusOption())
                .addOption(questTurnInOption())
                .addOption(redemptionOption())
                .addOption(DialogueOption.exit("Goodbye."))
                .build())

            // Freundliches Gespräch
            .addNode(DialogueNode.builder("friendly_chat")
                .addText("It's nice to chat with someone. A lot has been going on here lately.")
                .addEntryAction(DialogueAction.triggerEmotion(EmotionState.HAPPY, 10))
                .addOption(DialogueOption.simple("more", "Tell me more!", "chat_continue"))
                .addOption(DialogueOption.simple("back", "It was nice talking to you.", "start"))
                .build())

            // Gespräch fortsetzen
            .addNode(DialogueNode.builder("chat_continue")
                .addText("You know, everything used to be simpler. But what can you do...")
                .addEntryAction(DialogueAction.modifyFaction(Faction.CITIZENS, 2))
                .addOption(DialogueOption.exit("I see. Take care of yourself!"))
                .build())

            // Lokale Infos
            .addNode(DialogueNode.builder("local_info")
                .addText("Oh yes, I've lived here all my life. What would you like to know?")
                .addOption(DialogueOption.simple("shops", "Where can I find good shops?", "info_shops"))
                .addOption(DialogueOption.simple("danger", "Are there dangerous areas?", "info_danger"))
                .addOption(DialogueOption.simple("back", "Thanks, that is enough.", "start"))
                .build())

            // Shop-Infos
            .addNode(DialogueNode.builder("info_shops")
                .addText("The merchants in the center are reliable. Beware of the ones in the side streets...")
                .addOption(DialogueOption.simple("back", "Thanks for the tip!", "start"))
                .build())

            // Gefahren-Infos
            .addNode(DialogueNode.builder("info_danger")
                .addText("Avoid the dark alleys at night. There are... questionable characters around.")
                .addEntryAction(DialogueAction.shareRumors())
                .addOption(DialogueOption.simple("back", "I will be careful.", "start"))
                .build())

            // Gerüchte
            .addNode(DialogueNode.builder("share_rumors")
                .addText("Psst... I heard something...")
                .addEntryAction(DialogueAction.shareRumors())
                .addOption(DialogueOption.simple("back", "Interesting...", "start"))
                .build())

            // Hilfe anbieten
            .addNode(DialogueNode.builder("offer_help")
                .addText("Help? That is very kind of you!")
                .addConditionalText(
                    DialogueCondition.random(0.3f),
                    "Actually, I might have something..."
                )
                .addOption(DialogueOption.builder("accept_quest")
                    .setText("What can I do for you?")
                    .setTargetNode("give_quest")
                    .addAction(DialogueAction.checkForQuest())
                    .build())
                .addOption(DialogueOption.simple("back", "Maybe another time.", "start"))
                .build())

            // Quest geben
            .addNode(DialogueNode.builder("give_quest")
                .addText("Wonderful! I would be very grateful.")
                .addEntryAction(DialogueAction.offerQuest())
                .addOption(DialogueOption.exit("I'll see what I can do."))
                .build());

        addQuestNodes(citizenGeneral);
        addSocialNodes(citizenGeneral);
        TYPE_DIALOGUES.put(NPCType.CITIZEN, citizenGeneral);
    }

    // ═══════════════════════════════════════════════════════════
    // UNDERWORLD DIALOGUES
    // ═══════════════════════════════════════════════════════════

    private static void registerUnderworldDialogues() {
        DialogueTree underworldGeneral = new DialogueTree("underworld_general", "Untergrund-Dialog")
            .setPriority(10)
            .addTag("underworld")

            // Start
            .addNode(DialogueNode.builder("start")
                .addText("*eyes you suspiciously* What do you want?")
                .addConditionalText(
                    DialogueCondition.factionStanding(Faction.UNDERWORLD, 30),
                    "Ah, a familiar face. What brings you here?"
                )
                .addConditionalText(
                    DialogueCondition.hasPlayerTag(NPCLifeConstants.PlayerTags.POLICE_INFORMANT),
                    "A snitch! Get lost before there's trouble!"
                )
                .addConditionalText(
                    DialogueCondition.factionStandingAtLeast(Faction.UNDERWORLD,
                        de.rolandsw.schedulemc.npc.life.social.FactionRelation.FactionStanding.HONORED),
                    "Boss! Good to see you."
                )
                .addOption(DialogueOption.builder("business")
                    .setText("I am looking for... special goods.")
                    .setTargetNode("special_goods")
                    .addCondition(DialogueCondition.factionStanding(Faction.UNDERWORLD, 10))
                    .build())
                .addOption(DialogueOption.simple("info", "I need information.", "underworld_info"))
                .addOption(DialogueOption.builder("join")
                    .setText("I want to join in.")
                    .setTargetNode("join_underworld")
                    .addCondition(DialogueCondition.factionStanding(Faction.UNDERWORLD, 50))
                    .build())
                .addOption(questOfferOption())
                .addOption(giftOption())
                .addOption(socialOption("compliment", "[Compliment them]", DialogueCondition.not(DialogueCondition.npcIsHappy())))
                .addOption(socialOption("intimidate", "[Intimidate them]", DialogueCondition.not(DialogueCondition.npcIsFearful())))
                .addOption(socialOption("probe", "What are you hiding?", DialogueCondition.not(DialogueCondition.npcIsSuspicious())))
                .addOption(questStatusOption())
                .addOption(questTurnInOption())
                .addOption(DialogueOption.exit("Nothing. Forget it."))
                .build())

            // Spezielle Waren
            .addNode(DialogueNode.builder("special_goods")
                .addText("Special goods, eh? I could arrange something...")
                .addOption(DialogueOption.builder("buy_illegal")
                    .setText("Show me what you have.")
                    .addAction(DialogueAction.openIllegalTrade())
                    .setEndNode(true)
                    .build())
                .addOption(DialogueOption.simple("back", "Maybe later.", "start"))
                .build())

            // Untergrund-Infos
            .addNode(DialogueNode.builder("underworld_info")
                .addText("Information costs. What do you have to offer?")
                .addOption(DialogueOption.builder("pay_info")
                    .setText("[Pay 100 coins]")
                    .setTargetNode("paid_info")
                    .addCondition(DialogueCondition.playerHasMoney(100))
                    .addAction(DialogueAction.payMoney(100))
                    .build())
                .addOption(DialogueOption.builder("trade_info")
                    .setText("I have some interesting information myself.")
                    .setTargetNode("trade_info")
                    .addCondition(DialogueCondition.hasPlayerTag("Informant"))
                    .build())
                .addOption(DialogueOption.simple("back", "Too expensive.", "start"))
                .build())

            // Bezahlte Info
            .addNode(DialogueNode.builder("paid_info")
                .addText("Good. *whispers* Listen carefully...")
                .addEntryAction(DialogueAction.shareRumors())
                .addEntryAction(DialogueAction.modifyFaction(Faction.UNDERWORLD, 3))
                .addEntryAction(DialogueAction.trackMissionEvent("transaction_completed"))
                .addOption(DialogueOption.exit("Thanks for the info."))
                .build())

            // Info-Tausch
            .addNode(DialogueNode.builder("trade_info")
                .addText("Ah, a colleague. Then let us trade.")
                .addEntryAction(DialogueAction.shareRumors())
                .addEntryAction(DialogueAction.modifyFaction(Faction.UNDERWORLD, 5))
                .addOption(DialogueOption.exit("A fair trade."))
                .build())

            // Untergrund beitreten
            .addNode(DialogueNode.builder("join_underworld")
                .addText("Join? It's not that simple. Prove yourself first.")
                .addOption(DialogueOption.builder("accept_job")
                    .setText("What do I have to do?")
                    .setTargetNode("underworld_job")
                    .build())
                .addOption(DialogueOption.simple("back", "I'll think about it.", "start"))
                .build())

            // Untergrund-Job
            .addNode(DialogueNode.builder("underworld_job")
                .addText("There is this one thing... take care of it, and we'll talk further.")
                .addEntryAction(DialogueAction.offerQuest())
                .addOption(DialogueOption.exit("I am in."))
                .build());

        addQuestNodes(underworldGeneral);
        addSocialNodes(underworldGeneral);
        TYPE_DIALOGUES.put(NPCType.DRUG_DEALER, underworldGeneral);
    }

    // ═══════════════════════════════════════════════════════════
    // PUBLIC ACCESS
    // ═══════════════════════════════════════════════════════════

    /**
     * Holt den Standard-Dialog für einen NPC-Typ
     */
    public static DialogueTree getDialogueForType(NPCType type) {
        initialize();
        return TYPE_DIALOGUES.get(type);
    }

    /**
     * Erstellt einen dynamischen Dialog basierend auf NPC-Zustand
     */
    public static DialogueTree createDynamicDialogue(CustomNPCEntity npc) {
        initialize();

        NPCType type = npc.getNpcType();
        DialogueTree baseTree = TYPE_DIALOGUES.get(type);

        if (baseTree == null) {
            // Fallback zu generischem Dialog
            baseTree = TYPE_DIALOGUES.get(NPCType.CITIZEN);
        }

        // Hier könnte man basierend auf NPC-Zustand den Dialog anpassen
        // Für jetzt geben wir einfach den Basis-Dialog zurück
        return baseTree;
    }

    /**
     * Registriert alle Dialoge für ein Level.
     * Wird beim Level-Load aufgerufen, aber auch nach der Manager-Initialisierung.
     * Ist ein No-op wenn der DialogueManager noch nicht initialisiert wurde.
     */
    public static void setupForLevel(ServerLevel level) {
        DialogueManager manager = DialogueManager.getManager(level);
        if (manager == null) return;
        registerAllTrees(manager);
    }
}
