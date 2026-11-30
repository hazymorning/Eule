# Sign-in and connection, option 2: own-origin web view

Proposer 2 of 3, 2026-11-30. Angle: the smallest approach, with the fewest moving parts and the least code, that still meets every rule of the brief.
Evidence: `evidence/sign-in-and-connection/option-2/` (prototype, logs, `sources.txt` with the exact lines relied on). Renders of Home Assistant's page stay local and are not committed, because they show another app: `evidence/design/reference/sign-in-option-2/`.

## 0. In one paragraph

Connect finds the server with `NsdManager`, or takes an entered address. Sign-in is Home Assistant's own page, shown in a `WebView` inside the Connect screen. The client id and the redirect URI are the same URL on the server's own origin: `<origin>/<package name>`, for example `http://192.168.1.10:8123/io.github.hazymorning.zuhause`. Home Assistant 2026.11.3 accepts this pair without any hosted page. Because the redirect is on the page's own host, the frontend shows its plain login: there is no "You're about to give … access" warning and no "Keep me logged in" box. On success the page runs `document.location.assign(redirect?code=…&state=…)`. That is a navigation started by a script, so `WebViewClient.shouldOverrideUrlLoading` sees it and cancels it. The app takes the code and exchanges it, with a PKCE verifier, over OkHttp. Nothing listens on a port, no browser is involved, and no custom scheme or intent filter exists. The app stores one record in one file: the refresh token and the addresses, encrypted with AES-GCM under an Android Keystore key. The access token lives only in memory. Sign-out posts to `/auth/revoke`. Addresses switch by reachability: internal first while the phone is on Wi-Fi, Ethernet or a VPN, otherwise external. The app reconnects when the default network changes. Plain http is allowed only to addresses that resolve to local addresses, and only on such a network. A second OkHttp client with a local-only `Dns` enforces this. No dependency is added: WebView, NSD and Keystore are platform APIs, and OkHttp is already in the catalog.

## 1. What "smallest" means here, counted

| Part | This option | What it does not need |
|---|---|---|
| Sign-in surface | one `WebView` in an `AndroidView`, two `WebViewClient` callbacks | Custom Tab or browser, `androidx.browser`, a loopback `ServerSocket`, a deep-link intent filter, a hosted client page |
| Token storage | one Keystore AES key, one file `sign_in.json`, about 50 lines | `security-crypto` (deprecated, see 7.2), DataStore, a database |
| Discovery | one `NsdManager.discoverServices` and serial `resolveService` | a pure-Kotlin mDNS stack, location permission, SSID lists |
| Address switching | one ordering rule, one default-network callback | SSID matching (needs location), probing timers, polling |
| Cleartext | one manifest config, one `Dns` filter on a second OkHttp client | per-host trust prompts, a certificate UI |
| New permissions | `ACCESS_LOCAL_NETWORK` (runtime, Android 17+ only), `ACCESS_NETWORK_STATE`, `CHANGE_WIFI_MULTICAST_STATE` (both normal) | location, nearby Wi-Fi, notifications |

## 2. Mechanism

### 2.1 Connect, end to end

```
ConnectScreen
 1  Android 17+: ask once for ACCESS_LOCAL_NETWORK (system dialog). Lower versions: nothing.
 2  Discovery (NsdManager, _home-assistant._tcp) ──► list of Server(homeName, internal, external, id), shown by name
    or the address field ──► Address.parse(text) ──► check: GET <address>/auth/providers (no sign-in needed)
 3  SignInRequest = client.signInRequest(server, address, packageName)   // client id, state, PKCE pair, authorize URL
 4  ConnectSignIn (WebView) loads request.authorizeUrl ── Home Assistant's own page, own MFA steps, own errors
       shouldInterceptRequest:   another origin ─► empty 403 response (the page may only talk to the server)
       shouldOverrideUrlLoading: request.match(url) is Code ─► cancel (true), go to 5
                                 same origin ─► load (false); another origin ─► ACTION_VIEW in the user's browser (true)
 5  client.completeSignIn(request, code) ─► POST /auth/token (authorization_code, code, client_id, code_verifier)
 6  SignInStore.write(signIn) ─► sign_in.json (AES-GCM); access token stays in memory
 7  Home: the connection starts with the access token it already holds
```

