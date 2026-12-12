# Changelog

## 1.2.0-beta1 — rolegare design på alle flater

- Fargen står berre på det du kan trykkje på: hovudknappen, brytarane og merket. Framdrift, karakterar, status og det som er valt, er kvitt eller grått.
- TV: Framsida er eit lerret. Biletet, tittelen og omtalen øvst følgjer kortet du står på. OK på eit kort i «Hald fram å sjå» spelar av, og hald inne OK for detaljar og val. Vil du ha den gamle framsida, vel «Utvald tittel øvst» under Utsjånad → Framside.
- TV: Éin meny, og han står på sida. Søk ligg øvst, Innstillingar og profilen din fast nedst. Toppmenyen er borte; har du valt han før, får du sidemenyen.
- Nettbrett: Same sidemeny som på TV, og toppbiletet på Heim og Bibliotek går heilt ut til kanten i staden for å stå i ei ramme.
- Innstillingar: Alt står på éi linje, utan rammer og utan eigen farge per kategori. Sider du flyttar i menyen, tek éi linje.
- Avspelaren på TV: Tida, det som er att og vala står på éi linje under tidslinja.
- Bibliotek og Oppdag har same toppbilete som Heim, og hyllene går ut til kanten. Skrift i eit bakgrunnsbilete kan ikkje lenger lesast gjennom tittelen på Oppdag.
- Korta har litt mindre runde hjørne.
- «Spelar no» viser bakgrunnsbiletet til tittelen på TV.
- Ein tittel du har sett før og byrja på att, held fram der du slapp. Før starta han frå byrjinga.

### Julekalendrar

- Ein serie med ein sesong på 22–31 vanlege episodar blir ein julekalender. Sesong 0 (ekstramateriale) er aldri kalender.
- Kvar kalender har si eiga side med eit eige bilete og eigne luker. 22 kalendrar har handlaga tema (scene, lukeform, pynt og ei rolig rørsle); alle andre får det felles temaet «Snø».
- Luke n er episode n. Lukene går i rekkjefølgje, og dagens luke er markert med «I dag». Ein episode du har sett før i år, tel som uopna til du opnar han att.
- I advent (1.–24. desember) er luker etter dagens dag låste. Ei låst luke rister og seier når ho opnar seg. På vaksenprofil kan du halde inne OK på ei låst luke og velje «Opne likevel»; barneprofil kan aldri opne ei låst luke. Utanfor advent kan alle luker som finst opnast.
- Du går inn i luka: døra svingar opp, episodebiletet veks til heile skjermen, og spelaren startar med same biletet. Når du går ut igjen, krympar biletet attende inn i luka og fokus står på same luke.
- Serien sin eigen logo står øvst på kalendersida, og bakgrunnsbiletet frå serien ligg dempa bak scenane som har himmel.
- Heim: raden «Dagens luker» viser kalendrane dine frå 24. november til 24. desember, rett etter «Sjå vidare».
- Episodar frå julekalendrane blir haldne ute av «Sjå vidare» og «Neste» i advent. Lang trykk (lang OK på TV) på kortet i «Dagens luker» gir «Fjern frå Hald fram å sjå» og «Skjul frå Dagens luker». På ein kalenderepisode i «Sjå vidare» finst «Fjern alle julekalendrane frå Hald fram». Ein skjult kalender kjem attende med «Vis i Dagens luker» på kalendersida.
- Barneskalet har same rad og same kalenderside, med barnefokus og utan «Opne likevel», skjuling og fjerning.
- Stova: kvar kalender kjem som ei eiga rad (24. november–24. desember), og `spole://julekalender?kind=&user=&series=&season=` opnar kalenderen direkte. Siste Tilbake går til Stova.
- Førehandsdato: `adb shell am start -n app.reelstack/.MainActivity --es spole_jule_date 2026-12-07` får appen til å late som det er den datoen (15. november–31. januar). Datoen gjeld berre til Spole blir lukka, og aldri for barneprofil. Debugbygg har dessutan «Juledato» i innstillingane.
- Kjende rest: i spelaren trengst to–tre trykk på Tilbake for å gå ut (gjeld alle titlar), det er rundt 0,4 s svart når du kjem attende frå spelaren, ansikt i serien sitt bakgrunnsbilete kan sjå innlimte ut, og overskrifta på kalendersida kan bli avkorta ved stor skrift.

## 1.1.0 — betre søk

- Søket viser treff etter kvart som Jellyfin, Emby og Seerr svarar, og tilbyr ny prøving ved feil.
- Fleire treff kan hentast sjølv om første side berre inneheld titlar i biblioteket.
- Sikrare samanslåing av treff og lokal tømming av søkjehistorikk per profil.

## 1.0.0-beta40 — kvart trykk byggjer berre det som endrar seg

- TV: Eit trykk på fjernkontrollen byggjer ikkje lenger om korta på ei rad som nettopp kom til syne. Før vart kvart nytt kort bygt to gonger, og det andre bygget tok 14–20 ms i det første biletet etter kvart trykk på Shield. No tek det under 1 ms.
- TV: Korta har færre usynlege delar i tilgjengelegheitstreet, så tenester som Button Mapper har mindre å gå gjennom når sida rører seg.
- TV: Rader på bibliotek- og detaljsidene («Neste», episodane og «Medvirkende») går ut til skjermkanten og tonar ut der, slik radene på Heim gjer. Før stoppa dei ved sidemargen med eit kort skore tvert av.
- TV: Toppmenyen blir verande når profilmenyen er open, og fokus går attende til avataren når han lukkar seg. Ingenting bak ein meny eller ein dialog har fokusring lenger.
- Lydspor og undertekstar har språket på appspråket og formatet med kortnamn: «Norsk · SRT» i staden for «Norwegian - SUBRIP».
- Samlingar viser ikkje lenger eit årstal, som berre var året til den første filmen.
- Kalenderen reknar ikkje lenger ein tittel tenaren ikkje kjenner, som ein feil ved henting.

## 1.0.0-beta39 — gjennomgang på Loftet: oppdatering, overskrifter og innstillingar

- Oppdatering i appen: «Installer oppdatering» opnar Android-installasjonen ved første trykk. Før henta Android fram den gøymde installasjonen frå førre oppdatering, og ingenting skjedde før andre trykk. (Rettinga verkar frå neste oppdatering, sidan det er den installerte utgåva som opnar installasjonen.)
- TV: «Anbefalinger», «Nylig tilgjengelig» og «Kommer snart» på Heim er like store som dei andre overskriftene.
- TV: Innstillingane går heilt ned til botnen av skjermen og tonar ut der. Før slutta dei 72 dp over botnen med ei tekstlinje skoren gjennom midten.
- TV: Oppdag viser ikkje lenger plakaten som ei smal stripe bak sida når ein tittel manglar bakgrunnsbilete.
- TV: Kvart kort er eitt stopp for tilgjengelegheitstenester, med tittel, episode og framdrift i namnet. Tenester som Button Mapper og Stova Heim-knapp har mindre å gå gjennom når sida rører seg.
- Bokmål: 15 tekstar med nynorske ord er retta, mellom anna «Kommende», «Tøm bildebuffer» og «Velg noe å se på».

## 1.0.0-beta38 — tydeleg fokus utan glød, rader som står stille

- TV: Kortet med fokus har ikkje lenger glød rundt seg. Det veks til 1,08 gonger storleiken, løftar seg litt, blir litt lysare og får ein skarp lys kant, som på Google TV.
- TV: Ned frå eit kort går til rada under. Før kunne fokus gå eitt kort til høgre når kortet ved sida hadde to linjer tekst, og rada hoppa.
- TV: Bortover i ei rad flyttar rada seg eitt kort per trykk, og fokus står i ro. Før gjekk fokus til kanten, og så hoppa rada fire kort.
- TV: Ei rad står i ro når du kjem inn i henne ovanfrå eller nedanfrå. Ho flyttar seg berre for venstre og høgre.
- TV: Alle korta i ei rad er like høge, for episodenamnet står på éi linje. Før vaks rada når eit kort med to linjer kom til syne, og alt under hoppa.
- TV: Rullinga held farten mellom trykka i staden for å starte frå ro kvar gong.
- TV: Kantane tonar ut i smale band. Før vart heile sida teikna på nytt i eit eige lag for kvart bilete. Grafikkbrikka på Shield har no halvparten så mykje å gjere.
- TV: Heim og radene byggjer det som kjem rett etter, medan sida står i ro.
- TV: Overskriftene på radene er mindre.
- Appen kan profilerast frå adb-skalet (`profileable`), slik at bilettida kan målast på TV. Han kan framleis ikkje feilsøkjast.

## 1.0.0-beta37 — roleg Heim på TV, tydeleg fokus og sidebyte utan mørke

- TV: Ned frå toppbiletet flyttar heile sida i éi roleg rørsle, og overskrifta på kvar rad står på same linje under toppkanten. Ingen halve rader eller halve knappar blir ståande øvst. Opp tek toppbiletet heilt tilbake med same rørsle.
- TV: Tilbake frå radene går til toppbiletet først. Først Tilbake derifrå lukkar Spole.
- TV: toppbiletet står i ro medan du er i radene, og tonar ut når radene kjem opp.
- Byte av toppbilete er ei ekte krysstoning. Før vart helten tom og mørk i eit halvt sekund mellom to titlar.
- Teksten i toppbiletet har ein skugge under seg, så ein tittel som er trykt inn i bakgrunnsbiletet ikkje syner to gonger.
- Når same rad finst for to tenarar, står tenaren i overskrifta: «Sjå vidare · Emby».
- Fokusmarkeringa «Løft»: kortet med fokus veks til 1,09 gonger storleiken, med ein mjuk skugge under og litt lys, så det er lett å sjå frå sofaen.
- Ein tittel opnar med biletet kortet hadde, utan mørk mellomside. Oppdag tek med bakgrunnen frå toppen av sida, og ein tittel utan bakgrunn får plakaten dempa.
- Sidebyte i menyen er ei krysstoning utan tom side mellom, og fokus står på menyvalet til den nye sida tek det.
- Oppstarten viser Spole-merket frå første bilete, utan mørk pause.
- Portretta under «Medverkande» tonar inn.
- TV: «Be om» står først og har fokus på Oppdag-sider.
- TV: radene rullar til ei fast venstrelinje og tonar ut der dei held fram, så ingen kort blir skorne av mot menyen.
- TV: ingen sesongfane blir skoren av, og episodane står innanfor tryggsona nedst.
- TV: sidemenyen dempar sida bak seg når han er open.
- Med toppmeny står første rad heil nedst på Heim, og den siste knappen på Heim blir aldri skjult under botnen.
- Versjonsnamnet beta36 gjekk til eit lokalt testbygg og blir hoppa over.

## 1.0.0-beta35 — toppmenyen på TV: liten og berre øvst

- TV: toppmenyen er små ord rett på biletet frå venstre kant, med profilsirkelen til høgre. Han har ingen kapsel, ingen mørk stripe og ikkje Spole-merket. Sida du er på har ei kort strek i aksentfargen under ordet. Orda har sin eigen mjuke skugge, så dei held seg lesbare over lyse bilete.
- Menyen ligg berre øvst. Han rullar vekk med sida på Heim, på biblioteksida, inne i eit bibliotek og på smarthyllene, og kjem att når du går opp. Eit bibliotek opnar med menyen øvst.
- Menyen følgjer «Sider og meny», med rekkjefølgja di og utan sidene du har slått av. Biblioteka står der Bibliotek står, også når du ikkje har festa nokon, og då i same rekkjefølgje som på biblioteksida. Søk står alltid sist, og Innstillingar ligg bak profilsirkelen.
- Biletet på Heim og på biblioteksida går heilt til toppen av skjermen.
- Profilmenyen opnar på profilen du brukar.
- Når flisa du stod på forsvinn, går fokus til sida, ikkje opp i menyen.
- «Neste» på biblioteksidene brukar dei same korta som Heim, og episodar i søket er 16:9.
- Oppdag, Nedlastingar og Innstillingar startar framleis under menyen, og der står han fast øvst.
- Versjonsnamnet beta34 gjekk til eit lokalt testbygg og blir hoppa over.

## 1.0.0-beta33 — Oppdag i Stova

- Stova kan vise Oppdag frå Seerr med Spole si Seerr-innlogging, så Stova treng ingen Seerr-konto sjølv: aktuelle titlar, kommande filmar og seriar, tittelsida med sesongar og liknande titlar, og søk.
- Stova kan be om ein tittel og trekkje tilbake ein førespurnad gjennom Spole, som personen. Spole følgjer førespurnaden etterpå, med varsel.
- `spole://discover` opnar ein Seerr-tittel i Oppdag i Spole, også når Stova startar Spole frå kald. Ei rad som blir lasta seinare, går føre plasshaldaren.
- Oppdag er berre for vaksne profilar. Ei lenkje til ein barnekonto seier no «Oppdag er berre for vaksne profilar.», ikkje at Spole er i barnemodus.
- Ingen token eller Seerr-adresse går over til Stova; bileta kjem rett frå TMDB.
- Versjonsnamnet beta32 gjekk til eit lokalt testbygg og blir hoppa over.

## 1.0.0-beta31 — eitt rørslespråk, toppmeny på TV og profilbyte som ei rørsle

- Heile appen rører seg likt: fem faste lengder for fokus, endring, ark, landing og sidebyte. Med redusert rørsle tonar alt på 100 ms i staden for å kutte.
- Radene på Heim kjem inn éi og éi, ovanfrå og ned, når innhaldet er klart: etter oppstartsbiletet, når du kjem tilbake til Heim, og etter profilbyte.
- Profilbyte frå menyen i hjørnet: biletet du vel, glir opp til profilsirkelen og landar der; det gamle innhaldet forsvinn med ein gong, og det nye kjem inn i tur og orden.
- TV: «Meny» under Utsjånad har fått eit tredje val, Toppmeny: Spole-merket, Heim, dei festa biblioteka og smarthyllene, Oppdag og Søk på éi line øvst, med profilsirkelen til høgre. Innstillingar ligg bak profilsirkelen. Opp frå innhaldet går til lina, Ned går attende.
- Søk på TV har eit eige tastatur ved sida av treffa, så systemtastaturet ikkje lenger dekkjer resultata. Tilbake frå treffa går til siste tast, ikkje ut av søket.
- Søk er rolegare: gamle treff står til nye kjem, eigen tenar viser treff før Seerr svarar, og eit ord hamnar i historikken først når du går inn i resultata.
- Spelaren hoppar òg over resymé og førehandsvising. Knappen står i 6 sekund og så berre medan kontrollane er framme. Rulletekst som går heilt til slutt gir «Neste episode» i staden for eit hopp til svart. OK på hopp-knappen på TV hoppar no, i staden for å pause.
- Lyd- og undertekstval blir hugsa per serie, òg «av», og følgjer deg til neste episode. Eit val på tittelsida vinn framleis.
- Seriesida: episoderada på TV opnar på neste episode, og sesongbyte held høgda med plasshaldarar i staden for å tømme lista.
- Éin framdriftsline overalt: 4 dp, kvitt spor, aksentfyll.
- Varsel- og åtvaringsfargane følgjer aksenten, så ein feil ser aldri ut som eit val i jule- og haustpalettane. Profilar utan bilete får kvar sin farge frå namnet. Tekst over bilete er heiltdekkjande i staden for halvgjennomsiktig, og plasshaldaren for bilete følgjer temaet.

## 1.0.0-beta30 — Stova får radene, handlingane og spelestatusen

- Stova kan vise radene til ein Spole-person: ein Stova-profil som følgjer ein person i Spole og ikkje har eigen konto der, får «Hald fram», nye filmar og nye seriar frå Spole, henta med Spole si innlogging (til dømes Eilev sine Emby-rader utan passordet hans i Stova). Radene har aldersgrensa med, så Stova sin hero held seg innanfor alderen til profilen, og nye episodar av same serie er eitt kort.
- Stova kan be Spole merkje ein tittel som sett eller fjerne han frå «Hald fram», og opne ein tittel frå starten.
- Spole seier frå til Stova når ein film spelar, pausar eller stoppar, så kino-modus i Stova kan dimme lysa.
- Emby sender no aldersgrensa på titlane, sidan Spole ber om ho.
- Norske aldersgrenser står som alder: «NO-15» blir «15 år», og «NO-A» blir «Alle».
- På TV har kortet du står på marg til høgre kant også, så det ikkje blir kutta. Høgre-pila på siste kortet i ei rad blir verande der i staden for å hoppe ned i neste rad.
- Som i Stova blir resten av hylla ikkje lenger dempa når du står på eit kort; berre kortet med fokus veks.

