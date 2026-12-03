package com.sos.studentonstudy.ui.dashboard

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sos.studentonstudy.data.local.HelperEntity
import com.sos.studentonstudy.data.local.skillList
import com.sos.studentonstudy.ui.EmptyState
import com.sos.studentonstudy.ui.LoadErrorBanner
import com.sos.studentonstudy.ui.PersonAvatar
import com.sos.studentonstudy.ui.SosCard
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosStar
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.request.RequestCard
import java.util.Locale

private val ScreenPadding = 32.dp

/** Home tab (Figma "Home page"): "Need Help Fast?" card, top helpers and the most-answered requests, live from Room. */
@Composable
fun DashboardScreen(
    onAddRequest: () -> Unit,
    onOpenRequest: (Long) -> Unit,
    onOpenHelper: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 28.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.loadFailed) {
            item { LoadErrorBanner(onRetry = viewModel::retry, modifier = Modifier.padding(horizontal = ScreenPadding)) }
        }
        item { NeedHelpCard(onAddRequest, Modifier.padding(horizontal = ScreenPadding)) }
        item { HomeSectionTitle("Top Helpers", Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 4.dp)) }
        item {
            when {
                state.loading -> LoadingBox()
                state.topHelpers.isEmpty() -> Text(
                    "No helpers yet",
                    color = SosMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
                else -> LazyRow(
                    contentPadding = PaddingValues(horizontal = ScreenPadding),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.topHelpers, key = { it.id }) { helper ->
                        TopHelperCard(helper, onClick = { onOpenHelper(helper.id) })
                    }
                }
            }
        }
        item { HomeSectionTitle("Top Request", Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp)) }
        when {
            state.loading -> item { LoadingBox() }
            state.topRequests.isEmpty() -> item { EmptyState("No requests yet", "Requests from the community will show up here.") }
            else -> items(state.topRequests, key = { it.request.id }) { item ->
                RequestCard(item, onClick = { onOpenRequest(item.request.id) }, modifier = Modifier.padding(horizontal = ScreenPadding))
            }
        }
    }
}

@Composable
private fun NeedHelpCard(onAddRequest: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = SosPurple, shadowElevation = 6.dp, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp)) {
            Text("Need Help Fast?", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text("Ask anything and get answers from helpers quickly", color = Color.White, fontSize = 14.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onAddRequest),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.AddBox, contentDescription = null, tint = SosPurple, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                // Always dark purple on white, in both themes, like the Figma card.
                Text("Post a Request", color = SosPurple, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HomeSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, color = SosText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

@Composable
private fun LoadingBox() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SosPurple)
    }
}

/** Small helper card from the Figma "Top Helpers" row: avatar, name, rating and up to three skills. */
@Composable
private fun TopHelperCard(helper: HelperEntity, onClick: () -> Unit) {
    SosCard(modifier = Modifier.width(140.dp), onClick = onClick) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PersonAvatar(48.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                helper.name,
                color = SosText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = SosStar, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(String.format(Locale.US, "%.1f", helper.rating), color = SosMuted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
                helper.skillList().take(3).forEach { skill ->
                    Text(
                        skill,
                        color = Color.White,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .background(SosPurple, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
