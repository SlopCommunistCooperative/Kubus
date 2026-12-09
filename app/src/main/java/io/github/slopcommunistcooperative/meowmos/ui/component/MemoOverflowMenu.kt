package io.github.slopcommunistcooperative.meowmos.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusInsetItemShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme

internal class MemoMenuAction(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val onClick: () -> Unit,
)

@Composable
internal fun MemoOverflowMenu(
    onDelete: (() -> Unit)? = null,
    onArchive: (() -> Unit)? = null,
    actions: () -> List<MemoMenuAction>,
) {
    var expanded by remember { mutableStateOf(false) }
    val menuActions = actions()
    if (menuActions.isEmpty() && onArchive == null && onDelete == null) return
    Box {
        ActionIconButton(label = stringResource(R.string.more_options), onClick = { expanded = true }) {
            Icon(ImageVector.vectorResource(R.drawable.symbol_more_vert), contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = KubusCardShape,
            containerColor = KubusTheme.colors.menuSurface,
            shadowElevation = 0.dp,
        ) {
            val itemPadding = Modifier.padding(horizontal = KubusSpacing.Xs)
            val labelPadding = Modifier.padding(start = KubusSpacing.Sm)
            menuActions.forEach { action ->
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                    text = { Text(stringResource(action.label), modifier = labelPadding) },
                    shape = KubusInsetItemShape,
                    modifier = itemPadding,
                    leadingIcon = {
                        Icon(ImageVector.vectorResource(action.icon), contentDescription = null)
                    },
                )
            }
            if (onArchive != null || onDelete != null) {
                if (menuActions.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                    )
                }
                if (onArchive != null) {
                    DropdownMenuItem(
                        onClick = {
                            expanded = false
                            onArchive()
                        },
                        text = { Text(stringResource(R.string.archive), modifier = labelPadding) },
                        shape = KubusInsetItemShape,
                        modifier = itemPadding,
                        leadingIcon = {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_archive), contentDescription = null)
                        },
                    )
                }
                if (onDelete != null) {
                    DropdownMenuItem(
                        onClick = {
                            expanded = false
                            onDelete()
                        },
                        text = { Text(stringResource(R.string.delete), modifier = labelPadding) },
                        shape = KubusInsetItemShape,
                        modifier = itemPadding,
                        leadingIcon = {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_delete), contentDescription = null)
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.error,
                            leadingIconColor = MaterialTheme.colorScheme.error,
                        ),
                    )
                }
            }
        }
    }
}
