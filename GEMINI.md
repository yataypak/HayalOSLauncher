# HayalOS Launcher — Gemini CLI Instructions

## Project purpose
HayalOS Launcher is a Kotlin/Android TV-first launcher. Preserve the existing product identity and established UI unless the issue explicitly requests a visual change. Support Android TV remotes and touch devices where applicable.

## Repository workflow
- The default integration branch is `main`.
- For every task, inspect current code and existing repository instructions before editing.
- Work on a separate task branch. Never commit directly to `main`.
- Open a pull request targeting `main`; never merge it.
- Keep changes focused. Do not reformat or rewrite unrelated files.
- Update `PROJECT_STATUS.md` and `docs/ROADMAP_MASTER.md` when the task materially changes project status or roadmap scope.

## Product constraints
- Do not reintroduce Okey. The user explicitly excluded it.
- Do not add copyrighted ROMs, commercial game assets, or other unlicensed content. Retro content must be legally redistributable or homebrew with a compatible license.
- Keep TV remote, gamepad, mouse, and touch input behavior compatible when changing games or navigation.
- Avoid unsolicited redesigns. Preserve existing launcher and player layouts unless requested.
- Do not add paid services or dependencies where a free, suitable option exists.

## Engineering requirements
- Read the relevant implementation and tests before changing code.
- Prefer the smallest safe implementation; follow existing Kotlin, Gradle, and Compose patterns.
- Add regression tests for bug fixes and behavior changes when practical.
- Run the narrowest relevant tests first, then relevant Gradle checks/builds. Do not claim a test passed unless its command completed successfully.
- Inspect the final diff for accidental changes, generated files, credentials, and API keys.
- Never print or commit secrets, keystores, signing files, or local configuration.
- If a task is ambiguous in a way that changes product behavior, ask for clarification rather than guessing.
- Report what changed, what was tested, exact failures, and any remaining device-testing requirements in Turkish.
