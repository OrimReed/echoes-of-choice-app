package com.echoesofchoice.app.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.security.MessageDigest

object AppIntegrityGuard {
  const val EXPECTED_RELEASE_SHA256 =
    "98c5cb38528ac12a98f805f919c21203d50cb4ed2b893924ce8555bea2d06094"

  fun isSignatureTrusted(context: Context): Boolean {
    if ((context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
      return true
    }
    return runCatching {
      val signatures = getActiveSignatures(context)
      if (signatures.isEmpty()) return false
      val md = MessageDigest.getInstance("SHA-256")
      signatures.any { sig ->
        val digest = md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        digest.equals(EXPECTED_RELEASE_SHA256, ignoreCase = true)
      }
    }.getOrDefault(false)
  }

  @Suppress("DEPRECATION")
  private fun getActiveSignatures(context: Context): Array<Signature> {
    val pm = context.packageManager
    val pkg = context.packageName
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
      val signingInfo = info.signingInfo ?: return emptyArray()
      if (signingInfo.hasMultipleSigners()) {
        signingInfo.apkContentsSigners
      } else {
        signingInfo.signingCertificateHistory
      } ?: emptyArray()
    } else {
      val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
      info.signatures ?: emptyArray()
    }
  }
}
