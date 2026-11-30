package com.example.ui.shell

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppCategory(val label: String) {
    ALL("All"),
    GOOGLE("Google"),
    PRODUCTIVITY("Productivity"),
    COMMUNICATION("Social"),
    MEDIA("Media"),
    SYSTEM("System")
}

enum class VirtualApp(
    val title: String,
    val icon: ImageVector,
    val accentStart: Color,
    val accentEnd: Color,
    val category: AppCategory,
    val description: String,
    val requiredPermissions: List<String> = emptyList(),
    val storageEstimateMb: Double = 14.2
) {
    CHROME(
        title = "Chrome",
        icon = Icons.Default.Public,
        accentStart = Color(0xFF2563EB),
        accentEnd = Color(0xFF06B6D4),
        category = AppCategory.GOOGLE,
        description = "Multi-tab web browser with bookmarks, history, incognito, and HTTPS support",
        requiredPermissions = listOf("INTERNET", "ACCESS_NETWORK_STATE"),
        storageEstimateMb = 48.6
    ),
    GOOGLE_SEARCH(
        title = "Google",
        icon = Icons.Default.Search,
        accentStart = Color(0xFF4285F4),
        accentEnd = Color(0xFF34A853),
        category = AppCategory.GOOGLE,
        description = "Real Google Web, Image, Video, and News search with history",
        requiredPermissions = listOf("INTERNET"),
        storageEstimateMb = 22.4
    ),
    GMAIL(
        title = "Gmail",
        icon = Icons.Default.Mail,
        accentStart = Color(0xFFEA4335),
        accentEnd = Color(0xFFFBBC05),
        category = AppCategory.GOOGLE,
        description = "Google Account mail integration, official Gmail portal & Pro Edu App Mail",
        requiredPermissions = listOf("INTERNET", "GOOGLE_IDENTITY"),
        storageEstimateMb = 34.1
    ),
    YOUTUBE(
        title = "YouTube",
        icon = Icons.Default.PlayArrow,
        accentStart = Color(0xFFFF0000),
        accentEnd = Color(0xFFB91C1C),
        category = AppCategory.GOOGLE,
        description = "Watch videos, Shorts, search channels, trending & sharing",
        requiredPermissions = listOf("INTERNET"),
        storageEstimateMb = 56.0
    ),
    MAPS(
        title = "Maps",
        icon = Icons.Default.Map,
        accentStart = Color(0xFF10B981),
        accentEnd = Color(0xFF2563EB),
        category = AppCategory.GOOGLE,
        description = "Google Maps navigation, directions, and real GPS coordinates",
        requiredPermissions = listOf("INTERNET", "ACCESS_FINE_LOCATION"),
        storageEstimateMb = 41.8
    ),
    DRIVE(
        title = "Drive",
        icon = Icons.Default.Cloud,
        accentStart = Color(0xFF0F9D58),
        accentEnd = Color(0xFF4285F4),
        category = AppCategory.GOOGLE,
        description = "Official Google Drive web workspace",
        requiredPermissions = listOf("INTERNET"),
        storageEstimateMb = 18.5
    ),
    GOOGLE_PHOTOS(
        title = "Photos",
        icon = Icons.Default.PhotoLibrary,
        accentStart = Color(0xFF34A853),
        accentEnd = Color(0xFFFBBC05),
        category = AppCategory.GOOGLE,
        description = "Official Google Photos web integration",
        requiredPermissions = listOf("INTERNET"),
        storageEstimateMb = 16.0
    ),
    GOOGLE_KEEP(
        title = "Keep",
        icon = Icons.Default.Lightbulb,
        accentStart = Color(0xFFF59E0B),
        accentEnd = Color(0xFFD97706),
        category = AppCategory.GOOGLE,
        description = "Official Google Keep web notes",
        requiredPermissions = listOf("INTERNET"),
        storageEstimateMb = 12.0
    ),
    GOOGLE_TRANSLATE(
        title = "Translate",
        icon = Icons.Default.Translate,
        accentStart = Color(0xFF2563EB),
        accentEnd = Color(0xFF60A5FA),
        category = AppCategory.GOOGLE,
        description = "Official Google Translate web service",
        requiredPermissions = listOf("INTERNET"),
        storageEstimateMb = 14.0
    ),
    GOOGLE_ACCOUNT(
        title = "Google Acct",
        icon = Icons.Default.AccountCircle,
        accentStart = Color(0xFF3B82F6),
        accentEnd = Color(0xFF8B5CF6),
        category = AppCategory.GOOGLE,
        description = "Google Account security, sign-in session & official account portal",
        requiredPermissions = listOf("INTERNET", "GOOGLE_IDENTITY"),
        storageEstimateMb = 10.2
    ),
    CALCULATOR(
        title = "Calculator",
        icon = Icons.Default.Calculate,
        accentStart = Color(0xFF0EA5E9),
        accentEnd = Color(0xFF2563EB),
        category = AppCategory.PRODUCTIVITY,
        description = "Standard & Scientific calculator with DEG/RAD expression parser",
        storageEstimateMb = 8.4
    ),
    PHONE(
        title = "Phone",
        icon = Icons.Default.Call,
        accentStart = Color(0xFF10B981),
        accentEnd = Color(0xFF059669),
        category = AppCategory.COMMUNICATION,
        description = "Dial pad, contacts picker, call logs & host dialer handoff",
        storageEstimateMb = 11.0
    ),
    MESSAGES(
        title = "Messages",
        icon = Icons.Default.Message,
        accentStart = Color(0xFF38BDF8),
        accentEnd = Color(0xFF0284C7),
        category = AppCategory.COMMUNICATION,
        description = "SMS-style conversation threads synced in Pro Edu workspace",
        storageEstimateMb = 13.5
    ),
    CONTACTS(
        title = "Contacts",
        icon = Icons.Default.Contacts,
        accentStart = Color(0xFF6366F1),
        accentEnd = Color(0xFF4F46E5),
        category = AppCategory.COMMUNICATION,
        description = "Manage contacts, favorites, search & cloud sync",
        storageEstimateMb = 12.1
    ),
    CAMERA(
        title = "Camera",
        icon = Icons.Default.CameraAlt,
        accentStart = Color(0xFF334155),
        accentEnd = Color(0xFF0F172A),
        category = AppCategory.MEDIA,
        description = "Live CameraX capture with front/rear lens switching",
        requiredPermissions = listOf("CAMERA"),
        storageEstimateMb = 24.0
    ),
    GALLERY(
        title = "Gallery",
        icon = Icons.Default.PhotoLibrary,
        accentStart = Color(0xFFEC4899),
        accentEnd = Color(0xFF8B5CF6),
        category = AppCategory.MEDIA,
        description = "View captured & imported photos with pinch-to-zoom",
        requiredPermissions = listOf("ANDROID_PHOTO_PICKER (Zero Permission)"),
        storageEstimateMb = 19.3
    ),
    FILES(
        title = "Files",
        icon = Icons.Default.Folder,
        accentStart = Color(0xFFF59E0B),
        accentEnd = Color(0xFFEA580C),
        category = AppCategory.PRODUCTIVITY,
        description = "Folders, text editor, document import, rename, search & preview",
        requiredPermissions = listOf("STORAGE_ACCESS_FRAMEWORK (Zero Permission)"),
        storageEstimateMb = 15.8
    ),
    CLOCK(
        title = "Clock",
        icon = Icons.Default.Schedule,
        accentStart = Color(0xFF8B5CF6),
        accentEnd = Color(0xFF6366F1),
        category = AppCategory.PRODUCTIVITY,
        description = "Virtual TZ clock, alarms, stopwatch, countdown timer & world clock",
        storageEstimateMb = 9.7
    ),
    CALENDAR(
        title = "Calendar",
        icon = Icons.Default.CalendarMonth,
        accentStart = Color(0xFF14B8A6),
        accentEnd = Color(0xFF0D9488),
        category = AppCategory.PRODUCTIVITY,
        description = "Monthly calendar, events, reminders & Google Calendar link",
        storageEstimateMb = 14.9
    ),
    NOTES(
        title = "Notes",
        icon = Icons.Default.Description,
        accentStart = Color(0xFFEAB308),
        accentEnd = Color(0xFFCA8A04),
        category = AppCategory.PRODUCTIVITY,
        description = "Create, search, pin, and auto-save notes to the cloud",
        storageEstimateMb = 11.4
    ),
    PLAY_DISCOVERY(
        title = "App Store",
        icon = Icons.Default.Shop,
        accentStart = Color(0xFF22C55E),
        accentEnd = Color(0xFF0EA5E9),
        category = AppCategory.SYSTEM,
        description = "Install apps from Web, Browser, or Telegram & run inside Virtual Device",
        requiredPermissions = listOf("INTERNET", "STORAGE_ACCESS_FRAMEWORK (Zero Permission)"),
        storageEstimateMb = 16.2
    ),
    VIDEOS(
        title = "Videos",
        icon = Icons.Default.VideoLibrary,
        accentStart = Color(0xFFF43F5E),
        accentEnd = Color(0xFFEC4899),
        category = AppCategory.MEDIA,
        description = "Install, download, import & play videos inside the virtual device",
        requiredPermissions = listOf("INTERNET", "ANDROID_PHOTO_PICKER (Zero Permission)"),
        storageEstimateMb = 21.5
    ),
    ROOT_MANAGER(
        title = "Root Access",
        icon = Icons.Default.AdminPanelSettings,
        accentStart = Color(0xFF10B981),
        accentEnd = Color(0xFF0F766E),
        category = AppCategory.SYSTEM,
        description = "Virtual Device Root (su) permission manager & interactive root shell",
        storageEstimateMb = 9.4
    ),
    DIAGNOSTICS(
        title = "Diagnostics",
        icon = Icons.Default.MonitorHeart,
        accentStart = Color(0xFF06B6D4),
        accentEnd = Color(0xFF10B981),
        category = AppCategory.SYSTEM,
        description = "Real Public IP, DNS, HTTPS, VPN, Auth & Device test suite",
        requiredPermissions = listOf("INTERNET", "ACCESS_NETWORK_STATE"),
        storageEstimateMb = 10.5
    ),
    DEBUG_CONSOLE(
        title = "Debug Log",
        icon = Icons.Default.BugReport,
        accentStart = Color(0xFFF43F5E),
        accentEnd = Color(0xFF9F1239),
        category = AppCategory.SYSTEM,
        description = "Centralized runtime error monitor, network inspector & health logs",
        storageEstimateMb = 7.2
    ),
    SETTINGS(
        title = "Settings",
        icon = Icons.Default.Settings,
        accentStart = Color(0xFF64748B),
        accentEnd = Color(0xFF334155),
        category = AppCategory.SYSTEM,
        description = "Region, wallpapers, virtual root, accounts, permissions & backup",
        storageEstimateMb = 13.0
    );

    companion object {
        val googleCollection = listOf(
            GOOGLE_SEARCH, CHROME, GMAIL, YOUTUBE, MAPS, DRIVE,
            GOOGLE_PHOTOS, GOOGLE_KEEP, GOOGLE_TRANSLATE, GOOGLE_ACCOUNT
        )
        val dockApps = listOf(PHONE, MESSAGES, CHROME, CAMERA)
        val homePage1Apps = listOf(
            CHROME, PLAY_DISCOVERY, VIDEOS, ROOT_MANAGER,
            GMAIL, YOUTUBE, MAPS, SETTINGS
        )
        val homePage2Apps = listOf(
            CALCULATOR, DIAGNOSTICS, NOTES, CALENDAR,
            CLOCK, CONTACTS, GALLERY, FILES
        )
    }
}
