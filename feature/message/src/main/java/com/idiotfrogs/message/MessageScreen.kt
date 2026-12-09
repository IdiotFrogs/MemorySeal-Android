package com.idiotfrogs.message

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.idiotfrogs.designsystem.component.MSDetailHeader
import com.idiotfrogs.designsystem.component.MSDim
import com.idiotfrogs.designsystem.component.MSLoadingOverlay
import com.idiotfrogs.designsystem.component.MSPlainTextField
import com.idiotfrogs.designsystem.component.MSTabBar
import com.idiotfrogs.designsystem.component.MSText
import com.idiotfrogs.designsystem.component.button.MSButton
import com.idiotfrogs.designsystem.component.photoviewer.MSPhotoViewerDialog
import com.idiotfrogs.designsystem.component.photoviewer.MSPhotoViewerUiModel
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.designsystem.util.noRippleClickable
import com.idiotfrogs.designsystem.util.rememberMultiPickerState
import com.idiotfrogs.designsystem.util.toSp
import com.idiotfrogs.designsystem.util.wavyStroke
import com.idiotfrogs.extension.toFile
import com.idiotfrogs.message.component.MessageCheckBox
import com.idiotfrogs.message.component.MessagePreviewBanner
import com.idiotfrogs.message.component.MessageSettingListItem
import com.idiotfrogs.model.timecapsule.MyCapsuleContentsData
import com.idiotfrogs.navigation.LocalComposeMSNavigator
import com.idiotfrogs.navigation.Routes
import com.idiotfrogs.resource.R
import com.skydoves.landscapist.glide.GlideImage
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun MessageRoute(
    capsuleId: Long,
    viewModel: MessageViewModel = hiltViewModel<MessageViewModel, MessageViewModel.Factory>(key = capsuleId.toString()) { it.create(capsuleId) },
) {
    val navigator = LocalComposeMSNavigator.current
    val uiState by viewModel.collectAsState()

    viewModel.collectSideEffect { event ->
        when (event) {
            MessageSideEffect.NavigateToBack -> navigator.popBackStack()
            is MessageSideEffect.NavigateToPreview -> navigator.navigate(Routes.Preview(event.id))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MessageScreen(
            data = uiState.data ?: MessageData(),
            onAction = viewModel::onAction,
        )

        MSLoadingOverlay(visible = uiState.data != null && uiState.isLoading)
    }
}

@Composable
fun MessageScreen(
    data: MessageData,
    onAction: (MessageAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(MessageTab.MESSAGE) }
    var isDeleteMode by rememberSaveable { mutableStateOf(false) }
    var showMessageInput by rememberSaveable { mutableStateOf(false) }
    var activeMessageId by rememberSaveable { mutableStateOf<Long?>(null) }
    var messageItems by remember { mutableStateOf(emptyList<MessageListItemUiModel>()) }
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var photoItems by remember { mutableStateOf(emptyList<PhotoListItemUiModel>()) }
    var photoViewer by remember { mutableStateOf<MSPhotoViewerUiModel?>(null) }

    val messageTextFieldState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val (pickedPhotoUris, launchPhotoPicker) = rememberMultiPickerState()
    val pagerState = rememberPagerState { MessageTab.entries.size }
    val canDelete = selectedIds.isNotEmpty()
    val activeMessageItem = messageItems.firstOrNull { it.contentId == activeMessageId }

    LaunchedEffect(data.contents) {
        messageItems = data.contents
            .filter { !it.content.isNullOrBlank() }
            .mapIndexed { index, item ->
                MessageListItemUiModel(
                    id = "message-${item.contentId}",
                    contentId = item.contentId,
                    title = "${MessageTab.MESSAGE.title} ${index + 1}",
                    description = item.content.orEmpty(),
                )
            }

        photoItems = data.contents
            .flatMap { content ->
                content.attachedFiles.orEmpty().map { file ->
                    PhotoListItemUiModel(
                        id = "photo-${file.id}",
                        contentId = content.contentId,
                        fileId = file.id,
                        imageModel = file.fileUrl,
                    )
                }
            }

        isDeleteMode = false
        showMessageInput = false
        activeMessageId = null
        selectedIds = emptySet()
    }

    fun closeMessageInput() {
        showMessageInput = false
        activeMessageId = null
        messageTextFieldState.clearText()
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun saveMessage() {
        val message = messageTextFieldState.text.toString()

        if (message.isBlank()) return

        activeMessageId?.let { contentId ->
            onAction(
                MessageAction.ContentModifySubmitted(
                    contentId = contentId,
                    content = message,
                )
            )
        } ?: onAction(
            MessageAction.ContentCreateSubmitted(
                content = message,
                files = emptyList(),
            )
        )

        closeMessageInput()
    }

    LaunchedEffect(currentTab) {
        isDeleteMode = false
        showMessageInput = false
        activeMessageId = null
        selectedIds = emptySet()
        pagerState.animateScrollToPage(currentTab.ordinal)
    }

    LaunchedEffect(pagerState.currentPage) {
        currentTab = MessageTab.entries[pagerState.currentPage]
    }

    LaunchedEffect(pickedPhotoUris) {
        if (pickedPhotoUris.isNotEmpty()) {
            val files = pickedPhotoUris.mapIndexedNotNull { index, uri ->
                uri.toFile(context, "photo-$index")
            }

            if (files.isNotEmpty()) {
                onAction(
                    MessageAction.ContentCreateSubmitted(
                        content = "",
                        files = files,
                    )
                )
            }
        }
    }

    LaunchedEffect(showMessageInput) {
        if (showMessageInput) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MSTheme.color.white),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            MSDetailHeader(
                title = "나의 추억 메시지",
                fontSize = 18.dp,
                titleColor = MSTheme.color.greyG5,
                lineHeight = 24.dp.toSp(),
                letterSpacing = 0.sp,
                navigateToBack = { onAction(MessageAction.BackClicked) },
                paddingValues = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Image(
                    modifier = Modifier
                        .size(24.dp)
                        .noRippleClickable {
                            isDeleteMode = true
                            selectedIds = emptySet()
                            activeMessageId = null
                        },
                    painter = painterResource(R.drawable.ic_trashcan),
                    contentDescription = "삭제",
                )
            }

            MSTabBar(
                tabs = MessageTab.entries.map { it.title },
                selectedIndex = currentTab.ordinal,
                onClick = { currentTab = MessageTab.entries[it] },
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val tab = MessageTab.entries[page]

                when (tab) {
                    MessageTab.MESSAGE -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 20.dp,
                                bottom = if (isDeleteMode) 96.dp else 88.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            item {
                                MessagePreviewBanner(
                                    imageRes = tab.bannerImageRes,
                                    title = tab.bannerTitle,
                                    description = tab.bannerDescription,
                                    onPreviewClick = { onAction(MessageAction.PreviewClicked) },
                                )
                            }

                            items(messageItems, key = { it.id }) { item ->
                                MessageSettingListItem(
                                    title = item.title,
                                    description = item.description,
                                    isDeleteMode = isDeleteMode,
                                    isSelected = item.id in selectedIds,
                                    onClick = {
                                        if (isDeleteMode) {
                                            selectedIds = selectedIds.toggle(item.id)
                                        } else {
                                            activeMessageId = item.contentId
                                        }
                                    },
                                )
                            }
                        }
                    }

                    MessageTab.PHOTO -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 20.dp,
                                bottom = if (isDeleteMode) 96.dp else 88.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                MessagePreviewBanner(
                                    imageRes = tab.bannerImageRes,
                                    title = tab.bannerTitle,
                                    description = tab.bannerDescription,
                                    onPreviewClick = { onAction(MessageAction.PreviewClicked) },
                                )
                            }

                            items(photoItems, key = { it.id }) { item ->
                                val isSelected = item.id in selectedIds

                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .then(
                                            if (isSelected) {
                                                Modifier.wavyStroke(
                                                    color = MSTheme.color.primaryNormal,
                                                    strokeWidth = 4.dp,
                                                    amplitude = 1.dp,
                                                    spacing = 2.dp,
                                                    clipContent = true,
                                                )
                                            } else { Modifier.clip(RoundedCornerShape(12.dp)) },
                                        )
                                        .noRippleClickable {
                                            if (isDeleteMode) {
                                                selectedIds = selectedIds.toggle(item.id)
                                            } else {
                                                val photos = photoItems
                                                val initialIndex = photos.indexOfFirst {
                                                    it.fileId == item.fileId
                                                }
                                                if (initialIndex >= 0) {
                                                    photoViewer = MSPhotoViewerUiModel(
                                                        authorNickname = data.myNickname,
                                                        imageUrls = photos.map { it.imageModel },
                                                        initialIndex = initialIndex,
                                                    )
                                                }
                                            }
                                        },
                                ) {
                                    GlideImage(
                                        modifier = Modifier.matchParentSize(),
                                        imageModel = { item.imageModel },
                                    )

                                    if (isDeleteMode) {
                                        MessageCheckBox(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(12.dp),
                                            isSelected = isSelected,
                                            unselectedBorderColor = MSTheme.color.white,
                                            onClick = { selectedIds = selectedIds.toggle(item.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isDeleteMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MSButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    onClick = {
                        isDeleteMode = false
                        selectedIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MSTheme.color.greyG1,
                    ),
                    pressColors = ButtonDefaults.buttonColors(
                        containerColor = MSTheme.color.greyG1,
                    ),
                    wavyStrokeColor = MSTheme.color.greyG1,
                ) {
                    MSText(
                        text = "취소",
                        fontSize = 16.dp,
                        color = MSTheme.color.greyG4,
                    )
                }
                MSButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = canDelete,
                    onClick = {
                        val contentIds = when (currentTab) {
                            MessageTab.MESSAGE -> messageItems
                                .filter { it.id in selectedIds }
                                .map { it.contentId }
                            MessageTab.PHOTO -> photoItems
                                .filter { it.id in selectedIds }
                                .map { it.contentId }
                                .distinct()
                        }
                        val fileIds = when (currentTab) {
                            MessageTab.MESSAGE -> emptyList()
                            MessageTab.PHOTO -> photoItems
                                .filter { it.id in selectedIds }
                                .map { it.fileId }
                        }

                        onAction(
                            MessageAction.ContentDeleteConfirmed(
                                contentIds = contentIds,
                                fileIds = fileIds,
                            )
                        )
                        selectedIds = emptySet()
                        isDeleteMode = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFED1E2F),
                        disabledContainerColor = Color(0xFFF3BBBB),
                    ),
                    pressColors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFED1E2F),
                        disabledContainerColor = Color(0xFFF3BBBB),
                    ),
                    wavyStrokeColor = if (canDelete) Color(0xFFED1E2F) else Color(0xFFF3BBBB),
                ) {
                    MSText(
                        text = "삭제",
                        fontSize = 16.dp,
                        color = if (canDelete) MSTheme.color.white else Color(0x59DA1B1B),
                    )
                }
            }
        } else if (!showMessageInput && activeMessageItem == null) {
            FloatingActionButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 24.dp)
                    .wavyStroke(
                        color = MSTheme.color.greyG5,
                        strokeWidth = 4.dp,
                        cornerRadius = 28.dp,
                        amplitude = 1.dp,
                        spacing = 2.dp,
                    )
                    .size(56.dp)
                    .padding(2.dp)
                    .dropShadow(
                        shape = CircleShape,
                        shadow = Shadow(
                            radius = 8.dp,
                            color = MSTheme.color.black,
                            spread = 0.dp,
                            offset = DpOffset(x = 0.dp, y = 4.dp),
                            alpha = 0.25f,
                        ),
                    ),
                shape = CircleShape,
                containerColor = MSTheme.color.greyG5,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp,
                ),
                onClick = {
                    when (currentTab) {
                        MessageTab.MESSAGE -> {
                            activeMessageId = null
                            messageTextFieldState.clearText()
                            showMessageInput = true
                        }
                        MessageTab.PHOTO -> launchPhotoPicker()
                    }
                },
            ) {
                Image(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = "추억 메시지 추가",
                )
            }
        }

        if (activeMessageItem != null && !showMessageInput) {
            MSDim(
                visible = true,
                onDismiss = { activeMessageId = null },
            )

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
                    .wavyStroke(
                        color = MSTheme.color.white,
                        fillColor = MSTheme.color.white,
                        strokeWidth = 4.dp,
                        contentPadding = 16.dp,
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        modifier = Modifier
                            .size(24.dp)
                            .noRippleClickable {
                                messageTextFieldState.setTextAndPlaceCursorAtEnd(activeMessageItem.description)
                                showMessageInput = true
                            },
                        painter = painterResource(R.drawable.img_message_edit),
                        contentDescription = "메시지 수정",
                    )
                    Spacer(Modifier.weight(1f))
                    Image(
                        modifier = Modifier
                            .size(24.dp)
                            .noRippleClickable {
                                activeMessageId = null
                            },
                        painter = painterResource(R.drawable.img_cancel),
                        contentDescription = "닫기",
                    )
                }

                Spacer(Modifier.height(16.dp))

                MSText(
                    text = activeMessageItem.description,
                    fontWeight = FontWeight.Normal,
                    color = MSTheme.color.greyG5,
                )
            }
        }

        if (showMessageInput) {
            val canSave = messageTextFieldState.text.isNotBlank()

            MSDim(
                visible = true,
                onDismiss = { closeMessageInput() },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        color = MSTheme.color.white,
                        shape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp,
                        ),
                    )
                    .height(370.dp)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MSText(
                        text = "메시지",
                        color = MSTheme.color.greyG5,
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .noRippleClickable { closeMessageInput() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        MSText(
                            text = "취소",
                            color = MSTheme.color.greyG3,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                color = MSTheme.color.primaryLight,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .then(
                                if (canSave) {
                                    Modifier.noRippleClickable { saveMessage() }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        MSText(
                            text = "저장",
                            color = if (canSave) {
                                MSTheme.color.primaryDark
                            } else {
                                Color(0xFF84B591)
                            },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                MSPlainTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .focusRequester(focusRequester),
                    hint = "공유하고 싶은 메시지를 작성해보세요!",
                    textFieldState = messageTextFieldState,
                )
            }
        }
    }

    photoViewer?.let { viewer ->
        key(viewer) {
            MSPhotoViewerDialog(
                viewer = viewer,
                onDismiss = { photoViewer = null },
            )
        }
    }
}

private enum class MessageTab(
    val title: String,
    val bannerImageRes: Int,
    val bannerTitle: String,
    val bannerDescription: String,
) {
    MESSAGE(
        title = "메시지",
        bannerImageRes = R.drawable.img_message_banner,
        bannerTitle = "메시지",
        bannerDescription = "메시지로 추억을 남겨보세요.",
    ),
    PHOTO(
        title = "사진",
        bannerImageRes = R.drawable.img_photo_banner,
        bannerTitle = "사진",
        bannerDescription = "사진으로 추억을 남겨보세요.",
    ),
}

private data class MessageListItemUiModel(
    val id: String,
    val contentId: Long,
    val title: String,
    val description: String,
)

private data class PhotoListItemUiModel(
    val id: String,
    val contentId: Long,
    val fileId: Long,
    val imageModel: String,
)

private fun Set<String>.toggle(id: String): Set<String> =
    if (id in this) this - id else this + id

@Preview
@Composable
fun MessageScreenPreview() {
    MessageScreen(
        data = MessageData(),
        onAction = {},
    )
}

@Preview
@Composable
private fun MessageScreenPopulatedPreview() {
    val data = MessageData(
        contents = listOf(
            MyCapsuleContentsData(
                contentId = 1,
                content = "비 오는 날 함께 걸었던 골목을 기억해.",
                attachedFiles = emptyList(),
            ),
            MyCapsuleContentsData(
                contentId = 2,
                content = "다음에 만나면 여기서 또 사진 찍자!",
                attachedFiles = emptyList(),
            ),
        ),
    )
    MessageScreen(data = data, onAction = {})
}
