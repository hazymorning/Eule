# Decision: sign-in and connection

Recorded 2026-12-01. Inputs: `work/sign-in-and-connection/option-1.md` (Custom Tab and loopback listener), `option-2.md` (own-origin web view), `option-3.md` (native login flow), `comparison.md` (favourite: a combination), `challenge.md` (the case against it), and the re-checks in "Evidence" below. Binding for `:ha-client` and the `connect`, `settings` and root packages of `:app`.

## Decision

Sign-in shows **Home Assistant's own sign-in page in a web view inside Connect** (`ConnectSignIn`). The page goes through the documented `/auth/authorize` path with PKCE S256. The client id and redirect are both `<origin>/<packageName>` on the server's own origin, so no hosted page is needed. The one exception is a non-local IP literal, which uses `http://127.0.0.1/<packageName>`. The redirect is caught in `shouldOverrideUrlLoading`, and the view may load nothing but that origin.

The page opens on an address the app has already resolved and checked:
- At home, the server's internal address, as a private IP literal for http (never the cloud address).
- Away, its external https address.

During an internal sign-in the process is bound to the home network.

The access token and refresh token are stored together in one AES-256-GCM record under an Android Keystore key, in `noBackupFilesDir`. The access token is refreshed lazily on the address the connection is about to use. On sign-out the tokens are revoked at once or, if the server cannot be reached, later through a stored revocation.

