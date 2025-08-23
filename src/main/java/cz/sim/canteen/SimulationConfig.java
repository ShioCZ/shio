package cz.sim.canteen;

public class SimulationConfig {
	public enum ArrivalModel { CONSTANT, EXPONENTIAL }
	public enum ServiceModel { UNIFORM, NORMAL }

	public int numStations = 30;
	public int simulationDurationSeconds = 60;
	public ArrivalModel arrivalModel = ArrivalModel.CONSTANT; // Base default
	public ServiceModel serviceModel = ServiceModel.UNIFORM; // Base default

	// Base timings (seconds)
	public double constantInterArrivalSeconds = 2.0;

	// Phase min/max (seconds)
	public double soupMin = 3.0, soupMax = 5.0;
	public double mainMin = 7.0, mainMax = 20.0;
	public double dessertMin = 1.0, dessertMax = 3.0;

	// Phase probabilities
	public double probSoup = 0.40; // 40%
	public double probDessert = 0.60; // 60%

	public static SimulationConfig fromArgs(String[] args) {
		SimulationConfig cfg = new SimulationConfig();
		for (String arg : args) {
			if (arg.startsWith("--seats=")) {
				cfg.numStations = Integer.parseInt(arg.substring("--seats=".length()));
			} else if (arg.startsWith("--duration=")) {
				cfg.simulationDurationSeconds = Integer.parseInt(arg.substring("--duration=".length()));
			} else if (arg.startsWith("--arrival=")) {
				String v = arg.substring("--arrival=".length());
				cfg.arrivalModel = v.equalsIgnoreCase("constant") ? ArrivalModel.CONSTANT : ArrivalModel.EXPONENTIAL;
			} else if (arg.startsWith("--service=")) {
				String v = arg.substring("--service=".length());
				cfg.serviceModel = v.equalsIgnoreCase("uniform") ? ServiceModel.UNIFORM : ServiceModel.NORMAL;
			}
		}
		return cfg;
	}
}