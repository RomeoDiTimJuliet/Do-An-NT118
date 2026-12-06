package com.doan.studyy.features.auth.data;

/**
 * Quy tắc cache ảnh đại diện (thuần, không Android nên test được bằng JUnit).
 *
 * <p>Ảnh của chính mình có phiên bản ({@code avatarVersion}) nên cache theo phiên bản và không bao
 * giờ cũ. Ảnh của người khác không có phiên bản, nên chỉ tin trong {@link #OTHERS_TTL_MILLIS}
 * rồi tải lại, để ảnh mới hoặc ảnh đã xóa không kẹt vĩnh viễn.
 */
final class AvatarCacheRules {

    static final long OTHERS_TTL_MILLIS = 5L * 60L * 1000L;

    private AvatarCacheRules() {
    }

    /** Khóa cache: có phiên bản thì tách theo phiên bản, ảnh đổi là khóa đổi. */
    static String key(long userId, long version) {
        return version > 0L ? userId + ":" + version : String.valueOf(userId);
    }

    /** Mục cache còn dùng được không. */
    static boolean fresh(long version, long storedAtMillis, long nowMillis) {
        return version > 0L || nowMillis - storedAtMillis < OTHERS_TTL_MILLIS;
    }
}
