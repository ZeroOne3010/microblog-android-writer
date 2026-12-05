package io.github.zeroone3010.yablogwriter.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.text.Spanned
import android.text.style.URLSpan
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import io.github.zeroone3010.yablogwriter.domain.AiReviewPromptType
import io.github.zeroone3010.yablogwriter.domain.AppUiState
import io.github.zeroone3010.yablogwriter.domain.DraftStatus
import io.github.zeroone3010.yablogwriter.domain.SettingsState
import io.github.zeroone3010.yablogwriter.domain.ImageUploadItem
import io.github.zeroone3010.yablogwriter.domain.LinkDialogState
import io.github.zeroone3010.yablogwriter.domain.UploadStatus
import io.github.zeroone3010.yablogwriter.ui.AppViewModel
import io.github.zeroone3010.yablogwriter.ui.theme.destructiveButtonColors
import io.github.zeroone3010.yablogwriter.ui.editor.LinkInsertionRequest
import io.github.zeroone3010.yablogwriter.ui.editor.autoLinkInsertionRequest
import io.github.zeroone3010.yablogwriter.ui.editor.insertInlineAtSelection
import io.github.zeroone3010.yablogwriter.ui.editor.insertLinkTemplate
import io.github.zeroone3010.yablogwriter.ui.editor.insertWebmentionLinkTemplate
import io.github.zeroone3010.yablogwriter.ui.editor.prefixSelectedLines
import io.github.zeroone3010.yablogwriter.ui.editor.markdownFromHtmlClipboard
import io.github.zeroone3010.yablogwriter.ui.editor.removeAllMoreTags
import io.github.zeroone3010.yablogwriter.ui.editor.replacePastedPlainTextWithMarkdown
import io.github.zeroone3010.yablogwriter.ui.editor.youtubeEmbedHtml
import io.github.zeroone3010.yablogwriter.ui.editor.insertYoutubeEmbed
import io.github.zeroone3010.yablogwriter.ui.editor.wrapInCodeBlock
import io.github.zeroone3010.yablogwriter.ui.editor.wrapSelectionWithMarkup

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ComposeScreen(
    uiState: AppUiState,
    vm: AppViewModel,
    onRequireAuth: () -> Unit,
    onFocusModeChange: (Boolean) -> Unit = {}
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var editorValue by remember(uiState.selectedDraft.id) {
        mutableStateOf(TextFieldValue(uiState.selectedDraft.body, TextRange(uiState.selectedDraft.body.length)))
    }

    val pickSinglePhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.queueImages(listOf(it.toString())) }
    }


    LaunchedEffect(uiState.selectedDraft.id, uiState.selectedDraft.body) {
        if (editorValue.text != uiState.selectedDraft.body) {
            val cursor = editorValue.selection.end.coerceAtMost(uiState.selectedDraft.body.length)
            editorValue = TextFieldValue(uiState.selectedDraft.body, TextRange(cursor))
        }
    }

    val aiReviewOutputRequester = remember { BringIntoViewRequester() }
    var aiSuggestionsExpanded by remember(uiState.selectedDraft.id) { mutableStateOf(false) }

    LaunchedEffect(uiState.aiReviewInProgress) {
        if (uiState.aiReviewInProgress) {
            aiSuggestionsExpanded = true
            aiReviewOutputRequester.bringIntoView()
        }
    }

    val scrollState = rememberScrollState()
    var showStickyFormattingToolbar by remember { mutableStateOf(false) }
    var contentTopInWindow by remember { mutableStateOf(0f) }
    var focusModeEnabled by remember { mutableStateOf(false) }
    var focusEditorExpanded by remember { mutableStateOf(false) }
    var richPasteArmed by remember { mutableStateOf(false) }
    var youtubePaste by remember(uiState.selectedDraft.id) { mutableStateOf<YoutubePasteRequest?>(null) }
    fun offerYoutubeEmbed(value: TextFieldValue, clipboardText: String?, fromLinkButton: Boolean): Boolean {
        if (!value.selection.collapsed || clipboardText == null) return false
        val html = youtubeEmbedHtml(clipboardText) ?: return false
        youtubePaste = YoutubePasteRequest(value, clipboardText, html, fromLinkButton)
        return true
    }
    fun applyMutation(mutation: io.github.zeroone3010.yablogwriter.ui.editor.EditorMutation) {
        editorValue = TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd))
        vm.editBody(mutation.text)
    }
    val richPasteTextToolbar = rememberRichPasteTextToolbar {
        val handled = offerYoutubeEmbed(editorValue, clipboardManager.getText()?.text, false)
        richPasteArmed = !handled
        handled
    }

    youtubePaste?.let { request ->
        AlertDialog(
            onDismissRequest = { youtubePaste = null },
            title = { Text("Embed YouTube video?") },
            text = { Text("Insert an embedded video player instead of the YouTube link?") },
            confirmButton = {
                TextButton(onClick = {
                    youtubePaste = null
                    if (editorValue.text == request.value.text) {
                        applyMutation(insertYoutubeEmbed(editorValue.text, request.value.selection.start, request.html))
                    }
                }) { Text("Embed video") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { youtubePaste = null }) { Text("Cancel") }
                    TextButton(onClick = {
                        youtubePaste = null
                        if (editorValue.text == request.value.text) {
                            if (request.fromLinkButton) {
                                vm.requestLinkInsertion(
                                    body = editorValue.text,
                                    selectionStart = request.value.selection.start,
                                    selectionEnd = request.value.selection.end,
                                    clipboardText = request.url
                                )
                            } else {
                                applyMutation(insertInlineAtSelection(
                                    editorValue.text, request.value.selection.start,
                                    request.value.selection.end, request.url
                                ))
                            }
                        }
                    }) { Text(if (request.fromLinkButton) "Insert link" else "Paste URL") }
                }
            }
        )
    }

    LaunchedEffect(focusModeEnabled) {
        onFocusModeChange(focusModeEnabled)
        if (focusModeEnabled) {
            focusEditorExpanded = false
            delay(150)
            focusEditorExpanded = true
        } else {
            focusEditorExpanded = false
        }
    }
    DisposableEffect(Unit) {
        onDispose { onFocusModeChange(false) }
    }

    BackHandler(enabled = focusModeEnabled) { focusModeEnabled = false }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    contentTopInWindow = coordinates.positionInWindow().y
                }
                .then(if (focusModeEnabled) Modifier else Modifier.verticalScroll(scrollState))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        AnimatedVisibility(
            visible = !focusModeEnabled,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(150))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!uiState.auth.isAuthenticated) {
                    Text("Sign in is required for publish/upload actions.")
                    OutlinedButton(onClick = onRequireAuth) { Text("Go to account settings") }
                }
                OutlinedTextField(
                    value = uiState.selectedDraft.title,
                    onValueChange = vm::editTitle,
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )

                val categories = if (uiState.blogCategories.isNotEmpty()) {
                    uiState.blogCategories
                } else {
                    uiState.categoryHistory
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Categories")
                        TextButton(onClick = vm::refreshBlogCategories, enabled = uiState.auth.isAuthenticated && !uiState.blogCategoriesLoading) {
                            Text(if (uiState.blogCategoriesLoading) "Loading..." else "Refresh")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { category ->
                            FilterChip(
                                selected = uiState.selectedDraft.categories.contains(category),
                                onClick = { vm.toggleCategory(category) },
                                label = { Text(category) }
                            )
                        }
                    }
                    if (categories.isEmpty()) {
                        Text(
                            if (uiState.auth.isAuthenticated) "No existing categories returned by Micropub config."
                            else "Sign in to load categories from your Micro.blog."
                        )
                    }
                }
            }
        }

            if (uiState.previewMode && !focusModeEnabled) {
            Text("Preview")
            Divider()
            Text(uiState.selectedDraft.body)
        } else {
            AnimatedVisibility(
                visible = !focusModeEnabled,
                enter = fadeIn(tween(220)) + expandVertically(animationSpec = tween(260), expandFrom = Alignment.Top),
                exit = fadeOut(tween(150)) + shrinkVertically(animationSpec = tween(150), shrinkTowards = Alignment.Top)
            ) {
                Box(
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        showStickyFormattingToolbar = coordinates.positionInWindow().y < contentTopInWindow
                    }
                ) {
                    EditorFormattingToolbar(
                    editorValue = editorValue, clipboardManager = clipboardManager, vm = vm,
                    onYoutubeLink = { offerYoutubeEmbed(editorValue, it, true) }
                ) {
                        editorValue = it
                    }
                }
            }

            CompositionLocalProvider(LocalTextToolbar provides richPasteTextToolbar) {
                OutlinedTextField(
                    value = editorValue,
                    onValueChange = { newValue ->
                        val shouldApplyRichPaste = richPasteArmed
                        richPasteArmed = false
                        val richPaste = if (shouldApplyRichPaste) richClipboardMarkdown(context) else null
                        val pasteMutation = replacePastedPlainTextWithMarkdown(
                            previousText = editorValue.text,
                            newText = newValue.text,
                            clipboardPlainText = richPaste?.plainText,
                            clipboardMarkdownText = richPaste?.markdownText,
                            isPasteAction = shouldApplyRichPaste
                        )
                        val resolvedValue = if (pasteMutation != null) {
                            TextFieldValue(pasteMutation.text, TextRange(pasteMutation.selectionStart, pasteMutation.selectionEnd))
                        } else {
                            newValue
                        }
                        editorValue = resolvedValue
                        vm.editBody(resolvedValue.text)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusEditorExpanded) Modifier.height(0.dp).weight(1f) else Modifier)
                        .onPreviewKeyEvent { event ->
                            if (event.isPasteShortcut()) {
                                val handled = offerYoutubeEmbed(editorValue, clipboardManager.getText()?.text, false)
                                richPasteArmed = !handled
                                handled
                            } else false
                        }
                        .animateContentSize(animationSpec = tween(100)),
                    minLines = 12,
                    label = { Text(if (focusModeEnabled) uiState.selectedDraft.title.ifBlank { "Untitled draft" } else "Markdown") }
                )
            }
        }

        LinkInsertionDialog(
            dialogState = uiState.linkDialogState,
            onDismiss = vm::dismissLinkDialog,
            onInsert = { state, url ->
                val mutation = insertLinkTemplate(
                    editorValue.text,
                    LinkInsertionRequest(
                        selectionStart = state.selectionStart,
                        selectionEnd = state.selectionEnd,
                        selectedText = state.selectedText,
                        initialUrl = state.initialUrl
                    ),
                    url
                )
                val resolvedMutation = if (state.asWebmention) {
                    insertWebmentionLinkTemplate(
                        editorValue.text,
                        LinkInsertionRequest(
                            selectionStart = state.selectionStart,
                            selectionEnd = state.selectionEnd,
                            selectedText = state.selectedText,
                            initialUrl = state.initialUrl
                        ),
                        url
                    )
                } else mutation
                editorValue = TextFieldValue(resolvedMutation.text, TextRange(resolvedMutation.selectionStart, resolvedMutation.selectionEnd))
                vm.editBody(resolvedMutation.text)
                vm.dismissLinkDialog()
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (focusModeEnabled) Arrangement.End else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!focusModeEnabled) {
                Text(
                    text = "Words: ${uiState.markdownWordCount} • Reading time: ${uiState.readingTimeMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp
                )
            }
            TextButton(
                onClick = { focusModeEnabled = !focusModeEnabled },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) {
                Text(if (focusModeEnabled) "End focus mode" else "Focus Mode")
            }
        }

        AnimatedVisibility(visible = !focusModeEnabled, enter = fadeIn(tween(240)), exit = fadeOut(tween(160))) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Image upload")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            pickSinglePhoto.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Pick photo") }
                }

                ImageUploadQueue(
                    queue = uiState.imageUploadQueue,
                    onAltTextChange = vm::updateUploadAltText,
                    onRemove = vm::removeUploadItem
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = vm::uploadQueuedImages,
                        enabled = uiState.auth.isAuthenticated && uiState.imageUploadQueue.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Upload image") }
                    TextButton(
                        onClick = vm::insertUploadedImagesMarkdown,
                        enabled = uiState.imageUploadQueue.any { it.status == UploadStatus.SUCCEEDED },
                        modifier = Modifier.weight(1f)
                    ) { Text("Insert uploaded markdown") }
                }
            }
        }
        }

        val aiReviewAvailable = uiState.settings.aiEnabled && uiState.settings.aiApiKey.isNotBlank()
        var showAiDialog by remember { mutableStateOf(false) }
        var postActionsExpanded by remember { mutableStateOf(false) }
        AnimatedVisibility(visible = !focusModeEnabled, enter = fadeIn(tween(220)), exit = fadeOut(tween(160))) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box {
                    TextButton(onClick = { postActionsExpanded = true }, modifier = Modifier.size(48.dp)) {
                        if (uiState.aiReviewInProgress) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Post actions")
                        }
                    }
                    DropdownMenu(
                        expanded = postActionsExpanded,
                        onDismissRequest = { postActionsExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("AI review") },
                            enabled = aiReviewAvailable && !uiState.aiReviewInProgress,
                            onClick = {
                                postActionsExpanded = false
                                showAiDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share post") },
                            onClick = {
                                postActionsExpanded = false
                                sharePost(context, uiState.selectedDraft.title, uiState.selectedDraft.body)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy post") },
                            onClick = {
                                postActionsExpanded = false
                                clipboardManager.setText(AnnotatedString(uiState.selectedDraft.body))
                                Toast.makeText(context, "Post copied", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
                val publishButtonLabel = if (uiState.selectedDraft.status == DraftStatus.PUBLISHED && !uiState.selectedDraft.postId.isNullOrBlank()) {
                    "Publish edit"
                } else {
                    "Publish"
                }
                Button(onClick = vm::publishPost, enabled = uiState.auth.isAuthenticated, modifier = Modifier.weight(1f)) { Text(publishButtonLabel) }
            }
        }

        if (showAiDialog) {
            AiReviewPromptDialog(
                onDismiss = { showAiDialog = false },
                initialPromptType = uiState.settings.aiSelectedPromptType,
                settings = uiState.settings,
                customPromptInitial = uiState.settings.aiCustomPrompt,
                customModelInitial = uiState.settings.aiCustomModel,
                onRun = { promptType, customPrompt, customModel ->
                    vm.runAiReview(promptType, customPrompt, customModel)
                    showAiDialog = false
                }
            )
        }

        if (!focusModeEnabled && (uiState.aiReviewInProgress || uiState.aiReviewOutput.isNotBlank())) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI suggestions")
                        TextButton(onClick = { aiSuggestionsExpanded = !aiSuggestionsExpanded }) {
                            Text(if (aiSuggestionsExpanded) "Hide" else "Show")
                        }
                    }
                    AnimatedVisibility(visible = aiSuggestionsExpanded) {
                        OutlinedTextField(
                            value = if (uiState.aiReviewInProgress && uiState.aiReviewOutput.isBlank()) "Running AI review..." else uiState.aiReviewOutput,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp).bringIntoViewRequester(aiReviewOutputRequester),
                            minLines = 8,
                            maxLines = 20
                        )
                    }
                }
            }
        }
    }
        if (!focusModeEnabled && !uiState.previewMode && showStickyFormattingToolbar) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                EditorFormattingToolbar(
                    editorValue = editorValue, clipboardManager = clipboardManager, vm = vm,
                    onYoutubeLink = { offerYoutubeEmbed(editorValue, it, true) }
                ) {
                    editorValue = it
                }
            }
        }
    }
}


