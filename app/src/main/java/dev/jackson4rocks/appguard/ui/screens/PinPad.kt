package dev.jackson4rocks.appguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PinPad(
    enabled: Boolean = true,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit
) {
    val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "\u232B")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(4) { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                repeat(3) { col ->
                    val index = row * 3 + col
                    val digit = digits[index]
                    if (digit.isNotEmpty()) {
                        Button(
                            onClick = { if (enabled) onDigit(digit.first()) },
                            enabled = enabled,
                            modifier = Modifier
                                .fillMaxWidth(0.3f)
                                .height(56.dp)
                        ) {
                            Text(digit, style = MaterialTheme.typography.titleLarge)
                        }
                    } else {
                        Spacer(modifier = Modifier.fillMaxWidth(0.3f).height(56.dp))
                    }
                }
            }
        }
    }
}