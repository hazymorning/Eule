# Sign-in and connection: the case against the favourite

Decision: **Sign-in variant and connection handling**. Written 2026-12-01 by a fresh engineer who wrote none of the options. Under attack: the favourite in `comparison.md` §5, which combines option 2's web view sign-in with the connection handling of options 1 and 3.

## Verdict in short

The core holds. I tried to replace it and could not:
- The embedded web view stays.
- The uuid proof of home stays.
- Per-network sockets and a single Path B permission stay.

Three parts of the favourite are wrong or cannot be enforced as written. They must change before the decision is recorded:

1. **"Sign in over external https even at home" (§5.1) breaks sign-in for real households.**
   - It locks out local-only users and trusted-networks users whenever the external address is the Home Assistant Cloud URL.
   - The mDNS announcement offers exactly that URL by default.
   - It must go (A1).
2. **The cleartext policy (§5.4) cannot reach the one request that carries the password.**
   - The web view resolves and routes on its own.
   - The app cannot re-send the web view's POST through `:ha-client`.
   - The page must load on an address that the app has already resolved and checked, over the proven network (A2, A3).
3. **The reason given for storing the access token is overstated (§5.2).** On a home-only http server the refresh token still crosses the Wi-Fi in cleartext at almost every cold start (A4).

Two smaller claims are inaccurate (A5, A6). No rejected option beats the amended favourite (section 4).

## 1. Where the favourite breaks the brief or real homes

### 1.1 Signing in at the external https address locks out local-only and trusted-networks users

Favourite §5.1: "If the server announces an https external address, or `network/url` returns one, and it answers the preflight within 2 s, the page opens there even at home."

**What the server announces.** I read the zeroconf source in the running 2026.11.3 container (`homeassistant/components/zeroconf/__init__.py` lines 260–277):
- It sets `params["external_url"] = get_url(hass, allow_internal=False)`.
- `get_url` defaults to `allow_cloud=True` (`helpers/network.py` line 122).
- `_get_external_url` returns the configured `external_url` if there is one. Otherwise it falls back to `_get_cloud_url` (`helpers/network.py`, the body of `_get_external_url`).
- So every household with Home Assistant Cloud remote access and no own external URL announces the `*.ui.nabu.casa` address in TXT.
- Under the favourite, all of those households sign in through the cloud relay, even when the phone is on the same Wi-Fi as the server.

**Local-only users.** In `components/http/auth_util.py`, `async_user_not_allowed_do_auth` does this for a user marked "can only log in from the local network":
- `if is_cloud_connection(hass): return "User is local only"`
- Otherwise, `"User cannot authenticate remotely"` unless the remote address `is_local`.

`components/auth/login_flow.py` (around line 318) turns that into `403 "Login blocked: <reason>"` after the correct password. The frontend shows that message (`ha-auth-flow.ts` at tag 20261028.8, lines ~399–403: `if (response.status === 403) { … this._errorMessage = newStep.message`).

This hits the exact household the brief has in mind. A family that gives a child their own account typically marks it local-only. That child types the right password at home and reads "Login blocked: User is local only".

Port-forwarded external URLs fail the same way through hairpin NAT whenever the router rewrites the source to its public address.

**Trusted-networks users.** `auth/providers/trusted_networks.py` line 202–203: `if is_cloud_connection(self.hass): raise InvalidAuthError("Can't allow access from Home Assistant Cloud")`. A household that signs in without a password at home loses that path. They are suddenly asked for a password they may never have set, against "usable at once".

**What it costs in time.** A 2 s preflight comes first. Then the full authorize page is fetched through the internet relay. On top of that, the https page of the own instance registers the frontend's service worker "to start preloading" (`ha-authorize.ts` lines 292–296).

**What it gains.** One cleartext password crossing on the home Wi-Fi. That is the same exposure the household already accepts every time it opens Home Assistant in a browser at that address.

**A1.** Sign in on the proven internal address. Use its https form only if the internal address itself is https. Use an external address only when no internal address is reachable, which is the away-from-home case. Local-only users are then refused there by Home Assistant's own design, which is correct.

