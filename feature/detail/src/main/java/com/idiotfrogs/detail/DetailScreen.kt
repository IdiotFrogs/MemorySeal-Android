package com.idiotfrogs.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.idiotfrogs.designsystem.component.MSAnnotatedText
import com.idiotfrogs.designsystem.component.MSCalender
import com.idiotfrogs.designsystem.component.MSDashHorizontalDivider
import com.idiotfrogs.designsystem.component.MSHeaderDialog
import com.idiotfrogs.designsystem.component.MSLoadingOverlay
import com.idiotfrogs.designsystem.component.MSText
import com.idiotfrogs.designsystem.component.MSToast
import com.idiotfrogs.designsystem.component.button.MSButton
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.designsystem.util.DrawType
import com.idiotfrogs.designsystem.util.WavyAlign
import com.idiotfrogs.designsystem.util.noRippleClickable
import com.idiotfrogs.designsystem.util.wavyStroke
import com.idiotfrogs.extension.toOpenRemainingText
import com.idiotfrogs.extension.toYearMonthDayWeek
import com.idiotfrogs.model.timecapsule.TimeCapsuleCollaboratorsResponse
import com.idiotfrogs.model.timecapsule.TimeCapsuleCollaboratorsResponseData
import com.idiotfrogs.model.timecapsule.TimeCapsuleResponse
import com.idiotfrogs.model.timecapsule.TimeCapsuleRole
import com.idiotfrogs.model.timecapsule.TimeCapsuleStatus
import com.idiotfrogs.navigation.LocalComposeMSNavigator
import com.idiotfrogs.navigation.Routes
import com.idiotfrogs.resource.R
import com.skydoves.landscapist.glide.GlideImage
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun DetailRoute(
    capsuleId: Long,
    viewModel: DetailViewModel =
        hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
            key = capsuleId.toString()
        ) { it.create(capsuleId) },
) {
    val navigator = LocalComposeMSNavigator.current
    val uiState by viewModel.collectAsState()
    var toastState by remember { mutableStateOf(DetailScreenActionState.IDLE) }

    LaunchedEffect(toastState) {
        if (toastState == DetailScreenActionState.IDLE) return@LaunchedEffect
        delay(2000L)
        toastState = DetailScreenActionState.IDLE
    }

    viewModel.collectSideEffect { event ->
        when (event) {
            DetailSideEffect.NavigateToBack -> navigator.popBackStack()
            is DetailSideEffect.NavigateToFriend -> navigator.navigate(Routes.Friend(event.id))
            is DetailSideEffect.NavigateToMessage -> navigator.navigate(Routes.Message(event.id))
            is DetailSideEffect.NavigateToMemory -> navigator.navigate(Routes.Memory(event.id))
            is DetailSideEffect.NavigateToManagement -> navigator.navigate(
                Routes.Management(
                    id = event.id,
                    title = event.title,
                )
            )
            is DetailSideEffect.NavigateToWatering -> navigator.navigate(Routes.Watering(event.id))
            is DetailSideEffect.NavigateToOpen -> navigator.replace(Routes.Open(event.id))
            is DetailSideEffect.ShowToast -> toastState = event.state
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        uiState.data?.let { data ->
            DetailScreen(
                data = data,
                capsuleId = capsuleId,
                toastState = toastState,
                onAction = viewModel::onAction,
            )
        }

        MSLoadingOverlay(visible = uiState.data != null && uiState.isLoading)
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun DetailScreen(
    data: TimeCapsuleData,
    capsuleId: Long,
    toastState: DetailScreenActionState,
    todayEpochDay: Long? = null,
    onAction: (DetailAction) -> Unit,
) {
    val hazeState = rememberHazeState()
    val scrollState = rememberScrollState()
    val capsule = data.capsule
    val collaborators = data.collaborators?.content.orEmpty()
    val totalCollaboratorCount = data.collaborators?.totalElements ?: 0
    val visibleCollaborators = collaborators.take(if (totalCollaboratorCount > 12) 11 else 12)
    val hiddenCollaboratorCount = totalCollaboratorCount - visibleCollaborators.size
    val status = capsule?.timeCapsuleStatus ?: TimeCapsuleStatus.BEFOREBURIED
    val role = capsule?.userRole ?: TimeCapsuleRole.CONTRIBUTOR
    val isHost = role == TimeCapsuleRole.HOST
    var showBuryDialog by remember { mutableStateOf(false) }

    if (showBuryDialog) {
        val today = todayEpochDay?.let(LocalDate::fromEpochDays) ?: Clock.System.todayIn(TimeZone.of("Asia/Seoul"))
        var selectedOpenAt by remember { mutableStateOf(today.plus(1, DateTimeUnit.DAY)) }

        MSHeaderDialog(
            header = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MSText(
                        text = "캡슐 오픈일 설정  ·  ",
                        fontSize = 20.dp,
                    )
                    MSText(
                        text = "00시 오픈",
                        fontSize = 16.dp,
                        fontWeight = FontWeight.SemiBold,
                        color = MSTheme.color.primaryDark,
                    )
                }
            },
            confirmText = "묻기",
            cancelText = "취소",
            onConfirm = {
                onAction(DetailAction.BuryConfirmClicked(selectedOpenAt))
                showBuryDialog = false
            },
            onCancel = { showBuryDialog = false },
        ) {
            Spacer(Modifier.height(8.dp))
            MSText(
                text = "한번 묻은 캡슐은 오픈일까지 다시 오픈,\n수정 할 수 없습니다.",
                fontSize = 14.dp,
                fontWeight = FontWeight.Normal,
                color = MSTheme.color.greyG3,
            )
            Spacer(Modifier.height(32.dp))
            MSCalender(
                selectedEpochDay = selectedOpenAt.toEpochDays(),
                showSealDate = true,
                todayEpochDay = today.toEpochDays(),
                onDateSelected = { selectedOpenAt = it },
            )
            Spacer(Modifier.height(32.dp))
        }
    }

    Box {
        if (toastState != DetailScreenActionState.IDLE) {
            MSToast(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
                    .zIndex(1f),
                hazeState = hazeState,
            ) {
                if (toastState == DetailScreenActionState.BURY_FAILED) {
                    Image(
                        painter = painterResource(R.drawable.img_friend_reject),
                        contentDescription = "알림",
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                MSText(
                    text = if (toastState == DetailScreenActionState.ALREADY_BURIED) {
                        "이미 묻은 타임캡슐에는 추억을 남길 수 없어요."
                    } else {
                        "캡슐 묻기에 실패했어요."
                    },
                    color = MSTheme.color.white,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .navigationBarsPadding()
                .background(Color.White)
                .verticalScroll(scrollState),
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .wavyStroke(
                    color = Color.Black,
                    drawType = DrawType.BOTTOM,
                    strokeWidth = 5.dp,
                    amplitude = 2.dp,
                    spacing = 3.dp,
                    clipContent = true,
                    wavyAlign = WavyAlign.OUTER
                )
        ) {
            capsule?.mainImageUrl?.let {
                GlideImage(
                    modifier = Modifier.matchParentSize(),
                    imageModel = { it },
                    previewPlaceholder = painterResource(R.drawable.img_sample),
                )
            } ?: Image(
                modifier = Modifier.matchParentSize(),
                painter = painterResource(R.drawable.img_sample),
                contentDescription = "Thumbnail",
                contentScale = ContentScale.Crop
            )
            Image(
                modifier = Modifier
                    .systemBarsPadding()
                    .align(Alignment.TopStart)
                    .padding(top = 20.dp, start = 20.dp)
                    .size(32.dp)
                    .noRippleClickable { onAction(DetailAction.BackClicked) },
                painter = painterResource(R.drawable.btn_detail_back),
                contentDescription = "Close"
            )
            Image(
                modifier = Modifier
                    .systemBarsPadding()
                    .align(Alignment.TopEnd)
                    .padding(top = 20.dp, end = 20.dp)
                    .size(32.dp)
                    .noRippleClickable {
                        onAction(
                            DetailAction.ManagementClicked(
                                id = capsuleId,
                                title = capsule?.title.orEmpty(),
                            )
                        )
                    },
                painter = painterResource(R.drawable.btn_detail_management),
                contentDescription = "Management"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            if (status == TimeCapsuleStatus.BURIED) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MSTheme.color.greyG1)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        modifier = Modifier.size(16.dp),
                        painter = painterResource(R.drawable.ic_shovel),
                        contentDescription = "ic_shovel",
                    )

                    Spacer(Modifier.width(4.dp))

                    MSText(
                        text = capsule?.openedAt.toOpenRemainingText(todayEpochDay),
                        fontSize = 12.dp,
                        color = MSTheme.color.greyG4,
                    )
                }

                Spacer(Modifier.height(16.dp))
            }

            if (status == TimeCapsuleStatus.OPENED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MSTheme.color.greyG5,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        modifier = Modifier.size(16.dp),
                        painter = painterResource(R.drawable.ic_shovel),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(MSTheme.color.white),
                    )

                    Spacer(Modifier.width(8.dp))

                    MSText(
                        modifier = Modifier.weight(1f),
                        text = "캡슐이 오픈되었어요!",
                        fontSize = 14.dp,
                        color = MSTheme.color.white,
                    )

                    Row(
                        modifier = Modifier.noRippleClickable { onAction(DetailAction.MemoryClicked(capsuleId)) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MSText(
                            text = "보러가기",
                            fontSize = 12.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.white,
                        )

                        Spacer(Modifier.width(4.dp))

                        Image(
                            modifier = Modifier.size(16.dp),
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(MSTheme.color.white),
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            MSText(
                text = capsule?.title.orEmpty(),
                fontSize = 20.dp,
                color = MSTheme.color.greyG5,
            )

            Spacer(Modifier.height(12.dp))

            MSText(
                text = capsule?.description.orEmpty(),
                fontSize = 16.dp,
                fontWeight = FontWeight.Normal,
                color = MSTheme.color.greyG5,
            )

            Spacer(Modifier.height(12.dp))

            MSText(
                text = if (status == TimeCapsuleStatus.BEFOREBURIED) {
                    capsule?.createdAt.toYearMonthDayWeek() + " ~ 오픈일"
                } else {
                    capsule?.createdAt.toYearMonthDayWeek() + " ~ " + capsule?.openedAt.toYearMonthDayWeek()
                },
                fontSize = 14.dp,
                fontWeight = FontWeight.Medium,
                color = MSTheme.color.greyG3,
            )

            Spacer(Modifier.height(28.dp))
            MSDashHorizontalDivider(
                thickness = 2.dp,
                dashWidth = 8.dp,
                gapWidth = 8.dp,
                color = MSTheme.color.greyG1,
            )

            when (status) {
                TimeCapsuleStatus.BURIED -> {
                    Spacer(Modifier.height(28.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        Image(
                            modifier = Modifier.matchParentSize(),
                            painter = painterResource(R.drawable.bg_detail_watering),
                            contentDescription = null,
//                            contentScale = ContentScale.Crop,
                        )
                        Row(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MSText(
                                modifier = Modifier.weight(1f),
                                text = "캡슐이 열릴때까지 매실 나무에\n 물을 주면 보상을 드려요.",
                                fontSize = 16.dp,
                                color = MSTheme.color.greyG5,
                            )
                            Spacer(Modifier.width(12.dp))
                            MSButton(
                                onClick = { onAction.invoke(DetailAction.WateringClicked(capsuleId)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MSTheme.color.greyG5,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                            ) {
                                MSText(
                                    text = "물주러가기",
                                    fontSize = 12.dp,
                                    color = MSTheme.color.white,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    MSDashHorizontalDivider(
                        thickness = 2.dp,
                        dashWidth = 8.dp,
                        gapWidth = 8.dp,
                        color = MSTheme.color.greyG1,
                    )
                }

                TimeCapsuleStatus.BEFOREBURIED, TimeCapsuleStatus.OPENED -> Unit
            }

            if (status != TimeCapsuleStatus.OPENED) {
                Spacer(Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MSText(
                        text = "내가 담은 편지",
                        color = MSTheme.color.greyG4,
                    )
                    Image(
                        modifier = Modifier
                            .size(16.dp)
                            .noRippleClickable { onAction(DetailAction.MessageSectionClicked(capsuleId)) },
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = "추억 메시지 상세 아이콘"
                    )
                }

                Spacer(Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .wavyStroke(
                                color = MSTheme.color.primaryLight,
                                fillColor = MSTheme.color.primaryLight,
                                contentPadding = 16.dp,
                            ),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        MSText(
                            text = "메시지",
                            fontSize = 12.dp,
                            color = MSTheme.color.primaryDark,
                        )
                        Spacer(Modifier.height(4.dp))
                        MSText(
                            text = "${capsule?.myContentCount}개 등록",
                            fontSize = 12.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.primaryDark,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .wavyStroke(
                                color = MSTheme.color.primaryLight,
                                fillColor = MSTheme.color.primaryLight,
                                contentPadding = 16.dp,
                            ),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        MSText(
                            text = "사진",
                            fontSize = 12.dp,
                            color = MSTheme.color.primaryDark,
                        )
                        Spacer(Modifier.height(4.dp))
                        MSText(
                            text = "${capsule?.myImageCount}개 등록",
                            fontSize = 12.dp,
                            fontWeight = FontWeight.Medium,
                            color = MSTheme.color.primaryDark,
                        )
                    }
                }
            }

            if (status == TimeCapsuleStatus.BEFOREBURIED && isHost) {
                Spacer(Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_buried_shovel),
                        contentDescription = null,
                        modifier = Modifier.size(100.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MSText(
                            text = "캡슐 묻기",
                            fontSize = 14.dp,
                            fontWeight = FontWeight.Bold,
                            color = MSTheme.color.greyG5,
                            lineHeight = 14.sp,
                            letterSpacing = 0.sp,
                        )
                        MSText(
                            text = "캡슐 묻기를 하면 그뒤론 편지를 추가 및 수정 할 수 없어요.",
                            fontSize = 12.dp,
                            fontWeight = FontWeight.Normal,
                            color = MSTheme.color.greyG3,
                            lineHeight = 14.4.sp,
                            letterSpacing = 0.sp,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MSButton(
                        onClick = { showBuryDialog = true },
                        cornerRadius = 8.dp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MSTheme.color.greyG5,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.5.dp),
                    ) {
                        MSText(
                            text = "묻기",
                            fontSize = 14.dp,
                            fontWeight = FontWeight.Bold,
                            color = MSTheme.color.white,
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                MSDashHorizontalDivider(
                    thickness = 2.dp,
                    dashWidth = 8.dp,
                    gapWidth = 8.dp,
                    color = MSTheme.color.greyG1,
                )
            }

            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MSAnnotatedText(
                    text = buildAnnotatedString {
                        append("멤버 ")
                        withStyle(
                            SpanStyle(color = MSTheme.color.primaryNormal)
                        ) { append(totalCollaboratorCount.toString()) }
                    },
                    color = MSTheme.color.greyG4
                )
                Image(
                    modifier = Modifier
                        .size(16.dp)
                        .noRippleClickable { onAction(DetailAction.MemberSectionClicked(capsuleId)) },
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = "추억 메시지 상세 아이콘"
                )
            }

            Spacer(Modifier.height(20.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columnCount = 6
                val gap = 8.dp
                val cellSize = (maxWidth - gap * (columnCount - 1)) / columnCount
                val avatarModifier = Modifier
                    .size(cellSize)
                    .wavyStroke(
                        color = MSTheme.color.greyG5,
                        fillColor = MSTheme.color.white,
                        strokeWidth = 3.dp,
                        cornerRadius = cellSize / 2,
                        amplitude = 1.dp,
                        spacing = 2.dp,
                        clipContent = true,
                    )

                FlowRow(
                    maxItemsInEachRow = columnCount,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    visibleCollaborators.forEach { collaborator ->
                        GlideImage(
                            modifier = avatarModifier,
                            imageModel = { collaborator.profileImageUrl },
                            previewPlaceholder = painterResource(R.drawable.img_empty_profile),
                        )
                    }

                    if (hiddenCollaboratorCount > 0) {
                        Box(
                            modifier = avatarModifier,
                            contentAlignment = Alignment.Center,
                        ) {
                            MSText(
                                text = "+$hiddenCollaboratorCount",
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0B0B0B),
                            )
                        }
                    }
                }
            }
        }
    }
}
}


// 상단 이미지 아래의 본문과 티켓 묻기 버튼까지 보이도록 높이를 확보한다.
@Preview(heightDp = 844)
@Composable
fun DetailScreenPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        DetailScreen(
            data = detailPreviewData(LocalContext.current.packageName, TimeCapsuleStatus.BEFOREBURIED),
            capsuleId = 0L,
            toastState = DetailScreenActionState.IDLE,
            onAction = {},
        )
    }
}

// 상단 이미지 아래의 물주기 안내와 추억 메시지 제목까지 보이도록 높이를 확보한다.
@Preview(showBackground = true, heightDp = 844)
@Composable
private fun DetailScreenBuriedPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        DetailScreen(
            data = detailPreviewData(LocalContext.current.packageName, TimeCapsuleStatus.BURIED),
            capsuleId = 1L,
            toastState = DetailScreenActionState.IDLE,
            todayEpochDay = LocalDate(2027, 8, 13).toEpochDays(),
            onAction = {},
        )
    }
}

// 티켓 오픈 안내와 본문 아래의 멤버 목록까지 보이도록 높이를 확보한다.
@Preview(showBackground = true, heightDp = 844)
@Composable
private fun DetailScreenOpenedPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        DetailScreen(
            data = detailPreviewData(LocalContext.current.packageName, TimeCapsuleStatus.OPENED),
            capsuleId = 1L,
            toastState = DetailScreenActionState.IDLE,
            onAction = {},
        )
    }
}

private fun detailPreviewData(packageName: String, status: TimeCapsuleStatus): TimeCapsuleData {
    val host = TimeCapsuleCollaboratorsResponseData(
        contributorRole = TimeCapsuleRole.HOST,
        nickname = "제주 매실",
        userId = 1L,
        profileImageUrl = "",
        userActiveStatus = true,
        isMe = true,
    )
    return TimeCapsuleData(
        capsule = TimeCapsuleResponse(
            title = "제주에서 보낸 여름",
            description = "바다에서 함께 찍은 사진과 서로에게 남긴 편지.",
            createdAt = LocalDate(2025, 8, 20),
            buriedAt = LocalDate(2025, 9, 10).takeUnless { status == TimeCapsuleStatus.BEFOREBURIED },
            openedAt = when (status) {
                TimeCapsuleStatus.BEFOREBURIED -> null
                TimeCapsuleStatus.BURIED -> LocalDate(2027, 8, 20)
                TimeCapsuleStatus.OPENED -> LocalDate(2025, 12, 1)
            },
            mainImageUrl = "android.resource://$packageName/${R.drawable.img_sample}",
            timeCapsuleStatus = status,
            userRole = TimeCapsuleRole.HOST,
            myContentCount = 2,
            myImageCount = 3,
            animationShown = false,
        ),
        collaborators = TimeCapsuleCollaboratorsResponse(
            content = listOf(
                host,
                host.copy(
                    contributorRole = TimeCapsuleRole.CONTRIBUTOR,
                    nickname = "파란 파도",
                    userId = 2L,
                    isMe = false,
                ),
            ),
            totalPages = 1,
            totalElements = 2,
            number = 0,
            last = true,
        ),
    )
}

// 하단 토스트와 물주기 안내가 함께 보이도록 높이를 확보한다.
@Preview(showBackground = true, heightDp = 844)
@Composable
private fun DetailScreenWateringToastPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        DetailScreen(
            data = detailPreviewData(LocalContext.current.packageName, TimeCapsuleStatus.BURIED),
            capsuleId = 1L,
            toastState = DetailScreenActionState.BURY_FAILED,
            todayEpochDay = LocalDate(2027, 8, 13).toEpochDays(),
            onAction = {},
        )
    }
}
