package es.ugr.dss.mitienda.views;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import es.ugr.dss.mitienda.model.Warehouse;

public class WarehouseMapController {

    private final Context context;
    private final View cardSelectedWarehouse;
    private final TextView txtWarehouseName;
    private final TextView txtWarehouseAddress;

    private GoogleMap googleMap;
    private LatLng userLatLng;
    private Warehouse selectedWarehouse;
    private final Map<String, Warehouse> markerWarehouseMap = new HashMap<>();

    public WarehouseMapController(
            @NonNull Context context,
            @NonNull View cardSelectedWarehouse,
            @NonNull TextView txtWarehouseName,
            @NonNull TextView txtWarehouseAddress,
            @NonNull Button btnDirections) {
        this.context = context;
        this.cardSelectedWarehouse = cardSelectedWarehouse;
        this.txtWarehouseName = txtWarehouseName;
        this.txtWarehouseAddress = txtWarehouseAddress;

        btnDirections.setOnClickListener(v -> openDirectionsToSelectedWarehouse());
    }

    public void attachMap(@NonNull GoogleMap map) {
        this.googleMap = map;
        this.googleMap.getUiSettings().setZoomControlsEnabled(true);
        this.googleMap.getUiSettings().setMyLocationButtonEnabled(true);

        this.googleMap.setOnMarkerClickListener(marker -> {
            Warehouse warehouse = markerWarehouseMap.get(marker.getId());
            if (warehouse != null) {
                selectWarehouse(warehouse);
                marker.showInfoWindow();
                return true;
            }
            return false;
        });

        this.googleMap.setOnMapClickListener(latLng -> clearSelection());
    }

    public void setUserLocation(@Nullable LatLng location) {
        this.userLatLng = location;
        if (googleMap != null && location != null) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(location, 13f));
        }
    }

    public void renderWarehouses(@Nullable List<Warehouse> warehouses) {
        if (googleMap == null) {
            return;
        }
        googleMap.clear();
        markerWarehouseMap.clear();
        clearSelection();

        if (warehouses == null || warehouses.isEmpty()) {
            Toast.makeText(context, "No hay almacenes disponibles", Toast.LENGTH_SHORT).show();
            return;
        }

        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
        List<LatLng> points = new ArrayList<>();

        for (Warehouse warehouse : warehouses) {
            if (warehouse == null) {
                continue;
            }
            LatLng position = new LatLng(warehouse.getLatitude(), warehouse.getLongitude());
            String title = warehouse.getName() != null ? warehouse.getName() : "Almacén";
            String snippet = warehouse.getAddress() != null ? warehouse.getAddress() : "";

            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(position)
                    .title(title)
                    .snippet(snippet)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));

            if (marker != null) {
                markerWarehouseMap.put(marker.getId(), warehouse);
            }
            boundsBuilder.include(position);
            points.add(position);
        }

        if (userLatLng != null) {
            boundsBuilder.include(userLatLng);
            points.add(userLatLng);
        }

        if (!points.isEmpty()) {
            try {
                googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 120));
            } catch (Exception ignored) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(points.get(0), 12f));
            }
        }
    }

    private void selectWarehouse(@NonNull Warehouse warehouse) {
        this.selectedWarehouse = warehouse;
        txtWarehouseName.setText(warehouse.getName() != null ? warehouse.getName() : "Almacén");
        txtWarehouseAddress.setText(warehouse.getAddress() != null ? warehouse.getAddress() : "Sin dirección");
        cardSelectedWarehouse.setVisibility(View.VISIBLE);
    }

    private void clearSelection() {
        this.selectedWarehouse = null;
        cardSelectedWarehouse.setVisibility(View.GONE);
    }

    private void openDirectionsToSelectedWarehouse() {
        if (selectedWarehouse == null) {
            Toast.makeText(context, "Selecciona un almacén en el mapa", Toast.LENGTH_SHORT).show();
            return;
        }

        double destLat = selectedWarehouse.getLatitude();
        double destLng = selectedWarehouse.getLongitude();
        String label = Uri.encode(selectedWarehouse.getName() != null ? selectedWarehouse.getName() : "Almacén");

        Uri gmmIntentUri = Uri.parse("google.navigation:q=" + destLat + "," + destLng + "&mode=d");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(mapIntent);
        } else {
            String originParam = (userLatLng != null)
                    ? "&origin=" + userLatLng.latitude + "," + userLatLng.longitude
                    : "";
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1"
                    + originParam
                    + "&destination=" + destLat + "," + destLng
                    + "&destination_place_id=" + label);
            context.startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }
}