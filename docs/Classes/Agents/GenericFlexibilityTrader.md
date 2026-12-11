# 42 words

`GenericFlexibilityTrader` (GFT) is a [Trader](./Trader.md) that operates a [GenericDevice](../Modules/GenericDevice.md) of flexibility.
It can use different dispatch optimisation strategies, state managers, and operation assessments functions.
Its dispatch optimisation utilises dynamic programming, is executed by an [Optimiser](../Modules/Optimiser.md) and requires forecasts from a  [SensitivityForecastProvider](../Abilities/SensitivityForecastProvider.md).
The Optimiser finds the best dispatch while the resulting [BidSchedule](../Modules/BidSchedule.md) is used to trade at a connected [DayAheadMarket](./DayAheadMarket.md).

# Details

The operational state of a controlled flexibility device is discretised and represented by a [StateManager](../Modules/StateManager.md).
A specified [AssessmentFunction](../Modules/AssessmentFunction.md) declares an optimisation target and is used to assessment dispatch path options.
The `Optimiser` obtains the best dispatch path.
It also utilises a [BidScheduler](../Modules/BidScheduler.md) to create a corresponding `BidSchedule`.

![Dynamic Programming Class Structure](../../uploads/DynamicProgramming_Classes.png)

Class structure of the dynamic programming implementation used by `GenericFlexibilityTrader`.

GFT is a [SensitivityForecastClient](../Abilities/SensitivityForecastClient.md) and can thus request forecasts from a [SensitivityForecastProvider](../Abilities/SensitivityForecastProvider.md) such as [SensitivityForecasters](./SensitivityForecaster.md).

# Dependencies

* [Optimiser](../Modules/Optimiser.md)
* [AssessmentFunction](../Modules/AssessmentFunction.md)
* [StateManager](../Modules/StateManager.md)
* [BidScheduler](../Modules/BidScheduler.md)
* [BidSchedule](../Modules/BidSchedule.md)
* [CostAndRevenueLogger](../Modules/CostAndRevenueLogger.md)

# Input from file

GFT joins individual input groups of its submodules:

* `Device`: see [GenericDevice](../Modules/GenericDevice.md#input-from-file)
* `Assessment`: see [AssessmentFunction](../Modules/AssessmentFunctionBuilder.md#input-from-file)
* `StateDiscretisation`: see [StateManager](../Modules/StateManagerBuilder.md#input-from-file)
* `Bidding`: see [BidScheduler](../Modules/BidSchedulerBuilder.md#input-from-file)

# Simulation outputs

* `OfferedChargePriceInEURperMWH`: Offered price for buying electricity in EUR/MWh
* `OfferedDischargePriceInEURperMWH`: Offered price for selling electricity in EUR/MWh
* `AwardedChargeEnergyInMWH`: Amount of actually purchased energy in MWh
* `AwardedDischargeEnergyInMWH`: Amount of actually sold energy in MWh
* `StoredEnergyInMWH`: Energy stored in MWh at in the `GenericDevice` at the end of this time step
* `ElectricityPricePredictionInEURperMWH`: Assumed electricity price in the next market clearing event based on forecast + flexibility dispatch

see also [AssetOwner](../Abilities/AssetOwner.md)

# Contracts

* GFT receives `GateClosureInfo` from [DayAheadMarket](./DayAheadMarket.md).
* GFT sends `Bids` to [DayAheadMarket](./DayAheadMarket.md) and receives `Awards`.
* GFT send `SensitivityForecastRequest`s to [SensitivityForecastProvider](../Abilities/SensitivityForecastProvider.md) and receives `SensitivityForecast`s.

see also [AssetOwner](../Abilities/AssetOwner.md)

# Available Products

See [Trader](./Trader.md), [ForecastClient](../Abilities/DamForecastClient.md), and [AssetOwner](../Abilities/AssetOwner.md)

# Submodules

See [Dependencies](#dependencies)

# Messages

* [ClearingTimes](../Comms/ClearingTimes.md) received from [DayAheadMarket](./DayAheadMarket.md) as `GateClosureInfo`
* [PointInTime](../Comms/PointInTime.md) sent to [MarketForecasters](./MarketForecaster.md) as `PriceForecastRequest`
* [Sensitivity](../Comms/Sensitivity.md) received from [SensitivityForecaster](./SensitivityForecaster.md) as `SensitivityForecast`
* [BidsAtTime](../Comms/BidsAtTime.md) sent to [DayAheadMarket](./DayAheadMarket.md) as `Bids`
* [AwardData](../Comms/AwardData.md) received from [DayAheadMarket](./DayAheadMarket.md) as `Awards`

# See also

* [Trader](./Trader.md)
* [DayAheadMarket](./DayAheadMarket.md)
* [SensitivityForecastClient](../Abilities/SensitivityForecastClient.md)
* [SensitivityForecastProvider](../Abilities/SensitivityForecastProvider.md)
* [GenericDevice](../Modules/GenericDevice.md)
* [Optimiser](../Modules/Optimiser.md)
* [AssessmentFunction](../Modules/AssessmentFunction.md)
* [StateManager](../Modules/StateManager.md)
* [BidScheduler](../Modules/BidScheduler.md)
* [BidSchedule](../Modules/BidSchedule.md)
* [AssetOwner](../Abilities/AssetOwner.md)

# History

## v5.2

implements ability `AssetOwner`

## v4.1

gains output field `ElectricityPricePredictionInEURperMWH`