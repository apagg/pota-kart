# POTA Kart 0.13.7 for Android

Felles versjonsnummer med webkartet fra `VERSION`. Hovedkartet på main står på 0.12.8. Android 8.0+ med oppdatert Android System WebView.

## Installering

0.13.7 er testversjonen fra develop. [Last ned den signerte APK-en direkte fra GitHub](https://github.com/apagg/pota-kart/releases/download/v0.13.7-develop/pota-kart-0.13.7.apk). Installer som **Oppdater** over 0.13.6 for å beholde spor og innstillinger. Appen heter **POTA Kart** og har app-ID `no.apagg.potakart`. Den tidligere **POTA Spor**-prototypen lagrer spor separat.

Fra 0.13.4 bruker publiserte APK-er én fast privat signeringsnøkkel og samme app-ID. Senere versjoner kan installeres som **Oppdater**, med lokale spor og innstillinger bevart. Tidligere debug-nøkler ble ikke bevart i byggevedlegg; privatnøkkelen kan ikke gjenopprettes fra APK. Overgangen fra 0.13.3 kan derfor kreve én siste avinstallering. **Eksporter gamle spor først.**

Under **Innstillinger**: Bruker → Kart → Kartfarger → Spor → Hjelp. Bakgrunnskart ligger under Kart; tegnforklaringen ligger under Hjelp. Karttypeknappen åpner Kart.

## Kart og spor

- Kartet er eneste hovedvisning, med de samme parkene, søk, parkvalg, farger, fyllgrader og bakgrunnskart som webversjonen. Kartkode, biblioteker og park-/geometridata følger APK-en. Bakgrunnskart og fersk POTA-statistikk bruker internett.
- Slå på **GPS-knappen i kartet** for å starte automatisk sporlagring. Tillat nøyaktig posisjon og gjerne varsler. Opptaket fortsetter med skjermen av og når du bruker andre apper. Drar du kartet pauses bare følgingen, mens GPS og opptak fortsetter.
- Slå av GPS for å avslutte opptaket. Varslets **Slå av GPS** gjør det samme; kartknappen oppdateres når kartet vises igjen. Det finnes ingen separat Start/Stopp-knapp.
- **Innstillinger → Kart** har **Automatisk skjermrotasjon**. Standard er stående. Med valget på følger kartet Androids rotasjonsinnstilling. Utsnitt, zoom og parkvalg gjenopprettes når kartvisningen opprettes på nytt.
- **Innstillinger → Spor** har status, valg av eldre spor, GPX-eksport og sletting. Ingen geometri-forhåndsvisning. Sletting bekreftes og er sperret for pågående spor.
- **Siste spor vises alltid i rødt**, også etter at GPS er slått av. Velg eldre spor i tillegg i lilla. Valgene huskes. Et nytt tomt opptak erstatter først siste spor når det har lagret sitt første punkt. Sletter du siste spor, vises neste ikke-tomme spor automatisk.
- Oppdateringer av spor flytter ikke kartutsnittet. Lange spor forenkles bare visuelt; alle originalpunkter beholdes i lagringen og GPX.

## Valg under Innstillinger → Spor

- **Lagre spor over 10 km/t**: standard av. På lagrer alle hastigheter uten bekreftelsen etter kjøring. Av bruker fartsfilteret og 90 s/50 m bekreftelse. GPS-kvalitet og hoppfiltrering beholdes. Endring forkaster ubekreftede punkter og bryter segmentet, uten å starte eller stoppe GPS. Valget huskes.
- **Slå av GPS automatisk etter 30 minutter**: standard på. Uavhengige tidsgrenser for ingen reell bevegelse og ingen brukbare GPS-målinger. Ved lav rapportert fart kan to tydelige forflytninger fra et fast utgangspunkt bekrefte bevegelse. Små GPS-avvik summeres ikke til falsk bevegelse. Bevegelse vurderes også over 10 km/t når sporlagringen er pauset. Når valget slås på underveis, starter en ny 30-minuttersperiode. Av opphever tidsstoppen. Valget huskes.
- Ved midlertidig signaltap venter opptaket og prøver å koble seg til igjen. Bruk **Gjenoppta GPS-sporing** i Spor for å prøve på nytt uten omstart. Når signalet kommer tilbake innen tidsgrensen, kan samme opptak fortsette.
- Automatisk stopp lagrer ingen ubekreftede ventepunkter, bevarer lagrede spor og slår av både native opptak og kartets GPS-watch, også i bakgrunnen. Grunnen vises i innstillingene. GPS må slås på manuelt igjen.

Tiden bruker Androids monotone klokke og kontrolleres av tjenesten, handler og vekkealarmer. En eksakt listener-alarm brukes uten særskilt alarmtillatelse; en inexact idle-allowed alarm er reserve i dyp hvile. Ingen permanent wake lock eller ny spesiell alarmtillatelse. Androids dype batterisparing kan utsette stopp; 30 minutter er grensen, ikke en ubetinget garanti om levering på sekundet. Fysisk batterisparetest gjenstår.

## Diagnostikk fra 0.13.7

Etter et uventet stopp kan du velge **Innstillinger → Spor → Eksporter diagnoselogg**. Velg hvor tekstfilen skal lagres. Tidene er i UTC. Filen inneholder start, stopp, GPS-brudd, gjenoppkoblinger, målt fart og nøyaktighet, opptaksstatus, antall lagrede, ventende og forkastede målinger, tid siden godkjent signal og bevegelse og gjenværende tid til automatisk stopp. Ved avbrutt prosess kan neste oppstart bare fastslå at forrige opptak manglet en normal avslutning.

Appen beholder inntil to lokale loggfiler på 512 KiB hver gjennom omstart. De inneholder ingen koordinater. Eksport skjer manuelt. GPX eksporteres separat.

## GPS og lagring

Med «Lagre spor over 10 km/t» av utelates punkter ved fart **over 10 km/t**. Etter høy fart kreves minst **90 sekunder med lav fart og 50 meters bevegelse** før lagringen gjenopptas. Korte stopp i kryss gir dermed ingen lagrede punkter. Kandidatpunktene holdes i minnet og hele den bekreftede gåperioden lagres som nytt segment. Ny høy fart, dårlig/manglende GPS eller mer enn 15 sekunder uten bevegelse forkaster ventepunktene. Bevegelseskravet bruker godkjente GPS-punkter med fart minst 0,5 m/s; stillstand og stillstandsdrift bekrefter ikke gange. Kravet huskes ved GPS av/på og tjenestestart, men ubekreftede punkter lagres aldri. Vanlig oppstart til fots uten tidligere registrert kjøring starter umiddelbart. GPS alene kan fortsatt forveksle langsom kø med gange. GPS følges fortsatt over grensen for å oppdage lavere fart igjen. Pauser tegnes som separate segmenter uten rette forbindelseslinjer. Nøyaktighetsfilter maks 25 m, alder maks 15 s, opphold over 30 s, hoppfilter og minst 3 m mellom lagrede punkter beholdes.

Spor og innstillinger lagres på telefonen uten konto eller opplasting. Android-sikkerhetskopiering er av. GPX eksporteres gjennom Androids filvelger. Avinstallering sletter lokale spor; eksporter først.

Tvangsstopp, telefonstart, prosessdrap eller batteribegrensninger kan avbryte opptaket. Ingen automatisk oppstart. GPS-oppdateringer bes hvert 3. sekund. Fysisk test av GPS, fart over 10 km/t og batteribruk gjenstår.

## Bygg og kvalitetssikring

JDK 17, Gradle 8.11.1, Android SDK/Build Tools 35, AGP 8.9.2. Kjør `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`. PreBuild pakker webkode/data og SHA256-verifiserte biblioteker; genererte filer ligger bare i ignorert build-mappe.

CI prøver de nye innstillingenes standardverdier/persistens, lagring av kjøring, endring uten forbindelseslinjer, valgfri automatisk stopp og avslutning av kart-GPS med skjermen av. 30-minuttersgrensene prøves med simulert monoton tid i enhetstester; emulatoren aldres til noen sekunder før fristen og bruker deretter produksjonens timer/AlarmManager uten endret tidsinnstilling. CI prøver også pakket kart og parksøk, automatisk opptak fra kartets GPS, fortsatt opptak ved pauset kartfølging og skjerm av, trafikkstopp, 90-sekunders bekreftelse/tilbakeføring/segmenter/GPX, siste spor + eldre valg, gjenskaping, GPS-avslutning og avvisning av iframe-kommandoer. Full PC-/mobiltest av webkartet går separat. Emulatoren erstatter ikke fysisk telefon-/batteritest.

WebView bruker lokal HTTPS via WebViewAssetLoader, uten filtilgang. AndroidX WebMessageListener godtar bare appens lokale opprinnelse og hovedramme. En begrenset kommandoliste styrer GPS, sporvalg, eksport og sletting med validerte filnavn. Eksterne lenker åpnes utenfor WebView. Native GPS-tjeneste/lagring fungerer uavhengig av kartets livssyklus.


## Permanent signering og oppgraderingstest

Repository-secret **POTA_ANDROID_SIGNING** inneholder privat JSON med feltene `keystore` (base64 PKCS12), `storePassword`, `keyPassword` og `alias`. Bevar den private sikkerhetskopien utenfor det offentlige repoet. Ingen private nøkler eller passord følger APK, rapporter eller GitHub-utgivelsen. Det offentlige sertifikatets SHA256 ligger i `signing-certificate.sha256`; workflowen avviser feil nøkkel og bruker aldri tilfeldig debug-signering som reserve for release.

`prepare-android-signing.py` skriver nøkkelen i runnerens private midlertidige mappe og maskerer hemmelighetene. Oppgraderingsprøven bruker den faktisk publiserte 0.13.6-APK-en med kontrollert SHA-256 som utgangspunkt. Testen legger inn CSV-spor, synlighetsvalg, farts-/GPS-valg, kallesignal, kartfarge og bakgrunnskart. Den installerer 0.13.7 med samme faste nøkkel og `adb install -r`, uten avinstallering mellom seed/verify, og kontrollerer bevarte data, brukerfelter og ny datastatus.


## Daglige parkdata i 0.13.5

Appen sjekker datamanifestet ved første bruk hver lokal kalenderdag og mens den er i forgrunnen over et døgnskifte. Den laster bare ned nye innholdsfiler, kontrollerer filstørrelse/SHA256 og aktiverer hele datasettet atomisk. Avbrudd, feil kontrollsum, ukjent format eller manglende nett beholder siste komplette datasett. APK-ens medfølgende data er reserve. Mislykkede nettoppdateringer har 15 minutters retry-avstand; observert nettretur åpner for et nytt forsøk.

En åpen kartøkt bruker ett fast datasett. Ved neste åpning/retur til appen tas nye data samlet i bruk med gjenopprettet utsnitt, utvalg og GPS-følgestatus; native opptak fortsetter. Innstillinger → Kart viser brukt data og siste kontroll. Et bakgrunnsopptak alene starter ikke datanedlasting. Bakgrunnskart og egne spor inngår ikke i oppdateringen. Objektbufferen beholder aktivt, forrige og eventuelt fortsatt vist datasett.

Serverjobben og Android-cachen har egne prøver av dataversjon, filbytte, avbrudd, feil, omstart, gammel kartøkt og videreført GPS-opptak.
