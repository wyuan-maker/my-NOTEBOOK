package com.example.notebook.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EditorActionsBar(
    saveStatus: SaveStatus,
    canUndo: Boolean,
    canRedo: Boolean,
    selectedStrokeCount: Int,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRecolorSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onDeletePage: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = saveStatusText(saveStatus),
                style = MaterialTheme.typography.labelMedium,
                color = if (saveStatus == SaveStatus.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            IconButton(onClick = onUndo, enabled = canUndo) {
                Icon(Icons.Outlined.Undo, contentDescription = "撤销")
            }
            IconButton(onClick = onRedo, enabled = canRedo) {
                Icon(Icons.Outlined.Redo, contentDescription = "重做")
            }
            if (selectedStrokeCount > 0) {
                Text(
                    text = "已选 $selectedStrokeCount 条",
                    style = MaterialTheme.typography.labelMedium
                )
                IconButton(onClick = onRecolorSelected) {
                    Icon(Icons.Outlined.GridView, contentDescription = "改为当前颜色")
                }
                IconButton(onClick = onDeleteSelected) {
                    Icon(Icons.Outlined.Delete, contentDescription = "删除所选笔迹")
                }
            }
            IconButton(onClick = onDeletePage) {
                Icon(Icons.Outlined.Delete, contentDescription = "删除当前页面")
            }
        }
    }
}

internal fun saveStatusText(status: SaveStatus): String = when (status) {
    SaveStatus.READY -> "已保存"
    SaveStatus.SAVING -> "保存中"
    SaveStatus.SAVED -> "已保存"
    SaveStatus.ERROR -> "保存失败"
}
