package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import io.github.hazymorning.zuhause.haclient.HomeRecord
import io.github.hazymorning.zuhause.haclient.Revocation
import io.github.hazymorning.zuhause.haclient.SignIn
import io.github.hazymorning.zuhause.haclient.hasSameStructure
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.UseRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

// The stored files (architecture decision 5.6.2). The sign-in files are encrypted and kept where no backup reaches.
fun homeStoreIn(files: File): Store<HomeRecord> = Store(File(files, "home.json"), HomeRecord.serializer())

fun layoutChangeStoreIn(files: File): Store<LayoutChangeRecord> =
    Store(File(files, "layout_changes.json"), LayoutChangeRecord.serializer()) {
        it.version == LayoutChangeRecord().version
    }

fun useStoreIn(files: File): Store<UseRecord> =
    Store(File(files, "use.json"), UseRecord.serializer()) { it.version == UseRecord().version }

fun signInStoreIn(noBackupFiles: File, encryption: Encryption): Store<SignIn> =
    Store(
        file = File(noBackupFiles, "sign_in.json"),
        encode = SignIn::encode,
        decode = SignIn::decode,
        encryption = encryption,
    )

fun revocationStoreIn(noBackupFiles: File, encryption: Encryption): Store<List<Revocation>> =
    Store(
        file = File(noBackupFiles, "revocations.json"),
        encode = Revocation::encode,
        decode = Revocation::decode,
        encryption = encryption,
    )

// The one writer of each stored file. Writers only hand values to their store, which encodes and writes on IO, so
// the main thread never waits for a file.

/** Stores [slice] of the restored state whenever it changes; while a write runs, only the latest value waits. */
fun <T : Any> CoroutineScope.persist(state: Flow<AppState>, store: Store<T>, slice: (AppState) -> T) {
    launch {
        state
            .filter { it.isRestored }
            .map(slice)
            .distinctUntilChanged()
            .drop(1)
            .conflate()
            .collect { store.write(it) }
    }
}

/**
 * Stores the last known state when the home is loaded live, when its structure changes and when it stops being live,
 * so its time is the time it was last live; never for a state change alone. Deletes it when signed out.
 */
fun CoroutineScope.persistHome(state: Flow<AppState>, store: Store<HomeRecord>, lastKnown: () -> HomeRecord?) {
    launch {
        var wasLive = false
        state
            .filter { it.isRestored }
            .map { app -> app.home?.takeIf { app.connection == Connection.Connected } to app.isSignedIn }
            .distinctUntilChanged(::isSameToStore)
            .conflate()
            .collect { (home, isSignedIn) ->
                when {
                    !isSignedIn -> store.delete()
                    home != null || wasLive -> lastKnown()?.let { store.write(it) }
                }
                wasLive = isSignedIn && home != null
            }
    }
}

// The same home, or one of the same structure, needs no new write while the sign-in stays.
private fun isSameToStore(old: Pair<Home?, Boolean>, new: Pair<Home?, Boolean>): Boolean {
    val (home, isSignedIn) = new
    return isSignedIn == old.second && (home === old.first || home?.hasSameStructure(old.first) == true)
}

/**
 * Stores what the client emits for the two encrypted files, from the first value that differs from the restored pair.
 * A sign-out's revocation is stored before the sign-in that held its token is deleted, and the sign-in stays while
 * the revocation cannot be stored, so a later start can still revoke it. Once both files are gone, so is the key.
 */
@Suppress("InjectDispatcher") // The Keystore is slow and is called on IO only.
fun CoroutineScope.persistSignIn(
    client: HomeAssistantClient,
    restored: Pair<SignIn?, List<Revocation>>,
    signInStore: Store<SignIn>,
    revocationStore: Store<List<Revocation>>,
    encryption: Encryption,
) {
    launch {
        combine(client.signIn, client.revocations, ::Pair)
            .dropWhile { (signIn, revocations) -> signIn === restored.first && revocations === restored.second }
            .conflate()
            .collect { (signIn, revocations) ->
                val isRevocationStored =
                    if (revocations.isEmpty()) {
                        revocationStore.delete()
                        true
                    } else {
                        revocationStore.write(revocations)
                    }
                when {
                    signIn != null -> signInStore.write(signIn)
                    isRevocationStored -> signInStore.delete()
                }
                if (signIn == null && revocations.isEmpty()) withContext(Dispatchers.IO) { encryption.deleteKey() }
            }
    }
}

/**
 * The stored sign-in and revocations. A file that exists but can never be read means signed out: both go, and the
 * key. One that cannot be read now, such as while the Keystore is busy, is read again at the next return to the
 * foreground, when [isStarted] turns true.
 */
suspend fun readSignIn(
    signInStore: Store<SignIn>,
    revocationStore: Store<List<Revocation>>,
    encryption: Encryption,
    isStarted: Flow<Boolean>,
): Pair<SignIn?, List<Revocation>> {
    var read = readSignInOrNull(signInStore, revocationStore, encryption)
    while (read == null) {
        isStarted.first { !it }
        isStarted.first { it }
        read = readSignInOrNull(signInStore, revocationStore, encryption)
    }
    return read
}

// Null when a file cannot be read now.
@Suppress("InjectDispatcher") // The Keystore is slow and is called on IO only.
private suspend fun readSignInOrNull(
    signInStore: Store<SignIn>,
    revocationStore: Store<List<Revocation>>,
    encryption: Encryption,
): Pair<SignIn?, List<Revocation>>? =
    withContext(Dispatchers.IO) {
        val hasSignIn = signInStore.exists()
        val hasRevocations = revocationStore.exists()
        val read =
            try {
                signInStore.read() to revocationStore.read()
            } catch (_: IOException) {
                null
            }
        val isReadable =
            read != null && (!hasSignIn || read.first != null) && (!hasRevocations || read.second != null)
        if (read == null || isReadable) {
            read?.let { (signIn, revocations) -> signIn to revocations.orEmpty() }
        } else {
            signInStore.delete()
            revocationStore.delete()
            encryption.deleteKey()
            null to emptyList()
        }
    }
