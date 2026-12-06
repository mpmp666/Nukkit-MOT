package cn.nukkit.network.protocol.v015;

import cn.nukkit.network.protocol.DataPacket;

/**
 * MCPE 0.15.x RiderJumpPacket (wire id 0x11): the rider of a horse
 * signals a jump. Client-to-server only.
 * <p>
 * The 0.15 layout was verified directly against the genuine 0.15.10
 * {@code libminecraftpe.so} during phase 3 (disassembly of
 * {@code RiderJumpPacket::read} / {@code ::write}): after the packet id,
 * the body is a big-endian int64 (the ridden entity's runtime id)
 * followed by a big-endian int32 (jump strength) — two fixed-width
 * fields written with BitStream WriteBits of 64 and 32 bits. It is NOT
 * the modern class's single unsigned varint: registering
 * {@code RiderJumpPacket} itself in the 0.15 pool would misparse every
 * jump a 0.15 rider sends. MOT has no rider-jump handler at any protocol
 * (the modern class is likewise decoded and dropped), so this class's
 * job is a correct decode: the packet is consumed cleanly instead of
 * hitting the pool's unknown-id drop.
 */
public class RiderJumpPacket_v015 extends DataPacket {

    public long entityId;
    public int jumpStrength;

    @Override
    public byte pid() {
        return ProtocolInfo_v015.RIDER_JUMP_PACKET;
    }

    @Override
    public void decode() {
        this.entityId = this.getLong();
        this.jumpStrength = this.getInt();
    }

    @Override
    public void encode() {
        this.reset();
        this.putLong(this.entityId);
        this.putInt(this.jumpStrength);
    }
}
