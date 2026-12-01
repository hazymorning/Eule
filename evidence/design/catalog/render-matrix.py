import math, subprocess, sys, os
WT='/tmp/zuhause/wt/design-a-r0'
EV='/home/user/Eule-workspace/evidence/design/catalog'
PHOTOS='/tmp/zuhause/instance-tooling/export-b/tidy/images'
GEN=['generatedSage','generatedSlate','generatedRose','generatedClay','generatedHome','generatedHeather','generatedNeutral','imageBright','imageDark','imageSaturated']
photos=sorted('photo'+''.join(w.capitalize() for w in f[len('area-'):-len('-original.jpg')].split('_')) for f in os.listdir(PHOTOS) if f.endswith('-original.jpg'))
ACC=['Lamp','Moss','Lagoon','Delft','Heather','Graphite']
cards={'lightCard':(25,3,True),'switchCard':(17,2,True),'climateCard':(21,3,True),'coverCard':(24,2,True),'mediaCard':(19,3,True),
'sceneCard':(13,2,True),'sensorCard':(16,2,False),'detectorCard':(20,2,True),'lockCard':(26,2,True),'cameraCard':(11,3,False),'genericCard':(18,2,True)}
SIZES=['small','wide','large']
jobs=[]
def add(area,spec,states,backdrops,themes,scales,phones):
    st=[f'{s}-{b}' for s in states for b in backdrops]
    jobs.append((area,spec,st,themes,scales,phones))
def matrix(area,spec,states,backdrops,extra=()):
    if 'generatedSage' in backdrops:
        add(area,spec,states,['generatedSage'],'light,dark','1.0,2.0','small,large')
        add(area,spec,states,['generatedSage'],'light,dark','1.3','small')
    others=[b for b in backdrops if b!='generatedSage']+list(extra)
    if others: add(area,spec,states,others,'light,dark','1.0','small')
only=sys.argv[1:]
for name,(n,sizes,lit) in cards.items():
    pages=math.ceil(n/12)
    states=[f'{SIZES[i]}{p+1}' for i in range(sizes) for p in range(pages)]
    matrix('cards',name,states,GEN)
    if lit: add('cards',name,[f'accent{a}' for a in ACC],['generatedHome'],'light,dark','1.0','small')
for name,states in {'typeRamp':['ramp'],'spacing':['scale'],'radii':['set'],'icons':['set','sizes']}.items():
    add('foundations',name,states,['generatedNeutral'],'light,dark','1.0,2.0','small,large')
    add('foundations',name,states,['generatedNeutral'],'light,dark','1.3','small')
add('palette','backdropSet',['set'],['generatedNeutral'],'light,dark','1.0','small')
add('palette','accents',[a.lower() for a in ACC],['generatedHome'],'light,dark','1.0','small')
matrix('palette','colourRoles',['backdropRoles','accentRoles','warningRoles'],GEN,photos)
matrix('palette','backdrops',['home','room','roomLongName','roomFace'],GEN,photos)
for area,spec,st,themes,scales,phones in jobs:
    if only and spec not in only: continue
    out=f'{EV}/{area}'
    cmd=['flock','/tmp/zuhause-gradle.lock','./gradlew',':app:render',f'-Prender.specimen=catalog.{spec}',f'-Prender.state={",".join(st)}',
         f'-Prender.theme={themes}',f'-Prender.fontScale={scales}',f'-Prender.phone={phones}',f'-Prender.dir={out}',f'-Prender.photos={PHOTOS}']
    n=len(st)*len(themes.split(','))*len(scales.split(','))*len(phones.split(','))
    r=subprocess.run(cmd,cwd=WT,capture_output=True,text=True)
    ok='BUILD SUCCESSFUL' in r.stdout
    print(f'{spec} {n} renders {scales} {phones}: {"ok" if ok else "FAILED"}',flush=True)
    if not ok:
        open(f'/tmp/zuhause/design-a-r0/fail-{spec}.log','w').write(r.stdout[-20000:]+r.stderr[-5000:])
