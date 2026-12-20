package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.AiChatUiState
import com.example.ai.AiGeneratorUiState
import com.example.ai.ChatBubble
import com.example.ai.GeminiAssistantViewModel
import com.example.ai.GeneratedFlashcardDraft
import com.example.ai.GeneratedQuizDraft
import com.example.data.AccountRole
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

@Composable
fun GeminiAssistantScreen(
  role: AccountRole,
  onBack: () -> Unit,
  onSaveQuizQuestion: (GeneratedQuizDraft) -> Unit = {},
  onSaveFlashcard: (GeneratedFlashcardDraft) -> Unit = {},
) {
  BackHandler(onBack = onBack)

  val aiVm: GeminiAssistantViewModel = viewModel(
    key = "gemini_${role.firestoreRole}",
    factory = viewModelFactory {
      initializer { GeminiAssistantViewModel(role) }
    },
  )

  var selectedMode by remember { mutableIntStateOf(0) }
  val messages by aiVm.messages.collectAsStateWithLifecycle()
  val chatState by aiVm.chatState.collectAsStateWithLifecycle()
  val quizState by aiVm.quizState.collectAsStateWithLifecycle()
  val flashcardState by aiVm.flashcardState.collectAsStateWithLifecycle()

  val accentPrimary = if (role == AccountRole.TEACHER) RoyalBlue else EmeraldSuccess

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .imePadding(),
  ) {
    // Gradient Header
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = if (role == AccountRole.TEACHER) {
              listOf(RoyalBlueDark, RoyalBlue, AzureBright)
            } else {
              listOf(Color(0xFF065A43), EmeraldSuccess, RoyalBlue)
            }
          )
        )
        .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("ai_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = Color.White,
          )
        }
        Surface(
          shape = CircleShape,
          color = BrightGold.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.6f)),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = BrightGold,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.ai_assistant_title),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = stringResource(
              if (role == AccountRole.TEACHER) {
                R.string.ai_assistant_subtitle_teacher
              } else {
                R.string.ai_assistant_subtitle_student
              }
            ),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.86f),
          )
        }
        if (selectedMode == 0 && messages.isNotEmpty()) {
          IconButton(
            onClick = aiVm::clearChat,
            modifier = Modifier.testTag("ai_clear_chat_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = stringResource(R.string.cd_clear_chat),
              tint = Color.White,
            )
          }
        }
      }
    }

    // Mode Switcher
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      val secondLabel = stringResource(
        if (role == AccountRole.TEACHER) R.string.ai_tab_generate_quiz else R.string.ai_tab_generate_cards
      )
      listOf(stringResource(R.string.ai_tab_chat), secondLabel).forEachIndexed { idx, label ->
        SegmentedButton(
          selected = selectedMode == idx,
          onClick = { selectedMode = idx },
          shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
          modifier = Modifier.testTag("ai_mode_tab_$idx"),
        ) {
          Text(text = label, maxLines = 1)
        }
      }
    }

    if (selectedMode == 0) {
      AiChatSection(
        role = role,
        messages = messages,
        chatState = chatState,
        accentColor = accentPrimary,
        onSend = aiVm::sendMessage,
        modifier = Modifier.weight(1f),
      )
    } else if (role == AccountRole.TEACHER) {
      AiQuizGeneratorSection(
        state = quizState,
        accentColor = accentPrimary,
        onGenerate = aiVm::generateQuizQuestions,
        onSaveQuestion = { idx, draft ->
          onSaveQuizQuestion(draft)
          aiVm.markQuizSaved(idx)
        },
        modifier = Modifier.weight(1f),
      )
    } else {
      AiFlashcardGeneratorSection(
        state = flashcardState,
        accentColor = accentPrimary,
        onGenerate = aiVm::generateFlashcards,
        onSaveCard = { idx, draft ->
          onSaveFlashcard(draft)
          aiVm.markFlashcardSaved(idx)
        },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun AiChatSection(
  role: AccountRole,
  messages: List<ChatBubble>,
  chatState: AiChatUiState,
  accentColor: Color,
  onSend: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var input by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val isBusy = chatState is AiChatUiState.Loading || chatState is AiChatUiState.Streaming

  val suggestions = remember(role) {
    if (role == AccountRole.TEACHER) {
      listOf(
        "اقترح نشاطاً تفاعلياً لبداية حصة الرياضيات",
        "ضع خطة درس مبسّطة لمدة 40 دقيقة عن دورة الماء",
        "أعطني 3 أفكار مبتكرة لتحفيز الطلاب الهادئين",
      )
    } else {
      listOf(
        "اشرح لي الكسور المتكافئة بمثال سهل من الحياة",
        "ساعدني في وضع خطة مذاكرة لمدة ساعتين اليوم",
        "لخّص لي الفرق بين الخلية النباتية والحيوانية",
      )
    }
  }

  LaunchedEffect(messages.size, chatState) {
    val total = messages.size + (if (chatState !is AiChatUiState.Idle) 1 else 0)
    if (total > 0) {
      listState.animateScrollToItem(total - 1)
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      if (messages.isEmpty() && chatState is AiChatUiState.Idle) {
        item(key = "welcome_ai") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier = Modifier
                  .size(56.dp)
                  .clip(CircleShape)
                  .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Psychology,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(30.dp),
                )
              }
              Spacer(Modifier.height(10.dp))
              Text(
                text = if (role == AccountRole.TEACHER) {
                  "مساعدك التعليمي جاهز لتجهيز الحصة"
                } else {
                  "اسألني عن أي درس أو مفهوم تريد فهمه"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "اختر اقتراحاً سريعاً أو اكتب سؤالك بالأسفل.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        item(key = "suggestions") {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggestions) { suggestion ->
              Surface(
                onClick = { onSend(suggestion) },
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                modifier = Modifier.widthIn(max = 260.dp),
              ) {
                Text(
                  text = suggestion,
                  style = MaterialTheme.typography.labelLarge,
                  color = accentColor,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
              }
            }
          }
        }
      }

      items(messages, key = { it.id }) { bubble ->
        ChatBubbleRow(bubble = bubble, accentColor = accentColor)
      }

      when (chatState) {
        is AiChatUiState.Loading -> item(key = "ai_loading") {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(end = 36.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text(
                text = "جارٍ التفكير وصياغة الإجابة…",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
        is AiChatUiState.Streaming -> item(key = "ai_streaming") {
          ChatBubbleRow(
            bubble = ChatBubble("streaming", fromUser = false, text = chatState.partialText),
            accentColor = accentColor,
          )
        }
        is AiChatUiState.Error -> item(key = "ai_error") {
          AiErrorCard(chatState.message)
        }
        AiChatUiState.Idle -> Unit
      }
    }

    // Input Bar
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
      ) {
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          placeholder = {
            Text(
              if (role == AccountRole.TEACHER) "اسأل عن خطة درس أو نشاط أو سؤال..." else "اكتب سؤالك الدراسي هنا..."
            )
          },
          maxLines = 3,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("ai_chat_input"),
        )
        Spacer(Modifier.width(8.dp))
        Surface(
          onClick = {
            val text = input.trim()
            if (text.isNotEmpty() && !isBusy) {
              onSend(text)
              input = ""
            }
          },
          enabled = input.isNotBlank() && !isBusy,
          shape = CircleShape,
          color = if (input.isNotBlank() && !isBusy) accentColor else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .size(50.dp)
            .testTag("ai_send_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = stringResource(R.string.cd_send_message),
              tint = if (input.isNotBlank() && !isBusy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChatBubbleRow(
  bubble: ChatBubble,
  accentColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (bubble.fromUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (bubble.fromUser) 18.dp else 4.dp,
        bottomEnd = if (bubble.fromUser) 4.dp else 18.dp,
      ),
      color = if (bubble.fromUser) accentColor else MaterialTheme.colorScheme.surface,
      border = if (bubble.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.widthIn(max = 320.dp),
    ) {
      Text(
        text = bubble.text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (bubble.fromUser) Color.White else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }
  }
}

@Composable
private fun AiQuizGeneratorSection(
  state: AiGeneratorUiState<GeneratedQuizDraft>,
  accentColor: Color,
  onGenerate: (subject: String, topic: String, count: Int) -> Unit,
  onSaveQuestion: (Int, GeneratedQuizDraft) -> Unit,
  modifier: Modifier = Modifier,
) {
  var subject by remember { mutableStateOf("") }
  var topic by remember { mutableStateOf("") }
  var count by remember { mutableIntStateOf(3) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "quiz_form") {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "توليد أسئلة اختيار من متعدد بالذكاء الاصطناعي",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = subject,
            onValueChange = { subject = it },
            label = { Text("المادة الدراسية (مثال: العلوم)") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_quiz_subject_input"),
          )
          OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("موضوع الدرس (مثال: الجهاز الهضمي)") },
            maxLines = 2,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_quiz_topic_input"),
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("عدد الأسئلة:", style = MaterialTheme.typography.labelLarge)
            listOf(2, 3, 5).forEach { n ->
              FilterChip(
                selected = count == n,
                onClick = { count = n },
                label = { Text("$n") },
              )
            }
          }
          Button(
            onClick = { onGenerate(subject, topic, count) },
            enabled = state !is AiGeneratorUiState.Loading,
            colors = ButtonDefaults.buttonColors(
              containerColor = ChampionshipGold,
              contentColor = Color(0xFF2B1D00),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("ai_generate_quiz_button"),
          ) {
            if (state is AiGeneratorUiState.Loading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color(0xFF2B1D00),
                strokeWidth = 2.dp,
              )
              Spacer(Modifier.width(8.dp))
              Text("جارٍ التوليد عبر Gemini…")
            } else {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("توليد الأسئلة الآن", fontWeight = FontWeight.ExtraBold)
            }
          }
        }
      }
    }

    when (state) {
      is AiGeneratorUiState.Error -> item(key = "quiz_err") { AiErrorCard(state.message) }
      is AiGeneratorUiState.Success -> {
        itemsIndexed(state.items) { idx, draft ->
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "${idx + 1}. ${draft.prompt}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              draft.options.forEachIndexed { optIdx, optText ->
                val isCorrect = optIdx == draft.correctIndex
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (isCorrect) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    if (isCorrect) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                    }
                    Text(
                      text = optText,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (isCorrect) EmeraldSuccess else MaterialTheme.colorScheme.onSurface,
                      fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                    )
                  }
                }
              }
              if (draft.saved) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                  Text("تم الحفظ في بنك الأسئلة", color = EmeraldSuccess, style = MaterialTheme.typography.labelLarge)
                }
              } else {
                OutlinedButton(
                  onClick = { onSaveQuestion(idx, draft) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_save_quiz_$idx"),
                ) {
                  Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("حفظ في بنك الأسئلة (${draft.points} نقاط)")
                }
              }
            }
          }
        }
      }
      else -> Unit
    }
  }
}

