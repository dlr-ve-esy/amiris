// SPDX-FileCopyrightText: 2023-2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package agents.trader;

import java.util.ArrayList;
import java.util.List;
import agents.accounting.AnnualCostCalculator;
import agents.accounting.AssetOwner;
import agents.accounting.CostAndRevenueLogger;
import agents.flexibility.Strategist;
import agents.forecast.DamForecastClient;
import agents.markets.DayAheadMarket;
import agents.markets.meritOrder.books.DemandOrderBook;
import agents.markets.meritOrder.books.SupplyOrderBook;
import communications.message.AmountAtTime;
import communications.message.ClearingTimes;
import communications.message.PointInTime;
import communications.portable.MeritOrderMessage;
import de.dlr.gitlab.fame.agent.input.DataProvider;
import de.dlr.gitlab.fame.agent.input.GroupBuilder;
import de.dlr.gitlab.fame.agent.input.Input;
import de.dlr.gitlab.fame.agent.input.Make;
import de.dlr.gitlab.fame.agent.input.ParameterData.MissingDataException;
import de.dlr.gitlab.fame.communication.CommUtils;
import de.dlr.gitlab.fame.communication.Contract;
import de.dlr.gitlab.fame.communication.message.Message;
import de.dlr.gitlab.fame.time.TimePeriod;
import de.dlr.gitlab.fame.time.TimeStamp;

/** A type of Trader that also operates a flexibility asset, e.g. storage device or flexible heat pump
 *
 * @author Christoph Schimeczek */
public abstract class FlexibilityTrader extends Trader implements DamForecastClient, AssetOwner {
	@Input public static final GroupBuilder parameters = Make.newTree().addAs(AnnualCostCalculator.GROUP_NAME,
			AnnualCostCalculator.parameters);

	private final AnnualCostCalculator annualCost;
	protected final CostAndRevenueLogger costAndRevenueLogger = new CostAndRevenueLogger();

	/** Creates a {@link FlexibilityTrader}
	 * 
	 * @param dataProvider provides input from config
	 * @throws MissingDataException if any required data is not provided */
	public FlexibilityTrader(DataProvider dataProvider) throws MissingDataException {
		super(dataProvider);
		annualCost = AnnualCostCalculator.build(fromInput(), AnnualCostCalculator.GROUP_NAME);

		call(this::reportAnnualCosts).on(AssetOwner.Products.AnnualCostReport);
		call(this::reportCostAndRevenue).on(AssetOwner.Products.CostRevenueReport);
	}

	@Override
	public AnnualCostCalculator getAnnualCostCalculator() {
		return annualCost;
	}

	@Override
	public CostAndRevenueLogger getCostAndRevenueLogger() {
		return costAndRevenueLogger;
	}

	/** Requests a forecast from a contracted Forecaster. The type of forecast (either {@link MeritOrderMessage} or PriceForecast)
	 * is determined by the contract.
	 * 
	 * @param input one ClearingTimes message from connected {@link DayAheadMarket}
	 * @param contracts single contracted Forecaster to request forecast from */
	protected void requestElectricityForecast(ArrayList<Message> input, List<Contract> contracts) {
		Contract contract = CommUtils.getExactlyOneEntry(contracts);
		ClearingTimes clearingTimes = CommUtils.getExactlyOneEntry(input).getDataItemOfType(ClearingTimes.class);
		TimePeriod nextTime = new TimePeriod(clearingTimes.getTimes().get(0), Strategist.OPERATION_PERIOD);
		ArrayList<TimeStamp> missingForecastTimes = getStrategist().getTimesMissingElectricityForecasts(nextTime);
		for (TimeStamp missingForecastTime : missingForecastTimes) {
			PointInTime pointInTime = new PointInTime(missingForecastTime);
			fulfilNext(contract, pointInTime);
		}
	}

	/** @return strategist instance of respective FlexibilityTrader */
	protected abstract Strategist getStrategist();

	/** Digests incoming {@link MeritOrderMessage} forecasts
	 * 
	 * @param input one or multiple merit order forecast message(s)
	 * @param contracts not used */
	protected void updateMeritOrderForecast(ArrayList<Message> input, List<Contract> contracts) {
		for (Message inputMessage : input) {
			MeritOrderMessage meritOrderMessage = inputMessage.getAllPortableItemsOfType(MeritOrderMessage.class).get(0);
			SupplyOrderBook supplyOrderBook = meritOrderMessage.getSupplyOrderBook();
			DemandOrderBook demandOrderBook = meritOrderMessage.getDemandOrderBook();
			TimePeriod timeSegment = new TimePeriod(meritOrderMessage.getTimeStamp(), Strategist.OPERATION_PERIOD);
			getStrategist().storeMeritOrderForesight(timeSegment, supplyOrderBook, demandOrderBook);
		}
	}

	/** Digests incoming price forecasts
	 * 
	 * @param input one or multiple price forecast message(s)
	 * @param contracts not used */
	protected void updateElectricityPriceForecast(ArrayList<Message> input, List<Contract> contracts) {
		for (Message inputMessage : input) {
			AmountAtTime priceForecastMessage = inputMessage.getDataItemOfType(AmountAtTime.class);
			double priceForecast = priceForecastMessage.amount;
			TimePeriod timeSegment = new TimePeriod(priceForecastMessage.validAt, Strategist.OPERATION_PERIOD);
			getStrategist().storeElectricityPriceForecast(timeSegment, priceForecast);
		}
	}
}
