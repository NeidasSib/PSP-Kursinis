# Komentarų pavertimas pagalbos užklausomis (Comment to Ticket Triage)

Programų sistemų projektavimo kursinis darbas.

Sistema skirta nedidelio programinio produkto palaikymo komandai: ji automatiškai atrenka, kurie naudotojų komentarai turi tapti pagalbos užklausomis, ir užpildo užklausos pavadinimą, kategoriją, prioritetą bei santrauką. Sistema palaiko kelis klientus (organizacijas): kiekvienas mato tik savo komentarus ir užklausas.

## Dokumentai

- [I dalis: projektavimo dokumentas](docs/1-etapo-projektavimo-dokumentas.md)
- [III dalis: architektūros dokumentas](docs/3-etapo-architekturos-dokumentas.md)
- [III dalis: kokybės atributo (patikimumo) bandymas ir rezultatai](docs/3-etapo-patikimumo-bandymas.md)
- [III dalis: AI kokybės vertinimas (papildomi balai)](docs/3-etapo-ai-vertinimas.md)

## Struktūra

```
docker-compose.yml           Visa sistema: PostgreSQL ir API konteineriai
.env.example                 Konfigūracijos pavyzdys be tikrų raktų ir slaptažodžių
backend/triage-service/      Spring Boot REST API
  Dockerfile                 API konteinerio vaizdas
  src/main/java/org/neidas/triage/
    triage/                  Pagrindinis modulis: TriageService ir jo taisyklės
    ai/                      AiClient sąsaja ir klientas (Hugging Face arba LM Studio)
    controller/ service/     REST valdikliai ir servisai (klientų atskyrimas)
    model/ repository/ dto/  Duomenų modelis, prieiga prie DB, API objektai
  src/main/resources/
    application.properties   Konfigūracija (reikšmės imamos iš aplinkos kintamųjų)
    static/                  Naršyklės sąsaja: index.html, app.js, styles.css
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
| AI paslauga | „Hugging Face“ raktas **arba** „LM Studio“ 0.3+ su įkeltu modeliu | Reikia tik tikram AI veikimui; testams nereikia |

## Konfigūracija

Visa konfigūracija perduodama aplinkos kintamaisiais. Juos patogiausia įrašyti į `.env` failą repozitorijos šaknyje:

```bash
cp .env.example .env
```

| Kintamasis | Paskirtis |
|---|---|
| `AI_PROVIDER` | Kuri AI paslauga naudojama: `huggingface` (numatytoji) arba `lmstudio` |
| `HF_API_KEY` | „Hugging Face“ prieigos raktas (<https://huggingface.co/settings/tokens>, leidimas *Make calls to Inference Providers*) |
| `HF_MODEL` | „Hugging Face“ modelis (numatytasis `meta-llama/Llama-3.1-8B-Instruct`) |
| `LMSTUDIO_MODEL` | „LM Studio“ modelio identifikatorius (numatytasis `prism-ml/bonsai-27b`) |
| `LMSTUDIO_URL` | „LM Studio“ serverio adresas; reikia tik paleidžiant be Docker (`http://localhost:1234/v1/chat/completions`) |
| `JWT_SECRET` | Prisijungimo žetonų (JWT) pasirašymo raktas, ne trumpesnis nei 32 simboliai. **Privalomas** |
| `JWT_LIFETIME` | Kiek laiko galioja žetonas (numatytasis `1h`) |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Duomenų bazės pavadinimas ir prisijungimo duomenys |
| `API_PORT` | Kompiuterio prievadas, kuriuo pasiekiamas API (numatytasis `8080`) |

Failas `.env` į repozitoriją nekeliamas. „Docker Compose“ jį perskaito automatiškai ir perduoda reikšmes konteineriams (`docker-compose.yml`, `environment` skiltys). API konteineris duomenų bazės adresą gauna kintamuoju `DB_URL`, AI raktą – `HF_API_KEY`, žetonų raktą – `JWT_SECRET`. Paleidžiant be Docker, `.env` failą perskaito pati programa.

