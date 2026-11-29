# Cinema Spatial Map agent guidance

## Environment

- Work on native Windows with PowerShell. Do not use WSL.
- Use the repository Gradle wrapper (`.\gradlew.bat`), Android Studio JBR, and the Windows Android SDK.
- Preserve the single-Canvas architecture: never replace seats with individual `View`, `Button`, or widget instances.

## Definition of done

- Do not claim a change is complete without fresh command output.
- Run `powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1` before handoff.
- If a gate cannot run, name the skipped gate and the exact blocker. A build-only result is not runtime verification.
- Keep mock-seat IDs unique and the total between 150 and 250.
- Any transform change must retain focal-point zoom, bounded pan, and screen-to-world hit-testing.
- Reset View must not clear filters or selections.
- Canvas and the portrait Bottom Sheet or landscape side panel must use the same state source
  and remain consistent across activity recreation.
- Do not add placeholders, fake links, fabricated test results, or unverified performance/security claims.

## Testing and documentation

- Testing strategy and commands: [docs/testing.md](docs/testing.md).
- Rubric audits and final handoffs should use `$android-midterm-quality` from the local `.agents/skills/android-midterm-quality` (kept out of git).
- Update tests when changing coordinate math, state transitions, filtering, or user-visible layouts.
- Review screenshot golden changes intentionally; never re-record them merely to make a failing test pass.

