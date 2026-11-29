# POTA Kart 0.13.0 for Android

Felles versjonsnummer med webkartet, fra rotfilen `VERSION`. Første Android-versjon med kart, etter den separate GPS-prøven 0.1.0. Hovedkartet på main står på 0.12.8 til ny godkjenning. Android 8.0+ med oppdatert Android System WebView.

## Installering

Last ned `pota-kart-0.13.0-debug.apk` fra den grønne **Android POTA Kart**-kjøringen. Dette er en privat test-APK, ikke en Google Play-utgivelse. Appen heter **POTA Kart** og installeres ved siden av **POTA Spor**-prototypen. Gamle prototyperegistreringer beholdes i POTA Spor; de flyttes ikke automatisk til den nye appen. Eksporter dem som GPX fra prototypen ved behov.

APK-en er debug-signert. Nye bygg kan ha en annen debug-signatur, så eksporter spor før eventuell fremtidig avinstallering. Permanent oppdateringssignering avtales før ordinær distribusjon.

## Kart og Spor

- **Kart** er startsiden: samme parker, søk, parkvalg, farger, fyllgrader, bakgrunnskart og innstillinger som webversjonen. Kartkoden, bibliotekene og park-/geometridata følger APK-en. Bakgrunnskart og fersk POTA-statistikk bruker internett; nedlastbare offline bakgrunnskart inngår ikke.
- **Spor** åpner start/stopp, lagrede spor, forhåndsvisning, sletting og GPX-eksport.
- **Vis valgt spor på kartet** viser det valgte sporet og tilpasser utsnittet én gang. Valgt lagret spor er lilla; pågående spor er rødt. Pauser tegnes ikke som rette forbindelseslinjer. Vanlige oppdateringer av spor endrer ikke kartutsnittet. Svært lange spor forenkles kun i kartvisningen; originalpunktene beholdes i lokal lagring og GPX.
- Kartets GPS-knapp viser/følger posisjonen i kartet. **Start nytt spor** aktiverer det separate bakgrunnsopptaket, som fortsetter med skjermen av eller mens Kart er skjult.
- Innstillinger i Android-kartet lagres i appen og er separate fra nettleserens innstillinger.

## GPS og lagring

Trykk **Spor → Start nytt spor** og tillat nøyaktig posisjon og varsler. Et varsel viser at opptaket pågår, med Stopp-knapp. Bare fart **under 10 km/t** lagres. GPS følges fortsatt over grensen for å oppdage lavere fart igjen. Dårlig GPS, GPS av, høy fart og opphold over 30 s bryter segmentet. Maks 25 m oppgitt usikkerhet, maks 15 s gammel posisjon, hoppfilter og minst 3 m mellom lagrede punkter beholdes.

Spor lagres i appens private lagringsområde, uten konto eller opplasting. Nettverk brukes av kartet, ikke til å sende spor. Android-sikkerhetskopiering er slått av. GPX eksporteres via Androids filvelger. Stopp beholder punktene; sletting krever bekreftelse og er sperret for aktivt spor. Avinstallering sletter lokale spor: eksporter først.

Tvangsstopp, telefonstart, systemets prosessdrap eller batteribegrensninger kan avbryte opptaket. Ingen automatisk oppstart. Oppdateringer bes hvert 3. sekund. GPS-stabilitet og batteribruk må fortsatt prøves på den aktuelle telefonen; testen over 10 km/t er ennå ikke bekreftet av brukeren.

## Bygg og kvalitetssikring

JDK 17, Gradle 8.11.1, Android SDK/Build Tools 35, AGP 8.9.2. Kjør `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`. `preBuild` pakker den utsjekkede webkoden og dataene; bibliotekene er versjonslåst og SHA256-kontrollert. Genererte filer ligger bare i ignorert build-mappe. API-nøkler eller betalte GPS-tillegg trengs ikke.

CI kjører enhetstester og en instrumentert Android 15-prøve: pakket kart, parksøk, innstillinger, Kart/Spor, tegning av faktiske sporpunkter/segmenter, GPS-opptak med skjermen av, fartspause og gyldig GPX. Full PC-/mobiltest av webkartet kjøres separat. Emulatorprøven erstatter ikke en fysisk GPS-/batteritest.

WebView bruker lokal HTTPS-opprinnelse via WebViewAssetLoader, uten filtilgang eller eksponert JavaScript-til-Android-grensesnitt. Spor pushes bare til den lokale kartsiden. Eksterne lenker åpnes utenfor kartets WebView. Native GPS-tjeneste og lokal lagring er uavhengige av WebView.