The favourite's refresh table already treats 403 as "not allowed on this route" (§5.2). The sign-in should follow the same logic.

### 1.2 The cleartext policy does not reach the web view

Favourite §5.4: "The policy is checked on every resolved address, by the single `Dns` that `:ha-client` uses, with the address pinned against DNS rebinding."

That `Dns` serves `:ha-client`'s own sockets. The sign-in page, and the `POST /auth/login_flow/<id>` that carries the password, run inside the web view's own network stack. That stack does its own name resolution on the process default network.

The app cannot take that request over:
- `WebViewClient.shouldInterceptRequest` sees a `WebResourceRequest`, whose public methods are only `getMethod`, `getRequestHeaders`, `getUrl`, `hasGesture`, `isForMainFrame` and `isRedirect` (developer.android.com/reference/android/webkit/WebResourceRequest).
- There is no body, so the app cannot replay the POST through its pinned client.
- The app can only allow or refuse by URL string.

"Before an http page loads, the cleartext policy (5.4) is applied" is therefore a check made before the load, on a resolution the web view never uses.

Name resolution makes this worse:
- The Android resolver resolves `.local` names only "starting from November 2021", only on devices that support it, and "VPN and mobile data connections are excluded from .local resolution" (source.android.com/docs/core/ota/modular-system/dns-resolver).
- The announced `internal_url` is often `http://homeassistant.local:8123`.
- A phone with an always-on VPN, a common setup among Home Assistant users, cannot load that page in the web view at all.

**A2.** For an http sign-in on a discovered server, load the page on the IPv4 private literal that `:ha-client` resolved through NSD and checked by policy, for example `http://192.168.1.10:8123`.
- Home Assistant accepts a private IP literal as the client id, and a refresh through other addresses still works. This is option 2's `probe.log` §1 and §3: `client_id = http://192.168.1.10:8123/io.github.hazymorning.zuhause` refreshed through the external name with 200. `indieauth` allows local IPs.
- Do not use IPv6 link-local addresses, which need a zone id, or global IPv6 addresses, which are non-local and so hit the `probe.log` §4 failure.
- For an entered http host name, keep the name: a reverse proxy may route by `Host`. Check its resolution right before the load, and accept the remaining time-of-check gap as the stated limit.
- https keeps its host name, so the certificate validates.

**A3.** During an http sign-in, bind the process to the proven `Network` with `ConnectivityManager.bindProcessToNetwork`, and release the binding afterwards. This enforces the route half of the policy ("private only over Wi-Fi, Ethernet or VPN") for the web view. If the Wi-Fi drops, the web view's sockets fail rather than move to cellular. It also fixes the case comparison §7 raised:
- Home Wi-Fi without internet, which in practice means every internet outage at home.
- Cellular stays the default network, so an unbound web view cannot reach the server.

**Open point.** Whether the web view's network stack follows the process binding is not stated in the `ConnectivityManager` reference. Verify it once on the CI emulator, then on a real phone. If it does not follow the binding, sign-in during an outage is a known limit, and the route rule for the password is not enforced.

### 1.3 Storing the access token does not keep the refresh token off the Wi-Fi

Favourite §5.2: "A cold start can then connect without sending the refresh token, which on a home-only http server would otherwise cross the Wi-Fi in cleartext at every start."

Access tokens live 30 minutes: `ACCESS_TOKEN_EXPIRATION = timedelta(minutes=30)`, `homeassistant/auth/const.py` line 5 in 2026.11.3, and `expires_in: 1800` in every probe log. Any cold start more than 30 minutes after the last refresh sends the refresh token anyway, which covers almost every start of a home app. The access token itself crosses in cleartext at every WebSocket `auth`.

**A4.** Storing the access token can stay, because it saves a round trip on a quick return. The record must state the real limit, which is what "the safest workable way" honestly means here:
- On a plain-http server, anyone who passively listens on the home Wi-Fi gets the refresh token within a day.
- The policy limits where cleartext goes, meaning local addresses on local routes. It does not make cleartext secret.
- Settings showing "unverschlüsselt" is the right, calm consequence.

