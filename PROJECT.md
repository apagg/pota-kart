# POTA-kart – prosjektkunnskap

Sist gjennomgått: 2026-12-19. **GitHub er fasiten.** Se [STATUS.md](STATUS.md) for siste verifiserte tilstand, [TODO.md](TODO.md) for åpne oppgaver og [HISTORY.md](HISTORY.md) for tidligere arbeidsnotater.

## Start en ny arbeidsøkt
1. Følg `AGENTS.md`. Les `PROJECT.md`, `STATUS.md` og `TODO.md` fra `develop` på GitHub. Kontroller også stabil main og relevante filer før endring. GitHub er fasiten for begge grenene.
2. Diskuter forslag og avtal omfang før app- eller dataendringer. Les bare relevante filer; unngå store kodeutdrag i chatten.
3. Gjør alle nye app-/dataendringer og undersøkelser i `develop`. Jobb der til brukeren er fornøyd. Opprett ny versjon og slå sammen til main først etter uttrykkelig godkjenning; grønne tester kreves før ferdigmelding.
4. Dokumenter varige beslutninger i PROJECT, oppgaver i TODO, siste faktiske resultat i STATUS og historikk i HISTORY ved behov. Oppsummer kort i chatten.

## Formål og publisering
Mobilvennlig interaktivt POTA-kart for Norge og Sverige med verifiserte parkgrenser, punkter der geometri mangler, stier, overlapp og GPS.

- Repository: https://github.com/apagg/pota-kart
- Hovedkart: https://apagg.github.io/pota-kart/
- Hovedversjon: 0.12.8 på `main`, GitHub Pages fra main. Utviklingsgren: `develop`; separat testkart: https://apagg.github.io/pota-kart/test/develop/.
- Stabil hovedversjon: **0.12.8**; develop: **0.13.7 (publisert Android-testversjon)** (kontroller `README.md`, `index.html` og `app.js` ved ny versjon).
- `archive/v0.10.0` bevarer eldre kart. Separate forhåndsvisninger finnes under `test/` og er ikke hovedkartet.

## Varige brukerkrav
- Norge og Sverige støttes. Geometri er standard: verifiserte parkgeometrier vises når de er store nok på skjermen; små geometrier og parker uten geometri vises som punkt. Kartinnstillinger kan bytte til Bare punkter for alle parker; GPS følger fortsatt tilgjengelig geometri.
- Flervalg er på ved oppstart. Parkvalg skal ikke gi automatisk zoom; nytt klikk på valgt park åpner informasjon igjen.
- Musepekerinformasjon på geometri og punkt; overlapp skal vise alle berørte parker (også flere enn to), med mobilvalg ved overlappende trykk.
- Stier: **61 m total korridorbredde** (30,5 m på hver side). Blå som grunnfarge; stier og parker blir grønne når GPS-posisjonen er innenfor. Valg gjør ikke symbolene større; valgt parkpunkt kan markeres mørkere.
- GPS: av → på og følg; dra kartet → GPS fortsatt på, men følging pauses; trykk igjen → følg; trykk mens følging er aktiv → av.
- Mobil: kompakt parkboks, aktiveringstall og `pota.app`-lenke. Håndtaket åpner/lukker parkdetaljer og valgtlisten; egne «Legg til/Fjern» og «Vis detaljer/Vis mindre»-knapper er fjernet etter avtale 2026-10-11. Ingen separat GPS-informasjonsboks eller egen varselboks om manglende geometri.
- Bakgrunnskart: OpenStreetMap, Esri og satellitt; develop har også Topografisk Norge fra Kartverket.
- Lokal serverport i bruk skal gi tydelig feilmelding, ikke automatisk bytte port.
- **Kyststien Østfold, godkjent 2026-10-11:** Hovedkartet erstatter NO-2542 med Østfold/Hvaler fra Oslofjorden.com. 109 gangruter + 13 sykkelruter = 122 ruter, hvorav 31 Hvaler. Brukeren godkjente gangrutetesten og bestilte sykkelrutene 2026-10-11; ferger utelates. Gamle GIS-/Hvaler-segmenter blandes ikke inn. Andre stier og 61 m korridor bevares. Brukeren godkjente den utvidede testen og bestilte sammenslåing 2026-10-11. Bredere redesign er fortsatt utsatt.

## Arkitektur
Statisk webapp med Leaflet, Turf og polygon-clipping; ingen egen appserver. `app.js` styrer modulrekkefølgen.

| Område | Viktige filer |
| --- | --- |
| Grensesnitt og oppstart | `index.html`, `styles.css`, `app.js`, `pota-startup.js`, `desktop-ui.js`, `mobile-ui.js`, `mobile-ui.css`, `map-colors.js` |
| Kart og GPS | `map-setup.js`, `map-layers.js`, `gps-controller.js` |
| Parker og register | `norway-park-registry.js`, `sweden-park-registry.js`, `sweden-heritage-registry.js`, `pota-park-loader.js` |
| Parkvalg og informasjon | `park-selection-state.js`, `park-selection-controller.js`, `park-info-ui.js`, `park-diagnostics.js`, `pota-activation.js` |
| Geometri og overlapp | `geometry-atlas.js`, `geometry-topology.js`, `geometry-format-utils.js`, `geojson-utils.js`, `polygon-layer-utils.js`, `overlap-engine.js`, `overlap-worker.js` |
| Felles hjelpere og gjenværende integrasjon | `diagnostics.js`, `app-text-utils.js`, `app-core.js`, `pota-cache-bootstrap.js` |
| Data og bygging | `data/pota-NO.json`, `data/pota-SE.json`, `data/geometries/`, `data/kulturminner/`, `data/hvaler/`, `scripts/update-geometries.py`, `scripts/update-kulturminner.py` |

Full geometri lastes for relevante utsnitt ved høyere zoom. Overlapp beregnes med Web Worker. `app-core.js` inneholder fortsatt integrasjon og sti-/overlappslogikk; ikke refaktorer stidelen uten ny avtale.

## Datakilder og dataintegritet
- POTA-referanselister: lokale JSON-data med referanse, navn, posisjon, kildelenke og aktiveringstall.
- Sverige: Naturvårdsverket, blant annet verneområder og Natura 2000.
- Norge: Miljødirektoratets Naturbase, inkludert VV-/FS-/FK-identifikatorer.
- Kulturminner: Riksantikvaren og Geonorge WFS ved behov.
- Stier: Kartverkets Turrutebase/Fotrute og ekstern rutekilde for Kyststien Østfold (NO-2542). Brukerredigerte Hvaler-data har egen kilde og import; se STATUS/HISTORY for tidligere arbeid.

Usikre registerkoblinger skal forbli punkter. Bevar verifiserte kopier ved midlertidige kildefeil, delpolygoner og hull. GeoJSON-koordinater er lengdegrad/breddegrad; kontroller akser ved WFS/EPSG:4326. Ikke beskriv brukerredigerte stier som uendrede offisielle registerdata.

Automatiske arbeidsflyter ligger i `.github/workflows/`. `update-pota-data.yml` oppdaterer POTA-lister og kulturminner daglig; dette er ikke det samme som full regenerering av geometriatlaset. `geometry-preview.yml` validerer kart og nettleseroppførsel ved relevante kodeendringer. Fra 0.13.6 krever publisering av `test/develop` manuell kjøring med `publish_develop_preview` etter uttrykkelig godkjenning, siden forhåndsvisningen skrives til main.