Be rakto sistema pasileidžia, tačiau kiekvienas naujas komentaras gauna būseną `FAILED` – taip galima parodyti AI paslaugos nepasiekiamumo atvejį.

### AI paslaugos pasirinkimas

Abi paslaugos naudoja tą patį pokalbio (*chat completions*) API formatą, todėl jas aptarnauja ta pati klasė `ChatCompletionsClient`; skiriasi tik nustatymai (`application.properties`, `ai.providers.*`).

- **Hugging Face** (`AI_PROVIDER=huggingface`): reikia `HF_API_KEY` ir paskyroje esančių „Inference Providers“ kreditų.
- **LM Studio** (`AI_PROVIDER=lmstudio`): modelis veikia šiame kompiuteryje, raktas nereikalingas. LM Studio programoje įkelkite modelį ir paleiskite serverį (*Developer* skiltis, prievadas 1234), arba komandomis `lms server start` ir `lms load prism-ml/bonsai-27b`. Docker konteineris serverį pasiekia adresu `host.docker.internal`. „Mąstantiems“ modeliams siunčiama `reasoning_effort: none`, kad atsakytų iškart. Modelį verta įkelti prieš demonstraciją – pirmasis kreipinys su neįkeltu modeliu gali užtrukti ilgiau nei 30 s laiko riba.

## Paleidimas

```bash
docker compose up --build
```

Naršyklės sąsaja ir API veikia adresu `http://localhost:8080`. Pirmą kartą paleidžiant duomenų bazės schema ir pavyzdiniai duomenys sukuriami automatiškai, o vėliau duomenys išlieka tarp paleidimų. Sustabdyti: `docker compose down`; išvalyti duomenų bazę ir pradėti iš naujo: `docker compose down -v`.

**Be Docker** (naudojama H2 duomenų bazė atmintyje, duomenys neišlieka):

```bash
cd backend/triage-service
./mvnw spring-boot:run
```

„Windows“ sistemoje vietoje `./mvnw` naudokite `mvnw.cmd`.

### Naršyklės sąsaja

Atidarykite `http://localhost:8080` ir prisijunkite vienu iš pavyzdinių naudotojų. Sąsaja – vienas statinis puslapis (`src/main/resources/static`), kurį pateikia tas pats serveris; ji naudoja tik žemiau aprašytą REST API:

- komentaro forma (`POST /comments`) – komentaras iškart atsiranda sąraše su būsena „Apdorojama“;
- komentarų ir užklausų sąrašai, kurie atnaujinami kas 2 s, kol rūšiavimas baigiasi;
- užklausos prioriteto keitimas sąraše (`PATCH /tickets/{id}`);
- organizacijos nustatymai (`PUT /settings`): darbuotojui serveris atsako `403`, ir sąsaja tai parodo.

Visas teisių ir organizacijos patikras atlieka serveris; sąsaja tik rodo jo atsakymus. Žetonas laikomas naršyklės skirtuko atmintyje (`sessionStorage`).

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
| `TenantIsolationTest` | Klientų duomenų atskyrimą: prisijungęs vienos organizacijos naudotojas negali perskaityti kitos organizacijos komentarų ir užklausų, net nurodęs jų identifikatorius ar kito kliento ID užklausoje |
| `TenantSettingsTest` | Roles ir kliento nustatymus: `AGENT` negali keisti nustatymų (`403`), `ADMIN` gali; tas pats komentaras Acme ir Globex organizacijose gauna skirtingą prioritetą |
| `TicketUpdateTest` | Užklausos keitimą: savos organizacijos užklausą pakeisti galima, kitos organizacijos – ne (`404`, įrašas nepakinta) |
| `FeaturePriorityRuleTest` | 5 taisyklę atskirai nuo likusio modulio |
| `BillingPriorityRuleTest`, `BillingPriorityRuleApiTest` | 7 taisyklę: atskirai ir per visą programą (naują taisyklę pagrindinis modulis pritaiko be pakeitimų, 5 taisyklė veikia kaip anksčiau) |
| `ChatCompletionsClientTest` | AI klientą su abiem paslaugomis: „Hugging Face“ siunčiamas raktas, „LM Studio“ – be rakto ir su `reasoning_effort: none`; be privalomo rakto paslauga nekviečiama; klaida grąžina „nėra rezultato“ |
| `WebPageTest` | Naršyklės sąsajos failai pasiekiami be prisijungimo, o duomenys – tik su žetonu |
| `AuthTest` | Prisijungimą: teisingi duomenys grąžina žetoną su organizacija ir role, neteisingi – `401`; užklausa be žetono ar su suklastotu žetonu atmetama |