### 2.2 The client id and redirect URI rule

```
origin   = scheme://host[:port] of the address the page is loaded from
clientId = if (host is an IP literal and not local by Home Assistant's rule) "http://127.0.0.1/$packageName"
           else "$origin/$packageName"
redirectUri = clientId
```

- **Why the same URL on the same origin.** `verify_redirect_uri` accepts a redirect with the client id's scheme and netloc and fetches nothing (`indieauth.py` L49-56). The probe completed sign-ins for an internal IP, `homeassistant.local`, an https name, a Tailscale IP and a public IP. A custom-scheme redirect got 403 "Invalid redirect URI" (`probe.log` §1). The official app's client id is never used.
- **Why a path, not the bare origin.** The frontend treats the redirect host equal to `location.host` as its "own instance" (`ha-authorize.ts` L292-297). In that case it shows no warning alert (L160-182). It shows "Keep me logged in" only when the client id equals the bare origin plus "/" (`ha-auth-flow.ts` L258-273). That box would do nothing for us, which would make it a dead control on our screen. With the package path, the box is gone and the warning is gone too. Renders: `authorize-app-en-GB.png` (clean) and `authorize-bare-en-GB.png` (with the box). In Home Assistant's profile the token is listed by its client id (`ha-refresh-tokens-card.ts` L70), so the owner can recognise it and remove it there.
- **Why the loopback fallback.** Home Assistant accepts a client id whose host is a non-local IP literal (such as a public IP, a Tailscale 100.64/10 address or a global IPv6 address) only when it equals the request netloc (`indieauth.py` L462-469). Sign-in through such an address works. A later refresh through any other address then fails with "Invalid client id" (`probe.log` §4). `127.0.0.1` is local by Home Assistant's rule, so a loopback client id refreshes from anywhere (probe §4). The cost is that this rare case shows Home Assistant's warning alert, naming `http://127.0.0.1/<package>` (`authorize-loopback-en-GB.png`). Domain names, `.local` names and private IPs never take this branch. The client id is stored with the sign-in and never changes afterwards, because every refresh must repeat it (`__init__.py` L459).
- **The package name comes from `Context.packageName` at run time.** No literal product name enters code.

### 2.3 The web view

`ConnectSignIn` is a composable step of `ConnectScreen`, not a destination of its own. The screens stay a closed set. It hosts `AndroidView { WebView(it) }`:

- Settings: `javaScriptEnabled = true` (the page is a Lit app; this needs `@SuppressLint("SetJavaScriptEnabled")` with the reason "the user's own sign-in page; other origins are refused"). `domStorageEnabled = true`, because the page uses web storage, which was unverified without it. `allowFileAccess = false`, `allowContentAccess = false`, `safeBrowsingEnabled = false`. There is no `addJavascriptInterface`, no `evaluateJavascript` and no injected CSS.
- Manifest `<meta-data>`: `android.webkit.WebView.EnableSafeBrowsing = false` and `android.webkit.WebView.MetricsOptOut = true`. Safe Browsing would send URL checks to Google, and metrics would upload diagnostics. Both break "the app talks only to the user's Home Assistant" (managing-webview doc). Safe Browsing is safe to drop because the view can load nothing but the server's origin.
- `shouldInterceptRequest`: any request whose origin is not the server's gets an empty 403 `WebResourceResponse`. In the stand-in every one of the 39 to 41 requests went to the server's origin and none went elsewhere (`webview-stand-in.log`).
- `shouldOverrideUrlLoading(view, request)`: `request.match(url)` returns `Code(code)` when the URL starts with `redirectUri + "?"` and its `state` equals ours. It returns `Mismatch` when the URL starts with `redirectUri` but the state is wrong; the app cancels and restarts the request. Otherwise the result is `Other`. For `Other`, the same origin loads (return `false`). Another origin ("Help" and "Forgot password?" both point to home-assistant.io) opens through `Intent.ACTION_VIEW` and returns `true`. The user chose to visit, and the app itself never contacts that host.
- `onReceivedSslError`: not overridden. The default cancels, as the doc requires. `onReceivedError` for the main frame shows Connect's error state. `onRenderProcessGone` drops the view and recreates it.
- After sign-in or cancel: `destroy()`, `CookieManager.removeAllCookies(null)` and `WebStorage.getInstance().deleteAllData()`.
- Back: `BackHandler` goes back in the view if it can, otherwise it leaves the sign-in step.
- Process death: `ConnectViewModel` keeps address, state and verifier in `SavedStateHandle`. On restore the authorize page loads again, and the user types the name and password again.
- If no system WebView exists, constructing `WebView` throws. The app catches this; on a missing package the exception is an `AndroidRuntimeException`, unverified. Connect then says that sign-in needs Android System WebView. The official app handles the same case (`onWebViewCreationFailed`).

