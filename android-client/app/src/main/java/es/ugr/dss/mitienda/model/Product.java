package es.ugr.dss.mitienda.model;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

public class Product {

    @SerializedName(value = "id", alternate = {"productoId"})
    private Long id;

    @SerializedName("productoNombre")
    private String name;

    @SerializedName("price")
    private double price;

    @SerializedName("_links")
    private Links links;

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

    public double getPrice() {
        return price;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Product product = (Product) o;
        Long currentId = getId();
        Long otherId = product.getId();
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