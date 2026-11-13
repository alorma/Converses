package com.alorma.contactnotes.data.sync

import com.alorma.contactnotes.data.tracking.ErrorSites
import com.alorma.contactnotes.data.tracking.Tracker
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * El document `users/{uid}` de Firestore sobre la instància `sync`. D'aquesta fase només en surten `wrappedKey`,
 * `format` i `createdAt`; la resta de camps (`plan`, `devices`…) arriben amb les fases 4 i 5.
 */
class FirestoreAccountRemote(
  private val firebase: SyncFirebase,
  private val tracker: Tracker,
) : AccountRemote {
  override suspend fun load(uid: String): RemoteResult<RemoteAccount?> =
    try {
      // Del servidor: la memòria cau podria dir que el compte no té clau quan un altre dispositiu ja l'ha creat
      val snapshot = document(uid).get(Source.SERVER).awaitTask()
      if (snapshot.exists()) {
        val wrappedKey = (snapshot.get(FIELD_WRAPPED_KEY) as? Blob)?.toBytes()
        val format = (snapshot.get(FIELD_FORMAT) as? Number)?.toInt()
        check(wrappedKey != null && wrappedKey.isNotEmpty() && format != null) { "Account without a valid key" }
        RemoteResult.Ok(RemoteAccount(wrappedKey, format))
      } else {
        RemoteResult.Ok(null)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      when {
        e.isNetworkFailure() -> RemoteResult.Offline
        e.isGone() -> RemoteResult.Gone
        else -> {
          tracker.trackError(e, ErrorSites.SYNC_ACCOUNT)
          RemoteResult.Failed
        }
      }
    }

  override suspend fun create(
    uid: String,
    account: RemoteAccount,
  ): CreateResult =
    try {
      val document = document(uid)
      val data =
        mapOf(
          FIELD_WRAPPED_KEY to Blob.fromBytes(account.wrappedKey),
          FIELD_FORMAT to account.format,
          FIELD_CREATED_AT to FieldValue.serverTimestamp(),
        )
      // La lectura dins la transacció fa que l'escriptura només valgui si el document continua sense existir: de dos
      // dispositius que s'activen alhora, el segon torna a llegir, el troba i no trepitja la clau del primer
      val created =
        firebase.firestore
          .runTransaction { transaction ->
            if (transaction.get(document).exists()) {
              false
            } else {
              transaction.set(document, data)
              true
            }
          }.awaitTask()
      if (created) CreateResult.Created else CreateResult.AlreadyExists
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (e.isNetworkFailure()) {
        CreateResult.Offline
      } else {
        tracker.trackError(e, ErrorSites.SYNC_ACCOUNT)
        CreateResult.Failed
      }
    }

  override suspend fun replace(
    uid: String,
    account: RemoteAccount,
    device: RemoteDevice,
  ): RemoteResult<Unit> =
    guarded {
      val document = document(uid)
      // Una sola transacció: els altres dispositius no veuen mai la clau nova amb la llista vella (ni a l'inrevés).
      // `createdAt` es manté si el document ja existia
      firebase.firestore
        .runTransaction { transaction ->
          val createdAt = transaction.get(document).get(FIELD_CREATED_AT) ?: FieldValue.serverTimestamp()
          transaction.set(
            document,
            mapOf(
              FIELD_WRAPPED_KEY to Blob.fromBytes(account.wrappedKey),
              FIELD_FORMAT to account.format,
              FIELD_CREATED_AT to createdAt,
              FIELD_PLAN to if (device.pro) PLAN_PRO else PLAN_FREE,
              FIELD_LAST_SYNC_AT to FieldValue.serverTimestamp(),
              FIELD_DEVICES to
                mapOf(
                  device.id to
                    mapOf(
                      FIELD_DEVICE_NAME to Blob.fromBytes(device.sealedName),
                      FIELD_ADDED_AT to FieldValue.serverTimestamp(),
                      FIELD_LAST_SYNC_AT to FieldValue.serverTimestamp(),
                    ),
                ),
            ),
          )
        }.awaitTask()
      Unit
    }

  override suspend fun delete(uid: String): RemoteResult<Unit> =
    guarded {
      // Esborrar un document que no hi és no falla
      document(uid).delete().awaitTask()
      Unit
    }

  private suspend fun <T> guarded(block: suspend () -> T): RemoteResult<T> =
    try {
      RemoteResult.Ok(block())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      when {
        e.isNetworkFailure() -> RemoteResult.Offline
        e.isGone() -> RemoteResult.Gone
        e.isPermissionDenied() -> RemoteResult.Denied
        else -> {
          tracker.trackError(e, ErrorSites.SYNC_ACCOUNT)
          RemoteResult.Failed
        }
      }
    }

  /** Crear la instància llegeix del disc. */
  private suspend fun document(uid: String): DocumentReference =
    withContext(Dispatchers.IO) { firebase.firestore.collection(COLLECTION_USERS).document(uid) }

  private companion object {
    const val COLLECTION_USERS = "users"
    const val FIELD_WRAPPED_KEY = "wrappedKey"
    const val FIELD_FORMAT = "format"
    const val FIELD_CREATED_AT = "createdAt"
    const val FIELD_PLAN = "plan"
    const val FIELD_DEVICES = "devices"
    const val FIELD_DEVICE_NAME = "name"
    const val FIELD_ADDED_AT = "addedAt"
    const val FIELD_LAST_SYNC_AT = "lastSyncAt"
    const val PLAN_PRO = "pro"
    const val PLAN_FREE = "free"
  }
}