### Kokybės atributo bandymas

Patikimumo bandymas (`AiOutageReliabilityTest`) paleidžia visą programą, AI paslaugą pakeičia „WireMock“ imitacija ir trimis gedimo režimais (HTTP 503, beprasmis atsakymas, neatsako 40 s) vienu metu pateikia po 10 komentarų. Trunka apie 40 s, todėl įprastame `./mvnw test` neleidžiamas:

```bash
cd backend/triage-service
./mvnw test -Preliability
```

Rezultatai išvedami į konsolę ir `target/reliability-report.md`. Sėkmės kriterijai, sąlygos ir faktiniai rezultatai – [docs/3-etapo-patikimumo-bandymas.md](docs/3-etapo-patikimumo-bandymas.md).

### AI kokybės vertinimas

`AiQualityEvaluationTest` 30 ranka sužymėtų komentarų (`src/test/resources/ai-eval/comments.tsv`) apdoroja tikru modeliu per pagrindinį modulį ir palygina rezultatą su žymomis. Naudojama `.env` nurodyta AI paslauga, todėl ji turi veikti (pvz., „LM Studio“ serveris su įkeltu modeliu). Pagal nutylėjimą rinkinys apdorojamas 3 kartus:

```bash
cd backend/triage-service
./mvnw test -Pai-eval
./mvnw test -Pai-eval -Dai.eval.runs=1   # vienas kartas
```

Rezultatai išvedami į konsolę ir `target/ai-eval-report.md`. Kriterijai ir faktiniai rezultatai – [docs/3-etapo-ai-vertinimas.md](docs/3-etapo-ai-vertinimas.md).

## Pagrindinis modulis

`TriageService` kiekvienam komentarui nustato galutinę būseną: `TICKET_CREATED`, `NO_TICKET` arba `FAILED`. Taisyklės (pagal projektavimo dokumentą):

| Taisyklė | Kur įgyvendinta |
|---|---|
| 1. Įvesties tikrinimas (1–500 simbolių, ne tuščias) | `CommentRequest` |
| 2. Manipuliavimo frazių šalinimas, komentaras tarp `<comment>` žymių | `TriagePromptBuilder` |
| 3. Sprendimo `TICKET` / `NO_TICKET` atpažinimas, kitaip `FAILED` | `TriageResponseParser.parseDecision` |
| 4. Kategorijos ir prioriteto tikrinimas; be pavadinimo ir santraukos – `FAILED` | `TriageResponseParser.parseTicket` |
| 5. `FEATURE` užklausos prioritetą nustato organizacijos nustatymas `featurePriority` (numatytasis `LOW`), nepriklausomai nuo AI pasiūlymo | `FeaturePriorityRule` (taikoma per `TicketRule` sąsają) |
| 6. AI klaida ar laiko riba (5 s / 30 s) – `FAILED` | `ChatCompletionsClient`, `TriageService` |
| 7. `BILLING` užklausa negauna `LOW` prioriteto: `LOW` pakeičiamas į `MEDIUM` (pridėta III etape kaip plečiamumo bandymas) | `BillingPriorityRule` (taikoma per `TicketRule` sąsają) |

Komentaras išsaugomas iškart (būsena `PENDING`), o rūšiavimas vyksta fone. Verslo taisyklės, taikomos užklausai prieš ją išsaugant, yra atskiros `TicketRule` sąsajos realizacijos: `TriageService` jas visas pritaiko iš eilės, todėl naują taisyklę galima pridėti nauja klase, nekeičiant esamų.

