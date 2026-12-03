package dev.jackson4rocks.appguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PinDots(pin: String, maxLength: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        repeat(maxLength) { index ->
            val isFilled = index < pin.length
            Box(
                modifier = Modifier.width(16.dp).height(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isFilled) {
                    Text("\u25CF", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}