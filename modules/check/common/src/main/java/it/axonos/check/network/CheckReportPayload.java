package it.axonos.check.network;

import io.netty.buffer.ByteBuf;
import it.axonos.check.AxonCheckCommon;
import it.axonos.check.analysis.Finding;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;


public record CheckReportPayload(boolean first, boolean last, List<Finding> findings) implements CustomPacketPayload {

    private static final int MAX_TEXT = 1024;
    private static final int MAX_DETAILS = 64;

    public static final Type<CheckReportPayload> TYPE = new Type<>(AxonCheckCommon.id("report"));

    private static final StreamCodec<ByteBuf, String> TEXT = ByteBufCodecs.stringUtf8(MAX_TEXT);

    private static final StreamCodec<ByteBuf, Finding> FINDING = StreamCodec.of(CheckReportPayload::write, CheckReportPayload::read);

    public static final StreamCodec<ByteBuf, CheckReportPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, CheckReportPayload::first,
        ByteBufCodecs.BOOL, CheckReportPayload::last,
        FINDING.apply(ByteBufCodecs.list()), CheckReportPayload::findings,
        CheckReportPayload::new);

    private static void write(ByteBuf buffer, Finding finding) {
        buffer.writeByte(finding.kind().ordinal());
        buffer.writeByte(finding.reason().ordinal());
        TEXT.encode(buffer, clip(finding.key()));
        TEXT.encode(buffer, clip(finding.subject()));
        int count = Math.min(MAX_DETAILS, finding.details().size());
        buffer.writeByte(count);
        finding.details().subList(0, count).forEach(detail -> TEXT.encode(buffer, clip(detail)));
        TEXT.encode(buffer, clip(finding.module()));
        TEXT.encode(buffer, clip(finding.target()));
        buffer.writeInt(finding.blocked());
    }

    private static Finding read(ByteBuf buffer) {
        Finding.Kind kind = Finding.Kind.values()[buffer.readByte()];
        Finding.Reason reason = Finding.Reason.values()[buffer.readByte()];
        String key = TEXT.decode(buffer);
        String subject = TEXT.decode(buffer);
        int count = buffer.readByte();
        List<String> details = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            details.add(TEXT.decode(buffer));
        }
        return new Finding(kind, reason, key, subject, details, TEXT.decode(buffer), TEXT.decode(buffer), buffer.readInt());
    }

    private static String clip(String text) {
        return text.length() <= MAX_TEXT / 4 ? text : text.substring(0, MAX_TEXT / 4);
    }

    @Override
    public Type<CheckReportPayload> type() {
        return TYPE;
    }
}
