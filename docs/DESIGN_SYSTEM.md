# Spole design system

## Roleg TV · 11. desember 2026

Reglane under gjeld framfor eldre avsnitt lenger nede der dei seier noko anna.

- **Fargen er for det du kan trykkje på.** Aksentfargen står på merket, på hovudhandlinga («Spel av»,
  «Hald fram»), på brytarar og på skrivemerket. Alt som berre fortel noko, er nøytralt: framdrift er
  varm kvit (`WatchProgressFill`) på halvmørkt spor, TMDB-merket og stjerna i biblioteket er grå,
  status på tilrådingar og «Kjem snart» er grå, «Sett» er ei lys skive og pauseknappen på
  «Spelar no» er ei grå skive. Ei hylle med fem halvsette titlar skal ikkje vere fem aksentstrekar.
- **TV-en har éin meny, og han står på sida.** Menylinja over toppen er pensjonert; eit lagra val av
  toppmeny les som sidemeny, og Innstillingar tilbyr berre sidemeny og skjult sidemeny
  (`TvMenuStyle.choices`). Koden for topplinja står til sidemenyen har vist seg på TV-ane heime.
- **Sidemenyen ber søk og profil.** Rekkjefølgja er merke, Søk med ei linje under (GS-6), Heim, så dei
  valde sidene og festa bibliotek, og nedst den som ser på. Ingen side har eigen søkjeknapp eller profilsirkel i
  hjørnet når menyen ber dei (`LocalMenuCarriesAccount`); barnemodus held på sin eigen sirkel.
  Profilmenyen opnar ved sida av profilrada, ikkje øvst til høgre.
- **Innstillingar står fast over profilen.** Med søk og profil har menyen to rader meir. Med ei
  sesonghylle og to festa bibliotek vart det éi rad for mykje for 540 dp, og rada som fall under kanten,
  var Innstillingar: usynleg til ein rulla. No står ho utanfor lista som rullar, og radene står litt
  tettare (2 dp mellomrom, 20 dp marg, merket 40 dp), så ni rader får plass. Med fleire bibliotek er det
  biblioteka som rullar. Funne med ekte data 12. desember; demodata har for få rader til å vise det.
- **Samanslegen meny står rett på sida.** Han har ingen eigen grå kolonne; panelet kjem saman med
  namna når menyen opnar seg over sida. Valt side er ei nøytral heva plate med lyst ikon, fokus er
  den same lyse ringen som knappar og innstillingsrader har. Radene er 48 dp høge på TV.
- **Éi venstrelinje.** Teksten i toppbiletet, hylleoverskrifter og kort står alle 24 dp
  (`ReelLayout.Gutter`) inn frå menyen, på Heim, Bibliotek, bibliotekrutenettet og Oppdag. Før stod
  dei 40, 24 og 32 dp inn. Hylleoverskrifter er `titleMedium` på TV på alle tre sidene.
- **Ein sett tittel som blir sett på nytt, held fram.** Sjå `playbackStartPosition`.
- **Framsida er eit lerret.** «Lerret: følgjer kortet» er standard frå 12. desember 2026; «Utvald tittel
  øvst» står att som val under Utsjånad → Framside (`TvHomeStyle`). Skrift på 1,3× eller meir får utvald tittel. I lerretet står biletet heilt og i si eiga lysstyrke mot
  øvre høgre hjørne (80 % av breidda, 16:9) og går over i sida mot orda til venstre og radene nedst.
  Eit bilete strekt over heile skjermen bak eit slør vart grått kvar gong. Tittel (40 sp), fakta,
  episodeline og omtale over radene høyrer til kortet fjernkontrollen står på (`CanvasHero`,
  `Modifier.canvasPreview`). Korta er 0,8 av vanleg storleik (`CANVAS_CARD_SCALE`), så det står fire
  og eit halvt bortover og neste rad viser seg under. Ein tittel utan bilete får sin eigen dempa tone
  med ei mjuk skive (`CanvasTint`), lik kvar gong for same tittel, i kortet og bak orda. Ei tom grå
  flate såg ut som noko som ikkje hadde lasta. Biletet ventar 260 ms etter at fokus har stansa, så ein som blar fort, ser
  orda skifte og biletet stå i ro. Det er inga knapperad: ei tastelinje seier kva OK og «Hald inne»
  gjer, og OK på eit «Hald fram»-kort spelar av direkte. Korta ber namnet sitt i biletet, ikkje under
  det, og tilrådingar og nyheiter er reine biletkort der, sidan orda alt står over radene. Første
  rad er toppen av sida: Tilbake frå ei rad lenger nede går dit, Tilbake der går ut av Heim.
- **Eit bilete med bokstavar får ikkje namnet sitt éin gong til.** Tenaren sitt Thumb-bilete er det
  breie kortet til tittelen, med namnet teikna inn. Eit namn sett oppå dei bokstavane stod dobbelt på
  nesten alle «Hald fram»-kort med ekte data. Kortet ber namnet sitt berre når biletet er eit bakgrunnsbilete
  eller eit episodebilete (`pictureCarriesItsName`).
- **Korta har 16 dp hjørne.** Eigaren ville ha litt mindre avrunding enn dei 20 dp frå Stova
  (`ArtworkCorners.ROUND`). Det gjeld kort og plakatar på alle sider, på TV og telefon, og er same hjørne som
  kalenderlukene. «Mjuk» (12 dp) og «Skarp» (4 dp) er som før, og barneflatene har sine eigne mål.
- **Ei avspeling er eit biletkort i lerretet.** «Spelar no» viser bakgrunnsbiletet til tittelen med
  namnet på den som ser, som korta rundt. Det høge kortet med eigen tekst og pauseknapp vart kutta av
  skjermkanten, og plakaten det brukar, vart to auge og ein nase strekt over lerretet. Økta ber no
  `backdropUrl` (serien sitt for ein episode); utan bakgrunnsbilete får ho ein tone. Pause er eitt OK unna.
- **Den nye sida får fokus når ho står åleine.** Etter eit val i menyen ventar overleveringa til
  overtoninga er ferdig. Fokus gitt til sida som er på veg ut, forsvann med henne og fall på det som
  stod næraste hjørnet, altså menyen, etter at Søk vart første rad.

## Roleg på alle flater · 12. desember 2026

Same reglar som over, no på Innstillingar, avspelar, Bibliotek, Oppdag, ark, dialogar og på nettbrett og telefon.

- **Vald er lyst, ikkje aksent.** Filterbrikker, faner, hakar, radioknappar, PIN-prikkar, profilmerke, botnlinja på
  telefon og valt punkt i karusellen er kvite eller ei nøytral plate. Aksenten står att på hovudhandlinga, brytarknotten
  (`SpoleSwitch`, éin brytar i heile appen) og skrivemerket. Grøn «ferdig» er grå; gul og raud åtvaring er urørte.
