package ese.com.caloriecountdownappforandroidbrown

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Required by Health Connect: explains why the app requests health permissions
 * (shown from Health Connect's permission screen / settings).
 */
class HealthPermissionRationaleActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        setContentView(TextView(this).apply {
            setPadding(pad, pad, pad, pad)
            textSize = 16f
            text = "This app asks to read your step count from Health Connect so your " +
                    "daily steps can be used in your calorie countdown.\n\n" +
                    "Your step data is only read with your permission, is used inside the app " +
                    "to calculate your countdown, and is never sold. You can revoke access at " +
                    "any time in Health Connect settings."
        })
    }
}