### 1.4 Smaller inaccuracies

**A5.** §5.1 says: "Cookies and web storage are cleared afterwards. This also covers the service worker that the page registers." That is not documented.
- `WebStorage.deleteAllData()` "Clears all storage currently being used by the JavaScript storage APIs. This includes Web SQL Database and the HTML5 Web Storage APIs" (developer.android.com/reference/android/webkit/WebStorage). Service workers and the Cache Storage are not named.
- The case barely arises: the frontend registers a worker only on https or `localhost` (`supportsServiceWorker` in `src/util/register-service-worker.ts` at 20261028.8). Under A1 and A2 an http sign-in registers none.
- Nothing secret is left behind anyway. The redirect is caught before the frontend could store a token, and the frontend stores one only for its own `genClientId()` with the box checked.
- Fix: describe the clearing as hygiene, not as a guarantee, and drop the service-worker sentence.

**A6.** The Connect screen cannot show the home "by name" before the permission.
- On target 37, `NsdManager` discovery is gated by `ACCESS_LOCAL_NETWORK`. The page says "Use of framework-level classes that access the local network, for example, NsdManager".
- That permission is "part of the existing NEARBY_DEVICES permission group" (developer.android.com/privacy-and-security/local-network-permission).
- So the first screen is one calm action, the system dialog, and then the list. The favourite's "ask when the user taps the main action" implies this, but the Connect design must say it explicitly.
- The dialog's wording is the system's text for that group, which speaks of nearby devices. It is shown to a six-year-old's parent once. Check its exact text on an Android 17 phone.

## 2. Attacks I tried that do not hold

**RFC 8252 §8.12: the app could read the password.**
- Home Assistant tokens carry no scopes. The refresh token the app holds under every option already has the user's full rights, and for an admin it can mint long-lived tokens over the WebSocket.
- The password adds only the risk of reuse on other services. The owner installs the app from their own repository.
- Option 1, the only alternative that never sees the password, fails on Android 17. The browser needs its own local-network grant, which comparison §3 confirmed.
- The weakness is real but small, and it is shared with option 3.

**The own-origin client id hides Home Assistant's warning.** The alert is a notice for the user, not a defence: a malicious app controls its own web view anyway. Confirmed in `ha-authorize.ts` lines 160–182: the alert renders only when `!this._ownInstance`.

**The redirect is not caught.** `redirectWithAuthCode` in `src/data/auth.ts` (20261028.8, lines 89–112) ends in `document.location.assign(url)`. That is a script-initiated GET, which `shouldOverrideUrlLoading` sees. Confirmed.

**Use option 3's picker to avoid the runtime permission.**
- The picker grants one service on demand.
- Proving home by uuid and switching addresses by themselves need ongoing discovery. That is the "broad, persistent access" for which Path B is "required for complex use cases like home automation" (same Android page).
- Option 3 would need Path B too, so the picker saves nothing. The favourite is right to record it as rejected.

**The refresh breaks when the sign-in address changes.**
- A refresh compares the stored client id as a string: `if refresh_token.client_id != client_id` in `components/auth/__init__.py`.
- `indieauth` accepts domain names and local IPs on any route. Only a non-local IP literal fails, and the favourite already maps that to loopback.
- With A2 the client id becomes a private IPv4 literal, which works through every address (`probe.log` §3).

## 3. Hidden cost and failure modes on real phones

- **Sign-in during an internet outage at home.** Without A3 the web view cannot reach a home-only server. This is rare, but it happens exactly when a household most wants local control.
- **A server behind a reverse proxy with its own login.** Authelia or Cloudflare Access redirect to another origin, which the favourite's `shouldInterceptRequest` refuses. Sign-in is then impossible.
  - Option 3 fails here too. Only option 1 would pass, and it fails on Android 17 for other reasons.
  - State this as a limit of "Entering an address always works", next to comparison §6.1, rather than open the containment.
