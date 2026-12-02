package com.soulbrowser.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun pinTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SoulColors.Text,
    unfocusedTextColor = SoulColors.Text,
    errorTextColor = SoulColors.Text,
    cursorColor = SoulColors.Lavender,
    errorCursorColor = SoulColors.Rose,
    focusedBorderColor = SoulColors.Lavender,
    unfocusedBorderColor = SoulColors.Border,
    errorBorderColor = SoulColors.Rose,
    focusedLabelColor = SoulColors.Lavender,
    unfocusedLabelColor = SoulColors.Muted,
    errorLabelColor = SoulColors.Rose,
    focusedPlaceholderColor = SoulColors.Muted,
    unfocusedPlaceholderColor = SoulColors.Muted
)

@Composable
private fun PinDialogHeader(title: String, accent: Color = SoulColors.Lavender) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = SoulColors.Text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PinVisibilityAndClearTrailing(
    hasValue: Boolean,
    showPin: Boolean,
    onClear: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (hasValue) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear PIN",
                    tint = SoulColors.Muted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        IconButton(
            onClick = onToggleVisibility,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (showPin) "Hide PIN" else "Show PIN",
                tint = SoulColors.Muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun AppLockPinVerifyDialog(
    title: String = "Unlock Private Space",
    onVerify: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val candidate = pin.trim()
        when {
            !AppLockPinStore.isValidPinFormat(candidate) -> {
                errorMessage = "Enter your 4–8 digit PIN."
            }
            onVerify(candidate) -> {
                errorMessage = null
                onSuccess()
            }
            else -> {
                errorMessage = "Incorrect PIN. Try again."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        title = { PinDialogHeader(title = title, accent = SoulColors.Lavender) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "Enter your 4–8 digit Private Space PIN to continue.",
                    color = SoulColors.Muted,
                    fontSize = 12.5.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(8)
                        errorMessage = null
                    },
                    label = { Text("App PIN") },
                    placeholder = { Text("4–8 digits") },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    trailingIcon = {
                        PinVisibilityAndClearTrailing(
                            hasValue = pin.isNotEmpty(),
                            showPin = showPin,
                            onClear = {
                                pin = ""
                                errorMessage = null
                            },
                            onToggleVisibility = { showPin = !showPin }
                        )
                    },
                    colors = pinTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        color = SoulColors.Rose,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoulColors.Muted)
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                enabled = pin.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoulColors.Lavender,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Unlock", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun AppLockPinSetupDialog(
    hasExistingPin: Boolean,
    onSavePin: (String) -> Unit,
    onClearPin: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun save() {
        val clean = pin.trim()
        val cleanConfirm = confirmPin.trim()
        when {
            !AppLockPinStore.isValidPinFormat(clean) -> {
                errorMessage = "PIN must be 4 to 8 numeric digits."
            }
            clean != cleanConfirm -> {
                errorMessage = "PIN entries do not match."
            }
            else -> {
                errorMessage = null
                onSavePin(clean)
                onDismiss()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        title = {
            PinDialogHeader(
                title = if (hasExistingPin) "Change Private Space PIN" else "Set Private Space PIN",
                accent = SoulColors.Rose
            )
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = if (hasExistingPin) {
                        "Enter a new 4–8 digit numeric PIN to update your lock, or clear it below."
                    } else {
                        "Lock Private Space with a 4–8 digit numeric PIN—useful on devices without biometric or keyguard lock."
                    },
                    color = SoulColors.Muted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(8)
                        errorMessage = null
                    },
                    label = { Text("New PIN (4–8 digits)") },
                    placeholder = { Text("Enter 4–8 digits") },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Next
                    ),
                    trailingIcon = {
                        PinVisibilityAndClearTrailing(
                            hasValue = pin.isNotEmpty(),
                            showPin = showPin,
                            onClear = {
                                pin = ""
                                errorMessage = null
                            },
                            onToggleVisibility = { showPin = !showPin }
                        )
                    },
                    colors = pinTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(8)
                        errorMessage = null
                    },
                    label = { Text("Confirm PIN") },
                    placeholder = { Text("Re-enter PIN") },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    trailingIcon = {
                        PinVisibilityAndClearTrailing(
                            hasValue = confirmPin.isNotEmpty(),
                            showPin = showPin,
                            onClear = {
                                confirmPin = ""
                                errorMessage = null
                            },
                            onToggleVisibility = { showPin = !showPin }
                        )
                    },
                    colors = pinTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        color = SoulColors.Rose,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (hasExistingPin) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onClearPin()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, SoulColors.Rose.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = SoulColors.Rose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Clear existing PIN",
                            color = SoulColors.Rose,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoulColors.Muted)
            }
        },
        confirmButton = {
            Button(
                onClick = { save() },
                enabled = pin.isNotEmpty() && confirmPin.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoulColors.Lavender,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (hasExistingPin) "Update PIN" else "Save PIN", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
