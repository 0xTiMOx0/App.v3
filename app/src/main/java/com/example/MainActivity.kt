package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.screens.OcrDashboardScreen
import com.example.ui.screens.OcrDetailScreen
import com.example.ui.screens.OcrScannerScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.OcrViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val viewModel: OcrViewModel by viewModels {
                    OcrViewModel.provideFactory(application)
                }

                val navController = rememberNavController()
                val stats by viewModel.stats.collectAsStateWithLifecycle()
                val jobsList by viewModel.jobs.collectAsStateWithLifecycle()
                val activeJob by viewModel.activeJob.collectAsStateWithLifecycle()
                val activePages by viewModel.activePages.collectAsStateWithLifecycle()
                val processingJob by viewModel.processingJob.collectAsStateWithLifecycle()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("dashboard") {
                            OcrDashboardScreen(
                                stats = stats,
                                jobsList = jobsList,
                                onNavigateToScan = {
                                    navController.navigate("scan")
                                },
                                onViewDetail = { id ->
                                    viewModel.selectJob(id)
                                    navController.navigate("detail/$id")
                                },
                                onDeleteJob = { id ->
                                    viewModel.deleteDoc(id)
                                },
                                onClearAll = {
                                    viewModel.clearAllHistory()
                                }
                            )
                        }

                        composable("scan") {
                            OcrScannerScreen(
                                processingJob = processingJob,
                                onStartOcr = { uri, model ->
                                    viewModel.startOcr(uri, model)
                                    navController.navigate("dashboard") {
                                        popUpTo("dashboard") { inclusive = false }
                                    }
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = "detail/{jobId}",
                            arguments = listOf(navArgument("jobId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val jobId = backStackEntry.arguments?.getLong("jobId") ?: 0L
                            
                            // Make sure the correct job is selected
                            LaunchedEffect(jobId) {
                                viewModel.selectJob(jobId)
                            }

                            OcrDetailScreen(
                                job = activeJob,
                                pages = activePages,
                                onRetryOcr = { job ->
                                    viewModel.startOcr(
                                        uri = android.net.Uri.parse(job.fileUri),
                                        model = job.modelUsed
                                    )
                                    navController.navigate("dashboard") {
                                        popUpTo("dashboard") { inclusive = false }
                                    }
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
