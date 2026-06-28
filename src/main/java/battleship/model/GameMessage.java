package battleship.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Envelope for every message sent over the OCSF connection.
 *
 * @param type         what kind of message this is
 * @param payload      type-specific data (may be null)
 * @param senderPlayer 0 = server, 1 = player 1, 2 = player 2
 */
public record GameMessage(
        MessageType type,
        Object      payload,
        int         senderPlayer
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}
