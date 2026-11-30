# Option 1: Browser sign-in through a loopback redirect, addresses chosen by what the phone can prove

Decision: **Sign-in variant and connection handling**. Proposer 1 of 3. Angle: the conventional, proven approach that mature Android apps and the Android team recommend today. Seed: a Custom Tab (system browser) on Home Assistant's authorize page, with a loopback redirect caught by a short-lived local HTTP listener on 127.0.0.1.
Written 2026-11-30. Evidence: `evidence/sign-in-and-connection/option-1/`. It holds the prototype scripts and logs, plus `sources.txt` with the exact lines relied on.

## In one paragraph

This is OAuth for native apps as the IETF's best current practice (RFC 8252) and Android describe it, fitted to what Home Assistant accepts without a hosted page:

- **Sign-in.** Home Assistant's own sign-in page opens in the user's browser as a Custom Tab (`androidx.browser` 1.10.0). The client id and the redirect are both `http://127.0.0.1:<ephemeral port>/zuhause`. A one-shot listener on that port, bound only to the loopback address, receives the authorization code. The request carries a random `state` and, from Home Assistant 2026.10 on, PKCE S256. Code, state and PKCE are all verified on 2026.11.3.
- **The way back.** The listener answers the browser with a redirect to the app's own scheme. That hop carries no secret. It only brings the app back to the front, because Android forbids the app from bringing itself forward.
- **Storage.** The access token and refresh token are encrypted with an AES-256-GCM key in the Android Keystore and written through DataStore to `noBackupFilesDir`.
- **Token lifecycle.** Refresh happens only when the access token is about to expire, a refused refresh is never retried, and sign-out revokes through `/auth/revoke`.
- **Discovery.** NsdManager finds `_home-assistant._tcp` and shows the announced home name. The server's announced `uuid` is the only server identity Home Assistant offers without signing in, and it becomes the proof of "this is my server, here".
- **Addresses.** The app picks the address by what it can prove, with no setup and no SSID. Plain http is used only to local addresses, only over a local network or a VPN, and only to a server the phone has seen announce itself on that network, or to one that never announces itself. A refresh token never travels in cleartext while an https address answers.

## The patterns at a glance

| Concern | Choice |
|---|---|
| Sign-in | Custom Tab on `<address>/auth/authorize` with `client_id = redirect_uri = http://127.0.0.1:<port>/zuhause`, `state`, `code_challenge` (S256). One-shot `ServerSocket` on 127.0.0.1. Code exchange at `/auth/token` with `code_verifier` |
| Return to the app | The listener answers `302 Location: io.github.hazymorning.zuhause:/signed-in`. `MainActivity` (`launchMode="singleTask"`) catches the scheme, which closes the tab. If the browser ignores the hop, closing the tab by hand returns to an app that is already signed in |
| Storage of access and refresh tokens | One `SignInRecord` (JSON), encrypted with Keystore AES-256-GCM, through DataStore at `noBackupFilesDir/sign_in.bin`. Never backed up. Decryption failure means signed out |
| Refresh | REST `grant_type=refresh_token` with the stored client id, 60 s before expiry, single-flight. A refused refresh means "sign-in gone" only when the refusing address is proven. Never retried |
| Revoke | `POST /auth/revoke token=<refresh token>` on sign-out. If the server is unreachable, the refresh token is kept as a `PendingRevoke` and revoked on the next reachable connection |
| Discovery | `NsdManager`, `_home-assistant._tcp`; TXT `location_name`, `uuid`, `internal_url`, `external_url`. Android 17: `ACCESS_LOCAL_NETWORK` (runtime, NEARBY_DEVICES group) |
| Address switching | A pure function orders the address candidates from the phone network, discovery on that network, and the stored addresses. Network callbacks trigger re-evaluation. An upgrade is make-before-break. No polling |
| Cleartext | Allowed by the network security config (it cannot express address ranges), enforced in one place in code (`Address`). Local hosts only, local link or VPN only, never cellular |

## 1. The seed, and where it had to change

The seed works on the server side exactly as the brief says. Run against a throwaway 2026.11.3 (`flow.log`):
- a loopback client id plus a same-netloc redirect is accepted, and no client page is fetched;
- a redirect on another loopback port is refused with `403 Invalid redirect URI`, even with PKCE;
- a custom-scheme redirect is refused the same way.

The source shows why (`indieauth.py`): the redirect is accepted outright only when scheme and netloc equal the client id's. Otherwise Home Assistant fetches the client id page for published redirect URIs. Taken literally, though, the seed misses five things.

1. **PKCE now exists, so use it.** `login_flow.py` in 2026.10.0 and later accepts `code_challenge`/`code_challenge_method=S256`. The bundled authorize page forwards them from the query (`ha-authorize.ts`: `this.codeChallenge = query.code_challenge`), and the token endpoint then demands the verifier. Measured: without it the answer is `Code verifier required`, and with a wrong one `invalid_grant`.
   - RFC 8252 §6 makes PKCE a MUST for native apps.
   - Older servers are safe to send it to. In 2026.9.0 and earlier the authorize page does not know the parameter, so it never reaches `login_flow`, and the token endpoint only reads the fields it knows. So the app always sends both, and no version check is needed.
2. **The app cannot pull itself back to the front.** The listener runs in the app's process, but while the Custom Tab is on top the app has no visible window. Android's list of exceptions for starting activities from the background has nothing that covers "my activity is under another app's activity in my task" (background-starts page). So the way back must be a navigation the browser makes. The listener answers `302` to `io.github.hazymorning.zuhause:/signed-in`, a private-use scheme in reverse-domain form as RFC 8252 §7.1 requires.
   - This hop carries nothing. The code has already reached the listener, so an app that claimed the same scheme would get nothing.
   - Chrome's Auth Tab would close itself on such a scheme, but its guide says "http schemes are not allowed with Auth Tab". It does not say whether that also covers an http launch URL, which every plain-http server needs. One pattern that surely works with http pages (Custom Tab plus scheme) is better than two.
