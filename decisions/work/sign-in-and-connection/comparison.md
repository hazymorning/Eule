# Sign-in and connection: comparison of the three options

Decision: **Sign-in variant and connection handling**. Written 2026-12-01 by the comparing engineer. Inputs: `option-1.md` (Custom Tab, loopback listener), `option-2.md` (own-origin web view), `option-3.md` (native login flow), their evidence under `evidence/sign-in-and-connection/`, and the re-checks in section 3.

**Favourite: a combination.** Sign-in as in option 2: Home Assistant's own page in a web view, with the client id and redirect on the server's own origin. Connection handling as in options 1 and 3: the server's announced uuid as proof of home, connections bound to a network, and an upgrade that connects before it disconnects. Token lifecycle, revocation and cleartext rules come from 1 and 3. The reasons are in section 5. A fresh agent must still argue against this before it is recorded (section 7).

## 1. Criteria and weights

The weights come from the brief's principle order (usable at once, child-proof), the quality bar, the engineering standard (small surface, one pattern per concern, every dependency justified), and risk and cost. Each option scores 1 (poor) to 5 (best) on each criterion.

| # | Criterion | Weight | What counts |
|---|---|---|---|
| C1 | Brief rules on sign-in | 15 | "Home Assistant's own flow", no infrastructure, no official client id, "talks only to the user's Home Assistant". Also, whether Home Assistant documents the path for apps |
| C2 | Works on Android 17 at home | 15 | Target 37 blocks the local network by default. A plain-http server that is only reachable on the home network is the common case. Fewest system prompts, no second app's permission |
| C3 | Security | 15 | Who sees the password, where tokens go in cleartext, protection on a foreign Wi-Fi with the same subnet, PKCE, storage at rest, revocation |
| C4 | What the user sees | 15 | Taps, app switches, alarming text, calm copy, consistency with our design ("nothing looks machine-made"), "a six-year-old can use it" |
| C5 | Addresses switch by themselves | 10 | No SSID and no setting; Wi-Fi without internet; no notice on a planned switch; no failed-login notifications or IP ban on the owner's server |
| C6 | Robust to change | 10 | Depends only on documented Home Assistant and Android behaviour, not on a browser's choices or an internal endpoint |
| C7 | Cost and simplicity | 10 | Lines of code, moving parts, new dependencies, one pattern per concern |
| C8 | Verifiable | 10 | Can be proven in this sandbox, the render harness and the CI emulator run, rather than only on a real phone |

## 2. Are the options really different?

**Sign-in:** yes, all three differ:
- Option 1 uses an external browser and returns through a loopback listener.
- Option 2 uses an embedded web view and catches the redirect.
- Option 3 has no web page: the app drives `/auth/login_flow` and draws the steps itself.

These are three different trust models, UIs and failure modes.

**Connection handling:** there are only two families.
- Options 1 and 3 both prove home by the uuid in the server's mDNS announcement, and both open connections on an explicit `Network`.
- Option 2 orders addresses by the transport of the default network.

Option 3 adds a staggered race between candidates and the Android 17 service picker. That is a real variant inside the uuid family, so no fourth proposal was developed. The other families a fourth proposal could use are already ruled out:
- SSID matching needs location permission and setup, against "a six-year-old can use it". All three proposers reject it, as does `ServerConnectionStateProviderImpl.isInternal` in the official app.
- Polling breaks "No polling".

## 3. Claims that decide the outcome, re-checked

