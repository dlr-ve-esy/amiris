// SPDX-FileCopyrightText: 2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package accounting;

import java.util.ArrayList;
import java.util.List;
import agents.trader.FlexibilityTrader;
import de.dlr.gitlab.fame.agent.AgentAbility;
import de.dlr.gitlab.fame.communication.Contract;
import de.dlr.gitlab.fame.communication.Product;
import de.dlr.gitlab.fame.communication.message.Message;
import de.dlr.gitlab.fame.service.output.Output;

/** Defines Actions, Products, and Outputs for owners of physical assets, e.g. power plants, storage units, electrolyzers.
 * 
 * @author Christoph Schimeczek */
public interface AssetOwner extends AgentAbility {
	@Product
	enum Products {
		/** Report annual costs (not sent to other agents, but calculated within an agent) */
		AnnualCostReport,
		/** Report on variable cost and revenues */
		CostRevenueReport,
	}

	/** Output columns of {@link FlexibilityTrader}s */
	@Output
	enum Outputs {
		/** Fixed operation and maintenance costs in EUR */
		FixedCostsInEUR,
		/** Investment annuity in EUR */
		InvestmentAnnuityInEUR,
		/** Variable operation and maintenance costs in EUR */
		VariableCostsInEUR,
		/** Total received money in EUR */
		ReceivedMoneyInEUR
	}

	/** Write annual costs to output; to trigger, contract the Agent with itself
	 * 
	 * @param input not used
	 * @param contracts not used */
	default void reportAnnualCosts(ArrayList<Message> input, List<Contract> contracts) {
		var calculator = getAnnualCostCalculator();
		if (calculator != null) {
			store(Outputs.InvestmentAnnuityInEUR, calculator.calcInvestmentAnnuityInEUR(getInstalledCapacityInMW()));
			store(Outputs.FixedCostsInEUR, calculator.calcFixedCostInEUR(getInstalledCapacityInMW()));
		}
	}

	/** Writes given variable costs to the corresponding output field
	 * 
	 * @param variableCostInEUR that are written to the output field */
	default void writeVariableCost(double variableCostInEUR) {
		store(Outputs.VariableCostsInEUR, variableCostInEUR);
	}

	/** Return the {@link AnnualCostCalculator} owned by the implementor - or <code>null</code> if annual cost reports are not
	 * required.
	 * 
	 * @return the {@link AnnualCostCalculator} owned by the implementor */
	AnnualCostCalculator getAnnualCostCalculator();

	/** Return installed capacity of the operated asset - or Zero if annual cost reports are not required
	 * 
	 * @return installed capacity in MW */
	double getInstalledCapacityInMW();

	/** Writes revenues and costs to output; to trigger, contract the Agent with itself
	 * 
	 * @param input not used
	 * @param contracts not used */
	default void reportIncome(ArrayList<Message> input, List<Contract> contracts) {
		var costAndRevenueLogger = getCostAndRevenueLogger();
		if (costAndRevenueLogger != null) {
			store(Outputs.ReceivedMoneyInEUR, costAndRevenueLogger.getRevenueSinceLastCallInEUR());
			store(Outputs.VariableCostsInEUR, costAndRevenueLogger.getCostSinceLastCallInEUR());
		}
	}

	/** Return the {@link CostAndRevenueLogger} owned by the implementor - or <code>null</code> if cost / revenue reporting is not
	 * required.
	 * 
	 * @return the {@link CostAndRevenueLogger} owned by the implementor */
	CostAndRevenueLogger getCostAndRevenueLogger();
}
