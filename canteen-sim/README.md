# Canteen Simulation (Java)

Jednoduchá simulace systému hromadné obsluhy pro jídelnu.

- Jedna fronta, N míst k sezení (výchozí 30)
- Příchody: pevně každé 2 s (základ)
- Obsluha: polévka (3-5 s, 40%), hlavní jídlo (7-20 s, 100%), dezert (1-3 s, 60%)
- Varianty:
  - 1a: exponenciální příchody, normální doby jídel

Běh:

```bash
# Build
javac -d out $(find src -name "*.java")

# Run (základní varianta)
java -cp out sim.Main --seats 30 --duration 60

# Varianta 1a
java -cp out sim.Main --seats 30 --duration 60 --arrivals exp --service normal
```

Parametry:
- `--seats <num>`: počet míst (default 30)
- `--duration <sec>`: doba simulace v sekundách (default 60)
- `--arrivals [fixed|exp]`: režim příchodů (default fixed)
- `--service [uniform|normal]`: režim dob jídel (default uniform)
- `--seed <long>`: seed pro RNG

## Gradle / IntelliJ IDEA

- Otevři složku projektu `canteen-sim` v IntelliJ IDEA jako **Gradle projekt** (detekuje `build.gradle`).
- Spuštění z Gradlu:

```bash
# spuštění aplikace
./gradlew run --args='--seats 30 --duration 60'   # pokud je wrapper dostupný
# nebo pomocí lokálního Gradlu
gradle run --args='--seats 30 --duration 60'
```

- Ruční běh bez Gradlu:

```bash
./run.sh --seats 30 --duration 60
```