"""Runs the release workflow's own step scripts, as written, under bash with a stub gh.

Usage: run-release.py <release.yml> <versionName> <state dir> <runner temp>
Environment per step = runner base + workflow env + job env + step env, as on GitHub.
"""
import os
import re
import shutil
import subprocess
import sys

import yaml

workflow_path, version_name, state, temp = sys.argv[1:5]
sim = os.path.dirname(os.path.abspath(__file__))
workflow = yaml.safe_load(open(workflow_path))
shutil.rmtree(temp, ignore_errors=True)
os.makedirs(temp)

# A fake checkout holding only what the build job's version step reads.
repo = os.path.join(temp, "repo")
os.makedirs(os.path.join(repo, "app/src/main/res/values"))
open(os.path.join(repo, "app/version.properties"), "w").write(f"versionCode=1\nversionName={version_name}\n")
shutil.copy("/home/user/Eule/app/src/main/res/values/strings.xml", os.path.join(repo, "app/src/main/res/values/"))

base = {
    "PATH": f"{sim}/bin:{sim}/../jdk25/jdk-25.0.5.1+2/bin:/usr/bin:/bin",
    "HOME": os.environ["HOME"],
    "LANG": "C.UTF-8",
    "ANDROID_HOME": "/opt/android-sdk",
    "RUNNER_TEMP": temp,
    "GITHUB_REPOSITORY": "hazymorning/Eule",
    "GITHUB_REPOSITORY_OWNER": "hazymorning",
    "GITHUB_SHA": "0123456789abcdef0123456789abcdef01234567",
    "SIM_STATE": state,
    "JAVA_HOME_21_X64": "/usr/lib/jvm/java-21-openjdk-amd64",
}
path_additions = []
contexts = {"github.repository": "hazymorning/Eule", "github.token": "ghs_simulated", "runner.temp": temp}


def expand(value, outputs):
    def one(match):
        key = match.group(1).strip()
        if key in contexts:
            return contexts[key]
        if key in outputs:
            return outputs[key]
        raise SystemExit(f"unknown expression {key}")

    return re.sub(r"\$\{\{(.*?)\}\}", one, str(value))


def run_job(job_id, outputs):
    path_additions.clear()
    job = workflow["jobs"][job_id]
    job_env = {k: expand(v, outputs) for k, v in (job.get("env") or {}).items()}
    print(f"--- job {job_id}: permissions {job.get('permissions')}")
    for step in job["steps"]:
        name = step.get("name", step.get("uses"))
        with_ = {k: expand(v, outputs) for k, v in (step.get("with") or {}).items()}
        if "uses" in step:
            action = step["uses"].split("@")[0]
            if action == "actions/download-artifact":
                os.makedirs(with_["path"], exist_ok=True)
                shutil.copy(f"{sim}/app-release-unsigned.apk", with_["path"])
                print(f"    {name}: {with_['name']} -> {with_['path']}")
            elif action == "actions/upload-artifact":
                path = with_["path"]
                if job_id == "build":
                    print(f"    {name}: artifact {with_['name']} (simulated)")
                else:
                    if not os.path.isfile(path):
                        raise SystemExit(f"upload: {path} missing")
                    print(f"    {name}: artifact {with_['name']} <- {os.path.basename(path)}")
                    outputs["uploaded"] = with_["name"]
            else:
                print(f"    {name}: skipped (needs the runner)")
            continue
        if "Gradle" in name or "./gradlew" in step["run"]:
            print(f"    {name}: skipped (Gradle)")
            continue
        env = dict(base)
        env.update({k: expand(v, outputs) for k, v in (workflow.get("env") or {}).items()})
        env.update(job_env)
        env.update({k: expand(v, outputs) for k, v in (step.get("env") or {}).items()})
        env["GITHUB_OUTPUT"] = os.path.join(temp, "output")
        env["GITHUB_STEP_SUMMARY"] = os.path.join(temp, "summary")
        env["GITHUB_PATH"] = os.path.join(temp, "path")
        env["PATH"] = ":".join(reversed(path_additions)) + (":" if path_additions else "") + env["PATH"]
        open(env["GITHUB_OUTPUT"], "w").close()
        open(env["GITHUB_PATH"], "w").close()
        script = os.path.join(temp, "step.sh")
        open(script, "w").write(expand(step["run"], outputs))
        print(f"    {name}: GH_TOKEN {'set' if 'GH_TOKEN' in env else 'unset'}; java {shutil.which('java', path=env['PATH'])}")
        code = subprocess.run(
            ["bash", "--noprofile", "--norc", "-eo", "pipefail", script],
            env=env, cwd=repo, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
        )
        for line in code.stdout.splitlines():
            print(f"      | {line}")
        path_additions.extend(open(env["GITHUB_PATH"]).read().split())
        step_outputs = dict(l.split("=", 1) for l in open(env["GITHUB_OUTPUT"]).read().splitlines() if "=" in l)
        print(f"      exit {code.returncode}; outputs {step_outputs}")
        if "id" in step:
            for k, v in step_outputs.items():
                outputs[f"steps.{step['id']}.outputs.{k}"] = v
        if code.returncode != 0:
            return False
    for k, v in (job.get("outputs") or {}).items():
        outputs[f"needs.{job_id}.outputs.{k}"] = expand(v, outputs)
    for k in [k for k in outputs if k.startswith("steps.")]:
        del outputs[k]
    return True


outputs = {}
ok = run_job("build", outputs) and run_job("sign-and-publish", outputs)
keystore_left = os.path.exists(os.path.join(temp, "keystore"))
print(f"--- result: {'ok' if ok else 'failed'}; keystore left on runner: {'yes' if keystore_left else 'no'}")
sys.exit(0 if ok else 1)
