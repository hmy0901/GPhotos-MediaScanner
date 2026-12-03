package app.morphe.patches.googlephotos

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Element
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction3rc
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

private const val EXTENSION_PACKAGE_PREFIX = "Lapp/morphe/extension/gphotos/mediascanner/"
private const val BRIDGE_CLASS = "Lapp/morphe/extension/gphotos/mediascanner/MediaStoreBridge;"
private const val CONTENT_RESOLVER_CLASS = "Landroid/content/ContentResolver;"

private val GOOGLE_PHOTOS_TARGETS = listOf(
    AppTarget(version = "7.98.0.1001971222", versionCode = 52589059),
    AppTarget(version = "7.96.0.996044120", versionCode = 52514927),
    AppTarget(version = "7.92.0.977185651", versionCode = 52372370),
    AppTarget(version = null),
)

private val GOOGLE_PHOTOS_ORIGINAL_COMPATIBILITY = Compatibility(
    name = "Google Photos",
    packageName = "com.google.android.apps.photos",
    apkFileType = ApkFileType.APK,
    appIconColor = 0x4285F4,
    targets = GOOGLE_PHOTOS_TARGETS,
)

private val GOOGLE_PHOTOS_MORPHE_COMPATIBILITY = Compatibility(
    name = "Google Photos (Morphe)",
    packageName = "app.morphe.android.apps.photos",
    apkFileType = ApkFileType.APK,
    appIconColor = 0x4285F4,
    targets = GOOGLE_PHOTOS_TARGETS,
)

private val INTERCEPTED_RESOLVER_SIGNATURES = setOf(
    // ContentResolver.query overloads
    "query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;",
    "query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;Landroid/os/CancellationSignal;)Landroid/database/Cursor;",
    "query(Landroid/net/Uri;[Ljava/lang/String;Landroid/os/Bundle;Landroid/os/CancellationSignal;)Landroid/database/Cursor;",
    // ContentResolver stream & descriptor overloads
    "openInputStream(Landroid/net/Uri;)Ljava/io/InputStream;",
    "openFileDescriptor(Landroid/net/Uri;Ljava/lang/String;)Landroid/os/ParcelFileDescriptor;",
    "openFileDescriptor(Landroid/net/Uri;Ljava/lang/String;Landroid/os/CancellationSignal;)Landroid/os/ParcelFileDescriptor;",
    "openAssetFileDescriptor(Landroid/net/Uri;Ljava/lang/String;)Landroid/content/res/AssetFileDescriptor;",
    "openAssetFileDescriptor(Landroid/net/Uri;Ljava/lang/String;Landroid/os/CancellationSignal;)Landroid/content/res/AssetFileDescriptor;",
    // ContentResolver MIME type lookup
    "getType(Landroid/net/Uri;)Ljava/lang/String;",
)