## 1.0.0-beta29 — Heim på TV som i Stova

- Heim på TV har eit stort toppbilete som går ned til den første hylla, og den hylla står heil nedst på skjermen. Dei andre radene kjem når du går ned, og tonar ut litt over botnen i staden for å kike fram. Biletet går vidare bak hylla heilt ned og brukar det reine bakgrunnsbiletet, så ein trykt tittel ikkje står to gonger.
- Toppbiletet seier det du treng: ratingane fyrst (TMDB, Rotten Tomatoes og serverens eigen poengsum når TMDB manglar), så år, lengd og aldersgrense. «Episode» og «Film» står ikkje lenger. Har du byrja, står det kor mykje som er att («10m att»). To liner med handling, og logoen er like stor som i Stova.
- Biletet i toppbiletet syner meir, som bakgrunnen i Stova, og heile toppbiletet er mindre mørkt.
- Korta har Stova sin stil som standard: 20 dp runde hjørne, og eit nytt fokusval, «Løft, som Stova», der kortet du står på veks utan ring og dei andre på hylla dempast. Framdrifta i «Sjå vidare» er ei 4 dp linje i aksentfargen. Knappar og menyar har framleis ring. Ei eining som framleis hadde den gamle standarden (mjuke hjørne og kvit ring) får den nye éin gong; andre val blir ståande.
- Miniatyrbileta i «Sjå vidare» var 1,26 gonger for store etter at dei tona inn, så titlar som «Kongen befaler» miste starten. No får dei sin eigen storleik.

## 1.0.0-beta28 — eigne profilar, og Spole saman med Stova

- Ein konto i hovudprofilen, til dømes Emby-kontoen til eit barn ved sida av Jellyfin-kontoen til ein forelder, kan få sin eigen profil: Tenestene dine → Profilar → «Eigen profil for …». Profilen er vanlege Spole med berre den kontoen, han ligg i profilmenyen i hjørnet, og ingen ny innlogging trengst. Hovudprofilen held fram med alt.
- Frå ein barneprofil til ein eigen profil krev PIN-en, som til hovudprofilen. Frå ein eigen profil til hovudprofilen krev han ikkje.
- Hovudprofilen blir ikkje lenger kalla opp etter ein konto som har sin eigen profil, så han får att namnet og biletet til eigaren.
- Stova kan logge inn med Spole: i Quick Connect-steget i Stova godkjenner Spole koden, og Stova får si eiga innlogging frå Jellyfin. Ingen innlogging blir delt mellom appane.
- Stova får vite kvar avspelinga stoppa, så «Hald fram» i Stova er rett med ein gong.
- Stova kan opne Spole som ein bestemt person (`spole://profile`), vise profilane i Spole som fliser med profilbiletet, og ta Spole med når nokon byter profil i Stova. Spole går aldri ut av ein barneprofil med PIN på denne måten.
- Opnar Stova eit bibliotek, går siste Tilbake frå rota av det tilbake til Stova. Det same gjeld tittel-detaljar Stova opna.

## 1.0.0-beta27 — førehandsbiletet ved spoling ligg der du spolar

- Biletet som viser kvar du spolar til, ligg no rett over punktet på tidslina og følgjer det, i staden for midt på skjermen. Det stoppar ved endane av tidslina.
- Biletet er enklare: berre sjølve biletet med ein tynn kant og tida inni, utan boks rundt. «+10 s»-merket blir ikkje vist oppå når biletet viser tida.
- Spolar du med skjulte kontrollar på TV, ligg biletet rett over den vesle tida nedst på skjermen.

## 1.0.0-beta26 — biblioteklenkjer og TV-navigasjon

- Stova og andre Android-startarar kan opne eit bestemt Jellyfin- eller Emby-bibliotek i Spole. Opninga brukar den lagra kontoen og følgjer grensene for barnemodus.
- TV: Når du går bortover i «Hald fram å sjå» og tilbake, kjem den første flisa tilbake med rett avstand til kanten. Rettinga gjeld også andre rader med same rulling.
- Raske trykk opp og ned i eit rutenett held fjernkontrollfokuset i same kolonne.
- TV: Bibliotekredigeraren får fokus på den første raden, også når biblioteka må lastast først.

## 1.0.0-beta23 — Stova-lenkjer og medverkande på TV

- Stova og andre Android-startarar kan opne rett Jellyfin-/Emby-tittel i Spole, både når appen køyrer og etter kaldstart. Lenkja bruker den eksisterande innlogginga og respekterer kontogrensene og barnemodus. Dette er første offentlege APK med Stova-koplinga som vart prøvd på Shield.
- TV: filmar med medverkande brukar plassen under handlingane i staden for å halde av tre firedelar av skjermen til heroen. Heile portrett, namn og rollar kjem fram; korta får meir breidde ved stor skrift.

## 1.0.0-beta22 — lokal Shield-oppdatering, ikkje publisert

- Rettar tittelopning frå eit faktisk Stova-kort når Android gjenbruker ei eksisterande Spole-oppgåve. Hovudskjermen kan no ta imot sjølve tittellenkja, i tillegg til dei interne lenkje-ekstraa, med same validering og konto-/barnegrenser.
- Den kortliva lenkjemottakaren deler ikkje lenger oppgåvetilknyting med hovudskjermen, og handterer også ein ny lenkjeintensjon på ein eksisterande mottakar.
- Lokal beta21 synte rett detaljside ved direkte ADB-kall, men faktisk Stova-korttrykk opna framsida. Beta22 er signert og installert over beta21 på Shield; faktisk Stova-korttrykk opnar no rette Jellyfin-detaljar både varmt og etter kaldstart. Back lukkar detaljane til Spole-framsida. Sjå [verifiseringa](docs/VERIFICATION_v1.0.0-beta22-local.md).

## 1.0.0-beta21 — lokal Shield-oppdatering, ikkje publisert

- Stova og andre Android-startarar kan opne Jellyfin-/Emby-detaljar eller avspeling gjennom `spole://open`, med streng validering og eksisterande innlogging i Spole.
- Lenkjene følgjer kontogrenser og barnemodus. Barn opnar berre eige innhald i sitt eige skal; ei lenkje kan ikkje gå tilbake til vaksenkontoen eller eit anna barn.
- Sjå [lenkjekontrakten](docs/LAUNCHER_LINK.md) og [lokal Shield-verifisering](docs/VERIFICATION_v1.0.0-beta21-local.md). Signert produksjons-APK er installert over beta20 på Shield. Etter at brukaren logga inn, er ekte varm og kald detaljopning stadfesta for ein Jellyfin-film frå Stova. Ingen ny APK-release er publisert.

## 1.0.0-beta20 - «Episode 5» i staden for «TBA»

- Episodar som tenaren ikkje har namn på enno, heiter no «Episode 5» på episodekorta, i staden for «5 · TBA». Det gjeld også kommande episodar som Seerr har kunngjort.
- «TBA», «TBD», «N/A» og «-» er fjerna frå tekstane under smarthyller, i barnemodus, i nedlastingane, i radene og i valet av episodar å laste ned. Ekte namn som «TBA at Midnight» står som før.

## 1.0.0-beta19 - ingen flytande namn ved ikona på TV

- TV: sidemenyen viser ikkje lenger namnet på ikonet med fokus («Heim», «Bibliotek» …) i ei eiga boble som stakk ut over heroen. Fokusringen viser kvar du er.
- TV: knappen «Avspelingsval» i avspelaren og «Tilpass biblioteksida» i biblioteket viser heller ikkje namnet sitt over biletet når dei får fokus.
- Namna er framleis med for TalkBack. På telefon og nettbrett viser «Tilpass biblioteksida» namnet når du held inne knappen.

## 1.0.0-beta18 - ny avspelar: roleg OSD, eigne undertekstar og framdrift utan nett

- Avspelaren har eit rolegare OSD. TV har tidslinja og éin knapp, «Avspelingsval»; mobilen har spel/pause og spoling og den same knappen. I menyen ligg lydspor, undertekstar, kapittel, fart (0,5–2×), lyd- og tekstforsinking, kvalitet, biletfylling, rotasjon, minispelar og statistikk. Tilbake går eitt nivå opp.
- ASS/SSA-undertekstar blir teikna i appen med originale stilar, plasseringar, animasjonar og innebygde fontar, i staden for å bli gjort om til rein tekst. Er originalen for stor eller kan ikkje hentast, får du tenaren sin vanlege tekst i staden for ingen.
- PGS/SUP og DVD-tekst i MKS blir viste lokalt når tenaren tilbyr fila, utan at tenaren må brenne dei inn i biletet.
- Førehandsbilete over tidslina når du spolar, for Jellyfin-titlar med trickplay.
- Mobil: dra opp og ned til venstre for lysstyrke og til høgre for volum; knip for å fylle eller tilpasse biletet.
- Framdrift frå nedlastingar du ser utan nett, blir lagra og send til tenaren når nettet er tilbake, også etter at appen har vore lukka. Ei innlogging på ei anna teneste tømmer ikkje lenger det som ventar.
- Ei undertekstline som varer lenger enn videoen, held ikkje lenger episoden i gang ved slutten. Nedteljinga til neste episode kjem som ho skal.
- Ei undertekstfil som ikkje kan lesast, slår av teksten i staden for å stoppe filmen.
- TV: heroen på Heim byter tittel også når fokus står på knappane hans, slik han gjorde før; eit trykk på fjernkontrollen startar ventetida på nytt.

## 1.0.0-beta17 - nytt «Neste episode», rolegare TV-sider og fokus som finn heim

- Avspelaren: «Neste episode» er eit roleg hjørnekort utan bilete, med namnet, sesong og episode, «Spel neste» og «Skjul». Nedteljinga fyller «Spel neste» sakte frå venstre i staden for å vise sekund; når knappen er full, startar neste episode.
- TV: heroen på Heim og i Bibliotek har eit bilete som held fram under første rad og tonar ut i sida, i staden for å stoppe i ei line. Det tonar ut gjennom eiga gjennomsikt, så sesongbakgrunnen viser gjennom.
- Framsida viser ikkje lenger Jellyfin-logo og namn ved radene. Namnet står berre der to tenarar har same rad.
- Bibliotek i menyen opnar alltid biblioteksida på TV, ikkje den siste smarthylla eller biblioteket du var i. Tilbake frå eit bibliotek gir fokus til flisa eller «Bla i alt» du kom frå, med sida der ho var.
- Smarthylle-sida: «Overrask meg» er borte, og «Endre» står sist blant vala. Bileta øvst byter seg og held fram under vala, og fokus startar på første tittel.
- Oppdag: «Dine førespurnader» og «Alle»-sidene viser bakgrunnsbiletet til det som har fokus, og plakatane har namn der sida ikkje har toppfelt. Tilbake frå «Alle», ein sjanger eller «Dine førespurnader» gir fokus til der du var. Pil høgre sist i ei rad blir verande i rada.
- Søk på TV: pil ned går frå søkjefeltet til resultata, og fokus blir verande når lista rullar. Treffa under «I biblioteka dine» har ikkje lenger «I biblioteket» på kvart bilete, og titlar du kan be om har namn under plakaten.
- Tittelsida: Tilbake frå ein tittel i «Liknande titlar» går til tittelen du kom frå. «ferdig 21:25» står berre på titlar som kan spelast.
- Personsida: «Les meir» blir «Vis mindre» i staden for å forsvinne med fokuset. «Kalender» på Heim har fokusring, og «Dine førespurnader» rullar utan å kutte tittelen.

## 1.0.0-beta16 - fokusringar som følgjer forma, roleg Oppdag

- TV: fokusringen følgjer forma på det du står på. Medverkande og personar får ring rundt ansiktet, ikkje ein boks rundt bilete og namn. Episodar får ring rundt stillbiletet, slik plakatar har.
- TV: lenker og faner som «Les meir», «Alle 114», «På veg» og samandraget på tittelsida får luft mellom tekst og ring; ringen skjer ikkje lenger gjennom bokstavar.
- TV: knappane i heroen på Heim og i Bibliotek, «Trailer», «Følg i kalenderen», «Hopp over intro», «Hald fram» og «Prøv igjen» i avspelaren og knappar i dialogar, søk, kalender, profilar og innstillingar har no synleg ring i knappens eiga form. Ringen ligg på knappen, ikkje rundt den usynlege trykkflata.
- TV: doble ringar på sekundærknappar er borte, menyknappar og sesongfaner har same form på markering og ring, og «Avbryt» i be om-arket er ein pille i staden for ein oval.
- Oppdag på TV: toppfeltet har fast høgd og to liner: tittel, og år · vurdering · type · status. Samandraget og lange fakta ligg på tittelsida.
- Tittelsida for titlar frå Seerr viser TMDB-vurdering og Rotten Tomatoes, og toppen er lågare, så medverkande er synlege utan å rulle.
- TV-tittelsida: pil opp frå knappane går til samandraget når det er meir å lese, og OK opnar heile teksten. Før kunne fjernkontrollen ikkje nå det.

## 1.0.0-beta15 - stødig TV-fokus og lettare førespurnader

- TV-framsida: fokus hoppar ikkje lenger til sidemenyen når heroen byter tittel. Fakta-lina i heroen tok fokus utan synleg ramme, og når heroen byta, sende Android fokus til menyen. Fokus startar no på «Spel av», og ned frå kontoknappen går til heroen.
- Mobil: «Be om» og «Be om sesongar» ligg fast nedst på tittelsida, slik «Spel av» gjer for titlar du har.
- Å be om ein film er eitt lite ark: tittel, konto, kvalitet og lagringsstad når kontoen har lov, varsel og «Send førespurnad». På TV får arket plass på éin skjerm og startar på «Send førespurnad». Seriar beheld sesongvalet.
- Oppdag på TV: rada med fokus legg seg rett under toppfeltet, utan halve rader over. Førespurnadene dine viser eige bakgrunnsbilete og samandrag i toppfeltet.

## 1.0.0-beta14 - Oppdag og førespurnader på éin stad

- Oppdag og Aktivitet er slått saman. Aktivitet er ikkje lenger ei eiga fane: «Dine førespurnader» står øvst i Oppdag, med fanene Alle, På veg og Klare, og Tenaren for administratorar.
- Oppdag har rolege rader frå Seerr: Populært no, Filmar som kjem, Seriar som kjem, Folk og Sjangrar. Plakatane har verken tekst eller knappar under seg, og kvar rad lastar for seg. «Alle» på slutten av ei rad opnar heile lista.
- På TV viser toppfeltet tittelen som har fokus, med bakgrunnsbilete, fakta, status og samandrag. Søket er eit ikon øvst.
- Søket finn folk med bilete. Kvar person har si eiga side med det du alt har og det dei elles har laga.
- Tittelsida for Seerr-titlar har handlingar som ord med ikon: Be om, Trekk tilbake, Varsel og Trailer. Rollelista opnar personsida, og Liknande titlar og Tilrådd ut frå denne står som plakatrader.
- Be om-arket kan velje Utgåve (Standard eller 4K), Kvalitet og Lagringsstad med ledig plass, for kontoar som har lov i Seerr. «Send førespurnad» er lime tekst med pil.
- Etter sending blir du verande på tittelsida, og statuslina seier «Førespurd» med ein gong.

## 1.0.0-beta13 - smarte hyller med valt innhald

- Nye smarte hyller blir knytte til vald tenarkonto og valt bibliotek. Frå rotnivået må du velje bibliotek før lagring. Fleire bibliotek, alle biblioteka på tenaren eller alle tenarar er uttrykkelege val.
- Same avgrensing gjeld på framsida, i biblioteket, i menyen, i førehandsvising og i spørjingane til tenaren. Tomt bibliotekval blir aldri tolka som alle bibliotek.
- Eldre hyller og sesongmalar er bevarte. Dei står tydeleg som «Alle tenarar» til ein vel noko anna.

## 1.0.0-beta12 - tettare tekstgrupper og gjennomgått grensesnitt

- Serienamn og episodeinformasjon følgjer den faktiske teksthøgda. Korte titlar og manglande episodefelt lagar ikkje tomme linjer mellom felta, medan kunstfelt og handlingar held seg stabile.
- Betre plass til stor skrift i framsidekort og nettbrett-hero. Klare årstal, episodetitlar og lydspornamn utan doble felt eller tekniske standardnamn.
- Større avspelingskontrollar på nettbrett, tydeleg tidslinje under spoling og betre plassering og lukking av avspelingsstatistikk.
- Ryddigare TV-meny og biblioteksfilter, jamnare kalenderkunst og ein samla tomtilstand for nedlastingar.
- Rolegare Halloween- og julepynt, synlege sesonginngangar, førehandsvising av tema og lesbar undertekstførehandsvising.
- Stødige konto- og oppdateringsdialogar, nøytral kjeldemeny og omsett sluttid i spelaren.