## Prisijungimas ir klientai (multitenancy)

Naudotojas prisijungia (`POST /auth/login`) ir gauna pasirašytą JWT žetoną. Visose kitose užklausose žetonas siunčiamas antrašte `Authorization: Bearer <žetonas>`. Žetone yra naudotojo organizacija (`tenant_id`) ir rolė (`ADMIN` arba `AGENT`); serveris juos ima tik iš patikrinto žetono, o ne iš užklausos kelio, parametrų ar antraščių. Serveris nesaugo sesijų, todėl kiekvieną užklausą gali aptarnauti bet kuris API procesas.

Kiekvienas komentaras ir užklausa turi `tenantId`, o visos duomenų bazės užklausos filtruojamos pagal prisijungusio naudotojo organizaciją. Todėl kitos organizacijos įrašas grąžina `404`, užklausa be žetono ar su netinkamu žetonu – `401`. Pagalbos užklausa visada priskiriama tai pačiai organizacijai kaip jos komentaras.

**Rolės.** `AGENT` pateikia ir peržiūri komentarus, peržiūri ir keičia užklausas. `ADMIN` gali tą patį ir dar keisti organizacijos nustatymus (`PUT /settings`); `AGENT` šiam veiksmui gauna `403 Forbidden`. Rolė tikrinama serveryje (`@PreAuthorize` metode `SettingsController.updateSettings`).

**Kliento nustatymai.** Kiekviena organizacija turi nustatymą `featurePriority` – kokį prioritetą gauna `FEATURE` kategorijos užklausos (numatytasis `LOW`). Jį naudoja pagrindinis modulis (`FeaturePriorityRule`), todėl pakeitus nustatymą vienoje organizacijoje, tas pats komentaras joje gauna kitą prioritetą, o kitoje organizacijoje niekas nepasikeičia. Nustatymai saugomi duomenų bazėje.

## Pavyzdiniai duomenys

Įkeliami pirmą kartą paleidžiant sistemą (`db/migration/V2__sample_data.sql`, `V3__users.sql`):

| Organizacija | `tenantId` | Naudotojai (slaptažodis visiems `demo1234`) | Komentarai | Užklausos |
|---|---|---|---|---|
| Acme Software | 1 | `admin@acme.test` (`ADMIN`), `agent@acme.test` (`AGENT`) | 1–3 | 1 (`BUG`, `HIGH`), 2 (`FEATURE`, `LOW`) |
| Globex Apps | 2 | `admin@globex.test` (`ADMIN`), `agent@globex.test` (`AGENT`) | 4–5 | 3 (`BILLING`, `HIGH`) |

## API

Visiems keliams, išskyrus `POST /auth/login` ir naršyklės sąsajos failus, reikia antraštės `Authorization: Bearer <žetonas>`.

| Metodas ir kelias | Aprašymas |
|---|---|
| `POST /auth/login` | Prisijungti `{"email": "...", "password": "..."}`; grąžina `accessToken`, organizaciją ir rolę |
| `GET /me` | Prisijungęs naudotojas, jo organizacija ir rolė |
| `POST /comments` | Pateikti komentarą `{"text": "..."}`; atsakymas `202` su būsena `PENDING` |
| `GET /comments` | Organizacijos komentarai su būsenomis (puslapiais: `?page=0&size=10`) |
| `GET /comments/{id}` | Vienas organizacijos komentaras |
| `GET /tickets` | Organizacijos užklausos (puslapiais) |
| `GET /tickets/{id}` | Viena organizacijos užklausa |
| `PATCH /tickets/{id}` | Pakeisti savos organizacijos užklausos prioritetą `{"priority": "HIGH"}` |
| `GET /settings` | Organizacijos nustatymai |
| `PUT /settings` | Pakeisti nustatymus `{"featurePriority": "MEDIUM"}`; tik `ADMIN` |

## Demonstravimo žingsniai

Paleidus sistemą su veikiančia AI paslauga (`docker compose up --build`, žr. „AI paslaugos pasirinkimas“). Tuos pačius veiksmus galima atlikti ir naršyklės sąsajoje `http://localhost:8080`; žemiau – `curl` komandos:

