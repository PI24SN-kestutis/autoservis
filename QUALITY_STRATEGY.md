# Kokybės strategija – Autoservisas

Autorius: Kęstutis Skrebė, PI24SN (vienas studentas: reikalavimas ≥ 70 % padengimo arba ≥ 20 prasmingų Unit testų).
Mūsų slenkstis griežtesnis: CI nepraleidžia kodo, jei eilučių padengimas < **80 %** (JaCoCo, `jacoco.line.minimum`).

## 1. Rizika paremtas testavimas

Rizika = tikimybė, kad klaida atsiras × žala verslui. Testavimo pastangas skiriame ten, kur žala didžiausia.

| # | Kritinė dalis | Kodėl rizikinga | Kaip testuojama |
|---|---|---|---|
| 1 | **Sąmatos ir kainos skaičiavimas** (`EstimateCalculator`, `RepairLine`, `LoyaltyDiscount`) | Klaida tiesiogiai keičia pinigų sumą, kurią moka klientas; apvalinimo klaidos kaupiasi | Ribinių reikšmių analizė (nuolaida prie 2/3/9/10 vizitų, kaina 0, 0,01), parametrizuoti testai su tikslia `BigDecimal` aritmetika, neigiami testai (neigiama kaina, kiekis ≤ 0, daugiau nei 2 skaitmenys po kablelio) |
| 2 | **Užsakymo gyvavimo ciklas** (`OrderStatus`, `RepairOrder`) | Neteisingas perėjimas (pvz., pristatyti nebaigtą užsakymą, keisti eilutes po užbaigimo) sugadina apskaitą ir klientui pateiktą sąskaitą | Būsenų perėjimų testavimas: kiekviena leidžiama ir kiekviena draudžiama pora, negalima užbaigti be eilučių, atšaukti galima tik iš `REGISTERED` |
| 3 | **Juodasis sąrašas ir prieigos teisės** (`BlacklistPolicy`, `BlacklistEntry`, `AccessPolicy`, `UserDirectory`) | Per griežta taisyklė praranda klientą, per laisva – įleidžia nepageidaujamą; per plačios teisės atveria svetimus duomenis ir verslo sprendimus | Visos teisių matricos langeliai (rolė × veiksmas), „tik savo“ nuosavybės atvejai, galiojimo datų ribos (imtinai), griežčiausio lygio parinkimas, numerio/telefono normalizavimas (`+370`, tarpai, brūkšneliai), paskutinio administratoriaus apsauga |

Papildomai mažesnės rizikos sritys (įvesties normalizavimas: `PlateNumber`, `PhoneNumber`) dengiamos Unit testais, nes nuo jų priklauso 3 rizika.

## 2. Testų piramidė

```
        /  UI / E2E  \        naršyklės E2E: tik rankinė demonstracija
       /--------------\
      /   API testai   \      MockMvc per REST API (`ApiIT`)
     /------------------\
    /   Integraciniai    \    Spring konteksto testai (`*IT`, Failsafe)
   /----------------------\
  /      Unit testai       \  dauguma, izoliuoti, be Spring ir be IO
 /--------------------------\
```

| Lygis | Įrankiai | Ką tikrina | Būklė |
|---|---|---|---|
| Unit (privaloma) | JUnit 5, AssertJ, parametrizuoti testai | Verslo logika `domain` pakete, be Spring ir duomenų bazės | Įgyvendinta, ~80 testų metodų, padengimas ~100 % domeno |
| Integraciniai | `@SpringBootTest` + MockMvc, `maven-failsafe-plugin` (`*IT`) | Ar aplikacija pasikelia ir atsako (pradinis puslapis, 404) | Įgyvendinta (`HomePageIT`) |
| API (pasirinktas papildomas lygis) | MockMvc (`ApiIT`) | REST taškai, rolės per `X-Role`, kodai 401 / 403 / 404 / 409 / 422 | Įgyvendinta |
| UI | MockMvc + Thymeleaf (`UiPagesIT`) | Puslapiai atsiveria, rolės matomumas, klaidų pranešimai, formų veiksmai | Įgyvendinta |
| E2E (naršyklė) | – | – | Nenaudojama: sąsaja minimali, rizika maža, demonstruojama rankiniu būdu |

Principas: kuo daugiau testų apačioje (greiti, pigūs, tikslūs), mažai viršuje (lėti, trapūs).

## 3. Testavimo technikos

Ribinių reikšmių analizė, ekvivalentiškumo klasės, būsenų perėjimų testavimas, neigiami testai, parametrizuoti testai.

## 4. Kokybės vartai CI

`./mvnw -B verify` kiekvieno `push` ir `pull_request` metu:
1. Kompiliacija ir Unit testai (Surefire).
2. Integraciniai testai (Failsafe).
3. JaCoCo ataskaita ir patikrinimas: eilučių padengimas < 80 % – build'as nepavyksta.
4. Padengimo suvestinė rodoma Actions santraukoje, ataskaita įkeliama kaip artefaktas `jacoco-report`.

Demonstracijai: šaka `demo/failing-test` (sąmoningai nepraeinantis testas) ir `demo/low-coverage` (kodas be testų) rodo, kaip CI sustabdo defektą.