## Ufravikelig kvalitetssikring ved kodeendringer
- Etter **hver kodeendring**: kontroller relevante GitHub Actions-kjøringer til endelig `completed` med `conclusion=success`. En `pending`, `queued`, `in_progress` eller `cancelled` kjøring er **ikke** godkjenning.
- Kontroller relevante geometri-/JavaScript-tester og nettlesertester for PC og mobil; GPS ved relevante endringer. Ved feil: undersøk, rett, commit og følg ny kjøring til endelig resultat.
- Ved nyere commit og kansellert kjøring: følg siste relevante erstatningskjøring. Ved infrastrukturblokkering: dokumenter begrensningen; ikke meld oppgaven ferdig.
- Før kodeoppgaven avsluttes: commit, oppdater PROJECT/TODO/STATUS ved behov, og kontroller også eventuelle nyere relevante CI-kjøringer. Ikke overlat kontrollen til brukeren.
- **Unntak avtalt 2026-10-08:** Ved rene dokumentasjonsendringer uten endring av kode, data eller workflows kreves ingen ny kodetest. Verifiser i stedet at dokumentene er lagret korrekt på GitHub.

## Historikk og regresjonsreferanser
Tidligere test-ID-er, refaktorering, Hvaler-analyse og feilrapporter ligger i [HISTORY.md](HISTORY.md). Kjente kontrollpunkter for senere arbeid omfatter Ramsvikslandet (SE-2071/SE-2073), Kosterhavet (SE-0016), Tofta (SE-0468), Marstrand (SE-0334), mobiloverlapp og ytelse. Tidligere rapporter er ikke automatisk dagens feilstatus.

## Avtalt PC-grensesnitt (2026-10-11)
- PC-grensesnittet er brukertestet og godkjent for `main` 2026-10-11. UI-testgren: `test/pc-ui`; separat testkopi under `test/pc-ui/`. Fremtidige appendringer følger samme test-/godkjenningsflyt.
- Fast venstre sidepanel, 350 px og full høyde; kartet fyller resten. Panelet kan skjules uten automatisk panorering eller zoom.
- Søk øverst. Kompakt parkinfo med referanse, navn, aktiveringer, pota.app og «Vis flere detaljer». Tom parkboks skjules.
- Valgte parker vises som liste med antall når minst én park er valgt; valg fra listen oppdaterer info uten å flytte kartet.
- Ingen PC-popup ved parkvalg; valg ved overlapp vises i sidepanelet. Mouseover beholdes.
- GPS og zoom øverst til høyre på kartet. Sammenleggbare kartinnstillinger (land, bakgrunnskart og flervalg), tegnforklaring og hjelp/teknisk informasjon. Søke-/GPS-feil er synlige selv med lukkede seksjoner.
- Teknisk valg-/overlappsdiagnostikk beregnes først når hjelpseksjonen åpnes på PC. Lukket seksjon skal ikke gjenta kostbare korridor-/arealberegninger ved parkvalg; selve kart-, GPS- og overlappsmotorene bevares.
- Mobiloppsett, parkdata, geometrier, GPS-beregninger, overlapp og hele stisystemet bevares. `desktop-ui.js` styrer kun PC-presentasjonen over 700 px.

## Avtalt mobiltrinn 1 (2026-10-11)
- Egen testgren `test/mobile-ui`; isolert testkart https://apagg.github.io/pota-kart/test/mobile-ui/. Kompakt parkboks med aktiveringer/pota.app og tydelig «Vis detaljer»/«Vis mindre». Utvidelsen viser områdenavn, parktype og tilgjengelig geometri; manglende geometri vises kun inne i utvidet parkboks.
- Generell bruksanvisning og datakilder samles under sammenleggbar hjelp i innstillinger.
- Valgte parker kan åpnes fra listen uten panorering/zoom eller ny lasting av valgt geometri. Gjeldende park markeres; fjerning og tømming har separate knapper.
- Første trinn endrer ikke GPS-/zoomplassering, park-/stidata, geometri-, GPS- eller overlappsfunksjoner. PC-oppsettet skal bevares. Testvisning og eventuell sammenslåing følger avtalt gjennomgang.

- Mobilens kartlag-knapp åpner kun karttypevalg (OpenStreetMap/Esri/satellitt). Innstillinger viser land, flervalg, tegnforklaring og hjelp. Avtalt 2026-10-11 etter brukerens tilbakemelding om to like menyer.

## Avtalt mobil-GPS (2026-10-11)
- Brukeren har bestilt GPS-delen på `test/mobile-ui`: GPS-knapp under zoom til høyre, minst 44 px zoomknapper og synlig tekst for GPS av, søking, følging og pauset følging.
- Knappen bruker eksisterende GPS-kontroller. Dra pauser følging, nytt trykk gjenopptar samme GPS-watch, og trykk under følging slår av. Ingen separat GPS-informasjonsboks.
- PC-oppsettet og GPS-/geometri-/overlappsberegningene bevares. Markering av valgte parker i mobilens overlappsliste er fortsatt utsatt.

## Avtalt samlet mobilfane (2026-10-11)
- Innstillinger flyttes til venstre under søk og karttype. Zoom og GPS blir til høyre.
- Bunnmenyen med Kart, Valgte parker og Innstillinger fjernes. Én opptrekksfane går ned til skjermkanten med safe-area-støtte.
- Lukket fane viser kompakt parkinfo. Utvidet fane viser parkdetaljer og valgtlisten sammen, inkludert antall, gjeldende park, separat fjerning og tømming.
- Karttype og Innstillinger åpner egne visninger i samme fane; lukk går tilbake til kompakt parkinfo. Valg fra listen åpner parkinfo uten panorering/zoom eller ny geometri.
- Endringen prøves på `test/mobile-ui` før eventuell godkjent sammenslåing. PC og kart-/GPS-/geometrilogikk bevares.

- Forenkling godkjent 2026-10-11: fjern begge handlingsknappene fra mobilens parkheader. Håndtaket brukes for å åpne/lukke fanen, kartvalg legger til parker, og fjerning/tømming gjøres i valgtlisten. PC-knappene beholdes.

## Oppstartsvisning (2026-10-11)
- PC-panelet, mobilfanen og mobilverktøyene ligger nå direkte i HTML-en. Den gamle flate infoboksen og rekonstruering med opprinnelige DOM-ankre er fjernet etter brukerens bestilling 2026-10-11.
- En tidlig CSS-regel holder interaktive flater skjult til hendelsene er koblet opp; den brukes ikke til å skjule en gammel reserveboks.
- Oppstartsfeil frigjør skjulingen og vises i et eget feilfelt, også hvis selve app.js ikke kan lastes. Kart-, GPS- og geometrioppførsel bevares.

## Direkte UI-struktur (2026-10-11)
- `index.html` eier PC-sidepanelet, mobilfanen, verktøyknappene, valgliste-/overlappsplasser og innstillingsseksjonene. UI-modulene kobler opp handlinger og oppdaterer informasjon.
- Unike søk-/land-/karttype-/flervalg-/tegnforklarings-/GPS-statusfelt flyttes bare mellom navngitte PC- og mobilplasser. Verdier og lyttere beholdes ved endret skjermbredde.
- PC-modulen flytter ikke innstillings-/hjelpseksjoner eller gjenoppretter den gamle panelrekkefølgen. GPS-knappen har én skjult hjemmeplass på mobil og en Leaflet-kontroll på PC.
- Gammelt flytende panel og gammel mobil reserveboks er fjernet fra CSS. Godkjent utseende og kart-/GPS-/geometrilogikk skal bevares.

## Avtalt parkutseende (2026-10-11)
- Vanlige parkpolygoner har 25 % fyll og 2 px kant, og valgte parkpolygoner har 40 % fyll og 3,5 px kant. Kantens synlighet er fortsatt 90 % i atlaslaget.
- Overlapp beholder 48 % lilla fyll / 25 % grønt fyll og 1 px kant. Stier, stikorridorer og punktmarkører beholder egne innstillinger. GPS-fargene beholdes.
- Brukeren har testet og godkjent parkutseendet og hele mobil-/PC-grensesnittet, og uttrykkelig godkjent sammenslåing til `main` 2026-10-11.