### 2.4 Authorization code, PKCE, tokens

- The authorize URL is `<origin>/auth/authorize?response_type=code&client_id=<cid>&redirect_uri=<cid>&state=<s>&code_challenge=<c>&code_challenge_method=S256`. `state` is 16 random bytes in base64url. The verifier is 64 base64url characters, and the challenge is `base64url(SHA-256(verifier))` without padding. The frontend forwards the challenge (`ha-authorize.ts` L54-66). The server stores it and then insists on the verifier (`__init__.py` L356-381; probe §2: missing gives "Code verifier required", wrong gives "Invalid code verifier"). Everything that sees the redirect URL, including the WebView's own history, therefore holds a useless code. On servers older than about 2026.10, the challenge is presumably not forwarded and the verifier ignored, so sign-in still works there without this extra protection. PKCE arrived in core #181957 and frontend #54389; this is inferred from those pull requests and was not tested.
- Exchange: `POST <address>/auth/token`, form `grant_type=authorization_code&code=…&client_id=…&code_verifier=…`. It returns `access_token`, `refresh_token`, `expires_in: 1800` and `token_type: Bearer` (probe §2). **Any attempt consumes the code**, even a failed one (`__init__.py` L585, probe §2). So the exchange is sent once. If it fails, the page loads again.
- Refresh: `POST <current address>/auth/token`, form `grant_type=refresh_token&refresh_token=…&client_id=…`. It works through any address with the same client id (probe §3: through `ha.example.com` and `127.0.0.1`). The server sends no new refresh token, because there is no rotation, so the stored record does not change. When to refresh: before opening a connection, if the in-memory access token is missing or within 60 s of `expires_in`. Also once, on `auth_invalid`. Nothing else needs it. The server checks the access token only in the WebSocket's auth phase and closes an open connection only on revoke (`websocket_api/auth.py` L97-118; no expiry timer exists there). REST is only used for sign-in and images. The 90-day lifetime of the refresh token is extended by each refresh (`auth_store.py` L277-287), so a phone that reconnects at least once in 90 days never loses its sign-in.
- Outcomes: `200` gives a new access token. `400 invalid_grant` means the sign-in is gone: it was revoked in Home Assistant, unused for 90 days, or the user was deleted. The app returns to Connect, as the glossary row for `auth_invalid` already states. `403 access_denied` (a "local only" user on an external address, or an inactive user) skips that address. Network errors count as an unreachable address.

### 2.5 Storage of the sign-in

```kotlin
// :ha-client, public, @Serializable
public data class Server(val homeName: String, val internalAddress: Address?, val externalAddress: Address?, val id: String?)
public data class SignIn(val server: Server, val clientId: String, val refreshToken: String)

// :app
internal class SignInStore(private val file: AtomicFile) {   // filesDir/sign_in.json
    suspend fun read(): SignIn?        // Dispatchers.IO; any GeneralSecurityException or parse error -> delete file and key, null
    suspend fun write(signIn: SignIn)  // only at sign-in and when the server's addresses change
    suspend fun clear()                // file and key alias
}
```

