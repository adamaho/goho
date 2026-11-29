package com.adamaho.goho.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.adamaho.goho.theme.GohoSpacing
import com.adamaho.goho.theme.GohoTheme

/** Plain section heading at the top of every section root. */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = GohoSpacing.headerHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            title,
            style = GohoTheme.type.screenTitle,
            color = GohoTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
    }
}
