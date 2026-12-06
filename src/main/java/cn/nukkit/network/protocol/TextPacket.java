package cn.nukkit.network.protocol;

import cn.nukkit.Server;
import cn.nukkit.api.OnlyNetEase;
import cn.nukkit.utils.TextFormat;
import lombok.ToString;

@ToString
public class TextPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.TEXT_PACKET;

    /**
     * protocol-docs（TextPacket + TextPacketPayload）约束的字符串字符/code point 上限，解码时强制校验以拒绝超长伪造数据包。
     * <p>
     * protocol-docs character / code-point ceilings, enforced on inbound decode to reject forged over-length packets.
     */
    private static final int MAX_MESSAGE_CHARS = 65536;
    private static final int MAX_SOURCE_CHARS = 256;
    private static final int MAX_XUID_CHARS = 64;
    private static final int MAX_PLATFORM_CHAT_ID_CHARS = 256;
    private static final int MAX_PARAMETERS = 4;
    private static final int MAX_NETEASE_PARAMETERS = 12;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public static final byte TYPE_RAW = 0;
    public static final byte TYPE_CHAT = 1;
    public static final byte TYPE_TRANSLATION = 2;
    public static final byte TYPE_POPUP = 3;
    public static final byte TYPE_JUKEBOX_POPUP = 4;
    public static final byte TYPE_TIP = 5;
    public static final byte TYPE_SYSTEM = 6;
    public static final byte TYPE_WHISPER = 7;
    public static final byte TYPE_ANNOUNCEMENT = 8;
    public static final byte TYPE_OBJECT = 9;
    public static final byte TYPE_OBJECT_WHISPER = 10;
    /**
     * @since v553
     */
    public static final byte TYPE_OBJECT_ANNOUNCEMENT = 11;

    public byte type;
    public String source = "";
    public String message = " ";
    public String[] parameters = new String[0];
    public boolean isLocalized = false;
    public String xboxUserId = "";
    public String platformChatId = "";
    /**
     * @since v685
     */
    public String filteredMessage = "";

    @OnlyNetEase
    public String unknownNE = "";

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.decode014();
            return;
        }
        if (this.protocol >= ProtocolInfo.v1_26_0) {
            // v924 format
            this.isLocalized = this.getBoolean();

            switch (this.getByte()) {
                case 0: // MessageOnly
                    this.type = (byte) getByte();
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    break;
                case 1: // AuthorAndMessage
                    this.type = (byte) getByte();
                    this.source = this.getString(MAX_SOURCE_CHARS);
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    break;
                case 2: // MessageAndParams
                    this.type = (byte) getByte();
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    int paramCount = (int) this.getUnsignedVarInt();
                    if (paramCount > MAX_PARAMETERS) {
                        throw new IllegalArgumentException("Parameter List maxItems is " + MAX_PARAMETERS);
                    }
                    this.parameters = new String[paramCount];
                    for (int i = 0; i < this.parameters.length; i++) {
                        this.parameters[i] = this.getString(MAX_MESSAGE_CHARS);
                    }
                    break;
                default:
                    throw new IllegalArgumentException("Not oneOf<MessageOnly, AuthorAndMessage, MessageAndParams>");
            }

            this.xboxUserId = this.getString(MAX_XUID_CHARS);
            this.platformChatId = this.getString(MAX_PLATFORM_CHAT_ID_CHARS);
            if (this.getBoolean()) {
                this.filteredMessage = this.getString(MAX_MESSAGE_CHARS);
            }
        } else if (this.protocol >= ProtocolInfo.v1_21_130_28) {
            // v898 format
            this.isLocalized = this.getBoolean();

            switch (this.getByte()) {
                case 0: // MessageOnly
                    for (int i = 0; i < 6; i++) {
                        this.getString();
                    }
                    this.type = (byte) getByte();
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    break;
                case 1: // AuthorAndMessage
                    for (int i = 0; i < 3; i++) {
                        this.getString();
                    }
                    this.type = (byte) getByte();
                    this.source = this.getString(MAX_SOURCE_CHARS);
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    if (this.gameVersion.isNetEase()) {
                        this.readNetEaseParameters();
                    }
                    break;
                case 2: // MessageAndParams
                    for (int i = 0; i < 3; i++) {
                        this.getString();
                    }
                    this.type = (byte) getByte();
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    int paramCount = (int) this.getUnsignedVarInt();
                    if (paramCount > MAX_PARAMETERS) {
                        throw new IllegalArgumentException("Parameter List maxItems is " + MAX_PARAMETERS);
                    }
                    this.parameters = new String[paramCount];
                    for (int i = 0; i < this.parameters.length; i++) {
                        this.parameters[i] = this.getString(MAX_MESSAGE_CHARS);
                    }
                    break;
                default:
                    throw new IllegalArgumentException("Not oneOf<MessageOnly, AuthorAndMessage, MessageAndParams>");
            }

            this.xboxUserId = this.getString(MAX_XUID_CHARS);
            this.platformChatId = this.getString(MAX_PLATFORM_CHAT_ID_CHARS);
            if (this.getBoolean()) {
                this.filteredMessage = this.getString(MAX_MESSAGE_CHARS);
            }
        } else {
            // Legacy format
            this.type = (byte) getByte();

            if (this.protocol >= ProtocolInfo.v1_2_0) {
                this.isLocalized = this.getBoolean() || type == TYPE_TRANSLATION;
            }

            switch (type) {
                case TYPE_CHAT:
                case TYPE_WHISPER:
                case TYPE_ANNOUNCEMENT:
                    this.source = this.getString(MAX_SOURCE_CHARS);
                    if (protocol > 201 && protocol <= 282) {
                        this.getString();
                        this.getVarInt();
                    }
                case TYPE_RAW:
                case TYPE_TIP:
                case TYPE_SYSTEM:
                case TYPE_OBJECT:
                case TYPE_OBJECT_WHISPER:
                case TYPE_OBJECT_ANNOUNCEMENT:
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    break;

                case TYPE_TRANSLATION:
                case TYPE_POPUP:
                case TYPE_JUKEBOX_POPUP:
                    this.message = this.getString(MAX_MESSAGE_CHARS);
                    int count = (int) this.getUnsignedVarInt();
                    if (count > MAX_PARAMETERS) {
                        throw new IllegalArgumentException("Parameter List maxItems is " + MAX_PARAMETERS);
                    }
                    this.parameters = new String[count];
                    for (int i = 0; i < this.parameters.length; i++) {
                        this.parameters[i] = this.getString(MAX_MESSAGE_CHARS);
                    }
            }

            if (protocol >= 223) {
                this.xboxUserId = this.getString(MAX_XUID_CHARS);
                this.platformChatId = this.getString(MAX_PLATFORM_CHAT_ID_CHARS);
                if (protocol >= ProtocolInfo.v1_21_0) {
                    this.filteredMessage = this.getString(MAX_MESSAGE_CHARS);
                }
            }
        }

        if (this.gameVersion.isNetEase() && this.protocol >= ProtocolInfo.v1_16_100_51
                && this.protocol < ProtocolInfo.v1_21_130
                && !Server.getInstance().useWaterdog) { // 临时兼容WDPE
            if (this.type == TYPE_CHAT) {
                this.readNetEaseParameters();
            } else if (this.type == TYPE_POPUP) {
                this.unknownNE = this.getString();
            }
        }
    }

    /**
     * MCPE 0.14.x TextPacket: type byte followed by uint16-prefixed strings.
     * Whisper/announcement collapse to system messages, as in Nukkit-Retro.
     * <p>
     * Round 17: the wire type byte is in the 0.14 generation's numbering
     * (TIP=4, SYSTEM=5), MOT's fields are in the modern numbering (TIP=5,
     * SYSTEM=6), so the byte is translated through the version profile
     * before dispatch. Without this, an inbound TIP (wire 4) matched no
     * case and its message was dropped, and an inbound SYSTEM (wire 5)
     * was misread as TYPE_TIP.
     */
    private void decode014() {
        byte wireType = (byte) this.getByte();
        cn.nukkit.network.protocol.v014.LegacyVersionProfile profile =
                cn.nukkit.network.protocol.v014.LegacyVersionProfile.forProtocol(this.protocol);
        this.type = (byte) (profile != null ? profile.textTypeIn(wireType & 0xff) : wireType);
        switch (this.type) {
            case TYPE_POPUP, TYPE_CHAT, TYPE_WHISPER, TYPE_ANNOUNCEMENT -> {
                this.source = cn.nukkit.network.protocol.v014.Legacy014Codec.getString(this);
                this.message = cn.nukkit.network.protocol.v014.Legacy014Codec.getString(this);
            }
            case TYPE_RAW, TYPE_TIP, TYPE_SYSTEM -> this.message = cn.nukkit.network.protocol.v014.Legacy014Codec.getString(this);
            case TYPE_TRANSLATION -> {
                this.message = cn.nukkit.network.protocol.v014.Legacy014Codec.getString(this);
                int count = this.getByte() & 0xff;
                this.parameters = new String[count];
                for (int i = 0; i < count; i++) {
                    this.parameters[i] = cn.nukkit.network.protocol.v014.Legacy014Codec.getString(this);
                }
            }
            default -> this.message = "";
        }
    }

    private void encode014() {
        byte type = this.type;
        if (type == TYPE_TRANSLATION) {
            // Round 13 (new-name audit item N1): a legacy client's language
            // table holds only its own generation's keys. Every post-0.14
            // key MOT can send it — the bed respawn confirmation, the
            // freeze/magma death causes, the newer command-feedback keys,
            // effect-name parameters, the lowercase entity.wolf.name —
            // misses there and the client shows the raw key text. Deliver
            // translation packets to legacy sessions the way
            // Player.sendTranslation already does when the server language
            // is forced: fully translated server-side (message key,
            // embedded keys and parameter keys all resolved against the
            // server language) and sent as TYPE_RAW, which is type 0 in
            // both generations. Done in the encoder with local values
            // only — the packet's fields are not mutated — so every
            // producer is covered (sendTranslation callers and direct
            // TranslationContainer construction alike) and no other
            // session's encoding of a shared packet can be affected.
            Server server = Server.getInstance();
            if (server != null && server.getLanguage() != null) {
                String translated = server.getLanguage().translateString(this.message, this.parameters);
                this.putByte(TYPE_RAW);
                cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, translated);
                return;
            }
        }
        if (type == TYPE_WHISPER || type == TYPE_ANNOUNCEMENT || type == TYPE_OBJECT
                || type == TYPE_OBJECT_WHISPER || type == TYPE_OBJECT_ANNOUNCEMENT) {
            type = TYPE_SYSTEM;
        }
        if (type == TYPE_JUKEBOX_POPUP) {
            // The 0.14 generation has no jukebox popup type; its slot in
            // the old numbering (4) is TIP, so the raw value must never
            // reach the wire. The closest old form is POPUP, whose body
            // (source + message) the switch below already writes.
            type = TYPE_POPUP;
        }
        // Round 17: translate the (collapsed) modern type into this
        // family's wire numbering (TIP 5 -> 4, SYSTEM 6 -> 5; RAW, CHAT,
        // TRANSLATION and POPUP share their values). The body switch below
        // stays keyed on the modern type; only the written byte changes.
        cn.nukkit.network.protocol.v014.LegacyVersionProfile profile =
                cn.nukkit.network.protocol.v014.LegacyVersionProfile.forProtocol(this.protocol);
        this.putByte((byte) (profile != null ? profile.textTypeOut(type) : type));
        switch (type) {
            case TYPE_POPUP, TYPE_CHAT -> {
                cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, this.source);
                cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, this.message);
            }
            case TYPE_RAW, TYPE_TIP, TYPE_SYSTEM -> cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, this.message);
            case TYPE_TRANSLATION -> {
                cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, this.message);
                this.putByte((byte) this.parameters.length);
                for (String parameter : this.parameters) {
                    cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, parameter);
                }
            }
            default -> cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, this.message);
        }
    }

    @Override
    public void encode() {
        this.reset();
        this.message = TextFormat.clamp(this.message, MAX_MESSAGE_CHARS);
        this.source = TextFormat.clamp(this.source, MAX_SOURCE_CHARS);
        this.filteredMessage = TextFormat.clamp(this.filteredMessage, MAX_MESSAGE_CHARS);

        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.encode014();
            return;
        }
        if (this.protocol >= ProtocolInfo.v1_26_0) {
            // v924 format
            this.putBoolean(this.isLocalized || type == TYPE_TRANSLATION);

            switch (this.type) {
                case TYPE_RAW:
                case TYPE_TIP:
                case TYPE_SYSTEM:
                case TYPE_OBJECT:
                case TYPE_OBJECT_WHISPER:
                case TYPE_OBJECT_ANNOUNCEMENT:
                    this.putByte((byte) 0); // MessageOnly
                    this.putByte(this.type);
                    this.putString(this.message.isEmpty() ? " " : this.message);
                    break;

                case TYPE_CHAT:
                case TYPE_WHISPER:
                case TYPE_ANNOUNCEMENT:
                    this.putByte((byte) 1); // AuthorAndMessage
                    this.putByte(this.type);
                    this.putString(this.source);
                    this.putString(this.message.isEmpty() ? " " : this.message);
                    break;

                case TYPE_TRANSLATION:
                case TYPE_POPUP:
                case TYPE_JUKEBOX_POPUP:
                    this.putByte((byte) 2); // MessageAndParams
                    this.putByte(this.type);
                    this.putString(this.message.isEmpty() ? " " : this.message);
                    this.putUnsignedVarInt(this.parameters.length);
                    for (String parameter : this.parameters) {
                        this.putString(parameter);
                    }
                    break;
            }

            this.putString(this.xboxUserId);
            this.putString(this.platformChatId);
            this.putBoolean(!this.filteredMessage.isEmpty());
            if (!this.filteredMessage.isEmpty()) {
                this.putString(this.filteredMessage);
            }
        } else if (this.protocol >= ProtocolInfo.v1_21_130_28) {
            // v898 format
            this.putBoolean(this.isLocalized || type == TYPE_TRANSLATION);

            switch (this.type) {
                case TYPE_RAW:
                case TYPE_TIP:
                case TYPE_SYSTEM:
                case TYPE_OBJECT:
                case TYPE_OBJECT_WHISPER:
                case TYPE_OBJECT_ANNOUNCEMENT:
                    this.putByte((byte) 0); // MessageOnly
                    this.putString("raw");
                    this.putString("tip");
                    this.putString("systemMessage");
                    this.putString("textObjectWhisper");
                    this.putString("textObjectAnnouncement");
                    this.putString("textObject");
                    this.putByte(this.type);
                    if (this.message.isEmpty()) {
                        this.message = " ";
                    }
                    this.putString(this.gameVersion.isNetEase() ? this.netEaseClampedMessage(this.message) : this.message);
                    break;

                case TYPE_CHAT:
                case TYPE_WHISPER:
                case TYPE_ANNOUNCEMENT:
                    this.putByte((byte) 1); // AuthorAndMessage
                    this.putString("chat");
                    this.putString("whisper");
                    this.putString("announcement");
                    this.putByte(this.type);
                    this.putString(this.source);
                    this.putString(this.gameVersion.isNetEase() ? this.netEaseClampedMessage(this.message) : this.message);
                    if (this.gameVersion.isNetEase()) {
                        this.writeNetEaseParameters();
                    }
                    break;

                case TYPE_TRANSLATION:
                case TYPE_POPUP:
                case TYPE_JUKEBOX_POPUP:
                    this.putByte((byte) 2); // MessageAndParams
                    this.putString("translate");
                    this.putString("popup");
                    this.putString("jukeboxPopup");
                    this.putByte(this.type);
                    this.putString(this.message);
                    this.putUnsignedVarInt(this.parameters.length);
                    for (String parameter : this.parameters) {
                        this.putString(parameter);
                    }
            }

            this.putString(this.xboxUserId);
            this.putString(this.platformChatId);
            this.putBoolean(!this.filteredMessage.isEmpty());
            if (!this.filteredMessage.isEmpty()) {
                this.putString(this.filteredMessage);
            }
        } else {
            // Legacy format
            this.putByte(this.type);

            if (this.protocol >= ProtocolInfo.v1_2_0) {
                this.putBoolean(this.isLocalized || type == TYPE_TRANSLATION);
            }

            switch (this.type) {
                case TYPE_CHAT:
                case TYPE_WHISPER:
                case TYPE_ANNOUNCEMENT:
                    this.putString(this.source);
                    if (protocol > 201 && protocol <= 282) {
                        this.putString("");
                        this.putVarInt(0);
                    }
                case TYPE_RAW:
                case TYPE_TIP:
                case TYPE_SYSTEM:
                case TYPE_OBJECT:
                case TYPE_OBJECT_WHISPER:
                case TYPE_OBJECT_ANNOUNCEMENT:
                    this.putString(this.gameVersion.isNetEase() ? this.netEaseClampedMessage(this.message) : this.message);
                    break;

                case TYPE_TRANSLATION:
                case TYPE_POPUP:
                case TYPE_JUKEBOX_POPUP:
                    this.putString(this.message);
                    this.putUnsignedVarInt(this.parameters.length);
                    for (String parameter : this.parameters) {
                        this.putString(parameter);
                    }
            }

            if (this.protocol >= 223) {
                this.putString(this.xboxUserId);
                this.putString(this.platformChatId);

                if (protocol >= ProtocolInfo.v1_21_0) {
                    this.putString(this.filteredMessage);
                }
            }
        }

        if (this.gameVersion.isNetEase() && this.protocol >= ProtocolInfo.v1_16_100_51
                && this.protocol < ProtocolInfo.v1_21_130) {
            if (this.type == TYPE_CHAT) {
                this.writeNetEaseParameters();
            } else if (this.type == TYPE_POPUP) {
                this.putString(this.unknownNE);
            }
        }
    }

    @OnlyNetEase
    private void readNetEaseParameters() {
        int count = (int) this.getUnsignedVarInt();
        if (count > MAX_NETEASE_PARAMETERS) {
            throw new IllegalArgumentException("Parameter List maxItems is " + MAX_NETEASE_PARAMETERS);
        }
        this.parameters = new String[count];
        for (int i = 0; i < this.parameters.length; i++) {
            this.parameters[i] = this.getString(MAX_MESSAGE_CHARS);
        }
    }

    @OnlyNetEase
    private void writeNetEaseParameters() {
        this.putUnsignedVarInt(this.parameters.length);
        for (String parameter : this.parameters) {
            this.putString(parameter);
        }
    }

    /**
     * 网易客户端在名字+消息达到 512 字符时触发 PacketViolationWarning 断连，截断消息规避。
     * <p>
     * NetEase clients raise a PacketViolationWarning and disconnect once the name plus
     * message reaches 512 chars; the message is trimmed to fit.
     */
    @OnlyNetEase
    private String netEaseClampedMessage(String message) {
        int nameLength = Math.min(this.source.length(), 511);
        if (nameLength + message.length() >= 512) {
            return message.substring(0, 511 - nameLength);
        }
        return message;
    }
}
