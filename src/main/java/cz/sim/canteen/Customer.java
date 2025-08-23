package cz.sim.canteen;

import java.time.Instant;

public class Customer {
	public final int id;
	public final Instant arrivalTime;
	public final boolean wantsSoup;
	public final boolean wantsDessert;

	public Instant enqueueTime;
	public Instant dequeueTime;
	public long serviceMillis;

	public Customer(int id, Instant arrivalTime, boolean wantsSoup, boolean wantsDessert) {
		this.id = id;
		this.arrivalTime = arrivalTime;
		this.wantsSoup = wantsSoup;
		this.wantsDessert = wantsDessert;
	}
}