## 1.0.0-beta11 - enklare spoling og betre episodeframdrift

- Dobbeltrykk på store sideflater av videoen for å hoppe 10 sekund bakover eller framover på mobil og nettbrett. Nye trykk blir tekne imot også medan hoppet bufrar.
- Reine spolingsikon på kvar side av videoen og ein diskret visuell puls. Gestvisinga har ingen forklaringstekst eller ekstra boksar.
- Tidslinja fyller breidda. Nettbrett har eit 64 dp stort dragområde, større handtak og tydelegare tidsmerke i begge retningar.
- Pause og bakgrunn lagrar framdrift, også under bufring. Ein pausa spelar sender ikkje same posisjon kvart tiande sekund.
- Fersk framdrift frå tenaren erstattar eldre, stadfesta lokale posisjonar. Heim oppdaterer «Sjå vidare» og neste episode når ei økt startar, pausar, stoppar eller byter episode.

## 1.0.0-beta10 - smarte hyller med meir plakat og mindre tekst

- Flisa for ei hylle i biblioteket er tre plakatar som fyller henne kant til kant, med namnet på éi linje nedst. Undertittelen er borte.
- Rada på framsida har hylleikonet framfor tittelen og sluttar i eit «Sjå alle»-kort i staden for ein knapp under rada.
- På mobil står filteret, sorteringa og «Skjul sette» på hyllesida på éi rad som rullar sidelengs.
- Byggjaren har mista forklaringsavsnitta. Periodane viser datoane sine i brikkene, og lange sjangerlister faldar seg bak «Fleire sjangrar».

## 1.0.0-beta9 - tettare mobilframside og tydelegare avspelingskort

- Mindre luft mellom hero-prikkane og den første innhaldsrada på mobil. Dei andre radene held sin vanlege avstand, og karusellprikkane har framleis 48 dp treffflate.
- «Spelar no» viser heile cover ved sida av teksten. Popupen har stabile bilde- og handlingsfelt, val mellom økter og lesbar vising med stor skrift.
- Heim sjekkar Emby-avspelingar kvart tredje sekund, også når ingen spelar. Avspelingspopupen sjekkar begge tenestene kvart andre sekund. Nettverksfeil får nytt forsøk, og sein framsidelasting kan ikkje overskrive nyare økter.
- Mindre toppfelt på TV, jamnare tittellinjer og ei kompakt «Neste»-rad i biblioteket på breie flater. Mobilbiletet held same minimumshøgd som i beta8.
- Sesongførespurnader med same medie-ID deler cover i Aktivitet. Sesongveljaren viser kvar sin status; detaljar, varsel og tilbaketrekking gjeld den valde førespurnaden.
- Rolegare TV-fokus og namn ved fokuserte ikon i ein samanfalda sidemeny.

## 1.0.0-beta8 - roleg side for ei hylle og hyller som kjem fram med ein gong

- Sida for ei hylle opnar på hylla sjølv: bakgrunnsbilete frå titlane, ei vifte av plakatar på breie skjermar, namnet, «Overrask meg» og «Endre». Toppen har ingen ekstra tekst; tala står på filteret.
- Filter for filmar og seriar, sortering som blir lagra på hylla, «Skjul sette» og eit «Ny»-merke på titlar frå dei siste 14 dagane.
- Hyller blir teikna med ein gong frå det siste svaret frå tenaren, og det ferske svaret tek over etterpå.
- Ei ny hylle står på framsida med ein gong. Ei hylle frå ein mal startar på «Heile året», og byggjaren seier når ein seinare periode byrjar.
- Raske trykk opp og ned på fjernkontrollen held kolonna i alle rutenett, også i biblioteket og barnemodus.
- Biblioteksfiltera påverkar ikkje lenger hyllene, og ned frå ein brytar i Tilpass-radene går til knappane i same rad.

## 1.0.0-beta7 - smarte hyller i biblioteket og på framsida

- Smarte hyller: ein regel av stikkord og sjangrar frå tenaren, på tvers av alle bibliotek. «Eller» tek med alt som har eitt av dei, «Både stikkord og sjanger» berre titlar med begge.
- Sida for ei hylle viser filmar og seriar kvar for seg, med mindre omslag enn biblioteket elles.
- Byggjaren startar frå malar (Halloween, Jul, Julekalender, Påskekrim), tilbyr sjangrar og stikkord frå tenaren som brikker og viser kor mange titlar regelen gir.
- Plassering per hylle: biblioteket, ei eiga rad på framsida per tenar og sidemenyen på TV og nettbrett. Rada på framsida kan flyttast, skjulast og få eige kortformat; raden «Smarte hyller» kan flyttast og skjulast på biblioteksida.
- Malane kjem fram av seg sjølv i perioden sin, også på framsida.
- Emby får sjangrar i byggjaren og biblioteksfilteret og forslag til stikkord, sjølv om Emby ikkje svarar på den vanlege filterlista.
- På TV ventar tastaturet på OK i hyllebyggjaren og oppsettet av tenarar, og opp/ned går alltid ut av tekstfeltet.
- Første kort i ei rad på framsida blir ikkje lenger skore av mot sidemenyen når «Rolege overgangar» er av.

## 1.0.0-beta6 - sesongpynt i to nivå og Halloween i biblioteket

- Sesongtema kan følgje kalenderen: Halloween frå 20. oktober til 1. november og jul frå 1. desember til 13. januar. Fargane du har valt sjølv, blir verande lagra og kjem tilbake etter sesongen.
- Pynten har nivåa «Av», «Litt» og «Mykje». «Litt» gir logo, helsing og ein figur på tidslinja og i lastehjulet. «Mykje» legg til glør eller snø, scener og ein edderkopp i TV-menyen når fjernkontrollen ligg i ro.
- Halloween får ei eiga side i biblioteket med titlar tenaren har merkt «halloween», og deretter skrekkfilmar. Barneprofilar får berre dei merkte titlane, og jul brukar «christmas». Inngangen er ei rad i TV-menyen og helsinga på Heim.
- Knotten på tidslinja i spelaren er eit gresskar eller snøfnugg i sesongen, med same storleik og plass.
- Små påskeegg: sju raske trykk på Spole-logoen, eller ↑↑↓↓←→←→ på fjernkontrollen.
- Pyntescena i menyen legg seg ikkje lenger over Innstillingar når menyen er lang.

## 1.0.0-beta5 - avgrensa minnebruk og tryggare profilbyte

- Kalender og filmutgjevingar bruker fire arbeidarar og projisert metadata med avgrensa minne- og diskcache.
- Emby-bilete og Jellyfin-socket bruker autentiseringsheader. Oppgraderinga ryddar eldre bilettoken frå dashboard-cache.
- Kontobyte tilbakekallar gamle jobbar og spelarar. Deaktivering av PIN krev rett kode, og sein innlogging kan ikkje skrive til ein annan profil.
- Wi-Fi-valet kontrollerer nettransporten og tillèt kabel. Nye nedlastingar har eit lagringsbudsjett og bevarer ledig plass.
- Kompakt bibliotekhero når kunst manglar, jamn lukkeknapp i ark og språkressursar for foreldreval og barnemeny.
- Demo-omtalar, sesongtekst, datoar og framdrift følgjer språkvalet på nynorsk, bokmål og engelsk.
- TV viser innloggingsknappen òg når ein endrar ei eksisterande tilkopling.
- Nøktern CI: bygg, lint og einingstestar; kort telefonkontroll på PR og utvalde telefon-/TV-regresjonstestar manuelt før release. Jev er valfri rådgjeving berre ved manuelt aktiverte køyringar.

Verifisering og attståande releaseprøver: [status for stabil 1.0](docs/STABLE_1_0_PROGRESS.md).

## 1.0.0-beta4 - finn tenarane på nettet og enklare innlogging med fjernkontroll

- Første skjerm leitar etter Jellyfin- og Emby-tenarar på det lokale nettet og viser dei som store kort. På TV får første tenar fokus, og ein vald Jellyfin-tenar opnar «Godkjenn på mobilen» utan at noko må skrivast.
- Ei skriven adresse som `192.168.1.20` blir prøvd med Jellyfin- og Emby-portane før innlogging. Ei Emby-adresse i Jellyfin-flyten får namnet sitt i feilmeldinga.
- Emby-brukarar som tenaren viser, blir viste som val. Seerr på same maskin blir fylt inn automatisk på lokalnettet.
- Startknappar og «Logg inn» er aldri grå på TV, startfokus hamnar aldri i eit tekstfelt, og brytarar og «Endre» har synleg fokusring.
- Velkomstskjermen på TV viser ein roleg animasjon utan tekst: tenar, godkjenning på mobilen og TV-en som slår seg på.
- Avspeling som har kome seg etter eit nettverksbrot og spelt vidare eitt minutt, tel ikkje lenger mot neste brot. Ein lang episode over tunnel stoppar ikkje på tredje korte brot.


## 1.0.0-beta3 - personleg kalender med Seerr

- Sonarr og Radarr er fjerna som direkte tilkoplingar. Oppgraderinga fjernar gamle adresser og nøklar og bevarer Jellyfin, Emby, Seerr og appvala.
- Ny personleg kalender frå eigne seriar, favorittar, førespurnader og lokale følgjeval, med Seerr-datoar for episodar og digitale filmpremierar.
- Luftigare datooversikt, film-/episodefilter og grupper for episodar som kjem same dag. Heim viser neste hending per serie; kalenderen viser heile perioden.
- Følg eller skjul film og serie frå detaljane. Titlar utan dato i perioden får eiga liste, og avspeling krev ei stadfesta bibliotekskopi.
- Kalenderen kan bli klar før den større gjennomgangen av filmutgjevingar. Paginering og mellomlager erstattar gamle avkortingar.


## 1.0.0-beta2 - betre bibliotek på mobil og TV

- Biblioteket får eigne val for cover, miniatyr, banner, logo, rutenett og liste, med kortstorleik og brytarar for titlar, vurderingar, sett-merke og usette episodar.
- «Hald fram» og «Neste episode» er samla i «Neste» i biblioteket, med eitt kort per serie og eigne kjelder.
- Filmkort viser årstalet tett under tittelen. Seriekort får jamne breie bilete utan høge, tomme fokusrammer.
- Bilete startar å laste før filtermetadata er klare, med bilete tilpassa kortstorleiken og avgrensa førehenting.
- Sett film får ei diskret kvit hake; faktisk tal på usette episodar kjem frå tenaren.

## 1.0.0-beta1 - stabile spelarkontrollar og samordna innstillingsrader

- Spoleknappane held same plass når avspelinga buffer etter spoling. Lastestatus bruker den faste knappflata.
- Mindre og nøytral play-/pauseknapp, enkle spolepiler og rolegare tidsvising med jamne talbreidder.
- Nedlastingar har same innrykk som dei andre innstillingsradene og ligg under varsel.
- Ny versjonsserie: 1.0.0-beta1, beta2 og vidare fram mot stabil 1.0.0.

## 0.18.0-beta17 - spoling utan preview

- Preview-boksen ved spoling er fjerna frå mobil og TV. Play- og spoleknappane held same plass ved knappetrykk og drag på tidslinja.

## 0.18.0-beta16 - dynamisk mobil-toppmeny og stabil detaljkunst

- Logo, søk og profilbilde på mobilframsida ligg høgare: systemmargane blir brukte éin gong og tilpassar seg statuslinje og kamerautskjering. Parallax og sveiping er bevarte.
- Detaljpopupen brukar riktig bakgrunnskunst frå opninga og held biletet stabilt når metadata kjem. Manglande bakgrunn blir lasta inn utan eit kort glimt av poster eller miniatyrbilete først.

## 0.18.0-beta15 - mobil-Hero med bakgrunnskunst og sveiping

- Mobil-Hero prioriterer bakgrunnskunst frå filmen eller serien framfor miniatyrbilete med innebygd tekst.
- Sveiping med touch følgjer fingeren i begge retningar, med fast toppmeny og vanleg vertikal rulling.
- Større trykkflater på sideprikkane og ein ny pause før automatisk bytte etter sveiping.

## 0.18.0-beta14 - TV-fokus, rolegare spoling og betre serieside

- Oppdateringsvarselet på TV får startfokus og tydeleg fjernkontrollnavigasjon. Fokus følgjer nedlasting, avbryt og installer.
- TV-Hero har mjukare biletovergang og stabile handlingsknappar; mobilframsida får ein eigen Hero.
- Spoling viser éi nøytral tidsmelding utan doble tal eller blinkande null. «Fyll skjermen» er fjerna frå TV-OSD.
- Sesongane ligg nærare handlingane, med meir luft under logoen og mellom opplysningane.
- Nesten ferdige episodar blir ikkje lagde tilbake i «Hald fram» av lokale data. Jellyfin-statusen får siste ord.

## 0.18.0-beta13 - mjukare Hero og raskare profilbyte

- TV-Hero tonar det nye biletet inn over det førre, med førehandslasta bilete og kortare tekstovergang.
- Bibliotekkorta i barnemodus opnar biblioteket utan fast valramme og hake på mobil og TV.
- Profilpopupen opnar raskare med mindre skalering og utan vertikal gliding.
- «Legg til barneprofil» er fjerna frå profilpopupen. Valet finst framleis under «Tenestene dine».


## 0.18.0-beta12 - betre detaljvising på mobil

- Kunst heilt ut til kantane på telefon, med tittel eller serielogo og sentrerte episodeopplysningar og vurderingar.
- «Spel av» / «Hald fram» ligg fast over gestfeltet medan omtale, sporval og episodar kan rullast.
- Den generiske «Detaljar»-overskrifta er fjerna. Lukkeknappen ligg fast over kunsten.
- Detaljarket får meir plass på telefon og held høgda stabil medan metadata lastar.
- Knappetekst og TMDB-merke får plass også med skriftstorleik 2.0.

## 0.18.0-beta11 - rolegare TV-framside og betre avspelingskontroll

- TV-spelaren viser klokka øvst til høgre og tid att under tidslinja.
- Avspelingsinfo er av som standard, òg éin gong ved oppdatering. Brytaren verkar straks og bevarer seinare val.
- Lågare hero gir plass til heile første rad. Teksten får meir luft, og kjeldelogoen er fjerna frå heroen.
- Heroen byter tittel på TV sjølv med fokus og rolege overgangar; fjernkontrolltrykk startar ventetida på nytt.
- Kjelde står berre til høgre i radoverskriftene. Episodeopplysningane ligg tettare under korttitlane på TV.
- Teknisk medieinfo i detaljvisinga får ein eigen brytar, av som standard. Skjul TV-sidebar ligg under utsjånad.

## 0.18.0-beta10 - opnare menyar og meir oversiktlege detaljar

- Innstillingar og undermenyar får frittståande ikon, opne rader og visuelle døme på utsjånadsval.
- «Sider og meny» samlar tilpassing av framsida, biblioteksida og menyvala.
- Bibliotekfilter får kortare etikettar og samlar sett-status og oppløysing under Filter.
- Film- og seriedetaljar får rolegare kjeldenamn, betre plass til vurderingar og større episodekort på TV.
- Vurderingar frå biblioteket blir tekne med inn i detaljane og bevarte når eit oppfølgingskall manglar dei.
- Søk får eit ope søkjefelt, historikk som rader og bibliotektreff grupperte etter medietype.
- Avspelingsmenyane markerer valt alternativ med hake; kvalitetsvala får korte forklaringar.
- Tomvisingar og lasteplasshaldarar får eit lettare uttrykk. Hovudsidebaren har same utsjånad som før.

## 0.18.0-beta9 - globalt søk, og undertekst utan stopp på TV

- **Rettar krasj** når du trykte «Sjå fråkopla» på ei ferdig nedlasting.
- **Globalt søk** på mobil og nettbrett: søkeikonet ved profilbiletet opnar eit eige søk i
  biblioteka og i Seerr samstundes, med treff frå biblioteka først. Søket hoppar ikkje lenger til
  Oppdag. Søkelina på framsida er av som standard; «Søkelina på framsida» under Innstillingar →
  Heimskjerm hentar henne tilbake.
