package org.atcraftmc.starlight.data.record.registry;

import org.atcraftmc.starlight.data.record.BukkitRecordRenderer;
import org.bukkit.entity.Player;

public final class RecordObjectEncoder {
    private RecordObjectEncoder() {
    }

    public static String[] encode(RecordData data) {
        var args = data.args();
        var fields = data.fields();
        var values = new String[args.length];
        for (var i = 0; i < args.length; i++) {
            var value = args[i];
            if (value != null) {
                values[i] = fields == null ? encode(value) : encode(fields[i], value);
            }
        }
        return values;
    }

    private static String encode(Object value) {
        if (value instanceof Player player) {
            return BukkitRecordRenderer.PLAYER.render(player);
        }
        return value.toString();
    }

    @SuppressWarnings("unchecked")
    private static <T> String encode(RecordField<T> field, Object value) {
        return field.renderer().render((T) value);
    }
}
