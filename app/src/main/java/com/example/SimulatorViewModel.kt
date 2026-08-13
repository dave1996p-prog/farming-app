package com.example

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.pow

enum class PaymentFrequency(val periodsPerYear: Int, val label: String) {
    MONTHLY(12, "Mensuel"),
    BI_WEEKLY(26, "Aux 2 semaines"),
    WEEKLY(52, "Hebdomadaire")
}

data class SimulatorState(
    val loanAmount: String = "300000",
    val interestRate: String = "5.0",
    val durationYears: String = "25",
    val annualTaxes: String = "3000",
    val annualInsurance: String = "1200",
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val initialFees: String = "1000",
    val recurringFees: String = "0",
    val monthlyIncome: String = "5000",
    val otherMonthlyExpenses: String = "1000"
)

data class AmortizationRow(
    val period: Int,
    val payment: Double,
    val principal: Double,
    val interest: Double,
    val balance: Double
)

data class SimulationResult(
    val periodicPrincipalAndInterest: Double,
    val periodicTaxes: Double,
    val periodicInsurance: Double,
    val periodicRecurringFees: Double,
    val totalPeriodicPayment: Double,
    val totalInterest: Double,
    val totalCost: Double,
    val monthlyEquivalentPayment: Double,
    val monthlyCashflow: Double,
    val debtRatio: Double,
    val amortizationSchedule: List<AmortizationRow>
)

class SimulatorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SimulatorState())
    val uiState: StateFlow<SimulatorState> = _uiState.asStateFlow()

    private val _simulationResult = MutableStateFlow<SimulationResult?>(null)
    val simulationResult: StateFlow<SimulationResult?> = _simulationResult.asStateFlow()

    init {
        calculate()
    }

    fun updateLoanAmount(value: String) {
        _uiState.update { it.copy(loanAmount = value) }
        calculate()
    }

    fun updateInterestRate(value: String) {
        _uiState.update { it.copy(interestRate = value) }
        calculate()
    }

    fun updateDurationYears(value: String) {
        _uiState.update { it.copy(durationYears = value) }
        calculate()
    }

    fun updateAnnualTaxes(value: String) {
        _uiState.update { it.copy(annualTaxes = value) }
        calculate()
    }

    fun updateAnnualInsurance(value: String) {
        _uiState.update { it.copy(annualInsurance = value) }
        calculate()
    }
    
    fun updateFrequency(value: PaymentFrequency) {
        _uiState.update { it.copy(frequency = value) }
        calculate()
    }
    
    fun updateInitialFees(value: String) {
        _uiState.update { it.copy(initialFees = value) }
        calculate()
    }
    
    fun updateRecurringFees(value: String) {
        _uiState.update { it.copy(recurringFees = value) }
        calculate()
    }
    
    fun updateMonthlyIncome(value: String) {
        _uiState.update { it.copy(monthlyIncome = value) }
        calculate()
    }
    
    fun updateOtherMonthlyExpenses(value: String) {
        _uiState.update { it.copy(otherMonthlyExpenses = value) }
        calculate()
    }

    private fun calculate() {
        val state = _uiState.value
        val p = state.loanAmount.toDoubleOrNull() ?: 0.0
        val rateAnnual = state.interestRate.toDoubleOrNull() ?: 0.0
        val years = state.durationYears.toIntOrNull() ?: 0
        val taxesAnnual = state.annualTaxes.toDoubleOrNull() ?: 0.0
        val insuranceAnnual = state.annualInsurance.toDoubleOrNull() ?: 0.0
        
        val initialFees = state.initialFees.toDoubleOrNull() ?: 0.0
        val recurringFeesAnnual = state.recurringFees.toDoubleOrNull() ?: 0.0
        val monthlyIncome = state.monthlyIncome.toDoubleOrNull() ?: 0.0
        val otherMonthlyExpenses = state.otherMonthlyExpenses.toDoubleOrNull() ?: 0.0

        val periodsPerYear = state.frequency.periodsPerYear

        if (p <= 0 || years <= 0) {
            _simulationResult.value = null
            return
        }

        val r = (rateAnnual / 100.0) / periodsPerYear
        val n = years * periodsPerYear

        val periodicPI = if (r > 0) {
            p * (r * (1 + r).pow(n)) / ((1 + r).pow(n) - 1)
        } else {
            p / n
        }

        val periodicTaxes = taxesAnnual / periodsPerYear
        val periodicInsurance = insuranceAnnual / periodsPerYear
        val periodicRecurringFees = recurringFeesAnnual / periodsPerYear
        val totalPeriodic = periodicPI + periodicTaxes + periodicInsurance + periodicRecurringFees

        var balance = p
        var totalInterest = 0.0
        val schedule = mutableListOf<AmortizationRow>()

        for (period in 1..n) {
            val interestPayment = balance * r
            val principalPayment = periodicPI - interestPayment
            balance -= principalPayment
            if (balance < 0) balance = 0.0
            
            totalInterest += interestPayment

            schedule.add(
                AmortizationRow(
                    period = period,
                    payment = periodicPI,
                    principal = principalPayment,
                    interest = interestPayment,
                    balance = balance
                )
            )
        }

        val totalCost = p + totalInterest + (taxesAnnual * years) + (insuranceAnnual * years) + (recurringFeesAnnual * years) + initialFees
        
        val monthlyEquivalentPayment = totalPeriodic * (periodsPerYear / 12.0)
        val monthlyDebt = monthlyEquivalentPayment + otherMonthlyExpenses
        val debtRatio = if (monthlyIncome > 0) (monthlyDebt / monthlyIncome) * 100 else 0.0
        val monthlyCashflow = monthlyIncome - monthlyDebt

        _simulationResult.value = SimulationResult(
            periodicPrincipalAndInterest = periodicPI,
            periodicTaxes = periodicTaxes,
            periodicInsurance = periodicInsurance,
            periodicRecurringFees = periodicRecurringFees,
            totalPeriodicPayment = totalPeriodic,
            totalInterest = totalInterest,
            totalCost = totalCost,
            monthlyEquivalentPayment = monthlyEquivalentPayment,
            monthlyCashflow = monthlyCashflow,
            debtRatio = debtRatio,
            amortizationSchedule = schedule
        )
    }
}
