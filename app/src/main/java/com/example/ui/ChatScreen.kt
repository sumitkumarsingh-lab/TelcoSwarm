package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.*
import com.example.data.database.ChatMessageEntity
import com.example.viewmodel.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.chatMessages.collectAsState()
    val sessionEntity by viewModel.sessionState.collectAsState()
    val config by viewModel.serverConfig.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val showPlanDialog by viewModel.showPlanDetailsDialog.collectAsState()

    val sessionContext = sessionEntity?.sessionContext
    val currentAgent = messages.lastOrNull { it.sender == "agent" }?.agentName ?: "Triage Supervisor"

    val lazyListState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    var inputMessage by remember { mutableStateOf("") }
    var isConfigExpanded by remember { mutableStateOf(false) }

    val safeConfig = config ?: com.example.data.database.SystemConfigEntity()
    // Dynamic fields from dynamic server config
    var serverIpInput by remember(safeConfig.serverIp) { mutableStateOf(safeConfig.serverIp) }
    var serverPortInput by remember(safeConfig.serverPort) { mutableStateOf(safeConfig.serverPort) }

    // Auto-scroll logic when a new message enters the table
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    // Plan Tier Dialog
    if (showPlanDialog) {
        PlanDetailsDialog(
            activeAgent = currentAgent,
            onDismiss = { viewModel.dismissPlanDetailsDialog() }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1C1B1F))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Custom avatar with "TO" initials matching HTML specification
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFD0BCFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TO",
                                color = Color(0xFF381E72),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Column {
                            Text(
                                text = "Telco Ops",
                                color = Color(0xFFE6E1E5),
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF10B981)) // Glowing Green dot
                                )
                                Text(
                                    text = "CONNECTED",
                                    color = Color(0xFFCAC4D0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = androidx.compose.ui.text.TextStyle(letterSpacing = 1.sp)
                                )
                            }
                        }
                    }

                    // Dynamic Session context indicators
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "SESSION CONTEXT",
                            color = Color(0xFF938F99),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            style = androidx.compose.ui.text.TextStyle(letterSpacing = 0.5.sp)
                        )
                        val accountLabel = sessionContext.getAccountNumber() ?: "ANON"
                        val tierLabel = sessionContext.getPlanTier()?.uppercase() ?: "PROSPECT"
                        Text(
                            text = "$accountLabel • $tierLabel",
                            color = Color(0xFFD0BCFF),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.triggerPlanDetailsManual() },
                        modifier = Modifier.testTag("plan_details_button").size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Show Plan Matrix",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearConversation() },
                        modifier = Modifier.testTag("clear_button").size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restart Live Session",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { isConfigExpanded = !isConfigExpanded },
                        modifier = Modifier.testTag("settings_button").size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Tweak connection endpoint",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = Color(0xFF49454F),
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(Color(0xFF1C1B1F))
        ) {
            // Expanded Server Config Block
            AnimatedVisibility(visible = isConfigExpanded) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF2B2930)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF49454F))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "API Gateway Configuration",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFE6E1E5)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Synchronize live Swarm calls by pointing this app to your Python environment IP address.",
                            fontSize = 11.sp,
                            color = Color(0xFFCAC4D0)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextField(
                                value = serverIpInput,
                                onValueChange = { serverIpInput = it },
                                label = { Text("Server Host IP", fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("settings_ip_field"),
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF1C1B1F),
                                    unfocusedContainerColor = Color(0xFF1C1B1F),
                                    focusedTextColor = Color(0xFFE6E1E5),
                                    unfocusedTextColor = Color(0xFFE6E1E5)
                                )
                            )
                            TextField(
                                value = serverPortInput,
                                onValueChange = { serverPortInput = it },
                                label = { Text("Port", fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_port_field"),
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF1C1B1F),
                                    unfocusedContainerColor = Color(0xFF1C1B1F),
                                    focusedTextColor = Color(0xFFE6E1E5),
                                    unfocusedTextColor = Color(0xFFE6E1E5)
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                viewModel.updateServerConfig(serverIpInput, serverPortInput)
                                isConfigExpanded = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("settings_save_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD0BCFF),
                                contentColor = Color(0xFF381E72)
                            )
                        ) {
                            Text("Apply Endpoints Gateway")
                        }
                    }
                }
            }

            // Real-time Session Context Summary Panel
            SessionSummaryPanel(sessionContext = sessionContext)

            // Chat Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    EmptyChatState(
                        serverHost = safeConfig.serverIp,
                        port = safeConfig.serverPort,
                        onOpenSettings = { isConfigExpanded = true }
                    )
                } else {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages) { message ->
                            ChatBubble(message = message)
                        }
                    }
                }

                // Loading Overlay indicators
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFFD0BCFF),
                            modifier = Modifier.testTag("loading_progress")
                        )
                    }
                }
            }

            // Text input control panel and dynamic telemetry footer
            Surface(
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1C1B1F)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextField(
                            value = inputMessage,
                            onValueChange = { inputMessage = it },
                            placeholder = { Text("Type a message...", color = Color(0xFF938F99)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field"),
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputMessage.isNotBlank() && !isLoading) {
                                        viewModel.sendMessage(inputMessage)
                                        inputMessage = ""
                                        keyboardController?.hide()
                                    }
                                }
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF2B2930),
                                unfocusedContainerColor = Color(0xFF2B2930),
                                focusedTextColor = Color(0xFFE6E1E5),
                                unfocusedTextColor = Color(0xFFE6E1E5),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )

                        IconButton(
                            onClick = {
                                if (inputMessage.isNotBlank() && !isLoading) {
                                    viewModel.sendMessage(inputMessage)
                                    inputMessage = ""
                                    keyboardController?.hide()
                                }
                            },
                            enabled = inputMessage.isNotBlank() && !isLoading,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    if (inputMessage.isNotBlank() && !isLoading) Color(0xFFD0BCFF)
                                    else Color(0xFFD0BCFF).copy(alpha = 0.4f)
                                )
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send request",
                                tint = Color(0xFF381E72)
                            )
                        }
                    }

                    // Static status indicators supporting room db and caching design context
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelemetryDot(text = "RETROFIT CACHING ACTIVE")
                        Spacer(modifier = Modifier.width(16.dp))
                        TelemetryDot(text = "ROOM DB SYNCED")
                    }
                }
            }
        }
    }
}