- **Nedlastingar** er ute av menyen som standard på mobil og nettbrett og har eiga rad i
  Innstillingar, under Avspeling. «Nedlastingar i menyen» under Heimskjerm legg fana tilbake.
- Nedlastingssida: teksten i kortet øvst får plass ved sida av eller over knappen, framdriftslinja
  er synleg, lange titlar sluttar med «…», og storleikar har desimalkomma (53,6 MB).
- **Undertekst stoppar ikkje lenger biletet** rett etter start på TV. Teksten blir henta ved sida
  av videoen og slått på når han er klar. Første gong ein episode blir spelt, kan teksten kome
  nokre sekund etter biletet. Ved direkte avspeling er lydspråket valt før avspelinga startar.
- Framsida: skjelett berre første gong ho lastar, same rekkjefølgje mellom tenarane kvar gong,
  toppbiletet byter ikkje tittel medan du ser på det, og nye forsøk etter feil ventar lenger og
  lenger (frå 1 til 30 minutt). Grensa for kort gjeld per tenar, så éin tenar ikkje fortrengjer
  den andre, og lagra bibliotekval tømmer ikkje lenger framsida.
- Sjangrar blir omsette i detaljvisinga, «Stats for Nerds» i TV-spelaren er omsett, tida i
  TV-spelaren viser timar for lange filmar, og TV-biblioteket held botnkanten fri når du blar.

## 0.18.0-beta8 - tilpass framsida

- **Tilpass framsida**: éin meny under Innstillingar → Heim for alle radene på framsida. Kvar rad
  finst no per teneste («Hald fram · Emby», «Nye episodar · Jellyfin» osv.) med eigen brytar og
  eigen plass. Du kan til dømes vise seriar frå Emby og ikkje frå Jellyfin.
- Kvar rad kan hente frå dei biblioteka du vel, per teneste. Framsida har no eit eige
  biblioteksval, skilt frå Bibliotek-fana.
- Filter per teneste, med «Vis alt frå …» og «Skjul alt frå …», og kortformat per rad.
- Favorittar er delte per teneste, som dei andre radene.
- Skjulte rader blir ikkje henta frå tenaren.
- Dei gamle innstillingane blir tekne med over automatisk.

## 0.18.0-beta7 - nedlasting som verkar, og ein raskare heimeskjerm

- **Rettar nedlasting.** Forhandlinga med tenaren brukte ein nøktern standardprofil (H.264 og
  stereo-AAC) i staden for det eininga faktisk kan spele. Filer med 5.1-lyd, HEVC eller 4K vart
  difor avviste som «ikkje direkte». No gjeld same vurdering som for avspeling, med FFmpeg-lyd.
  Ein bilettekst (PGS) som standard gjer ikkje lenger fila til eit avslag, og ingen
  straumingsgrense avgrensar ei nedlasting.
- Offline-spelaren har fått same lydavkodarar som den vanlege spelaren, slik at nedlasta filer med
  EAC3/DTS-lyd ikkje spelar utan lyd.
- Ein nedlastingsjobb følgjer kontoen til den andre adressa når Spole har bytt (heimenett til
  mobilnett), i staden for å bli ståande fast.
- Oppstart startar ikkje lenger nedlastingstenesta frå bakgrunnen, noko som kunne krasje appen når
  Android starta prosessen for ein bakgrunnsjobb. Uferdige nedlastingar held fram når appen blir opna.
- Heimeskjermen hentar rader og bibliotek frå Jellyfin og Emby samstundes (maks seks kall om gongen
  per tenar) i staden for om lag tjue kall etter kvarandre.
- Utanfor heimenettet vel Spole den adressa som svarar før han spør om konto og innhald. Det tek
  eit par sekund, ikkje eit halvt minutt.
- Innloggingstoken blir ikkje lenger dekryptert via Android Keystore for kvart plakatbilete.
- Avspelingssjekken startar ikkje på nytt, og opnar ikkje ny WebSocket, kvar gong ein detaljside
  opnar, og han kjem no i gang ved kald start. Han hentar heller ikkje kontoprofilane på nytt kvart
  femte sekund.
- Avspeling startar raskare: kontosjekk, kontoprofilar og tittel blir henta samstundes.
- Breie kort hentar bakgrunnsbilete i kortstorleik, ikkje i 1920 px.

## 0.18.0-beta6 - tydeleg nedlastingsrespons

- Gjer nedlastingshandlinga på mobil/nettbrett synleg med ein gong: førebuing blokkerer dobbelt-
  trykk, konkrete avslag står att på detaljsida, og ein lagd jobb opnar **Nedlastingar** automatisk.
  Ein serie forklarer no når episodane framleis lastar, i staden for stille å deaktivere handlinga.

## 0.18.0-beta5 - nedlasting frå detaljsida

- Flyttar nedlasting frå spelaren til detaljsida for filmar, episodar og seriar. Film og episode
  brukar det valde lydsporet, tekstsporet og fila; ein serie opnar eit kort val av konkret episode
  i staden for å laste ned heile serien.
- Beheld den vanlege spelaren utan nedlastingshandling og held nedlasting avgrensa til vaksne på
  mobil og nettbrett. TV og barnemodus har framleis ingen nedlasting.
- Let «Fortsett å sjå» bruke serien si breie Thumb for episodar når tenaren tilbyr henne, med
  trygg fallback til episodestillbiletet. Vanlege episodar og «Neste episode» held fram med sitt
  eige stillbilete.

## 0.18.0-beta4 - private offline library

- Adds **Downloads** for adult phone and tablet profiles: private progress, pause/resume, retry,
  removal and a shared Wi-Fi-only preference.
- Completed compatible Jellyfin and Emby files play from app-private cache without a network
  fallback, and are bound to the exact profile and media-server account that created them.
- Keeps offline unavailable on TV and in child mode; the download notification now opens the
  library directly.

## 0.18.0-beta3 - ryddigare innlogging og vedlikehald

- Gjer ugyldige serveradresser til ei konkret, omsett feilmelding i staden for intern teknisk tekst.
- Ryddar testkontraktane slik at vanlege testkøyringar ikkje skriv skjermbilete eller er avhengige av
  gamle knappetekstar og layoutdetaljar.
- Flyttar eldre release- og verifikasjonsnotat til dokumentasjonsarkivet og gir ressursfilene
  funksjonsnamn.

## 0.18.0-beta2 - stabilare detaljhandlingar og TV-heimeside

- Rettar «Ikkje sett» etter episode → serie → tilbake: den opne episoden er no alltid ei gyldig
  handling, og dobbelttrykk er låst medan tenaren svarar.
- Gjer Spel av/Hald fram til tydeleg primærhandling i TV-heroen og flyttar «Spelar no» under
  «Hald fram» for nye heimoppsett.
- Viser rein numerisk aldersgrense som ei lita `6+`-brikke og legg kodek-/lydinformasjon på ei
  rolegare eiga linje.
- Styrkjer nettverksportvakta for alle JSON-kall, støttar Tailscale-adresser på privat HTTP og
  publiserer PIN-oppgradering til 100 000 PBKDF2-rundar.
- Fjernar den uferdige Google Cast-løysinga frå denne versjonen.

## 0.18.0-beta1 - Barnemodus: betre bibliotekssider

- Held biblioteknamn tydelege under bileta på mobil og nettbrett som standard.
- Byter ut film-/serie-filter med nyttigare sortering på lagt til, utgitt og vurdering.
- Beheld statusvala «Alle», «Ikkje sett» og «Favorittar» på bibliotekssida.
- Hentar og tek vare på tenaren si dato for når innhaldet vart lagt til, slik at sorteringa blir reell.

## 0.17.0-beta41 - Barnemodus: toppmarg og biblioteknavigasjon

- Gir namn og profilbilete korrekt avstand frå statuslinja på mobil og nettbrett.
- Opnar eigne bibliotekssider når barnet trykkjer på eit bibliotekskort.
- Verifiserer bibliotekflyten med Compose-test, slik at korta ikkje berre ser trykkbare ut.

## 0.17.0-beta40 - Ny mobil/nettbrett-barnemodus

- Gjer barneframsida personleg med «Hei, [brukar]» og betre toppmarg på mobil og nettbrett.
- Tilpassar filmcover til skjermbreidda og legg inn eigne bibliotekssider med filter.
- Viser korte «Siste i …»-rader på framsida i staden for heile biblioteket.
- Let foreldra velje biblioteksnamn under bileta og slå PIN-vernet for vaksenmodus av eller på.
- Ventar med lokal fortsetjingsstatus til reell avspeling er i gang, slik at første start ikkje blir
  feilaktig vist som lokal historikk.

## 0.17.0-beta39 - Ryddigare innstillingar og raskare bibliotek

- Samlar mobilinnstillingane i færre, tydelegare kategoriar; Heim og navigasjon er no éi side.
- Flyttar appnamn, bibliotekvising, teksting og appspråk til meir logiske stader.
- Legg til separat tømming av bibliotekbufferen, utan å påverke biletbuffer, innlogging eller historikk.
- Held sist besøkte Jellyfin- og Emby-bibliotekside varm, slik at ho kjem fram med ein gong ved retur.
- Gjer oppdateringskortet ryddigare på mobil og held TV-menyen separat.
- Tek med stabilare profilpopup, lagdelt tilbakeknapp i OSD og tryggare handtering av undertekstfeil.

## 0.17.0-beta38 - Undertekst skal ikkje stoppe videoen

- Manglande eller øydelagde eksterne undertekster blir no handterte separat frå videoen.
- Spelaren slår av berre tekstsporet og held fram frå same posisjon når eit undertekstspor feilar.
- Sluttar å førehandslaste tilfeldige undertekster når undertekst er slått av, slik at ein ikkje får
  ei misvisande feilmelding.

## 0.17.0-beta37 - Ryddigare barnemodus

- Bakgrunnsdekorasjonen er tona ned til eit roleg stjernelag, slik at innhaldet får vere i fokus.
- Heroen er mindre, avgrensa og viser éi fast historie utan automatisk karusell eller lang omtale.
- Profilknappen ligg i ein ryddig topp, medan media-radene og avspelingsknappane er bevarte.
- GitHub sin release-konsistenssjekk finn no siste versjon i README-en.

## 0.17.0-beta36 - Større miniatyrbilete og tømming av biletbuffer

- Breie bilete i «Hald fram» fyller no rada også når tenaren sender ein smal fallback.
- Episodar prioriterer brei Thumb/hero-kunst framfor Primary-biletet i den breie rada.
- Ny «Tøm biletbuffer» under «Om appen» tømmer berre Coil-bileta, ikkje innlogging eller mediedata.

## 0.17.0-beta35 - Rette miniatyrbilete på «Fortsett å sjå»

- «Fortsett å sjå» ber no Jellyfin og Emby om både Primary- og Thumb-bilete.
- Breie kort prioriterer miniatyrbiletet, slik at posterar ikkje blir viste som små bilete midt i rada.
- Gammal cache med poster-URL-ar blir kasta etter oppgradering, slik at oppstarten ikkje viser den gamle visinga først.

## 0.17.0-beta33 - Redesign av barnemodus med filmatisk hero og biblioteksbilete

- Filmatisk, heil-breidd hero-banner for barn utan lausriven toppbar.
- Ekte biblioteksbilete (16:9) henta direkte frå Emby og Jellyfin.
- Fjerna syntetisk «Alt»/«Alle»-kategori; opnar direkte på første ekte bibliotek.
- «Mi verd» integrert i profilknappen saman med PIN-beskytta «Byt profil».
- Levande, spissa fargetema som fargar bakgrunnsatmosfære, knappar og fokusrammer dynamisk etter valt verd.
- Autentisert biletlasting for Emby-biblioteksforsider.

## 0.17.0-beta32 - UI-opprydding og redesign

- Nye dropdown-filter på biblioteksida for enklare og ryddigare filtrering.
- Synlegheitstoggle for biblioteksrader i innstillingane.
- Fjerna overflødig fylltekst, banner og dublettrader.
- Horisontale tenesterader med brukaravatar.
- Straumlinjeforma Seerr-dialog.
- Direkte avspeling/opning av episodar på detaljsida og tydeleg «Har sett»-knapp.

## 0.17.0-beta31 - Ryddigare aktivitetsside

- Aktivitet opnar på «På vei» når du har noko på veg, og på «Alle» når du ikkje har det.
- Knappen til førespurnadshistorikken heiter no «Historikk» og overlappar ikkje lenger filtra på telefon.
- Ny plan for globalt søk i `docs/GLOBALT_SOK_PLAN.md`.

## 0.17.0-beta30 - Personleg barnemodus og tryggare mobilmeny

- Ny barneframside, seks tema, mjuke overgangar og «Mi verd» med eigne val per barn.
- Foreldreval for utsjånad, undertekstar og autospel med pause etter 1–3 episodar.
- Ny «Tenestene dine» og kontosnarveg som opnar rett innstillingsside.
- Retta bibliotekfilter, episodebilete og episodetitlar, lasting og profilbyte i barnemodus.
- Menyval kan no skjulast og visast; Heim og Innstillingar er verna mot skjuling.
- Telefon i liggjande vising får kompakt sidemeny med Innstillingar fast nedst.


## 0.17.0-beta26 - Rett bibliotek i barnemodus

- Barneframsida listar berre film- og seriebiblioteka kontoen har. Ei samlingsvising blei før lista flatt, og drog med seg titlar frå heile tenaren som kontoen ikkje har bibliotek for.
- Oppdateringsdialogen er tilpassa telefon: knappane står under kvarandre i full breidd, lukkeknappen er eit ikon, og margane er smalare.

## 0.17.0-beta25 - Barnemodus viser heile biblioteket

- Barneframsida listar no alt kontoen faktisk har tilgang til, henta frå tenaren sine eigne biblioteksvisingar, i staden for eit utval av favorittar og sist lagt til.
- Rada heiter «Alt du kan sjå», fordi ho held både seriar og filmar.
- Kva barnet ser, blir avgjort av biblioteka du gir kontoen i Emby eller Jellyfin. Spole filtrerer ingenting på eininga.

## 0.17.0-beta24 - Barneskalet

- Eige barneskal ved sida av vaksenappen: ingen siderad, ingen faner og ingen detaljpanel. Eitt trykk på eit kort startar avspelinga.
- Framside for barn med to rader: «Hald fram» med brei kunst og framdriftslinje, og «Seriane dine» som rutenett.
- Episoderutenett med store nummer, stillbilete og sesongveljar berre når serien har fleire sesongar. Sette episodar er dempa.
- Barnespelar med tre kontrollar: spol attende, spel/pause, spol fram. Ingen meny for lydspor, undertekst eller kvalitet, og opning i andre appar er av.
- Autospel av neste episode stoppar etter tre på rad og ventar på eit trykk.
- Roleg stjernehimmel bak barneframsida, med stille stjerner når systemanimasjon er av.
- Profilbytet fell ned frå profilbiletet i hjørnet i staden for å opne eit popupark, og viser namnet på personen med rolla under.
- Emby-kontoar kan leggjast til som barneprofil. Er både Jellyfin og Emby kopla til, spør skjemaet kva for ein tenar kontoen høyrer til; før gjekk brukarnamnet til feil tenar og feila som feil passord.
- Fokus i barnemodus er 6 dp med 1,05x løft, og D-pad går rett i innhaldet.

## 0.17.0-beta23 - Barnemodus og brukarbyte

- Fleirprofil-støtte med fullstendig isolasjon mellom hovudkonto og barnekontoar; eksisterande innlogging held fram uendra.
- Profilbyte rett frå avatar-ikonet øvst til høgre (`ProfileSwitcher`) med 64 dp rader og D-pad fokus.
- Legg til barnekonto frå tenaren (`Users/Public`) eller direkte med brukarnamn og passord ved gøymde kontoar.
- 4-sifra PIN-sikring (salta SHA-256) med to-stegs stadfesting, progressiv utestenging som overlever omstart, og nummertast-støtte på TV-fjernkontroll.
- Innstillingsfana er skjult i barnemodus; retur til hovudkonto krev PIN.
- Forbetra ikon og design på nedlastings- og oppdateringssida.
- Rett biletvising på «Hald fram å sjå» for Jellyfin og Emby.
- Mjukare og jamnare navigering i TV-innstillingar.
- Reinare OSD-kontrollar på mobil.

## 0.17.0-beta22 - Ompakking og betre TV-kontrollar

