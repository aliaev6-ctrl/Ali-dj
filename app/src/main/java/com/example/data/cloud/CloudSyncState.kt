package com.example.data.cloud

import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Represents the live synchronization state between local Room storage
 * and the authenticated user's private Cloud Firestore space.
 */
sealed interface CloudSyncStatus {
    data object Disabled : CloudSyncStatus
    data object Idle : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data class Synced(val timestampMs: Long) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

/**
 * Converts Firestore and network failures into clear, user-safe messages
 * without exposing stack traces, tokens, or internal credentials.
 */
fun formatFriendlyFirestoreError(error: Throwable, isRu: Boolean): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

    return when (firestoreError?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (isRu) "Доступ к Firestore отклонен правилами безопасности. Проверьте вход в Google."
            else "Access denied by Firestore security rules. Please verify your Google sign-in."

        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            if (isRu) "Требуется вход в аккаунт Google для доступа к облачным данным."
            else "Please sign in with Google to access cloud data."

        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            if (isRu) "Нет связи с Cloud Firestore. Локальная история Room остается доступной офлайн."
            else "Cloud Firestore is currently unavailable. Local Room history remains available offline."

        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            if (isRu) "Превышена квота Cloud Firestore. Повторите попытку позже."
            else "Cloud Firestore quota reached. Please try again shortly."

        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            if (isRu) "Не удалось выполнить запрос к Firestore. Проверьте состояние базы данных."
            else "Firestore query precondition failed. Please verify database state."

        else -> {
            val raw = (firestoreError?.localizedMessage ?: error.localizedMessage).orEmpty().trim()
            val lower = raw.lowercase()
            when {
                "app check" in lower || "403" in lower ->
                    if (isRu) "Ошибка проверки App Check. Облачный доступ временно ограничен."
                    else "App Check verification failed. Cloud access is temporarily restricted."
                "unable to resolve host" in lower || "network" in lower || "offline" in lower ->
                    if (isRu) "Устройство офлайн. Локальная история Room доступна без интернета."
                    else "Device is offline. Local Room history remains available."
                raw.isNotBlank() -> raw
                else ->
                    if (isRu) "Ошибка синхронизации с Cloud Firestore."
                    else "Failed to synchronize with Cloud Firestore."
            }
        }
    }
}
