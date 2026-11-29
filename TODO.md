# POTA-kart – åpne oppgaver

Sist gjennomgått: 2026-11-29. **Kun aktive eller bevisst utsatte oppgaver** står her. Historiske avkrysninger og gamle CI-kjøringer finnes i [HISTORY.md](HISTORY.md).

## Develop: Vestfold og Telemark
- [ ] Fullfør godkjent hovedversjon 0.12.8 med grønne kontroller og bekreftet live publisering.

## Videre bruk av Oslofjorden-kyststiruter
- [ ] Ved annen, bredere eller kommersiell bruk: avklar rettigheter med Oslofjorden.com. Se PROJECT.md og `data/coastal/README.md`. Brukeren har lest vilkårene og godkjent ikke-kommersiell bruk 2026-10-11.

## Topografisk bakgrunnskart
- [ ] Brukertest Topografisk Norge på PC/mobil i develop 0.12.1, særlig lesbarhet med parkflater og kyststier.

## Automatisk punktvisning
Brukertest av automatisk punktvisning godkjent 2026-11-27.

## Kartfarger
- Fargevalg i 0.12.4 er brukertestet og godkjent 2026-11-27.
- [ ] Brukertest automatisk/faste overlappsfarger i develop 0.12.7 med justerbart fyll og korrigert lagvis blanding, inkludert blandede statuser, tre parker og NO-2542 / NO-0862.
- Brukeren opplevde oransje som for lik gul i 0.12.3 og bestilte fargevalg i stedet.

## Neste UI-trinn
- [ ] Brukertest oppstartsutsnitt rundt posisjon/Fredrikstad på https://apagg.github.io/pota-kart/test/develop/. Kontrollene er grønne.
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
- [ ] Bygg og test privat GPS-prototype i develop før kartintegrasjon: start/stopp, bakgrunnstjeneste, under 10 km/t, lokal lagring og GPX.
- [ ] Brukertest skjerm av, GPS-kvalitet og batteribruk på faktisk Android-telefon.
