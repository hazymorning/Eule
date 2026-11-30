# Sign-in and connection, option 3: native flow, home found by its announcement

Proposer 3 of 3. Angle: the best result for the user against the brief's principles and quality bar, even at higher complexity. Written 2026-11-30 against Home Assistant 2026.11.3 and Android 17 (API 37, the current target).

Evidence: `evidence/sign-in-and-connection/option-3/` (prototype scripts, their logs, mDNS answers, and `sources.txt` with every source line this proposal relies on).

## 0. In one paragraph

The app draws its own sign-in screens. It drives Home Assistant's `/auth/login_flow` (the same flow, providers and multi-factor modules that Home Assistant's own sign-in page drives) and renders every step from the flow's `data_schema`, with PKCE and a fixed client id, the repository URL. The access token and refresh token it gets back go into one record, encrypted with an AES-GCM key in the Android Keystore. Only a 400 from a refresh (`invalid_grant`, or a malformed request of our own) ends the sign-in, and no failing request to `/auth/token` is ever retried in a loop, because Home Assistant counts every failure towards an IP ban. Sign-out revokes the refresh token at `/auth/revoke`, and the revocation is retried later if the server is out of reach. Discovery uses `NsdManager`, and on Android 17 the system's service picker, so the app needs no broad local-network permission. The server's own mDNS announcement, with its uuid, on the current Wi-Fi is the proof that the phone is at home. That proof decides when the internal address is used, so no SSID, no location permission and no settings are involved. Cleartext is allowed only to private, link-local or loopback addresses over Wi-Fi, Ethernet or a VPN, never over cellular and never to a public address. Credentials go over cleartext only to a proven address, unless no https address answers at all.

## 1. What the user sees

**First run, at home (most users).**
1. Connect shows the home name of every server found on the Wi-Fi, for example "Wohnung Köln", as large rows. On Android 10 to 16 they appear by themselves within about a second. On Android 17, one main action ("Find Home Assistant") opens the system's picker, which lists the same names. Picking one gives the app access to that one server only.
2. One tap on the name shows the sign-in form: username and password, filled by the password manager if one is set up, and one main action "Sign in". If the server has multi-factor authentication, a code field follows on the same screen. If the server offers trusted networks, the form is a row of names ("Who is signing in?"), so signing in at home is a single tap.
3. About 0.4 s later the home is on screen (measured 314 to 425 ms per sign-in on the throwaway server, 334 ms with the code step, `native_sign_in.log.json`).

That is two taps from first start to a signed-in home on Android 10 to 16 (name, then Sign in, with a password manager), and three on Android 17 (Find, name, Sign in). There is no browser hop and no app switch, and in the normal case nothing asks for anything later.

**First run, away from home.** "Enter address" takes whatever the user has, such as `ha.example.com`, `xyz.ui.nabu.casa`, `192.168.1.5` or `homeassistant.local:8123`, and works out the scheme and port by itself (section 2.3.4).

**Every day.** A cold start shows the last known state at once. The connection comes up behind it on the best address, and the user never chooses one. Leaving home moves the connection to the external address. If that takes longer than the notice's grace time, the discreet notice shows meanwhile. Arriving home moves it back to the internal address without a notice.

**Sign-out** (Settings) asks once, revokes the refresh token (and with it every access token) and returns to Connect.

## 2. Mechanism

### 2.1 Sign-in: the native login flow

**Endpoints (all verified in source at tag 2026.11.3 and live on a throwaway server built from the same image):**

| Step | Request | Answer |
|---|---|---|
| Methods | `GET /auth/providers` (no auth) | `{"providers":[{"name","id","type"}], "preselect_remember_me"}`. It is filtered by the caller's IP: trusted networks only appear from a trusted address. If the server is not onboarded: 400 `onboarding_required` |
| Start | `POST /auth/login_flow` JSON `{client_id, handler:[type,id], redirect_uri, code_challenge, code_challenge_method:"S256"}` | The first step |
| Answer | `POST /auth/login_flow/{flow_id}` JSON `{client_id, <field>: <value>…}` | The next step: `form`, `abort` or `create_entry` with `result` = authorisation code |
| Cancel | `DELETE /auth/login_flow/{flow_id}` | When the user backs out |
| Code exchange | `POST /auth/token` form `grant_type=authorization_code, code, client_id, code_verifier` | `access_token`, `refresh_token`, `expires_in` (1800), `token_type`, `ha_auth_provider`. Sent with `Cache-Control: no-store` |

Sources: `components/auth/login_flow.py` (views and docstring), `components/auth/__init__.py` (`TokenView`, `AUTH_CODE_EXPIRATION = 10 min`, PKCE check), `components/auth/indieauth.py` (client id and redirect rules). Home Assistant's frontend 20261028.8, bundled with 2026.11.3, drives exactly these calls (`src/data/auth.ts`: `createLoginFlow`, `submitLoginFlow`, `deleteLoginFlow`). It renders exactly three step types, `abort`, `form` and `create_entry` (`src/auth/ha-auth-flow.ts`, lines 228 to 235 and 407). A native renderer of those three is therefore at parity with Home Assistant's own sign-in page. It can sign in to every server that page can sign in to.

