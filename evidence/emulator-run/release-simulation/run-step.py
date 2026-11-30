import os, subprocess, sys, yaml
wf = yaml.safe_load(open(sys.argv[1]))
step = next(s for s in wf['jobs']['release']['steps'] if s.get('name') == sys.argv[2])
script = step['run']
env = dict(os.environ)
for k, v in (step.get('env') or {}).items():
    env[k] = os.path.expandvars(v.replace('${{ runner.temp }}', env['RUNNER_TEMP']).replace('${{ steps.version.outputs.apk }}', env.get('OUT_apk', '')).replace('${{ steps.version.outputs.name }}', env.get('OUT_name', '')).replace('${{ steps.sign.outputs.certificate }}', env.get('OUT_certificate', '')))
r = subprocess.run(['bash', '--noprofile', '--norc', '-eo', 'pipefail', '-c', script], env=env, cwd=env['REPO'])
sys.exit(r.returncode)
