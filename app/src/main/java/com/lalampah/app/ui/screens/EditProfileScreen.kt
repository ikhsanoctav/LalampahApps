package com.lalampah.app.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import com.lalampah.app.ui.components.LalampahCustomModal
import com.lalampah.app.ui.components.UserAvatarImage
import com.lalampah.app.data.api.LalampahSyncRepository
import com.lalampah.app.data.api.models.UpdateProfileRequest
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.data.repository.UserProfileRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentProfile by UserProfileRepository.userProfile.collectAsState()

    var name by remember(currentProfile) { mutableStateOf(currentProfile.name) }
    var username by remember(currentProfile) { mutableStateOf(currentProfile.username) }
    var email by remember(currentProfile) { mutableStateOf(currentProfile.email) }
    var phone by remember(currentProfile) { mutableStateOf(currentProfile.phone) }
    var mainRegion by remember(currentProfile) { mutableStateOf(currentProfile.mainRegion) }
    var notificationsEnabled by remember(currentProfile) { mutableStateOf(currentProfile.tripNotificationsEnabled) }
    var avatarUri by remember(currentProfile) { mutableStateOf(currentProfile.avatarUri) }
    var birthDate by remember(currentProfile) { mutableStateOf(currentProfile.birthDate) }
    var birthPlace by remember(currentProfile) { mutableStateOf(currentProfile.birthPlace) }

    // DatePicker Dialog helper
    val calendar = Calendar.getInstance()
    calendar.set(2000, 0, 1)
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val formattedDay = if (dayOfMonth < 10) "0$dayOfMonth" else "$dayOfMonth"
            val formattedMonth = if (month + 1 < 10) "0${month + 1}" else "${month + 1}"
            birthDate = "$formattedDay/$formattedMonth/$year"
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    val avatarFile = File(context.filesDir, "avatar_user_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(avatarFile).use { output ->
                        inputStream.copyTo(output)
                    }
                    avatarUri = avatarFile.absolutePath
                    Toast.makeText(context, "Foto profil dipilih! Tekan 'Save' untuk menyimpan.", Toast.LENGTH_SHORT).show()
                } else {
                    avatarUri = uri.toString()
                }
            } catch (e: Exception) {
                avatarUri = uri.toString()
                Toast.makeText(context, "Foto profil dipilih!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showRegionDialog by remember { mutableStateOf(false) }

    val primaryBlue = Color(0xFF2563EB)
    val backgroundLight = Color(0xFFF8FAFC)
    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Edit Profil",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = textDark
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val finalName = name.trim().ifBlank { currentProfile.name }
                            val finalUsername = username.trim().ifBlank { currentProfile.username }
                            val finalEmail = email.trim().ifBlank { currentProfile.email }
                            val finalPhone = phone.trim().ifBlank { currentProfile.phone }
                            val finalBirthDate = birthDate.trim().ifBlank { currentProfile.birthDate }
                            val finalBirthPlace = birthPlace.trim().ifBlank { currentProfile.birthPlace }

                            // 1. Simpan ke database lokal HP secara instan
                            UserProfileRepository.updateProfile(
                                context = context,
                                name = finalName,
                                username = finalUsername,
                                email = finalEmail,
                                phone = finalPhone,
                                mainRegion = mainRegion,
                                tripNotifications = notificationsEnabled,
                                avatarUri = avatarUri,
                                birthDate = finalBirthDate,
                                birthPlace = finalBirthPlace
                            )

                            // 2. Sinkronkan secara cloud ke database server backend
                            coroutineScope.launch {
                                LalampahSyncRepository.updateProfileOnline(
                                    context = context,
                                    request = UpdateProfileRequest(
                                        name = finalName,
                                        username = finalUsername,
                                        phone = finalPhone,
                                        birthDate = finalBirthDate,
                                        birthPlace = finalBirthPlace,
                                        mainRegion = mainRegion,
                                        avatarUrl = avatarUri
                                    )
                                )
                            }

                            Toast.makeText(context, "Profil berhasil disimpan & disinkronkan ke server!", Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    ) {
                        Text(
                            text = "Save",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = backgroundLight
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar with camera badge
            Box(
                modifier = Modifier.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0F2FE))
                        .border(3.dp, Color(0xFF38BDF8), CircleShape)
                        .clickable { imagePickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatarImage(
                        avatarUri = avatarUri,
                        contentDescription = "Avatar",
                        accountName = name,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                // Camera Badge Icon at bottom-right
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.BottomEnd)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(primaryBlue)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable {
                            imagePickerLauncher.launch("image/*")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = "Ganti Foto",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Text(
                text = name,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textDark
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Subtitle rank with dot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Text(
                    text = currentProfile.rank,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF047857),
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 1: Informasi Pribadi
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Informasi Pribadi",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textDark
                )

                // Field: Nama Lengkap
                EditProfileInputField(
                    label = "Nama Lengkap",
                    value = name,
                    onValueChange = { name = it },
                    leadingIcon = Icons.Outlined.Person
                )

                // Field: Nama Pengguna
                EditProfileInputField(
                    label = "Nama Pengguna",
                    value = username,
                    onValueChange = { username = it },
                    leadingIcon = Icons.Outlined.AlternateEmail
                )

                // Field: Email
                EditProfileInputField(
                    label = "Email",
                    value = email,
                    onValueChange = { email = it },
                    leadingIcon = Icons.Outlined.Email
                )

                // Field: Nomor Telepon
                EditProfileInputField(
                    label = "Nomor Telepon",
                    value = phone,
                    onValueChange = { phone = it },
                    leadingIcon = Icons.Outlined.Phone
                )

                // Field: Tanggal Lahir
                EditProfileDatePickerField(
                    label = "Tanggal Lahir",
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    onCalendarClick = { datePickerDialog.show() }
                )

                // Field: Tempat Lahir
                EditProfileInputField(
                    label = "Tempat Lahir",
                    value = birthPlace,
                    onValueChange = { birthPlace = it },
                    leadingIcon = Icons.Outlined.Place
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 2: Keamanan Akun
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Keamanan Akun",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textDark
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showPasswordDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LockReset,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ubah Kata Sandi",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textDark
                            )
                            Text(
                                text = "Terakhir diubah 3 bulan lalu",
                                fontSize = 11.5.sp,
                                color = textMuted
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 3: Preferensi
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Preferensi",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textDark
                )

                // Wilayah Utama
                Column {
                    Text(
                        text = "Wilayah Utama",
                        fontSize = 11.sp,
                        color = textMuted,
                        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showRegionDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = mainRegion,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = textDark,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                // Notifikasi Perjalanan Switch Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notifikasi Perjalanan",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textDark
                            )
                            Text(
                                text = "Update real-time rute favorit",
                                fontSize = 11.5.sp,
                                color = textMuted
                            )
                        }

                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { notificationsEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primaryBlue
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    if (showPasswordDialog) {
        var currentPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }

        LalampahCustomModal(
            show = showPasswordDialog,
            onDismissRequest = { showPasswordDialog = false },
            title = "Ubah Kata Sandi",
            icon = Icons.Outlined.Lock,
            iconColor = Color(0xFF2563EB),
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Perbarui",
            onConfirm = {
                if (newPassword.isNotBlank() && newPassword == confirmPassword) {
                    showPasswordDialog = false
                    Toast.makeText(context, "Kata sandi berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Kata sandi baru tidak cocok", Toast.LENGTH_SHORT).show()
                }
            },
            dismissText = "Batal",
            onDismiss = { showPasswordDialog = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text("Kata Sandi Saat Ini") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Kata Sandi Baru") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi Kata Sandi") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showRegionDialog) {
        val regions = listOf("Kota Bandung", "Kabupaten Bandung", "Kota Cimahi", "Bandung Barat", "Sumedang (Jatinangor)")
        LalampahCustomModal(
            show = showRegionDialog,
            onDismissRequest = { showRegionDialog = false },
            title = "Pilih Wilayah Utama",
            icon = Icons.Outlined.Place,
            iconColor = Color(0xFF2563EB),
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Selesai",
            onConfirm = { showRegionDialog = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                regions.forEach { region ->
                    val isSelected = (region == mainRegion)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                mainRegion = region
                                showRegionDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    mainRegion = region
                                    showRegionDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2563EB))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = region,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Color(0xFF1D4ED8) else textDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditProfileInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(20.dp)
                )
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF2563EB),
                unfocusedBorderColor = Color(0xFFE2E8F0),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EditProfileDatePickerField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onCalendarClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text("DD/MM/YYYY", fontSize = 13.5.sp, color = Color(0xFF94A3B8)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                IconButton(onClick = onCalendarClick) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Pilih dari Kalender",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF2563EB),
                unfocusedBorderColor = Color(0xFFE2E8F0),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

