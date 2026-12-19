# POTA-kart – åpne oppgaver

Sist gjennomgått: 2026-12-19. **Kun aktive eller bevisst utsatte oppgaver** står her. Historiske avkrysninger og gamle CI-kjøringer finnes i [HISTORY.md](HISTORY.md).

## Develop: Vestfold og Telemark
Hovedversjon 0.12.8 er godkjent og publisert 2026-11-29 med grønne kontroller.

## Videre bruk av Oslofjorden-kyststiruter
- [ ] Ved annen, bredere eller kommersiell bruk: avklar rettigheter med Oslofjorden.com. Se PROJECT.md og `data/coastal/README.md`. Brukeren har lest vilkårene og godkjent ikke-kommersiell bruk 2026-10-11.

## Topografisk bakgrunnskart
Topografisk Norge er inkludert i godkjent hovedversjon 0.12.8.

## Automatisk punktvisning
Brukertest av automatisk punktvisning godkjent 2026-11-27.

## Kartfarger
- Fargevalg i 0.12.4 er brukertestet og godkjent 2026-11-27.
Kartfarger, fyllkontroller og korrigert overlapp er inkludert i godkjent hovedversjon 0.12.8.
- Brukeren opplevde oransje som for lik gul i 0.12.3 og bestilte fargevalg i stedet.

## Neste UI-trinn
Oppstartsutsnitt rundt posisjon/Fredrikstad er inkludert i godkjent hovedversjon 0.12.8.
- [ ] Avtal markering av allerede valgte parker i overlappslisten som separat neste trinn.

## Neste oppgaver – avtal prioritet før implementering
- [ ] Vurder forbedring av nettverksfeilhåndtering og brukervennlige feilmeldinger uten å endre kartets funksjon.
- [ ] Utvid målrettede mobil-, GPS- og ytelsestester; avtal hvilke scenarier som skal prioriteres.
- [ ] Vurder videre opprydding i gjenværende `app-core.js` **uten** å berøre stisystemet eller endre oppførsel.

## Kontroller ved senere relevant arbeid
- [ ] Undersøk mulig avvik mellom ønsket søk (sentrering uten zoom) og kode som kan sette minst zoomnivå 11.
- [ ] Kontroller SE-0016 Kosterhavet, SE-0468 Tofta og SE-0334 Marstrand mot `archive/v0.10.0` ved geometriarbeid.
- [ ] Kontroller Ramsvikslandet SE-2071/SE-2073: ringtopologi, hull og overlapp mot historiske regresjonstall.
- [ ] Mål respons ved mange synlige geometrier og overlapp; verifiser GPS-følging og satellittkart når relevant.

## Utsatt etter brukerbeslutning – hele stisystemet
- [ ] Planlegg senere **samlet redesign av stier** med brukeren. Ny kildeundersøkelse er gjennomført; NO-2542-kildebyttet er ferdigstilt i hovedkartet; øvrig redesign er fortsatt utsatt.
- [ ] Ved gjenopptakelse: vurder Hvaler-datasettet `Hvaler-redigering.gpkg` / `hvaler_tillegg`, eksisterende `data/hvaler/`, import, runtime-reserve, kommunegrenseklipping, kryssende segmenter og beskyttelse ved regenerering.
- [ ] Kontroller at stier utenfor Hvaler bevares og at ingen gamle eller dupliserte Hvaler-segmenter gjeninnføres. Bevar 61 m korridor og avtalt GPS-/fargeoppførsel.
- [ ] Avtal testgren, validering og eventuell publisering når stioppgaven gjenopptas. Tidligere godkjenning for direkte arbeid på `main` er ikke en ny bestilling om stiendringer.

## Fast arbeidsregel (ikke en uferdig engangsoppgave)
Kodeendringer skal committes og testes med endelig grønn GitHub Actions-status, inkludert relevante PC-/mobiltester, før ferdigmelding. Dokumentasjonsendringer alene krever ikke kodetest etter særskilt avtale. Se [PROJECT.md](PROJECT.md).

## Android-prototype – godkjent 2026-11-29
Android-prototype 0.1.0 er bygget og testet i develop; Brukeren bekrefter at appen virker på telefonen og ønsker videre arbeid. Kartintegrasjon og felles versjonsnummer 0.13.0 er godkjent 2026-11-29; implementert og kontrollert med grønn CI.
- [ ] Fullfør brukertest skjerm av, GPS-kvalitet og batteribruk på faktisk Android-telefon.
- [ ] Test fart over 10 km/t på telefonen, inkludert pause og nytt segment når farten synker.

## Android 0.13.0
0.13.0 har grønne PC-/mobil-/Android-kontroller og test-APK er levert.
- [ ] Brukertest 0.13.5: GPS-knappen, Innstillinger → Spor, siste spor + valgte eldre, søk/innstillinger på faktisk telefon.
- Fast APK-signering er innført fra 0.13.4; oppgradering fra publisert 0.13.4 til 0.13.5 er verifisert.