- **Innstillingar er tekst på éi line.** Overskrift, tekst og rad står alle `SettingsTextInset` (16 dp) inn. Ingen
  ramme rundt noko ein ikkje kan trykkje på, ingen eigen farge per kategori. Kategoriane er 52 dp høge, så heile menyen
  får plass på TV utan rulling. Rader ein flyttar, er éi linje når det er plass (340 dp ved vanleg skrift).
- **Ei liste som held fram, tonar ut.** `softScrollEdges` tonar ein kant det er meir bak, og berre då; saman med
  `FocusClearOfSoftEdges` stoppar fokus aldri i toninga. Bibliotek på TV går no heilt ned til skjermkanten.
- **Avspelaren har éi linje under tidslinja:** tida til venstre, det som er att og valikonet til høgre. Tittel og klokke
  står på same venstre- og høgrekant som tidslinja (60 dp). Sløret er mjukare, «neste episode» brukar flatefargen i
  temaet, og «Hopp over» er mørkt glas.
- **Nettbrettet har den same menyen som TV-en.** Søk øvst, Innstillingar fast nedst og den som ser på under, på sida sin
  eigen botn utan grå kolonne. Sidene har då ikkje eigen søkjeknapp eller profilsirkel, og Oppdag ikkje eige søkjefelt.
  Profilmenyen opnar ved sida av menyen i den breidda han har (`LocalProfileMenuAtSide`). Vindauge under 600 dp høgd har
  den vesle menyen som før, med søk og profil på sida.
- **Nettbrettet sitt toppbilete er ope, ikkje eit kort.** Det går opp bak statuslinja og ut til kanten, tonar ut bak første
  hylle og er biletet på både Heim og Bibliotek. Det er ikkje lerretet frå TV: der følgjer biletet fokus, og ein finger har
  ikkje fokus. Biletet fyller 74 % av breidda, elles hamnar ansikta bak orda.
- **Breie touch-vindauge går bak systemlinjene.** Kvar side held sine eigne kontrollar klare (`pageBleeds` i
  `ReelstackApp`), og eit slør bak statuslinja held klokka lesbar på Heim og Bibliotek.
- **Biblioteket sine hyller går ut til kanten**, som på Heim (`RunsToEdge`), og bibliotekflisene står på venstrelinja.
- **Oppdag har biletet i høgre hjørne** som Heim (`FocusBackdrop`). Over heile breidda kunne skrifta i eit bilete lesast
  gjennom tittelen på sida.

## Rettingar etter ekte UI-gjennomgang · 15. oktober 2026

- Tittel, episodenummer og episodetittel følgjer faktisk teksthøgd. Ikkje reserver ei tom
  andrelinje eller eit tomt episodefelt mellom synlege felt. Kort og heroar legg eventuell
  stabil høgdereserve under heile tekstgruppa, slik at kunst, karusell og handlingar held forma.
- På nettbrett har OSD 72 dp transportknappar, 40 dp spoleikon og 48 dp sporverktøy.
  Tidslinja har 64 dp treffhøgd, 10 dp spor og 28 dp handtak; under drag veks sporet
  til 14 dp og handtaket til 32 dp. Tidspunktet reagerer straks og held posisjonen ved slepp.
- Statistikk har fast lukkeknapp under spelaroverskrifta. Tilbake lukkar statistikk før spelaren.
- Merkevaren og Heim står fast i sidemenyen. Dei andre destinasjonane rullar i sitt eige felt.
  Eit aktivt biblioteksøk har eiga rad over filterhandlingane.
- Sesongpynt held seg unna statuslinje, profil, overskrifter og handlingar. Sesongprøver viser
  faktisk palett og motiv. Mobilheroen har ein ikoninngang til den valde sesonghylla, også med pynt av.
- Kortbreidd veks med skriftstorleiken. Ved stor skrift bruker rutenett ei avkorta tittellinje
  framfor å bryte einslege ord over to linjer. Den valde skriftstorleiken blir bevart.
  Breie touchheroar har minimumshøgd og reserverer det største tittelfeltet i karusellen,
  slik at knappetekst og ikon får full plass også med dobbel skrift.
- Kontosamandrag og oppdateringar bruker ein kompakt, fast dialogvariant: 360 dp ved normal
  skrift, skalert med systemskrifta og avgrensa av vindauget. Innhaldet rullar; nettverksdata
  endrar ikkje den ytre høgda. Dette presiserer eldre reglar om innhaldsavhengig dialogstorleik.
- Kalenderkunst blir dekoda til den reserverte ramma. Årstal blir viste éin gong i mobilhero
  og detaljar; episodereservar som TBA/TBD fell bort. Sluttid blir lokalisert, og genererte
  lydsporledd som «Audio Media Handler» fell bort frå visingsnamnet utan å endre sporidentiteten.

## Overgangen frå mobilhero · 11. oktober 2026

Karusellprikkane held 48 dp treffflate, men har ikkje ekstra botnluft etter treffflata.
Den første innhaldsrada etter mobilheroen bruker `MobileHeroSectionTop` (8 dp). Tomme eller
skjulte rader tek ikkje denne plassen. Seinare rader bruker den vanlege seksjonsavstanden.
Ein einsleg hero utan prikkar held 18 dp under handlingane. Minimumshøgda på kunst og
avstandane mellom tittel, metadata og knappar blir bevarte. Kunstfeltet held 450 dp minimum
som den offentlege beta8; det er lufta under prikkane som blir redusert.
Namn ved samanfalda TV-menyikon blir berre viste når appvindauget har fokus, slik at dei fell
bort medan ein dialog eller installatøren er aktiv.

## Kort og TV-fokus · 8. oktober 2026

- «Spelar no» bruker same kort på mobil og breie flater: eit heilt cover i ein førehandsreservert
  84 × 126 dp plass, med kjelde, to tittellinjer, episode og brukar ved sida av. Stor skrift og
  smale kort stablar innhaldet. Framdrift er nøytral; pause/hald fram er ei nøytral skive med eiga treffflate.
- Overskrifter på innhaldsrader har 22 dp over og 10 dp under. Hald-fram-rader held av plass
  til to tittellinjer under heile tekstgruppa; korte titlar har episodeinformasjonen tett inntil.
- Biblioteket si «Neste»-rad bruker eit liggjande kort med bilde ved sida av teksten på breie
  flater med normal skrift. Stor skrift og telefon bruker den vanlege, stabla kortforma.
- Aktivitet viser eitt cover for sesongførespurnader med same verifiserte medie-ID, kvalitet og
  førespurnadstype. Ein kompakt veljar opnar sesongvala med kvar sin status; detaljar, varsel og
  tilbaketrekking gjeld berre den valde førespurnaden. Filtrering skjer før gruppering. Filmar og
  ukjende ID-ar blir ikkje slått saman. Teljarane tel framleis førespurnader, ikkje cover.
