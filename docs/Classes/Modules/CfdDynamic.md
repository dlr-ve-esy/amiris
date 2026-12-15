# In Short

A type of [BiddingStrategy](./BiddingStrategy.md) employed by [RenewableTrader](../Agents/RenewableTrader.md) that calculates bid prices for a [CfdDynamicClawback](./CfdCynamicClawback.md) policy regime.

# Details

CfdDynamic extends upon the [PremiumBased](./PremiumBased.md) template class that aids with calculating bids for market-based premium regimes. 
The market premium is the difference between the (expected) market value and the levelised costs of electricity (LCOE) (== "value to be applied"). In case that the market value exceeds the LCOE, the premium becomes negative and a clawback is effective.
However, the clawback is limited in case the market price (minus minimum revenue) does not cover it.

Bid prices are calculated as follows:
* In case of a positive (expected) market premium (i.e., support payments), bid price is the difference between the [Marginal](./Marginal.md) costs and the expected market premium if support is paid also at times with negative prices. In case no support is paid at negative prices, bid prices are at least zero.
* In case of a negative (expected) market premium (i.e., clawback), bid prices are equal to the marginal costs only if the minimum revenue granted is greater or equal to the marginal costs. Else, i.e.,  if marginal costs exceed the minimum revenue granted, bid prices are marginal costs plus the expected clawback, which leads to a bidding above marginal costs.

# See also

* [RenewableTrader](../Agents/RenewableTrader.md)
* [PremiumBased](./PremiumBased.md)
* [BiddingStrategy](./BiddingStrategy.md)
* [CfdDynamicClawback](./CfdDynamicClawback.md)
* [Marginal](./Marginal.md)