@Composable
private fun rememberRichPasteTextToolbar(onPasteRequested: () -> Boolean): TextToolbar {
    val delegate = LocalTextToolbar.current
    val currentOnPasteRequested by rememberUpdatedState(onPasteRequested)
    return remember(delegate) {
        object : TextToolbar {
            override val status: TextToolbarStatus
                get() = delegate.status

            override fun showMenu(
                rect: Rect,
                onCopyRequested: (() -> Unit)?,
                onPasteRequested: (() -> Unit)?,
                onCutRequested: (() -> Unit)?,
                onSelectAllRequested: (() -> Unit)?
            ) {
                delegate.showMenu(
                    rect = rect,
                    onCopyRequested = onCopyRequested,
                    onPasteRequested = onPasteRequested?.let { paste ->
                        {
                            if (currentOnPasteRequested()) delegate.hide() else paste()
                        }
                    },
                    onCutRequested = onCutRequested,
                    onSelectAllRequested = onSelectAllRequested
                )
            }

            override fun hide() {
                delegate.hide()
            }
        }
    }
}

private fun KeyEvent.isPasteShortcut(): Boolean =
    type == KeyEventType.KeyDown && ((isCtrlPressed && key == Key.V) || (isShiftPressed && key == Key.Insert))

private data class YoutubePasteRequest(
    val value: TextFieldValue,
    val url: String,
    val html: String,
    val fromLinkButton: Boolean
)

