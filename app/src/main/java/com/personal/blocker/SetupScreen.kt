package com.personal.blocker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(serviceOn: Boolean, onBack: () -> Unit, onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) { IcBack(C.tx) }
            Spacer(Modifier.width(4.dp))
            Text("Set up Blocker", color = C.tx, fontFamily = F.sans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AddressBarPeek()
            Text(
                "Turn on Blocker in Accessibility", color = C.tx, fontFamily = F.wide, fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp, lineHeight = 30.sp, modifier = Modifier.semantics { heading() },
            )
            Text(
                "Blocker reads the address bar in Chrome to find the sites on your list. It does not save or send the pages you open.",
                color = C.tx2, fontFamily = F.sans, fontSize = 16.sp, lineHeight = 24.sp,
            )
            Steps(done = serviceOn)
            StatusChip(serviceOn)
        }

        HorizontalDivider(color = C.line)
        Box(Modifier.fillMaxWidth().background(C.surf).padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(16.dp)).background(C.v)
                    .clickable(role = Role.Button, onClick = if (serviceOn) onBack else onOpenSettings),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (serviceOn) "Done" else "Open accessibility settings", color = C.ink, fontFamily = F.sans, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (!serviceOn) { Spacer(Modifier.width(8.dp)); IcOut(C.ink) }
            }
        }
    }
}

@Composable
private fun AddressBarPeek() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.card)
            .border(1.dp, C.line, RoundedCornerShape(20.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(20.dp)).background(C.well).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IcLock(C.mut)
            Spacer(Modifier.width(8.dp))
            Text(
                "reddit.com", color = C.ink, fontFamily = F.mono, fontSize = 14.sp,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(C.v).padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Text("/r/all", color = C.mut, fontFamily = F.mono, fontSize = 14.sp)
        }
        repeat(2) { i ->
            Box(Modifier.fillMaxWidth(if (i == 0) 1f else 0.72f).height(7.dp).clip(CircleShape).background(C.tile))
        }
    }
}

@Composable
private fun Steps(done: Boolean) {
    val steps = listOf(
        buildAnnotatedString { append("Tap "); b("Open accessibility settings"); append(".") },
        buildAnnotatedString { append("Tap "); b("Installed apps"); append(" (on some phones, "); b("Downloaded apps"); append(").") },
        buildAnnotatedString { append("Tap "); b("Blocker"); append(", turn it on, and tap "); b("Allow"); append(".") },
        buildAnnotatedString { append("Come back to this app.") },
    )
    Column {
        steps.forEachIndexed { i, text ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
                Box(Modifier.width(28.dp).fillMaxHeight()) {
                    if (i < steps.lastIndex) Box(Modifier.align(Alignment.TopCenter).padding(top = 30.dp, bottom = 2.dp).width(2.dp).fillMaxHeight().background(C.line2))
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(if (done) C.okBg else C.card)
                            .border(1.5.dp, if (done) C.okLine else C.edge, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) IcCheck(C.okInk, 14.dp)
                        else Text("${i + 1}", color = C.tx, fontFamily = F.sans, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(text, color = C.tx2, fontFamily = F.sans, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 3.dp, bottom = 14.dp))
            }
        }
    }
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.b(s: String) =
    withStyle(SpanStyle(color = C.tx, fontWeight = FontWeight.SemiBold)) { append(s) }

@Composable
private fun StatusChip(on: Boolean) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .then(
                if (on) Modifier.background(C.okBg).border(1.5.dp, C.okLine, shape)
                else Modifier.drawBehind {
                    drawRoundRect(
                        C.edge, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                        topLeft = Offset.Zero,
                    )
                }
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (on) IcCheck(C.okInk) else IcMinusCircle(C.tx)
        Spacer(Modifier.width(10.dp))
        Text(
            if (on) "Blocker service is on. You can go back." else "Blocker service is off",
            color = if (on) C.okInk else C.tx, fontFamily = F.sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
        )
    }
}
