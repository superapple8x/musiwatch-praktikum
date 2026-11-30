// Layar login P4 dan pengukuran offline dari P3.
package id.unsri.musiwatch

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.unsri.musiwatch.data.MeasurementEntity
import id.unsri.musiwatch.auth.AuthViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()   // targetSdk 36 memaksa edge-to-edge
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { SessionScreen() }
            }
        }
    }
}

@Composable
private fun SessionScreen(authVm: AuthViewModel = viewModel()) {
    val session by authVm.session.collectAsStateWithLifecycle()
    val credentials = session.credentials
    when {
        !session.loaded -> Text("Memuat sesi…", Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp))
        credentials == null -> LoginScreen(authVm)
        else -> {
            val application = LocalContext.current.applicationContext as Application
            val measurementVm: MeasurementViewModel = viewModel(key = "measurement:${credentials.userId}") {
                MeasurementViewModel(application, credentials.userId)
            }
            Screen(
                measurementVm = measurementVm,
                latencyVm = viewModel(key = "latency:${credentials.userId}"),
                onSignOut = authVm::signOut,
            )
        }
    }
}

@Composable
private fun LoginScreen(authVm: AuthViewModel) {
    val login by authVm.login.collectAsStateWithLifecycle()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Masuk ke MusiWatch", style = MaterialTheme.typography.headlineSmall) }
        item {
            OutlinedTextField(
                value = username, onValueChange = { username = it },
                label = { Text("Nama pengguna") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), enabled = !login.busy,
            )
        }
        item {
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Kata sandi") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), enabled = !login.busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
        }
        item {
            login.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    authVm.signIn(username, password)
                    password = ""
                },
                enabled = !login.busy && username.isNotBlank() && password.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (login.busy) "Sedang masuk…" else "Masuk") }
        }
    }
}

@Composable
private fun Screen(
    measurementVm: MeasurementViewModel,
    latencyVm: MainViewModel,
    onSignOut: () -> Unit,
) {
    val form by measurementVm.form.collectAsStateWithLifecycle()
    val measurements by measurementVm.measurements.collectAsStateWithLifecycle(initialValue = emptyList())
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MusiWatch", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onSignOut) { Text("Keluar") }
            }
        }
        item {
            MeasurementFields(form, measurementVm)
        }
        item {
            Text("Pengukuran", style = MaterialTheme.typography.titleLarge)
            if (measurements.isEmpty()) Text("Belum ada pengukuran.")
        }
        items(measurements, key = { it.id }) { measurement ->
            MeasurementRow(measurement, canEdit = !form.saving) {
                measurementVm.edit(measurement)
                scope.launch { listState.scrollToItem(0) }
            }
        }
        item {
            HorizontalDivider()
        }
        item {
            LatencyControls(latencyVm)
        }
    }
}

@Composable
private fun MeasurementFields(form: MeasurementForm, vm: MeasurementViewModel) {
    val isEditing = form.editing != null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (isEditing) "Ubah pengukuran" else "Tambah pengukuran",
            style = MaterialTheme.typography.titleLarge,
        )
        OutlinedTextField(
            value = form.stationId,
            onValueChange = { value -> vm.updateForm { it.copy(stationId = value) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("ID stasiun") },
            enabled = !form.saving && !isEditing,
            singleLine = true,
        )
        OutlinedTextField(
            value = form.ph,
            onValueChange = { value -> vm.updateForm { it.copy(ph = value) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("pH") },
            enabled = !form.saving,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        OutlinedTextField(
            value = form.note,
            onValueChange = { value -> vm.updateForm { it.copy(note = value) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Catatan (opsional)") },
            enabled = !form.saving,
            singleLine = true,
        )
        form.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = vm::save, enabled = !form.saving, modifier = Modifier.fillMaxWidth()) {
            Text("Simpan pengukuran")
        }
        if (isEditing) {
            TextButton(onClick = vm::cancelEdit, enabled = !form.saving) { Text("Batal") }
        }
        TextButton(onClick = vm::syncNow) { Text("Sinkronkan sekarang") }
    }
}

@Composable
private fun MeasurementRow(measurement: MeasurementEntity, canEdit: Boolean, onEdit: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("${measurement.stationId} · ${measurement.officerId}", style = MaterialTheme.typography.titleMedium)
        Text("pH ${measurement.ph ?: "—"} · ${measurement.syncState}")
        measurement.note?.let { Text(it) }
        if (measurement.syncState == "CONFLICT") {
            Text("Data di server sudah berubah. Perubahan lokal tetap tersimpan.")
        }
        if (measurement.syncState == "REJECTED") {
            Text("Server menolak pengukuran untuk stasiun ini.")
        }
        if (measurement.syncState == "SYNCED") {
            TextButton(onClick = onEdit, enabled = canEdit) { Text("Ubah") }
        }
        HorizontalDivider()
    }
}

@Composable
private fun LatencyControls(vm: MainViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Praktik 1 · Latensi API", style = MaterialTheme.typography.titleLarge)
        Text(s.baseUrl, style = MaterialTheme.typography.bodySmall)

        Button(onClick = vm::load50, enabled = !s.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Muat 50 stasiun")
        }
        Text(s.stationsLine)

        HorizontalDivider()

        Button(onClick = vm::runFlaky, enabled = !s.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Uji /v1/flaky 20x (dengan & tanpa retry)")
        }
        s.flaky.forEach { f ->
            Text("${f.label}: sukses ${f.ok}/${f.total}, gagal ${f.failed}, total ${f.durationMs} ms")
        }
        if (s.busy) Text("Berjalan...", style = MaterialTheme.typography.bodySmall)
    }
}