@Composable
private fun AiFlashcardGeneratorSection(
  state: AiGeneratorUiState<GeneratedFlashcardDraft>,
  accentColor: Color,
  onGenerate: (subject: String, topic: String, count: Int) -> Unit,
  onSaveCard: (Int, GeneratedFlashcardDraft) -> Unit,
  modifier: Modifier = Modifier,
) {
  var subject by remember { mutableStateOf("") }
  var topic by remember { mutableStateOf("") }
  var count by remember { mutableIntStateOf(3) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "card_form") {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "توليد بطاقات مراجعة ذكية بالذكاء الاصطناعي",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = subject,
            onValueChange = { subject = it },
            label = { Text("المادة الدراسية (مثال: التاريخ)") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_card_subject_input"),
          )
          OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("موضوع المراجعة (مثال: الكواكب الشمسية)") },
            maxLines = 2,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_card_topic_input"),
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("عدد البطاقات:", style = MaterialTheme.typography.labelLarge)
            listOf(2, 3, 5).forEach { n ->
              FilterChip(
                selected = count == n,
                onClick = { count = n },
                label = { Text("$n") },
              )
            }
          }
          Button(
            onClick = { onGenerate(subject, topic, count) },
            enabled = state !is AiGeneratorUiState.Loading,
            colors = ButtonDefaults.buttonColors(
              containerColor = ChampionshipGold,
              contentColor = Color(0xFF2B1D00),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("ai_generate_cards_button"),
          ) {
            if (state is AiGeneratorUiState.Loading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color(0xFF2B1D00),
                strokeWidth = 2.dp,
              )
              Spacer(Modifier.width(8.dp))
              Text("جارٍ التوليد عبر Gemini…")
            } else {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("توليد البطاقات الآن", fontWeight = FontWeight.ExtraBold)
            }
          }
        }
      }
    }

    when (state) {
      is AiGeneratorUiState.Error -> item(key = "card_err") { AiErrorCard(state.message) }
      is AiGeneratorUiState.Success -> {
        itemsIndexed(state.items) { idx, draft ->
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "السؤال: ${draft.front}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "الإجابة: ${draft.back}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(12.dp),
                )
              }
              if (draft.saved) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                  Text("تم الحفظ في بطاقاتك", color = EmeraldSuccess, style = MaterialTheme.typography.labelLarge)
                }
              } else {
                OutlinedButton(
                  onClick = { onSaveCard(idx, draft) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_save_card_$idx"),
                ) {
                  Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("حفظ في بطاقات المراجعة")
                }
              }
            }
          }
        }
      }
      else -> Unit
    }
  }
}

@Composable
private fun AiErrorCard(message: String) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.errorContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ai_error_card"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(14.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onErrorContainer,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}
