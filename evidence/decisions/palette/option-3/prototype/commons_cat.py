import re, sys, time, html, urllib.request, urllib.parse
UA = {"User-Agent": "palette-prototype/0.1 (https://meta.wikimedia.org/wiki/User-Agent_policy) python-urllib/3.13"}
def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=30).read().decode("utf-8", "replace")
for cat in sys.argv[1:]:
    t = get("https://commons.wikimedia.org/wiki/" + urllib.parse.quote(cat.replace(" ", "_")))
    files = sorted(set(re.findall(r'href="/wiki/(File:[^"#]+\.(?:jpg|jpeg|JPG|JPEG))"', t)))
    print("###", cat, len(files))
    for f in files[:40]:
        print("  ", urllib.parse.unquote(f))
    time.sleep(2)
