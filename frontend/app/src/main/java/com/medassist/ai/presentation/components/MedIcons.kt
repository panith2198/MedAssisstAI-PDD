package com.medassist.ai.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*

object MedIcons {
    // Navigation
    val Home         = Icons.Rounded.Home
    val Symptoms     = Icons.Rounded.MonitorHeart
    val LabReport    = Icons.Rounded.Science
    val Chat         = Icons.Rounded.ChatBubble
    val History      = Icons.Rounded.History
    val Profile      = Icons.Rounded.AccountCircle
    val Settings     = Icons.Rounded.Settings

    // Urgency
    val UrgencyLow       = Icons.Rounded.CheckCircle
    val UrgencyMedium    = Icons.Rounded.Info
    val UrgencyHigh      = Icons.Rounded.Warning
    val UrgencyEmergency = Icons.Rounded.Emergency

    // Actions
    val Analyze      = Icons.Rounded.AutoAwesome   // AI analyze button
    val Upload       = Icons.Rounded.CloudUpload
    val Camera       = Icons.Rounded.CameraAlt
    val Voice        = Icons.Rounded.Mic
    val VoiceActive  = Icons.Rounded.MicNone       // Animated when listening
    val Send         = Icons.AutoMirrored.Rounded.Send
    val Share        = Icons.Rounded.Share
    val Download     = Icons.Rounded.Download
    val Delete       = Icons.Rounded.Delete
    val Edit         = Icons.Rounded.Edit
    val Search       = Icons.Rounded.Search
    val Filter       = Icons.Rounded.FilterList
    val Language     = Icons.Rounded.Language
    val Notification = Icons.Rounded.Notifications
    val Back         = Icons.AutoMirrored.Rounded.ArrowBack

    // Biomarker status
    val BioNormal    = Icons.Rounded.CheckCircle
    val BioLow       = Icons.Rounded.ArrowDownward
    val BioHigh      = Icons.Rounded.ArrowUpward
    val BioCritical  = Icons.Rounded.PriorityHigh

    // AI/RAG
    val AISource     = Icons.Rounded.AutoStories   // Citation chip
    val AISparkle    = Icons.Rounded.AutoAwesome   // AI badge
    val Streaming    = Icons.Rounded.Stream        // Typing indicator
}