- Key: `KeyGenerator.getInstance("AES", "AndroidKeyStore")` with `KeyGenParameterSpec.Builder("sign_in", PURPOSE_ENCRYPT or PURPOSE_DECRYPT).setBlockModes(GCM).setEncryptionPaddings(NONE).setKeySize(256)`. This is the doc's own example. There is no user-authentication requirement: the app must reconnect without asking a child for a PIN.
- File: `{"iv":"<base64>","ciphertext":"<base64>"}` from `Cipher "AES/GCM/NoPadding"` over the JSON of `SignIn`. It is written through `AtomicFile`. Keystore calls stay off the main thread, as the doc advises.
- Backup: nothing is excluded. A restored file cannot be decrypted, because the key never leaves the original phone. `read()` therefore returns null and the new phone shows Connect, while layout changes still restore. No backup rules file is needed.
- Only the refresh token is secret at rest. The access token never touches disk.

### 2.6 Sign-out

`Settings → Sign out` stops the connection loop first. The server closes the socket itself on revoke (`websocket_api/auth.py` L117-118; probe §5: close 1000 within 1 ms), and that close must not count as a loss. The app then posts `POST <address>/auth/revoke` with `token=<refresh token>`, trying the address order with a 5 s timeout. The endpoint always answers 200 (`__init__.py` L235-262, RFC 7009). After the revoke, a refresh gets `invalid_grant` and the old access token gets `auth_invalid` (probe §5). On 200: `SignInStore.clear()`, the last known state is dropped, and the app goes to Connect. If no address answers, Settings says so and offers one action: sign out on this phone only. The token then stays listed in Home Assistant's profile under its client id until the owner removes it there, or until 90 days pass without use. This is the only path on which the brief's "revoked on sign-out" is not met, and the copy says so.

### 2.7 Discovery

- In `:app`, class `Discovery`: `nsdManager.discoverServices("_home-assistant._tcp", PROTOCOL_DNS_SD, listener)`. Each found service is resolved with `resolveService`, one at a time, because older stacks refuse parallel resolves. A `WifiManager.MulticastLock` is held while browsing; the doc requires it before T extensions 7. Discovery stops when Connect is left.
- `resolveService` and `NsdServiceInfo.getHost` are deprecated since API 34. Their replacements need API 34 or T extensions 22. One `@Suppress("DEPRECATION")` on the resolve function states the reason: one path for API 29 and up. The doc's worry about stale results does not apply, because reachability decides from here on.
- `:ha-client` turns the announcement into a `Server`, so that Home Assistant's TXT keys stay inside it. `homeName` is the service name, which is the server's `location_name` (`zeroconf/__init__.py` L252-288). `internalAddress` is TXT `internal_url`, which the server fills with the configured URL or its own IP-based URL, or else `http://<host>:<port>`. `externalAddress` is TXT `external_url` (the configured URL or the Nabu Casa URL) or null. `id` is TXT `uuid`. Live check: `discovery.log` (configured probe) and `discovery-tidy.log` (unconfigured tidy, read-only: `internal_url=http://172.17.0.2:8123`, `external_url=` empty, name "Home").
- Android 17 (API 37): `NsdManager`, `.local` names and every LAN connection need `ACCESS_LOCAL_NETWORK`, a runtime permission in the Nearby devices group. WebView traffic inherits the app's grant. Connect requests the permission before discovery. If the user denies it, entering an external address still works. Local addresses are not tried, because a denied TCP connection only times out. A notice offers to ask again: the platform resets the denial counter for this permission. The system picker (`FLAG_SHOW_PICKER`) would avoid the permission for one picked service. It does not cover an entered local address, so it would be a second path, not a replacement.

### 2.8 Entering an address

`Address.parse(text)` accepts `http(s)://host[:port][/…]`, `host:port`, or a bare host or IP. It keeps scheme, host and port and drops any path. With no scheme, a local host (see 2.10) gets `http://` with port 8123 and any other host gets `https://`. `check(address)` then sends `GET /auth/providers`, which needs no sign-in, and classifies the result:
- 200 with a provider list: Home Assistant. Continue.
- 400 `onboarding_required`: "Finish setting up Home Assistant first".
- TLS failure: "This address's certificate is not trusted".
- Not JSON: "This isn't Home Assistant".
- Unreachable: "Can't reach this address".
- Plain http to a host that does not resolve to local addresses: refused with the reason. This is the one deliberate exception to "always works", see 2.10.

An entered local address becomes the internal address. Anything else becomes the external address.

### 2.9 Internal and external switch by themselves

