package workflows.application.port.out;

import java.util.UUID;

/** Consumer-specific workflow boundary: SalesReadPort. */
public interface SalesReadPort {
    long unitsSold(UUID id);
}
