package com.personal.blocker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.toggleable
import kotlinx.coroutines.delay

private data class Removed(val domain: String, val index: Int)

@Composable
fun MainScreen(serviceOn: Boolean, onOpenSetup: () -> Unit) {
    val sites by Store.sites.collectAsState()
    val enabled by Store.enabled.collectAsState()
    var draft by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var removed by remember { mutableStateOf<Removed?>(null) }
    val live = enabled && serviceOn
    val listState = rememberLazyListState()

    LaunchedEffect(removed) { if (removed != null) { delay(5000); removed = null } }

    fun add() {
        val d = Domains.normalize(draft)
        error = when {
            d == null -> "Enter a domain like example.com"
            !Store.add(d) -> "Already on the list"
            else -> { draft = ""; removed = null; null }
        }
    }

    Column(
        Modifier.fillMaxSize().background(C.bg).systemBarsPadding().imePadding()
    ) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mark(live, 50)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Blocker", color = C.tx, fontFamily = F.wide, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(10.dp).clip(CircleShape)
                            .then(if (live) Modifier.background(C.v) else Modifier.border(2.dp, C.edge, CircleShape))
                    )
                    Spacer(Modifier.width(7.dp))
                    val n = sites.size
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = C.tx, fontWeight = FontWeight.SemiBold)) {
                                append(if (!serviceOn) "Not blocking" else if (enabled) "Blocking is on" else "Blocking is off")
                            }
                            append(" · " + if (n == 1) "1 site" else "$n sites")
                        },
                        color = C.mut, fontFamily = F.sans, fontSize = 14.sp,
                    )
                }
            }
            SmallSwitch(checked = live, enabled = serviceOn) { Store.setEnabled(!enabled) }
        }
        HorizontalDivider(color = C.line)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                if (!serviceOn) ServiceWarning(onOpenSetup)
                val portBusy by LocalServer.portBusy.collectAsState()
                if (serviceOn && portBusy) PortWarning()
                Row(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Blocked sites", color = C.tx, fontFamily = F.sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("↳ Includes subdomains", color = C.mut, fontFamily = F.sans, fontSize = 13.sp)
                }
                if (sites.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 40.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("No blocked sites yet", color = C.tx, fontFamily = F.sans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Type a domain in the field below and tap Add.", color = C.mut, fontFamily = F.sans, fontSize = 15.sp)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(C.card)
                            .border(1.dp, C.line, RoundedCornerShape(20.dp)),
                    ) {
                        itemsIndexed(sites, key = { _, d -> d }) { i, d ->
                            if (i > 0) HorizontalDivider(color = C.line, modifier = Modifier.padding(start = 64.dp))
                            SiteRow(d, live) {
                                val idx = Store.remove(d)
                                if (idx >= 0) removed = Removed(d, idx)
                            }
                        }
                    }
                }
            }
            // Undo snackbar floats above the list.
            androidx.compose.animation.AnimatedVisibility(
                visible = removed != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            ) {
                val r = removed
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.tx)
                        .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontFamily = F.mono)) { append(r?.domain ?: "") }
                            append(" removed")
                        },
                        color = C.ink, fontFamily = F.sans, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { r?.let { Store.add(it.domain, it.index) }; removed = null }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Undo", color = C.ink, fontFamily = F.sans, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                }
            }
        }

        // Composer
        Column(
            Modifier.fillMaxWidth().background(C.surf)
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)
        ) {
            val err = error
            if (err != null) {
                Row(Modifier.padding(start = 6.dp, bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Assertive }, verticalAlignment = Alignment.CenterVertically) {
                    IcWarn(C.vSoft, 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(err, color = C.vSoft, fontFamily = F.sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
            Row(
                Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(18.dp)).background(C.well)
                    .border(1.5.dp, if (error != null) C.vSoft else C.edge, RoundedCornerShape(18.dp))
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IcGlobe(C.mut)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) Text("example.com", color = Color(0xFF8F938C), fontFamily = F.mono, fontSize = 16.sp)
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it; error = null },
                        singleLine = true,
                        textStyle = TextStyle(color = C.tx, fontFamily = F.mono, fontSize = 16.sp),
                        cursorBrush = SolidColor(C.v),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { add() }),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Site to block" },
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.height(48.dp).clip(RoundedCornerShape(13.dp)).background(C.v)
                        .clickable(role = Role.Button, onClick = ::add).padding(start = 12.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IcPlus(C.ink)
                    Spacer(Modifier.width(6.dp))
                    Text("Add", color = C.ink, fontFamily = F.sans, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

/** The app mark: a vermilion squircle with an ink bar. Grey when blocking is not live. */
@Composable
fun Mark(live: Boolean, sizeDp: Int) {
    Box(
        Modifier.size(sizeDp.dp).clip(RoundedCornerShape((sizeDp * 0.3f).dp))
            .background(if (live) C.v else C.tile)
            .then(if (live) Modifier else Modifier.border(1.5.dp, C.line2, RoundedCornerShape((sizeDp * 0.3f).dp))),
        contentAlignment = Alignment.Center,
    ) {
        val w by animateDpAsState(if (live) (sizeDp * 0.55f).dp else (sizeDp * 0.3f).dp, label = "bar")
        Box(Modifier.size(w, (sizeDp * 0.17f).dp).clip(CircleShape).background(if (live) C.ink else C.edge))
    }
}

/** Small, quiet switch: 40×24 track inside a 52×48 touch area. */
@Composable
private fun SmallSwitch(checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val x by animateDpAsState(if (checked) 16.dp else 0.dp, label = "thumb")
    Box(
        Modifier.size(52.dp, 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
            .semantics { contentDescription = if (enabled) "Blocking" else "Blocking (turn on the accessibility service first)" }
            .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp, 24.dp).clip(RoundedCornerShape(12.dp))
                .background(if (checked) C.tile else Color.Transparent)
                .border(1.5.dp, if (checked) C.mut else C.edge, RoundedCornerShape(12.dp))
                .padding(3.dp),
        ) {
            Box(Modifier.offset(x = x).size(15.dp).align(Alignment.CenterStart).offset(x = 0.dp)
                .clip(CircleShape).background(if (checked) C.tx else C.edge))
        }
    }
}

@Composable
private fun ServiceWarning(onOpenSetup: () -> Unit) {
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).background(C.vTint)
            .border(BorderStroke(1.5.dp, C.v.copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row {
            IcWarn(C.vSoft)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Accessibility service is off", color = C.tx, fontFamily = F.sans, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(2.dp))
                Text("Blocker can't see the sites you open until you turn it on in Android settings.", color = C.tx2, fontFamily = F.sans, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(13.dp)).background(C.tx)
                .clickable(role = Role.Button, onClick = onOpenSetup),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Open accessibility settings", color = C.ink, fontFamily = F.sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            IcOut(C.ink)
        }
    }
}

@Composable
private fun PortWarning() {
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).background(C.vTint)
            .border(BorderStroke(1.5.dp, C.v.copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        IcWarn(C.vSoft)
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Port 8080 is in use", color = C.tx, fontFamily = F.sans, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(2.dp))
            Text("Another app is using port 8080, so the block page can't open. Blocker tries again by itself. Close the other app if this stays.", color = C.tx2, fontFamily = F.sans, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun SiteRow(domain: String, live: Boolean, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(C.tile),
                contentAlignment = Alignment.Center,
            ) {
                Text(domain.take(1).uppercase(), color = C.tx, fontFamily = F.wide, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            if (live) Box(
                Modifier.align(Alignment.BottomEnd).size(15.dp).clip(CircleShape).background(C.card).padding(2.dp)
                    .clip(CircleShape).background(C.v),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(7.dp, 2.dp).background(C.ink)) }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            domain, color = if (live) C.tx else C.tx2, fontFamily = F.mono, fontSize = 16.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onRemove)
                .semantics { contentDescription = "Remove $domain" },
            contentAlignment = Alignment.Center,
        ) { IcClose(C.mut) }
    }
}
