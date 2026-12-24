package com.example.qabiltoo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.qabiltoo.MemberProfile
import com.example.qabiltoo.PhotoRequestItem
import com.example.qabiltoo.PhotoRequestStatus
import com.example.qabiltoo.ProfileGender
import com.example.qabiltoo.QabiltooSeedMembers
import com.example.ui.theme.QabiltooEmerald
import com.example.ui.theme.QabiltooEmeraldDeep
import com.example.ui.theme.QabiltooGold
import kotlinx.coroutines.launch

/**
 * Privacy-enforcing photo lightbox modal for Discover cards and Profile Detail screens.
 *
 * Strictly gates photo URL/resource resolution BEFORE passing anything into the image loader:
 * - Signed-out visitors never receive the real photo; they see a blurred privacy placeholder + Sign In prompt.
 * - Unauthorized viewers on Locked photos never receive the real photo; they see a respectful Request Photo prompt.
 * - Authorized / Public viewers see a swipeable multi-photo gallery with loading, error, and fallback avatar states.
 */
@Composable
fun PhotoLightboxDialog(
    profile: MemberProfile,
    isSignedIn: Boolean,
    photoUnlocked: Boolean,
    outgoingPhotoRequest: PhotoRequestItem?,
    initialPage: Int = 0,
    onDismiss: () -> Unit,
    onRequestPhoto: () -> Unit,
    onSignInClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val closeFocusRequester = remember { FocusRequester() }

    // Never resolve real photo sources when signed out or unauthorized for a locked photo.
    val authorizedSources: List<Any> = remember(profile.id, profile.photoGallery, profile.photoKey, isSignedIn, photoUnlocked) {
        if (!isSignedIn || !photoUnlocked) {
            emptyList()
        } else {
            val gallery = profile.photoGallery.filter { it.isNotBlank() }
            if (gallery.isNotEmpty()) {
                gallery.map { decodePhotoSourceForCoil(it) }
            } else {
                val resId = QabiltooSeedMembers.profileDrawableRes(profile.photoKey)
                if (resId != null) listOf(resId) else emptyList()
            }
        }
    }

    val safeInitialPage = if (authorizedSources.isNotEmpty()) {
        initialPage.coerceIn(0, authorizedSources.lastIndex)
    } else {
        0
    }
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { maxOf(1, authorizedSources.size) },
    )

    LaunchedEffect(Unit) {
        runCatching { closeFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF007120F))
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.Escape -> {
                                onDismiss()
                                true
                            }
                            Key.DirectionLeft -> {
                                if (authorizedSources.size > 1 && pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    true
                                } else {
                                    false
                                }
                            }
                            Key.DirectionRight -> {
                                if (authorizedSources.size > 1 && pagerState.currentPage < authorizedSources.lastIndex) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .testTag("photo_lightbox_dialog"),
        ) {
            // Top bar with member name, photo counter, and accessible close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${profile.displayName}, ${profile.age}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isSignedIn && photoUnlocked && authorizedSources.isNotEmpty()) {
                        Text(
                            text = "Photo ${pagerState.currentPage + 1} of ${authorizedSources.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    } else {
                        Text(
                            text = "Photo Privacy Protected",
                            style = MaterialTheme.typography.labelSmall,
                            color = QabiltooGold,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .focusRequester(closeFocusRequester)
                        .background(Color.White.copy(alpha = 0.14f), CircleShape)
                        .testTag("lightbox_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close photo viewer",
                        tint = Color.White,
                    )
                }
            }

            // Main content area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 84.dp, bottom = 52.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    // 1. Signed-out visitor: never pass real photo source
                    !isSignedIn -> {
                        LockedPhotoPromptCard(
                            profile = profile,
                            title = "Sign in to view photos",
                            subtitle = "To respect every family's modesty and privacy, please sign in before viewing member photos.",
                            primaryLabel = "Sign In",
                            primaryEnabled = true,
                            primaryTestTag = "lightbox_sign_in_button",
                            onPrimaryClick = {
                                onDismiss()
                                onSignInClick()
                            },
                        )
                    }

                    // 2. Signed-in, locked photo, not yet unlocked: never pass real photo source
                    !photoUnlocked -> {
                        val reqStatus = outgoingPhotoRequest?.status
                        val inCooldown = outgoingPhotoRequest?.isInDeclineCooldown() == true
                        val honorific = when (profile.genderEnum) {
                            ProfileGender.FEMALE -> "Sister"
                            ProfileGender.MALE -> "Brother"
                            null -> "Member"
                        }
                        val (btnLabel, btnEnabled) = when {
                            reqStatus == PhotoRequestStatus.PENDING -> "Request pending" to false
                            inCooldown -> "Declined (${outgoingPhotoRequest?.daysUntilReRequest()}d wait)" to false
                            reqStatus == PhotoRequestStatus.DECLINED || reqStatus == PhotoRequestStatus.REVOKED ->
                                "Request Photo Again" to true
                            else -> "Request Photo" to true
                        }
                        LockedPhotoPromptCard(
                            profile = profile,
                            title = "Private Photo",
                            subtitle = "$honorific ${profile.displayName} has locked their photos for privacy. Send a respectful request to view them.",
                            primaryLabel = btnLabel,
                            primaryEnabled = btnEnabled,
                            primaryTestTag = "lightbox_request_photo_button",
                            onPrimaryClick = onRequestPhoto,
                        )
                    }

                    // 3. Authorized viewer, no photo uploaded: fallback avatar
                    authorizedSources.isEmpty() -> {
                        FallbackAvatarLightbox(profile = profile)
                    }

                    // 4. Authorized viewer, real photo gallery with swipe + arrows + loading/error states
                    else -> {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("lightbox_photo_pager"),
                        ) { page ->
                            val source = authorizedSources[page]
                            val request = remember(source, context) {
                                ImageRequest.Builder(context)
                                    .data(source)
                                    .crossfade(true)
                                    .build()
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SubcomposeAsyncImage(
                                    model = request,
                                    contentDescription = "${profile.displayName} photo ${page + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp)),
                                    loading = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(
                                                color = QabiltooGold,
                                                strokeWidth = 3.dp,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("lightbox_loading_indicator"),
                                            )
                                        }
                                    },
                                    error = {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .padding(24.dp)
                                                .testTag("lightbox_error_state"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.BrokenImage,
                                                contentDescription = null,
                                                tint = QabiltooGold,
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = "Could not load this photo right now.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    },
                                )
                            }
                        }

                        if (authorizedSources.size > 1) {
                            IconButton(
                                enabled = pagerState.currentPage > 0,
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .size(48.dp)
                                    .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                                    .testTag("lightbox_prev_photo"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous photo",
                                    tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.35f),
                                )
                            }
                            IconButton(
                                enabled = pagerState.currentPage < authorizedSources.lastIndex,
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            (pagerState.currentPage + 1).coerceAtMost(authorizedSources.lastIndex),
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(48.dp)
                                    .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                                    .testTag("lightbox_next_photo"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next photo",
                                    tint = if (pagerState.currentPage < authorizedSources.lastIndex) Color.White else Color.White.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom pagination dots for multi-photo galleries
            if (isSignedIn && photoUnlocked && authorizedSources.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(authorizedSources.size) { idx ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (active) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (active) QabiltooGold else Color.White.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
        }
    }
}

private fun decodePhotoSourceForCoil(raw: String): Any {
    return if (raw.startsWith("data:image") && raw.contains(",")) {
        runCatching {
            val base64 = raw.substringAfter(",")
            android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
        }.getOrDefault(raw)
    } else {
        raw
    }
}

@Composable
private fun LockedPhotoPromptCard(
    profile: MemberProfile,
    title: String,
    subtitle: String,
    primaryLabel: String,
    primaryEnabled: Boolean,
    primaryTestTag: String,
    onPrimaryClick: () -> Unit,
) {
    Surface(
        color = QabiltooEmeraldDeep,
        border = BorderStroke(1.dp, QabiltooGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            profile.avatarAccent.copy(alpha = 0.35f),
                            QabiltooEmeraldDeep,
                        ),
                    ),
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked photo",
                    tint = QabiltooGold,
                    modifier = Modifier.size(38.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )
            Button(
                enabled = primaryEnabled,
                onClick = onPrimaryClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = QabiltooGold,
                    contentColor = QabiltooEmeraldDeep,
                    disabledContainerColor = Color.White.copy(alpha = 0.22f),
                    disabledContentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag(primaryTestTag),
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(primaryLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FallbackAvatarLightbox(profile: MemberProfile) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .padding(24.dp)
            .testTag("lightbox_fallback_avatar"),
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(profile.avatarAccent, QabiltooEmerald))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = profile.initials,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "No photo uploaded yet.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
        )
    }
}
