package com.idiotfrogs.home.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.idiotfrogs.designsystem.component.MSDim
import com.idiotfrogs.designsystem.component.MSLoadingOverlay
import com.idiotfrogs.designsystem.component.MSText
import com.idiotfrogs.designsystem.component.MSTitleDialog
import com.idiotfrogs.designsystem.model.MSMenuFabModel
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.designsystem.util.LoadNextPageEffect
import com.idiotfrogs.designsystem.util.noRippleClickable
import com.idiotfrogs.extension.toDdayCount
import com.idiotfrogs.extension.toYearMonthDay
import com.idiotfrogs.home.component.BottomMenu
import com.idiotfrogs.home.component.FabMenuList
import com.idiotfrogs.home.component.HomeBottomBar
import com.idiotfrogs.home.component.HomeEmptyScreen
import com.idiotfrogs.home.component.HomeHeader
import com.idiotfrogs.home.component.HomeJoinContainer
import com.idiotfrogs.home.component.HomeOpenedBanner
import com.idiotfrogs.home.component.HomeRemindBanner
import com.idiotfrogs.home.component.HomeSectionDivider
import com.idiotfrogs.home.component.HomeSmallTicket
import com.idiotfrogs.home.component.OpenedTicket
import com.idiotfrogs.home.component.UnopenedList
import com.idiotfrogs.home.component.maxLineItem
import com.idiotfrogs.model.timecapsule.MyTimeCapsuleContent
import com.idiotfrogs.model.timecapsule.TimeCapsuleRole
import com.idiotfrogs.model.timecapsule.TimeCapsuleStatus
import com.idiotfrogs.navigation.HomeDetailType
import com.idiotfrogs.navigation.LocalComposeMSNavigator
import com.idiotfrogs.navigation.Routes
import com.idiotfrogs.resource.R
import com.idiotfrogs.util.paging.PaginationState
import kotlinx.datetime.LocalDate
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

private val TOP_BAR_SIZE = 56.dp
private val BOTTOM_BAR_SIZE = 80.dp

