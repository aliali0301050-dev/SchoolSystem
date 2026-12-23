package com.schoolsystem.app.core.database

import java.net.InetAddress
import java.net.NetworkInterface

data class LANHostInfo(
    val hostName: String,
    val ipAddress: String,
    val isServerActive: Boolean = true,
    val port: Int = 8080
)

object LANSyncService {
    fun localHostInfo(): LANHostInfo {
        var ipStr = "127.0.0.1"
        var hostStr = "localhost"
        try {
            val localHost = InetAddress.getLocalHost()
            hostStr = localHost.hostName
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (!addr.isLoopbackAddress && addr.hostAddress.indexOf(':') < 0) {
                        ipStr = addr.hostAddress
                        break
                    }
                }
            }
        } catch (_: Exception) {}

        return LANHostInfo(
            hostName = hostStr,
            ipAddress = ipStr,
            isServerActive = true,
            port = 8080
        )
    }
}