- Vanleg TV-fokus har 2 dp strek og ein svak glød; valet «kraftig» held 4 dp strek. Fokusløft er
  1,035 og fell bort ved reduserte rørsler. Ei namnmerking kan visast ved eit fokusert ikon i ein
  samanfalda TV-meny, utan å ta fjernkontrollfokus eller flytte sida.
- Toppfeltet tek litt mindre høgd på mobil og TV. TV viser ein kort omtale ved normal skrift;
  innhaldet og handlingane kan framleis vekse med skriftstorleiken. Tomme reserveverdiar som
  «TBA» og «N/A» fell bort frå episodeomtalen.

## Søk og avspelingsval · visuelt utkast 29. september 2026

Sjå [søk, filter, avspelingsval og tomtilstandar](SEARCH_MENUS_VISUAL_REVIEW_2026-09-29.md).
Filter og historikk bruker opne tekstrader. Medietype blir vald med tekstfaner;
ikon og mellomrom skil søkegruppene. Avspelingsval bruker ei hake på aktivt val.

## Felles menysystem · 29. september 2026

Sjå [undermenyar, filter, handlingar og djupare val](MENU_SYSTEM_2026-09-29.md).
Dei delte valdialogane har 24 dp hjørne og fast overskrift/lukkeknapp. Menyval
står ope utan eigne bakgrunnsboksar eller ikonruter. Valde rader får ein svak tone,
og TV-fokus har tydeleg markering. Luft og overskrifter skil gruppene.

## Visuelle innstillingar · 29. september 2026

Sjå [kategoriar, innstillingsrader og visuelle val](SETTINGS_VISUALS_2026-09-29.md).
TV og mobil bruker same kategorisymbol, dempa fargetonar og små førehandsvisingar
av utsjånadsvala. Fokus endrar ikkje radstorleiken; trykktilbakemelding respekterer
systemet og valet for reduserte rørsler.

## TV-kontrollar · 18. september 2026

Sjå [sesongar, bibliotekval og fokus](TV_CONTROLS_2026-09-18.md). Felles Material-
filter-/navigasjonsknappar og TV-sekundærknappar har no ei synleg minsteflate på
48 dp, utan eit ekstra usynleg Material-område innanfor fokusramma. Den skarpe
fokusstreken ligg innanfor forma. Låste sesongrader kan fokuserast for lesing og
rulling, men aldri veljast. Bibliotekfilter viser éin verdi per kategori og
opnar alternativa etter ei eksplisitt handling, ikkje som ein vegg av knappar.

Sjå også [finpussen etter siste emulatorgjennomgang](DESIGN_REFINEMENT_2026-09-15.md). Denne fjernar innstillingssøk og presiserer bibliotekkunst, mindre kontrollar og enklare redigering.

## Felles kontrollar og stabil kunst · 15. september 2026

Sjå [gjennomføringa av fase 1–3](DESIGN_REFRESH_2026-09-15.md) for bibliotekoversikta,
adaptive innstillingar, nye val og verifisering. Dette presiserer dei eldre reglane under:

- Korta og utvalet på framsida får geometri frå medietype, vindauge og brukarval før bileta er lasta.
  Eit ståande reservebilete blir tilpassa ei brei ramme. Innlasting skal ikkje flytte rader eller handlingar.
- `ReelLayout.ControlMinHeight` er 40 dp, `SettingsMinHeight` er 48 dp og `ControlCorner` er 10 dp.
  Tekst kan auke høgda. Kort nyttar framleis det valde omslagshjørnet; ikonknappar kan vere runde.
- Telefon, nettbrett og TV deler innstillingskategoriar og kontrollar. Nettbrett får to felt når
  tilgjengeleg breidd og skriftstorleik tillet det. TV har eiga fjernkontrollflyt.
- «Rolege overgangar» reduserer biletovergangar og sidenavigasjon. Det påverkar ikkje datalasting.

## Laget etter TV-gjennomgangen · 12. september 2026

Denne bolken er historisk bakgrunn; presiseringane over gjeld ved motstrid.

**Ei tittelside er to kolonnar på TV.** Venstre kolonne er biletet og det som skildrar objektet: år,
lengd, kvalitet, aldersgrense, vurdering, status, sjangrar, tagline. Høgre kolonne er tittelen,
handlingane og det ein kan velje — spor, versjon, sesongar, episodar. Regelen er kva slags ting det
er, ikkje kor mykje plass som er att: ei opplysning høyrer til biletet, ei avgjerd høyrer til
lesekolonnen.

**Biletet tek si eiga form.** Slotten har ei gissa form til biletet melder si eiga gjennom
`onAspectRatio`, og då blir ramma biletet sitt. Gissinga er medietypen, som ofte er feil — ein serie
med eit liggjande «plakat»-bilete mista ein tredel av kolonnen til svarte stolpar. Forholdet er
klemt til 0,5–2,0 så eit panorama ikkje tek kolonnen med seg, og eit uskarpt utsnitt av same biletet
fyller mellomrommet til målinga er inne.

**Ein verdi med éin veljar, ikkje ein vegg av chips.** Lydspor, undertekstar og versjon er *éin*
verdi kvar. Linja seier verdien og held resten bak ein «Endre»-knapp som opnar ei liste. Ein film
med 43 tekstspor fylte to rader med plater ingen les; fem pluss «39 til» var framleis to rader.
Eitt spor er ei opplysning og blir vist som tekst — ein einsleg markert chip ser ut som noko ein
skal trykkje på og gjer ingenting. `TrackChooser` og `TrackFact` i `ReelstackSheets.kt`.

**Forma er etiketten.** Sett og favoritt er runde ikon utan tekst: ein hake og eit hjarte. Hjartet
finst i to former — `SpoleIcons.Heart` med strek og `HeartFilled` fylt — ikkje éi form i to fargar,
for på ein mørk side er ein aksentfarga strek og eit aksentfarga fyll same kulør. Teksten høyrer til
skjermlesaren. `IconAction` i `ReelstackSheets.kt`.

**Framdrift høyrer til kontrollen ho gjeld.** Ei eiga linje med prosent under ein knapp som alt
heiter «Hald fram» seier det same to gonger, på den høgaste plassen på sida. Stripa ligg i knappen,
med eit spor under heile breidda så fyllet les som ei måling og ikkje som ein skugge.

**Metadata er éi dempa linje.** Sju opphøgde plater gav lengda same vekt som spel-knappen.
`PlaybackMetadata` skriv `2026 · 51 min · 720p · H264 · EAC3 5.1` i `bodyMedium` og `Muted`.

**Overskanning på TV.** Ein TV melder ingen innfellingar for ramma rundt sitt eige bilete.
Fullskjermflater — spelaren — legg til 48 dp vassrett og 27 dp loddrett sjølve. `safeDrawingPadding`
dekkjer systemfelta ein telefon har og ingenting her.

**Sesongtema er paringar.** `Season` i `Personalization.kt` set `VisualTheme` og `AccentPalette` i
eitt. Begge halvdelane er vanlege verdiar, så paringa er ein snarveg og ikkje ein modus. Aksentane
held same 7:1 mot blekket som dei andre åtte; ei pynt får ikkje bøye ein lesbarheitsregel.

