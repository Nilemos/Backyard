package com.example.backyard.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.backyard.ui.components.MiniPlayerBar
import com.example.backyard.ui.components.MiniPlayerViewModel
import com.example.backyard.ui.details.AlbumDetailsScreen
import com.example.backyard.ui.details.PlaylistDetailsScreen
import com.example.backyard.ui.details.TrackDetailsScreen
import com.example.backyard.ui.home.AlbumScreen
import com.example.backyard.ui.home.FavoritesScreen
import com.example.backyard.ui.home.HomeScreen
import com.example.backyard.ui.home.PlaylistScreen
import com.example.backyard.ui.library.LibraryScreen
import com.example.backyard.ui.queue.QueueScreen
import com.example.backyard.ui.recommendation.RecommendationsScreen
import com.example.backyard.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val ALBUMS = "albums"
    const val PLAYLISTS = "playlists"
    const val FAVORITES = "favorites"
    const val RECOMMENDATIONS = "recommendations"
    const val SETTINGS = "settings"
    const val TRACK_DETAILS_ARG = "trackId"
    const val TRACK_DETAILS = "track_details/{$TRACK_DETAILS_ARG}"
    const val ALBUM_ID_ARG = "albumId"
    const val ALBUM_DETAILS = "album/{$ALBUM_ID_ARG}"
    const val PLAYLIST_ID_ARG = "playlistId"
    const val PLAYLIST_DETAILS = "playlist/{$PLAYLIST_ID_ARG}"
    const val QUEUE = "queue"

    fun trackDetails(trackId: Long): String = "track_details/$trackId"

    fun albumDetails(albumId: Long): String = "album/$albumId"

    fun playlistDetails(playlistId: Long): String = "playlist/$playlistId"
}

@Composable
fun BackyardNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val miniPlayerViewModel: MiniPlayerViewModel = hiltViewModel()
    val playerState by miniPlayerViewModel.playerState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val isTrackDetails = backStackEntry?.destination?.route == Routes.TRACK_DETAILS

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(animationSpec = tween(ENTER_DURATION_MS)) },
            exitTransition = { fadeOut(animationSpec = tween(EXIT_DURATION_MS)) },
            popEnterTransition = { fadeIn(animationSpec = tween(ENTER_DURATION_MS)) },
            popExitTransition = { fadeOut(animationSpec = tween(EXIT_DURATION_MS)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onRecommendationsClick = { navController.navigate(Routes.RECOMMENDATIONS) },
                    onAlbumsClick = { navController.navigate(Routes.ALBUMS) },
                    onPlaylistsClick = { navController.navigate(Routes.PLAYLISTS) },
                    onFavoritesClick = { navController.navigate(Routes.FAVORITES) },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.RECOMMENDATIONS) {
                RecommendationsScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.TRACK_DETAILS,
                arguments = listOf(
                    navArgument(Routes.TRACK_DETAILS_ARG) { type = NavType.LongType },
                ),
                enterTransition = {
                    slideInVertically(
                        animationSpec = tween(ENTER_DURATION_MS),
                        initialOffsetY = { it },
                    ) + fadeIn(animationSpec = tween(ENTER_DURATION_MS))
                },
                exitTransition = {
                    slideOutVertically(
                        animationSpec = tween(EXIT_DURATION_MS),
                        targetOffsetY = { it },
                    ) + fadeOut(animationSpec = tween(EXIT_DURATION_MS))
                },
                popEnterTransition = { fadeIn(animationSpec = tween(ENTER_DURATION_MS)) },
                popExitTransition = {
                    slideOutVertically(
                        animationSpec = tween(EXIT_DURATION_MS),
                        targetOffsetY = { it },
                    ) + fadeOut(animationSpec = tween(EXIT_DURATION_MS))
                },
            ) {
                TrackDetailsScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(Routes.ALBUMS) {
                AlbumScreen(
                    onBackClick = { navController.popBackStack() },
                    onAlbumClick = { albumId ->
                        navController.navigate(Routes.albumDetails(albumId))
                    },
                )
            }
            composable(
                route = Routes.ALBUM_DETAILS,
                arguments = listOf(
                    navArgument(Routes.ALBUM_ID_ARG) { type = NavType.LongType },
                ),
            ) {
                AlbumDetailsScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(Routes.PLAYLISTS) {
                PlaylistScreen(
                    onBackClick = { navController.popBackStack() },
                    onPlaylistClick = { playlistId ->
                        navController.navigate(Routes.playlistDetails(playlistId))
                    },
                )
            }
            composable(
                route = Routes.PLAYLIST_DETAILS,
                arguments = listOf(
                    navArgument(Routes.PLAYLIST_ID_ARG) { type = NavType.LongType },
                ),
            ) {
                PlaylistDetailsScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    onBackClick = { navController.popBackStack() },
                )
            }
            composable(Routes.QUEUE) {
                QueueScreen(
                    onBackClick = { navController.popBackStack() },
                    onPlaylistClick = { playlistId ->
                        navController.navigate(Routes.playlistDetails(playlistId))
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = !isTrackDetails && playerState.currentTrack != null,
            enter = fadeIn(animationSpec = tween(ENTER_DURATION_MS)) +
                slideInVertically(
                    animationSpec = tween(ENTER_DURATION_MS),
                    initialOffsetY = { it / 3 },
                ),
            exit = fadeOut(animationSpec = tween(EXIT_DURATION_MS)) +
                slideOutVertically(
                    animationSpec = tween(EXIT_DURATION_MS),
                    targetOffsetY = { it / 3 },
                ),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            MiniPlayerBar(
                state = playerState,
                onPlayPauseClick = miniPlayerViewModel::onPlayPauseClick,
                onTrackClick = {
                    playerState.currentTrack?.let { track ->
                        navController.navigate(Routes.trackDetails(track.id))
                    }
                },
                onQueueClick = {
                    navController.navigate(Routes.QUEUE)
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

private const val ENTER_DURATION_MS = 380
private const val EXIT_DURATION_MS = 340
