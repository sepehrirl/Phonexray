# Network Health — PhoneXray 1.3.0

## Scope

Network Health is a read-only diagnostic feature. It does not change network settings, request location access, or request phone-state access.

### Android network snapshot

The screen reads the active Android network and its public framework metadata:

- Transport: Wi-Fi, cellular, Ethernet, Bluetooth, VPN, or other.
- Internet capability, Android's validated-network state, and captive-portal indication.
- Metered/unmetered and roaming capabilities.
- VPN and configured HTTP proxy indicators.
- Android-provided downstream/upstream bandwidth estimates (not measured throughput).
- Network interface name, local interface addresses, DNS resolver addresses, and Private DNS state.
- Wi-Fi RSSI, negotiated link speed, and frequency when Android exposes a `WifiInfo` transport object.

The app deliberately does not request location permission to reveal an SSID, or phone-state permission to read cellular radio details. Android OEMs and versions may withhold some Wi-Fi fields; unavailable values are shown as unavailable rather than guessed.

A default-network callback refreshes the snapshot when Android reports connectivity changes. The UI also performs a refresh when opened.

### Internet and DNS checks

The explicit check action:

1. Resolves `one.one.one.one` using the device's configured DNS path and measures the lookup duration.
2. Requests HTTPS connectivity-check endpoints hosted by Cloudflare and Google.
3. Reports each endpoint separately, including response code and elapsed time.

A failed endpoint does not by itself prove the whole internet is unavailable; filtering, captive portals, DNS policy, VPNs, or regional routing can affect individual destinations.

## Connection stability test

The optional stability test selects a low-latency HTTPS test point and sends 20 HTTP request/response probes at one-second intervals. It reports minimum, average, and maximum observed latency, mean absolute adjacent-sample jitter, successful probe count, and HTTP request-loss percentage. It transfers very little data and is independent of the larger throughput test.

## Native speed test

The speed test uses the public LibreSpeed server directory:

- Server directory: `https://librespeed.org/backend-servers/servers.php`
- Only HTTPS servers with valid relative endpoint paths are accepted.
- The server directory response is capped at 256 KiB and each ping response body at 8 KiB. The directory's IP/ISP enrichment endpoint is not called. PhoneXray does not request public IP, ISP, or geolocation data.
- Up to 12 listed test points are considered; three HTTP latency samples per candidate choose the lowest-median-latency server, with no more than four candidate servers probed concurrently.
- Ten additional HTTP request/response samples are used for reported latency, jitter, and request-loss percentage.
- Jitter is the mean absolute difference between adjacent successful latency samples.
- Four concurrent streams measure download and upload throughput. Atomic byte reservations enforce aggregate download and upload ceilings, including the final partial upload chunk.
- Each throughput result is calculated from successfully transferred bytes and the actual elapsed measurement time.
- Each stage runs for up to eight seconds and has a bounded transfer budget: 128 MiB download and 64 MiB upload. The UI marks a result when a data cap is reached.

The measured ping is HTTPS/HTTP application-layer request latency to the selected test server, not ICMP echo latency. Request loss is the percentage of failed HTTP probe requests, not a raw IP packet-capture measurement.

## Privacy and data handling

- A disclosure dialog is shown before either the speed test or stability test starts.
- The LibreSpeed directory and selected third-party test server receive network requests and can observe the public source IP address. Their operators may retain connection logs under their own policies.
- Test data is generated in memory and transferred to the selected server; the app does not upload results to telemetry or AI services.
- PhoneXray does not store Network Health snapshots or speed-test results in Room, DataStore, or a backend. Results remain in the current ViewModel session.
- The speed test may transfer approximately 192 MiB at its configured data caps, excluding protocol overhead and small concurrent-stream overshoot.

## Accuracy boundaries

No app can guarantee one universal "exact" internet speed. Results depend on the selected server's capacity and distance, congestion, Wi-Fi signal and channel contention, device CPU, VPN/proxy routing, carrier shaping, and concurrent network traffic.

For the most repeatable result, run the test more than once under similar conditions, keep the device stationary near the Wi-Fi access point, and avoid simultaneous downloads. Android's bandwidth estimates are shown separately and are never presented as measured speed.

## Validation checklist

- Unit tests cover byte/time-to-Mbps conversion, jitter, packet-loss calculation, invalid durations, non-finite latency samples, transfer-budget chunk boundaries, and bounded UTF-8 response parsing.
- GitHub Actions must pass unit tests, Room instrumentation tests, lint, debug assembly, and merged-manifest verification.
- Physical-device checks on Wi-Fi and cellular are still required before release approval.
