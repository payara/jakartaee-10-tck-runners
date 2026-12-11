package fish.payara.tck;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * JUnit 5 extension that force-kills the Payara Micro processes started by this test JVM after each test class.
 *
 * The Payara Micro managed Arquillian container keeps a single Process field, so with multiple @Deployment
 * methods (e.g. JAXRSLocatorClientIT) only the last-started Micro is ever stopped. It also calls
 * Process.destroy() (SIGTERM) on undeploy without waiting for the process to exit, and Grizzly keep-alive
 * connections can delay shutdown by up to 30 seconds, so the next Micro instance auto-binds to a different
 * port than the one hardcoded in webServerPort=8080.
 *
 * Only descendants of this JVM are killed (those are the Micro instances the adapter launched), so Micro
 * instances of other builds on the same machine are left alone.
 *
 * This extension's afterAll runs BEFORE Arquillian's afterAll (auto-detected ServiceLoader
 * extensions run in reverse order before @ExtendWith extensions), so the kill happens
 * before Arquillian calls undeploy. Arquillian's subsequent destroy() on the already-dead
 * processes is harmless.
 */
public class MicroPortCleanupExtension implements AfterAllCallback {

    private static final int MICRO_HTTP_PORT = 8080;
    private static final int WAIT_POLL_MS = 100;
    private static final int WAIT_TIMEOUT_MS = 15_000;

    @Override
    public void afterAll(ExtensionContext context) throws Exception {
        killChildMicroProcesses();
        waitForPortFree(MICRO_HTTP_PORT);
    }

    private void killChildMicroProcesses() {
        List<ProcessHandle> children = ProcessHandle.current().descendants().collect(Collectors.toList());
        children.forEach(ProcessHandle::destroyForcibly);
        for (ProcessHandle child : children) {
            try {
                child.onExit().get(WAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                // Best effort: waitForPortFree still guards the next test class
            }
        }
    }

    private void waitForPortFree(int port) throws InterruptedException {
        long deadline = System.currentTimeMillis() + WAIT_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            if (isPortFree(port)) return;
            Thread.sleep(WAIT_POLL_MS);
        }
    }

    private boolean isPortFree(int port) {
        try (ServerSocket ss = new ServerSocket(port)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
