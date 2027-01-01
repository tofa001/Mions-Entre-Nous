package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.data.LocalPreferences
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.LocalMediaHelper
import kotlinx.coroutines.launch
import com.example.core.model.FeedPost
import com.example.core.model.MionsGeography
import com.example.core.model.NeighborReview
import com.example.core.model.PublicProfile
import com.example.core.model.ServiceListing
import com.example.ui.components.NeighborAvatar
import com.example.ui.components.PillBadge
import com.example.ui.components.StarRatingDisplay
import com.example.ui.theme.VerifiedBlue
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: PublicProfile,
    myPosts: List<FeedPost>,
    myServices: List<ServiceListing>,
    receivedReviews: List<NeighborReview>,
    followingCount: Int,
    preferences: LocalPreferences,
    isAdmin: Boolean,
    onUpdateProfilePhoto: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, String) -> Unit,
    onUpdatePrivacy: (Boolean, Boolean, Boolean) -> Unit,
    onExportData: () -> Unit,
    onDeleteAccountGdpr: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenCommunity: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persisted = LocalMediaHelper.persistPickedMedia(
                    context = context,
                    uri = uri,
                    isVideo = false,
                    prefix = "avatar"
                )
                if (!persisted.isNullOrBlank()) {
                    onUpdateProfilePhoto(persisted)
                }
            }
        }
    }

    val avgRating = remember(receivedReviews, profile) {
        if (receivedReviews.isNotEmpty()) {
            receivedReviews.map { it.rating.toDouble() }.average()
        } else {
            profile.averageRating
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.profileTitle, style = MaterialTheme.typography.headlineMedium)
            }

            // Profile Identity Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(76.dp)) {
                                NeighborAvatar(
                                    name = profile.displayName,
                                    size = 72.dp,
                                    verified = profile.verified,
                                    photoUrl = profile.photoUrl
                                )
                                IconButton(
                                    onClick = {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .align(Alignment.BottomEnd)
                                        .testTag("change_avatar_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = strings.changePhotoBtn,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${profile.city} · ${profile.neighborhood}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (profile.verified) {
                                    Spacer(Modifier.height(4.dp))
                                    PillBadge(
                                        text = strings.verifiedNeighborLabel,
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = VerifiedBlue,
                                        icon = Icons.Rounded.Verified
                                    )
                                }
                            }
                        }

                        if (profile.bio.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (profile.servicesOffered.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${strings.servicesOfferedLabel} : ${profile.servicesOffered}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStat("${profile.completedServices}", strings.servicesCompletedStat)
                            ProfileStat(
                                if (avgRating > 0.0) String.format(Locale.FRENCH, "%.1f ★", avgRating) else "—",
                                strings.ratingStat
                            )
                            ProfileStat("${profile.followerCount + followingCount}", strings.followersStat)
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.editProfileBtn)
                            }
                            OutlinedButton(
                                onClick = onOpenCommunity,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Groups, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.communitySpaceBtn)
                            }
                        }
                    }
                }
            }

            // Activity Tabs
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(strings.myPostsTab, strings.myServicesTab, strings.reviewsTab)
                        .forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(idx, 3)
                            ) { Text(label, maxLines = 1) }
                        }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (myPosts.isEmpty()) {
                        item {
                            Text(
                                strings.emptyFeedTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(myPosts, key = { it.id }) { post ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(post.content, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${post.neighborhood} · ${formatShortDate(post.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (myServices.isEmpty()) {
                        item {
                            Text(
                                strings.emptyServicesTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(myServices, key = { it.id }) { srv ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(srv.title, style = MaterialTheme.typography.titleSmall)
                                    Text(srv.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    PillBadge(text = srv.priceLabel)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (receivedReviews.isEmpty()) {
                        item {
                            Text(
                                strings.noReviewsYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(receivedReviews, key = { it.id }) { rev ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rev.authorName, style = MaterialTheme.typography.titleSmall)
                                        StarRatingDisplay(rating = rev.rating.toDouble())
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            // GDPR & Privacy controls
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PrivacyTip, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.privacyGdprTitle, style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.locationSharingLabel, style = MaterialTheme.typography.bodyLarge)
                                Text(strings.locationSharingSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = preferences.locationSharing,
                                onCheckedChange = {
                                    onUpdatePrivacy(it, preferences.notificationsEnabled, preferences.gdprConsent)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.notificationsToggleLabel, style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = preferences.notificationsEnabled,
                                onCheckedChange = {
                                    onUpdatePrivacy(preferences.locationSharing, it, preferences.gdprConsent)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.gdprConsentLabel, style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = preferences.gdprConsent,
                                onCheckedChange = {
                                    onUpdatePrivacy(preferences.locationSharing, preferences.notificationsEnabled, it)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportData,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.exportDataBtn, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.deleteBtn, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (isAdmin) {
                item {
                    Button(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_dashboard_button")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.adminDashboardBtn)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOutBtn)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showEditDialog) {
        var editName by remember { mutableStateOf(profile.displayName) }
        var editCity by remember { mutableStateOf(profile.city) }
        var editHood by remember { mutableStateOf(profile.neighborhood) }
        var editBio by remember { mutableStateOf(profile.bio) }
        var editServices by remember { mutableStateOf(profile.servicesOffered) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(strings.editProfileBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NeighborAvatar(
                            name = editName.ifBlank { profile.displayName },
                            size = 56.dp,
                            verified = profile.verified,
                            photoUrl = profile.photoUrl
                        )
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.changePhotoBtn)
                        }
                    }
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editCity,
                        onValueChange = { editCity = it },
                        label = { Text(strings.cityLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editHood,
                        onValueChange = { editHood = it },
                        label = { Text(strings.neighborhoodLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it },
                        label = { Text(strings.bioLabel) },
                        maxLines = 3
                    )
                    OutlinedTextField(
                        value = editServices,
                        onValueChange = { editServices = it },
                        label = { Text(strings.servicesOfferedLabel) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val safeCity = editCity.ifBlank { MionsGeography.towns.first().name }
                    onUpdateProfile(editName, safeCity, editHood.ifBlank { "Centre-Ville" }, editBio, editServices)
                    showEditDialog = false
                }) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(strings.cancelBtn) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteAccountConfirmTitle) },
            text = { Text(strings.deleteAccountConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountGdpr()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(strings.deleteBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancelBtn) }
            }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
