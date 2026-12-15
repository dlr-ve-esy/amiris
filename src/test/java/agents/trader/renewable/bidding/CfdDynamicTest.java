// SPDX-FileCopyrightText: 2026 German Aerospace Center <amiris@dlr.de>
//
// SPDX-License-Identifier: Apache-2.0

package agents.trader.renewable.bidding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests for {@link CfdDynamic}
 * 
 * @author Johannes Kochems, Christoph Schimeczek */
public class CfdDynamicTest {

	@ParameterizedTest
	@CsvSource({"2, -8", "4.5, -5.5", "10, 0", "12, 2"})
	public void calcBiddingPrice_premium10IsEligible_returnsDelta(double marginalCost, double expected) {
		double result = CfdDynamic.calcBiddingPrice(10, marginalCost, true, 0);
		assertEquals(expected, result, 1E-12);
	}

	@ParameterizedTest
	@CsvSource({"2, 0", "4.5, 0", "10, 0", "12, 2"})
	public void calcBiddingPrice_premium10NotEligible_returnsCappedDelta(double marginalCost, double expected) {
		double result = CfdDynamic.calcBiddingPrice(10, marginalCost, false, 0);
		assertEquals(expected, result, 1E-12);
	}

	@ParameterizedTest
	@CsvSource({"2,0,12", "2,2,2", "2,3,2", "5,1,15", "0.1,0,10.1"})
	public void calcBiddingPrice_clawback10_returnsCorrectedMarginals(double marginalCost, double minRevenue,
			double expected) {
		double result = CfdDynamic.calcBiddingPrice(-10, marginalCost, false, minRevenue);
		assertEquals(expected, result, 1E-12);
	}
}
