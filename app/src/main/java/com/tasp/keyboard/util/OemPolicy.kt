package com.tasp.keyboard.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * OEM / skin detection + deep-links for autostart & battery whitelist.
 * Covers 40+ manufacturer / brand tokens across major Android skins.
 */
object OemPolicy {

    private val maker: String
        get() = listOf(
            Build.MANUFACTURER,
            Build.BRAND,
            Build.DEVICE,
            Build.PRODUCT,
            Build.MODEL,
            Build.FINGERPRINT
        ).joinToString(" ").lowercase()

    private fun isOem(vararg names: String): Boolean = names.any { maker.contains(it.lowercase()) }

    enum class Skin(val displayName: String) {
        ORIGIN_OS("Origin OS (vivo)"),
        FUNTOUCH_OS("Funtouch OS (vivo)"),
        HYPER_OS("HyperOS (Xiaomi)"),
        MIUI("MIUI (Xiaomi)"),
        COLOR_OS("ColorOS (OPPO/realme)"),
        OXYGEN_OS("OxygenOS (OnePlus)"),
        ONE_UI("One UI (Samsung)"),
        EMUI("EMUI (Huawei)"),
        HARMONY_OS("HarmonyOS (Huawei)"),
        MAGIC_OS("MagicOS (Honor)"),
        TRANSSION("HiOS / XOS / itel (Transsion)"),
        ASUS("ZenUI / ROG (ASUS)"),
        NOTHING("Nothing OS"),
        MOTOROLA("My UX (Motorola)"),
        LG("LG UX"),
        SONY("Xperia (Sony)"),
        HTC("HTC Sense"),
        LENOVO("Lenovo / ZUI"),
        NOKIA("Android One (HMD/Nokia)"),
        GOOGLE("Pixel (stock)"),
        MEIZU("Flyme (Meizu)"),
        NUBIA("Nubia UI"),
        ZTE("ZTE / Nubia"),
        SHARP("Sharp / AQUOS"),
        TCL("TCL / Alcatel"),
        BLACKVIEW("Blackview"),
        UMIDIGI("UMIDIGI"),
        DOOGEE("Doogee"),
        FAIRPHONE("Fairphone"),
        STOCK("AOSP / stock"),
        OTHER("Other OEM")
    }

    private var installedPkgs: Set<String> = emptySet()

