package com.example.autoclicker.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.autoclicker.BuildConfig
import com.example.autoclicker.R
import com.example.autoclicker.databinding.ActivityMainBinding
import com.example.autoclicker.service.AutoClickAccessibilityService
import com.example.autoclicker.util.AccessibilityServiceUtils

/**
 * Guided 2-step setup for non-technical users, transitioning to a single launch button
 * once both Overlay and Accessibility permissions are granted.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var restrictedHelpExpanded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bindStaticCopy()
        bindClickListeners()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionState()
    }

    private fun bindStaticCopy() {
        val appName = getString(R.string.app_name)
        val targetLabel = BuildConfig.TARGET_APP_LABEL

        binding.setupSubtitle.text = getString(R.string.setup_subtitle, appName, targetLabel)
        binding.card1Body.text = getString(R.string.card1_body, targetLabel)
        binding.card2Instruction.text = getString(R.string.card2_instruction, appName)
        binding.restrictedHelpBody.text = getString(R.string.restricted_help_body, appName)
        binding.readySubtitle.text = getString(R.string.ready_subtitle, targetLabel)
        binding.btnOpenTargetApp.text = getString(R.string.ready_open_button, targetLabel)
    }

    private fun bindClickListeners() {
        binding.btnOverlayPermission.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        binding.btnAccessibilitySettings.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnToggleRestrictedHelp.setOnClickListener {
            restrictedHelpExpanded = !restrictedHelpExpanded
            binding.restrictedHelpContent.visibility =
                if (restrictedHelpExpanded) View.VISIBLE else View.GONE
        }

        binding.btnOpenAppDetails.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        binding.btnOpenTargetApp.setOnClickListener {
            launchTargetApp()
        }
    }

    private fun refreshPermissionState() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasAccessibility = AccessibilityServiceUtils.isServiceEnabled(
            this,
            AutoClickAccessibilityService::class.java
        )

        if (hasOverlay && hasAccessibility) {
            binding.setupContainer.visibility = View.GONE
            binding.readyContainer.visibility = View.VISIBLE
            return
        }

        binding.setupContainer.visibility = View.VISIBLE
        binding.readyContainer.visibility = View.GONE

        // Card 1 state
        binding.card1DoneBadge.visibility = if (hasOverlay) View.VISIBLE else View.GONE
        binding.btnOverlayPermission.isEnabled = !hasOverlay
        binding.btnOverlayPermission.alpha = if (hasOverlay) 0.55f else 1.0f

        // Card 2 state (disabled and greyed out until Card 1 is complete)
        binding.cardAccessibility.alpha = if (hasOverlay) 1.0f else 0.5f
        binding.card2LockedHint.visibility = if (hasOverlay) View.GONE else View.VISIBLE
        binding.btnAccessibilitySettings.isEnabled = hasOverlay

        // Android 13+ (API 33+) restricted settings help
        val showRestrictedHelp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        binding.cardRestrictedHelp.visibility = if (showRestrictedHelp) View.VISIBLE else View.GONE
    }

    private fun launchTargetApp() {
        val launchIntent = packageManager.getLaunchIntentForPackage(BuildConfig.TARGET_PACKAGE_NAME)
        if (launchIntent == null) {
            Toast.makeText(
                this,
                getString(R.string.target_not_installed, BuildConfig.TARGET_APP_LABEL),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(launchIntent)
    }
}

