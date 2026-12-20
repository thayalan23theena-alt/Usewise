package com.theena.focusguard

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        "Turning this off lets Use-wise be uninstalled."

    companion object {
        fun component(c: Context) = ComponentName(c, AdminReceiver::class.java)
        fun isActive(c: Context): Boolean {
            val dpm = c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            return dpm.isAdminActive(component(c))
        }
    }
}
