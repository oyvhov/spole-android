# Julekalender: for utviklarar

Spole finn julekalendrar i julesamlinga og i kalendermappene til profilen. Kvar kalender får eit tema.

## Kvar koden ligg

- `app/src/main/java/app/reelstack/data/julekalender/`: `Julekalender.kt` (modell, `JulekalenderKey`, `LukeState`, `Advent`, `buildJulekalender`, `withoutCalendarEpisodes`) og `JulekalenderThemes.kt` (tema, scenar, lukeformer, palettar).
- `app/src/main/java/app/reelstack/ui/julekalender/`: kalendersida (`JulekalenderPage`, `JulekalenderSheet`), luker (`LukeDoor`), inngangen i luka (`JuleDoorTransition`, `WalkImage`), scenar (`JuleScene`, `JuleScenePrimitives`, `JuleOrnaments`, `JuleAmbient`) og kortet på Heim (`DagensLukeCard`, `JulekalenderCardMenu`).
- `app/src/main/java/app/reelstack/ui/JulekalenderCoordinator.kt`: lasting, skjuling, fjerning frå Hald fram og førehandsdatoen (`JuleDatePreview`).
- Heim: `HomeRowKind.JULEKALENDER` i `HomeLayout.kt`. Barneskalet: `ui/kids/KidsHomeScreen.kt` og `KidsApp.kt`.
- Stova: `launcher/LauncherRows.kt`, `LauncherProfiles.kt` og `LauncherLink.kt`. Kontrakten står i `docs/LAUNCHER_LINK.md`.
- Strengar: `res/values/julekalender.xml`, `values-b+nn/` og `values-b+nb/`.

## Slik blir ein kalender oppdaga

`MediaSyncRepository` finn komplette sesongar med 22–31 vanlege episodar. I advent kan ein ny kalender som «Skimmer» dukke opp medan episodane kjem, sjølv når tittelen manglar eit juleord. Spole bruker premieredatoane, eller datoane då episodane vart lagde til dersom premieredatoane manglar. Ei framtidig luke kan stå låst før episoden er i biblioteket. Begge heimskjermane viser «Ny i morgon» først når episoden er tilgjengeleg.

Sesong 0 er aldri kalender. Identiteten er kjelde, serie-id og sesongnummer (`JulekalenderKey`). `buildJulekalender` gir luke n frå episoden med `episode == n`. `JulekalenderThemes.forSeries(tmdbId, tittel, sesong)` vel temaet etter TMDB-id eller det kjende namnet «Stjernestøv». Andre kalendrar får `SNOW`.

## Sesong og framdrift på TV

Heimkorta i Spole og Stova viser «Sesong 1», «Sesong 2» eller sesongnummeret frå biblioteket når serien har fleire sesongar. Ein einsleg seinare sesong får òg nummer. Kortet bruker sesongen sitt eige breibilete eller bakgrunn. Manglar bakgrunnen, kan første luke gi eit stillbilete. Utan kunst frå sesongen blir det teikna ei vinterscene. Ein serie med berre sesong 1 brukar framleis seriebiletet.

Kalendersida viser sesong og premiereår under serietittelen, til dømes «Sesong 2 av 2 · 2023». Ein enkeltståande kalender kan vise berre årstalet. Spole les premieredatoen til sesongen eller den første luka med kjend dato, og bruker produksjonsåret når premieredatoen manglar. Eit årstal som allereie står som sesongnummer, blir vist éin gong. Seriepremieren kan gi årstal for sesong 1. Seinare sesongar utan kjent premiereår får berre sesongnummeret.

Ei gullstjerne merker dagens luke, også etter at ho er opna. Den kvite ramma følgjer fjernkontrollen. Låste luker har dempa papir med mørkare tal. Manglar episoden tittel eller omtale, skjuler sida plasshaldarar som «TBA» og viser lukenummer og eventuell speletid.

Framdrifta under episodeinformasjonen viser kor mange luker som er klare. Når alle tilgjengelege luker er opna, viser sida til dømes «4 av 24 opna · Ny i morgon». Den siste delen kjem berre når morgondagens episode finst i biblioteket og ventar på å bli opna.

