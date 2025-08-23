package cz.sim.canteen;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class ConsoleLogger {
	private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
			.withZone(ZoneId.systemDefault());

	public static synchronized void logInfo(String fmt, Object... args) {
		String msg = String.format(fmt, args);
		System.out.printf("[%s][%s] %s%n", F.format(Instant.now()), Thread.currentThread().getName(), msg);
	}
}