package com.example.qabiltoo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qabiltoo.ProfileCreatedBy
import com.example.qabiltoo.ProfileGender
import com.example.qabiltoo.QabiltooSeedMembers
import com.example.qabiltoo.QabiltooUiState
import com.example.qabiltoo.WorldLocationData
import com.example.qabiltoo.data.AuthInputValidator
import com.example.qabiltoo.data.PhoneAuthHelper
import com.example.ui.theme.QabiltooGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorOverlay(
    uiState: QabiltooUiState,
    onClose: () -> Unit,
    onSave: (
        displayName: String,
        fullName: String,
        age: Int,
        gender: String,
        height: String,
        maritalStatus: String,
        onBehalfOf: String,
        createdBy: String,
        city: String,
        state: String,
        country: String,
        profession: String,
        education: String,
        income: String,
        sect: String,
        religiousLevel: String,
        maslak: String,
        maslakOther: String,
        sectAndPractice: String,
        prayerHabit: String,
        quranLevel: String,
        hijabBeard: String,
        nikahTimeline: String,
        openToRelocate: Boolean,
        waliRelation: String,
        bio: String,
        partnerPreference: String,
        familySummary: String,
        fatherName: String,
        motherName: String,
        brothersCount: Int,
        sistersCount: Int,
        fatherOccupation: String,
        fatherOccupationOther: String,
        photoGallery: List<String>,
        photoPrivacy: String,
        nationality: String,
        motherTongue: String,
        phoneCountryCode: String,
        phone: String,
        waliName: String,
        waliCountryCode: String,
        waliPhone: String,
        contactVisibility: String,
        includeWaliFromStart: Boolean,
    ) -> Unit,
    onDeleteAccount: () -> Unit,
    onUploadIdDocument: (
        docType: String,
        lastFourDigits: String,
        frontDoc: com.example.qabiltoo.data.ValidatedIdDocument,
        backDoc: com.example.qabiltoo.data.ValidatedIdDocument?,
        guardianDoc: com.example.qabiltoo.data.ValidatedIdDocument?,
        dpdpConsent: Boolean,
        onComplete: (Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(false) },
    onDeferIdUpload: ((Boolean) -> Unit) -> Unit = { cb -> cb(true) },
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val existing = uiState.myProfile
    val contact = uiState.myPrivateContact
    val profileKey = existing?.id ?: "new_profile"
    val contactKey = contact?.updatedAt?.seconds ?: contact?.userId ?: "new_contact"
    val genderLocked = existing?.genderEnum != null

    // Section 0: Multiple Profile Photos & Privacy
    var photoGallery by remember(profileKey) { mutableStateOf(existing?.photoGallery.orEmpty()) }
    var photoPrivacy by rememberSaveable(profileKey) {
        mutableStateOf(
            if (existing?.photoPrivacy == "all_verified") "all_verified" else "private",
        )
    }

    // Section 0b: Government ID Verification Status & Replacement (Private Vault, DPDP Act 2023)
    var idDocType by rememberSaveable(profileKey) { mutableStateOf("Aadhaar") }
    var idLastFour by rememberSaveable(profileKey) { mutableStateOf("") }
    var idFrontDoc by remember(profileKey) { mutableStateOf<com.example.qabiltoo.data.ValidatedIdDocument?>(null) }
    var idBackDoc by remember(profileKey) { mutableStateOf<com.example.qabiltoo.data.ValidatedIdDocument?>(null) }
    var idGuardianDoc by remember(profileKey) { mutableStateOf<com.example.qabiltoo.data.ValidatedIdDocument?>(null) }
    var idDpdpConsent by rememberSaveable(profileKey) { mutableStateOf(false) }
    var isUploadingId by remember { mutableStateOf(false) }
    var idUploadMessage by remember { mutableStateOf<String?>(null) }
    val latestIdRequest = remember(uiState.verificationQueue, uiState.currentUserId) {
        uiState.verificationQueue.firstOrNull { it.profileId == uiState.currentUserId }
    }

    // Section 1: Basic Information, Region/State & Mother Tongue
    var fullName by rememberSaveable(profileKey) { mutableStateOf(existing?.fullName ?: existing?.displayName ?: "") }
    var ageText by rememberSaveable(profileKey) { mutableStateOf((existing?.age ?: 26).toString()) }
    var gender by rememberSaveable(profileKey) { mutableStateOf(existing?.genderEnum?.name ?: "") }
    var height by rememberSaveable(profileKey) { mutableStateOf(existing?.height ?: "5 ft 6 in") }
    var maritalStatus by rememberSaveable(profileKey) { mutableStateOf(existing?.maritalStatus ?: "Never Married") }
    var createdBy by rememberSaveable(profileKey) {
        mutableStateOf(existing?.createdBy ?: ProfileCreatedBy.fromRaw(null, existing?.onBehalfOf, existing?.waliRelation))
    }
    var onBehalfOf by rememberSaveable(profileKey) { mutableStateOf(createdBy.onBehalfOfValue) }

    var country by rememberSaveable(profileKey) { mutableStateOf(existing?.country?.ifBlank { "India" } ?: "India") }
    var abroadCountry by rememberSaveable(profileKey) {
        mutableStateOf(existing?.country?.takeIf { !it.equals("India", ignoreCase = true) && it.isNotBlank() } ?: "United Arab Emirates")
    }
    var state by rememberSaveable(profileKey) {
        mutableStateOf(
            WorldLocationData.normalizeRegionState(existing?.state, existing?.country).ifBlank { "Telangana" },
        )
    }
    var city by rememberSaveable(profileKey) { mutableStateOf(existing?.city?.ifBlank { "Hyderabad" } ?: "Hyderabad") }
    var motherTongue by rememberSaveable(profileKey) {
        mutableStateOf(
            WorldLocationData.normalizeMotherTongue(existing?.motherTongue, existing?.city, existing?.state),
        )
    }
    var nationality by rememberSaveable(profileKey) {
        mutableStateOf(existing?.nationality?.ifBlank { "Indian" } ?: "Indian")
    }
    var profession by rememberSaveable(profileKey) { mutableStateOf(existing?.profession ?: "") }
    var education by rememberSaveable(profileKey) { mutableStateOf(existing?.education ?: "Bachelor") }
    var income by rememberSaveable(profileKey) { mutableStateOf(existing?.income ?: "₹10–15 LPA") }
    var editorError by remember { mutableStateOf<String?>(null) }

    // Section 2: Religious & Deen
    var sect by rememberSaveable(profileKey) { mutableStateOf(existing?.sect?.ifBlank { "Sunni" } ?: "Sunni") }
    var religiousLevel by rememberSaveable(profileKey) { mutableStateOf(existing?.religiousLevel?.ifBlank { "Practicing" } ?: "Practicing") }
    var maslak by rememberSaveable(profileKey) { mutableStateOf(existing?.maslak ?: "Deobandi") }
    var maslakOther by rememberSaveable(profileKey) { mutableStateOf(existing?.maslakOther ?: "") }
    var prayerHabit by rememberSaveable(profileKey) {
        mutableStateOf(ProfileCreatedBy.normalizeNamazHabit(existing?.prayerHabit ?: "5 times daily"))
    }
    var quranLevel by rememberSaveable(profileKey) { mutableStateOf(existing?.quranLevel ?: "Reads regularly") }
    var hijabBeard by rememberSaveable(profileKey) { mutableStateOf(existing?.hijabBeard ?: "Yes, always") }
    var nikahTimeline by rememberSaveable(profileKey) { mutableStateOf(existing?.nikahTimeline ?: "Within 6–12 months") }
    var openToRelocate by rememberSaveable(profileKey) { mutableStateOf(existing?.openToRelocate ?: true) }
    var waliRelation by rememberSaveable(profileKey) { mutableStateOf(existing?.waliRelation ?: "Father") }
    var bio by rememberSaveable(profileKey) { mutableStateOf(existing?.bio ?: "") }
    var partnerPreference by rememberSaveable(profileKey) { mutableStateOf(existing?.partnerPreference ?: "") }
    var familySummary by rememberSaveable(profileKey) { mutableStateOf(existing?.familySummary ?: "") }

    // Dedicated Family Details Section
    var fatherName by rememberSaveable(profileKey) { mutableStateOf(existing?.fatherName ?: "") }
    var motherName by rememberSaveable(profileKey) { mutableStateOf(existing?.motherName ?: "") }
    var brothersCount by rememberSaveable(profileKey) { mutableIntStateOf(existing?.brothersCount ?: 0) }
    var sistersCount by rememberSaveable(profileKey) { mutableIntStateOf(existing?.sistersCount ?: 0) }
    var fatherOccupation by rememberSaveable(profileKey) {
        mutableStateOf(existing?.fatherOccupation?.ifBlank { "Business" } ?: "Business")
    }
    var fatherOccupationOther by rememberSaveable(profileKey) { mutableStateOf(existing?.fatherOccupationOther ?: "") }

    // Section 4: Wali & International Contact Privacy
    val initialUserPhone = remember(contactKey, uiState.currentUserPhone) {
        val raw = contact?.phone?.takeIf { it.isNotBlank() } ?: uiState.currentUserPhone
        val fallbackCode = contact?.phoneCountryCode?.ifBlank { "+91" } ?: "+91"
        WorldLocationData.splitInternationalPhone(raw, fallbackCode)
    }
    var phoneCountryCode by rememberSaveable(contactKey) {
        mutableStateOf(initialUserPhone.first)
    }
    var phone by rememberSaveable(contactKey) {
        mutableStateOf(initialUserPhone.second)
    }
    var waliName by rememberSaveable(contactKey) { mutableStateOf(contact?.waliName ?: "") }
    val initialWaliPhone = remember(contactKey) {
        val fallbackCode = contact?.waliCountryCode?.ifBlank { "+91" } ?: "+91"
        WorldLocationData.splitInternationalPhone(contact?.waliPhone, fallbackCode)
    }
    var waliCountryCode by rememberSaveable(contactKey) {
        mutableStateOf(initialWaliPhone.first)
    }
    var waliPhone by rememberSaveable(contactKey) {
        mutableStateOf(initialWaliPhone.second)
    }
    var contactVisibility by rememberSaveable(contactKey) {
        mutableStateOf(contact?.contactVisibility ?: existing?.contactVisibility ?: "after_accept")
    }
    var includeWali by rememberSaveable(contactKey) { mutableStateOf(contact?.includeWaliFromStart ?: true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val outsideIndiaSelected = WorldLocationData.isOutsideIndiaState(state)
    val availableCities = remember(outsideIndiaSelected, abroadCountry, state) {
        if (outsideIndiaSelected) {
            WorldLocationData.countryForName(abroadCountry)?.statesAndCities?.values?.flatten().orEmpty()
        } else {
            WorldLocationData.citiesFor("India", state)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Qabiltoo Account?") },
            text = {
                Text(
                    "This permanently removes your public directory card, private contact details, and signs you out. You can rejoin anytime.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_account_button"),
                ) {
                    Text("Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (existing == null) "Create Your Profile" else "Edit Profile & Privacy",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("profile_editor_close"),
            ) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section 0: Multiple Profile Photos & Privacy
            EditorSectionHeader("Profile Photos (2–3) & Privacy")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
            ) {
                MultiPhotoGalleryManager(
                    photos = photoGallery,
                    photoPrivacy = photoPrivacy,
                    onPhotosChange = { photoGallery = it },
                    onPrivacyChange = { photoPrivacy = it },
                    modifier = Modifier.padding(14.dp),
                )
            }

            // Section 0b: Government ID Verification Status & Replace
            EditorSectionHeader("Government ID Verification (Private Vault)")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IdDocumentUploadSection(
                        docType = idDocType,
                        onDocTypeChange = { idDocType = it },
                        lastFourDigits = idLastFour,
                        onLastFourDigitsChange = { idLastFour = it },
                        frontDoc = idFrontDoc,
                        onFrontDocSelected = {
                            idFrontDoc = it
                            idUploadMessage = null
                        },
                        backDoc = idBackDoc,
                        onBackDocSelected = { idBackDoc = it },
                        guardianDoc = idGuardianDoc,
                        onGuardianDocSelected = { idGuardianDoc = it },
                        isFamilyManaged = createdBy.isFamilyManaged,
                        dpdpConsentAccepted = idDpdpConsent,
                        onDpdpConsentChange = { idDpdpConsent = it },
                        existingStatus = latestIdRequest?.decision?.name
                            ?: existing?.idStatus?.ifBlank { "NOT_SUBMITTED" },
                        existingRejectionReason = latestIdRequest?.rejectionReason,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            enabled = idFrontDoc != null && idDpdpConsent && !isUploadingId,
                            onClick = {
                                val front = idFrontDoc ?: return@Button
                                isUploadingId = true
                                idUploadMessage = null
                                onUploadIdDocument(
                                    idDocType,
                                    idLastFour,
                                    front,
                                    idBackDoc,
                                    idGuardianDoc,
                                    idDpdpConsent,
                                ) { ok ->
                                    isUploadingId = false
                                    idUploadMessage = if (ok) {
                                        "ID uploaded securely to private vault for review."
                                    } else {
                                        "Could not upload ID. Please check your connection and try again."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("editor_upload_id_button"),
                        ) {
                            Text(
                                text = if (isUploadingId) "Uploading..." else "Submit ID",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            enabled = !isUploadingId,
                            onClick = {
                                isUploadingId = true
                                idUploadMessage = null
                                onDeferIdUpload { ok ->
                                    isUploadingId = false
                                    idUploadMessage = if (ok) {
                                        "Saved as Upload Later. Upload your ID anytime to unlock your Verified badge."
                                    } else {
                                        "Could not save your preference. Please try again."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("editor_upload_later_button"),
                        ) {
                            Text(
                                text = "Upload Later",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    idUploadMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Section 1: Basic Information & Worldwide Location
            EditorSectionHeader("1. Basic Information & Location")

            Text(
                text = "Profile created by",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileCreatedBy.entries.forEach { option ->
                    FilterChip(
                        selected = createdBy == option,
                        onClick = {
                            createdBy = option
                            onBehalfOf = option.onBehalfOfValue
                        },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("editor_created_by_${option.name.lowercase()}"),
                    )
                }
            }

            if (genderLocked) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Profile Role: ${if (gender == ProfileGender.FEMALE.name) "Bride (Female)" else "Groom (Male)"} — locked after registration for community integrity.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Text(
                    text = "Registering as (Required) *",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error.takeIf { gender.isBlank() } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = gender == ProfileGender.FEMALE.name,
                        onClick = { gender = ProfileGender.FEMALE.name; editorError = null },
                        label = { Text("Bride (Female)") },
                        modifier = Modifier.testTag("editor_gender_female"),
                    )
                    FilterChip(
                        selected = gender == ProfileGender.MALE.name,
                        onClick = { gender = ProfileGender.MALE.name; editorError = null },
                        label = { Text("Groom (Male)") },
                        modifier = Modifier.testTag("editor_gender_male"),
                    )
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name (masked publicly as ${QabiltooSeedMembers.maskDisplayName(fullName.ifBlank { "Ayesha Siddiqui" })})") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_name_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Age (18–75)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.75f),
                )
                OutlinedTextField(
                    value = height,
                    onValueChange = { height = it },
                    label = { Text("Height") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.25f),
                )
            }

            Text(text = "Quick Height", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(QabiltooSeedMembers.HEIGHTS) { h ->
                    FilterChip(
                        selected = height == h,
                        onClick = { height = h },
                        label = { Text(h) },
                    )
                }
            }

            Text(text = "Marital Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.MARITAL_STATUSES) { status ->
                    FilterChip(
                        selected = maritalStatus == status,
                        onClick = { maritalStatus = status },
                        label = { Text(status) },
                    )
                }
            }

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
                        val nextCities = WorldLocationData.countryForName(nextCountry)
                            ?.statesAndCities?.values?.flatten().orEmpty()
                        if (nextCities.isNotEmpty() && city !in nextCities) {
                            city = nextCities.first()
                        }
                    } else {
                        country = "India"
                        val nextCities = WorldLocationData.citiesFor("India", pickedState)
                        if (nextCities.isNotEmpty() && city !in nextCities) {
                            city = nextCities.first()
                        }
                    }
                    editorError = null
                },
                testTagName = "editor_state_picker",
            )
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
                        val nextCities = WorldLocationData.countryForName(pickedCountry)
                            ?.statesAndCities?.values?.flatten().orEmpty()
                        if (nextCities.isNotEmpty()) {
                            city = nextCities.first()
                        }
                        editorError = null
                    },
                    testTagName = "editor_country_picker",
                )
            }
            SearchableLocationField(
                label = "City / Town *",
                value = city,
                options = availableCities,
                placeholder = "Search City or type custom location",
                onSelected = { city = it; editorError = null },
                testTagName = "editor_city_picker",
            )
            SearchableLocationField(
                label = "Mother Tongue / Language *",
                value = motherTongue,
                options = WorldLocationData.MOTHER_TONGUE_OPTIONS,
                placeholder = "Select Mother Tongue",
                onSelected = { motherTongue = it; editorError = null },
                testTagName = "editor_mother_tongue_picker",
            )
            SearchableLocationField(
                label = "Nationality",
                value = nationality,
                options = WorldLocationData.NATIONALITY_OPTIONS,
                placeholder = "Select Nationality",
                onSelected = { nationality = it; editorError = null },
                testTagName = "editor_nationality_picker",
            )

            // Section 2: Religious & Deen Profile
            EditorSectionHeader("2. Faith, Maslak & Practice")

            Text(text = "Sect", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.SECTS) { opt ->
                    FilterChip(
                        selected = sect == opt,
                        onClick = { sect = opt },
                        label = { Text(opt) },
                    )
                }
            }

            Text(text = "Religious Level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.RELIGIOUS_LEVELS) { lvl ->
                    FilterChip(
                        selected = religiousLevel == lvl,
                        onClick = { religiousLevel = lvl },
                        label = { Text(lvl) },
                    )
                }
            }

            Text(text = "Maslak / School of Thought", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.MASLAK_OPTIONS) { m ->
                    FilterChip(
                        selected = maslak == m,
                        onClick = { maslak = m },
                        label = { Text(m) },
                    )
                }
            }
            if (maslak == "Other") {
                OutlinedTextField(
                    value = maslakOther,
                    onValueChange = { maslakOther = it.take(80) },
                    label = { Text("Specify Maslak / Tradition") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(text = "Namaz Commitment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.NAMAZ_OPTIONS) { n ->
                    FilterChip(
                        selected = prayerHabit.contains(n, ignoreCase = true) || prayerHabit == n,
                        onClick = { prayerHabit = n },
                        label = { Text(n) },
                    )
                }
            }

            Text(text = "Quran Level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.QURAN_LEVELS) { q ->
                    FilterChip(
                        selected = quranLevel == q,
                        onClick = { quranLevel = q },
                        label = { Text(q) },
                    )
                }
            }

            if (gender == ProfileGender.FEMALE.name) {
                Text(text = "Hijab / Modesty", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(QabiltooSeedMembers.HIJAB_OPTIONS) { h ->
                        FilterChip(
                            selected = hijabBeard == h,
                            onClick = { hijabBeard = h },
                            label = { Text(h) },
                        )
                    }
                }
            }

            // Section 3: Education & Career
            EditorSectionHeader("3. Education, Career & Partner Preferences")

            Text(text = "Education Level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.EDUCATION_LEVELS) { edu ->
                    FilterChip(
                        selected = education == edu,
                        onClick = { education = edu },
                        label = { Text(edu) },
                    )
                }
            }
            OutlinedTextField(
                value = education,
                onValueChange = { education = it },
                label = { Text("Education / Degree Details") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = profession,
                onValueChange = { profession = it },
                label = { Text("Profession / Occupation") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(text = "Annual Income Bracket", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.INCOME_BRACKETS) { inc ->
                    FilterChip(
                        selected = income == inc,
                        onClick = { income = inc },
                        label = { Text(inc) },
                    )
                }
            }

            Text(text = "Nikah Timeline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.NIKAH_TIMELINES) { tl ->
                    FilterChip(
                        selected = nikahTimeline == tl,
                        onClick = { nikahTimeline = tl },
                        label = { Text(tl) },
                    )
                }
            }

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(600) },
                label = { Text("About You") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = partnerPreference,
                onValueChange = { partnerPreference = it.take(600) },
                label = { Text("What are you looking for in a partner? (No min length)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Open to relocate",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = openToRelocate, onCheckedChange = { openToRelocate = it })
            }

            // Section 4: Dedicated Family Details Section
            EditorSectionHeader("4. Family Details")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ),
                border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.5f)),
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
                        Icon(Icons.Filled.Diversity3, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Parents, Siblings & Father's Occupation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it.take(80) },
                        label = { Text("Father's Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_father_name_input"),
                    )
                    OutlinedTextField(
                        value = motherName,
                        onValueChange = { motherName = it.take(80) },
                        label = { Text("Mother's Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_mother_name_input"),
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
                        value = familySummary,
                        onValueChange = { familySummary = it.take(400) },
                        label = { Text("Family Background Notes") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Section 5: Wali & Contact Privacy with International Country Codes
            EditorSectionHeader("5. Wali Guardian & International Contact")

            Text(text = "Wali / Guardian Relation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QabiltooSeedMembers.WALI_RELATIONS) { rel ->
                    FilterChip(
                        selected = waliRelation == rel,
                        onClick = { waliRelation = rel },
                        label = { Text(rel) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CountryCodePickerButton(
                    selectedDialCode = phoneCountryCode,
                    onSelectCountry = { phoneCountryCode = it.dialCode },
                    testTagName = "editor_phone_country_code",
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == ' ' }.take(15) },
                    label = { Text("Private Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = waliName,
                onValueChange = { waliName = it },
                label = { Text("Wali / Guardian Name") },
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
                    testTagName = "editor_wali_country_code",
                )
                OutlinedTextField(
                    value = waliPhone,
                    onValueChange = { waliPhone = it.filter { c -> c.isDigit() || c == ' ' }.take(15) },
                    label = { Text("Wali / Guardian Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Who can see your contact details?",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            QabiltooSeedMembers.CONTACT_VISIBILITY_OPTIONS.forEach { opt ->
                val selected = contactVisibility == opt.value
                Surface(
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { contactVisibility = opt.value },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(selected = selected, onClick = { contactVisibility = opt.value })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = opt.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = opt.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Include Wali from initial intro",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = includeWali, onCheckedChange = { includeWali = it })
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("editor_delete_account_button"),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Delete My Account")
            }
        }

        editorError?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                )
            }
        }

        Button(
            onClick = {
                val parsedGender = ProfileGender.fromRaw(gender)
                val genderCheck = AuthInputValidator.validateGenderSelection(parsedGender)
                if (!genderCheck.isValid || parsedGender == null) {
                    editorError = genderCheck.error
                    return@Button
                }
                val effectiveCountry = if (outsideIndiaSelected) abroadCountry.trim() else "India"
                val locCheck = AuthInputValidator.validateLocationAndMotherTongue(
                    state = state,
                    country = effectiveCountry,
                    city = city,
                    motherTongue = motherTongue,
                )
                if (!locCheck.isValid) {
                    editorError = locCheck.error
                    return@Button
                }
                val guardianCheck = AuthInputValidator.validateGuardianFields(createdBy, waliName, waliRelation)
                if (!guardianCheck.isValid) {
                    editorError = guardianCheck.error
                    return@Button
                }

                editorError = null
                val cleanFull = fullName.trim().ifBlank { "Member" }
                val masked = QabiltooSeedMembers.maskDisplayName(cleanFull)
                val combinedSect = "$sect • $religiousLevel"
                val formattedPhone = phone.trim().takeIf { it.isNotBlank() }?.let {
                    PhoneAuthHelper.formatE164(phoneCountryCode, it)
                }.orEmpty()
                val formattedWaliPhone = waliPhone.trim().takeIf { it.isNotBlank() }?.let {
                    PhoneAuthHelper.formatE164(waliCountryCode, it)
                }.orEmpty()
                onSave(
                    masked,
                    cleanFull,
                    ageText.toIntOrNull()?.coerceIn(18, 75) ?: 26,
                    parsedGender.name,
                    height.ifBlank { "5 ft 6 in" },
                    maritalStatus,
                    createdBy.onBehalfOfValue,
                    createdBy.name,
                    city.trim().ifBlank { "Hyderabad" },
                    state,
                    effectiveCountry.ifBlank { "India" },
                    profession.trim().ifBlank { "Professional" },
                    education.trim().ifBlank { "Bachelor" },
                    income,
                    sect,
                    religiousLevel,
                    maslak,
                    if (maslak == "Other") maslakOther.trim() else "",
                    combinedSect,
                    prayerHabit.ifBlank { "5 times daily" },
                    quranLevel.ifBlank { "Reads regularly" },
                    if (parsedGender == ProfileGender.FEMALE) hijabBeard else "",
                    nikahTimeline.ifBlank { "Within 6–12 months" },
                    openToRelocate,
                    waliRelation.ifBlank { "Father" },
                    bio.trim().ifBlank { "Seeking a sincere, family-oriented nikah rooted in faith." },
                    partnerPreference.trim(),
                    familySummary.trim().ifBlank { "Respectful Muslim family welcoming serious introductions." },
                    fatherName.trim(),
                    motherName.trim(),
                    brothersCount,
                    sistersCount,
                    fatherOccupation,
                    if (fatherOccupation == "Other") fatherOccupationOther.trim() else "",
                    photoGallery,
                    photoPrivacy,
                    nationality,
                    motherTongue,
                    phoneCountryCode,
                    formattedPhone,
                    waliName.trim(),
                    waliCountryCode,
                    formattedWaliPhone,
                    contactVisibility,
                    includeWali,
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("editor_save_button"),
        ) {
            Text("Save Profile Changes")
        }
    }
}

@Composable
private fun EditorSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}
