package ar.gob.santacruzdellago.vscl.feature.claims.admin.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import org.koin.compose.viewmodel.koinViewModel

data class LoginCallbacks(
    val onEmailChange: (String) -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onSubmit: () -> Unit = {},
)

@Composable
fun LoginRoute(modifier: Modifier = Modifier, viewModel: LoginViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginScreen(
        state,
        LoginCallbacks(viewModel::onEmailChange, viewModel::onPasswordChange, viewModel::signIn),
        modifier,
    )
}

@Composable
fun LoginScreen(state: LoginUiState, callbacks: LoginCallbacks, modifier: Modifier = Modifier) {
    var showPassword by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.SpaceL),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
    ) {
        Text(
            stringResource(R.string.feature_claims_admin_login_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.feature_claims_admin_login_subtitle))
        if (state.notConfigured) {
            Text(
                stringResource(R.string.feature_claims_admin_login_not_configured),
                color = MaterialTheme.colorScheme.error,
            )
        }
        OutlinedTextField(
            value = state.email,
            onValueChange = callbacks.onEmailChange,
            label = { Text(stringResource(R.string.feature_claims_admin_login_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.password,
            onValueChange = callbacks.onPasswordChange,
            label = { Text(stringResource(R.string.feature_claims_admin_login_password)) },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { callbacks.onSubmit() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .toggleable(value = showPassword, role = Role.Checkbox, onValueChange = { showPassword = it }),
        ) {
            Checkbox(checked = showPassword, onCheckedChange = null)
            Text(
                stringResource(R.string.feature_claims_admin_login_show_password),
                Modifier.padding(start = Dimens.SpaceS),
            )
        }
        state.error?.let {
            Text(
                it.asString(),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Button(
            onClick = callbacks.onSubmit,
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTouchTarget),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(Modifier.heightIn(max = Dimens.SpaceL))
            } else {
                Text(stringResource(R.string.feature_claims_admin_login_submit))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    VsclTheme(brand = VsclBrand.Gestion) {
        LoginScreen(LoginUiState(email = "ana@santacruzdellago.gob.ar"), LoginCallbacks())
    }
}