private data class RichClipboardMarkdown(
    val plainText: String,
    val markdownText: String
)

private fun richClipboardMarkdown(context: Context): RichClipboardMarkdown? {
    val systemClipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = systemClipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null

    val item = clip.getItemAt(0)
    val plainText = item.text?.toString() ?: item.coerceToText(context)?.toString() ?: return null
    val styledText = item.text ?: item.coerceToStyledText(context)
    val markdownText = item.htmlText?.let { markdownFromHtmlClipboard(it, plainText) }
        ?: (styledText as? Spanned)?.let(::markdownFromUrlSpans)
        ?: return null
    return RichClipboardMarkdown(plainText, markdownText)
}

private fun markdownFromUrlSpans(spanned: Spanned): String? {
    val plainText = spanned.toString()
    val markdown = buildString {
        var cursor = 0
        spanned.getSpans(0, spanned.length, URLSpan::class.java)
            .sortedBy { spanned.getSpanStart(it) }
            .forEach { span ->
                val start = spanned.getSpanStart(span).coerceIn(0, plainText.length)
                val end = spanned.getSpanEnd(span).coerceIn(0, plainText.length)
                if (start < cursor || start >= end) return@forEach

                append(plainText.substring(cursor, start))
                append("[")
                append(plainText.substring(start, end).replace("\\", "\\\\").replace("]", "\\]"))
                append("](")
                append(span.url.replace(")", "%29"))
                append(")")
                cursor = end
            }
        append(plainText.substring(cursor))
    }
    return markdown.takeIf { it != plainText }
}

