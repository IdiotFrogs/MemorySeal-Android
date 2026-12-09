package com.idiotfrogs.profile.profile

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.idiotfrogs.designsystem.component.MSDim
import com.idiotfrogs.designsystem.component.MSLoadingOverlay
import com.idiotfrogs.designsystem.component.MSText
import com.idiotfrogs.designsystem.component.MSTitleDialog
import com.idiotfrogs.designsystem.component.MSWebView
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.designsystem.util.DrawType
import com.idiotfrogs.designsystem.util.noRippleClickable
import com.idiotfrogs.designsystem.util.wavyStroke
import com.idiotfrogs.model.user.ProfileResponse
import com.idiotfrogs.navigation.LocalComposeMSNavigator
import com.idiotfrogs.navigation.Routes
import com.idiotfrogs.profile.component.ProfileCard
import com.idiotfrogs.profile.component.ProfileHeader
import com.idiotfrogs.profile.component.ProfileWithdrawBottomSheet
import com.idiotfrogs.resource.R
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

private const val WEB_URL = "https://memoryseal.notion.site/3ba0cafca58580cd89f2cf47e9e0d14c"
private const val HeaderHeight = 56

enum class ProfileScreenType { NORMAL, TERMS }

@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val navigator = LocalComposeMSNavigator.current
    val uiState by viewModel.collectAsState()

    var screenType by remember { mutableStateOf(ProfileScreenType.NORMAL) }

    viewModel.collectSideEffect { event ->
        when (event) {
            ProfileSideEffect.NavigateToLogin -> {
                navigator.clear()
                navigator.navigate(Routes.Login)
            }
            ProfileSideEffect.NavigateToBack -> navigator.popBackStack()
            ProfileSideEffect.NavigateToEditProfile -> navigator.navigate(Routes.EditProfile)
            ProfileSideEffect.NavigateToTerms -> { screenType = ProfileScreenType.TERMS }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (screenType) {
            ProfileScreenType.NORMAL -> {
                uiState.data?.let { data ->
                    ProfileScreen(
                        data = data,
                        onAction = viewModel::onAction
                    )
                }
            }
            ProfileScreenType.TERMS -> {
                MSWebView(
                    url = WEB_URL,
                    goToBack = { screenType = ProfileScreenType.NORMAL }
                )
            }
        }
        MSLoadingOverlay(visible = uiState.data != null && uiState.isLoading)
    }
}

@Composable
fun ProfileScreen(
    data: ProfileData,
    onAction: (ProfileAction) -> Unit
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }

    val textFieldState = rememberTextFieldState()

    if (showLogoutDialog) {
        MSTitleDialog(
            title = "로그아웃",
            confirmText = "로그아웃",
            cancelText = "유지",
            onConfirm = {
                showLogoutDialog = false
                onAction.invoke(ProfileAction.LogoutConfirmed)
            },
            onCancel = { showLogoutDialog = false },
            content = {
                Spacer(modifier = Modifier.height(8.dp))
                MSText(
                    text = "메실에서 로그아웃 하시겠습니까?",
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.dp,
                    color = MSTheme.color.greyG5
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            ProfileHeader(
                modifier = Modifier.zIndex(1f),
                onBack = { onAction(ProfileAction.BackClicked) },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfileCard(
                    modifier = Modifier.padding(top = (HeaderHeight + 24).dp),
                    nickname = data.user?.nickname ?: "",
                    imageUrl = data.user?.profileImageUrl?.ifEmpty { null },
                    onEditClick = { onAction(ProfileAction.EditProfileClicked) }
                )
                Spacer(modifier = Modifier.height(44.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .wavyStroke(
                            drawType = DrawType.TOP_SIDES,
                            color = MSTheme.color.bgNormal,
                            fillColor = MSTheme.color.bgNormal
                        )
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val versionName = rememberAppVersion()
                        MSText(
                            text = "앱 버전",
                            fontSize = 16.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.greyG5
                        )
                        MSText(
                            text = "v$versionName",
                            fontSize = 16.dp,
                            fontWeight = FontWeight.Normal,
                            color = MSTheme.color.greyG4
                        )
                    }
                    Row(
                        modifier = Modifier
                            .noRippleClickable { onAction.invoke(ProfileAction.TermsClicked) }
                            .fillMaxWidth()
                            .height(56.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MSText(
                            text = "이용 약관",
                            fontSize = 16.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.greyG5
                        )
                        Image(
                            modifier = Modifier.size(16.dp),
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "arrow_right"
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .noRippleClickable { showLogoutDialog = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MSText(
                            text = "로그아웃",
                            fontSize = 16.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.greyG5
                        )
                        Image(
                            modifier = Modifier.size(16.dp),
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "arrow_right"
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .noRippleClickable { showWithdrawSheet = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MSText(
                            text = "회원탈퇴",
                            fontSize = 16.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.greyG5
                        )
                        Image(
                            modifier = Modifier.size(16.dp),
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "arrow_right"
                        )
                    }
                }
            }
        }
        MSDim(
            visible = showWithdrawSheet,
            onDismiss = { showWithdrawSheet = false }
        )
        ProfileWithdrawBottomSheet(
            isShow = showWithdrawSheet,
            textFieldState = textFieldState,
            onCancel = { showWithdrawSheet = false },
            onWithdraw = {
                showWithdrawSheet = false
                onAction.invoke(ProfileAction.WithdrawConfirmed)
            },
        )
    }
}

@Composable
fun rememberAppVersion(): String {
    val context = LocalContext.current
    return remember {
        runCatching {
            val packageName = context.packageName

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName, PackageManager.PackageInfoFlags.of(0)
                ).versionName ?: ""
            } else {
                context.packageManager.getPackageInfo(packageName, 0).versionName ?: ""
            }
        }.getOrDefault("")
    }
}

// 프로필 메뉴의 마지막 회원탈퇴 항목까지 보이도록 높이를 확보한다.
@Preview(heightDp = 600)
@Composable
private fun ProfileScreenPreview() {
    ProfileScreen(
        data = ProfileData(
            user = ProfileResponse(
                id = 0L,
                nickname = "용감한 사자처럼",
                profileImageUrl = "",
                email = "",
                isOnboarding = true
            ),
        ),
        onAction = {},
    )
}
