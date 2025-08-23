# Canteen Simulation (Parallel Programming, Java)

Jednoduchá konzolová simulace systému hromadné obsluhy: jedna fronta, více míst obsluhy (stoly). Příchody jsou periodické (základ) nebo exponenciální (varianta 1a). Doby obsluhy jsou rovnoměrné v intervalu (základ) nebo normální ořezané na interval (varianta 1a/1b).

## Teorie (stručně)
- **Model fronty**: M/G/c (základně deterministické/G/c). Jedna sdílená fronta, c paralelních obsluh (stolů).
- **Příchody**: deterministický interval 2 s (základ). Exponenciální mezičasy (M) u varianty 1a.
- **Obsluha**: 3 fáze – polévka (3–5 s), hlavní jídlo (7–20 s), dezert (1–3 s). 40 % polévka, 100 % hlavní, 60 % dezert.
- **Vytížení**: u každé stanice součet časů obsluhy / čas simulace.
- **Metriky**: čekání ve frontě, doba obsluhy, počet obsloužených.

## Mapování na aplikaci
- Vlákno `ArrivalGenerator` generuje zákazníky a vkládá je do sdílené `BlockingQueue`.
- `ServiceStation` (c vláken) odebírá zákazníky z fronty a simuluje fáze jídla (sleep).
- `Simulator` orchestrace běhu a agregace metrik.
- Logy: příchody, usazení, odchody, souhrn (prům. čekání, prům. obsluha, vytížení).

## Build a spuštění (bez Maven)
Protože v prostředí nemusí být Maven, projekt lze zkompilovat přímo pomocí `javac` a spustit `java`:

```bash
# Kompilace
find src/main/java -name "*.java" > sources.txt
javac -d out @sources.txt

# Spuštění (základ: konstantní příchody, rovnoměrné doby)
java -cp out cz.sim.canteen.Main --seats=30 --duration=30 --arrival=constant --service=uniform

# Varianta 1a: exponenciální příchody, normální doby
java -cp out cz.sim.canteen.Main --seats=30 --duration=30 --arrival=exponential --service=normal
```

## IntelliJ IDEA
- Otevřete jako Maven projekt (soubor `pom.xml`). Pokud Maven není v systému, IntelliJ používá integrovaný Maven wrapper.
- Hlavní třída: `cz.sim.canteen.Main`.

## Poznámky k variantám
- 1a: přepněte `--arrival=exponential --service=normal`.
- 1b: Poisson v pevných slotech a normální servis lze doplnit obdobně (není nutné pro základ).
- 2: Více front: rozšíření o víc `BlockingQueue` a směrování do nejkratší.