package com.tanji.util;

public class LevelUtil {

    public static String computeLevel(int totalPoints) {
        if (totalPoints >= 5000) return "传说探索者";
        if (totalPoints >= 2000) return "探索家";
        if (totalPoints >= 800)  return "行者";
        if (totalPoints >= 200)  return "城市新人";
        return "新手";
    }

    /** 两点间距离（米），Haversine公式 */
    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
