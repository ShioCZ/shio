package sim;

import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class Main {
	public static void main(String[] args) throws Exception {
		Config config = Config.fromArgs(args);
		new Simulation(config).run();
	}
}

class Config {
	final int seats;
	final int durationSec;
	final String arrivals; // fixed|exp (exp v 1a)
	final String service;  // uniform|normal (normal v 1a)
	final long seed;

	Config(int seats, int durationSec, String arrivals, String service, long seed) {
		this.seats = seats;
		this.durationSec = durationSec;
		this.arrivals = arrivals;
		this.service = service;
		this.seed = seed;
	}

	static Config fromArgs(String[] args) {
		int seats = 30;
		int duration = 60;
		String arrivals = "fixed";
		String service = "uniform";
		long seed = System.currentTimeMillis();
		for (int i = 0; i < args.length; i++) {
			if ("--seats".equals(args[i]) && i + 1 < args.length) seats = Integer.parseInt(args[++i]);
			else if ("--duration".equals(args[i]) && i + 1 < args.length) duration = Integer.parseInt(args[++i]);
			else if ("--arrivals".equals(args[i]) && i + 1 < args.length) arrivals = args[++i];
			else if ("--service".equals(args[i]) && i + 1 < args.length) service = args[++i];
			else if ("--seed".equals(args[i]) && i + 1 < args.length) seed = Long.parseLong(args[++i]);
		}
		return new Config(seats, duration, arrivals, service, seed);
	}
}

class Simulation {
	private final Config config;
	private final Random random;
	private final BlockingQueue<Customer> queue = new LinkedBlockingQueue<>();
	private final ExecutorService seatsPool;
	private final AtomicLong servedCount = new AtomicLong();
	private final AtomicLong totalWaitMs = new AtomicLong();
	private final AtomicLong totalServiceMs = new AtomicLong();
	private final SeatStats[] seatStats;
	private volatile boolean running = true;

	Simulation(Config config) {
		this.config = config;
		this.random = new Random(config.seed);
		this.seatsPool = Executors.newFixedThreadPool(config.seats);
		this.seatStats = new SeatStats[config.seats];
		for (int i = 0; i < config.seats; i++) seatStats[i] = new SeatStats(i);
	}

	public void run() throws Exception {
		System.out.printf("Start simulace: seats=%d, duration=%ds, arrivals=%s, service=%s, seed=%d%n",
				config.seats, config.durationSec, config.arrivals, config.service, config.seed);

		long start = System.currentTimeMillis();

		Thread arrivalsThread = new Thread(() -> generateArrivals());
		arrivalsThread.start();

		for (int i = 0; i < config.seats; i++) {
			final int seatIndex = i;
			seatsPool.submit(() -> serveLoop(seatIndex));
		}

		Thread.sleep(config.durationSec * 1000L);
		running = false;
		arrivalsThread.join();

		seatsPool.shutdown();
		seatsPool.awaitTermination(30, TimeUnit.SECONDS);

		long elapsed = System.currentTimeMillis() - start;
		System.out.printf("Simulace skončila. Obslouženo: %d, čas: %.2fs%n", servedCount.get(), elapsed / 1000.0);
		System.out.printf("Průměrná doba čekání: %.2fs, průměrná doba obsluhy: %.2fs%n",
				servedCount.get() == 0 ? 0.0 : totalWaitMs.get() / 1000.0 / servedCount.get(),
				servedCount.get() == 0 ? 0.0 : totalServiceMs.get() / 1000.0 / servedCount.get());
		for (SeatStats s : seatStats) {
			double utilization = elapsed == 0 ? 0.0 : (s.busyTimeMs.get() * 100.0) / elapsed;
			System.out.printf("Místo #%d: vytížení %.1f%%, obslouženo %d\n", s.index, utilization, s.served.get());
		}
	}

