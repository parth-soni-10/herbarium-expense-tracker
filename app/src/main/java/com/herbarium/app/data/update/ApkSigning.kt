package com.herbarium.app.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * Reads a downloaded APK's metadata and compares it with the installed app, so a
 * file from anywhere else is never offered as an update.
 */
internal object ApkSigning {

    val flags: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    fun matches(context: Context, apk: File, release: ReleaseInfo): Boolean = runCatching {
        val archive = context.packageManager
            .getPackageArchiveInfo(apk.absolutePath, flags)
            ?: return@runCatching false
        if (archive.packageName != context.packageName) return@runCatching false
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (versionCode != release.versionCode) return@runCatching false
        val remote = archive.signatureDigests()
        val local = context.packageManager
            .getPackageInfo(context.packageName, flags)
            .signatureDigests()
        remote.isNotEmpty() && remote == local
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    private fun PackageInfo.signatureDigests(): Set<String> {
        val certificates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = signingInfo ?: return emptySet()
            val signers = if (info.apkContentsSigners.isNotEmpty()) {
                info.apkContentsSigners
            } else {
                info.signingCertificateHistory
            }
            signers.map { it.toByteArray() }
        } else {
            signatures?.map { it.toByteArray() }.orEmpty()
        }
        return certificates.mapTo(HashSet()) { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { byte -> "%02x".format(byte) }
        }
    }
}
