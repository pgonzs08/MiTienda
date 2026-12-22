package es.ugr.dss.mitienda;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdate;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

import es.ugr.dss.mitienda.api.WarehousesAPI;
import es.ugr.dss.mitienda.model.Warehouse;
import es.ugr.dss.mitienda.navigation.BottomNavigation;
import es.ugr.dss.mitienda.views.WarehouseMapController;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "MapsActivity";

    private GoogleMap mMap;
    private WarehouseMapController mapController;
    private FusedLocationProviderClient fusedLocationClient;
    private final WarehousesAPI warehousesAPI = new WarehousesAPI();
    private Call<List<Warehouse>> warehousesCall;
    private Marker userMarker;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if (Boolean.TRUE.equals(fineGranted) || Boolean.TRUE.equals(coarseGranted)) {
                    enableUserLocation();
                } else {
                    Toast.makeText(this,
                            "Permiso de ubicación denegado; se mostrarán los almacenes.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    private boolean hasLocationPermission() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        return fine || coarse;
    }

    private void enableUserLocation() {
        if (mMap == null) {
            return;
        }

        if (!hasLocationPermission()) {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }

        try {
            mMap.setMyLocationEnabled(true);
            mMap.getUiSettings().setMyLocationButtonEnabled(true);

            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            moveCameraToLocation(location);
                        } else {
                            Toast.makeText(this,
                                    "No se pudo obtener la ubicación actual.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error obteniendo ubicación", e));
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso de ubicación revocado o no disponible", e);
        }
    }

    private void moveCameraToLocation(@NonNull Location location) {
        if (mMap == null) {
            return;
        }

        LatLng actual = new LatLng(location.getLatitude(), location.getLongitude());
        // El controlador usa la posición del usuario como origen de las indicaciones
        mapController.setUserLocation(actual);

        if (userMarker == null) {
            userMarker = mMap.addMarker(new MarkerOptions()
                    .position(actual)
                    .title("Tu ubicación")
                    .snippet("Seleccione su posición"));
        } else {
            userMarker.setPosition(actual);
        }

        if (userMarker != null) {
            userMarker.showInfoWindow();
        }

        CameraPosition campos = new CameraPosition.Builder()
                .target(actual)
                .zoom(16)
                .bearing(45)
                .build();

        CameraUpdate camUp = CameraUpdateFactory.newCameraPosition(campos);
        mMap.animateCamera(camUp);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        BottomNavigation.setup(this, R.id.nav_warehouses);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        mapController = new WarehouseMapController(
                this,
                findViewById(R.id.cardSelectedWarehouse),
                findViewById(R.id.txtWarehouseName),
                findViewById(R.id.txtWarehouseAddress),
                findViewById(R.id.btnDirections)
        );

        try {
            android.content.pm.ApplicationInfo ai = getPackageManager()
                    .getApplicationInfo(getPackageName(), PackageManager.GET_META_DATA);
            String key = ai.metaData != null ? ai.metaData.getString("com.google.android.geo.API_KEY") : null;
            Log.d(TAG, "MAPS_API_KEY presente=" + (key != null && !key.isEmpty())
                    + " len=" + (key != null ? key.length() : 0));
        } catch (Exception e) {
            Log.e(TAG, "Error leyendo API_KEY", e);
        }

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        this.mMap = googleMap;
        mapController.attachMap(googleMap);
        loadWarehouses();
        enableUserLocation();
    }

    /** Carga los almacenes precargados en la app (WarehousesAPI) y los pinta en el mapa. */
    private void loadWarehouses() {
        warehousesCall = warehousesAPI.getWarehouses();
        warehousesCall.enqueue(new Callback<List<Warehouse>>() {
            @Override
            public void onResponse(@NonNull Call<List<Warehouse>> call, @NonNull Response<List<Warehouse>> response) {
                if (isFinishing() || isDestroyed() || mMap == null) {
                    return;
                }
                mapController.renderWarehouses(response.body());

                // renderWarehouses() limpia el mapa: volver a dibujar la posición del usuario
                if (userMarker != null) {
                    LatLng position = userMarker.getPosition();
                    userMarker = null;
                    Location location = new Location("cached");
                    location.setLatitude(position.latitude);
                    location.setLongitude(position.longitude);
                    moveCameraToLocation(location);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Warehouse>> call, @NonNull Throwable t) {
                Log.e(TAG, "Error cargando almacenes", t);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (warehousesCall != null) {
            warehousesCall.cancel();
        }
    }
}