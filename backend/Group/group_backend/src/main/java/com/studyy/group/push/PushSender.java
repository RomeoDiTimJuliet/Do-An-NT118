package com.studyy.group.push;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Gửi một tin dữ liệu (data message) tới nhiều thiết bị. */
public interface PushSender {

    /** @return các token đã bị FCM báo không còn hợp lệ, để xoá khỏi DB. */
    List<String> send(Collection<String> tokens, Map<String, String> data);
}
