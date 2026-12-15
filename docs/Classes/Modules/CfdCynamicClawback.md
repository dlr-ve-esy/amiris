# In Short

CfdDynamicClawback is a type of [PolicyItem](./PolicyItem.md) holding all the [TechnologySet](../Comms/TechnologySet.md)-specific information for a `CfD_DYNAMIC_CLAWBACK` scheme, i.e. a two-sided contract for differences scheme where a dynamic clawback is effective.
Support payments equal the amount of generation eligible for support multiplied with the market premium.
The market premium equals the difference between the levelised cost of electricity (LCOE) of the [TechnologySet](../Comms/TechnologySet.md) and the market value (based on the potential infeed) of the related energy carrier.
Market values are evaluated after an accounting period.
Market premia may be negative (clawback) and then correspond to payments by the contracted [AggregatorTrader](../Agents/AggregatorTrader.md).
A dynamic clawback limits the clawback payments for market clearing intervals, in which prices drop below the clawback value minus a potential minimum revenue granted.
However, clawback limits only apply to times with non-negative clearing prices, i.e., clawback always applies fully when prices are negative.
Not all hours of generation may be eligible for support, depending on the number of hours with negative prices that occurred during the accounting period.

# Input from file

Included parameters are
* `Lcoe`: The lcoe of the [TechnologySet](../Comms/TechnologySet.md) which (by assumption) equals to its value to be applied in a variable ex post market premium scheme and given in EUR/MWh of power produced.
* `IsEligibleAtNegativePrices`: If set to `1`, support is also paid at times of negative prices. Otherwise, if set to `0`, no support is paid in such situations.
* `MinimumRevenueInEURperMWH`: The minimum revenue granted for the  [TechnologySet](../Comms/TechnologySet.md) which must not be negative; defaults to 0.

# See also

* [PolicyItem](./PolicyItem.md)
* [TechnologySet](../Comms/TechnologySet.md)