3. **Name the client.** Home Assistant shows non-official clients as a warning line: "You're about to give {clientId} access to your Home Assistant instance" (`ha-authorize.ts` with `appNames` for the two official apps only, and the `authorizing_client` translation). It also lists refresh tokens by client id. A path is allowed in the client id (`client_id_path.log`), so it is `http://127.0.0.1:<port>/zuhause`. The path segment is derived from the package name's last segment, so no second product-name literal exists.
4. **Android 17 blocks the local network.** For apps targeting API 37, an outgoing TCP connection to a local network address and mDNS need `ACCESS_LOCAL_NETWORK`, a runtime permission in the NEARBY_DEVICES group. The brief's target is 37 (`versions.md`). The local-network page names this app's case: Path B is "required for complex use cases like home automation or IoT device management that need broad, persistent access to the local network". The companion app does the same (`CheckLocalNetworkPermissionUseCase.kt`). Path A, the NsdManager picker, was considered and rejected (§3.11).
5. **Every refused request alarms the owner.** Measured on 2026.11.3, each of these raises the persistent notification "Login attempt failed — Login attempt or request with invalid authentication from …":
   - a WebSocket `auth` with a bad access token;
   - a refresh with an unknown refresh token or with the wrong client id;
   - the same refresh without a client id.

   Each also counts toward the IP ban if the owner enabled it (`ban.py`: `log_invalid_auth`, `process_wrong_login`). So the client must never send an access token it knows has expired, must never retry a refused refresh, and must not try a refresh token on a server it cannot prove is the right one.

**What the conventional reference does, and what this option takes from it.** The Home Assistant companion app is the mature Android client. It signs in inside an embedded WebView with the whitelisted `homeassistant://auth-callback`, which is reserved for the official client id that the brief forbids us. It picks the internal address by home Wi-Fi names (`internalSsids`), which need location permission and a setup screen, or by "Ethernet/VPN counts as home" toggles. And it asks the user whether to allow insecure connections (`ServerConnectionInfo.kt`).
- Taken: NsdManager discovery with resolves one at a time (`HomeAssistantSearcher.kt`), `/auth/revoke`, cleartext enabled in the network security config with user CAs trusted, and `ACCESS_LOCAL_NETWORK`.
- Not taken: the WebView (RFC 8252 §8.12: "native apps MUST NOT use embedded user-agents"), SSIDs (location permission plus setup, against "a six-year-old can use it") and the insecure-connection question (a choice the user cannot judge). The `uuid` that the server announces replaces all three.

## 2. Data flow of a sign-in

```
 Connect (app)                    :ha-client                       browser (Custom Tab)          Home Assistant
 ─────────────                    ──────────                       ────────────────────          ──────────────
 tap found server / enter address
   └─► startSignIn(address) ─────► preflight GET /auth/providers ───────────────────────────────► 200 providers
                                   bind 127.0.0.1:0 → port P
                                   state, verifier, challenge
   ◄── SignInAttempt(browserUri) ◄─┘
 openSignIn(browserUri) ─────────────────────────────────────────► GET /auth/authorize?… ──────► authorize page
                                                                   user types name + password
                                                                   POST /auth/login_flow (…challenge) ─► flow
                                                                   POST /auth/login_flow/<id> ─────────► code
                                                                   location.assign(
                                   accept ◄──── GET /zuhause?code=…&state=… ──  redirect_uri?code&state)
                                   state ok → 302 io.github…zuhause:/signed-in ─►
 MainActivity.onNewIntent ◄────────────────────────────────────── opens app scheme (tab closes)
                                   POST /auth/token (code, client_id, code_verifier) ─────────────► tokens
                                   WebSocket auth → get_config (home name, internal/external url)
   ◄── SignInResult.SignedIn(signIn) → SignInStore (encrypted) → first full sync → Home
```

## 3. Mechanism

### 3.1 Types and where they live

`:ha-client` is pure Kotlin with the JDK 8 API (`skeleton.md` §3) and holds everything that is protocol or policy. `:app` holds only what needs Android: the browser launch, NsdManager, ConnectivityManager and the Keystore. Public API, explicit API mode, app terms only:

```kotlin
// :ha-client, package haclient
public class Address internal constructor(public val isHttps: Boolean, public val host: String, public val port: Int) {
    public val isLocal: Boolean                  // see §3.9; decided from the literal, re-checked on the resolved IP at connect time
    public companion object {
        public fun parse(text: String): AddressParse   // §3.10
    }
}
public sealed interface AddressParse {
    public class Valid(public val probeOrder: List<Address>) : AddressParse
    public data object NeedsHttps : AddressParse     // http to a host that is not local
    public data object Invalid : AddressParse
}

@JvmInline public value class ServerId(public val value: String)        // the uuid Home Assistant announces

public class DiscoveredServer(
    public val serverId: ServerId,
    public val homeName: String,
    public val internalAddress: Address,          // resolved host address + port from mDNS, never the .local name
    public val externalAddress: Address?,         // TXT external_url, which includes Home Assistant Cloud when enabled
    public val linkId: Long?,                     // the network it was seen on (NsdServiceInfo.getNetwork), null below API 33
)
public const val DISCOVERY_SERVICE_TYPE: String = "_home-assistant._tcp"
public fun discoveredServer(attributes: Map<String, ByteArray?>, host: InetAddress, port: Int, linkId: Long?): DiscoveredServer?

public class PhoneNetwork(public val local: Link?, public val internet: Link?) {   // from ConnectivityManager in :app
    public class Link(public val id: Long, public val socketFactory: SocketFactory, public val isVpn: Boolean)
}

public class SignIn internal constructor(/* tokens, client id and expiry stay internal */) {
    public val homeName: String
    public val serverId: ServerId?
    public val internalAddress: Address?
    public val externalAddress: Address?
    public val isCleartextAtHome: Boolean         // Settings shows "unverschlüsselt" / "cleartext"
}
public class SignInRecord /* @Serializable: signIn plus pending revokes; encode()/decode() as bytes */

public suspend fun startSignIn(address: Address, link: PhoneNetwork.Link, clientName: String): SignInStart
public sealed interface SignInStart {
    public class Ready(public val attempt: SignInAttempt) : SignInStart
    public class Failed(public val error: SignInError) : SignInStart
}
public class SignInAttempt internal constructor(/* LoopbackRedirect, state, verifier */) {
    public val browserUri: String
    public suspend fun await(): SignInResult      // cancellation closes the port
}
public sealed interface SignInResult {
    public class SignedIn(public val signIn: SignIn) : SignInResult
    public data object Cancelled : SignInResult
    public class Failed(public val error: SignInError) : SignInResult
}
public enum class SignInError { NotFound, NotHomeAssistant, NotSetUp, NeedsHttps, CertificateNotTrusted, Refused, TimedOut }
```

