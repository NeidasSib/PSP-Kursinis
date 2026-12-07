# Kokybės atributas: patikimumas sutrikus AI paslaugai

Šiame dokumente aprašytas I etape pasirinkto kokybės atributo patikrinimas: sąlygos, įgyvendinti sprendimai, pakartojamo bandymo žingsniai ir faktiniai rezultatai.

## Atributas ir sėkmės kriterijai

Pagrindinė sistemos funkcija priklauso nuo išorinės AI paslaugos, kurios sistema nevaldo: ji gali neatsakyti, atsakyti klaida arba grąžinti beprasmį tekstą. Naudotojo komentaras neturi dingti, o darbuotojas neturi gauti klaidingos užklausos vien todėl, kad sutriko AI.

Kriterijai perimti iš [I etapo dokumento](1-etapo-projektavimo-dokumentas.md) 4 skyriaus. Kiekvienu gedimo režimu vienu metu pateikiama 10 komentarų:

1. visi 10 komentarų išsaugomi, o pateikimo atsakymas grąžinamas per 500 ms nepriklausomai nuo AI būklės;
2. per 90 s visi komentarai pasiekia galutinę būseną `FAILED`, nė vienas nelieka `PENDING`;
3. nesukuriama nė viena užklausa;
4. atkūrus normalų AI paslaugos veikimą, kitas komentaras apdorojamas sėkmingai be sistemos paleidimo iš naujo.

## Įgyvendinti sprendimai

| Sprendimas | Kam jis reikalingas | Vieta kode |
|---|---|---|
| Komentaras išsaugomas prieš kreipiantis į AI, atsakymas grąžinamas iškart su `PENDING` | 1 kriterijus: pateikimas nepriklauso nuo AI | `CommentService.submit` |
| Rūšiavimas vykdomas atskirame 10 gijų telkinyje | 1 ir 2 kriterijai: lėti AI kreipiniai užima tik šias gijas, o ne gijas, kurios priima naujas užklausas | `TriageExecutorConfig`, `TriageService.triageAsync` |
| AI kliento laiko ribos: 5 s prisijungimui, 30 s atsakymui | 2 kriterijus: neatsakanti paslauga negali užlaikyti komentaro ilgiau nei 30 s | `ChatCompletionsClient` |
| Bet kokia AI klaida virsta „nėra rezultato“, o šis – būsena `FAILED` | 2 ir 3 kriterijai: kiekvienas gedimas baigiasi aiškia galutine būsena ir užklausa nekuriama | `ChatCompletionsClient.complete`, `TriageService.decideStatus` |
| Beprasmis atsakymas atpažįstamas kaip netinkamas (3 ir 4 taisyklės) | 3 kriterijus: neatpažintas sprendimas nevirsta užklausa | `TriageResponseParser` |
| Pilnai eilei – būsena `FAILED`, o ne amžinas `PENDING` | 2 kriterijus esant didelei apkrovai | `CommentService.submit` |

Bandymo metu rasta ir pataisyta klaida: pradžioje AI klientas naudojo `HttpURLConnection`, kuris pakartotinai naudoja ryšius. Po laiko ribos pasibaigusio kreipinio vėluojantis atsakymas kartais buvo perskaitytas kaip kito kreipinio atsakymas, todėl atkūrimo patikrinimas kartais nepavykdavo. Klientas perkeltas į „Java“ `HttpClient`, kuris po laiko ribos ryšį uždaro. Be to, nurodytas HTTP/1.1, nes automatinis bandymas pereiti prie HTTP/2 su nešifruotu ryšiu nutraukdavo kreipinius.

## Pakartojamas bandymas

**Aplinka.** „Apple M2 Pro“, 16 GB RAM, „macOS“, OpenJDK 25.0.1. Programa paleidžiama visa (tikras HTTP serveris atsitiktiniu prievadu, tikras AI klientas, H2 duomenų bazė atmintyje). Tikra AI paslauga pakeičiama „WireMock“ 3.13.2 imitacija. Komentarai pateikiami tikromis HTTP užklausomis iš 10 lygiagrečių gijų, prisijungus kaip `agent@acme.test`.

**Eiga** (`AiOutageReliabilityTest`):