**Ornament er valfrie, stille og stoppbare.** `SeasonalOrnament` teiknar berre mjuke prikkar på låg
dekkevne, over biletet og under kvar kontroll, utan semantikk, og stoppar heilt når stemninga ikkje
er sesongbasert, når brytaren er av, eller når systemet har skrudd ned animasjonar.

**Rørsle blir lesen éin gong.** `LocalMotionEnabled` ber svaret ned frå temaet. Ingen komponent skal
lese `Settings.Global.ANIMATOR_DURATION_SCALE` sjølv: det er eit binderkall, og i ein liste blir det
eitt per element per ramme.

## Tokenlaget etter designgjennomgangen · alpha13

Denne bolken gjeld framfor alle eldre skildringar under.

**Typografi.** `reelstackTypography()` definerer no alle tolv nivåa appen refererer. Tidlegare var
sju definerte, og dei fem andre — `bodySmall`, `headlineLarge`, `headlineMedium`, `titleSmall`,
`labelMedium` — fall stille tilbake til Material sine Roboto-standardar med Regular vekt og positiv
bokstavavstand. Det er motsett av denne skalaen, og det gjorde at sidetittelen på Bibliotek stod i
ein annan skrifttype enn Oppdag. Ein stil som blir brukt, skal vere definert her; legg til nivået
i staden for å setje `fontSize` direkte.

**Sidetittel.** Éin storleik for heile nivået: `displaySmall` på Heim, Oppdag og
Bibliotek. `headlineSmall` er ikkje ein sidetittel. Etiketten øverst i TV-menyen er ei
kolonneoverskrift og brukar `titleLarge`, same nivå som alle andre seksjonsoverskrifter.

**Seksjonsrytme.** `ReelLayout.SectionTop` (22 dp) og `ReelLayout.SectionBottom` (10 dp) eig
avstanden over og under kvar seksjonsoverskrift. Heim brukte 24/25/28 over og 4/12/13 under for
overskrifter på same nivå; forskjellane var ikkje valde.

**Nøytralar følgjer stemninga.** `VisualTheme` ber no sine eigne `muted`, `mutedHigh`, `outline`,
`outlineHigh` og `divider`. Dei var faste skogsgrå (fargetone ~114°), så MIDNIGHT (223°) og
PLUM (276°) fekk grøne skiljelinjer og grøn dempa tekst. Kvar stemning held same lysstyrke på si
eiga fargetone; FOREST er uendra, så standardvalet ser likt ut som før. `Divider` og
`ControlOutline` er no visningar av `outlineVariant` og `outline` i temaet, ikkje konstantar. Ingen
ny farge skal skrivast som literal i UI-laget.

**Ingen kantar på behaldarar.** Innstillingsrader er kontrollar, men dei blir identifiserte av si
eiga handling — sjevronen i aksentfarge eller Material-brytaren — ikkje av ein strek. Dei ligg no på
`surfaceVariant` i staden for `surface`, som løftar dei frå 1,09:1 til 1,46:1 mot sida. Kantlinje
høyrer berre til der ein kontroll teiknar ei ramme frå før: tekstfelt og uvalde chips.
`ControlOutline` er minst 3,2:1 mot kvar stemning si flate. Legg aldri ein kant på eit kort eller ei
rad for å skilje henne ut; bruk flatenivået.

**Lasteskjelett høyrer til sida dei står på.** Skjeletta tek farge frå `surfaceVariant` og
`onSurfaceVariant`, og hjørna følgjer `ReelLayout.ArtworkCorner` slik kunstflata dei erstattar gjer.
Tekstlinje-plasshaldarar held sine små faste radiusar.

**Brytpunkt bur i `WindowLayoutPolicy`.** Alle seks: `useSideBySideMedia` 600, `useNavigationRail`
640, `useInlineHeader` 680, `useCenteredDialog` 840, `useTabletCanvas` 900,
`expandSidebarByDefault` 1000. Dei låg tidlegare spreidde over sju filer, så banda mellom dei var
restar og ikkje valde tilstandar. Skriv aldri ei ny dp-grense inn i ein skjerm.

**Botnlinja toler stor skrift.** Etikettane brukar `labelSmall` og to linjer. «Innstillingar» er 13
teikn i ein femdel av telefonbreidda; ved 2× skrift held ikkje éi linje, og ellipse er framleis
klipping. Bomma har ingen fast høgd, så den andre linja er gratis.

**Widgeten følgjer appen.** «Spelar no» les personaliseringa og teiknar stemninga og aksenten
brukaren valde. Fargeressursane i `colors.xml` er berre reservverdiar for FOREST-standarden, og dei
er no identiske med tokena — ikkje nesten-variantar av dei.

**TV-pakking.** Manifestet har `LEANBACK_LAUNCHER`, `android:banner` og valfri berøringsskjerm og
Leanback. Utan desse er heile TV-laget utilgjengeleg fordi appen ikkje kjem på startskjermen. Dette
er pakking, ikkje ei erklæring om fullført Google TV-verifisering — sjå [QA-matrisa](QA_MATRIX.md).

**Jellyfin-identitet.** Økta melder `Sessions/Capabilities/Full` ved verifisering, slik at Spole kan
veljast som mål for «spel på» frå andre klientar. Einingsnamnet er `Build.MODEL`, ikkje «Android»,
så telefon, nettbrett og TV er til å skilje frå kvarandre i Jellyfin sitt dashbord.

Full gjennomgang med målingar: [designgjennomgang 10. september 2026](DESIGN_REVIEW_2026-09-10.md).

## Bibliotek, fokus og oppdateringar i alpha12

Bibliotekvalet brukar matte temaflater, eit tilpassa rutenett på TV og éin kolonne på telefon eller ved stor skrift. Lagre og Avbryt ligg fast utanfor den rullbare lista. Inkludering, snarveg og ikon er separate val; berre Lagre endrar preferansane. Bibliotekfilter har tilsvarande fast handlingsrad.

Mediekort med tekst under kunst har fokusramma berre rundt kunstflata. Ramma og klippinga brukar same valde avrunding; teksten skal ikkje klippast av kortet sine hjørne. TV-tittelsida plasserer den primære avspelings- eller førespurnadshandlinga før omtalen. Fysisk Tilbake eig TV-navigeringa, medan telefon beheld synlege tilbakehandlingar.

Oppdateringar brukar eit diskret heimvarsel og ein avgrensa dialog med versjonsnotat, framdrift og fast handlingsrad. Sjekk, Last ned eller Installer får første TV-fokus etter tilstanden. Oppstartskunsten kan animerast medan innhaldet lastar, men må ha avgrensa ventetid og skjerme skjulte kontrollar. Desse reglane gjeld framfor eldre TV-beskrivingar under. Sjå [alpha12-rapporten](UPDATES_LIBRARY_ALPHA12.md).

