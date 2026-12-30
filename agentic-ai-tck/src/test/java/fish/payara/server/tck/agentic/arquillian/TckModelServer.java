package fish.payara.server.tck.agentic.arquillian;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The model the Agentic AI TCK requires behind the implementation's
 * {@code LargeLanguageModel} (TCK Reference Guide, "Setting up the model"),
 * served over the Ollama {@code /api/chat} protocol.
 *
 * <p>Payara is configured with {@code payara.agentic.llm.provider=ollama} and
 * {@code payara.agentic.llm.ollama.base-url} pointing at this server, so the
 * facade, the Ollama backend and its HTTP transport under test are all
 * production code; only the model service is replaced, as the Mail TCK runner
 * replaces the mail server with Apache James.</p>
 *
 * <p>For each request the last message is the rendered prompt:</p>
 * <ul>
 *   <li>containing {@value #FAIL}: HTTP 500, as a failing model service;</li>
 *   <li>equal to {@value #HISTORY}: the earlier user prompts of the
 *       conversation, oldest first, one per line, excluding history requests;</li>
 *   <li>anything else: the prompt unchanged.</li>
 * </ul>
 * The conversation arrives with every request, so the server keeps no state.
 */
public class TckModelServer {

    /** Mirrors {@code ee.jakarta.tck.ai.agent.framework.TckPrompts.FAIL}. */
    static final String FAIL = "[tck:fail]";

    /** Mirrors {@code ee.jakarta.tck.ai.agent.framework.TckPrompts.HISTORY}. */
    static final String HISTORY = "[tck:history]";

    private final HttpServer server;

    public TckModelServer(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/chat", this::chat);
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    private void chat(HttpExchange exchange) throws IOException {
        try (exchange) {
            List<JsonObject> messages;
            try (InputStream in = exchange.getRequestBody(); JsonReader reader = Json.createReader(in)) {
                JsonArray array = reader.readObject().getJsonArray("messages");
                messages = array.getValuesAs(JsonObject.class);
            }
            String prompt = messages.get(messages.size() - 1).getString("content");

            if (prompt.contains(FAIL)) {
                respond(exchange, 500, Json.createObjectBuilder().add("error", "TCK model failure").build());
                return;
            }
            String content = prompt.equals(HISTORY) ? history(messages) : prompt;
            respond(exchange, 200, Json.createObjectBuilder()
                    .add("message", Json.createObjectBuilder().add("role", "assistant").add("content", content))
                    .add("done", true)
                    .build());
        }
    }

    private static String history(List<JsonObject> messages) {
        return messages.subList(0, messages.size() - 1).stream()
                .filter(message -> "user".equals(message.getString("role")))
                .map(message -> message.getString("content"))
                .filter(content -> !HISTORY.equals(content))
                .collect(Collectors.joining("\n"));
    }

    private static void respond(HttpExchange exchange, int status, JsonValue body) throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
