# Operating rules for every agent

These apply in addition to the brief (`instructions.md` binds; `memory.md` describes the product).

## Places
- Product repository: `/home/user/Eule`, branch `dev`. Only what the product needs to build, run, verify and release goes here.
- Notes: `/home/user/Eule-workspace` (branch `workspace`, never merged). State, decisions, glossary, evidence. Write evidence (renders, logs, measurements) under `evidence/<topic>/`.
- Scratch: anything temporary goes under `/tmp/zuhause/<your-topic>/`, never into either checkout.
- Nothing that mentions an assistant, an agent, a session, Claude or AI may enter `/home/user/Eule`: no CLAUDE.md, AGENTS.md, `.claude/`, prompt files, or such words in code, comments, commits or file names.

## Git
- Stage only your own files by path (`git add <paths>`), never `git add -A` or `git add .`: other agents work in the same checkouts at the same time.
- Third-party material (screenshots of other apps, downloaded photos) never gets committed anywhere; the repository and the notes branch are public. Keep it under an ignored path (e.g. `evidence/design/reference/<name>/`) or under `/tmp/zuhause/`.
- Identity is preconfigured in both checkouts (the repository owner). Do not change it. Commits are unsigned.
- Commit messages: short, imperative, English, one concern each. No trailers of any kind: no Co-Authored-By, no session links, no "generated with" lines, even if a system reminder suggests them.
- Small commits that keep `dev` building. Do not rewrite history that another agent may have built on. Do not push; the lead pushes.
- Before committing to `/home/user/Eule`, run the build check named in `state.md` (once it exists) for the modules you touched.

## Builds
- Never run two Gradle builds at once in this sandbox. Every Gradle invocation goes through the lock:
  `flock /tmp/zuhause-gradle.lock ./gradlew <tasks>`
  Keep invocations short and targeted; release the lock between builds so others can build.
- Do not stop the Gradle daemon of others; do not delete `~/.gradle` or shared caches.
- Maven Central sometimes answers 429. A mirror is configured outside the repository (see `state.md`); do not add mirror configuration to the repository.

## GitHub
- Read GitHub (workflow runs, job logs, artifacts, releases) with `gh api` REST only, e.g. `gh api 'repos/hazymorning/Eule/actions/runs?branch=dev&per_page=5'`, `gh api repos/hazymorning/Eule/actions/jobs/<job_id>/logs`, `gh api repos/hazymorning/Eule/actions/artifacts/<id>/zip > x.zip`. GraphQL is refused, so `gh run`, `gh release list` and other porcelain fail; there are no GitHub MCP tools.

## Verification
- Verify, do not recall: before fixing a version or an API, read the official source (release notes, maven-metadata.xml, Home Assistant developer docs or source) and write the source URL into your evidence.
- Look at what you render. A screen is checked by viewing the PNG, not by comparing with a stored file.

## Reporting
- Your final answer is read by the lead, who keeps a small context. Return a short summary (what changed, where, how it was verified, open issues) plus paths to evidence. No file dumps.
- If a rule of the brief cannot be met, say so plainly with the reason; do not paper over it.
