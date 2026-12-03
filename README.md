# Autoservisas

[![CI](https://github.com/PI24SN-kestutis/autoservis/actions/workflows/ci.yml/badge.svg)](https://github.com/PI24SN-kestutis/autoservis/actions/workflows/ci.yml)

Autoserviso remonto užsakymų valdymo sistema su juoduoju sąrašu ir keturiomis rolėmis (Programinės įrangos testavimo projektas, 2026).

## Komanda ir atsakomybės

| Narys | Atsakomybė |
|---|---|
| Kęstutis Skrebė, PI24SN | Visa kūrimas, testavimas, CI/CD, dokumentacija (projektą atlieka vienas studentas) |

## Sistemos aprašymas

Sistema padeda autoservisui registruoti remonto užsakymus, skaičiuoti sąmatas, valdyti nepageidaujamų klientų (juodąjį) sąrašą ir atskirti teises pagal roles:
`autoserviso.meistras`, `auto.savininkas`, `autoserviso.vadovas`, `sistemos.administratorius`.
Roles ir scenarijai: [docs/business-plan.md](docs/business-plan.md). Kokybės strategija: [QUALITY_STRATEGY.md](QUALITY_STRATEGY.md).

### Verslo taisyklės

| Sritis | Taisyklė |
|---|---|
| Sąmata | Eilutė = kiekis × kaina, apvalinama iki centų (half up) |
| Nuolaida | Tik darbams: 3–9 baigti vizitai – 5 %, 10 ir daugiau – 10 % |
| PVM | 21 % nuo sumos po nuolaidos |
| Užsakymo būsenos | `REGISTERED → IN_PROGRESS → COMPLETED → DELIVERED`; atšaukti galima tik `REGISTERED` |
| Užsakymo eilutės | Keičiamos tik `REGISTERED` ir `IN_PROGRESS`; be eilučių užbaigti negalima |
| Juodasis sąrašas | Pagal valstybinį numerį arba savininko telefoną; priežastis privaloma |
| Juodojo sąrašo lygiai | `WARNING` – įspėjama, `BLOCKED` – užsakymas neregistruojamas; galioja griežčiausias |
| Teisės | Matrica rolė × veiksmas su „tik savo“ apribojimu (`AccessPolicy`) |

## Reikalingos versijos

- JDK 21
- Maven atskirai diegti nereikia: naudojamas Maven Wrapper (Maven 3.9.16)
- Spring Boot 4.1.3, JUnit 5, JaCoCo 0.8.15

## Priklausomybių įdiegimas

```bash
./mvnw dependency:go-offline
```

## Programos paleidimas

```bash
./mvnw spring-boot:run
```

Atverkite <http://localhost:8080>.

## Testai ir padengimo ataskaita

```bash
./mvnw test      # tik Unit testai
./mvnw verify    # Unit + integraciniai testai, padengimo ataskaita ir patikra (min. 80 %)
```

Padengimo ataskaita: `target/site/jacoco/index.html`.
Windows PowerShell aplinkoje vietoje `./mvnw` rašykite `.\mvnw.cmd`.

## CI/CD įrodymas

Pipeline: [.github/workflows/ci.yml](.github/workflows/ci.yml) – veikia per `push` ir `pull_request`.
Paskutinis sėkmingas vykdymas: [Actions](https://github.com/PI24SN-kestutis/autoservis/actions/workflows/ci.yml) (ženkliukas viršuje rodo dabartinę būseną).

![CI vykdymų istorija – visi 4 vykdymai sėkmingi](docs/ci-proof.png)

Paskutinis sėkmingas vykdymas: CI #4, commit `c36c282`, 2026-12-03.