## Aktivitets- og TV-oppfølging etter alpha06

Aktivitet brukar eit kantlaust plakatgalleri i staden for grå radkort: 2:3-bilete, 14 dp bilethjørne, status på mørk nedtoning, tittel under og eigne varslingshandlingar. Tilpassa kolonner og større minimumsbreidd ved stor skrift. Menyen brukar originale `SpoleIcons` med felles 24-einings rutenett og 1,8-einings avrunda strekar; inga endring i treffflater, etikettar eller fokussemantikk. Nettbrettlogoen eig menyvekslinga; TV beheld ei eksplisitt menyhandling. Profil over kunst har berre ei tynn lys kant, ingen ekstra svart sirkel. TV-titteldetaljar fyller vindauget med Tilbake øvst til venstre; mobil/nettbrett-panel er uendra. Dette gjeld framfor eldre reglar under. Sjå [designval og avgrensingar](ACTIVITY_TV_REFINEMENT.md).

## Minimerbar sidemeny · alpha04

Alle vindauge med siderad får ei samanhengande matt Surface-flate i full tilgjengeleg apphøgd. Veksleknappen vel 200 dp med ikon/tekst eller 80 dp med berre ikon. Breidda brukar ein 220 ms FastOutSlowIn-overgang; etikettane tonar på 140 ms. Ingen fjør, automatisk opning ved fokus eller flytande meny. Dei same fokusbare kontrollane blir bevarte, ikonkolonna flyttar seg ikkje, og den aktive destinasjonen er uendra. Berre breidda endrar seg.

`SidebarSlot` set innhaldssida si nye breidd éin gong ved veksling. Menyen teiknar over denne flata under overgangen, slik at kunst, gradientar og rutenett ikkje får nye målingar for kvar animasjonsramme. Profilkontrollen held høgre innrykk.

Valet er lokalt og overlever omstart. Utan lagra val er menyen brei frå 1000 dp eller ved TV-konfigurasjon, elles kompakt. Under 640 dp blir mobilnavigasjonen brukt utan å slette det lagra menyvalet. Spole-merket ligg i siderada i begge breidder; profilen held sitt innrykk på innhaldssida.

Kvar kontroll har minst 56 × 58 dp trefflate i kompakt modus, eksplisitt namn for skjermlesar og synleg tastatur-/D-pad-fokus. Veksleknappen er Button, destinasjonane Tab. Retningstastar og Enter brukar vanleg fokusrekkefølgje; Tilbake blir ikkje kapra globalt. [Verifisering](SIDEBAR_ALPHA04.md).

## Brei meny, innstillingar og video · alpha03

Frå 1000 dp appvindauge får navigasjonen ein 200 dp brei sidemeny. Den kompakte 80 dp rada blir bevart mellom 640 og 999 dp. TV-konfigurasjon vel den breie varianten når siderada er aktiv. Destinasjonar har minst 58 dp høgd, ikon og tekst, matt aksentflate ved val og ein tydeleg 2 dp fokusramme ved tastatur/D-pad. Val er semantisk Tab, ikkje berre farge.

Den breie sidemenyen eig Spole-namn og logo; Heim viser berre den innrykte profilkontrollen i toppfeltet. Mobil og kompakt siderad bevarer logoen i Heim. Frittståande tekst må bruke onSurface/Text eksplisitt når han ikkje arvar innhaldsfarge frå ei Surface.

Innstillingar får kategori/innhald når tilgjengeleg breidd etter navigasjon er minst 900 dp. Kategorikolonna er 208 dp; innhaldet har framleis lesbar maksimalbreidd. Kvar kategori bevarer rulleposisjon og opna kontrollar via SaveableStateProvider. Heimval er opne direkte på breitt panel. Smalare vindauge viser alle seksjonane i ei liste.

Video brukar ekte immersive-vising og bevarer ein tilgjengeleg Tilbake-knapp i appen. Systemlinjer kan hentast fram med kantgest. Tilpassa bilete er standard (ingen beskjering); brukaren kan velje zoom/fyll. Zoomvalet overlever rotasjon av spelarskjermen. Dette er ikkje ei erklæring om ferdig Android TV- eller fysisk Samsung-verifisering.

## Personleg utsjånad og mediekant · alpha03

Mediaflata brukar heile attståande vindaugsbreidda etter navigasjonsrada. Horisontale Heim-rader kan rulle heilt til høgrekant på breie vindauge; profil, hovudfelt, tenestemerke og kalenderknapp held 24 dp innrykk. Lesesider har framleis maksimum 840 dp. Dette er vindaugstilpassing, ikkje sertifisert Android TV-støtte.

Utsjånadspanelet er lukka som standard. Fargeval har radioknappsemantikk, namn og hake (ikkje berre farge), med minimum 48 dp trefflate og bryting til fleire rader. Åtte aksentpalettar: lime, hav, iris, korall, gull, mynte, rose og perle. Mørke matte flater, feilmeldingar, åtvaringar, suksessfargar og tenestelogofargar blir ikkje omdefinerte. Valet oppdaterer MaterialTheme og dei delte Primary/PrimarySoft-tokena med ein gong.

Omslag/bilete: kompakt 0,85×, standard 1× og stor 1,2×. Same faktor i bibliotekrader, framhaldsrader, anbefalingar, utgjevingar, Oppdag-rutenett og tilhøyrande skjelett. Biletforhold blir bevarte, tekst og trefflater blir ikkje skalerte ned. Detaljpanel held fast geometri. Nullstilling gjeld berre utsjånad, ikkje avspeling, kontoar eller heimseksjonar.

Avspeling: «Hald fram der eg slapp» er på som standard, også for eksisterande installasjonar utan eit lagra val. På brukar Jellyfin sin autentiserte posisjon direkte; av spør berre når ein gyldig posisjon finst. Ingen avspeling startar før brukaren sjølv opnar spelaren. Innstillingane er eksplisitt lokale på eininga, ikkje synkroniserte profilval.

## Tablet follow-up · alpha03

Home omits its search shortcut in navigation-rail windows; Discover retains the search field.
Wide episode details pair fixed-ratio artwork with the title/subtitle instead of stacking a full-width
image above them. Request panels increase poster size while preserving explicit selection and the
fixed confirmation footer. Reading popups stop at scroll edges without stretching their contents;
normal feed scrolling is unchanged. [Pattern states and verification](ROADMAP_BATCH_ALPHA03.md).

## Tablet polish · alpha02

The wide Home canvas gets one static library feature, selected only from visible episode rows.
Real artwork and synopsis lead; a quiet white action opens details, never playback. No automatic
carousel or invented recommendation. Tablet posters/episodes and Discover cells are larger, and
wide detail panels give the uncropped poster and title more space. The fallback is a subdued film
frame, not the old house mark. See [states and verification](TABLET_POLISH_2026-09-09.md).

## Roadmap implementation · 9 September 2026 (unreleased)

