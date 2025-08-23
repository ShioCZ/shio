package sim;

import java.util.concurrent.atomic.AtomicLong;

public class Metrics {
	public final AtomicLong totalWaitMs = new AtomicLong();
	public final AtomicLong totalServiceMs = new AtomicLong();
}