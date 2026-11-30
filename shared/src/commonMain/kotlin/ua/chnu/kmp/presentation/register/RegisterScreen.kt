package ua.chnu.kmp.presentation.register

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ua.chnu.kmp.presentation.login.LoginField
import ua.chnu.kmp.presentation.login.Logo
import ua.chnu.kmp.presentation.theme.RetroTheme
import ua.chnu.kmp.presentation.ui.CenteredScrollColumn
import ua.chnu.kmp.presentation.ui.components.Keycap
import ua.chnu.kmp.resources.Res
import ua.chnu.kmp.resources.login_password
import ua.chnu.kmp.resources.register_email
import ua.chnu.kmp.resources.register_email_hint
import ua.chnu.kmp.resources.register_have_account
import ua.chnu.kmp.resources.register_password_hint
import ua.chnu.kmp.resources.register_submit
import ua.chnu.kmp.resources.register_submitting
import ua.chnu.kmp.resources.register_subtitle
import ua.chnu.kmp.resources.register_success
import ua.chnu.kmp.resources.register_title
import ua.chnu.kmp.resources.register_to_login
import ua.chnu.kmp.resources.register_username
import ua.chnu.kmp.resources.login_username_hint

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    viewModel: RegisterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RegisterContent(state = state, onAction = viewModel::onAction, onNavigateToLogin = onNavigateToLogin)
}

@Composable
private fun RegisterContent(
    state: RegisterState,
    onAction: (RegisterAction) -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val colors = RetroTheme.colors
    val focusManager = LocalFocusManager.current

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
    ) {
        CenteredScrollColumn(
            modifier = Modifier.fillMaxSize(),
            spacing = 20.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Logo()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.register_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (state.isRegistered) {
                    Text(
                        text = stringResource(Res.string.register_success),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.body,
                    )
                    Keycap(
                        modifier = Modifier.fillMaxWidth().height(61.dp),
                        onClick = onNavigateToLogin,
                        color = colors.rust,
                        contentColor = colors.onRust,
                    ) {
                        Text(stringResource(Res.string.register_to_login), style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Text(
                        text = stringResource(Res.string.register_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.body,
                    )
                    LoginField(
                        label = Res.string.register_username,
                        hint = Res.string.login_username_hint,
                        value = state.username,
                        error = state.usernameError,
                        onValueChange = { onAction(RegisterAction.OnUsernameChange(it)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    )
                    LoginField(
                        label = Res.string.register_email,
                        hint = Res.string.register_email_hint,
                        value = state.email,
                        error = state.emailError,
                        onValueChange = { onAction(RegisterAction.OnEmailChange(it)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    )
                    LoginField(
                        label = Res.string.login_password,
                        hint = Res.string.register_password_hint,
                        value = state.password,
                        error = state.passwordError,
                        onValueChange = { onAction(RegisterAction.OnPasswordChange(it)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onAction(RegisterAction.OnRegister) }),
                    )
                    state.formError?.let { error ->
                        Text(
                            text = stringResource(error),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.rust,
                        )
                    }
                    Keycap(
                        modifier = Modifier.fillMaxWidth().height(61.dp),
                        onClick = { onAction(RegisterAction.OnRegister) },
                        color = colors.rust,
                        contentColor = colors.onRust,
                    ) {
                        Text(
                            text = stringResource(if (state.isLoading) Res.string.register_submitting else Res.string.register_submit),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = stringResource(Res.string.register_have_account),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.rust,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = onNavigateToLogin)
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}
