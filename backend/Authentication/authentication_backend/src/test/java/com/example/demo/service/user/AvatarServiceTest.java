package com.example.demo.service.user;

import com.example.demo.entity.UserAvatar;
import com.example.demo.repository.UserAvatarRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AvatarServiceTest {
    private final UserAvatarRepository repository = mock(UserAvatarRepository.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    private final AvatarService service = new AvatarService(repository, new TransactionTemplate(manager));
    private final byte[] jpeg = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};

    @Test
    void retriesOnlyAfterRollingBackFirstUpload() {
        TransactionStatus first = mock(TransactionStatus.class);
        TransactionStatus second = mock(TransactionStatus.class);
        when(manager.getTransaction(any())).thenReturn(first, second);
        when(repository.save(any(UserAvatar.class)))
                .thenThrow(new DataIntegrityViolationException("conflict"))
                .thenAnswer(call -> call.getArgument(0));

        service.save(1L, jpeg);

        var order = inOrder(manager, repository);
        order.verify(manager).getTransaction(any());
        order.verify(repository).save(any(UserAvatar.class));
        order.verify(manager).rollback(first);
        order.verify(manager).getTransaction(any());
        order.verify(repository).save(any(UserAvatar.class));
        order.verify(manager).commit(second);
    }

    @Test
    void propagatesSecondConflict() {
        when(manager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        when(repository.save(any(UserAvatar.class)))
                .thenThrow(new DataIntegrityViolationException("conflict"));
        assertThrows(DataIntegrityViolationException.class, () -> service.save(1L, jpeg));
        verify(repository, times(2)).save(any(UserAvatar.class));
    }
}
