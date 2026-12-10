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
	protected CfdDynamic(ParameterData input) throws MissingDataException {
		super(input);
	}

	@Override
	public double calcBiddingPrice(double marginalCostInEURperMWH, TimeStamp time, ClientData clientData) {
		CfdDynamicClawback cfd = clientData.getSupportData().getPolicyOfType(CfdDynamicClawback.class);
		assertMaxNumberOfNegativeHoursFeasible(cfd.getMaxNumberOfNegativeHours());
		double expectedMarketPremium = calcExpectedMarketPremium(clientData, time, SupportInstrument.CFD_DYNAMIC_CLAWBACK);
		int negativeHourRisk = calcPreviousNegativeHours(time) + 1;

		if (expectedMarketPremium >= 0) {
			if (cfd.isEligible(negativeHourRisk)) {
				return marginalCostInEURperMWH - expectedMarketPremium;
			} else {
				return Math.max(0, marginalCostInEURperMWH - expectedMarketPremium);
			}
		} else {
			double minimumRevenue = cfd.getMinimumRevenueInEURperMWH(time);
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
