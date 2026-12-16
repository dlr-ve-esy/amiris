// SPDX-FileCopyrightText: 2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package agents.policy;

import java.util.Iterator;
import java.util.TreeMap;
import java.util.Map.Entry;
import communications.message.SupportRequestData;
import de.dlr.gitlab.fame.agent.input.Make;
import de.dlr.gitlab.fame.agent.input.ParameterData;
import de.dlr.gitlab.fame.agent.input.Tree;
import de.dlr.gitlab.fame.agent.input.ParameterData.MissingDataException;
import de.dlr.gitlab.fame.communication.transfer.ComponentCollector;
import de.dlr.gitlab.fame.communication.transfer.ComponentProvider;
import de.dlr.gitlab.fame.data.TimeSeries;
import de.dlr.gitlab.fame.time.TimePeriod;
import de.dlr.gitlab.fame.time.TimeStamp;

public class CfdDynamicClawback extends PolicyItem {
	static final String ERR_NEGATIVE_MINIMUM = "CfdDynamicClawback: Minimum revenue must not be negative but was: ";

	static final String PARAM_MINIMUM_REVENUE = "MinimumRevenueInEURperMWH";
	static final Tree parameters = Make.newTree().optional()
			.add(lcoeParamBuilder, eligibleAtNegativePricesParamBuilder, Make.newSeries(PARAM_MINIMUM_REVENUE)).buildTree();

	/** The levelised cost of electricity (value applied) */
	private TimeSeries lcoe;
	/** The maximum number of consecutive hours with negative prices tolerated until suspending support payment */
	private int maxNumberOfNegativeHours;
	/** Minimum revenue granted when dynamic clawback is effective */
	private TimeSeries minimumRevenueInEURperMWH;

	@Override
	public void setDataFromConfig(ParameterData group) throws MissingDataException {
		lcoe = group.getTimeSeries(PARAM_LCOE);
		minimumRevenueInEURperMWH = group.getTimeSeries(PARAM_MINIMUM_REVENUE);
		maxNumberOfNegativeHours = readMaxNumberOfNegativeHours(group, false);
	}

	@Override
	public void addComponentsTo(ComponentCollector collector) {
		collector.storeTimeSeries(lcoe);
		collector.storeInts(maxNumberOfNegativeHours);
		collector.storeTimeSeries(minimumRevenueInEURperMWH);
	}

	@Override
	public void populate(ComponentProvider provider) {
		lcoe = provider.nextTimeSeries();
		maxNumberOfNegativeHours = provider.nextInt();
		minimumRevenueInEURperMWH = provider.nextTimeSeries();
	}

	@Override
	public SupportInstrument getSupportInstrument() {
		return SupportInstrument.CFD_DYNAMIC_CLAWBACK;
	}

	/** @return maximum number of consecutive hours with negative prices tolerated until suspending support payment */
	public int getMaxNumberOfNegativeHours() {
		return maxNumberOfNegativeHours;
	}

	/** Return minimum revenue granted at given time
	 * 
	 * @param time at which to evaluate
	 * @return minimum revenue granted at given time in EUR per MWh */
	public double getMinimumRevenueInEURperMWH(TimeStamp time) {
		double minRevenue = minimumRevenueInEURperMWH.getValueLinear(time);
		if (minRevenue < 0) {
			throw new RuntimeException(ERR_NEGATIVE_MINIMUM + minRevenue);
		}
		return minRevenue;
	}

	/** Returns true if given number of hours with negative prices is below or equal their maximum allowed value
	 * 
	 * @param actualNegativeHours actual number of hours with negative prices in a row
	 * @return true if given actual negative hour count is smaller or equal than maximum number of negative hours (if defined) */
	public boolean isEligible(int actualNegativeHours) {
		return isEligible(maxNumberOfNegativeHours, actualNegativeHours);
	}

	@Override
	public double calcEligibleInfeed(TreeMap<TimeStamp, Double> powerPrices, SupportRequestData request) {
		TreeMap<TimeStamp, Boolean> eligibleHours = calcEligibleHours(maxNumberOfNegativeHours, request.infeed.keySet(),
				powerPrices);
		return request.infeed.entrySet().stream()
				.mapToDouble(entry -> eligibleHours.get(entry.getKey()) ? entry.getValue() : 0)
				.sum();
	}

	@Override
	public double calcInfeedSupportRate(TimePeriod accountingPeriod, double marketValue) {
		return calcCfD(marketValue, accountingPeriod.getStartTime());
	}

	/** Calculate specific contracts for differences premium in EUR/MWh at given time using LCOE and market value (or market value
	 * estimate)
	 * 
	 * @param marketValue the market value or a market value estimate
	 * @param time at which to evaluate
	 * @return specific contracts for differences premium in â‚¬/MWh */
	public double calcCfD(double marketValue, TimeStamp time) {
		double valueApplied = lcoe.getValueEarlierEqual(time);
		return valueApplied - marketValue;
	}

	@Override
	public double calcDynamicPaymentCorrectionInEUR(TimePeriod accountingPeriod, double marketPremiumInEURperMWH,
			TreeMap<TimeStamp, Double> marketPriceInEURperMWH, TreeMap<TimeStamp, Double> infeedInMWH) {
		if (marketPremiumInEURperMWH < 0) {
			double totalCorrectionInEUR = 0;
			Iterator<Entry<TimeStamp, Double>> iterator = marketPriceInEURperMWH.entrySet().iterator();
			while (iterator.hasNext()) {
				Entry<TimeStamp, Double> powerPriceEntry = iterator.next();
				TimeStamp time = powerPriceEntry.getKey();
				if (time.isGreaterEqualTo(accountingPeriod.getStartTime())
						&& time.isLessEqualTo(accountingPeriod.getLastTime())) {
					totalCorrectionInEUR += calcSpecificPaymentCorrectionInEURperMWH(marketPremiumInEURperMWH,
							powerPriceEntry.getValue(), getMinimumRevenueInEURperMWH(time)) * infeedInMWH.get(time);
				}
			}
			return totalCorrectionInEUR;
		}
		return 0;
	}

	/** Returns specific payment correction due to dynamic clawback */
	private double calcSpecificPaymentCorrectionInEURperMWH(double marketPremiumInEURperMWH,
			double marketPriceInEURperMWH, double minRevenueInEUR) {
		if (marketPriceInEURperMWH - minRevenueInEUR < -marketPremiumInEURperMWH) {
			if (marketPriceInEURperMWH >= 0) {
				double correction = -marketPremiumInEURperMWH - (marketPriceInEURperMWH - minRevenueInEUR);
				return Math.min(-marketPremiumInEURperMWH, correction);
			}
		}
		return 0;
	}

	@Override
	public double calcEligibleCapacity(SupportRequestData request) {
		return 0;
	}

	@Override
	public double calcCapacitySupportRate(TimePeriod accountingPeriod) {
		return 0;
	}

	@Override
	public boolean isTypeOfMarketPremium() {
		return true;
	}
}