- Prøver ompakking éin gong ved feil i direkte mediebehaldar, med kopiering av støtta video/lyd og bevarte spor og posisjon.
- Fjernkontrollen kan bla gjennom låste sesongar; kompakt kontotekst ved tittelen gir meir plass.
- Bibliotekfilter viser éin verdi per kategori med nedtrekksmenyar.
- Endringsloggen viser lesbare overskrifter og punkt utan rå Markdown-teikn.
- Felles fokusrammer følgjer den synlege knappflata.

## 0.17.0-beta21 - Bibliotekdetaljar og aldersmerking

- Skjuler «I biblioteket ditt» i detaljvisinga for både Jellyfin og Emby; oppdagingsvisinga bevarer bibliotekstatus.
- Reine numeriske aldersgrenser blir viste med eining, til dømes «15 år». Klassifikasjonar som PG-13 og TV-MA blir bevarte.

## 0.17.0-beta20 - Oppstart, bufring og raskare retur frå spelaren

- Eit kort fokusavbrot set ikkje lenger synleg video permanent på pause. Reell bakgrunnsvising pausar framleis.
- TV-Play under bufring slår ikkje av avspelinga. Transportknappen viser avspelingsintensjonen.
- Fjerna tvungne HDMI-skjermmodusbyte frå beta19; Media3 handterer berre sømlause biletfrekvenshint.
- Nettverksreserve prøver eksisterande straum/økt på nytt utan ny PlaybackInfo eller Stopped-melding til serveren.
- Feil ved tekstuthenting stoppar ikkje heile filmen; spelaren viser ei eiga undertekstmelding. Tilbake avbryt hengande tekstkall.
- Dekodarsøk for diagnosar køyrer utanfor UI-tråden; buffering og endelege feil blir viste meir presist.

## 0.17.0-beta19 - Lokal lydreserve og betre TV-biletkadens

- Ved plattformfeil i lyddekoding prøver spelaren lokal FFmpeg før serveromkoding, med same mediekjelde, posisjon og sporval.
- TV-tilpassing bruker også kjeldefrekvensen når dekodaren manglar denne, støttar heiltalsmultiplar og bevarer oppløysinga.
- Stats for Nerds viser faktiske dekodarar og lydavbrot, og kan rullast ved stor skrift.
- Rettingane er testa med syntetiske Emby-/Jellyfin-kjelder. Fysisk Pixel/Shield og årsaka til den rapporterte Jellyfin-hakkinga er ikkje stadfesta.

## 0.17.0-beta18 - Lokal lyddekoding og mindre unødvendig omkoding

- Lokal FFmpeg-lyddekoding for mellom anna DTS, AC3, EAC3 og TrueHD. Støtta maskinvaredekoding og passthrough blir framleis prioriterte.
- Buffering og nettverksfeil utløyser ikkje lenger full videoomkoding. Gjentekne lydfeil skal heller ikkje koste eit videobilete som fungerer.
- Støtte for servergodkjende, statiske DirectStream-URL-ar frå Emby/Jellyfin og korrekt vidareføring av kompatibilitetsnivået.
- Lydkapabilitetar blir baserte på faktisk plattform-, passthrough- og lokal dekodarstøtte, ikkje ei slutning frå stereo til surround.
- Lisensar og kjelde-/relenkingsmateriale for FFmpeg følgjer distribusjonen. Optisk lyd kan framleis gi stereo ved lokal PCM-dekoding; fysisk Pixel 9 Pro/Shield TV/Sonos Playbar er ikkje verifisert.

## 0.17.0-beta17 - Panelet seier kvifor straumen fall ned

- Stats for Nerds har fått ei «Fall ned»-linje: Media3 sin feilkode, formatet renderaren gav opp på, og kva trinn avspelinga hamna på. Dette fanst berre i logcat, altså berre for den som har telefonen i ein USB-kabel — og ein TV har ingen logcat. Spørsmålet panelet er laga for å svare på, «kvifor omkodar denne?», kunne ikkje svarast på den eininga der det oftast blir stilt.
- Linja står tom for ein straum som starta og vart verande der han starta, og blir nullstilt når du vel ein ny tittel.
- Ingen endring i sjølve avspelinga. Dette er måleutstyr for å finne ut kvifor direkteavspelinga feilar på ein telefon der Emby sin eigen app klarer same fil.

## 0.17.0-beta16 - Ein feil skal ikkje koste både biletet og surroundlyden

- Ein avspelingsfeil fall før rett ned på den forsiktige profilen: H.264, høgst 1080p, AAC i stereo, og straumkopiering slått av på både bilete og lyd. Éin feil tok altså frå deg både biletet og surroundlyden — for resten av filma — for å løyse noko som nesten alltid er lyden. Det er no ein stige: først blir berre lyden omkoda med biletet urørt, og først eit bilete som faktisk feila i dekodinga, eller ein feil nummer to, kostar videoen.
- Målt på ein Pixel 9 Pro XL: same fil, same tenar. Emby sin eigen app speler EAC3 5.1 direkte; Spole enda opp med å omkode 1080p H264 til H264 og 5.1-lyden til AAC 192 kbit/s i stereo, fordi éin feil hadde slått av alt på ein gong.
- Stigen har framleis botn. To steg og så stopp, akkurat som den eine sperra før skulle hindre ei evig omstartsløyfe.
- Ventetida ved ei hengande avspeling er uendra. Ein stopp i bufferen er bandbreidd, ikkje ein kodek eininga ikkje taklar, så den vegen går framleis rett til den forsiktige profilen.

## 0.17.0-beta15 - Emby blir spurd i staden for gjetta på

- «Full omkoding på Emby» var i mange tilfelle appen sin eigen feil. Modusen vart lesen ut av omkodings-URL-en, der Jellyfin skriv `VideoCodec=copy` når han berre kopierer biletet — Emby skriv den ekte kodeken same kva han gjer, så kvar einaste Emby-økt vart stempla som full omkoding. Spole spør no økta om `IsVideoDirect`/`IsAudioDirect` og viser det tenaren faktisk gjer.
- Same retting går tilbake til Emby sitt eige dashbord: `PlayMethod` blir korrigert frå «Transcode» til «DirectStream» når biletet blir kopiert, så Spole ikkje lenger ser ut som den tyngste klienten på tenaren medan han er den lettaste.
- Lyd som må omkodast blir no beden om som Dolby Digital, ikkje AAC, på einingar som melder passthrough. Ein TV som får AAC 5.1 dekodar han sjølv og sender vidare det høgtalarane hans brukar — to kanalar. AC3 går urørt gjennom settet og kjem fram som 5.1. Telefonar utan passthrough får AAC som før.
- Ein AC3- eller EAC3-lydstraum kan no bli kopiert når det er biletet som må omkodast, i staden for å bli konvertert utan grunn.
- Ei DTS-fil blir framleis omkoda. TV-en melder korkje dekodar eller passthrough for DTS, og Spole har ingen eigen lyddekodar; det som er nytt er at surroundlyden overlever omkodinga og at panelet sluttar å skulde på biletet.

## 0.17.0-beta14 - Stats for Nerds seier kva tenaren sa

- Panelet viser no tenaren sine eigne grunnkodar uomsette. Elles i appen blir dei gjorde om til éi setning, fordi engelsk CamelCase i eit nynorsk grensesnitt ikkje hjelper nokon — men det er nettopp denne ruta som finst for å seie kva tenaren sa, og éi omsett setning skjuler dei andre grunnane han lista opp ved sida av.
- Ny «Meldt video»-linje ved sida av «Meldt», så det går å sjå kva appen sa om biletet og ikkje berre om lyden.
- Ingen åtferdsendring i avspelinga. Dette er måleutstyr for eit Emby-tilfelle som framleis omkodar etter at lydfiksen i beta13 hjelpte Jellyfin.

## 0.17.0-beta13 - Lyden blir ikkje avvist på eit inngangstal

- Ein 5.1-lydstraum blir ikkje lenger meld som uspelbar fordi dekodaren oppgir ei låg inngangsgrense. Android sin EAC3-dekodar dekodar 5.1 fint og Media3 brettar ned til høgtalarane; vi las grensa som ein dom, og bad serveren omkode ei fil telefonen spelar direkte.
- Kapabiliteten blir no målt ved å spørje dekodaren på 8, 6 og 2 kanalar i staden for å stole på `maxInputChannelCount`.
- Ei lydavvising dreg ikkje lenger biletet med seg like lett: H.264-profilnamnet «Progressive High», som x264 skriv på heilt vanlege 8-bits filer, mangla i både einingssjekken og profilen vi sender serveren. Begge nekta difor å kopiere eit bilete eininga handterer.
- Stats for Nerds viser kva lyd som faktisk kjem inn, ikkje berre kva kjelda inneheld, og ei ny «Meldt»-linje viser kva appen sa til serveren at han kan spele.

## 0.17.0-beta12 - Breiare bilete, biblioteksmerke og eit ryddigare sesongark

- «Sjå vidare» hentar no det breie biletet for filmar. Rada bad om den breie ramma og henta plakaten, så kvar film vart ei ståande plakat med ein uskarp kopi langs sidene.
- Detaljsida merkjer titlar du alt har: «I biblioteket ditt» står øvst, ikkje som ei dempa linje under rollelista — der ho dessutan vart skjult nettopp når ho var sann.
- Sesongarket får plass til sesongane. Overskrifta står fast og er komprimert, og kvote- og godkjenningsteksten er flytta ned til knappen han gjeld, så ein serie med to sesongar ikkje lenger må rullast.
- Filteret som skulle fjerne typeordet frå detaljlinja samanlikna mot norske og engelske ord; det samanliknar no mot ordet lesaren faktisk ser.

## 0.17.0-beta11 - Grunnfeste for TV og språk

- Hindrar at popupark kan bli ståande usynleg med fokus etter avbrotne animasjonar eller raske Tilbake-trykk.
- Gjer radene jamne med éi kunstform per rad og betre vising når tenaren leverer feil biletorientering.
- Viser avspelingsnivå, omkodingsgrunn og framdriftsmelding medan Emby/Jellyfin forhandlar om straumen.
- Gjer fokus, knappenamn, hero-avspeling, TV-tryggsone og korttekst tydelegare.
- Flyttar apptekstar til språkressursar på nynorsk, bokmål og engelsk, med oppdatert kalender- og tidsformat.
- Styrkjer einingstestane med Robolectric-testar for popuark og held demo-innhald samla i éin regel.

## 0.17.0-beta10 - Emby playback reliability

- Use Emby's native authorization headers for playback, subtitle and progress requests.
- Mark the HLS fallback as a streaming profile so Emby can negotiate direct stream and audio-only conversion correctly.
- Keep Jellyfin authorization isolated from Emby while preserving the existing Jellyfin flow.
- Added regression coverage for Emby playback headers and streaming profile negotiation.

## 0.17.0-beta09 - TV polish and clearlogo support

- Removed the playback speed action from the TV and mobile OSD to keep remote controls focused.
- Added clearlogo requests to resume, next-up, library preview and search feeds so hero artwork can use the server's logo artwork.
- Kept Jellyfin and Emby media flows separate, including Continue Watching state.
- Removed large bundled demo backdrops from the production APK and replaced them with the minimal plain placeholder. The signed APK is now about 4.26 MB instead of about 11.8 MB.
- Prevented duplicated hero metadata and kept episode season and episode labels readable.
- Verified the signed update on an Android TV emulator with Toy Story 5 playback from Jellyfin, clearlogo, rating, age rating, runtime and cast artwork. Emby playback for the same media remains under investigation.

## 0.17.0-beta08 - OSD and production asset cleanup

- Removed the Speed button and its menu logic from the playback OSD.
- Removed large demo artwork from the production package.
- Kept the detail page focused on title, ratings, metadata, artwork and playback actions.

> Earlier entries are kept in their original language as historical release notes.

## 0.17.0-beta05 · Spelar og Emby

- Automatisk refresh-rate switching for støtta videofrekvensar på Android TV.
- Stats for Nerds med faktisk codec, oppløysing, bitrate, HDR, frame rate og buffer.
- Avspelingsfart frå 0.5x til 2x.
- Meir robust Emby-avspeling, Emby Connect-grunnlag, stabile spor og kjeldebevisste ratingar.

## 0.17.0-beta04 · Filmatiske TV-flater og Emby

- Høgare TV-hero i full breidd, med mjuk overgang til bakgrunnen og filmatiske detaljsider.
- Episodeformatet er S2 - E2 i hero, innhaldsrader, detaljar og spelar.
- Clearlogo i TV-spelaren er venstrejustert med episodelinja.
- Emby-avspeling i den integrerte spelaren, med sporval, framdrift, neste episode og Watch Next.
- Emby-bibliotek med filter, snarvegar og ein diskret tenarmeny som hugsar siste val.
- Studio og rå produksjonsstatus er fjerna frå detaljfakta; serverlevert Rotten Tomatoes blir vist.
- HDR, surround og alle undertekstformat er framleis avhengige av eining og serveromkoding.

## 0.17.0-beta03 · Fase 4 og personleg spelar

- Temagalleri med førehandsvising, sesongtema og lagring av eigne uttrykk.
- Mini-spelar på støtta telefonar/nettbrett og valfri Watch Next på Android TV.
- Trailerførehandsvising for støtta YouTube-lenkjer frå serveren, med val om å opne videoappen.
- Hurtighandlingar på innhaldskort og OSD med fart, kapittel og kapittelbilete ved TV-spoling.
- Undertekstutsjånad med fire stilar og faktisk førehandsvising.
- Bibliotekfiltera er borte på alle skjermstorleikar. Valfrie namn står under biletet.
- «Serie» ved favoritt på episodesida, kortare sesongknappar og kategoriikon i mobilinnstillingane.
- Google TV-vising av Watch Next krev Google-godkjenning. Mini-spelaren er implementert, men ikkje ferdig prøvd på ei støtta mobileining i denne gjennomgangen; sjå verifiseringsnotatet.

## 0.17.0-beta01 · Personleg bibliotek og betre avspelingsflyt

- Ny bibliotekoversikt som kan vere startside, med serverbilete og val for rekkjefølgje, rader og vising.
- Ryddigare innstillingar på TV, nettbrett og telefon; mindre kontrollar, enklare menyredigering og eigne lagra uttrykk. Innstillingssøk er fjerna.
- Stabil hero med film-/seriebakgrunnar, betre favorittomslag og trygg vising av mellomlagra bilete.
- Synleg original logoanimasjon medan data og dei første bileta lastar.
- Episodesida lenkjer til serien og same sesong, med naturleg retur til episoden.
- Tydelegare kommande/manglande episodar; Seerr kan supplere kjende sesongar utan Sonarr.
- Neste episode brukar si eiga filkjelde. Undertekstar blir klargjorde og gjenbrukte i minnet.
- Lokal framdrift flyttar tittelen straks til Hald fram og vernar mot eldre serversvar.

## 0.16.1 · Stabil Quick Connect og trygg bildeinnlasting

- Ventar lenger på at Seerr skal registrere Jellyfin-godkjenninga, utan å lage ny kode.
- Godkjenning på siste tillatne kontroll blir no alltid teken vare på.
- Bevarer Jellyfin-innlogginga dersom Seerr er treg eller mellombels utilgjengeleg.
- Ber uttrykkeleg om brei episodekunst og skjuler berre gamle, feil serieposterar frå cachen.

## 0.16.0 · Sjølvstendig mediebibliotek og betre detaljar

- Jellyfin og Emby held på sitt eige bibliotek når Seerr er nede; ingen utvida adminrettar ved bortfall.
- Mediarader kjem fram før dei andre tenestene er ferdige, på mobil, nettbrett og TV.
- Fjerning av Emby tømmer ikkje lenger Jellyfin-radene medan oppdateringa går.
- Hoppar over ekstra Seerr-detaljoppslag når tenesta alt har feila.
- Heroen hentar bilete i opptil 1920 pikslar og høgare kvalitet, med eigen cache frå kortradene.
- Fjernar den gamle S-logoen frå Android-oppstarten; den originale Spole-logoen blir vist éin gong.
- Meir robuste Quick Connect-lesekall og kopieringsknapp i fellesoppsettet.
- Kompakte TV-episodedetaljar, nummerert sesongrad, episodebilete og valfri bakgrunnskunst.
- Trykkbare medverkande med titlar frå eige bibliotek.

## 0.16.0-beta09 · Raskare nettverk og meir robust heimefeed