## Android 0.13.1 – godkjent 2026-11-30
- [x] Avtalt: bare kart som hovedvisning, Spor under Innstillinger, ingen geometri-forhåndsvisning eller manuell opptaksstyring.
- [x] Implementert automatisk opptak med GPS på, pause over 10 km/t og siste spor med valgte eldre i tillegg.
- [x] Bygg, fire enhetstester/lint, Android 15-emulator og full PC-/mobilkontroll bestått; se STATUS.
- [x] Test-APK/ZIP for 0.13.1 gjort tilgjengelig etter grønne kontroller; resultat/hash dokumentert i STATUS.


## Android 0.13.2 – trafikkstopp
- [x] Godkjent 90 sekunders bekreftelse med bevegelse etter kjøring og midlertidige punkter som tas med ved bekreftet gange.
- [x] Implementert ventefilter, samlet lagring av bekreftede punkter og husket bekreftelseskrav ved GPS av/på.
- [x] Elleve enhetstester/lint, Android-emulator og PC-/mobilkontroller bestått; APK/ZIP 0.13.2 gjort tilgjengelig, se STATUS.
- [ ] Brukertest trafikklys/kryss, overgang fra bil til gange, langsom kø og batteribruk på fysisk telefon.


## Android 0.13.3 – fartsvalg og GPS-stopp
- [x] Godkjent standard av for lagring over 10 km/t og standard på for valgfri automatisk stopp ved 30 minutter uten bevegelse eller signal.
- [x] Implementert innstillinger/persistens, fartsmoduser, bevegelses-/signalfrister og avslutning av native/kart-GPS med bevarte spor.
- [x] 19 enhetstester/lint, tre Android 15-emulatorprøver og PC-/mobilkontroller bestått; APK/ZIP 0.13.3 gjort tilgjengelig, se STATUS.
- [ ] Fysisk test av begge fartsvalg, 30 minutters stillstand/signaltap med skjermen av og Androids dype batterisparing.


## Android 0.13.4 – oppdaterbar app (fullført)
Godkjent for neste versjon 2026-12-01; implementert og verifisert i 0.13.4. Fast signering, oppgraderingstest og direkte APK-levering er fullført med grønne kontroller; se STATUS.
- [x] Undersøkt: gammel midlertidig debug-nøkkel er ikke bevart og kan ikke hentes fra APK; planlegg eventuell engangsovergang med eksport av gamle spor før avinstallering.
- [x] Innfør én fast privat signeringsnøkkel med sikker lagring og sikkerhetskopi, uten private nøkler/passord i offentlig repo eller byggevedlegg.
- [x] Behold app-ID og felles versjonsøkning slik at fremtidige APK-er installeres som Oppdater og bevarer spor/innstillinger.
- [x] Test en faktisk oppgradering uten avinstallering i emulator, med kontroll av bevarte spor og innstillinger, før levering.
- [x] Fortsett direkte APK-nedlasting fra GitHub etter grønne kontroller.


## 0.13.4 – innstillinger (godkjent 2026-12-01)
- [x] Implementer Bruker, Kart med bakgrunnskart, Kartfarger, Spor og Hjelp med tegnforklaring.
- [x] Full PC-/mobil-CI og visuell kontroll av Kart/Hjelp; Verify POTA map 46692723752 success.
- [x] Fullfør Android-emulatorprøver av innstillinger og signert oppgradering etter secret-oppsett.
- [x] Sett repository-secret POTA_ANDROID_SIGNING fra privat sikkerhetskopi; fullfør signert oppgraderingsprøve og direkte APK-levering.

- [x] Ved APK-levering: oppdater publisher til signert filnavn uten -debug og bruk siste grønne Android-run-ID. 0.13.4-APK er levert som GitHub-prerelease.


## 0.13.5 – daglig katalog og parkgrenser (levert)
Samlet datasett, bevarte spesialstier, Android-cache/kontrollsummer/fallback, datastatus under Kart, PC-/mobil-/Android-kontroller og faktisk oppgradering fra publisert 0.13.4 er fullført. Direkte signert APK og godkjent scheduler på main er publisert; se STATUS.
- [ ] Brukertest på fysisk telefon: daglig kontroll/nettretur, bruk uten nett og nye parkdata ved neste åpning, med spor og kartvalg bevart.

## 0.13.6 – godkjent 2026-12-06
- [x] Verifisert GPS-gjenoppretting, karttilstand ved gjenskaping og rotasjonsvalg i Android-/PC-/mobil-CI. Se STATUS.
- [x] Verifisert signert oppgradering fra publisert 0.13.5. Original APK er publisert etter grønne kontroller. Se STATUS.
- [ ] Fysisk turtest av de tre rettingene.

## 0.13.7 – feltkontroll
- [ ] Prøv en lengre gåtur med automatisk stopp på. Ved uventet stopp, eksporter diagnoseloggen fra Innstillinger → Spor og noter tidspunktet. Undersøk stoppgrunn, målinger og tidsfrister.
