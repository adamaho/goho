package com.adamaho.goho.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.adamaho.goho.R
import com.adamaho.goho.theme.GohoSpacing
import com.adamaho.goho.ui.components.StatusContent

/**
 * Home section body, where the app opens. For now a centred placeholder; it will hold the family
 * overview (spending over time, books read and recipes added). It loads nothing.
 */
@Composable
fun HomeOverview(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxSize().padding(bottom = GohoSpacing.listBottom + sectionBottomPadding()),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(
                    horizontal = GohoSpacing.screenMargin,
                    vertical = GohoSpacing.screenMargin,
                ),
            verticalArrangement = Arrangement.Center,
        ) {
            StatusContent(
                title = stringResource(R.string.home_empty_title),
                description = stringResource(R.string.home_empty_body),
            )
        }
    }
}
