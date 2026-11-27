# Testing strategy

## Current stack

- JUnit4 for deterministic model and coordinate tests.
- `SavedStateHandle` tests for selection and filter restoration.
- Robolectric + Espresso for XML View behavior without a device.
- Roborazzi for local screenshot regression tests on Windows.
- JaCoCo for JVM test coverage, with a non-empty-report check and regression
  baselines of 20% line and 15% branch coverage for this UI-heavy app.
- Pure `SeatLegendView` Canvas rendering is excluded from JaCoCo because Robolectric's
  sandbox classloader cannot attribute it; the light/dark portrait/landscape goldens
  are its required regression evidence instead.
- Android lint and debug APK assembly as release gates.

The app has no database, network client, dependency-injection container, or external service. Hilt and mocking frameworks are intentionally omitted because they would not improve test isolation for the current codebase.

## Commands

Run every local gate:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

Run individual checks:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat verifyRoborazziDebug
.\gradlew.bat lintDebug
.\gradlew.bat jacocoTestReport
.\gradlew.bat assembleDebug
```

Record screenshot baselines only after reviewing the rendered UI:

```powershell
.\gradlew.bat recordRoborazziDebug
```

Golden images are stored in `app/src/test/screenshots`. Comparison output is generated under `app/build/outputs/roborazzi-comparison`.

If a stable emulator or device is connected, run instrumented checks separately:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1 -Connected
```

## Required scenarios

- World-to-screen and screen-to-world remain inverse operations.
- Focal zoom keeps the same world point under the two-finger focus.
- Seat IDs remain unique and all geometry remains inside world bounds.
- Selection and filters restore from `SavedStateHandle`.
- Compact legend stays visible in purpose-built whitespace without covering seats.
- Legend can collapse to a 48dp edge control, auto-collapses for map transforms, and
  preserves its expanded state across activity recreation.
- Filter state survives activity recreation.
- Portrait and landscape golden screenshots remain intentional.
- Portrait-to-landscape recreation keeps selection and filter state without a view-state
  class mismatch or process crash.
- Light and dark theme goldens verify both the XML surfaces and custom Canvas palette.
- Landscape starts with the whole room visible and no required pan, keeps movie/session
  information separate from the tool rail, then focuses a seat to at least 32dp before
  selection; its right-side ticket summary panel toggles independently.
- Lint reports zero errors and the debug APK builds successfully.

## Evidence policy

Passing source inspection is not proof that runtime behavior works. Final reports must distinguish:

- Local JVM/UI gates that passed.
- Screenshot gates that passed against tracked goldens.
- Connected-device gates that passed.
- Gates skipped because a device, emulator, permission, or external service was unavailable.