- **Learning.** At Connect, addresses come from discovery (both) or from the entered address (one). After every `auth_ok`, `get_config` adds `internal_url` and `external_url` when set (probe §5: `http://192.168.1.10:8123`, `https://ha.example.com`). If the internal address is unknown, or fails while the phone is on a local network, one discovery pass of at most 3 s runs, at most once per network change. It matches the server by `id`, or by TXT `external_url` equal to our external address, and takes its `internal_url`. This also repairs an internal IP that DHCP changed. The record is rewritten only when an address actually changed.
- **Order.** The phone is on a local network when its default network has `TRANSPORT_WIFI`, `TRANSPORT_ETHERNET` or `TRANSPORT_VPN`. Then the order is `[internal, external]`, otherwise `[external]`. Internal attempts time out after 3 s, external ones after 10 s. On Android 17 without the permission, internal is skipped.
- **Triggers.** All of these are events; there are no timers:
  1. `registerDefaultNetworkCallback`: a new default network, or a transport change, reconnects at once if the preferred address differs from the one in use. Coming home joins Wi-Fi, so the app moves to the internal address. Leaving home loses Wi-Fi; the system terminates the old sockets and the app moves to the external address.
  2. The connection is lost (WebSocket failure, OkHttp ping timeout, server close): the connection becomes Reconnecting and retries the order after 1, 2, 4, 8, 16 and then every 30 s, with ±20 % jitter. The delay resets on a network change and on return to the foreground.
  3. The app returns to the foreground while not Connected: try now.
- Liveness: OkHttp `pingInterval(20 s)`. The server also pings every 55 s (`websocket_api/http.py` L103).
- The screen never changes on a switch. The last known state stays and the notice follows `Connection`. When a notice appears during a planned switch is the architecture decision's call.

### 2.10 Plain http, the safest workable way

1. **Only to local addresses.** The cleartext OkHttp client (`base.newBuilder().dns(LocalOnlyDns)`) resolves the host and keeps only local addresses: 10/8, 172.16/12, 192.168/16, 100.64/10, 169.254/16, 127/8, fc00::/7, fe80::/10 and ::1. If none remain, it throws `UnknownHostException`. The https client has no `ConnectionSpec.CLEARTEXT`, so OkHttp refuses http on it. Neither client follows an https-to-http redirect (`followSslRedirects(false)`). Before the web view loads an http page, the same check runs. 100.64/10 is included beyond Home Assistant's own `is_local`: it is not routed on the internet, and Tailscale uses it.
2. **Only on a local network.** The phone must be on Wi-Fi, Ethernet or a VPN. On cellular a private IP may belong to the carrier, so the internal address is skipped there.
3. **The platform allows it, the code restricts it.** `res/xml/network_security_config.xml` sets `<base-config cleartextTrafficPermitted="true">` with system trust anchors, because the user's IP cannot be listed at build time: domain rules hold names, not ranges. WebView honours this config for targets 26 and up, and so does OkHttp. Lint's `InsecureBaseConfiguration` needs `tools:ignore` with that reason. The Android 17 implicit localhost rule changes nothing here.
4. **Said once, calmly.** Connect shows that the connection is unencrypted when the address is http. It is one line; the design phase writes the copy. There is no dialog.
5. **Not offered:** trusting self-signed certificates. A user-CA trust anchor would turn certificate transparency off for every https connection, Nabu Casa included, because the config is global. A self-signed local server is reached through its http internal address instead.

The residual risk is honest. On a foreign Wi-Fi that reuses the home subnet, a host at the internal IP and port could receive the access token, which lives 30 minutes. If it then answered `/auth/token`, it could also get the refresh token. Without location permission the app cannot tell home Wi-Fi from another Wi-Fi with the same addresses. The official app solves this with SSID lists and location permission, which this option deliberately omits.

### 2.11 Where the code lives

