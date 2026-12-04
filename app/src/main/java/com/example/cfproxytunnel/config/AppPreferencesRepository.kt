package com.example.cfproxytunnel.config

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cfproxytunnel.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cf_tunnel_prefs")

enum class SplitTunnelMode(val label: String) {
    ALL_APPS("Full Device Tunnel (All Apps)"),
    EXCLUDE_SELECTED("App Exclusion (Bypass Selected)"),
    INCLUDE_ONLY_SELECTED("Per-App VPN (Only Selected)"),
}

data class AppSettings(
    val activeConfigId: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val mtu: Int = 1420,
    val dnsPrimary: String = "1.1.1.1",
    val dnsSecondary: String = "1.0.0.1",
    val dnsLeakProtection: Boolean = true,
    val ipv6LeakProtection: Boolean = true,
    val autoReconnect: Boolean = true,
    val autoPortSelection: Boolean = false,
    val autoFailover: Boolean = true,
    val connectionTimeoutMs: Int = 8000,
    val splitTunnelMode: SplitTunnelMode = SplitTunnelMode.ALL_APPS,
    val selectedAppPackages: Set<String> = emptySet(),
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_CONFIG_ID = stringPreferencesKey("active_config_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val MTU = intPreferencesKey("mtu")
        val DNS_PRIMARY = stringPreferencesKey("dns_primary")
        val DNS_SECONDARY = stringPreferencesKey("dns_secondary")
        val DNS_LEAK_PROTECTION = booleanPreferencesKey("dns_leak_protection")
        val IPV6_LEAK_PROTECTION = booleanPreferencesKey("ipv6_leak_protection")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val AUTO_PORT_SELECTION = booleanPreferencesKey("auto_port_selection")
        val AUTO_FAILOVER = booleanPreferencesKey("auto_failover")
        val CONNECTION_TIMEOUT_MS = intPreferencesKey("connection_timeout_ms")
        val SPLIT_TUNNEL_MODE = stringPreferencesKey("split_tunnel_mode")
        val SELECTED_APPS = stringSetPreferencesKey("selected_app_packages")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            activeConfigId = prefs[Keys.ACTIVE_CONFIG_ID] ?: "",
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            mtu = (prefs[Keys.MTU] ?: 1420).coerceIn(1200, 1500),
            dnsPrimary = prefs[Keys.DNS_PRIMARY] ?: "1.1.1.1",
            dnsSecondary = prefs[Keys.DNS_SECONDARY] ?: "1.0.0.1",
            dnsLeakProtection = prefs[Keys.DNS_LEAK_PROTECTION] ?: true,
            ipv6LeakProtection = prefs[Keys.IPV6_LEAK_PROTECTION] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            autoPortSelection = prefs[Keys.AUTO_PORT_SELECTION] ?: false,
            autoFailover = prefs[Keys.AUTO_FAILOVER] ?: true,
            connectionTimeoutMs = (prefs[Keys.CONNECTION_TIMEOUT_MS] ?: 8000).coerceIn(1500, 60000),
            splitTunnelMode = prefs[Keys.SPLIT_TUNNEL_MODE]?.let {
                runCatching { SplitTunnelMode.valueOf(it) }.getOrNull()
            } ?: SplitTunnelMode.ALL_APPS,
            selectedAppPackages = prefs[Keys.SELECTED_APPS] ?: emptySet(),
        )
    }

    suspend fun setActiveConfigId(id: String) {
        context.dataStore.edit { it[Keys.ACTIVE_CONFIG_ID] = id }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun updateVpnNetworking(
        mtu: Int,
        dnsPrimary: String,
        dnsSecondary: String,
        dnsLeakProtection: Boolean,
        ipv6LeakProtection: Boolean,
    ) {
        context.dataStore.edit {
            it[Keys.MTU] = mtu.coerceIn(1200, 1500)
            it[Keys.DNS_PRIMARY] = dnsPrimary.trim().ifEmpty { "1.1.1.1" }
            it[Keys.DNS_SECONDARY] = dnsSecondary.trim().ifEmpty { "1.0.0.1" }
            it[Keys.DNS_LEAK_PROTECTION] = dnsLeakProtection
            it[Keys.IPV6_LEAK_PROTECTION] = ipv6LeakProtection
        }
    }

    suspend fun updateReliabilitySettings(
        autoReconnect: Boolean,
        autoPortSelection: Boolean,
        autoFailover: Boolean,
        connectionTimeoutMs: Int,
    ) {
        context.dataStore.edit {
            it[Keys.AUTO_RECONNECT] = autoReconnect
            it[Keys.AUTO_PORT_SELECTION] = autoPortSelection
            it[Keys.AUTO_FAILOVER] = autoFailover
            it[Keys.CONNECTION_TIMEOUT_MS] = connectionTimeoutMs.coerceIn(1500, 60000)
        }
    }

    suspend fun updateSplitTunnel(mode: SplitTunnelMode, packages: Set<String>) {
        context.dataStore.edit {
            it[Keys.SPLIT_TUNNEL_MODE] = mode.name
            it[Keys.SELECTED_APPS] = packages
        }
    }
}
