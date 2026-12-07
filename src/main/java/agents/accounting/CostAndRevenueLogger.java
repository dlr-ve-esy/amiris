// SPDX-FileCopyrightText: 2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package agents.accounting;

/** Keeps track of cost and revenues
 * 
 * @author Christoph Schimeczek */
public class CostAndRevenueLogger {
	double accumulatedRevuesInEUR = 0;
	double accumulatedCostsInEUR = 0;

	/** Log a revenue
	 * 
	 * @param revenueInEUR to log */
	public void addRevenue(double revenueInEUR) {
		accumulatedRevuesInEUR += revenueInEUR;
	}

	/** Log a cost
	 * 
	 * @param costInEUR to be logged */
	public void addCost(double costInEUR) {
		accumulatedCostsInEUR += costInEUR;
	}

	/** Return revenues that accumulated since the last call of this method
	 * 
	 * @return revenues since last call in EUR */
	public double getRevenueSinceLastCallInEUR() {
		double accumulatedRevuesInEUR = this.accumulatedRevuesInEUR;
		this.accumulatedRevuesInEUR = 0;
		return accumulatedRevuesInEUR;
	}

	/** Return costs that accumulated since the last call of this method
	 * 
	 * @return costs since last call in EUR */
	public double getCostSinceLastCallInEUR() {
		double accumulatedCostsInEUR = this.accumulatedCostsInEUR;
		this.accumulatedCostsInEUR = 0;
		return accumulatedCostsInEUR;
	}
}