The server is found through `NsdManager`, shown by its home name, and identified by its announced uuid. On Android 17 this rests on one `ACCESS_LOCAL_NETWORK` grant (the platform's Path B).

The address switches by itself, driven by events:
- A pure `candidates()` function ranks Proven, Assumed and Unproven addresses.
- Internal connections run on the home `Network`'s own sockets.
- Coming home connects before it disconnects.

Plain http is allowed only to local addresses on local routes, checked on every resolved address. Settings says "unverschlüsselt" when it applies.

## Why

- **It is the only browser-page variant that works on Android 17 with a single grant.** Web view traffic "will inherit permission state from the host app". A Custom Tab is another app with its own grant (local network permission page, quoted below).
- **It is Home Assistant's own flow on its documented path.** MFA, trusted networks, custom auth providers, wrong-password handling and the IP ban stay Home Assistant's, so we add no copy or states for them. The auth API docs say: "Send the user to `/auth/authorize`", and "Use PKCE whenever you can, and always in a native app".
- **The own-origin client id with a path** shows neither Home Assistant's warning alert nor its "Keep me logged in" box. That box would be a dead control on our screen. This is frontend `ha-authorize.ts` lines 160–182 and 292–296, and `ha-auth-flow.ts` line 260, at tag 20261028.8.
- **Proving home by the announced uuid** needs no SSID, no location permission and no setup. That fits "a six-year-old can use it". Per-network sockets keep a home Wi-Fi without internet working.
- **It is the smallest of the three:**

  | Option | Lines without the Connect UI | New dependencies |
  |---|---|---|
  | Web view (this decision) | about 1,000 | none |
  | Custom Tab | about 1,100 | `androidx.browser` plus a listener |
  | Native flow | about 1,850 | none |

  The web view is also the one the CI emulator can drive.

## What the challenge changed

I weighed each point of `challenge.md` against the source. All six hold. The favourite stays, amended as follows. One further change of my own follows from the challenge's A4.

| Point | Verdict | Check | Change |
|---|---|---|---|
| A1: signing in on the external https address at home locks out local-only and trusted-networks users | **Right** | `zeroconf/__init__.py` (2026.11.3, read in the tidy container) sets TXT `external_url = get_url(hass, allow_internal=False)`, which falls back to the cloud address. `auth/__init__.py` lines 393 and 464 refuse local-only users on token exchange and refresh. `trusted_networks.py` `async_validate_refresh_token` checks the remote IP | Sign in on the internal address whenever the server is reachable at home. Use the external address only when it is not (S5.1) |
| A2: the cleartext policy cannot reach the web view's own requests | **Right** | `WebResourceRequest` exposes no body. The web view resolves names itself | For http, the page origin is the private IP literal that `:ha-client` resolved and checked. `.local` names are replaced by their literal (S5.1). Verified: `indieauth._parse_client_id` returns early for any `is_local` IP, whatever the request host is (`indieauth.py` lines 392–475 in 2026.11.3). `probe.log` §3: a refresh through another address with that client id gets 200 |
| A3: the web view does not follow the home network | **Right, with an unproven remedy** | `bindProcessToNetwork`: "All Sockets created in the future (and not explicitly bound via a bound SocketFactory …) will be bound to network. All host name resolutions will be limited to network as well". The page says nothing about the web view | Bind during an internal sign-in, and release on every exit (S5.5). Proven on the emulator first. If the web view ignores the binding, this becomes a stated limit (Risks R2) |
| A4: storing the access token does not keep the refresh token off the Wi-Fi | **Right, and it goes further** | `auth/long_lived_access_token` carries only `ws_require_user()` (`auth/__init__.py` lines 636–665), so any user's access token can mint a long-lived access token. An access token sniffed off a plain-http Wi-Fi is therefore as valuable as the refresh token | The comparison's "refresh over https first" protects nothing once the access token has crossed in cleartext. It also costs a cloud round trip, and a counted 403 for every home-only user. **Dropped.** The refresh goes to the address the connection is about to use (S7). The record states the real limit (R4) |
| A5: clearing web storage does not cover service workers | **Right** | `WebStorage.deleteAllData` names only the JavaScript storage APIs | Clearing is hygiene, not a guarantee. The service-worker claim is gone (S5.4) |
| A6: no home name before the permission | **Right** | The local network page lists `NsdManager` as gated. The permission is in the `NEARBY_DEVICES` group | On Android 17, Connect starts with one action. The list follows the system dialog (S2) |

Also changed from the comparison:
- The stored files keep the glossary's `snake_case.json` form, as JSON that wraps the ciphertext, so no glossary rule changes.
- The 600 ms candidate race is **not built**. Candidates are tried in order (S9.3). A race is added only if real phones show a slow fallback, and only with a recorded change.

## Alternatives and why not

- **Option 1: Custom Tab with a loopback listener.**
  - On Android 17 the user's browser needs its own local network grant for a home-only http server. The app does not control that grant (comparison §3).
  - An incoming connection to the listener may itself need the permission. The local network page's table says "Accepting an incoming TCP connection: yes".
  - The page shows Home Assistant's yellow warning naming `http://127.0.0.1:<port>/…`.
  - The return hop depends on each browser's gesture rules.
  - None of this can be tested in CI.
  - Its one real advantage is that the app never sees the password. That is worth less than it looks: Home Assistant tokens carry no scopes, and any access token can mint a long-lived access token (A4).
- **Option 3: native login flow.**
  - It builds on `/auth/login_flow`, an endpoint that Home Assistant does not document for apps.
  - A new step type or a custom auth provider blocks sign-in until the app is updated.
  - It costs about 1,300 more lines, about 40 strings, and the largest state set in the app.
  - Its picker advantage disappears, because ongoing discovery for the address proof needs Path B anyway: "required for complex use cases like home automation".
  - It remains the known fallback if Home Assistant ever blocks web views.
- **Option 2's connection handling.** It follows only the default network, so a home Wi-Fi without internet loses the internal address. It has no address proof, so the access token reaches any host at the internal IP on a foreign Wi-Fi.
- **Android 17 picker (Path A).** It grants one service but not the ongoing discovery that proves home. A per-service grant is not documented to reach a web view, and it would be a second pattern for local access.
- **SSID binding.** It needs the location permission and a setting, against "a six-year-old can use it".
- **Polling.** Ruled out by "No polling".
- **A hybrid sign-in** (native username and password, web view for the rest). Two patterns for one concern.
- **Trusting self-signed certificates on first use.** A child cannot judge a fingerprint. User CAs are trusted instead (S11).

## Evidence

**Home Assistant 2026.11.3 source**, read in the running `home-assistant-tidy` container under `/usr/src/homeassistant/homeassistant/`; the same code is at tag 2026.11.3 on https://github.com/home-assistant/core:
- `components/auth/indieauth.py` `_parse_client_id`: "We are going to allow any internal network IP to be used inside a client id". A non-local IP only when it equals the request netloc.
- `util/network.py`: `is_local` means loopback, private (10/8, 172.16/12, 192.168/16, fc00::/7) or link-local (169.254/16, fe80::/10). 100.64/10 is not local.
- `components/zeroconf/__init__.py` lines 250–292: TXT keys `location_name`, `uuid`, `version`, `external_url`, `internal_url`, `base_url`. The server target is `<uuid>.local.`.
- `components/network/websocket.py` lines 69–101: `network/url` returns `internal`, `external` and `cloud`. It has no `require_admin`; only the adapter commands have it.
- `components/websocket_api/commands.py` lines 714–715: `if connection.user.local_only: config.pop(CONF_EXTERNAL_URL)`.
- `components/auth/__init__.py`:
  - lines 368, 389, 393, 456, 459 and 464: `invalid_grant`, `access_denied`, `refresh_token.client_id != client_id`;
  - lines 235–262: `RevokeTokenView`, with `requires_auth = False`;
  - lines 636–665: long-lived access tokens for any user.
- `auth/const.py`: `ACCESS_TOKEN_EXPIRATION = 30 min`, `REFRESH_TOKEN_EXPIRATION = 90 days`.
- `components/auth/login_flow.py` lines 200–205: `400 onboarding_required`.

**Live tidy instance, read-only, 2026-12-01.** `GET /auth/providers` returned `{"providers":[{"name":"Home Assistant Local","id":null,"type":"homeassistant"}],"preselect_remember_me":true}`. `network/url` returned `{"internal":"http://172.17.0.2:8123","external":null,"cloud":null}`. `get_config` returned `location_name "Maple House"` and version 2026.11.3. Log: `/tmp/zuhause/sign-in-decision/probe.log` (scratch).

**Home Assistant frontend 20261028.8** (via `comparison.md` §3 and `challenge.md`): `src/auth/ha-authorize.ts` lines 160–182 and 292–296, `ha-auth-flow.ts` lines 260 and about 399–403, `src/data/auth.ts` lines 89–112 (`document.location.assign`).

**Android, read 2026-12-01:**
- https://developer.android.com/privacy-and-security/local-network-permission:
  - "Traffic originating from Android Webviews … will inherit permission state from the host app";
  - `NsdManager` is affected, and so is `.local` resolution;
  - the `NEARBY_DEVICES` group;
  - Path B "required for complex use cases like home automation";
  - the reset counter;
  - blocked TCP "will typically result in a timeout error".
- https://developer.android.com/reference/android/net/ConnectivityManager#bindProcessToNetwork(android.net.Network): the text quoted under A3. It has no note about the web view.
- https://developer.android.com/reference/android/net/nsd/NsdManager:
  - `registerServiceInfoCallback(DiscoveryRequest…)` from "T extensions 22 (which covers all Android 14+ devices)";
  - `registerServiceInfoCallback(NsdServiceInfo…)` from API 34 and T extensions 7;
  - `resolveService` is deprecated in 34;
  - the multicast lock is needed "Before T extensions 7";
  - "Apps should avoid storing service IP addresses".
- https://developer.android.com/privacy-and-security/security-config:
  - cleartext is off by default from API 28;
  - `base-config cleartextTrafficPermitted="true"`;
  - `domain` takes names;
  - CT is on by default from API 37, and verification is disabled where trust anchors include `user`.
- https://developer.android.com/develop/ui/views/layout/webapps/managing-webview: the meta-data `android.webkit.WebView.EnableSafeBrowsing = false` and `android.webkit.WebView.MetricsOptOut = true`, plus termination handling.
- https://developer.android.com/reference/android/webkit/WebViewClient and `WebResourceRequest`: re-checked in `comparison.md` §3 and `challenge.md`.
- https://contributors.home-assistant.io/core/internals/auth-api/: the authorize path, PKCE, and revoke.

**Prototypes reused, not repeated** (all three proposers measured the same facts on 2026.11.3):
- `evidence/sign-in-and-connection/option-2/probe.log` §1–§5: own-origin client ids; PKCE enforcement; refresh through another address; a non-local IP client id failing elsewhere; revoke closing the WebSocket.
- `option-2/webview-stand-in.log`: real Chromium with a WebView user agent. The redirect arrives as a script-initiated GET, and every request stays on the origin.
- `option-1/cross_address.log` and `flow.log`.
- `option-3/native_sign_in.log.json` and `mdns-*.json`: uuid and `location_name` in TXT, a suffixed service name on a name clash, and an IP that changes across a restart.

## Risks and mitigations

| # | Risk | Mitigation |
|---|---|---|
| R1 | Embedded user agent (RFC 8252 §8.12): the app could read the password | No JavaScript bridge, no `evaluateJavascript`, no injected CSS, nothing read from the page. The code review checks exactly this. The marginal power is small (A4) |
| R2 | The web view may not follow `bindProcessToNetwork`. Then a sign-in during an internet outage at home fails, and the route rule for the password is not platform-enforced | The private literal origin already keeps the page on the home address. The emulator scenario proves no regression. The outage case goes on the real-phone list. If it fails, the copy for a failed internal load suggests trying again once the internet is back, and this is recorded as a limit |
| R3 | Home Assistant starts refusing web views | Low: the official Android app signs in the same way. Option 3's native flow is the documented fallback |
| R4 | On a plain-http server, a passive listener on the home Wi-Fi gets the access token on every connection and the refresh token at almost every cold start. With either one it can mint a long-lived access token | This is stated honestly: the policy limits *where* cleartext goes, but it cannot make it secret. Settings shows "unverschlüsselt". The household's own browser already pays the same price. An https internal address or a user CA (S11) removes it |
| R5 | A foreign Wi-Fi reuses the home subnet | Tokens go over cleartext only to a Proven address. An Unproven address is used only when the server has no external address, and is never taken as "signed out" (S9) |
| R6 | A failed refresh notifies the owner and counts toward the IP ban | Refusals are never retried. Home-only sign-ins are never refreshed off home. An expired access token is never sent (S7) |
| R7 | Autofill on an IP-literal origin may not offer passwords saved for `homeassistant.local` | Real-phone check. Typing is the same burden as in every option except option 1 |
| R8 | Home Assistant's page brings its own logo and "Welcome home!" | This is the brief's "Home Assistant's own flow". The design critic is told in advance |
| R9 | A reverse proxy with its own login on another origin (Authelia, Cloudflare Access) cannot sign in | A stated exception to "Entering an address always works" (S13) |
| R10 | Trusting user CAs turns off certificate transparency for every Home Assistant address, the cloud address included | Accepted, so that a household CA can serve https at home. The update address keeps system anchors only and with them CT (S11) |

## Specification

Glossary terms are used throughout. Terms this decision needs and the glossary lacks are listed at the end and must be added before use. Copy is a draft for the copy pass; the string keys are fixed.

### S1 Types and responsibilities

**`:ha-client`, public API** (explicit API, app terms only, package `io.github.hazymorning.zuhause.haclient`):

```kotlin
public class Address internal constructor(public val isHttps: Boolean, public val host: String, public val port: Int) {
    public companion object { public fun parse(text: String): ParsedAddress }       // S4
}
public sealed interface ParsedAddress {
    public class Valid(public val probeOrder: List<Address>) : ParsedAddress
    public data object NeedsHttps : ParsedAddress
    public data object Invalid : ParsedAddress
}
@JvmInline public value class ServerId(public val value: String)                     // the announced uuid

public class Server(
    public val id: ServerId?,                   // null until the server has been seen announcing
    public val homeName: String,
    public val internalAddress: Address?,
    public val externalAddresses: List<Address>, // configured external first, then the cloud address
)

public enum class RouteKind { Local, Vpn, Cellular }          // Local: Wi-Fi or Ethernet
public class Route(
    public val id: Long,                                       // Network.getNetworkHandle()
    public val kind: RouteKind,
    public val socketFactory: javax.net.SocketFactory,         // Network.getSocketFactory()
    public val resolve: (String) -> List<java.net.InetAddress>,// Network.getAllByName
)
public class Routes(public val local: Route?, public val internet: Route?)

public class Announcement(                                     // one resolved mDNS service, raw
    public val properties: Map<String, ByteArray?>,            // the TXT record
    public val hostAddresses: List<java.net.InetAddress>,
    public val port: Int,
    public val routeId: Long?,                                 // null below API 33
)

public class SignIn internal constructor(/* server, clientId, method, isLocalOnly, tokens */) {
    public val server: Server
    public val isHomeOnly: Boolean              // local-only user or trusted-networks sign-in
    public fun encode(): ByteArray
    public companion object { public fun decode(bytes: ByteArray): SignIn }
}
public class Revocation internal constructor(/* refresh token, client id, addresses, lastUsedAt */) {
    public fun encode(): ByteArray
    public companion object { public fun decode(bytes: ByteArray): Revocation }
}

public class SignInRequest internal constructor(/* origin, route id, clientId, state, verifier */) {
    public val origin: Address
    public val pageUri: String
    public val bindsToHome: Boolean            // true: :app binds the process to the local route (S5.5)
    public fun match(uri: String): RedirectMatch
}
public sealed interface RedirectMatch {
    public class Code internal constructor(internal val code: String) : RedirectMatch
    public data object StateMismatch : RedirectMatch
    public data object None : RedirectMatch
}
public enum class SignInError {
    NotFound, NotHomeAssistant, NotSetUp, NeedsHttps, CertificateNotTrusted,
    NeedsLocalNetwork, Refused, PageFailed,
}
public sealed interface CheckResult {                          // address check, S4
    public class HomeAssistant(public val address: Address) : CheckResult
    public class Failed(public val error: SignInError) : CheckResult
}
public class ActiveAddress(public val address: Address, public val isInternal: Boolean)
```

**`HomeAssistantClient`.** The architecture decision owns the rest of its API (`home`, `connection`, `send`, `lastKnown`). This decision adds:
- Inputs:
  - `routes: StateFlow<Routes>`;
  - `announcements: StateFlow<List<Announcement>>`;
  - `localNetworkAllowed: StateFlow<Boolean>`;
  - `packageName: String`.
- Outputs:
  - `signIn: StateFlow<SignIn?>`, where `null` means Connect;
  - `revocations: StateFlow<List<Revocation>>`, for `:app` to persist;
  - `activeAddress: StateFlow<ActiveAddress?>`.
- Functions:
  - `servers(): StateFlow<List<Server>>`, the announcements mapped and de-duplicated;
  - `suspend fun check(parsed: ParsedAddress.Valid): CheckResult`;
  - `fun signInRequest(server: Server): SignInRequest?`, where `null` means no reachable address;
  - `fun signInRequest(address: Address): SignInRequest`;
  - `suspend fun completeSignIn(request: SignInRequest, code: RedirectMatch.Code): SignInError?`;
  - `suspend fun signOut()`;
  - `fun restore(signIn: SignIn, revocations: List<Revocation>)`.

**`:ha-client`, internal:**
- `AddressCandidate(address, route, proof: AddressProof)` with `AddressProof { Proven, Assumed, Unproven }`.
- `fun candidates(...)`, in S9.
- `fun signInOrigin(...)`, in S5.1.
- `fun cleartextAllowed(resolved: InetAddress, kind: RouteKind): Boolean`, in S10.
- `RouteDns`: the one `okhttp3.Dns`, holding the policy and pinning.
- Refresh, exchange and revoke requests, and `Server` mapping from TXT and from `network/url`, both in `HomeMapping.kt`.
- Protocol types in `haclient.protocol`: `TokenJson`, `NetworkUrlMessage`, `GetConfigMessage`.
- The address check reads `/auth/providers` as a plain `JsonObject` and checks that the key `providers` is a non-empty array. That needs no type named after a banned word.

**`:app`:**
- `connect/Discovery.kt`: `NsdManager` to `Flow<List<Announcement>>` (S3).
- `connect/PhoneRoutes.kt`: `fun Context.routes(): Flow<Routes>`, plus `fun Context.network(routeId: Long): Network?` (`Network.fromNetworkHandle`, API 28).
- `connect/ConnectSignIn.kt`: the web view step (S5.4). `connect/ConnectScreen.kt`, and `connect/Connect.kt`, the architecture decision's concern class (its 5.3.6).
- `Encryption.kt` (root package): the AES-GCM `Encryption` (S6) that the architecture decision's `Store<T>` takes for `sign_in.json` and `revocations.json`. The two stores are `signInStore` and `revocationStore`. There is no other encryption type.
- `res/xml/network_security_config.xml` and the manifest entries (S11).

### S2 Connect, end to end

1. **Android 17 and up** (`Build.VERSION.SDK_INT >= 37`) **without `ACCESS_LOCAL_NETWORK`.** Connect shows one main action, "Search" (`connect_search`), and a secondary "Enter address" (`connect_enter_address`).
   - A tap on Search calls `requestPermissions` for `ACCESS_LOCAL_NETWORK`.
   - If granted, discovery starts.
   - If denied, the address field shows with one line (`connect_local_network_reason`). Local addresses are not tried, because a blocked TCP connection only times out. The next tap on Search asks again (the reset counter).
   - **Below Android 17**, discovery starts as soon as Connect shows.
2. **Found servers** are listed large, one entry per server with its home name, de-duplicated by `ServerId`. If two share a home name, the address is a second line. Entries appear as servers are found; there is no spinner. If none has appeared after 10 s, the address field becomes the main content.
3. **Choosing a server.** A tap on a server calls `signInRequest(server)`. A valid entered address goes through `check`, then `signInRequest(address)`. Then the `ConnectSignIn` step shows.
4. **The code.** `completeSignIn` performs the exchange (S5.6), the first connection and the first full sync. Connect ends on an authoritative `Home`.
5. **Errors** show in place with the key `connect_error_<snake case of SignInError>`, plus `connect_error_no_web_view`.

### S3 Discovery

- **Service type:** `_home-assistant._tcp`.
- **API by level.** Let `ext` be `SdkExtensions.getExtensionVersion(Build.VERSION_CODES.TIRAMISU)` on API 30 and up, and 0 on API 29.
  - `ext >= 22`: `registerServiceInfoCallback(DiscoveryRequest.Builder(type).build(), executor, callback)`. It reports found, updated and lost services.
  - `7 <= ext < 22`: `discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)`, then `registerServiceInfoCallback(serviceInfo, executor, callback)` per found service.
  - `ext < 7`: `discoverServices` plus `resolveService(serviceInfo, listener)`, strictly one at a time, because older stacks answer `FAILURE_ALREADY_ACTIVE`. Hold a `WifiManager.MulticastLock` while discovering. `@Suppress("DEPRECATION")` carries the reason: "API 29–33 path without T extensions 7".
- **Addresses:** `getHostAddresses()` where available, otherwise `getHost()`. **Route:** `getNetwork()?.networkHandle` on API 33 and up. Below 33, `routeId = null`, which `candidates()` treats as "the current local route".
- **When it runs**, in the foreground only:
  - while Connect is visible;
  - for 10 s after a local route appears or changes;
  - while `connection` is not Connected and a local route exists.
  - Never while the permission is missing on Android 17.
- **Mapping in `HomeMapping.kt`:**
  - `id` is TXT `uuid`.
  - `homeName` is TXT `location_name`, decoded as UTF-8, and never the service name, which gets a suffix on name clashes.
  - `internalAddress` is TXT `internal_url`, if it parses.
  - `externalAddresses` is TXT `external_url`, if it is https.
  - An announcement without `uuid` is ignored.
  - A stored address is only a fallback: a fresh announcement always wins, because the IP changes across restarts (`option-3/mdns-own-server-after-rename.json`).

### S4 Entering an address

`Address.parse(text)`:
- It trims the text, lowercases the host, accepts an optional scheme, an optional port and `[v6]` literals, and drops any path.
- A **local host** is:
  - an IP literal with `isLocal`, or in 100.64/10;
  - a single-label name;
  - a name ending in `.local`, `.home.arpa` or `.internal`.
- Probe order:

  | Input | Probe order |
  |---|---|
  | No scheme, local host | `http://h:8123`, `https://h:8123`, `https://h`, `http://h` |
  | No scheme, other host | `https://h`, `https://h:8123` |
  | Port given | That port only: both schemes for a local host, https only otherwise |
  | `http://` and a host that is not local | `NeedsHttps` |
  | Not parseable | `Invalid` |

`check(valid)` sends `GET <address>/auth/providers` to all probe addresses in parallel:
- **Route and timeout.** Local hosts go on the local route, or else the VPN route; others on the internet route. The connect and read timeout is 3 s.
- **The winner** is the first address in probe order whose answer is Home Assistant. A lower-ranked answer waits until every higher-ranked probe has failed.
- **Classification:**

  | Answer | Result |
  |---|---|
  | 200 with a non-empty `providers` array | `HomeAssistant` |
  | 400 with code `onboarding_required` | `NotSetUp` |
  | TLS failure | `CertificateNotTrusted` |
  | Anything else that answered | `NotHomeAssistant` |
  | No answer | `NotFound` |
  | Android 17, a local host, no permission | `NeedsLocalNetwork` |

`/auth/providers` is unauthenticated and never counts as a failed sign-in. An entered local address becomes the internal address; any other becomes an external address.

### S5 Sign-in page

**S5.1 Origin (`signInOrigin`).** Rules in order. The first that yields an address wins.
1. **The server is announced on the current local route, with the permission where needed.**
   - If TXT `internal_url` is https and its host, resolved on that route, is among the announced addresses, use that https origin.
   - Otherwise use `http://<literal>:<announced port>`. The literal is the first announced private IPv4, else the first fc00::/7 address, else the first 169.254/16 address. IPv6 link-local and global addresses are never used.
2. **An entered address** (the `check` winner).
   - An http `.local` name is replaced by its first private IPv4 from `route.resolve`. If it does not resolve, the result is `NotFound`.
   - Any other http name keeps its name, because a proxy may route by `Host`. It is resolved on the route right before the load, and each resolved address must pass S10.
   - https keeps its name.
3. **The server is known but not reachable at home:** its first external https address that passes the address check within 10 s.

The external address is never chosen while rule 1 applies. Local-only and trusted-networks users therefore sign in at home, and away they get Home Assistant's own refusal.

**S5.2 Client id.**
- If `origin.host` is a domain name, or an IP literal for which Home Assistant's `is_local` holds, the client id is `"<origin>/<packageName>"`.
- Otherwise (a public IP or 100.64/10), it is `"http://127.0.0.1/<packageName>"`.
- In both cases `redirectUri = clientId`.
- `<origin>` is `scheme://host[:port]`, with the port omitted when it is the scheme's default and IPv6 in brackets.
- `packageName` comes from `Context.packageName` at run time. The official app's client id is never used.
- The client id is stored with the sign-in and never changes, because every refresh must repeat it.

**S5.3 Request.**
- `state`: 16 bytes from `SecureRandom`, base64url without padding.
- `verifier`: 48 bytes from `SecureRandom`, base64url without padding (64 characters).
- `challenge`: `base64url(SHA-256(verifier))` without padding.
- `pageUri`: `<origin>/auth/authorize?response_type=code&client_id=<cid>&redirect_uri=<cid>&state=<state>&code_challenge=<challenge>&code_challenge_method=S256`, with every value percent-encoded.
- `match(uri)`:
  - `Code` when `uri` starts with `redirectUri + "?"` and its `state` parameter equals ours, compared with `MessageDigest.isEqual`. Extra parameters such as `storeToken` are ignored.
  - `StateMismatch` when it starts with `redirectUri` but the state differs.
  - `None` otherwise.

**S5.4 `ConnectSignIn`** (a composable step of `ConnectScreen`, not a destination) hosts `AndroidView { WebView(it) }`.

Settings:
- `javaScriptEnabled = true`, with `@SuppressLint("SetJavaScriptEnabled")` and the reason "the server's own sign-in page; other origins are refused".
- `domStorageEnabled = true`.
- `allowFileAccess = false`, `allowContentAccess = false`.
- `safeBrowsingEnabled = false`.
- No `addJavascriptInterface`, no `evaluateJavascript`, no injected CSS, and nothing read from the page.

`WebViewClient`:
- **`shouldOverrideUrlLoading(view, request)`:**
  - `Code`: return `true` and hand the code to `Connect`.
  - `StateMismatch`: return `true`, discard the request and load a new one.
  - Same origin: return `false`.
  - Another origin ("Help", "Forgot password?"): `startActivity(Intent(ACTION_VIEW, uri))` and return `true`.
- **`shouldInterceptRequest`:** for any request whose scheme, host and port differ from `origin`, return `WebResourceResponse("text/plain", "utf-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))`. Otherwise return `null`.
- **`onReceivedSslError`:** not overridden, so the load is cancelled.
- **`onReceivedError`** for the main frame: show `PageFailed` in place, with "Try again".
- **`onRenderProcessGone`:** remove and `destroy()` the view, then create a new one with the same request, and return `true`.

Back and process death:
- **Back:** `BackHandler` calls `goBack()` while `canGoBack()`, otherwise it leaves the step.
- **Process death:** Connect's step and the chosen server come back through `rememberSerializable` (architecture decision 5.3.5). The page loads again with a new request, so a fresh `state` and verifier. Typed text is lost.

Leaving the step, on success or otherwise, runs, as hygiene and not a guarantee:
1. `CookieManager.getInstance().removeAllCookies(null)`;
2. `WebStorage.getInstance().deleteAllData()`;
3. `clearCache(true)`;
4. `destroy()`.

No system web view: constructing it throws. Catch `RuntimeException`, because the exact type is unverified, and show `connect_error_no_web_view`.

**S5.5 Home network binding.** `bindsToHome` is true when the origin came from S5.1 rule 1, or from rule 2 with a local host.
- While the step is shown: `ConnectivityManager.bindProcessToNetwork(network(routeId))`.
- It is released with `bindProcessToNetwork(null)` in the composable's `DisposableEffect.onDispose` and by `Connect` whenever it leaves the sign-in step.
- `:ha-client` sockets are unaffected, because they are created by explicit `Route.socketFactory`.
- If the local route is lost while bound, the page fails and `PageFailed` shows. The step never falls back to cellular.

**S5.6 Exchange and first connection.**
1. `POST <origin>/auth/token`, form `grant_type=authorization_code&code=…&client_id=…&code_verifier=…`, on the request's route, with a 10 s timeout. It is sent **once**, because any attempt uses up the code (`probe.log` §2).
   - On failure: `Refused` for 400 or 403, `NotFound` for I/O. The page loads again with a new request.
2. On 200, keep `access_token`, `refresh_token` and `expires_in` (expiry = phone wall clock + `expires_in`). Keep `ha_auth_provider` as the method.
3. Connect the WebSocket on the same address, then send `auth`, `get_config` and `network/url`.
4. From these responses:
   - `homeName` is `location_name`.
   - **The sign-in is local-only when `get_config` has no `external_url` key at all** (`commands.py` lines 714–715).
   - **It is home-only** when it is local-only or `ha_auth_provider == "trusted_networks"`.
   - Addresses come from `network/url`: `internal`, then `external` and `cloud` as external addresses, after S10. An http address that is not local is dropped.
5. Emit `signIn`, then run the first full sync of the architecture decision.

### S6 Storage

- **Files:** `File(context.noBackupFilesDir, "sign_in.json")` and `File(context.noBackupFilesDir, "revocations.json")`. Auto Backup excludes `noBackupFilesDir`, so no backup rules are needed. A restored phone shows Connect.
- **Content of each file:** `{"version":1,"iv":"<base64>","ciphertext":"<base64>"}`. The ciphertext is `AES/GCM/NoPadding` over `SignIn.encode()`, or over the JSON list of `Revocation.encode()`, with a 128-bit tag. The IV comes from the Keystore, because randomized encryption stays on, and is read through `cipher.iv`.
- **Key:** one Keystore key, alias `sign_in`, from `KeyGenerator.getInstance("AES", "AndroidKeyStore")` with `KeyGenParameterSpec.Builder("sign_in", PURPOSE_ENCRYPT or PURPOSE_DECRYPT)` and these settings:
  - `.setBlockModes(BLOCK_MODE_GCM)`;
  - `.setEncryptionPaddings(ENCRYPTION_PADDING_NONE)`;
  - `.setKeySize(256)`;
  - no user authentication and no StrongBox.
  - `androidx.security:security-crypto` is not used, because it is deprecated in favour of the platform.
- **Writes** go through the architecture's persistence type, atomically and off the main thread. Keystore calls never run on the main thread.
- **What `SignIn` holds:**
  - the server: id, home name, internal address and external addresses;
  - `clientId` and `method`;
  - `isLocalOnly`;
  - `refreshToken`, `accessToken` and `accessTokenExpiresAt` (epoch ms);
  - `lastUsedAt`, the time of the last successful refresh or `auth_ok`.
  - The access token is stored so that a return within 30 minutes needs no refresh. It does **not** keep the refresh token off the Wi-Fi (R4).
- **When it is written:** after sign-in, after each refresh, and when the home name or an address changes. Nothing is written when no value changed.
- **Cold start:**
  - The start destination is Home if `sign_in.json` exists, and Connect otherwise. This is a file check, with no decryption before the first frame.
  - Decryption runs in parallel, and the last known state does not wait for it.
  - **Any read failure** (`AEADBadTagException`, `KeyPermanentlyInvalidatedException`, `UnrecoverableKeyException`, a missing key, an unknown version, malformed JSON) means signed out. Both files and the key are deleted, the last known state is dropped, and the app navigates to Connect with no error message.
- **The key is deleted** when both files are gone. This is crypto-shredding.

### S7 Access token refresh

- **When:** before a WebSocket `auth` or an image request, if the access token expires within **60 s**. Never while connected, because Home Assistant checks the access token only at `auth` and closes a connection only on revoke.
- **Where:** the address and route of the candidate the connection is about to authenticate on, after it answered `auth_required`. It is never sent to an address that has not answered as Home Assistant.
- **Request:** `POST <address>/auth/token`, form `grant_type=refresh_token&refresh_token=…&client_id=<stored client id>`, with a 10 s timeout.
- **Concurrency:** single-flight behind one `Mutex`; concurrent callers wait for its result.
- **Home-only sign-ins** are never refreshed over the internet route.

| Answer | Action |
|---|---|
| 200 | Store the new access token and expiry. Refresh tokens do not rotate |
| 400 (`invalid_grant` or `invalid_request`) from a Proven or Assumed candidate | The sign-in is gone. Delete `sign_in.json` (there is nothing to revoke), drop the last known state, and go to Connect. Connect holds the `Server` in its navigation key, and shows `connect_signed_out_by_server`. Never retried |
| 400 from an Unproven candidate | Mark (address, route) refused until the route changes, and go to the next candidate. Never conclude "sign-in gone" |
| 403 `access_denied` | Mark (address, route) refused until the route changes, and go to the next candidate. If every candidate refuses, the connection stays Reconnecting and the notice shows `connection_notice_home_only` |
| I/O error, timeout, 5xx | Keep the tokens. Treat the candidate as unreachable and go to the next |
| `auth_invalid` right after a fresh access token | Refresh once more on the same candidate, then apply the rows above |
| `auth_invalid` with a stored access token that was believed valid (for example, the phone clock was moved) | Refresh once, then apply the rows above |

Every refusal counts toward Home Assistant's IP ban, so no refusal is retried on the same address and route.

### S8 Sign-out and revocation

`signOut()`, from Settings (`settings_sign_out`):
1. Stop the connection loop. The close that follows is not a loss, and no notice shows.
2. Append a `Revocation` (refresh token, client id, candidate addresses, `lastUsedAt`) and persist it.
3. Delete `sign_in.json` and the last known state, and navigate to Connect at once. The user never waits.
4. In the background, send `POST <address>/auth/revoke`, form `token=<refresh token>`, to each candidate in `candidates()` order, with a 5 s timeout each.
   - Home Assistant answers 200 even for an unknown refresh token. Revoking never counts as a failed sign-in.
   - Revoking removes the refresh token, every access token it created, and the open WebSockets (`probe.log` §5).
   - On 200, the entry is removed.
5. **Retries.** Entries left over are tried once at every app start, on every route change, and when discovery sees their server. An entry is dropped 90 days after its `lastUsedAt`, when Home Assistant has expired the refresh token anyway.

What happens to layout changes on sign-out belongs to the architecture decision (its 5.3.4: changes and use are kept).

### S9 Addresses and switching

**S9.1 Address proof.**
- **Proven:**
  - an https address whose certificate the phone trusts; or
  - an internal address taken from an announcement of the stored `ServerId` on this very route, or on the current local route when `routeId` is null.
- **Assumed:** the stored internal address of a server that has never announced (`id == null`), provided it has answered `auth_ok` before. Examples: Docker without host networking, or another VLAN.
- **Unproven:** the stored internal http address of a server whose `id` is known, but whose announcement has not been seen on this route within 3 s of discovery.

**S9.2 `candidates(signIn, routes, announcements, localNetworkAllowed, refused, discoveryWindowOver)`**, a pure function.
- Local candidates require `localNetworkAllowed`.
- External candidates are dropped when `signIn.isHomeOnly`.
- Refused (address, route) pairs are dropped.

Rows in order:

| Routes | Candidates, in order |
|---|---|
| none | none, so Offline |
| internet only | each external address (Proven), on `internet`; then each stored internal address on a VPN route (Assumed or Unproven, http allowed by S10) |
| local, server announced on it | internal https from TXT if Proven (S5.1 rule 1); `http://<announced literal>:<port>` (Proven); then the external addresses on `internet` |
| local, `id == null` | stored internal (Assumed) on `local`; then the external addresses |
| local, not announced, discovery window not over | none yet: wait for the announcement or the end of the 3 s window, whichever comes first |
| local, not announced, window over | stored internal https (Proven) on `local`; the external addresses; then, **only if no external address exists or the sign-in is home-only**, stored internal http (Unproven) on `local` |

**S9.3 Trying candidates.**
- Candidates are tried in order, one at a time.
- A candidate "answers" when the WebSocket has received `auth_required`, which comes before any token.
- Connect timeout: 3 s on `Local` and `Vpn` routes, 10 s on `Cellular`. The same applies to an internet route that is Wi-Fi.
- Tokens (the access token, or the refresh token for a refresh before it) are sent only after an answer.
- When every candidate has failed, the connection is Reconnecting.
  - Retries come after 1, 2, 4, 8 and 16 s, then every 30 s, each with ±20 % jitter.
  - The delay resets on a route change, on discovery seeing the server, and on return to the foreground.
  - With no route at all, the connection is Offline and does not retry until a route appears.
- When the notice shows is the architecture decision's and the design specification's call, after their grace time.

**S9.4 Switching triggers**, all events and no polling:
1. **`routes` changes.**
   - If the active candidate's route was lost, close at once and reconnect from `candidates()`. This is break-then-make; the notice shows only after the grace time.
   - A change that does not touch the active route does nothing.
2. **Discovery sees the stored `ServerId` on the local route while the connection runs on an external address.** This is make-before-break:
   1. open the internal WebSocket;
   2. wait for `auth_ok`;
   3. run the full sync on it;
   4. switch `HomeAssistantClient`'s one connection to it;
   5. close the old one.

   The connection never leaves Connected, so no notice shows. If the new socket fails, the old one stays.
3. **The connection drops.** Run `candidates()` again on every attempt.
4. **An announcement of the stored `ServerId` arrives while the connection runs on an Assumed or Unproven address.** The address becomes Proven, with no reconnect. If the announced address differs, the stored internal address is updated.

**S9.5 Learning addresses.**
- After every `auth_ok`, send `network/url` and `get_config`, and update the home name and addresses. The record is rewritten only on a change.
- **A server that was entered** learns its `ServerId` from the first announcement on a local route that matches it. It matches when:
  - its TXT `internal_url` or `external_url` equals one of the server's addresses; or
  - an announced host address and port equal the internal address in use.

**S9.6 `activeAddress`.** It is set on every `auth_ok`, with `isInternal` true for candidates on a `Local` or `Vpn` route that came from the internal address or an announcement. Settings shows:
- the home name;
- `settings_connection_at_home` or `settings_connection_away`;
- `settings_connection_cleartext` ("unverschlüsselt") when the address is not https.

### S10 Cleartext

`cleartextAllowed(resolved, kind)` is applied to **every** resolved address of every http connection, before the first byte:

| Resolved address | Local | Vpn | Cellular |
|---|---|---|---|
| loopback 127/8, ::1 | yes | yes | yes |
| private 10/8, 172.16/12, 192.168/16, fc00::/7, or link-local 169.254/16, fe80::/10 | yes | yes | no |
| 100.64/10 | no | yes | no |
| any other | no | no | no |

Enforcement:
- **`RouteDns`** is the one `okhttp3.Dns` of `:ha-client`, built per connection with its route. It resolves through `route.resolve` and drops every address the rule refuses; if none is left, it throws `UnknownHostException`. Connections pin the returned addresses, so a second DNS answer cannot swap them.
- **OkHttp.** The https client carries no `ConnectionSpec.CLEARTEXT`, so it refuses http. No client follows redirects (`followRedirects(false)`, `followSslRedirects(false)`).
- **Tokens over cleartext** go only to a Proven or Assumed candidate. They go to an Unproven one only under the S9.2 condition.
- **The web view** is covered by S5.1 (a checked literal, or a checked resolution right before the load) and by S5.5.

### S11 Manifest and network security configuration

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK" />          <!-- requested at run time on API 37+ only -->
<uses-permission android:name="android.permission.CHANGE_WIFI_MULTICAST_STATE" />   <!-- MulticastLock below T extensions 7 -->
<application android:networkSecurityConfig="@xml/network_security_config" …>
    <meta-data android:name="android.webkit.WebView.EnableSafeBrowsing" android:value="false" />
    <meta-data android:name="android.webkit.WebView.MetricsOptOut" android:value="true" />
</application>
```

```xml
<network-security-config xmlns:tools="http://schemas.android.com/tools">
    <base-config cleartextTrafficPermitted="true" tools:ignore="InsecureBaseConfiguration">
        <trust-anchors>
            <certificates src="system" />
            <certificates src="user" />
        </trust-anchors>
    </base-config>
    <!-- one domain-config for the update address: cleartextTrafficPermitted="false", system anchors only;
         its exact domains come from the update decision -->
</network-security-config>
```

- **Why the platform switch is open.** `domain` takes names, not address ranges, so cleartext must be allowed in `base-config`. S10 is the gate.
- **The suppression's stated reason:** "addresses are the user's own and cannot be listed; cleartext is restricted in code".
- **Safe Browsing and metrics are off** because both contact Google. The page cannot leave the server's origin.

`PhoneRoutes`:
- `registerNetworkCallback` with `NetworkRequest` for `TRANSPORT_WIFI` or `TRANSPORT_ETHERNET`, *without* requiring `NET_CAPABILITY_INTERNET`, gives `local`.
- `registerDefaultNetworkCallback` gives `internet`. Its kind is `Vpn` if the network has `TRANSPORT_VPN`, `Local` if it has Wi-Fi or Ethernet, and `Cellular` otherwise.

### S12 Parameters

| Parameter | Value |
|---|---|
| Discovery service type | `_home-assistant._tcp` |
| Discovery window for the address proof | 3 s |
| Discovery after a local route appears | 10 s |
| Connect: nothing found, address field becomes main | 10 s |
| Address check (`/auth/providers`) timeout | 3 s; 10 s for an external address in S5.1 rule 3 |
| Connect timeout, local or VPN route | 3 s |
| Connect timeout, internet route | 10 s |
| Code exchange and refresh timeout | 10 s |
| Revoke timeout | 5 s per candidate |
| Refresh threshold | access token expiring within 60 s |
| Reconnect delays | 1, 2, 4, 8, 16 s, then 30 s; ±20 % jitter |
| `state` | 16 random bytes, base64url |
| PKCE verifier | 48 random bytes, base64url (64 characters); S256 |
| Revocation lifetime | 90 days after `lastUsedAt` |
| Keystore alias | `sign_in` |
| AES-GCM | 256-bit key, 12-byte IV, 128-bit tag |

### S13 Edge cases

| Case | Behaviour |
|---|---|
| Wrong password, MFA, locked user, IP ban | Home Assistant's page handles it. The app sees nothing until a code arrives |
| Local-only user at home, server with Cloud remote access | Signs in on the internal address (S5.1 rule 1). Away: no external candidate, and the notice shows `connection_notice_home_only` |
| Trusted-networks household | The page offers the passwordless choice at home. The sign-in is home-only |
| Two servers with the same home name | Two entries, each with the address as a second line. Only one sign-in exists; multiple servers are out of scope for the beta |
| Server renamed | The new name comes from `get_config` at the next `auth_ok`. TXT carries it only after a Home Assistant restart |
| DHCP gave the server a new IP | The announcement wins, and the stored internal address is updated |
| Server in Docker without host networking (never announces) | Entered address. The candidate is Assumed |
| Always-on VPN at home | The page origin is an IP literal, so `.local` is never resolved in the web view. Whether a lockdown VPN lets the Wi-Fi socket factory through goes on the real-phone list |
| Android 17, permission denied, then granted in system settings | `localNetworkAllowed` is re-read on every resume. Local candidates return |
| Android 17, permission revoked while connected | The next local connect times out. Local candidates are skipped while `localNetworkAllowed` is false |
| Entered `http://` public address | `NeedsHttps`, with the reason. A deliberate exception to "Entering an address always works" |
| https with an untrusted certificate | `CertificateNotTrusted`. No trust on first use. A deliberate exception |
| Reverse proxy with its own login on another origin | The other origin is refused, so sign-in cannot complete. A deliberate exception |
| No system web view | `connect_error_no_web_view` |
| Code exchange fails | The code is used up. The page loads again |
| Sign-out without reach | Done on the phone at once. The revocation is kept and retried (S8) |
| Sign-in revoked in Home Assistant | The open WebSocket is closed by the server. The reconnect's refresh gets `invalid_grant` from a Proven or Assumed candidate, and the app goes to Connect. This costs one "Login attempt failed" on the server, which cannot be avoided |
| Restored or transferred phone | The Keystore key is missing, so the app is signed out and shows Connect |
| Phone clock set back by more than 30 min | One `auth_invalid`, then one refresh, which works |
| Foreign Wi-Fi with the same subnet | No announcement, so the internal address is Unproven. It is tried only when the server has no external address, and its refusal never signs out |

### S14 Tests (brief section 8)

These are pure tests in `:ha-client`, about 250 lines:
- `AddressTest`: parse, probe order, locality, `NeedsHttps`.
- `CleartextTest`: every row of S10.
- `CandidatesTest`: every row of S9.2 and the refused set.
- `SignInRequestTest`: the client id rule including the loopback branch, `match` outcomes, and percent-encoding.
- `RefreshTest`: the S7 table against recorded responses from `probe.log`.
- `HomeMappingTest`: TXT to `Server`, `network/url`, and local-only detection.

No tests are written for the web view, the store or `PhoneRoutes`.

### S15 Emulator run and real phone

**Emulator run.** One `SignInScenario`:
- It enters `10.0.2.2:8123`, signs in through the web view with UiAutomator by the field labels, and reaches Home.
- Its logcat proves that `bindProcessToNetwork` was called and released.

**Check on a real phone:**
- Android 17: the permission dialog's text, the deny path, and the reset counter.
- Discovery time on real Wi-Fi, on Android 10 to 12 (multicast lock) and on 14 or later.
- Web view sign-in with the router's internet unplugged (R2), with an always-on VPN, and in dark mode.
- Autofill on an IP-literal origin with Google, Bitwarden and Samsung Pass (R7).
- A local-only user at home on a server with Cloud remote access.
- Coming home and leaving home without a notice.
- Whether a Tailscale 100.64/10 address counts as local network for the permission.

## Amendments

Recorded 2026-12-01 after the review of `:ha-client`.

- **`signInRequest` resolves before it answers, so both are `suspend`.** `signInRequest(server)` resolves TXT `internal_url`'s host on the local route for S5.1 rule 1, and runs the 10 s address check for rule 3. `signInRequest(address)` returns `SignInRequest?`: `null` means `NotFound` (an http `.local` name that does not resolve, or an http name with a resolved address S10 refuses). For an http name, the resolution and the S10 check run inside it, right before Connect loads the page; Connect calls it again for every new load.
- **`homeOnlyAway: StateFlow<Boolean>`** is a further output (glossary: Home-only sign-in). It is true while the sign-in is home-only and the phone has no local route, or while every candidate refused the refresh token (S7, 403 row and Unproven 400 row). `:app` shows `connection_notice_home_only` then.
- **`Revocation` also holds the server id and whether the sign-in was home-only**, so that S8 step 4 can build its attempts with `candidates()`. Revokes run once the discovery window is over, and also when discovery sees a revocation's server.
- **S5.6 step 3 reuses the socket.** The socket that read `get_config` and `network/url` is the one the connection loop serves first; the candidate is Proven when the origin is https or came from an announcement, else Assumed. If that socket fails before `auth_ok` or the two answers, `completeSignIn` returns `NotFound` and nothing is emitted. The wait for the first authoritative `Home` after that has no bound; leaving Connect cancels it.
- **S9.4 trigger 2** fires only when `candidates()` (permission, refused pairs) would put a local candidate of the announced server first; a home address that failed to take over is not tried again until the routes change. Commands written on the old socket and unanswered at the switch end as `ConnectionLost` (architecture R9).
- **The 10 s after a local route appears count from the later of the route change and the return to the screen** (`discoveryDue`, dev 402c521). The window is keyed on the local route id and the started flag together. Reason: the common way home is with the app in the background; the window used to run out before the app was opened, after which the socket had closed, the 3 s discovery window was over, the external address was ranked first, the connection reached Connected away and discovery stopped before resolving the server. Regression test: `ConnectionTest` "discovery is due when the app returns after a local route appeared in the background".

## Glossary additions proposed

Settled in `glossary.md` on 2026-12-01; the specification above now uses the settled names.

1. **Sign-in**: accepted as a change to the existing row ("Home Assistant's own sign-in page, shown in a web view inside Connect"; step `ConnectSignIn`).
2. **Server id** (`ServerId`): accepted.
3. **Announcement** (`Announcement`): accepted. Its TXT field is `properties`, Home Assistant's own word for zeroconf TXT, because "attributes" means a state's attributes and never leaves `:ha-client`.
4. **Route** (`Route`, `Routes`, `RouteKind`): accepted, with **local route** and **internet route**. Offline in the Connection row now means "no route", and the architecture decision's `phoneHasNetwork` became `routes`.
5. **Home proof**: accepted as **Address proof** (`AddressProof`: Proven, Assumed, Unproven), so that term and code form are one word. `AddressTrust` is gone, because "trust" stays with certificates.
6. **Candidate** (`AddressCandidate`, `candidates()`): accepted.
7. **Home-only sign-in** (`SignIn.isHomeOnly`): accepted, German "nur zu Hause".
8. **Pending revocation**: accepted as **Revocation** (`Revocation`, `revocations.json`), because "pending" names a command whose effect is shown but not confirmed.
9. **Active address** (`ActiveAddress`): merged into the Address row.
10. **Host**, **port**: merged into the Address row as property names only.

Also settled: the preflight is the **address check** (`check`, `CheckResult`), in the Address row. Following the architecture decision, `ConnectViewModel` is the concern class `Connect`, and `SignInStore` is `Store<T>` with `Encryption`. "Credentials" (forbidden for sign-in) became "tokens", and the server list no longer uses "tile" (forbidden for card).
