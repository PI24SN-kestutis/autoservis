# Autoservisas

[![CI](https://github.com/PI24SN-kestutis/autoservis/actions/workflows/ci.yml/badge.svg)](https://github.com/PI24SN-kestutis/autoservis/actions/workflows/ci.yml)

Autoserviso remonto užsakymų ir rezervacijų valdymo sistema (Programinės įrangos testavimo projektas, 2026).

**Autorius:** Kęstutis Skrebė, PI24SN (kūrimas, testavimas, CI/CD, dokumentacija).

> Projektas kuriamas. Paruošta verslo logika su Unit testais ir CI pipeline; duomenų bazė ir vartotojo sąsaja dar kuriamos.

## Verslo taisyklės

| Sritis | Taisyklė |
|---|---|
| Sąmata | Eilutė = kiekis × kaina, apvalinama iki centų (half up) |
| Nuolaida | Tik darbams: 3–9 baigti vizitai – 5 %, 10 ir daugiau – 10 % |
| PVM | 21 % nuo sumos po nuolaidos |
| Užsakymo būsenos | `REGISTERED → IN_PROGRESS → COMPLETED → DELIVERED`; atšaukti galima tik `REGISTERED` |
| Užsakymo eilutės | Keičiamos tik `REGISTERED` ir `IN_PROGRESS`; be eilučių užsakymo užbaigti negalima |
| Juodasis sąrašas | Pagal valstybinį numerį arba savininko telefoną; priežastis privaloma |
| Juodojo sąrašo lygiai | `WARNING` – įspėjama, `BLOCKED` – užsakymas neregistruojamas; galioja griežčiausias |
| Juodojo sąrašo galiojimas | Nuo sukūrimo iki pabaigos datos imtinai; pašalinti įrašai lieka istorijoje |

## Reikalingos versijos

- JDK 21
- Maven atskirai diegti nereikia: naudojamas Maven Wrapper (Maven 3.9.16)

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
./mvnw test      # unit tests only
./mvnw verify    # unit + integration tests, coverage report and coverage check (min. 80 %)
```

Padengimo ataskaita: `target/site/jacoco/index.html`.

Windows PowerShell aplinkoje vietoje `./mvnw` rašykite `.\mvnw.cmd`.
