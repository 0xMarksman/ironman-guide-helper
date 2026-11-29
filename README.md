# Ironman Guide (RuneLite plugin)

All 576 steps from [ironman.guide](https://ironman.guide/guide) in the RuneLite sidebar, Quest Helper style:

- Section picker, overall and per-section progress
- Highlighted "current step" card (location, quest, skill goal, items, HCIM notes, map/image links) with a **Done** button
- Checkbox per step, hover for details, "Hide completed", per-section reset
- On-screen overlay of the current step (toggle in config)
- Auto-ticks steps whose skill level / quest start / quest completion is already met (unticking one stops it being auto-ticked again that session)

## Run

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 23) ./gradlew run
```

## Refresh guide data

```bash
python3 tools/extract.py src/main/resources/com/ironmanguide/guide.json
```

## Credits

All guide steps, notes and links come from [ironman.guide](https://ironman.guide) and belong to its author.
This plugin only presents them inside RuneLite. Please support the original site.
