package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.IndianFormatters
import com.example.data.RecycleBinItem
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.components.WealthEmptyState
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PositiveGreen

@Composable
fun RecycleBinTab(
    items: List<RecycleBinItem>,
    isWide: Boolean,
    onRestore: (RecycleBinItem) -> Unit,
    onDeletePermanently: (RecycleBinItem) -> Unit,
    onEmptyBin: () -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val sorted = items.sortedByDescending { it.createdAt?.seconds ?: 0L }

    val renderItem: @Composable (RecycleBinItem) -> Unit = { item ->
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            item.title.ifBlank { item.entityType },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.summary.isNotBlank()) {
                            Text(
                                item.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "Deleted ${IndianFormatters.isoToDisplay(item.deletedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = item.entityType.replace('_', ' '),
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { onRestore(item) },
                        modifier = Modifier.testTag("recycle_restore_btn")
                    ) {
                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, tint = PositiveGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Restore", color = PositiveGreen)
                    }
                    IconButton(
                        onClick = { onDeletePermanently(item) },
                        modifier = Modifier.testTag("recycle_permanent_delete_btn")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete permanently", tint = NegativeRed, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    VaultSectionHeader(
                        title = "Recently Deleted / Recycle Bin",
                        subtitle = "Deleted records stay here until you restore them or delete permanently"
                    )
                }
                if (sorted.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onEmptyBin,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                        modifier = Modifier.testTag("recycle_empty_bin_btn")
                    ) {
                        Text("Empty Bin")
                    }
                }
            }
        }
        if (sorted.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "Recycle Bin is empty",
                    description = "Any property, FD, investment, SIP, loan, transaction, reminder, or document you delete is safely stored here for recovery."
                )
            }
        } else if (isWide) {
            items(sorted.chunked(2), key = { it.first().id }) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { entry -> Box(modifier = Modifier.weight(1f)) { renderItem(entry) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(sorted, key = { it.id }) { entry -> renderItem(entry) }
        }
    }
}
