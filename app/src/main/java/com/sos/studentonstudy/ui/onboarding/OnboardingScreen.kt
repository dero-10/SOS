package com.sos.studentonstudy.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sos.studentonstudy.ui.PageIndicator
import com.sos.studentonstudy.ui.SosButton
import com.sos.studentonstudy.ui.SosError
import com.sos.studentonstudy.ui.SosMuted
import com.sos.studentonstudy.ui.SosPurple
import com.sos.studentonstudy.ui.SosSuccessText
import com.sos.studentonstudy.ui.SosSurface
import com.sos.studentonstudy.ui.SosTeal
import com.sos.studentonstudy.ui.SosText
import com.sos.studentonstudy.ui.SosViewModelFactory
import com.sos.studentonstudy.ui.SosWordmark
import com.sos.studentonstudy.ui.TagChip
import com.sos.studentonstudy.ui.Text
import com.sos.studentonstudy.ui.setup.SetupLavender

/** Orange of the "N" avatar in the Figma illustration. */
private val NadiaOrange = Color(0xFFF59E0B)

/** Figma 02: one intro page with an illustration of a request being answered. */
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(factory = SosViewModelFactory)
) {
    fun leave(next: () -> Unit) {
        viewModel.markSeen()
        next()
    }

    Column(modifier = Modifier.fillMaxSize().background(SosSurface)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(40.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SosWordmark(fontSize = 22.sp, modifier = Modifier.weight(1f))
                Text(
                    "Skip",
                    color = SosMuted,
                    fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { leave(onLogin) }.padding(6.dp)
                )
            }
            Spacer(Modifier.height(28.dp))
            Illustration()
            Spacer(Modifier.height(32.dp))
            Text("Stuck? Get help in minutes.", color = SosText, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
            Spacer(Modifier.height(14.dp))
            Text(
                "Post your question and get answers from verified students, mentors, and teachers. " +
                    "Know something? Help others and earn rewards.",
                color = SosMuted,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
            Spacer(Modifier.height(20.dp))
            PageIndicator(count = 3, current = 0)
            Spacer(Modifier.height(24.dp))
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SosButton("Get Started", { leave(onGetStarted) })
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Already have an account?", color = SosMuted, fontSize = 14.sp)
                Text(
                    "Log in",
                    color = SosPurple,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { leave(onLogin) }.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/** Rounded light card with two soft circles, a student's request, a mentor's answer and the reward pill. */
@Composable
private fun Illustration() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(SetupLavender, SosTeal)))
    ) {
        SoftCircle(120.dp, Modifier.align(Alignment.TopEnd).offset(x = 30.dp, y = (-24).dp))
        SoftCircle(110.dp, Modifier.align(Alignment.BottomStart).offset(x = (-36).dp, y = 30.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp)) {
            RequestMock(Modifier.fillMaxWidth(0.78f))
            Spacer(Modifier.height(26.dp))
            HelperBubble(Modifier.align(Alignment.End).fillMaxWidth(0.74f))
            Spacer(Modifier.height(8.dp))
            AcceptedPill(Modifier.align(Alignment.End))
        }
    }
}

@Composable
private fun SoftCircle(size: Dp, modifier: Modifier) {
    Box(modifier.size(size).background(SosPurple.copy(alpha = 0.08f), CircleShape))
}

@Composable
private fun RequestMock(modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = SosSurface, shadowElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LetterAvatar("N", NadiaOrange)
                Spacer(Modifier.width(8.dp))
                Text("Nadia", color = SosText, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(
                    "Urgent",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.background(SosError, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text("How do I make a UI Kit?", color = SosText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TagChip("Design", fontSize = 11)
                Text(
                    "IDR 15,000",
                    color = SosPurple,
                    fontSize = 11.sp,
                    modifier = Modifier.background(SetupLavender, CircleShape).padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HelperBubble(modifier: Modifier) {
    Column(
        modifier
            .background(SosPurple, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterAvatar("C", Color.White.copy(alpha = 0.3f))
            Spacer(Modifier.width(8.dp))
            Text("Chris · Mentor", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Start with colors & type as variables, then build components with variants.",
            color = Color.White,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun AcceptedPill(modifier: Modifier) {
    Row(
        modifier = modifier
            .background(SosSurface, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).background(SosSuccessText, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text("Answer accepted · +IDR 15,000", color = SosSuccessText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LetterAvatar(letter: String, color: Color) {
    Box(Modifier.size(22.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(letter, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