- Byter API-transporten til delt OkHttp-klient med varm tilkoplingspool og HTTP/2-støtte.
- Reduserer feltmengda for heimekort og avgrensar kostbar serieberiking av Neste opp.
- Lagrar brukbar Jellyfin-cache sjølv når ei anna teneste feilar under oppdatering.
- Blanda hero-kjelder frå framhald, Neste opp og nyleg lagt til innhald slik at TV-framsida får fleire titlar.
- Held favorittar og mediedata tilgjengelege når enkeltkall feilar.

## 0.16.0-beta06 · Fiksa appikon på Android TV

- Reparerer launcher-ikon på Android TV slik at det ikkje viser berre ein S-forma mark i staden for
  full app-logo.
- Sætter same robuste visingslogikk for logo (app-ikon) på både normal og rund ikonvariant.
- Oppdatert versjonsnummer for ny testutgåve.

## 0.16.0-beta05 · Endå raskare oppstart på kald start

- Korte ned opningsrekkjeflyt for TV/telefon ved å fjerne unødig startventing før første
  live-refresh og korte `StartupReveal`-ventefase.
- Opningstenesta byrjar no tidlegare, og cached feed kjem fram endå raskare på heimesida.
- Oppdaterer dokumentasjon og release-notat for ny beta.

## 0.16.0-beta04 · Raskare oppstart og betre cache-flyt

- Henta cached home-data tidlegare i startup-flyten, slik at startbiletet ikkje blir ståande utan innhald like lenge.
- Oppstartsreveal er kortare, så heimraden kjem fram raskare etter innlogging/omstart.
- Biletlaster med cache blir teke meir effektivt ved oppstart for raskare synlegheit på tomme skjemar.
- Dokumentasjon er oppdatert for 0.16.0-beta04 med ny test- og verifiseringslogg.

## 0.16.0-beta03 · Startforsyning og logo-fiks frå tom skjerm

- Oppstartsdekket på TV opnar raskare, med kortare ventetid før heimraden og mindre tid på blank skjerm.
- Oppstart på Android 12+ nyttar no eigentleg Spole-wordmark som splash-ikon i staden for tomt lerret.
- Launcher-ikon på TV viser no både merke og ord, ikkje berre «S»-delen av symbolet.
- Biletforespurnader på heim bruker lågare oppløysing som standard (med høgde på cache), for raskare visning på kald start.
- Dokumentasjon og release-logg er oppdatert for ny beta.

## 0.16.0-beta02 · Førebuing, raskare oppstart og betre pålitelegheit

- Oppstartar og startskjerm er justert for mindre hopp på TV og telefon.
- Biletbehandlinga på TV er betre ved rask scroll med større cache og tydelegare prioritering.
- Quick Connect/oppstarts- og feilmeldingsflyten er meir robust, med klarare tekstar i fleire språkfall.
- Felles katalogvising er standardisert (utan hardkoda ekskludering av barnebibliotek i startfelt).
- Demo-opplegget er halde oppdatert i same spor for raskare visuell gjennomgang.
- Oppgraderingsflyten frå tidlegare utgåver er testa for `app.reelstack`-appen med høgare versjonsnummer.

## 0.16.0-beta01 · Tilgjengeleg beta med språk, menypolar og meir UI-forbetring

- Heime-radane kan no rekkjefølgjast sjølv frå **Innstillingar → Heim** og blir hugsaste på tvers av økter.
- Bokmål er teke inn i språkstøtte, og språkmenyen bruker no også `values-b+nb`-ressursar med lokalkonfigurasjon.
- "Spel no" og "Neste episode" sin flyt er betre på små skjermar, med kortare episodetekst og meir synleg innhald per side.
- Filmar får synleg vurdering, og tenestestatusar for tilkopla tenester er flytta til tenesteinnstillingane for betre ryddig meny.
- Logg ut frå alle tenester går no som éin handling på denne eininga, og heimradenes plassering kan tilpassast.
- Navigasjonsetikettane på botn i appen forkortast automatisk på smale breiddear med målte tekstmål, for å unngå at knappar pressar ut.
- Demo-innhald er utvida med fleire bibliotek, meir fullstendige rader og sesongpynt i fleire tema.

## 0.16.0-alpha24 · Enklare innlogging og deling av oppsett

- Ny enkel oppstart med Jellyfin og valfri Seerr.
- Del ei oppsettslenkje med tenesteadressene, utan passord eller innloggingsteikn.
- Vel mobilgodkjenning med Quick Connect eller eigen Jellyfin-konto og passord.
- Felles innlogging stadfestar at Jellyfin og Seerr høyrer til same brukar.
- Kompakt innloggingsval og tydeleg TV-fokus etter import av oppsett.
- Eksisterande kontoar blir bevarte og blir ikkje erstatta av oppsettslenkjer.

## 0.16.0-alpha23 · Betre TV-fokus og kompakte episodedetaljar

- Venstre flyttar mellom plakatar før sidemenyen; menyen hugsar aktiv side.
- Episodar og sesongar får brei detaljtopp, kortare omtale og meir synleg innhald.
- Opp viser heile heroen igjen; ned frå verktøy og filter går til første innhaldselement.
- Tilbake lukkar OSD i eitt trykk, også frå sporval under pause.
- Neste episode får fokus, bilete, gjennomsiktig kort og grafisk nedteljing.
- Medverkande får serverportrett, filmikonet er fornya og menyen viser tilkopla tenester.
- Samlingar blir ikkje grupperte inn i filmbiblioteket.

## 0.16.0-alpha22 · Roligare TV-meny og nye seriedetaljar

- Stabil framside når sidemenyen opnar og lukkar; nytt val for heilt skjult TV-meny.
- Ny serieside med samla toppfelt og full breidd til episodar. Opp viser toppen igjen.
- Ny bibliotekveljar på TV med eigne snarveg- og ikonval og faste lagringsknappar.
- OSD med større søkjemarkør utan ytre fokusramme, tydelegare spoleikon og Clearlogo når tilgjengeleg.


## 0.16.0-alpha21 · Ny TV-spelar og betre oversikt

- Ny TV-OSD med ikon, tydeleg spolelinje, fungerande lyd-/tekstnavigasjon og direkte spoling med piltastane.
- Neste episode får eit diskret kort og nedtelling før episoden er slutt. Pause og avbryting er respekterte.
- Mindre omslag og ryddigare filmdetaljar. Oppdag og Aktivitet samlar informasjon inne i omslaget.
- Meir jule- og Halloween-pynt i bakgrunnar og menyar.
- Fiksa favorittfilmar, hovudknappen Bibliotek, fokusrammer og unødvendig vising av eiga avspeling.
- TV-heroen har ikkje oppdateringssymbol eller aksentramme rundt Sjå meir. Den samla rada heiter Sjå vidare.
- Stor skrift på mobil får ein lesbar meny med alle sidene.

## 0.16.0-alpha20 · Stødig TV-navigasjon, ryddige innstillingar og sesongpynt

- Framsida på TV har rolegare fokus og rulling oppover, jamnare kortrader og tydelegare knappar.
- Neste episode kan visast før episoden er slutt. Vel tidspunkt, automatisk avspeling og ventetid under Avspeling.
- Lett TV-modus reduserer animasjonar og biletlaga i toppfeltet.
- Mobilinnstillingane er samla i sju kategoriar med same utforming på val, brytarar og knappar.
- Sesongtema er lettare å finne under Utsjånad. Jul har nisselue på logoen, lys, granbar og snø. Halloween har spøkelse, edderkoppar og spindelvev. Sesongpynt kan slåast av; lettmodus bevarer statisk pynt.


## 0.16.0-alpha19 · Biblioteket som ei side, og ein mobil som ligg rett

- Ein serie opnar tittelsida si i staden for eit rutenett av sesongplakatar. Sida viser sesongane, episodane med eige stillbilete, lengd og framdrift, og «Spel av» peiker på den episoden tenaren seier kjem neste.
- Plassen under mediebiletet er teken i bruk: biletet er større og tek forma til sitt eige innhald, og år, lengd, kvalitet, sjangrar og tagline står under det i staden for å trengje seg inn mellom tittelen og handlingane.
- **Jul** og **Halloween** som sesongar i Utsjånad. Kvar av dei set bakgrunn og aksent i eitt, med snø som fell eller glør som stig over framsidefeltet. Ornamentet kan slåast av, og stoppar av seg sjølv når systemet har skrudd ned animasjonar.
- **Favorittar** er ei eiga rad på Heim. Merket du set frå eit kort eller ei tittelside fører endeleg ein stad — og favorittane du alt hadde i Jellyfin står der frå første opning.
- Spelaren tilbyr **neste episode** når ein episode er ferdig, med tolv sekunds nedteljing du kan avbryte. Han finn han med `adjacentTo`, så det fungerer òg over ein sesongovergang.
- **Hopp over introen**, når tenaren veit kvar introen er. Både Jellyfin 10.10 sine eigne merke og Intro Skipper-tillegget blir spurde.
- Spelarkontrollane ligg innanfor TV-en si trygge sone. Før låg dei heilt mot kanten, der mange apparat klipper.
- Versjonsveljaren på tittelsida startar faktisk den versjonen du vel. Før lista sida begge klippa og starta kva som helst.
- «Spelar no» blir oppdatert når Jellyfin seier frå, ikkje kvart femte sekund. Pollinga står att som tryggingsnett og kjem tilbake med ein gong om tenaren ikkje har ein slik kanal.
- Appen brukar mindre tid på seg sjølv: eitt systemkall per ramme per plakat er borte, heile skjermen blir ikkje bygd opp att kvart femte sekund når ingenting har endra seg, og biletlastaren har fått eigen minne- og diskcache.
- Biblioteket lastar neste side sjølv når du rullar til botnen. Listevisinga viser fakta og opninga av omtalen i staden for å la tre fjerdedelar av rada stå tom.
- Ein sesong med to hundre episodar opnar like raskt som ein med åtte, og ein episode som aldri blei matcha på tenaren viser ikkje lenger filnamnet sitt som tittel.
- «S03 E01» er borte frå spelaren òg.
- **Alle ikon i appen er no Spole sine eigne.** Det var 140 Material-ikon; no er det null, og biblioteket dei kom frå er teke ut av prosjektet.
- **Bibliotek** er ei side om bibliotek, ikkje fire mappefliser på svart. Kvart bibliotek får ei overskrift du kan trykke og ei rad med det nyaste det held, så du ser kva som er der inne før du opnar det.
- Kvar bibliotekrad leier med det du er midt i i akkurat det biblioteket, før det nyaste.
- Fyrste rada på Oppdag og Aktivitet får plass til titlane sine på ein 1080p-skjerm. Fem omslag i staden for fire, og toppen av neste rad er synleg.
- Biblioteksida si overskrift og dei tre knappane står på same linje på TV. Innhaldet startar ei heil rad høgare.
- Ei **episodeside viser sesongen sin**: sesongstripa rullar til rett sesong, rada du er på er merkt, og omtalen har flytta under biletet der spalta stø tom.
- Innstillingar brukar breidda: verdien står til høgre på same linje som valet, med ein fargeprikk ved sida av. Det gjeld menyrekkjefølgja og tenestene dine òg — seks tenester får plass der tre gjorde før. Førehandsvisinga er tre kort på ei hylle i staden for abstrakte klossar.
- «Sesong 6 - Ep 13» står no overalt — helten, Spelar no-kortet og hyllene skreiv det på tre ulike måtar.
- Ei avkorta linje ser avkorta ut. Tretten tekstar i appen kutta midt i eit ord utan teikn på at det var meir.
- Førespurnadshistorikken viser namn, type og dato under kvart omslag. Før stod det fire plakatar utan tekst, fordi overskrifta tok halve skjermen og bilettekstane fall utanfor.
- Appen byggjer mindre opp att seg sjølv. Ei oppdatering som hentar dei same dataa på nytt kostar no ingenting i staden for å teikne kvart kort om att.
- Ein episode utan namn heiter «Episode 1», ikkje «1 · Episode 1». Vurderingsstjerna peikar på vurderinga i staden for på årstalet. Medverkande står ved sida av biletet på TV.
- «Vel bibliotek» seier kva brytaren gjer éin gong øvst i staden for under kvart kort.
- Sjå [omfang og grunngjeving](docs/TV_REDESIGN_2026-09-12.md).

## 0.16.0-alpha18 · Lågare og stabil TV-hero

- Heroen på TV er lågare, slik at den første innhaldsrada får plass i det første skjermbiletet.
- Toppen, tenestenamnet og profilen blir verande synlege når «Sjå meir» får fokus.
- Lufta over heroen og fram til «Hald fram å sjå» er stramma inn på TV. Mobil og stor tekststorleik beheld fleksibel høgd.

## 0.16.0-alpha17 · Lagra kontoar og tryggare Seerr-innlogging

- Ein mellombels feil ved profilkontrollen blir ikkje lenger vist som om Jellyfin-kontoen er sletta. Innstillingane seier no tydeleg at innlogginga framleis er lagra.
- Dersom Seerr Quick Connect ikkje er tilgjengeleg, byter innloggingsarket automatisk til Jellyfin-konto og forklarer kva du skal gjere vidare.
- Oppdateringa er bygd og kontrollert for installasjon over ei eksisterande Spole-utgåve utan sletting av appdata.

## 0.16.0-alpha16 · Bibliotekhyller, sporval og rolegare TV

- Biblioteka har eigne hyller. Opnar du Filmar eller Seriar, står «Hald fram å sjå» og «Neste episode» for nettopp det biblioteket over rutenettet, med framdrift på biletet. Før fanst dei berre på Heim, blanda på tvers av alle biblioteka.
- Hald inne eit kort for å fjerne det frå Hald fram å sjå, gjere det til favoritt eller markere det som sett. Alt blir skrive til Jellyfin, så dei andre klientane dine ser det same.
- Tittelsidene viser lydspor, undertekstar og versjon før du trykkjer på Spel. Valet følgjer med inn i spelaren. Ein film med 43 tekstspor står som éi linje — «Undertekstar  English - SUBRIP  Endre» — og heile lista ligg bak «Endre».
- Tittelsida er stramma inn. Framdrifta ligg inni «Hald fram · 16 min att» i staden for på ei linje for seg med prosent under, sett og favoritt er ein hake og eit hjarte utan tekst, dei sju metadataplatene er blitt éi dempa linje, og episodebiletet har fått plassen som stod tom ved sida av.
- «Marker som sett» og «Legg til i favorittar» står på sjølve tittelsida, ikkje berre bak eit langt trykk. Spole kunne filtrere på begge frå før, men ikkje setje dei.
- Ingen ring rundt heile helten på framsida lenger. På TV er det «Sjå meir»-knappen som tek fokus, så markeringa har storleiken til ein knapp og ikkje til eit heilt bilete.
- Biblioteksnarvegane i menyen kan flyttast opp og ned. Rekkjefølgja blir lagra og brukt slik du la ho.
- Søkefeltet i Oppdag er alltid synleg på TV, men tek ikkje fokus lenger. Det er ein knapp med same form som feltet, og blir feltet — med tastatur — når du vel det.
- «Sjå førespurnadshistorikk» ligg på same linje som aktivitetsfiltera, som same knapp. Ein pil skil han frå filtera: dei endrar sida, han forlèt ho.
- «S19 E09» blir skrive ut: «Sesong 19 - Ep 9», og med episodenamn «Sesong 6 - Ep 11 · Hvilken Side Er Du På? – Del 1». Kortlister, rutenett og detaljsider brukar same setning; helten har plass og skriv «Episode 13» i fullt ord.
- Eit tomt serienamn frå Jellyfin gjorde at eitt kort på hylla stod heilt utan tittel. Blankt er ikkje eit namn lenger.
- Produksjonsåret står ikkje lenger i episodelinja, der det las som om året var episodenamnet.

- Byter du plakat eller klarlogo i Jellyfin, kjem det nye biletet fram i appen. Før var biletadressa den same før og etter, så det gamle biletet vart vist uansett kor mange gonger du oppdaterte.
- Bibliotekfilter og vising ligg no på sida i staden for i ein popup. Å opne filtera på TV sende tastaturet opp over halve dialogen; det skjer ikkje lenger.
- Du kan velje vising, kortstorleik og bilettype (plakat, thumb, banner, logo) per bibliotek, slik Jellyfin har det. Valet blir hugsa for kvart bibliotek for seg.
- Titlar under omslaga kan slåast av for ein tettare vegg av bilete.
- Filtervala slår inn med ein gong. Søket sender når du er ferdig å skrive, ikkje for kvar bokstav.
- Helten på framsida hoppa når eit klarlogo mangla og tittelen tok over. Begge deler får no same reserverte høgd, også ved stor skrift.

