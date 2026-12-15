# dnd-stats-kotlin

D&D 5e character sheets. Kotlin Multiplatform core (`:shared`) used by a Ktor server (`:server`) and an Android app (`:androidApp`). See README.md for commands, routes and module layout.

## Definition of done

- `./gradlew check :androidApp:assembleDebug` passes (the same command CI runs). Read the Gradle result line; don't assume success from filtered output.
- New behaviour has tests. Domain and use case changes are tested in `:shared`; routes have Ktor integration tests in `:server`; ViewModels have tests in `:androidApp`.
- Don't add entries to any `detekt-baseline.xml`. Fix the finding instead (split long functions, wrap long lines).

## Layers and dependencies

Konsist tests enforce these rules (`*ArchitectureTest`, `SharedConventionsTest`, `AndroidArchitectureTest`).

| Package | May depend on |
|---|---|
| `com.dndstats.domain` | nothing (no frameworks, no other layers) |
| `com.dndstats.usecases` | domain |
| `com.dndstats.gateways` | domain, usecases |
| `com.dndstats.presentation` (`:server`) | usecases only |
| `com.dndstats.android.ui` | usecases only |

- Only the composition roots create gateways: `server/.../Application.kt` and `androidApp/.../DndStatsApplication.kt`.
- The `CharacterStore` port lives in `usecases`, not `gateways`.

## Domain

- Domain terms are defined in `docs/GLOSSARY.md`. Use them in code, and update the glossary when you add or rename a domain concept.
- All validation lives in the domain. Factories return `Validated<T, E>` with a sealed error type (e.g. `CharacterError`) and collect every error, not just the first.
- Constructors `require` valid state as a backstop. Callers go through the validating factory.
- The domain never generates ids (`Uuid.random()` is banned there); use cases and stores do.

## Use cases

- One class per workflow with a single public `execute`. It takes a nested `Input` (or nothing) and returns a nested `Output` sealed interface (or nothing).
- A use case that reads then writes runs inside `store.atomically { }` (the `change` and `play` helpers already do).
- Use cases never `throw` and define no exception types. Outcomes such as not found or invalid are `Output` cases.
- Map domain errors to use case error types (`CharacterError` → `CharacterInputError`) so presentation never sees the domain.
- Outputs expose ids as `Uuid`, not `String`.
- Every use case has a `<Name>Test` class.

## Gateways and persistence

- Every `CharacterStore` implementation has a `<Name>Test` extending `CharacterStoreContractTest`.
- Constructors must not do I/O. On Android the store is built on the main thread, and StrictMode crashes debug builds on disk access.
- SQLDelight schema changes need:
  1. a new migration `shared/src/commonMain/sqldelight/com/dndstats/gateways/db/N.sqm`
  2. the matching change to the `.sq` files
  3. a new schema snapshot: `./gradlew :shared:generateCommonMainDndStatsDatabaseSchema`
  `verifyMigrations` runs in `check` and fails if any of these are missing.
- Drivers must have foreign keys enabled; weapons cascade-delete with their character.

## Presentation

- User-facing error text belongs to presenters (`server/.../presentation/ErrorMessages.kt`, `androidApp/.../ui/ErrorMessages.kt`), not the domain or use cases.
- Server: HTML views live in `presentation/views`, JSON DTOs in `presentation/responses`. Routes negotiate HTML vs JSON from the `Accept` header. Form fields use the helpers in `views/FormFields.kt`.
- Android:
  - Parse ids from navigation arguments once, in `DndStatsApp.kt`, and pass `Uuid` to ViewModels.
  - ViewModels must not import Compose. They expose a `StateFlow` UI state and run use cases with `withContext(ioDispatcher)`, where the dispatcher is a constructor parameter defaulting to `Dispatchers.IO`.
  - ViewModel tests use `IoDispatcherGuard` to fail on store access off the IO dispatcher.
  - Reuse `ui/components/FormComponents.kt` for form UI.

## Dependencies

- Declare every plugin and library in `gradle/libs.versions.toml` and reference it through `libs.*` aliases. Build files contain no version strings.
- In the root `subprojects { }` block, `libs` resolves against the subproject. Read catalog entries into a top-level `val` first.

## Style

- No code comments or KDoc unless something genuinely needs explaining.
- Functions stay under 60 lines (detekt `LongMethod`), lines under 140 characters.
- Follow the existing test shapes:
  - Use case tests mock `CharacterStore` with MockK.
  - ViewModel and server integration tests run real use cases on `InMemoryCharacterStore`.
  - Test names are backtick sentences describing behaviour.
