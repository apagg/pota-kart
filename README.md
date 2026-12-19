# POTA Kart 0.13.7

Mobilvennlig webkart for POTA-parker i Norge og Sverige.

## Android 0.13.7 – 2026-12-19 (develop)

Ved lav rapportert fart bruker appen også forflytning over flere GPS-målinger for å oppdage bevegelse. Ved uventet stopp kan du velge **Innstillinger → Spor → Eksporter diagnoselogg**. Loggen lagres lokalt uten koordinater.

[Last ned signert APK for 0.13.7](https://github.com/apagg/pota-kart/releases/download/v0.13.7-develop/pota-kart-0.13.7.apk). Velg **Oppdater** over 0.13.6 for å beholde spor og innstillinger.

## Android 0.13.6 – 2026-12-06 (develop)

GPS gjenopptar sporing etter midlertidig signaltap. Kartutsnitt, zoom og parkvalg gjenopprettes. Automatisk skjermrotasjon kan slås på under Innstillinger → Kart.

[Last ned signert 0.13.6 APK direkte fra GitHub](https://github.com/apagg/pota-kart/releases/download/v0.13.6-develop/pota-kart-0.13.6.apk). Oppgradering fra 0.13.5 med bevarte spor og innstillinger er verifisert i Android 15-emulator. Se [STATUS.md](STATUS.md) for CI-resultater.

## Android 0.13.5 – 2026-12-01 (develop)

Daglig oppdatering av parkkatalog og verifiserte grenser fra et samlet datasett i develop. Endrede filer lastes ned i forgrunnen og lagres med kontrollsummer. Åpne kartøkter beholder én dataversjon; nye data tas i bruk ved neste åpning av kartet, med bevart kartutsnitt, utvalg og native GPS-opptak. Status vises under Kart. Siste fungerende datasett og APK-data brukes ved feil/frakobling. Godkjente spesialstier bevares.

[Last ned 0.13.5 APK direkte fra GitHub](https://github.com/apagg/pota-kart/releases/download/v0.13.5-develop/pota-kart-0.13.5.apk). Installer som **Oppdater** over 0.13.4; spor og innstillinger bevares. Android-, PC-/mobil- og datasettkontroller er grønne. Stabil main-rot er fortsatt 0.12.8; bare godkjent dagsplan er aktivert der.

## Innstillinger fra 0.13.4

**Bruker** har kallesignaler. **Kart** har land, bakgrunnskart, visning og flervalg. **Kartfarger** og **Spor** beholder funksjonene sine. Tegnforklaringen ligger under **Hjelp**. Karttypeknappen åpner Kart-seksjonen.

Fra 0.13.4 bygges APK-er med en fast privat signeringsnøkkel, slik at senere oppdateringer bevarer lokale data. Overgangen fra eldre debug-signerte APK-er kan kreve én siste avinstallering; eksporter spor først. Se Android README for oppsett og verifikasjon.

## Versjon 0.13.3 – 2026-12-01 (develop)

To nye valg i Android under Innstillinger → Spor: «Lagre spor over 10 km/t» (standard av) og automatisk GPS-stopp ved 30 minutter uten bevegelse eller brukbart signal (standard på). Alle hastigheter kan lagres uten 90-sekunders venting; ellers beholdes gåfilteret fra 0.13.2. Automatisk stopp avslutter også kartets GPS, bevarer spor og krever manuell oppstart igjen. Androids dype batterisparing kan utsette tidspunktet. Felles versjonsnummer; main er fortsatt 0.12.8.

## Versjon 0.13.2 – 2026-11-30 (develop)

Etter fart over 10 km/t bekreftes gange i minst 90 sekunder og 50 meter før sporlagring gjenopptas. Korte bilstopp forkastes. Ventepunktene tas med fra starten når gåturen bekreftes; ny høy fart, GPS-brudd eller lang stillstand forkaster dem. Vanlig oppstart til fots er umiddelbar. Kravet om bekreftelse huskes gjennom GPS av/på. Felles web/Android-versjon; main er fortsatt 0.12.8.

## Versjon 0.13.1 – 2026-11-30 (develop)

Android har kartet som eneste hovedvisning. GPS-knappen starter og avslutter automatisk sporlagring; punkter ved fart over 10 km/t utelates. Siste spor vises alltid, med valgte eldre spor i tillegg under Innstillinger → Spor. Forhåndsvisning og manuelle opptaksknapper er fjernet. Felles versjonsnummer fra VERSION; main er fortsatt 0.12.8.

## Versjon 0.13.0 – 2026-11-29 (develop)

Første Android-utgave med integrert POTA-kart og native sporopptak. Kart/Spor bytter mellom kartet og lokale opptak. Valgt lagret spor og pågående spor vises på kartet; bakgrunnsopptak, 10 km/t-filter og GPX beholdes. Android og webkart bruker felles versjonsnummer fra VERSION. Main er fortsatt 0.12.8.

## Versjon 0.12.8 – 2026-11-29

Samler develop som ny hovedversjon: Topografisk Norge, adaptive parkpunkter, egne kartfarger og fyllgrader, korrigert overlappsblanding, oppstartsutsnitt rundt posisjon og Kyststien Vestfold/Telemark. GPS-/kompass- og parkfunksjonene beholdes.

## Versjon 0.12.7 – 2026-11-27 (develop)

Justerbar fyllgrad for parkflater, valgte parker og overlapp under Kartfarger. Overlapp tegnes uten underliggende parkfyll, slik at blandingen er uavhengig av rekkefølge og valg, også langs Kyststien. Strekene og GPS-grensene beholdes.

## Versjon 0.12.6 – 2026-11-27 (develop)

Automatisk overlapp er nå 40 prosent mørkere enn blandingsfargen og har 50 prosent fyll for tydeligere skille fra parkflatene.

## Versjon 0.12.5 – 2026-11-27 (develop)

Automatisk fargeblanding i overlapp er standard. Parkenes statusfarger blandes og mørknes; områder med tre eller flere parker får med alle. Fast overlappsfarge kan fortsatt velges under Kartfarger.

## Versjon 0.12.4 – 2026-11-27 (develop)

Kartfarger i Innstillinger lar deg velge farge for vanlig/ukjent, null aktiveringer, egne aktiveringer, GPS-innenfor og overlapp. Fargene gjelder punkter, stier, geometri og tegnforklaring. Lagres i nettleseren med knapp for standardfarger.

## Versjon 0.12.3 – 2026-11-27 (develop)

Oransje markerer parker med 0 registrerte aktiveringer i POTA, på punkter og geometri. GPS-grønn og egne aktiveringer i gult har prioritet. Lilla beholdes for overlapp. Ukjente/ugyldige tall er ikke null.

## Versjon 0.12.2 – 2026-11-27 (develop)

Små parkgeometrier erstattes automatisk med parkpunkt ved utzooming (under 20 px), og kommer tilbake over 24 px. GPS og overlapp bruker fortsatt faktiske grenser.

## Versjon 0.12.1 – 2026-11-14 (develop)

Nytt bakgrunnskart: «Topografisk Norge» fra Kartverket, med kildekreditering. Eksisterende kartvalg og standardvalg beholdes. Stabil main er fortsatt 0.12.0.

## Versjon 0.12.0 – 2026-10-13

Denne versjonen samler de godkjente forbedringene:

- Nytt PC-panel og samlet mobilfane med innstillinger til venstre og GPS/zoom til høyre.
- Automatisk aktiveringsmarkering for flere kallesignaler: blå, gule og grønne parkflater og punkter.
- Kyststien Østfold med 122 gang-/sykkelruter fra Oslofjorden.com, inkludert alle 31 Hvaler-rutene. Ferger utelates; 61 m korridor og overlapp beholdes.
- GPS med følging/pausing og kompasspil også ved stillstand. GPS-bevegelsesretning er reserve hvis kompasset ikke er tilgjengelig.

Versjonsløftet endrer nummer og dokumentasjon; funksjonene er allerede
implementert og godkjent. [Bruksvilkårsnotatet for kyststikilden](data/coastal/README.md)
følger fortsatt dataene. Hovedkart: https://apagg.github.io/pota-kart/.

## Prosjektdokumentasjon

Les [PROJECT.md](PROJECT.md) for prosjektkunnskap, beslutninger og datakilder, og
[TODO.md](TODO.md) for dagens status og neste oppgaver. Start nye arbeidsøkter med
å lese begge filene, og oppdater dem når arbeid eller beslutninger endres.

## 0.9.0

- Bygger på den stabile POTA Kart v8.19-koden.
- OpenStreetMap og Esri som valgbare bakgrunnskart.
- Mobiltilpasset panel.
- GPS-knapp som viser posisjon og nøyaktighet.
- GPS-kontroll mot valgte parkpolygoner og 61 m korridor for valgte stier.
- Eksisterende flervalg, overlapp, trail- og parkresolving beholdt.

## GitHub Pages

Publiser fra `main`-branchen med GitHub Pages. Siden må kjøres over HTTPS for at mobil nettleser skal gi GPS-tilgang.

## Personvern

GPS-posisjonen behandles lokalt i nettleseren og sendes ikke til dette repositoryet. Eksterne kart- og geodatatjenester vil fortsatt motta vanlige nettverksforespørsler fra nettleseren.


### Kulturminner fra Riksantikvaren

Parker med en Kulturminnesøk-lenke og en numerisk lokalitets-ID bruker først verifisert geometri fra `data/kulturminner/<id>.geojson`. Hvis en lagret kopi mangler, forsøker kartet et direkte oppslag hos Riksantikvaren. Kartet oppgir verifiseringsdato og viser registerets avgrensning; den dekker ikke nødvendigvis hele POTA-området.

Den daglige POTA-oppdateringen oppdager automatisk slike ID-er og kjører `scripts/update-kulturminner.py`. Skriptet bruker Riksantikvarens JSON-API, med det offisielle lokalitetsdatasettet hos Geonorge WFS som reserve. Bare eksakte ID-treff godtas. Registrerte undernummer tas med når registerets egen Kulturminnesøk-lenke bekrefter samme hoved-ID. WFS-delpolygoner og hull beholdes, og EPSG:4326-aksene konverteres fra bredde/lengde til GeoJSONs lengde/bredde. En kildefeil erstatter aldri en tidligere verifisert kopi. `data/kulturminner/index.json` viser hvilke parker som har tilgjengelig geometri og eventuelle oppdateringsfeil. Oppdateringsjobben ber GitHub Pages bygge på nytt etterpå.

Manuelt: `python3 scripts/update-kulturminner.py --attempts 2 --timeout 60`.



### Versjon 0.10.0 – mobilvisning

På skjermbredder opptil 700 px fyller kartet skjermen. Runde knapper åpner søk og kartinnstillinger eller henter egen posisjon. Parkinformasjonen vises i en kompakt boks nederst; dra håndtaket opp eller trykk «Vis detaljer» for å utvide. Bunnmenyen gir tilgang til kart, valgte parker og innstillinger. Enkeltvalg, flervalg, fjerning, registergrenser og overlappsdiagnostikk bruker de eksisterende kartfunksjonene. På større skjermer brukes sidepanelet.

`preview-mobile.html` viser appen i en 390 × 844 px ramme for kontroll på en datamaskin.

## Versjon 0.11.0

### Aktiveringer og punktmarkører (2026-10-11)

Legg inn ett eller flere hovedkallesignaler under **Innstillinger → Mine kallesignaler**.
Tilknyttede kallesignaler tas med automatisk. Parker med en aktivering på minst
10 QSO blir gule. Offentlig profil gir rask start; historikk sjekkes automatisk
for valgte parker og opptil 40 nærliggende parker når du zoomer inn. Resultater
mellomlagres lokalt og oppfriskes etter 15 minutter. Ingen innlogging eller
manuell CSV-import kreves.

Punkter og parkflater bruker blått som grunnfarge, gult for aktiverte parker og
grønt når GPS-posisjonen er innenfor. GPS-grønn har prioritet. For parker uten
geometri brukes 100 m radius rundt POTA-punktet; parker med geometri følger
grensene sine. Punkter har 90 % fyll, og valgte punkter 100 % fyll med mørkere
blå/gul nyanse og uendret størrelse. Parkflater beholder 25 % / 40 % fyll.


Hovedkart: https://apagg.github.io/pota-kart/

Alle parker i valgt land vises med lagret, verifisert registergeometri. Parker
uten geometri beholder POTA-punktet. Oversiktsgrensene er forenklet for rask
lasting; fra zoomnivå 10 lastes full geometri for kartutsnittet. Parkvalg og
analysen bruker full geometri. Stier bruker et 61 meter bredt belte.
Ved overlapp kan man velge mellom alle parkene under trykkpunktet, også på mobil.

GPS-knappen slår på GPS og følger posisjonen. Dra kartet for å pause følgingen;
GPS fortsetter. Trykk knappen for å følge igjen, eller trykk mens kartet følger
for å slå av GPS. Parker og stier som inneholder posisjonen blir grønne; ellers
brukes blå grenser. Mobilens parkboks viser navn, aktiveringstall og POTA-lenke.
Dra boksen opp for mer informasjon. Manglende geometri omtales kort i den
utvidede boksen, uten et separat varsel over kartet.

`python3 scripts/update-geometries.py` henter Naturbase via bekreftet VV/FS/FK-ID,
lagrede kulturminner via kulturminne-ID og svenske registerdata via ID eller
entydig eksakt navn nær POTA-posisjonen. Usikre koblinger beholdes som punkter.
En kildefeil beholder forrige verifiserte kopi hvis POTA-kildelenken er den samme.
`data/geometries/*-index.json` dokumenterer tilgjengelig geometri og mangler.

Arbeidsflyten `Verify POTA map` kjører geometri-, overlapps- og nettlesertester
ved kodeendringer på `main`. På `feature/all-park-geometries` oppdaterer den også
geometridata og publiserer en separat prøvevisning i `test/all-geometries`.
Hovedkartet publiseres fra `main` med GitHub Pages.

Versjon 0.10.0 er bevart på branchen `archive/v0.10.0` for eventuell tilbakeføring.