| Module | Contents | Approx. lines |
|---|---|---|
| `:ha-client` (pure Kotlin, OkHttp) | `Address` (parse, local check, cleartext rule) 60; `Server`, `SignIn` 20; `SignInRequest` (URL, state, PKCE, `match`) 45; token exchange, refresh and revoke with `TokenJson` 60; `Server.fromAnnouncement` (TXT keys) 25; address order and reconnect triggers on top of the WebSocket loop 60; `LocalOnlyDns` 15 | ~285 |
| `:app` | `SignInStore` 55; `Discovery` 70; `ConnectSignIn` (web view, clients) 80; local network watcher (default network callback to `Flow<Boolean>`) 35; permission request 15 | ~255 |
| resources | manifest (3 permissions, 2 meta-data, NSC reference), `network_security_config.xml` | ~25 |
| tests (`:ha-client`, pure) | `SignInRequestTest` (redirect matching, state mismatch, loopback branch), `AddressTest` (parse, local ranges, cleartext refusal), refresh-on-`auth_invalid` and `invalid_grant` to signed out, address order per network | ~120 |

That makes about 565 lines of app code and 120 of tests, with no new dependency. The public surface of `:ha-client` grows by `Address`, `Server`, `SignIn`, `SignInRequest`, `signInRequest()`, `completeSignIn()`, `signOut()`, `Server.fromAnnouncement()` and a `Flow<Boolean>` input for the local network.

## 3. How each quoted rule is met

| Rule (verbatim) | How |
|---|---|
| "The app finds Home Assistant on the local network and shows it by name." | `NsdManager` browse of `_home-assistant._tcp`. The service name is the server's `location_name` (2.7). Android 17 needs the one runtime permission. |
| "Entering an address always works." | `Address.parse` plus the `/auth/providers` check, with a specific message for every failure (2.8). The one refusal is plain http to a non-local host: the brief asks for local plain http only, and the safest reading refuses the rest. |
| "Internal and external address switch by themselves." | Learned from discovery and `get_config`, ordered by network transport, switched on default-network events and on loss (2.9). There is no setting and no SSID list. |
| "Sign-in uses Home Assistant's own flow." | Home Assistant's own `/auth/authorize` page, MFA steps and errors, in its own language (renders en-GB and de-DE). The app never sees a form field. |
| "Tokens are encrypted, refreshed, and revoked on sign-out." | AES-256-GCM under a non-exportable Keystore key (2.5). Refresh before connecting and on `auth_invalid` (2.4). `/auth/revoke` on sign-out, with a visible fallback when the server cannot be reached (2.6). |
| "No infrastructure from me. … client id and redirect on the same host … Never use the official app's client id." | The client id and redirect are on the server's own origin, or on loopback. Nothing is hosted or fetched (probe §1). The official ids are not used. |
| "Plain-http local instances must work, in the safest workable way." | Five rules in 2.10: local addresses only, local networks only, no downgrade redirects, an honest note, and no certificate exceptions. |
| "Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself." | `SignInStore.read()` runs off the main thread while the last known state is already drawn. Loss leads to Reconnecting with backoff and event triggers (2.9). The screen is not touched. |
| "No analytics, no crash reporter, no third-party SDKs. The app talks only to the user's Home Assistant and the update address." | Safe Browsing and WebView metrics are off. Requests to other origins are refused, and off-origin links go to the user's browser. Nothing new is added. |
| "A six-year-old can use it." | A child never signs in. After sign-in nothing ever asks again: no PIN on the key, no prompts on switching. |
| "Not in the beta: … multiple servers" | One `SignIn` and one file. Discovery may list several servers, and the user picks one. |

## 4. What it costs

- **Code:** about 565 lines plus 120 of tests (2.11). One `@Suppress("DEPRECATION")` (NSD), one `@SuppressLint("SetJavaScriptEnabled")` and one `tools:ignore="InsecureBaseConfiguration"`, each with its reason.
- **Complexity:** sign-in consists of one screen step and two callbacks. The longest-lived state is one immutable record. Every network decision is a pure function of `(Server, onLocalNetwork, permission)`, so it can be tested without Android.
- **Permissions:** one runtime prompt, and only on Android 17 and up. On Android 17 it is needed by every option that touches the LAN.
- **Run time:** the web view process exists only during sign-in. Decryption costs one Keystore call at cold start, off the main thread.
- **Emulator run:** this removes the open question in `decisions/device-run.md` §3, whether the image has a browser, because the system WebView is part of the image. The scenario must grant `ACCESS_LOCAL_NETWORK` (through `UiAutomation.grantRuntimePermission` or by tapping Allow), because `10.0.2.2` is a private address on an API 37 image. UiAutomator reaches the page's fields through the web view's accessibility tree; the fields carry the labels "Username" and "Password". This is unverified on the emulator.