@Suppress("unused")
val independentMediaScannerPatch = bytecodePatch(
    name = "Independent media scanner",
    description = "Enables Google Photos to discover, display, classify, and back up local photos and videos directly from the filesystem and SAF document trees even when Android's native MediaStore is empty, stale, or broken.",
    default = true,
) {
    compatibleWith(
        GOOGLE_PHOTOS_ORIGINAL_COMPATIBILITY,
        GOOGLE_PHOTOS_MORPHE_COMPATIBILITY,
    )
    extendWith("extensions/gphotos-mediascanner.mpe")

    dependsOn(
        resourcePatch {
            execute {
                document("AndroidManifest.xml").use { document ->
                    val manifestNode = document.getElementsByTagName("manifest").item(0) as? Element
                        ?: return@use
                    val permissions = document.getElementsByTagName("uses-permission")
                    val hasManageAllFiles = (0 until permissions.length)
                        .mapNotNull { permissions.item(it) as? Element }
                        .any { it.getAttribute("android:name") == "android.permission.MANAGE_EXTERNAL_STORAGE" }
                    if (!hasManageAllFiles) {
                        manifestNode.appendChild(
                            document.createElement("uses-permission").apply {
                                setAttribute("android:name", "android.permission.MANAGE_EXTERNAL_STORAGE")
                            },
                        )
                    }
                }
            }
        },
    )

    execute {
        // 1. Hook ContentResolverWrapper.<init>(Context)V to initialize MediaStoreBridge as soon as
        // Google Photos' ContentResolverWrapper service is created (including background sync jobs).
        contentResolverWrapperInitFingerprint().method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $BRIDGE_CLASS->init(Landroid/content/Context;)V",
        )

        // 2. Hook HomeActivity.onStart()V to trigger incremental background media scans on app start/resume.
        // Using onStart() avoids any index-0 overlap with GmsCoreSupportPatch on HomeActivity.onCreate(Bundle).
        googlePhotosHomeActivityOnStartFingerprint().method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $BRIDGE_CLASS->onActivityStarted(Landroid/app/Activity;)V",
        )

        // 3. Hook the local-media read permission check called by ContentResolverWrapper.o(Uri)Z
        // and MediaStoreSync (arek.b(Context)Z in v7.96 / apzp.a(Context)Z in v7.92) so SAF-authorized
        // directories work even when legacy storage permission is absent, while respecting permission loss.
        val readPermGuardMethod = contentResolverWrapperReadPermissionFingerprint().method
        val permHelperRef = readPermGuardMethod.instructionsOrNull
            ?.mapNotNull { (it as? ReferenceInstruction)?.reference as? MethodReference }
            ?.firstOrNull { ref ->
                ref.returnType == "Z" && ref.parameterTypes.toList() == listOf("Landroid/content/Context;")
            }
            ?: throw PatchException("Could not resolve local media permission helper from ContentResolverWrapper.o(Uri)Z")

        val permHelperClass = classDefBy { it.type == permHelperRef.definingClass }
        val mutablePermHelperMethod = mutableClassDefBy(permHelperClass).methods.firstOrNull {
            it.name == permHelperRef.name &&
                it.returnType == "Z" &&
                it.parameterTypes.toList() == listOf("Landroid/content/Context;")
        } ?: throw PatchException("Could not find mutable permission helper method ${permHelperRef.definingClass}->${permHelperRef.name}")

        val returnIndices = mutablePermHelperMethod.instructionsOrNull
            ?.mapIndexedNotNull { idx, insn ->
                if (insn.opcode == Opcode.RETURN) idx to (insn as OneRegisterInstruction).registerA else null
            }
            ?.asReversed()
            .orEmpty()

        if (returnIndices.isEmpty()) {
            throw PatchException("Permission helper method has no RETURN instruction")
        }

        for ((returnIndex, resultReg) in returnIndices) {
            mutablePermHelperMethod.addInstructions(
                returnIndex,
                """
                    invoke-static/range { v$resultReg .. v$resultReg }, $BRIDGE_CLASS->checkMediaReadPermission(Z)Z
                    move-result v$resultReg
                """.trimIndent(),
            )
        }

        // Initialize appContext at method entry where p0 is guaranteed to hold android.content.Context
        // (R8 may reuse p0's register for the boolean return value later in the method).
        mutablePermHelperMethod.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $BRIDGE_CLASS->init(Landroid/content/Context;)V",
        )

        // 4. Redirect ContentResolver media query, stream, descriptor, and MIME type invocations
        // across all Google Photos DEX classes (excluding our own extension package) to MediaStoreBridge.
        var redirectedCallSites = 0
        classDefForEach { classDef ->
            if (classDef.type.startsWith(EXTENSION_PACKAGE_PREFIX)) return@classDefForEach
            if (classDef.methods.none { it.hasInterceptedContentResolverCall() }) return@classDefForEach

            mutableClassDefBy(classDef).methods.forEach { method ->
                val instructions = method.instructionsOrNull?.toList() ?: return@forEach
                instructions.forEachIndexed { index, instruction ->
                    if (instruction.opcode != Opcode.INVOKE_VIRTUAL &&
                        instruction.opcode != Opcode.INVOKE_VIRTUAL_RANGE
                    ) {
                        return@forEachIndexed
                    }
                    val methodRef = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                        ?: return@forEachIndexed
                    if (!methodRef.isInterceptedContentResolverMethod()) {
                        return@forEachIndexed
                    }

                    val bridgeRef = ImmutableMethodReference(
                        BRIDGE_CLASS,
                        methodRef.name,
                        listOf(CONTENT_RESOLVER_CLASS) + methodRef.parameterTypes.map { it.toString() },
                        methodRef.returnType,
                    )

                    when (instruction) {
                        is Instruction35c -> {
                            method.replaceInstruction(
                                index,
                                BuilderInstruction35c(
                                    Opcode.INVOKE_STATIC,
                                    instruction.registerCount,
                                    instruction.registerC,
                                    instruction.registerD,
                                    instruction.registerE,
                                    instruction.registerF,
                                    instruction.registerG,
                                    bridgeRef,
                                ),
                            )
                            redirectedCallSites++
                        }
                        is Instruction3rc -> {
                            method.replaceInstruction(
                                index,
                                BuilderInstruction3rc(
                                    Opcode.INVOKE_STATIC_RANGE,
                                    instruction.startRegister,
                                    instruction.registerCount,
                                    bridgeRef,
                                ),
                            )
                            redirectedCallSites++
                        }
                    }
                }
            }
        }

        if (redirectedCallSites == 0) {
            throw PatchException("No ContentResolver media call sites were found to redirect")
        }
    }
}

private fun Method.hasInterceptedContentResolverCall(): Boolean =
    instructionsOrNull?.any { instruction ->
        if (instruction.opcode != Opcode.INVOKE_VIRTUAL &&
            instruction.opcode != Opcode.INVOKE_VIRTUAL_RANGE
        ) {
            return@any false
        }
        val ref = (instruction as? ReferenceInstruction)?.reference as? MethodReference ?: return@any false
        ref.isInterceptedContentResolverMethod()
    } == true

private fun MethodReference.isInterceptedContentResolverMethod(): Boolean {
    if (definingClass != CONTENT_RESOLVER_CLASS) return false
    val sig = "${name}(${parameterTypes.joinToString("")})${returnType}"
    return sig in INTERCEPTED_RESOLVER_SIGNATURES
}
