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

Provider availability is independent of provider processing. A provider marked unavailable cannot be selected, while `process(Transaction)` determines whether the selected provider accepts or rejects the transaction.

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
- Bank-support rules route eligible supported-bank transactions to the configured provider.
- The fallback rule handles supported banks when no primary rule qualifies.

## Example Decision Traces

Run the routing demonstration:

```powershell
mvn compile
java -cp target\classes com.paynestsystem.app.routing.RoutingDemo
```

```text
[Scenario=LOW-AMOUNT] provider=ProviderB fallback=false processing=SUCCESS
[Scenario=UNSUPPORTED-BANK] provider=none fallback=false processing=NOT_ATTEMPTED
```

## Testing

Run the complete test suite:

```powershell
mvn clean test
```

The suite covers order behavior, payment methods, risk thresholds and velocity, and routing scenarios.
