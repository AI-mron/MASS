package com.starvoniq.mpesamonitor.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starvoniq.mpesamonitor.MonitorViewModel
import com.starvoniq.mpesamonitor.data.CashEntryEntity
import com.starvoniq.mpesamonitor.data.SmsIssueEntity
import com.starvoniq.mpesamonitor.data.TransactionEntity
import com.starvoniq.mpesamonitor.data.TripEntity
import com.starvoniq.mpesamonitor.data.VehicleSettings
import com.starvoniq.mpesamonitor.sms.MpesSmsParser
import com.starvoniq.mpesamonitor.sms.SmsParseResult
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonitorHomeScreen(vm: MonitorViewModel, onChooseSender: () -> Unit, onRequestPermission: () -> Unit) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val count by vm.count.collectAsStateWithLifecycle()
    val total by vm.totalMinor.collectAsStateWithLifecycle()
    val issues by vm.issues.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val activeTrip by vm.activeTrip.collectAsStateWithLifecycle()
    val cashEntries by vm.cashEntries.collectAsStateWithLifecycle()
    val sender by vm.sender.collectAsStateWithLifecycle()
    val permission by vm.permission.collectAsStateWithLifecycle()
    val readPermission by vm.readPermission.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()

    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var cashOpen by rememberSaveable { mutableStateOf(false) }
    var endTripOpen by rememberSaveable { mutableStateOf(false) }
    var testOpen by rememberSaveable { mutableStateOf(false) }
    var paymentSearch by rememberSaveable { mutableStateOf("") }
    var selectedPaymentTab by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(activeTrip?.id) {
        paymentSearch = ""
        selectedPaymentTab = 0
        if (activeTrip != null) while (true) {
            delay(60_000)
            vm.syncInbox()
        }
    }

    val tripPayments = if (activeTrip == null) emptyList() else transactions.filter { it.tripId == activeTrip!!.id }
    val tripCash = if (activeTrip == null) emptyList() else cashEntries.filter { it.tripId == activeTrip!!.id }
    val mpesaPassengers = tripPayments.sumOf { it.passengerCount }
    // Generate stable passenger labels across all receipts from the same payer.
    // Receipts remain separate records, but completed fare units are shown once.
    val passengerLabelsByReference = buildMap<String, List<String>> {
        tripPayments.groupBy { it.maskedPhone }.values.forEach { payerPayments ->
            var passengerNumber = 1
            payerPayments.sortedWith(compareBy<TransactionEntity> { it.receivedAtMillis }
                .thenBy { it.transactionDateTimeMillis }.thenBy { it.reference }).forEach { payment ->
                val labels = (0 until payment.passengerCount).map {
                    val label = if (passengerNumber == 1) payment.senderName else "${payment.senderName} #${passengerNumber}"
                    passengerNumber++
                    label
                }
                put(payment.reference, labels)
            }
        }
    }
    val cashPassengers = tripCash.sumOf { it.passengerCount }
    val mpesaTotal = tripPayments.sumOf { it.amountMinor }
    val cashTotal = tripCash.sumOf { it.amountMinor }
    val totalCollected = mpesaTotal + cashTotal
    val matchingPayments = tripPayments.filter {
        paymentSearch.isBlank() ||
            it.senderName.contains(paymentSearch.trim(), ignoreCase = true) ||
            it.maskedPhone.contains(paymentSearch.trim(), ignoreCase = true)
    }
    val pendingPayments = matchingPayments.filter { !it.isConfirmed }.sortedByDescending { it.transactionDateTimeMillis }
    val confirmedPayments = matchingPayments.filter { it.isConfirmed }.sortedByDescending { it.transactionDateTimeMillis }
    val visiblePayments = if (selectedPaymentTab == 0) pendingPayments else confirmedPayments

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("MASS", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Matatu trip and payment monitor", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (activeTrip != null) {
                IconButton(onClick = { vm.syncInbox() }, enabled = !syncing) {
                    Text(
                        if (syncing) "…" else "↻",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryCard("All transactions", count.toString(), Modifier.weight(1f))
                SummaryCard("M-Pesa received", "KSh ${money(total)}", Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Vehicle and fare", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(listOf(settings.vehicleName, settings.registration).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Vehicle not configured" })
                            Text("Fare KSh ${money(settings.fareMinor)} · Capacity ${settings.capacity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { settingsOpen = true }) { Text("Configure") }
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("M-Pesa sender", fontWeight = FontWeight.SemiBold)
                            Text(sender?.number ?: "No SMS sender selected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = onChooseSender) { Text(if (sender == null) "Choose" else "Change") }
                    }
                    if (sender == null) Text("Select MPESA from the SMS senders found in your inbox. Only messages from MPESA are processed.", style = MaterialTheme.typography.bodySmall)
                    if (!permission || !readPermission) {
                        Text("SMS receive access handles new messages. Read access allows recovery of messages received while MASS was closed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = onRequestPermission) { Text("Enable SMS access") }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Current trip", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(activeTrip?.let { "Started ${dateTime(it.startedAtMillis)}" } ?: "No trip is running", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (activeTrip == null) Button(onClick = { vm.startTrip() }) { Text("Start trip") }
                    }
                    if (activeTrip != null) {
                        Text(activeTrip!!.vehicleLabel.ifBlank { "Vehicle" } + " · Fare KSh ${money(activeTrip!!.fareMinor)} · Capacity ${activeTrip!!.vehicleCapacity}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Metric("M-Pesa passengers", mpesaPassengers.toString(), Modifier.weight(1f))
                            Metric("Cash passengers", cashPassengers.toString(), Modifier.weight(1f))
                            Metric("Capacity", activeTrip!!.vehicleCapacity.toString(), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Metric("M-Pesa", "KSh ${money(mpesaTotal)}", Modifier.weight(1f))
                            Metric("Cash", "KSh ${money(cashTotal)}", Modifier.weight(1f))
                        }
                        Text("Recorded passengers: ${mpesaPassengers + cashPassengers} / ${activeTrip!!.vehicleCapacity}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (mpesaPassengers + cashPassengers > activeTrip!!.vehicleCapacity) {
                            Text("Warning: recorded paid passengers exceed vehicle capacity. Review payment counts before closing.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Total collected: KSh ${money(totalCollected)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { cashOpen = true }, modifier = Modifier.weight(1f)) { Text("Record cash") }
                            Button(onClick = { endTripOpen = true }, modifier = Modifier.weight(1f)) { Text("End trip") }
                        }
                    } else {
                        Text("Configure the vehicle, fare and capacity before starting a trip. Only M-Pesa payments timestamped from the trip start are included.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (activeTrip != null) {
            item { Text("Passengers paid", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item {
                OutlinedTextField(
                    value = paymentSearch,
                    onValueChange = { paymentSearch = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search passenger name") },
                    placeholder = { Text("Enter payer name") }
                )
            }
            item {
                TabRow(selectedTabIndex = selectedPaymentTab) {
                    Tab(selected = selectedPaymentTab == 0, onClick = { selectedPaymentTab = 0 },
                        text = { Text("To verify (${pendingPayments.size})") })
                    Tab(selected = selectedPaymentTab == 1, onClick = { selectedPaymentTab = 1 },
                        text = { Text("Confirmed (${confirmedPayments.size})") })
                }
            }
            if (tripPayments.isEmpty()) {
                item { EmptyState("No payments yet", "New M-Pesa payments will appear here.") }
            } else if (visiblePayments.isEmpty()) {
                item {
                    EmptyState(
                        if (paymentSearch.isNotBlank()) "No matching passengers" else if (selectedPaymentTab == 0) "All payments verified" else "No confirmed payments",
                        if (paymentSearch.isNotBlank()) "Try another passenger name." else if (selectedPaymentTab == 0) "New payments will appear here for verification." else "Payments you confirm will appear here."
                    )
                }
            } else items(visiblePayments, key = { "payment-${it.reference}" }) { payment ->
                TransactionCard(payment, passengerLabelsByReference[payment.reference].orEmpty(), onConfirm = { vm.confirmPayment(payment.reference) })
            }
            if (tripCash.isNotEmpty()) {
                item { Text("Cash entries", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                items(tripCash, key = { "cash-${it.id}" }) { CashCard(it) }
            }
        }
        item { Text("Trip history", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        val completedTrips = trips.filter { it.endedAtMillis != null }
        if (completedTrips.isEmpty()) item { EmptyState("No completed trips", "Trip reconciliations will be saved here.") }
        else items(completedTrips, key = { "history-${it.id}" }) { trip ->
            TripHistoryCard(
                trip,
                transactions.filter { it.tripId == trip.id },
                cashEntries.filter { it.tripId == trip.id }
            )
        }
        if (issues.isNotEmpty()) {
            item { Text("Messages needing review (${issues.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(issues, key = { "issue-${it.id}" }) { IssueCard(it) }
        }
        item {
            TextButton(onClick = { testOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Test an M-Pesa message") }
            Spacer(Modifier.height(16.dp))
        }
        }
    }

    if (settingsOpen) SettingsDialog(settings, { settingsOpen = false }) { vm.saveSettings(it); settingsOpen = false }
    if (cashOpen) CashDialog({ cashOpen = false }) { pax, amount, note -> vm.addCash(pax, amount, note); cashOpen = false }
    if (endTripOpen && activeTrip != null) {
        EndTripDialog(
            capacity = activeTrip!!.vehicleCapacity,
            fareMinor = activeTrip!!.fareMinor,
            paidPassengers = mpesaPassengers + cashPassengers,
            collectedMinor = totalCollected,
            onDismiss = { endTripOpen = false },
            onClose = { pax, reason -> vm.closeTrip(pax, reason); endTripOpen = false }
        )
    }
    if (testOpen) ManualTestDialog { testOpen = false }
}

@Composable private fun SummaryCard(label: String, value: String, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun Metric(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun TransactionCard(item: TransactionEntity, passengerLabels: List<String>, onConfirm: () -> Unit) {
    var expanded by rememberSaveable(item.reference) { mutableStateOf(false) }
    val isUnderpaid = item.paymentStatus == "UNDERPAID"
    Card(
        Modifier.fillMaxWidth().clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnderpaid) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.senderName, fontWeight = FontWeight.SemiBold)
                    Text("${item.maskedPhone} · ${timeOnly(item.transactionDateTimeMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("KSh ${money(item.amountMinor)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        if (passengerLabels.isNotEmpty()) passengerLabels.joinToString(", ")
                        else "${item.passengerCount} ${if (item.passengerCount == 1) "passenger" else "passengers"}",
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold
                    )
                    if (isUnderpaid) {
                        Surface(color = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError,
                            shape = RoundedCornerShape(7.dp)) {
                            Text("UNDERPAID — REVIEW", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Text(paymentStatusLabel(item.paymentStatus), style = MaterialTheme.typography.labelMedium,
                            color = statusColor(item.paymentStatus), fontWeight = FontWeight.Bold)
                    }
                }
                if (item.isConfirmed) {
                    Text("✓ Confirmed", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                } else {
                    TextButton(onClick = onConfirm) {
                        Text("✓ Confirm", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (expanded) {
                HorizontalDivider()
                Detail("Reference", item.reference)
                Detail("Fare used", "KSh ${money(item.fareMinor)}")
                if (item.paymentStatus == "PARTIAL" && item.fareMinor > 0L) {
                    Detail("Unmatched amount", "KSh ${money(item.amountMinor % item.fareMinor)}")
                }
                Text(item.originalSms, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable private fun CashCard(item: CashEntryEntity) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("${item.passengerCount} ${if (item.passengerCount == 1) "cash passenger" else "cash passengers"}", fontWeight = FontWeight.SemiBold)
                Text(dateTime(item.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.bodySmall)
            }
            Text("KSh ${money(item.amountMinor)}", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun TripHistoryCard(trip: TripEntity, payments: List<TransactionEntity>, cash: List<CashEntryEntity>) {
    var expanded by rememberSaveable(trip.id) { mutableStateOf(false) }
    val mpesa = payments.sumOf { it.amountMinor }
    val cashTotal = cash.sumOf { it.amountMinor }
    val passengerRecords = payments.sumOf { it.passengerCount } + cash.sumOf { it.passengerCount }
    Card(Modifier.fillMaxWidth().clickable { expanded = !expanded }, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Trip #${trip.id} · ${trip.vehicleLabel.ifBlank { "Vehicle" }}", fontWeight = FontWeight.SemiBold)
                Text("KSh ${money(mpesa + cashTotal)}", fontWeight = FontWeight.Bold)
            }
            Text("${dateTime(trip.startedAtMillis)} – ${trip.endedAtMillis?.let(::dateTime) ?: "Active"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Recorded passengers: $passengerRecords · Actual: ${trip.actualPassengerCount ?: "—"}", style = MaterialTheme.typography.bodySmall)
            if (expanded) {
                Detail("Fare", "KSh ${money(trip.fareMinor)}")
                Detail("Capacity", trip.vehicleCapacity.toString())
                Detail("M-Pesa", "KSh ${money(mpesa)}")
                Detail("Cash", "KSh ${money(cashTotal)}")
                trip.actualPassengerCount?.let {
                    val expected = it.toLong() * trip.fareMinor
                    Detail("Expected revenue", "KSh ${money(expected)}")
                    Detail("Difference", "KSh ${money(mpesa + cashTotal - expected)}")
                }
                trip.unresolvedReason?.let { Text("Closure note: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (payments.isNotEmpty()) {
                    HorizontalDivider()
                    Text("M-Pesa transactions", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    payments.forEach { payment ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${payment.senderName} · KSh ${money(payment.amountMinor)}", style = MaterialTheme.typography.bodySmall)
                                Text("${payment.passengerCount} ${if (payment.passengerCount == 1) "passenger" else "passengers"} · ${paymentStatusLabel(payment.paymentStatus)}", style = MaterialTheme.typography.labelSmall, color = statusColor(payment.paymentStatus))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun IssueCard(item: SmsIssueEntity) {
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().clickable { expanded = !expanded }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(item.reason, fontWeight = FontWeight.Medium)
            Text("${item.originatingAddress} · ${dateTime(item.receivedAtMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (expanded) Text(item.originalSms, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable private fun EmptyState(title: String, message: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable private fun Detail(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable private fun SettingsDialog(current: VehicleSettings, onDismiss: () -> Unit, onSave: (VehicleSettings) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current.vehicleName) }
    var reg by rememberSaveable { mutableStateOf(current.registration) }
    var capacity by rememberSaveable { mutableStateOf(current.capacity.toString()) }
    var fare by rememberSaveable { mutableStateOf((current.fareMinor / 100.0).toString()) }
    val capacityValue = capacity.toIntOrNull() ?: 0
    val fareValue = runCatching { BigDecimal(fare).movePointRight(2).longValueExact() }.getOrNull() ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vehicle and fare setup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Vehicle name (optional)") }, singleLine = true)
                OutlinedTextField(reg, { reg = it }, label = { Text("Registration number") }, singleLine = true)
                OutlinedTextField(capacity, { capacity = it.filter(Char::isDigit) }, label = { Text("Passenger capacity") }, singleLine = true)
                OutlinedTextField(fare, { fare = it }, label = { Text("Standard fare (KSh)") }, singleLine = true)
                Text("Amounts are converted into passenger fares. Any amount left over is flagged as partial for review.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(VehicleSettings(name, reg, capacityValue, fareValue)) }, enabled = capacityValue > 0 && fareValue > 0L) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable private fun CashDialog(onDismiss: () -> Unit, onSave: (Int, Long, String) -> Unit) {
    var passengers by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val pax = passengers.toIntOrNull() ?: 0
    val minor = runCatching { BigDecimal(amount).movePointRight(2).longValueExact() }.getOrNull() ?: -1L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record cash collection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(passengers, { passengers = it.filter(Char::isDigit) }, label = { Text("Number of cash passengers") }, singleLine = true)
                OutlinedTextField(amount, { amount = it }, label = { Text("Cash collected (KSh)") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(pax, minor, note) }, enabled = pax > 0 && minor >= 0L) { Text("Add cash") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable private fun EndTripDialog(capacity: Int, fareMinor: Long, paidPassengers: Int, collectedMinor: Long, onDismiss: () -> Unit, onClose: (Int, String?) -> Unit) {
    var actual by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    val pax = actual.toIntOrNull() ?: -1
    val expected = if (pax >= 0) pax.toLong() * fareMinor else 0L
    val mismatch = pax >= 0 && (pax != paidPassengers || expected != collectedMinor)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("End trip and reconcile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the actual number of passengers carried, not the vehicle capacity.")
                OutlinedTextField(actual, { actual = it.filter(Char::isDigit) }, label = { Text("Actual passengers") }, singleLine = true)
                Detail("Capacity", capacity.toString())
                Detail("Passengers with payment records", paidPassengers.toString())
                Detail("Expected revenue", if (pax >= 0) "KSh ${money(expected)}" else "—")
                Detail("Recorded collections", "KSh ${money(collectedMinor)}")
                if (mismatch) {
                    Text("Passenger count or revenue does not reconcile. Explain the difference to close.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(reason, { reason = it }, label = { Text("Discrepancy explanation") }, minLines = 2)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onClose(pax, reason.takeIf { mismatch }) }, enabled = pax in 0..capacity && (!mismatch || reason.isNotBlank())) { Text("Close trip") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Continue trip") } }
    )
}

@Composable private fun ManualTestDialog(onDismiss: () -> Unit) {
    var message by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<SmsParseResult?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Test an M-Pesa message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paste a confirmation SMS. This test does not save or count it.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(message, { message = it; result = null }, modifier = Modifier.fillMaxWidth(), minLines = 4, maxLines = 7, label = { Text("SMS message") })
                OutlinedButton(onClick = { result = MpesSmsParser.parse(message) }, enabled = message.isNotBlank()) { Text("Parse message") }
                when (val parsed = result) {
                    is SmsParseResult.Success -> {
                        Detail("Reference", parsed.transaction.reference)
                        Detail("Payer", parsed.transaction.senderName)
                        Detail("Amount", "KSh ${money(parsed.transaction.amountMinor)}")
                    }
                    is SmsParseResult.Failure -> Text(parsed.reason, color = MaterialTheme.colorScheme.error)
                    null -> Unit
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable private fun statusColor(status: String) = when (status) {
    "EXACT" -> MaterialTheme.colorScheme.primary
    "PARTIAL", "UNDERPAID" -> MaterialTheme.colorScheme.error
    "OVERPAID" -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun money(minor: Long) = NumberFormat.getNumberInstance(Locale("en", "KE")).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}.format(minor / 100.0)

private fun dateTime(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.ENGLISH))

private fun timeOnly(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))

private fun paymentStatusLabel(status: String) = when (status) {
    "EXACT" -> "Paid"
    "UNDERPAID" -> "Underpaid"
    "PARTIAL" -> "Partial payment"
    "OVERPAID" -> "Overpaid"
    else -> "Needs review"
}