## 5. How it fails

| Situation | What happens |
|---|---|
| Wrong password, MFA, locked user | Home Assistant's page handles it in place. The app sees nothing until a code arrives. |
| User presses back | The view goes back, or the app leaves sign-in for the Connect list. No server state is left behind: the flow expires on its own. |
| Exchange fails (network) | The code is consumed. The page loads again and the user signs in again. |
| No system WebView | Connect says that sign-in needs Android System WebView. |
| Web view renderer killed | The view is recreated and the page loads again. |
| Process death during sign-in | The page loads again with the same state and verifier. Typed text is lost. |
| Android 17, permission denied | Local addresses are skipped and the external one is used if it exists. A notice offers to ask again. |
| `.local` name does not resolve (VPN or cellular excluded by the resolver, or an old resolver) | The internal attempt fails fast and the order moves on. An entered `.local` address gets "Can't reach this address". The discovered IP-based `internal_url` avoids the case. |
| DHCP moved the server | Internal fails on a local network, and one discovery pass repairs the address by `id`. |
| Refresh token revoked in Home Assistant, or 90 days unused | `invalid_grant`, then Connect with a calm reason. |
| Local-only user away from home | The external address gets 403 and is skipped. The notice stays until the phone is home. |
| Decryption fails (restore to a new phone, Keystore reset) | Treated as no sign-in: the file and key are deleted and Connect shows. |
| Sign-out while unreachable | "Sign out on this phone only", with the consequence stated (2.6). |
| Public IP or Tailscale IP as the sign-in address | The loopback client id applies, and Home Assistant's warning alert shows once (2.2). |

## 6. Weaknesses, plainly

1. **RFC 8252 §8.12 says native apps "MUST NOT use embedded user-agents".** An app hosting the page could read the password. This app does not: it has no JavaScript bridge and injects nothing. A reviewer can only take that on trust from the code, not from the platform. The extra power over a browser flow is the password itself, since the refresh token gives full API access either way. Home Assistant's own Android app signs in the same way (`ConnectionViewModel.kt`), and Home Assistant does not block web views (the stand-in used a WebView user agent). The risk that it starts blocking them is low, but it is not zero.
2. **No address bar and no certificate indicator.** The user cannot see where the password goes. The app pins the origin to the address the user chose or found, but that is the app's promise, not something visible.
3. **Home Assistant's look inside our app.** The page brings its own logo, its "Welcome home!" with an exclamation mark, its type and its colours. That is the brief's "Home Assistant's own flow", but it is a visible style break that a critic may flag. Restyling it would be fragile and is not proposed.
4. **The access token can leak on a foreign Wi-Fi that reuses the home subnet** (2.10). Closing this needs SSID binding and location permission.
5. **Safe Browsing is off,** against Google's recommendation. This is justified only because the view cannot leave the server's origin.
6. **Password managers.** Autofill works in WebView in general, and the fields carry `autocomplete="username"` and `"current-password"`. Passkeys in a web view would need extra opt-in work. The probe instance offered username and password only.
7. **A deprecated NSD path** is used on every API level, for one code path instead of two.
8. **Process death during sign-in loses typed text.**
9. **Self-signed https local servers are refused** (2.10, rule 5).

## 7. Evidence

### 7.1 Prototype (cheap, no Gradle)

A throwaway Home Assistant 2026.11.3 container (`prototype/probe-configuration.yaml`, internal and external URLs set, onboarded with a test owner) was probed. The Host header played each address. It was removed afterwards. The tidy instance was only sent one mDNS query.

- `probe.log`:
  - §1: sign-in completes for an own-origin client id and redirect on an internal IP, `.local`, https name, Tailscale IP and public IP, and for loopback. A non-local IP literal that is not the request netloc gives 400. A custom scheme gives 403.
  - §2: PKCE is enforced, and failed exchanges burn the code.
  - §3: refresh works through other addresses with the same client id. Another client id gives 400.
  - §4: a Tailscale-IP client id cannot refresh through the internal address, and the loopback client id can.
  - §5: `get_config` returns internal and external URLs, and the token is listed under our client id with `expire_at` 90 days out. Revoke closes the open WebSocket (close 1000, 1 ms). Refresh then gets `invalid_grant` and the old access token gets `auth_invalid`.
