// SPDX-FileCopyrightText: 2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0
package agents.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static testUtils.Exceptions.assertThrowsFatalMessage;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import agents.policy.PolicyItem.SupportInstrument;
import communications.message.SupportRequestData;
import de.dlr.gitlab.fame.agent.input.ParameterData;
import de.dlr.gitlab.fame.agent.input.ParameterData.MissingDataException;
import de.dlr.gitlab.fame.data.TimeSeries;
import de.dlr.gitlab.fame.protobuf.AgentMessage.MessageContent.ProtoDataItem;
import de.dlr.gitlab.fame.time.TimePeriod;
import de.dlr.gitlab.fame.time.TimeSpan;
import de.dlr.gitlab.fame.time.TimeStamp;

/** Tests for {@link CfdDynamicClawback}
 * 
 * @author Christoph Schimeczek */
public class CfdDynamicClawbackTest {
	private CfdDynamicClawback policy;

	@BeforeEach
	public void setUp() {
		policy = new CfdDynamicClawback();
	}

	@Test
	public void getSupportInstrument_returnsCfdDynamicClawback() {
		initPolicy(0, 0, false);
		assertEquals(SupportInstrument.CFD_DYNAMIC_CLAWBACK, policy.getSupportInstrument());
	}

	private void initPolicy(double lcoeInEURperMWH, double minRevenueInEURperMWH, boolean isElegibleAtNegativePrices) {
		ParameterData params = mock(ParameterData.class);
		try {
			TimeSeries lcoe = mockSeries(lcoeInEURperMWH);
			TimeSeries minRevenue = mockSeries(minRevenueInEURperMWH);

			when(params.getTimeSeries(PolicyItem.PARAM_LCOE)).thenReturn(lcoe);
			when(params.getTimeSeries(CfdDynamicClawback.PARAM_MINIMUM_REVENUE)).thenReturn(minRevenue);
			when(params.getIntegerOrDefault(eq(PolicyItem.PARAM_ELIGIBLE), anyInt()))
					.thenReturn(isElegibleAtNegativePrices ? 1 : 0);
			policy.setDataFromConfig(params);
		} catch (MissingDataException e) {
			throw new RuntimeException("Failed to initialise policy for testing.");
		}
	}

	/** @return mocked {@link TimeSeries} that returns the constant given value */
	private TimeSeries mockSeries(double value) {
		TimeSeries series = mock(TimeSeries.class);
		when(series.getValueLinear(any(TimeStamp.class))).thenReturn(value);
		when(series.getValueEarlierEqual(any(TimeStamp.class))).thenReturn(value);
		when(series.getValueLaterEqual(any(TimeStamp.class))).thenReturn(value);
		return series;
	}

	@Test
	public void getMaxNumberOfNegativeHours_notEligible_returnsZero() {
		initPolicy(0, 0, false);
		assertEquals(0, policy.getMaxNumberOfNegativeHours());
	}

	@Test
	public void getMaxNumberOfNegativeHours_eligible_returnsMinusOne() {
		initPolicy(0, 0, true);
		assertEquals(-1, policy.getMaxNumberOfNegativeHours());
	}

	@ParameterizedTest
	@ValueSource(doubles = {0, 21, 500})
	public void getMinimumRevenueInEURperMWH_returnsSetValue(double value) {
		initPolicy(0, value, false);
		assertEquals(value, policy.getMinimumRevenueInEURperMWH(new TimeStamp(0)));
	}

