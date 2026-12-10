package ai.ashna.tqrespec

import ai.ashna.tqrespec.ui.MainViewModel
import ai.ashna.tqrespec.ui.screens.AppScaffold
import ai.ashna.tqrespec.ui.theme.TQRespecTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val pickSaveFolder =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let(viewModel::onRootPicked)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TQRespecTheme {
                AppScaffold(
                    viewModel = viewModel,
                    onPickSaveFolder = { pickSaveFolder.launch(null) }
                )
            }
        }
    }
}
