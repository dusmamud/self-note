package com.example.core.design

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.unit.IntOffset

object Motion {
    // Elegant springs
    val PremiumSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val ElegantSpringOffset = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    // Standard Enter/Exit Transitions for Screens
    val EnterTransitionSpec: EnterTransition = fadeIn(
        animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing)
    ) + slideInHorizontally(
        animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing),
        initialOffsetX = { it / 10 }
    )

    val ExitTransitionSpec: ExitTransition = fadeOut(
        animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
    ) + slideOutHorizontally(
        animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing),
        targetOffsetX = { -it / 10 }
    )

    val PopEnterTransitionSpec: EnterTransition = fadeIn(
        animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing)
    ) + slideInHorizontally(
        animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing),
        initialOffsetX = { -it / 10 }
    )

    val PopExitTransitionSpec: ExitTransition = fadeOut(
        animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
    ) + slideOutHorizontally(
        animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing),
        targetOffsetX = { it / 10 }
    )
}
