package com.lalampah.app.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class NotificationModel(
    val id: String,
    val badgeText: String,
    val badgeColor: Color,
    val timeAgo: String,
    val content: String,
    val isContentBold: Boolean,
    val icon: ImageVector,
    val iconBgColor: Color,
    val iconTint: Color,
    val isRead: Boolean = false,
    val isRecent: Boolean = true,
    val detailTitle: String = "",
    val detailBody: String = "",
    val actionType: String = "INFO", // "TICKET", "ROUTE", "NEWS", "INFO"
    val actionPayload: String = "",
    val actionLabel: String = ""
)
