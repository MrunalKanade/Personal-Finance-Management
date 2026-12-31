package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.IndianFormatters
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.WealthUiState

private data class GlobalSearchHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val moduleLabel: String,
    val amountText: String,
    val targetTab: Int,
    val targetSubTab: Int
)

@Composable
fun GlobalSearchDialog(
    state: WealthUiState,
    onSelectResult: (targetTab: Int, targetSubTab: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val hide = state.hideBalances

    val hits = remember(query, state) {
        val q = query.trim()
        if (q.length < 2) return@remember emptyList()
        buildList {
            state.properties.filter {
                it.name.contains(q, true) || it.city.contains(q, true) || it.propertyType.contains(q, true)
            }.forEach { p ->
                add(GlobalSearchHit("p_${p.id}", p.name, "${p.city} • ${p.propertyType}", "Property", IndianFormatters.formatCompactInr(p.currentValue, hide), 1, 2))
            }
            state.fixedDeposits.filter {
                it.bankName.contains(q, true) || it.referenceNo.contains(q, true) || it.status.contains(q, true)
            }.forEach { fd ->
                add(GlobalSearchHit("fd_${fd.id}", fd.bankName, "${IndianFormatters.maskReference(fd.referenceNo)} • ${fd.status}", "FD", IndianFormatters.formatCompactInr(fd.principal, hide), 1, 3))
            }
            state.investments.filter {
                it.name.contains(q, true) || it.category.contains(q, true) || it.provider.contains(q, true) || it.tickerSymbol.contains(q, true) || it.folioNumber.contains(q, true)
            }.forEach { inv ->
                add(GlobalSearchHit("inv_${inv.id}", inv.name, "${inv.category.replace('_', ' ')} • ${inv.provider}", "Investment", IndianFormatters.formatCompactInr(inv.currentValue, hide), 1, 4))
            }
            state.sipPlans.filter {
                it.name.contains(q, true) || it.fundName.contains(q, true) || it.provider.contains(q, true) || it.folioNumber.contains(q, true) || it.schemeCategory.contains(q, true) || it.status.contains(q, true)
            }.forEach { sip ->
                add(GlobalSearchHit("sip_${sip.id}", sip.name, "${sip.fundName.ifBlank { sip.provider }} • ${sip.status}", "SIP", IndianFormatters.formatCompactInr(sip.currentValue, hide), 1, 5))
            }
            state.liabilities.filter {
                it.name.contains(q, true) || it.lender.contains(q, true) || it.category.contains(q, true)
            }.forEach { loan ->
                add(GlobalSearchHit("l_${loan.id}", loan.name, "${loan.lender} • ${loan.status}", "Loan", IndianFormatters.formatCompactInr(loan.outstandingAmount, hide), 1, 7))
            }
            state.otherAssets.filter {
                it.name.contains(q, true) || it.category.contains(q, true) || it.notes.contains(q, true)
            }.forEach { a ->
                add(GlobalSearchHit("oa_${a.id}", a.name, a.category.replace('_', ' '), "Asset", IndianFormatters.formatCompactInr(a.currentValue, hide), 1, 8))
            }
            state.transactions.filter {
                it.description.contains(q, true) || it.category.contains(q, true) || it.paymentMethod.contains(q, true)
            }.take(12).forEach { t ->
                add(GlobalSearchHit("t_${t.id}", t.description.ifBlank { t.category }, "${t.category} • ${IndianFormatters.isoToDisplay(t.txnDate)}", t.txnType, IndianFormatters.formatCompactInr(t.amount, hide), if (t.txnType == "INCOME") 1 else 2, 0))
            }
            state.reminders.filter {
                it.title.contains(q, true) || it.category.contains(q, true) || it.notes.contains(q, true)
            }.forEach { r ->
                add(GlobalSearchHit("r_${r.id}", r.title, "Due ${IndianFormatters.isoToDisplay(r.dueDate)}", "Reminder", r.amount?.let { IndianFormatters.formatCompactInr(it, hide) } ?: "", 3, 0))
            }
            state.documents.filter {
                it.title.contains(q, true) || it.fileName.contains(q, true) || it.category.contains(q, true)
            }.forEach { d ->
                add(GlobalSearchHit("d_${d.id}", d.title, d.fileName, "Document", "", 3, 1))
            }
        }.take(30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search WealthVault") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Name, AMC, bank, folio, category...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                )
                if (query.trim().length < 2) {
                    Text(
                        "Type at least 2 characters to search across Properties, FDs, Investments, SIPs, Loans, Transactions, Reminders, and Documents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (hits.isEmpty()) {
                    Text(
                        "No records matched \"$query\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(hits, key = { it.id }) { hit ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectResult(hit.targetTab, hit.targetSubTab)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hit.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    StatusPill(hit.moduleLabel, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    if (hit.amountText.isNotBlank()) {
                                        Text(hit.amountText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
