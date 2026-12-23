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
