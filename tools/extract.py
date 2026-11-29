import re, json, sys, urllib.request
SLUGS = ["early-game","thieving-fishing-mining","skilling-graceful","fairy-rings-prayer-kingdom","diaries-rfd","after-barrows-gloves","sailing"]
KEEP = ["id","text","note","updateNote","location","quest","questStatus","skillGoal","hcim","items","links"]
out = []
for slug in SLUGS:
    req = urllib.request.Request(f"https://ironman.guide/guide/{slug}", headers={"User-Agent": "Mozilla/5.0"})
    t = urllib.request.urlopen(req).read().decode()
    s = "".join(json.loads(c) for c in re.findall(r'self\.__next_f\.push\(\[1,(".*?")\]\)</script>', t, flags=re.S))
    dec = json.JSONDecoder()
    secs = {}
    for m in re.finditer(r'"section":\{"id":', s):
        obj, _ = dec.raw_decode(s, m.start() + len('"section":'))
        if "steps" in obj: secs[obj["id"]] = obj
    for sec in secs.values():
        steps = [{k: st[k] for k in KEEP if k in st} for st in sec["steps"]]
        out.append({"id": sec["id"], "slug": slug, "title": sec["title"], "description": sec.get("description",""), "steps": steps})
        print(slug, sec["id"], len(steps), file=sys.stderr)
out.sort(key=lambda x: [int(p) if p.isdigit() else 999 for p in x["id"].split(".")])
json.dump(out, open(sys.argv[1], "w"), indent=1, ensure_ascii=False)
