package com.lifttrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF0B0F14)
private val Panel = Color(0xFF151C25)
private val Accent = Color(0xFFB6F36B)
private val Muted = Color(0xFF9AA7B5)

class LiftViewModel(private val dao: LiftDao) : ViewModel() {
    val entries = dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun add(exercise: String, weight: Double, reps: Int, notes: String) {
        viewModelScope.launch { dao.insert(LiftEntry(exercise = exercise, weightKg = weight, reps = reps, notes = notes)) }
    }
    fun delete(id: Long) { viewModelScope.launch { dao.delete(id) } }
}
class LiftVmFactory(private val dao: LiftDao) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = LiftViewModel(dao) as T
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = WorkoutDatabase.get(this).liftDao()
        setContent {
            val vm: LiftViewModel = viewModel(factory = LiftVmFactory(dao))
            LiftTrackApp(vm)
        }
    }
}

@Composable
fun LiftTrackApp(vm: LiftViewModel) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf("Home") }
    var showAdd by remember { mutableStateOf(false) }
    val bestByExercise = entries.groupBy { it.exercise }.mapValues { (_, list) -> list.maxOf { it.estimatedOneRepMax } }
    val totalVolume = entries.sumOf { it.weightKg * it.reps }
    val context = LocalContext.current
    var bodyWeight by remember { mutableStateOf(context.getSharedPreferences("lifttrack_profile", 0).getString("body_weight", "") ?: "") }
    val bodyWeightKg = bodyWeight.toDoubleOrNull()?.takeIf { it > 0 }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Accent, onPrimary = Bg,
        onBackground = Color.White, onSurface = Color.White, secondary = Muted
    )) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel, contentColor = Accent) {
                listOf("Home", "Workout", "Rankings", "Progress").forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Text(when(item) { "Home" -> "⌂"; "Workout" -> "+"; "Rankings" -> "★"; else -> "↗" }) },
                        label = { Text(item) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Bg, unselectedTextColor = Muted)
                    )
                }
            }
        }, floatingActionButton = {
            if (tab == "Home" || tab == "Workout") FloatingActionButton(onClick = { showAdd = true }, containerColor = Accent, contentColor = Bg) {
                Icon(Icons.Default.Add, contentDescription = "Add workout")
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(18.dp))
                Text("LIFTTRACK", style = MaterialTheme.typography.labelLarge, color = Accent, fontWeight = FontWeight.Bold)
                Text(when(tab) { "Home" -> "Build strength. Track progress."; "Workout" -> "Your workout log"; "Rankings" -> "Your lift rankings"; else -> "Your training overview" },
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(18.dp))
                when(tab) {
                    "Home" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("Logged sets", entries.size.toString(), Modifier.weight(1f))
                            StatCard("Volume", "${"%.0f".format(totalVolume)} kg", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        StatCard("Exercises tracked", bestByExercise.size.toString(), Modifier.fillMaxWidth())
                        Spacer(Modifier.height(22.dp))
                        SectionTitle("Recent lifts")
                        EntryList(entries.take(5), vm)
                    }
                    "Workout" -> {
                        SectionTitle("All workout entries")
                        EntryList(entries, vm)
                    }
                    "Rankings" -> {
                        Text("Personal rankings are calculated from your logged lifts. Community rankings require cloud accounts and a verified ranking service.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(14.dp))
                        SectionTitle("Absolute strength · estimated 1RM")
                        bestByExercise.toList().sortedByDescending { it.second }.forEachIndexed { index, pair ->
                            RankingRow(index + 1, pair.first, "${"%.1f".format(pair.second)} kg")
                        }
                        Spacer(Modifier.height(18.dp))
                        SectionTitle("Relative strength · estimated 1RM / body weight")
                        OutlinedTextField(
                            value = bodyWeight,
                            onValueChange = { value ->
                                bodyWeight = value
                                context.getSharedPreferences("lifttrack_profile", 0).edit().putString("body_weight", value).apply()
                            },
                            label = { Text("Your body weight (kg) — optional") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (bodyWeightKg != null) {
                            bestByExercise.toList().map { it.first to (it.second / bodyWeightKg) }.sortedByDescending { it.second }.forEachIndexed { index, pair ->
                                RankingRow(index + 1, pair.first, "${"%.2f".format(pair.second)}× BW")
                            }
                        } else {
                            Text("Enter body weight to calculate relative strength (estimated 1RM ÷ body weight).", color = Muted)
                        }
                    }
                    else -> {
                        SectionTitle("Progress summary")
                        StatCard("Total logged volume", "${"%.1f".format(totalVolume)} kg-reps", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        StatCard("Personal records", bestByExercise.size.toString(), Modifier.fillMaxWidth())
                        Spacer(Modifier.height(18.dp))
                        SectionTitle("Best estimated 1RM")
                        bestByExercise.toList().sortedByDescending { it.second }.forEach { RankingRow(0, it.first, "${"%.1f".format(it.second)} kg") }
                    }
                }
            }
        }
        if (showAdd) AddLiftDialog(onDismiss = { showAdd = false }, onSave = { name, weight, reps, notes ->
            vm.add(name, weight, reps, notes); showAdd = false
        })
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Muted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            Text(value, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}
@Composable fun SectionTitle(text: String) { Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Spacer(Modifier.height(10.dp)) }

@Composable
fun RankingRow(rank: Int, name: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp).background(Panel, RoundedCornerShape(12.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (rank > 0) Text("#$rank", color = Accent, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
        Text(name, color = Color.White, modifier = Modifier.weight(1f))
        Text(value, color = Accent, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EntryList(entries: List<LiftEntry>, vm: LiftViewModel) {
    if (entries.isEmpty()) {
        Text("No workouts yet. Tap + to log your first lift.", color = Muted, modifier = Modifier.padding(vertical = 16.dp))
    } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        items(entries, key = { it.id }) { e ->
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.exercise, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("${e.weightKg} kg × ${e.reps} reps  ·  1RM est. ${"%.1f".format(e.estimatedOneRepMax)} kg", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Text(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(e.dateMillis)), color = Muted, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { vm.delete(e.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete entry", tint = Muted) }
            }
        }
    }
}

@Composable
fun AddLiftDialog(onDismiss: () -> Unit, onSave: (String, Double, Int, String) -> Unit) {
    val exercises = listOf("Squat", "Bench Press", "Deadlift", "Overhead Press", "Barbell Row", "Pull-up", "Leg Press", "Lat Pulldown", "Seated Cable Row", "Chest Press Machine", "Leg Extension", "Other")
    var exercise by remember { mutableStateOf(exercises.first()) }
    var weight by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("5") }
    var notes by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val valid = (weight.toDoubleOrNull() ?: 0.0) > 0 && (reps.toIntOrNull() ?: 0) > 0
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Log a lift") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(exercise) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    exercises.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { exercise = it; expanded = false }) }
                }
            }
            OutlinedTextField(weight, { weight = it }, label = { Text("Weight (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            OutlinedTextField(reps, { reps = it }, label = { Text("Reps") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = { onSave(exercise, weight.toDouble(), reps.toInt(), notes) }, enabled = valid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