- Tablet media pages have a wider canvas while long-form/settings content keeps a readable column.
- Wide windows use a centred 720 dp dialog with 28 dp corners and a restrained 40 dp draw-only
  entrance plus fade. Phone dialogs keep their bottom anchor and the existing entrance timing.
- Safe drawing/keyboard constraints are measured before choosing dialog height. Late metadata does
  not change the outer frame. Short windows use more of the available height to retain controls.
- Nynorsk and English UI resources are separate from stable filter/menu identities. English remains
  explicitly marked as preview until all screens and messages are translated; see [localization](LOCALIZATION.md).

## Avspelingskontrollar og tilbakehandling

- Tilbake ligg fast i eit 48 dp treffområde øvst, utanfor den rullbare kontrollflata, også
  når transportkontrollane er skjulte. Android Tilbake lukkar først ein open spor-/kvalitetsmeny,
  deretter går han til episodelista eller ut av spelaren.
- Berøring ned på videoen viser skjulte kontrollar straks; brukaren treng ikkje løfte fingeren
  først. Knappetrykk og rulling blir ikkje tolka som eit ekstra trykk på videoflata.
- Inn: 90 ms. Ut: 140 ms. Automatisk skjuling etter 3,5 sekund (eller Android sin lengre
  tilgjengelegheitstimeout), aldri medan tidslinja blir dregen eller ein meny er open.
- Pause, feil og bufring held kontrollane synlege. Native PlayerView eig video og undertekst,
  men ikkje tastaturfokus eller eit konkurrerande kontrollag.
- Videoen skjuler statuslinja, men ikkje Android si tilbake-/gestnavigering automatisk.
  Dette unngår at systemet si førstegongsmelding for immersiv vising tek fokus over spelaren.
  Tilbakehandteringa er registrert før videoinnlasting, og søkjetastaturet blir halde skjult.

## Oppstart: logo som blir forma

`SpoleStartupArt` byggjer den eksisterande `spole_mark`-vektoren i tre delar. Dei to
filmrutene kjem frå motsette retningar (maks 10 dp), og midtstykket blir avdekt etterpå.
Sluttbiletet er den uendra produksjonsvektoren, ikkje ein ny logo. Ingen glød, glass eller skugge.

- Logo: fast 84 × 112 dp, 20 dp over Spole i 52 sp. Namnet tonar inn og flyttar seg høgst 6 dp.
- Forming: 820 ms med delvise FastOutSlowIn-kurver; overgang til appen: 240 ms uttoning.
- Ingen animasjon av layoutstorleik eller endelaus framdriftsindikator. Redusert/avslått
  systemanimasjon blir følgd gjennom Compose sin animasjonsklokke.
- ViewModel hentar data med ein gong, men den tyngre framsida blir først komponert etter
  logoforminga. To skjermrammer lèt innhaldet bli teikna under den ferdige logoen før uttoning.
  Etter forming ventar han høgst 800 ms på oppdateringa,
  før appen opnar med sine vanlege lastetilstandar. TalkBack får ikkje skjulte kontrollar bak dekket.
- Fullført oppstart blir lagra i skjermtilstanden og skal ikkje spelast på nytt ved vanleg retur.

### Signed-in connection summary · 0.12.4

An existing connection opens as one calm success surface: green check, plain-language service state
and a single disclosure action. Address, authentication method, account fields and sign-out remain
hidden until explicitly expanded. New connections still enter the two-step address/login flow directly.
The disclosure uses a short fade/vertical reveal and a rotating chevron inside the fixed dialog viewport,
so progressive disclosure never retargets or resizes the popup entrance.

### Navigation and activity refinement · 0.12.3

Discover and Activity use the same pinned-size personal Seerr portrait target as Home. Discover
collapses type and library availability into one horizontal filter rail; availability lives in a
single status menu. Activity removes the normal sync timestamp and administrator chip wall. Ready
requests are short recognition cards; only requests still moving through Seerr/Radarr/Sonarr show
progress and a notification toggle. Home episode subtitles follow their own title immediately instead
of inheriting blank title lines from neighbouring cards. A small in-memory portrait cache prevents
lazy-list disposal from making the account image flash away after a short scroll.

### Popup entrance correction · 0.12.2

`StableSheetDialog` supersedes the Material drag-anchor host below. A fixed 82% surface translates
once over 320 ms without spring overshoot; close takes 200 ms. Window constraints own geometry.
The shared toolbar/48 dp X stays pinned. Keyboard/system insets are applied once by this dialog.
Remote title metadata is not progressively inserted during the entrance: a full-body skeleton
remains until the entrance and detail request finish, then content fades in without size animation.
Synopsis overflow is measured before placement, not through a state-writing layout callback.
Test every animation frame, including repeated opens and early/late remote responses, not just idle bounds.

## Current refinements · 0.12.0

### Popup correction · 0.12.1 (supersedes earlier sheet rules)

Every modal route, including connection steps and playback, now keeps an 82% content viewport.
There is no content-sized exception. One shared `SheetToolbar` owns the top row: 48 dp close target,
36 dp circular surface, 20 dp icon, 12 dp trailing inset. The close target is top-aligned independently
of title length and stays outside the scrolling body. Calendar retains its explicit back action.
Material handles keyboard/system insets once; the connection body no longer adds another IME inset.

Content scrolling does not drag or dismiss the modal. `sheetGesturesEnabled = false` removes the
competing parent nested-scroll gesture, and the drag handle is removed so it does not promise that
interaction. Close, scrim tap and Android Back remain available; the explicit close animates the sheet
out before removing it. Sending a request still prevents dismissal. Headers never switch title based
on pixel scroll thresholds. Test bounds during a held drag as well as after flings and async updates.

