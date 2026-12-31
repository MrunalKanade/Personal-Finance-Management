package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.IndianFormatters
import com.example.data.FixedDeposit
import com.example.data.InvestmentRecord
import com.example.data.LiabilityRecord
import com.example.data.PropertyRecord
import com.example.data.ValuationHistory
import com.example.data.WealthConstants
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.TrendLineChart
import com.example.ui.theme.ChartNavy
import com.example.ui.theme.NegativeRed

@Composable
fun PropertyFormDialog(
    existing: PropertyRecord?,
    onSave: (PropertyRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember { mutableStateOf(existing?.propertyType ?: "APARTMENT") }
    var city by remember { mutableStateOf(existing?.city.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var purchaseDate by remember { mutableStateOf(existing?.purchaseDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var purchasePrice by remember { mutableStateOf(existing?.purchasePrice?.toLong()?.toString().orEmpty()) }
    var currentValue by remember { mutableStateOf(existing?.currentValue?.toLong()?.toString().orEmpty()) }
    var ownershipType by remember { mutableStateOf(existing?.ownershipType ?: "SOLE") }
    var ownershipPct by remember { mutableStateOf((existing?.ownershipPct ?: 100.0).toInt().toString()) }
    var area by remember { mutableStateOf(existing?.area?.toInt()?.toString().orEmpty()) }
    var areaUnit by remember { mutableStateOf(existing?.areaUnit ?: "SQFT") }
    var regRef by remember { mutableStateOf(existing?.registrationRef.orEmpty()) }
    var regCharges by remember { mutableStateOf(existing?.registrationCharges?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var addCosts by remember { mutableStateOf(existing?.additionalCosts?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var loanOutstanding by remember { mutableStateOf(existing?.outstandingLoanAmount?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var monthlyRent by remember { mutableStateOf(existing?.monthlyRentalIncome?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var annualMaint by remember { mutableStateOf(existing?.annualMaintenance?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Property" else "Edit Property") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Property Name *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Type", WealthConstants.propertyTypes, type, { type = it })
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                DatePickerField("Purchase Date", purchaseDate, { purchaseDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePrice, onValueChange = { purchasePrice = it },
                        label = { Text("Purchase ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currentValue, onValueChange = { currentValue = it },
                        label = { Text("Current ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regCharges, onValueChange = { regCharges = it },
                        label = { Text("Stamp/Reg. ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = addCosts, onValueChange = { addCosts = it },
                        label = { Text("Extra Costs ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = loanOutstanding, onValueChange = { loanOutstanding = it },
                    label = { Text("Outstanding Loan ₹ (for Net Equity)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthlyRent, onValueChange = { monthlyRent = it },
                        label = { Text("Monthly Rent ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = annualMaint, onValueChange = { annualMaint = it },
                        label = { Text("Annual Maint. ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector("Ownership", WealthConstants.ownershipTypes, ownershipType, { ownershipType = it }, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = ownershipPct, onValueChange = { ownershipPct = it },
                        label = { Text("Share %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = area, onValueChange = { area = it },
                        label = { Text("Area") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector("Unit", WealthConstants.areaUnits, areaUnit, { areaUnit = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = regRef, onValueChange = { regRef = it }, label = { Text("Registration Details") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val pPrice = purchasePrice.trim().toDoubleOrNull()
                val cVal = currentValue.trim().toDoubleOrNull()
                val pct = ownershipPct.trim().toDoubleOrNull() ?: 100.0
                if (name.isBlank() || city.isBlank() || pPrice == null || cVal == null) {
                    error = "Please fill required fields with valid numbers."
                } else if (pct !in 1.0..100.0) {
                    error = "Ownership % must be between 1 and 100."
                } else {
                    onSave(
                        PropertyRecord(
                            id = existing?.id.orEmpty(),
                            name = name.trim(),
                            propertyType = type,
                            city = city.trim(),
                            address = address.trim(),
                            purchaseDate = purchaseDate,
                            purchasePrice = pPrice,
                            currentValue = cVal,
                            ownershipType = ownershipType,
                            ownershipPct = pct,
                            area = area.trim().toDoubleOrNull() ?: 0.0,
                            areaUnit = areaUnit,
                            registrationRef = regRef.trim(),
                            registrationCharges = regCharges.trim().toDoubleOrNull() ?: 0.0,
                            additionalCosts = addCosts.trim().toDoubleOrNull() ?: 0.0,
                            outstandingLoanAmount = loanOutstanding.trim().toDoubleOrNull() ?: 0.0,
                            monthlyRentalIncome = monthlyRent.trim().toDoubleOrNull() ?: 0.0,
                            annualMaintenance = annualMaint.trim().toDoubleOrNull() ?: 0.0,
                            notes = notes.trim()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PropertyValuationDialog(
    property: PropertyRecord,
    history: List<ValuationHistory>,
    hideBalances: Boolean,
    onRecord: (Double, String, String) -> Unit,
    onDeleteValuation: (ValuationHistory) -> Unit,
    onDismiss: () -> Unit
) {
    var valueText by remember { mutableStateOf(property.currentValue.toLong().toString()) }
    var dateIso by remember { mutableStateOf(IndianFormatters.todayIso()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Valuation • ${property.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrendLineChart(
                    points = history.map { IndianFormatters.isoToDisplay(it.valuationDate).take(5) to it.estimatedValue },
                    lineColor = ChartNavy,
                    hideBalances = hideBalances
                )
                if (history.isNotEmpty()) {
                    HorizontalDivider()
                    Text("History (${history.size})", style = MaterialTheme.typography.labelLarge)
                    history.sortedByDescending { it.valuationDate }.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(IndianFormatters.formatInr(entry.estimatedValue, hideBalances), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    IndianFormatters.isoToDisplay(entry.valuationDate) + if (entry.note.isNotBlank()) " • ${entry.note}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteValuation(entry) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete valuation entry", tint = NegativeRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                HorizontalDivider()
                Text("Log New Estimated Value", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = valueText, onValueChange = { valueText = it },
                    label = { Text("New Market Value (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField("Valuation Date", dateIso, { dateIso = it })
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Source / Note") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = valueText.trim().toDoubleOrNull()
                if (parsed == null || parsed < 0.0) error = "Enter a valid non-negative value."
                else onRecord(parsed, dateIso, note)
            }) { Text("Save Valuation") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun FixedDepositFormDialog(
    existing: FixedDeposit?,
    onSave: (FixedDeposit) -> Unit,
    onDismiss: () -> Unit
) {
    var bankName by remember { mutableStateOf(existing?.bankName.orEmpty()) }
    var refNo by remember { mutableStateOf(existing?.referenceNo.orEmpty()) }
    var principal by remember { mutableStateOf(existing?.principal?.toLong()?.toString().orEmpty()) }
    var rate by remember { mutableStateOf(existing?.interestRate?.toString().orEmpty()) }
    var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var maturityDate by remember { mutableStateOf(existing?.maturityDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var fdType by remember { mutableStateOf(existing?.fdType ?: "CUMULATIVE") }
    var compFreq by remember { mutableStateOf(existing?.compoundingFreq ?: "QUARTERLY") }
    var payoutFreq by remember { mutableStateOf(existing?.payoutFreq ?: "ON_MATURITY") }
    var confirmedMaturity by remember { mutableStateOf(existing?.confirmedMaturity?.toLong()?.toString().orEmpty()) }
    var nominee by remember { mutableStateOf(existing?.nominee.orEmpty()) }
    var status by remember { mutableStateOf(existing?.status ?: "ACTIVE") }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Fixed Deposit" else "Edit Fixed Deposit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("FD Reference No. *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = principal, onValueChange = { principal = it },
                        label = { Text("Principal ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rate, onValueChange = { rate = it },
                        label = { Text("Rate % *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatePickerField("Start Date", startDate, { startDate = it }, modifier = Modifier.weight(1f))
                    DatePickerField("Maturity Date", maturityDate, { maturityDate = it }, modifier = Modifier.weight(1f))
                }
                DropdownSelector("FD Type", WealthConstants.fdTypes, fdType, { fdType = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector("Compounding", WealthConstants.compoundingFreqs, compFreq, { compFreq = it }, modifier = Modifier.weight(1f))
                    DropdownSelector("Payout", WealthConstants.payoutFreqs, payoutFreq, { payoutFreq = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = confirmedMaturity, onValueChange = { confirmedMaturity = it },
                    label = { Text("Bank-Confirmed Maturity ₹ (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nominee, onValueChange = { nominee = it }, label = { Text("Nominee") }, modifier = Modifier.weight(1f))
                    DropdownSelector("Status", WealthConstants.fdStatuses, status, { status = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = principal.trim().toDoubleOrNull()
                val r = rate.trim().toDoubleOrNull()
                if (bankName.isBlank() || refNo.isBlank() || p == null || r == null) {
                    error = "Fill bank name, reference, principal, and interest rate."
                } else if (r !in 0.0..50.0) {
                    error = "Rate must be between 0% and 50%."
                } else {
                    onSave(
                        FixedDeposit(
                            id = existing?.id.orEmpty(),
                            bankName = bankName.trim(),
                            referenceNo = refNo.trim(),
                            principal = p,
                            interestRate = r,
                            startDate = startDate,
                            maturityDate = maturityDate,
                            durationMonths = IndianFormatters.monthsBetween(startDate, maturityDate).toLong(),
                            fdType = fdType,
                            compoundingFreq = compFreq,
                            payoutFreq = payoutFreq,
                            confirmedMaturity = confirmedMaturity.trim().toDoubleOrNull(),
                            nominee = nominee.trim(),
                            status = status,
                            notes = notes.trim()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun FdRenewalDialog(
    fd: FixedDeposit,
    onRenew: (String, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var newMaturity by remember { mutableStateOf(fd.maturityDate) }
    var newPrincipal by remember { mutableStateOf(fd.principal.toLong().toString()) }
    var newRate by remember { mutableStateOf(fd.interestRate.toString()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renew FD • ${fd.bankName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("New Maturity Date", newMaturity, { newMaturity = it })
                OutlinedTextField(
                    value = newPrincipal, onValueChange = { newPrincipal = it },
                    label = { Text("New Principal (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newRate, onValueChange = { newRate = it },
                    label = { Text("New Interest Rate (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = newPrincipal.trim().toDoubleOrNull()
                val r = newRate.trim().toDoubleOrNull()
                if (p == null || r == null || r !in 0.0..50.0) error = "Enter valid principal and rate."
                else onRenew(newMaturity, p, r, note)
            }) { Text("Renew") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun InvestmentFormDialog(
    existing: InvestmentRecord?,
    onSave: (InvestmentRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "MUTUAL_FUND") }
    var provider by remember { mutableStateOf(existing?.provider.orEmpty()) }
    var invDate by remember { mutableStateOf(existing?.investmentDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var invested by remember { mutableStateOf(existing?.investedAmount?.toLong()?.toString().orEmpty()) }
    var current by remember { mutableStateOf(existing?.currentValue?.toLong()?.toString().orEmpty()) }
    var units by remember { mutableStateOf(existing?.units?.toString().orEmpty()) }
    var status by remember { mutableStateOf(existing?.status ?: "ACTIVE") }
    var schemeType by remember { mutableStateOf(existing?.schemeType.orEmpty()) }
    var folioNumber by remember { mutableStateOf(existing?.folioNumber.orEmpty()) }
    var investmentMode by remember { mutableStateOf(existing?.investmentMode?.ifBlank { "LUMP_SUM" } ?: "LUMP_SUM") }
    var purchaseNav by remember { mutableStateOf(existing?.purchaseNav?.takeIf { it > 0 }?.toString().orEmpty()) }
    var currentNav by remember { mutableStateOf(existing?.currentNav?.takeIf { it > 0 }?.toString().orEmpty()) }
    var tickerSymbol by remember { mutableStateOf(existing?.tickerSymbol.orEmpty()) }
    var exchange by remember { mutableStateOf(existing?.exchange.orEmpty()) }
    var purchasePrice by remember { mutableStateOf(existing?.purchasePrice?.takeIf { it > 0 }?.toString().orEmpty()) }
    var currentPrice by remember { mutableStateOf(existing?.currentPrice?.takeIf { it > 0 }?.toString().orEmpty()) }
    var brokerageCharges by remember { mutableStateOf(existing?.brokerageCharges?.takeIf { it > 0 }?.toString().orEmpty()) }
    var accountNumber by remember { mutableStateOf(existing?.accountNumber.orEmpty()) }
    var openingDate by remember { mutableStateOf(existing?.openingDate.orEmpty()) }
    var interestRate by remember { mutableStateOf(existing?.interestRate?.takeIf { it > 0 }?.toString().orEmpty()) }
    var withdrawalDate by remember { mutableStateOf(existing?.withdrawalEligibilityDate.orEmpty()) }
    var nominee by remember { mutableStateOf(existing?.nominee.orEmpty()) }
    var customCategory by remember { mutableStateOf(existing?.customCategory.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Investment" else "Edit Investment") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Investment Name *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Category", WealthConstants.investmentCategories, category, { category = it })
                if (category == "OTHER") {
                    OutlinedTextField(value = customCategory, onValueChange = { customCategory = it }, label = { Text("Custom Category") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Institution / Broker / AMC *") }, modifier = Modifier.fillMaxWidth())
                DatePickerField("Investment Date", invDate, { invDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = invested, onValueChange = { invested = it },
                        label = { Text("Invested ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = current, onValueChange = { current = it },
                        label = { Text("Current ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = units, onValueChange = { units = it },
                        label = { Text("Units / Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector("Status", WealthConstants.investmentStatuses, status, { status = it }, modifier = Modifier.weight(1f))
                }
                if (category == "MUTUAL_FUND") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = schemeType, onValueChange = { schemeType = it }, label = { Text("Scheme Type") }, modifier = Modifier.weight(1f))
                        DropdownSelector("Mode", WealthConstants.investmentModes, investmentMode, { investmentMode = it }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = folioNumber, onValueChange = { folioNumber = it }, label = { Text("Folio Number") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = purchaseNav, onValueChange = { purchaseNav = it }, label = { Text("Purchase NAV") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = currentNav, onValueChange = { currentNav = it }, label = { Text("Current NAV") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                }
                if (category == "STOCK") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = tickerSymbol, onValueChange = { tickerSymbol = it }, label = { Text("Ticker Symbol") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = exchange, onValueChange = { exchange = it }, label = { Text("Exchange (NSE/BSE)") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("Buy Price ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = currentPrice, onValueChange = { currentPrice = it }, label = { Text("Curr. Price ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = brokerageCharges, onValueChange = { brokerageCharges = it }, label = { Text("Brokerage Charges ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
                if (category == "PPF" || category == "EPF") {
                    OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Account / UAN No.") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerField("Opening Date", openingDate, { openingDate = it }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = interestRate, onValueChange = { interestRate = it }, label = { Text("Rate %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    DatePickerField("Withdrawal Eligibility", withdrawalDate, { withdrawalDate = it })
                }
                OutlinedTextField(value = nominee, onValueChange = { nominee = it }, label = { Text("Nominee (Optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val invAmt = invested.trim().toDoubleOrNull()
                val curAmt = current.trim().toDoubleOrNull()
                if (name.isBlank() || provider.isBlank() || invAmt == null || curAmt == null) {
                    error = "Fill name, provider, invested and current amounts."
                } else {
                    onSave(
                        InvestmentRecord(
                            id = existing?.id.orEmpty(),
                            name = name.trim(),
                            category = category,
                            provider = provider.trim(),
                            investmentDate = invDate,
                            investedAmount = invAmt,
                            currentValue = curAmt,
                            units = units.trim().toDoubleOrNull() ?: 0.0,
                            valuationDate = existing?.valuationDate ?: IndianFormatters.todayIso(),
                            status = status,
                            schemeType = schemeType.trim(),
                            folioNumber = folioNumber.trim(),
                            investmentMode = if (category == "MUTUAL_FUND") investmentMode else "",
                            purchaseNav = purchaseNav.trim().toDoubleOrNull() ?: 0.0,
                            currentNav = currentNav.trim().toDoubleOrNull() ?: 0.0,
                            tickerSymbol = tickerSymbol.trim(),
                            exchange = exchange.trim(),
                            purchasePrice = purchasePrice.trim().toDoubleOrNull() ?: 0.0,
                            currentPrice = currentPrice.trim().toDoubleOrNull() ?: 0.0,
                            brokerageCharges = brokerageCharges.trim().toDoubleOrNull() ?: 0.0,
                            accountNumber = accountNumber.trim(),
                            openingDate = openingDate,
                            interestRate = interestRate.trim().toDoubleOrNull() ?: 0.0,
                            withdrawalEligibilityDate = withdrawalDate,
                            nominee = nominee.trim(),
                            customCategory = customCategory.trim(),
                            notes = notes.trim()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun InvestmentTxnDialog(
    inv: InvestmentRecord,
    onSave: (String, Double, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf("SIP") }
    var amount by remember { mutableStateOf("") }
    var units by remember { mutableStateOf("0") }
    var dateIso by remember { mutableStateOf(IndianFormatters.todayIso()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Cash Flow • ${inv.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelector("Transaction Type", WealthConstants.investmentTxnTypes, type, { type = it })
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = units, onValueChange = { units = it },
                    label = { Text("Units (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField("Transaction Date", dateIso, { dateIso = it })
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amount.trim().toDoubleOrNull()
                if (amt == null || amt <= 0.0) error = "Enter a valid amount."
                else onSave(type, amt, units.trim().toDoubleOrNull() ?: 0.0, dateIso, note)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LiabilityFormDialog(
    existing: LiabilityRecord?,
    onSave: (LiabilityRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "HOME_LOAN") }
    var lender by remember { mutableStateOf(existing?.lender.orEmpty()) }
    var original by remember { mutableStateOf(existing?.originalAmount?.toLong()?.toString().orEmpty()) }
    var outstanding by remember { mutableStateOf(existing?.outstandingAmount?.toLong()?.toString().orEmpty()) }
    var rate by remember { mutableStateOf(existing?.interestRate?.toString().orEmpty()) }
    var emi by remember { mutableStateOf(existing?.emiAmount?.toLong()?.toString().orEmpty()) }
    var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var nextEmiDate by remember { mutableStateOf(existing?.nextEmiDate.orEmpty()) }
    var status by remember { mutableStateOf(existing?.status ?: "ACTIVE") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Loan / Liability" else "Edit Loan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Loan Name *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Category", WealthConstants.loanCategories, category, { category = it })
                OutlinedTextField(value = lender, onValueChange = { lender = it }, label = { Text("Lender *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = original, onValueChange = { original = it },
                        label = { Text("Original ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = outstanding, onValueChange = { outstanding = it },
                        label = { Text("Outstanding ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rate, onValueChange = { rate = it },
                        label = { Text("Rate %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = emi, onValueChange = { emi = it },
                        label = { Text("EMI ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                DatePickerField("Start Date", startDate, { startDate = it })
                DatePickerField("Next EMI Date", nextEmiDate, { nextEmiDate = it })
                DropdownSelector("Status", listOf("ACTIVE", "CLOSED"), status, { status = it })
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val orig = original.trim().toDoubleOrNull()
                val out = outstanding.trim().toDoubleOrNull()
                if (name.isBlank() || lender.isBlank() || orig == null || out == null) {
                    error = "Fill name, lender, original and outstanding amounts."
                } else {
                    onSave(
                        LiabilityRecord(
                            id = existing?.id.orEmpty(),
                            name = name.trim(),
                            category = category,
                            lender = lender.trim(),
                            originalAmount = orig,
                            outstandingAmount = out,
                            interestRate = rate.trim().toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 0.0,
                            emiAmount = emi.trim().toDoubleOrNull() ?: 0.0,
                            startDate = startDate,
                            nextEmiDate = nextEmiDate,
                            status = status
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LoanRepaymentDialog(
    loan: LiabilityRecord,
    onSave: (Double, Double, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var total by remember { mutableStateOf(if (loan.emiAmount > 0) loan.emiAmount.toLong().toString() else "") }
    var principal by remember { mutableStateOf("") }
    var interest by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(IndianFormatters.todayIso()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Payment • ${loan.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = total, onValueChange = { total = it },
                    label = { Text("Total Paid (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = principal, onValueChange = { principal = it },
                        label = { Text("Principal ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = interest, onValueChange = { interest = it },
                        label = { Text("Interest ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                DatePickerField("Payment Date", dateIso, { dateIso = it })
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val t = total.trim().toDoubleOrNull()
                if (t == null || t <= 0.0) error = "Enter valid payment amount."
                else {
                    val p = principal.trim().toDoubleOrNull() ?: t
                    val i = interest.trim().toDoubleOrNull() ?: 0.0
                    onSave(t, p, i, dateIso, note)
                }
            }) { Text("Record") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
