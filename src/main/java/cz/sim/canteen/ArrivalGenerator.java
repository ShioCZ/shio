package cz.sim.canteen;

import java.time.Instant;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class ArrivalGenerator implements Runnable {
	private final BlockingQueue<Customer> queue;
	private final AtomicBoolean running;
	private final SimulationConfig config;
	private final Random random = new Random();
	private int nextId = 1;

	public ArrivalGenerator(BlockingQueue<Customer> queue, AtomicBoolean running, SimulationConfig config) {
		this.queue = queue;
		this.running = running;
		this.config = config;
	}

	@Override
	public void run() {
		while (running.get()) {
			Instant now = Instant.now();
			boolean soup = random.nextDouble() < config.probSoup;
			boolean dessert = random.nextDouble() < config.probDessert;
			Customer c = new Customer(nextId++, now, soup, dessert);
			c.enqueueTime = Instant.now();
			queue.offer(c);
			ConsoleLogger.logInfo("Arrived C%d (soup=%s, dessert=%s) | queued=%d", c.id, soup, dessert, queue.size());

			long sleepMillis = computeInterArrivalMillis();
			try { Thread.sleep(sleepMillis); } catch (InterruptedException ignored) { }
		}
		ConsoleLogger.logInfo("Arrivals stopped.");
	}

	private long computeInterArrivalMillis() {
		if (config.arrivalModel == SimulationConfig.ArrivalModel.CONSTANT) {
			return (long) Math.round(config.constantInterArrivalSeconds * 1000.0);
		}
		// Exponential with mean = constantInterArrivalSeconds
		double lambda = 1.0 / Math.max(0.0001, config.constantInterArrivalSeconds);
		double u = Math.max(1e-12, random.nextDouble());
		double x = -Math.log(u) / lambda; // seconds
		return Math.max(1L, (long) Math.round(x * 1000.0));
	}
}