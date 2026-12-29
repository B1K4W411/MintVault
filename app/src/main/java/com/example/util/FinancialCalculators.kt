package com.example.util

import kotlin.math.abs
import kotlin.math.pow

data class FireResult(
    val fiNumber: Double,
    val progressPercent: Double,
    val yearsToFi: Double?,
    val projectedAtFi: Double
)

data class MortgageSimulation(
    val standardMonthlyPayment: Double,
    val standardMonths: Int,
    val standardTotalInterest: Double,
    val acceleratedMonths: Int,
    val acceleratedTotalInterest: Double,
    val interestSaved: Double,
    val monthsSaved: Int
)

data class DatedCashFlow(
    val timestampMillis: Long,
    val amount: Double // negative for investment outflow, positive for value/inflow
)

object FinancialCalculators {

    fun savingsRatePercent(income: Double, expenses: Double): Double {
        if (income <= 0.0) return 0.0
        return (((income - expenses) / income) * 100.0).coerceIn(-100.0, 100.0)
    }

    fun inflationAdjustedReturnPercent(nominalPercent: Double, inflationPercent: Double): Double {
        val nominal = nominalPercent / 100.0
        val inflation = inflationPercent / 100.0
        if (1.0 + inflation <= 0.0) return nominalPercent
        return (((1.0 + nominal) / (1.0 + inflation)) - 1.0) * 100.0
    }

    fun calculateFire(
        currentInvested: Double,
        annualExpenses: Double,
        monthlyContribution: Double,
        safeWithdrawalRatePercent: Double = 4.0,
        expectedRealReturnPercent: Double = 6.0
    ): FireResult {
        val swr = (safeWithdrawalRatePercent / 100.0).coerceAtLeast(0.01)
        val fiNumber = (annualExpenses.coerceAtLeast(0.0)) / swr
        if (fiNumber <= 0.0) {
            return FireResult(fiNumber = 0.0, progressPercent = 0.0, yearsToFi = null, projectedAtFi = currentInvested)
        }
        val progress = ((currentInvested.coerceAtLeast(0.0) / fiNumber) * 100.0).coerceAtLeast(0.0)
        if (currentInvested >= fiNumber) {
            return FireResult(fiNumber = fiNumber, progressPercent = progress, yearsToFi = 0.0, projectedAtFi = currentInvested)
        }
        val monthlyRate = (expectedRealReturnPercent / 100.0) / 12.0
        var balance = currentInvested.coerceAtLeast(0.0)
        var months = 0
        val maxMonths = 12 * 80
        while (balance < fiNumber && months < maxMonths) {
            balance = balance * (1.0 + monthlyRate) + monthlyContribution.coerceAtLeast(0.0)
            months++
        }
        val years = if (balance >= fiNumber) months / 12.0 else null
        return FireResult(
            fiNumber = fiNumber,
            progressPercent = progress,
            yearsToFi = years,
            projectedAtFi = balance
        )
    }

    fun simulateMortgage(
        principal: Double,
        annualInterestRatePercent: Double,
        termYears: Int,
        extraMonthlyPayment: Double = 0.0,
        oneTimeLumpSum: Double = 0.0
    ): MortgageSimulation {
        val cleanPrincipal = principal.coerceAtLeast(0.0)
        val totalMonths = (termYears.coerceIn(1, 50)) * 12
        if (cleanPrincipal <= 0.0) {
            return MortgageSimulation(0.0, 0, 0.0, 0, 0.0, 0.0, 0)
        }
        val monthlyRate = (annualInterestRatePercent.coerceAtLeast(0.0) / 100.0) / 12.0
        val standardPayment = if (monthlyRate == 0.0) {
            cleanPrincipal / totalMonths
        } else {
            cleanPrincipal * (monthlyRate * (1.0 + monthlyRate).pow(totalMonths)) /
                ((1.0 + monthlyRate).pow(totalMonths) - 1.0)
        }

        val (stdMonths, stdInterest) = amortize(cleanPrincipal, monthlyRate, standardPayment)
        val accelStart = (cleanPrincipal - oneTimeLumpSum.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val (accMonths, accInterest) = amortize(accelStart, monthlyRate, standardPayment + extraMonthlyPayment.coerceAtLeast(0.0))

        return MortgageSimulation(
            standardMonthlyPayment = standardPayment,
            standardMonths = stdMonths,
            standardTotalInterest = stdInterest,
            acceleratedMonths = accMonths,
            acceleratedTotalInterest = accInterest,
            interestSaved = (stdInterest - accInterest).coerceAtLeast(0.0),
            monthsSaved = (stdMonths - accMonths).coerceAtLeast(0)
        )
    }

    private fun amortize(startPrincipal: Double, monthlyRate: Double, payment: Double): Pair<Int, Double> {
        var balance = startPrincipal
        var totalInterest = 0.0
        var months = 0
        while (balance > 0.01 && months < 1200) {
            val interest = balance * monthlyRate
            val applied = (payment - interest).coerceAtLeast(0.0)
            if (applied <= 0.0 && payment <= interest) {
                return months to totalInterest
            }
            val actualPrincipal = applied.coerceAtMost(balance)
            totalInterest += interest
            balance -= actualPrincipal
            months++
        }
        return months to totalInterest
    }

    /**
     * Computes annualized Money-Weighted Return (XIRR) using Newton-Raphson.
     * Requires at least one negative outflow and one positive inflow.
     */
    fun calculateXirrPercent(cashFlows: List<DatedCashFlow>): Double? {
        if (cashFlows.size < 2) return null
        val hasPositive = cashFlows.any { it.amount > 0.0 }
        val hasNegative = cashFlows.any { it.amount < 0.0 }
        if (!hasPositive || !hasNegative) return null

        val sorted = cashFlows.sortedBy { it.timestampMillis }
        val t0 = sorted.first().timestampMillis
        val msPerYear = 365.0 * 24.0 * 60.0 * 60.0 * 1000.0

        var rate = 0.10
        repeat(80) {
            var npv = 0.0
            var dNpv = 0.0
            for (cf in sorted) {
                val years = (cf.timestampMillis - t0) / msPerYear
                val base = (1.0 + rate).coerceAtLeast(1e-6)
                val denom = base.pow(years)
                npv += cf.amount / denom
                dNpv -= (years * cf.amount) / (denom * base)
            }
            if (abs(dNpv) < 1e-12) return null
            val next = rate - npv / dNpv
            if (next.isNaN() || next.isInfinite()) return null
            val clamped = next.coerceIn(-0.99, 10.0)
            if (abs(clamped - rate) < 1e-7) {
                return clamped * 100.0
            }
            rate = clamped
        }
        return null
    }

    /**
     * Computes Time-Weighted Return (TWR) by chain-linking period return ratios
     * from ordered portfolio valuation snapshots.
     */
    fun calculateTwReturnPercent(periodReturnsDecimal: List<Double>): Double {
        if (periodReturnsDecimal.isEmpty()) return 0.0
        var compounded = 1.0
        for (r in periodReturnsDecimal) {
            val factor = (1.0 + r).coerceAtLeast(0.0001)
            compounded *= factor
        }
        return (compounded - 1.0) * 100.0
    }
}
