package ai.ashna.tqrespec.data

import ai.ashna.tqrespec.core.TqConstants
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A character folder discovered in the savegame directory. */
data class CharacterEntry(
    val name: String,
    val folderName: String,
    val isMobile: Boolean,
    val isArchived: Boolean
)

/**
 * Loads and saves characters, stashes and vaults via the Storage Access
 * Framework: the user picks the Titan Quest save folder once and the app
 * keeps access. No storage permissions required.
 */
class SaveRepository(private val context: Context) {

    // ------------------------------------------------------------------
    // Character listing
    // ------------------------------------------------------------------

    /** List character folders from a SAF directory Uri. */
    fun listCharactersSaf(rootUri: Uri): List<CharacterEntry> {
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: return emptyList()
        val mainDir = root.findFile(TqConstants.SAVE_DATA_MAIN) ?: root
        val archivedDir = mainDir.findFile(TqConstants.ARCHIVED_CHARACTERS)

        val entries = ArrayList<CharacterEntry>()
        for (dir in mainDir.listFiles().filter { it.isDirectory }) {
            if (dir.name == TqConstants.ARCHIVED_CHARACTERS) continue
            if (dir.findFile(TqConstants.PLAYER_FILE) == null) continue
            val folderName = dir.name ?: continue
            val isMobile = folderName.startsWith(TqConstants.MOBILE_SAVE_PREFIX)
            entries.add(
                CharacterEntry(
                    name = folderName.removePrefix("_"),
                    folderName = folderName,
                    isMobile = isMobile,
                    isArchived = false
                )
            )
        }
        archivedDir?.let { arch ->
            for (dir in arch.listFiles().filter { it.isDirectory }) {
                if (dir.findFile(TqConstants.PLAYER_FILE) == null) continue
                val folderName = dir.name ?: continue
                entries.add(
                    CharacterEntry(
                        name = folderName.removePrefix("_"),
                        folderName = folderName,
                        isMobile = folderName.startsWith(TqConstants.MOBILE_SAVE_PREFIX),
                        isArchived = true
                    )
                )
            }
        }
        return entries
    }

    /** Load Player.chr bytes for a character folder. */
    fun loadPlayerChrSaf(rootUri: Uri, character: CharacterEntry): ByteArray {
        val dir = characterDirSaf(rootUri, character)
        val chr = dir.findFile(TqConstants.PLAYER_FILE)
            ?: throw java.io.FileNotFoundException("Player.chr not found for ${character.name}")
        return chr.uri.openInputStreamBytes(context)
    }

    /** Write Player.chr bytes back for a character folder, with a zip backup first. */
    fun savePlayerChrSaf(rootUri: Uri, character: CharacterEntry, bytes: ByteArray) {
        val dir = characterDirSaf(rootUri, character)
        val chr = dir.findFile(TqConstants.PLAYER_FILE)
        backupPlayerChrSaf(rootUri, character)
        val target = chr ?: dir.createFile("application/octet-stream", TqConstants.PLAYER_FILE)
            ?: throw java.io.IOException("Cannot create Player.chr")
        context.contentResolver.openOutputStream(target.uri, "wt")?.use { it.write(bytes) }
            ?: throw java.io.IOException("Cannot open Player.chr for writing")
    }

