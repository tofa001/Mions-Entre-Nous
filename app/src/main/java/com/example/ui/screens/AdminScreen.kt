package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.CategoryConfig
import com.example.core.model.FeedPost
import com.example.core.model.ModerationReport
import com.example.core.model.PublicProfile
import com.example.ui.components.PillBadge

@Composable
fun AdminScreen(
    isAdmin: Boolean,
    reports: List<ModerationReport>,
    posts: List<FeedPost>,
    servicesCount: Int,
    profiles: List<PublicProfile>,
    categories: List<CategoryConfig>,
    onUpdateReport: (String, String) -> Unit,
    onModeratePost: (String, String) -> Unit,
    onToggleVerified: (String, Boolean) -> Unit,
    onToggleSuspended: (String, Boolean) -> Unit,
    onAddCategory: (String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.closeBtn)
                }
                Text(strings.adminTitle, style = MaterialTheme.typography.titleLarge)
            }
        }

        if (!isAdmin) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(strings.adminAccessDenied, style = MaterialTheme.typography.titleMedium)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stats strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatCard("${reports.count { it.status == "OPEN" }}", strings.adminStatsOpenReports, Modifier.weight(1f))
                    AdminStatCard("${posts.size}", strings.adminStatsPosts, Modifier.weight(1f))
                    AdminStatCard("$servicesCount", strings.adminStatsServices, Modifier.weight(1f))
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(strings.adminReportsTab, strings.adminPostsTab, strings.adminCategoriesTab, strings.adminUsersTab)
                        .forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(idx, 4)
                            ) { Text(label, maxLines = 1) }
                        }
                }
            }

            when (selectedTab) {
                0 -> {
                    items(reports, key = { it.id }) { report ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    PillBadge(text = report.targetType)
                                    PillBadge(
                                        text = report.status,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                }
                                Text(report.reason, style = MaterialTheme.typography.titleSmall)
                                if (report.details.isNotBlank()) {
                                    Text(report.details, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onUpdateReport(report.id, "RESOLVED") }) {
                                        Text(strings.adminResolveBtn)
                                    }
                                    OutlinedButton(onClick = { onUpdateReport(report.id, "DISMISSED") }) {
                                        Text(strings.adminDismissBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items(posts.filter { !it.id.startsWith("demo_") }, key = { it.id }) { post ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                                Text(post.content, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    PillBadge(text = post.status)
                                    OutlinedButton(onClick = {
                                        val next = if (post.status == "ACTIVE") "REMOVED" else "ACTIVE"
                                        onModeratePost(post.id, next)
                                    }) {
                                        Text(if (post.status == "ACTIVE") strings.adminRemoveBtn else strings.adminRestoreBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        var slug by remember { mutableStateOf("") }
                        var fr by remember { mutableStateOf("") }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = fr, onValueChange = { fr = it }, label = { Text("Nom (Français)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (slug.isNotBlank() && fr.isNotBlank()) {
                                            onAddCategory(slug, fr, fr, fr)
                                            slug = ""; fr = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(strings.adminAddCategoryBtn) }
                            }
                        }
                    }
                    items(categories, key = { it.id }) { cat ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.labelFr, style = MaterialTheme.typography.titleSmall)
                                Text(cat.slug, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                3 -> {
                    items(profiles.filter { !it.userId.startsWith("demo_") }, key = { it.userId }) { user ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("${user.city} · ${user.neighborhood}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onToggleVerified(user.userId, user.verified) }) {
                                        Text(if (user.verified) "Retirer badge" else strings.adminVerifyBtn)
                                    }
                                    OutlinedButton(onClick = { onToggleSuspended(user.userId, true) }) {
                                        Text(strings.adminSuspendBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AdminStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
