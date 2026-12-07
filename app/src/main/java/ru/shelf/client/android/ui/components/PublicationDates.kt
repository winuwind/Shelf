package ru.shelf.client.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.text.DateFormat
import java.util.Date

@Composable
internal fun publicationDateLabel(timestamp: Long?, legacyLabel: String): String =
    remember(timestamp, legacyLabel) {
        timestamp?.let { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)) }
            ?: legacyLabel
    }
