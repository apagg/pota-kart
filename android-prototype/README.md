# POTA Spor – Android-prototype 0.1.0

Godkjent 2026-11-29 som en separat GPS-/batteritest før hele POTA-kartet integreres. Android 8.0 eller nyere. Nettkartet påvirkes ikke.

## Installering og bruk

Last ned `pota-spor-0.1.0-debug.apk` fra den grønne **Android GPS prototype**-kjøringen under GitHub Actions. Installer på Android og tillat installasjon fra kilden du bruker. Dette er en debug-signert prototype for privat testing, ikke en Google Play-utgivelse. En senere bygging kan ha en annen debug-signatur: behold/eksporter spor før eventuell avinstallering.

1. Åpne POTA Spor og trykk **Start nytt spor**. Tillat nøyaktig posisjon og varsler.
2. Vent på GPS ute. Status viser fart, antall punkter og batteri ved start/nå.
3. Gå en tur med skjermen av og prøv å bytte til en annen app. Et varsel viser at opptaket pågår, med Stopp-knapp.
4. Opptaket registrerer kun under 10 km/t; høyere fart, dårlig GPS, GPS av eller langt opphold bryter segmentet. GPS følges fortsatt under fartspausen for å oppdage lavere fart.
5. Trykk **Stopp og lagre**, velg et spor og vis formen eller eksporter GPX via Androids filvelger. Pauseavsnitt forbindes ikke med rette linjer.

Prototypen viser sporets form uten bakgrunnskart. POTA-kartet integreres først etter reell bakgrunns-/batteritest. Androids tvangsstopp, omstart, prosessdrap og batteribegrensninger kan avbryte opptak. Appen starter ikke automatisk ved omstart. Test først på den aktuelle telefonen. Et avbrutt opptak gjenopptas ikke som om det var kontinuerlig.

## Data og GPS-regler

- Ingen konto, nettverkstillatelse eller server. CSV-punkter lagres i appens private lagringsområde. Android-sikkerhetskopiering er slått av.
- Fart må være **strengt under 10 km/t**. Manglende fart beregnes fra påfølgende posisjoner; første punkt uten fart venter på neste måling.
- Nøyaktighet må være maks 25 m; posisjoner eldre enn 15 s/fremtidige/ugyldige ignoreres. Hopp vurderes også mot avstand/tid og måleusikkerhet.
- Minst 3 m fra forrige lagrede punkt. Opphold over 30 s lager nytt segment. GPS av lager også brudd.
- Stopp beholder punktene. Slett krever bekreftelse og er sperret for aktivt spor. Avinstallering sletter lokale spor: eksporter først.
- GPS ber om oppdateringer hvert 3. sekund. Frekvens og faktisk batteriforbruk må prøves ute. Appen ber ikke om unntak fra batterisparing.

## Bygg og kontroll

JDK 17, Gradle 8.11.1, Android SDK/Build Tools 35, AGP 8.9.2. Kjør `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` i denne mappen. CI kjører også instrumentert emulatorprøve med mock-GPS: skjerm av, fartspause, nytt segment, stopp og gyldig GPX. Emulatorprøven er ikke en måling av batteribruk eller bevis på stabilitet på alle telefoner.

## Teknisk avgrensning

Denne første prototypen er en liten native Android-app med `location` foreground service, og starter fra synlig aktivitet. Den bruker plattformens LocationManager og lokal lagring uten tredjeparts GPS-abonnement. Ved kartintegrasjon kan eksisterende webkart gjenbrukes; GPS-opptak og lagring skal fortsatt fungere uavhengig av kartets WebView.