## Godkjent sammenslåing (2026-10-11)
- Mobil-/PC-grensesnitt, samlet mobilfane, GPS-presentasjon, direkte UI-struktur og parkfyll 25 % / 40 % er brukertestet og godkjent for `main` via PR #4.
- Hovedkartet bruker nå denne løsningen. Tidligere trinnbeskrivelser over dokumenterer avtalene; testkopiene er bare øyeblikksbilder. Nye appendringer avtales og testes separat.

## Aktiveringsmarkering (2026-10-11)
- Brukeren ønsker gule parker når minst ett kallesignal i Innstillinger har en godkjent aktivering der. Flere hovedkallesignaler skal kunne legges inn. LB6BK er hovedkallesignal; POTA-profilen inkluderer SM/LB6BK som alternativt kallesignal.
- Manuell CSV-import er avvist fordi aktiveringslisten oppdateres ofte. Automatisk oppdatering er nødvendig. Brukeren har bestilt implementering på egen testgren.
- Offentlig `/profile/{callsign}` gir `other_callsigns`, statistikk og nylig aktivitet. Test med W3AAX (492 aktiveringer) returnerte bare 25 aktiveringsrader, også med `?count=all`. Ikke behandle dette som komplett historikk.
- `/user/stats/activator/park` returnerte HTTP 403 / «Not authorized» uten innlogging. POTA-nettstedet bruker Cognito, men ingen dokumentert tredjepartsinnlogging er funnet; ikke lov en ferdig «Logg inn med POTA»-integrasjon.
- Offentlig `/park/activations/{reference}?count=all` returnerer parkhistorikk med `activeCallsign`, `qso_date` og `totalQSOs`, og CORS `Access-Control-Allow-Origin: *`. Testet med NO-3198 og SE-0016; LB6BK finnes i begge. POTA-nettstedet bruker samme endepunkt for parkhistorikk.
- Implementert og brukertestet på `test/activated-parks`, deretter slått sammen til `main` via PR #5: offentlig profil som rask start, deretter automatisk parkhistorikk for valgte parker og opptil 40 nærliggende parker ved zoomnivå 10 eller høyere. Ett oppslag om gangen, lokal cache og oppfriskning etter 15 minutter. Nettverksfeil beholder tidligere bekreftet status og vises i Innstillinger. Dette gir gradvis historikksjekk; komplett global liste i ett kall er ikke funnet.
- Innstillinger støtter opptil 10 hovedkallesignaler. Profilens alternative kallesignaler tas med automatisk. Minst 10 QSO kreves for gulmarkering. GPS-grønn har prioritet; overlapp og parkfyll/kanttykkelser bevares.
- Testkart: https://apagg.github.io/pota-kart/test/activated-parks/. Kodecommit `3085d6fc346c6aaa5c63e11ff3b7e6a02600998c`, Verify UI Preview `38168302079` og Pages `38168457409` fullførte med success. Live nettleserkontroll bekreftet 9 aktiverte parker for LB6BK og gul NO-3198 med «Aktivert av LB6BK». Dette var første testpublisering. Senere punktfarger, GPS-radius og punktfyll er også brukertestet; sammenslåingen er godkjent 2026-10-11.

## Punktfarger og GPS-radius (avtalt 2026-10-11)
- Brukeren har godkjent aktiveringsvisningen visuelt og bestilt samme blå/gule/grønne farger på punktmarkører. Vanlige punkter er blå, aktiverte gule, og GPS-markering grønne. Valgte punkter får mørkere blå/gul nyanse med samme radius på skjermen.
- Parker uten geometri regnes som innenfor for GPS ved avstand på høyst 100 m fra POTA-referansepunktet. Dette gjelder GPS-status/farge; parker med geometri bruker fortsatt sine faktiske grenser. Ingen parkgrense eller stikorridor utvides.
- Verifisert kode `7e08ec983478efb5d4a3a67e0e2708a2908c70d7`; Verify POTA map `38169748717` fullførte med success. Testene dekker faktisk grønn/blå markør ved 99/101 m, gulmarkering, mørkere valgte punkter med uendret størrelse, grønn prioritet og bevarte geometri-/GPS-/mobilregler.

## Punktfyll (avtalt 2026-10-11)
- Brukeren har visuelt godkjent blå/gule/grønne punkter og 100 m GPS-radius. For bedre skille fra parkgeometrien er 90 % fyll godkjent for vanlige punktmarkører og 100 % for valgte punktmarkører. Farger og punktstørrelse beholdes; parkflatene beholder 25 % / 40 % fyll.

## Fullført aktiveringsvisning (2026-10-11)
- Brukeren har godkjent funksjonen, punktfargene, 100 m GPS-radius og punktfyll 90 % / 100 %, og bestilt fullføring. PR #5 er slått sammen med `main`; hovedkartet bruker løsningen.
- Merge `ed4a14c068e24f40de096a541049a4ceea143e95`, Verify POTA map `38171388125`, PR-kontroll `38171232542` og Pages `38171387679` er verifisert med success. Live hovedkart bekreftet nye innstillinger og punktfyll. Testkopien er et øyeblikksbilde; nye app-/dataendringer avtales separat.

## Undersøkt kilde: Oslofjorden.com kyststikart (2026-10-11)
- Brukeren har bestilt en ny undersøkelse av https://www.oslofjorden.com/kyststi/kart_kyststier_oslofjorden.html som kilde til kyststier. Dette er ikke bestilling om å erstatte eksisterende sti-/Hvaler-data eller om samlet redesign.
- HTML setter `karttype="kyststi_plain"`. `/includes/oslofjorden_mapo_v3.js` bruker OpenLayers, OpenStreetMap og KML `https://www.oslofjorden.com/geodata/turer_oslofjorden_plain82.kml`.
- KML hentet og XML-parset: 608 Placemark/LineString, 2 895 870 bytes, SHA-256 `cdfb490ce5a4b9b79de9d92b2d5402ccef9a8d9531c247ed80a69cce849775c6`. HTTP Last-Modified 2026-05-26 21:53 UTC. Navn, beskrivelser, rutelenker, koordinater, mappehierarki og stiler finnes.
- Mappen `turer_oestfold` har 125 rutelinjer / 13 763 koordinater; `Turer Hvaler kommune` har 31 / 1 555 koordinater. Hvaler inkluderer Vesterøy, Asmaløy, Spjærøy, Kirkøy og Søndre Sandøy. `sverige` har 33 linjer. Materialet er ikke dokumentert som alle norske kyststier; inkluderer andre turer, sykkelalternativer, ferger, svenskekysten, Oslofjorden og sørkysten.
- Alternativ `turer_oslofjorden_waypoints82.kml` har de samme 608 rutelinjene og 1 809 interessepunkter. Oversiktskartet bruker plain-filen, ikke waypoint-filen.
- Kartforklaringen https://www.oslofjorden.com/kyststi/forklaring_turkart.html skiller blå merkede/godkjente stier, grønne sykkelalternativer, turkise turmuligheter og mørkerøde ferger. Ikke alle ruter er klassifisert konsekvent ifølge nettstedet. Blått inkluderer også andre godkjente turveier; ikke filtrer kyststier utelukkende etter farge eller navn.
- Rettigheter: https://www.oslofjorden.com/om_oss.html sier materiale kun kan benyttes privat og kommersiell utnyttelse krever skriftlig avtale. Ingen åpen gjenbrukslisens er funnet. Avklar offentlig viderepublisering av rutekoordinater med eieren før eventuell import til offentlig GitHub/Pages.
- Teknisk anbefaling ved avklart bruk: bygg et lokalt GeoJSON-datasett i oppdateringsjobben, behold navn, rute-/områdemetadata, kildelenker, kategorier og dataversjon. HEAD med Origin ga ikke Access-Control-Allow-Origin; direkte nettleserhenting bør ikke være løsningen. POTA-kobling og 61 m korridor kan bruke dagens modell etter separat kvalitetssjekk.
- Dagens runtime har allerede KML-parser, men den beholder bare linje/navn og bruker nærhet/navnescore. Den er ikke tilstrekkelig til trygg, samlet import av denne blandede filen. NO-2542 bruker fortsatt eksisterende GIS-kilde med lokalt Hvaler-erstatningslag; dette er ikke endret.
- Undersøkelsen endret ingen appkode eller rutefil. Den senere bestilte Østfold/Hvaler-kildetesten og valgte erstatningsregler er dokumentert nedenfor; POTA-avgrensning og eventuell utvidet bruk må fortsatt vurderes.