| Claim | Who relies on it | Check | Result |
|---|---|---|---|
| Web view traffic inherits the app's local-network grant on Android 17 | 2 | developer.android.com/privacy-and-security/local-network-permission: "Traffic originating from Android Webviews that require local network access will inherit permission state from the host app" | **Confirmed.** The page says nothing comparable for Custom Tabs. A browser is a separate app with its own grant ("Browsers: … should use … `android_getnetworkblockedreason`"). So option 1's R2 is real: for a server reachable only on the home network, the user's browser needs its own local-network access |
| Accepting an incoming TCP connection needs the permission | 1 (R3) | same page, table: "Accepting an incoming TCP connection — yes". Loopback is not mentioned | **Open.** It may block option 1's listener when the permission is denied |
| The picker grants access to one service without `ACCESS_LOCAL_NETWORK` | 3 | same page, Path A and "Other Use Cases": "Connections to IP addresses obtained this way don't require the ACCESS_LOCAL_NETWORK permission". Path B: "required for complex use cases like home automation" | **Confirmed** for the app's own sockets. Whether a web view inherits a per-service picker grant is not stated |
| Blocked TCP connections time out rather than fail | all | same page, "Errors": "TCP Connections will typically result in a timeout error" | **Confirmed.** The permission must be checked before connecting |
| `shouldOverrideUrlLoading` sees the page's script redirect | 2 | WebViewClient reference: called for "navigations initiated by JavaScript code … or by an HTTP redirect"; "not called for POST requests"; returning `true` aborts the load | **Confirmed.** The frontend uses `location.assign` (GET). The official app catches its own redirect the same way (`ConnectionViewModel.kt`, cited in option 2's sources) |
| An own-origin redirect shows no warning and no "Keep me logged in" | 2 | Frontend `ha-authorize.ts` at tag 20261028.8, fetched from GitHub: the alert renders only when `!this._ownInstance`, and `_ownInstance = true` when `url.host === location.host` (lines 160–182 and 294–296). `ha-auth-flow.ts` line 260 shows the box only when `clientId === genClientId()` | **Confirmed.** Option 1's loopback id always shows the yellow warning "You're about to give http://127.0.0.1:<port>/zuhause access" |
| Home Assistant accepts an own-origin client id with a path | 2 | Live tidy 2026.11.3, read-only in effect: `POST /auth/login_flow` with `client_id = redirect_uri = http://localhost:8123/io.github.hazymorning.zuhause` returned the `init` form. The flow was then deleted (`DELETE` → 200). No registry was touched and no failed attempt was made | **Confirmed** (in line with option 2's `probe.log` §1) |
| Home Assistant documents `/auth/authorize` for apps, not `/auth/login_flow` | 3 (weakness 1) | contributors.home-assistant.io/core/internals/auth-api: "Send the user to `/auth/authorize` on their instance". `login_flow` is not mentioned. Also: "Use PKCE whenever you can, and always in a native app" | **Confirmed.** Option 3 builds on an endpoint that only the frontend uses |
| Chrome launches an app from a navigation only with a user gesture | 1 (R1) | developer.chrome.com/docs/android/intents: not "initiated without user gesture"; "A JavaScript timer tried to open an application without a user gesture" | **Plausible but unverified.** Home Assistant's redirect runs after an async fetch that follows the click. The return hop may need the user to close the tab. Option 1 already treats that as the fallback |
| Chrome's https-by-default warns on local http sign-in pages | 1 | blog.google/security/https-by-defau: Chrome 154 enables "the public-sites variant by default"; private sites such as "local IP addresses like 192.168.0.1" and single-label hostnames are excluded | **No warning by default** for private IPs. A user who opted into warnings for private sites gets one. `.local` is not named |

The rest of the evidence was not repeated, because all three proposers measured the same facts on 2026.11.3 and their logs agree:
- PKCE is enforced once a challenge is sent.
- A code is single-use, and a failed exchange also uses it up.
- A refresh must repeat the original client id.
- Refresh tokens do not rotate, and expire 90 days after last use.
- Revoke always answers 200 and closes the WebSocket.
- Every refused auth request raises "Login attempt failed" and counts toward the IP ban.

## 4. Scores

| Criterion (weight) | 1: Custom Tab + loopback | 2: own-origin web view | 3: native login flow |
|---|---|---|---|
| C1 Brief rules (15) | **5**. Home Assistant's own page in the user's browser, on the documented `/auth/authorize` path, as RFC 8252 B.2 recommends | **4**. Home Assistant's own page and the documented path. But it is an embedded user agent, which RFC 8252 §8.12 says "MUST NOT" be used; the official app does the same. Safe Browsing and metrics are off, so it talks only to the server | **3**. It is Home Assistant's flow, but not its page, and the endpoint is not documented for apps. A strict reader of "own flow" could reject it |
| C2 Android 17 at home (15) | **2**. The browser needs its own local-network access for a home-only http server, outside the app's control (confirmed above). The listener may need the permission (open). The mitigation is signing in over external https, which home-only servers lack | **5**. The web view inherits the app's single Path B grant (confirmed). One system dialog in total | **4**. The picker avoids the broad permission (confirmed), but an entered local address still needs Path B. That makes two platform paths, and the grant's behaviour across rename and rediscovery is unverified |
| C3 Security (15) | **4**. The app never sees the password, the only option of the three that can say so. PKCE, uuid proof, refresh over https first. The code lands in browser history but is useless without the verifier | **3**. The app could read the password (a promise in code). No address bar. Its address order sends the access token over cleartext to any host at the internal IP on a foreign Wi-Fi (its own weakness 4). The access token is never stored, which is good | **3**. The app holds the password by design. Its cleartext policy is the strongest: it is checked per resolved address and route, the address is pinned against DNS rebinding, and credentials go only to an address proven by uuid |
| C4 What the user sees (15) | **2**. The app switches to the browser and shows a yellow warning naming a loopback URL. The return hop may need a manual close. The browser's password manager works best | **4**. The page stays in the app, with no warning and no dead checkbox. The style breaks: Home Assistant's logo and "Welcome home!" with an exclamation mark. The design critic must accept this as "Home Assistant's own flow" | **5**. Our design and our German copy. Two taps. Name tiles for trusted networks. The price is the largest state set in the app |
| C5 Switching (10) | **5**. Proven, assumed and unproven candidates; per-network socket factory, so it works on Wi-Fi without internet; connects before disconnecting; never retries a refusal | **2**. Follows the default network only: a home Wi-Fi without internet that is not the default network loses the internal address. No proof of home. Disconnects and reconnects on every switch | **5**. Same family as option 1, plus `network/url` (non-admin, includes the cloud address) and a staggered race up to `auth_required` before any credential |
| C6 Robust to change (10) | **3**. The Home Assistant side is documented. The return hop and local-network access depend on each browser (Chrome, Samsung Internet, Firefox) and on Chrome's Local Network Access, which is still tightening | **4**. Documented path, with the official app as precedent. The low risk is that Home Assistant starts blocking web views | **2**. An internal endpoint. A new step type, or a custom auth provider that changes the authorize page, blocks sign-in until the app is updated, with no fallback built |
| C7 Cost (10) | **2**. About 1,100 lines, plus `androidx.browser`, a listener, an intent filter, `singleTask` and a custom scheme | **5**. About 565 lines, no new dependency | **1**. About 1,850 lines and about 40 strings. About 550 lines are only for drawing the flow natively |
| C8 Verifiable (10) | **1**. None of R1 to R4 can be checked here. CI needs Chrome on the image, plus its own permission prompts | **4**. The system web view is on the image; the flow was proven with real Chromium standing in; UiAutomator reaches the fields by their labels | **5**. The protocol was proven end to end in Python against 2026.11.3, MFA included. Native screens render in the harness |
| **Weighted (of 500)** | **305 (61 %)** | **390 (78 %)** | **355 (71 %)** |

Option 2's sign-in wins clearly. Its connection handling scores lowest, because C5 and part of C3 drag it down. Those weaknesses do not belong to the web view. They come from option 2's choice to follow the default network only, and options 1 and 3 have already solved them. That is why a combination is justified.

## 5. Favourite: option 2's sign-in with options 1 and 3's connection handling

### 5.1 Sign-in (from option 2, with one change from option 1)

- **The page.** `ConnectSignIn` is a step of `ConnectScreen` that hosts a `WebView` on `<origin>/auth/authorize`.
  - The client id and `redirect_uri` are both `<origin>/<packageName>`, so Home Assistant shows no warning alert and no "Keep me logged in" box.
  - If the origin's host is a non-local IP literal, they are `http://127.0.0.1/<packageName>` instead. Home Assistant accepts such an IP only when it equals the request's host and port, so a later refresh through another address would fail (option 2, `probe.log` §4).
  - PKCE S256 and a random `state` are always sent.
- **Catching the code.** `shouldOverrideUrlLoading` takes the code when the URL starts with the redirect URI and the `state` matches, and cancels that load.
- **Containment.**
  - `shouldInterceptRequest` refuses every other origin.
  - Links to other origins open in the user's browser.
  - Safe Browsing and WebView metrics are off.
  - The view has no JavaScript bridge and injects nothing.
  - Cookies and web storage are cleared afterwards. This also covers the service worker that the page registers for its own instance (`ha-authorize.ts` line 295).
- **Change from option 1 §3.2.** If the server announces an https external address, or `network/url` returns one, and it answers the preflight within 2 s, the page opens there even at home. The password then never crosses the Wi-Fi in cleartext. Otherwise the page opens on the internal or entered address. Before an http page loads, the cleartext policy (5.4) is applied.
- **Why the web view over the other two.**
  - **Over option 1.** On Android 17 it is the only browser-page variant that works with the app's single permission. It shows no loopback warning and depends on no browser's redirect rules. It is half the code, and it can be tested on the CI image.
  - **Over option 3.** It shows Home Assistant's own page, the path Home Assistant documents for apps. MFA, trusted networks and custom providers keep working with no copy or states of ours. It costs about 1,300 fewer lines.
  - **What it gives up.** Option 3's fully native look, and option 1's guarantee that the app never sees the password. Option 3's native flow stays the known fallback if web views are ever blocked.

### 5.2 Tokens (from options 1 and 3)

- **One record.** It holds the server id, home name, addresses, client id, refresh token, and access token with its expiry.
- **Encryption.** AES-256-GCM, using an Android Keystore key with no user-authentication requirement.
- **Where it lives.** In `noBackupFilesDir`, so no backup rules are needed (option 1). It is written through whatever single persistence pattern the architecture decision fixes.
- **The access token is stored too.** That differs from option 2. A cold start can then connect without sending the refresh token, which on a home-only http server would otherwise cross the Wi-Fi in cleartext at every start.
- **Unreadable record.** It counts as signed out. Connect opens with the server already filled in.
- **Refresh.**
  - Lazy, only before a WebSocket `auth` or an image request, and only when the access token expires within 60 s.
  - One refresh at a time.
  - Never sends an expired access token.
  - Never retries a refusal.
  - A 400 from a proven address means signed out.
  - A 403 means "not allowed on this route", and the next try waits for a route change.
  - A trusted-networks or local-only sign-in is never refreshed off the home network (option 3 §2.2).
- **Sign-out.** `/auth/revoke` with the refresh token. If the server cannot be reached, a pending revocation is kept and retried until it gets a 200, or until 90 days after last use (options 1 and 3). Option 2's "sign out on this phone only" is not taken, because it breaks "revoked on sign-out".

### 5.3 Discovery and addresses (from options 1 and 3)

- **Discovery.**
  - `NsdManager` on `_home-assistant._tcp`. The home name is TXT `location_name`, never the suffixed service name (option 3 §2.3.1). Rows are de-duplicated by `uuid`.
  - Below T extensions 22, resolve one service at a time. Below T extensions 7, hold a multicast lock.
- **Android 17.** Path B: ask for `ACCESS_LOCAL_NETWORK` once, when the user taps the main action on Connect. That is a single pattern, the one the platform names for home automation, and it is required anyway because the web view inherits the app's *permission state*. A per-service picker grant is not documented to reach a web view.
  - If the user denies it, external https addresses still work, and the permission's reset counter allows asking again later.
  - The picker is recorded as a rejected alternative, not built.
- **Address candidates.** One pure function, `candidates()`, from option 1 §3.8, with trust levels Proven, Assumed and Unproven. "Proven" means the stored uuid was seen on this very link.
  - Internal connections use that `Network`'s socket factory, so a home Wi-Fi without internet still works.
  - Addresses are learned from the TXT record at discovery, then from `network/url` after every `auth_ok`. It is not admin-only and it includes the cloud address (option 3 §2.4, verified live).
- **Switching.**
  - All triggers are events: a network callback, discovery seeing the server, or a lost connection.
  - Arriving home connects before it disconnects, so the connection stays Connected and no notice shows.
  - Leaving home disconnects first, then reconnects. The notice shows only after the grace time.
- **Racing candidates.** Option 3's stagger (600 ms, a winner decided at `auth_required`, before any credential is sent) is optional. The `:ha-client` owner adopts it if measurements show slow fallbacks.

### 5.4 Plain http (option 3's policy, option 2's enforcement)

- **Policy.** Option 3's table in §2.5:
  - Loopback is allowed on any route.
  - Private and link-local addresses are allowed only over Wi-Fi, Ethernet or a VPN.
  - 100.64/10 is allowed only over a VPN.
  - Public addresses are never allowed.
- **Enforcement.** The policy is checked on every resolved address, by the single `Dns` that `:ha-client` uses, with the address pinned against DNS rebinding.
- **The platform switch.** The network security config allows cleartext in `base-config`, because it cannot express address ranges.
  - Trust anchors are system plus user, so a household with its own CA gets https.
  - A `domain-config` for the update host keeps system anchors only, and with them certificate transparency.
- **Credentials over cleartext.** Credentials go over cleartext only to a Proven address, or to an Unproven one after every https candidate has failed.
- **The user sees it.** Settings shows "unverschlüsselt" when the connection uses cleartext. There is no dialog.

### 5.5 Cost

About 1,000 lines without the Connect UI:
- Option 2's sign-in and storage, about 300 lines.
- Options 1 and 3's discovery, candidates, switching, cleartext policy, refresh table and pending revocation, about 700 lines.

Tests stay within section 8 of the brief, about 250 lines: address parsing and locality, every row of `candidates()`, the refresh outcome table, and redirect matching. No new dependency.

## 6. What the decision asks of the lead

Every option shares these points, so they do not change the favourite.

1. **Deliberate exceptions to "Entering an address always works".**
   - Plain http to a public address is refused, with the reason given.
   - https with a certificate the phone does not trust is refused, with no trust on first use.
   - On Android 17, a local address needs the local network permission.

   All three proposers make these exceptions. I agree: "safest workable way" and "plain-http *local* instances" outweigh the literal rule for public addresses.
2. **Home Assistant's page inside the app.** It shows Home Assistant's logo and "Welcome home!" with an exclamation mark. The brief asks for Home Assistant's own flow, so this is not a violation of section 5, but the design critic should be told in advance.
3. **Trusting user CAs.** This turns off certificate transparency for Home Assistant addresses on Android 17. The update host is kept apart by its own `domain-config`.

## 7. For the fresh agent who argues against the favourite

The strongest attacks to test:
- **RFC 8252 §8.12.** An embedded user agent means the app could see the password. Option 1 is the only alternative without that, and it fails C2 on Android 17.
- **The web view and the default network.** The web view uses the default network. On a home Wi-Fi without internet where cellular stays the default, the sign-in page at an http internal address may not load. A remedy is binding the process to the Wi-Fi network during sign-in only (`ConnectivityManager.bindProcessToNetwork`); it is untested.
- **Password managers.** Autofill in a web view on a real phone (Google, Bitwarden, Samsung Pass).
- **Signing in over external https at home.** Whether this adds a noticeable delay through Home Assistant Cloud.

## 8. Check on a real phone

- Web view sign-in on Android 17:
  - the permission dialog and the deny path;
  - autofill;
  - dark mode;
  - Wi-Fi without internet.
- Discovery time on real Wi-Fi, on Android 10 to 12 (multicast lock) and on 14 or later.
- Switching from external to internal when coming home, and back, without a notice.
- Whether a Tailscale 100.64/10 address counts as local network for the permission.

## Sources (re-checked for this comparison)

- https://developer.android.com/privacy-and-security/local-network-permission: web view inheritance, Path A and Path B, picker grant, incoming TCP, timeout on blocked TCP.
- https://developer.android.com/reference/android/webkit/WebViewClient: `shouldOverrideUrlLoading`, which covers navigations started by JavaScript and HTTP redirects, and is not called for POST.
- https://contributors.home-assistant.io/core/internals/auth-api/: "Send the user to `/auth/authorize`"; PKCE "always in a native app"; revoke "revokes the refresh token and every access token it ever created".
- https://github.com/home-assistant/frontend/blob/20261028.8/src/auth/ha-authorize.ts, lines 160–182 and 294–296: the alert only for another instance. `ha-auth-flow.ts` line 260: the box only for `genClientId()`.
- https://developer.chrome.com/docs/android/intents: an external app is not launched "without user gesture".
- https://blog.google/security/https-by-defau/: Chrome 154 public-sites default; private IPs and single-label hosts excluded.
- Live tidy 2026.11.3 at localhost:8123: `GET /auth/providers` and one own-origin `login_flow` start and delete, both 200.
