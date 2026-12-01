import glob, math, subprocess, sys, os
WT=os.environ.get('WT','/tmp/zuhause/wt/design-a-r1')
EV='/home/user/Eule-workspace/evidence/design/catalog'
PHOTOS='/tmp/zuhause/instance-tooling/export-b/tidy/images'
GEN=['generatedSage','generatedSlate','generatedRose','generatedClay','generatedHome','generatedHeather','generatedNeutral','imageBright','imageDark','imageSaturated']
photos=sorted('photo'+''.join(w.capitalize() for w in f[len('area-'):-len('-original.jpg')].split('_')) for f in os.listdir(PHOTOS) if f.endswith('-original.jpg'))
ACC=['Lamp','Moss','Lagoon','Delft','Heather','Graphite']
cards={'lightCard':(25,3,True),'switchCard':(19,2,True),'climateCard':(21,3,True),'coverCard':(24,2,True),'mediaCard':(21,3,True),
'sceneCard':(13,2,True),'sensorCard':(16,2,False),'detectorCard':(23,2,True),'lockCard':(26,2,True),'cameraCard':(11,3,False),'genericCard':(24,2,True)}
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
for name,states in {'typeRamp':['ramp'],'spacing':['scale'],'radii':['set'],'strokes':['set'],'icons':['set','sizes']}.items():
    matrix('foundations',name,states,['generatedSage'])
add('palette','backdropSet',['set'],['generatedNeutral'],'light,dark','1.0','small')
add('palette','accents',[a.lower() for a in ACC],['generatedHome'],'light,dark','1.0','small')
matrix('palette','colourRoles',['backdropRoles','accentRoles','warningRoles'],GEN,photos)
matrix('palette','backdrops',['home','room','roomLongName','roomFace'],GEN,photos)
# Home and room parts, sheets, edit mode and form pieces: the same matrix (components 9), and the
# lit entries once per accent on generatedHome.
P=lambda n:[f'page{i+1}' for i in range(n)]
homeRoom={'allRoomsGrid':P(3),'emptyState':P(1),'firstStartHint':P(1),'greeting':P(1),'groupHeading':P(1),
'homeComposed':['full','small','empty'],'homeHeader':P(1),'homeWeather':P(1),'notice':P(1),'roomCard':P(3),
'roomComposed':['grouped','calm'],'roomHeader':P(2),'roomLightBar':P(2),'roomRow':P(2),'roomTile':P(3),
'roomTransitionParts':['opening','moving','atRest','longName'],'statusLine':P(2),'topBar':P(1)}
sheetsEdit={'mainButton':['states','inSheet'],'quietButton':['onBackdrop','inSheet'],'iconButton':['states','inSheet'],
'textLink':['states'],'errorLine':['states'],'sectionHeading':['states'],'field':['onBackdrop','inSheet'],'valueRow':['states'],
'toggleRow':['inSheet'],'serverRow':['states'],'resultRow':['inSheet'],'resetRow':['inSheet'],'progressLine':['states'],
'updateRow':['phases','failures'],'slab':['brightness','brightnessStates','volume'],'coverSlab':['positions','states'],
'swatch':['inSheet'],'stepTile':['inSheet'],'modeTile':['inSheet'],'iconChoice':['inSheet'],'sizeChoice':['inSheet'],
'backdropChoice':['inSheet'],'accentChoice':['inSheet'],'editBar':['entries','undoLine'],'editHeader':['states'],
'editAppearance':['cards'],'sheet':['anatomy','longNames'],'fullHeightSheet':['anatomy'],
'lightSheet':['whiteAndColour','colour','off','pending','error','disabled','unavailable','group','notDimmable'],
'climateSheet':['heating','range','off','atLimit','pending','error','disabled','unavailable'],
'coverSheet':['partlyOpen','closed','error','disabled','unavailable'],
'mediaSheet':['playing','pausedNoArt','playOnly','error','volumeError','disabled','unavailable'],
'cameraSheet':['still','loading','refreshing','error','errorNoStill','unavailable'],
'sensorSheet':['sensor','detector','generic','longNames'],'statusSheet':['lightsOn'],'unavailableSheet':['battery','power'],
'holdConfirmSheet':['unlock','code','codeEntered','gate'],'cardEditSheet':['inRoom','favourite','hiddenWithImage','longNames'],
'roomEditSheet':['generated','areaPicture','hidden'],'backdropSheet':['home','homeChosen','room'],
'resetSheet':['home','homeNoChanges','room'],'newRoomSheet':['empty','duplicate','foundInMore','group'],
'roomPickerSheet':['rooms'],'addCardSheet':['everything','search','noMatch'],'cropSheet':['backdrop','cardImage'],
'weatherEditSheet':['shown','hidden'],'signOutSheet':['home','longName'],'proposedRoomRow':['states'],
'firstLoadStep':['states'],'cleartextLine':['states']}
lit={'roomCard','roomTile','roomRow','roomLightBar','roomHeader','lightSheet','climateSheet','coverSheet','mediaSheet',
'cardEditSheet','backdropSheet','slab','coverSlab','modeTile','sizeChoice','toggleRow','iconChoice','accentChoice','swatch','mainButton'}
for area,entries in (('home-room',homeRoom),('sheets-edit',sheetsEdit)):
    for name,states in entries.items():
        matrix(area,name,states,GEN)
        if name in lit: add(area,name,[f'accent{a}' for a in ACC],['generatedHome'],'light,dark','1.0','small')
# A page is rendered whole into an emptied folder: its earlier PNGs go first (components 9).
cleared=set()
for area,spec,st,themes,scales,phones in jobs:
    if only and spec not in only: continue
    out=f'{EV}/{area}'
    if spec not in cleared:
        for old in glob.glob(f'{out}/catalog.{spec}-*.png'): os.remove(old)
        cleared.add(spec)
    cmd=['flock','/tmp/zuhause-gradle.lock','./gradlew',':app:render',f'-Prender.specimen=catalog.{spec}',f'-Prender.state={",".join(st)}',
         f'-Prender.theme={themes}',f'-Prender.fontScale={scales}',f'-Prender.phone={phones}',f'-Prender.dir={out}',f'-Prender.photos={PHOTOS}']
    n=len(st)*len(themes.split(','))*len(scales.split(','))*len(phones.split(','))
    r=subprocess.run(cmd,cwd=WT,capture_output=True,text=True)
    ok='BUILD SUCCESSFUL' in r.stdout
    print(f'{spec} {n} renders {scales} {phones}: {"ok" if ok else "FAILED"}',flush=True)
    if not ok:
        open(f'/tmp/zuhause/fail-{spec}.log','w').write(r.stdout[-20000:]+r.stderr[-5000:])
