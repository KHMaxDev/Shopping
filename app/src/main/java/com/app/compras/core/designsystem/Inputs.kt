package com.app.compras.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

@Composable
internal fun Field(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
}

@Composable
internal fun SelectValue(label: String,value: String,options: List<String>,select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("$label · $value ▾") }
        DropdownMenu(open,{ open = false }) {
            options.forEach { item -> DropdownMenuItem(text = { Text(item) },onClick = { open = false; select(item) }) }
        }
    }
}
