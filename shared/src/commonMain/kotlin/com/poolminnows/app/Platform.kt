package com.poolminnows.app

/** Where a locally running minnows-api is reachable from this platform. */
expect val defaultServerUrl: String

/** Whether this platform has a camera QR scanner (Android and iOS; not desktop). */
expect val canScanQrCodes: Boolean
