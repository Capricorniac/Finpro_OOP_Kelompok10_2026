package com.shatteringrealm.game.network;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.HttpRequestBuilder;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.function.Consumer;

public class ProgressApiClient {
    private static final String BASE_URL = "http://localhost:8081/api/progress";
    private final Json json;

    public ProgressApiClient() {
        this.json = new Json();
        this.json.setOutputType(JsonWriter.OutputType.json);
        this.json.setUsePrototypes(false);
        this.json.setIgnoreUnknownFields(true);
    }

    public void saveProgress(PlayerProgressDTO progress, Runnable onSuccess) {
        String payload = json.toJson(progress);

        Net.HttpRequest request = new HttpRequestBuilder()
            .newRequest()
            .method(Net.HttpMethods.POST)
            .url(BASE_URL + "/save")
            .header("Content-Type", "application/json")
            .content(payload)
            .build();

        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                int status = httpResponse.getStatus().getStatusCode();
                if (status >= 200 && status < 300 && onSuccess != null) {
                    Gdx.app.postRunnable(onSuccess);
                } else {
                    Gdx.app.error("API", "Save failed with status: " + status);
                }
            }

            @Override
            public void failed(Throwable t) {
                Gdx.app.error("API", "Server unreachable while saving", t);
            }

            @Override
            public void cancelled() {}
        });
    }

    public void loadProgress(String playerId, Consumer<PlayerProgressDTO> onLoaded) {
        Net.HttpRequest request = new HttpRequestBuilder()
            .newRequest()
            .method(Net.HttpMethods.GET)
            .url(BASE_URL + "/" + playerId)
            .build();

        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                if (httpResponse.getStatus().getStatusCode() == 200) {
                    String body = httpResponse.getResultAsString();
                    PlayerProgressDTO loaded = json.fromJson(PlayerProgressDTO.class, body);
                    Gdx.app.postRunnable(() -> onLoaded.accept(loaded));
                }
            }

            @Override
            public void failed(Throwable t) {
                Gdx.app.error("API", "Server unreachable while loading", t);
            }

            @Override
            public void cancelled() {}
        });
    }

    @SuppressWarnings("unchecked")
    public void loadLeaderboard(Consumer<Array<PlayerProgressDTO>> onLoaded) {
        Net.HttpRequest request = new HttpRequestBuilder()
            .newRequest()
            .method(Net.HttpMethods.GET)
            .url(BASE_URL + "/leaderboard")
            .build();

        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                if (httpResponse.getStatus().getStatusCode() == 200) {
                    String body = httpResponse.getResultAsString();
                    Array<PlayerProgressDTO> list = json.fromJson(Array.class, PlayerProgressDTO.class, body);
                    Gdx.app.postRunnable(() -> onLoaded.accept(list));
                }
            }

            @Override
            public void failed(Throwable t) {
                Gdx.app.error("API", "Server unreachable while fetching leaderboard", t);
            }

            @Override
            public void cancelled() {}
        });
    }
}
