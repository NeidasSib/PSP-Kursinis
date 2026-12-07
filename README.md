# Komentarų pavertimas pagalbos užklausomis (Comment to Ticket Triage)

Programų sistemų projektavimo kursinis darbas.

Sistema skirta nedidelio programinio produkto palaikymo komandai: ji automatiškai atrenka, kurie naudotojų komentarai turi tapti pagalbos užklausomis, ir užpildo užklausos pavadinimą, kategoriją, prioritetą bei santrauką. Sistema palaiko kelis klientus (organizacijas): kiekvienas mato tik savo komentarus ir užklausas.

## Dokumentai

- [I dalis: projektavimo dokumentas](docs/1-etapo-projektavimo-dokumentas.md)

## Struktūra

```
backend/triage-service/      Spring Boot REST API
  src/main/java/org/neidas/triage/
    triage/                  Pagrindinis modulis: TriageService ir jo taisyklės
    ai/                      AiClient sąsaja ir AI paslaugos klientas
    controller/ service/     REST valdikliai ir servisai (klientų atskyrimas)
    model/ repository/ dto/  Duomenų modelis, prieiga prie DB, API objektai
  src/main/resources/
    application.properties   Konfigūracija
    data.sql                 Pavyzdiniai klientai ir duomenys
  .env.example               Konfigūracijos pavyzdys be tikro rakto
  pom.xml, mvnw              Maven projektas ir paleidimo skriptas
```

## Reikalingi įrankiai

| Įrankis | Versija | Pastaba |
|---|---|---|
| JDK | 25 | Pvz., OpenJDK 25.0.1 |
| Maven | 3.9.15 | Atskirai diegti nereikia, naudojamas `mvnw` (Maven Wrapper) |
| Spring Boot | 4.0.4 | Atsiunčiama automatiškai |
| H2 | duomenų bazė atmintyje | Atskirai diegti nereikia |
| AI paslauga | „Hugging Face“ raktas arba „LM Studio“ | Reikia tik tikram AI veikimui; testams nereikia |

## Konfigūracija

```bash
cd backend/triage-service
cp .env.example .env
```

Failas `.env` į repozitoriją nekeliamas. Programa jį skaito aplanke `backend/triage-service` arba repozitorijos šaknyje; reikšmes galima nurodyti ir aplinkos kintamaisiais.

AI paslauga pasirenkama kintamuoju `AI_PROVIDER`:

