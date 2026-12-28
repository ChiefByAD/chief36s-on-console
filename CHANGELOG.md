# Chief36S On-Console changelog

## Sessie 28 dec 2026 20:19-20:50 CET (Meer, minimaal 30 min + GitHub)
- 20:19 Start ronde 1: nieuwe echte tools porten + code-review.
- 20:20 v6.1: Random Game, Backup Save States, Clear Cover Cache, Backup Age,
  Save Age, Open Backups/Downloads, System Folders. 67 kaarten.
- 20:22 v6.2: categorie-chips All/Games/Saves/Fix/System, cache-bug (werd na
  elke tool gewist), B tijdens Working geblokkeerd. Logica-tests OK.
- 20:23 v6.3: rechter stick (Z/RZ), scroll-% in resultaat, UI-mockup.
- 20:25 v6.4: orphan/save-manager via cache, cover-quality telling eerlijk.
- 20:26 Repo-voorbereiding: README Engels, MIT, .gitignore, build.sh.
- 20:27 v6.5: Biggest Systems, Export Doctor, Help/Controls. 70 kaarten.
- 20:31 v6.6: header toont 70 tools, eerste-start uitleg categorieen/help.
- 20:35 Tests opnieuw OK, badging v6.6 code 31, geen secrets in source.
- 20:38 v7.0 finale build voor GitHub release.

## Sessie 28 dec 2026 18:47-19:18 CET (minimaal 30 min)
- 18:47 Ronde 1 code-review hele MainActivity (1311 regels): psx/megadrive-map bug,
  cache na rename, stick-scroll te snel, lege duplicate saves.
- 18:48 v5.1 gebouwd+verified. Ronde 2: 8 tools geport (Ports/Tools, Verify Gamelists,
  Games Chart, Boot Logo, Theme Folders, ChiefOS Files, Cleanup Empty, Export Settings) v5.2.
- 18:48 Ronde 3 UI-mockup + logica-tests OK.
- 18:48 Ronde 4 performance: boxart/saves cache hergebruik v5.3.
- 18:49 Ronde 5 joystick: X op favoriet-chip, A pagina in resultaat, L2/R2 eerste/laatste v5.4.
- 18:53 File-op tests OK (fix names companions, gamelist, zip-slip, cleanup).
- 18:51-18:55 Cue-verwijzing update, .rtc/.state1, gamelist jpg-covers + bak-timestamp,
  Missing Covers export, Import Settings v5.5; Apps List + Recent Tools v5.6/v5.7;
  Duplicate Covers + backup manifest v5.8; confirm-window 30s -> 3 min v5.9.
- 19:03 BUG: 5 kaarten dubbel (Theme-match), verwijderd. 59 kaarten uniek. v6.0.
- 19:07 Tests opnieuw OK, lint alleen deprecation-warnings (legacy storage bewust).

## v7.0 (code 32) — 28 dec 2026
- 70 tools, categorieen, rechter stick, scroll-%, Random Game, Help.

## v6.0 (code 25) — 28 dec 2026
- 59 tools, fullscreen resultaat, joystick/D-pad, favorieten, thema, zoekbalk.

# Chief36S On-Console changelog

## v5.0 (code 15) — 28 dec 2026
- Dode code weg, eerste-start welkom/uitleg, datum + laad-⚡ in header, resultaat regelafstand.

## v4.6 (code 14)
- Games-cache 60s (Doctor/Card Health veel sneller), zoekbalk verbergt Find Game niet meer,
  batterij-schaal guard, Chief Mode stopt echt met B, thema-wissel zonder fullscreen.

## v4.5 (code 13)
- Nieuw: Card Health score /100, Install New Games (Downloads), Remove Duplicates
  (alleen exact, hash-check, eerste blijft), Wishlist Check, Music Folder. 46 kaarten totaal.

## v4.4 (code 12)
- Echte favorietenrij: X op kaart = favoriet (bewaard), chips bovenaan.
- Subtekst kleiner/grijs, Working... animatie.

## v4.3 (code 11)
- Eerlijk tellen: alleen gelukte rename/move/delete telt.
- Fix Names neemt save+cover mee, Sort ROMs kopieert over kaarten heen, .cue -> psx,
  psx-iso blijft staan, zip-slip fix bij Restore, gamelist.xml.bak backup,
  Speed Test + Forecast op games-kaart, lege mappen dedupe.

## v4.2 (code 10)
- BUGFIX: resultaat was nooit fullscreen (print zette resultMode niet aan). Nu fullscreen,
  scroll start bovenaan, B terug naar laatst gekozen kaart.
- Joystick: stick navigeert grid + scrollt resultaat, L/R pagina, X boven/Y onder in resultaat.
- Screen Test: A volgende kleur, B terug. About toont echte versie.

## v4.1 en eerder
- Dashboard met iconen, 41 tools, thema, zoekbalk, wolk-icoon.