Internal to `:ha-client`:
- `LoopbackRedirect`: the listener (§3.3).
- `AddressCandidate(address, link, trust: AddressTrust)` and `fun candidates(signIn, network, discovered): List<AddressCandidate>` (§3.8).
- `AddressTrust { Proven, Assumed, Unproven }`.
- The refresh and revoke requests.
- The Home Assistant wire types `TokenJson` and `AuthProvidersJson` in `haclient.protocol`.

`HomeAssistantClient` (architecture decision) gains three inputs: `phoneNetwork: StateFlow<PhoneNetwork>`, `discovered: StateFlow<List<DiscoveredServer>>` and the `SignInRecord` load and save it already has as `signIn`/`saveSignIn`. It also gains `suspend fun signOut()`.

`:app`:
- `connect/Discovery.kt`: NsdManager to `Flow<List<DiscoveredServer>>`.
- `connect/PhoneNetwork.kt`: `fun Context.phoneNetwork(): Flow<PhoneNetwork>`.
- `connect/SignInBrowser.kt`: `fun Activity.openSignIn(uri: String)`.
- `SignInStore` and `SignInCipher`.
- The intent filter on `MainActivity`.
- `ConnectScreen` and `ConnectViewModel`.

### 3.2 Sign-in, step by step

1. **Preflight**, only for the address that will open in the browser. `GET <address>/auth/providers` with a 3 s timeout, on the link the address needs (§3.8).
   - `200` with a non-empty `providers` list: continue.
   - `400` with `"onboarding_required"`: `NotSetUp`.
   - Anything else, or an answer that is not Home Assistant's JSON: `NotHomeAssistant`.
   - No answer: `NotFound`.
   - A TLS failure: `CertificateNotTrusted`.

   `/auth/providers` is unauthenticated and never counts as a failed attempt (`login_flow.py`).
2. **Which address opens in the browser.** If the server announced an https `external_url` and it passes the preflight within 2 s, that address is used, even at home. The password then never crosses the Wi-Fi in cleartext, and the browser does not need local network access (§7 R2). Otherwise the internal or entered address is used. The token endpoint can be on either address, because codes live in the server process keyed by `(client_id, code)` (`cross_address.log`: sign-in through one address, code exchanged through the other).
3. **Listener**: `LoopbackRedirect` binds and gets port `P`. Then:
   - `clientId = redirectUri = "http://127.0.0.1:$P/$clientName"`.
   - `state` = 32 bytes from `SecureRandom`, base64url.
   - `verifier` = 32 bytes, base64url (43 characters, the RFC 7636 minimum, accepted by `_CODE_VERIFIER_RE`).
   - `challenge = base64url(SHA-256(verifier))`, without padding.
4. **Browser URI**: `<address>/auth/authorize?response_type=code&client_id=…&redirect_uri=…&state=…&code_challenge=…&code_challenge_method=S256`, every value URL-encoded.
5. **Launch** (`:app`):
   - `CustomTabsClient.getPackageName(context, emptyList())` resolves the browser. The manifest's `<queries>` entry for `android.support.customtabs.action.CustomTabsService` is needed on API 30+.
   - Launch is `CustomTabsIntent.Builder().build().launchUrl(activity, uri)`. Without a Custom Tabs browser, a plain `ACTION_VIEW` (howto-custom-tab-check).
   - Before launching, the app opens and closes one TCP connection to its own listener. If that fails, the attempt ends at once instead of after a timeout (§7 R3).
6. **Wait**: `await()` returns when the listener got the right `state`, when the user comes back without a code, or after 10 minutes.
   - "Comes back without a code" means `MainActivity` resumes and the listener has nothing yet. A 500 ms grace covers a redirect that is still in flight. The result is `Cancelled`.
   - 10 minutes is Home Assistant's code lifetime, `AUTH_CODE_EXPIRATION`. The page can stay open that long before the code is even issued.
7. **Code exchange**: `POST /auth/token` with `grant_type=authorization_code`, `code`, `client_id`, `code_verifier` and a 10 s timeout.
   - `200`: `access_token`, `refresh_token`, `expires_in` (1800), `token_type`, `ha_auth_provider`, sent with `Cache-Control: no-store`.
   - Any `400` or `403` is `Refused`. A code is single-use, so the attempt cannot be retried, and the user is asked to sign in again (measured: a second use gives `invalid_request` "Invalid code").
8. **First connection**: WebSocket `auth`, then `get_config`.
   - `location_name` becomes the home name.
   - `internal_url` and `external_url` become stored addresses after the cleartext rules (§3.9).
   - **No `external_url` key at all** means the user is local-only (`commands.py`: `if connection.user.local_only: config.pop(CONF_EXTERNAL_URL)`). The external address is then dropped, because every attempt there would raise "Login attempt failed".
   - If the server was entered rather than found, the server id is learned from the first discovery on a local link whose resolved address and port equal the internal address in use.
   - Then `SignInStore` saves the result, and the first full sync of the architecture decision runs. Connect finishes on an authoritative `Home`.

### 3.3 The loopback redirect

```kotlin
internal class LoopbackRedirect(private val path: String) : Closeable {
    private val socket = ServerSocket(0, 4, InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)))  // never 0.0.0.0, never "localhost"
    val uri: String = "http://127.0.0.1:${socket.localPort}/$path"

    /** Returns the code once a request with [state] arrives; every other request gets 400 and the wait goes on. */
    suspend fun awaitCode(state: String): String = withContext(Dispatchers.IO) { /* accept loop, see rules */ }
    override fun close() = socket.close()
}
```

Rules, all exercised in the prototype (`flow.py`, class `LoopbackRedirect`). The prototype's listener used the path `/`; that Home Assistant accepts `/zuhause` was checked separately (`client_id_path.log`):
- **Binding.** Bind to 127.0.0.1 only, with an ephemeral port, from the start of the attempt until its end (RFC 8252 §7.3, §8.3: "the use of localhost is NOT RECOMMENDED"). No other app can take the port while it is held. On Linux a second bind is refused "when there is an active listening socket bound to the address", and with `SO_REUSEPORT` "all of the processes binding to the same address must have the same effective UID" (socket(7)). Each Android app has its own UID.
- **Reading the request.** Read at most 8 KiB of request head with a 5 s read timeout per connection. Accept only `GET /<path>?…` with a `code` and a `state` that equals the expected one under a constant-time comparison (`MessageDigest.isEqual`). Anything else gets `400`, and the wait continues, so a stray request from another app cannot cancel the sign-in (measured: `GET /?code=fake&state=wrong` got 400, and the real redirect still went through). The extra `storeToken=true` that the page may append is ignored.
- **Answer.** The accepted request gets `302 Found`, `Location: io.github.hazymorning.zuhause:/signed-in`, `Cache-Control: no-store`, `Referrer-Policy: no-referrer` and `Connection: close`. Then the socket closes.
- **Timing.** In the prototype, from submitting the password to the code at the listener took 302 ms, of which the password check is most.