	private void generateArrivals() {
		long nextId = 1;
		try {
			while (running) {
				Customer c = new Customer(nextId++, System.currentTimeMillis());
				queue.put(c);
				System.out.printf("%tT Příchod zákazníka #%d (ve frontě: %d)\n", System.currentTimeMillis(), c.id, queue.size());
				long sleepMs;
				if ("exp".equalsIgnoreCase(config.arrivals)) {
					double lambdaPerMs = 1.0 / 2000.0; // průměr 2s
					double u = Math.max(1e-9, random.nextDouble());
					double expMs = -Math.log(u) / lambdaPerMs;
					sleepMs = (long) Math.max(1, expMs);
				} else {
					sleepMs = 2000L;
				}
				Thread.sleep(sleepMs);
			}
		} catch (InterruptedException ignored) { }
	}

	private void serveLoop(int seatIndex) {
		SeatStats stats = seatStats[seatIndex];
		while (running || !queue.isEmpty()) {
			try {
				Customer c = queue.poll(200, TimeUnit.MILLISECONDS);
				if (c == null) continue;
				long startService = System.currentTimeMillis();
				long waitMs = startService - c.arrivalTimeMs;
				totalWaitMs.addAndGet(waitMs);
				long busyStart = startService;

				long serviceMs = 0L;
				// Soup (40%): 3-5s or N(4s, 0.5s)
				if (random.nextDouble() < 0.4) serviceMs += sleepPart("soup");
				// Main (100%): 7-20s or N(13.5s, 3s)
				serviceMs += sleepPart("main");
				// Dessert (60%): 1-3s or N(2s, 0.4s)
				if (random.nextDouble() < 0.6) serviceMs += sleepPart("dessert");

				long endService = System.currentTimeMillis();
				long actualServiceMs = endService - startService;
				totalServiceMs.addAndGet(actualServiceMs);

				stats.busyTimeMs.addAndGet(endService - busyStart);
				stats.served.incrementAndGet();
				servedCount.incrementAndGet();
				System.out.printf("%tT Odchod zákazníka #%d (čekání: %.2fs, obsluha: %.2fs)\n",
						endService, c.id, waitMs / 1000.0, actualServiceMs / 1000.0);
			} catch (InterruptedException ignored) { }
		}
	}

	private long sleepPart(String part) throws InterruptedException {
		long durationMs;
		if ("normal".equalsIgnoreCase(config.service)) {
			if (part.equals("soup")) {
				durationMs = clampNormalMs(4000, 500); // mean 4s, sd 0.5s
			} else if (part.equals("main")) {
				durationMs = clampNormalMs(13500, 3000); // mean 13.5s, sd 3s
			} else { // dessert
				durationMs = clampNormalMs(2000, 400); // mean 2s, sd 0.4s
			}
		} else {
			if (part.equals("soup")) {
				durationMs = uniform(3000, 5000);
			} else if (part.equals("main")) {
				durationMs = uniform(7000, 20000);
			} else { // dessert
				durationMs = uniform(1000, 3000);
			}
		}
		Thread.sleep(durationMs);
		return durationMs;
	}

	private long uniform(long minMs, long maxMs) {
		return minMs + (long) (random.nextDouble() * (maxMs - minMs));
	}

	private long clampNormalMs(double meanMs, double sdMs) {
		// Box-Muller
		double u1 = Math.max(1e-9, random.nextDouble());
		double u2 = Math.max(1e-9, random.nextDouble());
		double z0 = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
		double val = meanMs + sdMs * z0;
		long ms = (long) Math.max(1, val);
		return ms;
	}
}

class SeatStats {
	final int index;
	final AtomicLong busyTimeMs = new AtomicLong();
	final AtomicInteger served = new AtomicInteger();
	SeatStats(int index) {
		this.index = index;
	}
}

class Customer {
	final long id;
	final long arrivalTimeMs;
	Customer(long id, long arrivalTimeMs) {
		this.id = id;
		this.arrivalTimeMs = arrivalTimeMs;
	}
}