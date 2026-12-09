package com.eatit.app.util;


import java.text.DecimalFormat;

public class DateUtils {
    private static final DecimalFormat QTY_FMT = new DecimalFormat("0.##");

    public static String toDisplayDate(String isoDate) {
        if (isoDate == null || isoDate.length() < 10) return "—";
        String[] parts = isoDate.substring(0, 10).split("-");
        if (parts.length != 3) return isoDate;
        return parts[2] + "." + parts[1] + "." + parts[0];
    }

    public static String formatQty(double val) {
        return QTY_FMT.format(val);
    }
}