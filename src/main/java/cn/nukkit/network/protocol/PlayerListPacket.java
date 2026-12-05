package cn.nukkit.network.protocol;

import cn.nukkit.entity.data.Skin;
import lombok.ToString;

import java.awt.*;
import java.util.UUID;

/**
 * @author Nukkit Project Team
 */
@ToString
public class PlayerListPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.PLAYER_LIST_PACKET;

    public static final byte TYPE_ADD = 0;
    public static final byte TYPE_REMOVE = 1;

    public static final int BUILD_PLATFORM_UNKNOWN = -1;

    public byte type;
    public Entry[] entries = new Entry[0];

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: type byte, big-endian int32 count, then per entry
            // uuid + big-endian entity id + name + legacy skin (model string
            // followed by the raw skin bytes); removals carry only the uuid.
            this.putByte(this.type);
            this.putInt(this.entries.length);
            for (Entry entry : this.entries) {
                this.putUUID(entry.uuid);
                if (this.type == TYPE_ADD) {
                    this.putLong(entry.entityId);
                    cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, entry.name);
                    // PocketMine-MP ground truth: skinName string (the name the
                    // client itself sent at login) followed by the skin data
                    // as a uint16-prefixed byte string. The previous code wrote
                    // the raw skin bytes with no length prefix, which made the
                    // 0.14 client's entry parser run off the end and drop the
                    // whole list (empty pause-menu player list).
                    // Round 4: the name/bytes are additionally passed through
                    // Legacy014SkinSanitizer. A modern player's stored skin
                    // (opaque SkinId, up to 256x256 persona image, modern
                    // geometry) is parseable by a 0.14 client but crashes its
                    // skin render path on a real device — a path headless
                    // oracle clients never execute — so a legacy viewer may
                    // only receive skin shapes a 0.14 client could itself
                    // have sent; anything else becomes the default Steve skin.
                    Skin skin = entry.skin;
                    cn.nukkit.network.protocol.v014.Legacy014SkinSanitizer.Result safeSkin =
                            cn.nukkit.network.protocol.v014.Legacy014SkinSanitizer.sanitize(entry.name, skin);
                    cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, safeSkin.skinName);
                    this.putShort(safeSkin.skinData.length);
                    this.put(safeSkin.skinData);
                }
            }
            return;
        }
        this.reserve(this.estimatedPayloadBytes());
        if (this.protocol >= ProtocolInfo.v1_26_40) {
            this.putUnsignedVarInt(this.entries.length);
            for (Entry entry : this.entries) {
                this.putUnsignedVarInt(this.type == TYPE_ADD ? 1 : 0);
                this.putByte(this.type);
                switch (type) {
                    case TYPE_ADD:
                        this.putUUID(entry.uuid);
                        this.putEntityUniqueId(entry.entityId);
                        this.putString(entry.name);
                        this.putString(entry.xboxUserId);
                        if (protocol >= ProtocolInfo.v1_26_60) {
                            this.putString(entry.skin != null ? entry.skin.getPlayFabId() : "");
                        }
                        this.putString(entry.platformChatId);
                        this.putLInt(entry.buildPlatform);
                        this.putSkin(this.gameVersion, entry.skin);
                        this.putBoolean(entry.isTeacher);
                        this.putBoolean(entry.isHost);
                        this.putBoolean(entry.isSubClient);
                        this.putLInt(entry.color.getRGB());
                        break;
                    case TYPE_REMOVE:
                        this.putUUID(entry.uuid);
                        break;
                }
            }
            if (type == TYPE_ADD && protocol >= ProtocolInfo.v1_14_60 && protocol < ProtocolInfo.v1_26_40) {
                for (Entry entry : this.entries) { // WTF Mojang
                    this.putBoolean(entry.skin != null && entry.skin.isTrusted());
                }
            }
        } else {
            this.putByte(this.type);
            this.putUnsignedVarInt(this.entries.length);
            switch (type) {
                case TYPE_ADD:
                    for (Entry entry : this.entries) {
                        if (protocol >= ProtocolInfo.v1_2_13 || protocol < ProtocolInfo.v1_2_0) {
                            this.putUUID(entry.uuid);
                        }
                        this.putEntityUniqueId(entry.entityId);
                        this.putString(entry.name);
                        if (protocol >= ProtocolInfo.v1_2_13 && protocol <= ProtocolInfo.v1_6_0) {
                            this.putString("");
                            this.putVarInt(0);
                        }
                        if (protocol < ProtocolInfo.v1_13_0) {
                            this.putSkin(this.gameVersion, entry.skin);
                        }
                        this.putString(entry.xboxUserId);
                        if (protocol >= ProtocolInfo.v1_2_13) {
                            this.putString(entry.platformChatId);
                            if (protocol >= 388) {
                                this.putLInt(entry.buildPlatform);
                                this.putSkin(this.gameVersion, entry.skin);
                                this.putBoolean(entry.isTeacher);
                                this.putBoolean(entry.isHost);
                                if (protocol >= ProtocolInfo.v1_20_60) {
                                    this.putBoolean(entry.isSubClient);
                                    if (protocol >= ProtocolInfo.v1_21_80) {
                                        this.putLInt(entry.color.getRGB());
                                    }
                                }
                            }
                        }
                    }
                    if (protocol >= ProtocolInfo.v1_14_60) {
                        for (Entry entry : this.entries) { // WTF Mojang
                            this.putBoolean(entry.skin != null && entry.skin.isTrusted());
                        }
                    }
                    if (this.gameVersion.isNetEase() && protocol >= ProtocolInfo.v1_20_60) {
                        for (int i = 0; i < this.entries.length; i++) {
                            this.putBoolean(false); //vipFormatNameData
                        }
                        for (int i = 0; i < this.entries.length; i++) {
                            this.putBoolean(false); //nameTagNameData
                        }
                        for (Entry entry : this.entries) {
                            this.putByteArray(entry.skin != null ? entry.skin.getBloomData() : new byte[0]);
                        }
                        for (int i = 0; i < this.entries.length; i++) {
                            this.putLInt(0); //growthLevelData
                        }
                        for (int i = 0; i < this.entries.length; i++) {
                            this.putBoolean(false); //hideUserDataScreenData
                        }
                    }
                    break;
                case TYPE_REMOVE:
                    for (Entry entry : this.entries) {
                        if (protocol >= ProtocolInfo.v1_2_13 || protocol < ProtocolInfo.v1_2_0) {
                            this.putUUID(entry.uuid);
                        }
                    }
            }
        }
    }

    private int estimatedPayloadBytes() {
        if (this.entries == null || this.entries.length == 0) {
            return 8;
        }
        if (this.type == TYPE_REMOVE) {
            long bytes = 8L + (long) this.entries.length * 20L;
            return bytes > Integer.MAX_VALUE - 64 ? Integer.MAX_VALUE - 64 : (int) bytes;
        }
        boolean netEaseBloom = this.gameVersion != null && this.gameVersion.isNetEase() && this.protocol >= ProtocolInfo.v1_20_60;
        long total = 16L;
        for (Entry entry : this.entries) {
            if (entry == null) {
                continue;
            }
            total += 64L
                    + estimatedStringBytes(entry.name)
                    + estimatedStringBytes(entry.xboxUserId)
                    + estimatedStringBytes(entry.platformChatId);
            if (entry.skin != null) {
                if (this.protocol >= ProtocolInfo.v1_26_60) {
                    total += estimatedStringBytes(entry.skin.getPlayFabId());
                }
                if (this.protocol < ProtocolInfo.v1_13_0 || this.protocol >= 388) {
                    total += estimatedSkinSize(this.gameVersion, entry.skin);
                }
                if (netEaseBloom) {
                    byte[] bloom = entry.skin.getBloomData();
                    total += 13L + (bloom != null ? bloom.length : 0);
                }
            } else if (netEaseBloom) {
                total += 13L;
            }
        }
        long maxReserve = (long) Integer.MAX_VALUE - 64L;
        return total > maxReserve ? (int) maxReserve : (int) total;
    }

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    @ToString
    public static class Entry {

        public final UUID uuid;
        public long entityId = 0;
        public String name = "";
        public Skin skin;
        public String xboxUserId = "";
        public String platformChatId = "";
        public int buildPlatform = BUILD_PLATFORM_UNKNOWN;
        public boolean isTeacher;
        public boolean isHost;
        public boolean isSubClient;
        public Color color;

        public Entry(UUID uuid) {
            this.uuid = uuid;
        }

        public Entry(UUID uuid, long entityId, String name, Skin skin) {
            this(uuid, entityId, name, skin, "");
        }

        public Entry(UUID uuid, long entityId, String name, Skin skin, String xboxUserId) {
            this(uuid, entityId, name, skin, xboxUserId, Color.WHITE);
        }

        public Entry(UUID uuid, long entityId, String name, Skin skin, String xboxUserId, Color color) {
            this.uuid = uuid;
            this.entityId = entityId;
            this.name = name;
            this.skin = skin;
            this.xboxUserId = xboxUserId == null ? "" : xboxUserId;
            this.color = color;
        }
    }
}