- `webview-stand-in.log`: real Chromium 158 (WebView's engine) at a 412 × 915 phone viewport with a WebView user agent, driven over DevTools. The two callbacks are played by pausing every request: off-origin requests are refused and the redirect navigation is cancelled. Result for all four variants: the redirect arrives as a `GET` `Document` navigation with initiator `script`, which is exactly the case `shouldOverrideUrlLoading` documents. The state matches, all 39 to 41 requests go to the server's origin, the exchange with the verifier succeeds, the WebSocket returns `auth_ok`, and revoke returns 200. Page text per variant:
  - own-origin path: no alert and no checkbox.
  - bare origin: "Keep me logged in".
  - loopback: the warning alert.
  - German and dark: "Willkommen zuhause!", "Anmelden".
- `discovery.log`, `discovery-tidy.log`: one RFC 6762 one-shot browse each, showing the service name, SRV, A and TXT exactly as `NsdManager` receives them.
- Not prototyped: the Android side itself (Keystore, NSD, the real `WebViewClient`), because no emulator exists here. Those calls are documented platform APIs (`sources.txt`) and go on the real-phone list.

### 7.2 Sources

All links, with the lines relied on, are in `evidence/sign-in-and-connection/option-2/sources.txt`. The main ones:
- Home Assistant 2026.11.3: `components/auth/indieauth.py`, `login_flow.py`, `__init__.py`, `auth/const.py`, `auth/auth_store.py`, `util/network.py`, `components/zeroconf/__init__.py`, `components/websocket_api/auth.py` and `http.py`.
- Frontend 20261028.8: `src/auth/ha-authorize.ts`, `ha-auth-flow.ts`, `src/data/auth.ts`, `src/panels/profile/ha-refresh-tokens-card.ts`.
- Android: `WebViewClient`; Managing WebView (Safe Browsing and metrics opt-outs); `NetworkSecurityPolicy` (WebView honours cleartext rules for targets 26+); Network security configuration (base-config cleartext, CT on by default for API 37); Local network permission (Android 17, WebView inherits it); `NsdManager` and `NsdServiceInfo`; DNS resolver `.local` support; Reading network state (default-network callback, old sockets terminated); Keystore and `KeyGenParameterSpec` (AES-GCM example); AndroidX Security release notes (security-crypto deprecated "in favour of existing platform APIs and direct use of Android Keystore").
- OkHttp 5.5.1: cleartext checks in `RealRoutePlanner` and `AndroidPlatform`, and `Dns`.
- RFC 8252 §8.12.
- Precedent: home-assistant/android `ConnectionViewModel.kt`.

## 8. Open points

- **Check on a real phone:**
  - whether the web view needs `domStorageEnabled`;
  - whether the web view follows the app's dark theme (the page itself does, see the render);
  - whether autofill fills the page;
  - `.local` resolution through `InetAddress` and inside the web view;
  - the permission prompt and the deny path on Android 17;
  - whether a Tailscale 100.64/10 address counts as "local network" for the permission;
  - discovery on real Wi-Fi with an Android 10 to 12 phone (multicast lock);
  - the switch timing when leaving and entering Wi-Fi.
- **Glossary:**
  - Add **Local network** (`isOnLocalNetwork`): the phone's default network is Wi-Fi, Ethernet or a VPN, so the internal address may be tried. Forbidden: LAN, home network (for this), intranet.
  - Add **`ConnectSignIn`**, the web-view step of `ConnectScreen`, following the screen-prefix rule.
  - "Client id", "redirect URI" and "PKCE" stay inside `:ha-client`.
- **For the architecture decision:** this option assumes one connection loop in `:ha-client` that takes an address order and a `Flow<Boolean>` for the local network. When the notice shows during a planned switch is decided there.
- **For `decisions/device-run.md` §3:** scenarios must grant `ACCESS_LOCAL_NETWORK` on the API 37 image. A browser in the image is no longer needed.
