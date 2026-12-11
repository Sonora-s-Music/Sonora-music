package moe.susil.sonora.ui.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun <Tab : Enum<Tab>> ShareEditorWorkspace(
    tabs: List<Tab>,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    tabLabel: @Composable (Tab) -> String,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    compactPortrait: Boolean = false,
    preview: @Composable (Modifier) -> Unit,
    controls: @Composable (Tab) -> Unit,
) {
    val tabStates = rememberSaveableStateHolder()
    val settings: @Composable (Modifier, Boolean) -> Unit = { paneModifier, fillHeight ->
        Column(modifier = paneModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val colors = MaterialTheme.colorScheme
            val surface = if (dark) Color.White.copy(alpha = 0.09f) else colors.surfaceVariant
            val selectedSurface = if (dark) Color.White else colors.primary
            val selectedText = if (dark) Color.Black else colors.onPrimary
            val unselectedText = if (dark) Color.White else colors.onSurfaceVariant
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(surface)
                    .selectableGroup()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                tabs.forEach { tab ->
                    val active = tab == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) selectedSurface else Color.Transparent)
                            .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tabLabel(tab),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) selectedText else unselectedText,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f, fill = fillHeight)) {
                tabStates.SaveableStateProvider(selected.name) { controls(selected) }
            }
        }
    }
    BoxWithConstraints(modifier) {
        if (maxWidth >= 520.dp && (maxWidth >= 600.dp || maxWidth > maxHeight)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                preview(Modifier.weight(1f).fillMaxHeight())
                settings(Modifier.weight(1.12f).fillMaxHeight(), true)
            }
        } else if (compactPortrait) {
            val previewHeight = minOf(maxHeight * 0.46f, 260.dp)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                preview(Modifier.fillMaxWidth().height(previewHeight))
                settings(Modifier.fillMaxWidth().weight(1f, fill = false), false)
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                preview(Modifier.fillMaxWidth().weight(0.85f))
                settings(Modifier.fillMaxWidth().weight(1.15f), true)
            }
        }
    }
}
