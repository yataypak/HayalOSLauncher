# HayalOS Launcher — Copilot Coding Agent Instructions

## Repository rules
- Repository: yataypak/HayalOSLauncher.
- The production branch is `main`. Never push directly to `main`; work on a dedicated branch and open a Pull Request.
- Read `PROJECT_STATUS.md`, `docs/ROADMAP_MASTER.md`, and relevant sections of `docs/TECHNICAL_AUDIT.md` before choosing work.
- Work on one small, independently verifiable roadmap item per PR. Do not start unrelated refactors.
- Do not overwrite user-approved UI or remove existing features to make a build pass.
- Do not add copyrighted ROMs, game assets, proprietary app binaries, or unlicensed content. Prefer source projects with compatible open-source licenses and preserve attribution.
- Do not add Okey, Pişti, or Batak features; these are not part of the current Games Center scope.
- Do not change signing keys, package ID, release tags, updater channels, secrets, or release publishing behavior.
- Never expose secrets, keystores, tokens, passwords, or private user data in logs or commits.

## Android/TV quality requirements
- Support Android 8+ (minSdk 26) and preserve Android TV / TV Box usability.
- Test navigation with D-pad/TV remote, gamepad, mouse, and touch wherever relevant.
- Preserve focus visibility and predictable Back/OK behavior.
- Check phone, tablet, portrait, landscape, and TV layouts for overflow and overlap.
- Keep Turkish UI copy consistent with the existing app.
- Avoid adding placeholder controls or fake content. Every new control must work.
- Avoid introducing new permissions unless strictly necessary and documented.

## Implementation workflow
1. Confirm the issue is still open and reproduce/locate the current implementation.
2. Inspect related code and tests before editing.
3. Implement the smallest complete fix; add/update tests when practical.
4. Run relevant Gradle checks. At minimum use the repository's existing CI build task; run unit/instrumentation tests when the environment supports them.
5. Report exact commands and outcomes. Never claim a device test was performed unless it actually was.
6. Update `docs/ROADMAP_MASTER.md` and `PROJECT_STATUS.md` only when the work changes project status; record commit/PR and CI evidence.
7. Open a PR to `main` with a concise summary, test evidence, risks, and any device checks still required.

## Definition of done
- The requested behavior is implemented, not merely represented by a UI card.
- No known regression is introduced.
- CI is green, or the exact blocker is documented.
- Required real-device verification is clearly marked pending when it cannot be performed in CI.
- The PR does not merge itself. Human review/approval is required for changes to `main`.
