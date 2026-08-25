package church.wdf.nosipho.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import church.wdf.nosipho.data.AuthRepository
import church.wdf.nosipho.ui.components.AlertBanner
import church.wdf.nosipho.ui.components.Brand
import church.wdf.nosipho.ui.components.WdfButton
import church.wdf.nosipho.ui.components.WdfLinkButton
import church.wdf.nosipho.ui.components.WdfTextField
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfShapes
import church.wdf.nosipho.ui.theme.WdfTextStyles

/**
 * Mirrors the #join form-card section of web/src/pages/Landing.tsx — the
 * marketing bands above it (hero, how-it-works, facts) don't belong in a
 * native app a member already installed, so this screen goes straight to
 * the practical part: create an account or sign in.
 *
 * A successful submit updates [AuthRepository]'s state; the nav graph reacts
 * to that and moves off this screen — there is no local "success" callback.
 */
@Composable
fun AuthScreen(authRepository: AuthRepository) {
    val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(authRepository))
    val form by viewModel.form.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WdfColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 26.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Brand()
                WdfLinkButton(
                    text = if (form.mode == AuthMode.SignUp) "Sign in" else "Create account",
                    onClick = { viewModel.switchMode(if (form.mode == AuthMode.SignUp) AuthMode.SignIn else AuthMode.SignUp) },
                )
            }

            Spacer(Modifier.height(32.dp))

            Text(
                text = if (form.mode == AuthMode.SignUp) "Create your account" else "Welcome back",
                style = WdfTextStyles.Eyebrow,
                color = WdfColors.Primary,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (form.mode == AuthMode.SignUp) "Join in about a minute." else "Sign in to see what is coming up.",
                style = MaterialTheme.typography.headlineMedium,
                color = WdfColors.Ink,
            )

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, WdfColors.Hairline), WdfShapes.Card)
                    .background(WdfColors.Canvas, WdfShapes.Card)
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (form.error != null) {
                    AlertBanner(message = form.error!!)
                }

                if (form.mode == AuthMode.SignUp) {
                    WdfTextField(
                        label = "First name",
                        value = form.name,
                        onValueChange = viewModel::setName,
                        // No sample name here — a placeholder like "Tendai" reads
                        // as an instruction to elderly members, not an example.
                        placeholder = "Your name",
                        helpText = "Just your first name is fine.",
                    )
                }

                WdfTextField(
                    label = "Phone number",
                    value = form.phone,
                    onValueChange = viewModel::setPhone,
                    placeholder = "082 123 4567",
                    keyboardType = KeyboardType.Phone,
                    isError = form.invalidField == "phone",
                    helpText = if (form.mode == AuthMode.SignUp) "This is how you sign in. With or without +27 both work." else null,
                )

                WdfTextField(
                    label = "Password",
                    value = form.password,
                    onValueChange = viewModel::setPassword,
                    placeholder = if (form.mode == AuthMode.SignUp) "At least 8 characters" else "",
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    isError = form.invalidField == "password",
                )

                // No group-code field — with a single organisation, the server no
                // longer requires one to join (matches web/src/pages/Landing.tsx).

                WdfButton(
                    text = if (form.busy) "Please wait…" else if (form.mode == AuthMode.SignUp) "Create account" else "Sign in",
                    onClick = viewModel::submit,
                    enabled = !form.busy,
                    fullWidth = true,
                )

                Text(
                    text = if (form.mode == AuthMode.SignUp) "Already have an account?" else "Need an account?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WdfColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                WdfLinkButton(
                    text = if (form.mode == AuthMode.SignUp) "Sign in" else "Create one",
                    onClick = { viewModel.switchMode(if (form.mode == AuthMode.SignUp) AuthMode.SignIn else AuthMode.SignUp) },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (form.mode == AuthMode.SignIn) {
                    Text(
                        text = "Forgotten your password? A WDF admin can reset it for you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WdfColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
