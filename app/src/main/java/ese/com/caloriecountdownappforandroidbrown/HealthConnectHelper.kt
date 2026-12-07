package ese.com.caloriecountdownappforandroidbrown

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * Asks the user (once) to connect the app with Android Health Connect.
 *
 * Only READ_STEPS is requested (the app uses step counts for the Debit/Steps flow).
 * No health data is read here - this class only handles the permission flow.
 * Create it in the host activity's onCreate (the result launcher must be registered
 * before the activity is STARTED), then call [promptIfNeeded].
 */
class HealthConnectHelper(private val activity: ComponentActivity) {

    companion object {
        private const val PREFS = "health_connect_prefs"
        private const val KEY_PROMPT_SHOWN = "permission_prompt_shown"
        private const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

        val PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class)
        )
    }

    private val launcher: ActivityResultLauncher<Set<String>> =
        activity.registerForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) { granted ->
            if (granted.containsAll(PERMISSIONS)) {
                toast("Health Connect connected")
            } else {
                // Denied - never assume access; app keeps working with manual step entry
                toast("Health Connect permission denied. You can still enter steps manually.")
            }
        }

    /** Shows the connect prompt only once, and only if permission is not already granted. */
    fun promptIfNeeded() {
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_PROMPT_SHOWN, false)) return

        when (HealthConnectClient.getSdkStatus(activity, PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_UNAVAILABLE -> {
                // Not supported on this device: remember so we don't keep asking
                prefs.edit().putBoolean(KEY_PROMPT_SHOWN, true).apply()
            }
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                prefs.edit().putBoolean(KEY_PROMPT_SHOWN, true).apply()
                AlertDialog.Builder(activity)
                    .setTitle("Health Connect")
                    .setMessage("Health Connect needs to be installed or updated before this app can connect to it.")
                    .setPositiveButton("Open Play Store") { _, _ -> openPlayStore() }
                    .setNegativeButton("Not now", null)
                    .show()
            }
            else -> {
                val client = HealthConnectClient.getOrCreate(activity)
                activity.lifecycleScope.launch {
                    val alreadyGranted = try {
                        client.permissionController.getGrantedPermissions().containsAll(PERMISSIONS)
                    } catch (e: Exception) {
                        android.util.Log.w("HealthConnect", "Permission check failed: ${e.message}")
                        false
                    }
                    if (alreadyGranted || activity.isFinishing) return@launch
                    prefs.edit().putBoolean(KEY_PROMPT_SHOWN, true).apply()
                    AlertDialog.Builder(activity)
                        .setTitle("Connect Health Connect")
                        .setMessage("Allow this app to read your step count from Health Connect? " +
                                "Nothing is read unless you allow it, and you can change this at any time in Health Connect settings.")
                        .setPositiveButton("Connect") { _, _ -> launcher.launch(PERMISSIONS) }
                        .setNegativeButton("Not now", null)
                        .show()
                }
            }
        }
    }

    private fun openPlayStore() {
        val uri = Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setPackage("com.android.vending")
                data = uri
                putExtra("overlay", true)
                putExtra("callerId", activity.packageName)
            })
        } catch (e: Exception) {
            toast("Unable to open Play Store")
        }
    }

    private fun toast(msg: String) = Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
}
