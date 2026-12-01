"""Sweep of the decided role rules against the spec's requirements (foundations 9.1-9.4).
72 hues x 6 seed chromas x 6 accents x 2 themes. Usage: python3 -I sweep.py <out json>"""
import json, math, os, sys
import numpy as np
import importlib.util
spec = importlib.util.spec_from_file_location('p', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'colour.py'))
p = importlib.util.module_from_spec(spec); spec.loader.exec_module(p)
q8, ok = p.q8, p.oklch
def Y(c): return float(p.Y(c))
def r(a, b): return float(p.ratio(Y(a), Y(b)))

def solve(L, C, h, bgs, target, d, bound=None):
    l = L
    for _ in range(400):
        c = q8(ok(l, C, h))
        if all(r(c, b) >= target for b in bgs): return c
        if bound is not None and (l - bound) * d >= 0: return c
        l += d * 0.005
        if l < 0 or l > 1: break
    return q8(ok(min(1, max(0, l)), C, h))

ACCENTS = {'lamp': (72, 1), 'moss': (135, 1), 'lagoon': (200, 1), 'delft': (258, 1), 'heather': (335, 1), 'graphite': (72, 0)}
WARN_H = 27

def palette(h, cs, theme, accent):
    cs = min(cs, p.chroma_cap(h)); H, k = ACCENTS[accent]; R = {}
    L = theme == 'light'
    def o(l, c, hh=h): return q8(ok(l, c, hh))
    if L:
        R.update(backdropTop=o(.935, .55 * cs), backdropBottom=o(.90, .75 * cs), surface=o(.85, .7 * cs), surfacePressed=o(.805, .75 * cs),
                 surfaceSheet=o(.97, .3 * cs), surfaceField=o(.915, .45 * cs), roomFaceStart=o(.85, cs), roomFaceEnd=o(.79, 1.1 * cs),
                 surfaceDisabled=o(.875, .35 * cs), onSurface=o(.20, min(.03, .5 * cs)), coverBand=o(.885, .008))
        R['lit'] = o(.965, .03 * k, H + 8); R['litFill'] = o(.88, .085 * k, H + 4); R['litPressed'] = o(.84, .09 * k, H + 4)
        R['onLit'] = o(.20, .03 * k, H - 10)
        R['action'] = solve(.52, .13 * k, H - 10, [np.ones(3)], 4.6, -1); R['onAction'] = np.ones(3)
        R['litDisabled'] = o(.93, .012 * k, H + 8); R['litFillDisabled'] = o(.85, .04 * k, H + 4)
    else:
        R.update(backdropTop=o(.275, .5 * cs), backdropBottom=o(.215, .55 * cs), surface=o(.325, .45 * cs), surfacePressed=o(.375, .5 * cs),
                 surfaceSheet=o(.255, .4 * cs), surfaceField=o(.33, .4 * cs), roomFaceStart=o(.43, .85 * cs), roomFaceEnd=o(.355, .85 * cs),
                 surfaceDisabled=o(.30, .3 * cs), onSurface=o(.97, min(.012, .3 * cs)), coverBand=o(.84, .008))
        R['lit'] = o(.78, .06 * k, H + 8); R['litFill'] = o(.70, .09 * k, H + 4); R['litPressed'] = o(.74, .08 * k, H + 4)
        R['onLit'] = o(.19, .03 * k, H - 10)
        R['action'] = o(.82, .12 * k, H + 2); R['onAction'] = solve(.20, .03 * k, H, [R['action']], 4.6, -1)
        R['litDisabled'] = o(.68, .03 * k, H + 8); R['litFillDisabled'] = o(.60, .04 * k, H + 4)
    on_set = [R[x] for x in ('surface', 'surfacePressed', 'surfaceSheet', 'surfaceField', 'surfaceDisabled', 'backdropTop', 'backdropBottom', 'roomFaceStart', 'roomFaceEnd')]
    R['onSurfaceMuted'] = solve(.46 if L else .80, min(.03, .6 * cs) if L else min(.02, .4 * cs), h, on_set, 4.6, -1 if L else 1)
    R['outline'] = solve(.60, .3 * cs, h, [R[x] for x in ('surface', 'surfaceSheet', 'surfaceField', 'backdropTop', 'backdropBottom')], 3.1, -1 if L else 1)
    R['accentOnLit'] = solve(.50 if L else .48, .13 * k, H - 12, [R['lit'], R['litFill'], R['litPressed']], 3.2, -1)
    R['onLitDisabled'] = solve(.30 if L else .15, .02 * k, H - 10, [R['litDisabled'], R['litFillDisabled']], 4.6, -1)
    R['accentOnLitDisabled'] = solve(.55 if L else .40, .08 * k, H - 12, [R['litDisabled'], R['litFillDisabled']], 3.1, -1)
    R['selection'] = solve(R_selection_start(L), .13 * k, H - 10, [R[x] for x in ('surfaceSheet', 'surfaceField', 'surface', 'backdropTop')], 3.1, -1 if L else 1)
    R['accentSwatch'] = solve(.60 if L else .78, .13 * k, H, [R['surfaceSheet']], 3.1, -1 if L else 1)
    w_set = [R[x] for x in ('surface', 'surfacePressed', 'surfaceSheet', 'surfaceField', 'surfaceDisabled', 'backdropTop', 'backdropBottom')]
    R['warning'] = solve(.50 if L else .74, .17 if L else .14, WARN_H, w_set, 4.6, -1 if L else 1)
    R['warningOnLit'] = solve(.50, .17, WARN_H, [R['lit'], R['litFill'], R['litPressed'], R['litDisabled']], 4.6, -1)
    if L: R['warningSurface'] = solve(.56, .18, WARN_H, [np.ones(3)], 4.6, -1); R['onWarningSurface'] = np.ones(3)
    else: R['warningSurface'] = o(.64, .16, WARN_H); R['onWarningSurface'] = solve(.20, .03, WARN_H, [R['warningSurface']], 4.6, -1)
    return R
