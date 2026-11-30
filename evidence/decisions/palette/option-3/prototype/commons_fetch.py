import re, sys, time, html, json, urllib.request, urllib.parse, pathlib
UA = {"User-Agent": "palette-prototype/0.1 (https://meta.wikimedia.org/wiki/User-Agent_policy) python-urllib/3.13"}
out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=40).read()
records = []
for i, name in enumerate(sys.argv[2:]):
    name = name.split("=", 1)[-1]
    page = "https://commons.wikimedia.org/wiki/File:" + urllib.parse.quote(name)
    try:
        t = get(page).decode("utf-8", "replace")
    except Exception as e:
        print("ERR page", name, e); time.sleep(5); continue
    lic = re.findall(r'licensetpl&#95;short"[^>]*>(.*?)<', t)
    author = re.search(r'fileinfotpl&#95;aut"[^>]*>.*?</td>\s*<td[^>]*>(.*?)</td>', t, re.S)
    author = re.sub(r"<[^>]+>", "", author.group(1)).strip()[:80] if author else "?"
    full = re.search(r'<div class="fullImageLink"[^>]*>\s*<a href="(https://upload\.wikimedia\.org/[^"]+)"', t)
    if not full:
        print("no image", name); continue
    src = full.group(1).split("?")[0]
    m = re.match(r"https://upload\.wikimedia\.org/wikipedia/commons/(\w)/(\w\w)/(.+)$", src)
    thumb = f"https://upload.wikimedia.org/wikipedia/commons/thumb/{m.group(1)}/{m.group(2)}/{m.group(3)}/960px-{m.group(3)}"
    fn = out / f"p{int(sys.argv[2+i].split('=')[0]):02d}.jpg" if "=" in sys.argv[2+i] else out / f"p{i+1:02d}.jpg"
    try:
        b = get(thumb)
    except Exception as e:
        print("ERR thumb", name, e); b = None
    if b:
        fn.write_bytes(b)
    rec = {"file": fn.name, "title": name, "page": page, "licence": sorted(set(html.unescape(x) for x in lic)), "author": html.unescape(author), "source": thumb}
    records.append(rec); print(json.dumps(rec, ensure_ascii=False))
    time.sleep(12)
(out / ("sources-%d.json" % int(time.time()))).write_text(json.dumps(records, ensure_ascii=False, indent=1))
