package com.example.demo.service.user;

import com.example.demo.dto.UserDTO.AvatarData;
import com.example.demo.entity.UserAvatar;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.repository.UserAvatarRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Anh dai dien tu tai len: toi da 2 MB, chi JPEG/PNG/WebP (xac dinh bang byte dau, khong tin header). */
@Service
public class AvatarService {

    public static final int MAX_BYTES = 2 * 1024 * 1024;

    private final UserAvatarRepository repository;
    private final TransactionTemplate transactions;

    public AvatarService(UserAvatarRepository repository, TransactionTemplate transactions) {
        this.transactions = transactions;
        this.repository = repository;
    }

    /** Loai anh theo chu ky file; null neu khong phai JPEG/PNG/WebP. */
    static String sniff(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "image/png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    /** Luu anh; tra ve moc phien ban (epoch millis) de client tai lai khi anh doi. */
    public long save(Long userId, byte[] data) {
        // Two concurrent first uploads can conflict. Retry once after rollback.
        try {
            return transactions.execute(status -> saveOnce(userId, data));
        } catch (DataIntegrityViolationException conflict) {
            return transactions.execute(status -> saveOnce(userId, data));
        }
    }

    private long saveOnce(Long userId, byte[] data) {
        if (data.length == 0) {
            throw new IllegalArgumentException("Chưa chọn ảnh");
        }
        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("Ảnh tối đa 2 MB");
        }
        String type = sniff(data);
        if (type == null) {
            throw new IllegalArgumentException("Chỉ hỗ trợ ảnh JPEG, PNG hoặc WebP");
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        repository.save(new UserAvatar(userId, type, data, now));
        return now.toInstant().toEpochMilli();
    }

    @Transactional
    public void delete(Long userId) {
        repository.deleteById(userId);
    }

    @Transactional(readOnly = true)
    public AvatarData get(Long userId) {
        return repository.findById(userId)
                .map(row -> new AvatarData(row.getContentType(), row.getData(),
                        row.getUpdatedAt().toInstant().toEpochMilli()))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Người dùng chưa có ảnh đại diện"));
    }
}