## Oslofjorden-kildesnapshot i hovedkartet og varig rettighetsnotat
Brukeren bestilte en separat test med ny kilde 2026-10-11 og oppgir privat bruk. Etter informasjon om at GitHub Pages er offentlig tilgjengelig, valgte brukeren vanlig testlenke. Dette er ikke en tillatelse fra kildeeieren. Kildens vilkår oppgir privat bruk og skriftlig avtale ved kommersiell utnyttelse; ingen åpen gjenbrukslisens er funnet. **Ved annen, bredere eller kommersiell bruk må rettighetene avklares med Oslofjorden.com.** Notatet følger datasettet i [kildens bruksvilkårsnotat](https://github.com/apagg/pota-kart/blob/main/data/coastal/README.md) og metadata. Testlenke: https://apagg.github.io/pota-kart/test/oslofjorden-coast/. Brukeren har lest vilkårene, oppgir at ikke-kommersiell bruk er akseptabel for ham og bestilte sammenslåing til hovedkartet 2026-10-11. Dette er brukerens vurdering, ikke en ny lisens fra kildeeieren. Det varige notatet om annen/bredere/kommersiell bruk beholdes.

### Fullført sammenslåing av kyststikilden
[PR #6](https://github.com/apagg/pota-kart/pull/6) er slått sammen med merge `7ef44ec4a540c976e66bb9b86e03c3f6c7fc9bd2`. Main-kontroll `38175857227` og Pages `38175857211` fullførte med success. Live hovedkart laster cacheversjon 3 og nøyaktig den verifiserte 122-rutersfilen. `data/coastal/oslofjorden-ostfold-test.geojson` er produksjonssnapshotet (historisk filnavn beholdt), importert av `scripts/import-oslofjorden-coast.py`. Runtime erstatter NO-2542 i både oversikt, full geometri og bbox; eksisterende GIS-/Hvaler-kilder blandes ikke inn. Generell geometriregenerering bytter ikke automatisk dette manuelt kontrollerte KML-snapshotet. Andre stier og bredere redesign er fortsatt utsatt.

## GPS- og kompassretning (2026-10-12)
- Brukeren bestilte pil på GPS-prikken direkte i main, deretter kompassretning også ved stillstand. Tillatelsen til direkte main-arbeid gjelder denne GPS-utvidelsen, ikke andre endringer.
- Kompass har prioritet når telefonen gir gyldig nordreferert orientering. iPhone bruker `webkitCompassHeading`; Android bruker absolutt DeviceOrientation med W3Cs Z-X-Y rotasjonsmatrise. Relativ alpha brukes aldri som kompass. Skjermens orientering tas med; nær vertikal skjerm brukes fremoverretning fremfor en vertikal toppkant.
- GPS-bevegelsesretning er reserve hvis kompass ikke støttes, tillatelse avslås eller data er ugyldige. GPS-reserven skjules ved rapportert fart 0 eller ukjent retning. Kompass kan vises ved stillstand. Ingen retning blir vanlig GPS-prikk.
- Sensorforespørselen gjøres synkront fra GPS-knappens brukertrykk; der nettleseren krever `requestPermission`, bes det om absolutt orientering. Ingen forespørsel ved sidelasting. Sensorfeil blokkerer ikke GPS.
- Sensorlyttere fjernes ved GPS av; gamle tillatelsessvar kan ikke aktivere en avsluttet økt. Bakgrunnsvisning nullstiller kompassprøven. Relativ orientering erstatter ikke en kjent absolutt prøve. Skjermrotasjon og sensoroppdateringer roterer bare pilelementet, uten pan/zoom, ny geolokasjonswatch eller park-/overlappsberegning.
- GPS-prikkens 24 px med kant, nøyaktighetssirkel, følging, pausing og parkregler er bevart. Testene bruker simulerte Safari-/Android-sensordata; faktisk telefonkalibrering og sensortillatelse må prøves på brukerens mobil.
- W3C-grunnlag: https://www.w3.org/TR/orientation-event/. Første GPS-pil uten kompass ble verifisert i kode `9fe9f1cf46999622f0925beea9d23fb6725ef242`, Verify `38251517480` og Pages `38251517203`.

- Kompassimplementering `0ec419624807e8bc60b9593a3d032818511cd971`, Verify POTA map `38253810271` = completed/success. Simulatorer tester iPhone-/Android-data, skjerm-/telefonvinkel, stillstand, GPS-reserve, tillatelse og opprydding. PC-/mobilbilder er kontrollert. Pages `38254637963` = completed/success; live hovedkart bruker gps-compass-1. Publiseringsstatus står i STATUS.md.

## Versjon 0.12.0 (godkjent 2026-10-13)
Brukeren godkjente 0.12.0 som ny versjon etter UI, aktiveringsmarkering, Oslofjorden-kildesnapshot og GPS/kompass. Nummeret vises i sidetittel, PC-header og mobilheader. Bootstrap og dokumentasjon følger samme versjon; README har et kort versjonsnotat. Dette er et versjonsløft av godkjente funksjoner, uten nye kart-/sensor-/geometriregler. Tidligere testkopier er egne øyeblikksbilder.

Versjon 0.12.0 er publisert og verifisert: kode `d8ef89bd7a546eeef029d17e553e1600b7950a58`, Verify POTA map `38361099823` og Pages `38361099225` = completed/success. Live kontroll bekrefter 0.12.0 i sidetittel og PC-/mobilheader, samt 012-release-bootstrap.

## Fast develop-arbeidsflyt (avtalt 2026-10-13)
- Brukeren ønsker at 0.12.0 er hovedversjonen, og at alt videre funksjons-/dataarbeid skjer i develop til han er fornøyd og godkjenner en ny versjon. Tidligere direkte-main-tillatelser for GPS/kompass er historiske og gjelder ikke som generell fullmakt for nye endringer.
- `archive/v0.12.0` peker på `e2e2472dae4979ee3b62b2f9eab50009c0e60dff` som fast tilbakeføringspunkt. Main beholder stabil appkode og versjon under utviklingen. Vanlige planlagte POTA-dataoppdateringer er fortsatt drift, ikke nye funksjonsutgivelser.
- Verify POTA map kjører på develop. Først etter grønne tester kopieres utviklingsappen til `test/develop/` på main, og Pages publiserer testmappen. Dette er forhåndsvisning; hovedappens filer erstattes ikke. Publisert develop bruker commit-ID i lokale asset-URL-er for å unngå gamle testressurser i nettlesercache.
- Utviklingskartet merkes i sidetittelen. Det begynner med 0.12.0-funksjonene; nytt versjonsnummer velges først ved avtalt utgivelse. Tidligere testgrener/kopier er historiske og er ikke ny arbeidsgren.
- Dokumentasjon om pågående utvikling oppdateres i develop. Main-dokumentasjon oppdateres ved avtalt utgivelse eller nødvendig drifts-/arbeidsflytoppdatering. Integrer siste main før utgivelse slik at data-/testpubliseringer bevares.
- Vestfold/Telemark er foreløpig en kildeundersøkelse bestilt etter oppsettet, ikke en bestilling om å importere nye ruter eller omarbeide hele stisystemet.

Develop er etablert fra oppsett `74573aa3018b1494e75fab1e8f52fe1034652ac1`; første appkontroll `809ed67f3766a8b9c852620bf72d3e855d8b847c`, Verify `38369752436` og Pages `38369999678` fullførte med success. Main-infrastrukturkontroll `38369531888` består. Live hovedapp er fortsatt stabil 0.12.0; testkart: https://apagg.github.io/pota-kart/test/develop/.

## Undersøkelse: Kyststiene i Vestfold og Kyststien i Telemark (2026-10-13)
**Konklusjon ved undersøkelsen:** Samme tekniske løsning som Østfold er mulig. Brukeren bestilte senere samme dag import inkludert sykkelruter; se den implementerte develop-testimporten nedenfor.

| Område | POTA | KML-mappe | Blå gangruter | Turkise turforslag | Sykkel | Utelates | Kandidater |
| --- | --- | --- | ---: | ---: | ---: | --- | ---: |
| Vestfold | NO-2590 | turer_vestfold | 108 | 79 | 10 | 2 ferger | 197 |
| Telemark | NO-2641 | turer_telemark | 19 | 4 | 3 | 1 ferge + 1 rute merket Stengt | 26 |

- Kartets JavaScript peker fortsatt på https://www.oslofjorden.com/geodata/turer_oslofjorden_plain82.kml. Hentet på nytt 2026-10-13; SHA256 `cdfb490ce5a4b9b79de9d92b2d5402ccef9a8d9531c247ed80a69cce849775c6`, samme filinnhold som Østfold-snapshotet. 199 Vestfold-linjer / 14 750 koordinater og 28 Telemark-linjer / 3 165 koordinater. Alle kontrollerte linjer har minst to gyldige, finite lon/lat-koordinater.
- Vestfold har foldere for Stokke, Tønsberg, Horten, Svelvik, Sande, Sandefjord, Re, Holmestrand (kildens stavemåte holmesrand), Larvik og Færder. Dette er historisk organisering, ikke en automatisk godkjent POTA-avgrensning. Særlig Svelvik-ruten og turforslag uten tydelig kyststi må vurderes mot parkens egen kilde.
- Telemark har Kragerø (8 kandidater), Bamble (10 kandidater etter Stengt utelates) og Porsgrunn (8 kandidater). POTA-notatet sier tre deler; dette er forenelig med kommunegruppene, men dokumenterer ikke alene nøyaktig POTA-avgrensning. Red Stengt har 19 koordinater; ingen eksakt like koordinater ble funnet i de andre Telemark-linjene, men geografisk overlapp/omkjøring er ikke fullstendig verifisert.
- POTA-listen i repositoryet: NO-2590 peker til https://www.visitvestfold.com/no/artikler/KyststieneiVestfold og ber om kontroll av nøyaktige steder; NO-2641 peker til https://www.oslofjorden.com/kyststi/kyststi_telemark.html. Begge mangler lagret verifisert atlasgeometri (No verified source ID), så de vises i dag som punkter.
- Andre primærkilder: https://www.oslofjorden.com/kyststi/kyststi_vestfold.html; https://www.oslofjorden.com/kyststi/forklaring_turkart.html; https://www.telemarkfylke.no/no/meny/tjenester/idrett-friluftsliv/pa-tur-i-vestfold-og-telemark/kyststi/. Forklaringen sier blått også omfatter andre merkede turer, grønt også rene sykkelturer og turkis turforslag. Kommune-/fylkestekster erstatter ikke POTA-avgrensning.
- Anbefalt utvikling etter avtale: generaliser Oslofjorden-importen til navngitt kildemappe og POTA-ref, med separate snapshots/metadata per ref. Bruk samme gang-/tur-/sykkelfilter som Østfold, med ferger og røde/stengte ruter utelatt. Bevar Østfolds 122 ruter uendret.
- Runtime må generaliseres fra NO-2542 til et oppslag per POTA-ref. Registrer nye records, oversiktsgeometri og bbox før atlaset blir klart, siden NO-2590/NO-2641 mangler index/shard i dag. Det eksisterende kyststinavn-oppslaget støtter allerede kyststinavn, og korridor-/GPS-/overlappsmotoren bruker 61 m. Verifiser at punktmarkørene forsvinner når geometri finnes, og at 100 m punktregelen ikke brukes på de nye stiene.
- Bevar blå/gul/grønn stil, GPS/kompass, 61 m korridor og overlapp. Test zoom ut/inn, gjentatte parkvalg, aktiveringsfarger, faktisk GPS-grense og PC/mobil før testpublisering. Arbeid bare i develop; neste hovedversjon krever brukerens godkjenning.
- Bruksvilkårsnotatet for Oslofjorden-data følger også eventuell ny import. Brukeren har allerede vurdert ikke-kommersiell bruk; annen/bredere/kommersiell bruk må avklares med kildeeieren som tidligere dokumentert.

## Bestilt testimport Vestfold/Telemark (2026-10-13)
Brukeren godkjente import av rutene inkludert sykkelruter i develop.
NO-2590: 197 segmenter (10 sykkel), NO-2641: 26 (3 sykkel).
Hele kildefolderen beholdes, inkludert historisk Vestfold-gruppering/Svelvik;
ferger, stengte og ukjente kategorier inngår ikke i POTA-geometrien.
Avgrensningen er kildens, og turforslag er ikke individuelt POTA-verifisert.
Runtime velger snapshot og memoiserer per referanse; atlaset setter eksakt
linjeoversikt/bbox før oppstart, også for tidligere punktparker. Alle bruker
61 m korridor og eksisterende GPS-/overlapps-/aktiveringsfarger. Østfold bevares.
Ny versjon/main-sammenslåing avventer brukertest og uttrykkelig godkjenning.

## Visning som punkter eller geometri (bestilt 2026-10-13)
Kartinnstillinger har ett delt visningsvalg på PC/mobil: Geometri (standard)
eller Bare punkter. Valget lagres lokalt som `pota-park-display` og overlever
ny innlasting og bytte av skjermbredde. Punktmodus viser katalogmarkører for
alle parker i valgt land og skjuler atlas, valgte geometrier og overlappsflater.
Parkvalg, informasjon, flervalg og blå/gul/grønn markering beholdes. Kartklikk
skal ikke treffe skjult geometri. Geometri/data beholdes uavhengig av visningen;
GPS følger fortsatt ekte grenser eller 61 m stikorridor, og bruker 100 m bare
for parker uten geometri. Bare develop er endret; main/ny versjon avventer avtale.
Brukeren godkjente Vestfold-/Telemark-rutene visuelt med «ser bra ut» før dette.

## Oppstartsutsnitt (bestilt 2026-10-13)
Kartet starter med et utsnitt rundt brukerens tilgjengelige posisjon, omtrent
30 km radius (60 km diameter tilpasset kartets bredde/høyde). Fredrikstad
(59.2181, 10.9298) vises umiddelbart som reserve. Ett getCurrentPosition-oppslag
etter responsivt UI er klart bruker timeout 8 s og maks 60 s gammel posisjon;
manglende støtte, avslag, feil, ugyldig posisjon eller uteblitt svar beholder
Fredrikstad. Egen grense 10 s ignorerer svært sene svar. Oppstart aktiverer ikke
GPS-watch, kompass eller følging. Kartbruk/parkvalg før svaret hindrer sen
automatisk sentrering. GPS-knappen beholder avtalt av/på/følg-funksjon.
Bare develop er endret; ingen ny versjon eller main-sammenslåing er bestilt.
Brukeren godkjente visningsvalget Geometri/Bare punkter med «Bra» før dette.

## Topografisk Norge og versjonering (2026-11-14)
Brukeren bestilte Kartverkets Topo som ekstra bakgrunnskart i develop. WMTS: https://cache.kartverket.no/v1/wmts/1.0.0/topo/default/webmercator/{matrix}/{y}/{x}.png. Matrix-ID 00–18, 256 px, EPSG:3857; overzoom til 19. Ingen API-nøkkel. Krediteres © Kartverket med lenke. Nettbasert visning følger https://kartverket.no/api-og-data/vilkar-for-bruk; ingen offline-nedlasting innføres. Dagens standard og øvrige kartvalg beholdes.
Brukeren ber om å øke siste versjonstall ved publisering: denne develop-publiseringen er 0.12.1. Main forblir 0.12.0; sammenslåing krever fortsatt uttrykkelig godkjenning.

## Automatisk punktvisning ved utzooming (2026-11-27)
Brukeren godkjente at små geometrier vises som parkpunkt i develop 0.12.2.
Største bredde/høyde av hele parkens offisielle bbox projisert til skjermpiksler
brukes: under 20 px blir punkt, over 24 px blir geometri igjen. Mellomgrensen
beholder forrige tilstand. Utstrekningen er stabil ved panorering og ved bytte
mellom detalj-/oversiktsgeometri; hele kyststiruten teller, ikke linjetykkelsen.
Valgte parker følger samme visning, og katalogpunktet gjenbrukes med eksisterende
klikk, info og blå/gul/grønn status. Ingen automatisk zoom ved punktvalg.
Bare punkter beholdes. Landfilter, GPS med faktiske grenser/61 m korridor og
100 m bare ved manglende geometri beholdes. Overlapp beregnes fortsatt fra
geometrien; flater som involverer parker vist som punkt skjules, men resultatene
beholdes. Skjult geometri deltar ikke i kartklikk eller hovervalg.
Siste versjonstall økes ved testpublisering. Main beholder 0.12.0.

## Oransje for null aktiveringer (2026-11-27)
Brukeren godkjente oransje for parker med 0 registrerte POTA-aktiveringer.
Fargeprioritet: grønn GPS → gul egne kallesignaler → oransje bekreftet 0 → blå
øvrige/ukjente. Normal oransje #f97316, valgt #c2410c. Lilla beholdes for overlapp.
POTA-listenes validerte aktiveringstall gir startvisning; fersk parkstatistikk
ved åpning overstyrer katalogtallet og maler om punkter/atlas/valgt geometri.
Null, manglende, tomme, boolske, negative og ugyldige tall er ikke 0. Feilede oppslag
beholder siste bekreftede tall; feil skaper aldri et nullresultat. Ingen full
historikkskanning eller nye masseoppslag. Eksisterende 5 min statistikkcache og
60 s feilcache beholdes. Fargene gjelder også adaptive punkter og stisymboler.
Develop publiseres som 0.12.3; main forblir 0.12.0 til uttrykkelig godkjenning.
Brukeren godkjente automatisk punktvisning i 0.12.2 med «Det ble meget bra».

## Valgbare kartfarger (2026-11-27)
Brukeren syntes oransje var for lik gul og godkjente «Kartfarger» i Innstillinger:
vanlig/ukjent, 0 aktiveringer, egne aktiveringer, innenfor med GPS og overlapp.
Én delt kontroll på PC/mobil, øyeblikkelig oppdatering av punkter/stier/geometri
og tegnforklaring, nettleserlagring `pota-map-colors-v1` med validerte #RRGGBB og
«Tilbakestill standardfarger». Dagens farger er standard; valgt park får mørkere
nyanse, GPS-fargen beholdes lik ved valg. Overlappens kant får mørkere nyanse.
Prioritet og opasitet, geometri, GPS-grenser, 61 m korridor, aktiveringstall og
20/24 px punktvisning er uendret. Fargeendring maler om eksisterende lag uten
nye geometri-/overlappsberegninger. Brukstekster beskriver status, ikke fast
fargenavn. Develop publiseres som 0.12.4; main forblir stabil 0.12.0.

## Fargeblanding i overlapp (2026-11-27)
Brukeren godkjente Automatisk blanding (standard) / Fast farge under Kartfarger.
Automatisk visning blander statusfargene med lik RGB-vekt per unik park, mørkner
40 prosent og bruker mørkere kant / 50 prosent fyll (økt etter brukertest av 0.12.5). Samme farge gir mørkere
nyanse; ved GPS-innenfor alle brukes den valgte GPS-fargen som grunnlag.
Vanlig parkvalg endrer ikke selve blandingsgrunnlaget. Ferske globale tall,
egen aktivering, GPS og palettendringer maler om eksisterende overlappsflater.
Workerens synlige parvise snitt deles i disjunkte visningsområder med alle berørte
referanser, slik at tre-/flerveis overlapp også får riktig blanding. Parker som vises som punkt inngår ikke i fargeoppdelingen; deres parvise
snitt beholdes skjult som før. Parvise geometrier beholdes i cache; siste oppdeling gjenbrukes. Andre parker klippes
først til det aktuelle snittets utsnitt. Ved numeriske feil prøves avrunding
av kun visningsområder (8, deretter 6 desimaler); kilde-/GPS-geometri røres ikke. Geometriske parkgrenser,
hull, GPS-/61 m-regler og 20/24 px punktvisning bevares.
Modus lagres i samme validerte nettleserpreferanse som fargene. Gamle innstillinger
bevarer fargene og får automatisk blanding. Tilbakestilling velger standardfarger
og automatisk blanding. Fastfargens felt er deaktivert i automatisk modus;
tegnforklaringen viser en fargeblanding. Develop 0.12.6, main fortsatt 0.12.0.
Brukeren godkjente fargevalg i 0.12.4 med «det fungerte bra».


## Fyllgrad og lagvis blanding (2026-11-27)
Brukeren godkjente tre kontroller under Kartfarger: parkflater (25 %), valgte parker (40 %) og overlapp (50 %), 0–100 %, med prosentvisning, direkte ommaling og nettleserlagring/tilbakestilling. Det ene overlappsnivået gjelder begge fargemoduser. Kyststiens korridor følger park-/valgtfyll. Underliggende park-/korridorfyll klippes bort i synlige overlappssoner; kantstreker og senterlinjer beholdes. Valgt geometri tegner fyll én gang. Canvas-klipping er kun visuell; kildegeometri, hull, GPS, 61 m korridor og treffområder endres ikke. Kontrollområde NO-2542 / NO-0862. Main er fortsatt 0.12.0.


## Godkjent hovedversjon og Android-prototype (2026-11-29)
Brukeren godkjente nåværende develop til main med nytt nummer, 0.12.8. Grønn fullkontroll kreves før sammenslåing og etterpå. Siste POTA-/kulturminnedata og publiserte testkopier fra main bevares. Deretter er en privat Android-prototype godkjent i develop for bakgrunns-GPS og batteritest før hele kartet integreres. Native posisjonstjeneste skal lagre spor lokalt, kun under 10 km/t, med brudd ved pauser/høy fart og GPX-eksport. Telefonens reelle bakgrunns-/batteritest krever brukertest. Android-arbeidet skal ikke følge med denne webutgivelsen.


Hovedversjon 0.12.8 ble publisert 2026-11-29 etter uttrykkelig godkjenning, PR #7 og grønne develop-/PR-/main-kontroller. Verifikasjon og løpende Android-arbeid dokumenteres i STATUS/TODO.


## Android-prototype 0.1.0 – develop (2026-11-29)
Separat native prøveapp i `android-prototype/`, Android 8.0+, uten nettverkstillatelse eller server. Brukeren starter en foreground location service fra synlig aktivitet. GPS følger fortsatt fart under fartspauser; opptaket lagrer kun under 10 km/t, og bryter segmenter ved pauser/GPS-avbrudd. Nøyaktighetsfilter maks 25 m, alder maks 15 s, opphold over 30 s og minst 3 m mellom lagrede punkter. Spor lagres som CSV i appens private lagringsområde; GPX eksporteres gjennom Androids filvelger. Valgte spor vises uten bakgrunnskart og kan slettes etter bekreftelse. Kartintegrasjon kommer etter GPS-/batteritest. Appen starter ikke automatisk etter tvangsstopp/telefonstart. Prototypens debug-signatur kan endres ved nytt bygg, så eksporter spor før eventuell avinstallering. Bygg og tester går i egen Android-workflow; hovedkartet påvirkes ikke.


## POTA Kart 0.13.0 – Android-kart godkjent 2026-11-29
Brukeren godkjente dagens POTA-kart, søk/innstillinger, tegning av pågående/lagrede spor og Kart/Spor-knapper i Android. Bakgrunnsopptak/GPX og GPS-filtrene bevares. Det skal ikke være egen Android-nummerering: 0.13.0 er første Android-utgave med kart, og VERSION er felles versjonskilde. Native versionName/versionCode avledes fra denne; pakken kontrollerer webversjonen. Historisk GPS-prototype 0.1.0 beholdes kun som testreferanse.

Kartkode, parkdata og SHA256-verifiserte, versjonslåste webbiblioteker pakkes lokalt og lastes fra WebViewAssetLoader med HTTPS-opprinnelse. Bakgrunnskart/ferske POTA-oppslag bruker nett; offline bakgrunnskart inngår ikke. Ingen JavaScript-til-Android-grensesnitt eksponeres. Native spor sendes bare til den lokale kartsiden. IO for kartspor går utenfor UI-tråden, og store spor forenkles kun visuelt. GPS-tjenesten og GPX-originalene er uavhengige av WebView.

Ny applicationId no.apagg.potakart installeres ved siden av GPS-prototypen, slik at gamle prototyperegistreringer beholdes i den gamle appen. Ingen automatisk overføring er bestilt. Main-webkartet forblir 0.12.8; nye app-/dataendringer og tester gjøres i develop. Main-cachedata ble synkronisert før pakking. Privat test-APK er debug-signert; permanent oppdateringssignering er en egen videre oppgave.


## Android 0.13.1 – enklere spor, godkjent 2026-11-30
Kartet er eneste hovedvisning. Native Kart/Spor-knapper, separat sporskjerm, geometri-forhåndsvisning og manuell Start/Stopp fjernes. Innstillinger → Spor viser status, lagrede spor, GPX-eksport og sletting. Siste spor med lagrede punkter vises alltid i rødt; avkryssede eldre spor vises i tillegg i lilla. Valgene lagres lokalt. Et tomt nytt opptak erstatter ikke forrige synlige spor. Etter sletting av siste spor blir neste ikke-tomme spor siste spor.

Kartets GPS på starter native bakgrunnsopptak; GPS av avslutter og beholder punktene. Pauset kartfølging er fortsatt GPS på. Varslets «Slå av GPS» avslutter også kartets GPS når kartet vises igjen. Livssyklus, skjerm av og WebView-/aktivitetsgjenskaping stopper ikke opptaket. Tvangsstopp/prosessdrap/telefonstart starter fortsatt ikke opptak automatisk. Punkter lagres opptil og med 10 km/t, pauses over grensen og gjenopptas i nytt segment. Eksisterende kvalitetsfiltre beholdes.

WebView-kommunikasjon bruker AndroidX WebMessageListener, begrenset til appens lokale HTTPS-opprinnelse og hovedramme, med liten kommandoliste og validerte spor-ID-er. Den erstatter 0.13.0-beskrivelsen om ingen web→native-kommunikasjon. Ingen generell filtilgang eller addJavascriptInterface. Android/web deler 0.13.1; stabil main forblir 0.12.8. Debug-signering og behovet for fysisk GPS-/batteritest er fortsatt beskrevet i Android README/TODO.


## Android 0.13.2 – bekreft gange etter kjøring (godkjent 2026-11-30)
Brukertest viste at sporet startet ved bilstopp i kryss. Etter fart over 10 km/t skal lav fart og faktisk bevegelse bekreftes i minst 90 sekunder før lagring gjenopptas. Kandidatpunkter holdes i minnet; hele den bekreftede gåperioden tas med i nytt segment. Ny høy fart forkaster kandidatene. Vanlig oppstart til fots er umiddelbar. Siste spor og valgte eldre spor vises fortsatt som før.

Bevegelsesfilteret krever minst 50 m samlet bevegelse mellom godkjente punkter med fart minst 0,5 m/s. Mer enn 15 s uten et slikt bevegelsespunkt, dårlig GPS, et GPS-hopp eller GPS-brudd forkaster kandidatene og starter bekreftelsen på nytt. Høyfartslåsen beholdes gjennom slike brudd og lagres i lokale preferanser ved endring, slik at GPS av/på/tjenestestart ikke omgår bekreftelsen. Ubetinget GPS-hopp med rapportert lav fart innfører ikke høyfartslås. GPS alene kan forveksle langsom kø med gange. Fysisk prøving gjenstår; automatisk aktivitetssensor inngår ikke. Felles versjon 0.13.2 i develop, main fortsatt 0.12.8.


## Android 0.13.3 – valg for fart og automatisk GPS-stopp (godkjent 2026-12-01)
Brukeren godkjente to lokale valg i Innstillinger → Spor: «Lagre spor over 10 km/t» standard av, og automatisk GPS-stopp etter 30 minutter uten bevegelse eller brukbart signal standard på. Med alle hastigheter på brukes ingen venting etter kjøring. Av beholder 0.13.2-regelen. GPS-kvalitets- og hoppfilter brukes i begge moduser; endring bryter segmentet og forkaster ubekreftede punkter uten å starte/stoppe GPS. Valgene gjelder umiddelbart og huskes i native preferanser gjennom WebView-/aktivitetsgjenskaping.

Automatisk stopp har separate monotone frister for signal og bevegelse, også mens fartsfilteret utelater kjøring. Bevegelse krever forflytning fra et fast anker større enn maks(15 m, summen av oppgitte nøyaktigheter), med fart minst 0,2 m/s. Små avvik summeres ikke. Signalet må ha brukbar alder/nøyaktighet og passere hoppfilteret. Påslåing av tidsvalget starter en ny 30-minuttersperiode. Ingen automatisk gjenstart: kart-GPS/native tjeneste slås av, årsak beholdes og lagrede spor bevares. Aktivitetslytteren avslutter også WebViews GPS-watch i bakgrunnen; en gammel alarm starter aldri GPS.

Tjenesten bruker handler, ELAPSED_REALTIME_WAKEUP listener-alarm og en privat idle-allowed vekkealarm. Ingen permanent wake lock eller særskilt alarmtillatelse. Androids dype batterisparing kan utsette levering etter fristen; fysisk test gjenstår. Enhetstester dekker eksakte 30-minuttersgrenser med simulert tid. Emulatoren aldres til noen sekunder før produksjonsfristen og tester faktisk alarm/timer med skjermen av; testen venter ikke reelle 30 minutter. Felles web/Android-versjon 0.13.3 i develop; main fortsatt 0.12.8.


## Direkte APK-nedlasting på GitHub (2026-12-01)
Brukeren ba om direkte .apk-lenke på GitHub i stedet for ZIP-/Library-lenken. Godkjente Android-bygg kan kopieres fra en vellykket Android POTA Kart-kjøring til en GitHub-prerelease med tag v<versjon>-develop, uten nytt APK-bygg eller sammenslåing til main. Publisheren kontrollerer kildegren/kjøring, original SHA256 og binær identitet ved gjenkjøring; APK og checksum publiseres som vedlegg. Ingen separat Android-versjonsnummerering og ingen merking som stabil Latest. Workflow: .github/workflows/publish-android-apk.yml. Faktisk leveringsstatus står i STATUS.


## Neste versjon 0.13.4 – oppdaterbar Android-app (godkjent 2026-12-01)
Brukeren har bedt om at fast signering noteres og innføres fra neste versjon, 0.13.4. Alle fremtidige APK-er skal bruke én fast privat signeringsnøkkel, med sikker lagring og sikkerhetskopi; privat nøkkel og passord skal holdes utenfor det offentlige repositoryet og byggevedleggene. App-ID no.apagg.potakart beholdes, og felles versjonsnummer/versionCode økes som før. Ny APK fra GitHub skal kunne installeres som Oppdater over eksisterende app, med spor og innstillinger bevart. En faktisk oppgradering uten avinstallering skal prøves i emulator før levering. Undersøk først om nøkkelen til dagens testutgave kan gjenbrukes; dersom den ikke er tilgjengelig, kan overgangen kreve én siste reinstallasjon med eksport av gamle spor først. Direkte APK-nedlasting fra GitHub fortsetter. Dette er godkjent omfang for 0.13.4; implementering og verifikasjon er dokumentert nedenfor og i STATUS.


## Innstillinger 0.13.4 (godkjent 2026-12-01)
Samme sammenleggbare seksjoner på PC, mobil og Android: Bruker (kallesignaler/aktiveringsvalg), Kart (land, bakgrunnskart, visning, flervalg), Kartfarger (uendret), Spor (Android, uendret), Hjelp (tegnforklaring og eksisterende hjelp). Karttypeknappen er en snarvei til Innstillinger → Kart. Unike felter flyttes samlet mellom responsive plasser, slik at verdier/lyttere beholdes. Bakgrunnskart inngår uttrykkelig etter brukerens siste avklaring. Felles versjon økes til 0.13.4; ingen sammenslåing til main er bestilt.


## Fast signering og oppdatering fra 0.13.4
`POTA_ANDROID_SIGNING` er ett privat repository-secret med PKCS12 i base64, alias og passord. `scripts/prepare-android-signing.py` skriver kun til runnerens private midlertidige mappe, maskerer hemmelighetene og kontrollerer mot offentlig sertifikat-SHA256 i `android-prototype/signing-certificate.sha256`. Release krever den faste nøkkelen; ingen tilfeldig debug-reserve. Nøkkelfiler/passord skal aldri følge offentlig repo, rapporter eller APK-vedlegg. Privat sikkerhetskopi er opprettet. Repository-secret er satt, og signert CI har bestått.

Oppgraderingsprøven bygger en upublisert fixture med ett lavere versionCode fra samme kode og signerer både fixture og endelig APK med den faste nøkkelen. Testen installerer den endelige APK-en med `adb install -r` mellom seed/verify og kontrollerer spor, synlighetsvalg, GPS-/fartsvalg, kallesignal, kartfarge og bakgrunnskart. Prøven er bestått i Android 15-emulator; faktisk installasjon uten avinstallering bevarte spor, lokale valg og kartinnstillinger. Gamle debug-nøkler var ikke bevart i workflowens vedlegg; privatnøkkelen kan ikke rekonstrueres fra APK. En eventuell engangsovergang må derfor beskrives før brukeren installerer.


## Avtalt 0.13.5 – daglige parkdata
Brukeren har godkjent daglig kontroll av parkkatalog og verifiserte parkgrenser i Android mens appen er i bruk. Katalog/grenser skal publiseres samlet med versjon/kontrollsummer, bare endrede filer lastes ned, og forrige fungerende datasett beholdes ved feil/frakobling. Godkjente kyststier og brukerredigerte data skal bevares. Åpne kartøkter bruker én fast dataversjon; en ny versjon tas samlet i bruk når kartet åpnes igjen. Bakgrunnskart og brukerens GPS-spor inngår ikke i dette datasettet. Felles versjon økes til 0.13.5, fortsatt develop. En GitHub-dagsjobb må registreres på standardgrenen for å kjøre på tidsplan; Brukeren har uttrykkelig godkjent at bare `.github/workflows/park-data-update.yml` legges på main for dagsplanen; jobben sjekker ut/publiserer utelukkende develop. Scheduler er aktivert etter grønne prøver; bare denne workflow-filen er lagt til/oppdatert på main. App/data er fortsatt utelukkende develop.

## Implementert dataprotokoll fra 0.13.5
`.github/workflows/park-data-update.yml` kjører daglig 03:43 UTC fra main, men sjekker ut og publiserer kun develop. Den oppdaterer POTA NO/SE, Riksantikvarens eksakt verifiserte kulturminner og NO/SE-geometriatlaset. Katalogtap over 5 %, tap av tidligere verifiserte grenser og endringer i beskyttede kyststi-/Hvaler-filer blokkerer publisering. Ved kildesvikt beholdes tidligere verifiserte kopier. Usikre treff forblir punkter. Geometri-, kyststi- og protokolltester må bestå før samlet data-commit.

`scripts/park-dataset.py` publiserer `park-data/manifest.json` med innholdsbasert versjon og SHA256/størrelser, og gzip-objekter under `park-data/objects/`. `ParkDataStore` henter fra develop, gjenbruker identiske lokale/bundlete filer og kontrollerer størrelse, kontrollsum og sikre filstier. Ett helt datasett aktiveres atomisk. Aktivt/forrige datasett og APK-reserven beholdes; en kartøkt er låst til samme versjon. Daglig kontroll bruker telefonens lokale kalenderdag, bare i forgrunnen; feil har 15 minutters venting og observert nettretur tillater nytt forsøk. Nye data brukes ved neste åpning/retur med bevart kartutsnitt, utvalg og følgestatus; native GPS-opptak fortsetter. Status ligger under Kart. Ingen dataoppdatering av bakgrunnskartfliser eller egne GPS-spor.

Fra 0.13.5 bruker oppgraderingsprøven den faktisk publiserte, SHA256-verifiserte 0.13.4-APK-en som seed. Publisheren kopierer original grønn APK uten nytt bygg. Senere uavhengig validerte serverdata og dokumentasjon tillates i sammenligningen, mens runtime-/byggkode må være identisk med testet kilde.

## Android 0.13.6 (godkjent 2026-12-06)
GPS skal kunne gjenopptas uten omstart; midlertidig signaltap skal ikke avslutte opptak før avtalt 30-minuttersgrense. Kartutsnitt og valg gjenopprettes ved gjenskaping. Skjermrotasjon under Kart, standard av (stående), på følger systemet. Fast signering og sporformat beholdes. Emulator- og webkontrollene samt signert oppgradering fra publisert 0.13.5 er verifisert. Se STATUS for direkte APK-lenke og CI-kjøringer.

## Android 0.13.7 – bevegelse og lokal diagnoselogg

Ved rapportert fart under 0,2 m/s kan GPS-tjenesten bekrefte bevegelse når avstanden fra et fast anker først overstiger maks(15 m, summen av måleusikkerhetene) og innen 60 sekunder øker ytterligere med mer enn maks(8 m, summen av usikkerhetene ved de to nye målingene). Ubrukelige målinger eller retur innenfor grensen avbryter bekreftelsen. Dette gjelder 30-minutterskontrollen. Kjørefilteret og bekreftelse etter kjøring følger tidligere regler.

Under Innstillinger → Spor kan brukeren eksportere en lokal tekstlogg uten koordinater. To roterende filer på inntil 512 KiB hver inneholder UTC-tid, GPS-status, fart, nøyaktighet, opptakstall, tidsfrister, gjenoppkobling og stopp. Eksport skjer med Androids filvelger. Ved prosessavbrudd kan siste hendelser mangle. GPX og CSV beholder formatene sine.
