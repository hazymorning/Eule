# State

Lead-maintained. One line per fact, newest first within each section.

## Environment
- Sandbox: 4 CPUs, 15 GB RAM. Workflow agents: 2 concurrent. One Gradle build at a time (use the lock described in `rules-for-agents.md`).
- Repository `hazymorning/Eule` is public. GitHub writes are blocked (git push 403, API "Resource not accessible by integration"); user asked to install the Claude GitHub App on the repository (2026-11-30). Until then everything is committed locally only: `dev` in /home/user/Eule, `workspace` in /home/user/Eule-workspace.
- Commit identity: hazymorning <302314336+hazymorning@users.noreply.github.com>, unsigned, set in the local repo config.

## Phase
- Phase 0 (foundation) in progress.

## Blockers
- GitHub write access (see Environment). Affects: pushing `dev`/`workspace`, device runs on Actions, release delivery.
