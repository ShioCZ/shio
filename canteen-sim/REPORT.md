# Programování 3 – Shrnutí: Paralelní simulace jídelny

## Teorie paralelního programování (stručně)
- **Paralelismus vs. konkurence**: Paralelismus vykonává úlohy současně na více výpočetních jednotkách (CPU jader), konkurence multiplexuje více úloh přes omezený počet výpočetních prostředků.
- **Vláknový model v Javě**: Vláknem (Thread) je nezávislá řídicí linie. Pro snadnou orchestraci více vláken slouží `ExecutorService` a thread pooly.
- **Sdílený stav a synchronizace**: Více vláken nad sdílenými daty vyžaduje bezpečný přístup. V JDK se používají např. `BlockingQueue`, atomické typy (`AtomicLong`), synchronizační primitiva (`synchronized`, `Lock`).
- **Bezpečné fronty**: `BlockingQueue` zajišťuje thread-safe vkládání a odebírání, vhodná pro model „producent–konzument“.
- **Generování náhodných proměnných**: Exponenciální rozdělení pro mezidoby příchodů (Poissonův proces), normální pro doby obsluhy. V Javě lze použít Box–Muller transformaci.

## Aplikace teorie na řešení
- Model: **jedna fronta** (`LinkedBlockingQueue<Customer>`) a **více míst obsluhy** (thread pool s `N` vlákny = počet míst).
- **Příchody**: základně každé 2 s (konstantní), varianta 1a používá **exponenciální** mezidoby se středem 2 s.
- **Doby obsluhy**: základně **uniformní** v zadaných intervalech; varianta 1a používá **normální** rozdělení (Box–Muller), oříznuté na kladné hodnoty.
- **Bezpečnost vláken**: fronta je thread-safe, metriky používají atomické počitadla. Vytížení se počítá per-místo.

## Popis implementace
- `sim.Main` – spouštěcí třída a konfigurace (`--seats`, `--duration`, `--arrivals`, `--service`, `--seed`).
- `Simulation` – vlákno pro **příchody** + pool vláken (místa) pro **obsluhu**. Každé místo běží smyčku `serveLoop` a odbavuje zákazníky z fronty.
- Metriky: čas **čekání** (od příchodu po začátek obsluhy), čas **obsluhy**, **vytížení** každého místa (součet časů obsluhy / čas simulace). Po skončení se vypíše sumarizace.

## Jak spustit
```bash
./run.sh --seats 30 --duration 60               # základní varianta
./run.sh --seats 30 --duration 60 --arrivals exp --service normal  # varianta 1a
```

## Interpretace otázky „30 míst je akorát?“
- Sledujte průměrnou dobu čekání a vytížení míst.
- **Akorát**: průměrná doba čekání blízko 0 a vytížení míst střední (např. 40–70%).
- **Málo**: dlouhé čekání a vysoké vytížení (blízko 100%).
- **Moc**: téměř nulové čekání a nízké vytížení (většina míst neaktivní).

## Poznámky k zjednodušením
- Jedno sdílené FIFO bez priorit a bez odchodů nespokojených zákazníků.
- Jednotlivé části jídla běží sekvenčně na jednom místě (žádná preempce).
- Normální rozdělení není truncované na horní mez, pouze na kladné hodnoty (pro jednoduchost).