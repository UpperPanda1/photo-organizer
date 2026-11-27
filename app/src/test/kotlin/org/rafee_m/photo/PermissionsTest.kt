package org.rafee_m.photo

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The permissions in the installed app's merged manifest: only what a feature uses (`CLAUDE.md`), and what the F-Droid
 * listing names. Libraries can add their own when their manifests are merged (Media3 adds network state and wake lock).
 */
@RunWith(AndroidJUnit4::class)
class PermissionsTest {
    @Test
    fun theAppRequestsOnlyStorageAccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet()
        val allowed = setOf(
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            // AndroidX Core's own signature permission for receivers it registers as not exported: only this app
            // can hold it; no prompt, nothing in the listing.
            "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
        )
        // The Android 8-10 storage permissions (maxSdkVersion 29) are not requested on the SDK the test runs.
        assertEquals(emptySet<String>(), requested - allowed)
        assertTrue("android.permission.MANAGE_EXTERNAL_STORAGE" in requested)
    }
}