### 3.4 Storing the sign-in

- **The stored value.** One `SignInRecord`, `@Serializable`:
  - `version`
  - `signIn?` with `serverId`, `homeName`, `internalAddress`, `externalAddress`, `clientId`, `accessToken`, `accessTokenExpiresAt` (epoch ms, computed from `expires_in` at receipt) and `refreshToken`
  - `pendingRevokes: List<PendingRevoke>` (§3.6)
- **Encryption.** `SignInCipher` encrypts the JSON bytes with `AES/GCM/NoPadding`.
  - The key is generated once in `AndroidKeyStore` under the alias `sign_in`, exactly as the platform's example "AES key for encryption/decryption in GCM mode": `PURPOSE_ENCRYPT or PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, `ENCRYPTION_PADDING_NONE`, plus `setKeySize(256)`.
  - Randomized encryption stays on (the default), so the Keystore picks the IV.
  - The file is `[1 byte format][12 byte IV][ciphertext and 16 byte tag]`.
  - "Key material never enters the application process" (Keystore page).
  - Not used: user authentication (the app must refresh on a cold start without a prompt), StrongBox ("For most apps, StrongBox is not necessary") and `androidx.security:security-crypto` ("Deprecated all APIs in favour of existing platform APIs and direct use of Android Keystore", 1.1.0).
- **Persistence.** It follows the architecture's one pattern: `DataStore<SignInRecord>` with a `Serializer` that decrypts in `readFrom` and encrypts in `writeTo`. The file is `File(context.noBackupFilesDir, "sign_in.bin")`. Auto Backup "excludes files in … getNoBackupFilesDir()", so there are no backup rules to maintain. A restored or transferred phone has no sign-in. That is correct, because a Keystore key cannot leave the device.
- **Read failure.** Any failure to read (`AEADBadTagException`, a missing key, `UnrecoverableKeyException`, a format byte that is not known) means signed out: the file and the key are deleted, and Connect shows. No error is shown, because nothing the user did caused it.
- **Threading.** The Keystore is never called on the main thread ("apps should avoid using AndroidKeyStore on their main thread"). The last known state does not need the access tokens, so the cold start shows it at once while the sign-in decrypts in parallel (a few milliseconds of Keystore IPC).
- **Glossary point.** The file is `.bin`, not `.json`, because it holds ciphertext. The glossary's "files on disk are `snake_case.json`" needs one added sentence (§9).

### 3.5 Access token refresh

| Rule | Value | Why |
|---|---|---|
| When | Before a WebSocket `auth` or a REST image request, if the access token expires within 60 s | `ACCESS_TOKEN_EXPIRATION = 30 min`. A live WebSocket is checked only at `auth` and closes only on revoke (`websocket_api/auth.py`: `async_register_revoke_token_callback`), so no refresh happens while connected |
| Request | `POST /auth/token`, `grant_type=refresh_token`, `refresh_token`, `client_id` = the stored client id, 10 s timeout | Without the same client id: `invalid_request` (measured), plus an owner notification |
| Where | The first **proven https** candidate (§3.8). Only if none answers, the proven internal candidate the WebSocket uses | A refresh token is valid for 90 days after last use (`REFRESH_TOKEN_EXPIRATION`, `expire_at` slides on use). It is the one secret worth stealing. Measured: a refresh through another address of the same server works, because a loopback client id is accepted on any address |
| Concurrency | One refresh at a time (a `Mutex`). Concurrent callers wait for its result | Two parallel refreshes would both succeed, but they waste a round trip |
| `200` | Store the new access token and expiry (`saveSignIn`) | |
| `400 invalid_grant` or `invalid_request` from a **proven** address | The sign-in is gone. Delete it locally (nothing to revoke) and navigate to Connect | Unknown or revoked refresh token, or a mismatched client id: unrecoverable. Never retried, because each refusal raises "Login attempt failed" |
| The same from an **assumed** or **unproven** address | Mark the address "refused on this link" and try the next candidate. If none is left, report `Reconnecting` | It may be a different server at the same private address (§3.8) |
| `403 access_denied` | Try the next candidate. If all refuse, the sign-in is gone, with a calm message that this user may not sign in here | Deactivated user, or a local-only user from outside (`async_user_not_allowed_do_auth`) |
| Network error, timeout, 5xx | Keep the tokens. Back off as the reconnect loop does | Not an answer about the sign-in |
| WebSocket `auth_invalid` right after a fresh access token | Refresh once. If that is refused, apply the two refusal rows above | Revoked between refresh and auth, or the wrong server |

Clock: `accessTokenExpiresAt` is wall-clock time from the phone, computed from `expires_in`, so the server's clock never matters. A phone clock set back by more than 30 minutes could make the app send one expired access token. The answer `auth_invalid` then triggers one refresh, which works. That costs one owner notification, and it is accepted.

### 3.6 Sign-out and revoke

`signOut()`:
1. Closes the WebSocket.
2. Sends `POST /auth/revoke` with `token=<refresh token>` to the best proven candidate, https first, with a 5 s timeout. The server "responds with HTTP status code 200 if the token has been revoked successfully or if the client submitted an invalid token" (RFC 7009 as implemented). Revoking removes the refresh token and every access token from it, and closes open WebSockets (measured: an open connection got `CLOSE 1000`, and a later refresh got `invalid_grant`).
3. Deletes the sign-in and the last known state. Whether layout changes are kept, keyed by server id, for a later sign-in to the same server, belongs to the persistence decision.

If no candidate answers, the sign-out still finishes on the phone at once, and the refresh token, client id and addresses move into `pendingRevokes`. Each later app start or network change tries them once, in the background. They are dropped on `200` or after 90 days, when the server has expired the token anyway. That way "revoked on sign-out" holds even for a sign-out on a train, and the user never waits.

