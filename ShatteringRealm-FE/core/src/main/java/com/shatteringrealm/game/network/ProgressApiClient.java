package com.shatteringrealm.game.network;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.HttpRequestBuilder;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class ProgressApiClient {

    public enum ConnectionStatus {
        UNKNOWN,
        ONLINE,
        OFFLINE
    }

    private static final String DEFAULT_BASE_URL = "http://localhost:8081/api/progress";
    private static final int TIMEOUT_MS = 3000;

    private final String baseUrl;
    private final Json json;
    private volatile ConnectionStatus connectionStatus = ConnectionStatus.UNKNOWN;
    private volatile String lastStatusMessage = "Connecting to server...";

    public ProgressApiClient() {
        String prop = System.getProperty("api.baseUrl");
        this.baseUrl = (prop != null && !prop.isBlank())
            ? prop.trim().replaceAll("/+$", "")
            : DEFAULT_BASE_URL;
        this.json = createConfiguredJson();
    }

    private static Json createConfiguredJson() {
        Json j = new Json();
        j.setOutputType(JsonWriter.OutputType.json);
        j.setUsePrototypes(false);
        j.setIgnoreUnknownFields(true);
        return j;
    }

    public ConnectionStatus getConnectionStatus() {
        return connectionStatus;
    }

    public boolean isOnline() {
        return connectionStatus == ConnectionStatus.ONLINE;
    }

    public boolean isOffline() {
        return connectionStatus == ConnectionStatus.OFFLINE;
    }

    public String getLastStatusMessage() {
        return lastStatusMessage;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void saveProgress(PlayerProgressDTO progress, Runnable onSuccess) {
        saveProgress(progress,
            saved -> {
                if (onSuccess != null) {
                    onSuccess.run();
                }
            },
            err -> {}
        );
    }

    public void saveProgress(PlayerProgressDTO progress,
                             Consumer<PlayerProgressDTO> onSuccess,
                             Consumer<String> onError) {
        if (progress == null || progress.playerId == null || progress.playerId.isBlank()) {
            postCallback(() -> {
                if (onError != null) {
                    onError.accept("Missing player identifier");
                }
            });
            return;
        }

        String payload = json.toJson(progress);
        sendRequest(
            Net.HttpMethods.POST,
            baseUrl + "/save",
            payload,
            (status, body) -> {
                if (status >= 200 && status < 300) {
                    connectionStatus = ConnectionStatus.ONLINE;
                    lastStatusMessage = "Progress synced with server";
                    PlayerProgressDTO parsed = parseProgressJson(body);
                    PlayerProgressDTO result = (parsed != null) ? parsed : progress;
                    postCallback(() -> {
                        if (onSuccess != null) {
                            onSuccess.accept(result);
                        }
                    });
                } else {
                    String msg = "Save failed (HTTP " + status + ")";
                    connectionStatus = ConnectionStatus.OFFLINE;
                    lastStatusMessage = "Server offline — progress saved locally";
                    logError(msg, null);
                    postCallback(() -> {
                        if (onError != null) {
                            onError.accept(msg);
                        }
                    });
                }
            },
            t -> {
                connectionStatus = ConnectionStatus.OFFLINE;
                lastStatusMessage = "Server offline — progress saved locally";
                logError("Server unreachable while saving", t);
                postCallback(() -> {
                    if (onError != null) {
                        onError.accept("Server unreachable");
                    }
                });
            },
            () -> {
                connectionStatus = ConnectionStatus.OFFLINE;
                lastStatusMessage = "Server offline — progress saved locally";
                postCallback(() -> {
                    if (onError != null) {
                        onError.accept("Request cancelled");
                    }
                });
            }
        );
    }

    public void loadProgress(String playerId, Consumer<PlayerProgressDTO> onLoaded) {
        loadProgress(playerId, onLoaded, null, null);
    }

    public void loadProgress(String playerId,
                             Consumer<PlayerProgressDTO> onLoaded,
                             Runnable onNotFound,
                             Consumer<String> onError) {
        if (playerId == null || playerId.isBlank()) {
            postCallback(() -> {
                if (onNotFound != null) {
                    onNotFound.run();
                }
            });
            return;
        }

        String encodedId = URLEncoder.encode(playerId.trim(), StandardCharsets.UTF_8).replace("+", "%20");
        sendRequest(
            Net.HttpMethods.GET,
            baseUrl + "/" + encodedId,
            null,
            (status, body) -> {
                if (status == 200) {
                    PlayerProgressDTO loaded = parseProgressJson(body);
                    connectionStatus = ConnectionStatus.ONLINE;
                    lastStatusMessage = "Connected to server";
                    if (loaded != null) {
                        postCallback(() -> {
                            if (onLoaded != null) {
                                onLoaded.accept(loaded);
                            }
                        });
                    } else {
                        postCallback(() -> {
                            if (onNotFound != null) {
                                onNotFound.run();
                            }
                        });
                    }
                } else if (status == 404) {
                    connectionStatus = ConnectionStatus.ONLINE;
                    lastStatusMessage = "Connected to server (new profile)";
                    postCallback(() -> {
                        if (onNotFound != null) {
                            onNotFound.run();
                        }
                    });
                } else {
                    String msg = "Load failed (HTTP " + status + ")";
                    connectionStatus = ConnectionStatus.OFFLINE;
                    lastStatusMessage = "Server offline — using local save";
                    logError(msg, null);
                    postCallback(() -> {
                        if (onError != null) {
                            onError.accept(msg);
                        }
                    });
                }
            },
            t -> {
                connectionStatus = ConnectionStatus.OFFLINE;
                lastStatusMessage = "Server offline — using local save";
                logError("Server unreachable while loading", t);
                postCallback(() -> {
                    if (onError != null) {
                        onError.accept("Server unreachable");
                    }
                });
            },
            () -> {
                connectionStatus = ConnectionStatus.OFFLINE;
                lastStatusMessage = "Server offline — using local save";
                postCallback(() -> {
                    if (onError != null) {
                        onError.accept("Request cancelled");
                    }
                });
            }
        );
    }

    public void loadLeaderboard(Consumer<Array<PlayerProgressDTO>> onLoaded) {
        loadLeaderboard(onLoaded, null);
    }

    public void loadLeaderboard(Consumer<Array<PlayerProgressDTO>> onLoaded,
                                Consumer<String> onError) {
        sendRequest(
            Net.HttpMethods.GET,
            baseUrl + "/leaderboard",
            null,
            (status, body) -> {
                if (status == 200) {
                    Array<PlayerProgressDTO> list = parseLeaderboardJson(body);
                    connectionStatus = ConnectionStatus.ONLINE;
                    lastStatusMessage = "Leaderboard synced";
                    postCallback(() -> {
                        if (onLoaded != null) {
                            onLoaded.accept(list);
                        }
                    });
                } else {
                    String msg = "Leaderboard failed (HTTP " + status + ")";
                    connectionStatus = ConnectionStatus.OFFLINE;
                    lastStatusMessage = "Server offline — leaderboard unavailable";
                    logError(msg, null);
                    postCallback(() -> {
                        if (onError != null) {
                            onError.accept(msg);
                        }
                    });
                }
            },
            t -> {
                connectionStatus = ConnectionStatus.OFFLINE;
                lastStatusMessage = "Server offline — leaderboard unavailable";
                logError("Server unreachable while fetching leaderboard", t);
                postCallback(() -> {
                    if (onError != null) {
                        onError.accept("Server unreachable");
                    }
                });
            },
            () -> {
                connectionStatus = ConnectionStatus.OFFLINE;
                lastStatusMessage = "Server offline — leaderboard unavailable";
                postCallback(() -> {
                    if (onError != null) {
                        onError.accept("Request cancelled");
                    }
                });
            }
        );
    }

    public static PlayerProgressDTO parseProgressJson(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            Json j = createConfiguredJson();
            return j.fromJson(PlayerProgressDTO.class, body);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public static Array<PlayerProgressDTO> parseLeaderboardJson(String body) {
        if (body == null || body.isBlank()) return new Array<>();
        try {
            Json j = createConfiguredJson();
            Array<PlayerProgressDTO> parsed = j.fromJson(Array.class, PlayerProgressDTO.class, body);
            return parsed != null ? parsed : new Array<>();
        } catch (Exception e) {
            return new Array<>();
        }
    }

    private interface ResponseCallback {
        void onResponse(int statusCode, String body);
    }

    private void sendRequest(String method, String url, String jsonBody,
                             ResponseCallback onResponse,
                             Consumer<Throwable> onFailed,
                             Runnable onCancelled) {
        if (Gdx.net != null) {
            HttpRequestBuilder builder = new HttpRequestBuilder()
                .newRequest()
                .method(method)
                .url(url)
                .timeout(TIMEOUT_MS);
            if (jsonBody != null) {
                builder.header("Content-Type", "application/json")
                    .content(jsonBody);
            }
            Net.HttpRequest request = builder.build();
            Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
                @Override
                public void handleHttpResponse(Net.HttpResponse httpResponse) {
                    int status = httpResponse.getStatus().getStatusCode();
                    String body = httpResponse.getResultAsString();
                    onResponse.onResponse(status, body);
                }

                @Override
                public void failed(Throwable t) {
                    onFailed.accept(t);
                }

                @Override
                public void cancelled() {
                    onCancelled.run();
                }
            });
            return;
        }

        // Fallback transport for headless verification when Gdx.net is unavailable
        Thread t = new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
                if (jsonBody != null) {
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json");
                    byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(bytes);
                    }
                }
                int status = conn.getResponseCode();
                InputStream stream = (status >= 200 && status < 400)
                    ? conn.getInputStream()
                    : conn.getErrorStream();
                String body = readStream(stream);
                onResponse.onResponse(status, body);
            } catch (Throwable err) {
                onFailed.accept(err);
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }, "api-client-fallback");
        t.setDaemon(true);
        t.start();
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) return "";
        try (InputStream in = stream; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toString(StandardCharsets.UTF_8);
        }
    }

    private void postCallback(Runnable runnable) {
        if (runnable == null) return;
        if (Gdx.app != null) {
            Gdx.app.postRunnable(runnable);
        } else {
            runnable.run();
        }
    }

    private void logError(String msg, Throwable t) {
        if (Gdx.app != null) {
            if (t != null) {
                Gdx.app.error("API", msg, t);
            } else {
                Gdx.app.error("API", msg);
            }
        }
    }
}
