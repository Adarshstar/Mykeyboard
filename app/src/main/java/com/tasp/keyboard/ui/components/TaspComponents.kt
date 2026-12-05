package com.tasp.keyboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.ui.design.TaspTokens

@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TaspTokens.Background)
            .padding(horizontal = TaspTokens.ScreenPad)
    ) {
        Spacer(Modifier.height(TaspTokens.ScreenPadTop))
        if (onBack != null) {
            Text(
                "Back",
                color = TaspTokens.Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onBack)
                    .padding(vertical = 8.dp)
            )
        }
        Text(
            title,
            color = TaspTokens.Label,
            fontSize = TaspTokens.TitleSize,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.3).sp
        )
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = TaspTokens.Secondary, fontSize = TaspTokens.CaptionSize)
        }
        Spacer(Modifier.height(TaspTokens.SectionGap))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(TaspTokens.DenseGap),
            content = content
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun LatticeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(TaspTokens.Radius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TaspTokens.Surface)
            .border(1.dp, TaspTokens.Hairline, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = TaspTokens.Secondary,
        fontSize = TaspTokens.SectionSize,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(TaspTokens.ControlRadius)
    Box(
        modifier
            .fillMaxWidth()
            .height(TaspTokens.MinTouch)
            .clip(shape)
            .background(TaspTokens.Accent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = TaspTokens.OnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(TaspTokens.ControlRadius)
    Box(
        modifier
            .fillMaxWidth()
            .height(TaspTokens.MinTouch)
            .clip(shape)
            .background(TaspTokens.Surface)
            .border(1.dp, TaspTokens.Hairline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = TaspTokens.Label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatusChip(text: String, ok: Boolean) {
    val bg = if (ok) TaspTokens.SuccessBg else TaspTokens.Plate
    val fg = if (ok) TaspTokens.Success else TaspTokens.Secondary
    Text(
        text,
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TaspTokens.Label, fontSize = 15.sp)
            if (subtitle != null) {
                Text(subtitle, color = TaspTokens.Secondary, fontSize = 12.sp)
            }
        }
        if (checked != null && onCheckedChange != null) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TaspTokens.OnAccent,
                    checkedTrackColor = TaspTokens.Accent,
                    uncheckedThumbColor = TaspTokens.Surface,
                    uncheckedTrackColor = TaspTokens.Plate
                )
            )
        }
    }
}

@Composable
fun NavCard(title: String, subtitle: String, onClick: () -> Unit) {
    LatticeCard(onClick = onClick) {
        Text(title, color = TaspTokens.Label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = TaspTokens.Secondary, fontSize = 13.sp)
    }
}

@Composable
fun Card(content: @Composable ColumnScope.() -> Unit) = LatticeCard(content = content)

@Composable
fun Section(title: String) {
    SectionLabel(title)
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        SectionLabel(title)
        LatticeCard(content = content)
    }
}

@Composable
fun NavRow(title: String, subtitle: String = "", onClick: () -> Unit) {
    NavCard(title, subtitle.ifBlank { "Open" }, onClick)
}

@Composable
fun LogoMark(size: Int = 48) {
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TaspTokens.Accent),
        contentAlignment = Alignment.Center
    ) {
        Text("T", color = TaspTokens.OnAccent, fontSize = (size / 2.2).sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    SettingsRow(title, subtitle, checked, onCheckedChange)
}
