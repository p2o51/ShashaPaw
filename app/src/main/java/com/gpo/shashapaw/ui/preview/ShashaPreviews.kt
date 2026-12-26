package com.gpo.shashapaw.ui.preview

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gpo.shashapaw.feature.system.SystemScreen
import com.gpo.shashapaw.navigation.ShashaNavHost
import com.gpo.shashapaw.ui.components.ExpressivePageBackground
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.theme.PawTheme

@Preview(name = "Phone Compact", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun PreviewShashaPhone() {
    PawTheme(seedOverride = 0xFF4F6DF5.toInt(), accentOverride = 0xFFE0703A.toInt()) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            ExpressivePageBackground(Modifier.fillMaxSize(), intensity = 0.32f) {
                ShashaNavHost()
            }
        }
    }
}

@Preview(name = "OPD2515 Overview Expanded", widthDp = 1260, heightDp = 840, showBackground = true)
@Composable
private fun PreviewShashaTabletLandscape() {
    PawTheme(seedOverride = 0xFF4F6DF5.toInt(), accentOverride = 0xFFE0703A.toInt()) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            ExpressivePageBackground(Modifier.fillMaxSize(), intensity = 0.32f) {
                ShashaNavHost()
            }
        }
    }
}

@Preview(name = "OPD2515 System Two-Pane", widthDp = 1260, heightDp = 840, showBackground = true)
@Composable
private fun PreviewShashaSystemTablet() {
    PawTheme(seedOverride = 0xFF4F6DF5.toInt(), accentOverride = 0xFFE0703A.toInt()) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            ExpressivePageBackground(Modifier.fillMaxSize(), intensity = 0.32f) {
                SystemScreen(tier = WidthClass.Expanded, onOpenSettings = {})
            }
        }
    }
}
