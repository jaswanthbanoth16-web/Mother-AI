package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.AccountRole
import com.example.data.model.AppLanguage
import com.example.data.model.UserProfile
import com.example.security.onGoogleSignInClicked
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.MotherAmbientBackground
import com.example.ui.components.MotherEmblemAvatar
import com.example.util.MotherStrings
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1200L)
        onFinished()
    }
    MotherAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MotherEmblemAvatar(size = 136.dp)
            Spacer(Modifier.height(28.dp))
            Text(
                text = "MOTHER AI",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "A Mother's Care, Powered by Intelligence.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onComplete: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val slides = listOf(
        Triple(
            if (language == AppLanguage.TE) "అమ్మ ప్రేమ, AI మేధస్సు" else "Caring Mother Intelligence",
            if (language == AppLanguage.TE) "మీ చదువు, హాజరు, ఖర్చులు మరియు రోజువారీ లక్ష్యాలను అర్థం చేసుకుని అమ్మలా మార్గనిర్దేశం చేస్తుంది." else "Understands your exams, attendance, pocket money, and daily routine—guiding you in English & తెలుగు.",
            Icons.Default.AutoAwesome
        ),
        Triple(
            if (language == AppLanguage.TE) "సురక్షిత హాజరు & స్క్రీన్ టైమ్" else "GPS Attendance & 5h Screen Target",
            if (language == AppLanguage.TE) "అనుమతితో కళాశాల హాజరు నిర్ధారణ మరియు 5 గంటల ఫోన్ వినియోగ పరిమితి హెచ్చరికలు." else "Permission-based college geofence checks with mother alerts, plus genuine Android 5-hour screen-time care.",
            Icons.Default.LocationOn
        ),
        Triple(
            if (language == AppLanguage.TE) "లైవ్ మదర్ మోడ్ & గోప్యత" else "Live Mother Mode & Zero-Trust Privacy",
            if (language == AppLanguage.TE) "కెమెరా మరియు మైక్రోఫోన్ మీ స్పష్టమైన అనుమతితో మాత్రమే ప్రారంభమవుతాయి. రహస్య రికార్డింగ్ ఉండదు." else "Show textbooks or speak in Telugu & English. Camera & mic activate ONLY when you tap Start—never secretly.",
            Icons.Default.Videocam
        )
    )

    MotherAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MOTHER AI",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                LanguageToggleChip(isTelugu = language == AppLanguage.TE, onToggle = onToggleLanguage)
            }

            Spacer(Modifier.weight(1f))

            MotherEmblemAvatar(size = 112.dp)
            Spacer(Modifier.height(28.dp))

            val (title, desc, icon) = slides[page]
            GlassCard(
                highlightGold = true,
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                contentPadding = PaddingValues(24.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                slides.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (idx == page) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == page) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (page < slides.lastIndex) {
                    GoldPrimaryButton(
                        text = if (language == AppLanguage.TE) "తదుపరి" else "Next",
                        onClick = { page++ },
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_next_button")
                    )
                } else {
                    GoldPrimaryButton(
                        text = if (language == AppLanguage.TE) "ప్రారంభించండి" else "Get Started",
                        onClick = onComplete,
                        icon = Icons.Default.AutoAwesome,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_start_button")
                    )
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    MotherAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                LanguageToggleChip(isTelugu = language == AppLanguage.TE, onToggle = onToggleLanguage)
            }

            Spacer(Modifier.height(16.dp))
            MotherEmblemAvatar(size = 120.dp)
            Spacer(Modifier.height(20.dp))

            Text(
                text = "MOTHER AI",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = MotherStrings.tagline(language),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            GlassCard(
                highlightGold = true,
                modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
                contentPadding = PaddingValues(24.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.TE) "సురక్షిత ఖాతా ప్రవేశం / నమోదు" else "Student & Mother Sign-In",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (language == AppLanguage.TE)
                        "మీ Google ఖాతాతో సురక్షితంగా సైన్ ఇన్ చేయండి. విద్యార్థి మరియు తల్లి ఖాతాలు వేర్వేరుగా ఉంటాయి."
                    else
                        "Sign in or register securely with your Google account. Student and Mother accounts are separately isolated and protected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))

                // Quick trust badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthFeatureMini(Icons.Default.School, "Marks", Modifier.weight(1f))
                    AuthFeatureMini(Icons.Default.AccountBalanceWallet, "Budget", Modifier.weight(1f))
                    AuthFeatureMini(Icons.Default.Timer, "5h Limit", Modifier.weight(1f))
                    AuthFeatureMini(Icons.Default.Security, "Private", Modifier.weight(1f))
                }

                Spacer(Modifier.height(22.dp))

                Button(
                    onClick = {
                        errorMsg = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMsg = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onSecondary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = if (language == AppLanguage.TE) "Google తో కొనసాగండి" else "Sign in with Google",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AnimatedVisibility(visible = errorMsg != null, enter = fadeIn(), exit = fadeOut()) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureMini(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProfileSetupScreen(
    initialProfile: UserProfile?,
    defaultName: String,
    language: AppLanguage,
    onSave: (
        name: String,
        role: AccountRole,
        college: String,
        branch: String,
        sem: String,
        wake: String,
        sleep: String,
        goals: String
    ) -> Unit
) {
    var name by remember(initialProfile) { mutableStateOf(initialProfile?.name?.ifBlank { defaultName } ?: defaultName) }
    var role by remember(initialProfile) {
        mutableStateOf(if (initialProfile?.role == AccountRole.MOTHER.name) AccountRole.MOTHER else AccountRole.STUDENT)
    }
    var college by remember(initialProfile) { mutableStateOf(initialProfile?.collegeName.orEmpty()) }
    var branch by remember(initialProfile) { mutableStateOf(initialProfile?.courseBranch.orEmpty()) }
    var semester by remember(initialProfile) { mutableStateOf(initialProfile?.semester.orEmpty()) }
    var wakeTime by remember(initialProfile) { mutableStateOf(initialProfile?.wakeTime ?: "06:30") }
    var sleepTime by remember(initialProfile) { mutableStateOf(initialProfile?.sleepTime ?: "22:30") }
    var goals by remember(initialProfile) { mutableStateOf(initialProfile?.goals.orEmpty()) }

    MotherAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MotherEmblemAvatar(size = 72.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (language == AppLanguage.TE) "మీ ప్రొఫైల్ సెటప్" else "Personalize Mother AI",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(16.dp))

            GlassCard(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                Text("Account Role", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    RoleChip("Student", role == AccountRole.STUDENT, Modifier.weight(1f)) { role = AccountRole.STUDENT }
                    RoleChip("Mother", role == AccountRole.MOTHER, Modifier.weight(1f)) { role = AccountRole.MOTHER }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )

                if (role == AccountRole.STUDENT) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = college,
                        onValueChange = { college = it },
                        label = { Text("College Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = branch,
                            onValueChange = { branch = it },
                            label = { Text("Course / Branch") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = semester,
                            onValueChange = { semester = it },
                            label = { Text("Semester") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = wakeTime,
                            onValueChange = { wakeTime = it },
                            label = { Text("Wake Time") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sleepTime,
                            onValueChange = { sleepTime = it },
                            label = { Text("Sleep Time") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = goals,
                    onValueChange = { goals = it },
                    label = { Text(if (role == AccountRole.STUDENT) "Key Goals (e.g. 85% CGPA, Java Mastery)" else "Care Preferences") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton(
                    text = if (language == AppLanguage.TE) "సేవ్ చేసి కొనసాగండి" else "Save & Enter Mother AI",
                    onClick = { onSave(name, role, college, branch, semester, wakeTime, sleepTime, goals) },
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                )
            }
        }
    }
}

@Composable
private fun RoleChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
