package org.fireescape.spike.plugin

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/** Launchable TV entry so the home app row has a real test app (M1.1). */
class SpikeLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = "Spike sample app" })
    }
}