- Lint er køyrd for første gong: 0 feil, og åtvaringane er nede frå 58 til 46. Ni ubrukte strengressursar er fjerna, og to unntak er dokumenterte med grunngjeving i koden.
- Heim-funksjonen på nettbrett las skjermhøgda i staden for vindaugshøgda, og fekk difor feil oppsett i delt skjerm. Terskelen ligg no i `WindowLayoutPolicy` saman med dei andre.
- Ny automatisk kontroll av omsetjingar: manglande strengar, ulike formatparameter og ulike mengdeformer mellom nynorsk og engelsk feilar no i testane i staden for ved køyring.

## 0.16.0-alpha15 · Roigare TV-toppfelt

- Felles toppmarg, mindre tittel og diskret «Sjå meir»-knapp.
- Tenestelogo og namn erstattar «Frå biblioteket ditt».
- Mjuk rotasjon mellom opptil tre ulike seriar, utan episoderepetisjonar. Pausar ved fokus, skjult felt, detaljar eller bakgrunn.
- Stabil teksthøgd og handlingsknapp gjennom overgangane, og dempa profilring.

## 0.16.0-alpha14 · Mediekort og påliteleg innlasting

- Mobilradene går heilt til skjermkanten; overskrifter, søk og siste kort har framleis luft.
- TV-fokus fargar ikkje lenger bakgrunnen rundt tittelen. Berre mediebiletet får ramma, med vald avrunding.
- Retta S-konturen i Android TV-banneret.
- Ufullstendig profil-/biblioteklasting får automatisk nytt forsøk på Heim. «Hald fram å sjå» forklarer innlastingsfeil i staden for å forsvinne.
- Sjå [rettingar og årsaker](docs/TV_MEDIA_REFINEMENT_ALPHA14.md).

## 0.16.0-alpha13 · Appoppdateringar, bibliotek og betre TV-utforming

- Automatisk GitHub-sjekk, oppdateringsvarsel, nedlasting og signaturkontroll. Android ber om godkjenning før installasjon.
- Nytt bibliotekval med eigne menyikon, fleire bibliotekfilter og fokusramme rundt kunst i staden for teksten under.
- Førespurnadsknappen er synleg og fokusert tidleg på TV-detaljsida. Ny oppstartsanimasjon medan innhaldet lastar.
- Oppstartsverktøy for TV-/mobilemulatorane med lagra kontoar, og dokumentert release-flyt for framtidige oppdateringar.

- Skrifta har éin skala. Fem nivå som blei brukte utan å vere definerte — mellom dei sidetittelen på Bibliotek — fall før dette tilbake til Material sine Roboto-standardar. Bibliotek og Oppdag står no i same skrift.
- Éin sidetittelstorleik på Heim, Oppdag, Aktivitet og Bibliotek. TV-menyetiketten er ei kolonneoverskrift, ikkje ein sidetittel.
- Seksjonsoverskrifter på Heim har éin rytme. Åtte overskrifter på same nivå hadde tre ulike toppavstandar og tre ulike botnavstandar.
- Bakgrunnsstemningane tek med seg nøytralane sine. Skiljelinjer, kantar og dempa tekst var faste skogsgrå, så MIDNIGHT og PLUM fekk grøne strekar mot blå og lilla flater. FOREST er uendra.
- Lasteskjelett følgjer stemninga og hjørnevalet i staden for å skimre grønt i alle tema.
- Innstillingsrader ligg på ei tydelegare flate. Ingen nye kantlinjer.
- «Spelar no»-widgeten følgjer stemninga og aksenten du valde i Utsjånad.
- Botnlinja klipper ikkje lenger «Innstillingar» ved stor skrift.
- Deaktivert send-knapp følgjer aksentfargen i staden for å vere grøn uansett val.
- Appen kan installerast og finnast på Google TV: TV-startpunkt, TV-banner og valfri berøringsskjerm. TV-testing på fysisk eining står framleis att.
- Jellyfin ser kva eininga heiter — «Pixel 6», ikkje «Android» — så telefon, nettbrett og TV er til å skilje i dashbordet.
- Spole melder støtte for videoavspeling. Mottak av fjernstyringskommandoar er ikkje implementert og blir ikkje annonsert som støtta.
- «Spelar no» på nettbrett og TV er kunstkort som resten av framsida, ikkje grå plater med ulik høgd.
- Alle brytpunkt for vindaugsbreidd er samla i `WindowLayoutPolicy`.

## 0.15.1 · Animert Spole-logo og raskare avspelingskontrollar

- Oppstarten formar den eksisterande Spole-logoen over namnet: to filmruter glir på plass før midtstykket bind dei saman.
- Fast layout, ingen gjentakande spinner og avgrensa venting på nettverket. Android sitt val for animasjonsfart blir respektert.
- Fast tilbakeknapp under video, raskare vising av avspelingskontrollar ved berøring og ingen automatisk skjuling medan ein spolar med tidslinja.
- Android si tilbake-/gestnavigering er tilgjengeleg under avspeling. Tilbake er registrert før innlasting og krev ikkje at kontrollane først blir viste.

## 0.15.0 · Integrert Jellyfin-spelar

- Jellyfin får no klientnamnet «Spole» ved innlogging, bibliotekkall og avspeling, ikkje «HomeReel». Lagra einings-ID og kontoar er uendra.
- Spel filmar og episodar direkte i Spole, med personleg Jellyfin-konto.
- Vel sesong/episode, hald fram frå lagra posisjon, spol, byt lydspor og undertekst eller vel lågare databruk.
- Fullskjerm med diskrete kontrollar, rotasjon, pause i bakgrunnen og feil med prøve-på-nytt.
- Framdrift blir rapportert til Jellyfin. Ingen ny backend eller styring av andre sine avspelingar.
- Sjå `docs/JELLYFIN_PLAYER.md` for avgrensingar og formatstøtte.

## 0.14.2 · Tydelegare sesongflyt

- «Sjå sesongar» skil bibliotekstatus frå ei ny førespurnad. Ingen sesongar er førehandsvalde.
- Komande sesongar får premieredato når kjend; udaterte sesongar blir ikkje framstilte som forseinka.
- Delvis tilgjengelege og alt førespurde sesongar kan følgjast med eit lokalt varsel, utan ny førespurnad.
- Berre Seerr-kontoen er nødvendig. Ingen Sonarr-tilkopling, ny backend eller endring av automatisk henting.
- Roligare sesongark med skeleton til opninga er ferdig, tydeleg status, fast lukking og støtte for stor tekst.

## 0.14.1

- Tydeleg søkeinngang rett under Spole og profilbiletet på Heim.
- Feltet glir over til søket i Oppdag. Tastaturet kjem fram etter overgangen.
- Eit nytt søk frå Heim går til toppen og fjernar gamle filter, men bevarer søketeksten.
- Vanlege fanebesøk opnar ikkje tastaturet automatisk.
- Fem nye Android-testar for navigering, fokus, éi trykkhandling og stor tekst.

## 0.14.0

Ein publiseringsrunde: appen er 69 % mindre, feil som før viste eit statusnummer forklarer no kva
brukaren skal gjere, og ein krasj etterlèt for første gong eit spor det går an å lese.

### Nye funksjonar

- **Lokal krasjlogg.** Stoppar Spole uventa, blir versjon, einingsmodell og stack trace lagra i ei fil på eininga. Tenaradresser og alt som liknar eit tilgangsteikn blir fjerna før fila blir skriven. Ingenting blir sendt nokon stad — Innstillingar får ein «Del feilrapport»-knapp du sjølv trykkjer på, og ein «Slett» ved sida av.
- **Personvernerklæring** i `docs/PRIVACY.md`, med kva som blir lagra kvar, kva som blir kryptert, og dei to adressene utanom dine eigne tenarar som appen kontaktar.
- **Attribusjon i Om appen**: TMDB, og at Spole ikkje er tilknytt eller godkjend av Jellyfin, Emby, Overseerr/Jellyseerr, Radarr eller Sonarr.

### Rettingar

- **Ei omdirigering forklarer seg sjølv.** Ein omvend proxy som sender `http://` vidare til `https://`, eller som legg på ein skråstrek, gav før «Jellyfin svara med status 301» og ingen veg vidare. Appen les no `Location` og seier kva adresse tenaren faktisk svarar på — i tilkoplingstesten, der du står i det feltet du må rette. Omdirigeringar blir framleis aldri følgde automatisk; det kunne sende eit tilgangsteikn til kva vert som helst.
- **Same tittel blir vist éin gong.** Eit søk etter ein serie du har på både Jellyfin og Emby gav to kort med same plakat og ingenting som skilde dei, fordi tenarane gir same verk kvar sin ID. Treffa blir no slegne saman på TMDB-ID, eller på namn, type og år når tenaren ikkje oppgir nokon. Episodar forsvinn frå treffa når serien deira alt er der — dei bar serienamnet sitt som tittel og teikna med same plakat.
- **Ei avbroten handling er ikkje ein feil.** Lukka du eit popupark midt i eit kall, eller bytte fane, fanga `runCatching` avbrotet som om det var ein feil og viste ei feilmelding for noko du sjølv valde å avbryte. Alle 22 nettverkskalla i ViewModel går no gjennom ein `attempt`-hjelpar som slepp avbrotet vidare.
- **Ei ulesbar innlogging seier frå.** Blir Keystore-nøkkelen ugyldig — etter ei gjenoppretting til ei ny eining, til dømes — kunne appen ikkje lenger dekryptere tilgangsteiknet, men Innstillingar sa framleis «Konfigurert» medan Heim stille fall tilbake til demoinnhald. Tilstanden er no eigen, og seier at du må logge inn på nytt.
- **Berre tekst som er skriven for deg, blir vist til deg.** Nettverkslaget kastar no ein eigen unntakstype. Ein intern feil kan ikkje lenger hamne i det same feltet som «Sjekk tenaradressa og nettet», der dei to var umoglege å skilje.
- **`Retry-After` blir gjenteken.** Er tenesta oppteken og seier kor lenge, står talet i meldinga i staden for berre «prøv igjen».
- **Eitt nytt forsøk på GET.** Eit tapt fyrste forsøk over mobilnett blir prøvd om att. POST blir aldri prøvd på nytt — ein førespurnad skal ikkje kunne nå Seerr to gonger.
- **Bakgrunnsoppdateringa gir opp.** Ein tenar som står av vart før prøvd på nytt i det uendelege. Etter fire forsøk blir køyringa avslutta, og neste periode kjem uansett om ein halvtime.
- **Widgeten rekk å svare.** Tidsavbrotet var 12 sekund, meir enn ein kringkastingsmottakar trygt kan halde på resultatet. Det er no 8, og widgeten har eigne, kortare tidsavbrot mot tenaren, så «Fekk ikkje kontakt» kjem i staden for eit kort som blir ståande på «Hentar…».
- **Tilrådingslista blir ikkje henta når rada er av.** Det er det einaste kallet appen gjer til ein vert som ikkje er din eigen, og no stoppar valet i Innstillingar sjølve førespurnaden, ikkje berre visinga.

### Endringar under panseret

- **APK-en er 2,24 MB, ned frå 7,14 MB.** 5,1 MB av det gamle bygget var tre demobilete i PNG som ein tilkopla brukar aldri ser. Dei er no WebP (PSNR 43–48 dB, visuelt uskilbart). Daude ressursar frå «Reelune»-namnet er fjerna frå kjelda.
- **Einings-ID er ikkje lenger `ANDROID_ID`.** Det var ein varig maskinvarebunden identifikator som overlever avinstallering og må oppgjevast som einings-ID i eit butikkskjema. Det er no ein tilfeldig verdi laga per installasjon. Eksisterande installasjonar tek med seg ID-en dei alt hadde, så tenaren din får ikkje ei duplisert einingsoppføring.
- **Tilrådingslista ligg på ein versjonert sti** (`v1/recommendations.json`). Den gamle stien blir framleis prøvd som reserve, så rada held fram å virke medan katalogen blir flytta.
- **`mapping.txt` skal no følgje kvar release.** Utan mappinga for nøyaktig den versjonen er ein stack trace frå eit R8-bygg uleseleg, og fila blir sletta av `clean`.
- **GitHub Actions** køyrer einingstestar, lint og byggkontroll på kvar push.
- Oppstarten les ikkje lenger innstillingar frå disk på hovudtråden.
- Lint: 26 → 18 åtvaringar. `HardwareIds` og `InsecureBaseConfiguration` er borte.


## 0.13.0

### Nye funksjonar

- **Hald fram å sjå**: ny rad på Heim med halvsette filmar og episodar, henta frå Jellyfin/Emby si eiga resume-liste. Framdrifta låg alt i modellen, men vart aldri vist. Rada kan skruast av i Innstillingar, og barnebiblioteka blir aldri spurde.
- **Søk i eigne bibliotek**: Oppdag søkjer no i Jellyfin og Emby i tillegg til Seerr. Treff du alt eig kjem øvst under «I biblioteka dine», og dei to kjeldene svarar uavhengig av kvarandre, så eit søk verkar sjølv om Seerr er nede.
- **Trekk tilbake ein førespurnad**: aktive førespurnader i Aktivitet kan trekkjast tilbake, med stadfesting. Appen kontrollerer at førespurnaden er din før han sender slettinga.
- **To adresser per teneste**: legg til ei alternativ adresse under avanserte val, til dømes heimenettet og ein proxy utanfrå. Appen byter automatisk når den vanlege adressa ikkje svarar, og hugsar valet. Tilgangsteiknet høyrer til tenaren, så du treng ikkje logge inn på nytt.
- **Ekte «opne i appen»**: detaljpopupen finn ein installert Jellyfin-/Emby-klient som handterer adressa og opnar han direkte, i staden for alltid å hamne i nettlesaren. Knappen namngjev appen han opnar.
- **Varselkanalar per hending**: «klart i biblioteket», «lastar ned» og «stoppa» er no tre kanalar i Android-innstillingane, så dei kan stillast eller slåast av kvar for seg.
- **Mellomlager i SQLite (Room)**: dashbordet blir lagra i ein database i staden for éin JSON-tekst i SharedPreferences. Rader kan lesast sidevis, og ei forelda kopi blir sletta i staden for å bli tolka.
- **Paginering i Oppdag**: søkjeresultat frå Seerr stoppar ikkje lenger på dei første 20. «Hent fleire treff» hentar neste side når det finst ein.
- **Heimeskjermwidget**: «Spelar no» viser kva som spelar på Jellyfin og Emby. Avspeling blir aldri mellomlagra, så widgeten spør tenaren direkte og fell tilbake til ei tekstlinje om han ikkje når fram.

### Rettingar

- Innloggings- og tilkoplingsfeil viser no nynorsk tekst med neste steg i staden for rå Java-nettverkstekst. Eit vertsnamn som ikkje svarar, ein tenar som er av og eit sertifikat Android ikkje stolar på får kvar si melding. Jellyfin, Seerr og tilkoplingstesten følgjer no same regel som Emby alt gjorde.
- Eit uventa svar frå ein omvend proxy (til dømes ei HTML-feilside med status 200) blir rapportert som «uventa svar» i staden for parser-tekst.
- Vanleg HTTP er igjen berre tillate for ekte private adresser. Sjekken var eit prefikstest på vertsnamnet, så namn som `fcbarcelona.com` eller `192.168.1.5.nip.io` opna for ukryptert trafikk over det opne internettet.
- Heim viser den sist stadfesta feeden med ein gong ved kald start. Mellomlageret vart skrive ved kvar oppdatering, men aldri lese, så alle rader stod tomme til første nettverkssvar kom. Lageret er knytt til akkurat dei innlogga kontoane, slik at ein tidlegare brukar sin feed aldri kan dukke opp for den neste.
- Aktivitet grupperer no etter faktisk tidspunkt. «For 5 dagar sidan» hamna under «I DAG» fordi han deler prefiks med «For 5 min sidan», og ein førespurnad du nettopp sende hamna under «TIDLEGARE».
- Detaljpopupen viser igjen kvar tittelen kjem frå: «Nyleg tilgjengeleg · Radarr», «Bibliotek i Jellyfin», «I biblioteket ditt». Linja vart laga for kvar popup, men begge overskriftene kasta henne og skreiv berre tenestenamnet.
- Ei uventa feil under oppdatering krasjar ikkje lenger appen og lèt ikkje spinnaren gå for alltid. Ei innlogging som ikkje kan lagrast trygt på eininga blir sagt frå om i staden for å bli rapportert som tilkopla.
- Følgjing av førespurnader går no i lågt tempo når Aktivitet ikkje er open. Kvart intervall kostar eit profilkall, ei førespurnadsliste og opptil tjue detaljoppslag, og det gjekk kvart 30. sekund frå alle faner.
- Éin uventa oppføring frå ei teneste tømmer ikkje lenger heile rada.
- Rettar eintal i personvernkortet: «Alle 1 tilkoplingane går over HTTPS.»

