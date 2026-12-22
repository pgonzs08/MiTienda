package es.ugr.dss.mitienda.api;
import com.google.gson.annotations.SerializedName;

import java.util.List;
import es.ugr.dss.mitienda.model.PageInfo;
import es.ugr.dss.mitienda.model.Product;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;


public interface ProductApi {

    @GET("api/products")
    Call<ProductResponse> getProducts();

    /**
     * Una página del catálogo (Spring Data REST). {@code page} empieza en 0.
     * Se ordena por id para que los productos no cambien de página entre peticiones
     * (Spring Data REST usa el nombre JSON del campo: productoId).
     */
    @GET("api/products?sort=productoId,asc")
    Call<ProductResponse> getProductsPage(@Query("page") int page, @Query("size") int size);

    @POST("api/cart/add/{id}")
    Call<Void> addToCart(@Path("id") Long id);

    @GET("/api/cart")
    public Call<List<CartItem>> getCart();

    @DELETE("/api/cart/delete/{id}")
    Call<Void> deleteFromCart(@Path("id") Long id);

    @POST("/api/auth/login")
    Call<Void> login(@Body LoginRequest request);

    @POST("/api/auth/register")
    Call<Void> register(@Body LoginRequest request);

    @POST("/api/checkout")
    Call<Double> checkout();

    // --- Gestión de productos (solo ADMIN) ---

    @GET("/api/auth/me")
    Call<CurrentUser> getCurrentUser();

    @POST("api/products")
    Call<Void> createProduct(@Body ProductRequest request);

    @DELETE("api/products/{id}")
    Call<Void> deleteProduct(@Path("id") Long id);

    class CurrentUser {
        @SerializedName("username")
        private String username;

        @SerializedName("role")
        private String role;

        public String getUsername() {
            return username;
        }

        public String getRole() {
            return role;
        }

        public boolean isAdmin() {
            return "ADMIN".equals(role);
        }
    }

    class ProductRequest {
        @SerializedName("productoNombre")
        private final String name;

        @SerializedName("price")
        private final double price;

        public ProductRequest(String name, double price) {
            this.name = name;
            this.price = price;
        }

        public String getName() {
            return name;
        }

        public double getPrice() {
            return price;
        }
    }

    class LoginRequest {
        @SerializedName("username")
        private final String username;

        @SerializedName("password")
        private final String password;

        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }
    }

    class ProductResponse {

        @SerializedName("_embedded")
        private Embedded embedded;

        @SerializedName("page")
        private PageInfo page;

        public List<Product> getProducts() {
            return (embedded != null) ? embedded.products : null;
        }

        /** Información de paginación, o null si la respuesta no la trae. */
        public PageInfo getPage() {
            return page;
        }

        public static class Embedded {
            @SerializedName("products")
            private List<Product> products;
        }
    }

    class CartItem {
        @SerializedName("product")
        private Product product;

        @SerializedName("quantity")
        private int quantity;

        public Product getProduct() {
            return product;
        }

        public int getQuantity() {
            return quantity;
        }
    }

    class CartResponse {
        @SerializedName("items")
        private List<CartItem> items;

        public List<CartItem> getItems() {
            return items;
        }
    }

}

