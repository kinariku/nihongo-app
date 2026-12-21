package works.mawaru.nihongo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import works.mawaru.nihongo.audio.ChibiVoice
import works.mawaru.nihongo.audio.LessonAudio
import works.mawaru.nihongo.data.AppState
import works.mawaru.nihongo.data.LessonBook
import works.mawaru.nihongo.ui.AppIcons
import works.mawaru.nihongo.ui.AppTheme
import works.mawaru.nihongo.ui.BoxScreen
import works.mawaru.nihongo.ui.CardScreen
import works.mawaru.nihongo.ui.EditScreen
import works.mawaru.nihongo.ui.LessonScreen
import works.mawaru.nihongo.ui.LessonsScreen
import works.mawaru.nihongo.ui.SessionScreen
import works.mawaru.nihongo.ui.SettingsScreen
import works.mawaru.uikit.containers.DockTab
import works.mawaru.uikit.containers.MawaruDock
import works.mawaru.uikit.containers.PlatformTransitions as T
import works.mawaru.uikit.containers.ProvideMawaruWindow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val app = remember { AppState(applicationContext) }
            // 声の自動づくり（chibi-tts）。作る人の端末だけ、先に読み込んでおく
            val voice = remember { ChibiVoice(this@MainActivity) }
            DisposableEffect(voice) { onDispose { voice.destroy() } }
            // 基本のレッスン（中身は assets/lessons/lessons.json）と、その声をためておく場所
            val book = remember { LessonBook(applicationContext) }
            val lessonAudio = remember { LessonAudio(applicationContext, voice) }
            LaunchedEffect(app.isCreator) { if (app.isCreator) voice.warm() }
            val scope = rememberCoroutineScope()
            LaunchedEffect(Unit) { app.sync() }
            AppTheme {
                ProvideMawaruWindow {
                    val nav = rememberNavController()
                    NavHost(
                        navController = nav,
                        startDestination = "home",
                        enterTransition = { T.pageEnter },
                        exitTransition = { T.pageExit },
                        popEnterTransition = { T.pagePopEnter },
                        popExitTransition = { T.pagePopExit },
                    ) {
                        // いちばん上：下のタブで Lessons と My 100 を切り替える
                        composable("home") {
                            var tab by rememberSaveable { mutableIntStateOf(0) }
                            val tabs = remember {
                                listOf(
                                    DockTab("Lessons", AppIcons.Book, AppIcons.Book),
                                    DockTab("My 100", AppIcons.Cards, AppIcons.Cards),
                                )
                            }
                            val dock: @Composable () -> Unit = { MawaruDock(tabs, tab, { tab = it }) }
                            if (tab == 0) {
                                LessonsScreen(
                                    book = book,
                                    onOpen = { nav.navigate("lesson/$it") },
                                    onSettings = { nav.navigate("settings") },
                                    dock = dock,
                                )
                            } else {
                                BoxScreen(
                                    app = app,
                                    onOpen = { nav.navigate("card/$it") },
                                    onAdd = { nav.navigate("edit") },
                                    onPractice = { nav.navigate("session") },
                                    onSettings = { nav.navigate("settings") },
                                    dock = dock,
                                )
                            }
                        }
                        composable(
                            "lesson/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType }),
                            enterTransition = { T.sheetEnter },
                            exitTransition = { ExitTransition.None },
                            popEnterTransition = { EnterTransition.None },
                            popExitTransition = { T.sheetExit },
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            LessonScreen(
                                book = book,
                                app = app,
                                voice = voice,
                                audio = lessonAudio,
                                lessonId = id,
                                onClose = { nav.popBackStack() },
                                onNextLesson = { next ->
                                    nav.navigate("lesson/$next") { popUpTo("lesson/{id}") { inclusive = true } }
                                },
                            )
                        }
                        composable("card/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            CardScreen(
                                app = app,
                                cardId = id,
                                onBack = { nav.popBackStack() },
                                onEdit = { nav.navigate("edit?id=$it") },
                                onGo = { next -> nav.navigate("card/$next") { popUpTo("card/{id}") { inclusive = true } } },
                                lessonAudio = lessonAudio,
                            )
                        }
                        // 作成・編集は下から出る全画面シート
                        composable(
                            "edit?id={id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
                            enterTransition = { T.sheetEnter },
                            exitTransition = { ExitTransition.None },
                            popEnterTransition = { EnterTransition.None },
                            popExitTransition = { T.sheetExit },
                        ) { entry ->
                            EditScreen(app = app, voice = voice, cardId = entry.arguments?.getString("id"), onDone = {
                                nav.popBackStack()
                                scope.launch { app.sync() }
                            })
                        }
                        composable(
                            "session",
                            enterTransition = { T.sheetEnter },
                            exitTransition = { ExitTransition.None },
                            popEnterTransition = { EnterTransition.None },
                            popExitTransition = { T.sheetExit },
                        ) {
                            SessionScreen(app = app, onClose = {
                                nav.popBackStack()
                                scope.launch { app.sync() }
                            })
                        }
                        composable("settings") {
                            SettingsScreen(app = app, onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
