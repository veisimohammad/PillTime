package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.db.PersonEntity
import com.example.data.db.PrescriptionEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.PersonChipBadge
import com.example.ui.theme.MedicineColorOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(
    people: List<PersonEntity>,
    medicineCountsByPerson: Map<Long, Int>,
    onSave: (PersonEntity) -> Unit,
    onDelete: (PersonEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var editingPerson by remember { mutableStateOf<PersonEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PersonEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مدیریت افراد", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "بازگشت")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingPerson = null
                    showDialog = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("افزودن فرد") },
                modifier = Modifier.height(56.dp),
            )
        },
    ) { innerPadding ->
        if (people.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.People,
                title = "فردی ثبت نشده",
                subtitle = "اعضای خانواده یا بیماران خود را اضافه کنید.",
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(people, key = { it.id }) { person ->
                    val count = medicineCountsByPerson[person.id] ?: 0
                    val accent = Color(person.colorHex)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${person.relation} • ${PersianFormat.digits(count)} دارو",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (person.notes.isNotBlank()) {
                                    Text(person.notes, style = MaterialTheme.typography.bodySmall, color = accent)
                                }
                            }
                            IconButton(onClick = {
                                editingPerson = person
                                showDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "ویرایش")
                            }
                            if (people.size > 1) {
                                IconButton(onClick = { pendingDelete = person }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        PersonEditDialog(
            existing = editingPerson,
            onSave = {
                onSave(it)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }

    pendingDelete?.let { person ->
        ConfirmDeleteDialog(
            title = "حذف فرد",
            message = "با حذف «${person.name}»، داروها و نسخه‌های مربوط به او نیز حذف می‌شوند. ادامه می‌دهید؟",
            onConfirm = {
                onDelete(person)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun PersonEditDialog(
    existing: PersonEntity?,
    onSave: (PersonEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var relation by remember { mutableStateOf(existing?.relation ?: "خانواده") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: MedicineColorOptions.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "افزودن فرد جدید" else "ویرایش فرد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام *") },
                    placeholder = { Text("مثلاً مادر، پدر، خودم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("نسبت / برچسب") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت (حساسیت، گروه خون...)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MedicineColorOptions.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = hex },
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            PersonEntity(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                relation = relation.trim().ifBlank { "شخصی" },
                                colorHex = colorHex,
                                notes = notes.trim(),
                                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.height(48.dp),
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("انصراف")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrescriptionsScreen(
    prescriptions: List<PrescriptionEntity>,
    people: List<PersonEntity>,
    medicineCountsByPrescription: Map<Long, Int>,
    onSave: (PrescriptionEntity) -> Unit,
    onDelete: (PrescriptionEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val peopleMap = remember(people) { people.associateBy { it.id } }
    var editing by remember { mutableStateOf<PrescriptionEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PrescriptionEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مدیریت نسخه‌ها", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "بازگشت")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editing = null
                    showDialog = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("نسخه جدید") },
                modifier = Modifier.height(56.dp),
            )
        },
    ) { innerPadding ->
        if (prescriptions.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Description,
                title = "هنوز نسخه‌ای ثبت نشده",
                subtitle = "نسخه‌های پزشک را با نام پزشک، تاریخ شمسی و توضیحات ذخیره کنید تا داروها دسته‌بندی شوند.",
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(prescriptions, key = { it.id }) { pr ->
                    val person = peopleMap[pr.personId]
                    val medCount = medicineCountsByPrescription[pr.id] ?: 0
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pr.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    if (pr.doctorName.isNotBlank()) {
                                        Text("پزشک: ${pr.doctorName}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        text = "تاریخ: ${JalaliCalendar.formatFull(pr.dateMillis)} • ${PersianFormat.digits(medCount)} دارو",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = {
                                    editing = pr
                                    showDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "ویرایش نسخه")
                                }
                                IconButton(onClick = { pendingDelete = pr }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف نسخه", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (person != null) {
                                PersonChipBadge(name = person.name, colorHex = person.colorHex)
                            }
                            if (pr.notes.isNotBlank()) {
                                Text(pr.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        PrescriptionEditDialog(
            existing = editing,
            people = people,
            onSave = {
                onSave(it)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }

    pendingDelete?.let { pr ->
        ConfirmDeleteDialog(
            title = "حذف نسخه",
            message = "با حذف نسخه «${pr.title}»، داروهای آن به حالت «بدون نسخه» منتقل می‌شوند.",
            onConfirm = {
                onDelete(pr)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun PrescriptionEditDialog(
    existing: PrescriptionEntity?,
    people: List<PersonEntity>,
    onSave: (PrescriptionEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var doctor by remember { mutableStateOf(existing?.doctorName ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var personId by remember { mutableLongStateOf(existing?.personId ?: people.firstOrNull()?.id ?: 0L) }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "ثبت نسخه جدید" else "ویرایش نسخه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان نسخه *") },
                    placeholder = { Text("مثلاً نسخه قلب، چکاپ پاییز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text("نام پزشک") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    people.forEach { p ->
                        FilterChip(
                            selected = personId == p.id,
                            onClick = { personId = p.id },
                            label = { Text(p.name) },
                            modifier = Modifier.height(44.dp),
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(JalaliCalendar.formatShort(dateMillis))
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت نسخه") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            PrescriptionEntity(
                                id = existing?.id ?: 0L,
                                personId = personId.takeIf { it > 0L } ?: (people.firstOrNull()?.id ?: 0L),
                                title = title.trim(),
                                doctorName = doctor.trim(),
                                dateMillis = dateMillis,
                                notes = notes.trim(),
                                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.height(48.dp),
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("انصراف")
            }
        },
    )

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialMillis = dateMillis,
            onSelect = {
                dateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
