# ScheduleMC Testing Guide

**Version:** 4.0.0-beta | **Minecraft:** 1.20.1 | **Forge:** 47.4.0 | **Java:** 17

Complete guide to testing the ScheduleMC mod — running tests, understanding coverage, writing new tests, and using the CI/CD pipeline.

---

## Table of Contents

1. [Testing Overview](#testing-overview)
2. [Test Infrastructure](#test-infrastructure)
3. [Running Tests](#running-tests)
4. [Test Categories](#test-categories)
   - [Economy Tests](#economy-tests)
   - [NPC Tests](#npc-tests)
   - [Production Tests](#production-tests)
   - [Gang Tests](#gang-tests)
   - [Vehicle Tests](#vehicle-tests)
   - [Utility Tests](#utility-tests)
   - [Integration Tests](#integration-tests)
   - [Command Tests](#command-tests)
5. [Code Coverage](#code-coverage)
6. [Writing New Tests](#writing-new-tests)
7. [Mocking Forge and Minecraft Classes](#mocking-forge-and-minecraft-classes)
8. [CI/CD Pipeline](#cicd-pipeline)
9. [Static Analysis](#static-analysis)
10. [Troubleshooting Test Failures](#troubleshooting-test-failures)

---

## Testing Overview

ScheduleMC has a comprehensive test suite built with **JUnit 5**, **Mockito**, and **AssertJ**. Because the mod runs within the Forge framework (which requires a live Minecraft environment), tests use mocking and abstract utilities to test business logic independently of Minecraft internals.

### Test Statistics

| Metric | Value |
|--------|-------|
| Total test source files | 41 (38 test classes + 3 helper classes) |
| Unit test classes | 35 |
| Integration test classes | 3 |
| Test methods (`@Test`) | 689 |
| Last full run (2026-12-05) | 681 tests executed by Gradle, 0 failures, 71 ignored (`@Disabled`: `CommandExecutorTest` 18, `EventHelperTest` 33, `PacketHandlerTest` 20; they need a full Minecraft test environment) |
| Minimum overall coverage | 60% |
| Minimum utility class coverage | 80% (line coverage, `de.rolandsw.schedulemc.util.*`) |
| Test framework | JUnit Jupiter 5.10.1 |
| Mocking library | Mockito 5.8.0 |
| Assertion library | AssertJ 3.24.2 |
| Coverage tool | JaCoCo 0.8.11 |

---

## Test Infrastructure

### Dependencies (build.gradle)

```groovy
dependencies {
    testImplementation 'org.junit.jupiter:junit-jupiter-api:5.10.1'
    testImplementation 'org.junit.jupiter:junit-jupiter-params:5.10.1'
    testRuntimeOnly 'org.junit.jupiter:junit-jupiter-engine:5.10.1'
    testImplementation 'org.mockito:mockito-core:5.8.0'
    testImplementation 'org.mockito:mockito-junit-jupiter:5.8.0'
    testImplementation 'org.assertj:assertj-core:3.24.2'
}

test {
    useJUnitPlatform()
    maxHeapSize = '2G'
}
```

### Mockito Extension

Mockito's JUnit 5 extension is configured via:

**File:** `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`

The file contains `mock-maker-inline`, which lets Mockito mock final classes and static methods (needed for many Minecraft/Forge classes). `@ExtendWith(MockitoExtension.class)` and `@Mock` come from the `mockito-junit-jupiter` dependency.

### Test Helpers

`src/test/java/de/rolandsw/schedulemc/test/` contains two helper classes (not tests):

| Class | Purpose |
|-------|---------|
| `TestEnvironment` | Bootstraps the Vanilla registries (`Bootstrap.bootStrap()`) and loads the Forge config specs with their default values so config access works in unit tests |
| `MinecraftTestBootstrap` | Minimal Minecraft bootstrap for tests that need real `ItemStack`s / registries |

### Test Directory Structure

```
src/test/java/de/rolandsw/schedulemc/
├── commands/
│   └── CommandExecutorTest.java
├── economy/
│   ├── EconomyAPIExtendedTest.java
│   ├── EconomyManagerTest.java
│   ├── LoanManagerTest.java
│   ├── MemoryCleanupManagerTest.java
│   ├── OverdraftManagerTest.java
│   ├── SavingsAccountTest.java
│   ├── TaxManagerTest.java
│   ├── TransactionHistoryTest.java
│   └── WalletManagerTest.java
├── gang/
│   ├── GangLevelRequirementsTest.java
│   ├── GangMissionTest.java
│   └── GangReputationTest.java
├── integration/
│   ├── EconomyIntegrationTest.java
│   ├── NPCIntegrationTest.java
│   └── ProductionChainIntegrationTest.java
├── mapview/
│   └── RoadGraphTest.java
├── mission/
│   └── PlayerMissionTest.java
├── npc/
│   ├── QuestTemplateTest.java
│   ├── crime/CrimeManagerTest.java
│   └── life/core/
│       ├── NPCEmotionsTest.java
│       └── NPCNeedsTest.java
├── production/
│   ├── GenericProductionSystemTest.java
│   ├── GenericQualityLookupTest.java
│   ├── ProductionSizeTest.java
│   └── nbt/PlantSerializerTest.java
├── region/
│   ├── PlotManagerTest.java
│   └── PlotSpatialIndexTest.java
├── test/                      (helpers: MinecraftTestBootstrap, TestEnvironment)
├── tobacco/
│   └── TobaccoQualityTest.java
├── util/
│   ├── AbstractPersistenceManagerTest.java
│   ├── EventHelperTest.java
│   ├── InputValidationTest.java
│   └── PacketHandlerTest.java
├── vehicle/
│   ├── FuelBillManagerTest.java
│   ├── TireTypeTest.java
│   ├── VehicleConstantsTest.java
│   ├── VehicleOilTest.java
│   └── VehicleOwnershipTrackerTest.java
└── warehouse/
    └── WarehouseSlotTest.java
```

---

## Running Tests

### Run All Tests

```bash
./gradlew test
```

### Run All Tests with explicit Java 17 (recommended in mixed environments)

If your default JVM is newer than Java 17 (for example Java 25), Gradle script compilation can fail before tests start.
Use the helper script below, which searches for a Java 17 installation and sets `JAVA_HOME` for the test run:

```bash
bash scripts/run_gradle_tests.sh
```

The helper searches common Java-17 locations (including SDKMAN, ASDF, Linux package paths, and Homebrew/macOS paths) before failing.
If no Java 17 is found, it also triggers `scripts/toolchain_check.sh` output for diagnostics.

Quick preflight check:

```bash
bash scripts/toolchain_check.sh
```

Optional (if Java 17 is not auto-detected):

```bash
JAVA17_HOME=/path/to/jdk17 bash scripts/run_gradle_tests.sh
```

Check-only preflight (detect Java 17 without launching Gradle):

```bash
bash scripts/run_gradle_tests.sh --check-only
```

`--check-only` is mutually exclusive with Gradle task arguments.

You can also pass arbitrary Gradle args/tasks through the helper:

```bash
bash scripts/run_gradle_tests.sh test --tests "de.rolandsw.schedulemc.economy.*"
```

Optional all-in-one local preflight:

```bash
bash scripts/local_quality_pipeline.sh
```

By default this pipeline continues with static checks if Java 17 is missing.
Set `STRICT_TOOLCHAIN=1` to fail fast instead:

```bash
STRICT_TOOLCHAIN=1 bash scripts/local_quality_pipeline.sh
```

Equivalent flag form:

```bash
bash scripts/local_quality_pipeline.sh --strict-toolchain
```

Unknown flags are treated as errors to avoid silent typo-misconfiguration.

### Run Specific Test Class

```bash
./gradlew test --tests "de.rolandsw.schedulemc.economy.WalletManagerTest"
```

### Run a Specific Test Method

```bash
./gradlew test --tests "de.rolandsw.schedulemc.economy.WalletManagerTest.testAddMoney_ToEmptyWallet"
```

### Run Tests by Package

Tests are organised by package (no `@Tag` annotations are used):

```bash
# Run all economy tests
./gradlew test --tests "de.rolandsw.schedulemc.economy.*"

# Run all integration tests
./gradlew test --tests "de.rolandsw.schedulemc.integration.*"
```

### Run Tests with Verbose Output

```bash
./gradlew test --info
```

### Generate Coverage Report

```bash
./gradlew test jacocoTestReport
```

Report output: `build/reports/jacoco/test/html/index.html`

### Run Tests and Enforce Coverage Minimum

```bash
./gradlew test jacocoTestCoverageVerification
```

This fails if coverage drops below the configured minimums (60% overall, 80% line coverage for `de.rolandsw.schedulemc.util.*`). Note: `jacocoTestCoverageVerification` is not part of `./gradlew check`/`build` (the minimums are not met yet); run it explicitly. In CI the step runs with `continue-on-error`.

---

## Test Categories

Test counts are `@Test` methods per package.

### Economy Tests

**Package:** `de.rolandsw.schedulemc.economy` — 9 test files, 168 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `WalletManagerTest` | Balance, set/add/remove money, negative clamping, decimal precision |
| `EconomyManagerTest` | Account creation/deletion, deposit, withdraw, transfer |
| `EconomyAPIExtendedTest` | Extended `IEconomyAPI` methods: `canAfford`, account count, money in circulation, all balances |
| `LoanManagerTest` | Small/medium/large loans, interest, daily payment, early repayment |
| `OverdraftManagerTest` | Overdraft amount, prison minutes derived from debt |
| `SavingsAccountTest` | Savings deposit/withdraw, lock state |
| `TaxManagerTest` | Income-tax brackets (thresholds, monotonicity) |
| `TransactionHistoryTest` | Audit trail, filtering by type/time, income/expense sums, entry limit |
| `MemoryCleanupManagerTest` | Offline/online player tracking for memory cleanup |

**Example test** (from `WalletManagerTest` — the managers are static utility classes, no mocking needed):

```java
public class WalletManagerTest {

    private UUID player1;

    @BeforeEach
    public void setUp() {
        player1 = UUID.randomUUID();
        WalletManager.setBalance(player1, 0.0);
    }

    @Test
    public void testSetBalance_NegativeValue_ClampsToZero() {
        WalletManager.setBalance(player1, -500.0);

        assertThat(WalletManager.getBalance(player1)).isEqualTo(0.0);
    }
}
```

---

### NPC Tests

**Package:** `de.rolandsw.schedulemc.npc` — 4 test files, 94 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `CrimeManagerTest` (`npc/crime`) | Wanted levels, escape duration per level |
| `NPCEmotionsTest` (`npc/life/core`) | Emotion triggers, intensity caps, price modifier |
| `NPCNeedsTest` (`npc/life/core`) | Energy/safety needs, satisfy/reduce, critical/low thresholds |
| `QuestTemplateTest` | Quest template builder defaults, reward scaling |

---

### Production Tests

**Package:** `de.rolandsw.schedulemc.production` (+ `tobacco`) — 5 test files, 79 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `GenericProductionSystemTest` | Generic tier systems, quality upgrade/downgrade, plant growth, harvest yield, production registry |
| `GenericQualityLookupTest` | Quality lookup by level/name, upgrade/downgrade chain, price multipliers |
| `ProductionSizeTest` | Small/medium/big capacity, fuel and processing-time progression |
| `PlantSerializerTest` (`production/nbt`) | NBT save/load of plant state, serializer selection |
| `TobaccoQualityTest` (`tobacco`) | Tobacco quality levels, price multipliers, upgrade/downgrade |

---

### Gang Tests

**Package:** `de.rolandsw.schedulemc.gang` — 3 test files, 52 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `GangMissionTest` | Mission progress, completion, claiming |
| `GangReputationTest` | Reputation tiers per level, star counts |
| `GangLevelRequirementsTest` | XP per level, max members, territory limits, perk points |

---

### Vehicle Tests

**Package:** `de.rolandsw.schedulemc.vehicle` — 5 test files, 49 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `VehicleOilTest` | Oil level, consumption, depletion, low-oil threshold |
| `TireTypeTest` | Tire season types and wheel sizes |
| `VehicleConstantsTest` | Damage thresholds, temperature, tank size, constants sanity |
| `FuelBillManagerTest` | Fuel bills: unpaid list, payment, cleanup |
| `VehicleOwnershipTrackerTest` | License-plate number allocation per owner |

---

### Utility Tests

**Package:** `de.rolandsw.schedulemc.util` — 4 test files, 79 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `AbstractPersistenceManagerTest` | JSON save/load, backups, corruption recovery, atomic writes, health status |
| `EventHelperTest` | Server-side event filtering (player, tick, block events) |
| `InputValidationTest` | Price/name/amount/percentage validation |
| `PacketHandlerTest` | Server/client/admin packet handling, permission levels, error handling |

---

### Other Domain Tests

| Package | Test Class | Coverage Area |
|---------|-----------|---------------|
| `region` | `PlotManagerTest` | Plot creation, lookup, removal, types |
| `region` | `PlotSpatialIndexTest` | Chunk-based spatial index (add/remove/update, chunk boundaries) |
| `warehouse` | `WarehouseSlotTest` | Slot stock handling, capacity, allowed item |
| `mission` | `PlayerMissionTest` | Mission progress, completion, claiming |
| `mapview` | `RoadGraphTest` | Road graph lookup, A* path-finding, path simplification |

---

### Integration Tests

**Package:** `de.rolandsw.schedulemc.integration` — 3 test files, 28 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `EconomyIntegrationTest` | Scenarios: new-player journey, trading, multi-player, save/load persistence, overdraft prevention, mass transactions, admin operations |
| `NPCIntegrationTest` | Scenarios: merchant interaction, police chase/backup/raid, NPC salary, stealing minigame, schedule, knock-out, personality |
| `ProductionChainIntegrationTest` | Scenarios: tobacco production, multiple plant types, quality degradation, harvest/processing, packaging sizes, NBT persistence |

Integration tests use more complex setup and test system boundaries.

---

### Command Tests

**Package:** `de.rolandsw.schedulemc.commands` — 1 test file, 18 tests

| Test Class | Coverage Area |
|-----------|---------------|
| `CommandExecutorTest` | Player/source/admin command execution, permission levels, error handling |

---

## Code Coverage

### JaCoCo Configuration

```groovy
jacocoTestReport {
    reports {
        xml.required = true     // For CI/CD
        html.required = true    // For human review
    }
}

jacocoTestCoverageVerification {
    violationRules {
        rule {
            limit {
                minimum = 0.60  // 60% overall
            }
        }
        rule {
            element = 'CLASS'
            includes = ['de.rolandsw.schedulemc.util.*']
            limit {
                counter = 'LINE'
                minimum = 0.80  // 80% line coverage for utility classes
            }
        }
    }
}
```

### Coverage Reports

After running `./gradlew jacocoTestReport`:

| Report | Location |
|--------|----------|
| HTML report | `build/reports/jacoco/test/html/index.html` |
| XML report | `build/reports/jacoco/test/jacocoTestReport.xml` |

### Coverage Exclusions

Classes excluded from the JaCoCo report (see `jacocoTestReport` in `build.gradle`):
- `**/generated/**` — generated code
- `**/*Event*.class` — Minecraft event handlers
- `**/client/gui/**` — GUI classes
- `**/blockentity/**` — block entities

---

## Writing New Tests

### Test Naming Convention

```
MethodName_StateUnderTest_ExpectedBehavior
```

Examples:
- `testGetBalance_NewWallet_ReturnsZero`
- `testSetBalance_NegativeValue_ClampsToZero`
- `testRemoveMoney_ExactAmount`

### Test Structure (AAA Pattern)

```java
@Test
void testMethodName_Condition_ExpectedResult() {
    // Arrange (Given)
    UUID playerUUID = UUID.randomUUID();
    // ... set up state

    // Act (When)
    ResultType result = systemUnderTest.methodUnderTest(args);

    // Assert (Then)
    assertThat(result).isNotNull();
    assertThat(result).isEqualTo(expectedValue);
}
```

### Test Class Template

```java
package de.rolandsw.schedulemc.mypackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MyManagerTest {

    @Mock
    private DependencyClass dependency;

    @InjectMocks
    private MyManager systemUnderTest;

    @BeforeEach
    void setUp() {
        // Optional: additional setup
    }

    @Test
    void testHappyPath_ValidInput_ReturnsExpected() {
        // Arrange
        when(dependency.getSomeValue()).thenReturn("mocked");

        // Act
        String result = systemUnderTest.doSomething("input");

        // Assert
        assertThat(result).isEqualTo("expected");
        verify(dependency).getSomeValue();
    }

    @Test
    void testNullInput_ThrowsIllegalArgument() {
        assertThatThrownBy(() -> systemUnderTest.doSomething(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("null");
    }
}
```

---

## Mocking Forge and Minecraft Classes

Because ScheduleMC runs in Forge, many classes have Minecraft dependencies. Use these patterns:

### Mocking MinecraftServer

```java
@Mock
private MinecraftServer server;

@Mock
private PlayerList playerList;

@BeforeEach
void setUp() {
    when(server.getPlayerList()).thenReturn(playerList);
}
```

### Mocking ServerPlayer (Player)

```java
@Mock
private ServerPlayer player;

@BeforeEach
void setUp() {
    UUID testUUID = UUID.randomUUID();
    when(player.getUUID()).thenReturn(testUUID);
    when(player.getDisplayName()).thenReturn(Component.literal("TestPlayer"));
}
```

For tests that need real Vanilla objects (e.g. `ItemStack`), call `TestEnvironment.init()` (or `MinecraftTestBootstrap`) in a `@BeforeAll` — see `EconomyManagerTest`, `CommandExecutorTest` and `EventHelperTest`.

### Testing Without Forge Context

Many manager classes are designed to be Forge-independent in their core logic. Extract business logic into pure Java methods and test those directly.

```java
// Good: pure logic testable without Forge
public double calculateLoanPayment(double principal, double rate, int days) {
    return (principal * (1 + rate)) / days;
}

// Bad: Forge-dependent code mixed into business logic
public void processLoan(ServerPlayer player) {
    double payment = (getLoanAmount(player) * 1.1) / 14; // can't mock this easily
    EconomyManager.getInstance().withdraw(player.getUUID(), payment); // static call
}
```

---

## CI/CD Pipeline

Tests run automatically on every push via GitHub Actions.

**File:** `.github/workflows/ci.yml`

### Pipeline Steps

The workflow (`CI/CD Pipeline`) runs on pushes to `main`, `master`, `develop`, `claude/**` and on pull requests to `main`, `master`, `develop`. Single job `build-and-test` on `ubuntu-latest`:

1. Checkout, set up Temurin JDK 17 with Gradle cache
2. `scripts/toolchain_check.sh` — toolchain preflight
3. `scripts/run_gradle_tests.sh build --no-daemon` — full build
4. `scripts/repo_hygiene_check.sh` — repository hygiene check
5. `scripts/quality_guard.sh` — baseline regression check
6. `scripts/generate_repo_metrics.sh` — regenerate `docs/REPO_METRICS.md`
7. `scripts/run_gradle_tests.sh test --no-daemon` — unit tests (must pass)
8. Integration tests (`--tests "*.integration.*"`, `continue-on-error`)
9. Upload test results (`build/reports/tests/test/`, 30 days)
10. `./gradlew jacocoTestReport` (`continue-on-error`) and upload of `build/reports/jacoco/test/html/`
11. `./gradlew jacocoTestCoverageVerification` (`continue-on-error`)
12. Archive `build/libs/*.jar` (7 days)

SpotBugs, PMD and Checkstyle are **not** part of the CI workflow (a commented-out `code-quality` job is a placeholder).

### Build Status

| Check | Threshold | Fails Build? |
|-------|-----------|-------------|
| Unit tests | All must pass | Yes |
| Coverage (overall) | ≥ 60% | No (`continue-on-error` in CI; only run explicitly, not part of `check`) |
| Coverage (util) | ≥ 80% line | No (`continue-on-error` in CI; only run explicitly, not part of `check`) |
| SpotBugs / PMD | Reports only | No (`ignoreFailures = true`, not run in CI) |

---

## Static Analysis

### SpotBugs

SpotBugs (plugin 6.0.9, tool 4.8.3) is run locally via (not part of CI; `ignoreFailures = true`):

```bash
./gradlew spotbugsMain
```

**Report:** `build/reports/spotbugs/main.html`

Exclusion config: `spotbugs-exclude.xml`. Only the `main` source set is analysed.

### PMD

PMD (tool 6.55.0, `ignoreFailures = true`) checks code style and common issues:

```bash
./gradlew pmdMain
```

**Report:** `build/reports/pmd/main.html`

Rules configured in: `pmd-ruleset.xml`

### Repository Quality Guard (custom)

For lightweight preflight checks before full Gradle runs:

```bash
bash scripts/quality_guard.sh
```

This guard currently tracks:
- empty catch blocks in `src/main/java`
- `catch (... ignored)` bindings in `src/main/java` (regression baseline)
- comment-only catch handlers in `src/main/java` (regression baseline)
- `Thread.sleep(...)` usage in main sources
- direct `new Thread(...)` usage in main sources

Current baseline target is strict zero for all five indicators (see `scripts/quality_baseline.env`).

---

## Troubleshooting Test Failures

### Gradle fails with `Unsupported class file major version 69`

**Cause:** Gradle is being launched with a newer host JVM (e.g. Java 25), while this project/tooling path expects Java 17 runtime compatibility.

**Fix:**

1. Install Java 17 locally.
2. Run tests via the helper script:

```bash
bash scripts/run_gradle_tests.sh
```

3. If auto-detection fails, set one of the env vars explicitly:

```bash
JAVA17_HOME=/path/to/jdk17 bash scripts/run_gradle_tests.sh
```

### Tests fail with `ClassNotFoundException` for Minecraft classes

**Cause:** Test is trying to instantiate a Minecraft class without Forge context.

**Fix:** Mock the class instead of instantiating it directly.

```java
// Wrong
new ServerPlayer(...) // requires full Minecraft bootstrap

// Right
@Mock ServerPlayer player;
```

### Tests fail with `NullPointerException` in static manager

**Cause:** A static singleton (like `ScheduleMCAPI.getInstance()`) is not initialized in test context.

**Fix:** Use `@Mock` for the API and inject it, or use Mockito's static mocking:

```java
try (MockedStatic<ScheduleMCAPI> mocked = mockStatic(ScheduleMCAPI.class)) {
    ScheduleMCAPI mockAPI = mock(ScheduleMCAPI.class);
    mocked.when(ScheduleMCAPI::getInstance).thenReturn(mockAPI);

    // ... test code that uses ScheduleMCAPI.getInstance()
}
```

### Coverage verification fails

**Cause:** New code added without corresponding tests.

**Fix:** Add tests for the new code. Use `./gradlew jacocoTestReport` and open the HTML report to see which lines are uncovered.

### Mockito strict stubbing violations

**Cause:** `@ExtendWith(MockitoExtension.class)` uses strict stubbing by default. Any unused `when(...)` call fails.

**Fix:** Either remove the unused stub, or use `lenient()`:

```java
lenient().when(mock.method()).thenReturn(value);
```

### Forge event tests

**Cause:** Forge events require the event bus to be active.

**Fix:** Test event handlers by calling them directly rather than going through the event bus:

```java
// Direct invocation (preferred for unit tests)
handler.onPlayerJoin(mockEvent);

// rather than going through MinecraftForge.EVENT_BUS
```

---

## Dokumentationsstatus

- Zuletzt gegen den aktuellen Repository-Stand abgeglichen am **2026-12-04**.
- Diese Datei wurde im Rahmen der Vollständigkeits-Aktualisierung überarbeitet.
- Referenz für Live-Metriken: `docs/REPO_METRICS.md` (neu generiert).

