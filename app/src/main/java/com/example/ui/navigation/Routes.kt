package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object LibraryRoute

@Serializable
object FilesRoute

@Serializable
object SettingsRoute

@Serializable
object ThemeStudioRoute

@Serializable
object NowPlayingRoute

@Serializable
object VisualizerRoute

@Serializable
object SearchRoute

@Serializable
data class AlbumDetailRoute(val albumId: Long)

@Serializable
data class ArtistDetailRoute(val artistName: String)

@Serializable
data class PlaylistDetailRoute(val playlistId: Long)

@Serializable
data class FolderDetailRoute(val folderPath: String, val folderName: String)

@Serializable
data class GenreDetailRoute(val genreName: String)

@Serializable
object FrontUiEditorRoute