API reference: [Material modal gesture control](https://developer.android.com/reference/kotlin/androidx/compose/material3/ModalBottomSheet.composable).

These supersede older sizing descriptions below. Title details, Calendar and Request Composer share an exact
82% content viewport. Inner text uses minimum heights, never clipping fixed boxes. Synopsis starts at four
lines with an explicit expand/collapse action; the outer modal stays still. Cast appears only from service
metadata. Discover has type and availability filters, and personal Activity has All / In progress / Ready.
Cover cards reserve top space for badges and grow at large font sizes. Onboarding uses a local vector film
strip and one short reveal. The request journey uses the same three steps before and after submission.

## Product hierarchy

Home is a service-agnostic media feed. Service names explain provenance, but never become primary navigation. The default order follows immediacy: active playback, new library items, future releases, then active downloads.

## Core patterns

| Pattern | Purpose | Important states |
| --- | --- | --- |
| Playback carousel | One card per active Jellyfin or Emby session | playing, paused, command pending, command failed |
| Media rail | Separate Jellyfin/Emby poster and episode rows | loading, newly added, small source mark in heading |
| Discovery grid | Adaptive posters with usable type filters and quieter actions | all, movies, series, searching, empty, requested |
| First-run setup | Select services, authenticate, then open Home | no connections, connection added, explicit demo preview |
| Upcoming card | Date-first Radarr/Sonarr calendar item | today, tomorrow, later date, missing artwork |
| Activity row | Request/download history with visual recognition | approved, downloading, imported, failed |
| Section switch | Controls Home visibility without disabling sync | visible, hidden |
| Quiet empty line | Confirms a valid empty state without competing with content | no releases, empty queue; empty playback is omitted |
| Cinematic detail sheet | Keeps context while revealing depth | artwork hero, layered title, metadata rail, primary action |
| Quick Connect panel | Passwordless Jellyfin sign-in | ready, creating code, awaiting approval, connecting, expired |

## Tokens and motion

- Matte charcoal `Ink` is the page foundation; raised surfaces use solid `SurfaceRaised`. No space backdrop, blur, glass panels, or decorative gradients.
- `SurfaceRaised` alone is 1.5:1 against `Ink`. A control is identified by its own action — the accent chevron, the switch, the button fill — not by a line drawn round its row. Only controls that already draw a frame (text fields, unselected chips) take the 1 dp `ControlOutline` edge, which is at least 3.2:1 against every mood surface. Cards and rows stay borderless and are separated by surface level. See the alpha13 section above.
- Warm white carries titles and hierarchy. The accent is reserved for direct actions (see «Roleg TV» at the top); selection and progress are neutral. Service logos retain their original colours.
- Lime never carries passive information. Counts, type badges, source names and status labels are `Muted` or warm white; a checked switch puts lime in the thumb and a dim olive in the track, so a list of preferences is not the loudest surface in the app.
- Coral marks a problem the reader can act on. A title waiting in a queue is a normal state and stays neutral.
- Green confirms completed or healthy states; coral is reserved for actionable problems.
- Playback cards use 20 dp corners; posters use 12 dp and compact surfaces use 10–16 dp. Artwork is borderless, without a decorative shadow or bottom strip.
- Navigation reserves layout space instead of floating over content. System insets are handled once by the app shell. Each tab retains its scroll state.
- Navigation fades use 150–220 ms. Home cards reveal in 240 ms with at most 60 ms stagger, once per saved composition identity; touch scales use a restrained spring. Compose motion follows Android's animation scale.
- Series detail imagery keeps its aspect ratio, with title and subtitle below. Movie details keep a full poster beside the summary. Playback, Upcoming and Discover use dark image scrims solely for text legibility, not decorative glass effects.
- Every section heading on a page uses one style (`titleLarge`). Home, Discover, Activity and Settings do not each pick their own size for the same level.
- Shared dimensions live in `ReelLayout`; see [the layout specification](LAYOUT.md) for each screen's hierarchy. Upcoming uses 280 × 226 dp full-bleed cards, with date above and title below. Discover uses adaptive full-bleed posters, a top type/status strip and bottom action; content can grow with font size. Empty playback is omitted, while multiple sessions show an explicit count.
- Content is capped at `ReelLayout.ContentMaxWidth` and centred, so a wide window keeps one readable column instead of stretching each header until its trailing label loses contact with its title. At or above `RailBreakpoint` navigation moves from the bottom bar to a `NavigationRail`.
- No control has a fixed height that text has to fit inside. The bottom bar, playback cards and card text blocks grow with the font scale; at 2.0x nothing is clipped and no line is dropped. Test at 2.0x, not 1.5x: Android's non-linear scaling barely moves large sizes.
- Bottom sheets that receive remote metadata (title details, calendar, request composer) reserve a stable 90% content viewport from their first frame, plus the drag handle and system insets. Sheets whose content is already known — the connection form, the playback sheet — are sized by that content and capped at the same 90%, so a one-field form does not reserve most of the screen and leave it black. The size constraint belongs to the content, not the modal surface, so the sheet keeps its bottom anchor. Remote metadata updates only the scrollable interior; no content-size spring changes the outer anchor. Keyboard insets may resize the usable area deliberately.
- Calendar keeps title, type filters and a 28-day date strip above a lazy agenda. A selected date filters the list; tapping it again or “Alle dagar” resets it. Empty days remain selectable. Rows have borderless 16:9 episode art or uncropped 2:3 film posters, 48 dp minimum targets, and a readable source/time label. Film dates do not imply an exact release time or availability in the library.
- Home visibility has four independent library switches: Jellyfin movies/series and Emby movies/series. Older combined preferences migrate without re-enabling hidden rows. Hiding a row does not disconnect the service or disable its other features.
- Compact solid filters use no decorative outline, a lime selected state and Material's minimum 48 dp interaction area. Discover uses one mixed type/status rail; personal Activity keeps its three stage choices; Calendar keeps its date/type tools.
- `ServiceSymbol` shares source identity across setup, settings and details. Jellyfin/Emby use their real logos; TV/movie/search icons describe the other services consistently.
- Title/playback sheets have explicit close controls. The Calendar back button restores its saved filter, date and agenda position; a swipe, scrim tap or system Back dismisses the sheet. There is no close/reopen animation for the in-sheet Calendar button.
- Home has one compact row: Spole identity and a 40 dp personal avatar inside a 48 dp account-settings target. No greeting, date or calendar shortcut in the header; Calendar remains under Upcoming. Prefer verified personal Seerr, then Jellyfin, then Emby; use the selected person's initial when artwork is missing and a neutral person icon when no personal identity is verified. Never substitute a shared API-key owner. The row's dimensions stay stable as the picture loads. Settings retains version/identity at its bottom. A preference row exposes one switch action, not competing row and thumb actions. Library notifications have an actual working master switch alongside each followed request's choice.
- With no visible active sessions, Home omits the entire playback section, including the checking/empty line during refresh. Actual playback still has its title and explicit multi-session count.
- All Material color roles are explicitly assigned; default purple secondary/container colors must not leak into controls. Native startup and app icon use the same charcoal/lime palette.
- The artwork frame follows the image, not the source. Services answer an episode request with a series poster whenever no still exists, so a detail hero measures what arrived: wide art fills a 16:9 crop and portrait art keeps its own shape. Never letterbox or pillarbox into a fixed frame.
- Artwork missing from live data uses the neutral media placeholder, never preview artwork. Seerr status is attributed to Seerr and distinguishes pending, processing, partial, available, blocked and deleted; processing is not proof of a running download. Approval is not import completion.

## Accessibility

### Modal entry and reading anchor

Keyboard/remote entry starts at the visible close control, once per toolbar composition. Touch entry does not request keyboard focus. The dismiss scrim is excluded from keyboard focus but retains touch/accessibility dismissal. Close and Calendar return reuse the shared focus outline. Late metadata never requests focus again.

Synopsis expansion lives beside the heading, before the text, so the focused control stays in view rather than moving below a newly expanded paragraph. Short or missing text has no disclosure. The outer modal still has fixed geometry; only explicit expansion changes the reading content. See [states and verification](SHEET_READING_FLOW.md).

### Media focus (keyboard and remote)

- Media artwork, recommendations, active playback, Upcoming and Discover reuse `focusOutline` with the clickable's existing interaction source. Shared filter chips and Discover's separate request action use the same treatment.
- Resting/touch state: no outline. Keyboard focus: 3 dp `onSurface` outline, fading over 110 ms, following the artwork's existing corner shape. This is draw-only: no scale, padding, new focus target or size change.
- Focus is not selection. Moving between filters does not select them until confirmed. Focusing a title does not open it or request it. Discover's details target and request target remain independently actionable.
- Existing press feedback remains; disabled request buttons remain disabled. Loading metadata must not affect the focus frame's geometry.
- Verification and remaining scope: [design and flow pass](DESIGN_FLOW_PASS.md).

- Navigation and primary actions use at least 48 dp touch targets. Interactive rows expose button or switch semantics.
- Status never relies on color alone; labels describe source, state, and progress.
- Empty states are short factual messages, not decorative cards.
- Artwork always has a local fallback, while decorative imagery has no spoken description.

## Setup and authentication

### Safe account actions

Secondary account actions share a 48 dp minimum target and the existing draw-only focus outline. The connected-service disclosure uses the same focus cue. Remote/keyboard entry to sign-out initially focuses Cancel; touch does not force focus. Only explicit confirmation removes the account. Long confirmation text scrolls in a window-proportional, capped region, leaving the heading and actions visible at 2× text. All new labels are Nynorsk/English resources. See [account-options verification](ACCOUNT_OPTIONS_PASS.md).

### TV first-run setup

TV uses a two-column service-first welcome layout from 680 dp available width. Branding and short remote guidance occupy the left pane; independently scrolling service actions occupy the right. Jellyfin receives initial focus only once; a configured setup initially focuses Continue instead. Service cards, auxiliary buttons and login actions reuse the shared draw-only focus outline. No enlargement, timed carousel or height animation is introduced. At narrow widths the layout stacks and remains scrollable. The TV Quick Connect panel uses numbered phone-approval instructions and a readable code; clipboard copying remains optional. See [verification and limits](TV_SETUP_PASS.md).

### Wide content rhythm

- When Home has a wide library feature, the separate header row is omitted. The feature starts at a 16 dp top gutter; a 48 dp account target sits on a small matte circular backing inside the artwork's top trailing corner. Text occupies the opposite column, so the profile does not cover the title or synopsis. The account scrolls with its feature and remains independent from the details action. Without a feature, the normal header remains. The shared avatar button now exposes the standard remote focus outline.

- On wide Home, active sessions are artwork cards in a rail — the phone hero at rail scale, 16:9 with the scrim, title over the bottom and the progress bar on the artwork's own edge — rather than stretching one session into another full-width hero. They used to be grey `SurfaceRaised` plates with a side thumbnail, which made Now playing the only carded row on a page of borderless artwork and gave each card a different height. Every line is single-line, so a rail measures the same at any font scale. Details and playback remain separate focusable actions; pending playback actions cannot repeat.
- Discover places heading, search and account in one row from 680 dp of available content width. At 2× text size or smaller widths it stacks search underneath. No query or account state is recreated when layout changes.
- TV content uses the wide canvas from 640 dp after the navigation rail; a 960 dp TV window must not accidentally receive the phone layout because its rail consumes 200 dp.
- Short windows use a more compact library feature. Artwork stays decorative, with text and a clearly focused details action. No timed carousel or animated height calibration.
- Verification and remaining scope: [wide content and Google TV pass](WIDE_CONTENT_TV_PASS.md).

- Ordinary users have a personal experience, without role-limit banners or administrator overview filters. Only verified Seerr administrators see the administrator role label, shared queue and cross-user Activity filters. Permissions are enforced before data becomes UI state, not only by hiding controls.

- Existing configured users enter Home directly. New users choose a service or explicitly opt into demo data; preview content is cleared when the first service connects.
- New connections ask for the server address before credentials. Optional connection names and profile IDs live under advanced settings.
- Jellyfin offers Quick Connect, account login and API tokens. Seerr offers Jellyfin account login, Seerr-mediated Quick Connect and administrator API keys.
- Seerr stores its own encrypted session cookies, not the password or a forwarded Jellyfin token. Cookie requests carry CSRF protection when supplied by Seerr. Requests run with the signed-in user's server-side permissions.
- Unsupported Quick Connect, rejected credentials and expired sessions have actionable Nynorsk messages. Cancellation stops pending login work.

### Personal sign-in pattern

- One solid account surface: Seerr's verified avatar leads, with compact Jellyfin/Emby rows underneath. Each service keeps its own account action and identity; display names do not establish a shared identity or shared permissions.
- Emby uses local server username/password by default. This is not Emby Connect cloud login. API credentials are secondary, under advanced choices. Radarr/Sonarr are hidden behind an administrator-tools expander during onboarding.
- Jellyfin or Seerr account login offers an unchecked companion-login option. The user explicitly confirms both destinations, receives a password-sharing explanation and an HTTP warning where relevant. Passwords are transient, cleared from form state on submission, and never persisted. Both credentials and probes must succeed before saving either connection; Seerr's personal media-user ID must match the authenticated Jellyfin ID. A failure leaves saved connections untouched. No automatic token forwarding or automatic server discovery.
- Quick Connect remains separately authorized per service. Copy places only the visible code (no formatting spaces or secret) on the clipboard and confirms with `Kopiert`. Instructions allow another app/browser on the same phone. Copy has a 48 dp minimum touch target through Material TextButton and a text label.
- `Logg ut` is visible at the top of a configured connection. The confirmation names the service and explains local scope. Confirm removes local credentials/identity and cached feed data, cancels pending authentication and account-related work, and retains only the server address for a later sign-in. Other services stay signed in. This does not revoke sessions on other devices. Signing out of the last service returns to onboarding.
- UI states: address → credentials → signing in → verified Home; failure remains in the form; explicit cancel stops the work; sign-out supports confirm/cancel. Shared login is available only for username/password, never Quick Connect or API keys.

Protocol references: [Seerr authentication implementation](https://github.com/seerr-team/seerr/blob/develop/server/routes/auth.ts), [Emby server authentication](https://dev.emby.media/reference/RestAPI/UserService/postUsersAuthenticatebyname.html).

Verification of this local, unreleased change: 145 JVM tests and 27 focused Android tests pass; debug app/test APK builds succeed; lint has 0 errors and 20 warnings. Loopback fixtures cover linked login in both directions with a non-admin account, second-service rejection, mismatched media identities and service-scoped sign-out. Android UI tests cover Emby account fields, explicit companion consent, clipboard code contents and sign-out confirm/cancel. The signed-in review emulator was updated without clearing data, and the consolidated account surface and Emby form were visually checked. A real Emby username/password login still needs the user's credentials; no live account was signed out or replaced during verification. No release or version bump.
