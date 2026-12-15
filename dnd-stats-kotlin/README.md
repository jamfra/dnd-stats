# dnd-stats-kotlin

[![Kotlin CI](https://github.com/jamfra/dnd-stats/actions/workflows/kotlin.yml/badge.svg?branch=main)](https://github.com/jamfra/dnd-stats/actions/workflows/kotlin.yml)

Kotlin implementation of the D&D 5e character statistics and character sheet service, built with Clean (hexagonal) Architecture. One Kotlin Multiplatform core is shared by a Ktor web server and an Android app.

## Tech Stack

- **Language**: Kotlin 2.0.21 (Multiplatform), JVM 21
- **Build**: Gradle (Kotlin DSL), Android Gradle Plugin 8.7
- **Server**: Ktor 2.3.12 (Netty), `kotlinx.serialization` JSON, `kotlinx.html`, Logback
- **Android**: Jetpack Compose (Material 3), Navigation Compose, AndroidX ViewModel (minSdk 24, targetSdk 34)
- **Persistence**: SQLite via SQLDelight 2.0.2
- **Testing**: JUnit 5, `kotlin.test`, MockK, Ktor test host, `kotlinx-coroutines-test`, Konsist (architecture rules)
- **Static analysis**: detekt 1.23.7 with detekt-formatting

All plugin and library versions are defined once in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Modules

| Module | Type | Contents |
|---|---|---|
| `:shared` | Kotlin Multiplatform (JVM + Android) | `domain`, `usecases`, `gateways`, SQLDelight schema |
| `:server` | Kotlin/JVM, Ktor | HTTP routes, HTML views, JSON responses (`presentation`) |
| `:androidApp` | Android application | Compose screens and ViewModels (`android.ui`) |

```
dnd-stats-kotlin/
├── shared/src/
│   ├── commonMain/kotlin/com/dndstats/
│   │   ├── domain/        # Entities, value objects, 5e rules, validation (Character, AbilityScores, Weapon…)
│   │   ├── usecases/      # CharacterStore port, options, shared helpers; one class per workflow in
│   │   │                  # character/, sheet/, weapons/, features/, items/, play/, combat/, rest/, log/
│   │   └── gateways/      # SqlDelightCharacterStore, InMemoryCharacterStore
│   ├── commonMain/sqldelight/
│   │   ├── com/dndstats/gateways/db/   # .sq tables/queries and .sqm migrations
│   │   └── databases/                  # Schema snapshots (1.db, 2.db, …) for migration verification
│   ├── jvmMain/           # createJvmCharacterStore (JDBC SQLite driver)
│   ├── androidMain/       # createAndroidCharacterStore (Android SQLite driver)
│   ├── commonTest/        # Domain tests, CharacterStoreContractTest
│   └── jvmTest/           # Use case tests, SQLDelight tests, Konsist architecture tests
├── server/src/
│   ├── main/kotlin/com/dndstats/
│   │   ├── Application.kt               # Entrypoint and composition root
│   │   └── presentation/                # Routes, views/, responses/, error text, status pages
│   └── test/                            # Ktor integration tests, architecture tests
├── androidApp/src/
│   ├── main/kotlin/com/dndstats/android/
│   │   ├── DndStatsApplication.kt       # Wires the Android store; StrictMode in debug
│   │   ├── AppContainer.kt              # Use cases shared by all ViewModels
│   │   └── ui/                          # Navigation, screens, ViewModels, shared components
│   └── test/                            # ViewModel tests, architecture tests
└── config/detekt/detekt.yml
```

## Architecture

Dependencies point inwards only. Konsist tests in each module enforce these rules, so `./gradlew check` fails if they are broken.

- **Domain** depends on nothing. It owns the 5e rules and all validation, and reports invalid input as `Validated.Invalid` with typed errors such as `CharacterError` instead of throwing. Its terms are defined in the [domain glossary](docs/GLOSSARY.md).
- **Use cases** depend only on the domain. Each exposes a single `execute`, taking a nested `Input` (or nothing) and returning a nested `Output` sealed type. They map domain errors to their own error types (e.g. `CharacterInputError`) and never throw. The persistence port, `CharacterStore`, lives here.
- **Gateways** implement `CharacterStore` and may depend on domain and use cases. Every implementation must pass `CharacterStoreContractTest`.
- **Presentation** (`:server` and `:androidApp`) depends only on use cases, never on domain or gateways. Only the composition roots (`Application.kt`, `DndStatsApplication`) create gateways. Presenters turn use case errors into user-facing text.
- **Android ViewModels** don't depend on Compose, take ids as `Uuid` (parsed once in navigation), and run use cases on an injected IO dispatcher. Every ViewModel has a test class.

## Getting Started

Requires JDK 21. The Android app also needs an Android SDK (API 34) and a device or emulator.

### Run the server

```bash
./gradlew :server:run
```

The server listens on `http://localhost:3000`.

### Run the Android app

With a device or emulator connected:

```bash
./gradlew :androidApp:installDebug
```

Debug builds enable `StrictMode`, which crashes the app on main-thread disk or network access.

### Test and verify

```bash
./gradlew check
```

This runs all unit, integration and architecture tests, Android screenshot tests, Android lint, detekt, and SQLDelight migration verification. CI runs `./gradlew check :androidApp:assembleDebug`.

Test reports:

- `shared/build/reports/tests/jvmTest/index.html`
- `server/build/reports/tests/test/index.html`
- `androidApp/build/reports/tests/testDebugUnitTest/index.html`

Use `./gradlew detekt -PdetektAutoCorrect` to apply detekt's formatting fixes.

Android screenshot tests (Roborazzi on Robolectric) compare the Ledger screens against the baselines in `androidApp/src/test/screenshots/`. After an intended visual change, re-record with `./gradlew :androidApp:recordRoborazziDebug`, then review and commit the updated images. A failed comparison writes `*_compare.png` diffs next to the baselines.

## Persistence

Characters and their weapons are stored in SQLite through SQLDelight (`SqlDelightCharacterStore`). Foreign keys must be enabled on the driver so that deleting a character cascades to its weapons. The store checks this on its first database call.

- **Server**: `dnd_stats.db`, relative to the working directory (`server/` when started with `./gradlew :server:run`). Override with the `DND_STATS_DB_PATH` environment variable.
- **Android**: `dnd_stats.db` in the app's private database directory.
- **Tests**: `InMemoryCharacterStore`, or SQLDelight on an in-memory JDBC driver. `InMemoryCharacterStore` is not thread-safe and is for tests only.

Schema changes need a migration (`N.sqm` in `shared/src/commonMain/sqldelight/com/dndstats/gateways/db/`) and a new schema snapshot from `./gradlew :shared:generateCommonMainDndStatsDatabaseSchema`. `./gradlew check` verifies that the migrations produce the current schema.

## API Specification

Most pages respond with HTML or JSON depending on the `Accept` header. Form submissions use `application/x-www-form-urlencoded` and redirect (`302 Found`) on success.

### Characters

| Method | Path | Description |
|---|---|---|
| `GET` | `/` | Character list, oldest first. HTML, or a JSON array when `Accept: application/json` |
| `GET` | `/createCharacter` | Character creation form (HTML) |
| `POST` | `/createCharacter` | Create a character, redirect to `/character/{id}` |
| `GET` | `/character/{id}` | Character sheet. HTML when `Accept` includes `text/html`, otherwise JSON |
| `GET` | `/character/{id}/edit` | Edit form, pre-filled (HTML) |
| `POST` | `/character/{id}/edit` | Update a character, redirect to `/character/{id}` |
| `GET` | `/character/{id}/delete` | Delete confirmation page (HTML) |
| `POST` | `/character/{id}/delete` | Delete a character and its weapons, redirect to `/` |

Character form fields: `name`, `species`, `characterClass`, `level`, `strength`, `dexterity`, `constitution`, `intelligence`, `wisdom`, `charisma`, and optional `armourClassOverride`.

### Weapons

| Method | Path | Description |
|---|---|---|
| `GET` | `/character/{id}/weapons/new` | Add weapon form (HTML) |
| `POST` | `/character/{id}/weapons/new` | Add a weapon, redirect to `/character/{id}` |
| `GET` | `/character/{id}/weapons/{weaponId}/edit` | Edit weapon form, pre-filled (HTML) |
| `POST` | `/character/{id}/weapons/{weaponId}/edit` | Update a weapon, redirect to `/character/{id}` |
| `POST` | `/character/{id}/weapons/{weaponId}/delete` | Delete a weapon (unequipping it if equipped), redirect to `/character/{id}` |
| `POST` | `/character/{id}/weapons/{weaponId}/equip` | Equip a weapon, replacing any equipped one, redirect to `/character/{id}` |
| `POST` | `/character/{id}/weapons/unequip` | Unequip the equipped weapon, redirect to `/character/{id}` |

Weapon form fields: `name`, `diceCount`, `dieSize`, `damageType`, `ability`, `magicBonus`, and `proficient` (`true`/`on` when checked).

### Character sheet JSON

```json
{
  "name": "Aria",
  "species": "Elf",
  "level": 3,
  "characterClass": "Paladin",
  "proficiencyBonus": 2,
  "abilityScores": {
    "strength": { "score": 16, "modifier": 3, "savingThrow": 3, "proficient": false }
  },
  "hitpoints": 28,
  "armourClass": 18,
  "armourClassOverride": 18,
  "equipped": {
    "weaponId": "…",
    "name": "Longsword",
    "attackBonus": 6,
    "damageDice": "1d8",
    "damageBonus": 4,
    "damageType": "slashing"
  },
  "weapons": [
    {
      "id": "…",
      "name": "Longsword",
      "diceCount": 1,
      "dieSize": 8,
      "damageDice": "1d8",
      "damageType": "slashing",
      "ability": "Strength",
      "magicBonus": 1,
      "proficient": true
    }
  ]
}
```

`abilityScores` contains all six abilities (shortened above). `equipped` is `null` when no weapon is equipped.

### Errors

| Status | When | Body |
|---|---|---|
| `400 Bad Request` | Missing or malformed id in the path | `Invalid character id` / `Invalid weapon id` |
| `400 Bad Request` | Form validation failed | HTML form re-rendered with errors, or JSON `{ "errors": [ … ] }` |
| `404 Not Found` | Unknown character or weapon | HTML page with a link to `/`, or JSON `{ "error": "No character with id: <uuid>" }` |
| `500 Internal Server Error` | Unhandled exception | JSON `{ "error": "Internal server error" }` |

## Rules Implemented

- Ability modifier: `floor((score - 10) / 2)`
- Proficiency bonus: +2 at levels 1–4, rising by 1 every 4 levels to +6 at 17–20
- Saving throws: modifier, plus proficiency bonus for the class's two proficient saves
- Hit points: full hit die + CON modifier at level 1, then `hitDie / 2 + 1` + CON modifier per level (minimum 1 per level)
- Armour class: 10 + DEX modifier, unless an override is set
- Attack bonus (equipped weapon): weapon ability modifier + proficiency bonus (if proficient with the weapon) + magic bonus
- Damage (equipped weapon): weapon dice + weapon ability modifier + magic bonus

## Differences from the TypeScript Implementation

- `GET /character/{id}` returns the sheet directly rather than inside a `{ "success": true, "value": { "sheet": … } }` wrapper.
- The character class field is `"characterClass"` (TypeScript uses `"class"`).
- Invalid and unknown ids return explicit 400 and 404 responses.

## Licences

The condition summaries shown in the Android app paraphrase rules from the System Reference Document 5.1 ("SRD 5.1") by Wizards of the Coast LLC, available at https://dnd.wizards.com/resources/systems-reference-document. The SRD 5.1 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.