    /** Call once from Application / Setup so package probes are cheap later. */
    fun warmPackageCache(context: Context) {
        try {
            val pm = context.packageManager
            val names = listOf(
                // vivo / iQOO
                "com.vivo.permissionmanager", "com.vivo.abe", "com.iqoo.secure", "com.vivo.ims",
                // Xiaomi
                "com.miui.securitycenter", "com.miui.powerkeeper", "com.xiaomi.xmsf",
                // OPPO / realme / OnePlus (ColorOS / Oxygen)
                "com.coloros.safecenter", "com.oplus.safecenter", "com.oppo.safe",
                "com.oneplus.security", "com.oplus.battery",
                // Huawei / Honor
                "com.huawei.systemmanager", "com.hihonor.systemmanager",
                // Samsung
                "com.samsung.android.lool", "com.samsung.android.sm", "com.samsung.android.sm.devicesecurity",
                // ASUS
                "com.asus.mobilemanager", "com.asus.gamecenter",
                // Transsion
                "com.transsion.phonemanager", "com.itel.privacylauncher",
                // Meizu / Nubia / ZTE
                "com.meizu.safe", "cn.nubia.security2", "com.zte.heartyservice",
                // Lenovo
                "com.lenovo.security", "com.zui.safecenter",
                // Nothing
                "com.nothing.experience"
            )
            installedPkgs = names.filter {
                try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(it, 0)
                    true
                } catch (_: Exception) {
                    false
                }
            }.toSet()
        } catch (_: Exception) {
            installedPkgs = emptySet()
        }
    }

    fun detectSkin(): Skin = when {
        isOem("google", "pixel") -> Skin.GOOGLE
        isOem("vivo", "iqoo") -> {
            if (installedPkgs.any { it.startsWith("com.vivo") || it.startsWith("com.iqoo") }) {
                if (maker.contains("origin") || Build.VERSION.SDK_INT >= 33) Skin.ORIGIN_OS
                else Skin.FUNTOUCH_OS
            } else Skin.FUNTOUCH_OS
        }
        isOem("xiaomi", "redmi", "poco", "blackshark") -> {
            if (maker.contains("hyper") || Build.VERSION.SDK_INT >= 34) Skin.HYPER_OS else Skin.MIUI
        }
        isOem("oppo", "realme") -> Skin.COLOR_OS
        isOem("oneplus") -> if (maker.contains("oxygen") || installedPkgs.contains("com.oneplus.security"))
            Skin.OXYGEN_OS else Skin.COLOR_OS
        isOem("samsung") -> Skin.ONE_UI
        isOem("huawei") -> if (maker.contains("harmony") || maker.contains("hongmeng")) Skin.HARMONY_OS else Skin.EMUI
        isOem("honor") -> Skin.MAGIC_OS
        isOem("tecno", "infinix", "itel", "transsion") -> Skin.TRANSSION
        isOem("asus", "rog") -> Skin.ASUS
        isOem("nothing") -> Skin.NOTHING
        isOem("motorola", "moto") -> Skin.MOTOROLA
        isOem("lg", "lge") -> Skin.LG
        isOem("sony", "xperia") -> Skin.SONY
        isOem("htc") -> Skin.HTC
        isOem("lenovo", "zuk", "motorola") && isOem("lenovo", "zuk") -> Skin.LENOVO
        isOem("nokia", "hmd") -> Skin.NOKIA
        isOem("meizu") -> Skin.MEIZU
        isOem("nubia", "redmagic") -> Skin.NUBIA
        isOem("zte") -> Skin.ZTE
        isOem("sharp", "aquos") -> Skin.SHARP
        isOem("tcl", "alcatel", "blackberry") -> Skin.TCL
        isOem("blackview") -> Skin.BLACKVIEW
        isOem("umidigi") -> Skin.UMIDIGI
        isOem("doogee") -> Skin.DOOGEE
        isOem("fairphone") -> Skin.FAIRPHONE
        isOem("essential", "fairphone", "shift") -> Skin.STOCK
        else -> Skin.OTHER
    }

    fun displayLabel(): String {
        val skin = detectSkin()
        val m = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        return "$m · $model · ${skin.displayName}"
    }

    fun needsAggressiveKeepAlive(): Boolean = when (detectSkin()) {
        Skin.ORIGIN_OS, Skin.FUNTOUCH_OS, Skin.HYPER_OS, Skin.MIUI,
        Skin.COLOR_OS, Skin.OXYGEN_OS, Skin.EMUI, Skin.HARMONY_OS,
        Skin.MAGIC_OS, Skin.TRANSSION, Skin.ASUS, Skin.MEIZU, Skin.NUBIA, Skin.ZTE -> true
        else -> false
    }

    private fun addComponent(list: MutableList<Intent>, pkg: String, cls: String) {
        list += Intent().setComponent(ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun autostartIntents(context: Context): List<Intent> {
        val list = mutableListOf<Intent>()
        when (detectSkin()) {
            Skin.HYPER_OS, Skin.MIUI -> {
                addComponent(list, "com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
                addComponent(list, "com.miui.securitycenter", "com.miui.powercenter.PowerSettings")
            }
            Skin.COLOR_OS, Skin.OXYGEN_OS -> {
                addComponent(list, "com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
                addComponent(list, "com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity")
                addComponent(list, "com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
            }
            Skin.ORIGIN_OS, Skin.FUNTOUCH_OS -> {
                addComponent(list, "com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
                addComponent(list, "com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")
            }
            Skin.ONE_UI -> {
                addComponent(list, "com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")
                addComponent(list, "com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity")
            }
            Skin.EMUI, Skin.HARMONY_OS -> {
                addComponent(list, "com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
                addComponent(list, "com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
            }
            Skin.MAGIC_OS -> {
                addComponent(list, "com.hihonor.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
            }
            Skin.ASUS -> {
                addComponent(list, "com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity")
                addComponent(list, "com.asus.mobilemanager", "com.asus.mobilemanager.entry.FunctionActivity")
            }
            Skin.TRANSSION -> {
                addComponent(list, "com.transsion.phonemanager", "com.itel.autoboot.AutoBootActivity")
            }
            Skin.MEIZU -> {
                addComponent(list, "com.meizu.safe", "com.meizu.safe.permission.SmartBGActivity")
            }
            Skin.NUBIA, Skin.ZTE -> {
                addComponent(list, "cn.nubia.security2", "cn.nubia.security2.ui.activity.main.MainActivity")
                addComponent(list, "com.zte.heartyservice", "com.zte.heartyservice.autorun.AppAutoRunManager")
            }
            Skin.LENOVO -> {
                addComponent(list, "com.lenovo.security", "com.lenovo.security.purebackground.PureBackgroundActivity")
            }
            else -> { /* fall through to battery intent */ }
        }
        // Universal fallbacks
        list += Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        list += Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return list
    }

    fun openBestAutostart(context: Context): Boolean {
        for (intent in autostartIntents(context)) {
            try {
                context.startActivity(intent)
                return true
            } catch (_: Exception) { }
        }
        return false
    }

    fun openBatterySettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: Exception) { }
        }
        return false
    }
}
