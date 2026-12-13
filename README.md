# PayNest - Merchant Order Desk & Catalogue Engine

PayNest is a Java console application for creating and summarizing orders, processing payments, evaluating transaction risk, and routing payments through provider policies.

## Overview

The application supports customer, product, order, transaction, payment method, risk, and routing domain models. Transactions use `BigDecimal` for currency calculations and `double` only at external boundaries.

The project uses:

- Java 21
- Apache Maven
- JUnit 5

## Prerequisites

- Java JDK 21
- Apache Maven 3.9 or newer

## Setup

```powershell
git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-WhatAreWe77.git
cd merchant-order-desk-and-catalogue-engine-WhatAreWe77
mvn clean test
```

Run the console application:

```powershell
mvn exec:java
```

## Main Usage

The application creates a sample customer and order, prints an invoice summary, and processes the order using a wallet payment. Currency values are displayed with two decimal places.

## Features

- Customer, product, order, and transaction models
- Order and invoice summary generation
- Card, EFT, wallet, and buy-now-pay-later payment methods
- Priority-ordered routing rules
- Configurable amount thresholds and supported banks
- Provider availability and fallback handling
- Amount-based and bank transaction-frequency risk evaluation
- Structured routing audit records
- JUnit tests for orders, payments, risk, and routing

## Provider Simulations

### Provider A

- Uses a seeded, reproducible random decline pattern
- Rejects amounts below R1.00
- Can be marked unavailable

### Provider B

- Rejects amounts above R10,000.00
- Can be marked unavailable

Provider availability and transaction eligibility are checked before selection. `canProcess(Transaction)` exposes provider limits for routing; `process(Transaction)` handles the selected payment and may still decline it.

## Risk Evaluation

`BasicRiskEvaluator` evaluates transactions using:

- Below R1,000: `LOW`
- R1,000 or more: `MEDIUM`
- R10,000 or more: `HIGH`
- Three bank attempts within ten minutes: `MEDIUM`
- Five bank attempts within ten minutes: `HIGH`

The amount tier establishes the base risk, and velocity history is tracked separately for each bank.

## Payment Routing

Routing rules are consulted in ascending priority:

1. `AmountRoutingRule`
2. `BankSupportRule`
3. `FallbackRule`

- Unsupported banks are rejected before fallback is evaluated.
- Amount rules handle configured low and high thresholds.
- Each rule carries its provider choice; the routing engine does not map rule types to providers.
- Providers are selected only when available and capable of processing the transaction amount.
- The fallback rule handles supported banks when no primary rule qualifies.
- Routing decision traces record each checked rule and its outcome in order; fallback reasons identify whether primary rules did not match or their providers could not be used.

## Example Decision Traces

Run the routing demonstration:

```powershell
mvn compile
java -cp target\classes com.paynestsystem.app.routing.RoutingDemo
```

The demo uses thresholds `low=100.00` and `high=1000.00`, supported banks
`ABSA`, `FNB`, and `CAPITEC`, and rule priorities 10, 20, and 30 for
`AmountRoutingRule`, `BankSupportRule`, and `FallbackRule`, respectively.

```text
[Scenario=LOW-AMOUNT]
input: amount=50.00 bank=FNB
provider availability: ProviderA=available ProviderB=available
rules checked: AmountRoutingRule: matched; selected ProviderB
decision: provider=ProviderB fallback=false processing=SUCCESS
reason: amount 50.00 < low threshold 100.00 [winner: AmountRoutingRule, priority: 10, consulted=1]

[Scenario=PROVIDER-A-DOWN]
input: amount=5000.00 bank=ABSA
provider availability: ProviderA=unavailable ProviderB=available
rules checked: AmountRoutingRule: matched; ProviderA unavailable
              BankSupportRule: matched; ProviderA unavailable
              FallbackRule: matched; selected ProviderB
decision: provider=ProviderB fallback=true processing=SUCCESS
reason: fallback engaged: a primary rule matched, but its provider was unavailable [winner: FallbackRule, priority: 30, consulted=3]
```

## Testing

Run the complete test suite:

```powershell
mvn clean test
```

The suite covers order behavior, payment methods, risk thresholds and velocity, and routing scenarios.
