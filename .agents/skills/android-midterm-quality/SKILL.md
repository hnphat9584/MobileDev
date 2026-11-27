---
name: android-midterm-quality
description: Verify or review the Cinema Spatial Map Android midterm against its rubric and evidence gates. Use for implementation handoffs, rubric audits, anti-slop checks, test verification, or release readiness in this repository; do not use for unrelated Android projects.
---

# Android Midterm Quality

Keep the audit scoped to this repository and its Interactive Spatial Map assignment.

## Workflow

1. Read the repository `AGENTS.md` and preserve its Windows-only constraint.
2. For a rubric audit, final handoff, or release-readiness check, read [references/rubric-checklist.md](references/rubric-checklist.md).
3. Inspect the current diff and identify which rubric areas the change can affect.
4. Add or update tests for changed coordinate math, state transitions, filters, or layout behavior.
5. Run `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1` from the repository root.
6. Review the generated `build/verification/verification-report.md` and relevant HTML reports.
7. Report each gate as passed, failed, or skipped. Never turn a skipped gate into a pass.

Use `-Connected` only when a stable Windows emulator or physical device is available. Use `-SkipScreenshots` only when the user accepts that screenshot regression was not verified.

## Evidence rules

- A source review is not proof that the app builds or runs.
- A successful APK build is not proof that gestures or state synchronization work.
- Do not claim runtime, accessibility, performance, security, or orientation behavior without the corresponding test, trace, or direct observation.
- Do not re-record screenshot goldens solely to silence a failure. Inspect the visual diff and explain the intended change first.
- Preserve failures and blockers in the final report; do not silently retry into a different scope.
- Keep changes proportional to the rubric. Do not add APIs, databases, authentication, or unrelated architecture.

## Handoff

Summarize:

- affected rubric areas;
- commands run and observed results;
- screenshot golden changes, if any;
- connected-device status;
- remaining manual checks, video work, and submission blockers.
