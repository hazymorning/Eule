# Decisions

Each entry: date, decision, reason, alternatives considered, evidence.

## 2026-11-30 Notes location
Not running as a project, so notes live on the never-merged `workspace` branch (local worktree /home/user/Eule-workspace) per brief section 2.

## 2026-11-30 The brief is the attached file
The /goal referred to "the brief in my next message"; the brief was attached to the same message. Reading: that file is the brief.

## 2026-11-30 Push target
The brief permits pushing to `dev` (and `workspace` for notes) only. The session's default branch `claude/apk-acceptance-report-jbh44x` is not used; the brief's explicit instruction governs.

## 2026-11-30 How design directions and the specification are rendered
Directions (phase 1, step 2) are rendered as HTML/CSS mockups at phone viewport through the preinstalled Chromium, fed with the lab instances' fixture data. Reason: four or more directions must be produced in parallel, and the sandbox allows one Gradle build at a time; HTML renders need no Gradle and iterate in seconds. The specification itself lives as code (tokens and components in `:design`, debug-only catalog with screen specimens) and every critique round looks at catalog renders from the harness, so the spec that passes critique is the Compose one, not the mockups.
Alternatives: directions in Compose through the harness (serialised on Gradle, several times slower); Figma-like tools (none available).

## 2026-11-30 Keystore and release route (provisional, blocked on GitHub access)
Plan: the release workflow creates the keystore once in CI and keeps it as an asset of a draft release (visible only to accounts with write access), signs from there on later runs. Reason: the sandbox is not durable and cannot set repository secrets; a draft release is private, durable and never committed. Fallback: repository secrets set by the owner.

## 2026-11-30 Third-party screenshots stay local
Reference screenshots (IKEA, Apple, Hue, Home Assistant) are kept in ignored folders in the sandbox, not committed: the repository is public. 25 IKEA screenshots reached the pushed history of `workspace` (commit 5b6d7dd) before this rule; they were removed in the next commit, and the whole `workspace` branch is listed for deletion in the handover. No force push was used.