Ei luke blir «Opna» når episoden er merkt sett og sist vart spelt frå og med 1. november i den aktuelle julesesongen. Begge rutene for episodeoppslag ber Emby om `UserDataLastPlayedDate` for å få datoen saman med sjåarstatusen. [Emby om sist spelt i lister](https://emby.media/community/topic/120123-the-api-returns-the-incorect-userdata/)

På Heim i Spole og Stova står det «Ny i morgon» når sjåaren er à jour og morgondagens episode finst og ventar bak ei låst luke. «I rute» dekkjer ein dag utan ei ny luke i morgon. Når alle 24 er opna, står det «Fullført».

Når minst éi luke er sett og ingen fleire er tilgjengelege i dag, blir biletet på heimkortet lett dimma. Så snart ei ny luke er klar, får kortet vanleg lysstyrke att.

Ved avspeling frå kalendersida får spelaren nummeret til dagens luke og episode-ID-ane til framtidige luker. Dette stoppar både automatisk avspeling og «Neste episode» ved dagens luke, også når Emby oppgir eit anna sesongnummer i spelekøen. Heimskjermen bruker òg episode-ID når han kjenner att kalenderepisodar i «Hald fram».

OK på ei låst luke viser når ho opnar. På ein vaksenprofil kan eit langt trykk gi valet «Opne likevel» dersom episoden finst. Barneprofilar får berre ventemeldinga.

## Nytt handlaga tema

1. Legg ei rad i `JulekalenderThemes`: ein `JulekalenderTheme` med nøkkel, `SceneKind`, `DoorStyle`, `AmbientKind`, 3–6 pyntid og ein palett. Ta han med i `all` og knyt TMDB-id-en i `byTmdb`.
2. Legg til ein ny `SceneKind` med ei scenefunksjon i `JuleScene.kt` (`when (theme.scene)`). Scenar med himmel får `hasSky = true`, så serien sitt bakgrunnsbilete kan synast gjennom; innescenar får `false`. Ei ny `DoorStyle` treng ei form i `LukeDoor.kt`.
3. Teikn pynten i `JuleOrnaments.kt`. Berre eigne motiv: ingen figurar, logoar eller kunst frå serien, og ingen bilete blir pakka eller lasta for scenar.
4. Test: `JulekalenderThemesTest` (TMDB-id, tre til seks pyntid, lesbar tekst) og `JuleSceneTest`. Køyr `:app:testDebugUnitTest --tests '*Julekalender*' --tests '*JuleScene*'`.
5. Rørsle går alltid gjennom `LocalMotionEnabled`/`motionTween`/`landSpec`, aldri ein eigen `tween`. På TV er det høgst 60 snøfnugg og 25 gnistar per opning.

## Prøve med førehandsdato

```text
adb shell am start -n app.reelstack/.MainActivity --es spole_jule_date 2026-12-07
```

Datoen må vere mellom 15. november og 31. januar; alt anna blir ignorert utan å endre noko. Han gjeld berre i prosessen som fekk han, og aldri i ein barnesesjon. Debugbygg har i tillegg «Juledato» i innstillingane, som vinn over extraen. Stova-radene bruker same dato.

## Funn frå Shield

- Utviklarvalet på Shield set animasjonsfarten til 0,5×. Gangen inn i luka er difor driven av biletetid (`withFrameNanos`), ikkje av `Animatable`, så han tek like lang tid uansett animatorskala: sving 0–320 ms, zoom til 940 ms.
- Det første zoombiletet hakka (rundt 170 ms). Fiksen er å førehandslaste biletet i skjermstorleik når fokus har kvilt 250 ms på ei luke, og å ha overlegget komponert (alfa 0,004) før zoomen startar.
- Mål med `adb shell screenrecord` og sjå etter hol i biletetida (tapte bilete mellom rutene), ikkje etter avstanden mellom ferdige bilete.
- Startfokus går til dagens luke (`startNumber`), ikkje til luka som tilfeldigvis har fokus frå dialogen.

## Kjende opne punkt

- Spelaren treng to–tre trykk på Tilbake for å gå ut. Det gjeld heile spelaren og fanst frå før.
- Det er rundt 0,4 s svart når ein kjem attende frå spelaren, før stillbiletet krympar inn i luka.
- Ansikt i bakgrunnsbiletet frå serien kan sjå innlimte ut mot scenen.
- Overskrifta på kalendersida kan bli avkorta ved stor skriftskala; «Luke 24 – om 17 dagar» er lengst og er ikkje målt på Shield.
