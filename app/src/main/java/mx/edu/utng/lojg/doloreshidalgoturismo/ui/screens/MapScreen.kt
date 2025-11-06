package mx.edu.utng.lojg.doloreshidalgoturismo.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import mx.edu.utng.lojg.doloreshidalgoturismo.ui.components.PlaceDialog
import mx.edu.utng.lojg.doloreshidalgoturismo.ui.components.PlacesList
import mx.edu.utng.lojg.doloreshidalgoturismo.ui.viewmodel.MapViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel
) {
    val places by viewModel.places.collectAsState()
    val showDialog by viewModel.showDialog.collectAsState()
    val selectedPlace by viewModel.selectedPlace.collectAsState()

    val doloreshidalgoCenter = LatLng(21.1560, -100.9318)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(doloreshidalgoCenter, 14f)
    }

    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }

    val filteredPlaces = remember(places, searchQuery) {
        if (searchQuery.isBlank()) places else places.filter { place ->
            place.name.contains(searchQuery, ignoreCase = true) ||
                    place.description.contains(searchQuery, ignoreCase = true) ||
                    place.category.contains(searchQuery, ignoreCase = true)
        }
    }

    val errorMessage by viewModel.errorMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Turismo Dolores Hidalgo") },
                actions = {
                    IconButton(onClick = { showSearchBar = !showSearchBar }) {
                        Icon(Icons.Default.Search, contentDescription = "Buscar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            // 📍 FAB movido a la esquina inferior izquierda
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, bottom = 16.dp)
            ) {
                FloatingActionButton(
                    onClick = {
                        viewModel.showAddDialog(cameraPositionState.position.target)
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar lugar")
                }
            }
        }
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 🗺️ Mapa de Google
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = true,
                    myLocationButtonEnabled = false
                ),
                onMapLongClick = { latLng ->
                    viewModel.showAddDialog(latLng)
                }
            ) {
                filteredPlaces.forEach { place ->
                    val position = LatLng(place.latitude, place.longitude)
                    Marker(
                        state = MarkerState(position = position),
                        title = place.name,
                        snippet = place.description,
                        onInfoWindowClick = { viewModel.showEditDialog(place) }
                    )
                }
            }

            // 🔍 Barra de búsqueda sobre el mapa (parte superior)
            if (showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar lugares...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .fillMaxWidth(0.95f),
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        containerColor = Color.White.copy(alpha = 0.95f)
                    )
                )
            }

            // 🏙️ Lista de lugares (parte inferior)
            PlacesList(
                places = filteredPlaces,
                onPlaceClick = { place ->
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(
                        LatLng(place.latitude, place.longitude),
                        16f
                    )
                },
                onEditClick = { viewModel.showEditDialog(it) },
                onDeleteClick = { viewModel.deletePlace(it) },
                onFavoriteClick = { viewModel.toggleFavorite(it) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp) // Más espacio para el FAB
            )
        }

        // 💬 Diálogo de agregar/editar lugar
        if (showDialog) {
            PlaceDialog(
                place = selectedPlace,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { name, description, latLng, category, color ->
                    if (selectedPlace != null) {
                        viewModel.updatePlace(
                            selectedPlace!!.copy(
                                name = name,
                                description = description,
                                latitude = latLng.latitude,
                                longitude = latLng.longitude,
                                category = category,
                                markerColor = color
                            )
                        )
                    } else {
                        viewModel.addPlace(name, description, latLng, category, color)
                    }
                }
            )
        }
    }
}