private fun sharePost(context: Context, title: String, body: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
        if (title.isNotBlank()) {
            putExtra(Intent.EXTRA_TITLE, title)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share post"))
}

@Composable
private fun EditorFormattingToolbar(
    editorValue: TextFieldValue,
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
    vm: AppViewModel,
    onYoutubeLink: (String?) -> Boolean,
    onEditorValueChange: (TextFieldValue) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SuggestionChip(onClick = {
            val mutation = prefixSelectedLines(editorValue.text, editorValue.selection.start, editorValue.selection.end, "# ")
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
            vm.editBody(mutation.text)
        }, label = { Text("H1") })
        SuggestionChip(onClick = {
            val mutation = prefixSelectedLines(editorValue.text, editorValue.selection.start, editorValue.selection.end, "## ")
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
            vm.editBody(mutation.text)
        }, label = { Text("H2") })
        SuggestionChip(onClick = {
            val mutation = wrapSelectionWithMarkup(
                editorValue.text,
                editorValue.selection.start,
                editorValue.selection.end,
                "**",
                "bold text"
            )
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
            vm.editBody(mutation.text)
        }, label = { Text("B") })
        SuggestionChip(onClick = {
            val mutation = wrapSelectionWithMarkup(
                editorValue.text,
                editorValue.selection.start,
                editorValue.selection.end,
                "_",
                "italic text"
            )
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
            vm.editBody(mutation.text)
        }, label = { Text("I") })
        IconButton(onClick = {
            if (onYoutubeLink(clipboardManager.getText()?.text)) return@IconButton
            val auto = autoLinkInsertionRequest(editorValue.text, editorValue.selection.start, editorValue.selection.end, clipboardManager.getText()?.text)
            if (auto != null) {
                val mutation = insertLinkTemplate(editorValue.text, auto.first, auto.second)
                onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
                vm.editBody(mutation.text)
            } else {
                vm.requestLinkInsertion(
                    body = editorValue.text,
                    selectionStart = editorValue.selection.start,
                    selectionEnd = editorValue.selection.end,
                    clipboardText = clipboardManager.getText()?.text
                )
            }
        }) { Icon(Icons.Outlined.Link, contentDescription = "Insert link") }
        IconButton(onClick = {
            val mutation = insertInlineAtSelection(
                editorValue.text,
                editorValue.selection.start,
                editorValue.selection.end,
                "![alt text](https://)"
            )
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart)))
            vm.editBody(mutation.text)
        }) { Icon(Icons.Outlined.Image, contentDescription = "Insert image") }
        IconButton(onClick = {
            val mutation = wrapInCodeBlock(editorValue.text, editorValue.selection.start, editorValue.selection.end)
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
            vm.editBody(mutation.text)
        }) { Icon(Icons.Outlined.Code, contentDescription = "Wrap in code block") }
        IconButton(onClick = {
            val mutation = prefixSelectedLines(editorValue.text, editorValue.selection.start, editorValue.selection.end, "> ")
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
            vm.editBody(mutation.text)
        }) { Icon(Icons.Outlined.FormatQuote, contentDescription = "Quote") }
        SuggestionChip(onClick = {
            val auto = autoLinkInsertionRequest(editorValue.text, editorValue.selection.start, editorValue.selection.end, clipboardManager.getText()?.text)
            if (auto != null) {
                val mutation = insertWebmentionLinkTemplate(editorValue.text, auto.first, auto.second)
                onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart, mutation.selectionEnd)))
                vm.editBody(mutation.text)
            } else {
                vm.requestLinkInsertion(
                    body = editorValue.text,
                    selectionStart = editorValue.selection.start,
                    selectionEnd = editorValue.selection.end,
                    clipboardText = clipboardManager.getText()?.text,
                    asWebmention = true
                )
            }
        }, label = { Text("Webmention") })
        SuggestionChip(onClick = {
            val originalText = editorValue.text
            val strippedText = removeAllMoreTags(originalText)
            val moreTag = "<!--more-->"
            val removedBeforeSelectionStart = Regex(Regex.escape(moreTag))
                .findAll(originalText.substring(0, editorValue.selection.start.coerceIn(0, originalText.length)))
                .count() * moreTag.length
            val removedBeforeSelectionEnd = Regex(Regex.escape(moreTag))
                .findAll(originalText.substring(0, editorValue.selection.end.coerceIn(0, originalText.length)))
                .count() * moreTag.length
            val rebasedSelectionStart = (editorValue.selection.start - removedBeforeSelectionStart).coerceIn(0, strippedText.length)
            val rebasedSelectionEnd = (editorValue.selection.end - removedBeforeSelectionEnd).coerceIn(0, strippedText.length)
            val mutation = insertInlineAtSelection(
                strippedText,
                rebasedSelectionStart,
                rebasedSelectionEnd,
                moreTag
            )
            onEditorValueChange(TextFieldValue(mutation.text, TextRange(mutation.selectionStart)))
            vm.editBody(mutation.text)
        }, label = { Text("<!--more-->") })
    }
}

