# India VPN lite

Free Android VPN app (Kotlin, min SDK 24) on the open-source **OpenVPN** engine (BongoVPN / ics-openvpn).
No WireGuard, no ads, no premium, no backend of your own.

## How it works
- Server list: `https://raw.githubusercontent.com/onfarooq0008-eng/Working-Ovpn/refs/heads/main/servers.json`
  (regenerated on GitHub every 3 hours). The app caches it and re-downloads it when it is older than 3 hours
  (checked on start and every 10 minutes while open; pull-to-refresh on the Servers tab forces it).
- Connecting: the `.ovpn` file of the chosen server is downloaded from its `url`, passed to the engine, and the
  tunnel is started. A server that does not answer in 35 s is skipped and the next best one is tried.
- Screens: Home (connect / connecting / connected), Servers, Settings, About, Connection Log, FAQ.

## Change things
- Server list URL / refresh time: `buildConfigField` lines in `app/build.gradle`.
- Support e-mail: `contact_email` in `res/values/strings.xml`.
- Languages: English + Hindi (`values`, `values-hi`).
- Release signing: same GitHub secrets as before (see `.github/workflows/build.yml`).
