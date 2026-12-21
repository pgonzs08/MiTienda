package es.ugr.dss.mitienda.api;
import com.google.gson.annotations.SerializedName;

import java.util.List;
import es.ugr.dss.mitienda.model.Product;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;


public interface ProductApi {

    @GET("api/products")
    Call<ProductResponse> getProducts();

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

        public List<Product> getProducts() {
            return (embedded != null) ? embedded.products : null;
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

