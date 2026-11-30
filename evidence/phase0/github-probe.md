# GitHub probe, 2026-11-30

- git push to `dev` and `workspace`: works (after the owner granted the Claude GitHub App access).
- Pushing workflow files: works (probe workflow on `workspace` ran on push, run 46335363906).
- Reading results: `actions_list` (runs, jobs, artifacts), `get_job_logs` with content, and `download_workflow_run_artifact` (temporary blob URL, fetchable with curl from the sandbox) all work.
- Release route: a workflow with `contents: write` created prerelease `probe-0` with `dummy.txt`; public download https://github.com/hazymorning/Eule/releases/download/probe-0/dummy.txt returned 200 with the file. Probe release deleted afterwards by the workflow.
- Runner: ubuntu-latest, 4 CPUs, 15 GB RAM.
