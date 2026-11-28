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
- Hit-testing (`SeatHitTesterTest`):
  - A point inside a seat always selects that seat, even next to its right or bottom edge.
  - A point in a gap selects the nearest seat, within half the seat gap.
  - Aisles select nothing.
  - The same holds after pan/zoom round trips.
- Two quick taps on neighbouring seats both register (no double-tap merge).
- Seat IDs remain unique and all geometry remains inside world bounds.
- Combined filter: seat types are ORed, "Còn trống" is ANDed. The sold-out couple zone makes "Đôi + Còn trống" a zero-result filter that shows the no-result state.
- Selection and filters restore from `SavedStateHandle`.
- The header sun/moon toggle switches light/dark, keeps selection and filter (activity
  recreation), keeps the current map transform within 0.5px, removes its snapshot overlay after
  the crossfade, and restores the choice on the next launch.
- On a Pixel 7 emulator, switch light/dark repeatedly in portrait and landscape while recording
  consecutive frames; no empty black frame may appear between the old snapshot and the new theme.
- Clearing the filter keeps the selection.
- Applying, removing, or combining filters never changes the current map transform in portrait or
  landscape; a user inspecting the couple-seat zone remains at the same zoom and pan position.
- Rotation does not crash and keeps selection, filter and the sheet/inspector state:
  - portrait to landscape;
  - landscape to portrait to landscape.
- Layouts never reuse an id for different view classes between orientations.
- Reset View is disabled at the default transform. It becomes enabled after zoom/pan/focus and returns to the overview without clearing filters or selection.
- The portrait sheet expands to at most 60% of the screen height and restores its expanded state.
- Landscape:
  - It starts at a readable width (seats at least 22dp, room fitted between side margins, vertical pan allowed; the minimap shows while part of the room is out of view).
  - When zoomed out below 22dp seats, a tap focuses a seat to at least 32dp before selection.
  - Its floating inspector opens from, and collapses into, the "N ghế · total" pill.
- Booked/locked taps show the in-app notice (not a system Toast), which hides itself after 2.5s.
- Couple seats are numbered as pairs (K1-2 ... N15-16); all other seats singly (A1, F3).
- The entrance animation runs only on a fresh launch, never after rotation. Screenshot tests
  let animations finish and dispatch one pre-draw pass before capturing, so goldens show the
  settled frame.
- Portrait, landscape, light/dark, expanded-sheet and no-result goldens remain intentional.
- `portraitZoomedVip` keeps a fixed "Màn hình" direction label visible when the screen baseline is
  above the viewport; the pure coordinate predicate and reveal offset are covered by
  `CoordinateMathTest`. In portrait and landscape, tapping the label preserves scale and selection,
  reveals the screen baseline, and leaves the seat below it independently tappable. Reset still
  preserves that selection.
- The compact legend is present in both orientations at the overview and at scales below the
  default scale, hides while zoomed in, and reappears after Reset. In portrait it also hides once
  the sheet reaches half height. Tapping either compact legend opens the full popover, and rotation
  preserves the layout-appropriate state.
- Dark palette tests pin the approved background/surface/border tokens and verify WCAG contrast for
  primary text, secondary text, muted icons, and text on the primary action.
- Dark goldens intentionally include the one documented 7% cinema light-cone exception. All map
  goldens cover the rounded room surface, raised VIP/couple zones, and subtle floor-step lines.
- Lint reports zero errors and no `DrawAllocation`; the debug APK builds successfully.

## Evidence policy

Passing source inspection is not proof that runtime behavior works. Final reports must distinguish:

- Local JVM/UI gates that passed.
- Screenshot gates that passed against tracked goldens.
- Connected-device gates that passed.
- Gates skipped because a device, emulator, permission, or external service was unavailable.

