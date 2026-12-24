package com.example.qabiltoo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import android.content.Context
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.example.qabiltoo.ProfileCreatedBy
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.qabiltoo.ProfileGender
import com.example.qabiltoo.QabiltooSeedMembers
import com.example.qabiltoo.VerificationTier
import com.example.qabiltoo.WorldLocationData
import com.example.qabiltoo.data.AuthInputValidator
import com.example.qabiltoo.data.LocalPasswordVault
import com.example.qabiltoo.data.PasswordSecurityHelper
import com.example.qabiltoo.data.PhoneAuthHelper
import com.example.qabiltoo.data.QabiltooFirestoreRepository
import com.example.qabiltoo.data.linkGoogleAccountToCurrentUser
import com.example.qabiltoo.data.onGoogleSignInClicked
import com.example.ui.theme.QabiltooEmerald
import com.example.ui.theme.QabiltooEmeraldDeep
import com.example.ui.theme.QabiltooGold
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val STEP_TITLES = listOf(
    "Welcome & Intent",
    "Account & Mobile",
    "Basic & Location",
    "Faith & Practice",
    "Career & Family",
    "Photos & Privacy",
    "ID Verification",
    "Barakallahu Feek",
)

private val ID_DOC_TYPES = listOf("Aadhaar", "Passport", "Driving Licence", "National ID")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterWizardScreen(
    onBack: (() -> Unit)?,
    onSwitchToSignIn: () -> Unit,
    onSignUpInProgressChange: (Boolean) -> Unit,
    isOnboardingSignedInUser: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { QabiltooFirestoreRepository(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var step by rememberSaveable { mutableIntStateOf(1) }

    // Step 1 — Intent & Required Gender (NO default)
    var createdBy by rememberSaveable { mutableStateOf(ProfileCreatedBy.SELF) }
    var onBehalfOf by rememberSaveable { mutableStateOf("self") }
    var gender by rememberSaveable { mutableStateOf<ProfileGender?>(null) }

    // Step 2 — Google Account, International Contact Phone & Mandatory Password Security
    val initialSplitPhone = remember {
        WorldLocationData.splitInternationalPhone(Firebase.auth.currentUser?.phoneNumber)
    }
    var phoneCountryCode by rememberSaveable { mutableStateOf(initialSplitPhone.first) }
    var phone by rememberSaveable { mutableStateOf(initialSplitPhone.second) }
    var connectedGoogleEmail by rememberSaveable {
        mutableStateOf(Firebase.auth.currentUser?.email.orEmpty())
    }
    var isConnectingGoogle by remember { mutableStateOf(false) }
    var accountPassword by remember { mutableStateOf("") }
    var showAccountPassword by remember { mutableStateOf(false) }
    var confirmAccountPassword by remember { mutableStateOf("") }
    var showConfirmAccountPassword by remember { mutableStateOf(false) }

    // Step 3 — Basic Details, Indian Region/State (or Outside India) & Mother Tongue
    var fullName by rememberSaveable {
        mutableStateOf(Firebase.auth.currentUser?.displayName.orEmpty())
    }
    var ageText by rememberSaveable { mutableStateOf("26") }
    var height by rememberSaveable { mutableStateOf("5 ft 5 in") }
    var maritalStatus by rememberSaveable { mutableStateOf("Never Married") }
    var country by rememberSaveable { mutableStateOf("India") }
    var abroadCountry by rememberSaveable { mutableStateOf("United Arab Emirates") }
    var state by rememberSaveable { mutableStateOf("Maharashtra") }
    var city by rememberSaveable { mutableStateOf("Mumbai") }
    var motherTongue by rememberSaveable { mutableStateOf("Urdu") }
    var nationality by rememberSaveable { mutableStateOf("Indian") }
    var relocate by rememberSaveable { mutableStateOf(true) }

    // Step 4 — Faith & Practice
    var sect by rememberSaveable { mutableStateOf("Sunni") }
    var religiousLevel by rememberSaveable { mutableStateOf("Practicing") }
    var maslak by rememberSaveable { mutableStateOf("Prefer not to say") }
    var maslakOther by rememberSaveable { mutableStateOf("") }
    var namaz by rememberSaveable { mutableStateOf("5 times daily") }
    var quranLevel by rememberSaveable { mutableStateOf("Reads regularly") }
    var hijab by rememberSaveable { mutableStateOf("Yes, always") }

    // Step 5 — Career, Partner Preference (no 30-char restriction!) & Family Details
    var educationLevel by rememberSaveable { mutableStateOf("Master") }
    var educationDetail by rememberSaveable { mutableStateOf("") }
    var profession by rememberSaveable { mutableStateOf("") }
    var income by rememberSaveable { mutableStateOf("₹10–15 LPA") }
    var nikahTimeline by rememberSaveable { mutableStateOf("Within 6–12 months") }
    var about by rememberSaveable { mutableStateOf("") }
    var partnerPreference by rememberSaveable { mutableStateOf("") }

    // Dedicated Family Details Section
    var fatherName by rememberSaveable { mutableStateOf("") }
    var motherName by rememberSaveable { mutableStateOf("") }
    var brothersCount by rememberSaveable { mutableIntStateOf(0) }
    var sistersCount by rememberSaveable { mutableIntStateOf(0) }
    var fatherOccupation by rememberSaveable { mutableStateOf("Business") }
    var fatherOccupationOther by rememberSaveable { mutableStateOf("") }
    var familyInfo by rememberSaveable { mutableStateOf("") }

    var waliRelation by rememberSaveable { mutableStateOf("Father") }
    var waliName by rememberSaveable { mutableStateOf("") }
    var waliCountryCode by rememberSaveable { mutableStateOf("+91") }
    var waliPhone by rememberSaveable { mutableStateOf("") }
    var includeWaliFromStart by rememberSaveable { mutableStateOf(true) }

    // Step 6 — Multiple Profile Photos (2–3 photos) + Privacy Controls
    var photoGallery by remember { mutableStateOf<List<String>>(emptyList()) }
    var photoPrivacy by rememberSaveable { mutableStateOf("mutual_or_approved") }
    var showPreview by rememberSaveable { mutableStateOf(true) }

    // Step 7 — Mandatory Government ID Verification (Private Vault, DPDP Act 2023)
    var selectedDocType by rememberSaveable { mutableStateOf("Aadhaar") }
    var idLastFourDigits by rememberSaveable { mutableStateOf("") }
    var idFrontDoc by remember { mutableStateOf<com.example.qabiltoo.data.ValidatedIdDocument?>(null) }
    var idBackDoc by remember { mutableStateOf<com.example.qabiltoo.data.ValidatedIdDocument?>(null) }
    var idGuardianDoc by remember { mutableStateOf<com.example.qabiltoo.data.ValidatedIdDocument?>(null) }
    var dpdpConsentAccepted by rememberSaveable { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    BackHandler {
        when {
            step == 8 -> onSignUpInProgressChange(false)
            step > 1 -> {
                errorMessage = null
                step -= 1
            }
            onBack != null -> onBack()
        }
    }

    fun validateCurrentStep(): String? = when (step) {
        1 -> {
            val guardianCheck = AuthInputValidator.validateGuardianFields(createdBy, waliName, waliRelation)
            val genderCheck = AuthInputValidator.validateGenderSelection(gender)
            when {
                !guardianCheck.isValid -> guardianCheck.error
                !genderCheck.isValid -> genderCheck.error
                else -> null
            }
        }
        2 -> {
            val phoneValidation = PhoneAuthHelper.validatePhoneNumber(phoneCountryCode, phone)
            val passwordCheck = AuthInputValidator.validatePasswordWithConfirmation(accountPassword, confirmAccountPassword)
            when {
                Firebase.auth.currentUser == null ->
                    "Please connect your Google account to continue."
                !phoneValidation.isValid ->
                    phoneValidation.errorMessage ?: "Please enter a valid mobile number."
                !passwordCheck.isValid ->
                    passwordCheck.error
                else -> null
            }
        }
        3 -> {
            val age = ageText.toIntOrNull()
            val effectiveCountry = if (WorldLocationData.isOutsideIndiaState(state)) abroadCountry else "India"
            val locCheck = AuthInputValidator.validateLocationAndMotherTongue(
                state = state,
                country = effectiveCountry,
                city = city,
                motherTongue = motherTongue,
            )
            when {
                fullName.trim().length < 2 -> "Please enter the full name."
                age == null || age !in 18..80 -> "Age should be between 18 and 80."
                !locCheck.isValid -> locCheck.error
                else -> null
            }
        }
        4 -> {
            if (maslak == "Other" && maslakOther.trim().isEmpty()) {
                "Please specify your maslak, or choose a listed option."
            } else {
                null
            }
        }
        5 -> {
            val guardianCheck = AuthInputValidator.validateGuardianFields(createdBy, waliName, waliRelation)
            when {
                !guardianCheck.isValid -> guardianCheck.error
                profession.trim().length < 2 -> "Please add your profession or occupation."
                else -> null // No minimum character restriction on bio or partner preferences!
            }
        }
        7 -> when {
            idFrontDoc == null ->
                "Please upload the front side of your $selectedDocType (JPG, PNG, or PDF, max 5 MB), or tap Upload Later to finish registration."
            !dpdpConsentAccepted ->
                "Please accept the DPDP Act 2023 verification consent checkbox to continue."
            else -> null
        }
        else -> null
    }

    fun submitRegistration(deferId: Boolean = false) {
        if (isSubmitting) return
        scope.launch {
            isSubmitting = true
            errorMessage = null
            onSignUpInProgressChange(true)
            try {
                val signedInUser = Firebase.auth.currentUser
                    ?: error("Please connect your Google account in Step 2 before publishing your profile.")
                val trimmedEmail = signedInUser.email?.trim().takeIf { !it.isNullOrBlank() }
                    ?: connectedGoogleEmail.trim().ifBlank { "${signedInUser.uid}@qabiltoo.in" }

                val masked = QabiltooSeedMembers.maskDisplayName(fullName)
                val fullEducation = listOf(educationLevel, educationDetail.trim())
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                val formattedPhone = PhoneAuthHelper.formatE164(phoneCountryCode, phone)
                val formattedWaliPhone = waliPhone.trim().takeIf { it.isNotBlank() }?.let {
                    PhoneAuthHelper.formatE164(waliCountryCode, it)
                }

                val selectedGender = gender ?: run {
                    errorMessage = "Please select Bride (Female) or Groom (Male) in Step 1."
                    isSubmitting = false
                    onSignUpInProgressChange(false)
                    return@launch
                }
                val effectiveCountry = if (WorldLocationData.isOutsideIndiaState(state)) {
                    abroadCountry.trim().ifBlank { "United Arab Emirates" }
                } else {
                    "India"
                }

                val saveResult = withContext(NonCancellable) {
                    repository.createInitialProfileAndContact(
                        displayName = masked,
                        fullName = fullName.trim(),
                        email = trimmedEmail,
                        age = ageText.toIntOrNull()?.coerceIn(18, 80) ?: 26,
                        gender = selectedGender.name,
                        height = height,
                        maritalStatus = maritalStatus,
                        onBehalfOf = createdBy.onBehalfOfValue,
                        createdBy = createdBy.name,
                        city = city.trim(),
                        state = state,
                        country = effectiveCountry,
                        profession = profession.trim(),
                        education = fullEducation.ifBlank { educationLevel },
                        income = income,
                        sect = sect,
                        religiousLevel = religiousLevel,
                        maslak = if (maslak == "Prefer not to say") "" else maslak,
                        maslakOther = if (maslak == "Other") maslakOther.trim() else "",
                        sectAndPractice = "$sect • $religiousLevel",
                        prayerHabit = namaz,
                        quranLevel = quranLevel,
                        hijabBeard = if (selectedGender == ProfileGender.FEMALE) hijab else "",
                        nikahTimeline = nikahTimeline,
                        openToRelocate = relocate,
                        waliRelation = waliRelation,
                        bio = about.trim(),
                        partnerPreference = partnerPreference.trim(),
                        familySummary = familyInfo.trim().ifBlank {
                            "Respectful Muslim family welcoming serious introductions."
                        },
                        fatherName = fatherName.trim(),
                        motherName = motherName.trim(),
                        brothersCount = brothersCount,
                        sistersCount = sistersCount,
                        fatherOccupation = fatherOccupation,
                        fatherOccupationOther = if (fatherOccupation == "Other") fatherOccupationOther.trim() else "",
                        photoGallery = photoGallery,
                        photoPrivacy = photoPrivacy,
                        phoneCountryCode = phoneCountryCode,
                        phone = formattedPhone,
                        waliName = waliName.trim().ifBlank { null },
                        waliCountryCode = waliCountryCode,
                        waliPhone = formattedWaliPhone,
                        includeWaliFromStart = includeWaliFromStart,
                        nationality = nationality,
                        motherTongue = motherTongue,
                        idStatus = if (deferId) "NOT_SUBMITTED" else "PENDING",
                        idDeferred = deferId,
                    )
                }

                if (saveResult.isFailure) {
                    errorMessage = saveResult.exceptionOrNull()?.localizedMessage
                        ?: "Could not save your profile. Please check your connection and try again."
                    onSignUpInProgressChange(false)
                    return@launch
                }

                if (AuthInputValidator.validatePassword(accountPassword).isValid) {
                    val passwordToHash = accountPassword
                    accountPassword = ""
                    withContext(NonCancellable + Dispatchers.Default) {
                        val hashed = PasswordSecurityHelper.hashPassword(passwordToHash)
                        LocalPasswordVault.saveEncodedHash(context, trimmedEmail, hashed.encodedHash)
                        LocalPasswordVault.saveEncodedHash(context, formattedPhone, hashed.encodedHash)
                        repository.savePasswordSecurityHash(hashed.encodedHash, hashed.algorithm)
                    }
                }

                if (!deferId) {
                    val uploadedFront = idFrontDoc
                        ?: error("Please upload the front side of your government ID in Step 7, or tap Upload Later.")
                    val idUploadResult = withContext(NonCancellable) {
                        repository.uploadPrivateIdVerification(
                            memberName = masked,
                            city = city.trim(),
                            docType = selectedDocType,
                            lastFourDigits = idLastFourDigits,
                            frontDoc = uploadedFront,
                            backDoc = idBackDoc,
                            guardianDoc = idGuardianDoc,
                            waliContactStatus = if (waliName.isNotBlank()) "$waliRelation: $waliName" else "Guardian details added",
                            targetTier = VerificationTier.BLUE,
                            dpdpConsent = dpdpConsentAccepted,
                        )
                    }
                    if (idUploadResult.isFailure) {
                        errorMessage = idUploadResult.exceptionOrNull()?.localizedMessage
                            ?: "Your profile was saved, but uploading your ID failed. Please retry in Edit Profile."
                    }
                }
                step = 8
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Registration failed. Please review your details and try again."
                onSignUpInProgressChange(false)
            } finally {
                isSubmitting = false
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Top Bar + Step Indicator
                if (step < 8) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (step > 1) {
                                        errorMessage = null
                                        step -= 1
                                    } else {
                                        onBack?.invoke()
                                    }
                                },
                                modifier = Modifier.testTag("wizard_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Step $step of 7 · ${STEP_TITLES[step - 1]}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Begin Your Journey to Nikah",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(onClick = onSwitchToSignIn, modifier = Modifier.testTag("wizard_signin_link")) {
                            Text(if (isOnboardingSignedInUser) "Sign Out" else "Sign In", maxLines = 1, softWrap = false)
                        }
                    }

                    LinearProgressIndicator(
                        progress = { step / 7f },
                        color = QabiltooGold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }

                // Scrollable Step Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (step in 3..6) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Live Family Preview Card",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { showPreview = !showPreview }) {
                                Text(if (showPreview) "Hide Preview" else "Show Preview")
                            }
                        }
                        AnimatedVisibility(visible = showPreview) {
                            LiveOnboardingPreviewCard(
                                fullName = fullName,
                                age = ageText.toIntOrNull() ?: 26,
                                gender = gender,
                                city = city,
                                state = state,
                                country = country,
                                profession = profession,
                                sect = sect,
                                religiousLevel = religiousLevel,
                                photoCount = photoGallery.size,
                            )
                        }
                    }

                    when (step) {
                        1 -> {
                            BismillahStepHero()
                            Text(
                                text = "Profile created by",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SelectableIntentCard(
                                        title = "Self",
                                        subtitle = "I am sincerely managing my own profile for nikah",
                                        selected = createdBy == ProfileCreatedBy.SELF,
                                        onClick = {
                                            createdBy = ProfileCreatedBy.SELF
                                            onBehalfOf = createdBy.onBehalfOfValue
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("wizard_intent_self"),
                                    )
                                    SelectableIntentCard(
                                        title = "Parent",
                                        subtitle = "Father or mother managing on behalf of child",
                                        selected = createdBy == ProfileCreatedBy.PARENT,
                                        onClick = {
                                            createdBy = ProfileCreatedBy.PARENT
                                            onBehalfOf = createdBy.onBehalfOfValue
                                            if (waliRelation == "Self") waliRelation = "Father"
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("wizard_created_by_parent"),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SelectableIntentCard(
                                        title = "Guardian (Wali)",
                                        subtitle = "Appointed wali coordinating the search",
                                        selected = createdBy == ProfileCreatedBy.GUARDIAN,
                                        onClick = {
                                            createdBy = ProfileCreatedBy.GUARDIAN
                                            onBehalfOf = createdBy.onBehalfOfValue
                                            if (waliRelation == "Self") waliRelation = "Guardian"
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("wizard_created_by_guardian"),
                                    )
                                    SelectableIntentCard(
                                        title = "Sibling / Relative",
                                        subtitle = "Brother, sister, or trusted family member",
                                        selected = createdBy == ProfileCreatedBy.RELATIVE,
                                        onClick = {
                                            createdBy = ProfileCreatedBy.RELATIVE
                                            onBehalfOf = createdBy.onBehalfOfValue
                                            if (waliRelation == "Self") waliRelation = "Elder Brother"
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("wizard_created_by_relative"),
                                    )
                                }
                            }

                            AnimatedVisibility(visible = createdBy.isFamilyManaged) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wizard_step1_guardian_card"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    ),
                                    border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "Parent / Guardian Coordinating Account",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "You can sign in anytime using the same registered mobile number or email and password to manage this profile.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        OutlinedTextField(
                                            value = waliName,
                                            onValueChange = { waliName = it.take(80); errorMessage = null },
                                            label = { Text("Guardian's Full Name *") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("wizard_step1_guardian_name_input"),
                                        )
                                        ChipPickerSection(
                                            title = "Guardian's Relation *",
                                            options = QabiltooSeedMembers.WALI_RELATIONS,
                                            selected = waliRelation,
                                            onSelect = { waliRelation = it; errorMessage = null },
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Registering profile as *",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Required: select Bride or Groom to enforce accurate opposite-gender matchmaking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SelectableIntentCard(
                                    title = "Bride (Female)",
                                    subtitle = "Modesty-first, hijab & wali tools included",
                                    selected = gender == ProfileGender.FEMALE,
                                    onClick = { gender = ProfileGender.FEMALE; errorMessage = null },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("wizard_gender_female"),
                                )
                                SelectableIntentCard(
                                    title = "Groom (Male)",
                                    subtitle = "Family-inclusive proposals & ID badges",
                                    selected = gender == ProfileGender.MALE,
                                    onClick = { gender = ProfileGender.MALE; errorMessage = null },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("wizard_gender_male"),
                                )
                            }

                            CallForGuidanceCard(compact = true)
                        }

                        2 -> {
                            Text(
                                text = "Connect Google & Mobile Number",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = "Connect your Google account for secure sign-in and enter your mobile number (saved privately for family contact & Wali coordination).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            // International Mobile Number input with Country Code selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CountryCodePickerButton(
                                    selectedDialCode = phoneCountryCode,
                                    onSelectCountry = { picked ->
                                        phoneCountryCode = picked.dialCode
                                        waliCountryCode = picked.dialCode
                                    },
                                    testTagName = "wizard_phone_country_code",
                                )
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = {
                                        phone = it.filter { c -> c.isDigit() }.take(15)
                                        errorMessage = null
                                    },
                                    label = { Text("Mobile Number") },
                                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wizard_phone_input"),
                                )
                            }

                            val currentUser = Firebase.auth.currentUser
                            if (currentUser != null) {
                                val hasGmail = !currentUser.email.isNullOrBlank() || connectedGoogleEmail.isNotBlank()
                                val identity = currentUser.email?.ifBlank { null }
                                    ?: connectedGoogleEmail.ifBlank { null }
                                    ?: currentUser.phoneNumber?.ifBlank { null }
                                    ?: "Signed in securely"
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (hasGmail) "Google Account Connected" else "Mobile Account Connected",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = identity,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                }
                                if (!hasGmail) {
                                    OutlinedButton(
                                        enabled = !isConnectingGoogle,
                                        onClick = {
                                            isConnectingGoogle = true
                                            errorMessage = null
                                            linkGoogleAccountToCurrentUser(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onLinkSuccess = { user ->
                                                    isConnectingGoogle = false
                                                    connectedGoogleEmail = user.email.orEmpty()
                                                    if (fullName.isBlank() && !user.displayName.isNullOrBlank()) {
                                                        fullName = user.displayName.orEmpty()
                                                    }
                                                },
                                                onLinkError = { msg ->
                                                    isConnectingGoogle = false
                                                    errorMessage = msg
                                                },
                                                scope = scope,
                                                onLinkCancelled = { isConnectingGoogle = false },
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wizard_link_gmail_button"),
                                    ) {
                                        Icon(Icons.Filled.Email, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Link Gmail Account (Optional)", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else {
                                Button(
                                    enabled = !isConnectingGoogle,
                                    onClick = {
                                        isConnectingGoogle = true
                                        errorMessage = null
                                        onSignUpInProgressChange(true)
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = { user ->
                                                isConnectingGoogle = false
                                                connectedGoogleEmail = user.email.orEmpty()
                                                if (fullName.isBlank() && !user.displayName.isNullOrBlank()) {
                                                    fullName = user.displayName.orEmpty()
                                                }
                                            },
                                            onAuthError = { msg ->
                                                isConnectingGoogle = false
                                                onSignUpInProgressChange(false)
                                                errorMessage = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = {
                                                isConnectingGoogle = false
                                                onSignUpInProgressChange(false)
                                            },
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = QabiltooEmerald,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("wizard_google_connect_button"),
                                ) {
                                    if (isConnectingGoogle) {
                                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    } else {
                                        Icon(Icons.Filled.Email, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Continue with Google", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Password Security Generator Card (16-char CSPRNG, shown once, hashed via PBKDF2-HMAC-SHA256)
                            val strength = remember(accountPassword) {
                                PasswordSecurityHelper.evaluatePasswordStrength(accountPassword)
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Filled.Key, contentDescription = null, tint = QabiltooEmerald, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Account Security Password",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = "Create a mandatory password (min 8 chars, including a letter & number) or generate a 16-character secure password. Hashed locally & via PBKDF2-SHA256 — never stored or emailed in plaintext.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = accountPassword,
                                        onValueChange = {
                                            accountPassword = it.take(64)
                                            errorMessage = null
                                        },
                                        label = { Text("Password (min 8 chars, required) *") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        visualTransformation = if (showAccountPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showAccountPassword = !showAccountPassword },
                                                modifier = Modifier.testTag("wizard_toggle_password_visibility"),
                                            ) {
                                                Icon(
                                                    imageVector = if (showAccountPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (showAccountPassword) "Hide password" else "Show password",
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_password_input"),
                                    )

                                    OutlinedTextField(
                                        value = confirmAccountPassword,
                                        onValueChange = {
                                            confirmAccountPassword = it.take(64)
                                            errorMessage = null
                                        },
                                        label = { Text("Confirm Password *") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        visualTransformation = if (showConfirmAccountPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        isError = confirmAccountPassword.isNotEmpty() && accountPassword != confirmAccountPassword,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showConfirmAccountPassword = !showConfirmAccountPassword },
                                                modifier = Modifier.testTag("wizard_toggle_confirm_password_visibility"),
                                            ) {
                                                Icon(
                                                    imageVector = if (showConfirmAccountPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (showConfirmAccountPassword) "Hide confirm password" else "Show confirm password",
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_confirm_password_input"),
                                    )

                                    if (confirmAccountPassword.isNotEmpty()) {
                                        val passwordsMatch = accountPassword == confirmAccountPassword
                                        Text(
                                            text = if (passwordsMatch) "Passwords match" else "Passwords do not match",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (passwordsMatch) QabiltooEmerald else MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .semantics { liveRegion = LiveRegionMode.Polite }
                                                .testTag("wizard_password_match_message"),
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val generated = PasswordSecurityHelper.generateSecurePassword(16)
                                            accountPassword = generated
                                            confirmAccountPassword = generated
                                            showAccountPassword = true
                                            showConfirmAccountPassword = true
                                            errorMessage = null
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wizard_generate_password_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Key,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Generate secure password",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    // Strength Meter
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.testTag("wizard_password_strength_meter"),
                                    ) {
                                        val meterColor = when (strength.score) {
                                            0 -> MaterialTheme.colorScheme.outline
                                            1 -> MaterialTheme.colorScheme.error
                                            2 -> QabiltooGold
                                            else -> QabiltooEmerald
                                        }
                                        LinearProgressIndicator(
                                            progress = { strength.progress },
                                            color = meterColor,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                        )
                                        Text(
                                            text = "Password strength: ${strength.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = meterColor,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        3 -> {
                            Text(text = "Basic Details & Location", style = MaterialTheme.typography.headlineSmall)
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it; errorMessage = null },
                                label = { Text("Full Name (masked as '${QabiltooSeedMembers.maskDisplayName(fullName.ifBlank { "Ayesha Siddiqui" })}')") },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_fullname_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = ageText,
                                    onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(2); errorMessage = null },
                                    label = { Text("Age (18–80)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.8f),
                                )
                                OutlinedTextField(
                                    value = height,
                                    onValueChange = { height = it },
                                    label = { Text("Height") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.2f),
                                )
                            }
                            Text(text = "Quick Height Picker", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(QabiltooSeedMembers.HEIGHTS) { h ->
                                    FilterChip(selected = height == h, onClick = { height = h }, label = { Text(h) })
                                }
                            }
                            Text(text = "Marital Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QabiltooSeedMembers.MARITAL_STATUSES) { status ->
                                    FilterChip(selected = maritalStatus == status, onClick = { maritalStatus = status }, label = { Text(status) })
                                }
                            }

                            // Region / State (All Indian States & UTs + Outside India) -> Conditional Country -> City -> Mother Tongue
                            Text(
                                text = "Region / State & Language *",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            SearchableLocationField(
                                label = "Region / State *",
                                value = state,
                                options = WorldLocationData.REGION_STATE_OPTIONS,
                                placeholder = "Search Indian State / UT or Outside India",
                                onSelected = { pickedState ->
                                    state = pickedState
                                    if (WorldLocationData.isOutsideIndiaState(pickedState)) {
                                        val nextCountry = abroadCountry.ifBlank { "United Arab Emirates" }
                                        abroadCountry = nextCountry
                                        country = nextCountry
                                        val firstState = WorldLocationData.statesForCountry(nextCountry).firstOrNull().orEmpty()
                                        val cities = WorldLocationData.citiesFor(nextCountry, firstState)
                                        city = cities.firstOrNull().orEmpty()
                                    } else {
                                        country = "India"
                                        val cities = WorldLocationData.citiesFor("India", pickedState)
                                        city = cities.firstOrNull().orEmpty()
                                    }
                                    errorMessage = null
                                },
                                testTagName = "wizard_state_picker",
                            )
                            val outsideIndiaSelected = WorldLocationData.isOutsideIndiaState(state)
                            if (outsideIndiaSelected) {
                                val nonIndiaCountries = remember {
                                    WorldLocationData.countryNames.filter { !it.equals("India", ignoreCase = true) }
                                }
                                SearchableLocationField(
                                    label = "Country (NRI / Gulf / Abroad) *",
                                    value = abroadCountry,
                                    options = nonIndiaCountries,
                                    placeholder = "Search Country (UAE, Saudi Arabia, UK, US...)",
                                    onSelected = { pickedCountry ->
                                        abroadCountry = pickedCountry
                                        country = pickedCountry
                                        val firstState = WorldLocationData.statesForCountry(pickedCountry).firstOrNull().orEmpty()
                                        val cities = WorldLocationData.citiesFor(pickedCountry, firstState)
                                        city = cities.firstOrNull().orEmpty()
                                        val countryObj = WorldLocationData.countryForName(pickedCountry)
                                        if (countryObj != null && phone.isBlank()) {
                                            phoneCountryCode = countryObj.dialCode
                                        }
                                        errorMessage = null
                                    },
                                    testTagName = "wizard_country_picker",
                                )
                            }
                            val effectiveCountryForCity = if (outsideIndiaSelected) abroadCountry else "India"
                            val availableCities = remember(effectiveCountryForCity, state) {
                                if (outsideIndiaSelected) {
                                    WorldLocationData.countryForName(effectiveCountryForCity)
                                        ?.statesAndCities?.values?.flatten().orEmpty()
                                } else {
                                    WorldLocationData.citiesFor("India", state)
                                }
                            }
                            SearchableLocationField(
                                label = "City / Location *",
                                value = city,
                                options = availableCities,
                                placeholder = "Search City or enter custom city",
                                onSelected = { pickedCity ->
                                    city = pickedCity
                                    errorMessage = null
                                },
                                testTagName = "wizard_city_picker",
                            )
                            SearchableLocationField(
                                label = "Mother Tongue / Language *",
                                value = motherTongue,
                                options = WorldLocationData.MOTHER_TONGUE_OPTIONS,
                                placeholder = "Select Mother Tongue (Urdu, Hindi, Telugu, Tamil...)",
                                onSelected = { pickedLanguage ->
                                    motherTongue = pickedLanguage
                                    errorMessage = null
                                },
                                testTagName = "wizard_mother_tongue_picker",
                            )
                            SearchableLocationField(
                                label = "Nationality",
                                value = nationality,
                                options = WorldLocationData.NATIONALITY_OPTIONS,
                                placeholder = "Select Nationality",
                                onSelected = { pickedNat ->
                                    nationality = pickedNat
                                    errorMessage = null
                                },
                                testTagName = "wizard_nationality_picker",
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Open to relocate after nikah",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = relocate, onCheckedChange = { relocate = it })
                            }
                        }

                        4 -> {
                            Text(text = "Faith & Practice", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Deen is the foundation of a blessed home. Share your practice honestly — sincerity here matters far more than appearance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ChipPickerSection("Sect", QabiltooSeedMembers.SECTS, sect) { sect = it }
                            ChipPickerSection("Religious Level", QabiltooSeedMembers.RELIGIOUS_LEVELS, religiousLevel) { religiousLevel = it }
                            ChipPickerSection("Maslak (Optional)", QabiltooSeedMembers.MASLAK_OPTIONS, maslak) { maslak = it }
                            if (maslak == "Other") {
                                OutlinedTextField(
                                    value = maslakOther,
                                    onValueChange = { maslakOther = it; errorMessage = null },
                                    label = { Text("Specify your maslak") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            ChipPickerSection("Namaz Commitment", QabiltooSeedMembers.NAMAZ_OPTIONS, namaz) { namaz = it }
                            ChipPickerSection("Quran Level", QabiltooSeedMembers.QURAN_LEVELS, quranLevel) { quranLevel = it }
                            if (gender == ProfileGender.FEMALE) {
                                ChipPickerSection("Hijab Practice", QabiltooSeedMembers.HIJAB_OPTIONS, hijab) { hijab = it }
                            }
                        }

                        5 -> {
                            Text(text = "Education, Career & Family", style = MaterialTheme.typography.headlineSmall)
                            ChipPickerSection("Highest Education", QabiltooSeedMembers.EDUCATION_LEVELS, educationLevel) { educationLevel = it }
                            OutlinedTextField(
                                value = educationDetail,
                                onValueChange = { educationDetail = it },
                                label = { Text("Degree & University (e.g., B.Tech, IIT Bombay)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = profession,
                                onValueChange = { profession = it; errorMessage = null },
                                label = { Text("Profession / Occupation *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_profession_input"),
                            )
                            ChipPickerSection("Annual Income (Optional)", QabiltooSeedMembers.INCOME_BRACKETS, income) { income = it }
                            ChipPickerSection("Target Nikah Timeline", QabiltooSeedMembers.NIKAH_TIMELINES, nikahTimeline) { nikahTimeline = it }

                            OutlinedTextField(
                                value = about,
                                onValueChange = { about = it.take(600); errorMessage = null },
                                label = { Text("About Yourself (Optional)") },
                                placeholder = { Text("Share a brief introduction about your values and personality") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_about_input"),
                            )
                            OutlinedTextField(
                                value = partnerPreference,
                                onValueChange = { partnerPreference = it.take(600) },
                                label = { Text("What are you looking for in a partner? (Optional)") },
                                placeholder = { Text("Write freely — no minimum character limit") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_partner_pref_input"),
                            )

                            // Dedicated Family Details Section
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                ),
                                border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Diversity3,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "Family Details",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = "Sharing clear family background details builds transparency and trust between families.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = fatherName,
                                        onValueChange = { fatherName = it.take(80) },
                                        label = { Text("Father's Name") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_father_name_input"),
                                    )
                                    OutlinedTextField(
                                        value = motherName,
                                        onValueChange = { motherName = it.take(80) },
                                        label = { Text("Mother's Name") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_mother_name_input"),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        SiblingCounterCard(
                                            label = "Brothers",
                                            count = brothersCount,
                                            onDecrement = { if (brothersCount > 0) brothersCount -= 1 },
                                            onIncrement = { if (brothersCount < 10) brothersCount += 1 },
                                            modifier = Modifier.weight(1f),
                                        )
                                        SiblingCounterCard(
                                            label = "Sisters",
                                            count = sistersCount,
                                            onDecrement = { if (sistersCount > 0) sistersCount -= 1 },
                                            onIncrement = { if (sistersCount < 10) sistersCount += 1 },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Text(
                                        text = "Father's Occupation",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        WorldLocationData.FATHER_OCCUPATION_OPTIONS.forEach { occ ->
                                            FilterChip(
                                                selected = fatherOccupation == occ,
                                                onClick = { fatherOccupation = occ },
                                                label = { Text(occ) },
                                            )
                                        }
                                    }
                                    if (fatherOccupation == "Other") {
                                        OutlinedTextField(
                                            value = fatherOccupationOther,
                                            onValueChange = { fatherOccupationOther = it.take(80) },
                                            label = { Text("Specify Father's Occupation") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    OutlinedTextField(
                                        value = familyInfo,
                                        onValueChange = { familyInfo = it.take(400) },
                                        label = { Text("Additional Family Notes (Optional)") },
                                        minLines = 2,
                                        maxLines = 3,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            ChipPickerSection("Wali / Guardian Relationship", QabiltooSeedMembers.WALI_RELATIONS, waliRelation) { waliRelation = it }
                            OutlinedTextField(
                                value = waliName,
                                onValueChange = { waliName = it },
                                label = { Text("Wali / Guardian Name (Private)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CountryCodePickerButton(
                                    selectedDialCode = waliCountryCode,
                                    onSelectCountry = { waliCountryCode = it.dialCode },
                                    testTagName = "wizard_wali_country_code",
                                )
                                OutlinedTextField(
                                    value = waliPhone,
                                    onValueChange = { waliPhone = it.filter { c -> c.isDigit() }.take(15) },
                                    label = { Text("Wali Phone (Private)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Include Wali from initial family intro",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = includeWaliFromStart, onCheckedChange = { includeWaliFromStart = it })
                            }
                        }

                        6 -> {
                            Text(text = "Upload Profile Photos (2–3)", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Add 2 to 3 modest photos and choose who can view them. You can update photos or change privacy anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                MultiPhotoGalleryManager(
                                    photos = photoGallery,
                                    photoPrivacy = photoPrivacy,
                                    onPhotosChange = { photoGallery = it },
                                    onPrivacyChange = { photoPrivacy = it },
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }

                        7 -> {
                            Text(text = "Government ID Verification", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Upload your government ID now to earn a Verified badge faster, or tap Upload Later to finish registration and upload anytime from Edit Profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IdDocumentUploadSection(
                                docType = selectedDocType,
                                onDocTypeChange = { selectedDocType = it },
                                lastFourDigits = idLastFourDigits,
                                onLastFourDigitsChange = { idLastFourDigits = it },
                                frontDoc = idFrontDoc,
                                onFrontDocSelected = {
                                    idFrontDoc = it
                                    errorMessage = null
                                },
                                backDoc = idBackDoc,
                                onBackDocSelected = { idBackDoc = it },
                                guardianDoc = idGuardianDoc,
                                onGuardianDocSelected = { idGuardianDoc = it },
                                isFamilyManaged = createdBy.isFamilyManaged,
                                dpdpConsentAccepted = dpdpConsentAccepted,
                                onDpdpConsentChange = {
                                    dpdpConsentAccepted = it
                                    errorMessage = null
                                },
                            )
                        }

                        8 -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Brush.linearGradient(listOf(QabiltooEmeraldDeep, QabiltooEmerald, QabiltooEmeraldDeep)))
                                    .padding(24.dp),
                            ) {
                                IslamicGeometricPattern(
                                    modifier = Modifier.matchParentSize(),
                                    lineColor = QabiltooGold.copy(alpha = 0.16f),
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Surface(
                                        color = QabiltooGold.copy(alpha = 0.24f),
                                        shape = CircleShape,
                                        modifier = Modifier.size(64.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = QabiltooGold,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                    Text(
                                        text = "بَارَكَ اللَّهُ فِيكَ",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = QabiltooGold,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Welcome to Qabiltoo, ${fullName.trim().substringBefore(" ").ifBlank { "Friend" }}!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Your halal profile is live and synced to Cloud Firestore. May Allah bless your search with tranquility and barakah.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            NextStepCard(
                                icon = Icons.Filled.Badge,
                                title = "ID reviewed within 24 hours",
                                body = "Our human moderation team confirms your document privately, then your verification badge appears.",
                            )
                            NextStepCard(
                                icon = Icons.Filled.AutoAwesome,
                                title = "AI Rishta Matchmaker is ready",
                                body = "Describe your ideal spouse in conversation and let our AI suggest compatible profiles immediately.",
                            )
                            NextStepCard(
                                icon = Icons.Filled.Favorite,
                                title = "Families may send proposals & photo requests",
                                body = "You control who views your photos and who enters a conversation with guardian awareness.",
                            )
                        }
                    }

                    errorMessage?.let { msg ->
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                            )
                        }
                    }
                }

                // Bottom Action Bar
                if (step < 8) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (step > 1) {
                            OutlinedButton(
                                enabled = !isSubmitting,
                                onClick = {
                                    errorMessage = null
                                    step -= 1
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(50.dp),
                            ) {
                                Text("Previous", maxLines = 1, softWrap = false)
                            }
                        }
                        if (step == 7) {
                            OutlinedButton(
                                enabled = !isSubmitting,
                                onClick = { submitRegistration(deferId = true) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("wizard_upload_later_button"),
                            ) {
                                Text("Upload Later", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        val step2PasswordReady = step != 2 ||
                            AuthInputValidator.validatePasswordWithConfirmation(accountPassword, confirmAccountPassword).isValid
                        Button(
                            enabled = !isSubmitting && step2PasswordReady,
                            onClick = {
                                val err = validateCurrentStep()
                                if (err != null) {
                                    errorMessage = err
                                } else if (step < 7) {
                                    errorMessage = null
                                    step += 1
                                } else {
                                    submitRegistration(deferId = false)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(50.dp)
                                .testTag("wizard_next_button"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Text(
                                    text = if (step == 7) "Create Profile" else "Continue",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { onSignUpInProgressChange(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = QabiltooGold, contentColor = QabiltooEmeraldDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("wizard_enter_app_button"),
                    ) {
                        Text("Enter Qabiltoo & Explore Matches", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SiblingCounterCard(
    label: String,
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(onClick = onDecrement) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onIncrement) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun BismillahStepHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(QabiltooEmeraldDeep, QabiltooEmerald)))
            .padding(18.dp),
    ) {
        IslamicGeometricPattern(
            modifier = Modifier.matchParentSize(),
            lineColor = QabiltooGold.copy(alpha = 0.14f),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QabiltooBrandWordmark(dark = true, fontSize = 22.sp)
                Text(text = "بسم الله", style = MaterialTheme.typography.titleLarge, color = QabiltooGold)
            }
            Text(text = "Assalamu Alaikum", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                text = "You are beginning a serious and halal journey — one taken with intention, modesty and trust in Allah's plan. Everything you share is reserved for sincere families seeking nikah.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun SelectableIntentCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LiveOnboardingPreviewCard(
    fullName: String,
    age: Int,
    gender: ProfileGender?,
    city: String,
    state: String,
    country: String,
    profession: String,
    sect: String,
    religiousLevel: String,
    photoCount: Int,
) {
    val masked = QabiltooSeedMembers.maskDisplayName(
        fullName.ifBlank { if (gender == ProfileGender.MALE) "Zaid Ahmed" else "Ayesha Siddiqui" },
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = QabiltooEmeraldDeep,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = QabiltooGold,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = "$masked, $age", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    GenderRoleBadge(genderEnum = gender)
                }
                Text(
                    text = "${profession.ifBlank { "Profession" }} · ${city.ifBlank { "City" }}, ${if (WorldLocationData.isOutsideIndiaState(state)) country else state.removeSuffix(" (NCT)")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$sect · $religiousLevel · ${if (photoCount > 0) "$photoCount photo(s) protected" else "Modest monogram"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ChipPickerSection(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                FilterChip(
                    selected = selected == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt) },
                )
            }
        }
    }
}

@Composable
private fun NextStepCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(text = body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