/**
 * Renders the state of an active customer mapping
 */
@Composable
fun SessionSummaryPanel(sessionContext: Map<String, Any>?) {
    val accNum = sessionContext.getAccountNumber()
    val name = sessionContext.getCustomerName()
    val phone = sessionContext.getPhone()
    val email = sessionContext.getEmail()
    val tier = sessionContext.getPlanTier()
    val billing = sessionContext.getBillingStatus()
    val status = sessionContext.getStatus()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customer Operations Tracker",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (accNum != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Text(
                        text = if (accNum != null) "Verified: $accNum" else "Unverified (Lead Stage)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (accNum != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Column 1
                Column(modifier = Modifier.weight(1f)) {
                    ContextItemLabel(label = "Name", value = name ?: "Guest/Prospect")
                    ContextItemLabel(label = "Phone", value = phone ?: "—")
                    ContextItemLabel(label = "Email", value = email ?: "—")
                }
                // Column 2
                Column(modifier = Modifier.weight(1f)) {
                    ContextItemLabel(label = "Plan Tier", value = tier ?: "—")
                    ContextItemLabel(label = "Billing Status", value = billing ?: "—")
                    ContextItemLabel(label = "Account Status", value = status ?: "—")
                }
            }
        }
    }
}

@Composable
fun ContextItemLabel(label: String, value: String) {
    Row(
        modifier = Modifier
            .padding(vertical = 1.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            fontWeight = FontWeight.Normal
        )
        Text(
            text = value,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Chat bubble supporting distinct Material 3 color schemes for User and AI responses
 */
@Composable
fun ChatBubble(message: ChatMessageEntity) {
    val isUser = message.sender == "user"
    
    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp)
    }

    // Hex color variables matching Elegant Dark specification precisely
    val bubbleColor = if (isUser) {
        Color(0xFFD0BCFF)
    } else {
        Color(0xFF49454F)
    }

    val textColor = if (isUser) {
        Color(0xFF381E72)
    } else {
        Color(0xFFE6E1E5)
    }

    val alignment = if (isUser) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_bubble_wrapper"),
        horizontalAlignment = alignment
    ) {
        // Bubble label with speaking agent context indicator or You
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (isUser) "You" else "[${message.agentName}]",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isUser) Color(0xFFD0BCFF) else Color(0xFFCAC4D0)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isUser) {
                // border-l-4 border-[#D0BCFF] equivalent matching the HTML markup
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFD0BCFF))
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(bubbleColor)
                    .padding(12.dp)
                    .widthIn(max = 280.dp)
            ) {
                Text(
                    text = message.text,
                    fontSize = 14.sp,
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun EmptyChatState(
    serverHost: String,
    port: String,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = null,
            modifier = Modifier
                .size(64.dp)
                .clickable { onOpenSettings() },
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Welcome to Telco Orchestration Client",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "No messages registered. Type below to query or establish a session with the network backend.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Current endpoint: http://$serverHost:$port/chat",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clickable { onOpenSettings() }
        )
    }
}

/**
 * Beautiful multi-tier plan matrix alert dialog.
 */
@Composable
fun PlanDetailsDialog(
    activeAgent: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Telco Service Tier Matrix", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "A customer context is established but lacks a primary account token. The speaking agent [$activeAgent] recommends onboarding into one of these standard plans:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                TierItem(
                    name = "🥉 Bronze Tier",
                    price = "$15/month",
                    details = "Great for basic messaging, light browsing, and classic text operations."
                )
                TierItem(
                    name = "🥈 Silver Tier",
                    price = "$30/month",
                    details = "Ideal for standard HD video streaming and social media. Includes 5GB of trial mobile data."
                )
                TierItem(
                    name = "🥇 Gold Tier",
                    price = "$55/month",
                    details = "Premium high-speed data with 50GB allocated, plus zero-rated telco social utility streaming apps."
                )
                TierItem(
                    name = "👑 Platinum Tier",
                    price = "$85/month",
                    details = "Unlimited ultra-broadband prioritization, premium concierge support line access, and media packages."
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("plan_dismiss_button")
            ) {
                Text("Got It")
            }
        }
    )
}

@Composable
fun TierItem(name: String, price: String, details: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    text = price,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = details, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TelemetryDot(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFFD0BCFF))
        )
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF938F99),
            style = androidx.compose.ui.text.TextStyle(letterSpacing = 1.sp)
        )
    }
}

// End of file
