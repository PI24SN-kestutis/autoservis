# Autoservisas

Autoserviso remonto užsakymų ir rezervacijų valdymo sistema (Programinės įrangos testavimo projektas, 2026).

**Autorius:** Kęstutis Skrebė, PI24SN (kūrimas, testavimas, CI/CD, dokumentacija).

> Projektas kuriamas. Šiuo metu paruoštas karkasas ir CI pipeline.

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
