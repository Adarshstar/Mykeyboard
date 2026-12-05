package com.tasp.keyboard.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.ui.components.LogoMark
import com.tasp.keyboard.ui.design.TaspTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TaspSplashScreen(onFinished: () -> Unit) {
    val fade = remember { Animatable(0f) }
    val scale = remember { Animatable(0.94f) }
    LaunchedEffect(Unit) {
        launch { fade.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
        launch { scale.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        delay(900)
        fade.animateTo(0f, tween(220))
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().background(TaspTokens.Background).graphicsLayer { alpha = fade.value },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        ) {
            LogoMark(64)
            Spacer(Modifier.height(16.dp))
            Text("TASP", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = TaspTokens.Label)
            Text("Keyboard", fontSize = 14.sp, color = TaspTokens.Secondary)
        }
    }
}
