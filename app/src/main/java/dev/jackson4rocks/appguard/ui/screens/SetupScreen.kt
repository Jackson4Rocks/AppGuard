package dev.jackson4rocks.appguard.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.PinStore
import kotlinx.coroutines.launch

@Composable
fun SetupScreen(prefs: AppPreferences, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val confirming = firstPin != null

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.width(96.dp).height(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("S", style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.height(16.dp))
                Text("Security setup", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (confirming) "Confirm your PIN" else "Create a PIN to protect your apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Use at least 4 digits. You'll need it (or biometrics) to unlock protected apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
                Spacer(Modifier.height(24.dp))
                PinDots(pin = pin, maxLength = 8)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = error ?: " ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(20.dp)
                )
                Spacer(Modifier.height(8.dp))
                PinPad(
                    enabled = pin.length < PinStore.MAX_PIN_LENGTH,
                    onDigit = { digit -> if (pin.length < PinStore.MAX_PIN_LENGTH) { error = null; pin += digit } },
                    onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) }
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (!PinStore.isValidFormat(pin)) {
                            error = "PIN must be at least 4 digits."
                            return@Button
                        }
                        if (!confirming) {
                            firstPin = pin
                            pin = ""
                            error = null
                        } else if (pin != firstPin) {
                            firstPin = null
                            pin = ""
                            error = "PINs do not match. Start again."
                        } else {
                            scope.launch {
                                val salt = PinStore.generateSalt()
                                prefs.setPin(PinStore.hash(pin, salt), salt)
                                onDone()
                            }
                        }
                    },
                    enabled = pin.length >= PinStore.MIN_PIN_LENGTH,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (confirming) "Confirm PIN" else "Next")
                }
                if (confirming) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { firstPin = null; pin = ""; error = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Start over") }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}