@Composable
private fun AiReviewPromptDialog(
    onDismiss: () -> Unit,
    initialPromptType: AiReviewPromptType,
    settings: SettingsState,
    customPromptInitial: String,
    customModelInitial: String,
    onRun: (AiReviewPromptType, String?, String?) -> Unit
) {
    var selected by remember { mutableStateOf(initialPromptType) }
    var customPrompt by remember { mutableStateOf(customPromptInitial) }
    var customModel by remember { mutableStateOf(customModelInitial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose AI review mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PromptOption("Idea", "Flesh out ideas and structure", selected == AiReviewPromptType.IDEA) { selected = AiReviewPromptType.IDEA }
                PromptOption("First draft", "Feedback on clarity and flow", selected == AiReviewPromptType.DRAFT) { selected = AiReviewPromptType.DRAFT }
                PromptOption("Final pass", "Fast style/grammar check before publish", selected == AiReviewPromptType.FINAL) { selected = AiReviewPromptType.FINAL }
                PromptOption("Custom", "Use your own prompt and model", selected == AiReviewPromptType.CUSTOM) { selected = AiReviewPromptType.CUSTOM }
                val selectedModel = when (selected) {
                    AiReviewPromptType.IDEA -> settings.aiIdeaModel
                    AiReviewPromptType.DRAFT -> settings.aiDraftModel
                    AiReviewPromptType.FINAL -> settings.aiFinalModel
                    AiReviewPromptType.CUSTOM -> customModel
                }
                val selectedPrompt = when (selected) {
                    AiReviewPromptType.IDEA -> settings.aiIdeaPrompt
                    AiReviewPromptType.DRAFT -> settings.aiDraftPrompt
                    AiReviewPromptType.FINAL -> settings.aiFinalPrompt
                    AiReviewPromptType.CUSTOM -> customPrompt
                }

                OutlinedTextField(
                    value = selectedModel,
                    onValueChange = { if (selected == AiReviewPromptType.CUSTOM) customModel = it },
                    readOnly = selected != AiReviewPromptType.CUSTOM,
                    label = { Text("Model") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = selectedPrompt,
                    onValueChange = { if (selected == AiReviewPromptType.CUSTOM) customPrompt = it },
                    readOnly = selected != AiReviewPromptType.CUSTOM,
                    label = { Text("Prompt ({title}, {contents})") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onRun(selected, customPrompt, customModel) }) { Text("Run") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PromptOption(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(selected = selected, onClick = null)
        Column { Text(title); Text(description, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun ImageUploadQueue(
    queue: List<ImageUploadItem>,
    onAltTextChange: (String, String) -> Unit,
    onRemove: (String) -> Unit
) {
    if (queue.isEmpty()) {
        Text("No image selected.")
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        queue.forEach { item ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.localUri,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = item.altText,
                        onValueChange = { onAltTextChange(item.id, it) },
                        label = { Text("Alt text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (item.status) {
                        UploadStatus.UPLOADING -> {
                            LinearProgressIndicator(progress = item.progressPercent / 100f, modifier = Modifier.fillMaxWidth())
                            Text("Uploading ${item.progressPercent}%")
                        }

                        UploadStatus.SUCCEEDED -> Text("Uploaded: ${item.uploadedUrl.orEmpty()}")
                        UploadStatus.FAILED -> Text("Error: ${item.errorMessage.orEmpty()}")
                        UploadStatus.QUEUED -> Text("Selected")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { onRemove(item.id) },
                            colors = destructiveButtonColors()
                        ) { Text("Remove") }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkInsertionDialog(
    dialogState: LinkDialogState?,
    onDismiss: () -> Unit,
    onInsert: (LinkDialogState, String) -> Unit
) {
    if (dialogState == null) return

    var url by remember(dialogState) { mutableStateOf(dialogState.initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dialogState.selectedText.isNotBlank()) {
                    Text("Link text: ${dialogState.selectedText}")
                }
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(dialogState, url) }, enabled = url.isNotBlank()) {
                Text("Insert")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
