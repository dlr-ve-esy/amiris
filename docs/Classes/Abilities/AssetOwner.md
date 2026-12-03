# In short

`AssetOwner` defines Actions, Products, and Outputs for owners of physical assets, e.g. power plants, storage units, electrolyzers.

# Available Products

* `AnnualCostReport`: Report annual costs (not sent to other agents, but calculated within an agent)
* `CostRevenueReport`: Report on variable cost and revenues (not sent to other agents, but calculated within an agent)

# Outputs

* `FixedCostsInEUR`: Fixed operation and maintenance costs in EUR
* `InvestmentAnnuityInEUR`: Investment annuity in EUR
* `VariableCostsInEUR`: Variable operation and maintenance costs in EUR
* `ReceivedMoneyInEUR`: Total received money in EUR

# Messages

None

# Actions

* `reportAnnualCosts`: Employs an [AnnualCostCalculator](../Modules/AnnualCostCalculator.md) to write investment annuity and fixed cost to output
* `reportCostAndRevenue`: Uses a [CostAndRevenueLogger](../Modules/CostAndRevenueLogger.md) to write revenues and costs to output

# Contracts

* Contract with self for `AnnualCostReport`
* Contract with self for `CostRevenueReport`

# See also

* [AnnualCostCalculator](../Modules/AnnualCostCalculator.md)
* [CostAndRevenueLogger](../Modules/CostAndRevenueLogger.md)