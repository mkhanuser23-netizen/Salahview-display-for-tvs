package com.salahview.tv.system

import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkInfo {
    /** First site-local IPv4 address of an up, non-loopback interface (Wi-Fi or Ethernet). */
    fun localIpv4(): String? = try {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { it.isSiteLocalAddress }
            ?.hostAddress
    } catch (_: Exception) {
        null
    }
}
