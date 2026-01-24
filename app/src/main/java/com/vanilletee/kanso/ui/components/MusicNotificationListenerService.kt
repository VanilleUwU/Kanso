package com.vanilletee.kanso.ui.components

import android.service.notification.NotificationListenerService

/**
 * Notification Listener Service required for accessing media sessions
 * This service must be declared in the manifest and the user must grant
 * notification access permission in system settings for it to work.
 *
 * The service itself doesn't need any implementation - it just needs to exist
 * so we can use its ComponentName to access MediaSessionManager.
 */
class MusicNotificationListenerService : NotificationListenerService()
