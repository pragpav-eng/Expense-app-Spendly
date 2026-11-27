package com.spendly.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.HomeCard
import com.spendly.app.data.HomeItem
import com.spendly.app.data.HomeSection
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.screens.home.homeCardIcon
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private fun sectionIcon(s: HomeSection): ImageVector = when (s) {
    HomeSection.OVERVIEW -> Icons.Rounded.GridView
    HomeSection.SMS -> Icons.Rounded.Sms
    HomeSection.TEMPLATES -> Icons.Rounded.StickyNote2
    HomeSection.CALENDAR -> Icons.Rounded.CalendarMonth
    HomeSection.TREND -> Icons.Rounded.ShowChart
    HomeSection.BUDGETS -> Icons.Rounded.Savings
    HomeSection.RECENT -> Icons.Rounded.Receipt
}

/** Drag-to-reorder + toggle for both overview cards and home sections. */
@Composable
fun CustomizeScreen(nav: NavController) {
    val repo = LocalRepo.current
    val settings = appSettings()
    var cards by remember { mutableStateOf(settings.cards) }
    var sections by remember { mutableStateOf(settings.sections) }
    LaunchedEffect(settings.cards, settings.sections) { cards = settings.cards; sections = settings.sections }
    val haptic = LocalHapticFeedback.current

    val listState = rememberLazyListState()
    // List layout: [header "Overview cards"] + cards + [header "Sections"] + sections
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        val f = from.key as String
        val t = to.key as String
        if (f.startsWith("c_") && t.startsWith("c_")) {
            val l = cards.toMutableList()
            l.add(l.indexOfFirst { "c_" + it.key.name == t }, l.removeAt(l.indexOfFirst { "c_" + it.key.name == f }))
            cards = l
        } else if (f.startsWith("s_") && t.startsWith("s_")) {
            val l = sections.toMutableList()
            l.add(l.indexOfFirst { "s_" + it.key.name == t }, l.removeAt(l.indexOfFirst { "s_" + it.key.name == f }))
            sections = l
        }
        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    fun persist() = repo.settings { setCards(cards); setSections(sections) }

    ScreenScaffold("Customize home screen", { persist(); nav.popBackStack() }, actions = {
        TextButton(onClick = {
            repo.settings {
                setCards(com.spendly.app.data.Settings().cards); setSections(com.spendly.app.data.Settings().sections)
            }
        }) { Text("Reset") }
    }) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "h_cards") { Header("Overview cards") }
            itemsIndexed(cards, key = { _, it -> "c_" + it.key.name }) { _, item ->
                ReorderableItem(reorder, key = "c_" + item.key.name) { dragging ->
                    Row2(homeCardIcon(item.key), item.key.title, item.enabled, dragging, Modifier.draggableHandle(onDragStopped = { persist() }),
                        tag = when (com.spendly.app.ui.screens.home.tileSize(item.key)) {
                            com.spendly.app.ui.screens.home.TileSize.WIDE -> "Wide"
                            com.spendly.app.ui.screens.home.TileSize.SMALL -> "Tile"
                            com.spendly.app.ui.screens.home.TileSize.CHIP -> "Chip"
                        }) { on ->
                        cards = cards.map { if (it.key == item.key) HomeItem(it.key, on) else it }; persist()
                    }
                }
            }
            item(key = "h_sections") { Header("Sections") }
            itemsIndexed(sections, key = { _, it -> "s_" + it.key.name }) { _, item ->
                ReorderableItem(reorder, key = "s_" + item.key.name) { dragging ->
                    Row2(sectionIcon(item.key), item.key.title, item.enabled, dragging, Modifier.draggableHandle(onDragStopped = { persist() }),
                        toggleable = item.key != HomeSection.OVERVIEW || true) { on ->
                        sections = sections.map { if (it.key == item.key) HomeItem(it.key, on) else it }; persist()
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp))
}

@Composable
private fun Row2(icon: ImageVector, title: String, enabled: Boolean, dragging: Boolean, handle: Modifier, toggleable: Boolean = true, tag: String? = null, onToggle: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (dragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer,
        modifier = if (dragging) Modifier.shadow(8.dp, RoundedCornerShape(20.dp)) else Modifier,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.DragHandle, "Drag to reorder", handle.padding(8.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (tag != null) {
                com.spendly.app.ui.components.Tag(tag)
                Spacer(Modifier.width(10.dp))
            }
            if (toggleable) Switch(enabled, onToggle)
        }
    }
}
