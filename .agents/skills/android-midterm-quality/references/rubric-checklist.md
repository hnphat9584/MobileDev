# Rubric and evidence checklist

Read this file for rubric audits, final handoffs, and release-readiness checks.

## Canvas, layout, and performance - 25%

- 150-250 objects are drawn on one Canvas; the current target is 182 seats.
- Zones, labels, screen, aisles, and default overview are recognizable.
- Available, selected, booked, and locked states use more than color alone.
- Heavy graphics objects are reused rather than allocated per frame.
- Performance claims require direct observation or an Android Profiler trace.

## Interaction and coordinates - 25%

- Pan is bounded so the map cannot be moved entirely off screen.
- Pinch zoom preserves the world point under the focal point and respects min/max scale.
- Screen/world conversions are inverse within floating-point tolerance.
- Hit-testing remains correct after combined pan and zoom and near object edges.

## Features and UX - 20%

- Legend is accessible without significantly obscuring the map.
- A visible filter can be applied and cleared; unmatched seats are handled consistently.
- Reset View animates the transform without clearing selection or filters.
- Bottom Sheet expands, scrolls, locates seats, removes selections, and never duplicates entries.
- Empty and unavailable-seat interactions provide clear feedback.

## Architecture and state - 15%

- Models, render logic, and state management remain separated.
- Canvas and Bottom Sheet use the same state source.
- Selection and filters survive activity recreation.
- Portrait and landscape layouts remain usable.

## Code quality and stability - 10%

- Unit/UI tests, screenshot verification, lint, coverage generation, and APK assembly pass.
- No secrets, machine-specific source paths, fake fallbacks, placeholders, or unexplained warnings are introduced.
- Edge cases include duplicate selection, booked/locked seats, zero filter results, and rapid state changes.

## Submission process - 5%

- README documents architecture, coordinate formulas, hit-testing, performance, running, and AI use.
- Git history has meaningful commits created during genuine work; never fabricate history retroactively.
- A 1-5 minute video demonstrates every required interaction and state restoration.
- Repository and video links are tested from an unauthenticated context before submission.

## Completion rule

A rubric item is one of:

- **Verified:** supported by an automated test, build output, trace, or direct observation.
- **Implemented, not verified:** code exists but the required runtime evidence is unavailable.
- **Missing:** implementation or evidence is absent.

Do not collapse the latter two into “done.”
