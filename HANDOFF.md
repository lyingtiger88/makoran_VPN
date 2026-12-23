# Makoran VPN - Development Handoff

## Brand identity update
- Established a shared Makoran VPN visual identity in `branding/makoran-icon.svg`.
- Visual language: deep navy, electric blue/turquoise, shield + M, Balochi-inspired embroidery geometry, Makran mountain/sea and sailing-vessel references.
- Android launcher resource `android/app/src/main/res/drawable/ic_makran.xml` was updated to match the brand direction.
- Android manifest continues to reference the vector launcher resource. Future platform clients must derive their icons from the shared SVG and preserve the same visual language.
- See `branding/README.md` for platform export and integration requirements.

## Implemented in 0.4.0
- Added the official WireGuard Android tunnel library.
- Added Android's required WireGuard VpnService declaration.
- Added a Gaming VPN screen with configuration paste/import, Android VPN permission flow, connect and disconnect controls.
- Configuration text is parsed in memory and is not stored in preferences or logged.
- Debug APK is built by GitHub Actions.

## Not implemented
- No production WireGuard servers or backend provisioning.
- No Xray engine or engine-switching UI.
- No game-specific server directory, automatic route optimizer, live jitter/packet-loss measurements or per-app game picker.
- No subscription/payment integration.
- Native iOS, Windows, macOS, Linux and web clients do not yet exist; branding assets are prepared for those future targets, not a claim that those apps have been implemented.

## Build and test
- CI build status and artifact are available from the Android Debug APK workflow.
- A successful compile does not prove a live tunnel works; test on a device with a valid server configuration.
- Never commit real WireGuard private keys, preshared keys or server credentials.


## MSN-GUARD base adoption audit (2026-12-23)
- Audited `mbm110/MSN-GUARD` master at `be66fa50d7180bbcd933d5862e1ab0330b1b4b82` as the intended technical foundation.
- Decision: adopt its Android VPN lifecycle, TUN stack, native engines, transport integrations, health checks, profiles, MTU probing, split routing and CI architecture while preserving Makoran's own brand and product identity.
- Audited external node sources: SHARD mirrors public VLESS/Trojan configs from `patterniha/Free-Configs`; these are not owned or guaranteed production servers. WARP, Tor and Psiphon are external infrastructures, not Makoran-owned servers.
- Licensing gate: MSN-GUARD root and Aether are AGPL-3.0; Aether branding is not licensed for reuse. AnyTLS is quarantined because its vendored upstream README reports no upstream LICENSE. All vendored components require an inventory of notices/licenses.
- A detailed Persian audit and migration plan is in `MSN_GUARD_BASE_AUDIT.fa.md`.
- Work branch: `integration/msn-guard-foundation`.
- No upstream source has been imported yet; no live public node has been approved as a production endpoint; no APK has been built from the new base. The full source tree is ~1.1 GB and should be transferred with local Git operations on the development VM, not by creating thousands of individual GitHub API file writes.


## User-approved integration scope (2026-12-23)
- Preserve the existing Makoran visual identity and artistic UI assets; do not replace the Makoran design language with MSN-GUARD styling.
- Adopt MSN-GUARD's service taxonomy and server presentation hierarchy as the information architecture, then render those categories inside Makoran's existing visual system.
- Import the tested upstream server/node definitions and their exact connection metadata without normalizing, rewriting, or silently dropping protocol fields. Preserve source provenance and source revision for every imported endpoint.
- Bring across the corresponding connection engines and lifecycle code required by each imported service. A server entry is not considered integrated merely because it appears in the list.
- Preserve protocol distinctions and source groupings, including SHARD/VLESS/Trojan, WireGuard, Psiphon, Tor/bridges, WARP/MASQUE, DNS tunnel and other engines actually present in the pinned upstream revision. Do not invent support for a service absent from the source.
- Keep externally sourced/public nodes distinguishable from infrastructure owned or operated by Makoran. Keep the upstream node refresh mechanism and health checks only after validating their source, security, and licensing implications.
- Maintain a migration parity test: compare imported server records against the pinned upstream source byte-for-byte or field-for-field, and test each service's connect/disconnect path on Android 13 before release.
- Current execution status: this is an approved implementation requirement, not a claim that source code or server records have already been imported. The actual code migration and device tests remain pending local Git/build work.


## AI Friendly service (2026-12-23)
- Added a separate AI Friendly entry on the Makoran home screen; it preserves Makoran's existing visual system.
- The screen reads the public MahsaFreeConfig feeds over HTTPS on demand. V2Ray reads the four MCI and four MTN Base64 subscription files, decodes links in memory, de-duplicates them, and allows copying an individual link. Telegram reads `telegram/index.json`, displays source groups/update time, and opens MTProto links through Android's intent system. WARP reads and JSON-validates `warp/warp.json` and `warp/WarpOnWarp.json`, with explicit copy actions.
- This is a source browser/config directory, not yet a live VPN engine integration. Xray/WARP connect actions remain unavailable until the Xray/TUN engine and common anti-leak layer are integrated and device-tested. Telegram proxy handoff is an external Telegram action, not a system-wide VPN.
- The opaque `app/sub.txt` and `app/wireguard.txt` payloads are not imported because their encoding/encryption format and decoding procedure are undocumented. `fragment` and `udp_noise` profiles are documented for a later engine-compatibility review.
- Never treat public WARP keys or community endpoints as private, exclusive, safe, or guaranteed online. Do not use the published sample keys for sensitive activity. Preserve upstream attribution and source revision.
- Android Debug APK CI has been enabled for `main` and `integration/**`; the previous run `51340305963` completed successfully. A newer build for the server-selection changes is tracked separately below. The protected `main` branch has not been changed.


## Automatic and manual server selection (2026-12-23)
- The Servers screen now downloads the eight public MCI/MTN V2Ray subscription feeds from MahsaFreeConfig on demand, decodes Base64 subscriptions in memory, and extracts VLESS, VMess, Trojan, and Shadowsocks endpoints.
- The app probes up to 60 unique endpoints with three TCP connection attempts per endpoint, records median TCP connect latency and reachability ratio, and ranks reachable servers.
- Auto mode chooses the highest-ranked reachable endpoint. Manual mode displays the ranked list and lets the user explicitly select a server.
- This is endpoint reachability/TCP-latency ranking only. It does not verify V2Ray authentication, TLS/reality handshake, proxy usability, throughput, packet loss under load, or tunnel health.
- The chosen config remains in app memory as a selection candidate. The existing app home Connect action is still not wired to an Xray/TUN engine, so selecting a server does not establish a VPN tunnel. Do not label this feature as live VPN failover or claim protection until Xray/TUN, connection-state monitoring, and anti-leak behavior are implemented and tested.
- Latest implementation commit: `845630598d1ef8dc596d4d6790312df0c120c57b`. Latest Android CI run: `51341129888` (status must be checked before release).
