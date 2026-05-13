package com.kraqinc.aicode

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = appColorScheme()) {
                AiCodeStudioScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiCodeStudioScreen() {
    val context = LocalContext.current
    val activity = context as Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val store = remember { WorkspaceStore(context) }
    var workspaceUriString by rememberSaveable { mutableStateOf(store.getWorkspaceUri()) }
    var prompt by rememberSaveable { mutableStateOf("") }
    var projectName by rememberSaveable { mutableStateOf("landing-page") }
    var stack by rememberSaveable { mutableStateOf("web") }
    var busy by rememberSaveable { mutableStateOf(false) }
    val recentProjects = remember { mutableStateListOf(
        ProjectCardUi("Admin dashboard", "Compose", "Updated 2m ago"),
        ProjectCardUi("Landing page", "Web", "Updated 12m ago"),
        ProjectCardUi("API login", "Node", "Updated today")
    ) }

    val workspaceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            store.persistWorkspace(uri)
            workspaceUriString = uri.toString()
            Toast.makeText(context, "Workspace selected", Toast.LENGTH_SHORT).show()
        }
    }

    val workspaceUri = remember(workspaceUriString) {
        workspaceUriString?.let { android.net.Uri.parse(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Code Studio", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (workspaceUri != null) "Workspace ready" else "Select a workspace folder",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                actions = {
                    FilledTonalIconButton(onClick = { workspaceLauncher.launch(null) }) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "Select workspace")
                    }
                    IconButton(onClick = { /* settings */ }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = true, onClick = { }, icon = { Icon(Icons.Rounded.Home, null) }, label = { Text("Home") })
                NavigationBarItem(selected = false, onClick = { }, icon = { Icon(Icons.Rounded.Code, null) }, label = { Text("Projects") })
                NavigationBarItem(selected = false, onClick = { }, icon = { Icon(Icons.Rounded.Storage, null) }, label = { Text("Workspace") })
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SearchBarSection()
            HeroSection(
                workspaceSelected = workspaceUri != null,
                onSelectWorkspace = { workspaceLauncher.launch(null) }
            )
            QuickActionsRow(
                onNewProject = { prompt = "Create a polished landing page with modern UI, reusable components, and clean code." },
                onGenerateApi = { prompt = "Create a Node.js API with auth, project storage, and clean routes." }
            )
            TemplateSection(
                onPick = { selected ->
                    projectName = selected.projectName
                    stack = selected.stack
                    prompt = selected.prompt
                }
            )
            RecentProjectsSection(recentProjects)

            PromptComposer(
                prompt = prompt,
                projectName = projectName,
                stack = stack,
                busy = busy,
                onPromptChange = { prompt = it },
                onProjectNameChange = { projectName = it },
                onStackChange = { stack = it },
                onGenerate = {
                    if (workspaceUri == null) {
                        scope.launch { snackbarHostState.showSnackbar("Select a workspace folder first") }
                        return@PromptComposer
                    }
                    if (prompt.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar("Write a prompt first") }
                        return@PromptComposer
                    }

                    busy = true
                    scope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                ApiClient.generate(prompt = prompt, projectName = projectName, stack = stack)
                            }
                            val target = withContext(Dispatchers.IO) {
                                WorkspaceWriter.writeProject(context, workspaceUri, result.projectName, result.files)
                            }
                            recentProjects.add(
                                0,
                                ProjectCardUi(
                                    title = result.projectName,
                                    stack = stack.uppercase(),
                                    subtitle = "Saved in ${target.name}"
                                )
                            )
                            snackbarHostState.showSnackbar("Project generated: ${result.projectName}")
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("Generation failed: ${e.message ?: "unknown error"}")
                        } finally {
                            busy = false
                        }
                    }
                }
            )

            WorkspaceCard(workspaceUri = workspaceUri)
        }
    }
}

@Composable
private fun SearchBarSection() {
    var query by rememberSaveable { mutableStateOf("") }
    SearchBar(
        query = query,
        onQueryChange = { query = it },
        onSearch = { },
        active = false,
        onActiveChange = { },
        placeholder = { Text("Search templates, projects, files") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        modifier = Modifier.fillMaxWidth()
    ) {}
}

@Composable
private fun HeroSection(
    workspaceSelected: Boolean,
    onSelectWorkspace: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Build faster from one prompt", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Generate clean code, manage projects, and keep everything inside a controlled workspace.",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onSelectWorkspace) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (workspaceSelected) "Change workspace" else "Select workspace")
                }
                OutlinedButton(onClick = { }) {
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Explore")
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onNewProject: () -> Unit,
    onGenerateApi: () -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionChip(title = "New app", subtitle = "Landing or dashboard", onClick = onNewProject)
        ActionChip(title = "Backend", subtitle = "Node API", onClick = onGenerateApi)
        ActionChip(title = "Code fix", subtitle = "Patch existing files", onClick = { })
    }
}

@Composable
private fun ActionChip(title: String, subtitle: String, onClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier
            .width(160.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

data class TemplateUi(
    val title: String,
    val stack: String,
    val prompt: String,
    val projectName: String
)

@Composable
private fun TemplateSection(onPick: (TemplateUi) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Templates", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TemplateCard("Play-style landing", "Web", onPick = onPick, prompt = "Create a modern landing page with card grids, search bar, and strong spacing.", projectName = "play-landing")
            TemplateCard("API starter", "Node", onPick = onPick, prompt = "Create a Node.js API with routes for generate, save, and health.", projectName = "api-starter")
        }
    }
}

@Composable
private fun TemplateCard(
    title: String,
    stack: String,
    onPick: (TemplateUi) -> Unit,
    prompt: String,
    projectName: String
) {
    Card(
        modifier = Modifier
            .width(220.dp)
            .clickable { onPick(TemplateUi(title, stack, prompt, projectName)) },
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { onPick(TemplateUi(title, stack, prompt, projectName)) }, label = { Text(stack) })
            Text(title, fontWeight = FontWeight.Bold)
            Text("Clean structure, ready for code.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RecentProjectsSection(projects: List<ProjectCardUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Recent projects", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        projects.forEach { project ->
            ProjectRow(project)
        }
    }
}

@Composable
private fun ProjectRow(project: ProjectCardUi) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null)
            }
            Column(Modifier.weight(1f)) {
                Text(project.title, fontWeight = FontWeight.SemiBold)
                Text("${project.stack} • ${project.subtitle}", style = MaterialTheme.typography.bodySmall)
            }
            FilledTonalIconButton(onClick = { }) {
                Icon(Icons.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun PromptComposer(
    prompt: String,
    projectName: String,
    stack: String,
    busy: Boolean,
    onPromptChange: (String) -> Unit,
    onProjectNameChange: (String) -> Unit,
    onStackChange: (String) -> Unit,
    onGenerate: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Prompt", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = projectName,
                onValueChange = onProjectNameChange,
                label = { Text("Project name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = stack,
                onValueChange = onStackChange,
                label = { Text("Stack") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                label = { Text("Describe what you want") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = onGenerate, enabled = !busy) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Generating..." else "Generate")
                }
            }
        }
    }
}

@Composable
private fun WorkspaceCard(workspaceUri: android.net.Uri?) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Workspace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                workspaceUri?.toString() ?: "No folder selected yet.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

data class ProjectCardUi(
    val title: String,
    val stack: String,
    val subtitle: String
)
