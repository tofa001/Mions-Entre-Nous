package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.LocalMediaHelper
import com.example.core.model.CommunityItemType
import com.example.core.model.MionsGeography
import com.example.core.model.PostCategory
import com.example.ui.components.MionsMediaBlock
import kotlinx.coroutines.launch

@Composable
fun PublishScreen(
    defaultCity: String,
    defaultNeighborhood: String,
    isBusy: Boolean,
    onPublishPost: (
        category: String,
        content: String,
        city: String,
        neighborhood: String,
        mediaType: String,
        mediaRef: String?,
        lat: Double,
        lng: Double
    ) -> Unit,
    onPublishService: (
        listingType: String,
        title: String,
        description: String,
        category: String,
        city: String,
        neighborhood: String,
        availability: String,
        priceEur: Double,
        free: Boolean,
        exchangeAllowed: Boolean,
        mediaRef: String?,
        lat: Double,
        lng: Double
    ) -> Unit,
    onPublishCommunity: (
        itemType: String,
        title: String,
        description: String,
        city: String,
        neighborhood: String,
        dateLabel: String?,
        mediaRef: String?
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(0) } // 0 = Post, 1 = Service, 2 = Community

    var selectedCity by remember { mutableStateOf(defaultCity.ifBlank { "Mions" }) }
    var selectedNeighborhood by remember { mutableStateOf(defaultNeighborhood.ifBlank { "Centre-Ville" }) }
    var selectedCategory by remember { mutableStateOf(PostCategory.ENTRAIDE) }
    var selectedMediaRef by remember { mutableStateOf<String?>(null) }
    var selectedMediaIsVideo by remember { mutableStateOf(false) }
    var isSavingMedia by remember { mutableStateOf(false) }

    // Post state
    var postContent by remember { mutableStateOf("") }

    // Service state
    var listingType by remember { mutableStateOf("OFFER_HELP") }
    var serviceTitle by remember { mutableStateOf("") }
    var serviceDesc by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("0") }
    var freeService by remember { mutableStateOf(true) }
    var exchangeAllowed by remember { mutableStateOf(true) }

    // Community state
    var commType by remember { mutableStateOf(CommunityItemType.EVENT) }
    var commTitle by remember { mutableStateOf("") }
    var commDesc by remember { mutableStateOf("") }
    var commDate by remember { mutableStateOf("") }

    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingMedia = true
            scope.launch {
                val persisted = LocalMediaHelper.persistPickedMedia(context, uri, isVideo = false, prefix = "pub")
                selectedMediaRef = persisted
                selectedMediaIsVideo = false
                isSavingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingMedia = true
            scope.launch {
                val persisted = LocalMediaHelper.persistPickedMedia(context, uri, isVideo = true, prefix = "vid")
                selectedMediaRef = persisted
                selectedMediaIsVideo = true
                isSavingMedia = false
            }
        }
    }

    val townObj = MionsGeography.towns.firstOrNull { it.name == selectedCity } ?: MionsGeography.towns.first()
    val neighborhoods = MionsGeography.neighborhoodsByTown[selectedCity].orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = strings.publishTitle, style = MaterialTheme.typography.headlineMedium)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(strings.publishModePost, strings.publishModeService, strings.publishModeCommunity)
                    .forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = mode == idx,
                            onClick = {
                                mode = idx
                                validationError = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3),
                            modifier = Modifier.testTag("publish_mode_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
            }

            when (mode) {
                0 -> {
                    Text(strings.categoryLabel, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PostCategory.entries.filter { it != PostCategory.ALL }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(strings.categoryLabel(cat)) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = postContent,
                        onValueChange = { postContent = it; validationError = null },
                        placeholder = { Text(strings.postContentHint) },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_content_input")
                    )
                }

                1 -> {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = listingType == "NEED_HELP",
                            onClick = { listingType = "NEED_HELP" },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) { Text(strings.tabNeedHelp, maxLines = 1) }
                        SegmentedButton(
                            selected = listingType == "OFFER_HELP",
                            onClick = { listingType = "OFFER_HELP" },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) { Text(strings.tabOfferHelp, maxLines = 1) }
                    }

                    OutlinedTextField(
                        value = serviceTitle,
                        onValueChange = { serviceTitle = it; validationError = null },
                        label = { Text(strings.serviceTitleHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_title_input")
                    )

                    OutlinedTextField(
                        value = serviceDesc,
                        onValueChange = { serviceDesc = it; validationError = null },
                        label = { Text(strings.serviceDescHint) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(strings.categoryLabel, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PostCategory.entries.filter { it != PostCategory.ALL }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(strings.categoryLabel(cat)) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = availability,
                        onValueChange = { availability = it; validationError = null },
                        label = { Text(strings.availabilityHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.freeServiceToggle, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = freeService, onCheckedChange = { freeService = it })
                    }

                    if (!freeService) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(strings.priceHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.exchangeToggle, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = exchangeAllowed, onCheckedChange = { exchangeAllowed = it })
                    }
                }

                2 -> {
                    Text(strings.communityTypeLabel, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CommunityItemType.entries) { type ->
                            FilterChip(
                                selected = commType == type,
                                onClick = { commType = type },
                                label = { Text(strings.communityTypeLabel(type)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = commTitle,
                        onValueChange = { commTitle = it; validationError = null },
                        label = { Text(strings.serviceTitleHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commDesc,
                        onValueChange = { commDesc = it; validationError = null },
                        label = { Text(strings.serviceDescHint) },
                        minLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commDate,
                        onValueChange = { commDate = it },
                        label = { Text(strings.dateLabelHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Location (never exact street address)
            Text(strings.cityLabel, style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MionsGeography.towns) { town ->
                    FilterChip(
                        selected = selectedCity == town.name,
                        onClick = {
                            selectedCity = town.name
                            selectedNeighborhood = MionsGeography.neighborhoodsByTown[town.name]?.firstOrNull() ?: town.name
                        },
                        label = { Text(town.name) }
                    )
                }
            }

            if (neighborhoods.isNotEmpty()) {
                Text(strings.neighborhoodLabel, style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(neighborhoods) { hood ->
                        FilterChip(
                            selected = selectedNeighborhood == hood,
                            onClick = { selectedNeighborhood = hood },
                            label = { Text(hood) }
                        )
                    }
                }
            }

            // Zero-permission Android Photo & Video Picker
            if (!selectedMediaRef.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MionsMediaBlock(
                        mediaRef = selectedMediaRef!!,
                        mediaType = if (selectedMediaIsVideo) "VIDEO" else "IMAGE",
                        contentDescription = if (selectedMediaIsVideo) "Vidéo sélectionnée" else "Photo sélectionnée",
                        subtitle = if (selectedMediaIsVideo) "Vidéo prête à être publiée" else selectedNeighborhood
                    )
                    OutlinedButton(
                        onClick = {
                            selectedMediaRef = null
                            selectedMediaIsVideo = false
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.removePhotoBtn)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isSavingMedia,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addPhotoBtn, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        enabled = !isSavingMedia,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_video_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addVideoBtn, maxLines = 1)
                    }
                }
                if (isSavingMedia) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text("Préparation du média…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val mediaRef = selectedMediaRef
                    when (mode) {
                        0 -> {
                            if (postContent.trim().length < 3) {
                                validationError = strings.validationShortContent
                            } else {
                                val mType = when {
                                    mediaRef != null && selectedMediaIsVideo -> "VIDEO"
                                    mediaRef != null -> "IMAGE"
                                    else -> "NONE"
                                }
                                onPublishPost(
                                    selectedCategory.slug,
                                    postContent,
                                    selectedCity,
                                    selectedNeighborhood,
                                    mType,
                                    mediaRef,
                                    townObj.approxLat,
                                    townObj.approxLng
                                )
                                postContent = ""
                                selectedMediaRef = null
                                selectedMediaIsVideo = false
                            }
                        }
                        1 -> {
                            when {
                                serviceTitle.trim().length < 3 -> validationError = strings.validationShortTitle
                                serviceDesc.trim().length < 5 -> validationError = strings.validationShortContent
                                availability.trim().isBlank() -> validationError = strings.validationAvailability
                                else -> {
                                    onPublishService(
                                        listingType,
                                        serviceTitle,
                                        serviceDesc,
                                        selectedCategory.slug,
                                        selectedCity,
                                        selectedNeighborhood,
                                        availability,
                                        priceText.toDoubleOrNull() ?: 0.0,
                                        freeService,
                                        exchangeAllowed,
                                        mediaRef,
                                        townObj.approxLat,
                                        townObj.approxLng
                                    )
                                    serviceTitle = ""
                                    serviceDesc = ""
                                    availability = ""
                                    selectedMediaRef = null
                                    selectedMediaIsVideo = false
                                }
                            }
                        }
                        2 -> {
                            when {
                                commTitle.trim().length < 3 -> validationError = strings.validationShortTitle
                                commDesc.trim().length < 5 -> validationError = strings.validationShortContent
                                else -> {
                                    onPublishCommunity(
                                        commType.raw,
                                        commTitle,
                                        commDesc,
                                        selectedCity,
                                        selectedNeighborhood,
                                        commDate.ifBlank { null },
                                        mediaRef
                                    )
                                    commTitle = ""
                                    commDesc = ""
                                    commDate = ""
                                    selectedMediaRef = null
                                    selectedMediaIsVideo = false
                                }
                            }
                        }
                    }
                },
                enabled = !isBusy && !isSavingMedia,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(Icons.Rounded.CheckCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.publishBtn, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
