# Verifisering av Spole 1.2.0-beta1

Produksjonspakke `app.reelstack`, versjonskode 181, 28 384 364 byte, SHA-256 `56ecd37b570706cde3f46e338ee4cd12f7ce2dc60e0183b0fa0d941af7bbc472`. Publisert 12. desember 2026 som testutgåve frå `f0816b7`.

- 1 894 einingstestar: 1 893 bestod, éin valfri nettverkstest vart hoppa over. Lint: null feil.
- Signaturen er den faste Spole-nøkkelen. Dei 20 native biblioteka er byte for byte like 1.1.0, og kontrollen for native undertekstar består.
- Skjermtestane for TV-menyen, Innstillingar, Bibliotek og avspelaren består på isolert TV-emulator. Elleve eldre feil i TvRefinementUiTest (2), TabletFeatureTest (4), PersonalizationTest (2), SmartShelvesTest (2) og Alpha12UiTest (1) står att frå før denne utgåva.
- Den signerte APK-en vart installert over offisiell 1.1.0 på isolert TV-emulator med `install -r`. Installasjonsdato og innhald stod att, og appen opna rett på den nye framsida.
- Heim, Bibliotek, Oppdag og Innstillingar på TV er sett med ekte bibliotek på emulator. Nettbrett, telefon og avspelar er sett med demodata.

- Etter publisering: den offentlege fila vart lasta ned utan innlogging og har same SHA-256. Appen på TV-emulator (versjonskode 178) fann utgåva, lasta ned og installerte ho gjennom Innstillingar, og opna att med kontoar og bibliotek på plass.
- Kjelda i `f0816b7` har same app-kode som APK-en. Berre brukarnamna i éin einingstest og dokument er endra etter bygget, og testen består.

Ikkje prøvd: fysisk TV og fysisk nettbrett.
