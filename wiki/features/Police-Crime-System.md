# Police & Crime System

<div align="center">

**GTA-Style 5-Star Wanted Level & Prison System**

Dynamic law enforcement with NPC police officers

[Back to Wiki Home](../Home.md) | [Commands Reference](../Commands.md)

</div>

---

## Table of Contents

1. [Overview](#overview)
2. [Wanted Level System](#wanted-level-system)
3. [Crime Levels](#crime-levels)
4. [Auto-Decay](#auto-decay)
5. [Escape Mechanic](#escape-mechanic)
6. [Police AI](#police-ai)
7. [Prison System](#prison-system)
8. [Bail System](#bail-system)
9. [Raid Penalties](#raid-penalties)
10. [Bounty System](#bounty-system)
11. [Commands](#commands)
12. [Developer API](#developer-api)
13. [Best Practices](#best-practices)
14. [Troubleshooting](#troubleshooting)

---

## Overview

The Police & Crime System brings **GTA-style law enforcement** to ScheduleMC with a 5-star wanted level system, intelligent NPC police officers, a functional prison system, and a player bounty system.

### Key Features

- **5-Star Wanted System** - Progressive law enforcement response
- **Auto-Decay** - Wanted level decreases by 1 star per half Minecraft day (12 h)
- **Escape Mechanic** - Hide 15 s per wanted star (15-75 s), 40+ blocks from police
- **26 Crime Types** - Each with its own wanted stars, bounty and fine
- **Prison System** - Cells with security levels 1-5
- **Bail System** - Pay bail (`/bail`, wanted level x 1,000) after serving 33% of the sentence
- **Police AI** - Chase, arrest, backup calling, door blocking
- **Raid Penalties** - Fine (10% of the bank balance, min 1,000) when a raid finds illegal items
- **Bounty System** - Place bounties on other players
- **Commands** - `/prison`, `/bail`, `/jailtime`, `/bounty`, `/crimerecord`

---

## Wanted Level System

### Star Levels

| Stars | Severity | Bail Cost | Sentence | Description |
|-------|----------|-----------|----------|-------------|
| 1 | Minor | 1,000 | 60 s | First offense |
| 2 | Moderate | 2,000 | 120 s | Repeat offender |
| 3 | Serious | 3,000 | 180 s | Dangerous criminal |
| 4 | Major | 4,000 | 240 s | High threat |
| 5 | Extreme | 5,000 | 300 s | Most wanted |

Bail = stars x 1,000; sentence = stars x 60 seconds (`PrisonManager.BAIL_MULTIPLIER`, `JAIL_SECONDS_PER_WANTED_LEVEL`). Police response is driven by the detection radius (config `police.detection_radius`), the arresting officer can call backup (up to 4 officers when illegal items were found, otherwise max 2 chase).

### Checking Wanted Level

**Method 1: Smartphone**
```
1. Press P (open smartphone)
2. Open CRIME STATS app
3. View current wanted level
```

**Method 2: Chat Notification**
```
On gaining a wanted star:
  WANTED LEVEL: 3 Stars
  Reason: Assault on NPC
  Police alerted!
```

### Gaining Wanted Stars

The system automatically detects illegal actions, instantly adds the appropriate number of stars, notifies the player, and alerts nearby police NPCs.

```
Action: Damage an NPC (assault)           -> +1 star
Action: Knock out an NPC                  -> +3 stars
Action: Knock out a police officer        -> +4 stars
Action: Failed lockpick (high security)   -> +1 star
Action: Failed hacking tool (dual lock)   -> +2 stars
Action: Caught stealing from an NPC       -> +2 stars
Action: Attack a smartphone user          -> +1 star
```

Other sources (witnessed crimes, traffic violations, police warnings, raids) use the severity of their `CrimeType`. The maximum is 5 stars.

### Losing Wanted Stars

There are four ways to reduce your wanted level:

1. **Auto-Decay** - -1 star per 12 hours of game time (no action required)
2. **Pay Bail** - `/bail` while imprisoned (available after 33% of the sentence); wanted level drops by 2 (min 0)
3. **Serve Time** - Complete the prison sentence, wanted level is cleared
4. **Hide Successfully** - Escape mechanic removes all stars

---

## Crime Levels

Crimes are defined in `CrimeType` (`npc/life/witness`). When a crime is witnessed or registered, the stars of its `CrimeType` are added to the wanted level (maximum 5):

| Crime | Wanted stars | Severity (1-10) | Base bounty | Fine | Prison days |
|-------|--------------|-----------------|-------------|------|-------------|
| `PETTY_THEFT` (Petty theft) | 1 | 2 | 50 | 500 | 1 |
| `SHOPLIFTING` (Shoplifting) | 1 | 3 | 100 | 500 | 1 |
| `BURGLARY` (Burglary) | 2 | 6 | 500 | 2,000 | 3 |
| `ROBBERY` (Robbery) | 2 | 7 | 750 | 2,500 | 3 |
| `THREAT` (Threat) | 1 | 3 | 100 | 300 | 1 |
| `ASSAULT` (Assault) | 2 | 5 | 300 | 2,000 | 3 |
| `AGGRAVATED_ASSAULT` (Aggravated assault) | 3 | 8 | 1,000 | 5,000 | 5 |
| `ARMED_VIOLENCE` (Armed violence) | 4 | 9 | 2,000 | 20,000 | 10 |
| `DRUG_USE` (Drug use) | 1 | 2 | 50 | 300 | 1 |
| `DRUG_DEALING_SMALL` (Drug dealing (small)) | 2 | 4 | 200 | 3,000 | 4 |
| `DRUG_DEALING_LARGE` (Drug dealing (large)) | 2 | 7 | 1,000 | 3,000 | 4 |
| `VANDALISM` (Vandalism) | 1 | 2 | 75 | 400 | 1 |
| `TRESPASSING` (Trespassing) | 1 | 3 | 100 | 300 | 1 |
| `BRIBERY` (Bribery) | 1 | 4 | 250 | 1,000 | 2 |
| `FRAUD` (Fraud) | 1 | 5 | 400 | 1,000 | 2 |
| `EVADING_POLICE` (Evading police) | 1 | 4 | 200 | 500 | 1 |
| `MURDER` (Murder) | 3 | 10 | 5,000 | 10,000 | 7 |
| `GANG_VIOLENCE` (Gang violence) | 3 | 8 | 2,500 | 5,000 | 5 |
| `ARSON` (Arson) | 3 | 8 | 3,000 | 7,000 | 6 |
| `BLACK_MARKET` (Black market) | 1 | 4 | 500 | 1,000 | 2 |
| `PRISON_ESCAPE` (Prison escape) | 4 | 9 | 5,000 | 20,000 | 10 |
| `POLICE_ASSAULT` (Police assault) | 5 | 10 | 10,000 | 50,000 | 14 |
| `TERRORISM` (Terrorism) | 5 | 10 | 20,000 | 100,000 | 20 |
| `TRAFFIC_VIOLATION` (Traffic violation) | 1 | 1 | 25 | 200 | 0 |
| `RECKLESS_DRIVING` (Reckless driving) | 1 | 3 | 100 | 500 | 1 |
| `HIT_AND_RUN` (Fahrerflucht) | 2 | 6 | 500 | 3,000 | 3 |

---

## Auto-Decay

Wanted levels automatically decrease over time without any player action required.

**Rate:** -1 star per half Minecraft day (decay = days passed x 2, `CrimeManager.decayWantedLevel`)

```
Start:   5 stars (Maximum)
+12 h:   4 stars
+24 h:   3 stars
+36 h:   2 stars
+48 h:   1 star
+60 h:   0 stars (Clean)
```

The decay only applies when no new crimes are committed. Committing a new crime resets the decay timer and adds stars.

---

## Escape Mechanic

Players can reduce their wanted level by successfully hiding from police.

### Requirements

- **Duration:** Stay hidden for **15 seconds per wanted star** (1 star: 15 s ... 5 stars: 75 s) continuously
- **Distance:** Maintain **40+ blocks** distance from all police NPCs
- **Result:** **All** wanted stars are removed on success

### How It Works

```
1. Player breaks line of sight with police
2. Escape timer starts (15 s per wanted star)
3. Player must stay 40+ blocks from all police
4. If police re-detect player, timer resets
5. When the timer expires: all stars removed, police give up chase

Example:
  Wanted: 3 stars
  Run into building, close doors
  Time: 10s -> Police searching area
  Time: 20s -> Police confused
  Time: 45s (3 stars x 15 s) -> Escape successful!
  Result: 3 stars -> 0 stars
```

### Best Hiding Spots

```
- Your own plot (with walls and doors)
- Friend's plot (trusted access)
- Complex multi-story buildings
- Underground areas
- Locations far from police patrol routes
```

---

## Police AI

### Patrol Mode (No Wanted Players)

When no wanted players are nearby, police NPCs follow standard patrol behavior:
- Walk between designated patrol points (up to 16)
- Wait at each point (config `police.patrol_wait_minutes`, default 1 minute)
- Wander within radius (`police.patrol_radius`, default 3 blocks)
- Continuous loop through all points

### Chase Mode (Wanted Player Detected)

When a wanted player is detected, police behavior changes dramatically:

**Detection Range:** `police.detection_radius` (default 32 blocks, configurable 8-128; the same radius for all star levels).

**Chase Behavior:**
```
1. Detection: Police scans for wanted players within range
2. Pursuit: Run toward criminal (speed 1.2x)
3. Pathfinding: Navigate around obstacles, open doors
4. Arrest: Stay within `police.arrest_distance` (2 blocks) for the arrest countdown (`police.arrest_cooldown_seconds`, default 5 s)
5. Teleport: Player sent to prison
```

### Backup Calling

The `PoliceBackupSystem` allows police NPCs to call for reinforcements:

```
Officer detects 3-star criminal:
  -> Calls backup via PoliceBackupSystem
  -> Nearby officers switch to chase mode
  -> Multiple officers converge on criminal
  -> Higher wanted level = more officers respond
```

### Door Blocking

The `PoliceDoorBlockHandler` enables police to block exit routes:

```
Criminal runs into building:
  -> Police officer blocks doorway
  -> Other officers search interior
  -> Prevents easy escape through doors
```

### Arrest Process

```
1. Police officer reaches criminal (within 2 blocks) and the arrest countdown runs out
2. Fine of 500 per star is taken from the wallet (Cash item); if the wallet cannot cover it, all wallet cash is confiscated
3. Player teleported to the first free prison cell
4. Sentence = stars x 60 seconds
5. Options: Serve time or pay bail (after 33% of the sentence)
```

---

## Prison System

### Prison Structure

**Components:**
1. **Prison Plot** - Government type plot
2. **Prison Cells** - Added with `/prison addcell`, each with a security level 1-5

### Security Levels

Each cell has a security level from 1 to 5 (`/prison addcell ... [securityLevel]`). Inmates are currently placed in the first free cell (by cell number); if all cells are occupied, cell 1 is reused.

### Creating a Prison (Admin)

```bash
# Step 1: Create prison plot
/plot create prison "City_Prison"
/prison create City_Prison

# Step 2: Add cells with coordinates and security level
/prison addcell 1 100 50 10 105 55 15 1    # Cell 1, Security 1
/prison addcell 2 110 50 10 113 53 13 3    # Cell 2, Security 3
/prison addcell 3 120 50 10 122 52 12 5    # Cell 3, Security 5

# Step 3: Verify setup
/prison cells
```

### Serving Time

```
In Prison:
  Sentence: wanted stars x 60 seconds
  Cell: first free cell

  Options while imprisoned:
    /bail      - Pay to leave immediately
    /jailtime  - Check remaining sentence

  Auto-Release:
    Sentence expires -> Teleported to the prison exit
    Wanted level cleared -> Free to go
```

---

## Bail System

### Bail Costs

Bail = wanted stars at arrest x 1,000 and is available after **33%** of the sentence has been served.

| Wanted Level | Bail Cost | Sentence |
|-------------|-----------|----------|
| 1 star | 1,000 | 60 s |
| 2 stars | 2,000 | 120 s |
| 3 stars | 3,000 | 180 s |
| 4 stars | 4,000 | 240 s |
| 5 stars | 5,000 | 300 s |

Debt prison (from the overdraft system) has no bail.

### Paying Bail

```bash
/bail
```

**Process:**
```
1. Check if player is in prison and bail is available (33% of the sentence served)
2. Deduct bail amount
3. Release player
4. Wanted level is reduced by 2 (minimum 0)
```

### Insufficient Funds

If you cannot afford bail:

1. **Ask a friend for money** - They can transfer funds via the Smartphone Bank App
2. **Serve the full sentence** - Free release at end of sentence
3. **Admin release** - `/prison release <player>` (emergency/bugs only)

---

## Raid Penalties

When police scan an area/room and find illegal items or plants (`IllegalActivityScanner`, `PoliceRaidPenalty`), the following happens:

1. The wanted level increases according to the scan result.
2. A **fine** of `police.raid_account_percentage` of the bank balance (default **10%**, minimum `police.raid_min_fine` = **1,000**) is withdrawn from the account.
3. If the balance cannot cover the fine, the whole balance is withdrawn and the jail time is doubled (flag `DoublePenalty`, applied by `PoliceAIHandler.arrestPlayer`).
4. The raid is reported to the economy's risk premium (`RiskPremium`), which makes illegal goods more expensive.

On a normal arrest an additional fine of 500 per wanted star is taken from the wallet cash (see *Arrest Process*).

---

## Bounty System

The bounty system allows players to place monetary bounties on other players, managed by the `BountyManager`.

### Automatic Bounties

When a player reaches **3 or more wanted stars**, the server creates an automatic bounty of **2,000 per star** (`BountyManager.createAutoBounty`); an existing bounty is raised by 2,000 instead.

### How It Works

```
1. Player A places bounty on Player B
2. Bounty amount deducted from Player A
3. Bounty is publicly visible
4. Any player who defeats Player B collects the bounty
5. Bounties persist across sessions (BountyData saved to disk)
```

### Bounty Commands

```bash
/bounty list                     # List all active bounties
/bounty place <player> <amount>  # Place a bounty on a player
/bounty info <player>            # Check bounty on a player
/bounty history                  # View bounty history
```

---

## Commands

The Police & Crime System provides the following commands (`/crimerecord` is documented in `wiki/Commands.md`):

### Prison Commands

```bash
/prison create <name>                                    # Create prison
/prison addcell <num> <x1> <y1> <z1> <x2> <y2> <z2> [security]  # Add cell
/prison cells                                            # List all cells
/prison inmates                                          # List prisoners
/prison release <player>                                 # Release player (admin)
/prison list                                             # List all prisons
```

### Bail Commands

```bash
/bail                    # Pay bail to leave prison
```

### Jail Time Commands

```bash
/jailtime                # Check remaining sentence
```

### Bounty Commands

```bash
/bounty list                     # List active bounties
/bounty place <player> <amount>  # Place bounty
/bounty info <player>            # Check bounty
/bounty history                  # View bounty history
```

---

## Developer API

### IPoliceAPI Interface

External mods can access the police and crime system through the `IPoliceAPI` interface.

**Access:**
```java
IPoliceAPI policeAPI = ScheduleMCAPI.getInstance().getPoliceAPI();
```

### Core Methods (v3.0.0+)

| Method | Description |
|--------|-------------|
| `getWantedLevel(UUID)` | Get current wanted level (0-5) |
| `addWantedLevel(UUID, int)` | Add wanted stars (capped at 5) |
| `setWantedLevel(UUID, int)` | Set wanted level directly |
| `clearWantedLevel(UUID)` | Reset wanted level to 0 |
| `decayWantedLevel(UUID)` | Apply wanted-level decay (1 star per 12 h of game time since the last crime) |
| `startEscape(UUID)` | Start the escape timer (15 s per wanted star) |
| `stopEscape(UUID)` | Cancel escape timer (police re-detected player) |
| `isHiding(UUID)` | Check if escape timer is active |
| `getEscapeTimeRemaining(UUID)` | Remaining escape time in milliseconds |
| `checkEscapeSuccess(UUID)` | Check if escape succeeded (clears all wanted stars) |

### Extended Methods (v3.2.0+)

| Method | Description |
|--------|-------------|
| `getAllWantedPlayers()` | Map of all wanted player UUIDs to their level |
| `getPlayersAtWantedLevel(int)` | Set of player UUIDs at a specific level |
| `getWantedPlayerCount()` | Total count of wanted players |
| `isImprisoned(UUID)` | Check if a player is in prison |
| `getRemainingJailTime(UUID)` | Remaining jail time in seconds |
| `releaseFromPrison(UUID)` | Programmatically release a player |
| `getBailAmount(UUID)` | Get bail cost (stars x 1,000) |

### Example Usage

```java
IPoliceAPI policeAPI = ScheduleMCAPI.getInstance().getPoliceAPI();

// Check a player's wanted level
int wantedLevel = policeAPI.getWantedLevel(playerUUID);

// Add wanted stars for a crime
policeAPI.addWantedLevel(playerUUID, 2); // +2 stars

// Clear wanted level after arrest/bail
policeAPI.clearWantedLevel(playerUUID);

// Start escape timer
policeAPI.startEscape(playerUUID);

// Check if player is hiding
if (policeAPI.isHiding(playerUUID)) {
    long remaining = policeAPI.getEscapeTimeRemaining(playerUUID);
    // remaining is in milliseconds
}

// Check escape result
if (policeAPI.checkEscapeSuccess(playerUUID)) {
    // Escape succeeded: all wanted stars were removed
}

// Prison integration
if (policeAPI.isImprisoned(playerUUID)) {
    long jailSeconds = policeAPI.getRemainingJailTime(playerUUID);
    double bail = policeAPI.getBailAmount(playerUUID);
}

// Get all wanted players
Map<UUID, Integer> wanted = policeAPI.getAllWantedPlayers();
```

**Thread Safety:** All methods are thread-safe through ConcurrentHashMap and atomic operations.

---

## Best Practices

### For Players

#### 1. Keep Bail Money Ready

```
Recommended Balance Reserve:
  1-star risk: 1,000
  2-star risk: 2,000
  3-star risk: 3,000

Keep money in the bank, not in the wallet (arrest fines are taken from wallet cash, raid fines from the account).
```

#### 2. Know Your Escape Routes

```
Plan ahead:
- Locate nearest safe plot
- Know complex buildings nearby
- Have friends' plots trusted for access
- Identify multiple escape paths
```

#### 3. Avoid Escalation

```
Have 1 star? Do NOT:
- Attack police (adds more stars)
- Resist arrest (adds time)
- Commit more crimes

Instead:
- Hide immediately
- Pay bail
- Wait for auto-decay
```

#### 4. Use Smartphone Protection

```
While the smartphone GUI is open:
- Other players cannot damage you; an attacker gets +1 wanted star
- (There is no protection against police arrest)
```

### For Admins

#### 1. Build Proper Prisons

```
Requirements:
- Prison plot type (`/plot create prison <name>`, then `/prison create <plotId>`)
- Multiple cells (5-10 minimum)
- Security levels (1-5) per cell
- Good exit/spawn point for released players
```

#### 2. Configure Adequate Police

```
Small server:  2-3 police NPCs
Medium server: 5-8 police NPCs
Large server:  10+ police NPCs

Set patrols in:
- Downtown areas
- Government buildings
- High-traffic zones
```

#### 3. Monitor the System

```bash
/prison inmates          # Check current prisoners
/prison release <player> # Release if needed (bugs)
/prison cells            # Verify cell configuration
```

---

## Troubleshooting

### Police Not Chasing

**Causes:**
1. No police NPCs spawned
2. Police too far from wanted player
3. Police movement disabled
4. Wanted level is 0

**Solutions:**
```bash
/npc Officer_1 info              # Check police NPC details
/npc Officer_1 movement true     # Enable movement
# Place additional police NPCs via spawn eggs or creative menu
```

### Cannot Pay Bail

**Causes:**
1. Insufficient funds
2. Not currently in prison
3. Command disabled by config

**Solutions:**
```
1. Check balance via Smartphone Bank App
2. Get money from friend: They can transfer via the Smartphone
3. Serve time instead (wait for release)
4. Contact admin if bugged
```

### Stuck in Prison

**Problem:** Sentence expired but player not released

**Solutions:**
```bash
/jailtime                        # Check remaining time
/prison release <player>         # Admin manual release
```

### Wanted Level Not Decreasing

**Expected:** -1 star per half Minecraft day

**Checks:**
```
1. Wait a full Minecraft day cycle
2. Check with smartphone CRIME STATS app
3. Ensure no new crimes were committed (resets decay timer)
4. May require server restart if bugged
```

---

## Zeugen-System (WitnessManager)

NPCs koennen Verbrechen beobachten und melden.

### Zeugen-Erkennung

| Parameter | Wert |
|-----------|------|
| Zeugen-Reichweite | 20 Bloecke vom Tatort |
| Voraussetzung | NPC muss wach sein (nicht schlafen) |
| Glaubwuerdigkeit | 70% + (NPC-Ehrlichkeit x 0,3) |
| Max. Meldungen pro Spieler | 50 aktive Meldungen |
| Pruefintervall | Alle 10 Sekunden (200 Ticks) |

### Verarbeitungskette

1. NPC beobachtet Verbrechen innerhalb von 20 Bloecken
2. Erkennungschance: 90% wenn Polizei in der Naehe, sonst 10%
3. Meldung wird erstellt mit Glaubwuerdigkeit basierend auf NPC-Ehrlichkeit
4. Bei Schweregrad >= 7: Spieler wird automatisch auf Fahndungsliste gesetzt
5. Kopfgeld basiert auf dem Basis-Kopfgeld des Verbrechenstyps

### NPC-Reaktionen auf Verbrechen

- Fuegt "Kriminell" und "Gefaehrlich" Tags zum Spielerprofil hinzu
- Reduziert das Sicherheitsbeduerfnis des NPC
- Loest Angst- oder Verdacht-Emotionen aus
- Informiert die Verhaltens-KI, den Kriminellen zu meiden oder zu melden

---

## Bestechungs-System (BriberySystem)

Spieler koennen Zeugen bestechen, um Meldungen zu unterdruecken.

### Bestechbarkeit

| NPC-Eigenschaft | Bestechbar? |
|-----------------|-------------|
| Ehrlichkeit > 80 | Nicht bestechbar |
| Polizei mit Ehrlichkeit > 30 | Nicht bestechbar |
| Verbrechensschwere >= 8 | Nur bestechbar wenn Ehrlichkeit < 0 |
| Sonstige NPCs | Bestechbar |

### Mindestbestechung

```
Mindestbetrag = Kopfgeld x Gier-Faktor (1,0-1,5) x Ehrlichkeits-Faktor (0,7-3,0) x Schwere-Faktor x Polizei-Faktor (x3)
Minimum: 50 EUR
```

### Erfolgsberechnung

Die Erfolgschance haengt vom Verhaeltnis angebotener Betrag zu Mindestbetrag ab:
- Unter 1,0x: Stark bestraft (0,3x Ratio)
- 1,0-2,0x: Linear (0,3 + (Ratio-1) x 0,4)
- Ueber 2,0x: Abnehmender Ertrag (max 0,95)

### Bestechungs-Ergebnisse

| Ergebnis | Effekt |
|----------|--------|
| ANGENOMMEN | Zeuge bestochen, Meldung markiert, "Bestechend"-Tag |
| WILL_MEHR | Betrag zu niedrig, NPC bietet neue Chance |
| ABGELEHNT | Bestechung abgelehnt, NPC-Aerger +50 |
| ABGELEHNT_UND_GEMELDET (Polizei) | Zusaetzliches Verbrechen fuer Bestechungsversuch |
| UNBESTECHBAR | NPC-Prinzipien zu stark |

### Emotionale NPC-Reaktion

- Ehrliche NPCs (Ehrlichkeit > 0): Loesen TRAURIG-Emotion aus (Schuldgefuehle)
- Unehrliche NPCs: Loesen GLUECKLICH-Emotion aus (Zufriedenheit)

---

<div align="center">

**Police & Crime System - Complete Guide**

For related systems:
- [NPC System](NPC-System.md)
- [Smartphone System](Smartphone-System.md)
- [Economy System](Economy-System.md)
- [Plot System](Plot-System.md)
- [Gang System](Gang-System.md)
- [Lock System](Lock-System.md)

[Back to Wiki Home](../Home.md) | [All Commands](../Commands.md)

**Last Updated:** 2026-09-24 | **ScheduleMC v3.9.0-beta**

</div>

---

## Dokumentationsstatus

- Zuletzt gegen den aktuellen Repository-Stand abgeglichen am **2026-12-04**.
- Diese Datei wurde im Rahmen der Vollständigkeits-Aktualisierung überarbeitet.
- Referenz für Live-Metriken: `docs/REPO_METRICS.md` (neu generiert).