**Client id: `https://github.com/hazymorning/Eule`, with the same URL as `redirect_uri`.**
- `verify_redirect_uri` accepts it without any fetch because scheme and netloc match (`indieauth.py` line 51). The live run confirmed this: no fetch on the accepted sign-ins. Only the mismatched redirects made the server try to fetch the page (`server-log-excerpt.txt`, "SSL error while looking up redirect_uri"), and they were refused with 403.
- The redirect is never followed. In this flow the code comes back in the JSON body.
- Home Assistant's profile page lists a refresh token by `client_name || client_id` (frontend `src/panels/profile/ha-refresh-tokens-card.ts` line 70), and normal refresh tokens have no client name. So the user sees "https://github.com/hazymorning/Eule" next to "Last used … from 192.168.1.23" and can tell which phone sign-in it is. A loopback id (`http://127.0.0.1/`, also accepted, see the log) would show as a bare loopback address, which nobody can place.
- Nothing is hosted, and the app never contacts github.com for sign-in. This is the address the update mechanism already names, so it is one constant in `:app`, passed to `:ha-client`. The official app's client id is never used. The log shows it is accepted, which is exactly why the brief forbids it.
- The client id is stored in the sign-in record. A refresh must repeat the client id it was issued to (`__init__.py`: `if refresh_token.client_id != client_id: invalid_request`), so a later rename of the repository does not break existing sign-ins.

**PKCE (S256)** is always sent. Home Assistant advertises it (`/.well-known/oauth-authorization-server`, `well-known-oauth.json`) and its documentation says "Use PKCE whenever you can, and always in a native app". On a cleartext address it closes a real race: a passive listener who sees the code in the response cannot redeem it, because codes are single-use and the verifier crosses the wire only in our own redemption. It costs about ten lines.

**Rendering steps.** `data_schema` is probatio's `to_field_list`, which keeps "the voluptuous-serialize shape" (probatio 0.13.0, `codecs/fields.py`). Measured shapes:

| Provider / step | Fields (from the live run) | Native rendering |
|---|---|---|
| `homeassistant`, `command_line` / `init` | `username` string, `password` string | Text field with `ContentType.Username` and secure field with `ContentType.Password`. "Sign in" is the main action. After success, `LocalAutofillManager.current?.commit()` lets the password manager save |
| `trusted_networks` / `init` | `user` select, options `[[id, name]]` | A row of large name tiles. One tap is the answer |
| any / `select_mfa_module` | `multi_factor_auth_module` select (only if the user has two or more modules) | Two or three large choices |
| any / `mfa` | `code` string; placeholders `mfa_module_name`, `mfa_module_id` | Number keyboard, `ContentType.SmsOtpCode` (the closest Compose content type; there is no app-OTP type), autofocus |
| unknown field of type `string`, `integer`, `float`, `boolean`, `select`, `constant` | as given | Generic text, number, switch, choice or static line. The label is the raw field name, and a name containing `password`, `secret` or `token` is masked, as the frontend does (`MASKED_FIELDS`) |

The copy for every known step, field, error (`invalid_auth`, `invalid_code`, `invalid_auth_module`) and abort (`login_expired`, `too_many_retry`, `not_allowed`, `unknown_error`) lives in our string resources, in English and German. Home Assistant's frontend also keeps these labels itself (`en.json`, `ui.panel.page-authorize.form.providers.*`) and gets none from the server, so a native client is no worse off than the frontend here.

**Choosing the method.** The app follows Home Assistant's order of `/auth/providers`, which is the order of the owner's `auth_providers` configuration. The first method is shown, and the others sit behind a quiet "Other way to sign in". This follows the owner's own setup and makes no guess. If trusted networks come first and bypass is on with a single user, the flow ends without input (`trusted_networks.py` lines 260 to 263), so sign-in takes zero taps.

**What Home Assistant does to a client, and the rules that follow from it** (all in source, all seen live):
- **Every failed request counts as a failed login.** That covers any status ≥ 400 on `/auth/login_flow` or `/auth/token`, every form that comes back with `invalid_auth` or `invalid_code`, and every failed WebSocket auth (`http/ban.py` line 107, `login_flow.py` line 292, `websocket_api/auth.py` lines 104 and 129). Each one writes a "Login attempt failed" persistent notification on the server. With `ip_ban_enabled`, the phone's IP is banned once a threshold is reached, and the ban lasts until someone edits `ip_bans.yaml`. The live run produced exactly one warning per deliberate failure, 12 in all. Rules: the main action goes into a pending state on tap, so a double tap cannot produce the 409 "Flow request already in progress". The field types sent are exactly the schema's types, so "User input malformed" cannot occur. No failed request to `/auth/token` is retried automatically (2.2).
- **The flow is bound to the phone's IP.** Answering from another source address gives 400 "IP address changed" (`login_flow.py` line 482, reproduced in `ip-address-changed.txt`). When the route changes during sign-in (2.4), the app starts a new flow and keeps the username. If the user was at the code step, they type the password again.
- **The code step has a 5-minute window from the start of the flow** (`MFA_SESSION_EXPIRATION`, checked against `created_at`). Then it ends with `login_expired`. After 5 wrong TOTP codes it ends with `too_many_retry` (`MAX_RETRY_TIME = 5`, seen live). Both lead back to the first step with a one-line reason.
- **The code is valid for 10 minutes and once.** It is redeemed at once.

**Password handling.** The password lives only in the ViewModel's memory and the text field state. It never goes into `rememberSaveable` or a `SavedStateHandle`, is never written, never logged (the release build does not log anyway), and is cleared after each submit. After process death the step, its flow id and the username come back, but the password does not. Rotation keeps it, because the ViewModel survives.

### 2.2 Access tokens and refresh tokens