def R_selection_start(light): return .52 if light else .82

REQ = [  # (fg, [bgs], min)
    ('onSurface', ['surface', 'surfacePressed', 'surfaceSheet', 'surfaceField', 'surfaceDisabled', 'backdropTop', 'backdropBottom', 'roomFaceStart', 'roomFaceEnd'], 4.6),
    ('onSurfaceMuted', ['surface', 'surfacePressed', 'surfaceSheet', 'surfaceField', 'surfaceDisabled', 'backdropTop', 'backdropBottom', 'roomFaceStart', 'roomFaceEnd'], 4.6),
    ('outline', ['surface', 'surfaceSheet', 'surfaceField', 'backdropTop', 'backdropBottom'], 3.1),
    ('onLit', ['lit', 'litFill', 'litPressed'], 4.6), ('accentOnLit', ['lit', 'litFill', 'litPressed'], 3.0),
    ('onAction', ['action'], 4.6), ('action', ['surfaceSheet', 'backdropTop'], 3.0),
    ('selection', ['surfaceSheet', 'surfaceField', 'surface', 'backdropTop'], 3.0), ('accentSwatch', ['surfaceSheet'], 3.0),
    ('onLitDisabled', ['litDisabled', 'litFillDisabled'], 4.6), ('accentOnLitDisabled', ['litDisabled', 'litFillDisabled'], 3.0),
    ('warning', ['surface', 'surfacePressed', 'surfaceSheet', 'surfaceField', 'surfaceDisabled', 'backdropTop', 'backdropBottom'], 4.6),
    ('warningOnLit', ['lit', 'litFill', 'litPressed', 'litDisabled'], 4.6), ('onWarningSurface', ['warningSurface'], 4.6),
    # separations
    ('surface', ['backdropTop', 'backdropBottom'], 1.15), ('surfacePressed', ['surface'], 1.1), ('surfaceField', ['surfaceSheet'], 1.1),
    ('coverBand', ['lit'], 1.15), ('litFill', ['lit'], 1.25), ('litPressed', ['litFill'], 1.1), ('litFillDisabled', ['litDisabled'], 1.15),
    ('warningSurface', ['surface'], 3.0),
]
SEP_THEME = {'light': [('warningSurface', ['lit'], 3.0), ('lit', ['surface'], 1.25), ('litDisabled', ['surfaceDisabled'], 1.15)],
             'dark': [('lit', ['surface'], 3.0), ('litDisabled', ['surfaceDisabled'], 3.0)]}

fails, worst = {}, {}
n = 0
for theme in ('light', 'dark'):
    for accent in ACCENTS:
        for h in range(0, 360, 5):
            for cs in (0, .01, .02, .032, .04, .05):
                R = palette(h, cs, theme, accent)
                for fg, bgs, m in REQ + SEP_THEME[theme]:
                    for b in bgs:
                        v = r(R[fg], R[b]); n += 1
                        key = f'{theme}:{fg}/{b}'
                        worst[key] = min(worst.get(key, 99), round(v, 2))
                        if v < m: fails.setdefault(key, []).append(f'{accent} h{h} c{cs}: {v:.2f} < {m}')
print('pairs checked', n, 'failing pair kinds', len(fails))
for k, v in fails.items(): print(k, len(v), v[:3])
json.dump({'pairs': n, 'fails': {k: v[:10] for k, v in fails.items()}, 'worst': worst}, open(sys.argv[1], 'w'), indent=1)
