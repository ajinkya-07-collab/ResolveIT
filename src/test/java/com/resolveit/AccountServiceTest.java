package com.resolveit;

import com.resolveit.dto.Requests;
import com.resolveit.entity.UserAccount;
import com.resolveit.enums.Role;
import com.resolveit.exception.ApiException;
import com.resolveit.repository.UserAccountRepository;
import com.resolveit.service.AccountService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    @Test
    void duplicateCheckUsesNormalizedEmailBeforeHashing() {
        var users = mock(UserAccountRepository.class);
        var encoder = mock(PasswordEncoder.class);
        when(users.findByEmail("owner@example.com")).thenReturn(Optional.of(new UserAccount()));
        var service = new AccountService(users, encoder, mock(SessionRegistry.class));
        var request = new Requests.Account("Ticket Owner","OWNER@Example.COM","TestPassword123",null,null);

        assertEquals(409, assertThrows(ApiException.class, () -> service.create(request,Role.EMPLOYEE)).status().value());
        verifyNoInteractions(encoder);
    }
}
