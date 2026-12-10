package ai.ashna.tqrespec.ui

import ai.ashna.tqrespec.data.CharacterData
import ai.ashna.tqrespec.data.CharacterEntry
import ai.ashna.tqrespec.data.SaveRepository
import ai.ashna.tqrespec.data.VaultEntry
import ai.ashna.tqrespec.save.FileDataMap
import ai.ashna.tqrespec.save.player.PlayerParser
import ai.ashna.tqrespec.save.player.PlayerWriter
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Root save-folder state. */
sealed interface SaveState {
    data object NotConfigured : SaveState
    data class Ready(val rootUri: Uri) : SaveState
}

/** A loaded, editable character. */
data class LoadedCharacter(
    val entry: CharacterEntry,
    val data: CharacterData,
    val writer: PlayerWriter,
    val dataMap: FileDataMap
)

/** UI state for the characters screen. */
data class CharactersUiState(
    val saveState: SaveState = SaveState.NotConfigured,
    val characters: List<CharacterEntry> = emptyList(),
    val selected: CharacterEntry? = null,
    val loaded: LoadedCharacter? = null,
    val loading: Boolean = false,
    val error: String? = null
)

/**
 * Main app ViewModel: manages save folder, characters, loading and saving.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo: SaveRepository = SaveRepository(app)

    private val _uiState = MutableStateFlow(CharactersUiState())
    val uiState: StateFlow<CharactersUiState> = _uiState

    private val _vaults = MutableStateFlow<List<VaultEntry>>(emptyList())
    val vaults: StateFlow<List<VaultEntry>> = _vaults

    /** Open (persist) the chosen SAF root folder. */
    fun onRootPicked(uri: Uri) {
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        getApplication<Application>().contentResolver.takePersistableUriPermission(
            uri, flags
        )
        refresh(uri)
    }

    fun refresh() = _uiState.value.saveState.let {
        if (it is SaveState.Ready) refresh(it.rootUri) else Unit
    }

    private fun refresh(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            try {
                val characters = withContext(Dispatchers.IO) { repo.listCharactersSaf(uri) }
                val vaults = withContext(Dispatchers.IO) { repo.listVaultsSaf(uri) }
                _uiState.value = CharactersUiState(
                    saveState = SaveState.Ready(uri),
                    characters = characters,
                    loaded = _uiState.value.loaded,
                    loading = false
                )
                _vaults.value = vaults
            } catch (e: Exception) {
                _uiState.value = CharactersUiState(
                    saveState = SaveState.Ready(uri),
                    loading = false,
                    error = e.message ?: "Failed to read save folder"
                )
            }
        }
    }

    /** Load one character for editing. */
    fun selectCharacter(entry: CharacterEntry) {
        val state = _uiState.value
        val uri = (state.saveState as? SaveState.Ready)?.rootUri ?: return
        viewModelScope.launch {
            _uiState.value = state.copy(loading = true, error = null, selected = entry)
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val bytes = repo.loadPlayerChrSaf(uri, entry)
                    val parser = PlayerParser(bytes, entry.name)
                    val header = parser.parseFile()
                    val dataMap = FileDataMap()
                    val writer = PlayerWriter(parser, dataMap)
                    LoadedCharacter(
                        entry = entry,
                        data = CharacterData(
                            parser = parser,
                            platform = parser.detectedPlatform(),
                            header = header,
                            blocks = parser.blockInfo
                        ),
                        writer = writer,
                        dataMap = dataMap
                    )
                }
                _uiState.value = _uiState.value.copy(loading = false, loaded = loaded)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loading = false, error = e.message)
            }
        }
    }

    /** Save all pending changes to the loaded character. */
    fun saveCharacter() {
        val state = _uiState.value
        val uri = (state.saveState as? SaveState.Ready)?.rootUri ?: return
        val loaded = state.loaded ?: return
        viewModelScope.launch {
            _uiState.value = state.copy(loading = true, error = null)
            try {
                withContext(Dispatchers.IO) {
                    val bytes = loaded.writer.writeBuffer()
                    repo.savePlayerChrSaf(uri, loaded.entry, bytes)
                }
                _uiState.value = _uiState.value.copy(loading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loading = false, error = e.message)
            }
        }
    }

    /** Archive/unarchive a character. */
    fun setArchived(entry: CharacterEntry, archived: Boolean) {
        val state = _uiState.value
        val uri = (state.saveState as? SaveState.Ready)?.rootUri ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.setArchivedSaf(uri, entry, archived) }
                refresh(uri)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    // ------------------------------------------------------------------
    // Vaults
    // ------------------------------------------------------------------

    /** Create a new vault. */
    fun createVault(name: String) {
        val uri = (_uiState.value.saveState as? SaveState.Ready)?.rootUri ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.createVaultSaf(uri, name) }
                refresh(uri)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    /** Delete a vault (with UI-side confirmation). */
    fun deleteVault(vault: VaultEntry) {
        val uri = (_uiState.value.saveState as? SaveState.Ready)?.rootUri ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.deleteVaultSaf(uri, vault) }
                refresh(uri)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun refreshVaults() = refresh()
}
