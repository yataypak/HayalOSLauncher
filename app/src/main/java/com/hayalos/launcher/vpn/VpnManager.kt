package com.hayalos.launcher.vpn

import android.content.Context
import android.content.Intent
import android.util.Base64
import android.util.Log
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.ProfileManager.setTemporaryProfile
import de.blinkt.openvpn.core.VPNLaunchHelper.startOpenVpn
import java.io.StringReader

/** Minimal HayalOS adapter for the bundled GPL-3.0 OpenVPN engine. */
class VpnManager(private val context: Context) {
    fun startVpn(base64ConfigString: String): Boolean = try {
        val decoded = Base64.decode(base64ConfigString, Base64.DEFAULT)
        var config = String(decoded, Charsets.UTF_8)
        if (!config.contains("nobind")) config += "\nnobind\n"
        if (!config.contains("connect-retry-max")) config += "\nconnect-retry-max 2\nconnect-timeout 8\nresolv-retry 2\n"
        if (!config.contains("explicit-exit-notify")) config += "\nexplicit-exit-notify 2\n"
        val parser = ConfigParser()
        parser.parseConfig(StringReader(config))
        val profile = parser.convertProfile()
        profile.mUsername = "vpn"
        profile.mPassword = "vpn"
        profile.mProfileCreator = context.packageName
        setTemporaryProfile(context, profile)
        startOpenVpn(profile, context, "HayalOS VPN Gate", true)
        true
    } catch (e: Exception) {
        Log.e(TAG, "VPN başlatılamadı", e)
        false
    }

    fun stopVpn(): Boolean = try {
        ProfileManager.setConntectedVpnProfileDisconnected(context)
        val intent = Intent(context, OpenVPNService::class.java).apply {
            action = OpenVPNService.DISCONNECT_VPN
        }
        context.startService(intent)
        true
    } catch (e: Exception) {
        Log.e(TAG, "VPN bağlantısı kesilemedi", e)
        false
    }

    companion object { private const val TAG = "HayalOS-VPN" }
}
