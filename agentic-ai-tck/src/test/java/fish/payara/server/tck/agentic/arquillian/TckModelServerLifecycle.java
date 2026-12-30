package fish.payara.server.tck.agentic.arquillian;

import org.jboss.arquillian.core.api.annotation.Observes;
import org.jboss.arquillian.test.spi.event.suite.AfterSuite;
import org.jboss.arquillian.test.spi.event.suite.BeforeSuite;

import java.io.IOException;

/**
 * Starts the {@link TckModelServer} in the Test Client JVM before the suite and
 * stops it afterwards. The port is the {@code tck.model.port} system property
 * (default {@value #DEFAULT_PORT}), which must match the
 * {@code payara.agentic.llm.ollama.base-url} configured on the server.
 */
public class TckModelServerLifecycle {

    static final int DEFAULT_PORT = 11435;

    private TckModelServer server;

    public void start(@Observes BeforeSuite event) throws IOException {
        if (server == null) {
            server = new TckModelServer(Integer.getInteger("tck.model.port", DEFAULT_PORT));
            server.start();
        }
    }

    public void stop(@Observes AfterSuite event) {
        if (server != null) {
            server.stop();
            server = null;
        }
    }
}