## 0.12.4

- Gjer innlogga tenester kompakte i innloggingspopupen: grøn stadfesting først, konto- og utloggingsval ved behov.
- Animerer berre innhaldet inne i den faste popup-ramma, slik at opning og utviding ikkje flyttar arket.
- Rettar krasj i aktive Sonarr-nedlastingar når fleire episodar frå same sesongpakke deler nedlastings-ID.
- Avdupliserer køaktivitet ved innlesing og vernar lista mot identiske tredjeparts-ID-ar.

## 0.12.1

- Rettar X som hamna inne i arket på korte detaljoverskrifter: éi felles topplinje med fast lukkeknapp øvst til høgre for alle popupane.
- Skil rulling av innhaldet frå rørsla til heile popupen, slik at arket ikkje blir drege med ved rullegrensene. Lukking skjer med X, trykk utanfor eller Android Tilbake.
- Held òg innlogging og avspeling i den faste popup-ramma. Feil, innloggingssteg og nye opplysningar endrar ikkje den ytre høgda.
- Flyttar innlogginga sin lukkeknapp ut av rulleinnhaldet og fjernar dobbel tastaturmarg.
- Animerer X-lukking før arket blir fjerna; vernet mot lukking under sending omfattar no òg Android sin tilbakeknapp.
- Nye Android-testar kontrollerer plassering medan fingeren er nede, raske rullerørsler, dataoppdateringar, alle popup-typar, tastatur og stor skrift.

## 0.12.0

- Nyleg tilgjengeleg krev no filmkopi i eigne bibliotek og stadfesta digital utgjevingsdato; nye tilgjengelege episodar bruker sin eigen premieredato. Ingen Radarr-/Sonarr-nøkkel er nødvendig for denne rada.
- Kjem snart held fram med Radarr-/Sonarr-kalenderen; manglande tilkopling er ikkje lenger feilmerkt som ein tom kalender. Trygg delt kalender for vanlege brukarar er planlagd, ikkje sett opp.
- Normaliserer store bokstavar i protokoll og domenenamn ved innlogging; slår av automatisk stor forbokstav/retting i adressefelt og viser konkrete adressefeil.
- Samlar detaljar, kalender og førespurnader i ei fast, lik popup-ramme; utvidbar omtale og tekst som toler stor skrift.
- Viser medverkande og roller frå Jellyfin/Emby/Seerr, med Seerr-portrett når tilgjengelege.
- Legg til bibliotekfilter i Oppdag og Alle / På veg / Klare for eigne førespurnader.
- Ny lokal filmstripe i førstegongsoppsettet og ein felles visuell framdrift for førespurnader.
- Ryddar avstandar og statusmerke på Heim; cover får plass til både merke og større skrift.
- Rettar anbefalingskjelde og bevarer Oppdag-søket når ei anbefaling blir opna.
- Stoppar produksjonsbygg utan den eksisterande signeringskonfigurasjonen.

## 0.11.7

- Publiserer ein produksjons-APK med pakkenamnet `app.reelstack`, i staden for den mellombelse
  debug-pakken som gjorde Android-oppdateringar avhengige av lokal debug-signering.
- Innfører stabil lokal releasesignering, slik at nye APK-ar kan installerast som vanlege oppdateringar
  framover.

## 0.11.6

- Sjekkar anbefalingar mot Seerr under synkronisering, slik at Home viser om tittelen alt ligg i
  biblioteket eller er førespurd før ein opnar detaljane.
- Låser detaljpopupen til ei føreseieleg standardramme med fast metadata- og omtaleplass, skeleton
  medan data blir henta og avgrensa tekstlinjer for å unngå hopp når ekstra informasjon kjem inn.

## 0.11.5

- Peikar den felles anbefalingslista til det offentlege `spole-recommendations`-repoet, slik at alle
  installasjonar kan hente henne utan GitHub-innlogging.

## 0.11.4

- Rettar Anbefalingar til å bruke den felles, statiske `recommendations.json`-lista frå GitHub.
- Seerr blir brukt for live detaljar, bibliotekstatus og førespurnader når ein opnar ei anbefaling,
  men ikkje som kjelde for sjølve Home-rada.
- Cache-ar GitHub-lista lokalt slik at Home ikkje blir tom ved eit mellombels nettverksbrot.

## 0.11.3

- La til Anbefalingar frå Seerr som ei eiga, valfri Home-rad med moderne overlay-kort og detaljvising.
- La til Nyleg tilgjengeleg som ein separat release-feed frå Radarr og Sonarr, sortert etter digital/heime- eller episode-release.
- Avgrensa release-historia til dei siste 28 dagane og ignorerer filmar som berre har kinodato, slik at gamle bibliotekfilmar ikkje dukkar opp som nye.
- Held fram med eigne Jellyfin- og Emby-rader for sist lagde bibliotekinnhald, utan å blande kjeldene.
- La til skeleton-lasting, cache-støtte, detaljpopup og Innstillingar-migrering for dei nye Home-delane.

## 0.10.1

- Removed the Home greeting and date. The compact brand header now includes a personal profile picture that opens account settings.
- Prefer the verified personal Seerr account, then Jellyfin, then Emby. Missing pictures use that person's initial; shared API keys are never presented as personal accounts.
- Hide the entire Now Playing section when there are no active sessions, including during refresh. The multi-session count is preserved when playback exists.
- Added native regression coverage for profile priority/fallback, profile navigation, no greeting/date and silent empty playback.

## 0.10.0

- Renamed the app to Reelune, with a new film-ribbon R mark, adaptive launcher icon and restrained Home header. Existing app ID and update signature are preserved.
- Added a server-verified Seerr administrator boundary: ordinary users see only their own playback and personal request Activity, without administrator filters or explanatory restriction banners.
- Applied session filtering by actual media user ID, owner filtering to Seerr requests, fresh permission checks before requests/playback commands, and administrator-only shared Radarr/Sonarr queues.
- Removed persisted shared activity/sessions and stale personal-library fallback. Account changes cancel old refresh work and clear the previous account's feed.
- Excluded Barneserier/Barneseriar, Jellyfin's Barne-TV and Emby's Barne-Tv Serier libraries from recent media queries. Other libraries, including children's films, remain untouched.
- Redesigned Upcoming as full-bleed image cards with readable bottom overlays, and Discover as poster cards with type/status tags and embedded actions. Multiple active playback sessions now have an explicit count.
- Added role, owner, library-selection and native UI regressions; aligned loading placeholders and notification settings with the actual experience.

## 0.9.0

- Added a personal Seerr request sheet with explicit missing-season selection, fresh availability checks and visible account identity before submission.
- Added a default-on library notification choice, optional poster artwork and a text-only fallback when artwork is unavailable.
- Added personal request tracking in Activity: requested, actual downloading, waiting for library import and confirmed library availability. Approval alone never means downloading.
- Isolated local follows by server and verified account, preserved notification choices across app restarts, and kept existing requests notification-off until explicitly enabled.
- Replaced ambiguous availability copy with “I biblioteket ditt” and a library icon. Kept series season selection available even when existing seasons are already in the library.
- Added regression coverage for season eligibility, request identity, 4K status, persistence, notification artwork and the native confirmation flow.

## 0.8.0

- Added authenticated Jellyfin/Seerr account panels with server-provided names and profile pictures, and a visible request identity in Discover and title details.
- Personal requests now require a Seerr session and recheck its actual user ID immediately before posting. Administrator API keys remain read-only for requests; no impersonation field is sent.
- Profile pictures use origin-scoped credentials and do not follow redirects; missing pictures use an initial rather than demo artwork.

- Refined the complete native layout against authenticated service data: shorter source-labelled Home headings, clean poster art, room for longer titles and episode subtitles, and a calendar shortcut beside the greeting.
- Kept inactive playback compact during refresh, with matched artwork dimensions for skeletons and loaded cards.
- Moved Discover availability below posters and Activity status beside text; improved hierarchy across all four tabs.
- Reworked upcoming cards around readable dates and artwork; added daily calendar counts and predictable filter scrolling.
- Prioritized synopsis in detail sheets, removed repeated type/year information and made extra facts wrap without changing the sheet height.
- Added Norwegian/English synopsis fallback, richer Seerr series facts, translated statuses and bounded account-scoped request-metadata caching.
- Preserved separate Jellyfin/Emby film and episode controls, existing account sessions and the established APK upgrade identity.

## 0.6.0

- Rebuilt the visual foundation with matte charcoal surfaces, warm white typography and a restrained lime accent; removed the decorative space background and floating navigation overlay.
- Reserved real screen space for navigation and system bars, preserved tab scroll positions and shortened card reveals and touch feedback.
- Replaced Discover's oversized boxed rows with an adaptive poster grid, working movie/series filters, clear-search control and functional detail actions.
- Added a first-run service checklist, explicit demo preview, persistent setup completion and a two-stage address/account login flow with optional advanced settings.
- Added Seerr sign-in using a Jellyfin username/password or Seerr's native Jellyfin Quick Connect endpoints, with encrypted per-account session cookies and CSRF support. Administrator API keys remain supported.
- Improved login cancellation, password visibility, keyboard actions, account/permission errors and compatibility guidance for Seerr versions without Quick Connect.
- Stopped mixing sample feeds into a connected setup; real connections clear preview content before loading.
- Refined playback controls, borderless artwork, detail typography, uncropped series imagery and matching loading skeletons.
- Added network and Android UI regression coverage for account sessions, Quick Connect, setup and Discover filters.

## 0.5.3

- Added more breathing room above the Home greeting and a quiet, localized date line.
- Removed hard outlines and the dark bottom veil from Home artwork so posters and thumbnails keep their natural color and edge.
- Refined media cards with soft depth, asymmetric corners, and taller movie-poster proportions.
- Added brief staggered reveal motion to Home rails and responsive spring feedback when cards are pressed.
- Kept loading skeletons aligned with the updated card proportions to prevent layout jumps.

## 0.5.2

- Redesigned «Kjem snart» as artwork-led cards with calm date chips and a dedicated 28-day agenda calendar.
- Radarr now excludes cinema-only dates and shows only digital or physical home releases; Sonarr continues to show upcoming episodes.
- Added full-poster movie detail layouts with the poster on the left and title information on the right, without cropping the artwork.
- Switched recently added series to wide Jellyfin/Emby Thumb artwork and exact ungrouped episode results with season, episode number, and title.
- Removed the leftover playback-progress strip from recently added cards.
- Added clearer «Om filmen», «Om serien», and «Om episoden» sections, taglines, richer metadata, and studio/status details when supplied by a service.
- Removed the HomeReel name and logo from Home and moved the app identity and version into Settings.
- Updated loading skeletons to match the new portrait, landscape, and upcoming card shapes.

## 0.5.1

- Fixed Jellyfin account sign-in on servers that disable deprecated Emby authorization headers.
- Send exactly one standards-based Jellyfin authorization header during sign-in, avoiding ambiguous duplicate credentials that could surface as a server error only for valid passwords.
- Use the same modern Jellyfin authorization scheme for connection checks, library loading, authenticated artwork, details, and playback sessions after sign-in.
- Added Jellyfin Quick Connect with a native six-character code, automatic approval checking, and secure token exchange without entering a password in HomeReel.
- Redesigned playback and title sheets around cinematic artwork, layered information, smoother content changes, lighter metadata, and pill-shaped actions instead of a grid of heavy boxes.
- Refined every bottom sheet with a softer floating shape, quieter surface, and more consistent spacing.
- Keep Emby on its compatible token header and added regression coverage for the two distinct authorization paths.

## 0.5.0

- Added subtle, section-shaped shimmer skeletons for initial Home, Discover, and Activity loading without replacing useful cached content during background refreshes.
- Added Jellyfin username/password sign-in as the default setup path; only the returned access token and profile ID are stored, and the password is never persisted.
- Replaced local-only Discover filtering with debounced, authenticated Seerr search for new movies and series.
- Added richer title sheets across library cards, Discover, upcoming releases, downloads, and Activity, with live Jellyfin/Emby or Seerr detail enrichment where available.
- Added overview, runtime, year, rating, certification, genre, source, date, and status metadata to supported title details and the offline cache.
- Reworked user-facing request language from “order” terminology to the calmer “add to the media collection” flow.
- Expanded network, parser, security, loading-state, and on-device UI regression coverage.

## 0.4.6

- Fixed automatic profile detection so active child sessions or the first returned user can no longer select a restricted child profile for Home.
- Prefer an enabled administrator or full-library profile when a Jellyfin or Emby API key is not tied to a user.
- Read the available movie and series library views and interleave their newest items, preventing one busy library from filling an entire row.
- Added regression coverage for restricted child profiles and multiple movie and series libraries.

## 0.4.5

- Gave Jellyfin and Emby separate recently-added movie and series rows instead of mixing their libraries.
- Replaced letter badges with tiny service logos on media cards and row headings.
- Added Jellyfin and Emby brand marks to their Settings connection rows.
- Removed the connection count and sync warning from the Home header.
- Localized navigation, controls, states, empty messages, and errors into Nynorsk.
- Added an Android regression test that verifies both servers render as separate Home rows.

## 0.4.4

- Removed Continue Watching from Home, Settings, syncing, and cached dashboard data.
- Split recently added media into dedicated movie and series rows sourced from both Jellyfin and Emby.
- Switched Jellyfin to direct, type-filtered Latest Media calls that do not require a Profile ID.
- Kept the current and legacy user-scoped routes as fallbacks for Jellyfin and Emby compatibility.
- Migrated existing Home-section preferences automatically and made partial-service warnings amber instead of error red.

## 0.4.3

- Fixed the launch crash caused by an unsupported live-media placeholder drawable.
- Prevented authenticated Emby and Jellyfin artwork from repeatedly opening Android's secure key store while the home screen is rendered.
- Added a crash-safe artwork fallback so a malformed or rejected image request cannot close the app.
- Added an Android regression test for authenticated artwork failures.

## 0.4.2

- Kept Jellyfin and Emby marked as connected when only a personal feed or playback-session call is unavailable.
- Added partial media-server refreshes so Recently Added can still load when Continue Watching needs a Profile ID.
- Added a global Jellyfin Recently Added fallback when no media profile can be detected.
- Distinguished connected-with-limited-data warnings from actual connection failures throughout Home and Settings.
- Replaced demo artwork on Jellyfin and Emby library/session cards with authenticated server artwork while keeping tokens out of image URLs.
- Added a neutral HomeReel placeholder for media that genuinely has no server artwork instead of showing an unrelated demo poster.

## 0.4.1

- Fixed Jellyfin library loading by using the current `/UserItems/Resume` and `/Items/Latest` routes with legacy fallbacks.
- Fixed Emby library loading by using its user-scoped resume and latest-media routes.
- Added automatic media-profile discovery for API-key connections without a configured profile ID.
- Added visible, actionable Home states when media-library refresh fails or returns no items.

## 0.4.0

- Renamed the app to HomeReel and introduced a new home-and-play launcher icon.
- Aggregated Jellyfin and Emby sessions, continue-watching items, and recently-added media on one Home screen.
- Added a multi-session carousel with independent pause and resume controls.
- Added a 28-day Upcoming rail backed by the Radarr and Sonarr calendar APIs.
- Added Home-section visibility controls under Settings.
- Added artwork-rich Activity rows and Seerr media-detail enrichment for recent requests.
- Replaced the empty playback card with a compact, subdued status line.
- Preserved cached content per service during partial refresh failures.

## 0.3.0

- Added live Jellyfin and Emby continue-watching and recently-added feeds.
- Added remote pause and resume for active Jellyfin and Emby sessions.
- Added a persistent, non-secret dashboard cache for useful startup and offline state.
- Added 30-minute background refresh with an optional Wi-Fi-only constraint.
- Added an optional Jellyfin/Emby user ID for server API-key setups.
- Added animated library rails, progress artwork, and media detail sheets.
- Expanded parser, client, cache, and on-device UI coverage.

## 0.2.0

- Added live playback, queue, Seerr discovery/request feeds, remote artwork, pull-to-refresh, and partial-service failure handling.

## 0.1.0

- Added the native Compose foundation, cinematic visual system, connection editors, encrypted token storage, and service health checks.
