package com.sepehrirl.phonexray.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier

/**
 * Shared, appearance-neutral motion used by expandable and content-changing surfaces.
 * Keeps layout and colors unchanged while smoothing size changes across the app.
 */
fun Modifier.phoneXrayMotion(): Modifier = animateContentSize(
    animationSpec = spring(
        stiffness = Spring.StiffnessMediumLow,
        dampingRatio = Spring.DampingRatioNoBouncy
    )
)
