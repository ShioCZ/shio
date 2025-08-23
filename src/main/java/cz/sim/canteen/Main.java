package cz.sim.canteen;

public class Main {
	public static void main(String[] args) throws InterruptedException {
		SimulationConfig config = SimulationConfig.fromArgs(args);
		Simulator simulator = new Simulator(config);
		simulator.start();
		simulator.awaitCompletion();
		simulator.printSummary();
	}
}