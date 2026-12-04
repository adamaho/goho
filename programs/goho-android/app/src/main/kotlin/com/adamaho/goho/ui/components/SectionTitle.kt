package com.adamaho.goho.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.adamaho.goho.theme.GohoSpacing
import com.adamaho.goho.theme.GohoTheme
import java.text.NumberFormat

/**
 * Plain section heading at the top of every section root. When [count] is provided, it follows the
 * title on the same baseline in `textSecondary`, formatted for the current locale.
 */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, count: Int? = null) {
    val c = GohoTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val formattedCount =
        remember(count, locale) { count?.let(NumberFormat.getIntegerInstance(locale)::format) }
    val headingText =
        remember(title, formattedCount, c.textSecondary) {
            buildAnnotatedString {
                append(title)
                if (formattedCount != null) {
                    append(' ')
                    withStyle(SpanStyle(color = c.textSecondary)) { append(formattedCount) }
                }
            }
        }
    Box(
        modifier.heightIn(min = GohoSpacing.headerHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            headingText,
            style = GohoTheme.type.screenTitle,
            color = c.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
    }
}