1. Prisijungti kaip Acme darbuotojas ir išsaugoti žetoną:
   ```bash
   ACME=$(curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" -d '{"email": "agent@acme.test", "password": "demo1234"}' | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
   curl localhost:8080/me -H "Authorization: Bearer $ACME"
   ```
2. Pagrindinis scenarijus – pateikti klaidos pranešimą:
   ```bash
   curl -X POST localhost:8080/comments -H "Authorization: Bearer $ACME" -H "Content-Type: application/json" -d '{"text": "The app crashes after login."}'
   ```
   Atsakymas iškart grąžina `"triageStatus": "PENDING"` ir komentaro `id` (švarioje duomenų bazėje pirmas naujas komentaras gauna `6`). Po kelių sekundžių:
   ```bash
   curl localhost:8080/comments/6 -H "Authorization: Bearer $ACME"
   curl localhost:8080/tickets -H "Authorization: Bearer $ACME"
   ```
   Komentaras turi būseną `TICKET_CREATED`, o sąraše yra nauja `BUG` užklausa.
3. Užklausos nereikia: pateikite `{"text": "Great app, love it!"}` – būsena `NO_TICKET`, nauja užklausa nesukuriama.
4. Taisyklių konfliktas: pateikite `{"text": "Love the app, but please add dark mode"}` – užklausa `FEATURE` su prioritetu `LOW`.
5. Netinkama įvestis: pateikite `{"text": "   "}` arba ilgesnį nei 500 simbolių tekstą – `400 Bad Request`.
6. AI klaida: sustabdykite LM Studio serverį (`lms server stop`) arba, naudodami „Hugging Face“, pašalinkite `HF_API_KEY` reikšmę iš `.env` ir paleiskite sistemą iš naujo. Pateiktas komentaras gauna būseną `FAILED`, užklausa nesukuriama. Vėl paleidus LM Studio serverį, kitas komentaras apdorojamas be sistemos paleidimo iš naujo.
7. Klientų atskyrimas – Globex darbuotojas bando perskaityti Acme užklausą, nurodęs jos ID:
   ```bash
   GLOBEX=$(curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" -d '{"email": "agent@globex.test", "password": "demo1234"}' | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
   curl -i localhost:8080/tickets/1 -H "Authorization: Bearer $GLOBEX"
   ```
   Atsakymas `404 Not Found`; `curl localhost:8080/tickets -H "Authorization: Bearer $GLOBEX"` grąžina tik Globex užklausą. Be žetono (`curl -i localhost:8080/tickets`) – `401 Unauthorized`.
   Pakeisti kitos organizacijos užklausą taip pat nepavyksta – `404`, įrašas nepakinta:
   ```bash
   curl -i -X PATCH localhost:8080/tickets/1 -H "Authorization: Bearer $GLOBEX" -H "Content-Type: application/json" -d '{"priority": "LOW"}'
   ```
8. Rolės – Globex darbuotojas (`AGENT`) bando pakeisti nustatymus ir gauna `403`, administratorius (`ADMIN`) – `200`:
   ```bash
   curl -i -X PUT localhost:8080/settings -H "Authorization: Bearer $GLOBEX" -H "Content-Type: application/json" -d '{"featurePriority": "MEDIUM"}'
   GLOBEX_ADMIN=$(curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" -d '{"email": "admin@globex.test", "password": "demo1234"}' | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
   curl -X PUT localhost:8080/settings -H "Authorization: Bearer $GLOBEX_ADMIN" -H "Content-Type: application/json" -d '{"featurePriority": "MEDIUM"}'
   ```
9. Kliento nustatymo poveikis – abiejose organizacijose pateikite tą patį komentarą `{"text": "Love the app, but please add dark mode"}` (su `$ACME` ir `$GLOBEX` žetonais). Acme užklausa gauna `FEATURE` / `LOW`, Globex – `FEATURE` / `MEDIUM`. `GET /settings` Acme organizacijoje vis dar rodo `LOW`.