### 3.7 Discovery

- **When it runs.** Only while the app is in the foreground, at three times:
  - on Connect while it is visible;
  - for 10 s after a local link appears;
  - while the connection is not `Connected` and a local link exists.
- **API by level:**
  - All levels: `discoverServices("_home-assistant._tcp", PROTOCOL_DNS_SD, listener)`.
  - Then, per found service, `registerServiceInfoCallback(serviceInfo, executor, callback)` where available ("T extensions 22 (which covers all Android 14+ devices)"). That gives address and TXT updates for free.
  - Below that, `resolveService`, strictly one at a time. Older stacks answer `FAILURE_ALREADY_ACTIVE`, and the companion app serialises for the same reason.
  - Before T extensions 7, `WifiManager.MulticastLock` while discovering (`CHANGE_WIFI_MULTICAST_STATE`, a normal permission).
- **What a found service gives**, from the TXT record (`zeroconf/__init__.py`):
  - `location_name`, `uuid`, `version`, `internal_url`, `external_url`, `base_url`.
  - `external_url` is `get_url(allow_internal=False)`, which includes the Home Assistant Cloud address when it is enabled. `internal_url` falls back to the server's detected address.
  - The internal address used is the resolved host address plus port. It is never `<uuid>.local`, because resolving `.local` names needs the permission anyway and is not dependable. Per the NsdManager reference, "Apps should avoid storing service IP addresses as they can change over time", so the stored internal address is only a fallback, and a fresh discovery result always wins.
- **Shown by name.** Each server shows as one large tile with its home name. Tiles are de-duplicated by `uuid`. If two servers share a name, the address is a second line. The prototype saw this case at once: both lab instances announce "Home", as `Home` and `Home-2` (`mdns.log`).
- **Speed.** The three servers on the sandbox's bridge were found in 87 ms. A real Wi-Fi network is slower, typically well under 2 s. That is unmeasured here and on the real-phone list.

### 3.8 Addresses: which one, and switching by itself

`candidates(signIn, phoneNetwork, discovered)` is pure, small and unit-tested. The client runs it before every connection attempt and whenever its inputs change. Trust levels:

- **Proven**: an https address with a certificate the phone trusts, or an internal address that discovery saw on this very link announcing the stored `uuid`.
- **Assumed**: the stored internal address of a server that has never announced a `uuid`, for example Docker without host networking or another VLAN. There is nothing better to know.
- **Unproven**: the stored internal http address of a server whose `uuid` is known but has not been seen on this link.

| Phone network | Server's `uuid` seen on this local link | Candidates in order |
|---|---|---|
| none | – | none, so `Offline` |
| internet only (cellular, or Wi-Fi that is not local) | – | external (Proven if https) |
| local link (Wi-Fi or Ethernet) | yes | internal https if one is stored (Proven); discovered address on the local link (Proven); external |
| local link | no, discovery has run 3 s | internal https (Proven); external; if there is no external: stored internal (Unproven) |
| local link, server never announced (`serverId == null`) | – | stored internal (Assumed); external |
| internet link is a VPN | – | as above. Cleartext to a local address through the VPN is allowed, because the tunnel encrypts it. mDNS does not cross VPNs, so such internal candidates are Assumed or Unproven |

Rules attached to the trust levels:
- An **Unproven** candidate is tried only when nothing better exists. It is only for a home server without an external address.
- If an Unproven candidate gets `auth_invalid`, it is "refused on this link" until the link changes, and "sign-in gone" is never concluded from it (§3.5).
- A different server at the same private address therefore costs one owner notification on *that* server, and our access token reaches a host that cannot reach our server. A server without an external address is not reachable from that network, so the token is of no use there.
- A server with an external address never gets an Unproven try.

Links:
- Internal candidates use `PhoneNetwork.local.socketFactory`, from `Network.getSocketFactory()`: "Any Socket created by this factory will have its traffic sent over this Network".
- So a home Wi-Fi network without internet still reaches the server while Android routes the default traffic over cellular.
- External candidates use the internet link.
- `:app` builds `PhoneNetwork` from `ConnectivityManager.registerNetworkCallback` for `TRANSPORT_WIFI` or `TRANSPORT_ETHERNET` without requiring `NET_CAPABILITY_INTERNET`, plus `registerDefaultNetworkCallback`. That needs `ACCESS_NETWORK_STATE`, a normal permission.

Switching triggers, all events and no polling:
1. **The phone network changes**: a link is gained, lost or changed. Lost: if the current candidate used it, close at once and reconnect with the next candidate, without waiting for a dead-socket timeout.
2. **Discovery sees the server** on the local link while the connection uses the external address.
3. **The connection drops**: the reconnect loop of the architecture decision re-runs `candidates` on every attempt.

**Upgrade (from external to a Proven internal address) is make-before-break**:
1. Open the new WebSocket on the internal link.
2. Wait for `auth_ok`.
3. Close the old connection.
4. Run the normal full sync on the new one.

The connection never leaves `Connected`, so no notice appears. A **downgrade** (the local link is lost) is break-then-make. It takes one reconnect, and the notice shows only if it lasts longer than the architecture's 1 s notice delay.

### 3.9 Plain http: the cleartext rules

The network security config cannot express address ranges: `domain-config` matches domains, and cleartext is off by default from API 28 on. So `base-config cleartextTrafficPermitted="true"` is required, and the real control is in code, in one place:

1. **Hosts.** An `http` `Address` exists only for local hosts:
   - IPv4: 10/8, 172.16/12, 192.168/16, 169.254/16, 127/8, and 100.64/10 (CGNAT, which Tailscale uses).
   - IPv6: fc00::/7, fe80::/10 and ::1.
   - Names: single-label names, `.local`, `.home.arpa`, `.internal`.
   - A name is resolved on the link first, and the connection is refused unless the resolved address is local.
   - `Address.parse` answers `NeedsHttps` for anything else.