**Storage.** One record, `SignIn`, holds the server (id, home name, addresses), the client id, the refresh token, the access token with its expiry, and two learned facts: the method type and whether the account is local-only.
- `:ha-client` serialises it with kotlinx.serialization (`SignIn.encode(): ByteArray`, `SignIn.decode(...)`), so the access token and refresh token stay `internal` and opaque to `:app`.
- `:app`'s `SignInStore` encrypts the bytes with AES-256-GCM (`Cipher.getInstance("AES/GCM/NoPadding")`, random 12-byte IV), using a Keystore key with alias `sign_in` (`KeyGenParameterSpec`: `PURPOSE_ENCRYPT or PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, `ENCRYPTION_PADDING_NONE`, 256 bits). It writes `sign_in.json` (`{"iv": …, "ciphertext": …}`, base64) atomically: temp file, then rename.
- No user authentication is required on the key, because the connection must come up on a cold start with no prompt.
- Jetpack Security is not used: all its APIs were deprecated "in favour of existing platform APIs and direct use of Android Keystore" (AndroidX security release notes, 1.1.0-alpha07 and later).
- `sign_in.json` and `pending_revocation.json` are excluded from cloud backup and device transfer: `dataExtractionRules` on API 31 and up, `fullBackupContent` on API 29 and 30. A Keystore key never leaves the phone, so a restored copy could not be decrypted anyway.
- If decryption fails (key lost, restored data), the app treats it as signed out. Connect opens with the last known home name and address filled in, and the user only types the password.
- On a cold start, `:app` decides between Home and Connect from the existence of `sign_in.json`, a file check with no decryption, so the first frame never waits for the Keystore.

**Refresh.**
- The access token lives 1800 s (`expires_in`, `ACCESS_TOKEN_EXPIRATION`).
- An authenticated WebSocket stays open after its access token expires. Home Assistant closes it only when the refresh token is revoked (`websocket_api/auth.py` line 117, which registers `async_auth_revoked`; seen live).
- So the app refreshes lazily: only when it is about to open a WebSocket or make a REST request (images), and the stored access token has under 5 minutes left. It never sends an expired access token, because that would be a counted failure.
- Refresh is single-flight behind a `Mutex`, and the new access token is written back into the encrypted record. Refresh tokens do not rotate: the response holds only `access_token`, `expires_in` and `token_type`.

**Refresh outcomes** (from `TokenView._async_handle_refresh_token`):

| Answer | Meaning | What the app does |
|---|---|---|
| 200 | New access token | Continue |
| 400 `invalid_grant` | Refresh token unknown: revoked in Home Assistant, or unused for 90 days (`REFRESH_TOKEN_EXPIRATION`, extended on every use, `auth_store.py` line 285) | The sign-in is gone. Delete the record and return to Connect, filled in, with "Signed out by Home Assistant." No retry |
| 400 `invalid_request` | Client id mismatch or malformed request: a defect of ours | Same as `invalid_grant`, so it cannot loop |
| 403 `access_denied` | Inactive user; a local-only user outside (`auth_util.py`: "User cannot authenticate remotely"); a trusted-networks sign-in outside its networks (`trusted_networks.py` line 227) | Not signed out. Remember the fact in the record. Show the notice ("Home Assistant lets this sign-in in only at home"). Try again only on the next route change to a local route |
| other status, I/O error | Server down, network gone | Retry with the connection's backoff (2.4) |

A trusted-networks sign-in (`ha_auth_provider: trusted_networks`) is never refreshed over a non-local route. The app knows the answer would be 403, and asking anyway would put a failed-login notification on the owner's server every time the phone leaves home.

**Revocation by Home Assistant.** Someone deletes the refresh token in their profile. Home Assistant then closes the WebSocket at once (seen live: "WebSocket closed by Home Assistant"). The reconnect's refresh gets `invalid_grant`, so the app goes to Connect as above. This costs exactly one "Login attempt failed" notification on the server (seen live). It cannot be avoided, because Home Assistant offers no unauthenticated way to ask whether a refresh token still exists.

**Sign-out.**
1. `POST /auth/revoke` with form `token=<refresh token>`, on the current address, with a 5 s timeout. The answer is always 200, and revocation never counts as a failed login. It "revokes the refresh token and every access token it ever created" (developer docs, auth API).
2. Close the WebSocket. Home Assistant closes it too.
3. Delete `sign_in.json` and the Keystore key `sign_in`. With the key gone, any copy of the file is useless (crypto-shredding).
4. If step 1 got no 200, write `pending_revocation.json`: the refresh token and addresses, encrypted under a second alias `pending_revocation`. The revocation is retried on later cold starts and route changes until it gets a 200. The record is dropped 90 days after the refresh token's last use, when Home Assistant forgets the refresh token anyway. The copy says "Signed out. Home Assistant will forget this phone once it is in reach again."
5. Go to Connect.

What else sign-out forgets (last known state, changes) belongs to the persistence decision. This option needs only the two files and the key.

### 2.3 Discovery and the first address

**2.3.1 What Home Assistant announces.** It announces `_home-assistant._tcp.local.`. The service name is the location name, and the TXT record holds `location_name`, `uuid`, `version`, `internal_url`, `external_url` and `base_url`. The SRV target is `<uuid>.local.` (`components/zeroconf/__init__.py` lines 252 to 288). Measured on 2026.11.3 (`mdns-*.json`):
- tidy answered `location_name "Home"`, `uuid b523…daac`, `internal_url "http://172.17.0.2:8123"` (the detected local IP, `helpers/network.py` line 289) and `external_url ""`.
- When several servers share a name on one network, the service name gets a suffix ("Home-3"), but `location_name` stays clean. The app therefore shows the TXT `location_name`, never the service name.
- A renamed home shows its new name only after Home Assistant restarts, because the announcement is built at start-up and nothing in `zeroconf/` listens for config changes. After a restart our server answered `location_name "Wohnung Köln"` in UTF-8.
- The container's IP changed across that restart (172.17.0.5 to 172.17.0.4). That is why the app follows the uuid and never a stored IP.

