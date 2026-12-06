package com.tuchetao.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Chuyen toan bo chu cai sang SMALL CAPS (a -> ᴀ, b -> ʙ ...).
 * Ma mau viet bang & nhu binh thuong; ky tu ngay sau & duoc giu nguyen
 * nen KHONG BAO GIO bi loi kieu "&a" -> "& ᴀ".
 */
public final class ChatUtil {

    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private ChatUtil() {}

    public static String convert(String input) {
        if (input == null) return "";
        StringBuilder out = new StringBuilder(input.length() + 8);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            // Bao ve ma mau / dinh dang: "&a" -> "section-a"
            if ((c == '&' || c == '§') && i + 1 < input.length()) {
                out.append('§').append(input.charAt(i + 1));
                i++;
                continue;
            }
            int idx = LOWER.indexOf(Character.toLowerCase(c));
            out.append(idx >= 0 ? SMALL.charAt(idx) : c);
        }
        return out.toString();
    }

    public static List<String> convert(List<String> lines) {
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) out.add(convert(line));
        return out;
    }
}
