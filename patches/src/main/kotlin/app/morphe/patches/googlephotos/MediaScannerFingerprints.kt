package app.morphe.patches.googlephotos

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private fun Method.referencesString(value: String): Boolean =
    implementation?.instructions?.any {
        ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == value
    } == true

private fun ClassDef.hasMethodReferencingString(value: String): Boolean =
    methods.any { it.referencesString(value) }

/**
 * Matches ContentResolverWrapper.<init>(Context)V
 * Verified in Google Photos v7.92.0.977185651 (Lwba;-><init>(Landroid/content/Context;)V)
 * and v7.96.0.996044120 (Lwtr;-><init>(Landroid/content/Context;)V).
 */
internal fun contentResolverWrapperInitFingerprint() = Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
    custom = { method, classDef ->
        method.name == "<init>" &&
            classDef.hasMethodReferencingString("ContentResolverWrapper") &&
            classDef.hasMethodReferencingString("cannot query without read permission: %s")
    },
)

/**
 * Matches ContentResolverWrapper.o(Uri)Z (local MediaStore read permission guard).
 * Verified in Google Photos v7.92.0.977185651 (Lwba;->o(Landroid/net/Uri;)Z)
 * and v7.96.0.996044120 (Lwtr;->o(Landroid/net/Uri;)Z).
 * Distinguished from write-permission guard p(Uri)Z by the absence of WRITE_EXTERNAL_STORAGE.
 */
internal fun contentResolverWrapperReadPermissionFingerprint() = Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Landroid/net/Uri;"),
    custom = { method, classDef ->
        classDef.hasMethodReferencingString("ContentResolverWrapper") &&
            classDef.hasMethodReferencingString("cannot query without read permission: %s") &&
            !method.referencesString("android.permission.WRITE_EXTERNAL_STORAGE")
    },
)

/**
 * Matches HomeActivity.onStart()V.
 * Using onStart() rather than onCreate(Bundle) avoids any index-0 instruction region overlap
 * with GmsCoreSupportPatch (which hooks HomeActivity.onCreate(Bundle) at index 0).
 */
internal fun googlePhotosHomeActivityOnStartFingerprint() = Fingerprint(
    definingClass = "Lcom/google/android/apps/photos/home/HomeActivity;",
    name = "onStart",
    returnType = "V",
    parameters = emptyList(),
)
