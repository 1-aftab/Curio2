package com.aftab.curioalarm.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Settings section. Appearance now; a natural home for future preferences. */
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onShowTour: () -> Unit,
    onReviewPermissions: () -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 24.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text(
                    "Settings",
                    color = Palette.Text,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Make it yours.",
                    color = Palette.Muted,
                    fontSize = 13.sp,
                    letterSpacing = 0.3.sp
                )
            }
        }

        item { SectionLabel("Appearance", Modifier.padding(top = 8.dp)) }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Palette.Surface,
                border = BorderStroke(1.dp, Palette.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        ThemeOptionRow(
                            mode = mode,
                            selected = mode == themeMode,
                            onSelect = { onThemeChange(mode) }
                        )
                    }
                }
            }
        }

        item {
            Text(
                "System follows your device's light/dark setting. The choice applies everywhere, including the ringing screen.",
                color = Palette.Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        item { SectionLabel("Setup", Modifier.padding(top = 8.dp)) }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Palette.Surface,
                border = BorderStroke(1.dp, Palette.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    TextButton(onClick = onReviewPermissions, modifier = Modifier.fillMaxWidth()) {
                        Text("Review permissions", color = Palette.Text, modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(onClick = onShowTour, modifier = Modifier.fillMaxWidth()) {
                        Text("Show the tour", color = Palette.Text, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        item { SectionLabel("About", Modifier.padding(top = 8.dp)) }

        item { AboutCard() }
    }
}

@Composable
private fun ThemeOptionRow(mode: ThemeMode, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal radio indicator drawn with surfaces — no Material color surprises.
        Surface(
            shape = CircleShape,
            color = if (selected) Palette.Accent else Palette.Surface,
            border = BorderStroke(1.5.dp, if (selected) Palette.Accent else Palette.Outline2),
            modifier = Modifier.size(22.dp)
        ) {
            if (selected) {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Palette.OnAccent,
                        modifier = Modifier.size(8.dp)
                    ) {}
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(mode.title, color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(mode.subtitle, color = Palette.Muted, fontSize = 12.sp)
        }
    }
}

private enum class AboutTab(val label: String, val body: String) {
    PRODUCT(
        "Product",
        "Curio Alarm is an Android clock. An alarm continues until a short challenge is solved. The power button, Home, and a dismissed notification turn the screen off at most. The alarm comes back.\n\nThe interface is black and white. Appearance can follow the phone, or stay light or dark."
    ),
    BEHAVIOR(
        "Behavior",
        "A challenge is arithmetic, a memory sequence, or a phrase. Each can be Easy, Medium, or Hard. Problems are generated, and recent ones are not repeated.\n\nSnooze is limited. Kiosk mode does not snooze. A timer stops with one tap. An alarm does not. Quick alarms from the home screen follow the same rules.\n\nA running timer or stopwatch stays in the notification shade after you leave. An alarm posts a reminder at 2 hours, 1 hour, 30 minutes, 15 minutes, and 5 minutes.\n\nThe home screen counts the same way as the notification.\n\nIf something is wrong, mention version 1.7."
    ),
    PRIVACY(
        "Privacy",
        "Notifications, exact alarms, and full-screen alerts are used to ring alarms and to show a running timer, stopwatch, or an upcoming alarm. Unrestricted battery use is optional, and recommended on some phones.\n\nThere is no account, no advertising, and no tracking."
    )
}

@Composable
private fun AboutCard() {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(AboutTab.PRODUCT) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Palette.Surface,
        border = BorderStroke(1.dp, Palette.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "Curio Alarm",
                color = Palette.Text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp
            )
            Text(
                "Version 1.7",
                color = Palette.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AboutTab.entries.forEach { item ->
                    val on = item == tab
                    Surface(
                        shape = CircleShape,
                        color = if (on) Palette.Accent else Palette.SurfaceHigh,
                        border = BorderStroke(1.dp, if (on) Palette.Accent else Palette.Outline2),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { tab = item }
                    ) {
                        Text(
                            item.label,
                            color = if (on) Palette.OnAccent else Palette.Muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "about"
            ) { page ->
                Text(
                    page.body,
                    color = Palette.Text,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "Developed by Aftab",
                color = Palette.Muted,
                fontSize = 13.sp
            )
            if (OnboardingPrefs.hasConsent(ctx)) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "You agreed that these permissions are used to ring alarms and to show a running timer.",
                    color = Palette.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
