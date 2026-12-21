package es.ugr.dss.mitienda.model;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

public class Warehouse {

    @SerializedName(value = "id", alternate = {"almacenId", "warehouseId"})
    private Long id;

    @SerializedName(value = "name", alternate = {"almacenNombre", "nombre"})
    private String name;

    @SerializedName(value = "address", alternate = {"almacenDireccion", "direccion"})
    private String address;

    @SerializedName(value = "latitude", alternate = {"lat"})
    private double latitude;

    @SerializedName(value = "longitude", alternate = {"lng", "lon"})
    private double longitude;

    @SerializedName("_links")
    private Links links;

    public Warehouse() {
    }

    public Warehouse(Long id, String name, String address, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public Long getId() {
        if (id != null) {
            return id;
        }
        if (links != null && links.self != null && links.self.href != null) {
            String href = links.self.href;
            String cleanHref = href.split("\\?")[0];
            int lastSlash = cleanHref.lastIndexOf('/');
            if (lastSlash != -1 && lastSlash < cleanHref.length() - 1) {
                try {
                    id = Long.parseLong(cleanHref.substring(lastSlash + 1));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Warehouse warehouse = (Warehouse) o;
        Long currentId = getId();
        Long otherId = warehouse.getId();
        return currentId != null && Objects.equals(currentId, otherId);
    }

    @Override
    public int hashCode() {
        Long currentId = getId();
        return Objects.hash(currentId);
    }

    public static class Links {
        @SerializedName("self")
        private Link self;
    }

    public static class Link {
        @SerializedName("href")
        private String href;
    }
}