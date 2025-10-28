package com.example.a501hw4_1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CounterTheme {
                CounterApp()
            }
        }
    }
}

// ViewModel - stores all the app data and survives rotation
// this is where the business logic lives, separate from UI
class CounterViewModel : ViewModel() {

    // _count is private so only ViewModel can change it
    private val _count = MutableStateFlow(0)
    // count is public but read-only - UI can observe but not modify
    // this is the single source of truth for the counter value
    val count: StateFlow<Int> = _count.asStateFlow()

    // same pattern for auto mode - tracks if background incrementing is on
    private val _isAutoMode = MutableStateFlow(false)
    val isAutoMode: StateFlow<Boolean> = _isAutoMode.asStateFlow()

    // stores how many seconds to wait between auto increments
    // default is 3 seconds, but user can change in settings
    private val _autoInterval = MutableStateFlow(3)
    val autoInterval: StateFlow<Int> = _autoInterval.asStateFlow()

    // increment function - adds 1 to counter
    // called when user taps +1 button
    fun increment() {
        _count.value += 1
    }

    // decrement function - subtracts 1 from counter
    // called when user taps -1 button
    fun decrement() {
        _count.value -= 1
    }

    // reset function - sets counter back to 0
    // called when user taps reset button
    fun reset() {
        _count.value = 0
    }

    // toggles auto mode on/off
    // if turning on, starts the background coroutine
    fun toggleAutoMode() {
        _isAutoMode.value = !_isAutoMode.value
        if (_isAutoMode.value) {
            startAutoIncrement() // kick off the coroutine
        }
    }

    // updates the interval when user changes it in settings
    fun setInterval(seconds: Int) {
        _autoInterval.value = seconds
    }

    // this is where the magic happens - background coroutine!
    // viewModelScope automatically cancels when ViewModel is destroyed
    // so no memory leaks
    private fun startAutoIncrement() {
        viewModelScope.launch {
            // keeps looping as long as auto mode is on
            while (_isAutoMode.value) {
                // delay is a suspend function - pauses without blocking main thread
                // converts seconds to milliseconds (* 1000)
                delay(_autoInterval.value * 1000L)

                // double check auto mode is still on after waiting
                // (user might have turned it off while we were sleeping)
                if (_isAutoMode.value) {
                    _count.value += 1
                }
            }
        }
    }
}

@Composable
fun CounterApp(viewModel: CounterViewModel = remember { CounterViewModel() }) {
    // collectAsState() converts StateFlow to Compose state
    // whenever StateFlow emits new value, UI recomposes automatically
    // this is unidirectional data flow - state flows down from ViewModel
    val count by viewModel.count.collectAsState()
    val isAutoMode by viewModel.isAutoMode.collectAsState()
    val autoInterval by viewModel.autoInterval.collectAsState()

    // local UI state for showing/hiding settings dialog
    // this doesn't need to survive rotation so remember is fine
    var showSettings by remember { mutableStateOf(false) }

    // Scaffold gives us the basic app structure with top bar
    Scaffold(
        topBar = {
            TopBar(onSettingsClick = { showSettings = true })
        }
    ) { padding ->
        // main content area - centered vertically and horizontally
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // app title at the top
            Text(
                text = "Counter++",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(32.dp))

            // big card showing the current count
            // 200x200 square with colored background
            Card(
                modifier = Modifier.size(200.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // huge number display - 72sp is pretty big
                    Text(
                        text = count.toString(),
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // status card showing if auto mode is active
            // changes color based on auto mode state - visual feedback
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isAutoMode)
                        MaterialTheme.colorScheme.secondaryContainer // green-ish when on
                    else
                        MaterialTheme.colorScheme.surfaceVariant // gray when off
                )
            ) {
                Text(
                    text = "Auto mode: ${if (isAutoMode) "ON" else "OFF"}",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // row of increment/decrement buttons
            // side by side with spacing between them
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // decrement button - subtracts 1
                // events flow UP to ViewModel
                Button(
                    onClick = { viewModel.decrement() },
                    modifier = Modifier.size(80.dp, 56.dp)
                ) {
                    Text("-1", fontSize = 20.sp)
                }

                // increment button - adds 1
                Button(
                    onClick = { viewModel.increment() },
                    modifier = Modifier.size(80.dp, 56.dp)
                ) {
                    Text("+1", fontSize = 20.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // second row with reset and auto toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // reset button - outlined style (just border, no fill)
                OutlinedButton(
                    onClick = { viewModel.reset() },
                    modifier = Modifier.width(120.dp)
                ) {
                    Text("Reset")
                }

                // auto mode toggle button
                // text and color change based on current state
                Button(
                    onClick = { viewModel.toggleAutoMode() },
                    modifier = Modifier.width(120.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAutoMode)
                            MaterialTheme.colorScheme.secondary // different color when active
                        else
                            MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(if (isAutoMode) "Stop Auto" else "Start Auto")
                }
            }

            // only show this text when auto mode is running
            // tells user how often it's incrementing
            if (isAutoMode) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Auto-incrementing every ${autoInterval}s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // settings dialog pops up when user clicks settings icon
        // overlays on top of main content
        if (showSettings) {
            SettingsDialog(
                currentInterval = autoInterval,
                onDismiss = { showSettings = false },
                onIntervalChange = { viewModel.setInterval(it) }
            )
        }
    }
}

// top app bar with title and settings button
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(onSettingsClick: () -> Unit) {
    TopAppBar(
        title = { Text("Counter++") },
        actions = {
            // settings icon button on the right
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

// settings dialog to configure auto-increment interval
// shows up as a popup over the main screen
@Composable
fun SettingsDialog(
    currentInterval: Int,
    onDismiss: () -> Unit,
    onIntervalChange: (Int) -> Unit
) {
    // local state for tracking selected option before saving
    // starts with current interval value
    var selectedInterval by remember { mutableIntStateOf(currentInterval) }

    AlertDialog(
        onDismissRequest = onDismiss, // close if user taps outside
        title = { Text("Auto-Increment Settings") },
        text = {
            Column {
                Text("Select auto-increment interval:")
                Spacer(modifier = Modifier.height(16.dp))

                // list of interval options: 1, 2, 3, 5, or 10 seconds
                // radio buttons so only one can be selected
                listOf(1, 2, 3, 5, 10).forEach { seconds ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedInterval == seconds,
                            onClick = { selectedInterval = seconds }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // pluralize "second" if more than 1
                        Text("$seconds second${if (seconds > 1) "s" else ""}")
                    }
                }
            }
        },
        confirmButton = {
            // save button - applies the change and closes dialog
            TextButton(onClick = {
                onIntervalChange(selectedInterval) // update ViewModel
                onDismiss() // close dialog
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            // cancel button - closes without saving
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// basic Material3 theme wrapper
@Composable
fun CounterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(),
        content = content
    )
}