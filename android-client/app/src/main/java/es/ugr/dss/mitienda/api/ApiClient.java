package es.ugr.dss.mitienda.api;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import es.ugr.dss.mitienda.auth.SessionManager;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String BASE_URL = "http://10.0.2.2:8080/";

    private static Retrofit retrofit;
    private static SessionManager sessionManager;

    private static final CookieJar cookieJar = new CookieJar() {
        private final Map<String, List<Cookie>> cookieStore = new HashMap<>();

        @Override
        public void saveFromResponse(@NonNull HttpUrl url, @NonNull List<Cookie> cookies) {
            cookieStore.put(url.host(), new ArrayList<>(cookies));
        }

        @NonNull
        @Override
        public List<Cookie> loadForRequest(@NonNull HttpUrl url) {
            List<Cookie> cookies = cookieStore.get(url.host());
            return cookies != null ? cookies : new ArrayList<>();
        }
    };

    public static void init(Context context) {
        if (sessionManager == null) {
            sessionManager = new SessionManager(context);
        }
    }

    public static SessionManager getSessionManager() {
        return sessionManager;
    }

    public static ProductApi getProductApi() {
        if (retrofit == null) {
            Interceptor authInterceptor = chain -> {
                Request original = chain.request();
                Request.Builder builder = original.newBuilder();

                if (sessionManager != null && sessionManager.getToken() != null && !sessionManager.getToken().isEmpty()) {
                    builder.header("Authorization", "Bearer " + sessionManager.getToken());
                }

                Response response = chain.proceed(builder.build());
                if (response.code() == 401 && sessionManager != null) {
                    sessionManager.clearSession();
                }
                return response;
            };

            OkHttpClient client = new OkHttpClient.Builder()
                    .cookieJar(cookieJar)
                    .addInterceptor(authInterceptor)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(ProductApi.class);
    }
}