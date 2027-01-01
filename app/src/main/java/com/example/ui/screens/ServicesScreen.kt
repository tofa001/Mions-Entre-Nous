package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.MionsGeography
import com.example.core.model.PostCategory
import com.example.core.model.ServiceListing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MionsInteractiveMap
import com.example.ui.components.MionsMediaBlock
import com.example.ui.components.NeighborAvatar
import com.example.ui.components.PillBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    currentUserId: String,
    services: List<ServiceListing>,
    authorPhotos: Map<String, String> = emptyMap(),
    onContactAuthor: (ServiceListing) -> Unit,
    onMarkCompleted: (ServiceListing) -> Unit,
    onLeaveReview: (ServiceListing) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("NEED_HELP") }
    var showMap by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    var selectedCategory by remember { mutableStateOf(PostCategory.ALL) }
    var selectedTown by remember { mutableStateOf("ALL") }
    var maxDistanceKm by remember { mutableIntStateOf(10) }
    var freeOnly by remember { mutableStateOf(false) }
    var exchangeOnly by remember { mutableStateOf(false) }
    var selectedMapServiceId by remember { mutableStateOf<String?>(null) }

    val filteredServices = remember(
        services, searchQuery, selectedType, selectedCategory, selectedTown, maxDistanceKm, freeOnly, exchangeOnly
    ) {
        services.filter { srv ->
            val typeMatch = srv.listingType == selectedType
            val queryMatch = searchQuery.isBlank() ||
                srv.title.contains(searchQuery, ignoreCase = true) ||
                srv.description.contains(searchQuery, ignoreCase = true) ||
                srv.neighborhood.contains(searchQuery, ignoreCase = true)
            val catMatch = selectedCategory == PostCategory.ALL || PostCategory.fromSlug(srv.category) == selectedCategory
            val townMatch = selectedTown == "ALL" || srv.city.equals(selectedTown, ignoreCase = true)
            val distKm = MionsGeography.distanceKmBetween(45.6644, 4.9539, srv.approxLat, srv.approxLng)
            val distMatch = distKm <= maxDistanceKm.toDouble()
            val freeMatch = !freeOnly || srv.free
            val exchangeMatch = !exchangeOnly || srv.exchangeAllowed
            typeMatch && queryMatch && catMatch && townMatch && distMatch && freeMatch && exchangeMatch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.servicesTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { showMap = !showMap },
                            modifier = Modifier.testTag("toggle_map_button")
                        ) {
                            Icon(
                                imageVector = if (showMap) Icons.Rounded.ViewAgenda else Icons.Rounded.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (showMap) strings.listViewLabel else strings.mapViewLabel)
                        }
                        TextButton(
                            onClick = { showFilterSheet = true },
                            modifier = Modifier.testTag("open_filters_button")
                        ) {
                            Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.filtersBtn)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchServicesHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("services_search_input")
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedType == "NEED_HELP",
                        onClick = { selectedType = "NEED_HELP" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tab_need_help")
                    ) {
                        Text(strings.tabNeedHelp, maxLines = 1)
                    }
                    SegmentedButton(
                        selected = selectedType == "OFFER_HELP",
                        onClick = { selectedType = "OFFER_HELP" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("tab_offer_help")
                    ) {
                        Text(strings.tabOfferHelp, maxLines = 1)
                    }
                }
            }

            if (showMap) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MionsInteractiveMap(
                            services = filteredServices,
                            maxDistanceKm = maxDistanceKm,
                            selectedServiceId = selectedMapServiceId,
                            onSelectService = { selectedMapServiceId = it.id }
                        )
                        Text(
                            text = strings.approxLocationPrivacyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Selected map preview pin highlight
            val displayedList = if (showMap && selectedMapServiceId != null) {
                filteredServices.sortedByDescending { it.id == selectedMapServiceId }
            } else {
                filteredServices
            }

            if (displayedList.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Handshake,
                        title = strings.emptyServicesTitle,
                        body = strings.emptyServicesBody
                    )
                }
            } else {
                items(displayedList, key = { it.id }) { srv ->
                    ServiceListingCard(
                        service = srv,
                        authorPhotoUrl = authorPhotos[srv.authorId].orEmpty(),
                        isOwn = srv.authorId == currentUserId,
                        highlighted = showMap && srv.id == selectedMapServiceId,
                        onContact = { onContactAuthor(srv) },
                        onComplete = { onMarkCompleted(srv) },
                        onReview = { onLeaveReview(srv) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(strings.filtersBtn, style = MaterialTheme.typography.titleLarge)

                Text("${strings.distanceFilterLabel} : $maxDistanceKm km", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = maxDistanceKm.toFloat(),
                    onValueChange = { maxDistanceKm = it.toInt() },
                    valueRange = 2f..15f,
                    steps = 12
                )

                Text(strings.townFilterLabel, style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTown == "ALL",
                            onClick = { selectedTown = "ALL" },
                            label = { Text(strings.allTownsLabel) }
                        )
                    }
                    items(MionsGeography.towns) { town ->
                        FilterChip(
                            selected = selectedTown == town.name,
                            onClick = { selectedTown = town.name },
                            label = { Text(town.name) }
                        )
                    }
                }

                Text(strings.categoryLabel, style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PostCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(strings.categoryLabel(cat)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.freeOnlyLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = freeOnly, onCheckedChange = { freeOnly = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.exchangeOnlyLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = exchangeOnly, onCheckedChange = { exchangeOnly = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedCategory = PostCategory.ALL
                            selectedTown = "ALL"
                            maxDistanceKm = 10
                            freeOnly = false
                            exchangeOnly = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.resetFiltersBtn)
                    }
                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.applyFiltersBtn)
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceListingCard(
    service: ServiceListing,
    authorPhotoUrl: String,
    isOwn: Boolean,
    highlighted: Boolean,
    onContact: () -> Unit,
    onComplete: () -> Unit,
    onReview: () -> Unit
) {
    val strings = LocalAppStrings.current
    val cat = PostCategory.fromSlug(service.category)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (highlighted) 3.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (service.mediaRef.isNotBlank()) {
                MionsMediaBlock(
                    mediaRef = service.mediaRef,
                    contentDescription = service.title,
                    subtitle = "${service.city} · ${service.neighborhood}"
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillBadge(text = strings.categoryLabel(cat))
                if (service.free) {
                    PillBadge(
                        text = strings.freeBadge,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    PillBadge(
                        text = service.priceLabel,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (service.exchangeAllowed) {
                    PillBadge(
                        text = strings.exchangeBadge,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        icon = Icons.Rounded.SwapHoriz
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = service.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = service.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${service.city} · ${service.neighborhood}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(service.availability, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    NeighborAvatar(
                        name = service.authorName,
                        size = 38.dp,
                        verified = service.authorVerified,
                        photoUrl = authorPhotoUrl
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(service.authorName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }

                if (service.status == "COMPLETED") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PillBadge(text = strings.completedBadge, icon = Icons.Rounded.CheckCircle)
                        if (!isOwn) {
                            OutlinedButton(onClick = onReview) {
                                Icon(Icons.Rounded.Star, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.leaveReviewBtn)
                            }
                        }
                    }
                } else if (isOwn) {
                    OutlinedButton(onClick = onComplete) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.markCompletedBtn)
                    }
                } else {
                    Button(
                        onClick = onContact,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("contact_service_${service.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Message, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.contactBtn)
                    }
                }
            }
        }
    }
}