1. Vienas pašildymo komentaras (pirmoji užklausa po paleidimo įkelia klases; į matavimą neįtraukiama).
2. Kiekvienam režimui – „HTTP 503“, „beprasmis atsakymas“, „neatsako 40 s“ – imitacija perjungiama, vienu metu pateikiama 10 komentarų, matuojamas kiekvieno pateikimo laikas, tada kas 250 ms tikrinamos būsenos, kol nė vienas komentaras nebėra `PENDING` (ne ilgiau nei 90 s).
3. Patikrinama, kad per visus tris režimus užklausų skaičius nepasikeitė.
4. Imitacija vėl veikia normaliai; pateikiamas vienas komentaras ir laukiama `TICKET_CREATED`.

Režimas „neatsako 40 s“ vykdomas paskutinis, kad jo neužbaigti kreipiniai nepaveiktų kitų režimų.

**Paleidimas:**

```bash
cd backend/triage-service
./mvnw test -Preliability
```

Bandymas trunka apie 40 s. Rezultatų lentelė išvedama į konsolę ir įrašoma į `backend/triage-service/target/reliability-report.md`. Įprastas `./mvnw test` šio bandymo neleidžia.

## Faktiniai rezultatai

| Režimas | Lėčiausias pateikimas (ms) | Laikas, kol visi galutiniai (s) | Galutinės būsenos | Sukurta užklausų |
|---|---|---|---|---|
| HTTP 503 | 8 | 0,3 | 10 × `FAILED` | 0 |
| Beprasmis atsakymas (HTTP 200) | 6 | 0,3 | 10 × `FAILED` | 0 |
| Neatsako 40 s | 5 | 30,1 | 10 × `FAILED` | 0 |
| Atkūrimas (paslauga vėl veikia) | – | – | `TICKET_CREATED` | 1 |

| Sėkmės kriterijus | Faktinis rezultatas | Išvada |
|---|---|---|
| Pateikimas < 500 ms | Lėčiausias 8 ms | Pasiektas |
| Visi galutiniai per 90 s | Ilgiausiai 30,1 s (laiko riba 30 s) | Pasiektas |
| Nesukurta nė viena užklausa | 0 | Pasiektas |
| Atkūrimas be paleidimo iš naujo | Kitas komentaras – `TICKET_CREATED` | Pasiektas |

**Pakartojamumas.** Po AI kliento pataisymo bandymas paleistas 21 kartą: 20 kartų visi kriterijai pasiekti su beveik tokiais pačiais skaičiais, 1 kartą nepavyko – režime „beprasmis atsakymas“ komentarai po 90 s tebebuvo `PENDING`. Priežastis nenustatyta; į bandymą pridėta diagnostika, kuri tokiu atveju išveda rūšiavimo gijų būsenas. Per 18 vėlesnių paleidimų klaida nepasikartojo.

## Ką rodo papildomi bandymai

**Gijų telkinio dydis lemia 2 kriterijų.** Paleidus tą patį bandymą su 2 rūšiavimo gijomis (`./mvnw test -Preliability -Dtriage.executor.threads=2`), režime „neatsako 40 s“ po 90 s 4 komentarai iš 10 tebebuvo `PENDING`: neatsakantys kreipiniai apdorojami po du, kiekvienas trunka 30 s, todėl visiems reikia apie 150 s. Pateikimas ir tada liko greitas – tai užtikrina išsaugojimas prieš kreipiantis į AI.

**Tikras AI paslaugos sutrikimas.** Kai „Hugging Face“ paskyroje baigėsi nemokami kreditai, paslauga į kiekvieną kreipinį atsakė `402 Payment Required`. Sistema elgėsi taip pat kaip bandyme: 6 komentarai priimti per 5–42 ms, visi gavo būseną `FAILED`, užklausų nesukurta.

## Ribojimai

- Jei programa sustabdoma rūšiavimo metu, komentaras lieka `PENDING` – automatinis atkūrimas paleidžiant į apimtį neįtrauktas (kaip numatyta I etape).
- Nepavykę komentarai automatiškai nekartojami.
- Vienas iš 21 paleidimo nepavyko dėl nenustatytos priežasties (žr. aukščiau).
