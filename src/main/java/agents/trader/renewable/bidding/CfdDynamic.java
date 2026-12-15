// SPDX-FileCopyrightText: 2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package agents.trader.renewable.bidding;

import agents.policy.CfdDynamicClawback;
import agents.policy.PolicyItem.SupportInstrument;
import agents.trader.ClientData;
import de.dlr.gitlab.fame.agent.input.ParameterData;
import de.dlr.gitlab.fame.agent.input.ParameterData.MissingDataException;
import de.dlr.gitlab.fame.time.TimeStamp;

/** Bidding strategy for a contract for difference with dynamic clawback
 * 
 * @author Johannes Kochems, Christoph Schimeczek */
public class CfdDynamic extends PremiumBased implements BiddingStrategy {
	/** Creates new {@link CfdDynamic} bidding strategy
	 * 
	 * @param input from config
	 * @throws MissingDataException if any required input is missing */
	public CfdDynamic(ParameterData input) throws MissingDataException {
		super(input);
	}

	@Override
	public double calcBiddingPrice(double marginalCostInEURperMWH, TimeStamp time, ClientData clientData) {
		CfdDynamicClawback cfd = clientData.getSupportData().getPolicyOfType(CfdDynamicClawback.class);
		assertMaxNumberOfNegativeHoursFeasible(cfd.getMaxNumberOfNegativeHours());
		double expectedMarketPremium = calcExpectedMarketPremium(clientData, time, SupportInstrument.CFD_DYNAMIC_CLAWBACK);
		int negativeHourRisk = calcPreviousNegativeHours(time) + 1;
		boolean isEligible = cfd.isEligible(negativeHourRisk);
		double minimumRevenue = cfd.getMinimumRevenueInEURperMWH(time);
		return calcBiddingPrice(expectedMarketPremium, marginalCostInEURperMWH, isEligible, minimumRevenue);
	}

	/** Return bidding price based on provided market situation parameters
	 * 
	 * @param expectedMarketPremium positive (support payment) or negative (clawback)
	 * @param marginalCostInEURperMWH of producing electricity
	 * @param isEligible true if support will be paid even if the next clearing results in negative prices
	 * @param minimumRevenue as guaranteed by the CfD scheme
	 * @return bidding price in EUR per MWH */
	static double calcBiddingPrice(double expectedMarketPremium, double marginalCostInEURperMWH, boolean isEligible,
			double minimumRevenue) {
		if (expectedMarketPremium >= 0) {
			if (isEligible) {
				return marginalCostInEURperMWH - expectedMarketPremium;
			} else {
				return Math.max(0, marginalCostInEURperMWH - expectedMarketPremium);
			}
		} else {
			if (minimumRevenue >= marginalCostInEURperMWH) {
				return marginalCostInEURperMWH;
			} else {
				return marginalCostInEURperMWH - expectedMarketPremium;
			}
		}
	}

	@Override
	protected double calcMarketPremium(ClientData clientData, double marketValue, TimeStamp time) {
		CfdDynamicClawback cfd = clientData.getSupportData().getPolicyOfType(CfdDynamicClawback.class);
		return cfd.calcCfD(marketValue, time);
	}
}