2. **Links.** Cleartext only over a local link or a VPN, never over a cellular internet link. A CGNAT address on cellular is somebody else's network.
3. **Which server.** Cleartext only to a candidate that is Proven by discovery, Assumed, or Unproven under the restrictions of §3.8.
4. **The refresh token stays encrypted when it can.** It goes over cleartext only when no https candidate answers right now, for example when the server is LAN-only or the internet is down at home. The access token (30 minutes) travels over cleartext on every internal connection. That is the unavoidable price of a plain-http server, and the same as the user's own browser pays.
5. **The password stays encrypted when it can.** The sign-in page opens on the external https address when there is one (§3.2).
6. **The user can see it.** Settings shows the connection as cleartext ("unverschlüsselt", the glossary's German term) while it uses an http address. There is no question and no warning dialog.
7. **Certificates.** Trust anchors are `system` plus `user`, the companion app's setting. A user who runs their own CA installs it once, and their https works. An untrusted certificate (self-signed, not installed) is `CertificateNotTrusted`, and the app does not offer a bypass. On API 37, user anchors also switch off certificate transparency for those chains (security-config page). That is intended.

### 3.10 Entering an address

`Address.parse(text)`:
- Trims the text and lowercases the host.
- Accepts an optional scheme, an optional port, `[v6]` literals, and a trailing `/` or path (dropped, because Home Assistant does not run under a path).
- **No scheme, local host**: tries `http://h:8123`, `https://h:8123`, `https://h` and `http://h` in parallel. The first in that order that answers the preflight as Home Assistant wins.
- **No scheme, other host**: `https://h`, then `https://h:8123`.
- **With a port**: the given port only. Both schemes for a local host, https only for any other.
- **`http://` and a host that is not local**: `NeedsHttps`, and the copy says so.

All probes run in parallel with a 3 s timeout. Local probes use the local link, and the others use the internet link.

### 3.11 Permissions and manifest

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK" />          <!-- requested at runtime on API 37+ only -->
<uses-permission android:name="android.permission.CHANGE_WIFI_MULTICAST_STATE" />   <!-- MulticastLock before T extensions 7 -->
<queries><intent><action android:name="android.support.customtabs.action.CustomTabsService" /></intent></queries>
<application android:networkSecurityConfig="@xml/network_security_config" …>
  <activity android:name=".MainActivity" android:launchMode="singleTask" android:exported="true" …>
    <intent-filter>
      <action android:name="android.intent.action.VIEW" />
      <category android:name="android.intent.category.DEFAULT" />
      <category android:name="android.intent.category.BROWSABLE" />
      <data android:scheme="io.github.hazymorning.zuhause" android:path="/signed-in" />
    </intent-filter>
  </activity>
</application>
```

- **`singleTask`.** When the browser opens the scheme, Android routes it to the existing `MainActivity` and finishes the Custom Tab above it in the same task, which closes the tab. The alternative is a trampoline activity that restarts `MainActivity` with `FLAG_ACTIVITY_CLEAR_TOP`. It means one more activity, so it is not chosen.
- **When `ACCESS_LOCAL_NETWORK` is asked.** On API 37+, Connect asks before the first discovery, when the user taps the main action "Search" ("Suchen"). That is one system dialog. If it is denied, Connect offers entering an address. An external https address works without the permission, and a local one explains that the phone needs the permission. The reset counter for this permission allows asking again later.
- **Why not the NsdManager picker (Path A).** The picker grants access to one service without the broad permission. But it shows a system list instead of the app's own tile, it does not cover an entered or configured internal address, and the browser still needs its own access for the sign-in page. Using it would add a second pattern for local access.

### 3.12 What the user sees

1. **First start.** The Connect screen shows the server it found as one large tile with its home name, for example "Zuhause". On Android 17 it asks for the local network permission once, first.
2. **Sign-in.** A tap opens Home Assistant's own sign-in page in a tab over the app. The password manager offers the saved password. After "Log in" the tab closes, and the home builds itself.
3. **After that.** Nothing. The access token is refreshed silently, and the address follows the phone between home and away. Sign-in comes back only after 90 days without use, a sign-out, or the server revoking the sign-in.
4. **Settings.** Connection: the home name and how it is reached ("at home" or "away", and "unverschlüsselt" when it applies), and "Abmelden" (sign out).

The copy here is a draft; the copy pass owns the wording.

## 4. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "The app finds Home Assistant on the local network and shows it by name." | NsdManager on `_home-assistant._tcp`. The tile shows TXT `location_name` and is de-duplicated by `uuid` (§3.7). Measured: name and uuid come without signing in |
| "Entering an address always works." | Liberal parsing, both schemes and the default ports probed in parallel (§3.10). **Two exceptions, by design:** plain http to a host that is not local (`NeedsHttps`), and https with a certificate the phone does not trust and no installed CA. Both would mean sending a password unprotected or to an unverified party. I flag this as a deliberate deviation for the lead to accept or reject |
| "Internal and external address switch by themselves." | `candidates()` from the phone network, discovery on that link and the stored addresses. Network callbacks re-evaluate, and an upgrade is make-before-break (§3.8). No SSID, no setting, no location permission |
| "Sign-in uses Home Assistant's own flow." | Home Assistant's own authorize page, in the user's browser (RFC 8252 B.2). The app never sees the password |
| "Tokens are encrypted, refreshed, and revoked on sign-out." | Keystore AES-256-GCM on `noBackupFilesDir` (§3.4). Refresh 60 s before expiry, never retried when refused (§3.5). `/auth/revoke` with a pending revoke when offline (§3.6) |
| "No infrastructure from me. … loopback included (`http://127.0.0.1:<port>/`); a custom-scheme redirect is rejected unless the client-id page publishes it. Never use the official app's client id." | The client id and redirect are both `http://127.0.0.1:<port>/zuhause`, so Home Assistant fetches nothing (same netloc). The custom scheme is used only *after* Home Assistant, from our own listener to our own app, and Home Assistant never sees it. The official client id is not used |
| "Plain-http local instances must work, in the safest workable way." | §3.9: local hosts only, local link or VPN only, the server proven by its `uuid` where it announces one, the refresh token and password over https whenever an https address answers, and cleartext visible in Settings |
| "Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself." | The sign-in is decrypted off the main thread in parallel with showing the last known state. Address choice runs inside the architecture's reconnect loop. A network change triggers immediate re-evaluation, and an upgrade never shows the notice |
| "No analytics, no crash reporter, no third-party SDKs. The app talks only to the user's Home Assistant and the update address." | The app's own traffic goes to the server's addresses and to 127.0.0.1. The only added library is AndroidX `browser`. The Custom Tab is the user's own browser loading the user's own server |
| "A six-year-old can use it." | The child never sees sign-in or addresses. Whoever signs in does it once, with one permission dialog and one tap on a named tile. Nothing to configure |
| "Not in the beta: … multiple servers" | One `SignIn` slot. Discovery may list several servers, and the user picks one |

## 5. What it costs

**Code**, estimated in Kotlin lines without tests:

| Module | Part | Lines |
|---|---|---|
| `:ha-client` | `Address` (parse, locality, cleartext guard) | 110 |
| `:ha-client` | `SignIn`, `SignInRecord`, encode/decode | 60 |
| `:ha-client` | `startSignIn`, `SignInAttempt`, `LoopbackRedirect`, PKCE, code exchange | 170 |
| `:ha-client` | Refresh, revoke, pending revokes, outcome mapping | 110 |
| `:ha-client` | TXT parsing to `DiscoveredServer` | 40 |
| `:ha-client` | `candidates()`, trust rules, switch hooks in the run loop | 130 |
| `:ha-client` | Preflight and probes for entered addresses | 60 |
| `:app` | `Discovery` (both API paths, multicast lock) | 140 |
| `:app` | `phoneNetwork()` | 80 |
| `:app` | `SignInStore` and `SignInCipher` | 90 |
| `:app` | `openSignIn`, return intent, permission request | 70 |
| `:app` | Manifest and network security config | 30 |
| | **Total, before the Connect UI** | **about 1,100** |

**Tests**: about 250 lines in `:ha-client`, where the brief allows them ("the Home Assistant protocol (parsing, reconnect, token refresh)"):
- `AddressTest` (parsing, locality table, `NeedsHttps`);
- `CandidatesTest` (every row of §3.8);
- `SignInTest` (token endpoint answers and refresh outcomes from the recorded shapes in `flow.log`, never retrying a refusal);
- `LoopbackRedirectTest` (wrong state, wrong path, a stray connection, timeout, real sockets on 127.0.0.1).

**Dependencies**: `androidx.browser:browser:1.10.0` only, the newest stable per `maven-metadata.xml` (minSdk 23 since 1.10.0-alpha01). It is justified by `CustomTabsIntent` and `CustomTabsClient.getPackageName`, which also covers choosing between browsers. Everything else is platform or JDK: `ServerSocket`, `javax.crypto`, `AndroidKeyStore`, `NsdManager`, `ConnectivityManager` and `SecureRandom`. HTTP and WebSocket go through whatever the `:ha-client` transport decision picks. This option needs only one thing from it: a per-connection `SocketFactory` (OkHttp has `OkHttpClient.Builder.socketFactory`, and a hand-written client takes it as a parameter).

**Complexity**: moderate, and concentrated in two pure, testable functions, `Address.parse` and `candidates`, plus one socket loop. The Android-specific parts are thin adapters.

## 6. How it fails

| Situation | Behaviour |
|---|---|
| The user closes the tab without signing in | `MainActivity` resumes with no code. After a 500 ms grace the result is `Cancelled`, the port closes and Connect shows again |
| The browser ignores the return redirect | The code is already at the listener. The tab stays on Home Assistant's page until the user closes it, then the app is signed in. That costs one extra tap |
| The process dies while the tab is open (memory pressure) | The listener is gone. Home Assistant's redirect lands on "connection refused" in the tab, the app restarts on Connect, and the user signs in again. Nothing is half-stored |
| No Custom Tabs browser installed | Plain `ACTION_VIEW`, the same flow in the full browser. The return hop works the same |
| No browser at all | `openSignIn` catches `ActivityNotFoundException`, and Connect says a browser is needed. This is the one hard dependency on another app |
| A wrong password on Home Assistant's page | Home Assistant's own page handles it, and the app waits (up to 10 minutes) |
| Home Assistant 2026.9 or older | No PKCE: the parameter is ignored by the page and `code_verifier` by the server. Everything else is the same. The code is still single-use, bound to the client id, and valid for 10 minutes |
| The refresh token expired after 90 days unused, or was revoked in Home Assistant | A proven address answers `invalid_grant`, the sign-in is gone, and Connect shows with the server pre-selected |
| Internet down at home, Wi-Fi up | The internal candidate goes over the local link's socket factory. The refresh goes over cleartext only if no https candidate answers |
| A friend's Wi-Fi with the same subnet and their own Home Assistant | A server with an external address: discovery sees a different `uuid`, so the external address is used and nothing reaches the friend's server. A LAN-only server: one Unproven try, which costs one "Login attempt failed" on the friend's server; then "refused on this link" and the notice, with no sign-out |
| mDNS blocked at home (AP isolation, multicast filtering) | With an external address: external is used, which is correct but slower. Without: the stored internal address is used as Unproven after 3 s |
| The Keystore key is lost (restore, OEM bug) | Read failure means signed out, so Connect, one sign-in |
| A local-only user | The external address is dropped on the first `get_config` (missing key), so no doomed external attempts |

## 7. Risks and weaknesses

- **R1. The return hop is unverified in a real browser.** Whether Chrome, Samsung Internet and Firefox follow a `302` from `http://127.0.0.1` to a custom scheme in a Custom Tab, without a fresh user gesture, could not be tested here (no emulator). The navigation starts from the click on the page's sign-in button, and Home Assistant's page calls `location.assign` after an async fetch. If a browser blocks it, the cost is one tap (§6), not a failure. *Check in the emulator run and on a real phone.*
- **R2. The browser needs its own local network access.** This is the structural weakness of every external-browser sign-in. On Android 17 the Custom Tab runs in the browser's process with the *browser's* local network permission, not ours. Android's page says WebView traffic "will inherit permission state from the host app", but nothing comparable holds for a Custom Tab. For a LAN-only server the sign-in page at `http://192.168.x.y:8123` loads only if the browser has, or asks for, that permission. Mitigation: sign in over the external https address whenever one exists (§3.2). Otherwise the browser's own prompt is the user's second dialog, and I do not know what Chrome shows. *Check on Android 17 in the emulator run (the host appears as 10.0.2.2, a local address) and on a real phone.* An embedded WebView avoids this but breaks RFC 8252.
- **R3. Is loopback "local network"?** Android's page lists "Accepting an incoming TCP connection" as needing the permission, defines local network addresses only implicitly, and never mentions loopback. In the main path the app holds the permission anyway. In the external-only, permission-denied path the listener could be blocked. The self-connection before launch (§3.2 step 5) turns that into an immediate, explainable failure instead of a 10-minute wait. *Check on a real Android 17 phone.*
- **R4. Chrome's Local Network Access may tighten.** Today it gates fetches, subresources and subframes, and its scope list does not name top-level navigation. It covers "from a local website (e.g. intranet) to loopback" (Intent to Ship). Home Assistant's redirect is a top-level navigation and passes today. If Chrome extends the gate to top-level navigations, a prompt appears in the browser at the end of sign-in.
- **R5. Home Assistant's warning line.** "You're about to give http://127.0.0.1:43211/zuhause access to your Home Assistant instance" is shown as a yellow warning (`alert-type="warning"`), and it cannot be changed without a hosted client page. The `/zuhause` path is the only lever.
- **R6. Browser history.** Custom Tabs share the browser's history, so the redirect URL with `code` and `state` lands there. The code is single-use, already exchanged within a second, and with PKCE useless without the verifier. Ephemeral Custom Tabs (`androidx.browser` 1.9+) would avoid it, but they may also hide saved passwords. Not used until checked.
- **R7. `.local` and VLANs.** Servers in Docker bridge networks or on other VLANs announce nothing usable. They run as Assumed, so they work, but they get none of the uuid protection.
- **R8. The NsdManager zoo, API 29 to 37.** Two resolution paths, plus the multicast lock below T extensions 7. Known pain, so the companion app's serialisation is copied.
- **R9. `singleTask`.** It also means that tapping the launcher icon while the tab is open closes the tab, which cancels the sign-in. That is acceptable.
- **R10. Two deliberate exceptions to "Entering an address always works"** (§4).
- **R11. User CAs widen trust.** Any CA the user (or a device policy) installed can sign for the server's https address. That is the companion app's choice too, and the price of letting self-hosted CAs work.

## 8. Evidence

Prototype (Python, run inside a throwaway `ghcr.io/home-assistant/home-assistant:2026.11.3` container with a minimal configuration, removed afterwards; scripts in `prototype/`):

| Check | Result | Log |
|---|---|---|
| Loopback client id equal to the redirect, with `state` and PKCE S256 | Accepted. Code at the listener 302 ms after the password; code exchange `200`, `expires_in` 1800, `Cache-Control: no-store` | `flow.log` |
| Stray request with a wrong state during the wait | `400`, and the wait continued | `flow.log` |
| The same code a second time | `400 invalid_request` "Invalid code" | `flow.log` |
| Code exchange without, and with a wrong, `code_verifier` | `Code verifier required`; `invalid_grant` "Invalid code verifier" | `flow.log` |
| Redirect on another loopback port (with and without PKCE); custom-scheme redirect | `403 Invalid redirect URI` (after the password was accepted) | `flow.log` |
| `localhost` and `[::1]` client ids | Accepted. Not used (RFC 8252 §8.3) | `flow.log` |
| Client id with the path `/zuhause` | Accepted, and listed by Home Assistant under that client id | `client_id_path.log` |
| Refresh through the server's other address, then a WebSocket there | `200`, `auth_ok` | `flow.log` |
| Sign-in through one address, code exchange through the other | `200` | `cross_address.log` |
| Refresh with another client id, or without one | `400 invalid_request` | `flow.log` |
| Which refusals raise "Login attempt failed" | All four tried: refresh with the wrong client id, refresh without one, an unknown refresh token, a WebSocket `auth` with a bad access token | `flow.log` |
| Refresh token record | `type normal`, `expire_at` 90 days ahead, `client_name None` | `flow.log` |
| Revoke | `200`. An open WebSocket closed with 1000. A later refresh got `invalid_grant`. A second revoke also got `200` | `flow.log` |
| mDNS browse | Three servers in 87 ms, each with `location_name`, `uuid`, `version`, `internal_url`, `external_url`, host `<uuid>.local.`. Two lab instances share the name "Home" | `mdns.log` |
| `/.well-known/oauth-authorization-server` | `code_challenge_methods_supported: ["S256"]`, `revocation_endpoint` `/auth/revoke` | `flow.log` |

Not verifiable here (no emulator, no phone): R1 to R4, discovery timing on Wi-Fi, NsdManager behaviour per API level, and Keystore timing. The emulator run can cover R1 and R2 if the scenario drives Chrome through Home Assistant's sign-in page with UiAutomator on an API 37 image.

Sources: `sources.txt`, which has every line relied on:
- Home Assistant core 2026.11.3, read from the image, with SHA-256 equal to GitHub at that tag;
- the frontend 20261028.8 authorize page;
- the companion app;
- Android's pages on local network permission, NsdManager, background activity starts, network security config, `Network`, Keystore, `KeyGenParameterSpec`, the `security` release notes and Auto Backup;
- the AndroidX `browser` release notes and Maven metadata;
- Chrome's Auth Tab, Custom Tabs check and Local Network Access pages;
- RFC 8252.

## 9. Glossary additions this option needs

Added before use, per the glossary's rule:
- **Server id** (`ServerId`): the identifier the server announces in discovery (Home Assistant's instance `uuid`). It proves which server answers on a local network.
- **Phone network** (`PhoneNetwork`): the networks the phone can use right now, a local link (Wi-Fi or Ethernet) and the internet link (the default network).
- **Discovered server** (`DiscoveredServer`): a server found by discovery, with its server id, home name and addresses.
- **Sign-in attempt** (`SignInAttempt`): one sign-in in the browser, from opening the page to its result.
- **Pending revoke** (`PendingRevoke`): a refresh token that is still to be revoked after a sign-out without a connection.
- A convention sentence: encrypted files on disk are `snake_case.bin`.

Wire names (`client_id`, `redirect_uri`, `code_challenge`, `login_flow`) stay in `haclient.protocol`.

## 10. Open points and checks on a real phone

- **The two deliberate exceptions** to "Entering an address always works" (public http, an untrusted certificate). The lead decides whether to accept them.
- **The emulator run** (API 37, Chrome) should cover:
  - the Custom Tab sign-in against Home Assistant at 10.0.2.2:8123, including the return hop (R1);
  - which prompts appear for the browser's and the app's local network access (R2);
  - whether the listener needs the permission (R3).
- **On a real phone:**
  - discovery time on Wi-Fi;
  - the switch from external to internal when coming home;
  - Wi-Fi without internet;
  - Samsung Internet and Firefox as the default browser;
  - whether Chrome's "Always use secure connections" interrupts an http sign-in page.
- **Owned by the persistence decision:** whether sign-out keeps layout changes, keyed by server id.
