package fish.payara.server.tck.agentic.arquillian;

import jakarta.enterprise.inject.spi.DeploymentException;
import org.jboss.arquillian.container.spi.client.container.DeploymentExceptionTransformer;

/**
 * Maps a failed Payara deployment caused by a CDI definition or deployment
 * error to {@link DeploymentException}.
 *
 * <p>The remote adapter only reports the server's error message, wrapped in
 * Arquillian's own {@code DeploymentException}. The TCK's deployment-error tests
 * declare {@code @ShouldThrowException(jakarta.enterprise.inject.spi.DeploymentException.class)},
 * so without this mapping they fail although the deployment was rejected.</p>
 */
public class AgenticDeploymentExceptionTransformer implements DeploymentExceptionTransformer {

    private static final String[] CDI_FAILURE_FRAGMENTS = {
            "CDI definition failure:",
            "CDI deployment failure:",
            "jakarta.enterprise.inject.spi.DefinitionException",
            "jakarta.enterprise.inject.spi.DeploymentException"
    };

    @Override
    public Throwable transform(Throwable throwable) {
        for (Throwable t = throwable; t != null; t = t.getCause()) {
            if (t instanceof DeploymentException) {
                return t;
            }
            String message = t.getMessage();
            if (message != null) {
                for (String fragment : CDI_FAILURE_FRAGMENTS) {
                    if (message.contains(fragment)) {
                        return new DeploymentException(message, throwable);
                    }
                }
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return throwable;
    }
}
