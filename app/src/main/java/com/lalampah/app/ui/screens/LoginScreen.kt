package com.lalampah.app.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.lalampah.app.R
import com.lalampah.app.data.repository.AuthResult
import com.lalampah.app.data.repository.AuthSessionManager
import com.lalampah.app.data.repository.PasswordStrength
import com.lalampah.app.data.repository.SecurityAuthManager
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.data.api.LalampahApiConfig
import com.lalampah.app.data.api.LalampahSyncRepository
import com.lalampah.app.ui.components.LalampahCustomModal
import com.lalampah.app.ui.components.LalampahLogo
import com.lalampah.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit = {},
    onNavigateToForgotPassword: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    // Inisialisasi akun bawaan
    LaunchedEffect(Unit) {
        SecurityAuthManager.ensureDefaultAccounts(context)
    }

    val initialRemember = remember { AuthSessionManager.isRememberMe(context) }
    var rememberMe by remember { mutableStateOf(initialRemember) }

    val defaultEmail = remember {
        val savedId = AuthSessionManager.getSavedIdentifier(context)
        if (savedId.isNotBlank()) savedId
        else SecurityAuthManager.getLastSuccessfulEmail(context) ?: "ikhsanocta12@gmail.com"
    }

    var email by remember { mutableStateOf(defaultEmail) }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showServerConfigDialog by remember { mutableStateOf(false) }
    var isLoggingIn by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var isServerAvailable by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isServerAvailable = LalampahSyncRepository.isBackendAvailable(context)
    }

    // State Keamanan Brute-Force Lockout
    var lockoutSeconds by remember {
        mutableIntStateOf(SecurityAuthManager.getRemainingLockoutSeconds(context))
    }

    // Timer hitung mundur saat terkunci
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds = SecurityAuthManager.getRemainingLockoutSeconds(context)
        }
    }

    // Kesiapan Biometrik
    val isBiometricAvailable = remember {
        SecurityAuthManager.isBiometricAvailable(context)
    }

    // Dialog Registrasi State
    var regName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regError by remember { mutableStateOf<String?>(null) }

    val primaryGreen = Color(0xFF10B981) // Vibrant emerald green from Figma
    val iconBlue = Color(0xFF2563EB)

    val googleAccountLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrBlank()) {
                focusManager.clearFocus()
                coroutineScope.launch {
                    val onlineResult = LalampahSyncRepository.loginWithGoogle(context, accountName)
                    if (onlineResult.isSuccess) {
                        val user = onlineResult.getOrNull()
                        val displayName = user?.name ?: accountName
                        Toast.makeText(context, "Selamat Datang, $displayName!", Toast.LENGTH_SHORT).show()
                        onLoginSuccess()
                    } else {
                        SecurityAuthManager.registerOrUpdateUser(context, accountName, "GoogleAuthToken#${accountName.hashCode()}")
                        AuthSessionManager.saveLoginSession(context, accountName)
                        UserProfileRepository.onUserLogin(accountName, context)
                        Toast.makeText(context, "Masuk dengan akun Google (Mode Offline): $accountName", Toast.LENGTH_SHORT).show()
                        onLoginSuccess()
                    }
                }
            }
        }
    }

    fun validateAndSubmit() {
        if (lockoutSeconds > 0) {
            Toast.makeText(
                context,
                "Akun dikunci sementara demi keamanan. Silakan tunggu $lockoutSeconds detik.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val trimmedIdentifier = email.trim()
        var isValid = true

        if (trimmedIdentifier.isEmpty()) {
            emailError = "Email atau ID Akun tidak boleh kosong"
            isValid = false
        } else if (trimmedIdentifier.length < 3) {
            emailError = "Minimal 3 karakter"
            isValid = false
        } else if (trimmedIdentifier.contains("@") && (!trimmedIdentifier.contains(".") || trimmedIdentifier.contains(" "))) {
            emailError = "Format email tidak valid"
            isValid = false
        } else {
            emailError = null
        }

        if (password.isEmpty()) {
            passwordError = "Kata sandi tidak boleh kosong"
            isValid = false
        } else if (password.length < 4) {
            passwordError = "Kata sandi minimal 4 karakter"
            isValid = false
        } else {
            passwordError = null
        }

        if (isValid) {
            coroutineScope.launch {
                isLoggingIn = true

                // Simpan preferensi Remember Me
                AuthSessionManager.setRememberMe(context, rememberMe, if (rememberMe) trimmedIdentifier else null)

                // 1. Coba login online terlebih dahulu (Online-First)
                val onlineResult = LalampahSyncRepository.loginOnline(context, trimmedIdentifier, password)

                if (onlineResult.isSuccess) {
                    isLoggingIn = false
                    focusManager.clearFocus()
                    val user = onlineResult.getOrNull()
                    val name = user?.name ?: trimmedIdentifier
                    if (user != null) {
                        SecurityAuthManager.registerOrUpdateUser(context, user.email, password)
                    }
                    Toast.makeText(context, "Selamat Datang, $name!", Toast.LENGTH_SHORT).show()
                    onLoginSuccess()
                } else {
                    // 2. Fallback ke sistem keamanan offline / lokal jika backend tidak terjangkau atau akun lokal
                    val resolvedEmail = SecurityAuthManager.resolveIdentifier(trimmedIdentifier)
                    when (val authResult = SecurityAuthManager.authenticate(context, resolvedEmail, password)) {
                        is AuthResult.Success -> {
                            isLoggingIn = false
                            focusManager.clearFocus()
                            AuthSessionManager.saveLoginSession(context, resolvedEmail)
                            UserProfileRepository.onUserLogin(resolvedEmail, context)
                            Toast.makeText(context, "Autentikasi Berhasil (Mode Offline)", Toast.LENGTH_SHORT).show()
                            onLoginSuccess()
                        }
                        is AuthResult.InvalidCredentials -> {
                            isLoggingIn = false
                            passwordError = "Kata sandi salah. Percobaan tersisa: ${authResult.remainingAttempts}"
                        }
                        is AuthResult.LockedOut -> {
                            isLoggingIn = false
                            lockoutSeconds = authResult.remainingSeconds
                            passwordError = "Terlalu banyak percobaan gagal. Akun dikunci sementara $lockoutSeconds detik."
                        }
                        is AuthResult.Error -> {
                            isLoggingIn = false
                            val serverMsg = onlineResult.exceptionOrNull()?.message
                            val isNetworkError = serverMsg?.contains("connect", ignoreCase = true) == true ||
                                    serverMsg?.contains("timeout", ignoreCase = true) == true ||
                                    serverMsg?.contains("resolve", ignoreCase = true) == true ||
                                    serverMsg?.contains("server backend", ignoreCase = true) == true

                            if (isNetworkError) {
                                emailError = "Server tidak terjangkau (${LalampahApiConfig.getBaseUrl(context)}). Klik bar server di bawah untuk atur Wi-Fi."
                            } else if (!serverMsg.isNullOrBlank()) {
                                passwordError = serverMsg
                            } else {
                                if (authResult.message.contains("Akun", ignoreCase = true) || authResult.message.contains("Email", ignoreCase = true)) {
                                    emailError = authResult.message
                                } else {
                                    passwordError = authResult.message
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Bottom Bus Photo Background with gentle fade-out gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
        ) {
            Image(
                painter = painterResource(id = R.drawable.login_bus_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Gradient Overlay: White at top fading into subtle transparency over the bus
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                Color.White.copy(alpha = 0.92f),
                                Color.White.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
        }

        // Scrollable Form Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Lalampah Logo Emblem
            LalampahLogo(
                size = 85.dp,
                showSubtitle = true,
                compact = false
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Greeting Heading
            Text(
                text = "Wilujeng Sumping",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Subtitle
            Text(
                text = "Masuk untuk memulai perjalanan Anda di Kota\nBandung.",
                fontSize = 13.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ================= BANNER PERLINDUNGAN LOCKOUT =================
            AnimatedVisibility(
                visible = lockoutSeconds > 0,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Akun Dikunci Sementara",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF991B1B)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "5 kali percobaan gagal terdeteksi demi keamanan. Silakan coba lagi dalam $lockoutSeconds detik.",
                                fontSize = 11.5.sp,
                                color = Color(0xFFB91C1C),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Email or Identifier Field
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Email atau Akun / NIP",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Masukan email, nama akun, atau NIP pengemudi",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (emailError != null) emailError = null
                    },
                    singleLine = true,
                    isError = emailError != null,
                    supportingText = emailError?.let {
                        { Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                    },
                    placeholder = {
                        Text(
                            text = "ikhsanocta12@gmail.com / driver.budi",
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = if (emailError != null) MaterialTheme.colorScheme.error else iconBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryGreen,
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Password Field
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Kata Sandi",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Masukan kata sandi akun Lalampah Anda",
                    fontSize = 10.5.sp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (passwordError != null) passwordError = null
                    },
                    singleLine = true,
                    isError = passwordError != null,
                    supportingText = passwordError?.let {
                        { Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                    },
                    placeholder = {
                        Text(
                            text = "••••••••",
                            fontSize = 14.sp,
                            color = Color(0xFF94A3B8)
                        )
                    },
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.VpnKey,
                            contentDescription = null,
                            tint = if (passwordError != null) MaterialTheme.colorScheme.error else iconBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isPasswordVisible) "Sembunyikan password" else "Tampilkan password",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            validateAndSubmit()
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryGreen,
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Remember Me & Forgot Password Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { rememberMe = !rememberMe }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = primaryGreen,
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ingat Akun Saya",
                        fontSize = 12.sp,
                        color = Color(0xFF475569)
                    )
                }

                Text(
                    text = "Lupa Kata Sandi?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryGreen,
                    modifier = Modifier.clickable { onNavigateToForgotPassword() }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // MASUK Primary Button (Green)
            Button(
                onClick = { validateAndSubmit() },
                enabled = lockoutSeconds == 0 && !isLoggingIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .shadow(
                        elevation = if (lockoutSeconds == 0 && !isLoggingIn) 8.dp else 0.dp,
                        shape = RoundedCornerShape(12.dp),
                        spotColor = Color(0x6610B981)
                    ),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryGreen,
                    disabledContainerColor = Color(0xFFCBD5E1)
                )
            ) {
                if (isLoggingIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "MEMVERIFIKASI...",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                } else if (lockoutSeconds > 0) {
                    Icon(
                        imageVector = Icons.Outlined.LockClock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TERKUNCI ($lockoutSeconds s)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                } else {
                    Text(
                        text = "MASUK",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            // Opsi Masuk Cepat dengan Biometrik (Sidik Jari / Wajah)
            if (isBiometricAvailable) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val activity = context as? FragmentActivity
                        if (activity != null) {
                            SecurityAuthManager.showBiometricPrompt(
                                activity = activity,
                                onSuccess = { authenticatedEmail ->
                                    Toast.makeText(context, "Autentikasi Biometrik Berhasil!", Toast.LENGTH_SHORT).show()
                                    onLoginSuccess()
                                },
                                onError = { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        } else {
                            Toast.makeText(context, "Sensor biometrik belum siap", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF0F766E),
                        containerColor = Color(0xFFF0FDF4)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MASUK DENGAN SIDIK JARI / BIOMETRIK",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF065F46),
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Butuh Bantuan Akun?
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Butuh bantuan seputar akun? ",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Text(
                    text = "Pusat Bantuan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryGreen,
                    modifier = Modifier.clickable { showHelpDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Divider "ATAU"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFE2E8F0)
                )
                Text(
                    text = "ATAU",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFE2E8F0)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Google Sign In Button
            Button(
                onClick = {
                    try {
                        val intent = AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            arrayOf("com.google"),
                            null,
                            null,
                            null,
                            null
                        )
                        googleAccountLauncher.launch(intent)
                    } catch (e: Exception) {
                        val targetGoogleEmail = if (email.isNotBlank() && email.contains("@")) email.trim() else "ikhsanocta12@gmail.com"
                        coroutineScope.launch {
                            val onlineResult = LalampahSyncRepository.loginWithGoogle(context, targetGoogleEmail)
                            if (onlineResult.isSuccess) {
                                val user = onlineResult.getOrNull()
                                val displayName = user?.name ?: targetGoogleEmail
                                Toast.makeText(context, "Selamat Datang, $displayName!", Toast.LENGTH_SHORT).show()
                                onLoginSuccess()
                            } else {
                                SecurityAuthManager.registerOrUpdateUser(context, targetGoogleEmail, "GoogleDefaultToken#42")
                                AuthSessionManager.saveLoginSession(context, targetGoogleEmail)
                                UserProfileRepository.onUserLogin(targetGoogleEmail, context)
                                Toast.makeText(context, "Masuk dengan Akun Google: $targetGoogleEmail", Toast.LENGTH_SHORT).show()
                                onLoginSuccess()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(12.dp),
                        spotColor = Color(0x40000000)
                    ),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0A0A0A)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    GoogleIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "MASUK  DENGAN  GOOGLE",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Belum memiliki akun? Buat akun Lalampah
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Belum memiliki akun? ",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Text(
                    text = "Buat akun Lalampah",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryGreen,
                    modifier = Modifier.clickable {
                        regError = null
                        showRegisterDialog = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Indikator Koneksi Server Lalampah-Web
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isServerAvailable) Color(0xFFF0FDF4) else Color(0xFFFFFBEB),
                border = BorderStroke(1.dp, if (isServerAvailable) Color(0xFFBBF7D0) else Color(0xFFFDE68A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showServerConfigDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isServerAvailable) Color(0xFF16A34A) else Color(0xFFD97706))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isServerAvailable) "Terkoneksi: Lalampah-Web" else "Server Offline / Belum Terhubung",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isServerAvailable) Color(0xFF15803D) else Color(0xFFB45309)
                        )
                    }
                    Text(
                        text = "Konfigurasi URL >",
                        fontSize = 10.5.sp,
                        color = Color(0xFF0C4A9E),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Terms Disclaimer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dengan masuk, Anda menyetujui ",
                    fontSize = 11.5.sp,
                    color = Color(0xFF475569)
                )
                Text(
                    text = "Syarat & Ketentuan",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryGreen,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { showTermsDialog = true }
                        .padding(vertical = 2.dp)
                )
                Text(
                    text = " Lalampah",
                    fontSize = 11.5.sp,
                    color = Color(0xFF475569)
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Footer: Bandung City Transportation Management | V 1.0.0
            val footerText = buildAnnotatedString {
                append("Bandung City Transportation Management | ")
                withStyle(style = SpanStyle(color = primaryGreen, fontWeight = FontWeight.Bold)) {
                    append("V 1.0.0")
                }
            }
            Text(
                text = footerText,
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                letterSpacing = 0.3.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (showHelpDialog) {
            LalampahCustomModal(
                show = showHelpDialog,
                onDismissRequest = { showHelpDialog = false },
                title = "Bantuan Akun",
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                iconColor = Color(0xFF15803D),
                iconBgColor = Color(0xFFE8F8F0),
                confirmText = "Mengerti",
                onConfirm = { showHelpDialog = false }
            ) {
                Text(
                    text = "Untuk mengatur ulang kata sandi atau bantuan masuk ke akun Lalampah Anda, hubungi layanan pelanggan Dishub Bandung di support@lalampah.bandung.go.id atau via call center 112.",
                    fontSize = 13.5.sp,
                    color = Color(0xFF475569),
                    lineHeight = 20.sp
                )
            }
        }

        // ================= DIALOG REGISTRASI INTERAKTIF LALAMPAH =================
        if (showRegisterDialog) {
            LalampahCustomModal(
                show = showRegisterDialog,
                onDismissRequest = { showRegisterDialog = false },
                title = "Buat Akun Lalampah",
                icon = Icons.Outlined.PersonAdd,
                iconColor = Color(0xFF15803D),
                iconBgColor = Color(0xFFE8F8F0),
                confirmText = "Daftar Sekarang",
                onConfirm = {
                    val cleanEmail = regEmail.trim()
                    val cleanName = regName.trim()
                    if (cleanName.isEmpty()) {
                        regError = "Nama lengkap wajib diisi"
                    } else if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                        regError = "Format email tidak valid"
                    } else if (regPassword.length < 6) {
                        regError = "Kata sandi minimal 6 karakter"
                    } else {
                        // Daftarkan akun baru dengan enkripsi Argon2id & Salt
                        SecurityAuthManager.registerOrUpdateUser(context, cleanEmail, regPassword)
                        AuthSessionManager.saveLoginSession(context, cleanEmail)
                        UserProfileRepository.onUserLogin(cleanEmail, context)
                        val curr = UserProfileRepository.userProfile.value
                        UserProfileRepository.updateProfile(
                            context = context,
                            name = cleanName,
                            username = cleanEmail.substringBefore("@"),
                            email = cleanEmail,
                            phone = curr.phone,
                            mainRegion = curr.mainRegion,
                            tripNotifications = curr.tripNotificationsEnabled
                        )

                        Toast.makeText(context, "Akun Lalampah berhasil dibuat!", Toast.LENGTH_SHORT).show()
                        showRegisterDialog = false
                        onLoginSuccess()
                    }
                },
                dismissText = "Batal",
                onDismiss = { showRegisterDialog = false }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Daftar untuk akses seluruh layanan transportasi publik terintegrasi di Bandung Raya.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF475569),
                        lineHeight = 17.sp
                    )

                    if (regError != null) {
                        Text(
                            text = regError ?: "",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; regError = null },
                        label = { Text("Nama Lengkap", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = iconBlue, modifier = Modifier.size(18.dp))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = regEmail,
                        onValueChange = { regEmail = it; regError = null },
                        label = { Text("Email", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = iconBlue, modifier = Modifier.size(18.dp))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = regPassword,
                        onValueChange = { regPassword = it; regError = null },
                        label = { Text("Kata Sandi (Min. 6 Karakter)", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Outlined.VpnKey, contentDescription = null, tint = iconBlue, modifier = Modifier.size(18.dp))
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val regPasswordStrength = remember(regPassword) { 
                        SecurityAuthManager.evaluatePasswordStrength(regPassword) 
                    }
                    if (regPassword.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (i in 1..3) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (regPasswordStrength.score >= i) Color(regPasswordStrength.colorHex)
                                            else Color(0xFFE2E8F0)
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Kekuatan: ${regPasswordStrength.label}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(regPasswordStrength.colorHex)
                        )
                    }
                }
            }
        }

        if (showTermsDialog) {
            LalampahCustomModal(
                show = showTermsDialog,
                onDismissRequest = { showTermsDialog = false },
                title = "Syarat & Ketentuan Layanan",
                icon = Icons.Outlined.Description,
                iconColor = Color(0xFF0C4A9E),
                iconBgColor = Color(0xFFEFF6FF),
                confirmText = "Saya Mengerti & Setuju",
                onConfirm = { showTermsDialog = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Ketentuan Akun & Layanan:",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Aplikasi Lalampah digunakan sebagai sistem informasi dan pembayaran transit terintegrasi di Bandung Raya. Pengguna wajib menjaga kerahasiaan kredensial akun.",
                        fontSize = 12.sp,
                        color = Color(0xFF475569),
                        lineHeight = 17.sp
                    )
                    Text(
                        text = "2. Tiket Digital & QRIS:",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Setiap tiket QRIS yang dibeli memiliki masa berlaku 2 jam setelah transaksi berhasil. Tiket yang tidak digunakan dalam durasi tersebut dinyatakan hangus secara otomatis.",
                        fontSize = 12.sp,
                        color = Color(0xFF475569),
                        lineHeight = 17.sp
                    )
                    Text(
                        text = "3. Hak & Tanggung Jawab Penumpang:",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Penumpang berhak mendapatkan informasi jadwal kedatangan bis yang transparan dan proteksi asuransi perjalanan resmi selama berada di dalam armada mitra.",
                        fontSize = 12.sp,
                        color = Color(0xFF475569),
                        lineHeight = 17.sp
                    )
                }
            }
        }
        if (showServerConfigDialog) {
            var tempUrl by remember { mutableStateOf(LalampahApiConfig.getBaseUrl(context)) }
            var testStatus by remember { mutableStateOf<String?>(null) }

            LalampahCustomModal(
                show = showServerConfigDialog,
                onDismissRequest = { showServerConfigDialog = false },
                title = "Konfigurasi Server Lalampah-Web",
                icon = Icons.Outlined.Security,
                iconColor = Color(0xFF0C4A9E),
                iconBgColor = Color(0xFFEFF6FF),
                confirmText = "Simpan & Hubungkan",
                onConfirm = {
                    LalampahApiConfig.setBaseUrl(context, tempUrl)
                    coroutineScope.launch {
                        val available = LalampahSyncRepository.isBackendAvailable(context)
                        isServerAvailable = available
                        if (available) {
                            Toast.makeText(context, "Berhasil terhubung ke $tempUrl", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Server belum merespons di $tempUrl", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showServerConfigDialog = false
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Pilih target server API Lalampah-Web:",
                        fontSize = 12.sp,
                        color = Color(0xFF475569)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                tempUrl = LalampahApiConfig.DEFAULT_WIFI_URL
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📱 Wi-Fi HP Fisik (192.168.110.231:8000)", fontSize = 11.sp)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    tempUrl = LalampahApiConfig.DEFAULT_DEVICE_URL
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🔌 Kabel USB\n(127.0.0.1)", fontSize = 10.5.sp, textAlign = TextAlign.Center)
                            }

                            OutlinedButton(
                                onClick = {
                                    tempUrl = LalampahApiConfig.DEFAULT_EMULATOR_URL
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("💻 Emulator\n(10.0.2.2)", fontSize = 10.5.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tempUrl,
                        onValueChange = { tempUrl = it; testStatus = null },
                        label = { Text("Base URL REST API", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            LalampahApiConfig.setBaseUrl(context, tempUrl)
                            coroutineScope.launch {
                                testStatus = "Menguji koneksi..."
                                val ok = LalampahSyncRepository.isBackendAvailable(context)
                                isServerAvailable = ok
                                testStatus = if (ok) "✅ Berhasil terhubung ke Lalampah-Web!" else "❌ Gagal: server tidak merespons"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C4A9E)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tes Koneksi Sekarang", fontSize = 12.sp, color = Color.White)
                    }

                    testStatus?.let {
                        Text(
                            text = it,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (it.startsWith("✅")) Color(0xFF16A34A) else Color(0xFFDC2626)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Official Google "G" multi-colored vector logo (Pixel-perfect Brand Guidelines)
 */
@Composable
fun GoogleIcon(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_google_logo),
        contentDescription = "Google Logo",
        modifier = modifier
    )
}

@Preview(name = "Login Screen", showBackground = true, showSystemUi = true)
@Composable
fun LoginScreenPreview() {
    LalampahTheme {
        LoginScreen(onLoginSuccess = {})
    }
}