@Composable
fun HomeRoute(
    selectedMenu: BottomMenu,
    onSelectChange: (BottomMenu) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val navigator = LocalComposeMSNavigator.current
    val uiState by viewModel.collectAsState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var showJoinContainer by remember { mutableStateOf(false) }
    var showJoinErrorDialog by remember { mutableStateOf(false) }

    viewModel.collectSideEffect {
        when (it) {
            HomeSideEffect.NavigateToCreate -> navigator.navigate(Routes.Create)
            HomeSideEffect.NavigateToProfile -> navigator.navigate(Routes.Profile)
            is HomeSideEffect.NavigateToDetail -> navigator.navigate(Routes.Detail(it.id))
            is HomeSideEffect.NavigateToHomeDetail -> navigator.navigate(Routes.HomeDetail(it.homeDetailType))
            is HomeSideEffect.JoinSucceeded -> {
                showJoinContainer = false
                focusManager.clearFocus()
                keyboardController?.hide()
                navigator.navigate(Routes.Detail(it.id))
            }
            HomeSideEffect.ShowJoinErrorDialog -> showJoinErrorDialog = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        uiState.data?.let { data ->
            HomeScreen(
                data = data,
                isRefreshing = uiState.isLoading,
                onAction = viewModel::onAction,
                selectedMenu = selectedMenu,
                onSelectChange = onSelectChange,
                showJoinContainer = showJoinContainer,
                onJoinContainerVisibilityChange = { if (!showJoinErrorDialog) showJoinContainer = it },
            )
        }

        MSLoadingOverlay(visible = uiState.data != null && uiState.isLoading)
    }

    if (showJoinErrorDialog) {
        MSTitleDialog(
            title = "합류 실패",
            confirmText = "확인",
            cancelText = "닫기",
            onConfirm = { showJoinErrorDialog = false },
            onCancel = { showJoinErrorDialog = false },
            content = {
                Spacer(modifier = Modifier.height(8.dp))
                MSText(
                    text = "유효하지 않거나 만료된 초대 코드입니다",
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.dp,
                    color = MSTheme.color.greyG5
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    data: HomeData,
    isRefreshing: Boolean,
    onAction: (HomeAction) -> Unit,
    selectedMenu: BottomMenu,
    onSelectChange: (BottomMenu) -> Unit,
    showJoinContainer: Boolean,
    todayEpochDay: Long? = null,
    onJoinContainerVisibilityChange: (Boolean) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val imeHeight by remember { derivedStateOf { ime.getBottom(density) } }
    val showDim = expanded || showJoinContainer

    val menuList by remember {
        mutableStateOf(
            FabMenuList(
                listOf(
                    MSMenuFabModel("타임 캡슐 생성하기") {
                        expanded = false
                        onAction.invoke(HomeAction.CreateClicked)
                    },
                    MSMenuFabModel("참여코드로 합류하기") {
                        expanded = false
                        onJoinContainerVisibilityChange(true)
                    },
                )
            )
        )
    }

    val textFieldState = rememberTextFieldState()
    val pagerState = rememberPagerState(initialPage = selectedMenu.ordinal) { BottomMenu.entries.size }

    LaunchedEffect(imeHeight) {
        if (showJoinContainer && imeHeight == 0) {
            onJoinContainerVisibilityChange(false)
            expanded = false
        }
    }

    LaunchedEffect(selectedMenu) {
        pagerState.animateScrollToPage(selectedMenu.ordinal)
    }

    val lazyGridState = rememberLazyGridState()

    LoadNextPageEffect(
        scrollableState = lazyGridState,
        canLoadMore = data.opened.canLoadMore,
        onLoadNextPage = { onAction(HomeAction.NextOpenedPageRequested) },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MSTheme.color.white)
    ) {
        Box(modifier = Modifier.systemBarsPadding()) {
            HomeHeader(
                selectedMenu = selectedMenu,
                profileUrl = data.user?.profileImageUrl,
                navigateToProfile = { onAction.invoke(HomeAction.ProfileClicked) }
            )
            HorizontalPager(
                modifier = Modifier.padding(top = TOP_BAR_SIZE),
                state = pagerState,
                userScrollEnabled = false
            ) { page ->
                when (page) {
                    BottomMenu.HOME.ordinal -> {
                        if (data.buried.isEmpty() && data.beforeBuried.isEmpty()) {
                            HomeEmptyScreen(
                                modifier = Modifier
                                    .padding(bottom = BOTTOM_BAR_SIZE)
                                    .navigationBarsPadding(),
                                selectedMenu = BottomMenu.HOME
                            )
                        } else {
                            val refreshState = rememberPullToRefreshState()
                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                state = refreshState,
                                onRefresh = { onAction.invoke(HomeAction.RefreshHome) }
                            ) {
                                LazyVerticalGrid(
                                    modifier = Modifier.fillMaxSize(),
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy((-12).dp) // 줄기가 겹쳐지도록
                                ) {
                                    if (data.seasonBanner != null && data.seasonBanner.isValid) {
                                        maxLineItem {
                                            HomeRemindBanner(
                                                modifier = Modifier
                                                    .padding(top = 12.dp, start = 20.dp, end = 20.dp, bottom = 20.dp)
                                                    .noRippleClickable {
                                                        data.seasonBanner.capsuleId?.let {
                                                            onAction.invoke(HomeAction.RemindBannerClicked(it))
                                                        }
                                                    },
                                                title = data.seasonBanner.title,
                                                mainImageUrl = data.seasonBanner.mainImageUrl,
                                                content = data.seasonBanner.content
                                            )
                                        }
                                    }
                                    if (!data.unopenedBanner.isNullOrEmpty()) {
                                        maxLineItem {
                                            HomeOpenedBanner(
                                                modifier = Modifier.padding(
                                                    top = if (data.seasonBanner != null && data.seasonBanner.isValid) 0.dp else 20.dp
                                                ),
                                                unopenedList = UnopenedList(data.unopenedBanner),
                                                onClick = { onAction.invoke(HomeAction.TimeCapsuleClicked(it)) }
                                            )
                                        }
                                    }
                                    if (data.beforeBuried.isNotEmpty()) {
                                        maxLineItem {
                                            HomeSectionDivider(
                                                modifier = Modifier
                                                    .noRippleClickable {
                                                        onAction.invoke(
                                                            HomeAction.HomeDetailClicked(
                                                                HomeDetailType.BEFORE_BURIED
                                                            )
                                                        )
                                                    }
                                                    .padding(horizontal = (22.5).dp, vertical = 20.dp),
                                                sectionName = "타임 캡슐"
                                            )
                                        }
                                        itemsIndexed(data.beforeBuried) { index, item ->
                                            val isLastRow = index / 2 == data.beforeBuried.lastIndex / 2
                                            HomeSmallTicket(
                                                modifier = Modifier
                                                    .padding(
                                                        bottom = if (isLastRow) 0.dp else 16.dp
                                                    )
                                                    .noRippleClickable {
                                                        onAction.invoke(HomeAction.TimeCapsuleClicked(item.timeCapsuleId))
                                                    },
                                                dDayCount = item.openedAt?.toDdayCount(todayEpochDay),
                                                createdAt = item.createdAt.toYearMonthDay(),
                                                title = item.title,
                                                imageUrl = item.mainImageUrl,
                                                step = item.stage
                                            )
                                        }
                                    }
                                    // 만약 묻은 티켓이 없다면 하단에 공간 홛보
                                    if (data.buried.isEmpty()) {
                                        maxLineItem { Spacer(modifier = Modifier.height(112.dp)) }
                                    } else {
                                        maxLineItem {
                                            HomeSectionDivider(
                                                modifier = Modifier
                                                    .noRippleClickable {
                                                        onAction.invoke(
                                                            HomeAction.HomeDetailClicked(
                                                                HomeDetailType.BURIED
                                                            )
                                                        )
                                                    }
                                                    .padding(horizontal = (22.5).dp)
                                                    .padding(
                                                        // 만약 묻기전 티켓이 없다면 맨 위이므로 패딩 값이 없다
                                                        top = if (data.beforeBuried.isEmpty()) 0.dp else 40.dp,
                                                        bottom = 15.dp
                                                    ),
                                                sectionName = "묻은 타임 캡슐"
                                            )
                                        }
                                        itemsIndexed(data.buried) { index, item ->
                                            val isLastRow = index / 2 == data.buried.lastIndex / 2
                                            HomeSmallTicket(
                                                modifier = Modifier
                                                    .padding(
                                                        bottom = if (isLastRow) 0.dp else 16.dp
                                                    )
                                                    .noRippleClickable {
                                                        onAction.invoke(HomeAction.TimeCapsuleClicked(item.timeCapsuleId))
                                                    },
                                                dDayCount = item.openedAt?.toDdayCount(todayEpochDay),
                                                createdAt = item.createdAt.toYearMonthDay(),
                                                title = item.title,
                                                imageUrl = item.mainImageUrl,
                                                step = item.stage
                                            )
                                        }
                                        maxLineItem { Spacer(modifier = Modifier.height(112.dp)) }
                                    }
                                }
                            }
                        }
                    }
                    BottomMenu.OPENED.ordinal -> {
                        if (data.opened.items.isEmpty()) {
                            HomeEmptyScreen(
                                modifier = Modifier
                                    .padding(bottom = BOTTOM_BAR_SIZE)
                                    .navigationBarsPadding(),
                                selectedMenu = BottomMenu.OPENED
                            )
                        } else {
                            val refreshState = rememberPullToRefreshState()
                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                state = refreshState,
                                onRefresh = { onAction.invoke(HomeAction.RefreshOpened) }
                            ) {
                                LazyVerticalGrid(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp),
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(24.dp),
                                    contentPadding = PaddingValues(top = 20.dp, bottom = BOTTOM_BAR_SIZE)
                                ) {
                                    items(data.opened.items) {
                                        OpenedTicket(
                                            modifier = Modifier.noRippleClickable {
                                                onAction.invoke(
                                                    HomeAction.TimeCapsuleClicked(
                                                        it.timeCapsuleId
                                                    )
                                                )
                                            },
                                            title = it.title,
                                            createAt = it.createdAt.toYearMonthDay(),
                                            openedAt = it.openedAt.toYearMonthDay(),
                                            imageUrl = it.mainImageUrl
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        fun onDimClick() {
            expanded = false
            onJoinContainerVisibilityChange(false)
        }

        MSDim(
            modifier = Modifier
                .padding(bottom = 80.dp)
                .navigationBarsPadding(), // 하단바 영역 및 네비게이션 영역 침범 x
            visible = showDim,
            onDismiss = { onDimClick() }
        )
        HomeBottomBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedMenu = selectedMenu,
            showDim = showDim,
            fabMenuList = menuList,
            expanded = expanded,
            onSelectChange = onSelectChange,
            onExpandChange = { expanded = it },
            onClickDim = { onDimClick() }
        )
        HomeJoinContainer(
            isShow = showJoinContainer,
            textFieldState = textFieldState,
            onJoin = { onAction(HomeAction.JoinCodeSubmitted(textFieldState.text.toString())) },
            onCancel = { onJoinContainerVisibilityChange(false) }
        )
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    var selectedMenu by remember { mutableStateOf(BottomMenu.HOME) }
    var showJoinContainer by remember { mutableStateOf(false) }

    HomeScreen(
        data = HomeData(),
        isRefreshing = false,
        onAction = {},
        selectedMenu = selectedMenu,
        onSelectChange = { selectedMenu = it },
        showJoinContainer = showJoinContainer,
        onJoinContainerVisibilityChange = { showJoinContainer = it },
    )
}

// 오픈 예정 티켓이 하단 내비게이션에 가려지지 않도록 높이를 확보한다.
@Preview(showBackground = true, heightDp = 844)
@Composable
private fun HomeScreenTicketsPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        val tickets = homePreviewTickets(LocalContext.current.packageName)
        HomeScreen(
            data = HomeData(
                beforeBuried = tickets.filter { it.timeCapsuleStatus == TimeCapsuleStatus.BEFOREBURIED },
                buried = tickets.filter { it.timeCapsuleStatus == TimeCapsuleStatus.BURIED },
            ),
            isRefreshing = false,
            onAction = {},
            selectedMenu = BottomMenu.HOME,
            onSelectChange = {},
            showJoinContainer = false,
            todayEpochDay = LocalDate(2027, 8, 13).toEpochDays(),
            onJoinContainerVisibilityChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenOpenedPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        HomeScreen(
            data = HomeData(
                opened = PaginationState(
                    items = homePreviewTickets(LocalContext.current.packageName).map {
                        it.copy(openedAt = LocalDate(2026, 8, 20), timeCapsuleStatus = TimeCapsuleStatus.OPENED)
                    },
                    isLast = true,
                ),
            ),
            isRefreshing = false,
            onAction = {},
            selectedMenu = BottomMenu.OPENED,
            onSelectChange = {},
            showJoinContainer = false,
            onJoinContainerVisibilityChange = {},
        )
    }
}

internal fun homePreviewTickets(packageName: String): List<MyTimeCapsuleContent> {
    val photoUri = "android.resource://$packageName/${R.drawable.img_sample}"
    return listOf(
        MyTimeCapsuleContent(
            timeCapsuleId = 1L,
            title = "제주에서 보낸 여름",
            createdAt = LocalDate(2026, 6, 5),
            mainImageUrl = photoUri,
            timeCapsuleStatus = TimeCapsuleStatus.BEFOREBURIED,
            role = TimeCapsuleRole.HOST,
            stage = 1,
        ),
        MyTimeCapsuleContent(
            timeCapsuleId = 2L,
            title = "설악산 첫눈",
            openedAt = LocalDate(2027, 8, 20),
            createdAt = LocalDate(2025, 11, 29),
            mainImageUrl = photoUri,
            timeCapsuleStatus = TimeCapsuleStatus.BURIED,
            role = TimeCapsuleRole.CONTRIBUTOR,
            stage = 3,
        ),
    )
}
