package com.adamaho.goho.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.adamaho.goho.R
import com.adamaho.goho.theme.*

@Composable
internal fun PhotoControlButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    opacity: () -> Float = { 1f },
) {
    // The photo well stays dark in both app themes; use the same variant 2 dark finish.
    GohoTheme(darkTheme = true) {
        IconButton(
            contentDescription = stringResource(R.string.photo_close),
            onClick = onClick,
            modifier = modifier,
            opacity = opacity,
        ) {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = null,
                modifier = Modifier.size(GohoSpacing.photoCloseIcon),
            )
        }
    }
}
