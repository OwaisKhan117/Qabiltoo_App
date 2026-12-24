package com.example.qabiltoo.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.qabiltoo.data.IdDocumentHelper
import com.example.qabiltoo.data.ValidatedIdDocument
import com.example.ui.theme.QabiltooEmerald
import com.example.ui.theme.QabiltooGold
import kotlinx.coroutines.launch

/**
 * Reusable DPDP-compliant Government ID upload component used in both
 * onboarding (mandatory) and Edit Profile (status display + replacement).
 * Uses Android's zero-permission SAF OpenDocument picker (`image/jpeg`, `image/png`, `application/pdf`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdDocumentUploadSection(
    docType: String,
    onDocTypeChange: (String) -> Unit,
    lastFourDigits: String,
    onLastFourDigitsChange: (String) -> Unit,
    frontDoc: ValidatedIdDocument?,
    onFrontDocSelected: (ValidatedIdDocument) -> Unit,
    backDoc: ValidatedIdDocument?,
    onBackDocSelected: (ValidatedIdDocument) -> Unit,
    guardianDoc: ValidatedIdDocument?,
    onGuardianDocSelected: (ValidatedIdDocument) -> Unit,
    isFamilyManaged: Boolean,
    dpdpConsentAccepted: Boolean,
    onDpdpConsentChange: (Boolean) -> Unit,
    existingStatus: String? = null,
    existingRejectionReason: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activePickerTarget by remember { mutableStateOf("front") }
    var isValidating by remember { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isValidating = true
            fileError = null
            val result = IdDocumentHelper.readAndValidateDocument(context, uri)
            result.onSuccess { validated ->
                when (activePickerTarget) {
                    "back" -> onBackDocSelected(validated)
                    "guardian" -> onGuardianDocSelected(validated)
                    else -> onFrontDocSelected(validated)
                }
            }.onFailure { err ->
                fileError = err.localizedMessage ?: "Invalid document file."
            }
            isValidating = false
        }
    }

    val needsBackSide = docType in IdDocumentHelper.DOC_TYPES_WITH_BACK_SIDE
    val digitWarning = IdDocumentHelper.validateLastFourDigitsInput(lastFourDigits)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!existingStatus.isNullOrBlank()) {
            IdStatusBannerCard(
                status = existingStatus,
                rejectionReason = existingRejectionReason.orEmpty(),
            )
        }

        Text(
            text = "Accepted Government ID",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IdDocumentHelper.ACCEPTED_DOC_TYPES.forEach { option ->
                FilterChip(
                    selected = docType == option,
                    onClick = { onDocTypeChange(option) },
                    label = { Text(option) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("id_doc_type_${option.lowercase().replace(" ", "_")}"),
                )
            }
        }

        // Front side upload (mandatory)
        IdFilePickerRow(
            title = "Front Side of $docType *",
            subtitle = "JPG, PNG, or PDF · Max 5 MB · EXIF metadata stripped automatically",
            selectedDoc = frontDoc,
            buttonText = if (frontDoc == null) "Upload Front Side" else "Replace Front Side",
            enabled = !isValidating,
            testTag = "id_upload_front_button",
            onClick = {
                activePickerTarget = "front"
                openDocLauncher.launch(IdDocumentHelper.OPEN_DOCUMENT_MIME_FILTER)
            },
        )

        // Back side upload (for Aadhaar / Voter ID / Driving Licence)
        if (needsBackSide) {
            IdFilePickerRow(
                title = "Back Side of $docType (Optional)",
                subtitle = "Recommended when address details appear on the reverse side",
                selectedDoc = backDoc,
                buttonText = if (backDoc == null) "Upload Back Side" else "Replace Back Side",
                enabled = !isValidating,
                testTag = "id_upload_back_button",
                onClick = {
                    activePickerTarget = "back"
                    openDocLauncher.launch(IdDocumentHelper.OPEN_DOCUMENT_MIME_FILTER)
                },
            )
        }

        // Guardian ID upload (optional for family-managed profiles)
        if (isFamilyManaged) {
            IdFilePickerRow(
                title = "Guardian / Wali ID (Optional)",
                subtitle = "Adds extra trust when managing this profile on behalf of family",
                selectedDoc = guardianDoc,
                buttonText = if (guardianDoc == null) "Upload Guardian ID" else "Replace Guardian ID",
                enabled = !isValidating,
                testTag = "id_upload_guardian_button",
                onClick = {
                    activePickerTarget = "guardian"
                    openDocLauncher.launch(IdDocumentHelper.OPEN_DOCUMENT_MIME_FILTER)
                },
            )
        }

        if (isValidating) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                    text = "Verifying file signature & stripping metadata...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        fileError?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        OutlinedTextField(
            value = lastFourDigits,
            onValueChange = { input ->
                val digitsOnly = input.filter { it.isDigit() }.take(4)
                onLastFourDigitsChange(digitsOnly)
            },
            label = { Text("Last 4 Digits Only (Optional — Never Full Aadhaar)") },
            placeholder = { Text("e.g., 4829") },
            supportingText = {
                Text(
                    text = digitWarning
                        ?: "For Aadhaar privacy, mask the first 8 digits before uploading. Only the last 4 digits are saved.",
                )
            },
            isError = digitWarning != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("id_last_four_input"),
        )

        // Private Storage & DPDP Act 2023 Consent Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            ),
            border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = QabiltooEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Private Admin-Only Vault · DPDP Act 2023",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Stored in a private Firestore vault readable strictly by Qabiltoo moderators (every view is audit-logged). Never exposed on your public profile or shared with other members. Used solely for identity verification and deleted after review completion or account deletion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onDpdpConsentChange(!dpdpConsentAccepted) }
                        .testTag("id_dpdp_consent_checkbox"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = dpdpConsentAccepted,
                        onCheckedChange = onDpdpConsentChange,
                    )
                    Text(
                        text = "I consent to Qabiltoo reviewing my government ID solely for nikah verification under the DPDP Act 2023.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun IdFilePickerRow(
    title: String,
    subtitle: String,
    selectedDoc: ValidatedIdDocument?,
    buttonText: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (selectedDoc != null) QabiltooEmerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (selectedDoc != null) Icons.Filled.CheckCircle else Icons.Filled.Description,
                    contentDescription = null,
                    tint = if (selectedDoc != null) QabiltooEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (selectedDoc != null) {
                            "${selectedDoc.fileName} · ${IdDocumentHelper.formatFileSize(selectedDoc.originalSizeBytes)} · Verified"
                        } else {
                            subtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedDoc != null) QabiltooEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(buttonText)
            }
        }
    }
}

@Composable
private fun IdStatusBannerCard(
    status: String,
    rejectionReason: String,
) {
    val (bg, tint, label) = when (status.uppercase()) {
        "APPROVED" -> Triple(
            QabiltooEmerald.copy(alpha = 0.12f),
            QabiltooEmerald,
            "ID Verification Approved",
        )
        "REJECTED" -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "ID Verification Rejected — Please Re-upload",
        )
        "NOT_SUBMITTED" -> Triple(
            QabiltooGold.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.onSurface,
            "ID Pending — Upload your ID to get a Verified badge and more trust",
        )
        else -> Triple(
            QabiltooGold.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.onSurface,
            "ID Verification Pending Moderator Review",
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tint)
                if (status.equals("REJECTED", ignoreCase = true) && rejectionReason.isNotBlank()) {
                    Text(text = "Reason: $rejectionReason", style = MaterialTheme.typography.bodySmall, color = tint)
                }
            }
        }
    }
}
