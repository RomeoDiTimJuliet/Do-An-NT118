package com.example.demo.service.password;

import com.example.demo.entity.RecoveryCode;
import com.example.demo.entity.User;
import com.example.demo.repository.RecoveryCodeRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sinh va kiem tra ma khoi phuc (recovery code).
 *
 * Moi ma gom 10 ky tu, chia 2 nhom 5: XXXXX-XXXXX.
 * Bang chu cai 32 ky tu da loai bo ky tu de nham lan (0/O, 1/I, L).
 * Do dai hieu dung ~50 bit, dung mot lan, luu duoi dang BCrypt.
 */
@Service
public class RecoveryCodeService {

    public static final int CODE_COUNT = 10;

    private static final String ALPHABET =
            "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // 31 ky tu, khong co I, L, O, 0, 1

    private static final int GROUP_LENGTH = 5;
    private static final int GROUP_COUNT = 2;

    private final SecureRandom secureRandom = new SecureRandom();

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    private final RecoveryCodeRepository recoveryCodeRepository;

    public RecoveryCodeService(
            RecoveryCodeRepository recoveryCodeRepository
    ) {
        this.recoveryCodeRepository = recoveryCodeRepository;
    }

    /**
     * Xoa bo ma cu va sinh lai 10 ma moi. Tra ve danh sach ma dang
     * plaintext - CHI duoc hien thi mot lan cho nguoi dung.
     */
    @Transactional
    public List<String> regenerate(User user) {

        recoveryCodeRepository.deleteAllByUser_Id(user.getId());
        recoveryCodeRepository.flush();

        List<String> plainCodes = new ArrayList<>(CODE_COUNT);

        for (int i = 0; i < CODE_COUNT; i++) {

            String code = generateCode();

            RecoveryCode entity = new RecoveryCode();
            entity.setUser(user);
            entity.setCodeHash(encoder.encode(normalize(code)));

            recoveryCodeRepository.save(entity);

            plainCodes.add(code);
        }

        return plainCodes;
    }

    /**
     * Kiem tra va danh dau da dung mot ma khoi phuc.
     *
     * @return true neu ma hop le va chua dung.
     */
    @Transactional
    public boolean consume(User user, String code) {

        if (code == null) {
            return false;
        }

        String normalized = normalize(code);

        // Ma hop le co dung 10 ky tu; tranh viec BCrypt cham tren input rac
        if (normalized.length() != GROUP_LENGTH * GROUP_COUNT) {
            return false;
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        for (RecoveryCode candidate :
                recoveryCodeRepository.findAllByUser_IdAndUsedAtIsNull(
                        user.getId()
                )) {

            if (encoder.matches(normalized, candidate.getCodeHash())) {

                candidate.setUsedAt(now);

                return true;
            }
        }

        return false;
    }

    public long remainingCodes(User user) {
        return recoveryCodeRepository
                .countByUser_IdAndUsedAtIsNull(user.getId());
    }

    private String generateCode() {

        StringBuilder builder =
                new StringBuilder(GROUP_LENGTH * GROUP_COUNT + GROUP_COUNT - 1);

        for (int group = 0; group < GROUP_COUNT; group++) {

            if (group > 0) {
                builder.append('-');
            }

            for (int i = 0; i < GROUP_LENGTH; i++) {
                builder.append(
                        ALPHABET.charAt(
                                secureRandom.nextInt(ALPHABET.length())
                        )
                );
            }
        }

        return builder.toString();
    }

    private String normalize(String code) {
        return code.replaceAll("[^A-Za-z0-9]", "")
                .toUpperCase(Locale.ROOT);
    }
}