| `AI_PROVIDER` | Kas reikalinga | Kiti nustatymai |
|---|---|---|
| `huggingface` (numatytoji) | „Hugging Face“ prieigos raktas `HF_API_KEY=hf_...` (<https://huggingface.co/settings/tokens>, leidimas *Make calls to Inference Providers*) | `HF_MODEL` (numatytasis `meta-llama/Llama-3.1-8B-Instruct`) |
| `lmstudio` | Vietinis „LM Studio“ serveris (skiltis *Developer* → *Start server*, adresas `http://localhost:1234`) su įkeltu modeliu; rakto nereikia | `LMSTUDIO_MODEL` (numatytasis `prism-ml/bonsai-27b`), `LMSTUDIO_URL` |

Pvz., vietiniam modeliui `.env` faile: `AI_PROVIDER=lmstudio`. Pagrindinis modulis nuo pasirinkimo nepriklauso – jis naudoja tik `AiClient` sąsają.

Jei pasirinkta `huggingface`, bet rakto nėra, programa pasileidžia, tačiau kiekvienas naujas komentaras gauna būseną `FAILED` – taip galima parodyti AI paslaugos nepasiekiamumo atvejį.

## Paleidimas

```bash
cd backend/triage-service
./mvnw spring-boot:run
```

API veikia adresu `http://localhost:8080`. „Windows“ sistemoje vietoje `./mvnw` naudokite `mvnw.cmd`.

## Testai

```bash
cd backend/triage-service
./mvnw test
```

Rezultatai: `target/surefire-reports/`. Testai AI paslaugos nenaudoja – jos atsakymai imituojami, todėl rezultatai pakartojami.

| Testų klasė | Ką tikrina |
|---|---|
| `TriageServiceTest` | Projektavimo dokumento 3 skyriaus scenarijus: įprastą užklausą, „užklausos nereikia“, `FEATURE` prioriteto pakeitimą į `LOW`, trūkstamus laukus, neatpažintą atsakymą, manipuliavimo frazės pašalinimą, AI nepasiekiamumą |
| `TriageResponseParserTest` | AI atsakymo atpažinimą ir laukų tikrinimą (3 ir 4 taisyklės) |
| `CommentValidationTest` | Netinkamas komentaras grąžina HTTP 400, neišsaugomas ir AI nesiunčiamas (1 taisyklė) |
| `TenantIsolationTest` | Klientų duomenų atskyrimą: vienas klientas negali perskaityti kito kliento komentarų ir užklausų |

## Pagrindinis modulis

`TriageService` kiekvienam komentarui nustato galutinę būseną: `TICKET_CREATED`, `NO_TICKET` arba `FAILED`. Taisyklės (pagal projektavimo dokumentą):

| Taisyklė | Kur įgyvendinta |
|---|---|
| 1. Įvesties tikrinimas (1–500 simbolių, ne tuščias) | `CommentRequest` |
| 2. Manipuliavimo frazių šalinimas, komentaras tarp `<comment>` žymių | `TriagePromptBuilder` |
| 3. Sprendimo `TICKET` / `NO_TICKET` atpažinimas, kitaip `FAILED` | `TriageResponseParser.parseDecision` |
| 4. Kategorijos ir prioriteto tikrinimas; be pavadinimo ir santraukos – `FAILED` | `TriageResponseParser.parseTicket` |
| 5. `FEATURE` užklausos prioritetas visada `LOW` | `TriageService.applyPriorityRule` |
| 6. AI klaida ar laiko riba (5 s / 30 s) – `FAILED` | `ChatCompletionsClient`, `TriageService` |

Komentaras išsaugomas iškart (būsena `PENDING`), o rūšiavimas vyksta fone.

## Klientai (multitenancy)

Kiekvienas komentaras ir užklausa turi `tenantId`. Užklausose prie komentarų ir užklausų klientas nurodomas antrašte `X-Tenant-Id`. Visos duomenų bazės užklausos filtruojamos pagal klientą servisų ir repozitorijų lygmeniu, todėl kito kliento įrašas grąžina `404`. Užklausa be antraštės grąžina `400`, o su nežinomu klientu – `404`. Pagalbos užklausa visada priskiriama tam pačiam klientui kaip jos komentaras.

## Pavyzdiniai duomenys

Paleidžiant programą įkeliami iš `data.sql`:

| Klientas | `X-Tenant-Id` | Komentarai | Užklausos |
|---|---|---|---|
| Acme Software | 1 | 1–3 | 1 (`BUG`, `HIGH`), 2 (`FEATURE`, `LOW`) |
| Globex Apps | 2 | 4–5 | 3 (`BILLING`, `HIGH`) |

## API

| Metodas ir kelias | Aprašymas |
|---|---|
| `GET /tenants` | Klientų sąrašas |
| `POST /comments` | Pateikti komentarą `{"text": "..."}`; atsakymas `202` su būsena `PENDING` |
| `GET /comments` | Kliento komentarai su būsenomis (puslapiais: `?page=0&size=10`) |
| `GET /comments/{id}` | Vienas kliento komentaras |
| `GET /tickets` | Kliento užklausos (puslapiais) |
| `GET /tickets/{id}` | Viena kliento užklausa |

## Demonstravimo žingsniai

Paleidus programą su API raktu:

1. Klientų sąrašas:
   ```bash
   curl localhost:8080/tenants
   ```
2. Pagrindinis scenarijus – klientas 1 pateikia klaidos pranešimą:
   ```bash
   curl -X POST localhost:8080/comments -H "X-Tenant-Id: 1" -H "Content-Type: application/json" -d '{"text": "The app crashes after login."}'
   ```
   Atsakymas iškart grąžina `"triageStatus": "PENDING"` ir komentaro `id` (pirmas naujas komentaras gauna `6`). Po kelių sekundžių:
   ```bash
   curl localhost:8080/comments/6 -H "X-Tenant-Id: 1"
   curl localhost:8080/tickets -H "X-Tenant-Id: 1"
   ```
   Komentaras turi būseną `TICKET_CREATED`, o sąraše yra nauja `BUG` užklausa.
3. Užklausos nereikia: pateikite `{"text": "Great app, love it!"}` – būsena `NO_TICKET`, nauja užklausa nesukuriama.
4. Taisyklių konfliktas: pateikite `{"text": "Love the app, but please add dark mode"}` – užklausa `FEATURE` su prioritetu `LOW`.
5. Netinkama įvestis: pateikite `{"text": "   "}` arba ilgesnį nei 500 simbolių tekstą – `400 Bad Request`.
6. AI klaida: sustabdykite AI paslaugą (su `lmstudio` – „LM Studio“ serverį; su `huggingface` – pašalinkite raktą iš `.env` ir paleiskite programą iš naujo) ir pateikite komentarą – būsena `FAILED`, užklausa nesukuriama.
7. Klientų atskyrimas – klientas 2 bando perskaityti kliento 1 užklausą:
   ```bash
   curl -i localhost:8080/tickets/1 -H "X-Tenant-Id: 2"
   ```
   Atsakymas `404 Not Found`; `curl localhost:8080/tickets -H "X-Tenant-Id: 2"` grąžina tik kliento 2 užklausą.