	@Test
	public void getMinimumRevenueInEURperMWH_negative_throws() {
		initPolicy(0, -5, false);
		assertThrowsFatalMessage(CfdDynamicClawback.ERR_NEGATIVE_MINIMUM,
				() -> policy.getMinimumRevenueInEURperMWH(new TimeStamp(0)));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 5, 10})
	public void isEligible_notEligible_returnsFalse(int hours) {
		initPolicy(0, 0, false);
		assertFalse(policy.isEligible(hours));
	}

	@Test
	public void isEligible_notEligibleZeroHours_returnsTrue() {
		initPolicy(0, 0, false);
		assertTrue(policy.isEligible(0));
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 1, 2, 5, 10})
	public void isEligible_eligible_returnsTrue(int hours) {
		initPolicy(0, 0, true);
		assertTrue(policy.isEligible(hours));
	}

	@Test
	public void calcEligibleInfeed_noNegativeHours_returnsInfeedSum() {
		initPolicy(0, 0, false);
		var powerPrices = mockTimedDoubleMap(1, 2, 3, 4, 5);
		var request = mockInfeedOnRequest(10, 20, 30, 40, 50);
		assertEquals(150., policy.calcEligibleInfeed(powerPrices, request), 1E-12);
	}

	/** @return new TreeMap; given double values associated with incrementing TimeStamps starting at Zero: (0, 1, 2, ...) */
	private TreeMap<TimeStamp, Double> mockTimedDoubleMap(double... doubles) {
		var data = new TreeMap<TimeStamp, Double>();
		int time = 0;
		for (double value : doubles) {
			data.put(new TimeStamp(time), value);
			time++;
		}
		return data;
	}

	/** @return new {@link SupportRequestData}; given double values associated with its infeed using incrementing TimeStamps
	 *         starting at Zero: (0, 1, 2, ...) */
	private SupportRequestData mockInfeedOnRequest(double... doubles) {
		ProtoDataItem.Builder builder = ProtoDataItem.newBuilder()
				.setDataTypeId(0)
				.addStringValues("")
				.addIntValues(SupportInstrument.CFD_DYNAMIC_CLAWBACK.ordinal())
				.addDoubleValues(0)
				.addLongValues(0)
				.addLongValues(1)
				.addLongValues(0);
		long time = 0;
		for (double value : doubles) {
			builder.addLongValues(time);
			builder.addDoubleValues(value);
			time++;
		}
		builder.addIntValues(doubles.length);
		return new SupportRequestData(builder.build());
	}

	@Test
	public void calcEligibleInfeed_negativeHours_returnsSumWithoutNegativeHours() {
		initPolicy(0, 0, false);
		var powerPrices = mockTimedDoubleMap(-1, 2, -3, -4, 5);
		var request = mockInfeedOnRequest(10, 20, 30, 40, 50);
		assertEquals(70., policy.calcEligibleInfeed(powerPrices, request), 1E-12);
	}

	@ParameterizedTest
	@CsvSource({"100, 70, 30", "70, 100, -30", "10, 5, 5", "50, -20, 70", "-10, 10, -20"})
	public void calcInfeedSupportRate_returnsPremiumOrClawback(double lcoe, double marketValue,
			double expected) {
		initPolicy(lcoe, 0, false);
		var accountingPeriod = buildPeriod(0, 5);
		assertEquals(expected, policy.calcInfeedSupportRate(accountingPeriod, marketValue), 1E-12);
	}

	/** @return new TimePeriod with given time steps to start and continue for */
	private TimePeriod buildPeriod(long start, long duration) {
		return new TimePeriod(new TimeStamp(start), new TimeSpan(duration));
	}

	@ParameterizedTest
	@ValueSource(doubles = {0, 5, 10, 20, 50, 100})
	public void calcDynamicPaymentCorrectionInEUR_noClawback_returnsZero(double marketPremium) {
		initPolicy(100, 0, false);
		var powerPrices = mockTimedDoubleMap(100, 110, 90, 50);
		var infeed = mockTimedDoubleMap(100, 200, 300, 200);
		var period = buildPeriod(0, 4);
		assertEquals(0, policy.calcDynamicPaymentCorrectionInEUR(period, marketPremium, powerPrices, infeed), 1E-12);
	}

	@ParameterizedTest
	@CsvSource({"-10, 0", "-20, 0", "-50, 0", "-45, 5", "-25, 25"})
	public void calcDynamicPaymentCorrectionInEUR_clawbackCoveredByPrices_returnsZero(double marketPremium,
			double minRevenue) {
		initPolicy(100, minRevenue, false);
		var powerPrices = mockTimedDoubleMap(100, 110, 90, 50);
		var infeed = mockTimedDoubleMap(100, 200, 300, 200);
		var period = buildPeriod(0, 4);
		assertEquals(0, policy.calcDynamicPaymentCorrectionInEUR(period, marketPremium, powerPrices, infeed), 1E-12);
	}

	@ParameterizedTest
	@CsvSource({"-60, 0, 20", "-50, 10, 20", "-100, 0, 130", "-1, 50, 2", "-1, 59, 2"})
	public void calcDynamicPaymentCorrectionInEUR_clawbackExceedsPrices_returnsCorrection(double marketPremium,
			double minRevenue, double expected) {
		initPolicy(100, minRevenue, false);
		var powerPrices = mockTimedDoubleMap(100, 110, 90, 50);
		var infeed = mockTimedDoubleMap(1, 2, 3, 2);
		var period = buildPeriod(0, 4);
		assertEquals(expected, policy.calcDynamicPaymentCorrectionInEUR(period, marketPremium, powerPrices, infeed), 1E-12);
	}

	@ParameterizedTest
	@CsvSource({"-60, 0", "-60, 10"})
	public void calcDynamicPaymentCorrectionInEUR_negativePrices_returnsZero(double marketPremium, double minRevenue) {
		initPolicy(100, minRevenue, false);
		var powerPrices = mockTimedDoubleMap(100, 110, 90, -20);
		var infeed = mockTimedDoubleMap(1, 2, 3, 2);
		var period = buildPeriod(0, 4);
		assertEquals(0, policy.calcDynamicPaymentCorrectionInEUR(period, marketPremium, powerPrices, infeed), 1E-12);
	}
}