    /** Make a zip backup of Player.chr inside the save folder's TQRespecBackup dir. */
    fun backupPlayerChrSaf(rootUri: Uri, character: CharacterEntry) {
        val dir = characterDirSaf(rootUri, character)
        val chr = dir.findFile(TqConstants.PLAYER_FILE) ?: return
        val helper = DocumentHelper(context)
        val backupDir = helper.ensureDirectory(dir, TqConstants.BACKUP_DIR)
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val backupFile = backupDir.createFile(
            "application/zip",
            "${TqConstants.BACKUP_ZIP_PREFIX}${character.folderName}_$stamp.zip"
        ) ?: return
        val bytes = chr.uri.openInputStreamBytes(context)
        context.contentResolver.openOutputStream(backupFile.uri, "wt")?.use { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry(TqConstants.PLAYER_FILE))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    /** Move a character folder to/from ArchivedCharacters. */
    fun setArchivedSaf(rootUri: Uri, character: CharacterEntry, archived: Boolean) {
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: return
        val mainDir = root.findFile(TqConstants.SAVE_DATA_MAIN) ?: root
        val helper = DocumentHelper(context)
        val archivedDir = helper.ensureDirectory(mainDir, TqConstants.ARCHIVED_CHARACTERS)
        val src = characterDirSaf(rootUri, character)
        val dst = if (archived) archivedDir else mainDir
        helper.copyDirectory(src, dst)
        src.delete()
    }

    // ------------------------------------------------------------------
    // Stash and vaults
    // ------------------------------------------------------------------

    /** Load the stash files (winsys.dxb then winsys.dxg fallback). */
    fun loadStashSaf(rootUri: Uri, character: CharacterEntry): ByteArray? {
        val dir = characterDirSaf(rootUri, character)
        val dxb = dir.findFile(TqConstants.STASH_FILE)
        if (dxb != null) return dxb.uri.openInputStreamBytes(context)
        val dxg = dir.findFile(TqConstants.STASH_FILE_BACKUP)
        if (dxg != null) return dxg.uri.openInputStreamBytes(context)
        return null
    }

    /** List vault files (*.vault) in the vault folder. */
    fun listVaultsSaf(rootUri: Uri): List<VaultEntry> {
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: return emptyList()
        val vaultDir = root.findFile("Vaults")
            ?: DocumentHelper(context).ensureDirectory(root, "Vaults")
        return vaultDir.listFiles()
            .filter { !it.isDirectory && it.name?.endsWith(".vault") == true }
            .map { VaultEntry(name = it.name!!.removeSuffix(".vault"), fileName = it.name!!) }
            .sortedBy { it.name.lowercase() }
    }

    /** Load a vault file's bytes. */
    fun loadVaultSaf(rootUri: Uri, vault: VaultEntry): ByteArray {
        val vaultDir = vaultDirSaf(rootUri)
        val file = vaultDir.findFile(vault.fileName)
            ?: throw java.io.FileNotFoundException("Vault ${vault.name} not found")
        return file.uri.openInputStreamBytes(context)
    }

    /** Save a vault file's bytes. */
    fun saveVaultSaf(rootUri: Uri, vault: VaultEntry, bytes: ByteArray) {
        val vaultDir = vaultDirSaf(rootUri)
        val file = vaultDir.findFile(vault.fileName)
            ?: vaultDir.createFile("application/octet-stream", vault.fileName)
        context.contentResolver.openOutputStream(file!!.uri, "wt")?.use { it.write(bytes) }
    }

    /** Create a new empty vault file. */
    fun createVaultSaf(rootUri: Uri, name: String): VaultEntry {
        val vaultDir = vaultDirSaf(rootUri)
        val fileName = "$name.vault"
        val existing = vaultDir.findFile(fileName)
        if (existing != null) throw IllegalStateException("Vault $name already exists")
        vaultDir.createFile("application/octet-stream", fileName)
        return VaultEntry(name = name, fileName = fileName)
    }

    /** Delete a vault file (after user confirmation in UI). */
    fun deleteVaultSaf(rootUri: Uri, vault: VaultEntry) {
        val vaultDir = vaultDirSaf(rootUri)
        vaultDir.findFile(vault.fileName)?.delete()
    }

    private fun vaultDirSaf(rootUri: Uri): DocumentFile {
        val root = DocumentFile.fromTreeUri(context, rootUri)!!
        return root.findFile("Vaults")!!
    }

    private fun characterDirSaf(rootUri: Uri, character: CharacterEntry): DocumentFile {
        val root = DocumentFile.fromTreeUri(context, rootUri)!!
        val mainDir = root.findFile(TqConstants.SAVE_DATA_MAIN) ?: root
        return if (character.isArchived) {
            mainDir.findFile(TqConstants.ARCHIVED_CHARACTERS)?.findFile(character.folderName)
                ?: throw java.io.FileNotFoundException("Archived character ${character.name} not found")
        } else {
            mainDir.findFile(character.folderName)
                ?: throw java.io.FileNotFoundException("Character ${character.name} not found")
        }
    }
}

/** Helpers for SAF document trees. */
class DocumentHelper(private val context: Context) {
    fun ensureDirectory(parent: DocumentFile, name: String): DocumentFile {
        parent.findFile(name)?.let { return it }
        return parent.createDirectory(name)
            ?: throw java.io.IOException("Cannot create directory $name")
    }

    /** Recursively copy a SAF directory using the ContentResolver. */
    fun copyDirectory(src: DocumentFile, dst: DocumentFile) {
        val newDir = dst.findFile(src.name ?: "unnamed") ?: dst.createDirectory(src.name ?: "unnamed")
            ?: throw java.io.IOException("Cannot create directory ${src.name}")
        for (file in src.listFiles()) {
            val name = file.name ?: continue
            if (file.isDirectory) {
                copyDirectory(file, newDir)
            } else {
                val newFile = newDir.createFile("application/octet-stream", name)
                    ?: throw java.io.IOException("Cannot create file $name")
                val bytes = file.uri.openInputStreamBytes(context)
                context.contentResolver.openOutputStream(newFile.uri, "wt")?.use {
                    it.write(bytes)
                } ?: throw java.io.IOException("Cannot write $name")
            }
        }
    }
}

/** Extension to read all bytes from a Uri. */
fun Uri.openInputStreamBytes(context: Context): ByteArray {
    return context.contentResolver.openInputStream(this)?.use { input ->
        val out = ByteArrayOutputStream()
        input.copyTo(out)
        out.toByteArray()
    } ?: throw java.io.IOException("Cannot open $this")
}
