# In Short

A type of [BiddingStrategy](./BiddingStrategy.md) employed by [RenewableTrader](../Agents/RenewableTrader.md) that calculates bid prices for a [CfdDynamicClawback](./CfdCynamicClawback.md) policy regime. 

# Details

CfdDynamic extends upon the [PremiumBased](./PremiumBased.md) template class that aids with calculating bids for market-based premium regimes. 
The market premium is the difference between the (expected) market value and the levelised costs of electricity (LCOE) (== "value to be applied"). For the case that the market value exceeds the LCOE, the premium becomes negative and a clawback is effective.

Bid prices are calculated as follows:
* For the case of a positive (expected) market premium (support payments), bid price is the difference between the [Marginal](../Modules/Marginal.md) costs and the expected market premium if support is paid also at time with negative prices. In case no support is paid at negative prices, bid prices are capped at zero.
* For the case of a negative (expected) market premium (clawback), bid prices are either equal to the marginal costs if the minimum revenue granted is greater or equal to the marginal costs. Else if marginal costs exceed the minimum revenue granted, bid prices are marginal costs minus the expected premium, which leads to a bidding above marginal costs.

# See also

* [RenewableTrader](../Agents/RenewableTrader.md)
* [PremiumBased](./PremiumBased.md)
* [BiddingStrategy](./BiddingStrategy.md)
* [CfdDynamicClawback](./CfdDynamicClawback.md)