**2.3.2 How the app listens** (`:app`, `NsdManager`, the platform's own mDNS):

| Android | Discovery | Resolution | Local network access |
|---|---|---|---|
| 10 to 13, before T extensions 7 | `discoverServices("_home-assistant._tcp", PROTOCOL_DNS_SD, listener)` while Connect is visible | `resolveService`, one at a time, as the official app does (`HomeAssistantSearcher.kt`) | Open. Hold a `WifiManager.MulticastLock` (`CHANGE_WIFI_MULTICAST_STATE`) while discovering. NsdManager says apps must before T extensions 7 |
| 13 with T extensions 7, and 14 to 16 | the same | `registerServiceInfoCallback(serviceInfo, executor, callback)` (API 34, "Also in T Extensions 7"), which keeps addresses and TXT current | Open. The system manages multicast for foreground apps from T extensions 7 on |
| 17 (target 37) | `DiscoveryRequest.Builder("_home-assistant._tcp").setFlags(FLAG_SHOW_PICKER)`: the system lists the services, the user picks one | `registerServiceInfoCallback(NsdServiceInfo, …)` for the picked service. Later: `FLAG_USER_APPROVED_ONLY` rediscovers it with no UI | Granted for that service, "through `NsdServiceInfo.getHostAddresses()` on `NsdServiceInfo.getNetwork()`", and "this grant persists across reboots" (NsdManager class docs). `ACCESS_LOCAL_NETWORK` is not needed on this path |

Why this matters: from Android 17, an app that targets 37 has local network access "blocked by default", for every API including OkHttp. A blocked TCP connection "will typically result in a timeout error" (local network permission page, last updated 2026-11-25). Without a grant, the app cannot reach `192.168.x.x` at all. The picker is the platform's privacy-preserving path, of the same kind as the system photo picker the brief already chose for images. It means the app can reach only the one server the user picked on the local network, which turns "talks only to the user's Home Assistant" into something the operating system enforces. A local network "excludes cellular (WWAN) or VPN connections" (`Manifest.permission.ACCESS_LOCAL_NETWORK`), so external addresses and a Tailscale-style VPN need no grant.

**`ACCESS_LOCAL_NETWORK` itself** (runtime, protection level dangerous, in the Nearby devices group) is asked for only when the user enters a local address by hand on Android 17, or when the picker found nothing. One line says why ("To reach Home Assistant at home, allow access to your local network."). The platform's "permission request reset counter strategy" covers a user who said no before reading the reason. Denied: local addresses stay blocked, external addresses work, and Settings offers the system page.

**2.3.3 From an announcement to a server.** `:app` passes each resolved service as an `Announcement`: home name, port, host addresses, TXT map and its `Route` (2.4). `:ha-client` turns it into a `Server`: the id is the TXT `uuid` and the home name is `location_name`. The first address is `http://<host address>:<port>`, or the TXT `internal_url` when that is https and its host resolves to one of the announced addresses, so a certificate name can be checked. Rows are deduplicated by uuid. Two rows with the same name get the address as a second line.

**2.3.4 An entered address.** The input is parsed leniently.
- With a scheme, it is taken as written.
- Without one, the candidates are, in order: `https://host`, `https://host:8123`, and, only if the host resolves to a local address (2.5), `http://host:8123`, or the given port.
- Each candidate is probed with `GET /auth/providers`, unauthenticated, 3 s timeout, staggered by 300 ms. A JSON answer with `providers` identifies Home Assistant and also yields the sign-in methods. An unauthenticated GET is never counted as a failed login.
- 400 `onboarding_required` gives "Finish setting up Home Assistant first."
- A TLS failure gives "The phone does not trust this address's certificate." The app does not trust self-signed certificates on first use: a six-year-old cannot judge a fingerprint.
- `.local` names are resolved through NSD on the current Wi-Fi, which also gives the Android 17 grant when the service was picked.
- After a sign-in on an entered address, the app learns the server id by matching later announcements by URL: TXT `internal_url` or `external_url` equals one of the server's addresses from `network/url`. `get_config` carries no uuid (`core_config.py` `as_dict`).

### 2.4 Addresses and switching by themselves

**Where addresses come from.** After every `auth_ok`, the app sends `network/url`, which returns `{"internal", "external", "cloud"}` (`components/network/websocket.py` lines 69 to 101).
- It is not admin-only (only `network` and `network/configure` carry `require_admin`), and the live run confirmed it for a non-admin user.
- `internal` falls back to the detected local IP when none is configured.
- `cloud` is the Home Assistant Cloud remote address.
- Together with the address used at sign-in, these become `Addresses(entered, internal, external: List<Address>)`, with the external addresses in the order configured external, then cloud. They are rewritten into the record only when they change.

**Routes.** `:app` watches `ConnectivityManager.registerDefaultNetworkCallback` and reports a `Route`. A route is one of Local (Wi-Fi or Ethernet), Vpn or Cellular, plus that `Network`'s `socketFactory` and `getAllByName`. Every connection is opened on an explicit `Network`. This matters twice:
- A home Wi-Fi without internet is not the default network on many phones, yet the server is on it.
- On Android 17 the picker's grant applies on `serviceInfo.network`.

`:ha-client` stays pure Kotlin. It receives a `javax.net.SocketFactory` and a resolver, both JVM types, and hands them to OkHttp (`socketFactory`, `dns`).

**Home proof.** The phone is "at home" on a route when an announcement on that route carries the server's uuid. On Android 17 that is the approved service's `registerServiceInfoCallback`. Below 17 it is a short discovery, about 1.5 s, on each change to a local route. This needs no SSID, no location permission and no list of networks to keep. The official app asks the user to configure SSIDs, which requires the location permission (`ServerConnectionStateProviderImpl.isInternal`).

**Choosing an address** (one pure function in `:ha-client`, unit-tested):
1. **Proven local**: the announced address on a local route that has the home proof. Cleartext is allowed (2.5).
2. **Internal https** on a local or VPN route. The certificate proves the server.
3. **External addresses** (https): configured external, then cloud, on the default route.
4. **Unproven local cleartext**: the internal or entered `http://` address on a local or VPN route. It is tried only after every https candidate has *failed*, not merely been slower. This is the local-only server whose mDNS does not reach the phone.

Candidates are tried in that order, each next one starting 600 ms later if the earlier one has not answered yet, except step 4, which never races. "Answered" means the WebSocket received `auth_required`, which is sent before any credential. The first to answer wins and the others are closed. Only then is the access token sent, on the winner. `auth_ok` proves the server is ours: the access token is an HS256 JWT signed with a key only our server holds (`auth/__init__.py`, `async_create_access_token`).

**Switching while connected** keeps to one WebSocket.
- **Arriving home**: a local route appears and the uuid is announced. The app probes the proven local address with `GET /auth/providers` (1 s). If it answers, the app closes the external WebSocket, opens the local one and subscribes again. The screen keeps its state and only gets fresher. No notice appears, because the switch takes well under the grace time.
- **Leaving home**: the local `Network` is lost, the WebSocket bound to it fails at once, and the app reconnects on the default route through an external address. The notice appears only if this takes longer than the grace time (proposed 1 s, the design specification decides).
- **No route at all**: Connection becomes Offline.
- **Otherwise**: Reconnecting, with backoff of 0, 1, 2, 4, 8, 16, then 30 s, ±20 % jitter, reset on every route change and on return to the foreground.

The three states are the glossary's: Connected, Reconnecting, Offline.

**Settings → Connection** shows the home name, the address in use, whether it is the internal or the external address, and a calm "not encrypted" when it is cleartext. On Android 17 it also offers "Find at home again", which runs the picker again for when the grant was lost (section 6).

### 2.5 Cleartext in the safest workable way

**Policy** (one pure function, `Address.allowsCleartext(resolved, route)`, applied to *every* resolved address before the first byte):

| All resolved addresses are | Route | `http://` allowed |
|---|---|---|
| loopback (127/8, ::1) | any | yes |
| private (10/8, 172.16/12, 192.168/16, fc00::/7) or link-local (169.254/16, fe80::/10) | Local or Vpn | yes |
| the same | Cellular only | no |
| 100.64/10 (the address range of Tailscale-style VPNs) | Vpn | yes |
| 100.64/10 | Local or Cellular (carrier-grade NAT) | no |
| anything public | any | **no**: "This address isn't encrypted. Use the https address of your Home Assistant." |

The private, link-local and loopback ranges are exactly Home Assistant's own notion of local (`util/network.py`, `PRIVATE_NETWORKS`, `LINK_LOCAL_NETWORKS`).

**Proof before credentials.** Within what the policy allows, credentials (the password at sign-in, the refresh token, the access token) go over cleartext only to a proven local address (2.4, step 1). The one exception is step 4: no https address answers. The sign-in form on a cleartext address shows one calm line, "This connection isn't encrypted".

**Enforcement.** OkHttp 5.5.1 refuses cleartext that Android's `NetworkSecurityPolicy` does not permit (`RealRoutePlanner.kt` line 222, "CLEARTEXT communication to $host not permitted by network security policy"). But the network security configuration cannot express IP ranges. Its `<domain>` takes host names, and `cleartextTrafficPermitted` is either per domain or global. So the platform's switch must be open and the policy above is the gate. It is the single `Dns` that every connection in `:ha-client` uses. The connection's address and route are bound into it, it resolves on the route's `Network`, and it fails before connecting. Connections pin the resolved address, so a second DNS answer cannot swap it (DNS rebinding). The app has no other network code, and the update download is https to a fixed host.

`res/xml/network_security_config.xml`:
```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="true">
        <trust-anchors>
            <certificates src="system" />
            <certificates src="user" />
        </trust-anchors>
    </base-config>
    <domain-config cleartextTrafficPermitted="false">
        <domain includeSubdomains="true">github.com</domain>
        <domain includeSubdomains="true">githubusercontent.com</domain>
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </domain-config>
</network-security-config>
```
- `user` anchors let a household with its own CA (installed on the phone) use https at home, which is safer than cleartext. The official app does the same (its `network_security_config.xml`).
- The cost: Android 17 enables certificate transparency by default, but disables it in any configuration whose anchors include `user` (security-config docs). Home Assistant addresses therefore lose certificate transparency. The update hosts keep it, because their domain configuration has only system anchors.

Manifest additions: `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_LOCAL_NETWORK` (requested only on API 37 and only as in 2.3.2), `CHANGE_WIFI_MULTICAST_STATE` (used only before T extensions 7), `android:networkSecurityConfig`, `android:dataExtractionRules`, `android:fullBackupContent`.

### 2.6 Types and where they live

`:ha-client`. The public API uses app terms only. Sketch:
```kotlin
public class Server(public val id: ServerId?, public val homeName: String, public val addresses: Addresses)
@JvmInline public value class ServerId(public val value: String)
public class Addresses(public val entered: Address, public val internal: Address?, public val external: List<Address>)
@JvmInline public value class Address(public val url: String)

public class SignInMethod internal constructor(public val name: String, internal val type: String, internal val id: String?)

public sealed interface SignInStep {
    public class Form internal constructor(
        public val kind: Kind,                 // Credentials, WhoIsSigningIn, CodeMethod, Code, Other
        public val fields: List<SignInField>,
        public val error: SignInError?,        // WrongCredentials, WrongCode, Other
        internal val flowId: String,
    ) : SignInStep
    public class Stopped(public val reason: SignInStop) : SignInStep   // Expired, TooManyCodes, NotAllowedHere, Other
    public class Done(public val signIn: SignIn) : SignInStep
}
public sealed interface SignInField {          // Username, Password, Code, Choice(options), Text(label, isSecret), Number, Toggle
    public val key: FieldKey                   // opaque; carries Home Assistant's field name
}

public class SignIn internal constructor(/* server, clientId, refresh token, access token, expiry, method type, localOnly */) {
    public val server: Server
    public fun encode(): ByteArray
    public companion object { public fun decode(bytes: ByteArray): SignIn }
}

public class HomeAssistantClient(/* clientId, routes: Flow<Route>, announcements: Flow<Announcement>, initial: SignIn? */) {
    public val connection: StateFlow<Connection>
    public val signIn: StateFlow<SignIn?>                     // :app writes it with SignInStore; null means go to Connect
    public suspend fun find(input: String, route: Route): Server
    public suspend fun signInMethods(server: Server): List<SignInMethod>
    public suspend fun startSignIn(server: Server, method: SignInMethod): SignInStep
    public suspend fun answer(form: SignInStep.Form, answers: Map<FieldKey, String>): SignInStep
    public suspend fun cancel(form: SignInStep.Form)
    public suspend fun signOut()
}
```
- Protocol types live in `haclient.protocol`, internal: `LoginFlowStepJson`, `FieldJson`, `TokenJson`, `AuthProvidersJson`, `NetworkUrlMessage`.
- The mapping from login-flow steps to `SignInStep` goes into `HomeMapping.kt`, per the glossary's one-mapping-file rule.
- `:app` holds `ConnectScreen` and `ConnectViewModel` (discovery rows, address entry, one composable per `Form.Kind`, and the generic fields). It also holds `NsdDiscovery` (the three paths in 2.3.2), `LocalNetworkAccess` (picker and permission), the route watch, and `SignInStore`.

**Glossary consequences** (to be added before use if this option wins):
- The **Sign-in** row says "in the browser". It would read "Home Assistant's own sign-in flow, drawn by the app".
- New terms: **Sign-in method** (Home Assistant's auth provider, because `Provider` and `Handler` are banned name words), **Sign-in step**, **Sign-in field**, **Route** (the network a connection runs on: local, VPN or cellular), **Announcement** (one server's mDNS service as discovery sees it), **Home proof** and **Pending revocation**.
- The protocol type `AuthProvidersJson` contains the banned word `Provider` because it is Home Assistant's wire name. It needs an exception row or another name.

## 3. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "The app finds Home Assistant on the local network and shows it by name." | NSD on every Android version (2.3.2). The name is the TXT `location_name`, never an IP or a service name with a suffix. On Android 17 the system picker shows the names first, and our screen shows the chosen one |
| "Entering an address always works." | A lenient parse plus a probe of https, https:8123 and http:8123 (2.3.4). Exceptions, stated plainly: a public `http://` address is refused (2.5), and on Android 17 a local address needs the local network permission, without which the system blocks it. Every refusal says why and what to do |
| "Internal and external address switch by themselves." | The home proof is the server's own announcement of its uuid on the current Wi-Fi. Addresses come from `network/url` after every connect, and switching happens on route changes with one WebSocket (2.4). No settings, no SSID, no location permission. On Android 17 automatic local use needs the one-time picker grant, which first run gets anyway at home. Signing in from outside asks for it once in Settings |
| "Sign-in uses Home Assistant's own flow." | It is literally the flow the authorize page drives: same endpoint, same providers, same MFA modules, same errors and the same IP ban counting. Only the drawing is ours, at parity with the three step types the frontend renders |
| "Tokens are encrypted, refreshed, and revoked on sign-out." | AES-256-GCM with a Keystore key, a file excluded from backup, and crypto-shredding on sign-out. Lazy single-flight refresh with an error taxonomy that cannot loop. `/auth/revoke`, with a pending revocation when the server is out of reach |
| "No infrastructure from me. … Never use the official app's client id." | The client id is the existing repository URL, with a same-host redirect that the server never fetches (verified live). Nothing is hosted. The app never contacts it |
| "Plain-http local instances must work, in the safest workable way." | They work on Wi-Fi, Ethernet and VPN. Five layers: the range-and-route policy, address pinning, the home proof before credentials, PKCE against code theft, and on Android 17 the operating system's per-service grant. Settings says when the connection is unencrypted |
| "Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself." | No decryption before the first frame. The access token is stored, so a cold start needs one round trip to Connected. Reconnect with backoff, reset on route change. The notice follows the Connection state after a grace time |
| "No analytics, no crash reporter, no third-party SDKs. The app talks only to the user's Home Assistant and the update address." | No new dependency (OkHttp and kotlinx are already candidates). The client id is a string and is never contacted. On Android 17 the operating system limits local traffic to the picked server |
| "A six-year-old can use it." | Names, not addresses. Two or three taps. Name tiles for trusted networks. A password manager fills the form. No method jargon, no browser, no second app, and no later prompts |
| "Not in the beta: … multiple servers" | Discovery may list several servers. One is signed in, and the record holds one server |

## 4. What it costs

**Code**, estimated from the mechanism above:

| Concern | Module | Lines |
|---|---|---|
| Login flow calls, PKCE, code exchange | `:ha-client` | 160 |
| Step and field mapping (in `HomeMapping.kt`) | `:ha-client` | 120 |
| Public sign-in types | `:ha-client` | 90 |
| Refresh, outcome table, revocation, pending revocation | `:ha-client` | 150 |
| Address, cleartext policy, pinned `Dns` | `:ha-client` | 100 |
| Choosing and switching addresses | `:ha-client` | 200 |
| Announcement to server | `:ha-client` | 50 |
| Connect screen and ViewModel: rows, entry, one layout per step kind, generic fields, error and stop states | `:app` | 500 |
| NSD discovery, three paths | `:app` | 180 |
| Local network access (picker, permission, reason) | `:app` | 70 |
| Route watch | `:app` | 90 |
| `SignInStore` (Keystore, atomic file, pending revocation) | `:app` | 110 |
| Manifest, security configuration, backup rules | `:app` | 30 |
| **Total** | | **about 1,850** |

- About 40 string keys, in English and German.
- Tests stay within section 8 ("the Home Assistant protocol (parsing, reconnect, token refresh)"), about 300 lines in `:ha-client`:
  - mapping of recorded login-flow steps: the shapes are in `native_sign_in.log.json`
  - the refresh outcome table, including "no retry on 4xx"
  - the cleartext policy matrix
  - the order of candidate addresses
- Of the total, about 550 lines are specific to drawing the flow natively (driver, mapping, types, form layouts, copy). Discovery, storage, switching and cleartext cost the same under any sign-in variant.

**Dependencies:** none new. OkHttp 5.5.1 is already in the catalog as the candidate for the WebSocket and the REST sign-in calls. No `androidx.browser`, no `security-crypto`, no Credential Manager.

**Complexity:**
- The Connect screen has the most states in the app: discovery (searching, found, nothing found, not on Wi-Fi, permission needed), entry, four step kinds and their errors, three stops, and pending. Each one must be designed (brief section 5, "Every state is designed").
- The address chooser is the most delicate pure logic in `:ha-client`, after the protocol itself.

**For the emulator run** (`decisions/device-run.md`: the `android-37.0` image, the server at `10.0.2.2`):
- The scenarios sign in by entered address. `10.0.2.2` is private, so on API 37 the scenario must grant `ACCESS_LOCAL_NETWORK` first, for example with `pm grant`.
- The emulator's default network must be its Wi-Fi, not cellular. Otherwise the cleartext policy rightly refuses the address.
- The emulator cannot test discovery or the picker, because it sits behind NAT.

## 5. How it fails

| Situation | The user sees | Underneath |
|---|---|---|
| Wrong password | "Wrong username or password." Password cleared, focus on it | `invalid_auth`, counted by Home Assistant |
| Wrong code; five wrong codes | "That code didn't work."; then "Too many wrong codes. Start again." | `invalid_code`; `too_many_retry` |
| Code step after 5 minutes | "That took too long. Sign in again." | `login_expired` |
| Phone changes network during sign-in | The flow restarts quietly with the username kept. At the code step, the password is asked again | 400 "IP address changed", counted once |
| Server not onboarded | "Finish setting up Home Assistant first." | 400 `onboarding_required` |
| Not Home Assistant at that address | "No Home Assistant at this address." | Probe fails |
| Public `http://` address | "This address isn't encrypted. Use the https address of your Home Assistant." | Refused before connecting |
| Self-signed certificate | "The phone doesn't trust this address's certificate." | TLS failure; no trust on first use |
| Nothing found (mDNS blocked, VLAN, server in a container on a bridge) | "No Home Assistant found on this Wi-Fi", with "Enter address" | Entered address works; no home proof, so step 4 of the chooser applies |
| Android 17, local network permission denied | One line plus a button to the system page; external addresses still work | System blocks local traffic, TCP times out |
| Picker grant lost (renamed home, unknown platform behaviour) | Connection via the external address; Settings, "Find at home again" | `FLAG_USER_APPROVED_ONLY` finds nothing |
| Refresh token revoked or unused for 90 days | Connect, filled in: "Signed out by Home Assistant." | `invalid_grant`, one notification on the server |
| Trusted-networks or local-only sign-in away from home | Notice: "Home Assistant lets this sign-in in only at home." | No refresh off local routes, or one 403 and then none |
| Server stopped or restarting | Last known state, notice, reconnect by itself | Backoff, reset on route change |
| Sign-out while out of reach | "Signed out. Home Assistant will forget this phone once it is in reach again." | Pending revocation, retried up to 90 days |
| Keystore key lost, data restored to a new phone | Connect, filled in | Decryption fails, so signed out |
| A future Home Assistant adds a step type (passkeys, say) | "This Home Assistant asks for a sign-in step this app doesn't know yet." | **No way around it until the app is updated**, see section 6 |
| Process death during sign-in | Same step, username kept, password typed again | Flow id in saved state; the server keeps the flow in memory |
| Double tap on Sign in | Nothing extra | Pending main action; no 409 |

The worst failure this design prevents: a loop of failing refreshes or auth attempts that bans the phone's IP on a server with `ip_ban_enabled`. That locks the whole household out of that phone until someone edits `ip_bans.yaml`, and fills the owner's notifications. Every 4xx path above stops instead of retrying.

## 6. Weaknesses and risks, honestly

1. **Not the documented path for apps.** Home Assistant's auth API page tells apps to send the user to `/auth/authorize` in a browser. `/auth/login_flow` is documented only in the source docstring, and only the frontend uses it. When Home Assistant replaced voluptuous with probatio, it kept the field-list shape on purpose: probatio's `codecs/fields.py` says its output is "the voluptuous-serialize shape" that "config-flow frontends … consume". I have not checked older releases, so I make no claim about how long the shape has held. A future step type would need app work, and until then such a server cannot sign in through this app. That is the price of the native screens. The cheap remedy, if it ever happens, is a fallback to the browser with a loopback redirect (`http://127.0.0.1:<port>/` as both client id and redirect, with PKCE). The brief already verified it, and it would be about 150 lines. It is deliberately not built for the beta, because it would be a second sign-in path for a case that does not exist yet.
2. **The app handles the user's password.** RFC 8252 prefers an external browser, so the app never sees credentials. The official app embeds a WebView on `/auth/authorize` (`ConnectionViewModel.kt`), which is the same trust level. Mitigations are in 2.1. A reviewer may still count this against the option.
3. **The copy is ours.** Every known step, field, error and stop needs English and German strings. Fields of custom auth setups (for example `command_line` with extra fields) show their raw key as the label.
4. **The highest code and design cost of the three angles**: about 550 lines more than a browser-based sign-in, and the largest state set in the app (section 4).
5. **Android 17 brings two platform paths**: the picker and the permission. The picker's grant semantics are verified from documentation only, last updated 2026-11-25: whether it survives a rename of the home, and whether a split-DNS external name that resolves to the granted IP is covered. Neither can be tested in this sandbox or on the CI emulator. It goes under "check on a real phone".
6. **The home proof is not cryptographic.** An active attacker on the same Wi-Fi can announce a fake service with our uuid. Such an attacker could also read cleartext on that network directly, so the proof adds nothing against them. It does protect against the realistic accident: a foreign Wi-Fi with the same private range.
7. **Residual cleartext risk.** For a local-only server whose mDNS never reaches the phone, step 4 sends credentials to `http://<private address>` on whatever Wi-Fi the phone is on, once every https candidate has failed. On a foreign network with a host at that exact address and port, that host gets the access token and, if a refresh is due, the refresh token. The probability is low. It is the price of "must work".
8. **Public cleartext addresses are refused.** That departs from a literal reading of "Entering an address always works". My reading: "plain-http *local* instances" and "safest workable way" outrank that rule for public addresses. The lead should confirm.
9. **Trusting user CAs turns certificate transparency off** for Home Assistant addresses on Android 17. The alternative, system CAs only, pushes households with their own CA back to cleartext.
10. **A renamed home** shows its new name in discovery only after Home Assistant restarts. That is server behaviour (2.3.1).
11. **The client id names the repository.** People who see the profile page see the repository URL. That is honest, but the repository is public and the owner may prefer otherwise. The loopback id is the fallback, at the cost of being unrecognisable.

## 7. Evidence

**Prototype** (Python, standard library, against a throwaway server from the image `ghcr.io/home-assistant/home-assistant:2026.11.3` on port 8143, removed afterwards; the tidy instance was only queried by mDNS). The configuration was two auth providers (homeassistant, trusted networks), TOTP, `ip_ban_enabled` and a non-admin second user. Files are in `evidence/sign-in-and-connection/option-3/`:
- `native_sign_in.py` and `native_sign_in.log.json`. Every step was rendered generically from `data_schema` and answered by a scripted user:
  - owner with TOTP: credentials, then `mfa`, then one wrong code (`invalid_code`), then the right code, then `create_entry`. With the exchange, 334 ms.
  - non-admin user without MFA: one step, 314 to 425 ms.
  - trusted networks: a `user` select with the options "Owner" and "Kid", one answer, 6 ms.
  - five wrong codes: `abort too_many_retry`.
  - client id `https://github.com/hazymorning/Eule`: accepted with the same-host redirect. Redirects `eule://signed-in` and `https://example.org/done` were refused with 403 "Invalid redirect URI", and only then did the server try to fetch the client id page.
  - loopback ids `http://127.0.0.1/` and `http://127.0.0.1:47123/`: accepted.
  - without PKCE: accepted (PKCE is optional on the server, and the app always sends it).
  - `network/url` for a non-admin user: `{"internal": "http://172.17.0.5:8123", "external": null, "cloud": null}`.
  - `auth/refresh_tokens` lists `client_id: https://github.com/hazymorning/Eule`, `client_name: null`, `expire_at` 90 days ahead.
  - refresh: 200.
  - revoke: 200, and the open WebSocket was closed by the server at once.
  - refresh after revoke: 400 `invalid_grant`, plus a new "Login attempt failed" notification.
  - a bad access token on the WebSocket: `auth_invalid`, plus a notification.
- `ip-address-changed.txt`: a flow started from the host and answered from another container gave 400 "IP address changed".
- `mdns_probe.py`, `mdns-tidy-unicast.json`, `mdns-tidy-multicast.json`, `mdns-own-server*.json`: a one-shot mDNS query from an ephemeral port got a direct answer from Home Assistant's responder (RFC 6762, section 6.7) with PTR, SRV, A and TXT. The files also show the "Home-3" name suffix and the TXT before and after a rename and restart.
- `server-log-excerpt.txt`: one ban-counter warning per deliberate failure, and the fetch attempts for the mismatched redirects.
- `well-known-oauth.json`: the server's metadata (PKCE S256, revocation endpoint).

**Sources:** `sources.txt` lists every file and line relied on.
- Home Assistant core at tag 2026.11.3 (auth component, indieauth, auth manager and store, providers, MFA modules, `http/ban.py`, `auth_util.py`, WebSocket auth, `network/url`, `get_config`, zeroconf, network helpers).
- Home Assistant frontend 20261028.8 (`ha-auth-flow.ts`, `data/auth.ts`, `ha-form-string.ts`, `en.json`, `ha-refresh-tokens-card.ts`).
- contributors.home-assistant.io, auth API page.
- The official Android app (security configuration, discovery, internal detection, WebView sign-in).
- developer.android.com: local network permission; `NsdManager`; `DiscoveryRequest`; `Manifest.permission.ACCESS_LOCAL_NETWORK`; network security configuration; `KeyGenParameterSpec`; AndroidX security release notes; auto backup; Compose autofill and `ContentType`; `Network`; `ConnectivityManager`; reading network state.

**Not verified here** (no emulator in the sandbox, and the CI emulator sits behind NAT):
- the picker's look, and its grant across rename and reboot
- `FLAG_USER_APPROVED_ONLY` rediscovery
- the NSD resolve path on Android 10 to 13
- autofill with real password managers
- a Wi-Fi without internet as a non-default network
- Keystore behaviour on real phones

All of these go under "check on a real phone".

## 8. Questions this option puts to the decision

1. Refuse public cleartext addresses (2.5, weakness 8)?
2. Trust user CAs at the cost of certificate transparency for Home Assistant addresses (weakness 9)?
3. Client id = repository URL, or the loopback id (weakness 11)?
4. Glossary: the new Sign-in wording and the new terms in 2.6. Does the step mapping go into `HomeMapping.kt` (the rule as written) or into a second mapping file?
5. Test fixtures for the login flow: the tidy and grown instances have no MFA and no trusted networks. Either their owner adds a TOTP user to tidy, or the fixture naming rule gets a third folder for these recordings.
