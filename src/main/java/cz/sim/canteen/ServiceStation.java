package cz.sim.canteen;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class ServiceStation implements Runnable {
	private final int id;
	private final BlockingQueue<Customer> queue;
	private final AtomicBoolean running;
	private final SimulationConfig config;
	private final Random random = new Random();

	private long busyMillis = 0;
	private long accumulatedWaitMillis = 0;
	private long accumulatedServiceMillis = 0;
	private int servedCount = 0;

	public ServiceStation(int id, BlockingQueue<Customer> queue, AtomicBoolean running, SimulationConfig config) {
		this.id = id;
		this.queue = queue;
		this.running = running;
		this.config = config;
	}

	public int getId() { return id; }
	public long getBusyMillis() { return busyMillis; }
	public long getAccumulatedWaitMillis() { return accumulatedWaitMillis; }
	public long getAccumulatedServiceMillis() { return accumulatedServiceMillis; }
	public int getServedCount() { return servedCount; }

	@Override
	public void run() {
		try {
			while (running.get() || !queue.isEmpty()) {
				Customer c = queue.poll();
				if (c == null) {
					Thread.sleep(10);
					continue;
				}
				c.dequeueTime = Instant.now();
				long waitMillis = Duration.between(c.enqueueTime, c.dequeueTime).toMillis();
				accumulatedWaitMillis += waitMillis;

				ConsoleLogger.logInfo("Seat C%d at station %d after waiting %.2fs (queue %d)", c.id, id, waitMillis/1000.0, queue.size());

				long serviceStart = System.currentTimeMillis();
				long serviceMillis = 0;
				// Soup
				if (c.wantsSoup) {
					serviceMillis += sleepPhase(secondsForPhase(config.soupMin, config.soupMax));
				}
				// Main
				serviceMillis += sleepPhase(secondsForPhase(config.mainMin, config.mainMax));
				// Dessert
				if (c.wantsDessert) {
					serviceMillis += sleepPhase(secondsForPhase(config.dessertMin, config.dessertMax));
				}

				long serviceEnd = System.currentTimeMillis();
				long actualService = serviceEnd - serviceStart;
				busyMillis += actualService;
				accumulatedServiceMillis += actualService;
				c.serviceMillis = actualService;
				servedCount++;
				ConsoleLogger.logInfo("Leave C%d from station %d | wait=%.2fs service=%.2fs", c.id, id, waitMillis/1000.0, actualService/1000.0);
			}
		} catch (InterruptedException ignored) { }
	}

	private long sleepPhase(double seconds) throws InterruptedException {
		long ms = Math.max(1L, Math.round(seconds * 1000.0));
		Thread.sleep(ms);
		return ms;
	}

	private double secondsForPhase(double min, double max) {
		if (config.serviceModel == SimulationConfig.ServiceModel.UNIFORM) {
			return min + random.nextDouble() * (max - min);
		} else {
			double mean = (min + max) / 2.0;
			double std = (max - min) / 6.0; // ~99.7% within [min,max]
			double val;
			do {
				val = mean + std * random.nextGaussian();
			} while (val < min || val > max);
			return val;
		}
	}
}