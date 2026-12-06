package cn.nukkit.network.process.processor.v015;

import cn.nukkit.GameVersion;
import cn.nukkit.network.process.processor.common.EntityEventProcessor;
import cn.nukkit.network.protocol.ProtocolInfo;

/**
 * EntityEventPacket handling for the MCPE 0.15 family (protocols
 * 81/82/83/84) — phase 2 of the 0.15 line.
 *
 * <p>The 0.15 clients share the 0.14 generation's eating defect (round 13
 * diagnosis §6, registered for 0.15 in the 0.15 phase-1 hand-off): a
 * finished eat is reported as EntityEventPacket event <b>9</b>, while
 * MOT's stock settlement hangs off the modern EATING_ITEM event (57) and
 * the InventoryTransactionPacket release path, neither of which a 0.15
 * client speaks — so without a processor claiming these sessions, the
 * event matched no case and eating never settled for 0.15 players
 * either. The 0.15 wire form of the packet is byte-identical to the
 * 0.14 one (big-endian eid + event byte, no data field; the shared
 * packet class already decodes it through the legacy branch), and the
 * settlement semantics are the same generation's, so the handling is
 * inherited unchanged from the round-13 processor; only the protocol
 * gate and the registration bucket are 0.15's own. Registered under the
 * v0_15_0 bucket so the manager's descending-threshold walk resolves it
 * for 81–84 before the base bucket, while 0.14 sessions keep resolving
 * to the round-13 processor and modern sessions stay on the stock path.
 */
public class EntityEventProcessor_v015 extends EntityEventProcessor {

    public static final EntityEventProcessor_v015 INSTANCE = new EntityEventProcessor_v015();

    protected EntityEventProcessor_v015() {
    }

    @Override
    public boolean isSupported(GameVersion gameVersion) {
        int protocol = gameVersion.getProtocol();
        return protocol >= ProtocolInfo.v0_15_0 && protocol <= ProtocolInfo.v0_15_10;
    }
}
