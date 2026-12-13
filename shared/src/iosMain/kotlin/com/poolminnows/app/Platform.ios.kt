package com.poolminnows.app

// The iOS simulator shares the Mac's network, so localhost works.
actual val defaultServerUrl: String = "http://localhost:8080"
actual val canScanQrCodes: Boolean = true
