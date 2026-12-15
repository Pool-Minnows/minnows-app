package com.poolminnows.app

/**
 * The Minnows API. There is one server (on talos, reachable over Tailscale for now);
 * the app always talks to it. Desktop builds can point elsewhere with MINNOWS_SERVER.
 */
const val SERVER_URL: String = "https://minnows-api.brgdev.xyz"

/** Whether this platform has a camera QR scanner (Android and iOS; not desktop). */
expect val canScanQrCodes: Boolean
