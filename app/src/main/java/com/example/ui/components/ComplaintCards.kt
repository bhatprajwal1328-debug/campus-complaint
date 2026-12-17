package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.repository.ComplaintStackGroup
import com.example.ui.theme.Indigo100
import com.example.ui.theme.IndigoDarkText
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue100
import com.example.ui.theme.RoyalBlue50
import com.example.ui.theme.RoyalBlue700
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SlateTextSecondary
import kotlin.math.roundToInt

/**
 * Displays a primary complaint card with duplicated complaints visually stacked onto it
 * rather than rendered as separate cluttered list rows.
 */
@Composable
fun StackedPublicComplaintCard(
    group: ComplaintStackGroup,
    onUpvoteClick: (String, Boolean) -> Unit,
    onViewTimeline: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val primary = group.primary
    val stacked = group.stackedDuplicates
    var stackExpanded by remember(primary.id) { mutableStateOf(false) }

    val category = ComplaintCategory.fromLabel(primary.category)
    val status = ComplaintStatus.fromDb(primary.status)
    val priority = ComplaintPriority.fromDb(primary.priority)

    Column(modifier = modifier.fillMaxWidth()) {
        // Main card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(
                width = if (stacked.isNotEmpty()) 1.5.dp else 1.dp,
                color = if (stacked.isNotEmpty()) RoyalBlue100 else SlateBorder
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (stacked.isNotEmpty()) 3.dp else 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("complaint_card_${primary.ticketCode}")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RoyalBlue50),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = category.label,
                                tint = RoyalBlue700,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = primary.ticketCode.ifBlank { "CAMPUS" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue700
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PriorityPill(priority = priority)
                        StatusPill(status = status)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = primary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Navy900,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = primary.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateTextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (!primary.imageUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AsyncImage(
                        model = primary.imageUrl,
                        contentDescription = "Complaint attachment photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (!primary.aiSummary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = SlateBackground,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiBadge(label = "AI Summary")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = primary.aiSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Location",
                            tint = SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = primary.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (primary.isMine && onViewTimeline != null) {
                            TextButton(
                                onClick = { onViewTimeline(primary.id) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timeline,
                                    contentDescription = "Track timeline",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Track")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (primary.hasUpvoted) RoyalBlue700 else SlateSurfaceVariant,
                            modifier = Modifier
                                .clickable { onUpvoteClick(primary.id, primary.hasUpvoted) }
                                .testTag("upvote_button_${primary.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ThumbUp,
                                    contentDescription = "Upvote complaint",
                                    tint = if (primary.hasUpvoted) PureWhite else Navy900,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${group.combinedUpvotes}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (primary.hasUpvoted) PureWhite else Navy900
                                )
                            }
                        }
                    }
                }

                // Stacked duplicates badge + expandable stack inside primary card
                if (stacked.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Indigo100.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { stackExpanded = !stackExpanded }
                            .testTag("expand_stack_${primary.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = "Stacked duplicates",
                                    tint = IndigoDarkText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "+${stacked.size} duplicate ${if (stacked.size == 1) "report" else "reports"} stacked here",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IndigoDarkText
                                )
                            }
                            Icon(
                                imageVector = if (stackExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (stackExpanded) "Collapse stack" else "Expand stack",
                                tint = IndigoDarkText
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = stackExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            stacked.forEach { dup ->
                                Surface(
                                    color = SlateBackground,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SlateBorder)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = dup.ticketCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = RoyalBlue700
                                            )
                                            dup.similarityScore?.let { score ->
                                                Text(
                                                    text = "${(score * 100).roundToInt()}% AI match",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = IndigoDarkText
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = dup.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Navy900
                                        )
                                        Text(
                                            text = dup.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Physical layered stack silhouette underneath primary card when duplicates are stacked
        if (stacked.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(RoyalBlue100.copy(alpha = 0.75f))
            )
            if (stacked.size > 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(SlateBorder)
                )
            }
        }
    }
}

@Composable
fun MyComplaintCard(
    complaint: ComplaintDto,
    onTrackClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val status = ComplaintStatus.fromDb(complaint.status)
    val category = ComplaintCategory.fromLabel(complaint.category)
    val priority = ComplaintPriority.fromDb(complaint.priority)
    val canEdit = status == ComplaintStatus.SUBMITTED || status == ComplaintStatus.UNDER_REVIEW

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onTrackClick() }
            .testTag("my_complaint_card_${complaint.ticketCode}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = complaint.ticketCode,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalBlue700
                    )
                    if (complaint.duplicateOfId != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Indigo100,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Stacked",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoDarkText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityPill(priority)
                    StatusPill(status)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = complaint.title,
                style = MaterialTheme.typography.titleMedium,
                color = Navy900
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${category.label} • ${complaint.location}",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SlateBorder)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onTrackClick,
                    modifier = Modifier.testTag("track_timeline_${complaint.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = "View tracking timeline",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Interactive Timeline")
                }

                if (canEdit && onEditClick != null) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("edit_complaint_${complaint.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit complaint",
                            tint = RoyalBlue700,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
