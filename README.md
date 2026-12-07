# Komentarų pavertimas pagalbos užklausomis (Comment to Ticket Triage)

Programų sistemų projektavimo kursinis darbas.

Sistema skirta nedidelio programinio produkto palaikymo komandai: ji automatiškai atrenka, kurie naudotojų komentarai turi tapti pagalbos užklausomis, ir užpildo užklausos pavadinimą, kategoriją, prioritetą bei santrauką. Sistema palaiko kelis klientus (organizacijas): kiekvienas mato tik savo komentarus ir užklausas.

## Dokumentai

- [I dalis: projektavimo dokumentas](docs/1-etapo-projektavimo-dokumentas.md)

## Struktūra

```
docker-compose.yml           Visa sistema: PostgreSQL ir API konteineriai
.env.example                 Konfigūracijos pavyzdys be tikrų raktų ir slaptažodžių
backend/triage-service/      Spring Boot REST API
  Dockerfile                 API konteinerio vaizdas
  src/main/java/org/neidas/triage/
    triage/                  Pagrindinis modulis: TriageService ir jo taisyklės
    ai/                      AiClient sąsaja ir Hugging Face klientas
    controller/ service/     REST valdikliai ir servisai (klientų atskyrimas)
    model/ repository/ dto/  Duomenų modelis, prieiga prie DB, API objektai
  src/main/resources/
    application.properties   Konfigūracija (reikšmės imamos iš aplinkos kintamųjų)
    db/migration/            Duomenų bazės schema ir pavyzdiniai duomenys (Flyway)
  pom.xml, mvnw              Maven projektas ir paleidimo skriptas
```

## Reikalingi įrankiai

| Įrankis | Versija | Pastaba |
|---|---|---|
| Docker su Docker Compose | Docker 28, Compose v2 | Pagrindinis paleidimo būdas |
| JDK | 25 | Tik paleidžiant be Docker ir testams |
| Maven | 3.9.15 | Atskirai diegti nereikia, naudojamas `mvnw` (Maven Wrapper) |
| Spring Boot | 4.0.4 | Atsiunčiama automatiškai |
| PostgreSQL | 17 | Paleidžiama konteineryje; testuose ir be Docker naudojama H2 atmintyje |
| Hugging Face API raktas | – | Reikia tik tikram AI veikimui; testams nereikia |

## Konfigūracija

Visa konfigūracija perduodama aplinkos kintamaisiais. Juos patogiausia įrašyti į `.env` failą repozitorijos šaknyje:

```bash
cp .env.example .env
```

| Kintamasis | Paskirtis |
|---|---|
| `HF_API_KEY` | „Hugging Face“ prieigos raktas (<https://huggingface.co/settings/tokens>, leidimas *Make calls to Inference Providers*) |
| `HF_MODEL` | Naudojamas modelis (numatytasis `meta-llama/Llama-3.1-8B-Instruct`) |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Duomenų bazės pavadinimas ir prisijungimo duomenys |
| `API_PORT` | Kompiuterio prievadas, kuriuo pasiekiamas API (numatytasis `8080`) |

Failas `.env` į repozitoriją nekeliamas. „Docker Compose“ jį perskaito automatiškai ir perduoda reikšmes konteineriams (`docker-compose.yml`, `environment` skiltys). API konteineris duomenų bazės adresą gauna kintamuoju `DB_URL`, raktą – `HF_API_KEY`.

Be rakto sistema pasileidžia, tačiau kiekvienas naujas komentaras gauna būseną `FAILED` – taip galima parodyti AI paslaugos nepasiekiamumo atvejį.

## Paleidimas

```bash
docker compose up --build
```

API veikia adresu `http://localhost:8080`. Pirmą kartą paleidžiant duomenų bazės schema ir pavyzdiniai duomenys sukuriami automatiškai, o vėliau duomenys išlieka tarp paleidimų. Sustabdyti: `docker compose down`; išvalyti duomenų bazę ir pradėti iš naujo: `docker compose down -v`.

**Be Docker** (naudojama H2 duomenų bazė atmintyje, duomenys neišlieka):

```bash
cd backend/triage-service
./mvnw spring-boot:run
```

„Windows“ sistemoje vietoje `./mvnw` naudokite `mvnw.cmd`.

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
| 6. AI klaida ar laiko riba (5 s / 30 s) – `FAILED` | `HuggingFaceClient`, `TriageService` |

Komentaras išsaugomas iškart (būsena `PENDING`), o rūšiavimas vyksta fone.

## Klientai (multitenancy)

Kiekvienas komentaras ir užklausa turi `tenantId`. Užklausose prie komentarų ir užklausų klientas nurodomas antrašte `X-Tenant-Id`. Visos duomenų bazės užklausos filtruojamos pagal klientą servisų ir repozitorijų lygmeniu, todėl kito kliento įrašas grąžina `404`. Užklausa be antraštės grąžina `400`, o su nežinomu klientu – `404`. Pagalbos užklausa visada priskiriama tam pačiam klientui kaip jos komentaras.

## Pavyzdiniai duomenys

Įkeliami pirmą kartą paleidžiant sistemą (`db/migration/V2__sample_data.sql`):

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
   Atsakymas iškart grąžina `"triageStatus": "PENDING"` ir komentaro `id` (švarioje duomenų bazėje pirmas naujas komentaras gauna `6`). Po kelių sekundžių:
   ```bash
   curl localhost:8080/comments/6 -H "X-Tenant-Id: 1"
   curl localhost:8080/tickets -H "X-Tenant-Id: 1"
   ```
   Komentaras turi būseną `TICKET_CREATED`, o sąraše yra nauja `BUG` užklausa.
3. Užklausos nereikia: pateikite `{"text": "Great app, love it!"}` – būsena `NO_TICKET`, nauja užklausa nesukuriama.
4. Taisyklių konfliktas: pateikite `{"text": "Love the app, but please add dark mode"}` – užklausa `FEATURE` su prioritetu `LOW`.
5. Netinkama įvestis: pateikite `{"text": "   "}` arba ilgesnį nei 500 simbolių tekstą – `400 Bad Request`.
6. AI klaida: sustabdykite programą, pašalinkite raktą iš `.env`, paleiskite iš naujo ir pateikite komentarą – būsena `FAILED`, užklausa nesukuriama.
7. Klientų atskyrimas – klientas 2 bando perskaityti kliento 1 užklausą:
   ```bash
   curl -i localhost:8080/tickets/1 -H "X-Tenant-Id: 2"
   ```
   Atsakymas `404 Not Found`; `curl localhost:8080/tickets -H "X-Tenant-Id: 2"` grąžina tik kliento 2 užklausą.