- **Password managers in the web view.** Autofill goes through the Android autofill framework, with the web domain set to the IP literal under A2. Credentials the user saved for `homeassistant.local` in the browser may not be offered for the IP. Check on a real phone with Google, Bitwarden and Samsung Pass. If they are not offered, the typing burden is the same under every option except option 1.
- **Cost.** A1 removes code: no preflight and no external-first branch. A2 and A3 add about 30 lines. The estimate of about 1,000 lines stands.

## 4. Does a rejected option or another combination do better?

- **Option 1** fails C2 on Android 17. Nothing here changes that.
- **Option 3** would enforce the cleartext policy on the password natively, which is its one real security edge over the web view. With A2 and A3 the web view comes close.
  - Option 3 still builds on `/auth/login_flow`, an endpoint Home Assistant does not document for apps. The documented path is "Send the user to `/auth/authorize`".
  - It costs about 1,300 lines more, and its picker advantage disappears (section 2).
- **A hybrid** (a native flow for username and password, the web view for the rest) would give the app two sign-in patterns, against "one pattern per concern".

**Recommendation.** Record the favourite with A1 to A6 written into it:
- A1: sign in on the proven internal address; external only when away.
- A2: for an http sign-in on a discovered server, use the resolved private IPv4 literal as the origin and client id.
- A3: bind to the proven network during sign-in, verified on the emulator.
- A4: honest wording about cleartext.
- A5: no service-worker claim.
- A6: the order of permission and discovery on Connect.

Add to "check on a real phone":
- a local-only user signing in at home on a server with Cloud remote access, which must succeed after A1;
- sign-in with the router's internet unplugged;
- sign-in with an always-on VPN;
- autofill on an IP-literal origin;
- the Android 17 dialog text.

## Sources

Home Assistant 2026.11.3 source, read inside the running `home-assistant-tidy` container under `/usr/src/homeassistant/homeassistant/`, identical to the 2026.11.3 tag on github.com/home-assistant/core:
- `components/zeroconf/__init__.py` lines 260–277: TXT `external_url = get_url(hass, allow_internal=False)`.
- `helpers/network.py`: `get_url(... allow_cloud=True ...)` at line 122, and `_get_external_url`, which falls back to `_get_cloud_url`.
- `components/http/auth_util.py`: `async_user_not_allowed_do_auth`, with "User is local only" and "User cannot authenticate remotely".
- `components/auth/login_flow.py` around line 318: `403 "Login blocked: …"`.
- `components/auth/__init__.py` lines 393 and 464: the same check on token exchange and refresh. Also `refresh_token.client_id != client_id`.
- `auth/providers/trusted_networks.py` lines 202–203: "Can't allow access from Home Assistant Cloud".
- `auth/const.py` line 5: `ACCESS_TOKEN_EXPIRATION = timedelta(minutes=30)`.

Home Assistant frontend at tag 20261028.8, fetched from raw.githubusercontent.com/home-assistant/frontend/20261028.8/:
- `src/auth/ha-authorize.ts` lines 160–182 and 292–296.
- `src/auth/ha-auth-flow.ts` lines 260–275 and ~399–403.
- `src/data/auth.ts` lines 89–112.
- `src/util/register-service-worker.ts`: `supportsServiceWorker`.

Android:
- https://developer.android.com/reference/android/webkit/WebResourceRequest: the public methods, with no request body.
- https://developer.android.com/reference/android/webkit/WebStorage: what `deleteAllData` clears.
- https://developer.android.com/privacy-and-security/local-network-permission: the NEARBY_DEVICES group, NsdManager gated, web view inheritance, Path B "required for complex use cases like home automation".
- https://source.android.com/docs/core/ota/modular-system/dns-resolver: `.local` resolution "starting from November 2021", "VPN and mobile data connections are excluded".

Earlier evidence reused: `evidence/sign-in-and-connection/option-2/probe.log` §1, §3 and §4.

No prototype was built. The decisive points (A1, A2) are settled by the server and platform source above. A3 needs a device, and is listed as open.
