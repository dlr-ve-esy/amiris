// SPDX-FileCopyrightText: 2021-2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package agents.plantOperator;

import java.util.ArrayList;
import java.util.List;
import agents.accounting.AnnualCostCalculator;
import agents.accounting.AssetOwner;
import agents.accounting.CostAndRevenueLogger;
import agents.trader.Trader;
import communications.message.AmountAtTime;
import communications.message.ContractualPayout;
import de.dlr.gitlab.fame.agent.Agent;
import de.dlr.gitlab.fame.agent.input.DataProvider;
import de.dlr.gitlab.fame.agent.input.GroupBuilder;
import de.dlr.gitlab.fame.agent.input.Input;
import de.dlr.gitlab.fame.agent.input.Make;
import de.dlr.gitlab.fame.communication.CommUtils;
import de.dlr.gitlab.fame.communication.Contract;
import de.dlr.gitlab.fame.communication.Product;
import de.dlr.gitlab.fame.communication.message.Message;
import de.dlr.gitlab.fame.service.output.Output;
import de.dlr.gitlab.fame.time.TimeStamp;

/** Handles communication of power plant operators with their contracting {@link Trader}
 * 
 * @author Christoph Schimeczek */
public abstract class PowerPlantOperator extends Agent implements AssetOwner {
	/** Available products */
	@Product
	public static enum Products {
		/** Cost(s) for the production of a given amount of energy at a specific time */
		MarginalCost,
		/** Forecasted cost(s) for the production of a given amount of energy at a specific time */
		MarginalCostForecast,
	}

	@Input public static final GroupBuilder parameters = Make.newTree().addAs(AnnualCostCalculator.GROUP_NAME,
			AnnualCostCalculator.parameters);

	/** Available output columns */
	@Output
	protected static enum OutputFields {
		/** Electricity awarded for production */
		AwardedEnergyInMWH,
		/** Electricity offered for production */
		OfferedEnergyInMWH,
		/** Received support payments */
		ReceivedSupportInEUR,
	}

	private final AnnualCostCalculator annualCost;
	private final CostAndRevenueLogger costAndRevenueLogger = new CostAndRevenueLogger();

	/** Creates a {@link PowerPlantOperator}
	 * 
	 * @param dataProvider provides input from config file */
	public PowerPlantOperator(DataProvider dataProvider) {
		super(dataProvider);
		annualCost = AnnualCostCalculator.build(fromInput(), AnnualCostCalculator.GROUP_NAME);

		call(this::executeDispatch).onAndUse(PowerPlantScheduler.Products.DispatchAssignment);
		call(this::digestPayment).onAndUse(PowerPlantScheduler.Products.Payout);
		call(this::reportAnnualCosts).on(AssetOwner.Products.AnnualCostReport);
		call(this::reportCostAndRevenue).on(AssetOwner.Products.CostRevenueReport);
	}

	/** Runs power plant(s) according to received dispatch instructions
	 * 
	 * @param input single message declaring the power to dispatch
	 * @param contracts not used */
	public void executeDispatch(ArrayList<Message> input, List<Contract> contracts) {
		AmountAtTime award = CommUtils.getExactlyOneEntry(input).getDataItemOfType(AmountAtTime.class);
		store(OutputFields.AwardedEnergyInMWH, award.amount);
		double variableCosts = dispatchPlants(award.amount, award.validAt);
		costAndRevenueLogger.addCost(variableCosts);
	}

	/** Dispatches associated power plants to generate the specified awarded power
	 * 
	 * @param awardedPower amount of power to generate
	 * @param time at which to dispatch
	 * @return total costs for dispatch */
	protected abstract double dispatchPlants(double awardedPower, TimeStamp time);

	/** Writes the income received from an associated trader to output
	 * 
	 * @param input single message payment from an associated trader
	 * @param contracts not used */
	protected void digestPayment(ArrayList<Message> input, List<Contract> contracts) {
		Message message = CommUtils.getExactlyOneEntry(input);
		ContractualPayout payout = message.getDataItemOfType(ContractualPayout.class);
		digestPaymentPerPlant(payout.validAt, payout.totalRevenuesInEUR);
		costAndRevenueLogger.addRevenue(payout.totalRevenuesInEUR);
		store(OutputFields.ReceivedSupportInEUR, payout.supportInEUR);
	}

	/** Optional function to digest payments for individual plants of plant operator
	 * 
	 * @param dispatchTime time at which the payment is received
	 * @param totalPaymentInEUR total money to be paid out to plant operator */
	protected void digestPaymentPerPlant(TimeStamp dispatchTime, double totalPaymentInEUR) {}

	@Override
	public AnnualCostCalculator getAnnualCostCalculator() {
		return annualCost;
	}

	@Override
	public CostAndRevenueLogger getCostAndRevenueLogger() {
		return costAndRevenueLogger;
	}
}
