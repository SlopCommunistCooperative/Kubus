package io.github.slopcommunistcooperative.meowmos.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.slopcommunistcooperative.meowmos.data.model.DailyUsageStat
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import java.time.LocalDate

@Composable
fun HeatmapStat(day: DailyUsageStat) {
    val extended = KubusTheme.colors
    val color = when (day.count) {
        0 -> extended.heatmapEmpty
        1 -> extended.heatmapLevel1
        2 -> extended.heatmapLevel2
        in 3..4 -> extended.heatmapLevel3
        else -> extended.heatmapLevel4
    }
    Box(
        Modifier.fillMaxSize().aspectRatio(1f, true).background(color),
        contentAlignment = Alignment.Center,
    ) {
        if (day.date == LocalDate.now()) {
            Box(
                Modifier.fillMaxSize(0.35f).background(
                    if (day.count >= 5) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}
