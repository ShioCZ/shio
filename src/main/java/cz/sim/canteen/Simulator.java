package cz.sim.canteen;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class Simulator {
	private final SimulationConfig config;
	private final BlockingQueue<Customer> sharedQueue;
	private final List<ServiceStation> stations;
	private final Thread arrivalThread;
	private final List<Thread> stationThreads;
	private final AtomicBoolean running;
	private Instant startTime;
	private Instant endTime;

	public Simulator(SimulationConfig config) {
		this.config = config;
		this.sharedQueue = new LinkedBlockingQueue<>();
		this.stations = new ArrayList<>();
		this.stationThreads = new ArrayList<>();
		this.running = new AtomicBoolean(true);

		for (int i = 0; i < config.numStations; i++) {
			ServiceStation station = new ServiceStation(i + 1, sharedQueue, running, config);
			stations.add(station);
			Thread t = new Thread(station, "Station-" + (i + 1));
			stationThreads.add(t);
		}

		ArrivalGenerator generator = new ArrivalGenerator(sharedQueue, running, config);
		this.arrivalThread = new Thread(generator, "ArrivalGenerator");
	}

	public void start() {
		this.startTime = Instant.now();
		ConsoleLogger.logInfo("Simulation starting with %d stations for %ds (arrival=%s, service=%s)",
				config.numStations, config.simulationDurationSeconds, config.arrivalModel, config.serviceModel);
		arrivalThread.start();
		for (Thread t : stationThreads) {
			t.start();
		}

		new Thread(() -> {
			try {
				Thread.sleep(config.simulationDurationSeconds * 1000L);
				running.set(false);
				ConsoleLogger.logInfo("Stopping arrivals; draining queue (%d queued)", sharedQueue.size());
			} catch (InterruptedException ignored) { }
		}, "Stopper").start();
	}

	public void awaitCompletion() throws InterruptedException {
		arrivalThread.join();
		for (Thread t : stationThreads) {
			t.join();
		}
		this.endTime = Instant.now();
	}

	public void printSummary() {
		long simMillis = Duration.between(startTime, endTime).toMillis();
		int totalServed = stations.stream().mapToInt(ServiceStation::getServedCount).sum();
		long totalWaitMillis = stations.stream().mapToLong(ServiceStation::getAccumulatedWaitMillis).sum();
		long totalServiceMillis = stations.stream().mapToLong(ServiceStation::getAccumulatedServiceMillis).sum();

		ConsoleLogger.logInfo("==== SUMMARY ====");
		ConsoleLogger.logInfo("Total served: %d", totalServed);
		if (totalServed > 0) {
			ConsoleLogger.logInfo("Average wait: %.2fs", totalWaitMillis / 1000.0 / totalServed);
			ConsoleLogger.logInfo("Average service: %.2fs", totalServiceMillis / 1000.0 / totalServed);
		}
		for (ServiceStation s : stations) {
			double util = (simMillis == 0) ? 0.0 : (100.0 * s.getBusyMillis() / Math.max(simMillis, 1));
			ConsoleLogger.logInfo("Station %d utilization: %.1f%% (served %d)", s.getId(), util, s.getServedCount());
		}
	}
}