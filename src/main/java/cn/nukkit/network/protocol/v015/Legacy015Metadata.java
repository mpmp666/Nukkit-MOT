package cn.nukkit.network.protocol.v015;

import cn.nukkit.entity.data.EntityMetadata;
import cn.nukkit.network.protocol.v014.Legacy014Metadata;

/**
 * Writes MOT entity metadata in the MCPE 0.15.x fixed-dictionary format.
 * <p>
 * The 0.15 stream is the 0.14 stream (same entries, same fixed key set)
 * plus one generational addition at its tail: the lead pair
 * <b>key 23 (LONG) = -1</b> and <b>key 24 (BYTE) = 0</b>, appended before
 * the 0x7f terminator. A 0.15 client that never receives key 23 defaults
 * its {@code DATA_LEAD_HOLDER} to entity 0 and renders every mob as
 * leashed to something; the pair is byte-for-byte the injection the
 * Genisys multi-protocol bridge appended in production
 * ({@code MultiProtocol::writeMetadata15}), and the direction is the
 * exact opposite of the 0.14 line, where the third round <i>deletes</i>
 * every trace of the lead keys (the 0.14 type table cannot encode an
 * 8-byte long in an entry header at all). The two directions are gated
 * apart by protocol family and never mix: 0.14 sessions take
 * {@link Legacy014Metadata#write}, 0.15 sessions take this writer.
 * <p>
 * Used by the two packets whose metadata the production bridge also
 * injected into (AddEntityPacket, SetEntityDataPacket). AddPlayerPacket
 * deliberately keeps the plain 0.14 writer for 0.15 viewers too: the
 * production bridge passed AddPlayer through with an id remap only, and
 * its client-side mirror does not parse (and therefore cannot strip) an
 * injected pair out of AddPlayer — injecting there would desynchronise
 * the 0.14 metadata parser behind the bridge.
 */
public final class Legacy015Metadata {

    private Legacy015Metadata() {
    }

    public static byte[] write(EntityMetadata metadata) {
        return Legacy014Metadata.write015(metadata);
    }
}
